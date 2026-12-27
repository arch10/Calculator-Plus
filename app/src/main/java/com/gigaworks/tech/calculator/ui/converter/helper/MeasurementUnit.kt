package com.gigaworks.tech.calculator.ui.converter.helper

import androidx.annotation.StringRes
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory.AREA
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory.DATA
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory.LENGTH
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory.SPEED
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory.TEMPERATURE
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory.VOLUME
import com.gigaworks.tech.calculator.ui.converter.helper.UnitCategory.WEIGHT
import java.math.BigDecimal

/** The names are saved in the preferences, so they can't be renamed. */
enum class UnitCategory(@param:StringRes val label: Int) {
    LENGTH(R.string.category_length),
    WEIGHT(R.string.category_weight),
    TEMPERATURE(R.string.category_temperature),
    AREA(R.string.category_area),
    VOLUME(R.string.category_volume),
    SPEED(R.string.category_speed),
    DATA(R.string.category_data);

    val units: List<MeasurementUnit>
        get() = MeasurementUnit.entries.filter { it.category == this }

    val defaultUnits: UnitPair
        get() = when (this) {
            LENGTH -> UnitPair(MeasurementUnit.KILOMETER, MeasurementUnit.MILE)
            WEIGHT -> UnitPair(MeasurementUnit.KILOGRAM, MeasurementUnit.POUND)
            TEMPERATURE -> UnitPair(MeasurementUnit.CELSIUS, MeasurementUnit.FAHRENHEIT)
            AREA -> UnitPair(MeasurementUnit.SQUARE_METER, MeasurementUnit.SQUARE_FOOT)
            VOLUME -> UnitPair(MeasurementUnit.LITER, MeasurementUnit.US_GALLON)
            SPEED -> UnitPair(MeasurementUnit.KILOMETER_PER_HOUR, MeasurementUnit.MILE_PER_HOUR)
            DATA -> UnitPair(MeasurementUnit.GIGABYTE, MeasurementUnit.MEGABYTE)
        }

    val allowsNegative: Boolean
        get() = this == TEMPERATURE
}

/**
 * A unit equals `(value + offset) × factor` of its category's base. The bases are chosen so that
 * every factor is the exact definition of the unit: speeds in meters per hour, because a knot is
 * not a finite number of meters per second, and temperatures in ninths of a kelvin, because a
 * degree Fahrenheit is 5/9 K. The names are saved in the preferences, so they can't be renamed.
 */
