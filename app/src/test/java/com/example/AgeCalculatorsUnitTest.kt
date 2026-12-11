package com.example

import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.CalcOutcome
import com.example.domain.calendar.CalculationError
import com.example.domain.calendar.CalendarPeriod
import com.example.domain.calendar.DateArithmeticOperation
import com.example.domain.calendar.DateParseError
import com.example.domain.calendar.DateParseResult
import com.example.domain.calendar.GregorianDate
import com.example.domain.calendar.IneligibilityReason
import com.example.domain.calendar.LeapDayConvention
import com.example.domain.calendar.RetirementRule
import com.example.domain.calendar.Weekday
import com.example.i18n.AppLanguage
import com.example.i18n.LocalizationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

class AgeCalculatorsUnitTest {

    @Test
    fun `gregorian epoch day and weekday match java time LocalDate across centuries`() {
        val sampleDates = listOf(
            Triple(1900, 2, 28), // 1900 is NOT a leap year
            Triple(1900, 3, 1),
            Triple(1947, 8, 15),
            Triple(1970, 1, 1),
            Triple(1978, 8, 15),
            Triple(2000, 2, 29), // 2000 IS a leap year
            Triple(2020, 2, 29),
            Triple(2024, 2, 29),
            Triple(2026, 12, 10),
            Triple(2099, 12, 31)
        )
        for ((y, m, d) in sampleDates) {
            val g = GregorianDate(y, m, d)
            val jt = LocalDate.of(y, m, d)
            assertEquals("Epoch day mismatch for $g", jt.toEpochDay(), g.toEpochDay())
            assertEquals("Round-trip fromEpochDay mismatch for $g", g, GregorianDate.fromEpochDay(g.toEpochDay()))
            assertEquals("Weekday mismatch for $g", jt.dayOfWeek.value, g.weekday.isoValue)
        }
    }

    @Test
    fun `calendarPeriodBetween matches java time Period between on edge cases`() {
        val pairs = listOf(
            GregorianDate(1978, 8, 15) to GregorianDate(2026, 12, 10),
            GregorianDate(2020, 1, 31) to GregorianDate(2020, 2, 29),
            GregorianDate(2021, 1, 31) to GregorianDate(2021, 2, 28),
            GregorianDate(2020, 2, 29) to GregorianDate(2021, 2, 28),
            GregorianDate(2020, 2, 29) to GregorianDate(2021, 3, 1),
            GregorianDate(2020, 2, 29) to GregorianDate(2024, 2, 29),
            GregorianDate(2023, 3, 31) to GregorianDate(2023, 5, 1),
            GregorianDate(2023, 12, 31) to GregorianDate(2024, 1, 1),
            GregorianDate(2025, 6, 15) to GregorianDate(2025, 6, 15),
            GregorianDate(1999, 12, 31) to GregorianDate(2000, 3, 1)
        )
        for ((start, end) in pairs) {
            val actual = AgeCalculators.calendarPeriodBetween(start, end)
            val jtStart = LocalDate.of(start.year, start.month, start.day)
            val jtEnd = LocalDate.of(end.year, end.month, end.day)
            val expected = Period.between(jtStart, jtEnd)
            assertEquals("Years mismatch for $start -> $end", expected.years, actual.years)
            assertEquals("Months mismatch for $start -> $end", expected.months, actual.months)
            assertEquals("Days mismatch for $start -> $end", expected.days, actual.days)
        }
    }

