package com.gigaworks.tech.calculator.ui.history.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.gigaworks.tech.calculator.cache.model.toDomain
import com.gigaworks.tech.calculator.domain.HistoryAdapterItem
import com.gigaworks.tech.calculator.repository.HistoryRepository
import com.gigaworks.tech.calculator.ui.history.searchHistory
import com.gigaworks.tech.calculator.ui.history.toHistoryRows
import com.gigaworks.tech.calculator.ui.settings.helper.getDays
import com.gigaworks.tech.calculator.util.AppPreference
import com.gigaworks.tech.calculator.util.HistoryAutoDelete
import com.gigaworks.tech.calculator.util.NumberStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.*
import javax.inject.Inject

/** The [rows] that match the [query], or all of them if there is none. */
data class HistoryList(
    val rows: List<HistoryAdapterItem>,
    val numberStyle: NumberStyle,
    val query: String?
) {
    val isSearch: Boolean
        get() = query != null
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val appPreference: AppPreference,
    private val historyRepository: HistoryRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val refreshes = MutableStateFlow(0)

    // Formatting the dates of a long history is too slow for the main thread.
    val historyList: LiveData<HistoryList> =
        combine(
            historyRepository.getAllHistory().asFlow(),
            savedState.getStateFlow<String?>(QUERY, null),
            refreshes
        ) { entities, query, _ ->
            val numberStyle = getNumberStyle()
            val history = searchHistory(entities.map { it.toDomain() }, query.orEmpty(), numberStyle)
            HistoryList(toHistoryRows(history, ::getFormattedDate), numberStyle, query)
        }.flowOn(Dispatchers.Default).asLiveData()

    /** What is searched for, or null while the search is closed. */
    var query: String?
        get() = savedState[QUERY]
        set(value) {
            savedState[QUERY] = value
        }

    init {
        deleteExpiredHistory()
    }

    /** Applies what may have changed since the list was loaded: the date and the settings. */
    fun refresh() {
        deleteExpiredHistory()
        refreshes.update { it + 1 }
    }

    private fun deleteExpiredHistory() {
        val days = getAutoDeleteHistory().getDays()
        if (days != -1) {
            deleteHistoryBefore(System.currentTimeMillis() - (days * MILLI_SECONDS_IN_DAYS))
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

    fun getNumberStyle(): NumberStyle = appPreference.getNumberStyle()

    fun getDisableAds(): Boolean {
        return appPreference.getBooleanPreference(AppPreference.DISABLE_ADS, false)
    }

    private fun getAutoDeleteHistory(): HistoryAutoDelete {
        val days = appPreference.getIntPreference(AppPreference.HISTORY_AUTO_DELETE, -1)
        return HistoryAutoDelete.entries.find { it.days == days } ?: HistoryAutoDelete.NEVER
    }

    private fun getFormattedDate(timeInMillis: Long): String {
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
                    "Today"
                }
                nowDate - thenDate == 1 -> {
                    "Yesterday"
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
        private const val QUERY = "query"

        //milliseconds in 1 day
        private const val MILLI_SECONDS_IN_DAYS = 86_400_000L
    }
}