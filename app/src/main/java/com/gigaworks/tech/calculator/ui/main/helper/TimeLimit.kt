package com.gigaworks.tech.calculator.ui.main.helper

import com.gigaworks.tech.calculator.util.CalculationException
import com.gigaworks.tech.calculator.util.CalculationMessage.TIMEOUT

const val CALCULATION_TIMEOUT = 5_000L

/** Stops a calculation that takes longer than [millis], or whose result is no longer needed. */
class TimeLimit(
    millis: Long = CALCULATION_TIMEOUT,
    private val isCancelled: () -> Boolean = { false }
) {
    private val start = System.nanoTime()
    private val nanos = millis * 1_000_000

    fun check() {
        if (isCancelled() || System.nanoTime() - start > nanos) throw CalculationException(TIMEOUT)
    }
}
