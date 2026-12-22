package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.ui.CampusUiState
import com.example.ui.components.BouncyTabIcon
import com.example.ui.components.CampusCard
import com.example.ui.components.ChipScroller
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.launch

@Composable
fun AttendanceScreen(
    state: CampusUiState,
    onSaveBatch: (List<AttendanceRecord>) -> Unit,
    onDeleteAttendance: (AttendanceRecord) -> Unit
) {
    val tabs = listOf(
        "Mark" to Icons.Rounded.FactCheck,
        "Monthly" to Icons.Rounded.CalendarMonth,
        "History" to Icons.Rounded.History
    )
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    var selectedDate by remember { mutableStateOf("2026-12-22") }
    var selectedSubject by remember { mutableStateOf(state.subjects.firstOrNull()?.code ?: "IT-501") }
    var selectedDept by remember { mutableStateOf("All") }
    val draftStatus = remember { mutableStateMapOf<String, AttendanceStatus>() }

    val deptOptions = remember(state.departments, state.students) {
        listOf("All") + (state.departments.map { it.code } + state.students.map { it.departmentCode })
            .filter { it.isNotBlank() }.distinct().sorted()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = pagerState.currentPage, containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEachIndexed { idx, (label, icon) ->
                val active = pagerState.currentPage == idx
                Tab(
                    selected = active,
                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BouncyTabIcon(
                                icon = icon,
                                contentDescription = label,
                                active = active,
                                tint = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 18.dp
                            )
                            Text(label)
                        }
                    },
                    modifier = Modifier.testTag("attendance_tab_${label.lowercase()}")
                )
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> {
                    val roster = remember(state.students, selectedDept) {
                        state.students.filter { selectedDept == "All" || it.departmentCode == selectedDept }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            CampusCard {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(selectedDate, { selectedDate = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(selectedSubject, { selectedSubject = it.uppercase() }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                    ChipScroller(deptOptions, selectedDept, { selectedDept = it })
                                    Button(
                                        onClick = {
                                            val records = roster.map { st ->
                                                AttendanceRecord(
                                                    studentId = st.id.ifBlank { st.studentCode },
                                                    studentCode = st.studentCode,
                                                    studentName = st.fullName,
                                                    departmentCode = st.departmentCode,
                                                    subjectCode = selectedSubject.ifBlank { "IT-501" },
                                                    date = selectedDate.ifBlank { "2026-12-22" },
                                                    monthKey = selectedDate.take(7).ifBlank { "2026-12" },
                                                    status = (draftStatus[st.studentCode] ?: AttendanceStatus.PRESENT).name,
                                                    remarks = "Marked in CampusSMS"
                                                )
                                            }
                                            if (records.isNotEmpty()) onSaveBatch(records)
                                        },
                                        enabled = roster.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("save_attendance_batch_btn")
                                    ) {
                                        Icon(Icons.Rounded.Save, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Save Attendance (${roster.size} students)")
                                    }
                                }
                            }
                        }

                        if (roster.isEmpty()) {
                            item { EmptyStateCard(Icons.Rounded.FactCheck, "No students in roster", "Add students first to mark daily attendance.") }
                        } else {
                            items(roster, key = { it.id.ifBlank { it.studentCode } }) { st ->
                                val current = draftStatus[st.studentCode] ?: AttendanceStatus.PRESENT
                                CampusCard {
                                    Column(Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            InitialsAvatar(st.initials, size = 36.dp)
                                            Spacer(Modifier.width(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(st.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text("${st.studentCode} • ${st.departmentCode}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            StatusPill(current.label, current.name)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AttendanceStatus.entries.forEach { option ->
                                                val selected = current == option
                                                val color = when (option) {
                                                    AttendanceStatus.PRESENT -> StatusSuccess
                                                    AttendanceStatus.ABSENT -> StatusDanger
                                                    AttendanceStatus.LATE -> StatusWarning
                                                    AttendanceStatus.EXCUSED -> MaterialTheme.colorScheme.secondary
                                                }
                                                Surface(
                                                    onClick = { draftStatus[st.studentCode] = option },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (selected) color else MaterialTheme.colorScheme.surfaceVariant,
                                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(vertical = 10.dp),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = option.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(84.dp)) }
                    }
                }

                1 -> {
                    val summaries = remember(state.attendance) {
                        state.attendance.groupBy { it.studentCode }.map { (code, list) ->
                            val present = list.count { it.parsedStatus == AttendanceStatus.PRESENT || it.parsedStatus == AttendanceStatus.LATE || it.parsedStatus == AttendanceStatus.EXCUSED }
                            val pct = if (list.isEmpty()) 0f else present.toFloat() / list.size.toFloat()
                            Triple(list.first().studentName, code, Triple(present, list.size, pct))
                        }.sortedBy { it.third.third }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (summaries.isEmpty()) {
                            item { EmptyStateCard(Icons.Rounded.CalendarMonth, "No attendance summary yet", "Mark daily attendance to calculate student compliance percentages.") }
                        } else {
                            items(summaries, key = { it.second }) { (name, code, stats) ->
                                val (present, total, pct) = stats
                                val pctInt = (pct * 100).toInt()
                                val tone = when {
                                    pctInt >= 85 -> "SUCCESS"
                                    pctInt >= 75 -> "WARNING"
                                    else -> "DANGER"
                                }
                                CampusCard {
                                    Column(Modifier.padding(14.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(name, style = MaterialTheme.typography.titleMedium)
                                                Text("$code • $present / $total sessions", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            StatusPill("$pctInt%", tone)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { pct },
                                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                            color = when (tone) {
                                                "SUCCESS" -> StatusSuccess
                                                "WARNING" -> StatusWarning
                                                else -> StatusDanger
                                            },
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        if (pctInt < 75) {
                                            Spacer(Modifier.height(4.dp))
                                            Text("Below 75% university eligibility threshold", style = MaterialTheme.typography.labelSmall, color = StatusDanger)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(84.dp)) }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.attendance.isEmpty()) {
                            item { EmptyStateCard(Icons.Rounded.History, "No attendance history", "Recorded attendance entries will appear here.") }
                        } else {
                            items(state.attendance, key = { it.id.ifBlank { "${it.studentCode}_${it.date}_${it.subjectCode}" } }) { rec ->
                                CampusCard {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("${rec.studentName} (${rec.subjectCode})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("${rec.date} • ${rec.departmentCode} • ${rec.remarks}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(rec.parsedStatus.label, rec.status)
                                        IconButton(onClick = { onDeleteAttendance(rec) }) {
                                            Icon(Icons.Rounded.Delete, "Delete record", tint = StatusDanger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(84.dp)) }
                    }
                }
            }
        }
    }
}
