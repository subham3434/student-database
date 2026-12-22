package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLog
import com.example.data.AppNotification
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.CampusRepository
import com.example.data.Course
import com.example.data.Department
import com.example.data.Examination
import com.example.data.Faculty
import com.example.data.MarkRecord
import com.example.data.Student
import com.example.data.StudentStatus
import com.example.data.Subject
import com.example.data.UserProfile
import com.example.data.WorkspaceMode
import com.example.data.userFriendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val totalStudents: Int = 0,
    val activeStudents: Int = 0,
    val inactiveStudents: Int = 0,
    val totalFaculty: Int = 0,
    val totalDepartments: Int = 0,
    val avgAttendancePct: Float = 0f,
    val avgGpa: Double = 0.0,
    val unreadNotifications: Int = 0,
    val monthlyEnrollment: List<Pair<String, Int>> = emptyList(),
    val departmentDistribution: List<Pair<String, Int>> = emptyList(),
    val attendanceTrend: List<Pair<String, Float>> = emptyList(),
    val departmentPerformance: List<Pair<String, Double>> = emptyList()
)

data class CampusUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val profile: UserProfile? = null,
    val departments: List<Department> = emptyList(),
    val courses: List<Course> = emptyList(),
    val subjects: List<Subject> = emptyList(),
    val students: List<Student> = emptyList(),
    val faculty: List<Faculty> = emptyList(),
    val attendance: List<AttendanceRecord> = emptyList(),
    val examinations: List<Examination> = emptyList(),
    val marks: List<MarkRecord> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val activityLogs: List<ActivityLog> = emptyList(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val isSeeding: Boolean = false
)

sealed interface UiEvent {
    data class Snackbar(val message: String, val isError: Boolean = false) : UiEvent
}

private fun <T> Flow<T>.catchFirestore(onError: (String) -> Unit, fallback: T): Flow<T> =
    this.catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        onError(userFriendlyFirestoreMessage(fsError ?: error, "Failed to sync data from Firestore."))
        emit(fallback)
    }