    @Test
    fun `module 1 age calculator exact metrics and date-based equivalents`() {
        val dob = GregorianDate(1978, 8, 15)
        val target = GregorianDate(2026, 12, 10)
        val outcome = AgeCalculators.calculateAge("Arjun", dob, target, today = target)
        assertTrue(outcome is CalcOutcome.Success)
        val r = (outcome as CalcOutcome.Success).value

        assertEquals(CalendarPeriod(48, 3, 25), r.exactAge)
        assertEquals(48, r.totalCompletedYears)
        assertEquals(579, r.totalCompletedMonths)
        val expectedDays = ChronoUnit.DAYS.between(LocalDate.of(1978, 8, 15), LocalDate.of(2026, 12, 10))
        assertEquals(expectedDays, r.totalDays)
        assertEquals(expectedDays / 7L, r.totalWeeks)
        assertEquals((expectedDays % 7L).toInt(), r.remainingDaysAfterWeeks)
        assertEquals(expectedDays * 24L, r.equivalentHours)
        assertEquals(expectedDays * 24L * 60L, r.equivalentMinutes)
        assertEquals(expectedDays * 24L * 60L * 60L, r.equivalentSeconds)
        assertEquals(Weekday.TUESDAY, r.dayOfBirth)
        assertEquals(GregorianDate(2027, 8, 15), r.nextBirthdayDate)
        assertEquals(Weekday.SUNDAY, r.nextBirthdayWeekday)
        assertEquals(49, r.ageOnNextBirthday)
    }

    @Test
    fun `feb 29 leap day birthday conventions work across all 3 modes`() {
        val dob = GregorianDate(2000, 2, 29)
        val ref = GregorianDate(2025, 1, 10) // 2025 is non-leap, 2028 is next leap year

        val feb28 = (AgeCalculators.calculateAge("", dob, ref, today = ref, leapDayConvention = LeapDayConvention.FEB_28) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2025, 2, 28), feb28.nextBirthdayDate)
        assertEquals(25, feb28.ageOnNextBirthday)

