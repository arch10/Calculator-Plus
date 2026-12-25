package com.gigaworks.tech.calculator.ui.view

import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import kotlin.math.abs

/**
 * Recognises a vertical drag for a view group that has to take it over from its children.
 *
 * [canStart] is asked once per gesture, when the drag would begin, with that gesture's start
 * position relative to the view group.
 */
class SwipeDetector(
    context: Context,
    private val direction: Direction,
    private val canStart: (x: Float, y: Float) -> Boolean = { _, _ -> true }
) {

    enum class Direction(val sign: Int) { UP(-1), DOWN(1) }

    interface OnSwipeListener {
        fun onSwipeStart()

        /** [distance] is in pixels since the drag started, positive below that point. */
        fun onSwipe(distance: Float)

        /** [velocity] is in pixels per second, positive when moving down. */
        fun onSwipeEnd(velocity: Float)

        fun onSwipeCancel()
    }

    var listener: OnSwipeListener? = null

    var isDragging = false
        private set

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var velocityTracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var downRawX = 0f
    private var downRawY = 0f
    private var dragStartY = 0f
    private var isTracking = false

    fun handle(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downRawX = event.rawX
                downRawY = event.rawY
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

    fun release() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    private fun detectDrag(event: MotionEvent) {
        val dx = abs(event.rawX - downRawX)
        val dy = (event.rawY - downRawY) * direction.sign
        if (dx > touchSlop && dx >= dy) {
            isTracking = false
        } else if (dy > touchSlop) {
            if (!canStart(downX, downY)) {
                isTracking = false
                return
            }
            isDragging = true
            // measured from the edge of the slop so the drag does not begin with a jump
            dragStartY = downRawY + touchSlop * direction.sign
            listener?.onSwipeStart()
        }
    }

    private fun finish(notify: () -> Unit) {
        if (isDragging) notify()
        isTracking = false
        isDragging = false
        release()
    }

    private fun currentVelocity(event: MotionEvent): Float {
        val tracker = velocityTracker ?: return 0f
        trackVelocity(event)
        tracker.computeCurrentVelocity(1000)
        return tracker.yVelocity
    }

    // The view moves with the finger, so view-relative coordinates barely change during a drag.
    private fun trackVelocity(event: MotionEvent) {
        val screenEvent = MotionEvent.obtain(event)
        screenEvent.offsetLocation(event.rawX - event.x, event.rawY - event.y)
        velocityTracker?.addMovement(screenEvent)
        screenEvent.recycle()
    }
}
