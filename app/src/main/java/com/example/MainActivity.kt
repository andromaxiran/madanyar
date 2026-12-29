package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.PinAuthDialog
import com.example.ui.screens.*
import com.example.ui.state.MadanViewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.collectLatest

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    BottomTab("dashboard", "داشبورد", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    BottomTab("operations", "عملیات", Icons.Filled.Construction, Icons.Outlined.Construction),
    BottomTab("reports", "گزارش", Icons.Filled.PictureAsPdf, Icons.Outlined.PictureAsPdf),
    BottomTab("analytics", "تحلیل", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    BottomTab("management", "مدیریت", Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : FragmentActivity() {
    private val viewModel: MadanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            MyApplicationTheme(darkTheme = state.preferences.darkMode) {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: "dashboard"
                val snackbarHostState = remember { SnackbarHostState() }
                var showDatePicker by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    viewModel.messages.collectLatest { msg ->
                        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                    }
                }

                val showBottomChrome = currentRoute in mainTabs.map { it.route }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail && showBottomChrome) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                            ) {
                                Spacer(Modifier.height(12.dp))
                                mainTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo("dashboard") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (!useRail && showBottomChrome) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        mainTabs.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    navController.navigate(tab.route) {
                                                        popUpTo("dashboard") { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                                label = { Text(tab.label, maxLines = 1) }
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = "dashboard",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                composable("dashboard") {
                                    DashboardScreen(
                                        state = state,
                                        onPrevDay = { viewModel.shiftDate(-1) },
                                        onNextDay = { viewModel.shiftDate(1) },
                                        onPickDate = { showDatePicker = true },
                                        onSelectMine = viewModel::selectMine,
                                        onNavigateRoute = { route ->
                                            if (route in mainTabs.map { it.route }) {
                                                navController.navigate(route) {
                                                    popUpTo("dashboard") { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            } else {
                                                navController.navigate(route)
                                            }
                                        },
                                        onCopyYesterday = viewModel::copyPreviousDay,
                                        onLoadSampleData = viewModel::loadSampleData,
                                        onLockNow = viewModel::lockAppNow
                                    )
                                }
                                composable("operations") {
                                    OperationsHubScreen(
                                        state = state,
                                        onNavigate = { navController.navigate(it) }
                                    )
                                }
                                composable("machines") {
                                    MachinesScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSave = viewModel::saveMachineLog,
                                        onDelete = viewModel::deleteMachineLog
                                    )
                                }
                                composable("boreholes") {
                                    BoreholesScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSaveBorehole = viewModel::saveBorehole,
                                        onDeleteBorehole = viewModel::deleteBorehole,
                                        onSaveGeoLog = viewModel::saveGeologyLog,
                                        onDeleteGeoLog = viewModel::deleteGeologyLog
                                    )
                                }
                                composable("blasting") {
                                    BlastingScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSave = viewModel::saveBlastingLog,
                                        onDelete = viewModel::deleteBlastingLog,
                                        onVerifyPin = { pin -> viewModel.verifyPinForUnlock(pin, requireBlastingRole = true) },
                                        onBiometricUnlock = viewModel::unlockBlastingSession,
                                        onLockBlasting = viewModel::lockBlastingSession
                                    )
                                }
                                composable("fuel") {
                                    FuelScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSave = viewModel::saveFuelLog,
                                        onDelete = viewModel::deleteFuelLog
                                    )
                                }
                                composable("attendance") {
                                    AttendanceScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSaveAttendance = viewModel::saveAttendance,
                                        onQuickBulkAttendance = viewModel::saveQuickBulkAttendance,
                                        onSavePersonnel = viewModel::savePersonnel,
                                        onDeleteAttendance = viewModel::deleteAttendance
                                    )
                                }
                                composable("coordinates") {
                                    CoordinatesMapScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSave = viewModel::saveCoordinate,
                                        onDelete = viewModel::deleteCoordinate,
                                        onExportCsv = {
                                            viewModel.exportCoordinatesCsv { file ->
                                                viewModel.shareFile(file, "text/csv", "اشتراک‌گذاری مختصات UTM")
                                            }
                                        }
                                    )
                                }
                                composable("reports") {
                                    ReportsAndExportScreen(
                                        state = state,
                                        onPrevDay = { viewModel.shiftDate(-1) },
                                        onNextDay = { viewModel.shiftDate(1) },
                                        onPickDate = { showDatePicker = true },
                                        onSelectDate = { date -> viewModel.selectDate(date) },
                                        onSaveReport = viewModel::saveDailyReport,
                                        onCopyYesterday = viewModel::copyPreviousDay,
                                        onGeneratePdf = { report, extraDates, onReady -> viewModel.generatePdfReport(report, extraDates, onReady) },
                                        onGenerateExcel = { report, onReady -> viewModel.generateExcelWorkbook(report, onReady) },
                                        onShareFile = viewModel::shareFile
                                    )
                                }
                                composable("analytics") {
                                    AnalyticsScreen(state = state)
                                }
                                composable("management") {
                                    ManagementScreen(
                                        state = state,
                                        onSelectMine = viewModel::selectMine,
                                        onSaveMine = viewModel::saveMine,
                                        onDeleteMine = viewModel::deleteMine,
                                        onSaveContractor = viewModel::saveContractor,
                                        onDeleteContractor = viewModel::deleteContractor,
                                        onSaveEquipment = viewModel::saveEquipment,
                                        onDeleteEquipment = viewModel::deleteEquipment,
                                        onSaveUser = viewModel::saveUser,
                                        onDeleteUser = viewModel::deleteUser,
                                        onSwitchUser = viewModel::switchUser,
                                        onSetDarkMode = viewModel::setDarkMode,
                                        onSetPersianDigits = viewModel::setPersianDigits,
                                        onSetBiometric = viewModel::setBiometricEnabled,
                                        onEnableLockPin = viewModel::enableAppLockWithPin,
                                        onDisableLock = viewModel::disableAppLock,
                                        onExportBackup = viewModel::exportBackupJson,
                                        onImportBackupUri = viewModel::importBackupFromUri,
                                        onShareFile = viewModel::shareFile,
                                        onLoadSampleData = viewModel::loadSampleData,
                                        onClearAllData = viewModel::clearAllData
                                    )
                                }
                            }
                        }
                    }
                }

                if (showDatePicker) {
                    JalaliDatePickerDialog(
                        initialDate = state.selectedDate,
                        onSelect = viewModel::selectDate,
                        onDismiss = { showDatePicker = false }
                    )
                }

                if (state.preferences.appLockEnabled && !state.isAppUnlocked) {
                    PinAuthDialog(
                        title = "ورود به اپلیکیشن معدن‌یار",
                        subtitle = "برای دسترسی به اطلاعات معدن پین عبور یا اثر انگشت خود را وارد کنید.",
                        biometricEnabled = state.preferences.biometricEnabled,
                        onVerifyPin = { pin -> viewModel.verifyPinForUnlock(pin, requireBlastingRole = false) },
                        onBiometricSuccess = viewModel::unlockApp,
                        onDismiss = null
                    )
                }
            }
        }
    }
}
