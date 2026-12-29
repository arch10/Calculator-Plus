package com.gigaworks.tech.calculator.ui.constants

import androidx.annotation.StringRes
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.ui.constants.ConstantCategory.*

enum class ConstantCategory(@param:StringRes val label: Int) {
    GENERAL(R.string.constants_general),
    ELECTRICITY(R.string.constants_electricity),
    ATOMS(R.string.constants_atoms),
    CHEMISTRY(R.string.constants_chemistry),
    ASTRONOMY(R.string.constants_astronomy)
}

/**
 * Values in SI units: CODATA 2022, and the definitions of the IAU for astronomy. [value] is what
 * the calculator reads, which takes an exponent only as "E". Text after "_" in [symbol] is a
 * subscript.
 */
enum class ScientificConstant(
    val category: ConstantCategory,
    @param:StringRes val label: Int,
    val value: String,
    val symbol: String,
    val unit: String
) {
    SPEED_OF_LIGHT(GENERAL, R.string.constant_speed_of_light, "299792458", "c", "m/s"),
    GRAVITATIONAL(GENERAL, R.string.constant_gravitational, "6.67430E-11", "G", "m³/(kg·s²)"),
    STANDARD_GRAVITY(GENERAL, R.string.constant_standard_gravity, "9.80665", "g", "m/s²"),
    PLANCK(GENERAL, R.string.constant_planck, "6.62607015E-34", "h", "J·s"),
    REDUCED_PLANCK(GENERAL, R.string.constant_reduced_planck, "1.054571817E-34", "ħ", "J·s"),
    ELEMENTARY_CHARGE(ELECTRICITY, R.string.constant_elementary_charge, "1.602176634E-19", "e", "C"),
    COULOMB(ELECTRICITY, R.string.constant_coulomb, "8987551786.2", "k_e", "N·m²/C²"),
    VACUUM_PERMITTIVITY(ELECTRICITY, R.string.constant_vacuum_permittivity, "8.8541878188E-12", "ε_0", "F/m"),
    VACUUM_PERMEABILITY(ELECTRICITY, R.string.constant_vacuum_permeability, "1.25663706127E-6", "µ_0", "N/A²"),
    VACUUM_IMPEDANCE(ELECTRICITY, R.string.constant_vacuum_impedance, "376.730313412", "Z_0", "Ω"),
    BOHR_MAGNETON(ELECTRICITY, R.string.constant_bohr_magneton, "9.2740100657E-24", "µ_B", "J/T"),
    ELECTRON_MASS(ATOMS, R.string.constant_electron_mass, "9.1093837139E-31", "m_e", "kg"),
    PROTON_MASS(ATOMS, R.string.constant_proton_mass, "1.67262192595E-27", "m_p", "kg"),
    NEUTRON_MASS(ATOMS, R.string.constant_neutron_mass, "1.67492750056E-27", "m_n", "kg"),
    ATOMIC_MASS(ATOMS, R.string.constant_atomic_mass, "1.66053906892E-27", "m_u", "kg"),
    BOHR_RADIUS(ATOMS, R.string.constant_bohr_radius, "5.29177210544E-11", "a_0", "m"),
    RYDBERG(ATOMS, R.string.constant_rydberg, "10973731.568157", "R_∞", "m⁻¹"),
    FINE_STRUCTURE(ATOMS, R.string.constant_fine_structure, "0.0072973525643", "α", ""),
    AVOGADRO(CHEMISTRY, R.string.constant_avogadro, "6.02214076E23", "N_A", "mol⁻¹"),
    GAS(CHEMISTRY, R.string.constant_gas, "8.314462618", "R", "J/(mol·K)"),
    BOLTZMANN(CHEMISTRY, R.string.constant_boltzmann, "1.380649E-23", "k_B", "J/K"),
    FARADAY(CHEMISTRY, R.string.constant_faraday, "96485.33212", "F", "C/mol"),
    STEFAN_BOLTZMANN(CHEMISTRY, R.string.constant_stefan_boltzmann, "5.670374419E-8", "σ", "W/(m²·K⁴)"),
    WIEN(CHEMISTRY, R.string.constant_wien, "0.002897771955", "b", "m·K"),
    MOLAR_VOLUME(CHEMISTRY, R.string.constant_molar_volume, "0.02241396954", "V_m", "m³/mol"),
    STANDARD_ATMOSPHERE(CHEMISTRY, R.string.constant_standard_atmosphere, "101325", "atm", "Pa"),
    ASTRONOMICAL_UNIT(ASTRONOMY, R.string.constant_astronomical_unit, "149597870700", "au", "m"),
    LIGHT_YEAR(ASTRONOMY, R.string.constant_light_year, "9.4607304725808E15", "ly", "m"),
    PARSEC(ASTRONOMY, R.string.constant_parsec, "3.0856775814914E16", "pc", "m")
}
