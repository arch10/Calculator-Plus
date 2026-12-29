package com.gigaworks.tech.calculator.ui.tools.helper

import androidx.annotation.StringRes
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.ui.tools.TermUnit
import com.gigaworks.tech.calculator.ui.tools.Tool
import com.gigaworks.tech.calculator.ui.tools.ToolField
import com.gigaworks.tech.calculator.util.NumberStyle
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

private val PRECISION = MathContext.DECIMAL128
// Not a division by 100, because "/" would round to the decimals of the number before it.
private val PERCENT = BigDecimal("0.01")
private val PERCENT_AND_MONTHS = BigDecimal(1200)

/** There is no [amount] for input without an answer, such as a bill for 0 people. */
data class ToolResult(@param:StringRes val label: Int, val amount: BigDecimal?)

/** The first result is the main one. */
fun calculateTool(
    tool: Tool,
    termUnit: TermUnit,
    getValue: (ToolField) -> BigDecimal
): List<ToolResult> = when (tool) {
    Tool.SPLIT_BILL -> splitBill(
        bill = getValue(ToolField.BILL),
        tipPercent = getValue(ToolField.TIP),
        people = getValue(ToolField.PEOPLE)
    )
    Tool.DISCOUNT -> discount(
        price = getValue(ToolField.PRICE),
        percent = getValue(ToolField.DISCOUNT)
    )
    Tool.LOAN -> loan(
        amount = getValue(ToolField.LOAN_AMOUNT),
        yearlyRate = getValue(ToolField.INTEREST_RATE),
        months = (getValue(ToolField.LOAN_TERM) * BigDecimal(termUnit.months))
            .setScale(0, RoundingMode.HALF_UP).toInt()
    )
    Tool.UNIT_CONVERTER, Tool.DATE_DIFFERENCE, Tool.CONSTANTS -> emptyList()
}

private fun splitBill(
    bill: BigDecimal,
    tipPercent: BigDecimal,
    people: BigDecimal
): List<ToolResult> {
    val tip = bill * tipPercent * PERCENT
    val total = bill + tip
    val share = if (people.signum() == 0) null else total.divide(people, PRECISION)
    return listOf(
        ToolResult(R.string.result_per_person, share),
        ToolResult(R.string.result_tip, tip),
        ToolResult(R.string.result_total, total)
    )
}

private fun discount(price: BigDecimal, percent: BigDecimal): List<ToolResult> {
    val saved = price * percent * PERCENT
    return listOf(
        ToolResult(R.string.result_final_price, price - saved),
        ToolResult(R.string.result_saved, saved)
    )
}

/** Equal monthly payments, with interest that is charged monthly on what is still owed. */
private fun loan(amount: BigDecimal, yearlyRate: BigDecimal, months: Int): List<ToolResult> {
    val payment = when {
        months == 0 -> null
        yearlyRate.signum() == 0 -> amount.divide(BigDecimal(months), PRECISION)
        else -> {
            val rate = yearlyRate.divide(PERCENT_AND_MONTHS, PRECISION)
            // Equal to P·r·(1+r)ⁿ ÷ ((1+r)ⁿ−1). A tiny rate leaves too few digits for the
            // subtraction, unless the power keeps all of them.
            val growth = (BigDecimal.ONE + rate).pow(months, MathContext(80))
            (amount * rate * growth).divide(growth - BigDecimal.ONE, PRECISION)
        }
    }
    val total = payment?.times(BigDecimal(months))
    return listOf(
        ToolResult(R.string.result_monthly_payment, payment),
        ToolResult(R.string.result_total_interest, total?.minus(amount)),
        ToolResult(R.string.result_total_payment, total)
    )
}

/** In the app's internal form, see [NumberStyle]. */
fun formatAmount(amount: BigDecimal): String =
    amount.setScale(2, RoundingMode.HALF_UP).toPlainString()

fun formatAmount(amount: BigDecimal?, numberStyle: NumberStyle): String {
    if (amount == null) return "–"
    return numberStyle.toDisplayed(numberStyle.group(formatAmount(amount)))
}
