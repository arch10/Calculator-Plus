package com.gigaworks.tech.calculator.ui.main

import android.os.Bundle
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.commitNow
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.ActivityMainBinding
import com.gigaworks.tech.calculator.ui.history.CurrentCalculation
import com.gigaworks.tech.calculator.ui.history.HistoryFragment
import com.gigaworks.tech.calculator.ui.view.SwipeDetector

/**
 * Opens the history by dragging the calculator's display down, and closes it by dragging back up
 * from the end of the history. [HistoryTransition] decides what that looks like.
 *
 * Has to be created in onCreate(), after the content view is set.
 */
class HistoryPullDown(
    private val activity: AppCompatActivity,
    private val binding: ActivityMainBinding,
    private val currentCalculation: () -> CurrentCalculation,
    private val onBeforeOpen: () -> Unit,
    private val onSwipeOpen: () -> Unit,
    private val onSwipeClose: () -> Unit,
    private val onSelected: (String) -> Unit
) : HistoryFragment.Host, DefaultLifecycleObserver {

    /** Whether the history is open, or about to be. */
    var isOpen = false
        private set

    /** Whether any part of the history is on screen. */
    val isShowing: Boolean
        get() = container.isVisible

    /** Reports the drags that open the history; this object itself takes the ones closing it. */
    val openingSwipeListener = object : SwipeDetector.OnSwipeListener {
        override fun onSwipeStart() = startDrag()
        override fun onSwipe(distance: Float) = drag(distance)
        override fun onSwipeCancel() = settle(isOpening = false, velocity = 0f)

        override fun onSwipeEnd(velocity: Float) {
            val isOpening = isSwipeCompleted(progress * dragDistance, velocity)
            if (isOpening) onSwipeOpen()
            settle(isOpening, velocity)
        }
    }

    private val calculator = binding.root
    private val density = calculator.resources.displayMetrics.density
    private val settleDistance = calculator.resources.getDimension(R.dimen.swipe_settle_distance)
    private val fragmentManager = activity.supportFragmentManager
    private val container = FragmentContainerView(activity).apply {
        id = R.id.historyContainer
        isVisible = false
    }
    private val fragment: HistoryFragment?
        get() = fragmentManager.findFragmentById(container.id) as? HistoryFragment

    private val transition = HistoryTransition(binding, container)

    private var settleAnimation: SpringAnimation? = null

    /** From 0, the calculator, to 1, the history. */
    private var progress = 0f
    private var dragStartProgress = 0f
    private val dragDistance: Float
        get() = transition.dragDistance(fragment?.findSharedRow()).coerceAtLeast(1f)
    private var focusedView: View? = null

    /** Whether the row is showing again under the display, which is about to disappear. */
    private var isRowRevealed = false

    init {
        (calculator.parent as ViewGroup).addView(container, 0)
        fragment?.host = this

        val savedState = activity.savedStateRegistry
        isOpen = savedState.consumeRestoredStateForKey(STATE_KEY)?.getBoolean(STATE_OPEN) == true
        savedState.registerSavedStateProvider(STATE_KEY) {
            Bundle().apply { putBoolean(STATE_OPEN, isOpen) }
        }
        if (isOpen) {
            progress = 1f
            hideCalculator()
            container.isVisible = true
        }
        // The rows are only laid out after the drag that shows them has started.
        calculator.viewTreeObserver.addOnPreDrawListener {
            if (transition.isActive && !isRowRevealed) applyProgress()
            true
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

    /** Ends the search before it closes the history. */
    fun goBack() {
        if (fragment?.endSearch() != true) close()
    }

    override fun onStart(owner: LifecycleOwner) {
        if (!isOpen) return
        fragment?.onShown()
        fragment?.onOpened()
        // the activity only restores the display after this
        calculator.post { fragment?.setCurrentCalculation(currentCalculation()) }
    }

    override fun onStop(owner: LifecycleOwner) {
        if (!container.isVisible) return
        settleAnimation?.cancel()
        calculator.animate().cancel()
        onSettled(isFading = false)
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
        val isClosing = isSwipeCompleted((1f - progress) * dragDistance, -velocity)
        if (isClosing) onSwipeClose()
        settle(isOpening = !isClosing, velocity)
    }

    private fun startDrag() {
        startMoving()
        dragStartProgress = progress
    }

    private fun drag(distance: Float) {
        moveTo(dragStartProgress + distance / dragDistance)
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
        val distance = dragDistance
        settleAnimation = SpringAnimation(FloatValueHolder(progress)).apply {
            spring = SpringForce(if (isOpening) 1f else 0f)
                .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY)
                .setStiffness(SETTLE_STIFFNESS)
            minimumVisibleChange = 1f / distance
            setMinValue(0f)
            setMaxValue(1f)
            setStartVelocity(velocity / distance)
            addUpdateListener { _, value, _ -> moveTo(value) }
            addEndListener { _, isCancelled, _, _ -> if (!isCancelled) onSettled(isFading = true) }
            start()
        }
    }

    private fun startMoving() {
        fragment?.hideKeyboard()
        settleAnimation?.cancel()
        settleAnimation = null
        calculator.animate().cancel()
        calculator.alpha = 1f
        isRowRevealed = false
        if (!container.isVisible) {
            onBeforeOpen()
            ensureFragment()
            container.isVisible = true
            fragment?.setCurrentCalculation(currentCalculation())
            fragment?.onShown()
        }
        if (calculator.isInvisible) {
            calculator.isInvisible = false
            focusedView?.requestFocus()
        }
        transition.begin()
        applyProgress()
    }

    private fun moveTo(progress: Float) {
        this.progress = progress.coerceIn(0f, 1f)
        applyProgress()
    }

    private fun applyProgress() {
        transition.update(progress, fragment?.findSharedRow(), fragment?.handle)
    }

    private fun onSettled(isFading: Boolean) {
        settleAnimation = null
        if (isOpen) {
            moveTo(1f)
            isRowRevealed = true
            transition.revealRow()
            if (isFading) {
                // evens out what differs between the display and the row, like where long texts end
                calculator.animate().alpha(0f).setDuration(REVEAL_DURATION_MS)
                    .withEndAction(::onOpened)
            } else {
                onOpened()
            }
        } else {
            moveTo(0f)
            transition.reset()
            container.isVisible = false
            fragment?.onClosed()
        }
    }

    private fun onOpened() {
        hideCalculator()
        fragment?.onOpened()
        fragment?.setCurrentCalculation(currentCalculation())
    }

    // keeps focus and screen readers off the calculator while it is out of sight
    private fun hideCalculator() {
        if (!calculator.isInvisible) {
            focusedView = calculator.findFocus()
            calculator.isInvisible = true
        }
        calculator.alpha = 1f
        transition.reset()
    }

    private fun ensureFragment() {
        if (fragment != null || fragmentManager.isStateSaved || fragmentManager.isDestroyed) return
        val history = HistoryFragment().also { it.host = this }
        fragmentManager.commitNow { add(container.id, history) }
    }

    companion object {
        private const val SETTLE_STIFFNESS = 500f
        private const val REVEAL_DURATION_MS = 120L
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
