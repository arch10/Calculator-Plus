package com.gigaworks.tech.calculator.ui.converter

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.updatePadding
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.ActivityConverterBinding
import com.gigaworks.tech.calculator.databinding.ConverterCategoryChipBinding
import com.gigaworks.tech.calculator.ui.base.BaseActivity
import com.gigaworks.tech.calculator.ui.converter.helper.MeasurementUnit
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory
import com.gigaworks.tech.calculator.ui.converter.viewmodel.Conversion
import com.gigaworks.tech.calculator.ui.converter.viewmodel.ConverterViewModel
import com.gigaworks.tech.calculator.ui.main.applyAccentColors
import com.gigaworks.tech.calculator.ui.main.showCopyAndPasteMenu
import com.gigaworks.tech.calculator.util.CHANGE_CONVERTER_CATEGORY
import com.gigaworks.tech.calculator.util.COPY_CALCULATION
import com.gigaworks.tech.calculator.util.copyCalculation
import com.gigaworks.tech.calculator.util.performAppHapticFeedback
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ConverterActivity : BaseActivity<ActivityConverterBinding>() {

    private val viewModel by viewModels<ConverterViewModel>()
    private lateinit var categoryChips: Map<UnitCategory, Chip>
    private var dialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupActionBar(binding.toolbar, getString(R.string.title_activity_converter)) { finish() }
        setupInsets()
        setupCategories()
        setupUnits()
        setupKeys()
        viewModel.conversion.observe(this, ::showConversion)
    }

    override fun onDestroy() {
        dialog?.dismiss()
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

    private fun setupCategories() {
        categoryChips = UnitCategory.entries.associateWith { category ->
            ConverterCategoryChipBinding.inflate(layoutInflater, binding.categories, false).root.apply {
                id = View.generateViewId()
                setText(category.label)
                binding.categories.addView(this)
                setOnClickListener {
                    viewModel.selectCategory(category)
                    logEvent(CHANGE_CONVERTER_CATEGORY) { param("category", category.name) }
                }
            }
        }
        val selected = viewModel.conversion.value?.category ?: return
        binding.categoryScroll.doOnLayout {
            val chip = categoryChips.getValue(selected)
            it.scrollTo(chip.left + chip.width / 2 - it.width / 2, 0)
        }
    }

    private fun setupUnits() {
        with(binding.display) {
            fromUnit.setOnClickListener {
                showUnits(R.string.convert_from, { units.from }, viewModel::selectFrom)
            }
            toUnit.setOnClickListener {
                showUnits(R.string.convert_to, { units.to }, viewModel::selectTo)
            }
            setupCopy(fromValue) { input.text }
            setupCopy(toValue) { result }
        }
    }

    private fun showUnits(
        @StringRes title: Int,
        getSelected: Conversion.() -> MeasurementUnit,
        onSelect: (MeasurementUnit) -> Unit
    ) {
        val conversion = viewModel.conversion.value ?: return
        val units = conversion.category.units
        dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setSingleChoiceItems(
                units.map(::describe).toTypedArray(),
                units.indexOf(conversion.getSelected())
            ) { dialog, which ->
                onSelect(units[which])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setupCopy(view: TextView, getText: Conversion.() -> String) {
        view.setOnLongClickListener {
            showCopyAndPasteMenu(it, onCopy = {
                viewModel.conversion.value?.let { conversion ->
                    copyCalculation(conversion.getText(), viewModel.numberStyle)
                    logEvent(COPY_CALCULATION)
                }
            })
        }
    }

    private fun setupKeys() {
        with(binding.pad) {
            applyAccentColors()
            decimal.text = viewModel.numberStyle.toDisplayed(".")
            decimal.onPress { viewModel.type('.') }
            listOf(zero, one, two, three, four, five, six, seven, eight, nine)
                .forEachIndexed { digit, key -> key.onPress { viewModel.type('0' + digit) } }
            sign.onPress(viewModel::toggleSign)
            clear.onPress(viewModel::clear)
            swap.onPress(viewModel::swapUnits)
            delete.onPress(viewModel::delete)
            delete.setOnLongClickListener {
                viewModel.clear()
                true
            }
        }
    }

    private fun View.onPress(action: () -> Unit) {
        setOnClickListener {
            performAppHapticFeedback(viewModel.hapticFeedback)
            action()
        }
    }

    private fun showConversion(conversion: Conversion) {
        categoryChips.getValue(conversion.category).isChecked = true
        with(binding.display) {
            fromUnit.text = describe(conversion.units.from)
            fromUnit.contentDescription = "${getString(R.string.convert_from)}: ${fromUnit.text}"
            fromValue.text = conversion.input.toDisplayed(viewModel.numberStyle)
            toUnit.text = describe(conversion.units.to)
            toUnit.contentDescription = "${getString(R.string.convert_to)}: ${toUnit.text}"
            toValue.text = viewModel.numberStyle.toDisplayed(conversion.result)
        }
        with(binding.pad.sign) {
            isEnabled = conversion.category.allowsNegative
            alpha = if (isEnabled) 1f else DISABLED_ALPHA
        }
    }

    private fun describe(unit: MeasurementUnit) = "${getString(unit.label)} (${unit.symbol})"

    override fun getViewBinding(inflater: LayoutInflater) =
        ActivityConverterBinding.inflate(inflater)

    companion object {
        private const val DISABLED_ALPHA = 0.38f
    }
}
