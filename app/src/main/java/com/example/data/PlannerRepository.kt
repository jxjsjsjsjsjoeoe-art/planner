package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.util.JalaliCalendar
import com.example.util.PersianUtils
import org.json.JSONArray
import org.json.JSONObject

/**
 * 100% offline-first persistence engine backed by SharedPreferences + Android SDK org.json.
 * Provides atomic auto-save on every edit and lossless JSON Export/Import.
 */
class PlannerRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadState(): AppState {
        val raw = prefs.getString(KEY_APP_STATE, null)
        if (raw.isNullOrBlank()) {
            val initial = StarterDataFactory.createInitialState()
            saveState(initial)
            return initial
        }
        return runCatching { parseStateFromJson(raw) }
            .getOrElse {
                val fallback = StarterDataFactory.createInitialState()
                saveState(fallback)
                fallback
            }
    }

    fun saveState(state: AppState) {
        val json = serializeStateToJson(state)
        prefs.edit().putString(KEY_APP_STATE, json).apply()
    }

    fun exportPrettyJson(state: AppState): String {
        return toJsonObject(state).toString(2)
    }

    fun parseImportedJson(jsonString: String): Result<AppState> {
        return runCatching {
            val parsed = parseStateFromJson(jsonString)
            if (parsed.monthArchives.isEmpty()) {
                throw IllegalArgumentException("فایل پشتیبان معتبر نیست")
            }
            parsed
        }
    }

    private fun serializeStateToJson(state: AppState): String {
        return toJsonObject(state).toString()
    }

    private fun toJsonObject(state: AppState): JSONObject {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("app", "OujStudyPlanner")
        root.put("isDarkTheme", state.isDarkTheme)
        root.put("userName", state.userName)
        root.put("selectedYear", state.selectedYear)
        root.put("selectedMonth", state.selectedMonth)

        val timerObj = JSONObject().apply {
            val t = state.timerState
            put("mode", t.mode.name)
            put("phase", t.phase.name)
            put("selectedCourseId", t.selectedCourseId ?: JSONObject.NULL)
            put("isRunning", t.isRunning)
            put("startTimestampMillis", t.startTimestampMillis)
            put("accumulatedMillis", t.accumulatedMillis)
            put("customWorkMinutes", t.customWorkMinutes)
            put("customBreakMinutes", t.customBreakMinutes)
        }
        root.put("timerState", timerObj)

        val archivesObj = JSONObject()
        for ((key, archive) in state.monthArchives) {
            archivesObj.put(key, archiveToJson(archive))
        }
        root.put("monthArchives", archivesObj)
        return root
    }

    private fun archiveToJson(archive: MonthlyArchive): JSONObject {
        val obj = JSONObject()
        obj.put("year", archive.year)
        obj.put("month", archive.month)

        val goalsObj = JSONObject().apply {
            put("studyHoursGoal", PersianUtils.sanitizeFinite(archive.goals.studyHoursGoal, 180.0))
            put("testCountGoal", archive.goals.testCountGoal.coerceAtLeast(0))
        }
        obj.put("goals", goalsObj)

        val logsArray = JSONArray()
        for ((_, log) in archive.dailyLogs.toSortedMap()) {
            logsArray.put(
                JSONObject().apply {
                    put("dayOfMonth", log.dayOfMonth)
                    put("studyHours", PersianUtils.sanitizeFinite(log.studyHours, 0.0))
                    put("testCount", log.testCount.coerceAtLeast(0))
                    put("sleepHours", PersianUtils.sanitizeFinite(log.sleepHours, 0.0))
                    put("mood", log.mood.name)
                }
            )
        }
        obj.put("dailyLogs", logsArray)

        val habitsArray = JSONArray()
        for (habit in archive.habits) {
            val daysArray = JSONArray()
            habit.completedDays.sorted().forEach { daysArray.put(it) }
            habitsArray.put(
                JSONObject().apply {
                    put("id", habit.id)
                    put("title", habit.title)
                    put("completedDays", daysArray)
                }
            )
        }
        obj.put("habits", habitsArray)

        val coursesArray = JSONArray()
        for (course in archive.courses) {
            val episodesArray = JSONArray()
            for (ep in course.episodes) {
                episodesArray.put(
                    JSONObject().apply {
                        put("id", ep.id)
                        put("title", ep.title)
                        put("isCompleted", ep.isCompleted)
                    }
                )
            }
            coursesArray.put(
                JSONObject().apply {
                    put("id", course.id)
                    put("title", course.title)
                    put("targetHours", PersianUtils.sanitizeFinite(course.targetHours, 10.0))
                    put("studiedHours", PersianUtils.sanitizeFinite(course.studiedHours, 0.0))
                    put("progressMode", course.progressMode.name)
                    put("episodes", episodesArray)
                }
            )
        }
        obj.put("courses", coursesArray)

        val examsArray = JSONArray()
        for (exam in archive.mockExams) {
            examsArray.put(
                JSONObject().apply {
                    put("id", exam.id)
                    put("name", exam.name)
                    put("jalaliDate", exam.jalaliDate)
                    put("scoreType", exam.scoreType.name)
                    put("targetScore", PersianUtils.sanitizeFinite(exam.targetScore, 0.0))
                    put("actualScore", PersianUtils.sanitizeFinite(exam.actualScore, 0.0))
                    put("notes", exam.notes)
                }
            )
        }
        obj.put("mockExams", examsArray)

        return obj
    }

    private fun parseStateFromJson(raw: String): AppState {
        val root = JSONObject(raw)
        val today = JalaliCalendar.today()

        val isDarkTheme = root.optBoolean("isDarkTheme", true)
        val userName = root.optString("userName", "دانشجوی اوج").ifBlank { "دانشجوی اوج" }
        val selectedYear = root.optInt("selectedYear", today.year).coerceIn(1350, 1500)
        val selectedMonth = root.optInt("selectedMonth", today.month).coerceIn(1, 12)

        val timerObj = root.optJSONObject("timerState")
        val timerState = if (timerObj != null) {
            val courseId = if (timerObj.isNull("selectedCourseId")) {
                null
            } else {
                timerObj.optString("selectedCourseId").ifBlank { null }
            }
            TimerState(
                mode = TimerMode.fromKey(timerObj.optString("mode")),
                phase = TimerPhase.fromKey(timerObj.optString("phase")),
                selectedCourseId = courseId,
                isRunning = timerObj.optBoolean("isRunning", false),
                startTimestampMillis = timerObj.optLong("startTimestampMillis", 0L).coerceAtLeast(0L),
                accumulatedMillis = timerObj.optLong("accumulatedMillis", 0L).coerceAtLeast(0L),
                customWorkMinutes = timerObj.optInt("customWorkMinutes", 40).coerceIn(1, 300),
                customBreakMinutes = timerObj.optInt("customBreakMinutes", 10).coerceIn(1, 120)
            )
        } else {
            TimerState()
        }

        val archivesMap = linkedMapOf<String, MonthlyArchive>()
        val archivesObj = root.optJSONObject("monthArchives")
        if (archivesObj != null) {
            val keys = archivesObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val archiveJson = archivesObj.optJSONObject(key) ?: continue
                val archive = parseArchive(archiveJson, selectedYear, selectedMonth)
                archivesMap[JalaliCalendar.archiveKey(archive.year, archive.month)] = archive
            }
        }

        val activeKey = JalaliCalendar.archiveKey(selectedYear, selectedMonth)
        if (!archivesMap.containsKey(activeKey)) {
            archivesMap[activeKey] = StarterDataFactory.createNewArchiveFromTemplate(
                year = selectedYear,
                month = selectedMonth,
                template = archivesMap.values.firstOrNull()
            )
        }

        return AppState(
            isDarkTheme = isDarkTheme,
            userName = userName,
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            timerState = timerState,
            monthArchives = archivesMap
        )
    }

    private fun parseArchive(
        obj: JSONObject,
        fallbackYear: Int,
        fallbackMonth: Int
    ): MonthlyArchive {
        val year = obj.optInt("year", fallbackYear).coerceIn(1350, 1500)
        val month = obj.optInt("month", fallbackMonth).coerceIn(1, 12)
        val maxDay = JalaliCalendar.daysInMonth(year, month)

        val goalsObj = obj.optJSONObject("goals")
        val goals = MonthlyGoals(
            studyHoursGoal = PersianUtils.sanitizeFinite(
                goalsObj?.optDouble("studyHoursGoal", 180.0) ?: 180.0,
                180.0
            ).coerceAtLeast(1.0),
            testCountGoal = (goalsObj?.optInt("testCountGoal", 2500) ?: 2500).coerceAtLeast(1)
        )

        val dailyLogs = linkedMapOf<Int, DailyLog>()
        val logsArr = obj.optJSONArray("dailyLogs")
        if (logsArr != null) {
            for (i in 0 until logsArr.length()) {
                val item = logsArr.optJSONObject(i) ?: continue
                val day = item.optInt("dayOfMonth", -1)
                if (day !in 1..maxDay) continue
                dailyLogs[day] = DailyLog(
                    dayOfMonth = day,
                    studyHours = PersianUtils.sanitizeFinite(item.optDouble("studyHours", 0.0), 0.0).coerceAtLeast(0.0),
                    testCount = item.optInt("testCount", 0).coerceAtLeast(0),
                    sleepHours = PersianUtils.sanitizeFinite(item.optDouble("sleepHours", 0.0), 0.0).coerceIn(0.0, 24.0),
                    mood = MoodType.fromKey(item.optString("mood"))
                )
            }
        }

        val habits = mutableListOf<HabitItem>()
        val habitsArr = obj.optJSONArray("habits")
        if (habitsArr != null) {
            for (i in 0 until habitsArr.length()) {
                val item = habitsArr.optJSONObject(i) ?: continue
                val id = item.optString("id", "habit_${i + 1}").ifBlank { "habit_${i + 1}" }
                val title = item.optString("title", "عادت ${PersianUtils.formatPersianInt(i + 1)}")
                val daysSet = linkedSetOf<Int>()
                val daysArr = item.optJSONArray("completedDays")
                if (daysArr != null) {
                    for (j in 0 until daysArr.length()) {
                        val d = daysArr.optInt(j, -1)
                        if (d in 1..maxDay) daysSet.add(d)
                    }
                }
                habits.add(HabitItem(id = id, title = title, completedDays = daysSet))
            }
        }
        val finalHabits = if (habits.isEmpty()) StarterDataFactory.defaultHabits() else habits

        val courses = mutableListOf<CourseItem>()
        val coursesArr = obj.optJSONArray("courses")
        if (coursesArr != null) {
            for (i in 0 until coursesArr.length()) {
                val item = coursesArr.optJSONObject(i) ?: continue
                val id = item.optString("id", "course_${i + 1}").ifBlank { "course_${i + 1}" }
                val title = item.optString("title", "درس بدون عنوان").ifBlank { "درس بدون عنوان" }
                val episodes = mutableListOf<EpisodeItem>()
                val epArr = item.optJSONArray("episodes")
                if (epArr != null) {
                    for (j in 0 until epArr.length()) {
                        val epObj = epArr.optJSONObject(j) ?: continue
                        episodes.add(
                            EpisodeItem(
                                id = epObj.optString("id", "${id}_ep_${j + 1}"),
                                title = epObj.optString("title", "قسمت ${PersianUtils.formatPersianInt(j + 1)}"),
                                isCompleted = epObj.optBoolean("isCompleted", false)
                            )
                        )
                    }
                }
                courses.add(
                    CourseItem(
                        id = id,
                        title = title,
                        targetHours = PersianUtils.sanitizeFinite(item.optDouble("targetHours", 20.0), 20.0).coerceAtLeast(0.5),
                        studiedHours = PersianUtils.sanitizeFinite(item.optDouble("studiedHours", 0.0), 0.0).coerceAtLeast(0.0),
                        progressMode = CourseProgressMode.fromKey(item.optString("progressMode")),
                        episodes = episodes
                    )
                )
            }
        }

        val exams = mutableListOf<MockExam>()
        val examsArr = obj.optJSONArray("mockExams")
        if (examsArr != null) {
            for (i in 0 until examsArr.length()) {
                val item = examsArr.optJSONObject(i) ?: continue
                exams.add(
                    MockExam(
                        id = item.optString("id", "exam_${i + 1}"),
                        name = item.optString("name", "آزمون آزمایشی"),
                        jalaliDate = item.optString("jalaliDate", ""),
                        scoreType = ExamScoreType.fromKey(item.optString("scoreType")),
                        targetScore = PersianUtils.sanitizeFinite(item.optDouble("targetScore", 0.0), 0.0),
                        actualScore = PersianUtils.sanitizeFinite(item.optDouble("actualScore", 0.0), 0.0),
                        notes = item.optString("notes", "")
                    )
                )
            }
        }

        return MonthlyArchive(
            year = year,
            month = month,
            goals = goals,
            dailyLogs = dailyLogs,
            habits = finalHabits,
            courses = courses,
            mockExams = exams
        )
    }

    companion object {
        private const val PREFS_NAME = "ouj_study_planner_prefs"
        private const val KEY_APP_STATE = "ouj_app_state_v1"
        private const val SCHEMA_VERSION = 1
    }
}
