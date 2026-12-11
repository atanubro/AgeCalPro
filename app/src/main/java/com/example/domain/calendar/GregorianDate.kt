package com.example.domain.calendar

import java.util.Calendar
import java.util.Locale

enum class Weekday(val isoValue: Int) {
    MONDAY(1),
    TUESDAY(2),
    WEDNESDAY(3),
    THURSDAY(4),
    FRIDAY(5),
    SATURDAY(6),
    SUNDAY(7)
}

enum class LeapDayConvention {
    FEB_28,
    MAR_1,
    LEAP_YEAR_ONLY
}

enum class DateParseError {
    EMPTY,
    INVALID_FORMAT,
    INVALID_CALENDAR_DATE,
    YEAR_OUT_OF_RANGE
}

sealed class DateParseResult {
    data class Valid(val date: GregorianDate) : DateParseResult()
    data class Invalid(val error: DateParseError) : DateParseResult()
}

/**
 * Pure Kotlin proleptic Gregorian calendar date with exact civil calendar arithmetic.
 * Works identically across all Android API levels (24+) and timezones with zero
 * division-by-365 approximations.
 */
data class GregorianDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<GregorianDate> {

    init {
        require(year in MIN_YEAR..MAX_YEAR) { "Year $year out of supported range ($MIN_YEAR..$MAX_YEAR)" }
        require(month in 1..12) { "Month $month out of range 1..12" }
        val maxDay = daysInMonth(year, month)
        require(day in 1..maxDay) { "Day $day is invalid for $year-$month (max $maxDay)" }
    }

    /**
     * Exact days since 1970-01-01 using Howard Hinnant's civil-to-days algorithm.
     */
    fun toEpochDay(): Long {
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = if (y >= 0) y / 400L else (y - 399L) / 400L
        val yoe = y - era * 400L // [0, 399]
        val mp = month + if (month > 2) -3 else 9 // [0, 11]
        val doy = (153L * mp + 2L) / 5L + day - 1L // [0, 365]
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy // [0, 146096]
        return era * 146097L + doe - 719468L
    }

    /**
     * Exact Gregorian day of week (1970-01-01 was Thursday).
     */
    val weekday: Weekday
        get() {
            val epoch = toEpochDay()
            val index = (((epoch + 3L) % 7L) + 7L) % 7L // 0 = Monday .. 6 = Sunday
            return Weekday.entries[index.toInt()]
        }

    val isLeapYear: Boolean
        get() = isLeapYear(year)

    fun plusDays(daysToAdd: Long): GregorianDate = fromEpochDay(toEpochDay() + daysToAdd)

    fun minusDays(daysToSubtract: Long): GregorianDate = fromEpochDay(toEpochDay() - daysToSubtract)

    fun plusWeeks(weeksToAdd: Long): GregorianDate = plusDays(weeksToAdd * 7L)

    fun minusWeeks(weeksToSubtract: Long): GregorianDate = minusDays(weeksToSubtract * 7L)

    /**
     * Adds calendar months, clamping the day to the last valid day of the resulting month
     * (e.g., 31 Jan + 1 month = 28 Feb / 29 Feb in leap years).
     */
    fun plusMonths(monthsToAdd: Long): GregorianDate {
        if (monthsToAdd == 0L) return this
        val totalMonths = year.toLong() * 12L + (month - 1).toLong() + monthsToAdd
        val newYear = Math.floorDiv(totalMonths, 12L).toInt()
        val newMonth = Math.floorMod(totalMonths, 12L).toInt() + 1
        val clampedDay = minOf(day, daysInMonth(newYear, newMonth))
        return GregorianDate(newYear, newMonth, clampedDay)
    }

    fun minusMonths(monthsToSubtract: Long): GregorianDate = plusMonths(-monthsToSubtract)

    /**
     * Adds calendar years, clamping Feb 29 to Feb 28 in non-leap years (standard civil rule).
     */
    fun plusYears(yearsToAdd: Long): GregorianDate {
        if (yearsToAdd == 0L) return this
        val newYear = (year.toLong() + yearsToAdd).toInt()
        val clampedDay = minOf(day, daysInMonth(newYear, month))
        return GregorianDate(newYear, month, clampedDay)
    }

    fun minusYears(yearsToSubtract: Long): GregorianDate = plusYears(-yearsToSubtract)

    fun atEndOfMonth(): GregorianDate = GregorianDate(year, month, daysInMonth(year, month))

