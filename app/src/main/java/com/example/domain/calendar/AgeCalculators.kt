package com.example.domain.calendar

/**
 * Exact calendar duration in years, months, and days (NOT derived by dividing days by 365).
 */
data class CalendarPeriod(
    val years: Int,
    val months: Int,
    val days: Int
) : Comparable<CalendarPeriod> {
    val totalCompletedMonths: Int get() = years * 12 + months
    val weeksInRemainingDays: Int get() = days / 7
    val daysAfterWeeks: Int get() = days % 7

    override fun compareTo(other: CalendarPeriod): Int {
        if (years != other.years) return years.compareTo(other.years)
        if (months != other.months) return months.compareTo(other.months)
        return days.compareTo(other.days)
    }

    companion object {
        val ZERO = CalendarPeriod(0, 0, 0)
    }
}

enum class CalculationError {
    DOB_AFTER_TARGET_DATE,
    FUTURE_DOB,
    CUTOFF_BEFORE_DOB,
    MIN_AGE_EXCEEDS_MAX_AGE,
    INVALID_RETIREMENT_AGE,
    JOINING_BEFORE_DOB,
    JOINING_AFTER_RETIREMENT,
    DATE_OUT_OF_RANGE
}

sealed class CalcOutcome<out T> {
    data class Success<T>(val value: T) : CalcOutcome<T>()
    data class Failure(val error: CalculationError) : CalcOutcome<Nothing>()
}

/**
 * Module 1: Exact Age Calculator result.
 */
data class AgeCalculationResult(
    val name: String,
    val dob: GregorianDate,
    val targetDate: GregorianDate,
    val exactAge: CalendarPeriod,
    val totalCompletedYears: Int,
    val totalCompletedMonths: Int,
    val totalWeeks: Long,
    val remainingDaysAfterWeeks: Int,
    val totalDays: Long,
    val equivalentHours: Long,
    val equivalentMinutes: Long,
    val equivalentSeconds: Long,
    val dayOfBirth: Weekday,
    val nextBirthdayDate: GregorianDate,
    val nextBirthdayWeekday: Weekday,
    val remainingUntilNextBirthday: CalendarPeriod,
    val daysUntilNextBirthday: Long,
    val ageOnNextBirthday: Int,
    val isBirthdayOnTargetDate: Boolean,
    val leapDayConvention: LeapDayConvention
)

/**
 * Module 2: Date Difference result.
 */
data class DateDifferenceResult(
    val startDate: GregorianDate,
    val endDate: GregorianDate,
    val includeEndDate: Boolean,
    val isReversed: Boolean,
    val calendarPeriod: CalendarPeriod,
    val years: Int,
    val months: Int,
    val weeksRemainder: Int,
    val daysRemainderAfterWeeks: Int,
    val totalMonths: Int,
    val totalWeeks: Long,
    val remainingDaysAfterTotalWeeks: Int,
    val totalDays: Long
)

enum class IneligibilityReason {
    NONE,
    UNDERAGE,
    OVERAGE
}

/**
 * Module 3: Age Eligibility result.
 */
data class EligibilityResult(
    val dob: GregorianDate,
    val cutOffDate: GregorianDate,
    val minAge: CalendarPeriod,
    val maxAge: CalendarPeriod,
    val relaxation: CalendarPeriod,
    val applicableMaxAge: CalendarPeriod,
    val actualAge: CalendarPeriod,
    val isEligible: Boolean,
    val ineligibilityReason: IneligibilityReason,
    val variancePeriod: CalendarPeriod,
    val permissibleDobFrom: GregorianDate,
    val permissibleDobTo: GregorianDate
)

enum class RetirementRule {
    ON_BIRTHDAY,
    LAST_DAY_OF_MONTH,
    PREVIOUS_MONTH_LAST_DAY_IF_FIRST,
    PREVIOUS_MONTH_LAST_DAY
}

/**
 * Module 4: Retirement Calculator result.
 */
