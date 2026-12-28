package com.gigaworks.tech.calculator.ui.history

import com.gigaworks.tech.calculator.domain.History
import com.gigaworks.tech.calculator.util.DecimalSeparator
import com.gigaworks.tech.calculator.util.NumberSeparator
import com.gigaworks.tech.calculator.util.NumberStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class HistorySearchTest {

    private val history = listOf(
        "1,200+34.5" to "1,234.5",
        "2×3" to "6",
        "8÷2−1" to "3",
        "√9+π" to "6.141593",
        "sin(30)" to "0.5",
        "9^20" to "1.215767E19"
    ).mapIndexed { index, (expression, result) -> History(index.toLong(), expression, result) }

    private fun search(query: String, style: NumberStyle = NumberStyle()) =
        searchHistory(history, query, style).map { it.expression }

    @Test
    fun `an empty search finds everything in the same order`() {
        assertEquals(history.map { it.expression }, search(""))
        assertEquals(history.map { it.expression }, search("  "))
    }

    @Test
    fun `finds calculations and results`() {
        assertEquals(listOf("2×3"), search("2×3"))
        assertEquals(listOf("1,200+34.5"), search("1234"))
        assertEquals(listOf("2×3"), search("2×3=6"))
        assertEquals(emptyList<String>(), search("777"))
    }

    @Test
    fun `ignores grouping, spaces and case`() {
        listOf("1234.5", "1,234.5", "1 234.5", "1'234.5", "1’234.5").forEach {
            assertEquals(it, listOf("1,200+34.5"), search(it))
        }
        assertEquals(listOf("sin(30)"), search("SIN (30"))
        assertEquals(listOf("9^20"), search("e19"))
    }

    @Test
    fun `finds symbols that are not on the keyboard`() {
        assertEquals(listOf("2×3"), search("2*3"))
        assertEquals(listOf("2×3"), search("2x3"))
        assertEquals(listOf("8÷2−1"), search("8/2-1"))
        assertEquals(listOf("√9+π"), search("sqrt9+pi"))
    }

    @Test
    fun `reads the query in the style of the screen`() {
        val comma = NumberStyle(NumberSeparator.INTERNATIONAL, DecimalSeparator.COMMA)
        assertEquals(listOf("1,200+34.5"), search("1.234,5", comma))
        assertEquals(listOf("1,200+34.5"), search("34,5", comma))
        val space = NumberStyle(NumberSeparator.SPACE, DecimalSeparator.COMMA)
        assertEquals(listOf("1,200+34.5"), search("1 234,5", space))
    }
}
