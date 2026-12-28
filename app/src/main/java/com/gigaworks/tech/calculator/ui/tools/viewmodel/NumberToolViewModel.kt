package com.gigaworks.tech.calculator.ui.tools.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gigaworks.tech.calculator.ui.main.helper.NumberInput
import com.gigaworks.tech.calculator.ui.tools.NumberToolActivity
import com.gigaworks.tech.calculator.ui.tools.TermUnit
import com.gigaworks.tech.calculator.ui.tools.Tool
import com.gigaworks.tech.calculator.ui.tools.ToolField
import com.gigaworks.tech.calculator.ui.tools.helper.ToolResult
import com.gigaworks.tech.calculator.ui.tools.helper.calculateTool
import com.gigaworks.tech.calculator.util.AppPreference
import com.gigaworks.tech.calculator.util.HapticFeedback
import com.gigaworks.tech.calculator.util.NumberStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

data class ToolState(
    val inputs: Map<ToolField, NumberInput>,
    val edited: ToolField,
    val termUnit: TermUnit,
    val results: List<ToolResult>
)

@HiltViewModel
class NumberToolViewModel @Inject constructor(
    appPreference: AppPreference,
    private val savedState: SavedStateHandle
) : ViewModel() {

    val tool: Tool = Tool.entries.find { it.name == savedState[NumberToolActivity.EXTRA_TOOL] }
        ?.takeIf { it.fields.isNotEmpty() }
        ?: Tool.SPLIT_BILL

    val numberStyle: NumberStyle = appPreference.getNumberStyle()

    val hapticFeedback: HapticFeedback = appPreference.getEnumPreference(
        AppPreference.HAPTIC_FEEDBACK,
        HapticFeedback.FOLLOW_SYSTEM
    )

    private var inputs = tool.fields.associateWith { NumberInput(savedState[it.name] ?: it.start) }
    private var edited = savedState[EDITED_FIELD] ?: tool.fields.first()
    private var termUnit = savedState[TERM_UNIT] ?: TermUnit.YEARS

    private val _state = MutableLiveData(getState())
    val state: LiveData<ToolState>
        get() = _state

    /** Typing goes to the [field] from now on, and replaces its number. */
    fun edit(field: ToolField) {
        edited = field
        updateInput { it.copy(isReplacedByTyping = true) }
    }

    fun type(key: Char) = updateInput { it.type(key, edited.max) }

    fun delete() = updateInput(NumberInput::delete)

    fun clear() = updateInput { NumberInput("0") }

    /** Keeps the number, because it is usually the unit that was wrong. */
    fun selectTermUnit(selected: TermUnit) {
        termUnit = selected
        update()
    }

    private fun updateInput(change: (NumberInput) -> NumberInput) {
        inputs = inputs.mapValues { (field, input) ->
            if (field == edited) change(input) else input
        }
        update()
    }

    private fun update() {
        inputs.forEach { (field, input) -> savedState[field.name] = input.text }
        savedState[EDITED_FIELD] = edited
        savedState[TERM_UNIT] = termUnit
        _state.value = getState()
    }

    private fun getState(): ToolState {
        val results = calculateTool(tool, termUnit) { inputs.getValue(it).value }
        return ToolState(inputs, edited, termUnit, results)
    }

    companion object {
        private const val EDITED_FIELD = "edited_field"
        private const val TERM_UNIT = "term_unit"
    }
}
