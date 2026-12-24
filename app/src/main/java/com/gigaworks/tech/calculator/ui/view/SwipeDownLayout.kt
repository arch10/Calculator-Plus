package com.gigaworks.tech.calculator.ui.view

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.constraintlayout.widget.ConstraintLayout
import com.gigaworks.tech.calculator.R
import kotlin.math.abs

/**
 * Reports a downward swipe that starts anywhere inside it, including on top of its children.
 */
class SwipeDownLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ConstraintLayout(context, attrs) {

    private var onSwipeDown: (() -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val triggerDistance = resources.getDimensionPixelSize(R.dimen.swipe_down_distance)
    private var downX = 0f
    private var downY = 0f
    private var isTracking = false

    fun setOnSwipeDownListener(listener: () -> Unit) {
        onSwipeDown = listener
    }

    // The expression field fills most of the display and consumes touches, so the gesture has
    // to be intercepted. Taps, long presses and horizontal scrolling still reach the field.
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> startTracking(ev)
            MotionEvent.ACTION_POINTER_DOWN -> isTracking = false
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - downX)
                val dy = ev.y - downY
                if (dx > touchSlop && dx >= dy) {
                    isTracking = false
                }
                return isTracking && dy > touchSlop
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> startTracking(event)
            MotionEvent.ACTION_POINTER_DOWN -> isTracking = false
            // UP as well: a fast flick can end right after the MOVE that was intercepted
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                val dy = event.y - downY
                if (isTracking && dy >= triggerDistance && dy > abs(event.x - downX)) {
                    isTracking = false
                    onSwipeDown?.invoke()
                }
            }
        }
        return true
    }

    private fun startTracking(event: MotionEvent) {
        downX = event.x
        downY = event.y
        isTracking = true
    }
}
