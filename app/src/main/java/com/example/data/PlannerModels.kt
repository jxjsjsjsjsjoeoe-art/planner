package com.example.data

import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.PersianUtils
import kotlin.math.abs

enum class MoodType(val persianLabel: String) {
    EXCELLENT("عالی"),
    FOCUSED("متمرکز"),
    NORMAL("معمولی"),
    TIRED("خسته"),
    ENERGETIC("پرانرژی");

    companion object {
        fun fromKey(key: String?): MoodType =
            entries.firstOrNull { it.name == key } ?: FOCUSED
    }
}

enum class TimerMode(
    val persianLabel: String,
    val defaultWorkMinutes: Int,
    val defaultBreakMinutes: Int
) {
    POMODORO_25_5("پومودورو ۲۵/۵", 25, 5),
    POMODORO_50_10("۵۰/۱۰", 50, 10),
    CUSTOM("دلخواه", 40, 10),
    FREE_STOPWATCH("کرنومتر آزاد", 0, 0);

    companion object {
        fun fromKey(key: String?): TimerMode =
            entries.firstOrNull { it.name == key } ?: POMODORO_25_5
    }
}

enum class TimerPhase(val persianLabel: String) {
    WORK("تمرکز"),
    BREAK("استراحت");

    companion object {
        fun fromKey(key: String?): TimerPhase =
            entries.firstOrNull { it.name == key } ?: WORK
    }
}

enum class CourseProgressMode(val persianLabel: String) {
    HOURS("ساعت مطالعه"),
    EPISODES("قسمت‌ها");

    companion object {
        fun fromKey(key: String?): CourseProgressMode =
            entries.firstOrNull { it.name == key } ?: HOURS
    }
}

enum class ExamScoreType(val persianLabel: String, val nearThreshold: Double) {
    TARAZ("تراز", 300.0),
    PERCENT("درصد", 5.0),
    GRADE("نمره", 1.0);

    companion object {
        fun fromKey(key: String?): ExamScoreType =
            entries.firstOrNull { it.name == key } ?: TARAZ
    }
}

enum class ExamStatus(val persianLabel: String) {
    ABOVE_TARGET("فراتر از هدف"),
    NEAR_TARGET("نزدیک هدف"),
    NEEDS_RECOVERY("نیازمند جبران")
}

data class DailyLog(
    val dayOfMonth: Int,
    val studyHours: Double = 0.0,
    val testCount: Int = 0,
    val sleepHours: Double = 0.0,
    val mood: MoodType = MoodType.FOCUSED
)

data class HabitItem(
    val id: String,
    val title: String,
    val completedDays: Set<Int> = emptySet()
) {
    fun progressRatio(totalDaysInMonth: Int): Float =
        PersianUtils.safeRatio(completedDays.count { it in 1..totalDaysInMonth }.toDouble(), totalDaysInMonth.toDouble())

    fun bestStreak(totalDaysInMonth: Int): Int {
        var best = 0
        var current = 0
        for (d in 1..totalDaysInMonth) {
            if (d in completedDays) {
                current++
                if (current > best) best = current
            } else {
                current = 0
            }
        }
        return best
    }
}

data class EpisodeItem(
    val id: String,
    val title: String,
    val isCompleted: Boolean = false
)

data class CourseItem(
    val id: String,
    val title: String,
    val targetHours: Double,
    val studiedHours: Double = 0.0,
    val progressMode: CourseProgressMode = CourseProgressMode.HOURS,
    val episodes: List<EpisodeItem> = emptyList()
) {
    val completedEpisodesCount: Int
        get() = episodes.count { it.isCompleted }

    val totalEpisodesCount: Int
        get() = episodes.size

    val remainingHours: Double
        get() = (PersianUtils.sanitizeFinite(targetHours) - PersianUtils.sanitizeFinite(studiedHours))
            .coerceAtLeast(0.0)

    val progressRatio: Float
        get() = when (progressMode) {
            CourseProgressMode.HOURS -> PersianUtils.safeRatio(studiedHours, targetHours)
            CourseProgressMode.EPISODES -> PersianUtils.safeRatio(
                completedEpisodesCount.toDouble(),
                totalEpisodesCount.toDouble()
            )
        }
}

