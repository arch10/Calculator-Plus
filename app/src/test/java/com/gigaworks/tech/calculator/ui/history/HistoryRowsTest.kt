package com.gigaworks.tech.calculator.ui.history

import com.gigaworks.tech.calculator.domain.History
import com.gigaworks.tech.calculator.domain.HistoryAdapterItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    private fun currentRow(expression: String, result: String) =
        toCurrentRow(CurrentCalculation(expression, result), "Current")

    @Test
    fun `a calculation with a result shows both`() {
        val row = currentRow("1,200+5", "1,205")
        assertEquals("Current", row?.date)
        assertEquals("1,200+5", row?.expression)
        assertEquals("1,205", row?.result)
    }

    @Test
    fun `an expression without a result of its own is a single text`() {
        listOf("5+" to "", "5÷0" to "Can't divide by 0", "1,205" to "1,205", "(3÷8)" to "3/8")
            .forEach { (expression, result) ->
                val row = currentRow(expression, result)
                assertEquals("", row?.expression)
                assertEquals(expression, row?.result)
            }
    }

    @Test
    fun `an empty display has no row`() {
        assertNull(currentRow("", ""))
    }

    private fun isAnswer(expression: String, savedResult: String) = isAnswerOf(
        CurrentCalculation(expression, ""),
        HistoryAdapterItem("", "1+1", savedResult, isSameDayAbove = false, isSameDayBelow = false)
    )

    @Test
    fun `recognises the answer of the newest entry`() {
        assertTrue(isAnswer("1,029", "1,029"))
        assertTrue(isAnswer("1029", "1,029"))
        assertTrue(isAnswer("(3÷8)", "3/8"))
        assertFalse(isAnswer("1,029+1", "1,029"))
        assertFalse(isAnswer("", "1,029"))
        assertFalse(isAnswerOf(CurrentCalculation("", ""), null))
    }
}
