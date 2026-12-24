package com.gigaworks.tech.calculator.ui.main.helper

import com.gigaworks.tech.calculator.util.AngleType
import com.gigaworks.tech.calculator.util.CalculationException
import com.gigaworks.tech.calculator.util.CalculationMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.random.Random

/** Evaluates expressions that were edited at the cursor instead of typed from left to right. */
class CursorEvaluationTest {

    // Mirrors MainViewModel.calculateExpression, which needs a Context and can't run in a unit test.
    private fun calculate(expression: String): String {
        val balanced =
            if (isExpressionBalanced(expression)) expression else tryBalancingBrackets(expression)
        return roundMyAnswer(getResult(prepareExpression(balanced), AngleType.DEG.name))
    }

    // Null stands for any failure: MainViewModel reports all of them as an error.
    private fun calculateOrNull(expression: String): String? = try {
        calculate(expression)
    } catch (_: Exception) {
        null
    }

    // '|' marks the cursor.
    private fun input(marked: String) =
        ExpressionInput(marked.replace("|", ""), marked.indexOf('|'))

    private fun press(marked: String, vararg keys: String): String =
        keys.fold(input(marked)) { input, key ->
            if (key == DELETE) handleDeleteAtCursor(input) else handleClickAtCursor(input, key)
        }.expression

    private fun assertEdit(
        marked: String,
        vararg keys: String,
        expression: String,
        result: String?
    ) {
        val edited = press(marked, *keys)
        assertEquals(expression, edited)
        assertEquals("Result of $edited", result, calculateOrNull(edited))
    }

    @Test
    fun testInsertedDigits() {
        assertEdit("1|3+5", "2", expression = "123+5", result = "128")
        assertEdit("|5+5", "1", expression = "15+5", result = "20")
        assertEdit("5+|5", "1", "0", expression = "5+105", result = "110")
        assertEdit("(|5+5)×2", "1", expression = "(15+5)×2", result = "40")
        assertEdit("1|5", ".", expression = "1.5", result = "1.5")
        assertEdit("1.5|E10", "2", expression = "1.52E10", result = "1.5200000E10")
    }

    @Test
    fun testInsertedOperators() {
        assertEdit("12|34", "+", expression = "12+34", result = "46")
        assertEdit("12|34", "−", expression = "12−34", result = "-22")
        assertEdit("|5+3", "−", expression = "−5+3", result = "-2")
        assertEdit("5|+3", "×", expression = "5×3", result = "15")
        assertEdit("5|−3", "×", expression = "5×−3", result = "-15")
        assertEdit("5|−3", "÷", expression = "5÷−3", result = "-1.666667")
        assertEdit("5|−3", "+", expression = "5+−3", result = "2")
        assertEdit("5|−3", "−", expression = "5−3", result = "2")
        assertEdit("5|+3", "!", expression = "5!+3", result = "123")
        assertEdit("200+10|+5", "%", expression = "200+10%+5", result = "225")
    }

    @Test
    fun testInsertedBrackets() {
        assertEdit("|5+3)×2", "(", expression = "(5+3)×2", result = "16")
        assertEdit("(5+3|×2", ")", expression = "(5+3)×2", result = "16")
        assertEdit("2|3+4", "(", expression = "2×(3+4", result = "14")
        assertEdit("5+3|2", ")", expression = "5+3)2", result = "16")
    }

    @Test
    fun testInsertedFunctionsAndConstants() {
        assertEdit("|30", "sin", expression = "sin(30", result = "0.5")
        assertEdit("2|30", "sin", expression = "2×sin(30", result = "1")
        assertEdit("|9+7", "√", expression = "√9+7", result = "10")
        assertEdit("|5", "π", expression = "π5", result = "15.707963")
        assertEdit("|π", "5", expression = "5π", result = "15.707963")
        assertEdit("5|5", "π", expression = "5×π5", result = "78.539816")
        assertEdit("5+|(2)", "3", expression = "5+3(2)", result = "11")
        assertEdit("|sin(30)", "4", expression = "4sin(30)", result = "2")
        assertEdit("5|3", "!", expression = "5!3", result = "360")
    }

