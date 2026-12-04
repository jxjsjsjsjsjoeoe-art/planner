package com.example.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Digit normalization, Persian numeral rendering, and safe math guards
 * to prevent division-by-zero, NaN, or Infinity anywhere in the app.
 */
object PersianUtils {

    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    /**
     * Converts Persian (۰-۹) and Arabic-Indic (٠-٩) digits to Latin (0-9)
     * and normalizes decimal separators before numeric parsing.
     */
    fun normalizeDigitsToLatin(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                '٫', '،', ',' -> sb.append('.')
                '−', '–', '—' -> sb.append('-')
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    /**
     * Renders any Latin digits (0-9) inside a string into Persian numerals (۰-۹).
     */
    fun toPersianDigits(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(PERSIAN_DIGITS[ch.code - '0'.code])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatPersianInt(value: Int): String = toPersianDigits(value.toString())

    fun formatPersianDecimal(value: Double, decimals: Int = 1): String {
        val safe = sanitizeFinite(value, 0.0)
        val clampedDecimals = decimals.coerceIn(0, 3)
        val formatted = if (clampedDecimals == 0) {
            safe.roundToInt().toString()
        } else {
            val raw = String.format(Locale.US, "%.${clampedDecimals}f", safe)
            // Trim trailing .0 for cleaner luxury presentation when exact integer
            if (raw.endsWith(".0")) raw.dropLast(2) else raw
        }
        return toPersianDigits(formatted)
    }

    fun formatSignedDelta(delta: Double, decimals: Int = 1): String {
        val safe = sanitizeFinite(delta, 0.0)
        val prefix = when {
            safe > 0.0001 -> "+"
            safe < -0.0001 -> "-"
            else -> ""
        }
        return "$prefix${formatPersianDecimal(abs(safe), decimals)}"
    }

    fun formatDurationClock(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val raw = if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
        return toPersianDigits(raw)
    }

    fun safeParseDouble(input: String, default: Double = 0.0): Double {
        val normalized = normalizeDigitsToLatin(input)
        if (normalized.isEmpty()) return default
        val parsed = normalized.toDoubleOrNull() ?: return default
        return sanitizeFinite(parsed, default)
    }

    fun safeParseInt(input: String, default: Int = 0): Int {
        val normalized = normalizeDigitsToLatin(input)
        if (normalized.isEmpty()) return default
        return normalized.toIntOrNull()
            ?: normalized.toDoubleOrNull()?.takeIf { it.isFinite() }?.roundToInt()
            ?: default
    }

    fun sanitizeFinite(value: Double, fallback: Double = 0.0): Double {
        return if (value.isNaN() || value.isInfinite()) fallback else value
    }

    fun sanitizeFiniteFloat(value: Float, fallback: Float = 0f): Float {
        return if (value.isNaN() || value.isInfinite()) fallback else value
    }

    fun safeDivide(numerator: Double, denominator: Double, fallback: Double = 0.0): Double {
        val n = sanitizeFinite(numerator, 0.0)
        val d = sanitizeFinite(denominator, 0.0)
        if (abs(d) < 1e-9) return fallback
        return sanitizeFinite(n / d, fallback)
    }

    fun safeRatio(part: Double, total: Double): Float {
        val ratio = safeDivide(part, total, 0.0)
        return sanitizeFiniteFloat(ratio.toFloat(), 0f).coerceIn(0f, 1f)
    }

    fun safePercentInt(part: Double, total: Double): Int {
        return (safeRatio(part, total) * 100f).roundToInt().coerceIn(0, 100)
    }
}
