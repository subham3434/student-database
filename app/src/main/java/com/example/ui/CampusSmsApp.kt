package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LocalPreferences
import com.example.data.PreferencesManager
import com.example.ui.auth.performSignOut
import com.example.ui.components.BouncyTabIcon
import com.example.ui.components.BubbleToBarIndicator
import com.example.ui.components.DockItem
import com.example.ui.components.DockMagnifyBar
import com.example.ui.components.ExpandableBreadcrumb
import com.example.ui.components.HamburgerToXButton
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.RadialAction
import com.example.ui.components.RadialQuickMenu
import com.example.ui.components.SideRailMarker
import com.example.ui.screens.AcademicScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FacultyScreen
import com.example.ui.screens.NotificationCenterDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.launch

enum class CampusDestination(
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val breadcrumb: List<String>
) {
    DASHBOARD("Dashboard", "Home", Icons.Rounded.Dashboard, listOf("HIT Campus", "Dashboard")),
    STUDENTS("Students", "Students", Icons.Rounded.Group, listOf("HIT Campus", "Management", "Students")),
    ACADEMIC("Academic", "Academic", Icons.Rounded.School, listOf("HIT Campus", "Management", "Academic")),
    ATTENDANCE("Attendance", "Attend", Icons.Rounded.FactCheck, listOf("HIT Campus", "Management", "Attendance")),
    FACULTY("Faculty", "Faculty", Icons.Rounded.Badge, listOf("HIT Campus", "People", "Faculty")),
    REPORTS("Reports", "Reports", Icons.Rounded.Assessment, listOf("HIT Campus", "Analytics", "Reports")),
    SETTINGS("Settings", "Settings", Icons.Rounded.Settings, listOf("HIT Campus", "System", "Settings"))
}