data class MockExam(
    val id: String,
    val name: String,
    val jalaliDate: String,
    val scoreType: ExamScoreType,
    val targetScore: Double,
    val actualScore: Double,
    val notes: String = ""
) {
    val delta: Double
        get() = PersianUtils.sanitizeFinite(actualScore - targetScore)

    val status: ExamStatus
        get() = when {
            delta >= 0.0 -> ExamStatus.ABOVE_TARGET
            abs(delta) <= scoreType.nearThreshold -> ExamStatus.NEAR_TARGET
            else -> ExamStatus.NEEDS_RECOVERY
        }
}

data class MonthlyGoals(
    val studyHoursGoal: Double = 180.0,
    val testCountGoal: Int = 2500
)

data class MonthlyArchive(
    val year: Int,
    val month: Int,
    val goals: MonthlyGoals = MonthlyGoals(),
    val dailyLogs: Map<Int, DailyLog> = emptyMap(),
    val habits: List<HabitItem> = StarterDataFactory.defaultHabits(),
    val courses: List<CourseItem> = StarterDataFactory.defaultCourses(),
    val mockExams: List<MockExam> = emptyList()
)

data class TimerState(
    val mode: TimerMode = TimerMode.POMODORO_25_5,
    val phase: TimerPhase = TimerPhase.WORK,
    val selectedCourseId: String? = "course_network_plus",
    val isRunning: Boolean = false,
    val startTimestampMillis: Long = 0L,
    val accumulatedMillis: Long = 0L,
    val customWorkMinutes: Int = 40,
    val customBreakMinutes: Int = 10
) {
    fun targetDurationMillis(): Long {
        val minutes = when (mode) {
            TimerMode.POMODORO_25_5 -> if (phase == TimerPhase.WORK) 25 else 5
            TimerMode.POMODORO_50_10 -> if (phase == TimerPhase.WORK) 50 else 10
            TimerMode.CUSTOM -> if (phase == TimerPhase.WORK) customWorkMinutes.coerceIn(1, 300) else customBreakMinutes.coerceIn(1, 120)
            TimerMode.FREE_STOPWATCH -> 0
        }
        return minutes * 60_000L
    }

    fun elapsedMillis(nowMillis: Long): Long {
        val runningDelta = if (isRunning && startTimestampMillis > 0L) {
            (nowMillis - startTimestampMillis).coerceAtLeast(0L)
        } else {
            0L
        }
        return (accumulatedMillis.coerceAtLeast(0L) + runningDelta).coerceAtLeast(0L)
    }

    fun displayedMillis(nowMillis: Long): Long {
        val elapsed = elapsedMillis(nowMillis)
        return if (mode == TimerMode.FREE_STOPWATCH) {
            elapsed
        } else {
            (targetDurationMillis() - elapsed).coerceAtLeast(0L)
        }
    }
}

data class AppState(
    val isDarkTheme: Boolean = true,
    val userName: String = "دانشجوی اوج",
    val selectedYear: Int,
    val selectedMonth: Int,
    val timerState: TimerState = TimerState(),
    val monthArchives: Map<String, MonthlyArchive> = emptyMap()
) {
    val activeArchiveKey: String
        get() = JalaliCalendar.archiveKey(selectedYear, selectedMonth)

    val activeArchive: MonthlyArchive
        get() = monthArchives[activeArchiveKey]
            ?: MonthlyArchive(year = selectedYear, month = selectedMonth)
}

data class DashboardKpis(
    val totalStudyHours: Double,
    val totalTests: Int,
    val averageSleepHours: Double,
    val bestStudyStreakDays: Int,
    val monthlyReserveRatio: Float
)

object StarterDataFactory {

