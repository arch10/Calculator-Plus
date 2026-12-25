package com.gigaworks.tech.calculator.ui.main.helper

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val MEMORY_PRECISION = MathContext(20)

// Expressions can't hold a negative exponent, so small values are written out in full.
// These limits keep that from producing endless strings of zeros.
private const val MAX_PLAIN_EXPONENT = 20
private const val MIN_PLAIN_EXPONENT = -50

/** The memory content for a displayed number, or null if it isn't a number that can be stored. */
fun toMemoryValue(displayed: String): String? {
    return parseMemoryNumber(displayed)?.let(::formatMemory)
}

fun addToMemory(memory: String, displayed: String): String? {
    val number = parseMemoryNumber(displayed) ?: return null
    return formatMemory(currentMemory(memory).add(number, MEMORY_PRECISION))
}

fun subtractFromMemory(memory: String, displayed: String): String? {
    val number = parseMemoryNumber(displayed) ?: return null
    return formatMemory(currentMemory(memory).subtract(number, MEMORY_PRECISION))
}

private fun currentMemory(memory: String) = parseMemoryNumber(memory) ?: BigDecimal.ZERO

private fun parseMemoryNumber(displayed: String): BigDecimal? {
    return removeNumberSeparator(displayed).toBigDecimalOrNull()
}

private fun formatMemory(number: BigDecimal): String? {
    if (number.signum() == 0) return "0"
    val value = number.round(MEMORY_PRECISION).stripTrailingZeros()
    val exponent = value.precision() - value.scale() - 1
    return when {
        exponent < MIN_PLAIN_EXPONENT -> null
        exponent <= MAX_PLAIN_EXPONENT -> value.toPlainString()
        else -> {
            val formatter = DecimalFormat("0.0E0", DecimalFormatSymbols(Locale.US))
            formatter.roundingMode = RoundingMode.HALF_UP
            formatter.maximumFractionDigits = MEMORY_PRECISION.precision - 1
            formatter.format(value)
        }
    }
}