        val mar1 = (AgeCalculators.calculateAge("", dob, ref, today = ref, leapDayConvention = LeapDayConvention.MAR_1) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2025, 3, 1), mar1.nextBirthdayDate)
        assertEquals(25, mar1.ageOnNextBirthday)

        val leapOnly = (AgeCalculators.calculateAge("", dob, ref, today = ref, leapDayConvention = LeapDayConvention.LEAP_YEAR_ONLY) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2028, 2, 29), leapOnly.nextBirthdayDate)
        assertEquals(28, leapOnly.ageOnNextBirthday)
    }

    @Test
    fun `invalid dates and future dob are properly rejected`() {
        assertEquals(DateParseResult.Invalid(DateParseError.EMPTY), GregorianDate.parseDdMmYyyy(""))
        assertEquals(DateParseResult.Invalid(DateParseError.INVALID_FORMAT), GregorianDate.parseDdMmYyyy("15/08/99"))
        assertEquals(DateParseResult.Invalid(DateParseError.INVALID_CALENDAR_DATE), GregorianDate.parseDdMmYyyy("29/02/2023"))
        assertEquals(DateParseResult.Invalid(DateParseError.INVALID_CALENDAR_DATE), GregorianDate.parseDdMmYyyy("31/04/2025"))
        assertEquals(DateParseResult.Valid(GregorianDate(2024, 2, 29)), GregorianDate.parseDdMmYyyy("29/02/2024"))

        val today = GregorianDate(2026, 12, 10)
        val futureOutcome = AgeCalculators.calculateAge("", GregorianDate(2027, 1, 1), today, today = today)
        assertEquals(CalcOutcome.Failure(CalculationError.FUTURE_DOB), futureOutcome)
    }

    @Test
    fun `module 2 date difference exclusive vs inclusive end date`() {
        val start = GregorianDate(2026, 1, 1)
        val end = GregorianDate(2026, 1, 31)

        val excl = AgeCalculators.calculateDateDifference(start, end, includeEndDate = false)
        assertEquals(30L, excl.totalDays)
        assertEquals(0, excl.months)
        assertEquals(4, excl.weeksRemainder)
        assertEquals(2, excl.daysRemainderAfterWeeks)

        val incl = AgeCalculators.calculateDateDifference(start, end, includeEndDate = true)
        assertEquals(31L, incl.totalDays)
        assertEquals(1, incl.months)
        assertEquals(0, incl.weeksRemainder)
        assertEquals(0, incl.daysRemainderAfterWeeks)

        // Same day
        val sameExcl = AgeCalculators.calculateDateDifference(start, start, includeEndDate = false)
        assertEquals(0L, sameExcl.totalDays)
        val sameIncl = AgeCalculators.calculateDateDifference(start, start, includeEndDate = true)
        assertEquals(1L, sameIncl.totalDays)
    }

    @Test
    fun `module 3 age eligibility boundaries and age relaxation`() {
        val cutOff = GregorianDate(2026, 1, 1)
        val minAge = CalendarPeriod(18, 0, 0)
        val maxAge = CalendarPeriod(30, 0, 0)
        val obcRelax = CalendarPeriod(3, 0, 0) // Applicable max = 33 years

        // Exactly at earliest permissible DOB (01/01/1993) -> Eligible
        val boundaryOldest = (AgeCalculators.calculateEligibility(GregorianDate(1993, 1, 1), cutOff, minAge, maxAge, obcRelax) as CalcOutcome.Success).value
        assertTrue(boundaryOldest.isEligible)
        assertEquals(GregorianDate(1993, 1, 1), boundaryOldest.permissibleDobFrom)
        assertEquals(GregorianDate(2008, 1, 1), boundaryOldest.permissibleDobTo)
        assertEquals(CalendarPeriod(33, 0, 0), boundaryOldest.applicableMaxAge)

        // 1 day older (31/12/1992) -> Overage by 1 day
        val overage = (AgeCalculators.calculateEligibility(GregorianDate(1992, 12, 31), cutOff, minAge, maxAge, obcRelax) as CalcOutcome.Success).value
        assertFalse(overage.isEligible)
        assertEquals(IneligibilityReason.OVERAGE, overage.ineligibilityReason)
        assertEquals(CalendarPeriod(0, 0, 1), overage.variancePeriod)

        // 1 day younger than min age (02/01/2008) -> Underage by 1 day
        val underage = (AgeCalculators.calculateEligibility(GregorianDate(2008, 1, 2), cutOff, minAge, maxAge, obcRelax) as CalcOutcome.Success).value
        assertFalse(underage.isEligible)
        assertEquals(IneligibilityReason.UNDERAGE, underage.ineligibilityReason)
        assertEquals(CalendarPeriod(0, 0, 1), underage.variancePeriod)

        // Cut-off before DOB -> Error
        val err = AgeCalculators.calculateEligibility(GregorianDate(2026, 5, 1), cutOff, minAge, maxAge, obcRelax)
        assertEquals(CalcOutcome.Failure(CalculationError.CUTOFF_BEFORE_DOB), err)
    }

    @Test
    fun `module 4 retirement calculator handles all 4 superannuation rules accurately`() {
        val joining = GregorianDate(2005, 3, 1)
        val asOf = GregorianDate(2026, 12, 10)

        // Born on 1st of month (01/04/1980) at age 60:
        val dobFirst = GregorianDate(1980, 4, 1)
        val govtRule = (AgeCalculators.calculateRetirement(dobFirst, 60, joining, asOf, RetirementRule.PREVIOUS_MONTH_LAST_DAY_IF_FIRST) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2040, 3, 31), govtRule.retirementDate)

        // Born on 15th of month (15/08/1978) at age 60:
        val dobMid = GregorianDate(1978, 8, 15)
        val onBday = (AgeCalculators.calculateRetirement(dobMid, 60, joining, asOf, RetirementRule.ON_BIRTHDAY) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2038, 8, 15), onBday.retirementDate)
        assertEquals(CalendarPeriod(33, 5, 14), onBday.totalServiceDuration)

        val lastDayMonth = (AgeCalculators.calculateRetirement(dobMid, 60, joining, asOf, RetirementRule.LAST_DAY_OF_MONTH) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2038, 8, 31), lastDayMonth.retirementDate)

        val prevMonthLast = (AgeCalculators.calculateRetirement(dobMid, 60, joining, asOf, RetirementRule.PREVIOUS_MONTH_LAST_DAY) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2038, 7, 31), prevMonthLast.retirementDate)
    }

    @Test
    fun `module 5 date addition and subtraction match java time LocalDate`() {
        val base = GregorianDate(2026, 12, 10)
        val added = (AgeCalculators.calculateDateArithmetic(base, DateArithmeticOperation.ADD, 5, 3, 0, 10) as CalcOutcome.Success).value
        val expectedAdd = LocalDate.of(2026, 12, 10).plusYears(5).plusMonths(3).plusDays(10)
        assertEquals(GregorianDate(expectedAdd.year, expectedAdd.monthValue, expectedAdd.dayOfMonth), added.resultDate)
        assertEquals(expectedAdd.dayOfWeek.value, added.resultWeekday.isoValue)

        // Month-end clamping check: 31/01/2024 + 1 month = 29/02/2024
        val clampAdd = (AgeCalculators.calculateDateArithmetic(GregorianDate(2024, 1, 31), DateArithmeticOperation.ADD, 0, 1, 0, 0) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2024, 2, 29), clampAdd.resultDate)

        // Subtraction check
        val sub = (AgeCalculators.calculateDateArithmetic(GregorianDate(2026, 3, 1), DateArithmeticOperation.SUBTRACT, 0, 0, 1, 1) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2026, 2, 21), sub.resultDate)
    }

    @Test
    fun `module 6 birthday calculator countdown and 5-year projection`() {
        val dob = GregorianDate(1995, 5, 20)
        val ref = GregorianDate(2026, 12, 10)
        val b = (AgeCalculators.calculateBirthday(dob, ref) as CalcOutcome.Success).value
        assertEquals(GregorianDate(2027, 5, 20), b.nextBirthdayDate)
        assertEquals(32, b.ageAtNextBirthday)
        assertEquals(GregorianDate(2026, 5, 20), b.previousBirthdayDate)
        assertEquals(5, b.upcomingBirthdays.size)
        assertEquals(36, b.upcomingBirthdays.last().turningAge)
    }

    @Test
    fun `all 13 languages are registered with non-blank translations and RTL only for Urdu`() {
        assertEquals(13, AppLanguage.entries.size)
        for (lang in AppLanguage.entries) {
            val s = LocalizationRegistry.forLanguage(lang)
            assertTrue("appName blank for $lang", s.appName.isNotBlank())
            assertTrue("tagline blank for $lang", s.tagline.isNotBlank())
            assertTrue("modAgeCalculator blank for $lang", s.modAgeCalculator.isNotBlank())
            assertTrue("calculate blank for $lang", s.calculate.isNotBlank())
            assertTrue("privacyPolicyBody blank for $lang", s.privacyPolicyBody.isNotBlank())
            if (lang == AppLanguage.URDU) {
                assertTrue("Urdu must be RTL", lang.isRtl)
            } else {
                assertFalse("${lang.englishName} should be LTR", lang.isRtl)
            }
        }
    }

    @Test
    fun `csv export produces UTF-8 BOM and properly escapes commas quotes and multilingual text`() {
        val entries = listOf(
            com.example.data.local.CalculationHistoryEntity(
                id = 1L,
                moduleType = com.example.data.local.CalculatorModuleType.AGE.name,
                title = "आयु कैलकुलेटर, \"Test\"",
                summaryLine = "48 Years, 3 Months, 25 Days",
                detailReport = "Line 1\nLine 2",
                inputPayload = "dob=15/08/1978",
                createdAtMillis = 1_700_000_000_000L
            )
        )
        val csv = com.example.export.ExportManager.buildHistoryCsv(entries)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("ID,Timestamp,Module,Title,Summary,Details"))
        assertTrue(csv.contains("\"आयु कैलकुलेटर, \"\"Test\"\"\""))
    }

    @Test
    fun `history payload serialization round-trips cleanly for repeat and edit calculation`() {
        val original = mapOf(
            "name" to "Aarav Sharma",
            "dob" to "15/08/1978",
            "target" to "10/12/2026"
        )
        val encoded = com.example.ui.AgeCalcViewModel.encodePayload(original)
        val decoded = com.example.ui.AgeCalcViewModel.decodePayload(encoded)
        assertEquals(original, decoded)
    }
}
