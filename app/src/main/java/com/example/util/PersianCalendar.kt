package com.example.util

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

data class JalaliDate(val year: Int, val month: Int, val day: Int) : Comparable<JalaliDate> {
    override fun compareTo(other: JalaliDate): Int {
        if (year != other.year) return year - other.year
        if (month != other.month) return month - other.month
        return day - other.day
    }

    /** Zero-padded sortable key: YYYY/MM/DD */
    fun toKey(): String = String.format(Locale.US, "%04d/%02d/%02d", year, month, day)

    fun toDisplay(persianDigits: Boolean = true): String {
        val raw = String.format(Locale.US, "%04d/%02d/%02d", year, month, day)
        return if (persianDigits) raw.toPersianDigits() else raw
    }

    fun toLongDisplay(): String {
        val dayName = PersianCalendar.dayOfWeekName(this)
        val monthName = PersianCalendar.monthName(month)
        return "$dayName ${day.toPersianDigits()} $monthName ${year.toPersianDigits()}"
    }

    fun toYearMonthKey(): String = String.format(Locale.US, "%04d/%02d", year, month)
}

object PersianCalendar {
    val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val weekDayShortNames = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    fun monthName(month: Int): String = monthNames.getOrElse(month - 1) { "" }

    fun today(): JalaliDate {
        val cal = Calendar.getInstance()
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun parse(key: String?): JalaliDate? {
        if (key.isNullOrBlank()) return null
        val normalized = key.toEnglishDigits().trim()
        val parts = normalized.split('/', '-')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1300..1500 || m !in 1..12 || d !in 1..daysInMonth(y, m)) return null
        return JalaliDate(y, m, d)
    }

    fun isLeapYear(year: Int): Boolean {
        val (gy1, gm1, gd1) = jalaliToGregorian(year, 1, 1)
        val (gy2, gm2, gd2) = jalaliToGregorian(year + 1, 1, 1)
        val c1 = Calendar.getInstance().apply { set(gy1, gm1 - 1, gd1, 12, 0, 0); set(Calendar.MILLISECOND, 0) }
        val c2 = Calendar.getInstance().apply { set(gy2, gm2 - 1, gd2, 12, 0, 0); set(Calendar.MILLISECOND, 0) }
        val days = ((c2.timeInMillis - c1.timeInMillis) + 43_200_000L) / 86_400_000L
        return days == 366L
    }

    fun daysInMonth(year: Int, month: Int): Int = when {
        month <= 6 -> 31
        month <= 11 -> 30
        isLeapYear(year) -> 30
        else -> 29
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + 365 * gy + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + 33 * (days / 12053)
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
            jm = 1 + days / 31
            jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30
            jd = 1 + (days - 186) % 30
        }
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        var jy2 = jy + 1595
        var days = -355668 + 365 * jy2 + (jy2 / 33) * 8 + ((jy2 % 33 + 3) / 4) + jd + if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30 + 186)
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun addDays(date: JalaliDate, delta: Int): JalaliDate {
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance().apply {
            set(gy, gm - 1, gd, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, delta)
        }
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Returns 0 for Saturday (شنبه) .. 6 for Friday (جمعه) */
    fun dayOfWeekIndex(date: JalaliDate): Int {
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance().apply {
            set(gy, gm - 1, gd, 12, 0, 0)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun dayOfWeekName(date: JalaliDate): String = when (dayOfWeekIndex(date)) {
        0 -> "شنبه"
        1 -> "یکشنبه"
        2 -> "دوشنبه"
        3 -> "سه‌شنبه"
        4 -> "چهارشنبه"
        5 -> "پنجشنبه"
        else -> "جمعه"
    }

    fun weekRange(date: JalaliDate): Pair<JalaliDate, JalaliDate> {
        val dow = dayOfWeekIndex(date)
        return addDays(date, -dow) to addDays(date, 6 - dow)
    }

    fun monthRange(date: JalaliDate): Pair<JalaliDate, JalaliDate> =
        JalaliDate(date.year, date.month, 1) to JalaliDate(date.year, date.month, daysInMonth(date.year, date.month))

    fun firstDayOfMonthOffset(year: Int, month: Int): Int = dayOfWeekIndex(JalaliDate(year, month, 1))
}

fun String.toPersianDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        sb.append(
            when (ch) {
                in '0'..'9' -> ('۰' + (ch - '0'))
                else -> ch
            }
        )
    }
    return sb.toString()
}

fun String.toEnglishDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        sb.append(
            when (ch) {
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                '٫' -> '.'
                '٬' -> ','
                else -> ch
            }
        )
    }
    return sb.toString()
}

fun Int.toPersianDigits(): String = this.toString().toPersianDigits()

fun formatDecimal(value: Double, decimals: Int = 1, persianDigits: Boolean = true): String {
    val cleaned = if (abs(value) < 0.0001) 0.0 else value
    val str = if (decimals == 0 || cleaned == cleaned.toLong().toDouble()) {
        String.format(Locale.US, "%,d", cleaned.toLong())
    } else {
        String.format(Locale.US, "%,.${decimals}f", cleaned)
    }
    return if (persianDigits) str.toPersianDigits() else str
}

fun String.parseLocalizedDouble(): Double {
    return this.toEnglishDigits().replace(",", "").trim().toDoubleOrNull() ?: 0.0
}

fun String.parseLocalizedInt(): Int {
    return this.toEnglishDigits().replace(",", "").trim().toIntOrNull() ?: 0
}
