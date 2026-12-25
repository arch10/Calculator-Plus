package com.gigaworks.tech.calculator.ui.main.helper

import com.gigaworks.tech.calculator.util.AngleType
import com.gigaworks.tech.calculator.util.CalculationException
import com.gigaworks.tech.calculator.util.CalculationMessage
import com.gigaworks.tech.calculator.util.DecimalSeparator

private const val MAX_PASTE_LENGTH = 500
private const val MAX_CHECK_MILLIS = 50L
private const val SPACE = "[\\s\\u00a0\\u2009\\u202f]"

private val SPACES = Regex(SPACE)
private val GROUPING_SPACE = Regex("(?<=\\d)(?:$SPACE|['’])(?=\\d{3}(?!\\d))")
private val SEPARATE_NUMBERS = Regex("[\\d.,]$SPACE+[\\d.,]")
private val CURRENCY_SYMBOLS = Regex("[$€£¥₹]")
private val EXPONENT = Regex("(?<=[\\d.,])[eE]([+\\-−]?)(\\d{1,4})(?!\\d)")
private val MINUS_SIGN = Regex("(?<!E)[-–]")
private val INVERSE_FUNCTION = Regex("(?:arc|a)(sin|cos|tan)|(sin|cos|tan)\\^[-−]1")
private val NUMBER = Regex("[\\d.,]*\\d[\\d.,]*")
// The possessive "++" is needed: with "+", Android's regex engine tries every way to split a long
// number before it rejects the text, which freezes the app. The JVM engine in unit tests does not.
private val SUPPORTED_EXPRESSION = Regex(
    "(?:(?:\\d+\\.?\\d*|\\.\\d+)(?:E-?\\d+)?|[+−×÷^%!()√∛πe]|(?:sin|cos|tan)(?:⁻¹)?\\(|(?:log|ln)\\()++"
)

/**
 * Converts text from another app into an expression without number separators, or returns null if
 * it isn't something the calculator can work out. [decimalSeparator] settles numbers such as
 * "1.234", which mean different things in different countries.
 */
fun parsePastedExpression(text: String, decimalSeparator: DecimalSeparator): String? {
    if (text.length > MAX_PASTE_LENGTH) return null
    // "5+3 = 8" is how the app shares a calculation, "=5+3" is a spreadsheet formula
    val calculation = text.trim().removePrefix("=").substringBefore('=')
        .replace(GROUPING_SPACE, "")
    if (SEPARATE_NUMBERS.containsMatchIn(calculation)) return null

    val expression = normalizeNumbers(normalizeSymbols(calculation), decimalSeparator)
    return expression?.takeIf { SUPPORTED_EXPRESSION.matches(it) && canBeCalculated(it) }
}

private fun normalizeSymbols(text: String): String {
    return text.replace(SPACES, "")
        .replace(CURRENCY_SYMBOLS, "")
        .replace(EXPONENT) { match ->
            val (sign, digits) = match.destructured
            if (sign.isEmpty() || sign == "+") "E$digits" else "E-$digits"
        }
        .let { if (it.any(Char::isUpperCase)) lowercaseNames(it) else it }
        .replace(INVERSE_FUNCTION) { "${it.groupValues[1]}${it.groupValues[2]}⁻¹" }
        .replace("sqrt", "√")
        .replace("cbrt", "∛")
        .replace("pi", "π")
        .replace("**", "^")
        .replace("²", "^2")
        .replace("³", "^3")
        .replace('*', '×')
        .replace('·', '×')
        .replace('x', '×')
        .replace('/', '÷')
        .replace(MINUS_SIGN, "−")
}

// An "E" after a digit is an exponent by now, every other letter belongs to a name.
private fun lowercaseNames(text: String): String {
    return text.mapIndexed { index, char ->
        val isExponent = char == 'E' && text.getOrNull(index - 1)?.let { it.isDigit() || it in ".," } == true
        if (isExponent) char else char.lowercaseChar()
    }.joinToString("")
}

private fun normalizeNumbers(expression: String, decimalSeparator: DecimalSeparator): String? {
    var isValid = true
    val normalized = expression.replace(NUMBER) { match ->
        normalizeNumber(match.value, decimalSeparator) ?: "".also { isValid = false }
    }
    return normalized.takeIf { isValid }
}

private fun normalizeNumber(number: String, decimalSeparator: DecimalSeparator): String? {
    val separators = number.filterNot { it.isDigit() }
    val preferred = if (decimalSeparator == DecimalSeparator.COMMA) ',' else '.'
    val decimal = when {
        separators.toSet().size == 2 -> separators.last()
        separators.length != 1 -> null
        separators.single() == preferred || !isGrouped(number, separators.single()) -> separators.single()
        else -> null
    }
    val integer = if (decimal == null) number else number.substringBeforeLast(decimal)
    val grouping = integer.firstOrNull { !it.isDigit() }
    if (grouping != null && (grouping == decimal || !isGrouped(integer, grouping))) return null

    val digits = integer.filter { it.isDigit() }.ifEmpty { "0" }
    val decimals = if (decimal == null) "" else number.substringAfterLast(decimal)
    return if (decimals.isEmpty()) digits else "$digits.$decimals"
}

/** Accepts groups of three and Indian groups of two, but always three digits at the end. */
private fun isGrouped(integer: String, separator: Char): Boolean {
    val groups = integer.split(separator)
    return groups.first().length in 1..3 && !groups.first().startsWith('0') &&
            groups.last().length == 3 &&
            groups.drop(1).all { it.length in 2..3 && it.all(Char::isDigit) }
}

private fun canBeCalculated(expression: String): Boolean {
    val balanced = if (isExpressionBalanced(expression)) expression else tryBalancingBrackets(expression)
    if (!isExpressionBalanced(balanced)) return false
    return try {
        val timeLimit = TimeLimit(MAX_CHECK_MILLIS)
        roundMyAnswer(getResult(prepareExpression(balanced), AngleType.DEG.name, timeLimit)).isNotEmpty()
    } catch (e: CalculationException) {
        e.msg != CalculationMessage.INVALID_EXPRESSION
    } catch (e: Exception) {
        false
    }
}
