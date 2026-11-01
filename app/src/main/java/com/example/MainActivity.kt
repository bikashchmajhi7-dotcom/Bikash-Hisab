package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AddHolidayDialog
import com.example.ui.components.ApplyLeaveDialog
import com.example.ui.components.AttendanceBottomNav
import com.example.ui.components.AttendanceDetailSheet
import com.example.ui.components.AttendanceHeader
import com.example.ui.components.SalarySettingsDialog
import com.example.ui.components.WorkScheduleDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LeavesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AttendanceViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: AttendanceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

            MyApplicationTheme(darkTheme = isDarkMode) {
                AttendanceAppContent(viewModel = viewModel, isDarkMode = isDarkMode)
            }
        }
    }
}

@Composable
fun AttendanceAppContent(viewModel: AttendanceViewModel, isDarkMode: Boolean) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val todayDate = viewModel.todayDateString
    val todayRecord by viewModel.todayRecord.collectAsStateWithLifecycle()
    val monthStats by viewModel.monthStats.collectAsStateWithLifecycle()
    val allAttendance by viewModel.allAttendance.collectAsStateWithLifecycle()
    val currentMonthRecords by viewModel.currentMonthRecords.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val allLeaves by viewModel.allLeaves.collectAsStateWithLifecycle()
    val allHolidays by viewModel.allHolidays.collectAsStateWithLifecycle()
    val workSchedule by viewModel.workSchedule.collectAsStateWithLifecycle()
    val leaveBalances by viewModel.leaveBalances.collectAsStateWithLifecycle()
    val salarySettings by viewModel.salarySettings.collectAsStateWithLifecycle()

    val showDateDetailSheet by viewModel.showDateDetailSheet.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val showApplyLeaveDialog by viewModel.showApplyLeaveDialog.collectAsStateWithLifecycle()
    val showAddHolidayDialog by viewModel.showAddHolidayDialog.collectAsStateWithLifecycle()
    val showSalaryDialog by viewModel.showSalaryDialog.collectAsStateWithLifecycle()
    val showScheduleDialog by viewModel.showScheduleDialog.collectAsStateWithLifecycle()

    // Back button handling: Return to dashboard if on sub-tab
    BackHandler(enabled = currentTab != "dashboard") {
        viewModel.setTab("dashboard")
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AttendanceHeader(
                title = when (currentTab) {
                    "dashboard" -> "Attendance Planner"
                    "calendar" -> "Attendance Calendar"
                    "leaves" -> "Leave Management"
                    "reports" -> "Reports & Analytics"
                    "settings" -> "App Settings"
                    else -> "Attendance Planner"
                },
                isDarkMode = isDarkMode,
                onToggleTheme = { viewModel.toggleDarkMode() }
            )
        },
        bottomBar = {
            AttendanceBottomNav(
                currentTab = currentTab,
                onTabSelected = { viewModel.setTab(it) },
                isDarkMode = isDarkMode
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                "dashboard" -> {
                    DashboardScreen(
                        todayDate = todayDate,
                        todayRecord = todayRecord,
                        monthStats = monthStats,
                        recentRecords = allAttendance,
                        onQuickMark = { viewModel.quickMarkToday(it) },
                        onCheckIn = { viewModel.checkInToday() },
                        onCheckOut = { viewModel.checkOutToday() },
                        onSelectDate = { viewModel.selectDate(it) },
                        onNavigateTab = { viewModel.setTab(it) },
                        onOpenApplyLeave = { viewModel.openApplyLeave() },
                        isDarkMode = isDarkMode
                    )
                }
                "calendar" -> {
                    CalendarScreen(
                        selectedYear = selectedYear,
                        selectedMonth = selectedMonth,
                        monthRecords = currentMonthRecords,
                        monthStats = monthStats,
                        todayDate = todayDate,
                        onPreviousMonth = { viewModel.previousMonth() },
                        onNextMonth = { viewModel.nextMonth() },
                        onJumpToToday = { viewModel.jumpToToday() },
                        onSelectDate = { viewModel.selectDate(it) },
                        isDarkMode = isDarkMode
                    )
                }
                "leaves" -> {
                    LeavesScreen(
                        balances = leaveBalances,
                        leaves = allLeaves,
                        onOpenApplyLeave = { viewModel.openApplyLeave() },
                        isDarkMode = isDarkMode
                    )
                }
                "reports" -> {
                    ReportsScreen(
                        selectedYear = selectedYear,
                        selectedMonth = selectedMonth,
                        monthStats = monthStats,
                        monthRecords = currentMonthRecords,
                        salarySettings = salarySettings,
                        onPreviousMonth = { viewModel.previousMonth() },
                        onNextMonth = { viewModel.nextMonth() },
                        onOpenSalarySettings = { viewModel.openSalaryDialog() },
                        isDarkMode = isDarkMode
                    )
                }
                "settings" -> {
                    SettingsScreen(
                        schedule = workSchedule,
                        salarySettings = salarySettings,
                        holidays = allHolidays,
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = { viewModel.toggleDarkMode() },
                        onOpenScheduleDialog = { viewModel.openScheduleDialog() },
                        onOpenSalaryDialog = { viewModel.openSalaryDialog() },
                        onOpenAddHolidayDialog = { viewModel.openAddHoliday() },
                        onDeleteHoliday = { viewModel.deleteHoliday(it) },
                        onResetDemoData = { viewModel.resetDemoData() }
                    )
                }
            }
        }
    }

    // Modal BottomSheet for Attendance Editing
    if (showDateDetailSheet) {
        val currentRecord = allAttendance.firstOrNull { it.date == selectedDate }
        AttendanceDetailSheet(
            date = selectedDate,
            record = currentRecord,
            onDismiss = { viewModel.closeDateDetailSheet() },
            onSave = { date, status, checkIn, checkOut, lateMin, otMin, shift, note ->
                viewModel.saveAttendance(date, status, checkIn, checkOut, lateMin, otMin, shift, note)
            },
            onDelete = { viewModel.deleteAttendance(it) },
            isDarkMode = isDarkMode
        )
    }

    // Apply Leave Dialog
    if (showApplyLeaveDialog) {
        ApplyLeaveDialog(
            onDismiss = { viewModel.closeApplyLeave() },
            onSubmit = { startDate, endDate, category, reason, isHalfDay, isPaid ->
                viewModel.submitLeave(startDate, endDate, category, reason, isHalfDay, isPaid)
            },
            isDarkMode = isDarkMode
        )
    }

    // Add Holiday Dialog
    if (showAddHolidayDialog) {
        AddHolidayDialog(
            onDismiss = { viewModel.closeAddHoliday() },
            onSubmit = { name, date, type ->
                viewModel.submitHoliday(name, date, type)
            }
        )
    }

    // Salary Settings Dialog
    if (showSalaryDialog) {
        SalarySettingsDialog(
            currentSettings = salarySettings,
            onDismiss = { viewModel.closeSalaryDialog() },
            onSave = { viewModel.updateSalarySettings(it) }
        )
    }

    // Work Schedule Dialog
    if (showScheduleDialog) {
        WorkScheduleDialog(
            currentSchedule = workSchedule,
            onDismiss = { viewModel.closeScheduleDialog() },
            onSave = { viewModel.updateSchedule(it) }
        )
    }
}
