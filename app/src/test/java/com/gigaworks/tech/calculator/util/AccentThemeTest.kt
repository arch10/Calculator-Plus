package com.gigaworks.tech.calculator.util

import com.gigaworks.tech.calculator.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.pow

class AccentThemeTest {

    private val staticAccents = AccentTheme.entries - AccentTheme.DYNAMIC
    private val pairs = listOf("primary", "primaryContainer", "secondaryContainer")

    @Test
    fun `saved accent resolves to its own style`() {
        AccentTheme.entries.forEach { assertEquals(it.style, getAccentTheme(it.name)) }
        assertEquals(AccentTheme.entries.size, AccentTheme.entries.distinctBy { it.style }.size)
    }

    @Test
    fun `unknown accent falls back to blue`() {
        assertEquals(R.style.BaseTheme, getAccentTheme("TURQUOISE"))
    }

    // a color missing from values-night builds fine and silently shows the light value in dark mode
    @Test
    fun `every accent has readable colors in light and dark`() {
        listOf("values", "values-night").forEach { folder ->
            val colors = readColors(folder)
            staticAccents.forEach { accent ->
                val suffix = if (accent == AccentTheme.BLUE) "" else accent.name.lowercase().capitalize()
                pairs.forEach { role ->
                    val name = role + suffix
                    val onName = "on" + role.capitalize() + suffix
                    val contrast = contrast(colors.getValue(name), colors.getValue(onName))
                    assertTrue("$folder $name contrast is $contrast", contrast >= 4.5)
                }
            }
        }
    }

    private fun readColors(folder: String): Map<String, Int> =
        Regex("""<color name="(\w+)">#(\w{6})</color>""")
            .findAll(File("src/main/res/$folder/colors.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2].toInt(16) }

    private fun contrast(first: Int, second: Int): Double {
        val (dark, light) = listOf(luminance(first), luminance(second)).sorted()
        return (light + 0.05) / (dark + 0.05)
    }

    private fun luminance(color: Int): Double {
        val (red, green, blue) = listOf(16, 8, 0).map {
            val channel = (color shr it and 0xFF) / 255.0
            if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }
}
