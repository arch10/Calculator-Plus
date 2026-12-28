package com.gigaworks.tech.calculator.ui.tools.helper

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.random.Random

class DateDifferenceTest {

    private fun between(first: String, second: String) =
        getDateDifference(toMillis(LocalDate.parse(first)), toMillis(LocalDate.parse(second)))

    private fun toMillis(date: LocalDate) = date.toEpochDay() * 86_400_000

    @Test
    fun `counts days, months and years`() {
        assertEquals(DateDifference(0, 0, 0, 0), between("2026-12-28", "2026-12-28"))
        assertEquals(DateDifference(4, 0, 0, 4), between("2026-12-28", "2027-01-01"))
        assertEquals(DateDifference(366, 1, 0, 0), between("2024-01-01", "2025-01-01"))
        assertEquals(DateDifference(424, 1, 2, 0), between("2025-01-02", "2026-03-02"))
        assertEquals(DateDifference(28, 0, 0, 28), between("2026-01-31", "2026-02-28"))
    }

    @Test
    fun `the order of the dates does not matter`() {
        assertEquals(between("2020-02-29", "2026-12-28"), between("2026-12-28", "2020-02-29"))
    }

    @Test
    fun `agrees with java time`() {
        val random = Random(42)
        val days = LocalDate.of(1900, 1, 1).toEpochDay()..LocalDate.of(2100, 12, 31).toEpochDay()
        repeat(20_000) { index ->
            val start = LocalDate.ofEpochDay(random.nextLong(days.first, days.last))
            // short spans too, where the ends of the months matter most
            val end = if (index % 2 == 0) start.plusDays(random.nextLong(100))
            else LocalDate.ofEpochDay(random.nextLong(start.toEpochDay(), days.last + 1))
            val period = Period.between(start, end)
            assertEquals(
                "$start to $end",
                DateDifference(
                    ChronoUnit.DAYS.between(start, end).toInt(),
                    period.years, period.months, period.days
                ),
                getDateDifference(toMillis(start), toMillis(end))
            )
        }
    }
}
