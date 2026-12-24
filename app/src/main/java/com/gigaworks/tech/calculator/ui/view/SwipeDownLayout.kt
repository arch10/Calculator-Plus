package com.gigaworks.tech.calculator.ui.view

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import androidx.constraintlayout.widget.ConstraintLayout
import kotlin.math.abs

/**
 * Reports a downward drag that starts anywhere inside it, including on top of its children.
 */
class SwipeDownLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ConstraintLayout(context, attrs) {

    interface OnSwipeDownListener {
        fun onSwipeStart()

        /** [distance] is in pixels since the drag started; negative once dragged back above it. */
        fun onSwipe(distance: Float)

        /** [velocity] is in pixels per second, positive when moving down. */
        fun onSwipeEnd(velocity: Float)

        fun onSwipeCancel()
    }

    private var listener: OnSwipeDownListener? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var velocityTracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var dragStartY = 0f
    private var isTracking = false
    private var isDragging = false

    fun setOnSwipeDownListener(listener: OnSwipeDownListener) {
        this.listener = listener
    }

    // The expression field fills most of the display and consumes touches, so the gesture has
    // to be intercepted. Taps, long presses and sideways drags still reach the field to move its cursor.
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        handle(ev)
        return isDragging
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        handle(event)
        return true
    }

    private fun handle(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                isTracking = true
                isDragging = false
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain()
                trackVelocity(event)
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isTracking) return
                trackVelocity(event)
                if (!isDragging) detectDrag(event)
                if (isDragging) listener?.onSwipe(event.rawY - dragStartY)
            }

            // a second finger makes the position ambiguous, so settle from where the drag is
            MotionEvent.ACTION_POINTER_DOWN -> finish { listener?.onSwipeEnd(0f) }
            MotionEvent.ACTION_UP -> finish { listener?.onSwipeEnd(currentVelocity(event)) }
            MotionEvent.ACTION_CANCEL -> finish { listener?.onSwipeCancel() }
        }
    }

    private fun detectDrag(event: MotionEvent) {
        val dx = abs(event.rawX - downX)
        val dy = event.rawY - downY
        if (dx > touchSlop && dx >= dy) {
            isTracking = false
        } else if (dy > touchSlop) {
            isDragging = true
            // measured from the edge of the slop so the drag does not begin with a jump
            dragStartY = downY + touchSlop
            listener?.onSwipeStart()
        }
    }

    private fun finish(notify: () -> Unit) {
        if (isDragging) notify()
        isTracking = false
        isDragging = false
        velocityTracker?.recycle()
        velocityTracker = null
    }

    private fun currentVelocity(event: MotionEvent): Float {
        val tracker = velocityTracker ?: return 0f
        trackVelocity(event)
        tracker.computeCurrentVelocity(1000)
        return tracker.yVelocity
    }

    // This view moves with the finger, so view-relative coordinates barely change during a drag.
    private fun trackVelocity(event: MotionEvent) {
        val screenEvent = MotionEvent.obtain(event)
        screenEvent.offsetLocation(event.rawX - event.x, event.rawY - event.y)
        velocityTracker?.addMovement(screenEvent)
        screenEvent.recycle()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        velocityTracker?.recycle()
        velocityTracker = null
    }
}
