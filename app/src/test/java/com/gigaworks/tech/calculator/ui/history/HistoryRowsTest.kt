package com.gigaworks.tech.calculator.ui.history

import com.gigaworks.tech.calculator.domain.History
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryRowsTest {

    private fun rows(vararg days: Long) =
        toHistoryRows(days.map { History(it, "$it+1", "1") }) { "day $it" }

    @Test
    fun `keeps the order newest first`() {
        assertEquals(listOf("3+1", "2+1", "1+1"), rows(3, 2, 1).map { it.expression })
    }

    @Test
    fun `the oldest entry of a day is the top one`() {
        val rows = rows(2, 2, 2, 1)
        assertEquals(listOf(true, true, false, false), rows.map { it.isSameDayAbove })
    }

    @Test
    fun `the newest entry of a day is the bottom one`() {
        val rows = rows(2, 2, 2, 1)
        assertEquals(listOf(false, true, true, false), rows.map { it.isSameDayBelow })
    }

    @Test
    fun `single and empty histories`() {
        val row = rows(1).single()
        assertEquals("day 1", row.date)
        assertEquals(false, row.isSameDayAbove)
        assertEquals(false, row.isSameDayBelow)
        assertTrue(rows().isEmpty())
    }
}
