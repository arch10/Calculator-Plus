package com.gigaworks.tech.calculator.ui.main.helper

import com.gigaworks.tech.calculator.util.AngleType
import com.gigaworks.tech.calculator.util.CalculationException
import com.gigaworks.tech.calculator.util.CalculationMessage
import org.junit.Assert.*
import org.junit.Test

class EvaluateUnitTest {

    @Test
    fun testPrepareExpression() {
        assertEquals("", prepareExpression(""))
        assertEquals("5/6", prepareExpression("5÷6"))
        assertEquals("5+${Math.E}", prepareExpression("5+e"))
        assertEquals("5+-5", prepareExpression("5-5"))
        assertEquals("5/-5", prepareExpression("5÷-5"))
        assertEquals("5^-5", prepareExpression("5^-5"))
    }

    @Test
    fun testGetResult() {
        val deg = AngleType.DEG.name
        val rad = AngleType.RAD.name
        assertEquals("10", roundMyAnswer(getResult("5+5", deg)))
        assertEquals("1", roundMyAnswer(getResult("sin(90)", deg)))
        assertEquals("0", roundMyAnswer(getResult("cos(90)", deg)))
        assertEquals("1", roundMyAnswer(getResult("sin(${Math.PI}/2)", rad)))
        assertEquals("0", roundMyAnswer(getResult("cos(${Math.PI}/2)", rad)))
        assertEquals("0", roundMyAnswer(getResult("tan(0)", deg)))
        assertEquals("0", roundMyAnswer(getResult("tan(${Math.PI})", rad)))
        assertEquals("90", roundMyAnswer(getResult("sin⁻¹(1)", deg)))
        assertEquals("0", roundMyAnswer(getResult("cos⁻¹(1)", deg)))
        assertEquals("45", roundMyAnswer(getResult("tan⁻¹(1)", deg)))
        assertEquals("1", roundMyAnswer(getResult("log(10)", deg)))
        assertEquals("1", roundMyAnswer(getResult("ln(${Math.E})", deg)))
        assertEquals("2", roundMyAnswer(getResult("√4", deg)))
        assertEquals("2", roundMyAnswer(getResult("√√16", deg)))
        assertEquals("-2", roundMyAnswer(getResult("+-√4", deg)))
        assertEquals("-2", roundMyAnswer(getResult("+-∛8", deg)))
        assertEquals("120", roundMyAnswer(getResult("5!", deg)))
        assertEquals("0.05", roundMyAnswer(getResult("5%", deg)))
        assertEquals("220", roundMyAnswer(getResult("200+10%", deg)))
        assertEquals("25", roundMyAnswer(getResult("5^2", deg)))
        assertEquals("5", roundMyAnswer(getResult("25^(1/2)", deg)))
        // Test negative base exponentiation
        assertEquals("1024", roundMyAnswer(getResult("(-2)^10", deg))) // Even exponent: should be positive
        assertEquals("-8", roundMyAnswer(getResult("(-2)^3", deg))) // Odd exponent: should be negative
        assertEquals("4", roundMyAnswer(getResult("(-2)^2", deg))) // Even exponent: should be positive
        assertEquals("-32", roundMyAnswer(getResult("(-2)^5", deg))) // Odd exponent: should be negative
        assertEquals("16", roundMyAnswer(getResult("(-2)^4", deg))) // Even exponent: should be positive
        // Test edge cases
        assertEquals("1", roundMyAnswer(getResult("(-1)^2", deg))) // (-1)^2 = 1
        assertEquals("-1", roundMyAnswer(getResult("(-1)^3", deg))) // (-1)^3 = -1
        assertEquals("9", roundMyAnswer(getResult("(-3)^2", deg))) // (-3)^2 = 9
        // Test integer exponents that are represented as decimals
        assertEquals("16", roundMyAnswer(getResult("(-2)^4.0", deg))) // (-2)^4.0 = 16 (even)
        assertEquals("-8", roundMyAnswer(getResult("(-2)^3.0", deg))) // (-2)^3.0 = -8 (odd)
        // Test zero and one exponents
        assertEquals("1", roundMyAnswer(getResult("(-5)^0", deg))) // Any number to power 0 = 1
        assertEquals("-5", roundMyAnswer(getResult("(-5)^1", deg))) // Any number to power 1 = itself
        assertEquals("50", roundMyAnswer(getResult("5000/100", deg)))
        assertEquals("3.333333", roundMyAnswer(getResult("10/3", deg)))
        assertEquals("500000", roundMyAnswer(getResult("5000*100", deg)))
        assertEquals("5100", roundMyAnswer(getResult("5000+100", deg)))
        assertEquals("41", roundMyAnswer(getResult("5+9*8/2", deg)))
        assertEquals("46", roundMyAnswer(getResult("2*5+9*8/2", deg)))
        assertEquals("56", roundMyAnswer(getResult("(5+9)*8/2", deg)))
        assertEquals("5", roundMyAnswer(getResult("5+", deg)))
    }

