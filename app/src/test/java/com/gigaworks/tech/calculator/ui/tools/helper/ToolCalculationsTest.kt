package com.gigaworks.tech.calculator.ui.tools.helper

import com.gigaworks.tech.calculator.ui.tools.TermUnit
import com.gigaworks.tech.calculator.ui.tools.Tool
import com.gigaworks.tech.calculator.ui.tools.ToolField
import com.gigaworks.tech.calculator.util.DecimalSeparator
import com.gigaworks.tech.calculator.util.NumberSeparator
import com.gigaworks.tech.calculator.util.NumberStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.MathContext

class ToolCalculationsTest {

    /** Takes the [values] in the order of the tool's fields. */
    private fun calculate(
        tool: Tool,
        vararg values: String,
        termUnit: TermUnit = TermUnit.YEARS
    ): List<String> {
        val inputs = tool.fields.zip(values.map(::BigDecimal)).toMap()
        return calculateTool(tool, termUnit) { inputs.getValue(it) }
            .map { formatAmount(it.amount, NumberStyle()) }
    }

    @Test
    fun `splits a bill`() {
        assertEquals(listOf("55.00", "10.00", "110.00"), calculate(Tool.SPLIT_BILL, "100", "10", "2"))
        assertEquals(listOf("33.33", "0.00", "100.00"), calculate(Tool.SPLIT_BILL, "100", "0", "3"))
        assertEquals(listOf("24.29", "12.68", "97.18"), calculate(Tool.SPLIT_BILL, "84.50", "15", "4"))
        assertEquals(listOf("–", "10.00", "110.00"), calculate(Tool.SPLIT_BILL, "100", "10", "0"))
    }

    @Test
    fun `subtracts a discount`() {
        assertEquals(listOf("59.99", "20.00"), calculate(Tool.DISCOUNT, "79.99", "25"))
        assertEquals(listOf("4.38", "0.63"), calculate(Tool.DISCOUNT, "5", "12.5"))
        assertEquals(listOf("0.00", "80.00"), calculate(Tool.DISCOUNT, "80", "100"))
    }

    @Test
    fun `calculates the payments of a loan`() {
        assertEquals(
            listOf("8,884.88", "6,618.55", "106,618.55"),
            calculate(Tool.LOAN, "100000", "12", "1")
        )
        assertEquals(
            listOf("599.55", "115,838.19", "215,838.19"),
            calculate(Tool.LOAN, "100000", "6", "30")
        )
    }

    @Test
    fun `a term can be in months or part of a year`() {
        val expected = calculate(Tool.LOAN, "5000", "7.5", "1.5")
        assertEquals(expected, calculate(Tool.LOAN, "5000", "7.5", "18", termUnit = TermUnit.MONTHS))
    }

    @Test
    fun `a loan without interest or term`() {
        assertEquals(listOf("100.00", "0.00", "1,200.00"), calculate(Tool.LOAN, "1200", "0", "1"))
        assertEquals(listOf("–", "–", "–"), calculate(Tool.LOAN, "1200", "5", "0"))
        assertEquals(listOf("0.00", "0.00", "0.00"), calculate(Tool.LOAN, "0", "5", "1"))
    }

    @Test
    fun `the payments pay off the loan`() {
        listOf("0.00000000001", "0.5", "8", "300", "1000").forEach { yearlyRate ->
            val loan = BigDecimal("250000")
            val values = mapOf(
                ToolField.LOAN_AMOUNT to loan,
                ToolField.INTEREST_RATE to BigDecimal(yearlyRate),
                ToolField.LOAN_TERM to BigDecimal(48)
            )
            val payment = calculateTool(Tool.LOAN, TermUnit.MONTHS, values::getValue)
                .first().amount ?: error("no payment")
            val rate = BigDecimal(yearlyRate).divide(BigDecimal(1200), MathContext(60))
            val owed = (1..48).fold(loan) { rest, _ ->
                (rest + rest.multiply(rate) - payment).round(MathContext(60))
            }
            assertTrue("$yearlyRate%: $owed", owed.abs() < BigDecimal("0.0001"))
        }
    }

    @Test
    fun `the largest inputs are quick enough for every key`() {
        val tools = listOf(Tool.SPLIT_BILL, Tool.DISCOUNT, Tool.LOAN)
        val start = System.nanoTime()
        tools.forEach { tool ->
            calculateTool(tool, TermUnit.YEARS) { it.max ?: BigDecimal("999999999999999") }
        }
        assertTrue(System.nanoTime() - start < 1_000_000_000)
    }

    @Test
    fun `amounts follow the number style`() {
        val style = NumberStyle(NumberSeparator.INDIAN, DecimalSeparator.COMMA)
        assertEquals("12.34.567,50", formatAmount(BigDecimal("1234567.5"), style))
    }
}