enum class MeasurementUnit(
    val category: UnitCategory,
    @param:StringRes val label: Int,
    val symbol: String,
    factor: String,
    offset: String = "0"
) {
    NANOMETER(LENGTH, R.string.unit_nanometer, "nm", "1E-9"),
    MICROMETER(LENGTH, R.string.unit_micrometer, "µm", "1E-6"),
    MILLIMETER(LENGTH, R.string.unit_millimeter, "mm", "0.001"),
    CENTIMETER(LENGTH, R.string.unit_centimeter, "cm", "0.01"),
    METER(LENGTH, R.string.unit_meter, "m", "1"),
    KILOMETER(LENGTH, R.string.unit_kilometer, "km", "1000"),
    INCH(LENGTH, R.string.unit_inch, "in", "0.0254"),
    FOOT(LENGTH, R.string.unit_foot, "ft", "0.3048"),
    YARD(LENGTH, R.string.unit_yard, "yd", "0.9144"),
    MILE(LENGTH, R.string.unit_mile, "mi", "1609.344"),
    NAUTICAL_MILE(LENGTH, R.string.unit_nautical_mile, "nmi", "1852"),

    MILLIGRAM(WEIGHT, R.string.unit_milligram, "mg", "0.001"),
    GRAM(WEIGHT, R.string.unit_gram, "g", "1"),
    KILOGRAM(WEIGHT, R.string.unit_kilogram, "kg", "1000"),
    TONNE(WEIGHT, R.string.unit_tonne, "t", "1000000"),
    CARAT(WEIGHT, R.string.unit_carat, "ct", "0.2"),
    OUNCE(WEIGHT, R.string.unit_ounce, "oz", "28.349523125"),
    POUND(WEIGHT, R.string.unit_pound, "lb", "453.59237"),
    STONE(WEIGHT, R.string.unit_stone, "st", "6350.29318"),
    US_TON(WEIGHT, R.string.unit_us_ton, "US t", "907184.74"),
    IMPERIAL_TON(WEIGHT, R.string.unit_imperial_ton, "imp t", "1016046.9088"),

    CELSIUS(TEMPERATURE, R.string.unit_celsius, "°C", "9", "273.15"),
    FAHRENHEIT(TEMPERATURE, R.string.unit_fahrenheit, "°F", "5", "459.67"),
    KELVIN(TEMPERATURE, R.string.unit_kelvin, "K", "9"),

    SQUARE_CENTIMETER(AREA, R.string.unit_square_centimeter, "cm²", "0.0001"),
    SQUARE_METER(AREA, R.string.unit_square_meter, "m²", "1"),
    HECTARE(AREA, R.string.unit_hectare, "ha", "10000"),
    SQUARE_KILOMETER(AREA, R.string.unit_square_kilometer, "km²", "1000000"),
    SQUARE_INCH(AREA, R.string.unit_square_inch, "in²", "0.00064516"),
    SQUARE_FOOT(AREA, R.string.unit_square_foot, "ft²", "0.09290304"),
    SQUARE_YARD(AREA, R.string.unit_square_yard, "yd²", "0.83612736"),
    ACRE(AREA, R.string.unit_acre, "ac", "4046.8564224"),
    SQUARE_MILE(AREA, R.string.unit_square_mile, "mi²", "2589988.110336"),

    MILLILITER(VOLUME, R.string.unit_milliliter, "mL", "1"),
    LITER(VOLUME, R.string.unit_liter, "L", "1000"),
    CUBIC_METER(VOLUME, R.string.unit_cubic_meter, "m³", "1000000"),
    CUBIC_INCH(VOLUME, R.string.unit_cubic_inch, "in³", "16.387064"),
    CUBIC_FOOT(VOLUME, R.string.unit_cubic_foot, "ft³", "28316.846592"),
    US_TEASPOON(VOLUME, R.string.unit_us_teaspoon, "US tsp", "4.92892159375"),
    US_TABLESPOON(VOLUME, R.string.unit_us_tablespoon, "US tbsp", "14.78676478125"),
    US_FLUID_OUNCE(VOLUME, R.string.unit_us_fluid_ounce, "US fl oz", "29.5735295625"),
    US_CUP(VOLUME, R.string.unit_us_cup, "US cup", "236.5882365"),
    US_PINT(VOLUME, R.string.unit_us_pint, "US pt", "473.176473"),
    US_QUART(VOLUME, R.string.unit_us_quart, "US qt", "946.352946"),
    US_GALLON(VOLUME, R.string.unit_us_gallon, "US gal", "3785.411784"),
    IMPERIAL_FLUID_OUNCE(VOLUME, R.string.unit_imperial_fluid_ounce, "imp fl oz", "28.4130625"),
    IMPERIAL_PINT(VOLUME, R.string.unit_imperial_pint, "imp pt", "568.26125"),
    IMPERIAL_GALLON(VOLUME, R.string.unit_imperial_gallon, "imp gal", "4546.09"),

    METER_PER_SECOND(SPEED, R.string.unit_meter_per_second, "m/s", "3600"),
    KILOMETER_PER_HOUR(SPEED, R.string.unit_kilometer_per_hour, "km/h", "1000"),
    FOOT_PER_SECOND(SPEED, R.string.unit_foot_per_second, "ft/s", "1097.28"),
    MILE_PER_HOUR(SPEED, R.string.unit_mile_per_hour, "mph", "1609.344"),
    KNOT(SPEED, R.string.unit_knot, "kn", "1852"),

    BIT(DATA, R.string.unit_bit, "bit", "0.125"),
    BYTE(DATA, R.string.unit_byte, "B", "1"),
    KILOBYTE(DATA, R.string.unit_kilobyte, "kB", "1000"),
    MEGABYTE(DATA, R.string.unit_megabyte, "MB", "1000000"),
    GIGABYTE(DATA, R.string.unit_gigabyte, "GB", "1000000000"),
    TERABYTE(DATA, R.string.unit_terabyte, "TB", "1000000000000"),
    KIBIBYTE(DATA, R.string.unit_kibibyte, "KiB", "1024"),
    MEBIBYTE(DATA, R.string.unit_mebibyte, "MiB", "1048576"),
    GIBIBYTE(DATA, R.string.unit_gibibyte, "GiB", "1073741824"),
    TEBIBYTE(DATA, R.string.unit_tebibyte, "TiB", "1099511627776");

    val factor = BigDecimal(factor)
    val offset = BigDecimal(offset)
}

/** The two cards of the converter. */
enum class Side {
    TOP,
    BOTTOM;

    val other: Side
        get() = if (this == TOP) BOTTOM else TOP
}

data class UnitPair(val top: MeasurementUnit, val bottom: MeasurementUnit) {

    operator fun get(side: Side) = if (side == Side.TOP) top else bottom

    fun swapped() = UnitPair(top = bottom, bottom = top)

    /** Picking the unit of the other side swaps the two, so that they always differ. */
    fun with(side: Side, unit: MeasurementUnit): UnitPair = when {
        unit == get(side.other) -> swapped()
        side == Side.TOP -> copy(top = unit)
        else -> copy(bottom = unit)
    }
}
