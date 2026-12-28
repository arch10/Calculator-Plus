package com.gigaworks.tech.calculator.ui.converter.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gigaworks.tech.calculator.ui.converter.helper.ConverterInput
import com.gigaworks.tech.calculator.ui.converter.helper.MeasurementUnit
import com.gigaworks.tech.calculator.ui.converter.helper.Side
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory
import com.gigaworks.tech.calculator.ui.converter.helper.UnitPair
import com.gigaworks.tech.calculator.ui.converter.helper.convert
import com.gigaworks.tech.calculator.ui.converter.helper.formatConversion
import com.gigaworks.tech.calculator.util.AppPreference
import com.gigaworks.tech.calculator.util.HapticFeedback
import com.gigaworks.tech.calculator.util.NumberStyle
import com.gigaworks.tech.calculator.util.ResultFormat
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** The [input] belongs to the [edited] side and the [result] to the other one. */
data class Conversion(
    val category: UnitCategory,
    val units: UnitPair,
    val edited: Side,
    val input: ConverterInput,
    val result: ConverterInput
)

@HiltViewModel
class ConverterViewModel @Inject constructor(
    private val appPreference: AppPreference,
    private val savedState: SavedStateHandle
) : ViewModel() {

    val numberStyle: NumberStyle = appPreference.getNumberStyle()

    val hapticFeedback: HapticFeedback = appPreference.getEnumPreference(
        AppPreference.HAPTIC_FEEDBACK,
        HapticFeedback.FOLLOW_SYSTEM
    )

    private val precision = appPreference.getIntPreference(AppPreference.ANSWER_PRECISION, 6)
    private val resultFormat =
        appPreference.getEnumPreference(AppPreference.RESULT_FORMAT, ResultFormat.NORMAL)

    private var category =
        appPreference.getEnumPreference(AppPreference.CONVERTER_CATEGORY, UnitCategory.LENGTH)
    private var units = getSavedUnits(category)
    private var edited = savedState[EDITED_SIDE] ?: Side.TOP
    private var input = ConverterInput(savedState[INPUT] ?: "1")

    private val _conversion = MutableLiveData(getConversion())
    val conversion: LiveData<Conversion>
        get() = _conversion

    fun selectCategory(selected: UnitCategory) {
        category = selected
        units = getSavedUnits(selected)
        edited = Side.TOP
        input = ConverterInput(input.text)
        if (!selected.allowsNegative) input = input.withoutSign()
        appPreference.setStringPreference(AppPreference.CONVERTER_CATEGORY, selected.name)
        update()
    }

    /** Typing goes to the [side] from now on. Neither of the two numbers changes yet. */
    fun edit(side: Side) {
        val current = getConversion()
        if (side != edited) input = current.result
        edited = side
        update()
    }

    fun selectUnit(side: Side, unit: MeasurementUnit) = selectUnits(units.with(side, unit))

    fun swapUnits() = selectUnits(units.swapped())

    fun type(key: Char) = edit(input.type(key))

    fun delete() = edit(input.delete())

    fun clear() = edit(ConverterInput("0"))

    fun toggleSign() = edit(input.toggleSign())

    private fun selectUnits(selected: UnitPair) {
        units = selected
        appPreference.setStringPreference(topKey(category), selected.top.name)
        appPreference.setStringPreference(bottomKey(category), selected.bottom.name)
        update()
    }

    private fun edit(changed: ConverterInput) {
        input = changed
        update()
    }

    private fun update() {
        savedState[INPUT] = input.text
        savedState[EDITED_SIDE] = edited
        _conversion.value = getConversion()
    }

    private fun getConversion(): Conversion {
        val converted = convert(input.value, from = units[edited], to = units[edited.other])
        val result = ConverterInput(
            text = formatConversion(converted, precision, resultFormat),
            exact = converted
        )
        return Conversion(category, units, edited, input, result)
    }

    private fun getSavedUnits(category: UnitCategory): UnitPair {
        val default = category.defaultUnits
        return UnitPair(
            top = appPreference.getEnumPreference(topKey(category), default.top),
            bottom = appPreference.getEnumPreference(bottomKey(category), default.bottom)
        )
    }

    private fun topKey(category: UnitCategory) = AppPreference.CONVERTER_TOP_UNIT + category.name

    private fun bottomKey(category: UnitCategory) =
        AppPreference.CONVERTER_BOTTOM_UNIT + category.name

    companion object {
        private const val INPUT = "input"
        private const val EDITED_SIDE = "edited_side"
    }
}