    @Test
    fun testMemoryRecalledBeforeANumber() {
        val edited = handleConstantClickAtCursor(input("5+|3"), "12", isPrevResult = false)
        assertEquals("5+12×3", edited.expression)
        assertEquals("41", calculate(edited.expression))
    }

    @Test
    fun testDeletedOperatorLeavesAdjacentOperands() {
        assertEdit("2+|3", DELETE, expression = "23", result = "23")
        assertEdit("2+|π", DELETE, expression = "2π", result = "6.283185")
        assertEdit("π+|2", DELETE, expression = "π2", result = "6.283185")
        assertEdit("π+|π", DELETE, expression = "ππ", result = "9.869604")
        assertEdit("2+|(3)", DELETE, expression = "2(3)", result = "6")
        assertEdit("(2)+|3", DELETE, expression = "(2)3", result = "6")
        assertEdit("(2)+|(3)", DELETE, expression = "(2)(3)", result = "6")
        assertEdit("2+|√9", DELETE, expression = "2√9", result = "6")
        assertEdit("√9+|√4", DELETE, expression = "√9√4", result = "6")
        assertEdit("2+|log(100)", DELETE, expression = "2log(100)", result = "4")
        assertEdit("sin(30)+|2", DELETE, expression = "sin(30)2", result = "1")
        assertEdit("sin(30)+|cos(60)", DELETE, expression = "sin(30)cos(60)", result = "0.25")
        assertEdit("3!+|2", DELETE, expression = "3!2", result = "12")
        assertEdit("50%+|2", DELETE, expression = "50%2", result = "1")
    }

    @Test
    fun testImplicitMultiplicationMatchesExplicitOne() {
        listOf(
            "6÷2×(3)", "2^3×(2)", "2×(3)^2", "5−2×(3)", "2^2×π", "2×√4^2", "200+10%×5", "−2×(3)"
        ).forEach {
            assertEquals(it, calculate(it), calculate(it.replace("×", "")))
        }
    }

    @Test
    fun testDeletedBrackets() {
        assertEdit("(|5+3)×2", DELETE, expression = "5+3)×2", result = "16")
        assertEdit("(5+3)|×2", DELETE, expression = "(5+3×2", result = "11")
        assertEdit("5×sin(|30)", DELETE, expression = "5×30)", result = "150")
    }

    @Test
    fun testDanglingOperatorBeforeClosingBracketIsIgnored() {
        assertEdit("(5+2|)+3", DELETE, expression = "(5+)+3", result = "8")
        assertEdit("(5−2|)+3", DELETE, expression = "(5−)+3", result = "8")
        assertEdit("(5×2|)+3", DELETE, expression = "(5×)+3", result = "8")
        assertEdit("(5÷2|)+3", DELETE, expression = "(5÷)+3", result = "8")
        assertEdit("(5^2|)+3", DELETE, expression = "(5^)+3", result = "8")
        assertEdit("(5×−2|)+3", DELETE, expression = "(5×−)+3", result = "8")
        assertEdit("sin(30|)", "−", expression = "sin(30−)", result = "0.5")
    }

    @Test
    fun testLeadingPlusIsIgnored() {
        assertEdit("5|+3", DELETE, expression = "+3", result = "3")
        assertEdit("(5|+3)×2", DELETE, expression = "(+3)×2", result = "6")
        assertEdit("sin(5|+30)", DELETE, expression = "sin(+30)", result = "0.5")
        assertEdit("(5|−3)×2", DELETE, expression = "(−3)×2", result = "-6")
    }

    @Test
    fun testDoubleMinusIsAddition() {
        assertEdit("8−2|−3", DELETE, expression = "8−−3", result = "11")
        assertEdit("5×−2|−3", DELETE, expression = "5×−−3", result = "15")
        assertEdit("(2|−−3)×2", DELETE, expression = "(−−3)×2", result = "6")

        val recalled = handleConstantClickAtCursor(input("8−|+1"), "-3", isPrevResult = false)
        assertEquals("12", calculate(recalled.expression))
    }