    private val DEFAULT_HABIT_TITLES = listOf(
        "بیدار شدن سحرگاهی و شروع منظم",
        "مرور خلاصه‌برداری‌های روز قبل",
        "مطالعه عمیق بدون موبایل",
        "حل تست زمان‌دار روزانه",
        "تحلیل دقیق تست‌های غلط و نزده",
        "یادگیری لغات و گرامر زبان",
        "خلاصه‌نویسی نکات کلیدی",
        "ورزش یا پیاده‌روی روزانه",
        "نوشیدن آب کافی در طول مطالعه",
        "تغذیه سالم و میان‌وعده مفید",
        "خواب منظم و کافی شبانه",
        "برنامه‌ریزی مکتوب فردا پیش از خواب",
        "دوری از شبکه‌های اجتماعی حین درس",
        "استراحت کوتاه بین پومودوروها",
        "تکرار فعال (Active Recall)",
        "مرور فلش‌کارت‌ها",
        "تمرکز کامل در کلاس یا ویدیو آموزشی",
        "مرتب نگه داشتن میز مطالعه",
        "مطالعه آزاد یا کتاب غیردرسی",
        "ارزیابی صادقانه عملکرد پایان روز"
    )

    fun defaultHabits(): List<HabitItem> {
        return DEFAULT_HABIT_TITLES.mapIndexed { index, title ->
            HabitItem(
                id = "habit_${index + 1}",
                title = title,
                completedDays = emptySet()
            )
        }
    }

    fun defaultCourses(): List<CourseItem> {
        val networkEpisodes = listOf(
            "قسمت ۱: مفاهیم پایه شبکه و مدل OSI",
            "قسمت ۲: آشنایی با مدل TCP/IP و پورت‌ها",
            "قسمت ۳: توپولوژی‌ها و تجهیزات شبکه",
            "قسمت ۴: کابل‌کشی، فیبر نوری و استانداردها",
            "قسمت ۵: آدرس‌دهی IPv4 و ساب‌نتینگ",
            "قسمت ۶: معرفی IPv6 و مسیریابی پایه",
            "قسمت ۷: سوئیچینگ، VLAN و Spanning Tree",
            "قسمت ۸: شبکه‌های بی‌سیم (Wi-Fi) و امنیت",
            "قسمت ۹: سرویس‌های DNS، DHCP و NAT",
            "قسمت ۱۰: عیب‌یابی شبکه و ابزارهای خط فرمان"
        ).mapIndexed { index, title ->
            EpisodeItem(
                id = "net_ep_${index + 1}",
                title = title,
                isCompleted = false
            )
        }

        return listOf(
            CourseItem(
                id = "course_network_plus",
                title = "دوره Network+",
                targetHours = 45.0,
                studiedHours = 0.0,
                progressMode = CourseProgressMode.EPISODES,
                episodes = networkEpisodes
            ),
            CourseItem(
                id = "course_language",
                title = "زبان",
                targetHours = 30.0,
                studiedHours = 0.0,
                progressMode = CourseProgressMode.HOURS,
                episodes = emptyList()
            )
        )
    }

    fun createInitialState(today: JalaliDate = JalaliCalendar.today()): AppState {
        val key = JalaliCalendar.archiveKey(today.year, today.month)
        val initialArchive = MonthlyArchive(
            year = today.year,
            month = today.month,
            goals = MonthlyGoals(studyHoursGoal = 180.0, testCountGoal = 2500),
            dailyLogs = emptyMap(),
            habits = defaultHabits(),
            courses = defaultCourses(),
            mockExams = emptyList()
        )
        return AppState(
            isDarkTheme = true,
            userName = "دانشجوی اوج",
            selectedYear = today.year,
            selectedMonth = today.month,
            timerState = TimerState(selectedCourseId = initialArchive.courses.firstOrNull()?.id),
            monthArchives = mapOf(key to initialArchive)
        )
    }

    fun createNewArchiveFromTemplate(
        year: Int,
        month: Int,
        template: MonthlyArchive?
    ): MonthlyArchive {
        val habits = template?.habits?.map { it.copy(completedDays = emptySet()) }
            ?: defaultHabits()
        val courses = template?.courses?.map { course ->
            course.copy(
                studiedHours = 0.0,
                episodes = course.episodes.map { it.copy(isCompleted = false) }
            )
        } ?: defaultCourses()
        val goals = template?.goals ?: MonthlyGoals()
        return MonthlyArchive(
            year = year,
            month = month,
            goals = goals,
            dailyLogs = emptyMap(),
            habits = habits,
            courses = courses,
            mockExams = emptyList()
        )
    }
}
