package com.gigaworks.tech.calculator.ui.constants

import com.gigaworks.tech.calculator.ui.constants.ScientificConstant.*
import com.gigaworks.tech.calculator.ui.main.helper.ExpressionInput
import com.gigaworks.tech.calculator.ui.main.helper.getResult
import com.gigaworks.tech.calculator.ui.main.helper.handleConstantClickAtCursor
import com.gigaworks.tech.calculator.ui.main.helper.isValue
import com.gigaworks.tech.calculator.ui.main.helper.prepareExpression
import com.gigaworks.tech.calculator.util.AngleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ScientificConstantTest {

    private fun calculate(expression: String) =
        BigDecimal(getResult(prepareExpression(expression), AngleType.RAD.name))

    /** Replaces the names of constants with their values, the way the sheet inserts them. */
    private fun fill(expression: String) =
        Regex("[A-Z][A-Z_]+").replace(expression) { valueOf(it.value).value }

    private fun assertRelation(constant: ScientificConstant, expression: String, error: String) {
        val expected = calculate(fill(expression))
        val difference = (BigDecimal(constant.value) - expected).abs()
        assertTrue(
            "$constant is ${constant.value}, but $expression is $expected",
            difference <= expected * BigDecimal(error)
        )
    }

    // a wrong digit anywhere breaks one of these laws
    @Test
    fun `the constants agree with each other`() {
        assertRelation(REDUCED_PLANCK, "PLANCK÷(2×π)", "1E-9")
        assertRelation(COULOMB, "1÷(4×π×VACUUM_PERMITTIVITY)", "1E-10")
        assertRelation(VACUUM_PERMEABILITY, "1÷(VACUUM_PERMITTIVITY×SPEED_OF_LIGHT^2)", "1E-10")
        assertRelation(VACUUM_IMPEDANCE, "VACUUM_PERMEABILITY×SPEED_OF_LIGHT", "1E-11")
        assertRelation(BOHR_MAGNETON, "ELEMENTARY_CHARGE×REDUCED_PLANCK÷(2×ELECTRON_MASS)", "1E-9")
        assertRelation(
            FINE_STRUCTURE,
            "COULOMB×ELEMENTARY_CHARGE^2÷(REDUCED_PLANCK×SPEED_OF_LIGHT)",
            "1E-9"
        )
        assertRelation(
            RYDBERG,
            "FINE_STRUCTURE^2×ELECTRON_MASS×SPEED_OF_LIGHT÷(2×PLANCK)",
            "1E-9"
        )
        assertRelation(
            BOHR_RADIUS,
            "REDUCED_PLANCK÷(ELECTRON_MASS×SPEED_OF_LIGHT×FINE_STRUCTURE)",
            "1E-9"
        )
        // measured on their own, so these ratios are the ones published with them
        assertRelation(PROTON_MASS, "1836.152673426×ELECTRON_MASS", "1E-10")
        assertRelation(NEUTRON_MASS, "1.00137841946×PROTON_MASS", "1E-10")
        // the molar mass constant, which is no longer exactly 0.001 since 2019
        assertRelation(ATOMIC_MASS, "0.00100000000105÷AVOGADRO", "1E-10")
        assertRelation(GAS, "AVOGADRO×BOLTZMANN", "1E-10")
        assertRelation(FARADAY, "AVOGADRO×ELEMENTARY_CHARGE", "1E-10")
        assertRelation(
            STEFAN_BOLTZMANN,
            "2×π^5×BOLTZMANN^4÷(15×PLANCK^3×SPEED_OF_LIGHT^2)",
            "1E-10"
        )
        assertRelation(
            WIEN,
            "PLANCK×SPEED_OF_LIGHT÷(BOLTZMANN×4.965114231744276)",
            "1E-9"
        )
        assertRelation(MOLAR_VOLUME, "GAS×273.15÷STANDARD_ATMOSPHERE", "1E-9")
        assertRelation(LIGHT_YEAR, "SPEED_OF_LIGHT×365.25×86400", "0")
        assertRelation(PARSEC, "ASTRONOMICAL_UNIT×648000÷π", "1E-13")
    }

    @Test
    fun `the constants that follow from nothing else`() {
        assertEquals("299792458", SPEED_OF_LIGHT.value)
        assertEquals("6.67430E-11", GRAVITATIONAL.value)
        assertEquals("9.80665", STANDARD_GRAVITY.value)
        assertEquals("101325", STANDARD_ATMOSPHERE.value)
        assertEquals("149597870700", ASTRONOMICAL_UNIT.value)
    }

    @Test
    fun `every constant can be inserted anywhere in a calculation`() {
        ScientificConstant.entries.forEach {
            assertTrue(it.name, isValue(it.value))
            fun insert(before: String, after: String, isPrevResult: Boolean = false) =
                handleConstantClickAtCursor(
                    ExpressionInput(before + after, before.length), it.value, isPrevResult
                ).expression

            assertEquals(it.value, insert("", ""))
            assertEquals("2×${it.value}", insert("2", ""))
            assertEquals("5+${it.value}", insert("5+", ""))
            assertEquals("${it.value}×3", insert("", "3"))
            assertEquals("${it.value}^2", insert("", "^2"))
            assertEquals(it.value, insert("42", "", isPrevResult = true))
            assertEquals(
                0,
                calculate("2×${it.value}").compareTo(BigDecimal(it.value) * BigDecimal(2))
            )
        }
    }
}
