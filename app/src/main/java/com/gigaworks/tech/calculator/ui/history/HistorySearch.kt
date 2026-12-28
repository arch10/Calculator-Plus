package com.gigaworks.tech.calculator.ui.history

import com.gigaworks.tech.calculator.domain.History
import com.gigaworks.tech.calculator.ui.main.helper.removeNumberSeparator
import com.gigaworks.tech.calculator.util.NumberStyle

private val IGNORED_CHARACTERS = Regex("[\\s\u00a0'’]")

// The keyboard has none of the calculator's own symbols.
private val TYPED_SYMBOLS = listOf(
    "sqrt" to "√",
    "pi" to "π",
    "*" to "×",
    "x" to "×",
    "/" to "÷",
    "\u2212" to "-",
    "–" to "-"
)

/**
 * The entries whose calculation or result contains [query], which is typed the way numbers are
 * shown on screen. Digit grouping does not matter, and "2+3=5" finds a whole entry.
 */
internal fun searchHistory(
    history: List<History>,
    query: String,
    numberStyle: NumberStyle
): List<History> {
    val wanted = toSearchText(numberStyle.toInternal(query))
    if (wanted.isEmpty()) return history
    return history.filter { wanted in toSearchText("${it.expression}=${it.result}") }
}

private fun toSearchText(text: String): String {
    val plain = removeNumberSeparator(text).lowercase().replace(IGNORED_CHARACTERS, "")
    return TYPED_SYMBOLS.fold(plain) { result, (typed, symbol) -> result.replace(typed, symbol) }
}
