package com.gigaworks.tech.calculator.ui.main.helper

import ch.obermuhlner.math.big.BigDecimalMath
import com.gigaworks.tech.calculator.util.AngleType
import com.gigaworks.tech.calculator.util.CalculationException
import com.gigaworks.tech.calculator.util.CalculationMessage.*
import com.gigaworks.tech.calculator.util.DecimalSeparator
import java.lang.Math.cbrt
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.*
import java.util.regex.Pattern
import kotlin.math.*

private val EXPONENT_AT_END = Regex("E[+-]?\\d*$")

// The result of a larger factorial has more digits than the exponent of a BigDecimal can count.
private val MAX_FACTORIAL = BigDecimal(250_000_000)
private const val STEPS_BETWEEN_TIME_CHECKS = 1024

// BigDecimalMath.pow writes out every digit of numbers beyond this, which can take forever.
private const val MAX_POWER_MAGNITUDE = 1000L

fun removeNumberSeparator(expression: String, separator: Char = ','): String {
    return expression.replace(separator.toString(), "")
}

fun addNumberSeparator(
    expression: String,
    separator: Char = ',',
    isIndian: Boolean = false
): String {
    if (expression.contains("E"))
        return expression
    val expressionList = separateOutExpression(expression).map {
        if (it.isNumber()) {
            addSeparator(it, separator, isIndian)
        } else {
            it
        }
    }
    val stringBuilder = StringBuilder()
    expressionList.forEach { stringBuilder.append(it) }
    return stringBuilder.toString()
}

/**
 * Converts between the app's internal form, which always uses "," for grouping and "." for
 * decimals, and the text on screen. The conversion is its own inverse and keeps every character
 * in place, so cursor positions stay valid.
 */
fun applyDecimalSeparator(text: String, decimalSeparator: DecimalSeparator): String {
    if (decimalSeparator == DecimalSeparator.POINT) return text
    return text.map {
        when (it) {
            '.' -> ','
            ',' -> '.'
            else -> it
        }
    }.joinToString("")
}

private fun addSeparator(string: String, separator: Char, isIndian: Boolean): String {
    var decimalIndex = string.indexOf('.')
    if (decimalIndex == -1)
        decimalIndex = string.length
    var str = string
    var temp = 0
    var switch = true
    for (i in decimalIndex - 1 downTo 1) {
        temp++
        if (switch && temp % 3 == 0) {
            temp = 0
            switch = !isIndian
            if (i == 1 && (string[0] == '-' || string[0] == '\u2212')) break
            str = str.substring(0, i) + separator + str.substring(i)
            continue
        }
        if (!switch && temp % 2 == 0) {
            temp = 0
            if (i == 1 && (string[0] == '-' || string[0] == '\u2212')) break

            str = str.substring(0, i) + separator + str.substring(i)
        }
    }
    return str
}

fun separateOutExpression(expression: String): List<String> {
    val list = mutableListOf<String>()
    val temp = StringBuilder()
    for (i in expression.indices) {
        val char = expression[i]
        if (char.isOperator() || char == '(' || char == ')') {
            if (temp.isNotEmpty()) {
                list.add(temp.toString())
                temp.clear()
            }
            list.add(char.toString())
        } else {
            temp.append(char)
        }
    }
    if (temp.isNotEmpty()) {
        list.add(temp.toString())
    }
    return list
}

fun removeFromEndUntil(expression: String, condition: (Char) -> Boolean): String {
    if (expression.isNotEmpty()) {
        var exp = expression
        var lastChar = exp.last()
        while (condition(lastChar)) {
            exp = exp.dropLast(1)
            if (exp.isEmpty()) return ""
            lastChar = exp.last()
        }
        return exp
    }
    return ""
}

fun formatNumber(x: BigDecimal, scale: Int): String {
    // The result is parsed again, so it can't use the decimal comma of the device locale.
    val formatter = DecimalFormat("0.0E0", DecimalFormatSymbols(Locale.US))
    formatter.roundingMode = RoundingMode.HALF_UP
    formatter.minimumFractionDigits = scale
    formatter.minimumIntegerDigits = 1
    return formatter.format(x)
}

fun isExpressionBalanced(expression: String): Boolean {
    val stack = Stack<Char>()
    for (char in expression) {
        if (char == '(') {
            stack.push(char)
        } else if (char == ')') {
            if (stack.isEmpty()) return false
            stack.pop()
        }
    }
    return stack.isEmpty()
}

