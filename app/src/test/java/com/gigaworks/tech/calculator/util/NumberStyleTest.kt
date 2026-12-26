package com.gigaworks.tech.calculator.util

import com.gigaworks.tech.calculator.ui.main.helper.parsePastedExpression
import com.gigaworks.tech.calculator.ui.main.helper.removeNumberSeparator
import com.gigaworks.tech.calculator.util.DecimalSeparator.COMMA
import com.gigaworks.tech.calculator.util.DecimalSeparator.POINT
import com.gigaworks.tech.calculator.util.NumberSeparator.APOSTROPHE
import com.gigaworks.tech.calculator.util.NumberSeparator.INDIAN
import com.gigaworks.tech.calculator.util.NumberSeparator.INTERNATIONAL
import com.gigaworks.tech.calculator.util.NumberSeparator.OFF
import com.gigaworks.tech.calculator.util.NumberSeparator.SPACE
import org.junit.Assert.assertEquals
import org.junit.Test

class NumberStyleTest {

    private val allStyles = NumberSeparator.entries.flatMap { number ->
        DecimalSeparator.entries.map { decimal -> NumberStyle(number, decimal) }
    }

    @Test
    fun testDisplayedNumbers() {
        listOf(
            NumberStyle(OFF, POINT) to "1234567.89",
            NumberStyle(OFF, COMMA) to "1234567,89",
            NumberStyle(INTERNATIONAL, POINT) to "1,234,567.89",
            NumberStyle(INTERNATIONAL, COMMA) to "1.234.567,89",
            NumberStyle(INDIAN, POINT) to "12,34,567.89",
            NumberStyle(INDIAN, COMMA) to "12.34.567,89",
            NumberStyle(SPACE, POINT) to "1\u00a0234\u00a0567.89",
            NumberStyle(SPACE, COMMA) to "1\u00a0234\u00a0567,89",
            NumberStyle(APOSTROPHE, POINT) to "1’234’567.89",
            NumberStyle(APOSTROPHE, COMMA) to "1’234’567,89"
        ).forEach { (style, expected) ->
            assertEquals("$style", expected, style.toDisplayed(style.group("1234567.89")))
        }
    }

    @Test
    fun testDisplayedTextIsReadBack() {
        listOf("", "0.5", ".5", "1234.5×sin⁻¹(0.5)", "−1234567.891+1000", "3.5E-7", "-3/8")
            .forEach { expression ->
                allStyles.forEach { style ->
                    val internal = style.group(expression)
                    val displayed = style.toDisplayed(internal)
                    assertEquals("$style", internal.length, displayed.length)
                    assertEquals("$style", internal, style.toInternal(displayed))
                    assertEquals("$style", expression, removeNumberSeparator(internal))
                }
            }
    }

    @Test
    fun testHistorySavedWithAnotherStyle() {
        val saved = "1,234.5"
        assertEquals("1,234.5", NumberStyle(OFF, POINT).toDisplayed(saved))
        assertEquals("1.234,5", NumberStyle(OFF, COMMA).toDisplayed(saved))
        assertEquals("1\u00a0234,5", NumberStyle(SPACE, COMMA).toDisplayed(saved))
    }

    @Test
    fun testSharedCalculationCanBePasted() {
        allStyles.forEach { style ->
            val shared = style.toDisplayed("${style.group("1234567.5+1000")} = 1,235,567.5")
            assertEquals(
                "$style",
                "1234567.5+1000",
                parsePastedExpression(shared, style.decimalSeparator)
            )
        }
    }
}
