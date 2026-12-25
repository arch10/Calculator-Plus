package com.gigaworks.tech.calculator.ui.main

import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.RectF
import android.text.Layout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import com.google.android.material.math.MathUtils.lerp
import kotlin.math.roundToInt

/** The last line of a text on screen. Texts are aligned to the right end of its baseline. */
internal data class TextPlace(
    val layout: Layout,
    val text: String,
    val line: Int,
    val endX: Float,
    val baseline: Float,
    val left: Float,
    val right: Float,
    val textSize: Float,
    val letterSpacing: Float,
    @param:ColorInt val color: Int
) {
    companion object {
        /** [bounds] is where [view] is. There is no place before the view is laid out. */
        fun of(view: TextView, bounds: Rect): TextPlace? {
            val layout = view.layout ?: return null
            val line = layout.lineCount.coerceAtMost(view.maxLines.coerceAtLeast(1)) - 1
            val left = bounds.left + view.totalPaddingLeft
            val top = bounds.top + view.totalPaddingTop
            return TextPlace(
                layout = layout,
                text = view.text.toString(),
                line = line,
                endX = left - view.scrollX + layout.getLineRight(line),
                baseline = (top - view.scrollY + layout.getLineBaseline(line)).toFloat(),
                left = left.toFloat(),
                right = (bounds.right - view.totalPaddingRight).toFloat(),
                textSize = view.textSize,
                letterSpacing = view.letterSpacing,
                color = view.currentTextColor
            )
        }
    }
}

/**
 * A text of the display on its way to becoming a text of the history.
 *
 * A long text is a single line in the display, cut off at its start, while the history wraps it.
 * So every line of the history is lifted out of the display's one and then slides to its end. Only
 * what is not visible in both places fades. The layouts are drawn instead of the views, because a
 * view never draws the part of its text it has scrolled away.
 */
