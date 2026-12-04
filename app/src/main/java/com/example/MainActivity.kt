package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.JalaliMonthPickerDialog
import com.example.ui.components.StarlightTopBar
import com.example.ui.screens.ChartsSettingsScreen
import com.example.ui.screens.CoursesExamsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.theme.LocalOujPalette
import com.example.ui.theme.OujPlannerTheme
import com.example.viewmodel.PlannerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val viewModel: PlannerViewModel = viewModel()
            val appState by viewModel.appState.collectAsStateWithLifecycle()

            LaunchedEffect(appState.isDarkTheme) {
                if (appState.isDarkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    )
                }
            }

            OujPlannerTheme(darkTheme = appState.isDarkTheme) {
                OujPlannerAppRoot(viewModel = viewModel)
            }
        }
    }
}

private data class OujTabItem(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val OUJ_TABS = listOf(
    OujTabItem(0, "داشبورد", Icons.Filled.Speed, Icons.Outlined.Speed, "nav_tab_dashboard"),
    OujTabItem(1, "عادت‌ها", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle, "nav_tab_habits"),
    OujTabItem(2, "دروس و آزمون", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_tab_courses_exams"),
    OujTabItem(3, "نمودارها", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_tab_charts_settings")
)

@Composable
private fun OujPlannerAppRoot(viewModel: PlannerViewModel) {
    val appState by viewModel.appState.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val palette = LocalOujPalette.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showMonthPicker by remember { mutableStateOf(false) }

    // Catch up background-safe timer whenever app resumes from lock/background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back gesture from secondary tabs returns to Dashboard
    BackHandler(enabled = activeTab != 0) {
        viewModel.selectTab(0)
    }

    val activeArchive = appState.activeArchive
    val kpis = remember(activeArchive) { viewModel.computeKpis(activeArchive) }
    val defaultDay = remember(appState.selectedYear, appState.selectedMonth) {
        viewModel.activeTodayDayForCurrentArchive()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                StarlightTopBar(
                    selectedYear = appState.selectedYear,
                    selectedMonth = appState.selectedMonth,
                    isDarkTheme = appState.isDarkTheme,
                    onOpenMonthPicker = { showMonthPicker = true },
                    onToggleTheme = viewModel::toggleTheme
                )
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = palette.elevatedSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = palette.goldAccent
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    Column {
                        HorizontalDivider(color = palette.dividerHairline)
                        NavigationBar(
                            containerColor = palette.cardSurface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            OUJ_TABS.forEach { tab ->
                                val selected = activeTab == tab.index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab.index) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.goldAccent,
                                        selectedTextColor = palette.goldAccent,
                                        indicatorColor = palette.goldSubtleBg,
                                        unselectedIconColor = palette.mutedText,
                                        unselectedTextColor = palette.mutedText
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = palette.cardSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        OUJ_TABS.forEach { tab ->
                            val selected = activeTab == tab.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab.index) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.goldAccent,
                                    selectedTextColor = palette.goldAccent,
                                    indicatorColor = palette.goldSubtleBg,
                                    unselectedIconColor = palette.mutedText,
                                    unselectedTextColor = palette.mutedText
                                )
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(palette.dividerHairline)
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        0 -> DashboardScreen(
                            appState = appState,
                            nowMillis = nowMillis,
                            kpis = kpis,
                            defaultQuickDay = defaultDay,
                            onSelectTimerCourse = viewModel::selectTimerCourse,
                            onSelectTimerMode = viewModel::selectTimerMode,
                            onUpdateCustomTimer = viewModel::updateCustomTimerMinutes,
                            onSwitchTimerPhase = viewModel::switchTimerPhase,
                            onStartTimer = viewModel::startOrResumeTimer,
                            onPauseTimer = viewModel::pauseTimer,
                            onResetTimer = viewModel::resetTimer,
                            onFinishTimer = viewModel::finishAndSaveTimerSession,
                            onSaveQuickLog = viewModel::saveDailyQuickLog
                        )

                        1 -> HabitsScreen(
                            archive = activeArchive,
                            defaultTodayDay = defaultDay,
                            onToggleHabitDay = viewModel::toggleHabitDay,
                            onRenameHabit = viewModel::renameHabit
                        )

                        2 -> CoursesExamsScreen(
                            archive = activeArchive,
                            onAddCourse = viewModel::addCourse,
                            onUpdateCourse = viewModel::updateCourse,
                            onDeleteCourse = viewModel::deleteCourse,
                            onToggleCourseProgressMode = viewModel::toggleCourseProgressMode,
                            onStartTimerForCourse = viewModel::launchTimerForCourse,
                            onBulkGenerateEpisodes = viewModel::bulkGenerateEpisodes,
                            onToggleEpisode = viewModel::toggleEpisodeCompleted,
                            onRenameEpisode = viewModel::renameEpisode,
                            onDeleteEpisode = viewModel::deleteEpisode,
                            onSaveMockExam = viewModel::addOrUpdateMockExam,
                            onDeleteMockExam = viewModel::deleteMockExam
                        )

                        else -> ChartsSettingsScreen(
                            appState = appState,
                            onSaveGoals = viewModel::updateMonthlyGoalsAndProfile,
                            onBuildExportJson = viewModel::buildExportJson,
                            onImportJson = viewModel::importBackupJson,
                            onNotifyMessage = viewModel::notifyMessage
                        )
                    }
                }
            }
        }
    }

    if (showMonthPicker) {
        JalaliMonthPickerDialog(
            currentYear = appState.selectedYear,
            currentMonth = appState.selectedMonth,
            onDismiss = { showMonthPicker = false },
            onConfirm = { y, m ->
                viewModel.selectJalaliMonth(y, m)
                showMonthPicker = false
            }
        )
    }
}