data class RetirementResult(
    val dob: GregorianDate,
    val retirementAgeYears: Int,
    val dateOfJoining: GregorianDate?,
    val asOfDate: GregorianDate,
    val rule: RetirementRule,
    val retirementDate: GregorianDate,
    val retirementWeekday: Weekday,
    val totalServiceDuration: CalendarPeriod?,
    val totalServiceDays: Long?,
    val completedServiceDuration: CalendarPeriod?,
    val completedServiceDays: Long?,
    val remainingServiceDuration: CalendarPeriod,
    val countdownDays: Long,
    val isAlreadyRetired: Boolean,
    val serviceProgressFraction: Float?
)

enum class DateArithmeticOperation {
    ADD,
    SUBTRACT
}

/**
 * Module 5: Date Addition / Subtraction result.
 */
data class DateArithmeticResult(
    val baseDate: GregorianDate,
    val operation: DateArithmeticOperation,
    val years: Int,
    val months: Int,
    val weeks: Int,
    val days: Int,
    val resultDate: GregorianDate,
    val resultWeekday: Weekday,
    val totalDaysShifted: Long
)

data class UpcomingBirthdayItem(
    val date: GregorianDate,
    val weekday: Weekday,
    val turningAge: Int
)

/**
 * Module 6: Birthday Calculator result.
 */
data class BirthdayCalculationResult(
    val dob: GregorianDate,
    val referenceDate: GregorianDate,
    val leapDayConvention: LeapDayConvention,
    val isBirthdayToday: Boolean,
    val currentAge: CalendarPeriod,
    val nextBirthdayDate: GregorianDate,
    val nextBirthdayWeekday: Weekday,
    val countdownPeriod: CalendarPeriod,
    val daysUntilNextBirthday: Long,
    val ageAtNextBirthday: Int,
    val previousBirthdayDate: GregorianDate,
    val previousBirthdayWeekday: Weekday,
    val daysSincePreviousBirthday: Long,
    val upcomingBirthdays: List<UpcomingBirthdayItem>
)

/**
 * Accurate Gregorian calendar-based calculation engine for all 6 modules of AgeCalc Pro.
 */
object AgeCalculators {

    /**
     * Exact calendar difference between [start] and [end] where start <= end.
     * Matches ISO-8601 / Gregorian calendar period rules (identical to java.time.Period.between).
     */
    fun calendarPeriodBetween(start: GregorianDate, end: GregorianDate): CalendarPeriod {
        require(start <= end) { "Start date ($start) must be on or before end date ($end)" }
        if (start == end) return CalendarPeriod.ZERO

        var totalMonths = (end.year - start.year) * 12 + (end.month - start.month)
        var days = end.day - start.day

        if (totalMonths > 0 && days < 0) {
            totalMonths -= 1
            val anchor = start.plusMonths(totalMonths.toLong())
            days = (end.toEpochDay() - anchor.toEpochDay()).toInt()
        }

        val years = totalMonths / 12
        val months = totalMonths % 12
        return CalendarPeriod(years, months, days)
    }

    /**
     * Resolves a person's birthday in a given [year] respecting [leapDayConvention].
     * Returns null when [leapDayConvention] is [LeapDayConvention.LEAP_YEAR_ONLY] and [year] is not a leap year for a Feb 29 DOB.
     */
    fun birthdayInYear(
        dob: GregorianDate,
        year: Int,
        convention: LeapDayConvention
    ): GregorianDate? {
        if (dob.month == 2 && dob.day == 29) {
            if (GregorianDate.isLeapYear(year)) {
                return GregorianDate(year, 2, 29)
            }
            return when (convention) {
                LeapDayConvention.FEB_28 -> GregorianDate(year, 2, 28)
                LeapDayConvention.MAR_1 -> GregorianDate(year, 3, 1)
                LeapDayConvention.LEAP_YEAR_ONLY -> null
            }
        }
        return GregorianDate(year, dob.month, dob.day)
    }

