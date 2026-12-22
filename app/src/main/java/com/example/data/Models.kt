package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WorkspaceMode(val label: String, val description: String) {
    ADMIN("Administrator", "Full access to students, faculty, academics, attendance, reports & settings."),
    FACULTY("Faculty", "Manage assigned students, mark attendance, schedule exams & enter marks."),
    STUDENT("Student", "Read-only academic profile, attendance overview & published exam results.")
}

enum class StudentStatus(val label: String) {
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    GRADUATED("Graduated"),
    SUSPENDED("Suspended")
}

enum class FacultyStatus(val label: String) {
    ACTIVE("Active"),
    ON_LEAVE("On Leave"),
    INACTIVE("Inactive")
}

enum class AttendanceStatus(val label: String, val shortCode: String) {
    PRESENT("Present", "P"),
    ABSENT("Absent", "A"),
    LATE("Late", "L"),
    EXCUSED("Excused", "E")
}

enum class SubjectType(val label: String) {
    CORE("Core"),
    ELECTIVE("Elective"),
    LAB("Lab")
}

enum class ExamType(val label: String) {
    MID_SEM("Mid-Sem"),
    END_SEM("End-Sem"),
    PRACTICAL("Practical"),
    QUIZ("Quiz")
}

enum class ExamStatus(val label: String) {
    UPCOMING("Upcoming"),
    ONGOING("Ongoing"),
    COMPLETED("Completed")
}

enum class NotificationCategory(val label: String) {
    ACADEMIC("Academic"),
    ATTENDANCE("Attendance"),
    EXAM("Exam"),
    SYSTEM("System")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val email: String = "",
    val institution: String = "Haldia Institute of Technology",
    val department: String = "Information Technology",
    val workspaceMode: String = WorkspaceMode.ADMIN.name,
    val sidebarCollapsed: Boolean = false,
    val reducedMotion: Boolean = false,
    val emailNotifications: Boolean = true,
    val attendanceAlerts: Boolean = true,
    val examReminders: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedMode: WorkspaceMode
        get() = WorkspaceMode.entries.firstOrNull { it.name == workspaceMode } ?: WorkspaceMode.ADMIN
}

@Keep
@IgnoreExtraProperties
data class Department(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val hodName: String = "",
    val description: String = "",
    val studentCapacity: Long = 120L,
    val establishedYear: Long = 2000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val departmentCode: String = "",
    val durationYears: Long = 4L,
    val totalSemesters: Long = 8L,
    val degreeType: String = "UG",
    val credits: Long = 160L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val departmentCode: String = "",
    val courseCode: String = "",
    val semester: Long = 1L,
    val credits: Long = 4L,
    val subjectType: String = SubjectType.CORE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: SubjectType
        get() = SubjectType.entries.firstOrNull { it.name == subjectType } ?: SubjectType.CORE
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val studentCode: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val address: String = "",
    val departmentCode: String = "",
    val courseCode: String = "",
    val academicYear: String = "2024-25",
    val semester: Long = 1L,
    val registrationNumber: String = "",
    val enrollmentDate: String = "",
    val status: String = StudentStatus.ACTIVE.name,
    val gpa: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: StudentStatus
        get() = StudentStatus.entries.firstOrNull { it.name == status } ?: StudentStatus.ACTIVE

    val initials: String
        get() = fullName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "ST" }
}

@Keep
@IgnoreExtraProperties
data class Faculty(
    @DocumentId val id: String = "",
    val facultyCode: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val designation: String = "",
    val departmentCode: String = "",
    val specialization: String = "",
    val assignedSubjects: String = "",
    val qualification: String = "",
    val joiningDate: String = "",
    val status: String = FacultyStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: FacultyStatus
        get() = FacultyStatus.entries.firstOrNull { it.name == status } ?: FacultyStatus.ACTIVE

    val initials: String
        get() = fullName.trim()
            .replace(Regex("^(Dr\\.|Prof\\.|Mr\\.|Ms\\.)\\s*", RegexOption.IGNORE_CASE), "")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "FC" }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val departmentCode: String = "",
    val subjectCode: String = "",
    val date: String = "",
    val monthKey: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val remarks: String = "",
    val markedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus
        get() = AttendanceStatus.entries.firstOrNull { it.name == status } ?: AttendanceStatus.PRESENT
}

@Keep
@IgnoreExtraProperties
data class Examination(
    @DocumentId val id: String = "",
    val title: String = "",
    val courseCode: String = "",
    val departmentCode: String = "",
    val semester: Long = 1L,
    val subjectCode: String = "",
    val examDate: String = "",
    val maxMarks: Long = 100L,
    val passMarks: Long = 40L,
    val examType: String = ExamType.MID_SEM.name,
    val status: String = ExamStatus.UPCOMING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ExamType
        get() = ExamType.entries.firstOrNull { it.name == examType } ?: ExamType.MID_SEM

    val parsedStatus: ExamStatus
        get() = ExamStatus.entries.firstOrNull { it.name == status } ?: ExamStatus.UPCOMING
}

@Keep
@IgnoreExtraProperties
data class MarkRecord(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val departmentCode: String = "",
    val subjectCode: String = "",
    val marksObtained: Double = 0.0,
    val maxMarks: Long = 100L,
    val grade: String = "P",
    val gradePoint: Double = 0.0,
    val passed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.SYSTEM.name,
    val unread: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: NotificationCategory
        get() = NotificationCategory.entries.firstOrNull { it.name == category } ?: NotificationCategory.SYSTEM
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityName: String = "",
    val actorName: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GradeResult(
    val grade: String,
    val gradePoint: Double,
    val passed: Boolean
)

object AcademicCalculator {
    fun computeGrade(marksObtained: Double, maxMarks: Long, passMarks: Long = (maxMarks * 0.4).toLong()): GradeResult {
        if (maxMarks <= 0L) return GradeResult("F", 0.0, false)
        val pct = (marksObtained / maxMarks.toDouble()) * 100.0
        val passed = marksObtained >= passMarks
        if (!passed) return GradeResult("F", 0.0, false)
        return when {
            pct >= 90.0 -> GradeResult("O", 10.0, true)
            pct >= 80.0 -> GradeResult("A+", 9.0, true)
            pct >= 70.0 -> GradeResult("A", 8.0, true)
            pct >= 60.0 -> GradeResult("B+", 7.0, true)
            pct >= 50.0 -> GradeResult("B", 6.0, true)
            pct >= 45.0 -> GradeResult("C", 5.0, true)
            else -> GradeResult("P", 4.0, true)
        }
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$").matches(trimmed)
    }

    fun isValidPhone(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        return digits.length in 7..15
    }
}
