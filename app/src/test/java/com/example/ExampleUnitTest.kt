package com.example

import com.example.util.JalaliCalendar
import com.example.util.PersianUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun jalaliCalendar_leapYearsAndDaysInMonth_areAccurate() {
        assertTrue(JalaliCalendar.isJalaliLeapYear(1399))
        assertTrue(JalaliCalendar.isJalaliLeapYear(1403))
        assertFalse(JalaliCalendar.isJalaliLeapYear(1404))
        assertFalse(JalaliCalendar.isJalaliLeapYear(1405))
        assertTrue(JalaliCalendar.isJalaliLeapYear(1408))

        assertEquals(31, JalaliCalendar.daysInMonth(1405, 1))
        assertEquals(31, JalaliCalendar.daysInMonth(1405, 6))
        assertEquals(30, JalaliCalendar.daysInMonth(1405, 7))
        assertEquals(30, JalaliCalendar.daysInMonth(1403, 12))
        assertEquals(29, JalaliCalendar.daysInMonth(1405, 12))
    }

    @Test
    fun jalaliCalendar_gregorianConversion_matchesKnownDates() {
        val nowruz1404 = JalaliCalendar.gregorianToJalali(2025, 3, 21)
        assertEquals(1404, nowruz1404.year)
        assertEquals(1, nowruz1404.month)
        assertEquals(1, nowruz1404.day)

        val esfand30 = JalaliCalendar.gregorianToJalali(2025, 3, 20)
        assertEquals(1403, esfand30.year)
        assertEquals(12, esfand30.month)
        assertEquals(30, esfand30.day)

        val azar13 = JalaliCalendar.gregorianToJalali(2026, 12, 4)
        assertEquals(1405, azar13.year)
        assertEquals(9, azar13.month)
        assertEquals(13, azar13.day)
    }

    @Test
    fun persianUtils_normalizesDigitsAndGuardsMath() {
        assertEquals(6.5, PersianUtils.safeParseDouble("۶٫۵"), 0.0001)
        assertEquals(120, PersianUtils.safeParseInt("١٢٠"))
        assertEquals(0.0, PersianUtils.safeDivide(10.0, 0.0), 0.0001)
        assertEquals(0f, PersianUtils.safeRatio(Double.NaN, 100.0), 0.0001f)
        assertEquals(1f, PersianUtils.safeRatio(250.0, 100.0), 0.0001f)
        assertEquals("۲۵:۰۰", PersianUtils.formatDurationClock(25 * 60_000L))
    }
}
