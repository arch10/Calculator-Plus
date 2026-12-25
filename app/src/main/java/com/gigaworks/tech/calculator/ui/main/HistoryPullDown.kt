package com.gigaworks.tech.calculator.ui.main

import android.graphics.Color
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.lifecycle.LifecycleOwner
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.cache.model.HistoryEntity
import com.gigaworks.tech.calculator.cache.model.toDomain
import com.gigaworks.tech.calculator.databinding.ActivityHistoryBinding
import com.gigaworks.tech.calculator.domain.HistoryAdapterItem
import com.gigaworks.tech.calculator.ui.history.adapter.HistoryAdapter
import com.gigaworks.tech.calculator.ui.history.viewmodel.HistoryViewModel
import com.gigaworks.tech.calculator.ui.view.SwipeDownLayout
import com.gigaworks.tech.calculator.util.DecimalSeparator
import com.google.android.material.color.MaterialColors

/**
 * Slides the calculator down with the finger to uncover the history lying underneath.
 *
 * What it uncovers is a non-interactive copy of the history screen. Once the calculator is out of
 * the way, [onOpened] starts the real screen without a transition, on top of an identical frame.
 */
class HistoryPullDown(
    private val calculator: View,
    private val lifecycleOwner: LifecycleOwner,
    private val historyViewModel: HistoryViewModel,
    private val onSwipeOpen: () -> Unit,
    private val onOpened: () -> Unit
) : SwipeDownLayout.OnSwipeDownListener {

    private val density = calculator.resources.displayMetrics.density
    private val openDistance =
        calculator.resources.getDimension(R.dimen.swipe_down_distance)
    private val scrim = Color.BLACK.toDrawable()
    private val preview by lazy { createPreview() }

    private var isPreviewShown = false
    private var settleAnimation: SpringAnimation? = null
    private var dragStartOffset = 0f
    private var history: List<HistoryEntity>? = null
    private var isPreviewStale = false
    private var boundDecimalSeparator: DecimalSeparator? = null

    init {
        // the calculator relied on the window background, which would let the preview show through
        calculator.setBackgroundColor(
            MaterialColors.getColor(calculator, android.R.attr.colorBackground)
        )
        // inflated ahead of time so the first drag does not drop frames
        Looper.myQueue().addIdleHandler {
            if (calculator.isAttachedToWindow) preview
            false
        }
    }

    fun open() = settle(isOpening = true, velocity = 0f)

    /** Puts the calculator back in place without animating. */
    fun reset() {
        if (!isPreviewShown) return
        isPreviewShown = false
        settleAnimation?.cancel()
        settleAnimation = null
        calculator.translationY = 0f
        calculator.elevation = 0f
        preview.root.isVisible = false
    }

    override fun onSwipeStart() {
        settleAnimation?.cancel()
        dragStartOffset = calculator.translationY
        showPreview()
    }

    override fun onSwipe(distance: Float) {
        moveCalculatorTo((dragStartOffset + distance).coerceIn(0f, calculator.height.toFloat()))
    }

    override fun onSwipeEnd(velocity: Float) {
        val isOpening = shouldOpenHistory(
            distance = calculator.translationY,
            velocity = velocity,
            openDistance = openDistance,
            flingVelocity = FLING_VELOCITY_DP * density
        )
        if (isOpening) onSwipeOpen()
        settle(isOpening, velocity)
    }

    override fun onSwipeCancel() = settle(isOpening = false, velocity = 0f)

    private fun settle(isOpening: Boolean, velocity: Float) {
        val height = calculator.height.toFloat()
        settleAnimation?.cancel()
        showPreview()
        settleAnimation = SpringAnimation(calculator, DynamicAnimation.TRANSLATION_Y).apply {
            spring = SpringForce(if (isOpening) height else 0f)
                .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY)
                .setStiffness(SETTLE_STIFFNESS)
            setMinValue(0f)
            setMaxValue(height)
            setStartVelocity(velocity)
            addUpdateListener { _, offset, _ -> updatePreview(offset) }
            addEndListener { _, isCancelled, _, _ ->
                if (isCancelled) return@addEndListener
                if (isOpening) {
                    moveCalculatorTo(height)
                    onOpened()
                } else {
                    reset()
                }
            }
            start()
        }
    }

    private fun moveCalculatorTo(offset: Float) {
        calculator.translationY = offset
        updatePreview(offset)
    }

    private fun updatePreview(offset: Float) {
        val covered = 1f - (offset / calculator.height.coerceAtLeast(1)).coerceIn(0f, 1f)
        preview.root.translationY = -covered * calculator.height * PARALLAX
        scrim.alpha = (covered * MAX_SCRIM_ALPHA).toInt()
    }

    private fun showPreview() {
        if (isPreviewShown) return
        isPreviewShown = true
        val insets = ViewCompat.getRootWindowInsets(calculator)
            ?.getInsets(WindowInsetsCompat.Type.systemBars())
        // mirrors HistoryActivity's setupEdgeToEdge() call
        preview.appBar.updatePadding(top = insets?.top ?: 0)
        preview.root.updatePadding(bottom = insets?.bottom ?: 0)
        preview.root.isVisible = true
        calculator.elevation = CALCULATOR_ELEVATION_DP * density
        updatePreview(calculator.translationY)
        bindHistory()
    }

    private fun createPreview(): ActivityHistoryBinding {
        val container = calculator.parent as ViewGroup
        val inflater = LayoutInflater.from(calculator.context)
        val binding = ActivityHistoryBinding.inflate(inflater, container, false)
        with(binding.root) {
            isVisible = false
            foreground = scrim
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            // shares view ids with the calculator, whose saved state it must not overwrite
            isSaveFromParentEnabled = false
        }
        binding.toolbar.inflateMenu(R.menu.history_menu)
        container.addView(binding.root, 0)
        historyViewModel.historyList.observe(lifecycleOwner) {
            history = it.orEmpty().take(PREVIEW_ROWS)
            isPreviewStale = true
            // otherwise left for the next drag, to keep this work out of the "=" animation
            if (isPreviewShown) bindHistory()
        }
        return binding
    }

    private fun bindHistory() {
        val rows = history ?: return
        val decimalSeparator = historyViewModel.getDecimalSeparator()
        if (!isPreviewStale && decimalSeparator == boundDecimalSeparator) return
        isPreviewStale = false
        boundDecimalSeparator = decimalSeparator
        preview.rv.isVisible = rows.isNotEmpty()
        preview.noHistory.isVisible = rows.isEmpty()
        preview.rv.swapAdapter(
            HistoryAdapter(
                historyViewModel.transformHistory(rows.map { it.toDomain() }, calculator.resources),
                decimalSeparator,
                object : HistoryAdapter.OnHistoryClickListener {
                    override fun onHistoryClick(history: HistoryAdapterItem) = Unit
                }
            ),
            true
        )
    }

    companion object {
        private const val SETTLE_STIFFNESS = 700f
        private const val FLING_VELOCITY_DP = 400f
        private const val PARALLAX = 0.08f
        private const val MAX_SCRIM_ALPHA = 48
        private const val CALCULATOR_ELEVATION_DP = 8f

        // more than fits on any screen; the real screen loads the whole list
        private const val PREVIEW_ROWS = 30
    }
}

/** A flick decides by its direction; a slow release decides by how far the drag got. */
internal fun shouldOpenHistory(
    distance: Float,
    velocity: Float,
    openDistance: Float,
    flingVelocity: Float
): Boolean = when {
    velocity >= flingVelocity -> true
    velocity <= -flingVelocity -> false
    else -> distance >= openDistance
}
