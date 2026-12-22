package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademicCalculator
import com.example.data.Department
import com.example.data.Student
import com.example.data.StudentStatus
import com.example.ui.CampusUiState
import com.example.ui.components.CampusCard
import com.example.ui.components.CascadeDropdownSelector
import com.example.ui.components.ChipScroller
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ContextAction
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.KebabPopMenu
import com.example.ui.components.StatusPill
import com.example.ui.components.WormPagination
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusDanger
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudentsScreen(
    state: CampusUiState,
    openAddImmediately: Boolean = false,
    onConsumeOpenAdd: () -> Unit = {},
    onSaveStudent: (Student, String?) -> Unit,
    onDeleteStudent: (Student) -> Unit,
    onDeleteBulk: (List<Student>) -> Unit,
    buildCsv: (List<Student>) -> String
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf("All") }
    var selectedSort by remember { mutableStateOf("Newest") }
    var selectedYear by remember { mutableStateOf("All Years") }
    var page by remember { mutableIntStateOf(0) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var viewingStudent by remember { mutableStateOf<Student?>(null) }
    var deletingStudent by remember { mutableStateOf<Student?>(null) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var contextMenuTarget by remember { mutableStateOf<Student?>(null) }

    LaunchedEffect(openAddImmediately) {
        if (openAddImmediately) {
            editingStudent = null
            showForm = true
            onConsumeOpenAdd()
        }
    }

    val deptOptions = remember(state.departments, state.students) {
        val codes = (state.departments.map { it.code } + state.students.map { it.departmentCode })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        listOf("All") + codes
    }

    val filtered = remember(state.students, searchQuery, selectedDept, selectedSort, selectedYear) {
        val q = searchQuery.trim().lowercase()
        val list = state.students.filter { s ->
            val matchQ = q.isEmpty() ||
                s.fullName.lowercase().contains(q) ||
                s.studentCode.lowercase().contains(q) ||
                s.registrationNumber.lowercase().contains(q) ||
                s.email.lowercase().contains(q)
            val matchDept = selectedDept == "All" || s.departmentCode.equals(selectedDept, ignoreCase = true)
            val matchYear = selectedYear == "All Years" || s.academicYear == selectedYear
            matchQ && matchDept && matchYear
        }
        when (selectedSort) {
            "Name A–Z" -> list.sortedBy { it.fullName.lowercase() }
            "Name Z–A" -> list.sortedByDescending { it.fullName.lowercase() }
            "Student ID" -> list.sortedBy { it.studentCode }
            "Highest GPA" -> list.sortedByDescending { it.gpa }
            "Oldest" -> list.sortedBy { it.enrollmentDate }
            else -> list.sortedByDescending { it.enrollmentDate }
        }
    }

    val pageSize = 6
    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    LaunchedEffect(totalPages) {
        if (page >= totalPages) page = (totalPages - 1).coerceAtLeast(0)
    }
    val pageItems = remember(filtered, page) {
        filtered.drop(page * pageSize).take(pageSize)
    }

    val shareCsv: (List<Student>) -> Unit = { list ->
        val csv = buildCsv(list)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "CampusSMS_Students_Export.csv")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Export Student Records CSV"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app available to export CSV files.", Toast.LENGTH_SHORT).show()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: Search + Add Student
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it; page = 0 },
                        placeholder = { Text("Search name, ID, reg no...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, Modifier.size(20.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, "Clear search", Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("students_search_input")
                    )
                    Button(
                        onClick = { editingStudent = null; showForm = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("add_student_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Student", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            // ChipScroller: Department filter
            item {
                ChipScroller(
                    options = deptOptions,
                    selected = selectedDept,
                    onSelect = { selectedDept = it; page = 0 }
                )
            }

            // CascadeDropdown: Sort & Academic Year + Export
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CascadeDropdownSelector(
                        label = "Sort",
                        selectedText = selectedSort,
                        groups = mapOf(
                            "Name" to listOf("Name A–Z", "Name Z–A"),
                            "Academic" to listOf("Student ID", "Highest GPA"),
                            "Date" to listOf("Newest", "Oldest")
                        ),
                        onSelect = { selectedSort = it; page = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    CascadeDropdownSelector(
                        label = "Year",
                        selectedText = selectedYear,
                        groups = mapOf(
                            "All" to listOf("All Years"),
                            "Sessions" to listOf("2023-24", "2024-25", "2025-26", "2026-27")
                        ),
                        onSelect = { selectedYear = it; page = 0 }
                    )
                }
            }

            // Bulk Action Toolbar when items checked
            if (selectedIds.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${selectedIds.size} selected",
                                style = MaterialTheme.typography.labelLarge,
                                color = BlueSecondary
                            )
                            Row {
                                TextButton(onClick = {
                                    shareCsv(state.students.filter { it.id in selectedIds })
                                }) {
                                    Icon(Icons.Rounded.IosShare, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Export")
                                }
                                TextButton(onClick = { showBulkDeleteConfirm = true }) {
                                    Icon(Icons.Rounded.Delete, null, Modifier.size(16.dp), tint = StatusDanger)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Delete", color = StatusDanger)
                                }
                                IconButton(onClick = { selectedIds = emptySet() }) {
                                    Icon(Icons.Rounded.Close, "Clear selection", Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Summary header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Showing ${pageItems.size} of ${filtered.size} students",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (filtered.isNotEmpty()) {
                        TextButton(onClick = { shareCsv(filtered) }) {
                            Icon(Icons.Rounded.IosShare, null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export CSV", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Group,
                        title = "No matching students",
                        message = if (state.students.isEmpty()) "Add your first student or load the HIT sample workspace from Dashboard."
                        else "Try clearing your search or switching department filters.",
                        actionLabel = "Enroll Student",
                        onAction = { editingStudent = null; showForm = true }
                    )
                }
            } else {
                items(pageItems, key = { it.id.ifBlank { it.studentCode } }) { student ->
                    val checked = student.id in selectedIds
                    Box {
                        CampusCard(
                            modifier = Modifier.combinedClickable(
                                onClick = { viewingStudent = student },
                                onLongClick = { contextMenuTarget = student }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedIds = if (isChecked) selectedIds + student.id else selectedIds - student.id
                                    }
                                )
                                InitialsAvatar(student.initials, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${student.studentCode} • ${student.departmentCode} Sem ${student.semester}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(student.parsedStatus.label, student.status)
                                        Text(
                                            text = String.format(Locale.US, "GPA %.2f", student.gpa),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                KebabPopMenu(
                                    actions = listOf(
                                        ContextAction("View Profile", Icons.Rounded.Visibility) { viewingStudent = student },
                                        ContextAction("Edit Record", Icons.Rounded.Edit) {
                                            editingStudent = student
                                            showForm = true
                                        },
                                        ContextAction("Delete", Icons.Rounded.Delete, destructive = true) {
                                            deletingStudent = student
                                        }
                                    )
                                )
                            }
                        }

                        // Long-press Action Context Menu
                        DropdownMenu(
                            expanded = contextMenuTarget?.id == student.id && student.id.isNotBlank(),
                            onDismissRequest = { contextMenuTarget = null }
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Visibility, null, Modifier.size(18.dp)) },
                                text = { Text("Inspect Profile") },
                                onClick = { contextMenuTarget = null; viewingStudent = student }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp)) },
                                text = { Text("Edit Student") },
                                onClick = { contextMenuTarget = null; editingStudent = student; showForm = true }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.IosShare, null, Modifier.size(18.dp)) },
                                text = { Text("Export CSV") },
                                onClick = { contextMenuTarget = null; shareCsv(listOf(student)) }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp), tint = StatusDanger) },
                                text = { Text("Delete Record", color = StatusDanger) },
                                onClick = { contextMenuTarget = null; deletingStudent = student }
                            )
                        }
                    }
                }

                // 11. Worm Pagination
                if (totalPages > 1) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WormPagination(
                                currentPage = page,
                                totalPages = totalPages,
                                onPageChange = { page = it }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
    }

    if (showForm) {
        StudentFormDialog(
            initial = editingStudent,
            departments = state.departments,
            onSave = { stu ->
                onSaveStudent(stu, editingStudent?.id?.takeIf { it.isNotBlank() })
                showForm = false
            },
            onDismiss = { showForm = false }
        )
    }

    viewingStudent?.let { stu ->
        StudentDetailDialog(
            student = stu,
            onEdit = {
                viewingStudent = null
                editingStudent = stu
                showForm = true
            },
            onDismiss = { viewingStudent = null }
        )
    }

    deletingStudent?.let { stu ->
        ConfirmDeleteDialog(
            title = "Delete Student",
            message = "Permanently remove ${stu.fullName} (${stu.studentCode}) from Cloud Firestore? This cannot be undone.",
            onConfirm = {
                onDeleteStudent(stu)
                deletingStudent = null
            },
            onDismiss = { deletingStudent = null }
        )
    }

    if (showBulkDeleteConfirm) {
        val targets = state.students.filter { it.id in selectedIds }
        ConfirmDeleteDialog(
            title = "Delete ${targets.size} Students",
            message = "Permanently remove all ${targets.size} selected student records?",
            onConfirm = {
                onDeleteBulk(targets)
                selectedIds = emptySet()
                showBulkDeleteConfirm = false
            },
            onDismiss = { showBulkDeleteConfirm = false }
        )
    }
}