    /**
     * Finds the next birthday strictly after [referenceDate], along with the age turned on that birthday.
     */
    fun findNextBirthday(
        dob: GregorianDate,
        referenceDate: GregorianDate,
        convention: LeapDayConvention
    ): Pair<GregorianDate, Int> {
        var candidateYear = maxOf(referenceDate.year, dob.year + 1)
        while (candidateYear <= GregorianDate.MAX_YEAR) {
            val candidate = birthdayInYear(dob, candidateYear, convention)
            if (candidate != null && candidate > referenceDate) {
                val ageTurned = candidateYear - dob.year
                return candidate to ageTurned
            }
            candidateYear++
        }
        // Unreachable for realistic dates
        return GregorianDate(GregorianDate.MAX_YEAR, 12, 31) to (GregorianDate.MAX_YEAR - dob.year)
    }

    /**
     * Finds the most recent birthday on or before [referenceDate] (or dob itself if none yet).
     */
    fun findPreviousBirthday(
        dob: GregorianDate,
        referenceDate: GregorianDate,
        convention: LeapDayConvention
    ): GregorianDate {
        if (referenceDate <= dob) return dob
        var candidateYear = referenceDate.year
        while (candidateYear >= dob.year) {
            val candidate = birthdayInYear(dob, candidateYear, convention)
            if (candidate != null && candidate <= referenceDate && candidate >= dob) {
                return candidate
            }
            candidateYear--
        }
        return dob
    }

    fun isBirthdayOnDate(
        dob: GregorianDate,
        date: GregorianDate,
        convention: LeapDayConvention
    ): Boolean {
        if (date < dob) return false
        val bday = birthdayInYear(dob, date.year, convention) ?: return false
        return bday == date
    }

    // ==================== MODULE 1: AGE CALCULATOR ====================

    fun calculateAge(
        name: String,
        dob: GregorianDate,
        targetDate: GregorianDate,
        today: GregorianDate = GregorianDate.today(),
        leapDayConvention: LeapDayConvention = LeapDayConvention.FEB_28,
        rejectFutureDobWhenTargetIsToday: Boolean = true
    ): CalcOutcome<AgeCalculationResult> {
        if (dob > targetDate) {
            val err = if (rejectFutureDobWhenTargetIsToday && dob > today && targetDate == today) {
                CalculationError.FUTURE_DOB
            } else {
                CalculationError.DOB_AFTER_TARGET_DATE
            }
            return CalcOutcome.Failure(err)
        }

        val exactAge = calendarPeriodBetween(dob, targetDate)
        val totalDays = targetDate.toEpochDay() - dob.toEpochDay()
        val totalWeeks = totalDays / 7L
        val remainingDaysAfterWeeks = (totalDays % 7L).toInt()
        val equivalentHours = totalDays * 24L
        val equivalentMinutes = equivalentHours * 60L
        val equivalentSeconds = equivalentMinutes * 60L

        val isBirthday = isBirthdayOnDate(dob, targetDate, leapDayConvention) && targetDate > dob
        val (nextBday, ageOnNextBday) = findNextBirthday(dob, targetDate, leapDayConvention)
        val remainingUntilNextBday = calendarPeriodBetween(targetDate, nextBday)
        val daysUntilNextBday = nextBday.toEpochDay() - targetDate.toEpochDay()

        return CalcOutcome.Success(
            AgeCalculationResult(
                name = name.trim(),
                dob = dob,
                targetDate = targetDate,
                exactAge = exactAge,
                totalCompletedYears = exactAge.years,
                totalCompletedMonths = exactAge.totalCompletedMonths,
                totalWeeks = totalWeeks,
                remainingDaysAfterWeeks = remainingDaysAfterWeeks,
                totalDays = totalDays,
                equivalentHours = equivalentHours,
                equivalentMinutes = equivalentMinutes,
                equivalentSeconds = equivalentSeconds,
                dayOfBirth = dob.weekday,
                nextBirthdayDate = nextBday,
                nextBirthdayWeekday = nextBday.weekday,
                remainingUntilNextBirthday = remainingUntilNextBday,
                daysUntilNextBirthday = daysUntilNextBday,
                ageOnNextBirthday = ageOnNextBday,
                isBirthdayOnTargetDate = isBirthday,
                leapDayConvention = leapDayConvention
            )
        )
    }

    // ==================== MODULE 2: DATE DIFFERENCE ====================

