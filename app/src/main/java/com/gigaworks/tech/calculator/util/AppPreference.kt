package com.gigaworks.tech.calculator.util

import android.content.Context
import android.content.SharedPreferences
import com.gigaworks.tech.calculator.BuildConfig

class AppPreference(context: Context) {
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences(SHARED_PREF, Context.MODE_PRIVATE)

    fun setStringPreference(key: String, value: String) {
        sharedPreferences.edit().putString(key, value).apply()
    }

    fun getStringPreference(key: String, def: String = ""): String {
        return sharedPreferences.getString(key, def)!!
    }

    fun setIntPreference(key: String, value: Int) {
        sharedPreferences.edit().putInt(key, value).apply()
    }

    fun getIntPreference(key: String, def: Int = 0): Int {
        return sharedPreferences.getInt(key, def)
    }

    fun setLongPreference(key: String, value: Long) {
        sharedPreferences.edit().putLong(key, value).apply()
    }

    fun getLongPreference(key: String, def: Long = 0): Long {
        return sharedPreferences.getLong(key, def)
    }

    fun setBooleanPreference(key: String, value: Boolean) {
        sharedPreferences.edit().putBoolean(key, value).apply()
    }

    fun getBooleanPreference(key: String, def: Boolean = true): Boolean {
        return sharedPreferences.getBoolean(key, def)
    }

    /** Falls back to [def] for a value that no longer exists. */
    inline fun <reified T : Enum<T>> getEnumPreference(key: String, def: T): T {
        val name = getStringPreference(key, def.name)
        return enumValues<T>().find { it.name == name } ?: def
    }

    fun getNumberStyle(): NumberStyle {
        return NumberStyle(
            getEnumPreference(NUMBER_SEPARATOR, NumberSeparator.INTERNATIONAL),
            getEnumPreference(DECIMAL_SEPARATOR, DecimalSeparator.POINT)
        )
    }

    companion object {
        private const val SHARED_PREF = BuildConfig.APPLICATION_ID
        const val ANGLE_TYPE = "app_angle_type"
        const val NUMBER_SEPARATOR = "app_number_separator"
        const val DECIMAL_SEPARATOR = "app_decimal_separator"
        const val RESULT_FORMAT = "app_result_format"
        const val SMART_CALCULATION = "app_smart_calculation"
        const val ANSWER_PRECISION = "app_answer_precision"
        const val MEMORY = "app_memory_store"
        const val EXPRESSION = "app_expression_string"
        const val APP_THEME = "app_theme"
        const val HISTORY_AUTO_DELETE = "app_history_auto_delete"
        const val ACCENT_THEME = "app_accent_theme"
        const val LAUNCH_COUNT = "app_launch_count"
        const val LAST_LAUNCH_DAY = "app_last_launch_day"
        const val DISABLE_ADS = "app_disable_ads"
        const val KEEP_SCREEN_ON = "app_keep_screen_on"
        const val CLEAR_ON_START = "app_clear_on_start"
        const val DEFAULT_KEYPAD = "app_default_keypad"
        const val HAPTIC_FEEDBACK = "app_haptic_feedback"
        const val CONVERTER_CATEGORY = "app_converter_category"

        // Followed by the name of the category, because each one remembers its own units.
        const val CONVERTER_TOP_UNIT = "app_converter_top_"
        const val CONVERTER_BOTTOM_UNIT = "app_converter_bottom_"
    }
}