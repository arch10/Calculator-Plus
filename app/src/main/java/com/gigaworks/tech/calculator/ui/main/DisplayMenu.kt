package com.gigaworks.tech.calculator.ui.main

import android.view.Gravity
import android.view.Menu
import android.view.View
import androidx.appcompat.widget.PopupMenu
import com.gigaworks.tech.calculator.databinding.ResultPadBinding
import com.gigaworks.tech.calculator.ui.main.helper.isResult
import com.gigaworks.tech.calculator.util.hasTextToPaste

/** Long-pressing the expression offers copy and paste, long-pressing the result offers copy. */
internal fun ResultPadBinding.setupCopyAndPaste(
    getExpression: () -> String,
    getResult: () -> String,
    onCopy: (String) -> Unit,
    onPaste: () -> Unit
) {
    expression.setOnLongClickListener {
        val text = getExpression()
        showCopyAndPasteMenu(
            anchor = it,
            onCopy = { onCopy(text) }.takeIf { text.isNotEmpty() },
            onPaste = onPaste.takeIf { root.context.hasTextToPaste() }
        )
    }
    result.setOnLongClickListener {
        val text = getResult()
        showCopyAndPasteMenu(anchor = it, onCopy = { onCopy(text) }.takeIf { isResult(text) })
    }
}

internal fun showCopyAndPasteMenu(
    anchor: View,
    onCopy: (() -> Unit)? = null,
    onPaste: (() -> Unit)? = null
): Boolean {
    if (onCopy == null && onPaste == null) return false
    // Otherwise a finger that moves down while the menu is open would pull down the history.
    anchor.parent.requestDisallowInterceptTouchEvent(true)
    val menu = PopupMenu(anchor.context, anchor, Gravity.END)
    listOf(android.R.string.copy to onCopy, android.R.string.paste to onPaste)
        .forEachIndexed { order, (title, action) ->
            if (action == null) return@forEachIndexed
            menu.menu.add(Menu.NONE, title, order, title).setOnMenuItemClickListener {
                action()
                true
            }
        }
    menu.show()
    return true
}
