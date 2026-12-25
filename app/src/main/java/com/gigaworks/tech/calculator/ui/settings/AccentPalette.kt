package com.gigaworks.tech.calculator.ui.settings

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.annotation.AttrRes
import com.gigaworks.tech.calculator.util.AccentTheme
import com.google.android.material.R
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.MaterialColors

/** The colors an accent gives the app, read from its theme without applying it to the activity. */
internal class AccentPalette(context: Context, accent: AccentTheme) {

    private val themedContext = ContextThemeWrapper(context, accent.style).let {
        if (accent == AccentTheme.DYNAMIC) DynamicColors.wrapContextIfAvailable(it) else it
    }

    val primary = color(androidx.appcompat.R.attr.colorPrimary)
    val onPrimary = color(R.attr.colorOnPrimary)
    val primaryContainer = color(R.attr.colorPrimaryContainer)
    val onPrimaryContainer = color(R.attr.colorOnPrimaryContainer)
    val secondaryContainer = color(R.attr.colorSecondaryContainer)
    val onSecondaryContainer = color(R.attr.colorOnSecondaryContainer)
    val surface = color(R.attr.colorSurface)
    val surfaceContainer = color(R.attr.colorSurfaceContainer)
    val surfaceContainerHigh = color(R.attr.colorSurfaceContainerHigh)
    val onSurface = color(R.attr.colorOnSurface)
    val onSurfaceVariant = color(R.attr.colorOnSurfaceVariant)

    private fun color(@AttrRes attribute: Int) =
        MaterialColors.getColor(themedContext, attribute, javaClass.simpleName)
}