    @Test
    fun testMinusInsertedBeforePowerAndBrackets() {
        assertEdit("|2^2", "−", expression = "−2^2", result = "-4")
        assertEdit("5|2^2", "−", expression = "5−2^2", result = "1")
        assertEdit("(|2)^2", "−", expression = "(−2)^2", result = "4")
        assertEdit("5|(2−4)", "−", expression = "5−(2−4)", result = "7")
        assertEdit("5−(|3)", "−", expression = "5−(−3)", result = "8")
    }

    @Test
    fun testIncompleteDecimals() {
        assertEdit("5|+3", ".", expression = "5.+3", result = "8")
        assertEdit("(5|)×2", ".", expression = "(5.)×2", result = "10")
        assertEdit("5|!", ".", expression = "5.!", result = "120")
        assertEdit("5|π", ".", expression = "5.π", result = "15.707963")
        assertEdit("0|.5+1", DELETE, expression = ".5+1", result = "1.5")
        assertEdit("√√0|.0625", DELETE, expression = "√√.0625", result = "0.5")
        assertEdit("√√16|+3", ".", expression = "√√16.+3", result = "5")
        assertEdit("1.5+|2.5", DELETE, expression = "1.52.5", result = null)
    }

    @Test
    fun testUnfinishedExpressionsFailInsteadOfGivingAWrongResult() {
        assertEdit("5|×3", DELETE, expression = "×3", result = null)
        assertEdit("5+2|×3", DELETE, expression = "5+×3", result = null)
        assertEdit("(5|)+3", DELETE, expression = "()+3", result = null)
        assertEdit("sin(5|)", DELETE, expression = "sin()", result = null)
        assertEdit("√9|+3", DELETE, expression = "√+3", result = null)
        assertEdit("5|!", DELETE, expression = "!", result = null)
        assertEdit("5^2|×3", DELETE, expression = "5^×3", result = null)
        assertEdit("1.5|E10", "+", expression = "1.5+E10", result = null)
        assertEdit("5|", DELETE, expression = "", result = "")
    }

    @Test
    fun testDivideByZeroIsStillReported() {
        listOf(press("5÷1|0", DELETE), press("5÷|(3)", "0")).forEach {
            try {
                fail("$it = ${calculate(it)}")
            } catch (e: CalculationException) {
                assertEquals(it, CalculationMessage.DIVIDE_BY_ZERO, e.msg)
            }
        }
    }

    @Test
    fun testAnyCharacterCanBeRemovedAndTypedAgain() {
        WELL_FORMED.forEach { expression ->
            val expected = calculate(expression)
            expression.indices.filterNot { expression.isInsideFunctionName(it) }.forEach { index ->
                val cursor = index + 1
                val deleted = handleDeleteAtCursor(ExpressionInput(expression, cursor))
                assertEquals(index, deleted.cursor)

                val restored = handleClickAtCursor(deleted, expression[index].toString())
                assertEquals(ExpressionInput(expression, cursor), restored)
                assertEquals(expected, calculate(restored.expression))
            }
        }
    }

    @Test
    fun testCursorSurvivesNumberFormatting() {
        WELL_FORMED.plus(listOf("1234567", "1234567.891+1000", "−100000")).forEach { expression ->
            listOf(false, true).forEach { isIndian ->
                val displayed = addNumberSeparator(expression, isIndian = isIndian)
                assertEquals(calculate(expression), calculate(displayed))
                (0..expression.length)
                    .filter { snapCursorToToken(expression, it) == it }
                    .forEach { cursor ->
                        assertEquals(
                            ExpressionInput(expression, cursor),
                            toExpressionInput(displayed, toDisplayedCursor(displayed, cursor))
                        )
                    }
            }
        }
    }

