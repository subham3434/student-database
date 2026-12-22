package com.example

import com.example.data.AcademicCalculator
import com.example.data.AppNotification
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.Department
import com.example.data.Faculty
import com.example.data.Student
import com.example.data.StudentStatus
import com.example.ui.CampusViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusSmsUnitTest {

    @Test
    fun `grade calculation produces accurate grades and pass flags`() {
        val o = AcademicCalculator.computeGrade(95.0, 100L, 40L)
        assertEquals("O", o.grade)
        assertEquals(10.0, o.gradePoint, 0.001)
        assertTrue(o.passed)

        val aPlus = AcademicCalculator.computeGrade(82.0, 100L, 40L)
        assertEquals("A+", aPlus.grade)
        assertEquals(9.0, aPlus.gradePoint, 0.001)

        val fail = AcademicCalculator.computeGrade(35.0, 100L, 40L)
        assertEquals("F", fail.grade)
        assertEquals(0.0, fail.gradePoint, 0.001)
        assertFalse(fail.passed)
    }

    @Test
    fun `email and phone validation accept valid and reject invalid input`() {
        assertTrue(AcademicCalculator.isValidEmail("subham.basak@hit.edu.in"))
        assertFalse(AcademicCalculator.isValidEmail("not-an-email"))
        assertFalse(AcademicCalculator.isValidEmail("@hit.edu.in"))

        assertTrue(AcademicCalculator.isValidPhone("+91 9874512001"))
        assertFalse(AcademicCalculator.isValidPhone("12345"))
        assertFalse(AcademicCalculator.isValidPhone("abc"))
    }

    @Test
    fun `dashboard metrics compute counts, attendance pct, gpa and distributions accurately`() {
        val students = listOf(
            Student(id = "1", studentCode = "IT-1", fullName = "Subham", departmentCode = "IT", enrollmentDate = "2026-08-10", status = StudentStatus.ACTIVE.name, gpa = 9.0),
            Student(id = "2", studentCode = "IT-2", fullName = "Ananya", departmentCode = "IT", enrollmentDate = "2026-09-10", status = StudentStatus.ACTIVE.name, gpa = 8.0),
            Student(id = "3", studentCode = "CS-1", fullName = "Arjun", departmentCode = "CSE", enrollmentDate = "2026-09-15", status = StudentStatus.INACTIVE.name, gpa = 7.0)
        )
        val faculty = listOf(Faculty(id = "f1", facultyCode = "F1", fullName = "Dr. Banerjee", departmentCode = "IT"))
        val depts = listOf(Department(id = "d1", code = "IT", name = "IT"), Department(id = "d2", code = "CSE", name = "CSE"))
        val attendance = listOf(
            AttendanceRecord(id = "a1", studentCode = "IT-1", monthKey = "2026-09", date = "2026-09-10", status = AttendanceStatus.PRESENT.name),
            AttendanceRecord(id = "a2", studentCode = "IT-2", monthKey = "2026-09", date = "2026-09-10", status = AttendanceStatus.LATE.name),
            AttendanceRecord(id = "a3", studentCode = "CS-1", monthKey = "2026-09", date = "2026-09-10", status = AttendanceStatus.ABSENT.name),
            AttendanceRecord(id = "a4", studentCode = "IT-1", monthKey = "2026-10", date = "2026-10-10", status = AttendanceStatus.PRESENT.name)
        )
        val notifs = listOf(
            AppNotification(id = "n1", title = "T1", message = "M1", unread = true),
            AppNotification(id = "n2", title = "T2", message = "M2", unread = false)
        )

        val m = CampusViewModel.computeMetrics(students, faculty, depts, attendance, notifs)
        assertEquals(3, m.totalStudents)
        assertEquals(2, m.activeStudents)
        assertEquals(1, m.inactiveStudents)
        assertEquals(1, m.totalFaculty)
        assertEquals(2, m.totalDepartments)
        assertEquals(75.0f, m.avgAttendancePct, 0.1f)
        assertEquals(8.0, m.avgGpa, 0.01)
        assertEquals(1, m.unreadNotifications)
        assertEquals("IT", m.departmentDistribution.first().first)
        assertEquals(2, m.departmentDistribution.first().second)
    }

    @Test
    fun `student and faculty initials format cleanly`() {
        val st = Student(fullName = "Subham Ranjan Basak")
        assertEquals("SR", st.initials)
        val fac = Faculty(fullName = "Dr. A. K. Banerjee")
        assertEquals("AK", fac.initials)
    }
}
