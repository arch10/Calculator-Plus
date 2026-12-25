package com.gigaworks.tech.calculator.ui.main.helper

/** An expression without number separators, and the cursor offset inside it. */
data class ExpressionInput(val expression: String, val cursor: Int) {
    val beforeCursor: String get() = expression.substring(0, cursor)
    val afterCursor: String get() = expression.substring(cursor)
}

fun toExpressionInput(displayed: String, displayedCursor: Int): ExpressionInput {
    val cursor = snapCursorToToken(displayed, displayedCursor.coerceIn(0, displayed.length))
    return ExpressionInput(
        expression = removeNumberSeparator(displayed),
        cursor = removeNumberSeparator(displayed.substring(0, cursor)).length
    )
}

/** Maps a cursor in the separator-free expression to its offset in the displayed text. */
fun toDisplayedCursor(displayed: String, cursor: Int, separator: Char = ','): Int {
    var remaining = cursor
    displayed.forEachIndexed { index, char ->
        if (remaining == 0) return index
        if (char != separator) remaining--
    }
    return displayed.length
}

/**
 * Function names such as "sin⁻¹(" are inserted and deleted as a unit, so a cursor that lands
 * inside one is moved to its nearest edge.
 */
fun snapCursorToToken(expression: String, cursor: Int): Int {
    if (cursor <= 0 || cursor >= expression.length) return cursor
    if (!expression[cursor - 1].isTrigonometricChar()) return cursor

    var start = cursor
    while (start > 0 && expression[start - 1].isTrigonometricChar()) start--
    var end = cursor
    while (end < expression.length && expression[end].isTrigonometricChar()) end++
    if (end < expression.length && expression[end] == '(') end++

    return if (cursor - start < end - cursor) start else end
}

fun handleClickAtCursor(
    input: ExpressionInput,
    string: String,
    isPrevResult: Boolean = false
): ExpressionInput {
    var after = input.afterCursor
    if (string == "." && after.takeWhile { it.isDigit() || it == '.' }.contains('.')) return input

    // A fresh result is only replaced while the cursor is still at its end; moving the cursor
    // means the user wants to edit the result.
    val before = handleClick(input.beforeCursor, string, isPrevResult && after.isEmpty())
    if (before.endsWith(string) && replacesNextOperator(string, after)) {
        after = after.drop(1)
    }
    return ExpressionInput(before + after, before.length)
}

fun handleConstantClickAtCursor(
    input: ExpressionInput,
    string: String,
    isPrevResult: Boolean
): ExpressionInput {
    val after = input.afterCursor
    val before = handleConstantClick(input.beforeCursor, string, isPrevResult && after.isEmpty())
    // Without an operator the inserted value would merge with the digits that follow it.
    val mergesWithNext = before.lastOrNull()?.isDigit() == true &&
            after.firstOrNull()?.let { it.isDigit() || it == '.' } == true
    val joint = if (mergesWithNext) "×" else ""
    return ExpressionInput(before + joint + after, before.length)
}

/** Inserts an expression from the clipboard, with a "×" wherever two values would touch. */
fun handlePasteAtCursor(
    input: ExpressionInput,
    pasted: String,
    isPrevResult: Boolean
): ExpressionInput {
    val after = input.afterCursor
    var before = if (isPrevResult && after.isEmpty()) "" else input.beforeCursor
    if (areValuesTouching(before, pasted)) before += "×"
    before += pasted
    val joint = if (areValuesTouching(before, after)) "×" else ""
    return ExpressionInput(before + joint + after, before.length)
}

/** Whether the expression can't be finished without a value at the cursor, as in "5+" or "(". */
fun isMissingValueAtCursor(input: ExpressionInput): Boolean {
    val last = input.beforeCursor.lastOrNull() ?: return false
    val next = input.afterCursor.firstOrNull()
    val needsValue = last.isBinaryOperator() || last.isLeftUnaryOperator() || last == '('
    return needsValue && (next == null || next.isBinaryOperator() || next == ')')
}

/** Inserts a result as one value, so a negative one gets brackets next to anything else. */
fun handleResultAtCursor(
    input: ExpressionInput,
    result: String,
    isPrevResult: Boolean
): ExpressionInput {
    val isAlone = input.afterCursor.isEmpty() && (isPrevResult || input.expression.isEmpty())
    val value = resultToExpression(result)
    val isNegative = value.first().isMinus()
    return handlePasteAtCursor(
        input,
        if (isNegative && !isAlone) "($value)" else value,
        isPrevResult
    )
}

private fun areValuesTouching(left: String, right: String): Boolean {
    val last = left.lastOrNull() ?: return false
    val first = right.firstOrNull() ?: return false
    val areDigits = (last.isDigit() || last == '.') && (first.isDigit() || first == '.')
    return areDigits || isImplicitMultiplication(last, first)
}

fun handleDeleteAtCursor(input: ExpressionInput): ExpressionInput {
    var before = handleDelete(input.beforeCursor)
    // Without its digits, the leftover "E-" of "3.0E-7" would no longer be part of a number.
    if (before.endsWith("E-") && input.afterCursor.firstOrNull()?.isDigit() != true) {
        before = before.dropLast(2)
    }
    return ExpressionInput(before + input.afterCursor, before.length)
}

private fun replacesNextOperator(string: String, after: String): Boolean {
    val inserted = string.singleOrNull() ?: return false
    val next = after.firstOrNull() ?: return false
    return when {
        inserted.isRightUnaryOperator() -> next.isRightUnaryOperator()
        // "5×" before "-3" is a valid negative operand, so the minus has to stay.
        inserted.isBinaryOperator() -> next.isBinaryOperator() && (!next.isMinus() || inserted.isMinus())
        else -> false
    }
}

private fun Char.isMinus() = this == '-' || this == '\u2212'
