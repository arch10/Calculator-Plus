package com.gigaworks.tech.calculator.ui.main

import android.os.Bundle
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.commitNow
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.ui.history.HistoryFragment
import com.gigaworks.tech.calculator.ui.view.SwipeDetector

/**
 * Keeps the history right above the calculator and slides both as one sheet: down with a finger
 * on the calculator's display to open the history, and back up from the end of the history.
 *
 * Has to be created in onCreate(), after the content view is set.
 */
class HistoryPullDown(
    private val activity: AppCompatActivity,
    private val calculator: View,
    private val onSwipeOpen: () -> Unit,
    private val onSwipeClose: () -> Unit,
    private val onSelected: (String) -> Unit
) : HistoryFragment.Host, DefaultLifecycleObserver {

    /** Where the sheet rests, or is about to come to rest. */
    var isOpen = false
        private set

    /** Reports the drags that open the history; this object itself takes the ones closing it. */
    val openingSwipeListener = object : SwipeDetector.OnSwipeListener {
        override fun onSwipeStart() = startDrag()
        override fun onSwipe(distance: Float) = drag(distance)
        override fun onSwipeCancel() = settle(isOpening = false, velocity = 0f)

        override fun onSwipeEnd(velocity: Float) {
            val isOpening = isSwipeCompleted(calculator.translationY, velocity)
            if (isOpening) onSwipeOpen()
            settle(isOpening, velocity)
        }
    }

    private val density = calculator.resources.displayMetrics.density
    private val settleDistance = calculator.resources.getDimension(R.dimen.swipe_settle_distance)
    private val fragmentManager = activity.supportFragmentManager
    private val container = FragmentContainerView(activity).apply {
        id = R.id.historyContainer
        isVisible = false
    }
    private val fragment: HistoryFragment?
        get() = fragmentManager.findFragmentById(container.id) as? HistoryFragment

    private var settleAnimation: SpringAnimation? = null
    private var dragStartOffset = 0f
    private var focusedView: View? = null

    init {
        (calculator.parent as ViewGroup).addView(container, 0)
        fragment?.host = this

        val savedState = activity.savedStateRegistry
        isOpen = savedState.consumeRestoredStateForKey(STATE_KEY)?.getBoolean(STATE_OPEN) == true
        savedState.registerSavedStateProvider(STATE_KEY) {
            Bundle().apply { putBoolean(STATE_OPEN, isOpen) }
        }
        if (isOpen) {
            hideCalculator()
            container.isVisible = true
        }

        activity.lifecycle.addObserver(this)
        // inflated ahead of time so the first drag does not drop frames
        Looper.myQueue().addIdleHandler {
            if (calculator.isAttachedToWindow) ensureFragment()
            false
        }
    }

    fun open() = settle(isOpening = true, velocity = 0f)

    fun close() = settle(isOpening = false, velocity = 0f)

    override fun onStart(owner: LifecycleOwner) {
        if (isOpen) {
            fragment?.onShown()
            fragment?.onOpened()
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        if (!container.isVisible) return
        settleAnimation?.cancel()
        onSettled()
    }

    override fun onHistorySelected(expression: String) {
        onSelected(expression)
        close()
    }

    override fun onCloseHistory() = close()

    override fun onSwipeStart() = startDrag()

    override fun onSwipe(distance: Float) = drag(distance)

    override fun onSwipeCancel() = settle(isOpening = true, velocity = 0f)

    override fun onSwipeEnd(velocity: Float) {
        val isClosing = isSwipeCompleted(calculator.height - calculator.translationY, -velocity)
        if (isClosing) onSwipeClose()
        settle(isOpening = !isClosing, velocity)
    }

    private fun startDrag() {
        startMoving()
        dragStartOffset = calculator.translationY
    }

    private fun drag(distance: Float) {
        moveTo((dragStartOffset + distance).coerceIn(0f, calculator.height.toFloat()))
    }

    private fun isSwipeCompleted(distance: Float, velocity: Float) = isSwipeCompleted(
        distance = distance,
        velocity = velocity,
        minDistance = settleDistance,
        flingVelocity = FLING_VELOCITY_DP * density
    )

    private fun settle(isOpening: Boolean, velocity: Float) {
        // nothing to animate, and nothing that may be created any more
        if (!isOpening && !container.isVisible || fragmentManager.isStateSaved) return
        startMoving()
        isOpen = isOpening
        val height = calculator.height.toFloat()
        settleAnimation = SpringAnimation(calculator, DynamicAnimation.TRANSLATION_Y).apply {
            spring = SpringForce(if (isOpening) height else 0f)
                .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY)
                .setStiffness(SETTLE_STIFFNESS)
            setMinValue(0f)
            setMaxValue(height)
            setStartVelocity(velocity)
            addUpdateListener { _, offset, _ -> moveTo(offset) }
            addEndListener { _, isCancelled, _, _ -> if (!isCancelled) onSettled() }
            start()
        }
    }

    private fun startMoving() {
        settleAnimation?.cancel()
        settleAnimation = null
        if (!container.isVisible) {
            ensureFragment()
            container.isVisible = true
            fragment?.onShown()
        }
        if (calculator.isInvisible) {
            calculator.isInvisible = false
            focusedView?.requestFocus()
            // its height may have changed since, or it was never moved after a rotation
            moveTo(calculator.height.toFloat())
        } else {
            moveTo(calculator.translationY)
        }
    }

    private fun moveTo(offset: Float) {
        calculator.translationY = offset
        container.translationY = offset - calculator.height
    }

    private fun onSettled() {
        settleAnimation = null
        if (isOpen) {
            moveTo(calculator.height.toFloat())
            hideCalculator()
            fragment?.onOpened()
        } else {
            moveTo(0f)
            container.isVisible = false
            fragment?.onClosed()
        }
    }

    // keeps focus and screen readers off the calculator while it is out of sight
    private fun hideCalculator() {
        if (calculator.isInvisible) return
        focusedView = calculator.findFocus()
        calculator.isInvisible = true
    }

    private fun ensureFragment() {
        if (fragment != null || fragmentManager.isStateSaved || fragmentManager.isDestroyed) return
        val history = HistoryFragment().also { it.host = this }
        fragmentManager.commitNow { add(container.id, history) }
    }

    companion object {
        private const val SETTLE_STIFFNESS = 700f
        private const val FLING_VELOCITY_DP = 400f
        private const val STATE_KEY = "history_pull_down"
        private const val STATE_OPEN = "is_open"
    }
}

/**
 * A flick decides by its direction; a slow release decides by how far the drag got. Both values
 * are positive in the direction of the swipe.
 */
internal fun isSwipeCompleted(
    distance: Float,
    velocity: Float,
    minDistance: Float,
    flingVelocity: Float
): Boolean = when {
    velocity >= flingVelocity -> true
    velocity <= -flingVelocity -> false
    else -> distance >= minDistance
}
