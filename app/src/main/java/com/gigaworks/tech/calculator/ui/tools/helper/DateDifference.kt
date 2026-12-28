package com.gigaworks.tech.calculator.ui.tools.helper

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/** The same span twice: as [totalDays], and as [years], [months] and [days] together. */
data class DateDifference(val totalDays: Int, val years: Int, val months: Int, val days: Int)

/**
 * Takes midnights in UTC, as the date picker returns them. Their order does not matter.
 *
 * java.time has all of this, but not before Android 8.
 */
fun getDateDifference(first: Long, second: Long): DateDifference {
    val start = toCalendar(minOf(first, second))
    val end = toCalendar(maxOf(first, second))
    var months = (end[Calendar.YEAR] - start[Calendar.YEAR]) * 12 +
            end[Calendar.MONTH] - start[Calendar.MONTH]
    var days = end[Calendar.DAY_OF_MONTH] - start[Calendar.DAY_OF_MONTH]
    if (days < 0) {
        months--
        // stops at the last day of a month that is too short
        start.add(Calendar.MONTH, months)
        days = getDaysBetween(start.timeInMillis, end.timeInMillis)
    }
    return DateDifference(getDaysBetween(first, second), months / 12, months % 12, days)
}

private fun toCalendar(date: Long) =
    GregorianCalendar(TimeZone.getTimeZone("UTC")).apply { timeInMillis = date }

private fun getDaysBetween(first: Long, second: Long) =
    TimeUnit.MILLISECONDS.toDays(abs(second - first)).toInt()
