package com.gigaworks.tech.calculator.ui.settings.helper

import android.content.Context
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.util.HistoryAutoDelete

fun HistoryAutoDelete.getDays(): Int {
    return when (this) {
        HistoryAutoDelete.SEVEN_DAYS -> 7
        HistoryAutoDelete.FIFTEEN_DAYS -> 15
        HistoryAutoDelete.THIRTY_DAYS -> 30
        HistoryAutoDelete.THREE_MONTHS -> 90
        else -> -1
    }
}

fun HistoryAutoDelete.getLabel(context: Context): String {
    return if (this == HistoryAutoDelete.NEVER) {
        context.getString(R.string.never)
    } else {
        context.getString(R.string.days_count, getDays())
    }
}
