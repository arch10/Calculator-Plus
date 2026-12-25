package com.gigaworks.tech.calculator.ui.history.viewmodel

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.domain.History
import com.gigaworks.tech.calculator.domain.HistoryAdapterItem
import com.gigaworks.tech.calculator.repository.HistoryRepository
import com.gigaworks.tech.calculator.ui.settings.helper.getDays
import com.gigaworks.tech.calculator.util.AppPreference
import com.gigaworks.tech.calculator.util.DecimalSeparator
import com.gigaworks.tech.calculator.util.HistoryAutoDelete
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.*
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val appPreference: AppPreference,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    val historyList = historyRepository.getAllHistory()

    init {
        val historyAutoDelete = getAutoDeleteHistory()
        val days = historyAutoDelete.getDays()
        if (days != -1) {
            val calculateDateRange = System.currentTimeMillis() - (days * MILLI_SECONDS_IN_DAYS)
            deleteHistoryBefore(calculateDateRange)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearHistory()
        }
    }

    fun deleteHistory(expression: String) {
        viewModelScope.launch {
            historyRepository.deleteHistory(expression)
        }
    }

    private fun deleteHistoryBefore(date: Long) {
        viewModelScope.launch {
            historyRepository.deleteHistoryBefore(date)
        }
    }

    fun transformHistory(historyList: List<History>, resources: Resources): List<HistoryAdapterItem> {
        val newList = mutableListOf<HistoryAdapterItem>()
        var isPrev: Boolean
        var isNext: Boolean
        var prevDate = ""
        for (i in historyList.indices) {
            val todayDate = getFormattedDate(historyList[i].date, resources)
            isPrev = todayDate == prevDate
            isNext = if (i < historyList.lastIndex) {
                getFormattedDate(historyList[i + 1].date, resources) == todayDate
            } else {
                false
            }
            prevDate = todayDate
            newList.add(
                HistoryAdapterItem(
                    todayDate,
                    historyList[i].expression,
                    historyList[i].result,
                    isPrev,
                    isNext
                )
            )
        }
        return newList
    }

    fun saveExpression(value: String) {
        appPreference.setStringPreference(AppPreference.EXPRESSION, value)
    }

    fun getDecimalSeparator(): DecimalSeparator {
        return appPreference.getEnumPreference(
            AppPreference.DECIMAL_SEPARATOR,
            DecimalSeparator.POINT
        )
    }

    fun getDisableAds(): Boolean {
        return appPreference.getBooleanPreference(AppPreference.DISABLE_ADS, false)
    }

    private fun getAutoDeleteHistory(): HistoryAutoDelete {
        val days = appPreference.getIntPreference(AppPreference.HISTORY_AUTO_DELETE, -1)
        return HistoryAutoDelete.entries.find { it.days == days } ?: HistoryAutoDelete.NEVER
    }

    private fun getFormattedDate(timeInMillis: Long, resources: Resources): String {
        val thenCalender = Calendar.getInstance()
        thenCalender.timeInMillis = timeInMillis

        val nowCalender = Calendar.getInstance()

        val nowDate = nowCalender.get(Calendar.DATE)
        val nowMonth = nowCalender.get(Calendar.MONTH)
        val nowYear = nowCalender.get(Calendar.YEAR)

        val thenDate = thenCalender.get(Calendar.DATE)
        val thenMonth = thenCalender.get(Calendar.MONTH)
        val thenYear = thenCalender.get(Calendar.YEAR)

        return if (nowYear == thenYear && nowMonth == thenMonth) {
            when {
                nowDate == thenDate -> {
                    resources.getString(R.string.today)
                }
                nowDate - thenDate == 1 -> {
                    resources.getString(R.string.yesterday)
                }
                else -> {
                    DateFormat.getDateInstance().format(Date(timeInMillis))
                }
            }
        } else {
            DateFormat.getDateInstance().format(Date(timeInMillis))
        }
    }

    companion object {
        //milliseconds in 1 day
        private const val MILLI_SECONDS_IN_DAYS = 86_400_000L
    }
}