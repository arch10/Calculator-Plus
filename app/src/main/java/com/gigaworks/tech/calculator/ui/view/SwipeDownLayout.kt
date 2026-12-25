package com.gigaworks.tech.calculator.ui.view

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.constraintlayout.widget.ConstraintLayout

/**
 * Reports a downward drag that starts anywhere inside it, including on top of its children.
 */
class SwipeDownLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ConstraintLayout(context, attrs) {

    private val detector = SwipeDetector(context, SwipeDetector.Direction.DOWN)

    fun setOnSwipeListener(listener: SwipeDetector.OnSwipeListener) {
        detector.listener = listener
    }

    // The expression field fills most of the display and consumes touches, so the gesture has
    // to be intercepted. Taps, long presses and sideways drags still reach the field to move its cursor.
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        detector.handle(ev)
        return detector.isDragging
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        detector.handle(event)
        return true
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        detector.release()
    }
}
