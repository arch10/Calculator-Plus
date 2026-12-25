package com.gigaworks.tech.calculator.ui.view

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeypadLayoutTest {

    private fun expands(expansion: Float, velocity: Float) =
        shouldExpand(expansion, velocity, flingVelocity = 1000f)

    @Test
    fun `slow release settles on the closer end`() {
        assertFalse(expands(expansion = 0.49f, velocity = 0f))
        assertTrue(expands(expansion = 0.5f, velocity = 0f))
        assertFalse(expands(expansion = 0.4f, velocity = 999f))
        assertTrue(expands(expansion = 0.6f, velocity = -999f))
    }

    @Test
    fun `flick decides by its direction`() {
        assertTrue(expands(expansion = 0.1f, velocity = 1000f))
        assertFalse(expands(expansion = 0.9f, velocity = -1000f))
    }
}
