package com.gigaworks.tech.calculator.ui.main

import android.content.res.ColorStateList
import androidx.annotation.AttrRes
import com.gigaworks.tech.calculator.databinding.ActivityConverterBinding
import com.gigaworks.tech.calculator.databinding.DigitPadBinding
import com.gigaworks.tech.calculator.databinding.NumPadBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors

/**
 * Resolves the accent colored keys from the activity's theme at runtime. XML inflate-time resolution
 * can diverge from the active accent theme on some Android 16 builds.
 */
internal fun NumPadBinding.applyAccentColors() {
    // colorPrimary is declared by AppCompat, not Material — material 1.13.0 dropped it
    // from its own R class, so referencing it via the Material R crashes at runtime.
    equal.setKeyColors(
        container = androidx.appcompat.R.attr.colorPrimary,
        content = com.google.android.material.R.attr.colorOnPrimary
    )
    listOf(divide, multiply, plus, minus).forEach {
        it.setKeyColors(
            container = com.google.android.material.R.attr.colorPrimaryContainer,
            content = com.google.android.material.R.attr.colorOnPrimaryContainer
        )
    }
    listOf(percent, openBracket, closeBracket, delete).forEach { it.setFunctionColors() }
}

internal fun ActivityConverterBinding.applyAccentColors() {
    cards.swap.setKeyColors(
        container = androidx.appcompat.R.attr.colorPrimary,
        content = com.google.android.material.R.attr.colorOnPrimary
    )
    sign.setFunctionColors()
    pad.applyAccentColors()
}

internal fun DigitPadBinding.applyAccentColors() = delete.setFunctionColors()

private fun MaterialButton.setFunctionColors() = setKeyColors(
    container = com.google.android.material.R.attr.colorSecondaryContainer,
    content = com.google.android.material.R.attr.colorOnSecondaryContainer
)

private fun MaterialButton.setKeyColors(@AttrRes container: Int, @AttrRes content: Int) {
    val contentColor = ColorStateList.valueOf(MaterialColors.getColor(this, content))
    backgroundTintList = ColorStateList.valueOf(MaterialColors.getColor(this, container))
    setTextColor(contentColor)
    iconTint = contentColor
}
