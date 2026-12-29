package com.gigaworks.tech.calculator.ui.constants

import android.content.Context
import android.text.style.RelativeSizeSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.ui.view.Option
import com.gigaworks.tech.calculator.ui.view.showOptionSheet
import com.gigaworks.tech.calculator.util.NumberStyle

// Has to come before the span that moves the text, which moves large text further and cuts it off.
private const val SMALL_TEXT = 0.7f

internal fun showConstantSheet(
    context: Context,
    numberStyle: NumberStyle,
    onPick: (ScientificConstant) -> Unit
) {
    val options = ScientificConstant.entries.map {
        Option(
            value = it,
            name = it.label,
            symbol = formatSymbol(it.symbol),
            detail = formatValue(it, numberStyle),
            header = it.category.label
        )
    }
    showOptionSheet(context, R.string.tool_constants, options, onPick = onPick)
}

private fun formatSymbol(symbol: String): CharSequence = buildSpannedString {
    append(symbol.substringBefore('_'))
    inSpans(RelativeSizeSpan(SMALL_TEXT), SubscriptSpan()) {
        append(symbol.substringAfter('_', ""))
    }
}

private fun formatValue(
    constant: ScientificConstant,
    numberStyle: NumberStyle
): CharSequence = buildSpannedString {
    val number = constant.value.substringBefore('E')
    append(numberStyle.toDisplayed(numberStyle.group(number)))
    if ('E' in constant.value) {
        append("\u00a0×\u00a010")
        inSpans(RelativeSizeSpan(SMALL_TEXT), SuperscriptSpan()) {
            append(constant.value.substringAfter('E').replace('-', '−'))
        }
    }
    append(" ${constant.unit}")
}
