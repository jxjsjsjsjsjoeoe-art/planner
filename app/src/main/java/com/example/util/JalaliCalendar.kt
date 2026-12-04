package com.example.util

import java.util.Calendar
import java.util.Locale

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
)

/**
 * Pure-Kotlin Solar Hijri (Jalali) calendar math supporting accurate
 * 29/30/31-day month lengths and Persian leap-year calculation.
 */
object JalaliCalendar {

    private val MONTH_NAMES = arrayOf(
        "فروردین",
        "اردیبهشت",
        "خرداد",
        "تیر",
        "مرداد",
        "شهریور",
        "مهر",
        "آبان",
        "آذر",
        "دی",
        "بهمن",
        "اسفند"
    )

    private val LEAP_REMAINDERS_33 = setOf(0, 4, 8, 12, 16, 20, 24, 28)

    fun monthName(month: Int): String {
        val idx = (month - 1).coerceIn(0, 11)
        return MONTH_NAMES[idx]
    }

    fun allMonthNames(): List<String> = MONTH_NAMES.toList()

    /**
     * Exact 33-year cycle leap check synchronized with gregorianToJalali.
     * Accurately identifies Esfand 30-day leap years (e.g., 1399, 1403, 1408, 1412).
     */
    fun isJalaliLeapYear(jalaliYear: Int): Boolean {
        val mod = ((jalaliYear + 1595) % 33 + 33) % 33
        return mod in LEAP_REMAINDERS_33
    }

    fun daysInMonth(year: Int, month: Int): Int {
        return when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isJalaliLeapYear(year)) 30 else 29
            else -> 30
        }
    }

    fun gregorianToJalali(gYear: Int, gMonth: Int, gDay: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val safeMonth = gMonth.coerceIn(1, 12)
        val gy2 = if (safeMonth > 2) gYear + 1 else gYear
        var days = 355666 +
            (365 * gYear) +
            ((gy2 + 3) / 4) -
            ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) +
            gDay +
            gdm[safeMonth - 1]

        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun today(): JalaliDate {
        val cal = Calendar.getInstance()
        return gregorianToJalali(
            gYear = cal.get(Calendar.YEAR),
            gMonth = cal.get(Calendar.MONTH) + 1,
            gDay = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /**
     * Canonical ASCII archive key e.g. "1405-09" for deterministic SharedPreferences & JSON keys.
     */
    fun archiveKey(year: Int, month: Int): String {
        val safeMonth = month.coerceIn(1, 12)
        return String.format(Locale.US, "%04d-%02d", year, safeMonth)
    }

    fun formatMonthYear(year: Int, month: Int): String {
        return "${monthName(month)} ${PersianUtils.formatPersianInt(year)}"
    }

    fun formatShortDate(date: JalaliDate): String {
        val raw = String.format(Locale.US, "%04d/%02d/%02d", date.year, date.month, date.day)
        return PersianUtils.toPersianDigits(raw)
    }

    fun stepMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val totalMonths = (year * 12 + (month - 1)) + delta
        val newYear = (totalMonths / 12).coerceIn(1350, 1500)
        val newMonth = ((totalMonths % 12) + 12) % 12 + 1
        return newYear to newMonth
    }
}
