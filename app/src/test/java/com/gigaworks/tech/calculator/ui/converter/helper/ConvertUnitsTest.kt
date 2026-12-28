package com.gigaworks.tech.calculator.ui.converter.helper

import com.gigaworks.tech.calculator.ui.converter.helper.MeasurementUnit.*
import com.gigaworks.tech.calculator.util.ResultFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ConvertUnitsTest {

    private fun convert(value: String, from: MeasurementUnit, to: MeasurementUnit) =
        convert(BigDecimal(value), from, to)

    private fun assertConverts(
        value: String,
        from: MeasurementUnit,
        expected: String,
        to: MeasurementUnit,
        precision: Int = 6
    ) {
        val result = formatConversion(convert(value, from, to), precision, ResultFormat.NORMAL)
        assertEquals("$value ${from.symbol} in ${to.symbol}", expected, result)
    }

    private fun format(value: String, precision: Int = 6, format: ResultFormat = ResultFormat.NORMAL) =
        formatConversion(BigDecimal(value), precision, format)

    @Test
    fun `length and area`() {
        assertConverts("1", MILE, "1.609344", KILOMETER)
        assertConverts("1", KILOMETER, "0.621371", MILE)
        assertConverts("1", MILE, "5280", FOOT)
        assertConverts("6", FOOT, "182.88", CENTIMETER)
        assertConverts("1", NAUTICAL_MILE, "1852", METER)
        assertConverts("25.4", MICROMETER, "0.001", INCH)
        assertConverts("1", SQUARE_MILE, "640", ACRE)
        assertConverts("1", HECTARE, "2.471054", ACRE)
        assertConverts("1", SQUARE_METER, "10.76391", SQUARE_FOOT)
        assertConverts("1", SQUARE_YARD, "1296", SQUARE_INCH)
    }

    @Test
    fun `weight`() {
        assertConverts("1", KILOGRAM, "2.204623", POUND)
        assertConverts("1", POUND, "16", OUNCE)
        assertConverts("1", STONE, "14", POUND)
        assertConverts("1", US_TON, "2000", POUND)
        assertConverts("1", IMPERIAL_TON, "2240", POUND)
        assertConverts("5", CARAT, "1", GRAM)
        assertConverts("1", TONNE, "1000000000", MILLIGRAM)
    }

    @Test
    fun `temperature`() {
        assertConverts("0", CELSIUS, "32", FAHRENHEIT)
        assertConverts("100", CELSIUS, "212", FAHRENHEIT)
        assertConverts("-40", FAHRENHEIT, "-40", CELSIUS)
        assertConverts("98.6", FAHRENHEIT, "37", CELSIUS)
        assertConverts("0", FAHRENHEIT, "-17.777778", CELSIUS)
        assertConverts("0", KELVIN, "-459.67", FAHRENHEIT)
        assertConverts("-273.15", CELSIUS, "0", KELVIN)
        assertConverts("-459.67", FAHRENHEIT, "0", KELVIN)
    }

    @Test
    fun `volume`() {
        assertConverts("1", US_GALLON, "3.785412", LITER)
        assertConverts("1", US_GALLON, "231", CUBIC_INCH)
        assertConverts("1", US_GALLON, "4", US_QUART)
        assertConverts("1", US_QUART, "2", US_PINT)
        assertConverts("1", US_PINT, "2", US_CUP)
        assertConverts("1", US_CUP, "8", US_FLUID_OUNCE)
        assertConverts("1", US_FLUID_OUNCE, "2", US_TABLESPOON)
        assertConverts("1", US_TABLESPOON, "3", US_TEASPOON)
        assertConverts("1", IMPERIAL_GALLON, "8", IMPERIAL_PINT)
        assertConverts("1", IMPERIAL_PINT, "20", IMPERIAL_FLUID_OUNCE)
        assertConverts("1", CUBIC_FOOT, "1728", CUBIC_INCH)
        assertConverts("1", CUBIC_METER, "1000", LITER)
    }

    @Test
    fun `speed and data`() {
        assertConverts("1", METER_PER_SECOND, "3.6", KILOMETER_PER_HOUR)
        assertConverts("60", MILE_PER_HOUR, "88", FOOT_PER_SECOND)
        assertConverts("1", KNOT, "1.852", KILOMETER_PER_HOUR)
        assertConverts("1", BYTE, "8", BIT)
        assertConverts("1", GIGABYTE, "1000", MEGABYTE)
        assertConverts("1", GIBIBYTE, "1024", MEBIBYTE)
        assertConverts("1", TERABYTE, "931.322575", GIBIBYTE)
    }

    @Test
    fun `every pair converts there and back`() {
        UnitCategory.entries.forEach { category ->
            category.units.forEach { from ->
                category.units.forEach { to ->
                    val value = BigDecimal("123.456")
                    val back = convert(convert(value, from, to), to, from)
                    assertTrue("$from to $to", (back - value).abs() < BigDecimal("1E-20"))
                }
            }
        }
    }

    @Test
    fun `small results keep significant digits`() {
        assertConverts("1", MILLIMETER, "0.000000621371", MILE)
        assertConverts("1", MILLIMETER, "0.00000062", MILE, precision = 2)
        assertConverts("1", NANOMETER, "1E-12", KILOMETER)
    }

    @Test
    fun `results are rounded without floating point noise`() {
        assertEquals("1", format("0.99999999"))
        assertEquals("-0.5", format("-0.500000001"))
        assertEquals("1234.57", format("1234.567", precision = 2))
        assertEquals("0", format("0E-20"))
        assertEquals("100000000000000", format("1E14"))
        assertEquals("1E15", format("1E15"))
    }

    @Test
    fun `result format applies except for fractions`() {
        assertEquals("1.609344E3", format("1609.344", format = ResultFormat.SCIENTIFIC))
        assertEquals("16.09344E3", format("16093.44", format = ResultFormat.ENGINEERING))
        assertEquals("0.5", format("0.5", format = ResultFormat.FRACTION))
    }

    @Test
    fun `categories start with two of their own units`() {
        UnitCategory.entries.forEach { category ->
            val (top, bottom) = category.defaultUnits
            assertEquals(category, top.category)
            assertEquals(category, bottom.category)
            assertNotEquals(top, bottom)
        }
    }

    @Test
    fun `unit symbols are unique`() {
        assertEquals(MeasurementUnit.entries.size, MeasurementUnit.entries.distinctBy { it.symbol }.size)
    }

    @Test
    fun `picking the unit of the other side swaps the units`() {
        val units = UnitPair(KILOMETER, MILE)
        assertEquals(UnitPair(MILE, KILOMETER), units.with(Side.TOP, MILE))
        assertEquals(UnitPair(MILE, KILOMETER), units.with(Side.BOTTOM, KILOMETER))
        assertEquals(UnitPair(METER, MILE), units.with(Side.TOP, METER))
        assertEquals(UnitPair(KILOMETER, FOOT), units.with(Side.BOTTOM, FOOT))
    }
}
