package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import java.util.Locale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.CampusUiState
import com.example.ui.components.AcademicPerformanceChart
import com.example.ui.components.CampusCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueSecondary

@Composable
fun ReportsScreen(
    state: CampusUiState,
    studentsCsv: () -> String,
    attendanceCsv: () -> String,
    academicCsv: () -> String,
    departmentsCsv: () -> String
) {
    val context = LocalContext.current
    val share: (String, String) -> Unit = { title, csv ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share $title"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app available to share CSV files.", Toast.LENGTH_SHORT).show()
        }
    }

    val passCount = state.marks.count { it.passed }
    val passRate = if (state.marks.isEmpty()) 0 else (passCount * 100) / state.marks.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader("Analytics & CSV Reports", "Generated live from Cloud Firestore records")
        }

        item {
            ReportExportCard(
                icon = Icons.Rounded.Group,
                title = "Student Directory Report",
                summary = "${state.students.size} total • ${state.metrics.activeStudents} active • ${state.metrics.inactiveStudents} inactive",
                badge = "CSV",
                buttonTag = "export_students_report",
                onExport = { share("CampusSMS_Students_Report.csv", studentsCsv()) }
            )
        }
        item {
            ReportExportCard(
                icon = Icons.Rounded.FactCheck,
                title = "Attendance Compliance Report",
                summary = "${state.attendance.size} logged entries • ${state.metrics.avgAttendancePct.toInt()}% avg compliance",
                badge = "${state.metrics.avgAttendancePct.toInt()}%",
                buttonTag = "export_attendance_report",
                onExport = { share("CampusSMS_Attendance_Report.csv", attendanceCsv()) }
            )
        }
        item {
            ReportExportCard(
                icon = Icons.Rounded.Assessment,
                title = "Academic Marks & Grades Report",
                summary = "${state.marks.size} mark entries • $passRate% pass rate • Avg GPA ${String.format(Locale.US, "%.2f", state.metrics.avgGpa)}",
                badge = "$passRate% Pass",
                buttonTag = "export_academic_report",
                onExport = { share("CampusSMS_Academic_Report.csv", academicCsv()) }
            )
        }
        item {
            ReportExportCard(
                icon = Icons.Rounded.AccountBalance,
                title = "Department Summary Report",
                summary = "${state.departments.size} departments • ${state.courses.size} courses • ${state.faculty.size} faculty",
                badge = "${state.departments.size} Depts",
                buttonTag = "export_departments_report",
                onExport = { share("CampusSMS_Departments_Report.csv", departmentsCsv()) }
            )
        }

        item {
            CampusCard {
                Column(Modifier.padding(16.dp)) {
                    SectionHeader("Department GPA Benchmark", "Computed from student records")
                    Spacer(Modifier.height(10.dp))
                    AcademicPerformanceChart(state.metrics.departmentPerformance)
                }
            }
        }

        item {
            CampusCard {
                Column(Modifier.padding(16.dp)) {
                    SectionHeader("Department Capacity Breakdown")
                    Spacer(Modifier.height(8.dp))
                    if (state.departments.isEmpty()) {
                        Text("No departments available.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.departments.forEachIndexed { idx, d ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val enrolled = state.students.count { it.departmentCode == d.code }
                            val fac = state.faculty.count { it.departmentCode == d.code }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${d.code} — ${d.name}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("HOD: ${d.hodName} • $fac faculty", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill("$enrolled / ${d.studentCapacity}", "INFO")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun ReportExportCard(
    icon: ImageVector,
    title: String,
    summary: String,
    badge: String,
    buttonTag: String,
    onExport: () -> Unit
) {
    CampusCard {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = BlueSecondary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusPill(badge, "SUCCESS")
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onExport,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag(buttonTag)
            ) {
                Icon(Icons.Rounded.IosShare, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export & Share CSV")
            }
        }
    }
}
