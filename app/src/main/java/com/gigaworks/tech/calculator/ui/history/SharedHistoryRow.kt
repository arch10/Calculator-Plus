package com.gigaworks.tech.calculator.ui.history

import android.widget.TextView
import com.google.android.material.card.MaterialCardView

/** The row of the history that the calculator's display turns into, and grows out of again. */
class SharedHistoryRow(
    val card: MaterialCardView,
    /** Shows what the display's expression shows, which can be the result of the row. */
    val expression: TextView,
    val result: TextView?,
    /** Whether the row was tapped, as opposed to being the last one of the list. */
    val isPicked: Boolean
)
