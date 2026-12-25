package com.gigaworks.tech.calculator.util

import androidx.annotation.ColorRes
import androidx.annotation.StyleRes
import com.gigaworks.tech.calculator.R

/** The accent picker lists these in order. [DYNAMIC] has no fixed colors, so it stays last. */
enum class AccentTheme(
    @param:StyleRes val style: Int,
    @param:ColorRes val color: Int? = null,
    @param:ColorRes val onColor: Int? = null
) {
    BLUE(R.style.BaseTheme, R.color.primary, R.color.onPrimary),
    TEAL(R.style.MaterialTealTheme, R.color.primaryTeal, R.color.onPrimaryTeal),
    GREEN(R.style.MaterialGreenTheme, R.color.primaryGreen, R.color.onPrimaryGreen),
    OLIVE(R.style.MaterialOliveTheme, R.color.primaryOlive, R.color.onPrimaryOlive),
    AMBER(R.style.MaterialAmberTheme, R.color.primaryAmber, R.color.onPrimaryAmber),
    ORANGE(R.style.MaterialOrangeTheme, R.color.primaryOrange, R.color.onPrimaryOrange),
    RED(R.style.MaterialRedTheme, R.color.primaryRed, R.color.onPrimaryRed),
    PINK(R.style.MaterialPinkTheme, R.color.primaryPink, R.color.onPrimaryPink),
    MAGENTA(R.style.MaterialMagentaTheme, R.color.primaryMagenta, R.color.onPrimaryMagenta),
    PURPLE(R.style.MaterialPurpleTheme, R.color.primaryPurple, R.color.onPrimaryPurple),
    GREY(R.style.MaterialGreyTheme, R.color.primaryGrey, R.color.onPrimaryGrey),
    MONO(R.style.MaterialMonoTheme, R.color.primaryMono, R.color.onPrimaryMono),
    DYNAMIC(R.style.MaterialDynamicTheme);

    val label: String
        get() = name.lowercase().capitalize()
}
