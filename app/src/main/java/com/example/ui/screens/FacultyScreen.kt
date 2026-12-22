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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Faculty
import com.example.data.FacultyStatus
import com.example.ui.CampusUiState
import com.example.ui.components.CampusCard
import com.example.ui.components.ChipScroller
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ContextAction
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FlipCard3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.KebabPopMenu
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary

@Composable
fun FacultyScreen(
    state: CampusUiState,
    onSaveFaculty: (Faculty, String?) -> Unit,
    onDeleteFaculty: (Faculty) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf("All") }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Faculty?>(null) }
    var deleting by remember { mutableStateOf<Faculty?>(null) }
    val flippedStates = remember { mutableStateMapOf<String, Boolean>() }

    val deptOptions = remember(state.departments, state.faculty) {
        listOf("All") + (state.departments.map { it.code } + state.faculty.map { it.departmentCode })
            .filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = remember(state.faculty, search, selectedDept) {
        val q = search.trim().lowercase()
        state.faculty.filter { f ->
            (selectedDept == "All" || f.departmentCode == selectedDept) &&
                (q.isEmpty() || f.fullName.lowercase().contains(q) || f.facultyCode.lowercase().contains(q) || f.specialization.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search faculty, code, area...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, Modifier.size(20.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("faculty_search_input")
                )
                Button(
                    onClick = { editing = null; showDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("add_faculty_button")
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        item {
            ChipScroller(deptOptions, selectedDept, { selectedDept = it })
        }
        item {
            Text(
                "Tap any faculty card to 3D-flip for specialization & assigned subjects",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Badge,
                    title = "No faculty members found",
                    message = "Add professors and assign subjects to departments.",
                    actionLabel = "Add Faculty",
                    onAction = { editing = null; showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.facultyCode } }) { fac ->
                val isFlipped = flippedStates[fac.id.ifBlank { fac.facultyCode }] == true
                FlipCard3D(
                    flipped = isFlipped,
                    onFlip = {
                        val key = fac.id.ifBlank { fac.facultyCode }
                        flippedStates[key] = !isFlipped
                    },
                    front = {
                        CampusCard {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                InitialsAvatar(fac.initials, size = 44.dp, backgroundColor = BlueSecondary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(fac.fullName, style = MaterialTheme.typography.titleMedium)
                                    Text("${fac.designation} • ${fac.departmentCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(fac.parsedStatus.label, fac.status)
                                        Text(fac.facultyCode, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Icon(Icons.Rounded.Flip, "Flip card", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                KebabPopMenu(listOf(
                                    ContextAction("Edit / Assign", Icons.Rounded.Edit) { editing = fac; showDialog = true },
                                    ContextAction("Delete", Icons.Rounded.Delete, true) { deleting = fac }
                                ))
                            }
                        }
                    },
                    back = {
                        CampusCard {
                            Column(Modifier.padding(16.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(fac.fullName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
                                    StatusPill(fac.qualification.ifBlank { "Faculty" }, "INFO")
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Specialization: ${fac.specialization.ifBlank { "Not specified" }}", style = MaterialTheme.typography.bodySmall)
                                Text("Assigned Subjects: ${fac.assignedSubjects.ifBlank { "None assigned" }}", style = MaterialTheme.typography.bodySmall)
                                Text("Contact: ${fac.email} • ${fac.phone}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                )
            }
        }
        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showDialog) {
        FacultyFormDialog(
            initial = editing,
            onSave = { onSaveFaculty(it, editing?.id?.takeIf(String::isNotBlank)); showDialog = false },
            onDismiss = { showDialog = false }
        )
    }
    deleting?.let { fac ->
        ConfirmDeleteDialog("Delete Faculty", "Remove ${fac.fullName} from the directory?", { onDeleteFaculty(fac); deleting = null }, { deleting = null })
    }
}

@Composable
private fun FacultyFormDialog(initial: Faculty?, onSave: (Faculty) -> Unit, onDismiss: () -> Unit) {
    var code by remember { mutableStateOf(initial?.facultyCode ?: "") }
    var name by remember { mutableStateOf(initial?.fullName ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var desig by remember { mutableStateOf(initial?.designation ?: "Assistant Professor") }
    var dept by remember { mutableStateOf(initial?.departmentCode ?: "IT") }
    var spec by remember { mutableStateOf(initial?.specialization ?: "") }
    var subjects by remember { mutableStateOf(initial?.assignedSubjects ?: "") }
    var qual by remember { mutableStateOf(initial?.qualification ?: "Ph.D.") }
    var status by remember { mutableStateOf(initial?.parsedStatus ?: FacultyStatus.ACTIVE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Faculty Member" else "Edit / Assign Faculty") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedTextField(code, { code = it.uppercase(); validationError = null }, label = { Text("Faculty ID *") }, singleLine = true)
                OutlinedTextField(name, { name = it; validationError = null }, label = { Text("Full Name *") }, singleLine = true)
                OutlinedTextField(email, { email = it; validationError = null }, label = { Text("Email *") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(desig, { desig = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(dept, { dept = it.uppercase() }, label = { Text("Dept") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                OutlinedTextField(spec, { spec = it }, label = { Text("Specialization") }, singleLine = true)
                OutlinedTextField(subjects, { subjects = it }, label = { Text("Assigned Subjects (e.g. IT-501, IT-502)") }, singleLine = true)
                OutlinedTextField(qual, { qual = it }, label = { Text("Qualification") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FacultyStatus.entries.forEach { st ->
                        OutlinedButton(onClick = { status = st }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) {
                            Text(st.label, style = MaterialTheme.typography.labelSmall, fontWeight = if (status == st) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    code.isBlank() || name.isBlank() -> validationError = "Faculty ID and Full Name are required."
                    !com.example.data.AcademicCalculator.isValidEmail(email) -> validationError = "Enter a valid email address."
                    else -> onSave(Faculty(facultyCode = code, fullName = name, email = email, phone = phone, designation = desig, departmentCode = dept, specialization = spec, assignedSubjects = subjects, qualification = qual, joiningDate = initial?.joiningDate ?: "2020-07-01", status = status.name))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