//tries to balance the equations with smart balancing
fun tryBalancingBrackets(expression: String): String {
    var exp = expression
    var a = 0
    var b = 0

    if (exp.last() == '(') {
        while (exp.last() == '(') {
            exp = exp.dropLast(1)
            if (exp.isEmpty()) return exp
        }
    }

    var openBracketCount = 0
    var numOfPairs = 0

    for (element in exp) {
        if (element == '(') {
            openBracketCount++
            a++
        } else if (element == ')') {
            b++
            if (openBracketCount > 0) {
                openBracketCount--
                numOfPairs++
            }
        }
    }

    var reqOpen = b - numOfPairs
    var reqClose = a - numOfPairs
    while (reqOpen > 0) {
        exp = "($exp"
        reqOpen--
    }
    while (reqClose > 0) {
        exp = "$exp)"
        reqClose--
    }
    return exp
}

//checks if the char can be a last character in a valid equation
fun canBeLastChar(char: Char): Boolean {
    return (char.isNumber() || char.isRightUnaryOperator() || char == ')')
}

fun solveExpression(
    expressionStack: Stack<String>,
    angleType: String = AngleType.DEG.name,
    timeLimit: TimeLimit = TimeLimit()
): String {
    var stack = expressionStack

    //check if solved
    if (stack.size == 1) return stack.pop()

    //solve trigonometric operators
    stack = solveTrigonometricExpression(stack, angleType)

    //check if solved
    if (stack.size == 1) return stack.pop()

    //solve left unary operators
    stack = solveLeftUnary(stack)

    //check if solved
    if (stack.size == 1) return stack.pop()

    //solve right unary operators
    stack = solveRightUnary(stack, timeLimit)

    //check if solved
    if (stack.size == 1) return stack.pop()

    stack = solvePower(stack)

    //a minus applies to the whole power, so that 5-2^2 is 5-(2^2)
    stack = solveNegation(stack)

    //check if solved
    if (stack.size == 1) return stack.pop()

    stack = solveDivision(stack)

    //check if solved
    if (stack.size == 1) return stack.pop()

    stack = solveMultiplication(stack)

    //check if solved
    if (stack.size == 1) return stack.pop()

    stack = solveAddition(stack)

    //check if solved
    if (stack.size == 1) return stack.pop()

    throw CalculationException(INVALID_EXPRESSION)
}

private fun solveNegation(stack: Stack<String>): Stack<String> {
    val tempStack = Stack<String>()
    while (stack.isNotEmpty()) {
        val temp = stack.pop()
        tempStack.push(if (temp == "-") negate(stack.pop()) else temp)
    }
    tempStack.reverse()
    return tempStack
}

private fun negate(number: String): String {
    return if (number.startsWith("-")) number.drop(1) else "-$number"
}

fun solveAddition(stack: Stack<String>): Stack<String> {
    val tempStack = Stack<String>()
    var temp: String
    while (stack.isNotEmpty()) {
        temp = stack.pop()
        if (temp == "+") {
            val precision = MathContext(20)
            val num1 = BigDecimalMath.toBigDecimal(tempStack.pop())
            val num2 = BigDecimalMath.toBigDecimal(stack.pop())
            val result = num1.add(num2, precision)
            tempStack.push(result.toString())
        } else {
            tempStack.push(temp)
        }
    }
    tempStack.reverse()
    return tempStack
}

fun solveMultiplication(stack: Stack<String>): Stack<String> {
    val tempStack = Stack<String>()
    var temp: String
    while (stack.isNotEmpty()) {
        temp = stack.pop()
        if (temp == "*") {
            val precision = MathContext(20)
            val num1 = BigDecimalMath.toBigDecimal(tempStack.pop())
            val num2 = BigDecimalMath.toBigDecimal(stack.pop())
            val result = num1.multiply(num2, precision)
            tempStack.push(result.toString())
        } else {
            tempStack.push(temp)
        }
    }
    tempStack.reverse()
    return tempStack
}

