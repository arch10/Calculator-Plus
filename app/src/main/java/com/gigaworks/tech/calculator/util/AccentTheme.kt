package com.gigaworks.tech.calculator.util

import androidx.annotation.StringRes
import androidx.annotation.StyleRes
import com.gigaworks.tech.calculator.R

/** The accent picker lists these in order. */
enum class AccentTheme(@param:StyleRes val style: Int, @param:StringRes val label: Int) {
    DYNAMIC(R.style.MaterialDynamicTheme, R.string.accent_dynamic),
    BLUE(R.style.BaseTheme, R.string.accent_blue),
    TEAL(R.style.MaterialTealTheme, R.string.accent_teal),
    GREEN(R.style.MaterialGreenTheme, R.string.accent_green),
    OLIVE(R.style.MaterialOliveTheme, R.string.accent_olive),
    AMBER(R.style.MaterialAmberTheme, R.string.accent_amber),
    ORANGE(R.style.MaterialOrangeTheme, R.string.accent_orange),
    RED(R.style.MaterialRedTheme, R.string.accent_red),
    PINK(R.style.MaterialPinkTheme, R.string.accent_pink),
    MAGENTA(R.style.MaterialMagentaTheme, R.string.accent_magenta),
    PURPLE(R.style.MaterialPurpleTheme, R.string.accent_purple),
    GREY(R.style.MaterialGreyTheme, R.string.accent_grey),
    MONO(R.style.MaterialMonoTheme, R.string.accent_mono)
}