    fun calculateDateDifference(
        startDate: GregorianDate,
        endDate: GregorianDate,
        includeEndDate: Boolean
    ): DateDifferenceResult {
        val isReversed = endDate < startDate
        val earlier = if (isReversed) endDate else startDate
        val later = if (isReversed) startDate else endDate

        val effectiveEnd = if (includeEndDate) later.plusDays(1) else later
        val period = calendarPeriodBetween(earlier, effectiveEnd)
        val totalDays = effectiveEnd.toEpochDay() - earlier.toEpochDay()
        val totalWeeks = totalDays / 7L
        val remainingDaysAfterTotalWeeks = (totalDays % 7L).toInt()

        return DateDifferenceResult(
            startDate = startDate,
            endDate = endDate,
            includeEndDate = includeEndDate,
            isReversed = isReversed,
            calendarPeriod = period,
            years = period.years,
            months = period.months,
            weeksRemainder = period.days / 7,
            daysRemainderAfterWeeks = period.days % 7,
            totalMonths = period.totalCompletedMonths,
            totalWeeks = totalWeeks,
            remainingDaysAfterTotalWeeks = remainingDaysAfterTotalWeeks,
            totalDays = totalDays
        )
    }

    // ==================== MODULE 3: AGE ELIGIBILITY ====================

    fun calculateEligibility(
        dob: GregorianDate,
        cutOffDate: GregorianDate,
        minAge: CalendarPeriod,
        maxAge: CalendarPeriod,
        relaxation: CalendarPeriod = CalendarPeriod.ZERO
    ): CalcOutcome<EligibilityResult> {
        if (cutOffDate < dob) {
            return CalcOutcome.Failure(CalculationError.CUTOFF_BEFORE_DOB)
        }

        // Normalize applicable max age (maxAge + relaxation)
        val rawMaxMonths = maxAge.months + relaxation.months
        val applicableMaxAge = CalendarPeriod(
            years = maxAge.years + relaxation.years + (rawMaxMonths / 12),
            months = rawMaxMonths % 12,
            days = maxAge.days + relaxation.days
        )

        // Latest permissible DOB (youngest eligible candidate: must be at least minAge on cutOffDate)
        val latestDob = cutOffDate
            .minusYears(minAge.years.toLong())
            .minusMonths(minAge.months.toLong())
            .minusDays(minAge.days.toLong())

        // Earliest permissible DOB (oldest eligible candidate: must not exceed maxAge + relaxation on cutOffDate)
        val earliestDob = cutOffDate
            .minusYears(applicableMaxAge.years.toLong())
            .minusMonths(applicableMaxAge.months.toLong())
            .minusDays(applicableMaxAge.days.toLong())

        if (earliestDob > latestDob) {
            return CalcOutcome.Failure(CalculationError.MIN_AGE_EXCEEDS_MAX_AGE)
        }

        val actualAge = calendarPeriodBetween(dob, cutOffDate)

        val (isEligible, reason, variance) = when {
            dob > latestDob -> {
                // Born too late -> Underage. Shortfall is how much earlier DOB needed to be (latestDob to dob).
                Triple(false, IneligibilityReason.UNDERAGE, calendarPeriodBetween(latestDob, dob))
            }
            dob < earliestDob -> {
                // Born too early -> Overage. Excess is how much older candidate is (dob to earliestDob).
                Triple(false, IneligibilityReason.OVERAGE, calendarPeriodBetween(dob, earliestDob))
            }
            else -> Triple(true, IneligibilityReason.NONE, CalendarPeriod.ZERO)
        }

        return CalcOutcome.Success(
            EligibilityResult(
                dob = dob,
                cutOffDate = cutOffDate,
                minAge = minAge,
                maxAge = maxAge,
                relaxation = relaxation,
                applicableMaxAge = applicableMaxAge,
                actualAge = actualAge,
                isEligible = isEligible,
                ineligibilityReason = reason,
                variancePeriod = variance,
                permissibleDobFrom = earliestDob,
                permissibleDobTo = latestDob
            )
        )
    }

    // ==================== MODULE 4: RETIREMENT CALCULATOR ====================

