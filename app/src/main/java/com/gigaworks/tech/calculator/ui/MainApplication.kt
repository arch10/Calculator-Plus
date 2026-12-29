package com.gigaworks.tech.calculator.ui

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.gigaworks.tech.calculator.util.AppPreference
import com.gigaworks.tech.calculator.util.AppTheme
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MainApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // here and not in MainActivity, because a shortcut opens a tool without it
        val theme = AppPreference(this)
            .getEnumPreference(AppPreference.APP_THEME, AppTheme.SYSTEM_DEFAULT)
        AppCompatDelegate.setDefaultNightMode(theme.nightMode)
    }
}
