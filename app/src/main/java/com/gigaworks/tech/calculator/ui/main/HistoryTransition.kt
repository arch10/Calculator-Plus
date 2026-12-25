package com.gigaworks.tech.calculator.ui.main

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.ActivityMainBinding
import com.gigaworks.tech.calculator.ui.history.SharedHistoryRow
import com.google.android.material.color.MaterialColors
import com.google.android.material.math.MathUtils.lerp

/**
 * Turns the display into a row of the history while the history slides in above it, and the pads
 * slide out below.
 *
 * The real display is what moves; the row it turns into stays hidden until [revealRow]. Without a
 * row to turn into, the calculator slides out as it is.
 */
internal class HistoryTransition(
    private val binding: ActivityMainBinding,
    private val history: ViewGroup
) {

    /** Whether the views are away from the places their layout gave them. */
    var isActive = false
        private set

    private val calculator = binding.root
    private val display = binding.resultPad.root
    private val expression = binding.resultPad.expression
    private val result = binding.resultPad.result
    private val pads: List<View>
    private val panel = PanelDrawable(
        MaterialColors.getColor(calculator, com.google.android.material.R.attr.colorSurfaceContainer)
    )
    private val displayRadius =
        calculator.resources.getDimension(R.dimen.display_corner_radius)

    private var hiddenCard: View? = null
    private var hiddenHandle: View? = null

    private val cardBounds = Rect()
    private val viewBounds = Rect()

    init {
        val displayViews = setOf(
            binding.appBar,
            display,
            binding.historyHandle,
            binding.scientificToggle,
            binding.clearView
        )
        calculator.background = panel
        pads = calculator.children.filter { it !in displayViews }.toList()
    }

    /** How far a finger has to move for the whole transition. */
    fun dragDistance(row: SharedHistoryRow?): Float {
        val height = calculator.height.toFloat()
        if (row == null) return height
        boundsOf(row.card, cardBounds)
        return cardBounds.top.toFloat().coerceAtLeast(height / 2)
    }

    fun begin() {
        if (isActive) return
        isActive = true
        expression.isCursorVisible = false
        // The panel takes over from the backgrounds of the two views the display consists of.
        binding.appBar.background?.mutate()?.alpha = 0
        display.background?.mutate()?.alpha = 0
    }

    /** [progress] goes from 0, the calculator, to 1, the history. */
    fun update(progress: Float, row: SharedHistoryRow?, handle: View?) {
        if (!isActive) return
        hideCounterparts(row, handle)
        if (row == null) slideOut(progress) else morph(progress, row, handle)
    }

    private fun slideOut(progress: Float) {
        val height = calculator.height
        val offset = progress * height
        history.translationY = offset - height
        history.alpha = 1f
        panel.set(
            0f, offset, calculator.width.toFloat(), display.bottom + offset,
            topRadius = 0f, bottomRadius = displayRadius, texts = emptyList()
        )
        calculator.children.forEach {
            it.translationX = 0f
            it.translationY = offset
            it.alpha = 1f
        }
        expression.alpha = 1f
        result.alpha = 1f
    }

    private fun morph(progress: Float, row: SharedHistoryRow, handle: View?) {
        boundsOf(row.card, cardBounds)
        val fadeOut = (1f - progress / FADE_OUT_END).coerceIn(0f, 1f)
        val top = lerp(0f, cardBounds.top.toFloat(), progress)
        val bottom = lerp(display.bottom.toFloat(), cardBounds.bottom.toFloat(), progress)

        history.translationY = top - cardBounds.top
        // The rows below a picked one would otherwise show up between the keys.
        history.alpha =
            if (row.isPicked) ((progress - FADE_OUT_END) / (1f - FADE_OUT_END)).coerceIn(0f, 1f) else 1f

        val corners = row.card.shapeAppearanceModel
        val corneredArea = RectF(cardBounds)
        panel.set(
            lerp(0f, cardBounds.left.toFloat(), progress),
            top,
            lerp(calculator.width.toFloat(), cardBounds.right.toFloat(), progress),
            bottom,
            topRadius = lerp(0f, corners.topLeftCornerSize.getCornerSize(corneredArea), progress),
            bottomRadius = lerp(
                displayRadius,
                corners.bottomLeftCornerSize.getCornerSize(corneredArea),
                progress
            ),
            texts = listOfNotNull(
                morph(expression, row.expression, progress),
                row.result?.let { morph(result, it, progress) }
            )
        )

        binding.appBar.translationY = top
        binding.appBar.alpha = fadeOut
        display.translationY = bottom - display.bottom
        // the panel draws the texts that move
        expression.alpha = 0f
        result.alpha = if (row.result == null) fadeOut else 0f
        binding.scientificToggle?.let {
            it.translationY = display.translationY
            it.alpha = fadeOut
        }
        binding.historyHandle.let {
            it.translationY = if (handle == null) display.translationY else {
                boundsOf(handle, viewBounds)
                progress * (viewBounds.top - it.top)
            }
        }
        val padsOffset = progress * (calculator.height - display.bottom)
        pads.forEach { it.translationY = padsOffset }
    }

    private fun morph(view: TextView, target: TextView, progress: Float): MorphingText? {
        boundsOf(target, viewBounds)
        val to = TextPlace.of(target, viewBounds) ?: return null
        if (!view.isVisible) {
            // small displays have no room for the result, so it only fades in
            val offset = (display.bottom - cardBounds.bottom).toFloat()
            return MorphingText(to.copy(text = "", baseline = to.baseline + offset), to, progress)
        }
        boundsOf(view, viewBounds, calculator)
        return TextPlace.of(view, viewBounds)?.let { MorphingText(it, to, progress) }
    }

    /** Shows the row under the display that turned into it, so that the display can go. */
    fun revealRow() {
        hiddenCard?.alpha = 1f
        hiddenCard = null
        hiddenHandle?.alpha = 1f
        hiddenHandle = null
    }

    /** Puts everything back where the layout wants it. */
    fun reset() {
        if (!isActive) return
        isActive = false
        revealRow()
        history.translationY = 0f
        history.alpha = 1f
        calculator.children.forEach {
            it.translationX = 0f
            it.translationY = 0f
            it.alpha = 1f
        }
        expression.alpha = 1f
        result.alpha = 1f
        expression.isCursorVisible = true
        binding.appBar.background?.alpha = 255
        display.background?.alpha = 255
        panel.clear()
    }

    private fun hideCounterparts(row: SharedHistoryRow?, handle: View?) {
        if (hiddenCard !== row?.card) hiddenCard?.alpha = 1f
        hiddenCard = row?.card?.also { it.alpha = 0f }
        val coveredHandle = handle.takeIf { row != null }
        if (hiddenHandle !== coveredHandle) hiddenHandle?.alpha = 1f
        hiddenHandle = coveredHandle?.also { it.alpha = 0f }
    }

    // Where the layout put the view; translations do not count.
    private fun boundsOf(view: View, bounds: Rect, parent: ViewGroup = history) {
        bounds.set(0, 0, view.width, view.height)
        // Taken off again below: a single line that is aligned to its end is scrolled very far.
        bounds.offset(view.scrollX, view.scrollY)
        parent.offsetDescendantRectToMyCoords(view, bounds)
    }

    private class PanelDrawable(color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = color }
        private val rect = RectF()
        private val path = Path()
        private var topRadius = 0f
        private var bottomRadius = 0f
        private var texts = emptyList<MorphingText>()

        fun set(
            left: Float, top: Float, right: Float, bottom: Float,
            topRadius: Float, bottomRadius: Float, texts: List<MorphingText>
        ) {
            val isSame = rect.left == left && rect.top == top && rect.right == right &&
                    rect.bottom == bottom && this.topRadius == topRadius &&
                    this.bottomRadius == bottomRadius && this.texts == texts
            if (isSame) return
            rect.set(left, top, right, bottom)
            this.topRadius = topRadius
            this.bottomRadius = bottomRadius
            this.texts = texts
            path.rewind()
            path.addRoundRect(
                rect,
                floatArrayOf(
                    topRadius, topRadius, topRadius, topRadius,
                    bottomRadius, bottomRadius, bottomRadius, bottomRadius
                ),
                Path.Direction.CW
            )
            invalidateSelf()
        }

        fun clear() {
            rect.setEmpty()
            texts = emptyList()
            path.rewind()
            invalidateSelf()
        }

        override fun draw(canvas: Canvas) {
            canvas.drawPath(path, paint)
            texts.forEach { it.draw(canvas, rect) }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    companion object {
        private const val FADE_OUT_END = 0.25f
    }
}
