package com.gigaworks.tech.calculator.ui.view

import android.view.View
import com.gigaworks.tech.calculator.databinding.DigitPadBinding
import com.gigaworks.tech.calculator.ui.main.applyAccentColors
import com.gigaworks.tech.calculator.util.HapticFeedback
import com.gigaworks.tech.calculator.util.NumberStyle
import com.gigaworks.tech.calculator.util.performAppHapticFeedback

/** Holding the delete key clears the number. */
internal fun DigitPadBinding.setup(
    numberStyle: NumberStyle,
    hapticFeedback: HapticFeedback,
    onType: (Char) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit
) {
    applyAccentColors()
    decimal.text = numberStyle.toDisplayed(".")
    decimal.onPress(hapticFeedback) { onType('.') }
    listOf(zero, one, two, three, four, five, six, seven, eight, nine)
        .forEachIndexed { digit, key -> key.onPress(hapticFeedback) { onType('0' + digit) } }
    delete.onPress(hapticFeedback, onDelete)
    delete.setOnLongClickListener {
        onClear()
        true
    }
}

internal fun View.onPress(hapticFeedback: HapticFeedback, action: () -> Unit) {
    setOnClickListener {
        performAppHapticFeedback(hapticFeedback)
        action()
    }
}
