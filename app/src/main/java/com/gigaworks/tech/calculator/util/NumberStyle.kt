package com.gigaworks.tech.calculator.util

import com.gigaworks.tech.calculator.ui.main.helper.addNumberSeparator

/**
 * How numbers look on screen. The app's internal form always uses "," for grouping and "." for
 * decimals. Converting between the two keeps every character in place, so cursor positions stay
 * valid.
 */
data class NumberStyle(
    val numberSeparator: NumberSeparator = NumberSeparator.INTERNATIONAL,
    val decimalSeparator: DecimalSeparator = DecimalSeparator.POINT
) {
    private val decimal = if (decimalSeparator == DecimalSeparator.COMMA) ',' else '.'

    // Also needed when grouping is off, because saved history entries can contain separators.
    private val grouping = when (numberSeparator) {
        // No-break, or a long number would wrap at the space.
        NumberSeparator.SPACE -> '\u00a0'
        NumberSeparator.APOSTROPHE -> '’'
        else -> if (decimalSeparator == DecimalSeparator.COMMA) '.' else ','
    }

    /** Adds separators in the internal form, see [toDisplayed]. */
    fun group(expression: String): String {
        if (numberSeparator == NumberSeparator.OFF) return expression
        return addNumberSeparator(
            expression,
            isIndian = numberSeparator == NumberSeparator.INDIAN
        )
    }

    fun toDisplayed(internal: String): String {
        return replaceSeparators(internal, ',' to grouping, '.' to decimal)
    }

    fun toInternal(displayed: String): String {
        return replaceSeparators(displayed, grouping to ',', decimal to '.')
    }

    private fun replaceSeparators(text: String, vararg replacements: Pair<Char, Char>): String {
        return text.map { char ->
            replacements.find { it.first == char }?.second ?: char
        }.joinToString("")
    }
}