class CampusViewModel(
    private val repository: CampusRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding = _isSeeding.asStateFlow()

    private val _streamError = MutableStateFlow<String?>(null)

    private val profileFlow = repository.observeProfile(currentUserId)
        .catchFirestore({ _streamError.value = it }, null)
    private val departmentsFlow = repository.observeDepartments(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val coursesFlow = repository.observeCourses(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val subjectsFlow = repository.observeSubjects(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val studentsFlow = repository.observeStudents(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val facultyFlow = repository.observeFaculty(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val attendanceFlow = repository.observeAttendance(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val examsFlow = repository.observeExaminations(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val marksFlow = repository.observeMarks(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val notificationsFlow = repository.observeNotifications(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())
    private val activityLogsFlow = repository.observeActivityLogs(currentUserId)
        .catchFirestore({ _streamError.value = it }, emptyList())

    private val academicsFlow = combine(
        departmentsFlow, coursesFlow, subjectsFlow, examsFlow, marksFlow
    ) { depts, courses, subs, exams, marks ->
        AcademicBundle(depts, courses, subs, exams, marks)
    }

    private val peopleFlow = combine(
        studentsFlow, facultyFlow, attendanceFlow, notificationsFlow, activityLogsFlow
    ) { students, faculty, attendance, notifications, logs ->
        PeopleBundle(students, faculty, attendance, notifications, logs)
    }

    val uiState: StateFlow<CampusUiState> = combine(
        profileFlow, academicsFlow, peopleFlow, _streamError, _isSeeding
    ) { profile, acad, people, error, seeding ->
        val metrics = computeMetrics(
            students = people.students,
            faculty = people.faculty,
            departments = acad.departments,
            attendance = people.attendance,
            notifications = people.notifications
        )
        CampusUiState(
            isLoading = false,
            errorMessage = error,
            profile = profile,
            departments = acad.departments.sortedBy { it.code },
            courses = acad.courses.sortedBy { it.code },
            subjects = acad.subjects.sortedBy { it.code },
            students = people.students.sortedByDescending { it.createdAt?.seconds ?: 0L },
            faculty = people.faculty.sortedBy { it.fullName },
            attendance = people.attendance.sortedByDescending { it.date },
            examinations = acad.examinations.sortedBy { it.examDate },
            marks = acad.marks.sortedByDescending { it.updatedAt?.seconds ?: 0L },
            notifications = people.notifications.sortedByDescending { it.createdAt?.seconds ?: 0L },
            activityLogs = people.activityLogs.sortedByDescending { it.createdAt?.seconds ?: 0L },
            metrics = metrics,
            isSeeding = seeding
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CampusUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = userDisplayName.ifBlank { "Subham Ranjan Basak" },
                email = userEmail
            )
        }
    }

    private fun actorName(): String = uiState.value.profile?.displayName?.ifBlank { userDisplayName } ?: "Administrator"

    private fun emitResult(result: Result<Unit>, successMessage: String) {
        result.onSuccess {
            _events.tryEmit(UiEvent.Snackbar(successMessage, isError = false))
        }.onFailure { err ->
            _events.tryEmit(UiEvent.Snackbar(userFriendlyFirestoreMessage(err), isError = true))
        }
    }

    fun seedSampleCampusData() {
        if (_isSeeding.value) return
        viewModelScope.launch {
            _isSeeding.value = true
            val res = repository.seedHitSampleCampusData(actorName())
            _isSeeding.value = false
            emitResult(res, "Haldia Institute of Technology workspace loaded into Firestore.")
        }
    }

    // --- STUDENT ACTIONS ---
    fun saveStudent(student: Student, existingId: String? = null) {
        val duplicate = uiState.value.students.any {
            it.studentCode.equals(student.studentCode.trim(), ignoreCase = true) && it.id != existingId
        }
        if (duplicate) {
            _events.tryEmit(UiEvent.Snackbar("Duplicate Student ID '${student.studentCode}' already exists.", isError = true))
            return
        }
        viewModelScope.launch {
            val res = repository.saveStudent(student, existingId, actorName())
            emitResult(res, if (existingId == null) "Student enrolled successfully." else "Student updated successfully.")
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch {
            emitResult(repository.deleteStudent(student, actorName()), "Removed ${student.fullName}.")
        }
    }

    fun deleteStudentsBulk(students: List<Student>) {
        viewModelScope.launch {
            emitResult(repository.deleteStudentsBulk(students, actorName()), "Deleted ${students.size} students.")
        }
    }

    // --- ACADEMIC ACTIONS ---
    fun saveDepartment(dept: Department, existingId: String? = null) {
        viewModelScope.launch {
            emitResult(repository.saveDepartment(dept, existingId, actorName()), "Department saved.")
        }
    }

    fun deleteDepartment(dept: Department) {
        viewModelScope.launch {
            emitResult(repository.deleteDepartment(dept, actorName()), "Department deleted.")
        }
    }

    fun saveCourse(course: Course, existingId: String? = null) {
        viewModelScope.launch {
            emitResult(repository.saveCourse(course, existingId, actorName()), "Course saved.")
        }
    }

    fun deleteCourse(course: Course) {
        viewModelScope.launch {
            emitResult(repository.deleteCourse(course), "Course deleted.")
        }
    }

    fun saveSubject(subject: Subject, existingId: String? = null) {
        viewModelScope.launch {
            emitResult(repository.saveSubject(subject, existingId), "Subject saved.")
        }
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch {
            emitResult(repository.deleteSubject(subject), "Subject deleted.")
        }
    }

    fun saveExamination(exam: Examination, existingId: String? = null) {
        viewModelScope.launch {
            emitResult(repository.saveExamination(exam, existingId, actorName()), "Examination saved.")
        }
    }

    fun deleteExamination(exam: Examination) {
        viewModelScope.launch {
            emitResult(repository.deleteExamination(exam), "Examination deleted.")
        }
    }

    fun saveMark(mark: MarkRecord, passMarks: Long) {
        viewModelScope.launch {
            emitResult(repository.saveMark(mark, passMarks, actorName()), "Marks & grade recorded.")
        }
    }

    fun deleteMark(mark: MarkRecord) {
        viewModelScope.launch {
            emitResult(repository.deleteMark(mark), "Mark record deleted.")
        }
    }

    // --- FACULTY ACTIONS ---
    fun saveFaculty(faculty: Faculty, existingId: String? = null) {
        viewModelScope.launch {
            emitResult(repository.saveFaculty(faculty, existingId, actorName()), "Faculty profile saved.")
        }
    }

    fun deleteFaculty(faculty: Faculty) {
        viewModelScope.launch {
            emitResult(repository.deleteFaculty(faculty, actorName()), "Faculty removed.")
        }
    }

    // --- ATTENDANCE ACTIONS ---
    fun saveAttendanceBatch(records: List<AttendanceRecord>) {
        viewModelScope.launch {
            emitResult(repository.saveAttendanceBatch(records, actorName()), "Saved attendance for ${records.size} students.")
        }
    }

    fun deleteAttendance(record: AttendanceRecord) {
        viewModelScope.launch {
            emitResult(repository.deleteAttendance(record), "Attendance record deleted.")
        }
    }

    // --- NOTIFICATIONS ---
    fun markNotificationRead(item: AppNotification) {
        viewModelScope.launch {
            repository.markNotificationRead(item)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            emitResult(repository.markAllNotificationsRead(uiState.value.notifications), "All notifications marked read.")
        }
    }

    // --- PROFILE & ROLE SETTINGS ---
    fun updateProfile(
        displayName: String,
        institution: String,
        department: String,
        workspaceMode: WorkspaceMode,
        emailNotifications: Boolean,
        attendanceAlerts: Boolean,
        examReminders: Boolean,
        reducedMotion: Boolean,
        sidebarCollapsed: Boolean
    ) {
        viewModelScope.launch {
            emitResult(
                repository.updateProfile(
                    displayName = displayName,
                    institution = institution,
                    department = department,
                    workspaceMode = workspaceMode,
                    emailNotifications = emailNotifications,
                    attendanceAlerts = attendanceAlerts,
                    examReminders = examReminders,
                    reducedMotion = reducedMotion,
                    sidebarCollapsed = sidebarCollapsed
                ),
                "Profile & workspace preferences saved."
            )
        }
    }

    fun switchWorkspaceMode(mode: WorkspaceMode) {
        val p = uiState.value.profile ?: return
        updateProfile(
            displayName = p.displayName.ifBlank { userDisplayName },
            institution = p.institution.ifBlank { "Haldia Institute of Technology" },
            department = p.department,
            workspaceMode = mode,
            emailNotifications = p.emailNotifications,
            attendanceAlerts = p.attendanceAlerts,
            examReminders = p.examReminders,
            reducedMotion = p.reducedMotion,
            sidebarCollapsed = p.sidebarCollapsed
        )
    }

    // --- CSV REPORT EXPORTERS ---
    fun buildStudentsCsv(subset: List<Student> = uiState.value.students): String = buildString {
        appendLine("StudentID,FullName,Email,Phone,Department,Course,AcademicYear,Semester,RegNo,EnrollmentDate,Status,GPA")
        subset.forEach { s ->
            appendLine(
                listOf(
                    s.studentCode, s.fullName, s.email, s.phone, s.departmentCode,
                    s.courseCode, s.academicYear, s.semester.toString(),
                    s.registrationNumber, s.enrollmentDate, s.status, String.format(Locale.US, "%.2f", s.gpa)
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    fun buildAttendanceCsv(): String = buildString {
        appendLine("Date,StudentID,StudentName,Department,Subject,Status,Remarks,MarkedBy")
        uiState.value.attendance.forEach { a ->
            appendLine(
                listOf(
                    a.date, a.studentCode, a.studentName, a.departmentCode,
                    a.subjectCode, a.status, a.remarks, a.markedBy
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    fun buildAcademicCsv(): String = buildString {
        appendLine("ExamTitle,Subject,StudentID,StudentName,Department,Marks,MaxMarks,Grade,GradePoint,Passed")
        uiState.value.marks.forEach { m ->
            appendLine(
                listOf(
                    m.examTitle, m.subjectCode, m.studentCode, m.studentName, m.departmentCode,
                    m.marksObtained.toString(), m.maxMarks.toString(), m.grade, m.gradePoint.toString(), m.passed.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    fun buildDepartmentsCsv(): String = buildString {
        appendLine("Code,Name,HOD,Capacity,EnrolledStudents,FacultyCount,EstablishedYear")
        val state = uiState.value
        state.departments.forEach { d ->
            val stuCount = state.students.count { it.departmentCode == d.code }
            val facCount = state.faculty.count { it.departmentCode == d.code }
            appendLine(
                listOf(
                    d.code, d.name, d.hodName, d.studentCapacity.toString(),
                    stuCount.toString(), facCount.toString(), d.establishedYear.toString()
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\"") || clean.contains("\n")) "\"$clean\"" else clean
    }

    companion object {
        fun computeMetrics(
            students: List<Student>,
            faculty: List<Faculty>,
            departments: List<Department>,
            attendance: List<AttendanceRecord>,
            notifications: List<AppNotification>
        ): DashboardMetrics {
            val active = students.count { it.parsedStatus == StudentStatus.ACTIVE }
            val inactive = students.count { it.parsedStatus == StudentStatus.INACTIVE || it.parsedStatus == StudentStatus.SUSPENDED }
            val presentEquivalent = attendance.count {
                it.parsedStatus == AttendanceStatus.PRESENT || it.parsedStatus == AttendanceStatus.LATE || it.parsedStatus == AttendanceStatus.EXCUSED
            }
            val avgAtt = if (attendance.isEmpty()) 0f else (presentEquivalent * 100f) / attendance.size
            val avgGpa = if (students.isEmpty()) 0.0 else students.map { it.gpa }.average()

            val monthLabels = mapOf(
                "01" to "Jan", "02" to "Feb", "03" to "Mar", "04" to "Apr",
                "05" to "May", "06" to "Jun", "07" to "Jul", "08" to "Aug",
                "09" to "Sep", "10" to "Oct", "11" to "Nov", "12" to "Dec"
            )
            val enrollmentByMonth = students
                .groupBy { it.enrollmentDate.take(7).ifBlank { "2026-12" } }
                .entries
                .sortedBy { it.key }
                .takeLast(6)
                .map { (ym, list) ->
                    val lbl = monthLabels[ym.takeLast(2)] ?: ym
                    lbl to list.size
                }

            val deptDist = students
                .groupBy { it.departmentCode.ifBlank { "N/A" } }
                .entries
                .sortedByDescending { it.value.size }
                .map { it.key to it.value.size }

            val attTrend = attendance
                .groupBy { it.monthKey.ifBlank { it.date.take(7) } }
                .entries
                .sortedBy { it.key }
                .takeLast(6)
                .map { (ym, list) ->
                    val ok = list.count {
                        it.parsedStatus == AttendanceStatus.PRESENT || it.parsedStatus == AttendanceStatus.LATE
                    }
                    val pct = if (list.isEmpty()) 0f else (ok * 100f) / list.size
                    val lbl = monthLabels[ym.takeLast(2)] ?: ym
                    lbl to pct
                }

            val deptPerf = students
                .groupBy { it.departmentCode.ifBlank { "N/A" } }
                .entries
                .sortedByDescending { (_, list) -> list.map { it.gpa }.average() }
                .map { (dept, list) -> dept to list.map { it.gpa }.average() }

            return DashboardMetrics(
                totalStudents = students.size,
                activeStudents = active,
                inactiveStudents = inactive,
                totalFaculty = faculty.size,
                totalDepartments = departments.size,
                avgAttendancePct = avgAtt,
                avgGpa = avgGpa,
                unreadNotifications = notifications.count { it.unread },
                monthlyEnrollment = enrollmentByMonth,
                departmentDistribution = deptDist,
                attendanceTrend = attTrend,
                departmentPerformance = deptPerf
            )
        }
    }

    private data class AcademicBundle(
        val departments: List<Department>,
        val courses: List<Course>,
        val subjects: List<Subject>,
        val examinations: List<Examination>,
        val marks: List<MarkRecord>
    )

    private data class PeopleBundle(
        val students: List<Student>,
        val faculty: List<Faculty>,
        val attendance: List<AttendanceRecord>,
        val notifications: List<AppNotification>,
        val activityLogs: List<ActivityLog>
    )
}
