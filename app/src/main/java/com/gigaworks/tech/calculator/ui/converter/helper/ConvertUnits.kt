package com.gigaworks.tech.calculator.ui.converter.helper

import com.gigaworks.tech.calculator.ui.main.helper.formatWithExponent
import com.gigaworks.tech.calculator.util.ResultFormat
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

private const val MAX_SIGNIFICANT_DIGITS = 15
private const val MIN_PLAIN_EXPONENT = -9

fun convert(value: BigDecimal, from: MeasurementUnit, to: MeasurementUnit): BigDecimal {
    return ((value + from.offset) * from.factor)
        .divide(to.factor, MathContext.DECIMAL128) - to.offset
}

/**
 * [precision] is the number of decimal places. Below 1 it is the number of significant digits
 * instead, or converting to a much larger unit would often just show 0.
 */
fun formatConversion(value: BigDecimal, precision: Int, format: ResultFormat): String {
    if (value.signum() == 0) return "0"
    val rounded = value.round(MathContext(MAX_SIGNIFICANT_DIGITS))
    val exponent = rounded.precision() - rounded.scale() - 1
    return when {
        format == ResultFormat.SCIENTIFIC -> formatWithExponent(rounded, precision, step = 1)
        format == ResultFormat.ENGINEERING -> formatWithExponent(rounded, precision, step = 3)
        exponent !in MIN_PLAIN_EXPONENT until MAX_SIGNIFICANT_DIGITS ->
            formatWithExponent(rounded, precision, step = 1)
        else -> {
            val decimals = if (exponent >= 0) precision else precision - exponent - 1
            rounded.setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
    }
}