fun solveDivision(stack: Stack<String>): Stack<String> {
    val tempStack = Stack<String>()
    var temp: String
    while (stack.isNotEmpty()) {
        temp = stack.pop()
        if (temp == "/") {
            val precision = MathContext(20)
            val num1 = BigDecimalMath.toBigDecimal(tempStack.pop())
            val num2 = BigDecimalMath.toBigDecimal(stack.pop())
            if (num2.compareTo(BigDecimal.ZERO) == 0)
                throw CalculationException(DIVIDE_BY_ZERO)
            val result = num1.divide(num2, precision)
            tempStack.push(result.toString())
        } else {
            tempStack.push(temp)
        }
    }
    tempStack.reverse()
    return tempStack
}

private fun solveTrigonometricExpression(stack: Stack<String>, angleType: String): Stack<String> {
    val tempStack = Stack<String>()
    val isDegree = (angleType == AngleType.DEG.name)
    var temp: String
    while (stack.isNotEmpty()) {
        temp = stack.pop()
        when (temp) {
            "sin" -> {
                var num = stack.pop().toDouble()
                if (!num.isFinite())
                    throw CalculationException(VALUE_TOO_LARGE)
                if (isDegree) {
                    if (num.rem(180) == 0.0) {
                        tempStack.push("0.0")
                        continue
                    }
                    num = Math.toRadians(num)
                } else {
                    if (num.rem(Math.PI) == 0.0) {
                        tempStack.push("0.0")
                        continue
                    }
                }
                num = sin(num)
                tempStack.push(num.toString())
            }
            "cos" -> {
                var num = stack.pop().toDouble()
                if (!num.isFinite())
                    throw CalculationException(VALUE_TOO_LARGE)
                if (isDegree) {
                    if (num.rem(90) == 0.0 && num.rem(180) != 0.0) {
                        tempStack.push("0.0")
                        continue
                    }
                    num = Math.toRadians(num)
                } else {
                    if (num.rem(Math.PI / 2) == 0.0 && num.rem(Math.PI) != 0.0) {
                        tempStack.push("0.0")
                        continue
                    }
                }
                num = cos(num)
                tempStack.push(num.toString())
            }
            "tan" -> {
                var num = stack.pop().toDouble()
                if (!num.isFinite())
                    throw CalculationException(VALUE_TOO_LARGE)
                if (isDegree) {
                    if (num.rem(180) == 0.0) {
                        tempStack.push("0.0")
                        continue
                    } else if (num.rem(90) == 0.0)
                        throw CalculationException(DOMAIN_ERROR)
                    num = Math.toRadians(num)
                } else {
                    if (num.rem(Math.PI) == 0.0) {
                        tempStack.push("0.0")
                        continue
                    } else if (num.rem(Math.PI / 2) == 0.0)
                        throw CalculationException(DOMAIN_ERROR)
                }
                num = tan(num)
                tempStack.push(num.toString())
            }
            "sin⁻¹" -> {
                var num = stack.pop().toDouble()
                if (num > 1 || num < -1)
                    throw CalculationException(DOMAIN_ERROR)
                if (!num.isFinite())
                    throw CalculationException(VALUE_TOO_LARGE)
                num = if (isDegree) {
                    Math.toDegrees(asin(num))
                } else {
                    asin(num)
                }
                tempStack.push(num.toString())
            }
            "cos⁻¹" -> {
                var num = stack.pop().toDouble()
                if (num > 1 || num < -1)
                    throw CalculationException(DOMAIN_ERROR)
                num = if (isDegree) {
                    Math.toDegrees(acos(num))
                } else {
                    acos(num)
                }
                tempStack.push(num.toString())
            }
            "tan⁻¹" -> {
                var num = stack.pop().toDouble()
                if (!num.isFinite())
                    throw CalculationException(VALUE_TOO_LARGE)
                num = if (isDegree) {
                    Math.toDegrees(atan(num))
                } else {
                    atan(num)
                }
                tempStack.push(num.toString())
            }
            "log" -> {
                var num = stack.pop().toDouble()
                if (num <= 0)
                    throw CalculationException(DOMAIN_ERROR)
                if (!num.isFinite())
                    throw CalculationException(VALUE_TOO_LARGE)
                num = log10(num)
                tempStack.push(num.toString())
            }
            "ln" -> {
                var num = stack.pop().toDouble()
                if (num <= 0)
                    throw CalculationException(DOMAIN_ERROR)
                if (!num.isFinite())
                    throw CalculationException(VALUE_TOO_LARGE)
                num = ln(num)
                tempStack.push(num.toString())
            }
            else -> tempStack.push(temp)
        }
    }
    tempStack.reverse()
    return tempStack
}

