package com.gigaworks.tech.calculator.ui.main.helper

import com.gigaworks.tech.calculator.util.DecimalSeparator
import com.gigaworks.tech.calculator.util.NumberSeparator
import com.gigaworks.tech.calculator.util.NumberStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class NumberInputTest {

    /** Types [keys] into a new converter, where "<" deletes and "~" changes the sign. */
    private fun type(keys: String, start: String = "1") =
        keys.fold(NumberInput(start)) { input, key ->
            when (key) {
                '<' -> input.delete()
                '~' -> input.toggleSign()
                else -> input.type(key)
            }
        }.text

    @Test
    fun `typing replaces the initial number`() {
        assertEquals("5", type("5"))
        assertEquals("25", type("25"))
        assertEquals("0.", type("."))
        assertEquals("0", type("<"))
        assertEquals("13", type("<3", start = "19"))
    }

    @Test
    fun `zeros do not lead a number`() {
        assertEquals("0", type("000"))
        assertEquals("7", type("007"))
        assertEquals("0.007", type("0.007"))
    }

    @Test
    fun `only one decimal point is accepted`() {
        assertEquals("1.25", type("1.2.5"))
    }

    @Test
    fun `number of digits is limited`() {
        assertEquals("123456789012345", type("12345678901234567"))
        assertEquals("1234567890.12345", type("1234567890.1234567"))
    }

    @Test
    fun `delete ends at zero`() {
        assertEquals("1.", type("1.5<"))
        assertEquals("0", type("15<<<"))
        assertEquals("0", type("~5<<"))
    }

    @Test
    fun `sign can come first or last`() {
        assertEquals("-5", type("~5"))
        assertEquals("-5", type("5~"))
        assertEquals("5", type("5~~"))
        assertEquals("-0.5", type("~.5"))
        assertEquals("-5", type("~05"))
    }

    @Test
    fun `value is read while it is being typed`() {
        listOf("1.", "0.", "-0", "-0.", "-0.0").forEach { NumberInput(it).value }
        assertEquals("1.5".toBigDecimal(), NumberInput("1.5").value)
    }

    @Test
    fun `digits are grouped while a fraction is being typed`() {
        val indian = NumberStyle(NumberSeparator.INDIAN)
        val german = NumberStyle(NumberSeparator.INTERNATIONAL, DecimalSeparator.COMMA)
        assertEquals("1,234.", NumberInput("1234.").toDisplayed(NumberStyle()))
        assertEquals("-1,234.5678", NumberInput("-1234.5678").toDisplayed(NumberStyle()))
        assertEquals("12,34,567", NumberInput("1234567").toDisplayed(indian))
        assertEquals("1.234.567,50", NumberInput("1234567.50").toDisplayed(german))
    }

    @Test
    fun `converted number keeps its exact value until it is edited`() {
        val exact = "0.00422675".toBigDecimal()
        val converted = NumberInput("0.0042", exact = exact)
        assertEquals(exact, converted.value)
        assertEquals(exact.negate(), converted.toggleSign().value)
        assertEquals(exact, converted.toggleSign().toggleSign().value)
        assertEquals("0.004".toBigDecimal(), converted.delete().value)
        assertEquals("7".toBigDecimal(), converted.type('7').value)
    }

    @Test
    fun `deleting a number with an exponent clears it`() {
        assertEquals("0", NumberInput("1E-12").delete().text)
        assertEquals("0", NumberInput("6.5E17").delete().text)
    }

    @Test
    fun `ignores keys that exceed the maximum`() {
        val max = 100.toBigDecimal()
        fun typePercent(keys: String) =
            keys.fold(NumberInput("0")) { input, key -> input.type(key, max) }.text
        assertEquals("100", typePercent("100"))
        assertEquals("100", typePercent("1000"))
        assertEquals("10", typePercent("101"))
        assertEquals("100.0", typePercent("100.05"))
        assertEquals("99.5", typePercent("99.5"))
    }
}
