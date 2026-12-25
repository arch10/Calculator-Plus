package com.gigaworks.tech.calculator.ui.main.helper

import ch.obermuhlner.math.big.BigDecimalMath
import com.gigaworks.tech.calculator.util.CalculationException
import com.gigaworks.tech.calculator.util.CalculationMessage.INVALID_EXPRESSION
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.*

// The cursor can leave numbers such as "5." and ".5", which not every operator accepts.
private val MISSING_FRACTION = Regex("(\\d)\\.(?!\\d)")
private val MISSING_INTEGER = Regex("(?<![\\d.])\\.(?=\\d)")
// The minus of a negative exponent, as in "3.0E-7", belongs to the number.
private val MINUS_OPERATOR = Regex("(?<!E)-")
private val DANGLING_OPERATORS = Regex("[+\\-*/^.]+\\)")

//cleans up expression before evaluating
fun prepareExpression(expression: String): String {
    if (expression.isEmpty()) return ""

    var exp = expression

    //remove number separator
    exp = removeNumberSeparator(exp)

    //replace human readable operator characters with computer readable operator characters
    exp = exp.replace("÷", "/")
    exp = exp.replace("×", "*")
    exp = exp.replace("+", "+")
    exp = exp.replace("−", "-")

    exp = exp.replace(MISSING_FRACTION, "$1.0")
    exp = exp.replace(MISSING_INTEGER, "0.")
    exp = addImplicitMultiplication(exp)

    //replace constants with their values
    exp = exp.replace("e", Math.E.toString())
    exp = exp.replace("π", Math.PI.toString())

    exp = exp.replace("--", "+")
    exp = exp.replace(MINUS_OPERATOR, "+-")

    //corrective replace
    exp = exp.replace("^+-", "^-")
    exp = exp.replace("(+-", "(-")
    exp = exp.replace("√+-", "√-")
    exp = exp.replace("∛+-", "∛-")
    exp = exp.replace("*+", "*")
    exp = exp.replace("/+", "/")
    exp = exp.replace("++", "+")

    exp = exp.replace("(+", "(")
    exp = exp.replace(DANGLING_OPERATORS, ")")

    return exp
}

// Editing at the cursor can leave two operands side by side, e.g. "5π" or "2(3)". Without an
// explicit operator, "5π" would turn into "53.14..." once the constant is replaced.
private fun addImplicitMultiplication(expression: String): String {
    val builder = StringBuilder()
    expression.forEachIndexed { index, char ->
        if (index > 0 && isImplicitMultiplication(expression[index - 1], char)) builder.append('*')
        builder.append(char)
    }
    return builder.toString()
}

internal fun isImplicitMultiplication(left: Char, right: Char): Boolean {
    val leftIsNumeral = left.isDigit() || left == '.'
    val rightIsNumeral = right.isDigit() || right == '.'
    if (leftIsNumeral && rightIsNumeral) return false

    val endsOperand =
        leftIsNumeral || left.isConstant() || left.isRightUnaryOperator() || left == ')'
    val startsOperand = rightIsNumeral || right.isConstant() || right.isLeftUnaryOperator() ||
            right.isTrigonometricChar() || right == '('
    return endsOperand && startsOperand
}

//solves the given expression and returns the result
fun getResult(
    expression: String,
    angleType: String,
    timeLimit: TimeLimit = TimeLimit()
): String {
    if (expression.isEmpty()) return ""
    var exp = expression
    var lastChar = exp.last()

    while (!canBeLastChar(lastChar)) {
        exp = exp.dropLast(1)
        if (exp.isNotEmpty()) {
            lastChar = exp.last()
        } else {
            throw CalculationException(INVALID_EXPRESSION)
        }
    }

    if (exp[0] == '+' || exp[0] == '-') {
        // The brackets keep a leading "-10%" from being read as a percentage of the added zero.
        exp = "0+(${exp.trimStart('+')})"
    }

    val stack = Stack<String>()
    val temp = StringBuilder()
    for (i in exp.indices) {
        val char = exp[i]
        val isExponentSign = char == '-' && temp.endsWith('E')
        if ((char.isOperator() && !isExponentSign) || char == '(') {
            if (temp.isNotEmpty()) {
                stack.push(temp.toString())
                temp.clear()
            }
            stack.push(char.toString())
        } else if (char == ')') {
            if (temp.isNotEmpty()) {
                stack.push(temp.toString())
                temp.clear()
            }
            val newStack = Stack<String>()
            while (!stack.empty() && stack.peek() != "(") {
                newStack.push(stack.pop())
            }
            stack.pop()
            stack.push(solveExpression(newStack, angleType, timeLimit))
        } else {
            temp.append(char)
        }
    }
    if (temp.isNotEmpty()) {
        stack.push(temp.toString())
    }
    stack.reverse()

    return solveExpression(stack, angleType, timeLimit)
}

//rounds the provided number to the given precision
fun roundMyAnswer(ans: String, precision: Int = 6): String {
    try {
        if (ans.isEmpty())
            return ""
        var num = BigDecimalMath.toBigDecimal(ans)
        return if (num.signum() == 0)
            "0"
        else if (ans.contains("E"))
            formatNumber(num, 7)
        else {
            num = num.setScale(precision, RoundingMode.HALF_UP)
            num = num.stripTrailingZeros()
            if (num.compareTo(BigDecimal.ZERO) == 0) {
                "0"
            } else {
                num.toPlainString()
            }
        }
    } catch (e: NumberFormatException) {
        throw CalculationException(INVALID_EXPRESSION)
    }
}