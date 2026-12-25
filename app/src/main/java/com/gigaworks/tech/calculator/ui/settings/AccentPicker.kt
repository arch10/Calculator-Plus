package com.gigaworks.tech.calculator.ui.settings

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.view.LayoutInflater
import android.widget.GridLayout
import androidx.core.content.ContextCompat
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.AccentItemBinding
import com.gigaworks.tech.calculator.databinding.ColorDialogBinding
import com.gigaworks.tech.calculator.util.AccentTheme

internal fun ColorDialogBinding.showAccents(
    selected: AccentTheme,
    onSelect: (AccentTheme) -> Unit
) {
    val inflater = LayoutInflater.from(root.context)
    val accents = AccentTheme.entries.filter {
        it != AccentTheme.DYNAMIC || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
    val items = accents.associateWith { accent ->
        AccentItemBinding.inflate(inflater, accentGrid, true).apply { bind(accent) }
    }

    fun select(accent: AccentTheme) {
        items.forEach { (key, item) -> item.root.isSelected = key == accent }
    }

    items.forEach { (accent, item) ->
        item.root.setOnClickListener {
            select(accent)
            onSelect(accent)
        }
    }
    select(selected)
}

private fun AccentItemBinding.bind(accent: AccentTheme) {
    val context = root.context
    label.text = accent.label
    if (accent.color != null && accent.onColor != null) {
        swatch.backgroundTintList = ContextCompat.getColorStateList(context, accent.color)
        swatch.imageTintList = ContextCompat.getColorStateList(context, accent.onColor)
    } else {
        swatch.setBackgroundResource(R.drawable.color_dynamic_gradient)
        swatch.imageTintList = ColorStateList.valueOf(Color.WHITE)
        // it is alone in the last row, so the two middle columns center it
        (root.layoutParams as GridLayout.LayoutParams).columnSpec = GridLayout.spec(1, 2, 1f)
    }
}
