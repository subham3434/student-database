package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LocalPreferences
import com.example.data.WorkspaceMode
import com.example.ui.CampusUiState
import com.example.ui.components.CampusCard
import com.example.ui.components.DrillDownContainer
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.StatusDanger

private enum class SettingsSubPage(val title: String) {
    ROOT("Settings"),
    ACCOUNT("Account & Profile"),
    ROLES("Role Permissions"),
    NOTIFICATIONS("Notifications"),
    PREFERENCES("System & Motion")
}

@Composable
fun SettingsScreen(
    state: CampusUiState,
    localPrefs: LocalPreferences,
    userEmail: String,
    onSaveProfile: (String, String, String, WorkspaceMode, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSwitchRole: (WorkspaceMode) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetSidebarCollapsed: (Boolean) -> Unit,
    onSetShowDock: (Boolean) -> Unit,
    onSeedSampleData: () -> Unit,
    onSignOut: () -> Unit
) {
    var currentPage by remember { mutableStateOf(SettingsSubPage.ROOT) }
    val p = state.profile

    var displayName by remember(p?.displayName) { mutableStateOf(p?.displayName ?: "Subham Ranjan Basak") }
    var institution by remember(p?.institution) { mutableStateOf(p?.institution ?: "Haldia Institute of Technology") }
    var department by remember(p?.department) { mutableStateOf(p?.department ?: "Information Technology") }
    var emailNotif by remember(p?.emailNotifications) { mutableStateOf(p?.emailNotifications ?: true) }
    var attAlerts by remember(p?.attendanceAlerts) { mutableStateOf(p?.attendanceAlerts ?: true) }
    var examRem by remember(p?.examReminders) { mutableStateOf(p?.examReminders ?: true) }
    val mode = p?.parsedMode ?: WorkspaceMode.ADMIN

    // 10. DRILL-DOWN MENU animated transitions
    DrillDownContainer(
        depth = if (currentPage == SettingsSubPage.ROOT) 0 else 1,
        stateKey = currentPage,
        modifier = Modifier.fillMaxSize()
    ) { page ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (page != SettingsSubPage.ROOT) {
                item {
                    TextButton(
                        onClick = { currentPage = SettingsSubPage.ROOT },
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back to Settings")
                    }
                }
            }

            when (page) {
                SettingsSubPage.ROOT -> {
                    item {
                        CampusCard {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                val initials = displayName.split(" ").filter(String::isNotBlank).take(2).joinToString("") { it.first().uppercase() }.ifBlank { "SR" }
                                InitialsAvatar(initials, size = 50.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(userEmail.ifBlank { "Signed in with Google" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    StatusPill(mode.label, "INFO")
                                }
                            }
                        }
                    }

                    item {
                        CampusCard {
                            Column {
                                SettingsMenuRow(Icons.Rounded.AccountCircle, "Account & Profile", "Display name, institution, department") {
                                    currentPage = SettingsSubPage.ACCOUNT
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SettingsMenuRow(Icons.Rounded.AdminPanelSettings, "Role Permissions", "Switch Admin / Faculty / Student view") {
                                    currentPage = SettingsSubPage.ROLES
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SettingsMenuRow(Icons.Rounded.Notifications, "Notification Settings", "Attendance alerts, exam reminders") {
                                    currentPage = SettingsSubPage.NOTIFICATIONS
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SettingsMenuRow(Icons.Rounded.Tune, "System & Animation Preferences", "Dark mode, Dock magnify, Reduced motion") {
                                    currentPage = SettingsSubPage.PREFERENCES
                                }
                            }
                        }
                    }

                    item {
                        CampusCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Workspace Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Seed or refresh the Haldia Institute of Technology sample dataset directly inside Cloud Firestore.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onSeedSampleData,
                                    enabled = !state.isSeeding,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("settings_seed_btn")
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (state.isSeeding) "Seeding..." else "Load / Refresh HIT Sample Data")
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }

                SettingsSubPage.ACCOUNT -> {
                    item {
                        CampusCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Account & Profile", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(displayName, { displayName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(institution, { institution = it }, label = { Text("Institution") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(department, { department = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onSaveProfile(displayName, institution, department, mode, emailNotif, attAlerts, examRem, localPrefs.reducedMotion, localPrefs.sidebarCollapsed)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("save_profile_btn")
                                ) {
                                    Text("Save Profile")
                                }
                            }
                        }
                    }
                }

                SettingsSubPage.ROLES -> {
                    item {
                        CampusCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Workspace Role Mode", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Preview how CampusSMS surfaces permissions across roles. Firestore security rules enforce strict owner isolation on the backend.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                WorkspaceMode.entries.forEach { m ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSwitchRole(m) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = mode == m, onClick = { onSwitchRole(m) })
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(m.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSubPage.NOTIFICATIONS -> {
                    item {
                        CampusCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Notification Preferences", style = MaterialTheme.typography.titleLarge)
                                ToggleRow("Email Notifications", "Receive enrollment & profile updates", emailNotif) { emailNotif = it }
                                ToggleRow("Attendance Alerts", "Flag students falling below 75%", attAlerts) { attAlerts = it }
                                ToggleRow("Examination Reminders", "Upcoming mid-sem & end-sem schedule", examRem) { examRem = it }
                                Button(
                                    onClick = {
                                        onSaveProfile(displayName, institution, department, mode, emailNotif, attAlerts, examRem, localPrefs.reducedMotion, localPrefs.sidebarCollapsed)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Save Notification Settings")
                                }
                            }
                        }
                    }
                }

                SettingsSubPage.PREFERENCES -> {
                    item {
                        CampusCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Appearance & Motion", style = MaterialTheme.typography.titleLarge)
                                ToggleRow("Dark Theme", "Use high-contrast dark slate surfaces", localPrefs.darkMode, onSetDarkMode)
                                ToggleRow("Collapse Tablet Sidebar", "Persist compact icon-only rail on wide screens", localPrefs.sidebarCollapsed, onSetSidebarCollapsed)
                                ToggleRow("Floating Dock Magnify Bar", "Show macOS-style magnifying dock on mobile", localPrefs.showDockMagnify, onSetShowDock)
                                ToggleRow("Reduced Motion", "Respect prefers-reduced-motion accessibility", localPrefs.reducedMotion, onSetReducedMotion)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = BlueSecondary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
