package com.gigaworks.tech.calculator.util

import androidx.annotation.StyleRes
import com.gigaworks.tech.calculator.R

/** The accent picker lists these in order. */
enum class AccentTheme(@param:StyleRes val style: Int) {
    DYNAMIC(R.style.MaterialDynamicTheme),
    BLUE(R.style.BaseTheme),
    TEAL(R.style.MaterialTealTheme),
    GREEN(R.style.MaterialGreenTheme),
    OLIVE(R.style.MaterialOliveTheme),
    AMBER(R.style.MaterialAmberTheme),
    ORANGE(R.style.MaterialOrangeTheme),
    RED(R.style.MaterialRedTheme),
    PINK(R.style.MaterialPinkTheme),
    MAGENTA(R.style.MaterialMagentaTheme),
    PURPLE(R.style.MaterialPurpleTheme),
    GREY(R.style.MaterialGreyTheme),
    MONO(R.style.MaterialMonoTheme);

    val label: String
        get() = name.lowercase().capitalize()
}
