package com.gigaworks.tech.calculator.ui.history

import com.gigaworks.tech.calculator.domain.History
import com.gigaworks.tech.calculator.domain.HistoryAdapterItem
import com.gigaworks.tech.calculator.ui.main.helper.isResult
import com.gigaworks.tech.calculator.ui.main.helper.isValue
import com.gigaworks.tech.calculator.ui.main.helper.removeNumberSeparator
import com.gigaworks.tech.calculator.ui.main.helper.resultToExpression

/** What the calculator's display shows. */
data class CurrentCalculation(val expression: String, val result: String)

/**
 * Turns [history], newest first, into rows grouped by day.
 *
 * The list is laid out from the bottom up, so the entry above a row is the next, older one.
 */
internal fun toHistoryRows(
    history: List<History>,
    formatDate: (Long) -> String
): List<HistoryAdapterItem> {
    val dates = history.map { formatDate(it.date) }
    return history.mapIndexed { index, entry ->
        HistoryAdapterItem(
            date = dates[index],
            expression = entry.expression,
            result = entry.result,
            isSameDayAbove = dates.getOrNull(index + 1) == dates[index],
            isSameDayBelow = dates.getOrNull(index - 1) == dates[index]
        )
    }
}

/**
 * The row for a calculation that is still on the display. Without a result of its own, such as a
 * number or an unfinished expression, it only consists of the large text.
 */
internal fun toCurrentRow(current: CurrentCalculation, label: String): HistoryAdapterItem? {
    if (current.expression.isBlank()) return null
    val hasResult = isResult(current.result) && !isValue(current.expression)
    return HistoryAdapterItem(
        date = label,
        expression = if (hasResult) current.expression else "",
        result = if (hasResult) current.result else current.expression,
        isSameDayAbove = false,
        isSameDayBelow = false
    )
}

/** Whether the display still shows the answer of [entry], as it does after "=". */
internal fun isAnswerOf(current: CurrentCalculation, entry: HistoryAdapterItem?): Boolean {
    if (entry == null) return false
    return removeNumberSeparator(current.expression) ==
            removeNumberSeparator(resultToExpression(entry.result))
}