    fun calculateRetirement(
        dob: GregorianDate,
        retirementAgeYears: Int,
        dateOfJoining: GregorianDate?,
        asOfDate: GregorianDate = GregorianDate.today(),
        rule: RetirementRule = RetirementRule.LAST_DAY_OF_MONTH,
        leapDayConvention: LeapDayConvention = LeapDayConvention.FEB_28
    ): CalcOutcome<RetirementResult> {
        if (retirementAgeYears !in 18..100) {
            return CalcOutcome.Failure(CalculationError.INVALID_RETIREMENT_AGE)
        }

        val targetYear = dob.year + retirementAgeYears
        if (targetYear > GregorianDate.MAX_YEAR) {
            return CalcOutcome.Failure(CalculationError.DATE_OUT_OF_RANGE)
        }

        // Exact birthday when employee attains retirementAgeYears
        val exactBirthdayAtRetirement = if (dob.month == 2 && dob.day == 29 && !GregorianDate.isLeapYear(targetYear)) {
            when (leapDayConvention) {
                LeapDayConvention.MAR_1 -> GregorianDate(targetYear, 3, 1)
                LeapDayConvention.FEB_28, LeapDayConvention.LEAP_YEAR_ONLY -> GregorianDate(targetYear, 2, 28)
            }
        } else {
            GregorianDate(targetYear, dob.month, dob.day)
        }

        val retirementDate = when (rule) {
            RetirementRule.ON_BIRTHDAY -> exactBirthdayAtRetirement
            RetirementRule.LAST_DAY_OF_MONTH -> exactBirthdayAtRetirement.atEndOfMonth()
            RetirementRule.PREVIOUS_MONTH_LAST_DAY_IF_FIRST -> {
                if (dob.day == 1) {
                    exactBirthdayAtRetirement.atEndOfPreviousMonth()
                } else {
                    exactBirthdayAtRetirement.atEndOfMonth()
                }
            }
            RetirementRule.PREVIOUS_MONTH_LAST_DAY -> exactBirthdayAtRetirement.atEndOfPreviousMonth()
        }

        if (dateOfJoining != null) {
            if (dateOfJoining < dob) {
                return CalcOutcome.Failure(CalculationError.JOINING_BEFORE_DOB)
            }
            if (dateOfJoining > retirementDate) {
                return CalcOutcome.Failure(CalculationError.JOINING_AFTER_RETIREMENT)
            }
        }

        val isAlreadyRetired = asOfDate >= retirementDate
        val remainingDuration = if (isAlreadyRetired) {
            CalendarPeriod.ZERO
        } else {
            calendarPeriodBetween(asOfDate, retirementDate)
        }
        val countdownDays = if (isAlreadyRetired) {
            0L
        } else {
            retirementDate.toEpochDay() - asOfDate.toEpochDay()
        }

        var totalService: CalendarPeriod? = null
        var totalServiceDays: Long? = null
        var completedService: CalendarPeriod? = null
        var completedServiceDays: Long? = null
        var progress: Float? = null

        if (dateOfJoining != null) {
            totalService = calendarPeriodBetween(dateOfJoining, retirementDate)
            totalServiceDays = retirementDate.toEpochDay() - dateOfJoining.toEpochDay()

            val effectiveAsOf = when {
                asOfDate < dateOfJoining -> dateOfJoining
                asOfDate > retirementDate -> retirementDate
                else -> asOfDate
            }
            completedService = calendarPeriodBetween(dateOfJoining, effectiveAsOf)
            completedServiceDays = effectiveAsOf.toEpochDay() - dateOfJoining.toEpochDay()
            progress = if (totalServiceDays > 0L) {
                (completedServiceDays.toFloat() / totalServiceDays.toFloat()).coerceIn(0f, 1f)
            } else {
                1f
            }
        }

        return CalcOutcome.Success(
            RetirementResult(
                dob = dob,
                retirementAgeYears = retirementAgeYears,
                dateOfJoining = dateOfJoining,
                asOfDate = asOfDate,
                rule = rule,
                retirementDate = retirementDate,
                retirementWeekday = retirementDate.weekday,
                totalServiceDuration = totalService,
                totalServiceDays = totalServiceDays,
                completedServiceDuration = completedService,
                completedServiceDays = completedServiceDays,
                remainingServiceDuration = remainingDuration,
                countdownDays = countdownDays,
                isAlreadyRetired = isAlreadyRetired,
                serviceProgressFraction = progress
            )
        )
    }

