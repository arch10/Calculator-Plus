package com.gigaworks.tech.calculator.ui.main.helper

import ch.obermuhlner.math.big.BigDecimalMath
import com.gigaworks.tech.calculator.util.ResultFormat
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

private const val ENGINEERING_STEP = 3
private const val MAX_DENOMINATOR = 100_000L
private val MAX_FRACTION_VALUE = BigDecimal("1E11")

// Roots, logs and trigonometric functions are only accurate to about 16 digits.
private val RELATIVE_ERROR = BigDecimal("1E-14")

// The larger a denominator, the more likely it fits an irrational number by chance.
private val MAX_CHANCE_OF_COINCIDENCE = BigDecimal("1E-3")

private val FRACTION = Regex("-?\\d+/\\d+")
private val FRACTION_EXPRESSION = Regex("\\([-\u2212]?\\d+÷\\d+\\)")

/** Formats the output of [getResult]; [precision] is the number of decimal places. */
fun formatResult(answer: String, precision: Int, format: ResultFormat): String {
    val normal = roundMyAnswer(answer, precision)
    if (normal.isEmpty()) return normal
    val value = BigDecimalMath.toBigDecimal(answer)
    return when (format) {
        ResultFormat.NORMAL -> normal
        ResultFormat.SCIENTIFIC -> formatWithExponent(value, precision, step = 1)
        ResultFormat.ENGINEERING -> formatWithExponent(value, precision, ENGINEERING_STEP)
        ResultFormat.FRACTION -> formatAsFraction(value) ?: normal
    }
}

/** Whether the displayed text is a result, as opposed to an error message. */
fun isResult(displayed: String): Boolean {
    val text = removeNumberSeparator(displayed)
    return text.isNumber() || FRACTION.matches(text)
}

/**
 * The text that continues a calculation with [result]. A fraction needs the brackets to stay one
 * value, or squaring 3/8 would only square the 8.
 */
fun resultToExpression(result: String): String {
    return if (result.contains('/')) "(${result.replace('/', '÷')})" else result
}

/** Whether the expression is already a value, so that repeating it as the result adds nothing. */
fun isValue(expression: String): Boolean {
    val text = removeNumberSeparator(expression)
    return text.isNumber() || FRACTION_EXPRESSION.matches(text)
}

internal fun formatWithExponent(value: BigDecimal, precision: Int, step: Int): String {
    if (value.signum() == 0) return "0"
    var exponent = Math.floorDiv(value.precision() - value.scale() - 1, step) * step
    var mantissa = value.movePointLeft(exponent).setScale(precision, RoundingMode.HALF_UP)
    if (mantissa.abs() >= BigDecimal.TEN.pow(step)) {
        exponent += step
        mantissa = value.movePointLeft(exponent).setScale(precision, RoundingMode.HALF_UP)
    }
    return "${mantissa.stripTrailingZeros().toPlainString()}E$exponent"
}

/** Finds the simplest fraction with a continued fraction, or null if the value has none. */
private fun formatAsFraction(value: BigDecimal): String? {
    val number = value.abs()
    if (number >= MAX_FRACTION_VALUE) return null
    val tolerance = RELATIVE_ERROR * number.max(BigDecimal.ONE)

    var rest = number
    var previousNumerator = 0L
    var numerator = 1L
    var previousDenominator = 1L
    var denominator = 0L
    while (rest < MAX_FRACTION_VALUE) {
        val whole = rest.toLong()
        val nextNumerator = whole * numerator + previousNumerator
        val nextDenominator = whole * denominator + previousDenominator
        previousNumerator = numerator
        previousDenominator = denominator
        numerator = nextNumerator
        denominator = nextDenominator
        if (denominator > MAX_DENOMINATOR) return null

        val scale = BigDecimal(denominator)
        if ((number * scale - BigDecimal(numerator)).abs() <= tolerance * scale) {
            val isWhole = numerator == 0L || denominator == 1L
            if (isWhole || tolerance * scale * scale > MAX_CHANCE_OF_COINCIDENCE) return null
            return "${if (value.signum() < 0) "-" else ""}$numerator/$denominator"
        }
        rest = BigDecimal.ONE.divide(rest - BigDecimal(whole), MathContext.DECIMAL128)
    }
    return null
}
