package com.gigaworks.tech.calculator.ui.settings.viewmodel

import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.gigaworks.tech.calculator.ui.settings.helper.getDays
import com.gigaworks.tech.calculator.util.*
import com.gigaworks.tech.calculator.util.AppPreference.Companion.ACCENT_THEME
import com.gigaworks.tech.calculator.util.AppPreference.Companion.APP_THEME
import com.gigaworks.tech.calculator.util.AppPreference.Companion.HAPTIC_FEEDBACK
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appPreference: AppPreference
) : ViewModel() {

    private val _selectedTheme = MutableLiveData(getSelectedTheme())
    val selectedTheme: LiveData<AppTheme>
        get() = _selectedTheme

    private val _smartCalculation = MutableLiveData(getSmartCalculation())
    val smartCalculation: LiveData<Boolean>
        get() = _smartCalculation

    private val _numberSeparator = MutableLiveData(getNumberSeparator())
    val numberSeparator: LiveData<NumberSeparator>
        get() = _numberSeparator

    private val _decimalSeparator = MutableLiveData(
        appPreference.getEnumPreference(AppPreference.DECIMAL_SEPARATOR, DecimalSeparator.POINT)
    )
    val decimalSeparator: LiveData<DecimalSeparator>
        get() = _decimalSeparator

    private val _autoDeleteHistory = MutableLiveData(getAutoDeleteHistory())
    val autoDeleteHistory: LiveData<HistoryAutoDelete>
        get() = _autoDeleteHistory

    private val _precision = MutableLiveData(getAnswerPrecision())
    val precision: LiveData<Int>
        get() = _precision

    private val _resultFormat = MutableLiveData(
        appPreference.getEnumPreference(AppPreference.RESULT_FORMAT, ResultFormat.NORMAL)
    )
    val resultFormat: LiveData<ResultFormat>
        get() = _resultFormat

    private val _accentTheme = MutableLiveData(getAccentTheme())
    val accentTheme: LiveData<AccentTheme>
        get() = _accentTheme

    private val _disableAds = MutableLiveData(getDisableAds())
    val disableAds: LiveData<Boolean>
        get() = _disableAds

    private val _keepScreenOn = MutableLiveData(
        appPreference.getBooleanPreference(AppPreference.KEEP_SCREEN_ON, false)
    )
    val keepScreenOn: LiveData<Boolean>
        get() = _keepScreenOn

    private val _clearOnStart = MutableLiveData(
        appPreference.getBooleanPreference(AppPreference.CLEAR_ON_START, false)
    )
    val clearOnStart: LiveData<Boolean>
        get() = _clearOnStart

    private val _defaultKeypad = MutableLiveData(
        appPreference.getEnumPreference(AppPreference.DEFAULT_KEYPAD, DefaultKeypad.BASIC)
    )
    val defaultKeypad: LiveData<DefaultKeypad>
        get() = _defaultKeypad

    private val _hapticFeedback = MutableLiveData(getHapticFeedback())
    val hapticFeedback: LiveData<HapticFeedback>
        get() = _hapticFeedback

    fun shouldAskUserRating(): Boolean {
        val launchCount = appPreference.getLongPreference(AppPreference.LAUNCH_COUNT)
        val lastLaunchDate = appPreference.getLongPreference(AppPreference.LAST_LAUNCH_DAY)

        val currentDateTime = System.currentTimeMillis()
        val diff = currentDateTime - lastLaunchDate

        //86400000 = Milliseconds in 1 day
        if (diff >= (DAYS_UNTIL_PROMPT * 8_64_00_000L) && (launchCount >= LAUNCHES_UNTIL_PROMPT)) {
            //show rating prompt
            appPreference.setLongPreference(AppPreference.LAUNCH_COUNT, 0)
            appPreference.setLongPreference(AppPreference.LAST_LAUNCH_DAY, currentDateTime)
            logD("Asking for user rating")
            return true
        }
        return false
    }

    private fun getAccentTheme(): AccentTheme {
        val defaultAccent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) AccentTheme.DYNAMIC.name else AccentTheme.BLUE.name
        val accentTheme = appPreference.getStringPreference(ACCENT_THEME, defaultAccent)
        return try {
            AccentTheme.valueOf(accentTheme)
        } catch (e: IllegalArgumentException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) AccentTheme.DYNAMIC else AccentTheme.BLUE
        }
    }

    fun setAccentTheme(accentTheme: AccentTheme) {
        appPreference.setStringPreference(ACCENT_THEME, accentTheme.name)
        _accentTheme.value = accentTheme
    }

    fun changeTheme(themeId: Int) {
        val theme = getAppThemeByOrdinal(themeId)
        appPreference.setStringPreference(APP_THEME, theme.name)
        val themeMode = when (theme) {
            AppTheme.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            AppTheme.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(themeMode)
        _selectedTheme.value = theme
    }

    private fun getSelectedTheme(): AppTheme {
        val themeName = appPreference.getStringPreference(APP_THEME, AppTheme.SYSTEM_DEFAULT.name)
        return try {
            AppTheme.valueOf(themeName)
        } catch (e: IllegalArgumentException) {
            AppTheme.SYSTEM_DEFAULT
        }
    }

    fun getAppThemeByOrdinal(ordinal: Int): AppTheme {
        return AppTheme.entries.find { it.ordinal == ordinal } ?: AppTheme.SYSTEM_DEFAULT
    }

    fun getAutoDeleteHistory(): HistoryAutoDelete {
        val days = appPreference.getIntPreference(AppPreference.HISTORY_AUTO_DELETE, -1)
        return HistoryAutoDelete.entries.find { it.days == days } ?: HistoryAutoDelete.NEVER
    }

    fun setAutoDeleteHistory(value: HistoryAutoDelete) {
        _autoDeleteHistory.value = value
        appPreference.setIntPreference(AppPreference.HISTORY_AUTO_DELETE, value.getDays())
    }

    fun getAnswerPrecision(): Int {
        return appPreference.getIntPreference(AppPreference.ANSWER_PRECISION, 6)
    }

    fun setAnswerPrecision(precision: Int) {
        if (precision in 2..10) {
            _precision.value = precision
            appPreference.setIntPreference(AppPreference.ANSWER_PRECISION, precision)
        }
    }

    fun setResultFormat(resultFormat: ResultFormat) {
        _resultFormat.value = resultFormat
        appPreference.setStringPreference(AppPreference.RESULT_FORMAT, resultFormat.name)
    }

    fun getSmartCalculation(): Boolean {
        return appPreference.getBooleanPreference(AppPreference.SMART_CALCULATION, true)
    }

    fun setSmartCalculation(isEnabled: Boolean) {
        _smartCalculation.value = isEnabled
        appPreference.setBooleanPreference(AppPreference.SMART_CALCULATION, isEnabled)
    }

    fun getNumberSeparator(): NumberSeparator {
        val numberSeparator = appPreference.getStringPreference(
            AppPreference.NUMBER_SEPARATOR,
            NumberSeparator.INTERNATIONAL.name
        )
        return NumberSeparator.entries.find { it.name == numberSeparator }
            ?: NumberSeparator.INTERNATIONAL
    }

    fun changeNumberSeparator(numberSeparator: NumberSeparator) {
        _numberSeparator.value = numberSeparator
        appPreference.setStringPreference(AppPreference.NUMBER_SEPARATOR, numberSeparator.name)
    }

    fun setDecimalSeparator(decimalSeparator: DecimalSeparator) {
        _decimalSeparator.value = decimalSeparator
        appPreference.setStringPreference(AppPreference.DECIMAL_SEPARATOR, decimalSeparator.name)
    }

    fun getDisableAds(): Boolean {
        return appPreference.getBooleanPreference(AppPreference.DISABLE_ADS, false)
    }

    fun setDisableAds(isDisabled: Boolean) {
        _disableAds.value = isDisabled
        appPreference.setBooleanPreference(AppPreference.DISABLE_ADS, isDisabled)
    }

    fun setKeepScreenOn(isEnabled: Boolean) {
        _keepScreenOn.value = isEnabled
        appPreference.setBooleanPreference(AppPreference.KEEP_SCREEN_ON, isEnabled)
    }

    fun setClearOnStart(isEnabled: Boolean) {
        _clearOnStart.value = isEnabled
        appPreference.setBooleanPreference(AppPreference.CLEAR_ON_START, isEnabled)
    }

    fun setDefaultKeypad(defaultKeypad: DefaultKeypad) {
        _defaultKeypad.value = defaultKeypad
        appPreference.setStringPreference(AppPreference.DEFAULT_KEYPAD, defaultKeypad.name)
    }

    fun getHapticFeedback(): HapticFeedback {
        val value = appPreference.getStringPreference(HAPTIC_FEEDBACK, HapticFeedback.FOLLOW_SYSTEM.name)
        return try {
            HapticFeedback.valueOf(value)
        } catch (e: IllegalArgumentException) {
            HapticFeedback.FOLLOW_SYSTEM
        }
    }

    fun setHapticFeedback(hapticFeedback: HapticFeedback) {
        _hapticFeedback.value = hapticFeedback
        appPreference.setStringPreference(HAPTIC_FEEDBACK, hapticFeedback.name)
    }

}