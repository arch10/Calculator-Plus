package com.gigaworks.tech.calculator.ui.settings

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

/** A circle split into the equals, operator and function key colors, ringed when selected. */
internal class AccentSwatchDrawable(
    private val palette: AccentPalette,
    private val density: Float
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val circle = RectF()
    private var selected = false

    override fun draw(canvas: Canvas) {
        val radius = minOf(bounds.width(), bounds.height()) / 2f
        val x = bounds.exactCenterX()
        val y = bounds.exactCenterY()
        val inner = radius - RING_SPACE * density
        circle.set(x - inner, y - inner, x + inner, y + inner)

        paint.style = Paint.Style.FILL
        canvas.drawSlice(180f, 180f, palette.primary)
        canvas.drawSlice(90f, 90f, palette.primaryContainer)
        canvas.drawSlice(0f, 90f, palette.secondaryContainer)

        if (selected) {
            paint.color = palette.primary
            canvas.drawCircle(x, y, CHECK_RADIUS * density, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = RING_WIDTH * density
            canvas.drawCircle(x, y, radius - paint.strokeWidth / 2, paint)
        }
    }

    private fun Canvas.drawSlice(start: Float, sweep: Float, color: Int) {
        paint.color = color
        drawArc(circle, start, sweep, true, paint)
    }

    override fun isStateful() = true

    override fun onStateChange(state: IntArray): Boolean {
        val isSelected = android.R.attr.state_selected in state
        if (isSelected == selected) return false
        selected = isSelected
        invalidateSelf()
        return true
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    private companion object {
        const val RING_WIDTH = 2.5f
        const val RING_SPACE = 5f
        const val CHECK_RADIUS = 13f
    }
}
