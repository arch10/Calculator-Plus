package com.gigaworks.tech.calculator.util

const val LAUNCHES_UNTIL_PROMPT = 5L
const val DAYS_UNTIL_PROMPT = 3L

fun getAccentTheme(accentTheme: String): Int {
    return (AccentTheme.entries.find { it.name == accentTheme } ?: AccentTheme.BLUE).style
}