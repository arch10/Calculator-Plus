package com.gigaworks.tech.calculator.ui.main.helper

import com.gigaworks.tech.calculator.util.ResultFormat
import com.gigaworks.tech.calculator.util.ResultFormat.ENGINEERING
import com.gigaworks.tech.calculator.util.ResultFormat.FRACTION
import com.gigaworks.tech.calculator.util.ResultFormat.NORMAL
import com.gigaworks.tech.calculator.util.ResultFormat.SCIENTIFIC
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatResultTest {

    private fun calculate(expression: String, format: ResultFormat, precision: Int = 6) =
        formatResult(getResult(prepareExpression(expression), "DEG"), precision, format)

    private fun assertFormat(format: ResultFormat, vararg cases: Pair<String, String>) {
        cases.forEach { (expression, expected) ->
            assertEquals(expression, expected, calculate(expression, format))
        }
    }

    @Test
    fun testNormal() {
        listOf("1÷3", "2^100", "√2", "5−5", "1÷3000000").forEach {
            val answer = getResult(prepareExpression(it), "DEG")
            assertEquals(roundMyAnswer(answer, 6), formatResult(answer, 6, NORMAL))
        }
        assertEquals("", formatResult("", 6, SCIENTIFIC))
    }

    @Test
    fun testScientific() {
        assertFormat(
            SCIENTIFIC,
            "12345×1" to "1.2345E4",
            "2+3" to "5E0",
            "5−5" to "0",
            "0−1500" to "-1.5E3",
            "1÷3000" to "3.333333E-4",
            "9999999.9×1" to "1E7",
            "2^100" to "1.267651E30"
        )
        assertEquals("1.23E4", calculate("12345×1", SCIENTIFIC, precision = 2))
    }

    @Test
    fun testEngineering() {
        assertFormat(
            ENGINEERING,
            "12345×1" to "12.345E3",
            "2+3" to "5E0",
            "1÷4" to "250E-3",
            "1000×1000" to "1E6",
            "999999.9999999×1" to "1E6",
            "1÷3000000" to "333.333333E-9",
            "0−1500" to "-1.5E3"
        )
    }

    @Test
    fun testFraction() {
        assertFormat(
            FRACTION,
            "3÷8" to "3/8",
            "1÷3+1÷6" to "1/2",
            "0.1+0.2" to "3/10",
            "0−1.25" to "-5/4",
            "sin(30)" to "1/2",
            "1÷3×3" to "1",
            "12345.5×1" to "24691/2",
            "1234567.5×1" to "2469135/2"
        )
    }

    @Test
    fun testValuesWithoutASimpleFractionStayDecimal() {
        assertFormat(
            FRACTION,
            "√2" to "1.414214",
            "π×1" to "3.141593",
            "ln(2)" to "0.693147",
            "2^100" to "1.2676506E30",
            "1÷3000000" to "3.3333333E-7",
            "5−5" to "0",
            "1÷10^20" to "1.0000000E-20"
        )
        for (n in 2..2000) {
            val root = kotlin.math.sqrt(n.toDouble())
            if (root % 1 != 0.0) {
                assertFalse("√$n", calculate("√$n", FRACTION).contains('/'))
            }
        }
    }

    @Test
    fun testResultsCanBeReused() {
        val expression = "3÷8"
        ResultFormat.entries.forEach { format ->
            val result = calculate(expression, format)
            assertTrue(result, isResult(result))
            val reused = resultToExpression(result)
            assertTrue(reused, isValue(reused))
            assertEquals(reused, "0.140625", calculate("$reused^2", NORMAL))
        }
        assertEquals("(-5÷4)", resultToExpression("-5/4"))
        assertEquals("-1.25", calculate("(-5÷4)", NORMAL))
        assertEquals("(1,234÷5)", resultToExpression("1,234/5"))
        assertTrue(isResult("1,234/5"))
        assertTrue(isValue("(1,234÷5)"))
    }

    @Test
    fun testOtherTextIsNotAResult() {
        listOf("", "Domain error", "3÷8", "1/").forEach { assertFalse(it, isResult(it)) }
        listOf("", "3÷8", "(3÷8)×2", "(3+8)").forEach { assertFalse(it, isValue(it)) }
    }

    @Test
    fun testExponentTakesNoDecimalPoint() {
        listOf("5E0", "1.5E3", "3.0E-7").forEach { assertEquals(it, handleClick(it, ".")) }
    }
}
