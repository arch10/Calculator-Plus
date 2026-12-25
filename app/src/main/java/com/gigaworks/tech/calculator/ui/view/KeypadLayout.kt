package com.gigaworks.tech.calculator.ui.view

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.os.Parcelable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.core.os.BundleCompat
import androidx.core.view.children
import androidx.core.view.descendants
import androidx.core.view.isInvisible
import androidx.core.view.updatePadding
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.gigaworks.tech.calculator.R
import com.google.android.material.button.MaterialButton
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Stacks the scientific pad (first child) on top of the numpad (second child).
 *
 * The scientific pad is hidden at rest. Expanding it, by dragging down or through [setExpanded],
 * squeezes the numpad until the rows of both pads are equally tall and read as a single grid.
 * A scientific pad with only one row is too small to be worth hiding and always shows.
 */
class KeypadLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    private class Key(val button: MaterialButton) {
        val defaultTextSize = button.textSize
    }

    private lateinit var scientificPad: ViewGroup
    private lateinit var numPad: View
    private lateinit var scientificRows: List<View>
    private lateinit var keys: List<Key>

    // twice the usual distance, because a sloppy tap on a key must still type it
    private val dragSlop = 2 * ViewConfiguration.get(context).scaledTouchSlop
    private val flingVelocity = FLING_VELOCITY_DP * resources.displayMetrics.density
    private val padding = resources.getDimensionPixelSize(R.dimen.num_pad_padding)
    private val keyInset = resources.getDimensionPixelSize(R.dimen.key_inset)

    /** 0 when the scientific pad is hidden, 1 when it shows in full. */
    private var expansion = 0f
    private var settleAnimation: SpringAnimation? = null

    private var velocityTracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var dragStartY = 0f
    private var dragStartExpansion = 0f
    private var isTracking = false
    private var isDragging = false

    var isExpanded = false
        private set

    val isExpandable get() = scientificRows.size > 1

    /** Called for every frame of a drag or animation, and right away with the current value. */
    var onExpansionChanged: ((expansion: Float) -> Unit)? = null
        set(value) {
            field = value
            value?.invoke(expansion)
        }

    private val numPadTop
        get() = if (isExpandable) (scientificPad.measuredHeight * expansion).roundToInt()
        else scientificPad.measuredHeight

    override fun onFinishInflate() {
        super.onFinishInflate()
        scientificPad = getChildAt(0) as ViewGroup
        numPad = getChildAt(1)
        scientificRows = scientificPad.children.toList()
        keys = descendants.filterIsInstance<MaterialButton>().map(::Key).toList()
        if (isExpandable) applyExpansion(0f)
    }

    fun toggle() = setExpanded(!isExpanded)

    fun setExpanded(expanded: Boolean, animate: Boolean = true) {
        if (!isExpandable) return
        settleAnimation?.cancel()
        if (animate && isLaidOut) {
            settle(expanded, velocity = 0f)
        } else {
            isExpanded = expanded
            applyExpansion(if (expanded) 1f else 0f)
        }
    }

    private fun settle(expanded: Boolean, velocity: Float) {
        isExpanded = expanded
        settleAnimation = SpringAnimation(FloatValueHolder(expansion)).apply {
            spring = SpringForce(if (expanded) 1f else 0f)
                .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY)
                .setStiffness(SETTLE_STIFFNESS)
            minimumVisibleChange = 1f / scientificPad.height.coerceAtLeast(1)
            setMinValue(0f)
            setMaxValue(1f)
            setStartVelocity(velocity / scientificPad.height.coerceAtLeast(1))
            addUpdateListener { _, value, _ -> applyExpansion(value) }
            start()
        }
    }

    private fun applyExpansion(value: Float) {
        expansion = value
        // also keeps the covered keys away from touches and TalkBack
        scientificPad.isInvisible = value == 0f
        scientificRows.forEach {
            it.alpha = value
            it.translationY = -(1f - value) * it.height * PARALLAX
        }
        requestLayout()
        onExpansionChanged?.invoke(value)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        val exactWidth = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
        if (isExpandable) {
            val rows = scientificRows.size + NUM_PAD_ROWS
            val rowHeight = (height - 2 * padding) / rows
            scientificPad.measure(
                exactWidth,
                MeasureSpec.makeMeasureSpec(
                    padding + rowHeight * scientificRows.size,
                    MeasureSpec.EXACTLY
                )
            )
        } else {
            scientificPad.measure(
                exactWidth,
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            )
        }
        val numPadHeight = (height - numPadTop).coerceAtLeast(0)
        // the gap above the numpad closes as the two pads merge
        if (isExpandable) numPad.updatePadding(top = (padding * (1f - expansion)).roundToInt())
        fitText((numPadHeight - numPad.paddingTop - numPad.paddingBottom) / NUM_PAD_ROWS)
        numPad.measure(
            exactWidth,
            MeasureSpec.makeMeasureSpec(numPadHeight, MeasureSpec.EXACTLY)
        )
        setMeasuredDimension(width, height)
    }

    // A label taller than its key is clipped rather than centered, so it has to shrink with the row.
    private fun fitText(rowHeight: Int) {
        val maxTextSize = ((rowHeight - 2 * keyInset) * MAX_TEXT_TO_KEY_RATIO).coerceAtLeast(1f)
        keys.forEach {
            val textSize = it.defaultTextSize.coerceAtMost(maxTextSize)
            if (it.button.textSize != textSize) {
                it.button.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
            }
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        scientificPad.layout(0, 0, r - l, scientificPad.measuredHeight)
        // drawn over the scientific pad, which it uncovers as it moves down
        numPad.layout(0, numPadTop, r - l, b - t)
    }

    // The keys consume touches, so a drag that starts on one has to be intercepted.
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        handleTouch(ev)
        return isDragging
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        handleTouch(event)
        return isTracking || isDragging
    }

    private fun handleTouch(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isTracking = isExpandable
                isDragging = false
                if (!isTracking) return
                downX = event.rawX
                downY = event.rawY
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain()
                trackVelocity(event)
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isTracking) return
                trackVelocity(event)
                if (!isDragging) detectDrag(event)
                if (isDragging) {
                    val dragged = (event.rawY - dragStartY) / scientificPad.height.coerceAtLeast(1)
                    applyExpansion((dragStartExpansion + dragged).coerceIn(0f, 1f))
                }
            }

            // a second finger makes the position ambiguous, so settle from where the drag is
            MotionEvent.ACTION_POINTER_DOWN -> endDrag(velocity = 0f)
            MotionEvent.ACTION_UP -> endDrag(currentVelocity(event))
            MotionEvent.ACTION_CANCEL -> endDrag(velocity = 0f)
        }
    }

    private fun detectDrag(event: MotionEvent) {
        val dx = abs(event.rawX - downX)
        val dy = event.rawY - downY
        if (dx > dragSlop && dx >= abs(dy)) {
            isTracking = false
        } else if (abs(dy) > dragSlop) {
            isDragging = true
            settleAnimation?.cancel()
            // measured from the edge of the slop so the drag does not begin with a jump
            dragStartY = if (dy > 0) downY + dragSlop else downY - dragSlop
            dragStartExpansion = expansion
        }
    }

    private fun endDrag(velocity: Float) {
        if (isDragging) settle(shouldExpand(expansion, velocity, flingVelocity), velocity)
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

    // The top edge can move while expanding, which would distort view-relative coordinates.
    private fun trackVelocity(event: MotionEvent) {
        val screenEvent = MotionEvent.obtain(event)
        screenEvent.offsetLocation(event.rawX - event.x, event.rawY - event.y)
        velocityTracker?.addMovement(screenEvent)
        screenEvent.recycle()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        settleAnimation?.cancel()
        velocityTracker?.recycle()
        velocityTracker = null
    }

    override fun onSaveInstanceState(): Parcelable = Bundle().apply {
        putParcelable(STATE_SUPER, super.onSaveInstanceState())
        putBoolean(STATE_EXPANDED, isExpanded)
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        val bundle = state as? Bundle ?: return super.onRestoreInstanceState(state)
        super.onRestoreInstanceState(
            BundleCompat.getParcelable(bundle, STATE_SUPER, Parcelable::class.java)
        )
        setExpanded(bundle.getBoolean(STATE_EXPANDED), animate = false)
    }

    companion object {
        private const val SETTLE_STIFFNESS = 600f
        private const val FLING_VELOCITY_DP = 400f
        private const val PARALLAX = 0.35f
        private const val NUM_PAD_ROWS = 5
        private const val MAX_TEXT_TO_KEY_RATIO = 0.75f
        private const val STATE_SUPER = "super"
        private const val STATE_EXPANDED = "expanded"
    }
}

/** A flick decides by its direction; a slow release goes to whichever end is closer. */
internal fun shouldExpand(expansion: Float, velocity: Float, flingVelocity: Float): Boolean = when {
    velocity >= flingVelocity -> true
    velocity <= -flingVelocity -> false
    else -> expansion >= 0.5f
}