private fun solveLeftUnary(stack: Stack<String>): Stack<String> {
    val tempStack = Stack<String>()
    while (stack.isNotEmpty()) {
        if (stack.peek() == "√" || stack.peek() == "∛") {
            tempStack.push(solveRoot(stack).toString())
        } else {
            tempStack.push(stack.pop())
        }
    }
    tempStack.reverse()
    return tempStack
}

private fun solveRoot(stack: Stack<String>): Double {
    return when (val token = stack.pop()) {
        "√" -> {
            val num = solveRoot(stack)
            if (num < 0)
                throw CalculationException(DOMAIN_ERROR)
            sqrt(num)
        }
        "∛" -> cbrt(solveRoot(stack))
        "-" -> -solveRoot(stack)
        else -> {
            val num = token.toDouble()
            if (!num.isFinite())
                throw CalculationException(VALUE_TOO_LARGE)
            num
        }
    }
}

private fun solveRightUnary(stack: Stack<String>, timeLimit: TimeLimit): Stack<String> {
    val tempStack = Stack<String>()
    var temp: String
    while (stack.isNotEmpty()) {
        temp = stack.pop()
        when (temp) {
            "%" -> {
                val precision = MathContext(20)
                var num = BigDecimalMath.toBigDecimal(tempStack.pop())
                val isSubtracted = tempStack.size >= 3 && tempStack.peek() == "-" &&
                        tempStack[tempStack.size - 2] == "+"
                if (isSubtracted) {
                    tempStack.pop()
                    num = num.negate()
                }
                num = if (tempStack.size >= 2 && tempStack.peek() == "+") {
                    tempStack.pop()
                    val s = Stack<String>()
                    while (tempStack.isNotEmpty()) {
                        s.push(tempStack.pop())
                    }
                    val stepResult = BigDecimalMath.toBigDecimal(solveExpression(s, timeLimit = timeLimit))
                    num = num.divide(BigDecimal.valueOf(100), precision)
                    num = num.multiply(stepResult, precision)
                    num.add(stepResult, precision)
                } else {
                    num.divide(BigDecimal.valueOf(100), precision)
                }
                tempStack.push(num.toString())
            }
            "!" -> {
                val operand = tempStack.peek().toBigDecimalOrNull()
                if (operand != null && operand.abs() > MAX_FACTORIAL) {
                    throw CalculationException(VALUE_TOO_LARGE)
                }
                if (!Pattern.matches("-?\\d+(\\.0)?", tempStack.peek())) {
                    throw CalculationException(DOMAIN_ERROR)
                }
                var number = tempStack.pop()
                val result = if (number.startsWith("-")) {
                    number = number.substring(1)
                    val num = BigDecimalMath.toBigDecimal(number)
                    "-${factorial(num, timeLimit)}"
                } else {
                    val num = BigDecimalMath.toBigDecimal(number)
                    factorial(num, timeLimit).toString()
                }
                tempStack.push(result)
            }
            else -> {
                tempStack.push(temp)
            }
        }
    }
    tempStack.reverse()
    return tempStack
}

// BigDecimalMath.factorial keeps every digit until the end, and nothing can stop it.
private fun factorial(number: BigDecimal, timeLimit: TimeLimit): BigDecimal {
    var result = BigDecimal.ONE
    for (factor in 1..number.intValueExact()) {
        if (factor % STEPS_BETWEEN_TIME_CHECKS == 1) timeLimit.check()
        result = result.multiply(BigDecimal.valueOf(factor.toLong()), MathContext.DECIMAL128)
    }
    return result.round(MathContext(20))
}

/** The exponent of [number] in scientific notation. */
private fun magnitude(number: BigDecimal): Long {
    return number.precision().toLong() - number.scale() - 1
}

/** Calculates the power of a [base] that isn't negative. */
private fun power(base: BigDecimal, exponent: BigDecimal): BigDecimal {
    val precision = MathContext(20)
    val comparedToOne = base.compareTo(BigDecimal.ONE)
    return when {
        base.signum() == 0 || exponent.signum() == 0 || comparedToOne == 0 ->
            BigDecimalMath.pow(base, exponent.signum().toBigDecimal(), precision)
        magnitude(exponent) < -MAX_POWER_MAGNITUDE -> BigDecimal.ONE
        magnitude(exponent) > MAX_POWER_MAGNITUDE ->
            if (comparedToOne == exponent.signum()) throw CalculationException(VALUE_TOO_LARGE)
            else BigDecimal.ZERO
        magnitude(base) < -MAX_POWER_MAGNITUDE -> {
            val inverse = BigDecimal.ONE.divide(base, MathContext.DECIMAL128)
            BigDecimalMath.pow(inverse, exponent.negate(), precision)
        }
        else -> BigDecimalMath.pow(base, exponent, precision)
    }
}