    private fun assertCalculated(expected: String, expression: String) {
        val result = getResult(prepareExpression(expression), AngleType.DEG.name)
        assertEquals(expression, expected, roundMyAnswer(result))
    }

    @Test
    fun testMinusAppliesToTheWholePower() {
        assertCalculated("-4", "−2^2")
        assertCalculated("1", "5−2^2")
        assertCalculated("1", "10−3^2")
        assertCalculated("-18", "2×−3^2")
        assertCalculated("-1.5", "6÷−2^2")
        assertCalculated("-0.25", "−2^−2")
        assertCalculated("0.25", "2^−2")
        assertCalculated("-1.414214", "−2^0.5")
        assertCalculated("-9.869604", "−π^2")
        assertCalculated("-36", "−3!^2")
        assertCalculated("-4", "−√4^2")
        assertCalculated("-0.25", "−sin(30)^2")
        assertCalculated("4", "(−2)^2")
        assertCalculated("-8", "(−2)^3")
        assertCalculated("-4", "−(2)^2")
        assertCalculated("-4", "−(−2)^2")
        assertCalculated("-3", "1−(−2)^2")
    }

    @Test
    fun testMinusBeforeNegativeBracket() {
        assertCalculated("7", "5−(2−4)")
        assertCalculated("8", "5−(−3)")
        assertCalculated("3", "−(−3)")
        assertCalculated("-3", "−(−(−3))")
        assertCalculated("2", "5−(3)")
        assertCalculated("-15", "5×(−3)")
        assertCalculated("-14", "−(3+4)×2")
    }

    @Test
    fun testMinusBeforeFunctionsAndRoots() {
        assertCalculated("-2", "−√4")
        assertCalculated("3", "5−√4")
        assertCalculated("-6", "3×−√4")
        assertCalculated("0.25", "2^−√4")
        assertCalculated("-2", "−∛8")
        assertCalculated("-0.5", "−sin(30)")
        assertCalculated("-2.5", "5×−cos(60)")
        assertCalculated("3", "5−log(100)")
        assertCalculated("-1", "−ln(e)")
        assertCalculated("-90", "−sin⁻¹(1)")
        assertCalculated("9", "10−tan(45)")
        assertCalculated("-120", "−5!")
        assertCalculated("-1", "5−3!")
        assertCalculated("-6", "(−3)!")
    }

    @Test
    fun testMinusWithPercent() {
        assertCalculated("-0.1", "−10%")
        assertCalculated("-0.5", "5×−10%")
        assertCalculated("90", "100−10%")
        assertCalculated("85", "100−10%−5")
        assertCalculated("-110", "−100+10%")
        assertCalculated("-90", "−100−10%")
        assertCalculated("198", "200−sin(90)%")
        assertCalculated("110", "100−(−10)%")
        assertCalculated("-4.4", "−2^2+10%")
    }

    @Test
    fun testPrepareIncompleteExpression() {
        assertEquals("5.0+3", prepareExpression("5.+3"))
        assertEquals("5+0.5", prepareExpression("5+.5"))
        assertEquals("1.0E10", prepareExpression("1.E10"))
        assertEquals("(5)+3", prepareExpression("(5-)+3"))
        assertEquals("(5)", prepareExpression("(5*-)"))
        assertEquals("(3)", prepareExpression("(+3)"))
        assertEquals("(-3)", prepareExpression("(-3)"))
    }

    @Test
    fun testImplicitMultiplication() {
        assertEquals("5*${Math.PI}", prepareExpression("5π"))
        assertEquals("${Math.PI}*5", prepareExpression("π5"))
        assertEquals("${Math.E}*${Math.PI}", prepareExpression("eπ"))
        assertEquals("2*(3)*4", prepareExpression("2(3)4"))
        assertEquals("(2)*(3)", prepareExpression("(2)(3)"))
        assertEquals("5!*3", prepareExpression("5!3"))
        assertEquals("5*√4", prepareExpression("5√4"))
        assertEquals("2*sin⁻¹(1)", prepareExpression("2sin⁻¹(1)"))
        assertEquals("sin(cos(1))", prepareExpression("sin(cos(1))"))
        assertEquals("1.5E10", prepareExpression("1.5E10"))
        assertEquals("1234.5", prepareExpression("1,234.5"))

        val deg = AngleType.DEG.name
        assertEquals("15.707963", roundMyAnswer(getResult(prepareExpression("5π"), deg)))
        assertEquals("24", roundMyAnswer(getResult(prepareExpression("2(3)4"), deg)))
        assertEquals("8", roundMyAnswer(getResult(prepareExpression("5.+3"), deg)))
    }

