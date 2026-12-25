package com.gigaworks.tech.calculator.ui.settings

import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.view.doOnLayout
import com.gigaworks.tech.calculator.databinding.AccentItemBinding
import com.gigaworks.tech.calculator.databinding.AccentPreviewBinding
import com.gigaworks.tech.calculator.databinding.AccentSheetBinding
import com.gigaworks.tech.calculator.util.AccentTheme
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

internal fun showAccentSheet(
    context: Context,
    current: AccentTheme,
    onApply: (AccentTheme) -> Unit
): BottomSheetDialog {
    val dialog = BottomSheetDialog(context)
    val binding = AccentSheetBinding.inflate(LayoutInflater.from(dialog.context))
    var selected = current
    binding.showAccents(current) { selected = it }
    binding.cancel.setOnClickListener { dialog.dismiss() }
    binding.apply.setOnClickListener {
        dialog.dismiss()
        onApply(selected)
    }
    dialog.setContentView(binding.root)
    dialog.behavior.skipCollapsed = true
    dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
    dialog.show()
    return dialog
}

private fun AccentSheetBinding.showAccents(
    current: AccentTheme,
    onSelect: (AccentTheme) -> Unit
) {
    val context = root.context
    val inflater = LayoutInflater.from(context)
    val density = context.resources.displayMetrics.density
    val palettes = AccentTheme.entries
        .filter { it != AccentTheme.DYNAMIC || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
        .associateWith { AccentPalette(context, it) }
    val items = palettes.mapValues { (accent, palette) ->
        AccentItemBinding.inflate(inflater, accentRow, true).apply {
            label.setText(accent.label)
            swatch.background = AccentSwatchDrawable(palette, density)
            swatch.imageTintList = ColorStateList.valueOf(palette.onPrimary)
        }
    }

    fun select(accent: AccentTheme) {
        items.forEach { (key, item) -> item.root.isSelected = key == accent }
        palettes[accent]?.let {
            preview.setColors(it)
            apply.backgroundTintList = ColorStateList.valueOf(it.primary)
            apply.setTextColor(it.onPrimary)
        }
    }

    items.forEach { (accent, item) ->
        item.root.setOnClickListener {
            select(accent)
            onSelect(accent)
            accentScroll.smoothScrollTo(accentScroll.offsetToCenter(item.root), 0)
        }
    }
    select(current)
    items[current]?.let { item ->
        accentScroll.doOnLayout { accentScroll.scrollTo(accentScroll.offsetToCenter(item.root), 0) }
    }
}

private fun HorizontalScrollView.offsetToCenter(item: View) =
    item.left + item.width / 2 - width / 2

private fun AccentPreviewBinding.setColors(palette: AccentPalette) {
    root.backgroundTintList = ColorStateList.valueOf(palette.surface)
    display.backgroundTintList = ColorStateList.valueOf(palette.surfaceContainer)
    expression.setTextColor(palette.onSurface)
    result.setTextColor(palette.onSurfaceVariant)
    listOf(percent, openBracket, closeBracket, delete).forEach {
        it.setKeyColors(palette.secondaryContainer, palette.onSecondaryContainer)
    }
    listOf(seven, eight, nine, decimal, zero).forEach {
        it.setKeyColors(palette.surfaceContainerHigh, palette.onSurface)
    }
    listOf(divide, minus).forEach {
        it.setKeyColors(palette.primaryContainer, palette.onPrimaryContainer)
    }
    equal.setKeyColors(palette.primary, palette.onPrimary)
}

private fun View.setKeyColors(@ColorInt container: Int, @ColorInt content: Int) {
    backgroundTintList = ColorStateList.valueOf(container)
    when (this) {
        is TextView -> setTextColor(content)
        is ImageView -> imageTintList = ColorStateList.valueOf(content)
    }
}
