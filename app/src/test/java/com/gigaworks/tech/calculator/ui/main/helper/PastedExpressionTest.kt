package com.gigaworks.tech.calculator.ui.main.helper

import com.gigaworks.tech.calculator.util.DecimalSeparator
import com.gigaworks.tech.calculator.util.DecimalSeparator.COMMA
import com.gigaworks.tech.calculator.util.DecimalSeparator.POINT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PastedExpressionTest {

    private fun assertPasted(separator: DecimalSeparator, vararg cases: Pair<String, String>) {
        cases.forEach { (text, expected) ->
            assertEquals(text, expected, parsePastedExpression(text, separator))
        }
    }

    @Test
    fun testNumbers() {
        assertPasted(
            POINT,
            "42" to "42",
            " 1,234.56\n" to "1234.56",
            "1.234,56" to "1234.56",
            "1,234,567" to "1234567",
            "12,34,567.8" to "1234567.8",
            "1.234.567" to "1234567",
            "1 234,56" to "1234.56",
            "1\u00a0234\u202f567" to "1234567",
            "1'234.5" to "1234.5",
            "$1,299.00" to "1299.00",
            "19,99 €" to "19.99",
            "-5" to "−5",
            "−5" to "−5",
            ".5" to "0.5",
            "1,5" to "1.5",
            "0,125" to "0.125"
        )
    }

    @Test
    fun testAmbiguousNumbersFollowTheSetting() {
        assertPasted(POINT, "1.234" to "1.234", "1,234" to "1234")
        assertPasted(COMMA, "1.234" to "1234", "1,234" to "1.234", "1.5" to "1.5")
    }

    @Test
    fun testExponents() {
        assertPasted(
            POINT,
            "1.5E-7" to "1.5E-7",
            "1.5e−7" to "1.5E-7",
            "1e5" to "1E5",
            "2.5E+3" to "2.5E3",
            "3e-2-1" to "3E-2−1",
            "2×e" to "2×e"
        )
        assertPasted(COMMA, "1,5E-7" to "1.5E-7")
    }

    @Test
    fun testExpressions() {
        assertPasted(
            POINT,
            "5 + 3" to "5+3",
            "5*3/2-1" to "5×3÷2−1",
            "5 x 3" to "5×3",
            "5 X 3" to "5×3",
            "2**3" to "2^3",
            "3²" to "3^2",
            "=1,000*2" to "1000×2",
            "5+3 = 8" to "5+3",
            "sqrt(16)+PI" to "√(16)+π",
            "Sin(30)" to "sin(30)",
            "asin(0.5)" to "sin⁻¹(0.5)",
            "arctan(1)" to "tan⁻¹(1)",
            "cos^-1(0)" to "cos⁻¹(0)",
            "sin⁻¹(1)" to "sin⁻¹(1)",
            "(3÷8)" to "(3÷8)",
            "3/8" to "3÷8",
            "(2+3" to "(2+3",
            "5!+10%" to "5!+10%"
        )
        // the text is a calculation, even though the answer is an error
        assertPasted(POINT, "1/0" to "1÷0", "√(-4)" to "√(−4)", "12!!" to "12!!", "200000000!" to "200000000!")
    }

    @Test
    fun testOtherTextIsRejected() {
        listOf(
            "", "  ", "=", "hello", "tel: 555", "5 3", "10\n20", "1.2.3", "1,23,4", "1,234,56",
            "5×÷3", "×", "()", "a+b", "https://example.com/1", "1.5E-7.5", "12:30", "5&3",
            "1111111111111111&", "1".repeat(499) + "&", "1.5+".repeat(100) + "&", "9".repeat(501)
        ).forEach { text ->
            DecimalSeparator.entries.forEach { assertNull(text, parsePastedExpression(text, it)) }
        }
    }
}
