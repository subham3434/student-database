package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AcademicCalculator
import com.example.data.Course
import com.example.data.Department
import com.example.data.ExamStatus
import com.example.data.ExamType
import com.example.data.Examination
import com.example.data.MarkRecord
import com.example.data.Subject
import com.example.data.SubjectType
import com.example.ui.CampusUiState
import com.example.ui.components.BouncyTabIcon
import com.example.ui.components.CampusCard
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ContextAction
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KebabPopMenu
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

@Composable
fun AcademicScreen(
    state: CampusUiState,
    onSaveDepartment: (Department, String?) -> Unit,
    onDeleteDepartment: (Department) -> Unit,
    onSaveCourse: (Course, String?) -> Unit,
    onDeleteCourse: (Course) -> Unit,
    onSaveSubject: (Subject, String?) -> Unit,
    onDeleteSubject: (Subject) -> Unit,
    onSaveExam: (Examination, String?) -> Unit,
    onDeleteExam: (Examination) -> Unit,
    onSaveMark: (MarkRecord, Long) -> Unit,
    onDeleteMark: (MarkRecord) -> Unit
) {
    val tabs = listOf(
        "Departments" to Icons.Rounded.AccountBalance,
        "Courses" to Icons.Rounded.MenuBook,
        "Subjects" to Icons.Rounded.Book,
        "Exams" to Icons.Rounded.EventNote,
        "Marks" to Icons.Rounded.Grade
    )
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    var deptDialog by remember { mutableStateOf<Pair<Boolean, Department?>>(false to null) }
    var courseDialog by remember { mutableStateOf<Pair<Boolean, Course?>>(false to null) }
    var subjectDialog by remember { mutableStateOf<Pair<Boolean, Subject?>>(false to null) }
    var examDialog by remember { mutableStateOf<Pair<Boolean, Examination?>>(false to null) }
    var showMarkDialog by remember { mutableStateOf(false) }

    var deleteDept by remember { mutableStateOf<Department?>(null) }
    var deleteCourse by remember { mutableStateOf<Course?>(null) }
    var deleteSubject by remember { mutableStateOf<Subject?>(null) }
    var deleteExam by remember { mutableStateOf<Examination?>(null) }
    var deleteMark by remember { mutableStateOf<MarkRecord?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // 15. SWIPE TABS + 12. BOUNCY TAB ICONS
        ScrollableTabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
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
                            Text(label, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium)
                        }
                    },
                    modifier = Modifier.testTag("academic_tab_${label.lowercase()}")
                )
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (page) {
                                0 -> "${state.departments.size} Departments"
                                1 -> "${state.courses.size} Courses"
                                2 -> "${state.subjects.size} Subjects"
                                3 -> "${state.examinations.size} Examinations"
                                else -> "${state.marks.size} Mark Entries"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(
                            onClick = {
                                when (page) {
                                    0 -> deptDialog = true to null
                                    1 -> courseDialog = true to null
                                    2 -> subjectDialog = true to null
                                    3 -> examDialog = true to null
                                    else -> showMarkDialog = true
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("academic_add_btn_$page")
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add ${tabs[page].first.removeSuffix("s")}")
                        }
                    }
                }

                when (page) {
                    0 -> if (state.departments.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.AccountBalance, "No departments", "Create academic departments like IT, CSE, ECE.") }
                    } else items(state.departments, key = { it.id.ifBlank { it.code } }) { dept ->
                        val enrolled = state.students.count { it.departmentCode == dept.code }
                        val facCount = state.faculty.count { it.departmentCode == dept.code }
                        CampusCard {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(dept.code, "INFO")
                                        Text(dept.name, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("HOD: ${dept.hodName} • Est. ${dept.establishedYear}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("$enrolled/${dept.studentCapacity} students • $facCount faculty", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.secondary)
                                }
                                KebabPopMenu(listOf(
                                    ContextAction("Edit", Icons.Rounded.Edit) { deptDialog = true to dept },
                                    ContextAction("Delete", Icons.Rounded.Delete, true) { deleteDept = dept }
                                ))
                            }
                        }
                    }

                    1 -> if (state.courses.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.MenuBook, "No courses", "Add degree programs such as B.Tech IT.") }
                    } else items(state.courses, key = { it.id.ifBlank { it.code } }) { crs ->
                        CampusCard {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(crs.code, "INFO")
                                        Text(crs.name, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("Dept: ${crs.departmentCode} • ${crs.durationYears} yrs (${crs.totalSemesters} semesters) • ${crs.credits} credits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                KebabPopMenu(listOf(
                                    ContextAction("Edit", Icons.Rounded.Edit) { courseDialog = true to crs },
                                    ContextAction("Delete", Icons.Rounded.Delete, true) { deleteCourse = crs }
                                ))
                            }
                        }
                    }

                    2 -> if (state.subjects.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.Book, "No subjects", "Add core, elective, or lab subjects.") }
                    } else items(state.subjects, key = { it.id.ifBlank { it.code } }) { sub ->
                        CampusCard {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(sub.code, "INFO")
                                        StatusPill(sub.parsedType.label, if (sub.parsedType == SubjectType.LAB) "WARNING" else "SUCCESS")
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(sub.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${sub.departmentCode} • Sem ${sub.semester} • ${sub.credits} credits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                KebabPopMenu(listOf(
                                    ContextAction("Edit", Icons.Rounded.Edit) { subjectDialog = true to sub },
                                    ContextAction("Delete", Icons.Rounded.Delete, true) { deleteSubject = sub }
                                ))
                            }
                        }
                    }

                    3 -> if (state.examinations.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.EventNote, "No examinations", "Schedule mid-sem, end-sem, or practical exams.") }
                    } else items(state.examinations, key = { it.id.ifBlank { it.title } }) { exam ->
                        CampusCard {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(exam.parsedStatus.label, exam.status)
                                        StatusPill(exam.parsedType.label, "INFO")
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(exam.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${exam.subjectCode} • Date: ${exam.examDate} • Max ${exam.maxMarks} (Pass ${exam.passMarks})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                KebabPopMenu(listOf(
                                    ContextAction("Edit", Icons.Rounded.Edit) { examDialog = true to exam },
                                    ContextAction("Delete", Icons.Rounded.Delete, true) { deleteExam = exam }
                                ))
                            }
                        }
                    }

                    else -> if (state.marks.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.Grade, "No marks recorded", "Record student marks to auto-calculate grades & GPA points.") }
                    } else items(state.marks, key = { it.id.ifBlank { "${it.examId}_${it.studentCode}" } }) { mark ->
                        CampusCard {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(mark.studentName, style = MaterialTheme.typography.titleMedium)
                                    Text("${mark.examTitle} • ${mark.subjectCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill("Grade ${mark.grade}", mark.grade)
                                        Text("${mark.marksObtained}/${mark.maxMarks} (GP ${mark.gradePoint})", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
                                    }
                                }
                                KebabPopMenu(listOf(
                                    ContextAction("Delete", Icons.Rounded.Delete, true) { deleteMark = mark }
                                ))
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(84.dp)) }
            }
        }
    }

    if (deptDialog.first) {
        DepartmentDialog(deptDialog.second, onSave = { onSaveDepartment(it, deptDialog.second?.id?.takeIf(String::isNotBlank)); deptDialog = false to null }, onDismiss = { deptDialog = false to null })
    }
    if (courseDialog.first) {
        CourseDialog(courseDialog.second, onSave = { onSaveCourse(it, courseDialog.second?.id?.takeIf(String::isNotBlank)); courseDialog = false to null }, onDismiss = { courseDialog = false to null })
    }
    if (subjectDialog.first) {
        SubjectDialog(subjectDialog.second, onSave = { onSaveSubject(it, subjectDialog.second?.id?.takeIf(String::isNotBlank)); subjectDialog = false to null }, onDismiss = { subjectDialog = false to null })
    }
    if (examDialog.first) {
        ExamDialog(examDialog.second, onSave = { onSaveExam(it, examDialog.second?.id?.takeIf(String::isNotBlank)); examDialog = false to null }, onDismiss = { examDialog = false to null })
    }
    if (showMarkDialog) {
        MarkEntryDialog(state = state, onSave = { m, pass -> onSaveMark(m, pass); showMarkDialog = false }, onDismiss = { showMarkDialog = false })
    }

    deleteDept?.let { ConfirmDeleteDialog("Delete Department", "Delete ${it.name}?", { onDeleteDepartment(it); deleteDept = null }, { deleteDept = null }) }
    deleteCourse?.let { ConfirmDeleteDialog("Delete Course", "Delete ${it.name}?", { onDeleteCourse(it); deleteCourse = null }, { deleteCourse = null }) }
    deleteSubject?.let { ConfirmDeleteDialog("Delete Subject", "Delete ${it.name}?", { onDeleteSubject(it); deleteSubject = null }, { deleteSubject = null }) }
    deleteExam?.let { ConfirmDeleteDialog("Delete Examination", "Delete ${it.title}?", { onDeleteExam(it); deleteExam = null }, { deleteExam = null }) }
    deleteMark?.let { ConfirmDeleteDialog("Delete Mark Record", "Delete mark for ${it.studentName}?", { onDeleteMark(it); deleteMark = null }, { deleteMark = null }) }
}