@Composable
private fun StudentDetailDialog(
    student: Student,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val tabs = listOf("Academic", "Personal")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(student.initials, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(student.fullName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${student.studentCode} • ${student.parsedStatus.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                SecondaryTabRow(selectedTabIndex = pagerState.currentPage) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = pagerState.currentPage == idx,
                            onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                            text = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalPager(state = pagerState, modifier = Modifier.height(240.dp)) { p ->
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (p == 0) {
                            DetailRow("Department", student.departmentCode)
                            DetailRow("Course", student.courseCode)
                            DetailRow("Academic Year", student.academicYear)
                            DetailRow("Semester", "Semester ${student.semester}")
                            DetailRow("Reg. Number", student.registrationNumber)
                            DetailRow("Enrollment Date", student.enrollmentDate)
                            DetailRow("CGPA", String.format(Locale.US, "%.2f / 10.0", student.gpa))
                        } else {
                            DetailRow("Email", student.email)
                            DetailRow("Phone", student.phone)
                            DetailRow("Date of Birth", student.dateOfBirth.ifBlank { "—" })
                            DetailRow("Gender", student.gender.ifBlank { "—" })
                            DetailRow("Address", student.address.ifBlank { "—" })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onEdit) { Text("Edit Profile") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun StudentFormDialog(
    initial: Student?,
    departments: List<Department>,
    onSave: (Student) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf(initial?.studentCode ?: "") }
    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var dept by remember { mutableStateOf(initial?.departmentCode ?: (departments.firstOrNull()?.code ?: "IT")) }
    var course by remember { mutableStateOf(initial?.courseCode ?: "BTECH-$dept") }
    var regNo by remember { mutableStateOf(initial?.registrationNumber ?: "") }
    var semester by remember { mutableStateOf((initial?.semester ?: 5L).toString()) }
    var academicYear by remember { mutableStateOf(initial?.academicYear ?: "2024-25") }
    var enrollmentDate by remember { mutableStateOf(initial?.enrollmentDate ?: "2026-12-22") }
    var dob by remember { mutableStateOf(initial?.dateOfBirth ?: "2003-05-14") }
    var gender by remember { mutableStateOf(initial?.gender ?: "Male") }
    var address by remember { mutableStateOf(initial?.address ?: "Haldia, West Bengal") }
    var gpaText by remember { mutableStateOf(String.format(Locale.US, "%.2f", initial?.gpa ?: 8.0)) }
    var status by remember { mutableStateOf(initial?.parsedStatus ?: StudentStatus.ACTIVE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Enroll New Student" else "Edit Student Record") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (validationError != null) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(code, { code = it }, label = { Text("Student ID *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("form_student_code"))
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("form_student_name"))
                OutlinedTextField(email, { email = it }, label = { Text("Email *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth().testTag("form_student_email"))
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().testTag("form_student_phone"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dept, { dept = it.uppercase() }, label = { Text("Dept *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(course, { course = it.uppercase() }, label = { Text("Course *") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(semester, { semester = it.filter(Char::isDigit) }, label = { Text("Sem (1-16)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(gpaText, { gpaText = it }, label = { Text("GPA (0-10)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(regNo, { regNo = it }, label = { Text("Registration Number *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(academicYear, { academicYear = it }, label = { Text("Academic Yr") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(enrollmentDate, { enrollmentDate = it }, label = { Text("Enroll Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dob, { dob = it }, label = { Text("Date of Birth") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(gender, { gender = it }, label = { Text("Gender") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(address, { address = it }, label = { Text("Address") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Text("Status", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudentStatus.entries.take(2).forEach { st ->
                        val active = status == st
                        OutlinedButton(
                            onClick = { status = st },
                            border = BorderStroke(1.dp, if (active) BlueSecondary else MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(st.label, style = MaterialTheme.typography.labelSmall, color = if (active) BlueSecondary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudentStatus.entries.drop(2).forEach { st ->
                        val active = status == st
                        OutlinedButton(
                            onClick = { status = st },
                            border = BorderStroke(1.dp, if (active) BlueSecondary else MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(st.label, style = MaterialTheme.typography.labelSmall, color = if (active) BlueSecondary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sem = semester.toLongOrNull() ?: 0L
                    val gpa = gpaText.toDoubleOrNull() ?: -1.0
                    val err = when {
                        code.isBlank() -> "Student ID is required."
                        fullName.isBlank() -> "Full name is required."
                        !AcademicCalculator.isValidEmail(email) -> "Please enter a valid email address."
                        !AcademicCalculator.isValidPhone(phone) -> "Phone must contain 7 to 15 digits."
                        dept.isBlank() || course.isBlank() -> "Department and course are required."
                        regNo.isBlank() -> "Registration number is required."
                        sem !in 1L..16L -> "Semester must be between 1 and 16."
                        gpa !in 0.0..10.0 -> "GPA must be between 0.0 and 10.0."
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                    } else {
                        onSave(
                            Student(
                                studentCode = code.trim().uppercase(),
                                fullName = fullName.trim(),
                                email = email.trim(),
                                phone = phone.trim(),
                                dateOfBirth = dob.trim(),
                                gender = gender.trim(),
                                address = address.trim(),
                                departmentCode = dept.trim().uppercase(),
                                courseCode = course.trim().uppercase(),
                                academicYear = academicYear.trim(),
                                semester = sem,
                                registrationNumber = regNo.trim(),
                                enrollmentDate = enrollmentDate.trim(),
                                status = status.name,
                                gpa = gpa
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_student_button")
            ) {
                Text(if (initial == null) "Enroll" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
