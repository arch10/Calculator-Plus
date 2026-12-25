package com.gigaworks.tech.calculator.ui.main.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MemoryTest {

    @Test
    fun testAddAndSubtractAreExact() {
        assertEquals("0.3", addToMemory("0.1", "0.2"))
        assertEquals("0.1", subtractFromMemory("0.3", "0.2"))
        assertEquals("0", subtractFromMemory("0.3", "0.3"))
        assertEquals("1234568.5", addToMemory("1", "1,234,567.5"))
    }

    @Test
    fun testEmptyMemoryCountsAsZero() {
        assertEquals("5", addToMemory("", "5"))
        assertEquals("-5", subtractFromMemory("", "5"))
    }

    @Test
    fun testSmallValues() {
        assertEquals("0.0001", addToMemory("0.00005", "0.00005"))
        assertEquals("3.3333333E-7", toMemoryValue("3.3333333E-7"))
        assertEquals("1.0E-60", toMemoryValue("1.0E-60"))
        assertEquals("0.0000033", addToMemory("0.000003", "3.0E-7"))
        assertEquals("5", addToMemory("5", "1.0E-60"))
    }

    @Test
    fun testLargeValues() {
        assertEquals("20000000", addToMemory("1.0E7", "10,000,000"))
        assertEquals("1.2676506E30", toMemoryValue("1.2676506E30"))
        assertEquals("1.0E30", toMemoryValue("1.0000000E30"))
        assertEquals("1.0E100000", addToMemory("1.0E100000", "1"))
    }

    @Test
    fun testTextIsNotStored() {
        listOf("", "Invalid expression", "Error", "5+", "NaN").forEach {
            assertNull(it, toMemoryValue(it))
            assertNull(it, addToMemory("5", it))
            assertNull(it, subtractFromMemory("5", it))
        }
    }

    @Test
    fun testStoredValueWorksInAnExpression() {
        val defaultLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            listOf(
                "3.3333333E-7" to "6.6666666E-7",
                "1.2676506E30" to "2.5353012E30",
                "-0.5" to "-1"
            ).forEach { (displayed, doubled) ->
                val memory = toMemoryValue(displayed).orEmpty()
                assertTrue(memory, memory.isNumber())
                val input = handleConstantClickAtCursor(ExpressionInput("2", 1), memory, false)
                val result = getResult(prepareExpression(input.expression), "DEG")
                assertEquals(doubled, roundMyAnswer(result, 10))
            }
        } finally {
            Locale.setDefault(defaultLocale)
        }
    }
}
