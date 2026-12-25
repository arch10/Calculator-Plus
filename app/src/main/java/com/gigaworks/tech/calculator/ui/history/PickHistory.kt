package com.gigaworks.tech.calculator.ui.history

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract

/** A history entry to use in the calculator, or only its result if [isResultOnly]. */
data class PickedHistory(val expression: String, val result: String, val isResultOnly: Boolean) {

    fun toIntent(): Intent = Intent()
        .putExtra(EXTRA_EXPRESSION, expression)
        .putExtra(EXTRA_RESULT, result)
        .putExtra(EXTRA_IS_RESULT_ONLY, isResultOnly)

    companion object {
        private const val EXTRA_EXPRESSION = "expression"
        private const val EXTRA_RESULT = "result"
        private const val EXTRA_IS_RESULT_ONLY = "is_result_only"

        fun from(intent: Intent): PickedHistory? {
            return PickedHistory(
                expression = intent.getStringExtra(EXTRA_EXPRESSION) ?: return null,
                result = intent.getStringExtra(EXTRA_RESULT) ?: return null,
                isResultOnly = intent.getBooleanExtra(EXTRA_IS_RESULT_ONLY, false)
            )
        }
    }
}

/** Opens the history and returns the entry that was picked, or null if there was none. */
class PickHistory : ActivityResultContract<Unit, PickedHistory?>() {

    override fun createIntent(context: Context, input: Unit) =
        Intent(context, HistoryActivity::class.java)

    override fun parseResult(resultCode: Int, intent: Intent?): PickedHistory? {
        return intent?.takeIf { resultCode == Activity.RESULT_OK }?.let(PickedHistory::from)
    }
}