    @Test
    fun testRandomEditsMatchReferenceEvaluator() {
        val random = Random(SEED)
        val keys = "0123456789.+−×÷^()π".map { it.toString() }
        var compared = 0
        repeat(RANDOM_SESSIONS) {
            var input = ExpressionInput("", 0)
            repeat(random.nextInt(3, 14)) {
                input = when (random.nextInt(10)) {
                    0, 1, 2 -> input.copy(cursor = random.nextInt(input.expression.length + 1))
                    3 -> handleDeleteAtCursor(input)
                    else -> handleClickAtCursor(input, keys.random(random))
                }
                assertTrue("$input", input.cursor in 0..input.expression.length)
            }
            val expected = ReferenceEvaluator(input.expression).evaluate()
            if (expected != null && abs(expected) < 1e9) {
                val actual = calculateOrNull(input.expression)?.toDoubleOrNull()
                val tolerance = 1e-5 * max(1.0, abs(expected))
                assertTrue(
                    "${input.expression} = $actual, expected $expected",
                    actual != null && abs(actual - expected) <= tolerance
                )
                compared++
            }
        }
        assertTrue("Only $compared expressions were compared", compared > RANDOM_SESSIONS / 5)
    }

    @Test
    fun testScientificKeysNeverBreakEditing() {
        val random = Random(SEED)
        val keys = listOf(
            "1", "5", ".", "+", "−", "×", "÷", "^", "(", ")", "%", "!", "√", "∛", "π", "e",
            "sin", "cos⁻¹", "log", "ln"
        )
        repeat(RANDOM_SESSIONS) {
            var input = ExpressionInput("", 0)
            repeat(random.nextInt(3, 14)) {
                input = when (random.nextInt(10)) {
                    0, 1, 2 -> toExpressionInput(
                        input.expression,
                        random.nextInt(input.expression.length + 1)
                    )
                    3 -> handleDeleteAtCursor(input)
                    else -> handleClickAtCursor(input, keys.random(random))
                }
            }
            assertTrue(
                "Broken function name in ${input.expression}",
                input.expression.replace(FUNCTION, "").none { it.isTrigonometricChar() }
            )
            calculateOrNull(input.expression)
        }
    }

    private fun String.isInsideFunctionName(index: Int) =
        FUNCTION.findAll(this).any { index in it.range }

    /** Independent evaluator for numbers, π, brackets and + − × ÷ ^; null if malformed. */
    private class ReferenceEvaluator(private val expression: String) {
        private var position = 0
        private val next get() = expression.getOrNull(position)

        fun evaluate(): Double? = try {
            sum().takeIf { position == expression.length && it.isFinite() }
        } catch (_: IllegalArgumentException) {
            null
        }

        private fun accept(char: Char) = (next == char).also { if (it) position++ }

        private fun sum(): Double {
            var value = product()
            while (true) {
                value = when {
                    accept('+') -> value + product()
                    accept('−') -> value - product()
                    else -> return value
                }
            }
        }

        private fun product(): Double {
            var value = signed()
            while (true) {
                value = when {
                    accept('×') -> value * signed()
                    accept('÷') -> value / signed().also { require(abs(it) > 1e-6) }
                    next?.let { it.isDigit() || it in ".π(" } == true -> value * power()
                    else -> return value
                }
            }
        }

        private fun signed(): Double = if (accept('−')) -signed() else power()

        private fun power(): Double {
            var value = operand()
            while (accept('^')) {
                val exponent = if (accept('−')) -operand() else operand()
                // Large powers are slow to evaluate and leave the range compared by the test.
                require(abs(exponent) <= 10 && abs(value) <= 1000)
                value = value.pow(exponent)
                require(value.isFinite())
            }
            return value
        }

        private fun operand(): Double {
            if (accept('π')) return PI
            if (accept('(')) return sum().also { require(accept(')')) }
            val start = position
            while (next?.let { it.isDigit() || it == '.' } == true) position++
            return requireNotNull(expression.substring(start, position).toDoubleOrNull())
        }
    }

    private companion object {
        const val DELETE = "DEL"
        const val SEED = 42
        const val RANDOM_SESSIONS = 5000
        val FUNCTION = Regex("(sin|cos|tan)(⁻¹)?\\(|(log|ln)\\(")
        val WELL_FORMED = listOf(
            "12+34×56",
            "1.5×20−3÷4",
            "(12+3)×(4−5)",
            "5×−3",
            "2×(3+(4−1))",
            "√16+∛27",
            "5!+20%",
            "2^10−24",
            "2×π+e",
            "sin(30)+cos⁻¹(0.5)×log(1000)",
            "10000+2500000"
        )
    }
}