internal data class MorphingText(
    val from: TextPlace,
    val to: TextPlace,
    val progress: Float
) {
    private val textSize = lerp(from.textSize, to.textSize, progress)
    // the end of a scrolled display comes into view early enough to still wrap on screen
    private val endX = lerp(from.right, to.endX, progress) +
            (from.endX - from.right) * (1f - phase(0f, 0.4f))
    private val baseline = lerp(from.baseline, to.baseline, progress)
    private val color = ColorUtils.blendARGB(from.color, to.color, progress)
    private val fadeOut = 1f - phase(0.2f, 0.55f)
    private val fadeIn = phase(0.45f, 0.8f)
    private val lift = phase(0.1f, 0.5f)
    private val slide = phase(0.4f, 0.9f)
    private var stretch = 1f

    fun draw(canvas: Canvas, area: RectF) {
        // Both layouts measure with their paint while drawing, so this keeps them equally wide.
        val letterSpacing = lerp(from.letterSpacing, to.letterSpacing, progress)
        from.layout.paint.letterSpacing = letterSpacing
        to.layout.paint.letterSpacing = letterSpacing
        val clip = RectF(
            lerp(from.left, to.left, progress).coerceAtLeast(area.left),
            area.top,
            lerp(from.right, to.right, progress).coerceAtMost(area.right),
            area.bottom
        )
        if (from.text == to.text) {
            stretch = lerp(1f, widthRatio(), progress)
            for (line in 0..to.line) drawLine(canvas, clip, line)
        } else {
            if (from.text.isNotEmpty()) drawPart(canvas, clip, from, fadeOut)
            drawPart(canvas, clip, to, fadeIn)
        }
        from.layout.paint.letterSpacing = from.letterSpacing
        to.layout.paint.letterSpacing = to.letterSpacing
    }

    private fun drawLine(canvas: Canvas, clip: RectF, line: Int) {
        val layout = to.layout
        val length = from.text.length
        val lineStart = layout.getLineStart(line)
        val ellipsisStart = lineStart + layout.getEllipsisStart(line)
        val hidden = layout.getEllipsisCount(line)
        val offsetY = lift * yOf(line)
        // the display is not high enough yet for many lines
        val alpha = ((baseline + offsetY - clip.top) / -topOf(line)).coerceIn(0f, 1f)
        val isStartHidden = hidden > 0 && ellipsisStart == lineStart
        val isEndHidden = hidden > 0 && !isStartHidden
        val start = if (isStartHidden) lineStart + hidden else lineStart
        val end = when {
            isEndHidden -> ellipsisStart
            line == to.line -> length
            else -> layout.getLineEnd(line)
        }

        val x = xOf(from, end)
        val endOfLine =
            if (isEndHidden) layout.getPrimaryHorizontal(end) else layout.getLineRight(line)
        val finalX = endX + (endOfLine - layout.getLineRight(to.line)) * scaleOf(to)
        // what is far out of sight only has to come from the edge
        val lineX = lerp(x.coerceAtLeast(clip.left), finalX, slide)

        if (isStartHidden) {
            drawPart(canvas, clip, from, fadeOut, right = xOf(from, start))
            drawPart(canvas, clip, to, fadeIn, right = xOf(to, start))
        } else if (isEndHidden) {
            drawPart(canvas, clip, from, fadeOut, left = x)
            drawPart(
                canvas, clip, to, fadeIn,
                left = finalX, top = baseline + topOf(line), offsetX = lineX - finalX
            )
        }
        drawPart(
            canvas, clip, from, alpha,
            left = if (start == 0) Float.NEGATIVE_INFINITY else xOf(from, start),
            right = if (end == length) Float.POSITIVE_INFINITY else x,
            offsetX = lineX - x,
            offsetY = offsetY
        )
    }

    /** Draws what is between [left] and [right] and below [top], moved by the offsets. */
    private fun drawPart(
        canvas: Canvas,
        clip: RectF,
        place: TextPlace,
        alpha: Float,
        left: Float = Float.NEGATIVE_INFINITY,
        top: Float = clip.top,
        right: Float = Float.POSITIVE_INFINITY,
        offsetX: Float = 0f,
        offsetY: Float = 0f
    ) {
        val clipLeft = (left + offsetX).coerceAtLeast(clip.left)
        val clipRight = (right + offsetX).coerceAtMost(clip.right)
        val clipTop = top.coerceAtLeast(clip.top)
        if (alpha == 0f || clipLeft >= clipRight || clipTop >= clip.bottom) return
        val scale = scaleOf(place)
        place.layout.paint.color =
            ColorUtils.setAlphaComponent(color, ((color ushr 24) * alpha).roundToInt())
        canvas.withClip(clipLeft, clipTop, clipRight, clip.bottom) {
            withTranslation(endX + offsetX, baseline + offsetY) {
                scale(if (place === from) scale * stretch else scale, scale)
                translate(
                    -place.layout.getLineRight(place.line),
                    -place.layout.getLineBaseline(place.line).toFloat()
                )
                place.layout.draw(this)
            }
        }
    }

    private fun scaleOf(place: TextPlace) = textSize / place.textSize

    private fun xOf(place: TextPlace, index: Int): Float {
        val width =
            place.layout.getLineRight(place.line) - place.layout.getPrimaryHorizontal(index)
        return endX - width * scaleOf(place) * (if (place === from) stretch else 1f)
    }

    /** Glyph widths are rounded, so they do not grow exactly with the text size. */
    private fun widthRatio(): Float {
        val layout = to.layout
        val hidden = layout.getEllipsisCount(0)
        val isEndHidden = hidden > 0 && layout.getEllipsisStart(0) > 0
        val start = if (isEndHidden) 0 else hidden
        val end = if (isEndHidden) layout.getEllipsisStart(0) else layout.getLineEnd(0)
        val endOfLine =
            if (isEndHidden) layout.getPrimaryHorizontal(end) else layout.getLineRight(0)
        val fromWidth =
            from.layout.getPrimaryHorizontal(end) - from.layout.getPrimaryHorizontal(start)
        val toWidth = endOfLine - layout.getPrimaryHorizontal(start)
        return if (fromWidth > 0f) toWidth * from.textSize / (fromWidth * to.textSize) else 1f
    }

    /** How far the line of the history is from the last one. */
    private fun yOf(line: Int) = scaleOf(to) *
            (to.layout.getLineBaseline(line) - to.layout.getLineBaseline(to.line))

    private fun topOf(line: Int) = scaleOf(to) *
            (to.layout.getLineTop(line) - to.layout.getLineBaseline(line))

    private fun phase(start: Float, end: Float): Float {
        val x = ((progress - start) / (end - start)).coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }
}
