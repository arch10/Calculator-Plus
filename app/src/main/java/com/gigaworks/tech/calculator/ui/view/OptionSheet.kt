package com.gigaworks.tech.calculator.ui.view

import android.content.Context
import android.view.LayoutInflater
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.doOnLayout
import com.gigaworks.tech.calculator.databinding.OptionRowBinding
import com.gigaworks.tech.calculator.databinding.OptionSheetBinding
import com.gigaworks.tech.calculator.util.visible
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

internal data class Option<T>(
    val value: T,
    @param:StringRes val name: Int,
    val symbol: String = "",
    @param:DrawableRes val icon: Int? = null
)

/** Picking an option closes the sheet. */
internal fun <T> showOptionSheet(
    context: Context,
    @StringRes title: Int,
    options: List<Option<T>>,
    selected: T? = null,
    onPick: (T) -> Unit
): BottomSheetDialog {
    val dialog = BottomSheetDialog(context)
    val inflater = LayoutInflater.from(dialog.context)
    val binding = OptionSheetBinding.inflate(inflater)
    binding.title.setText(title)
    options.forEach { option ->
        val row = OptionRowBinding.inflate(inflater, binding.options, true)
        row.name.setText(option.name)
        row.symbol.text = option.symbol
        option.icon?.let {
            row.icon.setImageResource(it)
            row.icon.visible(true)
        }
        row.root.isSelected = option.value == selected
        row.root.setOnClickListener {
            dialog.dismiss()
            onPick(option.value)
        }
        if (row.root.isSelected) {
            binding.scroll.doOnLayout {
                it.scrollTo(0, row.root.top + row.root.height / 2 - it.height / 2)
            }
        }
    }
    dialog.setContentView(binding.root)
    dialog.behavior.skipCollapsed = true
    dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
    dialog.show()
    return dialog
}
