package com.gigaworks.tech.calculator.ui.main.helper

import com.gigaworks.tech.calculator.util.NumberStyle
import java.math.BigDecimal

private const val MAX_DIGITS = 15

/**
 * A number that is being typed into a field, in the app's internal form without grouping. It is never
 * empty, but can end with a decimal point. If [isReplacedByTyping], the next key starts a new
 * number, like after "=" in the calculator. A number that was converted before also has its [exact]
 * value, because [text] is rounded.
 */
data class NumberInput(
    val text: String,
    val isReplacedByTyping: Boolean = true,
    private val exact: BigDecimal? = null
) {

    val value: BigDecimal
        get() = exact ?: text.toBigDecimal()

    private val sign get() = if (text.startsWith('-')) "-" else ""

    /** Ignores a [key] that would make the number larger than [max]. */
    fun type(key: Char, max: BigDecimal? = null): NumberInput {
        val current = if (isReplacedByTyping) sign + "0" else text
        val typed = when {
            key == '.' -> if ('.' in current) current else "$current."
            current == "0" || current == "-0" -> current.dropLast(1) + key
            current.count(Char::isDigit) >= MAX_DIGITS -> current
            else -> current + key
        }
        if (max != null && typed.toBigDecimal() > max) return this
        return NumberInput(typed, isReplacedByTyping = false)
    }

    fun delete(): NumberInput {
        val rest = text.dropLast(1)
        val shortened = when {
            // Without its last digit, "1E-12" would be a much larger number or none at all.
            'E' in text -> "0"
            text == "-0" || rest.isEmpty() -> "0"
            rest == "-" -> "-0"
            else -> rest
        }
        return NumberInput(shortened, isReplacedByTyping = false)
    }

    /** The sign can come before the digits, so that "±" and "5" give -5. */
    fun toggleSign(): NumberInput {
        return if (sign.isEmpty()) copy(text = "-$text", exact = exact?.negate()) else withoutSign()
    }

    fun withoutSign() = copy(text = text.removePrefix("-"), exact = exact?.abs())

    /** Groups the whole part on its own, because "1234." is not a number for the grouping. */
    fun toDisplayed(numberStyle: NumberStyle): String {
        val whole = text.substringBefore('.')
        return numberStyle.toDisplayed(numberStyle.group(whole) + text.drop(whole.length))
    }
}
