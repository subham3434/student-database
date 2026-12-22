package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CampusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(
        collectionName: String,
        expectedUid: String
    ): Flow<List<T>> = flow {
        val path = "users/$expectedUid/$collectionName"
        emitAll(
            userDoc(expectedUid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(expectedUid: String): Flow<UserProfile?> = flow {
        val path = "users/$expectedUid"
        emitAll(
            userDoc(expectedUid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDepartments(uid: String): Flow<List<Department>> = observeSubcollection("departments", uid)
    fun observeCourses(uid: String): Flow<List<Course>> = observeSubcollection("courses", uid)
    fun observeSubjects(uid: String): Flow<List<Subject>> = observeSubcollection("subjects", uid)
    fun observeStudents(uid: String): Flow<List<Student>> = observeSubcollection("students", uid)
    fun observeFaculty(uid: String): Flow<List<Faculty>> = observeSubcollection("faculty", uid)
    fun observeAttendance(uid: String): Flow<List<AttendanceRecord>> = observeSubcollection("attendance", uid)
    fun observeExaminations(uid: String): Flow<List<Examination>> = observeSubcollection("examinations", uid)
    fun observeMarks(uid: String): Flow<List<MarkRecord>> = observeSubcollection("marks", uid)
    fun observeNotifications(uid: String): Flow<List<AppNotification>> = observeSubcollection("notifications", uid)
    fun observeActivityLogs(uid: String): Flow<List<ActivityLog>> = observeSubcollection("activity_logs", uid)

    private suspend fun <T> runWrite(
        op: OperationType,
        path: String,
        block: suspend (String) -> T
    ): Result<T> = try {
        val uid = requireUserId()
        Result.success(block(uid))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private fun logActivityInBatch(
        batch: WriteBatch,
        uid: String,
        action: String,
        entityType: String,
        entityName: String,
        actorName: String,
        details: String
    ) {
        val ref = userDoc(uid).collection("activity_logs").document()
        batch.set(
            ref,
            mapOf(
                "action" to action.take(80),
                "entityType" to entityType.take(60),
                "entityName" to entityName.take(140),
                "actorName" to actorName.ifBlank { "Administrator" }.take(120),
                "details" to details.take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    // --- USER PROFILE ---
    suspend fun ensureUserProfile(
        displayName: String,
        email: String
    ): Result<Unit> = runWrite(OperationType.CREATE, "users") { uid ->
        val ref = userDoc(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "displayName" to displayName.ifBlank { "Subham Ranjan Basak" }.take(120),
                    "email" to email.take(160),
                    "institution" to "Haldia Institute of Technology",
                    "department" to "Information Technology",
                    "workspaceMode" to WorkspaceMode.ADMIN.name,
                    "sidebarCollapsed" to false,
                    "reducedMotion" to false,
                    "emailNotifications" to true,
                    "attendanceAlerts" to true,
                    "examReminders" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateProfile(
        displayName: String,
        institution: String,
        department: String,
        workspaceMode: WorkspaceMode,
        emailNotifications: Boolean,
        attendanceAlerts: Boolean,
        examReminders: Boolean,
        reducedMotion: Boolean,
        sidebarCollapsed: Boolean
    ): Result<Unit> = runWrite(OperationType.UPDATE, "users") { uid ->
        require(displayName.isNotBlank()) { "Display name is required." }
        require(institution.isNotBlank()) { "Institution name is required." }
        userDoc(uid).update(
            mapOf(
                "displayName" to displayName.trim().take(120),
                "institution" to institution.trim().take(160),
                "department" to department.trim().take(120),
                "workspaceMode" to workspaceMode.name,
                "emailNotifications" to emailNotifications,
                "attendanceAlerts" to attendanceAlerts,
                "examReminders" to examReminders,
                "reducedMotion" to reducedMotion,
                "sidebarCollapsed" to sidebarCollapsed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- STUDENTS ---
    suspend fun saveStudent(
        student: Student,
        existingId: String? = null,
        actorName: String = "Administrator"
    ): Result<Unit> = runWrite(
        if (existingId == null) OperationType.CREATE else OperationType.UPDATE,
        "students"
    ) { uid ->
        require(student.studentCode.isNotBlank()) { "Student ID is required." }
        require(student.fullName.isNotBlank()) { "Full name is required." }
        require(AcademicCalculator.isValidEmail(student.email)) { "Enter a valid email address." }
        require(AcademicCalculator.isValidPhone(student.phone)) { "Enter a valid phone number (7–15 digits)." }
        require(student.departmentCode.isNotBlank()) { "Department is required." }
        require(student.courseCode.isNotBlank()) { "Course is required." }
        require(student.registrationNumber.isNotBlank()) { "Registration number is required." }
        require(student.semester in 1L..16L) { "Semester must be between 1 and 16." }
        require(student.gpa in 0.0..10.0) { "GPA must be between 0.0 and 10.0." }

        val batch = db.batch()
        val studentsCol = userDoc(uid).collection("students")
        val targetRef = if (existingId.isNullOrBlank()) studentsCol.document() else studentsCol.document(existingId)
        val payload = linkedMapOf<String, Any>(
            "studentCode" to student.studentCode.trim().uppercase().take(40),
            "fullName" to student.fullName.trim().take(120),
            "email" to student.email.trim().lowercase().take(160),
            "phone" to student.phone.trim().take(30),
            "dateOfBirth" to student.dateOfBirth.trim().take(30),
            "gender" to student.gender.trim().take(30),
            "address" to student.address.trim().take(400),
            "departmentCode" to student.departmentCode.trim().uppercase().take(20),
            "courseCode" to student.courseCode.trim().uppercase().take(24),
            "academicYear" to student.academicYear.trim().ifBlank { "2024-25" }.take(20),
            "semester" to student.semester,
            "registrationNumber" to student.registrationNumber.trim().take(60),
            "enrollmentDate" to student.enrollmentDate.trim().ifBlank { "2024-08-01" }.take(30),
            "status" to student.parsedStatus.name,
            "gpa" to student.gpa,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingId.isNullOrBlank()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            batch.set(targetRef, payload)
            logActivityInBatch(batch, uid, "CREATE", "STUDENT", student.fullName.trim(), actorName, "Enrolled ${student.studentCode} in ${student.departmentCode}")
        } else {
            batch.update(targetRef, payload)
            logActivityInBatch(batch, uid, "UPDATE", "STUDENT", student.fullName.trim(), actorName, "Updated profile for ${student.studentCode}")
        }
        batch.commit().await()
    }

    suspend fun deleteStudent(student: Student, actorName: String = "Administrator"): Result<Unit> =
        runWrite(OperationType.DELETE, "students/${student.id}") { uid ->
            require(student.id.isNotBlank()) { "Student ID missing." }
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("students").document(student.id))
            logActivityInBatch(batch, uid, "DELETE", "STUDENT", student.fullName, actorName, "Removed student ${student.studentCode}")
            batch.commit().await()
        }

    suspend fun deleteStudentsBulk(students: List<Student>, actorName: String = "Administrator"): Result<Unit> =
        runWrite(OperationType.DELETE, "students") { uid ->
            if (students.isEmpty()) return@runWrite
            val batch = db.batch()
            students.filter { it.id.isNotBlank() }.forEach { s ->
                batch.delete(userDoc(uid).collection("students").document(s.id))
            }
            logActivityInBatch(batch, uid, "DELETE", "STUDENT", "${students.size} records", actorName, "Bulk deleted selected students")
            batch.commit().await()
        }

    // --- DEPARTMENTS ---
    suspend fun saveDepartment(dept: Department, existingId: String? = null, actorName: String = "Administrator"): Result<Unit> =
        runWrite(if (existingId == null) OperationType.CREATE else OperationType.UPDATE, "departments") { uid ->
            require(dept.code.isNotBlank()) { "Department code is required." }
            require(dept.name.isNotBlank()) { "Department name is required." }
            require(dept.hodName.isNotBlank()) { "Head of Department is required." }
            require(dept.studentCapacity in 1L..10000L) { "Capacity must be between 1 and 10000." }
            require(dept.establishedYear in 1900L..2100L) { "Enter a valid established year." }

            val batch = db.batch()
            val ref = if (existingId.isNullOrBlank()) userDoc(uid).collection("departments").document()
            else userDoc(uid).collection("departments").document(existingId)
            val payload = linkedMapOf<String, Any>(
                "code" to dept.code.trim().uppercase().take(20),
                "name" to dept.name.trim().take(120),
                "hodName" to dept.hodName.trim().take(120),
                "description" to dept.description.trim().take(500),
                "studentCapacity" to dept.studentCapacity,
                "establishedYear" to dept.establishedYear,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(ref, payload)
                logActivityInBatch(batch, uid, "CREATE", "DEPARTMENT", dept.name, actorName, "Added department ${dept.code}")
            } else {
                batch.update(ref, payload)
                logActivityInBatch(batch, uid, "UPDATE", "DEPARTMENT", dept.name, actorName, "Updated department ${dept.code}")
            }
            batch.commit().await()
        }

    suspend fun deleteDepartment(dept: Department, actorName: String = "Administrator"): Result<Unit> =
        runWrite(OperationType.DELETE, "departments/${dept.id}") { uid ->
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("departments").document(dept.id))
            logActivityInBatch(batch, uid, "DELETE", "DEPARTMENT", dept.name, actorName, "Deleted department ${dept.code}")
            batch.commit().await()
        }

    // --- COURSES ---
    suspend fun saveCourse(course: Course, existingId: String? = null, actorName: String = "Administrator"): Result<Unit> =
        runWrite(if (existingId == null) OperationType.CREATE else OperationType.UPDATE, "courses") { uid ->
            require(course.code.isNotBlank() && course.name.isNotBlank()) { "Course code and name are required." }
            require(course.departmentCode.isNotBlank()) { "Department code is required." }
            val batch = db.batch()
            val ref = if (existingId.isNullOrBlank()) userDoc(uid).collection("courses").document()
            else userDoc(uid).collection("courses").document(existingId)
            val payload = linkedMapOf<String, Any>(
                "code" to course.code.trim().uppercase().take(24),
                "name" to course.name.trim().take(140),
                "departmentCode" to course.departmentCode.trim().uppercase().take(20),
                "durationYears" to course.durationYears.coerceIn(1L, 8L),
                "totalSemesters" to course.totalSemesters.coerceIn(1L, 16L),
                "degreeType" to course.degreeType.ifBlank { "UG" }.take(40),
                "credits" to course.credits.coerceIn(0L, 400L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(ref, payload)
                logActivityInBatch(batch, uid, "CREATE", "COURSE", course.name, actorName, "Added course ${course.code}")
            } else {
                batch.update(ref, payload)
            }
            batch.commit().await()
        }

    suspend fun deleteCourse(course: Course): Result<Unit> =
        runWrite(OperationType.DELETE, "courses/${course.id}") { uid ->
            userDoc(uid).collection("courses").document(course.id).delete().await()
        }

    // --- SUBJECTS ---
    suspend fun saveSubject(subject: Subject, existingId: String? = null): Result<Unit> =
        runWrite(if (existingId == null) OperationType.CREATE else OperationType.UPDATE, "subjects") { uid ->
            require(subject.code.isNotBlank() && subject.name.isNotBlank()) { "Subject code and name are required." }
            val ref = if (existingId.isNullOrBlank()) userDoc(uid).collection("subjects").document()
            else userDoc(uid).collection("subjects").document(existingId)
            val payload = linkedMapOf<String, Any>(
                "code" to subject.code.trim().uppercase().take(24),
                "name" to subject.name.trim().take(140),
                "departmentCode" to subject.departmentCode.trim().uppercase().ifBlank { "IT" }.take(20),
                "courseCode" to subject.courseCode.trim().uppercase().ifBlank { "BTECH-IT" }.take(24),
                "semester" to subject.semester.coerceIn(1L, 16L),
                "credits" to subject.credits.coerceIn(1L, 20L),
                "subjectType" to subject.parsedType.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
        }

    suspend fun deleteSubject(subject: Subject): Result<Unit> =
        runWrite(OperationType.DELETE, "subjects/${subject.id}") { uid ->
            userDoc(uid).collection("subjects").document(subject.id).delete().await()
        }

    // --- FACULTY ---
    suspend fun saveFaculty(faculty: Faculty, existingId: String? = null, actorName: String = "Administrator"): Result<Unit> =
        runWrite(if (existingId == null) OperationType.CREATE else OperationType.UPDATE, "faculty") { uid ->
            require(faculty.facultyCode.isNotBlank() && faculty.fullName.isNotBlank()) { "Faculty ID and name are required." }
            require(AcademicCalculator.isValidEmail(faculty.email)) { "Enter a valid faculty email." }
            val batch = db.batch()
            val ref = if (existingId.isNullOrBlank()) userDoc(uid).collection("faculty").document()
            else userDoc(uid).collection("faculty").document(existingId)
            val payload = linkedMapOf<String, Any>(
                "facultyCode" to faculty.facultyCode.trim().uppercase().take(40),
                "fullName" to faculty.fullName.trim().take(120),
                "email" to faculty.email.trim().lowercase().take(160),
                "phone" to faculty.phone.trim().take(30),
                "designation" to faculty.designation.trim().ifBlank { "Assistant Professor" }.take(100),
                "departmentCode" to faculty.departmentCode.trim().uppercase().ifBlank { "IT" }.take(20),
                "specialization" to faculty.specialization.trim().take(200),
                "assignedSubjects" to faculty.assignedSubjects.trim().take(300),
                "qualification" to faculty.qualification.trim().take(120),
                "joiningDate" to faculty.joiningDate.trim().ifBlank { "2020-07-01" }.take(30),
                "status" to faculty.parsedStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(ref, payload)
                logActivityInBatch(batch, uid, "CREATE", "FACULTY", faculty.fullName, actorName, "Added faculty ${faculty.facultyCode} (${faculty.departmentCode})")
            } else {
                batch.update(ref, payload)
                logActivityInBatch(batch, uid, "UPDATE", "FACULTY", faculty.fullName, actorName, "Updated faculty ${faculty.facultyCode}")
            }
            batch.commit().await()
        }

    suspend fun deleteFaculty(faculty: Faculty, actorName: String = "Administrator"): Result<Unit> =
        runWrite(OperationType.DELETE, "faculty/${faculty.id}") { uid ->
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("faculty").document(faculty.id))
            logActivityInBatch(batch, uid, "DELETE", "FACULTY", faculty.fullName, actorName, "Removed faculty ${faculty.facultyCode}")
            batch.commit().await()
        }

    // --- ATTENDANCE ---
    suspend fun saveAttendanceBatch(
        records: List<AttendanceRecord>,
        actorName: String = "Administrator"
    ): Result<Unit> = runWrite(OperationType.WRITE, "attendance") { uid ->
        require(records.isNotEmpty()) { "No attendance records to save." }
        val batch = db.batch()
        val col = userDoc(uid).collection("attendance")
        records.forEach { r ->
            val trimmedDate = r.date.trim()
            require(trimmedDate.length >= 4) { "Enter a valid attendance date (YYYY-MM-DD)." }
            val docId = "${r.studentCode}_${r.subjectCode}_$trimmedDate".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val ref = col.document(docId)
            val payload = linkedMapOf<String, Any>(
                "studentId" to r.studentId.ifBlank { r.studentCode }.take(128),
                "studentCode" to r.studentCode.take(40),
                "studentName" to r.studentName.take(120),
                "departmentCode" to r.departmentCode.take(20),
                "subjectCode" to r.subjectCode.take(24),
                "date" to trimmedDate.take(20),
                "monthKey" to trimmedDate.take(7).ifBlank { "2026-12" },
                "status" to r.parsedStatus.name,
                "remarks" to r.remarks.take(300),
                "markedBy" to actorName.ifBlank { "Administrator" }.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(ref, payload)
        }
        val first = records.first()
        logActivityInBatch(batch, uid, "ATTENDANCE", "ATTENDANCE", "${first.subjectCode} (${first.date})", actorName, "Marked attendance for ${records.size} students")
        batch.commit().await()
    }

    suspend fun deleteAttendance(record: AttendanceRecord): Result<Unit> =
        runWrite(OperationType.DELETE, "attendance/${record.id}") { uid ->
            userDoc(uid).collection("attendance").document(record.id).delete().await()
        }

    // --- EXAMINATIONS ---
    suspend fun saveExamination(exam: Examination, existingId: String? = null, actorName: String = "Administrator"): Result<Unit> =
        runWrite(if (existingId == null) OperationType.CREATE else OperationType.UPDATE, "examinations") { uid ->
            require(exam.title.isNotBlank()) { "Examination title is required." }
            require(exam.maxMarks in 1L..1000L) { "Max marks must be 1–1000." }
            require(exam.passMarks in 0L..exam.maxMarks) { "Pass marks cannot exceed max marks." }
            val batch = db.batch()
            val ref = if (existingId.isNullOrBlank()) userDoc(uid).collection("examinations").document()
            else userDoc(uid).collection("examinations").document(existingId)
            val payload = linkedMapOf<String, Any>(
                "title" to exam.title.trim().take(140),
                "courseCode" to exam.courseCode.trim().uppercase().ifBlank { "BTECH-IT" }.take(24),
                "departmentCode" to exam.departmentCode.trim().uppercase().ifBlank { "IT" }.take(20),
                "semester" to exam.semester.coerceIn(1L, 16L),
                "subjectCode" to exam.subjectCode.trim().uppercase().ifBlank { "IT-501" }.take(24),
                "examDate" to exam.examDate.trim().ifBlank { "2026-12-28" }.take(20),
                "maxMarks" to exam.maxMarks,
                "passMarks" to exam.passMarks,
                "examType" to exam.parsedType.name,
                "status" to exam.parsedStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(ref, payload)
                logActivityInBatch(batch, uid, "CREATE", "EXAM", exam.title, actorName, "Scheduled ${exam.examType} for ${exam.subjectCode}")
            } else {
                batch.update(ref, payload)
            }
            batch.commit().await()
        }

    suspend fun deleteExamination(exam: Examination): Result<Unit> =
        runWrite(OperationType.DELETE, "examinations/${exam.id}") { uid ->
            userDoc(uid).collection("examinations").document(exam.id).delete().await()
        }

    // --- MARKS ---
    suspend fun saveMark(mark: MarkRecord, passMarks: Long = (mark.maxMarks * 0.4).toLong(), actorName: String = "Administrator"): Result<Unit> =
        runWrite(OperationType.WRITE, "marks") { uid ->
            require(mark.marksObtained in 0.0..mark.maxMarks.toDouble()) { "Marks must be between 0 and ${mark.maxMarks}." }
            val result = AcademicCalculator.computeGrade(mark.marksObtained, mark.maxMarks, passMarks)
            val docId = "${mark.examId}_${mark.studentCode}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val ref = userDoc(uid).collection("marks").document(docId)
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "examId" to mark.examId.take(128),
                    "examTitle" to mark.examTitle.take(140),
                    "studentId" to mark.studentId.ifBlank { mark.studentCode }.take(128),
                    "studentCode" to mark.studentCode.take(40),
                    "studentName" to mark.studentName.take(120),
                    "departmentCode" to mark.departmentCode.take(20),
                    "subjectCode" to mark.subjectCode.take(24),
                    "marksObtained" to mark.marksObtained,
                    "maxMarks" to mark.maxMarks,
                    "grade" to result.grade,
                    "gradePoint" to result.gradePoint,
                    "passed" to result.passed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            logActivityInBatch(batch, uid, "MARKS", "MARKS", "${mark.studentName} (${mark.subjectCode})", actorName, "Scored ${mark.marksObtained}/${mark.maxMarks} • Grade ${result.grade}")
            batch.commit().await()
        }

    suspend fun deleteMark(mark: MarkRecord): Result<Unit> =
        runWrite(OperationType.DELETE, "marks/${mark.id}") { uid ->
            userDoc(uid).collection("marks").document(mark.id).delete().await()
        }

    // --- NOTIFICATIONS ---
    suspend fun markNotificationRead(notification: AppNotification): Result<Unit> =
        runWrite(OperationType.UPDATE, "notifications/${notification.id}") { uid ->
            userDoc(uid).collection("notifications").document(notification.id).update(
                mapOf("unread" to false, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun markAllNotificationsRead(items: List<AppNotification>): Result<Unit> =
        runWrite(OperationType.UPDATE, "notifications") { uid ->
            val unread = items.filter { it.unread && it.id.isNotBlank() }
            if (unread.isEmpty()) return@runWrite
            val batch = db.batch()
            unread.forEach { n ->
                batch.update(
                    userDoc(uid).collection("notifications").document(n.id),
                    mapOf("unread" to false, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }

    // --- SEED HIT SAMPLE CAMPUS DATA ---
    suspend fun seedHitSampleCampusData(actorName: String = "Subham Ranjan Basak"): Result<Unit> =
        runWrite(OperationType.WRITE, "seed") { uid ->
            val root = userDoc(uid)
            val batch = db.batch()

            fun put(col: String, id: String, data: Map<String, Any>) {
                val full = LinkedHashMap<String, Any>(data)
                full["createdAt"] = FieldValue.serverTimestamp()
                full["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(root.collection(col).document(id), full)
            }

            // Departments (Haldia Institute of Technology)
            val depts = listOf(
                Triple("dept_it", "IT", Triple("Information Technology", "Dr. A. K. Banerjee", 180L)) to 1998L,
                Triple("dept_cse", "CSE", Triple("Computer Science & Engg.", "Dr. S. Mukherjee", 240L)) to 1996L,
                Triple("dept_ece", "ECE", Triple("Electronics & Comm. Engg.", "Dr. R. Dasgupta", 180L)) to 1998L,
                Triple("dept_me", "ME", Triple("Mechanical Engineering", "Dr. P. Sen", 120L)) to 1996L,
                Triple("dept_ce", "CE", Triple("Chemical Engineering", "Dr. M. Ghosh", 120L)) to 1996L
            )
            depts.forEach { (item, year) ->
                val (id, code, rest) = item
                val (name, hod, cap) = rest
                put("departments", id, mapOf(
                    "code" to code, "name" to name, "hodName" to hod,
                    "description" to "Haldia Institute of Technology — $name",
                    "studentCapacity" to cap, "establishedYear" to year
                ))
            }

            // Courses
            data class SeedCourse(val id: String, val code: String, val name: String, val dept: String, val yrs: Long, val sems: Long, val credits: Long)
            listOf(
                SeedCourse("crs_it", "BTECH-IT", "B.Tech Information Technology", "IT", 4L, 8L, 160L),
                SeedCourse("crs_cse", "BTECH-CSE", "B.Tech Computer Science", "CSE", 4L, 8L, 160L),
                SeedCourse("crs_ece", "BTECH-ECE", "B.Tech Electronics & Comm.", "ECE", 4L, 8L, 160L),
                SeedCourse("crs_me", "BTECH-ME", "B.Tech Mechanical Engg.", "ME", 4L, 8L, 160L),
                SeedCourse("crs_ce", "BTECH-CE", "B.Tech Chemical Engg.", "CE", 4L, 8L, 160L)
            ).forEach { c ->
                put("courses", c.id, mapOf(
                    "code" to c.code, "name" to c.name, "departmentCode" to c.dept,
                    "durationYears" to c.yrs, "totalSemesters" to c.sems,
                    "degreeType" to "UG", "credits" to c.credits
                ))
            }

            // Subjects
            data class SeedSub(val id: String, val code: String, val name: String, val dept: String, val crs: String, val sem: Long, val credits: Long, val type: String)
            listOf(
                SeedSub("sub_it501", "IT-501", "Database Management Systems", "IT", "BTECH-IT", 5L, 4L, "CORE"),
                SeedSub("sub_it502", "IT-502", "Object Oriented Java", "IT", "BTECH-IT", 5L, 4L, "CORE"),
                SeedSub("sub_it503", "IT-503", "Computer Networks", "IT", "BTECH-IT", 5L, 3L, "CORE"),
                SeedSub("sub_it504", "IT-591", "DBMS & JDBC Lab", "IT", "BTECH-IT", 5L, 2L, "LAB"),
                SeedSub("sub_cse501", "CS-501", "Operating Systems", "CSE", "BTECH-CSE", 5L, 4L, "CORE"),
                SeedSub("sub_cse502", "CS-502", "Algorithms & Complexity", "CSE", "BTECH-CSE", 5L, 4L, "CORE"),
                SeedSub("sub_ece501", "EC-501", "Digital Signal Processing", "ECE", "BTECH-ECE", 5L, 4L, "CORE"),
                SeedSub("sub_me501", "ME-501", "Thermodynamics", "ME", "BTECH-ME", 5L, 4L, "CORE")
            ).forEach { s ->
                put("subjects", s.id, mapOf(
                    "code" to s.code, "name" to s.name, "departmentCode" to s.dept,
                    "courseCode" to s.crs, "semester" to s.sem, "credits" to s.credits, "subjectType" to s.type
                ))
            }

            // Faculty
            listOf(
                arrayOf("fac_01", "FAC-IT-101", "Dr. A. K. Banerjee", "ak.banerjee@hit.edu.in", "9830011223", "Professor & HOD", "IT", "Distributed Systems", "IT-503", "Ph.D. (IIT Kharagpur)", "2010-07-15", "ACTIVE"),
                arrayOf("fac_02", "FAC-IT-102", "Prof. S. Chatterjee", "s.chatterjee@hit.edu.in", "9830022334", "Associate Professor", "IT", "Java, JDBC & RDBMS", "IT-501, IT-502, IT-591", "Ph.D. (JU)", "2015-08-01", "ACTIVE"),
                arrayOf("fac_03", "FAC-CS-201", "Dr. S. Mukherjee", "s.mukherjee@hit.edu.in", "9830033445", "Professor & HOD", "CSE", "OS & Compilers", "CS-501", "Ph.D. (ISI Kolkata)", "2012-01-10", "ACTIVE"),
                arrayOf("fac_04", "FAC-CS-202", "Prof. R. Saha", "r.saha@hit.edu.in", "9830044556", "Assistant Professor", "CSE", "Algorithms & AI", "CS-502", "M.Tech (NIT Durgapur)", "2019-07-05", "ACTIVE"),
                arrayOf("fac_05", "FAC-EC-301", "Dr. R. Dasgupta", "r.dasgupta@hit.edu.in", "9830055667", "Professor & HOD", "ECE", "Signal Processing", "EC-501", "Ph.D. (IIT Roorkee)", "2011-06-20", "ACTIVE"),
                arrayOf("fac_06", "FAC-ME-401", "Dr. P. Sen", "p.sen@hit.edu.in", "9830066778", "Professor & HOD", "ME", "Thermal Engineering", "ME-501", "Ph.D. (BESU)", "2013-02-11", "ON_LEAVE")
            ).forEach { f ->
                put("faculty", f[0] as String, mapOf(
                    "facultyCode" to f[1], "fullName" to f[2], "email" to f[3], "phone" to f[4],
                    "designation" to f[5], "departmentCode" to f[6], "specialization" to f[7],
                    "assignedSubjects" to f[8], "qualification" to f[9], "joiningDate" to f[10], "status" to f[11]
                ))
            }

            // Students (12 comprehensive records spanning 5 departments and multiple enrollment months)
            data class SeedStu(
                val id: String, val code: String, val name: String, val email: String,
                val phone: String, val gender: String, val dept: String, val course: String,
                val sem: Long, val reg: String, val enrolled: String, val status: String, val gpa: Double
            )
            val students = listOf(
                SeedStu("stu_01", "HIT-IT-2201", "Subham Ranjan Basak", "subham.basak@hit.edu.in", "9874512001", "Male", "IT", "BTECH-IT", 6L, "22101104001", "2026-08-12", "ACTIVE", 9.1),
                SeedStu("stu_02", "HIT-IT-2202", "Ananya Chakraborty", "ananya.c@hit.edu.in", "9874512002", "Female", "IT", "BTECH-IT", 6L, "22101104002", "2026-08-14", "ACTIVE", 8.8),
                SeedStu("stu_03", "HIT-IT-2203", "Rohan Mondal", "rohan.mondal@hit.edu.in", "9874512003", "Male", "IT", "BTECH-IT", 5L, "22101104003", "2026-09-03", "ACTIVE", 8.2),
                SeedStu("stu_04", "HIT-IT-2204", "Sneha Dutta", "sneha.dutta@hit.edu.in", "9874512004", "Female", "IT", "BTECH-IT", 5L, "22101104004", "2026-09-10", "ACTIVE", 9.3),
                SeedStu("stu_05", "HIT-CS-2201", "Arjun Sengupta", "arjun.s@hit.edu.in", "9874512005", "Male", "CSE", "BTECH-CSE", 6L, "22101101001", "2026-09-18", "ACTIVE", 8.6),
                SeedStu("stu_06", "HIT-CS-2202", "Priya Roy", "priya.roy@hit.edu.in", "9874512006", "Female", "CSE", "BTECH-CSE", 5L, "22101101002", "2026-10-04", "ACTIVE", 9.0),
                SeedStu("stu_07", "HIT-CS-2203", "Sourav Ghosh", "sourav.g@hit.edu.in", "9874512007", "Male", "CSE", "BTECH-CSE", 4L, "22101101003", "2026-10-12", "INACTIVE", 7.1),
                SeedStu("stu_08", "HIT-EC-2201", "Ishita Paul", "ishita.paul@hit.edu.in", "9874512008", "Female", "ECE", "BTECH-ECE", 6L, "22101103001", "2026-10-21", "ACTIVE", 8.5),
                SeedStu("stu_09", "HIT-EC-2202", "Debjyoti Das", "debjyoti.d@hit.edu.in", "9874512009", "Male", "ECE", "BTECH-ECE", 5L, "22101103002", "2026-11-05", "ACTIVE", 7.9),
                SeedStu("stu_10", "HIT-ME-2201", "Karan Verma", "karan.v@hit.edu.in", "9874512010", "Male", "ME", "BTECH-ME", 6L, "22101105001", "2026-11-16", "GRADUATED", 8.4),
                SeedStu("stu_11", "HIT-ME-2202", "Tanvi Nair", "tanvi.nair@hit.edu.in", "9874512011", "Female", "ME", "BTECH-ME", 4L, "22101105002", "2026-12-02", "ACTIVE", 8.1),
                SeedStu("stu_12", "HIT-CE-2201", "Vikram Banerjee", "vikram.b@hit.edu.in", "9874512012", "Male", "CE", "BTECH-CE", 5L, "22101106001", "2026-12-10", "INACTIVE", 7.4)
            )
            students.forEach { st ->
                put("students", st.id, mapOf(
                    "studentCode" to st.code, "fullName" to st.name, "email" to st.email,
                    "phone" to st.phone, "dateOfBirth" to "2003-05-14", "gender" to st.gender,
                    "address" to "ICARE Complex, Haldia, West Bengal 721657",
                    "departmentCode" to st.dept, "courseCode" to st.course,
                    "academicYear" to "2024-25", "semester" to st.sem,
                    "registrationNumber" to st.reg, "enrollmentDate" to st.enrolled,
                    "status" to st.status, "gpa" to st.gpa
                ))
            }

            // Attendance records spanning Aug–Dec 2026
            val dates = listOf(
                "2026-08-20" to "2026-08",
                "2026-09-18" to "2026-09",
                "2026-10-15" to "2026-10",
                "2026-11-19" to "2026-11",
                "2026-12-22" to "2026-12"
            )
            dates.forEachIndexed { dIdx, (date, month) ->
                students.take(8).forEachIndexed { sIdx, st ->
                    val status = when {
                        (dIdx + sIdx) % 9 == 0 -> "ABSENT"
                        (dIdx + sIdx) % 7 == 0 -> "LATE"
                        (dIdx + sIdx) % 13 == 0 -> "EXCUSED"
                        else -> "PRESENT"
                    }
                    put("attendance", "att_${dIdx}_${sIdx}", mapOf(
                        "studentId" to st.id, "studentCode" to st.code, "studentName" to st.name,
                        "departmentCode" to st.dept, "subjectCode" to if (st.dept == "CSE") "CS-501" else "IT-501",
                        "date" to date, "monthKey" to month, "status" to status,
                        "remarks" to if (status == "PRESENT") "Attended" else "Logged by faculty",
                        "markedBy" to "Prof. S. Chatterjee"
                    ))
                }
            }

            // Examinations
            put("examinations", "exam_01", mapOf(
                "title" to "DBMS Mid-Semester Exam", "courseCode" to "BTECH-IT", "departmentCode" to "IT",
                "semester" to 5L, "subjectCode" to "IT-501", "examDate" to "2026-12-28",
                "maxMarks" to 100L, "passMarks" to 40L, "examType" to "MID_SEM", "status" to "UPCOMING"
            ))
            put("examinations", "exam_02", mapOf(
                "title" to "Object Oriented Java Practical", "courseCode" to "BTECH-IT", "departmentCode" to "IT",
                "semester" to 5L, "subjectCode" to "IT-502", "examDate" to "2026-12-15",
                "maxMarks" to 100L, "passMarks" to 40L, "examType" to "PRACTICAL", "status" to "COMPLETED"
            ))
            put("examinations", "exam_03", mapOf(
                "title" to "Operating Systems End-Sem", "courseCode" to "BTECH-CSE", "departmentCode" to "CSE",
                "semester" to 5L, "subjectCode" to "CS-501", "examDate" to "2027-01-06",
                "maxMarks" to 100L, "passMarks" to 40L, "examType" to "END_SEM", "status" to "UPCOMING"
            ))
            put("examinations", "exam_04", mapOf(
                "title" to "DSP Quiz Assessment", "courseCode" to "BTECH-ECE", "departmentCode" to "ECE",
                "semester" to 5L, "subjectCode" to "EC-501", "examDate" to "2026-12-18",
                "maxMarks" to 50L, "passMarks" to 20L, "examType" to "QUIZ", "status" to "COMPLETED"
            ))

            // Marks
            listOf(
                Triple("mark_01", students[0], 92.0),
                Triple("mark_02", students[1], 86.0),
                Triple("mark_03", students[2], 78.0),
                Triple("mark_04", students[3], 95.0),
                Triple("mark_05", students[4], 84.0),
                Triple("mark_06", students[5], 89.0),
                Triple("mark_07", students[7], 81.0),
                Triple("mark_08", students[8], 72.0)
            ).forEach { (id, st, score) ->
                val gr = AcademicCalculator.computeGrade(score, 100L, 40L)
                put("marks", id, mapOf(
                    "examId" to "exam_02", "examTitle" to "Object Oriented Java Practical",
                    "studentId" to st.id, "studentCode" to st.code, "studentName" to st.name,
                    "departmentCode" to st.dept, "subjectCode" to "IT-502",
                    "marksObtained" to score, "maxMarks" to 100L,
                    "grade" to gr.grade, "gradePoint" to gr.gradePoint, "passed" to gr.passed
                ))
            }

            // Notifications
            put("notifications", "notif_01", mapOf(
                "title" to "Mid-Semester Schedule Live",
                "message" to "DBMS Mid-Semester examination for IT-501 is scheduled for Dec 28, 2026.",
                "category" to "EXAM", "unread" to true
            ))
            put("notifications", "notif_02", mapOf(
                "title" to "Attendance Compliance Alert",
                "message" to "Please review students below 75% attendance before semester lock.",
                "category" to "ATTENDANCE", "unread" to true
            ))
            put("notifications", "notif_03", mapOf(
                "title" to "HIT Campus Workspace Ready",
                "message" to "Haldia Institute of Technology sample data initialized in Cloud Firestore.",
                "category" to "SYSTEM", "unread" to false
            ))

            logActivityInBatch(
                batch, uid, "SEED", "SYSTEM", "HIT Campus Dataset", actorName,
                "Loaded 5 departments, 5 courses, 8 subjects, 6 faculty, 12 students & attendance logs"
            )
            batch.commit().await()
        }
}