@Composable
private fun DepartmentDialog(initial: Department?, onSave: (Department) -> Unit, onDismiss: () -> Unit) {
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var hod by remember { mutableStateOf(initial?.hodName ?: "") }
    var cap by remember { mutableStateOf((initial?.studentCapacity ?: 120L).toString()) }
    var year by remember { mutableStateOf((initial?.establishedYear ?: 1998L).toString()) }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Department" else "Edit Department") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(code, { code = it.uppercase(); validationError = null }, label = { Text("Code (e.g. IT)") }, singleLine = true)
                OutlinedTextField(name, { name = it; validationError = null }, label = { Text("Department Name") }, singleLine = true)
                OutlinedTextField(hod, { hod = it; validationError = null }, label = { Text("Head of Department") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cap, { cap = it.filter(Char::isDigit); validationError = null }, label = { Text("Capacity") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(year, { year = it.filter(Char::isDigit); validationError = null }, label = { Text("Est. Year") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, maxLines = 2)
                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val capVal = cap.toLongOrNull()
                val yearVal = year.toLongOrNull()
                when {
                    code.isBlank() -> validationError = "Department code is required."
                    name.isBlank() -> validationError = "Department name is required."
                    hod.isBlank() -> validationError = "Head of Department is required."
                    capVal == null || capVal !in 1L..10000L -> validationError = "Capacity must be between 1 and 10000."
                    yearVal == null || yearVal !in 1900L..2100L -> validationError = "Enter a valid year (1900–2100)."
                    else -> onSave(Department(code = code.trim(), name = name.trim(), hodName = hod.trim(), description = desc.trim(), studentCapacity = capVal, establishedYear = yearVal))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CourseDialog(initial: Course?, onSave: (Course) -> Unit, onDismiss: () -> Unit) {
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var dept by remember { mutableStateOf(initial?.departmentCode ?: "IT") }
    var yrs by remember { mutableStateOf((initial?.durationYears ?: 4L).toString()) }
    var sems by remember { mutableStateOf((initial?.totalSemesters ?: 8L).toString()) }
    var creds by remember { mutableStateOf((initial?.credits ?: 160L).toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Course" else "Edit Course") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(code, { code = it.uppercase(); validationError = null }, label = { Text("Course Code") }, singleLine = true)
                OutlinedTextField(name, { name = it; validationError = null }, label = { Text("Course Name") }, singleLine = true)
                OutlinedTextField(dept, { dept = it.uppercase(); validationError = null }, label = { Text("Department Code") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(yrs, { yrs = it.filter(Char::isDigit); validationError = null }, label = { Text("Years") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(sems, { sems = it.filter(Char::isDigit); validationError = null }, label = { Text("Sems") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(creds, { creds = it.filter(Char::isDigit); validationError = null }, label = { Text("Credits") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val yrsVal = yrs.toLongOrNull()
                val semsVal = sems.toLongOrNull()
                val credsVal = creds.toLongOrNull()
                when {
                    code.isBlank() -> validationError = "Course code is required."
                    name.isBlank() -> validationError = "Course name is required."
                    dept.isBlank() -> validationError = "Department code is required."
                    yrsVal == null || yrsVal !in 1L..8L -> validationError = "Years must be between 1 and 8."
                    semsVal == null || semsVal !in 1L..16L -> validationError = "Semesters must be between 1 and 16."
                    credsVal == null || credsVal !in 0L..400L -> validationError = "Credits must be between 0 and 400."
                    else -> onSave(Course(code = code.trim(), name = name.trim(), departmentCode = dept.trim(), durationYears = yrsVal, totalSemesters = semsVal, credits = credsVal))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SubjectDialog(initial: Subject?, onSave: (Subject) -> Unit, onDismiss: () -> Unit) {
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var dept by remember { mutableStateOf(initial?.departmentCode ?: "IT") }
    var course by remember { mutableStateOf(initial?.courseCode ?: "BTECH-IT") }
    var sem by remember { mutableStateOf((initial?.semester ?: 5L).toString()) }
    var credits by remember { mutableStateOf((initial?.credits ?: 4L).toString()) }
    var type by remember { mutableStateOf(initial?.parsedType ?: SubjectType.CORE) }
    var validationError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Subject" else "Edit Subject") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(code, { code = it.uppercase(); validationError = null }, label = { Text("Subject Code") }, singleLine = true)
                OutlinedTextField(name, { name = it; validationError = null }, label = { Text("Subject Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dept, { dept = it.uppercase(); validationError = null }, label = { Text("Dept") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(course, { course = it.uppercase(); validationError = null }, label = { Text("Course") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sem, { sem = it.filter(Char::isDigit); validationError = null }, label = { Text("Sem") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(credits, { credits = it.filter(Char::isDigit); validationError = null }, label = { Text("Credits") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubjectType.entries.forEach { t ->
                        OutlinedButton(onClick = { type = t }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) {
                            Text(t.label, style = MaterialTheme.typography.labelSmall, fontWeight = if (type == t) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val semVal = sem.toLongOrNull()
                val credsVal = credits.toLongOrNull()
                when {
                    code.isBlank() -> validationError = "Subject code is required."
                    name.isBlank() -> validationError = "Subject name is required."
                    dept.isBlank() -> validationError = "Department code is required."
                    course.isBlank() -> validationError = "Course code is required."
                    semVal == null || semVal !in 1L..16L -> validationError = "Semester must be between 1 and 16."
                    credsVal == null || credsVal !in 1L..20L -> validationError = "Credits must be between 1 and 20."
                    else -> onSave(Subject(code = code.trim(), name = name.trim(), departmentCode = dept.trim(), courseCode = course.trim(), semester = semVal, credits = credsVal, subjectType = type.name))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ExamDialog(initial: Examination?, onSave: (Examination) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subject by remember { mutableStateOf(initial?.subjectCode ?: "IT-501") }
    var dept by remember { mutableStateOf(initial?.departmentCode ?: "IT") }
    var date by remember { mutableStateOf(initial?.examDate ?: "2026-12-28") }
    var maxMarks by remember { mutableStateOf((initial?.maxMarks ?: 100L).toString()) }
    var passMarks by remember { mutableStateOf((initial?.passMarks ?: 40L).toString()) }
    var type by remember { mutableStateOf(initial?.parsedType ?: ExamType.MID_SEM) }
    var status by remember { mutableStateOf(initial?.parsedStatus ?: ExamStatus.UPCOMING) }
    var validationError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Schedule Examination" else "Edit Examination") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it; validationError = null }, label = { Text("Exam Title") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it.uppercase(); validationError = null }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(dept, { dept = it.uppercase(); validationError = null }, label = { Text("Dept") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(date, { date = it; validationError = null }, label = { Text("Exam Date (YYYY-MM-DD)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(maxMarks, { maxMarks = it.filter(Char::isDigit); validationError = null }, label = { Text("Max Marks") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(passMarks, { passMarks = it.filter(Char::isDigit); validationError = null }, label = { Text("Pass Marks") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExamType.entries.forEach { t ->
                        OutlinedButton(onClick = { type = t }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) {
                            Text(t.label, style = MaterialTheme.typography.labelSmall, fontWeight = if (type == t) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExamStatus.entries.forEach { s ->
                        OutlinedButton(onClick = { status = s }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) {
                            Text(s.label, style = MaterialTheme.typography.labelSmall, fontWeight = if (status == s) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val mx = maxMarks.toLongOrNull()
                val ps = passMarks.toLongOrNull()
                when {
                    title.isBlank() -> validationError = "Examination title is required."
                    subject.isBlank() -> validationError = "Subject code is required."
                    dept.isBlank() -> validationError = "Department code is required."
                    date.trim().length < 4 -> validationError = "Enter a valid exam date (YYYY-MM-DD)."
                    mx == null || mx !in 1L..1000L -> validationError = "Max marks must be between 1 and 1000."
                    ps == null || ps !in 0L..mx -> validationError = "Pass marks must be between 0 and $mx."
                    else -> onSave(Examination(title = title.trim(), courseCode = "BTECH-${dept.trim()}", departmentCode = dept.trim(), semester = 5L, subjectCode = subject.trim(), examDate = date.trim(), maxMarks = mx, passMarks = ps, examType = type.name, status = status.name))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun MarkEntryDialog(
    state: CampusUiState,
    onSave: (MarkRecord, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val exams = state.examinations
    val students = state.students
    var examIdx by remember { mutableIntStateOf(0) }
    var stuIdx by remember { mutableIntStateOf(0) }
    var marksText by remember { mutableStateOf("85") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val safeExamIdx = if (exams.isEmpty()) 0 else examIdx.coerceIn(0, exams.lastIndex)
    val safeStuIdx = if (students.isEmpty()) 0 else stuIdx.coerceIn(0, students.lastIndex)
    val selectedExam = exams.getOrNull(safeExamIdx)
    val selectedStu = students.getOrNull(safeStuIdx)
    val preview = selectedExam?.let {
        val parsed = marksText.toDoubleOrNull()
        if (parsed != null && parsed in 0.0..it.maxMarks.toDouble()) {
            AcademicCalculator.computeGrade(parsed, it.maxMarks, it.passMarks)
        } else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter Student Marks") },
        text = {
            if (exams.isEmpty() || students.isEmpty()) {
                Text("Add at least one examination and one student first.")
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Examination: ${selectedExam?.title}", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { examIdx = (safeExamIdx - 1 + exams.size) % exams.size; validationError = null }) { Text("Prev Exam") }
                        OutlinedButton(onClick = { examIdx = (safeExamIdx + 1) % exams.size; validationError = null }) { Text("Next Exam") }
                    }
                    Text("Student: ${selectedStu?.fullName} (${selectedStu?.studentCode})", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { stuIdx = (safeStuIdx - 1 + students.size) % students.size; validationError = null }) { Text("Prev Student") }
                        OutlinedButton(onClick = { stuIdx = (safeStuIdx + 1) % students.size; validationError = null }) { Text("Next Student") }
                    }
                    OutlinedTextField(
                        value = marksText,
                        onValueChange = { marksText = it; validationError = null },
                        label = { Text("Marks Obtained (Max ${selectedExam?.maxMarks ?: 100})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    if (preview != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill("Auto Grade: ${preview.grade}", preview.grade)
                            Text("GP ${preview.gradePoint} • ${if (preview.passed) "PASS" else "FAIL"}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    validationError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedExam != null && selectedStu != null,
                onClick = {
                    val ex = selectedExam ?: return@Button
                    val st = selectedStu ?: return@Button
                    val score = marksText.toDoubleOrNull()
                    if (score == null || score !in 0.0..ex.maxMarks.toDouble()) {
                        validationError = "Enter marks between 0 and ${ex.maxMarks}."
                        return@Button
                    }
                    val g = AcademicCalculator.computeGrade(score, ex.maxMarks, ex.passMarks)
                    onSave(
                        MarkRecord(
                            examId = ex.id.ifBlank { ex.subjectCode },
                            examTitle = ex.title,
                            studentId = st.id.ifBlank { st.studentCode },
                            studentCode = st.studentCode,
                            studentName = st.fullName,
                            departmentCode = st.departmentCode,
                            subjectCode = ex.subjectCode,
                            marksObtained = score,
                            maxMarks = ex.maxMarks,
                            grade = g.grade,
                            gradePoint = g.gradePoint,
                            passed = g.passed
                        ),
                        ex.passMarks
                    )
                }
            ) { Text("Record Marks") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
