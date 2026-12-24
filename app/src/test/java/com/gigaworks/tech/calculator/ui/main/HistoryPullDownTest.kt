package com.gigaworks.tech.calculator.ui.main

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryPullDownTest {

    private fun shouldOpen(distance: Float, velocity: Float) =
        shouldOpenHistory(distance, velocity, openDistance = 100f, flingVelocity = 1000f)

    @Test
    fun `slow release opens only past the open distance`() {
        assertFalse(shouldOpen(distance = 99f, velocity = 0f))
        assertTrue(shouldOpen(distance = 100f, velocity = 0f))
    }

    @Test
    fun `flick down opens from a short drag`() {
        assertTrue(shouldOpen(distance = 10f, velocity = 1000f))
    }

    @Test
    fun `flick up closes from a long drag`() {
        assertFalse(shouldOpen(distance = 900f, velocity = -1000f))
    }

    @Test
    fun `slight upward drift on release still opens`() {
        assertTrue(shouldOpen(distance = 300f, velocity = -200f))
    }
}
