package com.gigaworks.tech.calculator.ui.tools

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.ActivityNumberToolBinding
import com.gigaworks.tech.calculator.databinding.ToolFieldBinding
import com.gigaworks.tech.calculator.ui.base.BaseActivity
import com.gigaworks.tech.calculator.ui.main.showCopyAndPasteMenu
import com.gigaworks.tech.calculator.ui.tools.helper.formatAmount
import com.gigaworks.tech.calculator.ui.tools.viewmodel.NumberToolViewModel
import com.gigaworks.tech.calculator.ui.tools.viewmodel.ToolState
import com.gigaworks.tech.calculator.ui.view.Option
import com.gigaworks.tech.calculator.ui.view.applyScreenInsets
import com.gigaworks.tech.calculator.ui.view.setup
import com.gigaworks.tech.calculator.ui.view.showOptionSheet
import com.gigaworks.tech.calculator.util.COPY_CALCULATION
import com.gigaworks.tech.calculator.util.copyCalculation
import com.gigaworks.tech.calculator.util.visible
import dagger.hilt.android.AndroidEntryPoint

/** Any [Tool] that calculates its results from a few numbers. */
@AndroidEntryPoint
class NumberToolActivity : BaseActivity<ActivityNumberToolBinding>() {

    private val viewModel by viewModels<NumberToolViewModel>()
    private var fields = emptyMap<ToolField, ToolFieldBinding>()
    private var sheet: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyScreenInsets(binding.root, binding.appBar)
        binding.toolbar.setTitle(viewModel.tool.title)
        binding.toolbar.setNavigationOnClickListener { finish() }
        fields = viewModel.tool.fields.associateWith(::addField)
        binding.pad.setup(
            viewModel.numberStyle,
            viewModel.hapticFeedback,
            onType = viewModel::type,
            onDelete = viewModel::delete,
            onClear = viewModel::clear
        )
        binding.values.result.value.setOnLongClickListener { view ->
            val amount = viewModel.state.value?.results?.first()?.amount
            showCopyAndPasteMenu(view, onCopy = amount?.let {
                {
                    copyCalculation(formatAmount(it), viewModel.numberStyle)
                    logEvent(COPY_CALCULATION)
                }
            })
        }
        viewModel.state.observe(this, ::showState)
    }

    override fun onDestroy() {
        sheet?.dismiss()
        super.onDestroy()
    }

    private fun addField(field: ToolField): ToolFieldBinding {
        val row = ToolFieldBinding.inflate(layoutInflater, binding.values.fields, true)
        row.label.setText(field.label)
        row.unit.visible(field == ToolField.LOAN_TERM)
        row.unit.setOnClickListener { showTermUnits() }
        row.root.setOnClickListener { viewModel.edit(field) }
        return row
    }

    private fun showTermUnits() {
        val selected = viewModel.state.value?.termUnit ?: return
        val options = TermUnit.entries.map { Option(it, it.label) }
        sheet = showOptionSheet(this, R.string.choose_unit, options, selected) {
            viewModel.selectTermUnit(it)
        }
    }

    private fun showState(state: ToolState) {
        fields.forEach { (field, row) ->
            val number = state.inputs.getValue(field).toDisplayed(viewModel.numberStyle)
            row.root.isSelected = field == state.edited
            row.value.text = if (field.symbol.isEmpty()) number else "$number\u00a0${field.symbol}"
            if (field == ToolField.LOAN_TERM) {
                row.unit.setText(state.termUnit.label)
                row.unit.contentDescription = "${row.unit.text}, ${getString(R.string.choose_unit)}"
            }
        }
        with(binding.pad.decimal) {
            isEnabled = !state.edited.isWhole
            alpha = if (isEnabled) 1f else DISABLED_ALPHA
        }
        with(binding.values.result) {
            val labels = listOf(label, firstLabel, secondLabel)
            val values = listOf(value, firstValue, secondValue)
            secondDetail.visible(state.results.size == values.size)
            state.results.forEachIndexed { index, result ->
                labels[index].setText(result.label)
                values[index].text = formatAmount(result.amount, viewModel.numberStyle)
            }
        }
    }

    override fun getViewBinding(inflater: LayoutInflater) =
        ActivityNumberToolBinding.inflate(inflater)

    companion object {
        const val EXTRA_TOOL = "tool"
        private const val DISABLED_ALPHA = 0.38f
    }
}
