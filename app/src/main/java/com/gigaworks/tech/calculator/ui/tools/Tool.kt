package com.gigaworks.tech.calculator.ui.tools

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.ui.converter.ConverterActivity
import com.gigaworks.tech.calculator.ui.tools.ToolField.*
import com.gigaworks.tech.calculator.ui.view.Option
import com.gigaworks.tech.calculator.ui.view.showOptionSheet
import java.math.BigDecimal

/** A number that is typed into a tool. */
enum class ToolField(
    @param:StringRes val label: Int,
    val start: String,
    val max: BigDecimal? = null,
    val symbol: String = "",
    val isWhole: Boolean = false
) {
    BILL(R.string.field_bill, start = "0"),
    TIP(R.string.field_tip, start = "10", max = BigDecimal(1000), symbol = "%"),
    PEOPLE(R.string.field_people, start = "2", max = BigDecimal(999), isWhole = true),
    PRICE(R.string.field_price, start = "0"),
    DISCOUNT(R.string.field_discount, start = "10", max = BigDecimal(100), symbol = "%"),
    LOAN_AMOUNT(R.string.field_loan_amount, start = "0"),
    INTEREST_RATE(R.string.field_interest_rate, start = "8", max = BigDecimal(1000), symbol = "%"),
    LOAN_TERM(R.string.field_loan_term, start = "5", max = BigDecimal(999))
}

enum class TermUnit(@param:StringRes val label: Int, val months: Int) {
    YEARS(R.string.term_years, 12),
    MONTHS(R.string.term_months, 1)
}

/**
 * Tools with [fields] share [NumberToolActivity]. The others have a screen of their own, except for
 * the constants, which are picked in a sheet above the calculator.
 */
enum class Tool(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    val fields: List<ToolField> = emptyList()
) {
    UNIT_CONVERTER(R.string.title_activity_converter, R.drawable.converter),
    SPLIT_BILL(R.string.tool_split_bill, R.drawable.people, listOf(BILL, TIP, PEOPLE)),
    DISCOUNT(R.string.tool_discount, R.drawable.percent, listOf(PRICE, ToolField.DISCOUNT)),
    LOAN(R.string.tool_loan, R.drawable.bank, listOf(LOAN_AMOUNT, INTEREST_RATE, LOAN_TERM)),
    DATE_DIFFERENCE(R.string.tool_date_difference, R.drawable.calendar),
    CONSTANTS(R.string.tool_constants, R.drawable.atom);

    fun getIntent(context: Context): Intent? = when (this) {
        UNIT_CONVERTER -> Intent(context, ConverterActivity::class.java)
        DATE_DIFFERENCE -> Intent(context, DateDifferenceActivity::class.java)
        CONSTANTS -> null
        else -> Intent(context, NumberToolActivity::class.java)
            .putExtra(NumberToolActivity.EXTRA_TOOL, name)
    }
}

internal fun showToolSheet(context: Context, onOpen: (Tool) -> Unit) {
    val options = Tool.entries.map { Option(it, it.title, icon = it.icon) }
    showOptionSheet(context, R.string.tools, options) {
        onOpen(it)
        it.getIntent(context)?.let(context::startActivity)
    }
}