    fun atEndOfPreviousMonth(): GregorianDate {
        val prevMonthDate = if (month == 1) {
            GregorianDate(year - 1, 12, 31)
        } else {
            val prevMonth = month - 1
            GregorianDate(year, prevMonth, daysInMonth(year, prevMonth))
        }
        return prevMonthDate
    }

    fun toUtcMillis(): Long = toEpochDay() * MILLIS_PER_DAY

    fun formatDdMmYyyy(): String =
        String.format(Locale.US, "%02d/%02d/%04d", day, month, year)

    fun formatIso(): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    override fun compareTo(other: GregorianDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    override fun toString(): String = formatDdMmYyyy()

    companion object {
        const val MIN_YEAR = 1
        const val MAX_YEAR = 9999
        const val MILLIS_PER_DAY = 86_400_000L

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> throw IllegalArgumentException("Invalid month: $month")
        }

        fun ofOrNull(year: Int, month: Int, day: Int): GregorianDate? {
            if (year !in MIN_YEAR..MAX_YEAR) return null
            if (month !in 1..12) return null
            if (day !in 1..daysInMonth(year, month)) return null
            return GregorianDate(year, month, day)
        }

        /**
         * Exact inverse of [toEpochDay] using Howard Hinnant's civil-from-days algorithm.
         */
        fun fromEpochDay(epochDay: Long): GregorianDate {
            val z = epochDay + 719468L
            val era = if (z >= 0) z / 146097L else (z - 146096L) / 146097L
            val doe = z - era * 146097L // [0, 146096]
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L // [0, 399]
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L) // [0, 365]
            val mp = (5L * doy + 2L) / 153L // [0, 11]
            val d = doy - (153L * mp + 2L) / 5L + 1L // [1, 31]
            val m = mp + if (mp < 10L) 3L else -9L // [1, 12]
            val year = (y + if (m <= 2L) 1L else 0L).toInt()
            return GregorianDate(year, m.toInt(), d.toInt())
        }

        fun fromUtcMillis(utcMillis: Long): GregorianDate {
            val epochDay = Math.floorDiv(utcMillis, MILLIS_PER_DAY)
            return fromEpochDay(epochDay)
        }

        fun today(): GregorianDate {
            val cal = Calendar.getInstance()
            return GregorianDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        /**
         * Parses DD/MM/YYYY, DD-MM-YYYY, DD.MM.YYYY, or 8-digit DDMMYYYY into a validated [GregorianDate].
         */
        fun parseDdMmYyyy(rawInput: String): DateParseResult {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return DateParseResult.Invalid(DateParseError.EMPTY)

            val parts: List<String> = when {
                trimmed.contains('/') -> trimmed.split('/')
                trimmed.contains('-') -> trimmed.split('-')
                trimmed.contains('.') -> trimmed.split('.')
                trimmed.length == 8 && trimmed.all { it.isDigit() } ->
                    listOf(trimmed.substring(0, 2), trimmed.substring(2, 4), trimmed.substring(4, 8))
                else -> return DateParseResult.Invalid(DateParseError.INVALID_FORMAT)
            }

            if (parts.size != 3) return DateParseResult.Invalid(DateParseError.INVALID_FORMAT)
            if (parts[2].length != 4) return DateParseResult.Invalid(DateParseError.INVALID_FORMAT)

            val day = parts[0].trim().toIntOrNull()
                ?: return DateParseResult.Invalid(DateParseError.INVALID_FORMAT)
            val month = parts[1].trim().toIntOrNull()
                ?: return DateParseResult.Invalid(DateParseError.INVALID_FORMAT)
            val year = parts[2].trim().toIntOrNull()
                ?: return DateParseResult.Invalid(DateParseError.INVALID_FORMAT)

            if (year !in MIN_YEAR..MAX_YEAR) {
                return DateParseResult.Invalid(DateParseError.YEAR_OUT_OF_RANGE)
            }
            if (month !in 1..12) {
                return DateParseResult.Invalid(DateParseError.INVALID_CALENDAR_DATE)
            }
            val maxDay = daysInMonth(year, month)
            if (day !in 1..maxDay) {
                return DateParseResult.Invalid(DateParseError.INVALID_CALENDAR_DATE)
            }
            return DateParseResult.Valid(GregorianDate(year, month, day))
        }

        fun parseIsoOrNull(iso: String): GregorianDate? {
            val parts = iso.trim().split('-')
            if (parts.size != 3) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull() ?: return null
            val day = parts[2].toIntOrNull() ?: return null
            return ofOrNull(year, month, day)
        }
    }
}