    // ==================== MODULE 5: DATE ADDITION / SUBTRACTION ====================

    fun calculateDateArithmetic(
        baseDate: GregorianDate,
        operation: DateArithmeticOperation,
        years: Int,
        months: Int,
        weeks: Int,
        days: Int
    ): CalcOutcome<DateArithmeticResult> {
        val y = years.coerceAtLeast(0).toLong()
        val m = months.coerceAtLeast(0).toLong()
        val w = weeks.coerceAtLeast(0).toLong()
        val d = days.coerceAtLeast(0).toLong()

        return try {
            val resultDate = when (operation) {
                DateArithmeticOperation.ADD -> baseDate
                    .plusYears(y)
                    .plusMonths(m)
                    .plusWeeks(w)
                    .plusDays(d)
                DateArithmeticOperation.SUBTRACT -> baseDate
                    .minusYears(y)
                    .minusMonths(m)
                    .minusWeeks(w)
                    .minusDays(d)
            }
            val shift = kotlin.math.abs(resultDate.toEpochDay() - baseDate.toEpochDay())
            CalcOutcome.Success(
                DateArithmeticResult(
                    baseDate = baseDate,
                    operation = operation,
                    years = years.coerceAtLeast(0),
                    months = months.coerceAtLeast(0),
                    weeks = weeks.coerceAtLeast(0),
                    days = days.coerceAtLeast(0),
                    resultDate = resultDate,
                    resultWeekday = resultDate.weekday,
                    totalDaysShifted = shift
                )
            )
        } catch (_: IllegalArgumentException) {
            CalcOutcome.Failure(CalculationError.DATE_OUT_OF_RANGE)
        }
    }

    // ==================== MODULE 6: BIRTHDAY CALCULATOR ====================

    fun calculateBirthday(
        dob: GregorianDate,
        referenceDate: GregorianDate = GregorianDate.today(),
        leapDayConvention: LeapDayConvention = LeapDayConvention.FEB_28
    ): CalcOutcome<BirthdayCalculationResult> {
        if (dob > referenceDate) {
            return CalcOutcome.Failure(CalculationError.FUTURE_DOB)
        }

        val currentAge = calendarPeriodBetween(dob, referenceDate)
        val isToday = isBirthdayOnDate(dob, referenceDate, leapDayConvention) && referenceDate >= dob
        val (nextDate, ageAtNext) = findNextBirthday(dob, referenceDate, leapDayConvention)
        val countdownPeriod = calendarPeriodBetween(referenceDate, nextDate)
        val daysUntilNext = nextDate.toEpochDay() - referenceDate.toEpochDay()

        val previousDate = findPreviousBirthday(dob, referenceDate, leapDayConvention)
        val daysSincePrev = referenceDate.toEpochDay() - previousDate.toEpochDay()

        // Generate next 5 upcoming birthdays
        val upcoming = mutableListOf<UpcomingBirthdayItem>()
        var cursorDate = referenceDate
        repeat(5) {
            val (nextB, ageB) = findNextBirthday(dob, cursorDate, leapDayConvention)
            upcoming.add(UpcomingBirthdayItem(nextB, nextB.weekday, ageB))
            cursorDate = nextB
        }

        return CalcOutcome.Success(
            BirthdayCalculationResult(
                dob = dob,
                referenceDate = referenceDate,
                leapDayConvention = leapDayConvention,
                isBirthdayToday = isToday,
                currentAge = currentAge,
                nextBirthdayDate = nextDate,
                nextBirthdayWeekday = nextDate.weekday,
                countdownPeriod = countdownPeriod,
                daysUntilNextBirthday = daysUntilNext,
                ageAtNextBirthday = ageAtNext,
                previousBirthdayDate = previousDate,
                previousBirthdayWeekday = previousDate.weekday,
                daysSincePreviousBirthday = daysSincePrev,
                upcomingBirthdays = upcoming
            )
        )
    }
}