@Composable
fun CampusSmsApp(
    viewModel: CampusViewModel,
    prefsManager: PreferencesManager,
    localPrefs: LocalPreferences
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentDest by remember { mutableStateOf(CampusDestination.DASHBOARD) }
    var radialExpanded by remember { mutableStateOf(false) }
    var pendingAddStudent by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Snackbar -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    // Back navigation returns to Dashboard from any secondary screen
    BackHandler(enabled = currentDest != CampusDestination.DASHBOARD || radialExpanded) {
        if (radialExpanded) radialExpanded = false
        else currentDest = CampusDestination.DASHBOARD
    }

    val navigate: (CampusDestination) -> Unit = { dest ->
        currentDest = dest
        radialExpanded = false
        if (drawerState.isOpen) scope.launch { drawerState.close() }
    }

    CompositionLocalProvider(LocalReducedMotion provides localPrefs.reducedMotion) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp

            val mainScaffoldContent: @Composable () -> Unit = {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isWide) {
                                    // 1. HAMBURGER TO X
                                    HamburgerToXButton(
                                        isOpen = drawerState.isOpen,
                                        onClick = {
                                            scope.launch {
                                                if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                            }
                                        }
                                    )
                                } else {
                                    // 3. SIDEBAR COLLAPSE TOGGLE
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                prefsManager.setSidebarCollapsed(!localPrefs.sidebarCollapsed)
                                            }
                                        },
                                        modifier = Modifier.testTag("sidebar_collapse_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (localPrefs.sidebarCollapsed) Icons.Rounded.Menu else Icons.AutoMirrored.Rounded.MenuOpen,
                                            contentDescription = "Toggle sidebar"
                                        )
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentDest.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    // 6. BREADCRUMB EXPAND
                                    ExpandableBreadcrumb(
                                        trail = currentDest.breadcrumb,
                                        onNavigateIndex = { idx ->
                                            if (idx == 0) navigate(CampusDestination.DASHBOARD)
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = { showNotifications = true },
                                    modifier = Modifier.testTag("topbar_notifications_btn")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (state.metrics.unreadNotifications > 0) {
                                                Badge { Text("${state.metrics.unreadNotifications}") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Notifications,
                                            contentDescription = "Notifications"
                                        )
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!isWide) {
                            if (localPrefs.showDockMagnify) {
                                // 9. DOCK MAGNIFY
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(bottom = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    DockMagnifyBar(
                                        items = listOf(
                                            CampusDestination.DASHBOARD,
                                            CampusDestination.STUDENTS,
                                            CampusDestination.ACADEMIC,
                                            CampusDestination.ATTENDANCE,
                                            CampusDestination.SETTINGS
                                        ).map { d ->
                                            DockItem(d.name, d.shortLabel, d.icon, currentDest == d) { navigate(d) }
                                        }
                                    )
                                }
                            } else {
                                // 2. BUBBLE TO BAR + 12. BOUNCY TAB ICONS
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 6.dp,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceAround,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(
                                            CampusDestination.DASHBOARD,
                                            CampusDestination.STUDENTS,
                                            CampusDestination.ACADEMIC,
                                            CampusDestination.ATTENDANCE,
                                            CampusDestination.SETTINGS
                                        ).forEach { d ->
                                            val active = currentDest == d
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { navigate(d) }
                                                    .padding(vertical = 6.dp)
                                                    .testTag("bottom_nav_${d.name.lowercase()}")
                                            ) {
                                                BouncyTabIcon(
                                                    icon = d.icon,
                                                    contentDescription = d.label,
                                                    active = active,
                                                    tint = if (active) BlueSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    size = 22.dp
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = d.shortLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) BlueSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                BubbleToBarIndicator(active = active)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        // 4. RADIAL MENU
                        RadialQuickMenu(
                            expanded = radialExpanded,
                            onToggle = { radialExpanded = !radialExpanded },
                            actions = listOf(
                                RadialAction("Add Student", Icons.Rounded.PersonAdd, BlueSecondary) {
                                    pendingAddStudent = true
                                    navigate(CampusDestination.STUDENTS)
                                },
                                RadialAction("Attendance", Icons.Rounded.FactCheck, StatusSuccess) {
                                    navigate(CampusDestination.ATTENDANCE)
                                },
                                RadialAction("Faculty", Icons.Rounded.Badge, NavyPrimary) {
                                    navigate(CampusDestination.FACULTY)
                                },
                                RadialAction("Reports", Icons.Rounded.Assessment, StatusWarning) {
                                    navigate(CampusDestination.REPORTS)
                                }
                            )
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = currentDest,
                            transitionSpec = {
                                if (localPrefs.reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                else fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                            },
                            label = "main_screen_transition"
                        ) { dest ->
                            when (dest) {
                                CampusDestination.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    onNavigateStudents = { navigate(CampusDestination.STUDENTS) },
                                    onNavigateAttendance = { navigate(CampusDestination.ATTENDANCE) },
                                    onNavigateFaculty = { navigate(CampusDestination.FACULTY) },
                                    onNavigateAcademic = { navigate(CampusDestination.ACADEMIC) },
                                    onNavigateReports = { navigate(CampusDestination.REPORTS) },
                                    onSeedSampleData = viewModel::seedSampleCampusData,
                                    onMarkAllRead = viewModel::markAllNotificationsRead,
                                    onOpenAddStudent = {
                                        pendingAddStudent = true
                                        navigate(CampusDestination.STUDENTS)
                                    }
                                )
                                CampusDestination.STUDENTS -> StudentsScreen(
                                    state = state,
                                    openAddImmediately = pendingAddStudent,
                                    onConsumeOpenAdd = { pendingAddStudent = false },
                                    onSaveStudent = viewModel::saveStudent,
                                    onDeleteStudent = viewModel::deleteStudent,
                                    onDeleteBulk = viewModel::deleteStudentsBulk,
                                    buildCsv = viewModel::buildStudentsCsv
                                )
                                CampusDestination.ACADEMIC -> AcademicScreen(
                                    state = state,
                                    onSaveDepartment = viewModel::saveDepartment,
                                    onDeleteDepartment = viewModel::deleteDepartment,
                                    onSaveCourse = viewModel::saveCourse,
                                    onDeleteCourse = viewModel::deleteCourse,
                                    onSaveSubject = viewModel::saveSubject,
                                    onDeleteSubject = viewModel::deleteSubject,
                                    onSaveExam = viewModel::saveExamination,
                                    onDeleteExam = viewModel::deleteExamination,
                                    onSaveMark = viewModel::saveMark,
                                    onDeleteMark = viewModel::deleteMark
                                )
                                CampusDestination.ATTENDANCE -> AttendanceScreen(
                                    state = state,
                                    onSaveBatch = viewModel::saveAttendanceBatch,
                                    onDeleteAttendance = viewModel::deleteAttendance
                                )
                                CampusDestination.FACULTY -> FacultyScreen(
                                    state = state,
                                    onSaveFaculty = viewModel::saveFaculty,
                                    onDeleteFaculty = viewModel::deleteFaculty
                                )
                                CampusDestination.REPORTS -> ReportsScreen(
                                    state = state,
                                    studentsCsv = { viewModel.buildStudentsCsv() },
                                    attendanceCsv = viewModel::buildAttendanceCsv,
                                    academicCsv = viewModel::buildAcademicCsv,
                                    departmentsCsv = viewModel::buildDepartmentsCsv
                                )
                                CampusDestination.SETTINGS -> SettingsScreen(
                                    state = state,
                                    localPrefs = localPrefs,
                                    userEmail = viewModel.userEmail,
                                    onSaveProfile = viewModel::updateProfile,
                                    onSwitchRole = viewModel::switchWorkspaceMode,
                                    onSetDarkMode = { enabled -> scope.launch { prefsManager.setDarkMode(enabled) } },
                                    onSetReducedMotion = { enabled -> scope.launch { prefsManager.setReducedMotion(enabled) } },
                                    onSetSidebarCollapsed = { collapsed -> scope.launch { prefsManager.setSidebarCollapsed(collapsed) } },
                                    onSetShowDock = { show -> scope.launch { prefsManager.setShowDockMagnify(show) } },
                                    onSeedSampleData = viewModel::seedSampleCampusData,
                                    onSignOut = { performSignOut(credentialManager, scope) }
                                )
                            }
                        }
                    }
                }
            }

            if (isWide) {
                // 3. COLLAPSIBLE SIDEBAR + 13. SIDE RAIL MARKER
                val sidebarWidth by animateDpAsState(
                    targetValue = if (localPrefs.sidebarCollapsed) 76.dp else 232.dp,
                    animationSpec = if (localPrefs.reducedMotion) tween(0) else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "sidebar_width"
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .width(sidebarWidth)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NavyPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.School, "CampusSMS", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                AnimatedVisibility(!localPrefs.sidebarCollapsed) {
                                    Column(Modifier.padding(start = 10.dp)) {
                                        Text("CampusSMS", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text("HIT Portal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                            }
                            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SideRailMarker(activeIndex = currentDest.ordinal, itemHeight = 52.dp)
                                Column {
                                    CampusDestination.entries.forEach { d ->
                                        val active = currentDest == d
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .clickable { navigate(d) }
                                                .padding(horizontal = 24.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = d.icon,
                                                contentDescription = d.label,
                                                tint = if (active) BlueSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            AnimatedVisibility(!localPrefs.sidebarCollapsed) {
                                                Text(
                                                    text = d.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (active) BlueSecondary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(start = 14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        mainScaffoldContent()
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            modifier = Modifier.width(276.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(NavyPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.School, "CampusSMS", tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("CampusSMS", style = MaterialTheme.typography.titleLarge)
                                        Text("Haldia Institute of Technology", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(8.dp))
                            Box {
                                SideRailMarker(activeIndex = currentDest.ordinal, itemHeight = 52.dp)
                                Column {
                                    CampusDestination.entries.forEach { d ->
                                        val active = currentDest == d
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .clickable { navigate(d) }
                                                .padding(horizontal = 20.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = d.icon,
                                                contentDescription = d.label,
                                                tint = if (active) BlueSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(Modifier.width(14.dp))
                                            Text(
                                                text = d.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                color = if (active) BlueSecondary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    content = mainScaffoldContent
                )
            }
        }
    }

    if (showNotifications) {
        NotificationCenterDialog(
            notifications = state.notifications,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onDismiss = { showNotifications = false }
        )
    }
}
