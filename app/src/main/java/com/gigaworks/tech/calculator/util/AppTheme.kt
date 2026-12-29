package com.gigaworks.tech.calculator.util

import androidx.appcompat.app.AppCompatDelegate

enum class AppTheme(val nightMode: Int) {
    SYSTEM_DEFAULT(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT(AppCompatDelegate.MODE_NIGHT_NO),
    DARK(AppCompatDelegate.MODE_NIGHT_YES)
}