private fun solvePower(stack: Stack<String>): Stack<String> {
    val tempStack = Stack<String>()
    var temp: String
    while (stack.isNotEmpty()) {
        temp = stack.pop()
        if (temp == "^") {
            val num1 = BigDecimalMath.toBigDecimal(tempStack.pop())
            var exponent = stack.pop()
            if (exponent == "-") exponent = negate(stack.pop())
            val num2 = BigDecimalMath.toBigDecimal(exponent)
            if (num1.signum() == 0 && num2.signum() < 0)
                throw CalculationException(DIVIDE_BY_ZERO)
            if (num2.compareTo(BigDecimal.ONE) == 0) {
                tempStack.push(num1.toString())
            } else {
                // Handle sign based on mathematical rules for negative base exponentiation
                if (num1.compareTo(BigDecimal.ZERO) == -1) {
                    // Base is negative - check if exponent is an integer and even/odd
                    if (magnitude(num2) > MAX_POWER_MAGNITUDE) {
                        // only zeros follow the digits of such a large number, so it is even
                        tempStack.push(power(num1.abs(), num2).toString())
                    } else if (num2.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0) {
                        // Integer exponent - check if even or odd
                        val result = power(num1.abs(), num2)
                        if (num2.remainder(BigDecimal.valueOf(2)).compareTo(BigDecimal.ZERO) == 0) {
                            // Even exponent: negative base raised to even power is positive
                            tempStack.push(result.toString())
                        } else {
                            // Odd exponent: negative base raised to odd power is negative
                            tempStack.push("-$result")
                        }
                    } else {
                        throw CalculationException(DOMAIN_ERROR)
                    }
                } else {
                    // Positive base: result is always positive
                    val result = power(num1, num2)
                    tempStack.push(result.toString())
                }
            }
        } else {
            tempStack.push(temp)
        }
    }
    tempStack.reverse()
    return tempStack
}

fun canPlaceDecimal(expression: String): Boolean {
    if (EXPONENT_AT_END.containsMatchIn(expression)) return false
    var j = expression.lastIndex
    var count = 0
    while (j >= 0 && (expression[j].isDigit() || expression[j] == '.')) {
        if (expression[j] == '.') {
            count++
            break
        }
        j--
    }
    return count == 0
}

fun String.isNumber(): Boolean {
    return Pattern.matches("-?\\d+(\\.\\d+)?(E[+-]?\\d+)?", this)
}

fun Char.isNumber(): Boolean {
    return (isDigit() || isConstant())
}

fun Char.isOperator(): Boolean {
    return (isUnaryOperator() || isBinaryOperator())
}

fun Char.isUnaryOperator(): Boolean {
    return (isLeftUnaryOperator() || isRightUnaryOperator())
}

fun Char.isLeftUnaryOperator(): Boolean {
    val charSet = setOf('\u221a', '\u221b')
    return when (this) {
        in charSet -> true
        else -> false
    }
}

fun Char.isRightUnaryOperator(): Boolean {
    val charSet = setOf('%', '!')
    return when (this) {
        in charSet -> true
        else -> false
    }
}

fun Char.isBinaryOperator(): Boolean {
    val charSet = setOf('^', '-', '\u2212', '+', '\u002B', 'x', '*', '\u00D7', '/', '\u00F7')
    return when (this) {
        in charSet -> true
        else -> false
    }
}

fun Char.isConstant(): Boolean {
    return (isPi() || isEulerNumber())
}

fun Char.isPi(): Boolean {
    return this == '\u03C0'
}

fun Char.isEulerNumber(): Boolean {
    return this == 'e'
}

fun Char.isTrigonometricChar(): Boolean {
    return when (this) {
        '\u00b9', '\u207B', 's', 'i', 'n', 'c', 'o', 't', 'a', 'l', 'g' -> true
        else -> false
    }
}