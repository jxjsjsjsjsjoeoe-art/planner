package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppState
import com.example.data.CourseItem
import com.example.data.CourseProgressMode
import com.example.data.DailyLog
import com.example.data.DashboardKpis
import com.example.data.EpisodeItem
import com.example.data.ExamScoreType
import com.example.data.MockExam
import com.example.data.MonthlyArchive
import com.example.data.MonthlyGoals
import com.example.data.MoodType
import com.example.data.PlannerRepository
import com.example.data.StarterDataFactory
import com.example.data.TimerMode
import com.example.data.TimerPhase
import com.example.util.HapticHelper
import com.example.util.JalaliCalendar
import com.example.util.PersianUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

class PlannerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PlannerRepository(application)

    private val _appState = MutableStateFlow(repository.loadState())
    val appState: StateFlow<AppState> = _appState.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _activeTab = MutableStateFlow(0)
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        startTimerTicker()
        checkTimerCompletion(System.currentTimeMillis())
    }

    private fun startTimerTicker() {
        viewModelScope.launch {
            while (true) {
                delay(500L)
                val now = System.currentTimeMillis()
                if (_appState.value.timerState.isRunning) {
                    _nowMillis.value = now
                    checkTimerCompletion(now)
                }
            }
        }
    }

    fun onAppResumed() {
        val now = System.currentTimeMillis()
        _nowMillis.value = now
        checkTimerCompletion(now)
    }

    fun selectTab(index: Int) {
        _activeTab.value = index.coerceIn(0, 3)
    }

    fun toggleTheme() {
        updateState { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun selectJalaliMonth(year: Int, month: Int) {
        val safeYear = year.coerceIn(1350, 1500)
        val safeMonth = month.coerceIn(1, 12)
        updateState { current ->
            val targetKey = JalaliCalendar.archiveKey(safeYear, safeMonth)
            val updatedArchives = current.monthArchives.toMutableMap()
            if (!updatedArchives.containsKey(targetKey)) {
                updatedArchives[targetKey] = StarterDataFactory.createNewArchiveFromTemplate(
                    year = safeYear,
                    month = safeMonth,
                    template = current.activeArchive
                )
            }
            val targetCourses = updatedArchives[targetKey]?.courses.orEmpty()
            val selectedCourse = current.timerState.selectedCourseId?.takeIf { id ->
                targetCourses.any { it.id == id }
            } ?: targetCourses.firstOrNull()?.id

            current.copy(
                selectedYear = safeYear,
                selectedMonth = safeMonth,
                timerState = current.timerState.copy(selectedCourseId = selectedCourse),
                monthArchives = updatedArchives
            )
        }
    }

    fun stepMonth(delta: Int) {
        val cur = _appState.value
        val (newY, newM) = JalaliCalendar.stepMonth(cur.selectedYear, cur.selectedMonth, delta)
        selectJalaliMonth(newY, newM)
    }

    // -------------------------------------------------------------------------
    // Bespoke Background-Safe Study Timer
    // -------------------------------------------------------------------------

    fun selectTimerCourse(courseId: String?) {
        updateState { it.copy(timerState = it.timerState.copy(selectedCourseId = courseId)) }
    }

    fun selectTimerMode(mode: TimerMode) {
        updateState { current ->
            current.copy(
                timerState = current.timerState.copy(
                    mode = mode,
                    phase = TimerPhase.WORK,
                    isRunning = false,
                    startTimestampMillis = 0L,
                    accumulatedMillis = 0L
                )
            )
        }
        _nowMillis.value = System.currentTimeMillis()
    }

    fun updateCustomTimerMinutes(workInput: String, breakInput: String) {
        val work = PersianUtils.safeParseInt(workInput, 40).coerceIn(1, 300)
        val brk = PersianUtils.safeParseInt(breakInput, 10).coerceIn(1, 120)
        updateState { current ->
            current.copy(
                timerState = current.timerState.copy(
                    customWorkMinutes = work,
                    customBreakMinutes = brk,
                    isRunning = false,
                    startTimestampMillis = 0L,
                    accumulatedMillis = 0L
                )
            )
        }
        _nowMillis.value = System.currentTimeMillis()
    }

    fun startOrResumeTimer() {
        val now = System.currentTimeMillis()
        _nowMillis.value = now
        updateState { current ->
            if (current.timerState.isRunning) {
                current
            } else {
                current.copy(
                    timerState = current.timerState.copy(
                        isRunning = true,
                        startTimestampMillis = now
                    )
                )
            }
        }
    }

    fun pauseTimer() {
        val now = System.currentTimeMillis()
        _nowMillis.value = now
        updateState { current ->
            val t = current.timerState
            if (!t.isRunning) return@updateState current
            val totalElapsed = t.elapsedMillis(now)
            current.copy(
                timerState = t.copy(
                    isRunning = false,
                    startTimestampMillis = 0L,
                    accumulatedMillis = totalElapsed
                )
            )
        }
    }

    fun resetTimer() {
        _nowMillis.value = System.currentTimeMillis()
        updateState { current ->
            current.copy(
                timerState = current.timerState.copy(
                    isRunning = false,
                    startTimestampMillis = 0L,
                    accumulatedMillis = 0L,
                    phase = TimerPhase.WORK
                )
            )
        }
    }

    fun switchTimerPhase(phase: TimerPhase) {
        _nowMillis.value = System.currentTimeMillis()
        updateState { current ->
            current.copy(
                timerState = current.timerState.copy(
                    phase = phase,
                    isRunning = false,
                    startTimestampMillis = 0L,
                    accumulatedMillis = 0L
                )
            )
        }
    }

    fun finishAndSaveTimerSession() {
        val now = System.currentTimeMillis()
        _nowMillis.value = now
        val current = _appState.value
        val t = current.timerState
        val elapsed = t.elapsedMillis(now)

        if (t.phase == TimerPhase.BREAK) {
            resetTimer()
            emitMessage("استراحت پایان یافت و تایمر برای تمرکز آماده شد.")
            return
        }

        if (elapsed < 5_000L) {
            emitMessage("برای ثبت جلسه، حداقل ۵ ثانیه مطالعه لازم است.")
            return
        }

        val addedHours = roundHoursTwoDecimals(elapsed / 3_600_000.0).coerceAtLeast(0.01)
        logStudyDurationToTodayAndCourse(addedHours = addedHours, courseId = t.selectedCourseId)
        resetTimer()
        emitMessage("جلسه مطالعه ثبت شد (+${PersianUtils.formatPersianDecimal(addedHours, 2)} ساعت)")
    }

    private fun checkTimerCompletion(now: Long) {
        val current = _appState.value
        val t = current.timerState
        if (!t.isRunning || t.mode == TimerMode.FREE_STOPWATCH) return
        val target = t.targetDurationMillis()
        if (target <= 0L) return
        val elapsed = t.elapsedMillis(now)
        if (elapsed < target) return

        // Completed! Trigger vibration immediately.
        HapticHelper.vibrateTimerComplete(getApplication())

        if (t.phase == TimerPhase.WORK) {
            val completedHours = roundHoursTwoDecimals(target / 3_600_000.0).coerceAtLeast(0.01)
            logStudyDurationToTodayAndCourse(addedHours = completedHours, courseId = t.selectedCourseId)
            updateState { state ->
                state.copy(
                    timerState = state.timerState.copy(
                        phase = TimerPhase.BREAK,
                        isRunning = false,
                        startTimestampMillis = 0L,
                        accumulatedMillis = 0L
                    )
                )
            }
            emitMessage(
                "پومودورو کامل شد! +${PersianUtils.formatPersianDecimal(completedHours, 2)} ساعت ثبت و استراحت آماده شد."
            )
        } else {
            updateState { state ->
                state.copy(
                    timerState = state.timerState.copy(
                        phase = TimerPhase.WORK,
                        isRunning = false,
                        startTimestampMillis = 0L,
                        accumulatedMillis = 0L
                    )
                )
            }
            emitMessage("استراحت به پایان رسید؛ آماده دور تمرکز بعدی هستید.")
        }
    }

    private fun logStudyDurationToTodayAndCourse(addedHours: Double, courseId: String?) {
        val safeAdded = PersianUtils.sanitizeFinite(addedHours, 0.0).coerceAtLeast(0.0)
        if (safeAdded <= 0.0) return

        val today = JalaliCalendar.today()
        updateState { current ->
            val targetKey = JalaliCalendar.archiveKey(today.year, today.month)
            val archives = current.monthArchives.toMutableMap()
            val targetArchive = archives[targetKey]
                ?: StarterDataFactory.createNewArchiveFromTemplate(
                    year = today.year,
                    month = today.month,
                    template = current.activeArchive
                )

            val existingLog = targetArchive.dailyLogs[today.day] ?: DailyLog(dayOfMonth = today.day)
            val updatedLog = existingLog.copy(
                studyHours = roundHoursTwoDecimals((existingLog.studyHours + safeAdded).coerceAtMost(24.0))
            )
            val updatedLogs = targetArchive.dailyLogs.toMutableMap().apply {
                put(today.day, updatedLog)
            }

            val updatedCourses = if (courseId != null) {
                targetArchive.courses.map { course ->
                    if (course.id == courseId) {
                        course.copy(studiedHours = roundHoursTwoDecimals(course.studiedHours + safeAdded))
                    } else {
                        course
                    }
                }
            } else {
                targetArchive.courses
            }

            archives[targetKey] = targetArchive.copy(
                dailyLogs = updatedLogs,
                courses = updatedCourses
            )

            // If user is currently browsing a different month archive and selected a course there,
            // keep that course's studiedHours synced as well if same ID isn't in today's archive.
            val activeKey = current.activeArchiveKey
            if (activeKey != targetKey && courseId != null) {
                val activeArch = archives[activeKey]
                if (activeArch != null && activeArch.courses.any { it.id == courseId }) {
                    archives[activeKey] = activeArch.copy(
                        courses = activeArch.courses.map { c ->
                            if (c.id == courseId) {
                                c.copy(studiedHours = roundHoursTwoDecimals(c.studiedHours + safeAdded))
                            } else {
                                c
                            }
                        }
                    )
                }
            }

            current.copy(monthArchives = archives)
        }
    }

    // -------------------------------------------------------------------------
    // Tab 1: Quick Today Log & KPIs
    // -------------------------------------------------------------------------

    fun activeTodayDayForCurrentArchive(): Int {
        val state = _appState.value
        val today = JalaliCalendar.today()
        val maxDay = JalaliCalendar.daysInMonth(state.selectedYear, state.selectedMonth)
        return if (state.selectedYear == today.year && state.selectedMonth == today.month) {
            today.day.coerceIn(1, maxDay)
        } else {
            1
        }
    }

    fun saveDailyQuickLog(
        dayOfMonth: Int,
        studyHoursInput: String,
        testCountInput: String,
        sleepHoursInput: String,
        mood: MoodType
    ) {
        val study = PersianUtils.safeParseDouble(studyHoursInput, 0.0).coerceIn(0.0, 24.0)
        val tests = PersianUtils.safeParseInt(testCountInput, 0).coerceIn(0, 100_000)
        val sleep = PersianUtils.safeParseDouble(sleepHoursInput, 0.0).coerceIn(0.0, 24.0)

        updateActiveArchive { archive ->
            val maxDay = JalaliCalendar.daysInMonth(archive.year, archive.month)
            val safeDay = dayOfMonth.coerceIn(1, maxDay)
            val updatedLogs = archive.dailyLogs.toMutableMap().apply {
                put(
                    safeDay,
                    DailyLog(
                        dayOfMonth = safeDay,
                        studyHours = roundHoursTwoDecimals(study),
                        testCount = tests,
                        sleepHours = roundHoursTwoDecimals(sleep),
                        mood = mood
                    )
                )
            }
            archive.copy(dailyLogs = updatedLogs)
        }
        emitMessage("عملکرد روز ${PersianUtils.formatPersianInt(dayOfMonth)} با موفقیت ذخیره شد.")
    }

    fun computeKpis(archive: MonthlyArchive): DashboardKpis {
        val totalStudy = archive.dailyLogs.values.sumOf { PersianUtils.sanitizeFinite(it.studyHours) }
        val totalTests = archive.dailyLogs.values.sumOf { it.testCount.coerceAtLeast(0) }
        val sleepEntries = archive.dailyLogs.values.filter { it.sleepHours > 0.0 }
        val avgSleep = PersianUtils.safeDivide(
            numerator = sleepEntries.sumOf { PersianUtils.sanitizeFinite(it.sleepHours) },
            denominator = sleepEntries.size.toDouble(),
            fallback = 0.0
        )

        val daysInMonth = JalaliCalendar.daysInMonth(archive.year, archive.month)
        var bestStreak = 0
        var currentStreak = 0
        for (d in 1..daysInMonth) {
            val log = archive.dailyLogs[d]
            val active = (log != null && (log.studyHours > 0.0 || log.testCount > 0))
            if (active) {
                currentStreak++
                if (currentStreak > bestStreak) bestStreak = currentStreak
            } else {
                currentStreak = 0
            }
        }

        val reserveRatio = PersianUtils.safeRatio(totalStudy, archive.goals.studyHoursGoal)
        return DashboardKpis(
            totalStudyHours = totalStudy,
            totalTests = totalTests,
            averageSleepHours = avgSleep,
            bestStudyStreakDays = bestStreak,
            monthlyReserveRatio = reserveRatio
        )
    }

    // -------------------------------------------------------------------------
    // Tab 2: 20 Habits & 31-Day Matrix
    // -------------------------------------------------------------------------

    fun toggleHabitDay(habitId: String, dayOfMonth: Int) {
        updateActiveArchive { archive ->
            val maxDay = JalaliCalendar.daysInMonth(archive.year, archive.month)
            if (dayOfMonth !in 1..maxDay) return@updateActiveArchive archive
            val updated = archive.habits.map { habit ->
                if (habit.id == habitId) {
                    val nextDays = habit.completedDays.toMutableSet()
                    if (!nextDays.add(dayOfMonth)) {
                        nextDays.remove(dayOfMonth)
                    }
                    habit.copy(completedDays = nextDays)
                } else {
                    habit
                }
            }
            archive.copy(habits = updated)
        }
    }

    fun renameHabit(habitId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        updateActiveArchive { archive ->
            archive.copy(
                habits = archive.habits.map { h ->
                    if (h.id == habitId) h.copy(title = trimmed) else h
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Tab 3: Courses, Episodes & Mock Exams
    // -------------------------------------------------------------------------

    fun addCourse(
        title: String,
        targetHoursInput: String,
        progressMode: CourseProgressMode
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val target = PersianUtils.safeParseDouble(targetHoursInput, 20.0).coerceIn(0.5, 2000.0)
        val newId = "course_${UUID.randomUUID().toString().take(8)}"
        updateActiveArchive { archive ->
            archive.copy(
                courses = archive.courses + CourseItem(
                    id = newId,
                    title = cleanTitle,
                    targetHours = target,
                    studiedHours = 0.0,
                    progressMode = progressMode,
                    episodes = emptyList()
                )
            )
        }
        emitMessage("دوره «$cleanTitle» اضافه شد.")
    }

    fun updateCourse(
        courseId: String,
        title: String,
        targetHoursInput: String,
        studiedHoursInput: String,
        progressMode: CourseProgressMode
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val target = PersianUtils.safeParseDouble(targetHoursInput, 20.0).coerceIn(0.5, 2000.0)
        val studied = PersianUtils.safeParseDouble(studiedHoursInput, 0.0).coerceIn(0.0, 5000.0)
        updateActiveArchive { archive ->
            archive.copy(
                courses = archive.courses.map { c ->
                    if (c.id == courseId) {
                        c.copy(
                            title = cleanTitle,
                            targetHours = target,
                            studiedHours = roundHoursTwoDecimals(studied),
                            progressMode = progressMode
                        )
                    } else {
                        c
                    }
                }
            )
        }
    }

    fun deleteCourse(courseId: String) {
        updateActiveArchive { archive ->
            archive.copy(courses = archive.courses.filterNot { it.id == courseId })
        }
        if (_appState.value.timerState.selectedCourseId == courseId) {
            val fallbackId = _appState.value.activeArchive.courses.firstOrNull()?.id
            selectTimerCourse(fallbackId)
        }
    }

    fun toggleCourseProgressMode(courseId: String) {
        updateActiveArchive { archive ->
            archive.copy(
                courses = archive.courses.map { c ->
                    if (c.id == courseId) {
                        val next = if (c.progressMode == CourseProgressMode.HOURS) {
                            CourseProgressMode.EPISODES
                        } else {
                            CourseProgressMode.HOURS
                        }
                        c.copy(progressMode = next)
                    } else {
                        c
                    }
                }
            )
        }
    }

    fun launchTimerForCourse(courseId: String) {
        selectTimerCourse(courseId)
        _activeTab.value = 0
        val courseName = _appState.value.activeArchive.courses.firstOrNull { it.id == courseId }?.title
        if (courseName != null) {
            emitMessage("تایمر برای «$courseName» آماده شد.")
        }
    }

    fun bulkGenerateEpisodes(courseId: String, countInput: String, prefixInput: String) {
        val count = PersianUtils.safeParseInt(countInput, 0).coerceIn(1, 200)
        val prefix = prefixInput.trim().ifEmpty { "قسمت" }
        updateActiveArchive { archive ->
            archive.copy(
                courses = archive.courses.map { course ->
                    if (course.id == courseId) {
                        val startIdx = course.episodes.size + 1
                        val generated = (0 until count).map { offset ->
                            val num = startIdx + offset
                            EpisodeItem(
                                id = "${courseId}_ep_${UUID.randomUUID().toString().take(8)}",
                                title = "$prefix ${PersianUtils.formatPersianInt(num)}",
                                isCompleted = false
                            )
                        }
                        course.copy(episodes = course.episodes + generated)
                    } else {
                        course
                    }
                }
            )
        }
        emitMessage("${PersianUtils.formatPersianInt(count)} سرفصل جدید ساخته شد.")
    }

    fun toggleEpisodeCompleted(courseId: String, episodeId: String) {
        updateActiveArchive { archive ->
            archive.copy(
                courses = archive.courses.map { course ->
                    if (course.id == courseId) {
                        course.copy(
                            episodes = course.episodes.map { ep ->
                                if (ep.id == episodeId) ep.copy(isCompleted = !ep.isCompleted) else ep
                            }
                        )
                    } else {
                        course
                    }
                }
            )
        }
    }

    fun renameEpisode(courseId: String, episodeId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        updateActiveArchive { archive ->
            archive.copy(
                courses = archive.courses.map { course ->
                    if (course.id == courseId) {
                        course.copy(
                            episodes = course.episodes.map { ep ->
                                if (ep.id == episodeId) ep.copy(title = clean) else ep
                            }
                        )
                    } else {
                        course
                    }
                }
            )
        }
    }

    fun deleteEpisode(courseId: String, episodeId: String) {
        updateActiveArchive { archive ->
            archive.copy(
                courses = archive.courses.map { course ->
                    if (course.id == courseId) {
                        course.copy(episodes = course.episodes.filterNot { it.id == episodeId })
                    } else {
                        course
                    }
                }
            )
        }
    }

    fun addOrUpdateMockExam(
        existingId: String?,
        name: String,
        jalaliDate: String,
        scoreType: ExamScoreType,
        targetInput: String,
        actualInput: String,
        notes: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val target = PersianUtils.safeParseDouble(targetInput, 0.0)
        val actual = PersianUtils.safeParseDouble(actualInput, 0.0)
        val cleanDate = PersianUtils.toPersianDigits(
            jalaliDate.trim().ifEmpty { JalaliCalendar.formatShortDate(JalaliCalendar.today()) }
        )

        updateActiveArchive { archive ->
            val updated = if (existingId == null) {
                archive.mockExams + MockExam(
                    id = "exam_${UUID.randomUUID().toString().take(8)}",
                    name = cleanName,
                    jalaliDate = cleanDate,
                    scoreType = scoreType,
                    targetScore = target,
                    actualScore = actual,
                    notes = notes.trim()
                )
            } else {
                archive.mockExams.map { ex ->
                    if (ex.id == existingId) {
                        ex.copy(
                            name = cleanName,
                            jalaliDate = cleanDate,
                            scoreType = scoreType,
                            targetScore = target,
                            actualScore = actual,
                            notes = notes.trim()
                        )
                    } else {
                        ex
                    }
                }
            }
            archive.copy(mockExams = updated)
        }
        emitMessage(if (existingId == null) "آزمون «$cleanName» ثبت شد." else "آزمون «$cleanName» ویرایش شد.")
    }

    fun deleteMockExam(examId: String) {
        updateActiveArchive { archive ->
            archive.copy(mockExams = archive.mockExams.filterNot { it.id == examId })
        }
    }

    // -------------------------------------------------------------------------
    // Tab 4: Monthly Goals & Offline JSON Backup / Restore
    // -------------------------------------------------------------------------

    fun updateMonthlyGoalsAndProfile(
        userName: String,
        studyHoursGoalInput: String,
        testCountGoalInput: String
    ) {
        val cleanName = userName.trim().ifEmpty { "دانشجوی اوج" }
        val studyGoal = PersianUtils.safeParseDouble(studyHoursGoalInput, 180.0).coerceIn(1.0, 744.0)
        val testGoal = PersianUtils.safeParseInt(testCountGoalInput, 2500).coerceIn(1, 500_000)

        updateState { current ->
            val key = current.activeArchiveKey
            val archives = current.monthArchives.toMutableMap()
            val active = current.activeArchive.copy(
                goals = MonthlyGoals(
                    studyHoursGoal = roundHoursTwoDecimals(studyGoal),
                    testCountGoal = testGoal
                )
            )
            archives[key] = active
            current.copy(
                userName = cleanName,
                monthArchives = archives
            )
        }
        emitMessage("اهداف ماهانه با موفقیت به‌روزرسانی شد.")
    }

    fun buildExportJson(): String = repository.exportPrettyJson(_appState.value)

    fun importBackupJson(rawJson: String): Boolean {
        val result = repository.parseImportedJson(rawJson)
        return result.fold(
            onSuccess = { parsed ->
                _appState.value = parsed
                repository.saveState(parsed)
                _nowMillis.value = System.currentTimeMillis()
                emitMessage("اطلاعات پشتیبان با موفقیت بازیابی شد.")
                true
            },
            onFailure = {
                emitMessage("خطا در خواندن فایل پشتیبان؛ لطفاً فایل JSON معتبر انتخاب کنید.")
                false
            }
        )
    }

    fun notifyMessage(msg: String) = emitMessage(msg)

    // -------------------------------------------------------------------------
    // Internal Helpers
    // -------------------------------------------------------------------------

    private fun updateState(transform: (AppState) -> AppState) {
        val updated = transform(_appState.value)
        _appState.value = updated
        repository.saveState(updated)
    }

    private fun updateActiveArchive(transform: (MonthlyArchive) -> MonthlyArchive) {
        updateState { current ->
            val key = current.activeArchiveKey
            val updatedArchive = transform(current.activeArchive)
            val nextMap = current.monthArchives.toMutableMap().apply {
                put(key, updatedArchive)
            }
            current.copy(monthArchives = nextMap)
        }
    }

    private fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private fun roundHoursTwoDecimals(value: Double): Double {
        val safe = PersianUtils.sanitizeFinite(value, 0.0)
        return (safe * 100.0).roundToInt() / 100.0
    }
}
