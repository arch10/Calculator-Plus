package com.gigaworks.tech.calculator.ui.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible

/**
 * Reports an upward drag that starts anywhere inside it, except where it would scroll
 * [scrollingView] further down.
 */
class SwipeUpLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    var scrollingView: View? = null

    private val detector = SwipeDetector(context, SwipeDetector.Direction.UP) { x, y ->
        !canScrollDownAt(x.toInt(), y.toInt())
    }
    private val scrollingArea = Rect()

    fun setOnSwipeListener(listener: SwipeDetector.OnSwipeListener) {
        detector.listener = listener
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        detector.handle(ev)
        return detector.isDragging
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        detector.handle(event)
        return true
    }

    private fun canScrollDownAt(x: Int, y: Int): Boolean {
        val view = scrollingView?.takeIf { it.isVisible } ?: return false
        view.getDrawingRect(scrollingArea)
        offsetDescendantRectToMyCoords(view, scrollingArea)
        return scrollingArea.contains(x, y) && view.canScrollVertically(1)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        detector.release()
    }
}
