package com.gigaworks.tech.calculator.util

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.ui.main.helper.applyDecimalSeparator
import com.gigaworks.tech.calculator.ui.main.helper.removeNumberSeparator

private val Context.clipboard: ClipboardManager?
    get() = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

/** Copies without number separators, which other apps often can't read as part of a number. */
fun Context.copyCalculation(text: String, decimalSeparator: DecimalSeparator) {
    val copied = applyDecimalSeparator(removeNumberSeparator(text), decimalSeparator)
    clipboard?.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), copied))
    // Android 13 and newer show their own confirmation.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }
}

/** Only looks at the type, because Android tells the user when an app reads the content. */
fun Context.hasTextToPaste(): Boolean {
    val description = clipboard?.primaryClipDescription ?: return false
    return description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
            description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
}

fun Context.getTextToPaste(): String {
    return clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty()
}
