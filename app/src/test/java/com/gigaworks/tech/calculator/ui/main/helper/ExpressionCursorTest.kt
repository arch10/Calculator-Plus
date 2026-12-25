package com.gigaworks.tech.calculator.ui.main.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionCursorTest {

    // '|' marks the cursor.
    private fun input(marked: String) =
        ExpressionInput(marked.replace("|", ""), marked.indexOf('|'))

    private fun ExpressionInput.marked() = "$beforeCursor|$afterCursor"

    private fun click(marked: String, string: String, isPrevResult: Boolean = false) =
        handleClickAtCursor(input(marked), string, isPrevResult).marked()

    private fun constant(marked: String, string: String, isPrevResult: Boolean = false) =
        handleConstantClickAtCursor(input(marked), string, isPrevResult).marked()

    private fun delete(marked: String) = handleDeleteAtCursor(input(marked)).marked()

    private fun paste(marked: String, pasted: String, isPrevResult: Boolean = false) =
        handlePasteAtCursor(input(marked), pasted, isPrevResult).marked()

    private fun insertResult(marked: String, result: String, isPrevResult: Boolean = false) =
        handleResultAtCursor(input(marked), result, isPrevResult).marked()

    @Test
    fun testMissingValueAtCursor() {
        listOf("5+|", "5−|", "5×|", "5^|", "(|", "√|", "sin(|", "5+|×3", "(5+|)").forEach {
            assertTrue(it, isMissingValueAtCursor(input(it)))
        }
        listOf("|", "5|", "|5", "5+3|", "5+|3", "(5)|", "5!|", "π|", "|+3", "5+|√4").forEach {
            assertFalse(it, isMissingValueAtCursor(input(it)))
        }
    }

    @Test
    fun testInsertResult() {
        assertEquals("8|", insertResult("|", "8"))
        assertEquals("5+8|", insertResult("5+|", "8"))
        assertEquals("5+8|×3", insertResult("5+|×3", "8"))
        assertEquals("5×8|", insertResult("5|", "8"))
        assertEquals("8|", insertResult("5|", "8", isPrevResult = true))
        assertEquals("8×(3÷4)|", insertResult("8×|", "3/4"))
        assertEquals("2×3.0E-7|", insertResult("2×|", "3.0E-7"))
    }

    @Test
    fun testInsertedNegativeResultStaysOneValue() {
        assertEquals("-3|", insertResult("|", "-3"))
        assertEquals("-3|", insertResult("8|", "-3", isPrevResult = true))
        assertEquals("5−(-3)|", insertResult("5−|", "-3"))
        assertEquals("5×(-3)|", insertResult("5|", "-3"))
        assertEquals("(-3)|^2", insertResult("|^2", "-3"))
        assertEquals("8×(-3÷4)|", insertResult("8×|", "-3/4"))
        mapOf("5−(-3)" to "8", "5×(-3)" to "-15", "(-3)^2" to "9", "2^(-3)" to "0.125").forEach { (expression, result) ->
            assertEquals(expression, result, roundMyAnswer(getResult(prepareExpression(expression), "DEG")))
        }
    }

    @Test
    fun testPasteInsertsAtCursor() {
        assertEquals("42|", paste("|", "42"))
        assertEquals("5+42|", paste("5+|", "42"))
        assertEquals("5+42|×3", paste("5+|×3", "42"))
        assertEquals("5−3|", paste("5|", "−3"))
        assertEquals("sin(30|)", paste("sin(|)", "30"))
    }

    @Test
    fun testPasteKeepsValuesApart() {
        assertEquals("5×42|", paste("5|", "42"))
        assertEquals("5×42|×3", paste("5|3", "42"))
        assertEquals("π×2|", paste("π|", "2"))
        assertEquals("(2)×(3)|", paste("(2)|", "(3)"))
        assertEquals("2×√4|", paste("2|", "√4"))
    }

    @Test
    fun testPasteReplacesAFreshResult() {
        assertEquals("42|", paste("8|", "42", isPrevResult = true))
        assertEquals("42|×8", paste("|8", "42", isPrevResult = true))
    }

    @Test
    fun testDeleteRemovesAnEmptyNegativeExponent() {
        assertEquals("3.0|", delete("3.0E-7|"))
        assertEquals("3.0E-1|", delete("3.0E-12|"))
        assertEquals("3.0E-|2", delete("3.0E-1|2"))
        assertEquals("3.0|×2", delete("3.0E-7|×2"))
    }

    @Test
    fun testClickInsertsAtCursor() {
        assertEquals("125|3", click("12|3", "5"))
        assertEquals("5|12", click("|12", "5"))
        assertEquals("123|", click("12|", "3"))
        assertEquals("12+|3", click("12|3", "+"))
        assertEquals("-|3", click("|3", "-"))
        assertEquals("|3", click("|3", "+"))
        assertEquals("5+sin(|30", click("5+|30", "sin"))
        assertEquals("5×(|3", click("5|3", "("))
        assertEquals("5+3)|×2", click("5+3|×2", ")"))
        assertEquals("5+|π", click("5|π", "+"))
    }

    @Test
    fun testClickReplacesOperatorAfterCursor() {
        assertEquals("5+|3", click("5|×3", "+"))
        assertEquals("5-|3", click("5|-3", "-"))
        assertEquals("5−|3", click("5|−3", "−"))
        assertEquals("5×|-3", click("5|-3", "×"))
        assertEquals("5%|+3", click("5|!+3", "%"))
        assertEquals("|×3", click("|×3", "+"))
    }

    @Test
    fun testDecimalIsRejectedWhenNumberAlreadyHasOne() {
        assertEquals("1.|23", click("1|23", "."))
        assertEquals("1|2.3", click("1|2.3", "."))
        assertEquals("1.2|3", click("1.2|3", "."))
        assertEquals("1.|2+3.4", click("1|2+3.4", "."))
        assertEquals("1.5(2.|3", click("1.5(2|3", "."))
    }

    @Test
    fun testPreviousResultIsReplacedOnlyAtEnd() {
        assertEquals("5|", click("123|", "5", isPrevResult = true))
        assertEquals("15|23", click("1|23", "5", isPrevResult = true))
        assertEquals("5|", constant("123|", "5", isPrevResult = true))
        assertEquals("1+5|×23", constant("1+|23", "5", isPrevResult = true))
    }

    @Test
    fun testConstantDoesNotMergeWithFollowingNumber() {
        assertEquals("5+12|×3", constant("5+|3", "12"))
        assertEquals("5×12|×.3", constant("5|.3", "12"))
        assertEquals("12|+3", constant("|+3", "12"))
        assertEquals("12|", constant("|", "12"))
        assertEquals("|3", constant("|3", ""))
    }

    @Test
    fun testDeleteAtCursor() {
        assertEquals("1|3", delete("12|3"))
        assertEquals("|123", delete("|123"))
        assertEquals("5×|30)", delete("5×sin(|30)"))
        assertEquals("|1)", delete("sin⁻¹(|1)"))
        assertEquals("|", delete("|"))
    }

    @Test
    fun testCursorIgnoresSeparators() {
        assertEquals(ExpressionInput("1234567", 1), toExpressionInput("1,234,567", 1))
        assertEquals(ExpressionInput("1234567", 1), toExpressionInput("1,234,567", 2))
        assertEquals(ExpressionInput("1234567", 7), toExpressionInput("1,234,567", 9))
        assertEquals(ExpressionInput("12", 2), toExpressionInput("12", 9))
        assertEquals(ExpressionInput("12", 0), toExpressionInput("12", -1))

        assertEquals(0, toDisplayedCursor("1,234,567", 0))
        assertEquals(1, toDisplayedCursor("1,234,567", 1))
        assertEquals(3, toDisplayedCursor("1,234,567", 2))
        assertEquals(9, toDisplayedCursor("1,234,567", 7))
        assertEquals(0, toDisplayedCursor("", 0))
    }

    @Test
    fun testCursorSnapsOutOfFunctionNames() {
        val expression = "5×sin(30)"
        assertEquals(2, snapCursorToToken(expression, 2))
        assertEquals(2, snapCursorToToken(expression, 3))
        assertEquals(6, snapCursorToToken(expression, 4))
        assertEquals(6, snapCursorToToken(expression, 5))
        assertEquals(6, snapCursorToToken(expression, 6))
        assertEquals(7, snapCursorToToken(expression, 7))
        assertEquals(0, snapCursorToToken("sin⁻¹(1", 2))
        assertEquals(6, snapCursorToToken("sin⁻¹(1", 5))
        assertEquals(4, snapCursorToToken("sin(cos(1", 4))
        assertEquals(4, snapCursorToToken("sin(cos(1", 5))
    }
}
