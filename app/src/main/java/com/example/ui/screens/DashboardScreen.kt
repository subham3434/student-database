package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppNotification
import com.example.data.ExamStatus
import com.example.ui.CampusUiState
import com.example.ui.components.AcademicPerformanceChart
import com.example.ui.components.AttendanceTrendChart
import com.example.ui.components.CampusCard
import com.example.ui.components.DepartmentDonutChart
import com.example.ui.components.FlipCard3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.KpiStatCard
import com.example.ui.components.MonthlyEnrollmentBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.BlueSecondaryContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.util.Locale

@Composable
fun DashboardScreen(
    state: CampusUiState,
    onNavigateStudents: () -> Unit,
    onNavigateAttendance: () -> Unit,
    onNavigateFaculty: () -> Unit,
    onNavigateAcademic: () -> Unit,
    onNavigateReports: () -> Unit,
    onSeedSampleData: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenAddStudent: () -> Unit
) {
    var showNotifications by remember { mutableStateOf(false) }
    var flipInfoCard by remember { mutableStateOf(false) }
    val m = state.metrics

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Campus Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_campus_hero),
                    contentDescription = "Haldia Institute of Technology campus",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    NavyPrimary.copy(alpha = 0.92f),
                                    NavyPrimary.copy(alpha = 0.62f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = state.profile?.parsedMode?.label?.uppercase() ?: "ADMINISTRATOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.profile?.institution ?: "Haldia Institute of Technology",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Welcome back, ${state.profile?.displayName?.ifBlank { "Administrator" } ?: "Administrator"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenAddStudent,
                            colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("dashboard_add_student_btn")
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Enroll Student", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { showNotifications = true },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("dashboard_notifications_btn")
                        ) {
                            Icon(Icons.Rounded.Notifications, null, Modifier.size(15.dp), tint = Color.White)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${m.unreadNotifications}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Empty workspace seed card (writes REAL Firestore documents!)
        if (state.students.isEmpty() && state.departments.isEmpty()) {
            item {
                CampusCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BlueSecondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CloudUpload, null, tint = BlueSecondary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Initialize HIT Campus Database",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Populate Cloud Firestore with real departments, courses, subjects, faculty, students, attendance & exam records for Haldia Institute of Technology.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onSeedSampleData,
                            enabled = !state.isSeeding,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seed_hit_data_button")
                        ) {
                            if (state.isSeeding) {
                                CircularProgressIndicator(Modifier.size(18.dp), Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Saving records to Firestore...")
                            } else {
                                Text("Load HIT Sample Workspace")
                            }
                        }
                    }
                }
            }
        }

        // Error notice if Firestore reported an issue
        if (state.errorMessage != null) {
            item {
                Surface(
                    color = StatusDangerBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDanger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 6 KPI Statistics Grid (2 columns x 3 rows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatCard(
                        title = "Total Students",
                        value = "${m.totalStudents}",
                        subtitle = "Enrolled records",
                        icon = Icons.Rounded.Group,
                        accent = BlueSecondary,
                        accentBg = BlueSecondaryContainer,
                        onClick = onNavigateStudents,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "Active Students",
                        value = "${m.activeStudents}",
                        subtitle = "Currently studying",
                        icon = Icons.Rounded.CheckCircle,
                        accent = StatusSuccess,
                        accentBg = StatusSuccessBg,
                        onClick = onNavigateStudents,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatCard(
                        title = "Inactive / Hold",
                        value = "${m.inactiveStudents}",
                        subtitle = "Require review",
                        icon = Icons.Rounded.PersonOff,
                        accent = StatusDanger,
                        accentBg = StatusDangerBg,
                        onClick = onNavigateStudents,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "Total Faculty",
                        value = "${m.totalFaculty}",
                        subtitle = "Directory profiles",
                        icon = Icons.Rounded.Badge,
                        accent = NavyPrimary,
                        accentBg = Color(0xFFE0E7FF),
                        onClick = onNavigateFaculty,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatCard(
                        title = "Departments",
                        value = "${m.totalDepartments}",
                        subtitle = "Academic units",
                        icon = Icons.Rounded.AccountBalance,
                        accent = Color(0xFF4F46E5),
                        accentBg = Color(0xFFEEF2FF),
                        onClick = onNavigateAcademic,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "Avg Attendance",
                        value = "${m.avgAttendancePct.toInt()}%",
                        subtitle = String.format(Locale.US, "Avg GPA %.2f", m.avgGpa),
                        icon = Icons.Rounded.FactCheck,
                        accent = StatusWarning,
                        accentBg = StatusWarningBg,
                        onClick = onNavigateAttendance,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions Strip
        item {
            SectionHeader("Quick Actions", "Direct jumps across CampusSMS modules")
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickActionTile("Add Student", Icons.Rounded.PersonAdd, Modifier.weight(1f), onOpenAddStudent)
                QuickActionTile("Attendance", Icons.Rounded.FactCheck, Modifier.weight(1f), onNavigateAttendance)
                QuickActionTile("Exams", Icons.Rounded.EventNote, Modifier.weight(1f), onNavigateAcademic)
                QuickActionTile("Reports", Icons.Rounded.Assessment, Modifier.weight(1f), onNavigateReports)
            }
        }

        // Chart 1: Monthly Enrollment
        item {
            CampusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader("Monthly Student Enrollment", "Calculated live from enrollment dates")
                    Spacer(Modifier.height(10.dp))
                    MonthlyEnrollmentBarChart(data = m.monthlyEnrollment)
                }
            }
        }

        // Chart 2: Department Distribution
        item {
            CampusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader("Department-wise Distribution", "Active student share by department")
                    Spacer(Modifier.height(12.dp))
                    DepartmentDonutChart(data = m.departmentDistribution)
                }
            }
        }

        // Chart 3: Attendance Overview
        item {
            CampusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader("Attendance Overview", "Monthly present + late rate (%)")
                    Spacer(Modifier.height(10.dp))
                    AttendanceTrendChart(data = m.attendanceTrend)
                }
            }
        }

        // Chart 4: Academic Performance
        item {
            CampusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader("Academic Performance", "Average GPA by department (out of 10)")
                    Spacer(Modifier.height(12.dp))
                    AcademicPerformanceChart(data = m.departmentPerformance)
                }
            }
        }

        // 3D Flip Card — Interactive Developer & System Architecture Summary
        item {
            FlipCard3D(
                flipped = flipInfoCard,
                onFlip = { flipInfoCard = !flipInfoCard },
                front = {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = NavyPrimary
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.School, null, tint = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Student Management System",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    "Subham Ranjan Basak • B.Tech IT • Haldia Institute of Technology",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            Icon(Icons.Rounded.Flip, "Tap to flip", tint = Color.White.copy(alpha = 0.7f))
                        }
                    }
                },
                back = {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = BlueSecondary
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Architecture Stack", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Icon(Icons.Rounded.Flip, "Flip back", tint = Color.White.copy(alpha = 0.8f))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Native Kotlin • Jetpack Compose • Material 3 • Cloud Firestore (11 Collections) • Google Credential Manager • 16 Spring Animations",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            )
        }

        // Recently Added Students
        item {
            CampusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Recently Added Students",
                        trailing = {
                            TextButton(onClick = onNavigateStudents) {
                                Text("View All")
                            }
                        }
                    )
                    if (state.students.isEmpty()) {
                        Text(
                            "No students enrolled yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        state.students.take(4).forEachIndexed { idx, s ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialsAvatar(s.initials, size = 38.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${s.studentCode} • ${s.departmentCode} • Sem ${s.semester}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(s.parsedStatus.label, s.status)
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Examinations
        item {
            CampusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Upcoming Examinations",
                        trailing = { TextButton(onClick = onNavigateAcademic) { Text("Manage") } }
                    )
                    val upcoming = state.examinations.filter { it.parsedStatus != ExamStatus.COMPLETED }
                    if (upcoming.isEmpty()) {
                        Text(
                            "No upcoming exams scheduled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        upcoming.take(3).forEachIndexed { idx, exam ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(StatusWarningBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.EventNote, null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exam.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${exam.subjectCode} • ${exam.examDate} • Max ${exam.maxMarks}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(exam.parsedType.label, "WARNING")
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity Logs
        item {
            CampusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader("Recent Activities", "Latest database mutations & audits")
                    Spacer(Modifier.height(4.dp))
                    if (state.activityLogs.isEmpty()) {
                        Text(
                            "No recent activity recorded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        state.activityLogs.take(5).forEachIndexed { idx, log ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = BlueSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.action}: ${log.entityName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        log.details.ifBlank { log.actorName },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    if (showNotifications) {
        NotificationCenterDialog(
            notifications = state.notifications,
            onMarkAllRead = onMarkAllRead,
            onDismiss = { showNotifications = false }
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = BlueSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NotificationCenterDialog(
    notifications: List<AppNotification>,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge)
                if (notifications.any { it.unread }) {
                    TextButton(onClick = onMarkAllRead) { Text("Mark all read") }
                }
            }
        },
        text = {
            if (notifications.isEmpty()) {
                Text("You're all caught up! No notifications yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    notifications.take(8).forEach { n ->
                        Surface(
                            color = if (n.unread) BlueSecondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(n.title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    StatusPill(n.parsedCategory.label, if (n.unread) "INFO" else "SUCCESS")
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
