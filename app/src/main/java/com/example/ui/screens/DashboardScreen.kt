package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppState
import com.example.data.CourseItem
import com.example.data.DashboardKpis
import com.example.data.MoodType
import com.example.data.TimerMode
import com.example.data.TimerPhase
import com.example.data.TimerState
import com.example.ui.components.LuxuryCard
import com.example.ui.components.PowerReserveGaugeCard
import com.example.ui.theme.LocalOujPalette
import com.example.util.JalaliCalendar
import com.example.util.PersianUtils

@Composable
fun DashboardScreen(
    appState: AppState,
    nowMillis: Long,
    kpis: DashboardKpis,
    defaultQuickDay: Int,
    onSelectTimerCourse: (String?) -> Unit,
    onSelectTimerMode: (TimerMode) -> Unit,
    onUpdateCustomTimer: (String, String) -> Unit,
    onSwitchTimerPhase: (TimerPhase) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onFinishTimer: () -> Unit,
    onSaveQuickLog: (day: Int, study: String, tests: String, sleep: String, mood: MoodType) -> Unit
) {
    val archive = appState.activeArchive
    val daysInMonth = JalaliCalendar.daysInMonth(archive.year, archive.month)
    var selectedLogDay by remember(archive.year, archive.month, defaultQuickDay) {
        mutableIntStateOf(defaultQuickDay.coerceIn(1, daysInMonth))
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Rolls-Royce Power Reserve Gauge
            item(key = "power_reserve") {
                PowerReserveGaugeCard(
                    userName = appState.userName,
                    progressRatio = kpis.monthlyReserveRatio,
                    studiedHours = kpis.totalStudyHours,
                    goalHours = archive.goals.studyHoursGoal
                )
            }

            // 2. Bespoke Study Timer
            item(key = "bespoke_timer") {
                BespokeStudyTimerCard(
                    timerState = appState.timerState,
                    nowMillis = nowMillis,
                    courses = archive.courses,
                    onSelectCourse = onSelectTimerCourse,
                    onSelectMode = onSelectTimerMode,
                    onUpdateCustomMinutes = onUpdateCustomTimer,
                    onSwitchPhase = onSwitchTimerPhase,
                    onStart = onStartTimer,
                    onPause = onPauseTimer,
                    onReset = onResetTimer,
                    onFinish = onFinishTimer
                )
            }

            // 3. Quick Today Entry Card
            item(key = "quick_today") {
                val existingLog = archive.dailyLogs[selectedLogDay]
                QuickTodayLogCard(
                    year = archive.year,
                    month = archive.month,
                    selectedDay = selectedLogDay,
                    maxDays = daysInMonth,
                    existingStudyHours = existingLog?.studyHours ?: 0.0,
                    existingTests = existingLog?.testCount ?: 0,
                    existingSleepHours = existingLog?.sleepHours ?: 0.0,
                    existingMood = existingLog?.mood ?: MoodType.FOCUSED,
                    onChangeDay = { selectedLogDay = it.coerceIn(1, daysInMonth) },
                    onSave = { study, tests, sleep, mood ->
                        onSaveQuickLog(selectedLogDay, study, tests, sleep, mood)
                    }
                )
            }

            // 4. 2x2 KPI Grid
            item(key = "kpi_grid") {
                DashboardKpiGrid(
                    kpis = kpis,
                    studyGoal = archive.goals.studyHoursGoal,
                    testGoal = archive.goals.testCountGoal
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun BespokeStudyTimerCard(
    timerState: TimerState,
    nowMillis: Long,
    courses: List<CourseItem>,
    onSelectCourse: (String?) -> Unit,
    onSelectMode: (TimerMode) -> Unit,
    onUpdateCustomMinutes: (String, String) -> Unit,
    onSwitchPhase: (TimerPhase) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onFinish: () -> Unit
) {
    val palette = LocalOujPalette.current
    var courseDropdownExpanded by remember { mutableStateOf(false) }
    val selectedCourse = courses.firstOrNull { it.id == timerState.selectedCourseId }

    val displayedMillis = timerState.displayedMillis(nowMillis)
    val elapsedMillis = timerState.elapsedMillis(nowMillis)
    val targetMillis = timerState.targetDurationMillis()
    val progressRatio = if (timerState.mode == TimerMode.FREE_STOPWATCH) {
        ((elapsedMillis % 3_600_000L).toDouble() / 3_600_000.0).toFloat().coerceIn(0f, 1f)
    } else {
        PersianUtils.safeRatio(elapsedMillis.toDouble(), targetMillis.toDouble())
    }

    var customWorkText by remember(timerState.customWorkMinutes) {
        mutableStateOf(PersianUtils.formatPersianInt(timerState.customWorkMinutes))
    }
    var customBreakText by remember(timerState.customBreakMinutes) {
        mutableStateOf(PersianUtils.formatPersianInt(timerState.customBreakMinutes))
    }

    LuxuryCard(modifier = Modifier.testTag("bespoke_timer_card")) {
        // Header + Phase indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "تایمر مطالعه اختصاصی",
                    tint = palette.goldAccent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "تایمر مطالعه اختصاصی",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (timerState.mode != TimerMode.FREE_STOPWATCH) {
                val isWork = timerState.phase == TimerPhase.WORK
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onSwitchPhase(if (isWork) TimerPhase.BREAK else TimerPhase.WORK)
                        }
                        .testTag("timer_phase_toggle"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isWork) palette.goldSubtleBg else palette.emeraldBg,
                    border = BorderStroke(1.dp, if (isWork) palette.goldBorder else palette.emerald.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (isWork) "فاز تمرکز" else "فاز استراحت",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isWork) palette.goldAccent else palette.emerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Synced Course Selector Dropdown
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { courseDropdownExpanded = true }
                    .testTag("timer_course_dropdown"),
                shape = RoundedCornerShape(14.dp),
                color = palette.elevatedSurface,
                border = BorderStroke(1.dp, palette.goldBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "درس / دوره فعال",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedText
                        )
                        Text(
                            text = selectedCourse?.title ?: "مطالعه عمومی (بدون دوره)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = "انتخاب دوره",
                        tint = palette.goldAccent
                    )
                }
            }

            DropdownMenu(
                expanded = courseDropdownExpanded,
                onDismissRequest = { courseDropdownExpanded = false },
                modifier = Modifier.background(palette.cardSurface)
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "مطالعه عمومی (ثبت در گزارش روزانه)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        onSelectCourse(null)
                        courseDropdownExpanded = false
                    }
                )
                courses.forEach { course ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${course.title} (${PersianUtils.formatPersianDecimal(course.studiedHours, 1)} ساعت)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (course.id == timerState.selectedCourseId) palette.goldAccent else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onSelectCourse(course.id)
                            courseDropdownExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Mode Selection Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimerMode.entries.forEach { mode ->
                val active = timerState.mode == mode
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("timer_mode_${mode.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) palette.goldAccent else palette.elevatedSurface,
                    border = BorderStroke(1.dp, if (active) palette.goldAccent else palette.goldBorder)
                ) {
                    Text(
                        text = mode.persianLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Custom Work/Break Duration Inputs when CUSTOM mode is selected
        if (timerState.mode == TimerMode.CUSTOM) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customWorkText,
                    onValueChange = { customWorkText = it },
                    label = { Text("تمرکز (دقیقه)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = luxuryFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_work_minutes_input")
                )
                OutlinedTextField(
                    value = customBreakText,
                    onValueChange = { customBreakText = it },
                    label = { Text("استراحت (دقیقه)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = luxuryFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_break_minutes_input")
                )
                OutlinedButton(
                    onClick = { onUpdateCustomMinutes(customWorkText, customBreakText) },
                    border = BorderStroke(1.dp, palette.goldAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("apply_custom_timer_button")
                ) {
                    Text("اعمال", color = palette.goldAccent)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Horological Digital Clock Display
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.elevatedSurface)
                .border(1.dp, palette.goldBorder, RoundedCornerShape(18.dp))
                .padding(vertical = 20.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = PersianUtils.formatDurationClock(displayedMillis),
                style = MaterialTheme.typography.displayLarge,
                color = if (timerState.phase == TimerPhase.BREAK) palette.emerald else palette.goldAccent,
                modifier = Modifier.testTag("timer_clock_display")
            )
            Spacer(modifier = Modifier.height(6.dp))
            val statusSubtitle = when {
                timerState.isRunning -> "در حال اجرا • دقیق حتی در حالت قفل صفحه"
                elapsedMillis > 0L -> "متوقف‌شده • زمان سپری‌شده: ${PersianUtils.formatDurationClock(elapsedMillis)}"
                else -> "آماده شروع • ثبت خودکار در درس و گزارش امروز"
            }
            Text(
                text = statusSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText
            )
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = if (timerState.phase == TimerPhase.BREAK) palette.emerald else palette.goldAccent,
                trackColor = palette.cardSurface,
                strokeCap = StrokeCap.Round
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Control Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = if (timerState.isRunning) onPause else onStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.goldAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("timer_start_pause_button")
            ) {
                Icon(
                    imageVector = if (timerState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (timerState.isRunning) "توقف موقت" else "شروع تایمر",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (timerState.isRunning) "توقف" else if (elapsedMillis > 0L) "ادامه" else "شروع",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.emeraldBg,
                    contentColor = palette.emerald
                ),
                border = BorderStroke(1.dp, palette.emerald.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .testTag("timer_finish_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = "پایان و ثبت مطالعه",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("پایان و ثبت", style = MaterialTheme.typography.labelLarge)
            }

            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.elevatedSurface)
                    .border(1.dp, palette.goldBorder, RoundedCornerShape(14.dp))
                    .testTag("timer_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "بازنشانی تایمر",
                    tint = palette.mutedText
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickTodayLogCard(
    year: Int,
    month: Int,
    selectedDay: Int,
    maxDays: Int,
    existingStudyHours: Double,
    existingTests: Int,
    existingSleepHours: Double,
    existingMood: MoodType,
    onChangeDay: (Int) -> Unit,
    onSave: (String, String, String, MoodType) -> Unit
) {
    val palette = LocalOujPalette.current
    var studyInput by remember { mutableStateOf("") }
    var testInput by remember { mutableStateOf("") }
    var sleepInput by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf(existingMood) }

    LaunchedEffect(year, month, selectedDay, existingStudyHours, existingTests, existingSleepHours, existingMood) {
        studyInput = if (existingStudyHours > 0.0) PersianUtils.formatPersianDecimal(existingStudyHours, 2) else ""
        testInput = if (existingTests > 0) PersianUtils.formatPersianInt(existingTests) else ""
        sleepInput = if (existingSleepHours > 0.0) PersianUtils.formatPersianDecimal(existingSleepHours, 1) else ""
        mood = existingMood
    }

    val today = remember { JalaliCalendar.today() }
    val isActualToday = (today.year == year && today.month == month && today.day == selectedDay)

    LuxuryCard(modifier = Modifier.testTag("quick_today_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ثبت سریع امروز",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.goldAccent
                )
                Text(
                    text = if (isActualToday) {
                        "امروز • ${PersianUtils.formatPersianInt(selectedDay)} ${JalaliCalendar.monthName(month)}"
                    } else {
                        "روز ${PersianUtils.formatPersianInt(selectedDay)} ${JalaliCalendar.monthName(month)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (selectedDay > 1) onChangeDay(selectedDay - 1) },
                    enabled = selectedDay > 1,
                    modifier = Modifier.testTag("quick_log_prev_day")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "روز قبل",
                        tint = if (selectedDay > 1) palette.goldAccent else palette.mutedText.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = { if (selectedDay < maxDays) onChangeDay(selectedDay + 1) },
                    enabled = selectedDay < maxDays,
                    modifier = Modifier.testTag("quick_log_next_day")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "روز بعد",
                        tint = if (selectedDay < maxDays) palette.goldAccent else palette.mutedText.copy(alpha = 0.35f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = studyInput,
                onValueChange = { studyInput = it },
                label = { Text("مطالعه (ساعت)") },
                placeholder = { Text("مثلاً ۶.۵") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = luxuryFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_study_hours_input")
            )
            OutlinedTextField(
                value = testInput,
                onValueChange = { testInput = it },
                label = { Text("تعداد تست") },
                placeholder = { Text("مثلاً ۱۲۰") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = luxuryFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_test_count_input")
            )
            OutlinedTextField(
                value = sleepInput,
                onValueChange = { sleepInput = it },
                label = { Text("خواب (ساعت)") },
                placeholder = { Text("مثلاً ۷.۵") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = luxuryFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_sleep_hours_input")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "حال و هوای امروز",
            style = MaterialTheme.typography.labelLarge,
            color = palette.mutedText
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoodType.entries.forEach { item ->
                val selected = mood == item
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { mood = item }
                        .testTag("mood_chip_${item.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) palette.goldAccent else palette.elevatedSurface,
                    border = BorderStroke(1.dp, if (selected) palette.goldAccent else palette.goldBorder)
                ) {
                    Text(
                        text = item.persianLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = { onSave(studyInput, testInput, sleepInput, mood) },
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.goldAccent,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_quick_log_button")
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "ثبت عملکرد روزانه",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("ثبت عملکرد روزانه", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun DashboardKpiGrid(
    kpis: DashboardKpis,
    studyGoal: Double,
    testGoal: Int
) {
    val palette = LocalOujPalette.current
    val testPercent = PersianUtils.safePercentInt(kpis.totalTests.toDouble(), testGoal.toDouble())
    val studyPercent = PersianUtils.safePercentInt(kpis.totalStudyHours, studyGoal)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_kpi_grid"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiTileCard(
                title = "مجموع مطالعه (ساعت)",
                value = PersianUtils.formatPersianDecimal(kpis.totalStudyHours, 1),
                subtitle = "${PersianUtils.formatPersianInt(studyPercent)}٪ از هدف ماهانه",
                icon = Icons.Filled.Schedule,
                accentColor = palette.goldAccent,
                modifier = Modifier.weight(1f)
            )
            KpiTileCard(
                title = "مجموع تست‌ها",
                value = PersianUtils.formatPersianInt(kpis.totalTests),
                subtitle = "${PersianUtils.formatPersianInt(testPercent)}٪ از هدف ${PersianUtils.formatPersianInt(testGoal)}",
                icon = Icons.Filled.Quiz,
                accentColor = palette.emerald,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiTileCard(
                title = "میانگین خواب (ساعت)",
                value = if (kpis.averageSleepHours > 0.0) {
                    PersianUtils.formatPersianDecimal(kpis.averageSleepHours, 1)
                } else {
                    "—"
                },
                subtitle = if (kpis.averageSleepHours > 0.0) "میانگین روزهای ثبت‌شده" else "هنوز ثبت نشده",
                icon = Icons.Filled.Bedtime,
                accentColor = palette.goldSoft,
                modifier = Modifier.weight(1f)
            )
            KpiTileCard(
                title = "بهترین تداوم (روز)",
                value = PersianUtils.formatPersianInt(kpis.bestStudyStreakDays),
                subtitle = "روز متوالی مطالعه فعال",
                icon = Icons.Filled.LocalFireDepartment,
                accentColor = palette.amber,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiTileCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalOujPalette.current
    LuxuryCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = palette.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = palette.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun luxuryFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalOujPalette.current.goldAccent,
    unfocusedBorderColor = LocalOujPalette.current.goldBorder,
    focusedLabelColor = LocalOujPalette.current.goldAccent,
    unfocusedLabelColor = LocalOujPalette.current.mutedText,
    cursorColor = LocalOujPalette.current.goldAccent,
    focusedContainerColor = LocalOujPalette.current.elevatedSurface,
    unfocusedContainerColor = LocalOujPalette.current.elevatedSurface
)
