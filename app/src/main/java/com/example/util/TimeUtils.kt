package com.example.util

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Base-60 duration helpers so working hours and downtime are always stored, summed,
 * and displayed accurately in hours & minutes (e.g., 9.5 h == 9:30 == 9 hours 30 minutes),
 * never confused with decimal base-10 notation (e.g., 9.30 != 9:30).
 */
object TimeUtils {

    /** Convert decimal hours (stored in Room for backwards compatibility) to exact integer minutes. */
    fun hoursToMinutes(hours: Double): Int {
        if (hours.isNaN() || hours.isInfinite() || hours <= 0.0) return 0
        return (hours * 60.0).roundToInt().coerceAtLeast(0)
    }

    /** Convert exact integer minutes back to decimal hours with full Double precision. */
    fun minutesToHours(totalMinutes: Int): Double {
        if (totalMinutes <= 0) return 0.0
        return totalMinutes / 60.0
    }

    /** Convert hours and minutes pair to total integer minutes. */
    fun toTotalMinutes(hours: Int, minutes: Int): Int {
        return (hours.coerceAtLeast(0) * 60) + minutes.coerceAtLeast(0)
    }

    /** Split total integer minutes into (hours, minutesInHour 0..59). */
    fun splitMinutes(totalMinutes: Int): Pair<Int, Int> {
        val safe = totalMinutes.coerceAtLeast(0)
        return (safe / 60) to (safe % 60)
    }

    /** Sum a sequence of Double hour values accurately as integer minutes (zero floating-point drift). */
    inline fun <T> sumHoursToMinutes(items: Iterable<T>, selector: (T) -> Double): Int {
        var total = 0
        for (item in items) {
            total += hoursToMinutes(selector(item))
        }
        return total
    }

    /** Format integer minutes as compact H:MM (e.g., 570 -> "9:30", 1140 -> "19:00"). */
    fun formatDurationHHMM(totalMinutes: Int, persianDigits: Boolean = true): String {
        val (h, m) = splitMinutes(totalMinutes)
        val raw = String.format(Locale.US, "%d:%02d", h, m)
        return if (persianDigits) raw.toPersianDigits() else raw
    }

    /** Format stored Double hours as compact H:MM. */
    fun formatHoursAsDuration(hours: Double, persianDigits: Boolean = true): String =
        formatDurationHHMM(hoursToMinutes(hours), persianDigits)

    /** Format integer minutes verbosely in Persian (e.g., 570 -> "۹ ساعت و ۳۰ دقیقه"). */
    fun formatDurationVerbose(totalMinutes: Int, persianDigits: Boolean = true): String {
        val (h, m) = splitMinutes(totalMinutes)
        val fmt = { n: Int -> if (persianDigits) n.toPersianDigits() else n.toString() }
        return when {
            h == 0 && m == 0 -> "${fmt(0)} ساعت"
            h == 0 -> "${fmt(m)} دقیقه"
            m == 0 -> "${fmt(h)} ساعت"
            else -> "${fmt(h)} ساعت و ${fmt(m)} دقیقه"
        }
    }

    /**
     * Parse a clock string such as "07:30", "7:5", or "۰۷:۳۰" into minutes from midnight (0..1439).
     * Returns null if invalid.
     */
    fun parseTimeOfDayMinutes(timeStr: String): Int? {
        val clean = timeStr.toEnglishDigits().trim()
        val parts = clean.split(':', '：')
        if (parts.size != 2) return null
        val h = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].trim().toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    /**
     * Calculate elapsed minutes between start and end clock strings (supports overnight shifts,
     * e.g., 20:00 -> 04:00 = 480 minutes = 8:00).
     */
    fun diffStartEndMinutes(start: String, end: String): Int? {
        val s = parseTimeOfDayMinutes(start) ?: return null
        val e = parseTimeOfDayMinutes(end) ?: return null
        val diff = if (e >= s) e - s else (24 * 60 - s) + e
        return diff
    }

    /** Parse a duration text typed as "H:MM" OR plain integer hours "9" into minutes. */
    fun parseDurationTextToMinutes(input: String): Int? {
        val clean = input.toEnglishDigits().trim()
        if (clean.isEmpty()) return 0
        if (clean.contains(':') || clean.contains('：')) {
            val parts = clean.split(':', '：')
            if (parts.size != 2) return null
            val h = parts[0].trim().ifEmpty { "0" }.toIntOrNull() ?: return null
            val m = parts[1].trim().ifEmpty { "0" }.toIntOrNull() ?: return null
            if (h < 0 || m !in 0..59) return null
            return h * 60 + m
        }
        val hours = clean.toIntOrNull() ?: return null
        if (hours < 0) return null
        return hours * 60
    }
}