    @Test
    fun testSmallResultsCanBeReused() {
        val small = roundMyAnswer(getResult(prepareExpression("1÷3000000"), AngleType.DEG.name))
        assertEquals("3.3333333E-7", small)
        assertTrue(small.isNumber())
        assertCalculated("6.6666666E-7", "$small×2")
        assertCalculated("-6.6666666E-7", "−$small×2")
        assertCalculated("-1", "3.0E-7−1")
        assertCalculated("-6.0000000E-7", "2×−3.0E-7")
        assertCalculated("1", "2^3.0E-7")
        assertCalculated("2.0000000E-4", "√4.0E-8")
        assertCalculated("0", "3.0E-7−3.0E-7")
        assertCalculated("1", "(3.0E-7)÷3.0E-7")
        assertCalculated("5", "5−3.0E-7")
    }

    @Test
    fun testRoots() {
        assertCalculated("0.001", "√√(1÷10^12)")
        assertCalculated("1.0000000E10", "√√(10^40)")
        assertCalculated("-2", "∛−8")
        assertCalculated("-2", "∛(0−8)")
        assertCalculated("-2", "√4×−√1")
        assertCalculated("0", "√0")
    }

    @Test
    fun testDomainErrors() {
        listOf(
            "√(0−4)", "√−4", "√√(0−4)", "√∛(0−8)", "5+√(0−4)",
            "log(0)", "ln(0)", "log(0−1)", "ln(0−1)", "(0−2)^0.5"
        ).forEach { assertFails(CalculationMessage.DOMAIN_ERROR, it) }
        assertFails(CalculationMessage.DIVIDE_BY_ZERO, "0^−1")
        assertFails(CalculationMessage.DIVIDE_BY_ZERO, "0^(0−0.5)")
    }

    @Test(timeout = 10_000)
    fun testLargeFactorials() {
        assertCalculated("2.8462597E35659", "10000!")
        assertCalculated("-2.8462597E35659", "(−10000)!")
        assertCalculated("2.6012189E1746", "3!!!")
        assertCalculated("1.6097144E1859933", "9!!")
        listOf("250000001!", "(−250000001)!", "12!!", "20!!", "25!!", "9!!!", "5+12!!×2")
            .forEach { assertFails(CalculationMessage.VALUE_TOO_LARGE, it) }
        listOf("2.5!", "(1÷3)!").forEach { assertFails(CalculationMessage.DOMAIN_ERROR, it) }
    }

    @Test(timeout = 10_000)
    fun testPowersOfExtremeNumbers() {
        val large = "(10^400000000)"
        listOf("2^10!!", "2^$large", "(−2)^$large", "0.5^(−$large)")
            .forEach { assertFails(CalculationMessage.VALUE_TOO_LARGE, it) }
        assertFails(CalculationMessage.DOMAIN_ERROR, "(−2)^(1÷$large)")
        assertCalculated("0", "0.5^$large")
        assertCalculated("0", "2^(−$large)")
        assertCalculated("0", "0^$large")
        assertCalculated("1", "1^$large")
        assertCalculated("1", "(−1)^$large")
        assertCalculated("1", "2^(1÷$large)")
        assertCalculated("1.0000000E-200000000", "(1÷$large)^0.5")
        assertCalculated("1.0000000E200000000", "(1÷$large)^(−0.5)")
        assertCalculated("1.0000000E-800000000", "(1÷$large)^2")
    }

    @Test(timeout = 10_000)
    fun testSlowCalculationsTimeOut() {
        listOf("200000000!", "(200000000!)", "2+200000000!%", "5%+200000000!").forEach {
            val exception = assertThrows(it, CalculationException::class.java) {
                getResult(prepareExpression(it), AngleType.DEG.name, TimeLimit(100))
            }
            assertEquals(it, CalculationMessage.TIMEOUT, exception.msg)
        }
    }

    @Test(timeout = 10_000)
    fun testCancelledCalculationStops() {
        var checks = 0
        val exception = assertThrows(CalculationException::class.java) {
            getResult("200000000!", AngleType.DEG.name, TimeLimit(60_000) { ++checks == 3 })
        }
        assertEquals(CalculationMessage.TIMEOUT, exception.msg)
        assertEquals(3, checks)
    }

    private fun assertFails(message: CalculationMessage, expression: String) {
        val exception = assertThrows(expression, CalculationException::class.java) {
            getResult(prepareExpression(expression), AngleType.DEG.name)
        }
        assertEquals(expression, message, exception.msg)
    }

}
