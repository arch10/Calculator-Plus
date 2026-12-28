package com.gigaworks.tech.calculator.ui.converter

import android.app.Dialog
import android.os.Bundle
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import androidx.core.view.ViewCompat
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.ActivityConverterBinding
import com.gigaworks.tech.calculator.databinding.ConverterCardBinding
import com.gigaworks.tech.calculator.ui.base.BaseActivity
import com.gigaworks.tech.calculator.ui.converter.helper.Side
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory
import com.gigaworks.tech.calculator.ui.converter.viewmodel.Conversion
import com.gigaworks.tech.calculator.ui.converter.viewmodel.ConverterViewModel
import com.gigaworks.tech.calculator.ui.main.applyAccentColors
import com.gigaworks.tech.calculator.ui.main.showCopyAndPasteMenu
import com.gigaworks.tech.calculator.ui.view.Option
import com.gigaworks.tech.calculator.ui.view.applyScreenInsets
import com.gigaworks.tech.calculator.ui.view.onPress
import com.gigaworks.tech.calculator.ui.view.setup
import com.gigaworks.tech.calculator.ui.view.showOptionSheet
import com.gigaworks.tech.calculator.util.CHANGE_CONVERTER_CATEGORY
import com.gigaworks.tech.calculator.util.COPY_CALCULATION
import com.gigaworks.tech.calculator.util.copyCalculation
import com.gigaworks.tech.calculator.util.visible
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ConverterActivity : BaseActivity<ActivityConverterBinding>() {

    private val viewModel by viewModels<ConverterViewModel>()
    private val cards by lazy {
        mapOf(Side.TOP to binding.cards.top, Side.BOTTOM to binding.cards.bottom)
    }
    private var sheet: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyScreenInsets(binding.root, binding.appBar)
        binding.applyAccentColors()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.category.setOnClickListener { showCategories() }
        cards.forEach { (side, card) -> setupCard(side, card) }
        setupKeys()
        viewModel.conversion.observe(this, ::showConversion)
    }

    override fun onDestroy() {
        sheet?.dismiss()
        super.onDestroy()
    }

    private fun showCategories() {
        val conversion = viewModel.conversion.value ?: return
        val options = UnitCategory.entries.map { Option(it, it.label) }
        sheet = showOptionSheet(this, R.string.choose_category, options, conversion.category) {
            viewModel.selectCategory(it)
            logEvent(CHANGE_CONVERTER_CATEGORY) { param("category", it.name) }
        }
    }

    private fun showUnits(side: Side) {
        val conversion = viewModel.conversion.value ?: return
        val options = conversion.category.units.map { Option(it, it.label, it.symbol) }
        sheet = showOptionSheet(this, R.string.choose_unit, options, conversion.units[side]) {
            viewModel.selectUnit(side, it)
        }
    }

    private fun setupCard(side: Side, card: ConverterCardBinding) {
        card.unit.setOnClickListener { showUnits(side) }
        card.root.setOnClickListener { viewModel.edit(side) }
        card.root.setOnLongClickListener {
            showCopyAndPasteMenu(card.value, onCopy = {
                viewModel.conversion.value?.let { conversion ->
                    copyCalculation(conversion.getNumber(side).text, viewModel.numberStyle)
                    logEvent(COPY_CALCULATION)
                }
            })
        }
    }

    private fun setupKeys() {
        val haptics = viewModel.hapticFeedback
        binding.pad.setup(
            viewModel.numberStyle,
            haptics,
            onType = viewModel::type,
            onDelete = viewModel::delete,
            onClear = viewModel::clear
        )
        binding.sign.onPress(haptics, viewModel::toggleSign)
        binding.cards.swap.onPress(haptics, viewModel::swapUnits)
    }

    private fun showConversion(conversion: Conversion) {
        binding.category.setText(conversion.category.label)
        binding.category.contentDescription =
            describePicker(binding.category.text, R.string.choose_category)
        binding.sign.visible(conversion.category.allowsNegative)
        cards.forEach { (side, card) -> card.show(conversion, side) }
    }

    private fun ConverterCardBinding.show(conversion: Conversion, side: Side) {
        val isEdited = side == conversion.edited
        val measurementUnit = conversion.units[side]
        val number = conversion.getNumber(side).toDisplayed(viewModel.numberStyle)
        root.isSelected = isEdited
        unit.setText(measurementUnit.label)
        unit.contentDescription = describePicker(unit.text, R.string.choose_unit)
        // Next to a long number, which is shown smaller, the symbol would be too small to read.
        val symbolSize = if (number.length > LONG_NUMBER) LARGE_SYMBOL else SMALL_SYMBOL
        value.text = buildSpannedString {
            append(number)
            inSpans(RelativeSizeSpan(symbolSize)) { append("\u00a0${measurementUnit.symbol}") }
        }
        ViewCompat.setAccessibilityLiveRegion(
            value,
            if (isEdited) ViewCompat.ACCESSIBILITY_LIVE_REGION_NONE
            else ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE
        )
    }

    private fun Conversion.getNumber(side: Side) = if (side == edited) input else result

    private fun describePicker(current: CharSequence, action: Int) =
        "$current, ${getString(action)}"

    override fun getViewBinding(inflater: LayoutInflater) =
        ActivityConverterBinding.inflate(inflater)

    companion object {
        private const val LONG_NUMBER = 12
        private const val SMALL_SYMBOL = 0.42f
        private const val LARGE_SYMBOL = 0.7f
    }
}
