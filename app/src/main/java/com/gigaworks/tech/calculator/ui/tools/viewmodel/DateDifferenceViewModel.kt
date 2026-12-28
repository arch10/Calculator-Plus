package com.gigaworks.tech.calculator.ui.tools.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gigaworks.tech.calculator.util.AppPreference
import com.gigaworks.tech.calculator.util.NumberStyle
import com.google.android.material.datepicker.MaterialDatePicker
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Both dates are midnights in UTC, like those of the date picker. */
@HiltViewModel
class DateDifferenceViewModel @Inject constructor(
    appPreference: AppPreference,
    private val savedState: SavedStateHandle
) : ViewModel() {

    val numberStyle: NumberStyle = appPreference.getNumberStyle()

    val start: LiveData<Long> = getDate(START)
    val end: LiveData<Long> = getDate(END)

    fun setStart(date: Long) {
        savedState[START] = date
    }

    fun setEnd(date: Long) {
        savedState[END] = date
    }

    private fun getDate(key: String): LiveData<Long> =
        savedState.getLiveData(key, MaterialDatePicker.todayInUtcMilliseconds())

    companion object {
        private const val START = "start"
        private const val END = "end"
    }
}
