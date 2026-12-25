package com.gigaworks.tech.calculator.ui.history

import com.gigaworks.tech.calculator.domain.History
import com.gigaworks.tech.calculator.domain.HistoryAdapterItem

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
