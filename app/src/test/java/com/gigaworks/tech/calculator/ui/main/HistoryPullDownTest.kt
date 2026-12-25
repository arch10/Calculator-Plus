package com.gigaworks.tech.calculator.ui.main

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryPullDownTest {

    private fun isCompleted(distance: Float, velocity: Float) =
        isSwipeCompleted(distance, velocity, minDistance = 100f, flingVelocity = 1000f)

    @Test
    fun `slow release completes only past the minimum distance`() {
        assertFalse(isCompleted(distance = 99f, velocity = 0f))
        assertTrue(isCompleted(distance = 100f, velocity = 0f))
    }

    @Test
    fun `flick along the swipe completes a short drag`() {
        assertTrue(isCompleted(distance = 10f, velocity = 1000f))
    }

    @Test
    fun `flick back undoes a long drag`() {
        assertFalse(isCompleted(distance = 900f, velocity = -1000f))
    }

    @Test
    fun `slight drift back on release still completes`() {
        assertTrue(isCompleted(distance = 300f, velocity = -200f))
    }
}
