package com.gigaworks.tech.calculator.ui.converter

import android.app.Dialog
import android.os.Bundle
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import android.view.View
import androidx.activity.viewModels
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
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
import com.gigaworks.tech.calculator.util.CHANGE_CONVERTER_CATEGORY
import com.gigaworks.tech.calculator.util.COPY_CALCULATION
import com.gigaworks.tech.calculator.util.copyCalculation
import com.gigaworks.tech.calculator.util.performAppHapticFeedback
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
        setupInsets()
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

    // In landscape, the navigation bar and the camera cutout can be next to the content.
    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            root.setPadding(insets.left, 0, insets.right, insets.bottom)
            binding.appBar.updatePadding(top = insets.top)
            WindowInsetsCompat.CONSUMED
        }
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
        with(binding.pad) {
            decimal.text = viewModel.numberStyle.toDisplayed(".")
            decimal.onPress { viewModel.type('.') }
            listOf(zero, one, two, three, four, five, six, seven, eight, nine)
                .forEachIndexed { digit, key -> key.onPress { viewModel.type('0' + digit) } }
            delete.onPress(viewModel::delete)
            delete.setOnLongClickListener {
                viewModel.clear()
                true
            }
        }
        binding.sign.onPress(viewModel::toggleSign)
        binding.cards.swap.onPress(viewModel::swapUnits)
    }

    private fun View.onPress(action: () -> Unit) {
        setOnClickListener {
            performAppHapticFeedback(viewModel.hapticFeedback)
            action()
        }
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
