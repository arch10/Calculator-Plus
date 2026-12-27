package com.gigaworks.tech.calculator.ui.converter.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gigaworks.tech.calculator.ui.converter.helper.ConverterInput
import com.gigaworks.tech.calculator.ui.converter.helper.MeasurementUnit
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

/** [result] is in the app's internal form, see [NumberStyle]. */
data class Conversion(
    val category: UnitCategory,
    val units: UnitPair,
    val input: ConverterInput,
    val result: String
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
    private var input = ConverterInput(savedState[INPUT] ?: "1")

    private val _conversion = MutableLiveData(getConversion())
    val conversion: LiveData<Conversion>
        get() = _conversion

    fun selectCategory(selected: UnitCategory) {
        category = selected
        units = getSavedUnits(selected)
        input = input.copy(isReplacedByTyping = true)
        if (!selected.allowsNegative) input = input.withoutSign()
        appPreference.setStringPreference(AppPreference.CONVERTER_CATEGORY, selected.name)
        update()
    }

    fun selectFrom(unit: MeasurementUnit) = selectUnits(units.withFrom(unit))

    fun selectTo(unit: MeasurementUnit) = selectUnits(units.withTo(unit))

    fun swapUnits() = selectUnits(units.swapped())

    fun type(key: Char) = edit(input.type(key))

    fun delete() = edit(input.delete())

    fun clear() = edit(ConverterInput("0"))

    fun toggleSign() = edit(input.toggleSign())

    private fun selectUnits(selected: UnitPair) {
        units = selected
        appPreference.setStringPreference(fromKey(category), selected.from.name)
        appPreference.setStringPreference(toKey(category), selected.to.name)
        update()
    }

    private fun edit(edited: ConverterInput) {
        input = edited
        update()
    }

    private fun update() {
        savedState[INPUT] = input.text
        _conversion.value = getConversion()
    }

    private fun getConversion(): Conversion {
        val result = formatConversion(convert(input.value, units), precision, resultFormat)
        return Conversion(category, units, input, numberStyle.group(result))
    }

    private fun getSavedUnits(category: UnitCategory): UnitPair {
        val default = category.defaultUnits
        return UnitPair(
            from = appPreference.getEnumPreference(fromKey(category), default.from),
            to = appPreference.getEnumPreference(toKey(category), default.to)
        )
    }

    private fun fromKey(category: UnitCategory) = AppPreference.CONVERTER_FROM_UNIT + category.name

    private fun toKey(category: UnitCategory) = AppPreference.CONVERTER_TO_UNIT + category.name

    companion object {
        private const val INPUT = "input"
    }
}
