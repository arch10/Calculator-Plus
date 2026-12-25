package com.gigaworks.tech.calculator.ui.main

import android.os.Bundle
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.core.view.isVisible
import com.gigaworks.tech.calculator.databinding.ActivityMainBinding
import com.gigaworks.tech.calculator.databinding.ScientificPadBinding
import com.gigaworks.tech.calculator.ui.view.KeypadLayout
import kotlin.math.roundToInt

// share of the screen height that the display hands over to fit the scientific rows
private const val DISPLAY_SHRINK = 0.05f
private const val MAX_DRAWABLE_LEVEL = 10000

/** Does nothing on screens that always show the scientific pad in full. */
internal fun ActivityMainBinding.setupScientificKeypad(onKeyClick: (View) -> Unit) {
    scientificPad.setupInverseKey(onKeyClick)

    val keypad = keypad ?: return
    val toggle = scientificToggle ?: return
    toggle.isVisible = keypad.isExpandable
    toggle.setOnClickListener {
        onKeyClick(it)
        keypad.toggle()
    }
    ViewCompat.setAccessibilityDelegate(toggle, ToggleAccessibilityDelegate(keypad))

    if (!keypad.isExpandable) return
    val restingPercent = (guideline.layoutParams as ConstraintLayout.LayoutParams).guidePercent
    keypadTop?.setGuidelinePercent(restingPercent - DISPLAY_SHRINK)
    keypad.restingInset = DISPLAY_SHRINK
    keypad.onExpansionChanged = { expansion ->
        toggle.icon?.level = (expansion * MAX_DRAWABLE_LEVEL).roundToInt()
        guideline.setGuidelinePercent(restingPercent - DISPLAY_SHRINK * expansion)
    }
}

/** The trig keys type their own label, so swapping the label is all it takes. */
private fun ScientificPadBinding.setupInverseKey(onKeyClick: (View) -> Unit) {
    val inverse = inverse ?: return
    inverse.setOnClickListener(onKeyClick)
    inverse.addOnCheckedChangeListener { _, isChecked ->
        sin.text = if (isChecked) "sin⁻¹" else "sin"
        cos.text = if (isChecked) "cos⁻¹" else "cos"
        tan.text = if (isChecked) "tan⁻¹" else "tan"
    }
}

/** Offering "expand" or "collapse" is what makes TalkBack announce the current state. */
private class ToggleAccessibilityDelegate(
    private val keypad: KeypadLayout
) : AccessibilityDelegateCompat() {

    override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
        super.onInitializeAccessibilityNodeInfo(host, info)
        info.addAction(
            if (keypad.isExpanded) AccessibilityActionCompat.ACTION_COLLAPSE
            else AccessibilityActionCompat.ACTION_EXPAND
        )
    }

    override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
        when (action) {
            AccessibilityNodeInfoCompat.ACTION_EXPAND -> keypad.setExpanded(true)
            AccessibilityNodeInfoCompat.ACTION_COLLAPSE -> keypad.setExpanded(false)
            else -> return super.performAccessibilityAction(host, action, args)
        }
        return true
    }
}
