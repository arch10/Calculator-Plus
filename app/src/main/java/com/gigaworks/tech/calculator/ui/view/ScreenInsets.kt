package com.gigaworks.tech.calculator.ui.view

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/** In landscape, the navigation bar and the camera cutout can be next to the content. */
internal fun applyScreenInsets(root: View, appBar: View) {
    ViewCompat.setOnApplyWindowInsetsListener(root) { _, windowInsets ->
        val insets = windowInsets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        root.setPadding(insets.left, 0, insets.right, insets.bottom)
        appBar.updatePadding(top = insets.top)
        WindowInsetsCompat.CONSUMED
    }
}
