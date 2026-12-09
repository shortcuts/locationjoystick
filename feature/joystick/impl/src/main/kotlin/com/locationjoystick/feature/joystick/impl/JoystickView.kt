package com.locationjoystick.feature.joystick.impl

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.compose.ui.graphics.toArgb
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.designsystem.LjAccent
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private fun Double.toDegrees(): Double = Math.toDegrees(this)

private fun packedRgb(rgb: Int): Int = Color.rgb((rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF)

private const val SNAP_BACK_DURATION_MS = 180L
private const val SNAP_BACK_OVERSHOOT_TENSION = 1.5f
private const val MIN_HANDLE_TOUCH_TARGET_DP = 48f

/** The handle's touch target: a circle around it, never reaching onto the stick ring. */
internal fun isOnMoveHandle(
    x: Float,
    y: Float,
    handleCx: Float,
    handleCy: Float,
    hitRadius: Float,
    ringCx: Float,
    ringCy: Float,
    ringRadius: Float,
): Boolean = hypot(x - handleCx, y - handleCy) <= hitRadius && hypot(x - ringCx, y - ringCy) > ringRadius

data class JoystickInput(
    val angleDegrees: Float,
    val force: Float,
)

@SuppressLint("ClickableViewAccessibility")
class JoystickView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0,
    ) : View(context, attrs, defStyleAttr) {
        var onInputChanged: ((JoystickInput) -> Unit)? = null
        var onReleased: (() -> Unit)? = null
        var shouldResetOnRelease: (() -> Boolean)? = null

        /** When true, outer circle turns accent colour and knob stays at last position. */
        var isLocked: Boolean = false
            set(value) {
                val wasLocked = field
                field = value
                // Transitioning locked → unlocked: snap knob back to centre
                if (wasLocked && !value) {
                    knobOffsetX = 0f
                    knobOffsetY = 0f
                    onInputChanged?.invoke(JoystickInput(angleDegrees = 0f, force = 0f))
                }
                updateLockedAppearance()
                invalidate()
            }

        /**
         * When true, a higher-priority engine (playing route or running roam) owns movement.
         * The stick stays visible; the knob fades toward the outer circle so ignored input
         * reads as a disabled control rather than a warning colour.
         */
        var inputIgnored: Boolean = false
            set(value) {
                if (field == value) return
                field = value
                updateLockedAppearance()
                invalidate()
            }

        /**
         * Called with raw screen deltas (dx, dy) while the user drags the handle.
         * The service should call [updateOverlayPosition] accordingly.
         */
        var onDragHandleMoved: ((rawX: Float, rawY: Float) -> Unit)? = null
        var onDragHandleDown: ((rawX: Float, rawY: Float) -> Unit)? = null

        private val accentArgb = LjAccent.toArgb()
        private val joystickConstants = AppConstants.JoystickConstants

        private val outerRingColor = packedRgb(joystickConstants.OUTER_BORDER_RGB)
        private val knobEdgeColor = packedRgb(joystickConstants.KNOB_EDGE_RGB)

        private val outerPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                alpha = joystickConstants.OUTER_ALPHA
                style = Paint.Style.FILL
            }

        private val outerBorderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = outerRingColor
                alpha = joystickConstants.OUTER_BORDER_ALPHA
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }

        private fun updateLockedAppearance() {
            when {
                inputIgnored -> {
                    // Knob almost matches the outer fill so the control looks washed out.
                    outerPaint.color = Color.WHITE
                    outerPaint.alpha = joystickConstants.OUTER_ALPHA
                    outerBorderPaint.color = outerRingColor
                    outerBorderPaint.alpha = 90
                    knobPaint.color = Color.WHITE
                    knobPaint.alpha = joystickConstants.OUTER_ALPHA + 16
                    knobEdgePaint.color = knobEdgeColor
                    knobEdgePaint.alpha = 40
                }
                isLocked -> {
                    outerPaint.color = accentArgb
                    outerPaint.alpha = 180
                    outerBorderPaint.color = accentArgb
                    outerBorderPaint.alpha = 220
                    knobPaint.color = Color.WHITE
                    knobPaint.alpha = joystickConstants.KNOB_ALPHA
                    knobEdgePaint.color = knobEdgeColor
                    knobEdgePaint.alpha = 120
                }
                else -> {
                    outerPaint.color = Color.WHITE
                    outerPaint.alpha = joystickConstants.OUTER_ALPHA
                    outerBorderPaint.color = outerRingColor
                    outerBorderPaint.alpha = joystickConstants.OUTER_BORDER_ALPHA
                    knobPaint.color = Color.WHITE
                    knobPaint.alpha = joystickConstants.KNOB_ALPHA
                    knobEdgePaint.color = knobEdgeColor
                    knobEdgePaint.alpha = joystickConstants.KNOB_EDGE_ALPHA
                }
            }
        }

        private val knobPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                alpha = joystickConstants.KNOB_ALPHA
                style = Paint.Style.FILL
            }

        /** Soft dark ring so the light stick separates from the more opaque disc. */
        private val knobEdgePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = knobEdgeColor
                alpha = joystickConstants.KNOB_EDGE_ALPHA
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }

        /** Background circle for the drag handle. */
        private val handleBgPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                alpha = 180
                style = Paint.Style.FILL
            }

        /** Grip lines drawn inside the drag handle. */
        private val handleLinePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                alpha = 200
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                strokeCap = Paint.Cap.ROUND
            }

        private var centerX = 0f
        private var centerY = 0f
        private var outerRadius = 0f
        private var knobRadius = 0f
        private var deadzoneRadius = 0f

        /** Centre of the drag handle icon. */
        private var handleCx = 0f
        private var handleCy = 0f
        private var handleRadius = 0f
        private var handleHitRadius = 0f

        private var knobOffsetX = 0f
        private var knobOffsetY = 0f

        /** Which pointer is controlling the drag handle (-1 = none). */
        private var dragPointerId = -1

        private var snapBackAnimator: ValueAnimator? = null

        init {
            contentDescription = context.getString(R.string.joystick_overlay_cd)
        }

        override fun onSizeChanged(
            w: Int,
            h: Int,
            oldw: Int,
            oldh: Int,
        ) {
            super.onSizeChanged(w, h, oldw, oldh)
            centerX = w / 2f
            centerY = h / 2f
            outerRadius = min(w, h) / 2f * 0.9f
            knobRadius = outerRadius * joystickConstants.KNOB_RADIUS_FRACTION
            deadzoneRadius = outerRadius * joystickConstants.DEADZONE_FRACTION

            // Drag handle sits at top-left; radius is ~13% of the view width
            handleRadius = w * 0.13f
            handleCx = handleRadius * 1.1f
            handleCy = handleRadius * 1.1f
            handleHitRadius = max(handleRadius, MIN_HANDLE_TOUCH_TARGET_DP / 2f * resources.displayMetrics.density)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            // Joystick
            canvas.drawCircle(centerX, centerY, outerRadius, outerPaint)
            canvas.drawCircle(centerX, centerY, outerRadius, outerBorderPaint)
            val knobX = centerX + knobOffsetX
            val knobY = centerY + knobOffsetY
            canvas.drawCircle(knobX, knobY, knobRadius, knobPaint)
            canvas.drawCircle(knobX, knobY, knobRadius, knobEdgePaint)

            // Drag handle background
            canvas.drawCircle(handleCx, handleCy, handleRadius, handleBgPaint)

            // Three grip lines centred in the handle
            val lineHalfLen = handleRadius * 0.55f
            val spacing = handleRadius * 0.28f
            for (i in -1..1) {
                val ly = handleCy + i * spacing
                canvas.drawLine(handleCx - lineHalfLen, ly, handleCx + lineHalfLen, ly, handleLinePaint)
            }
        }

        private fun isDragTouch(
            x: Float,
            y: Float,
        ): Boolean = isOnMoveHandle(x, y, handleCx, handleCy, handleHitRadius, centerX, centerY, outerRadius)

        // MotionEvent#getRawX(int)/getRawY(int) (per-pointer overload) require API 29 — below
        // that, derive raw coords from this view's screen offset instead.
        private fun rawXY(
            event: MotionEvent,
            pointerIndex: Int,
        ): Pair<Float, Float> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Pair(event.getRawX(pointerIndex), event.getRawY(pointerIndex))
            } else {
                val loc = IntArray(2)
                getLocationOnScreen(loc)
                Pair(loc[0] + event.getX(pointerIndex), loc[1] + event.getY(pointerIndex))
            }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val pointerIndex = event.actionIndex
            val pointerId = event.getPointerId(pointerIndex)

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val x = event.x
                    val y = event.y
                    if (isDragTouch(x, y)) {
                        dragPointerId = pointerId
                        onDragHandleDown?.invoke(event.rawX, event.rawY)
                        return true
                    }
                    return handleJoystickDown(event)
                }

                MotionEvent.ACTION_POINTER_DOWN -> {
                    val x = event.getX(pointerIndex)
                    val y = event.getY(pointerIndex)
                    if (dragPointerId == -1 && isDragTouch(x, y)) {
                        dragPointerId = pointerId
                        val (rx, ry) = rawXY(event, pointerIndex)
                        onDragHandleDown?.invoke(rx, ry)
                        return true
                    }
                    return false
                }

                MotionEvent.ACTION_MOVE -> {
                    var consumed = false
                    // Handle drag pointer
                    if (dragPointerId != -1) {
                        val idx = event.findPointerIndex(dragPointerId)
                        if (idx != -1) {
                            val (rx, ry) = rawXY(event, idx)
                            onDragHandleMoved?.invoke(rx, ry)
                            consumed = true
                        }
                    }
                    // Handle joystick pointer (pointer 0 if not taken by drag)
                    consumed = handleJoystickMove(event) || consumed
                    return consumed
                }

                MotionEvent.ACTION_POINTER_UP -> {
                    if (pointerId == dragPointerId) {
                        dragPointerId = -1
                        return true
                    }
                    return false
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragPointerId = -1
                    return handleJoystickUp()
                }
            }
            return false
        }

        private fun handleJoystickDown(event: MotionEvent): Boolean = handleJoystickXY(event.x, event.y)

        private fun handleJoystickMove(event: MotionEvent): Boolean {
            // Use pointer 0 for joystick (if that pointer isn't the drag handle)
            val joystickPointerIdx =
                (0 until event.pointerCount).firstOrNull {
                    event.getPointerId(it) != dragPointerId
                } ?: return false
            return handleJoystickXY(event.getX(joystickPointerIdx), event.getY(joystickPointerIdx))
        }

        private fun handleJoystickXY(
            x: Float,
            y: Float,
        ): Boolean {
            snapBackAnimator?.cancel()
            snapBackAnimator = null

            val dx = x - centerX
            val dy = y - centerY
            val distance = hypot(dx, dy)

            val clampedDistance = min(distance, outerRadius)
            // Clamp visual position so knob stays inside outer circle boundary.
            val visualDistance = min(distance, outerRadius - knobRadius)
            val angle = atan2(dy, dx)
            knobOffsetX = visualDistance * kotlin.math.cos(angle)
            knobOffsetY = visualDistance * kotlin.math.sin(angle)

            val force =
                if (clampedDistance <= deadzoneRadius) {
                    0f
                } else {
                    ((clampedDistance - deadzoneRadius) / (outerRadius - deadzoneRadius)).coerceIn(0f, 1f)
                }

            val angleDegrees = ((angle.toDouble().toDegrees() + 360.0) % 360.0).toFloat()
            onInputChanged?.invoke(JoystickInput(angleDegrees = angleDegrees, force = force))
            invalidate()
            return true
        }

        private fun handleJoystickUp(): Boolean {
            val lockedNearCentre =
                isLocked && hypot(knobOffsetX, knobOffsetY) <= outerRadius * joystickConstants.LOCK_SNAP_FRACTION
            if (lockedNearCentre || shouldResetOnRelease?.invoke() != false) {
                animateKnobToCenter()
                onInputChanged?.invoke(JoystickInput(angleDegrees = 0f, force = 0f))
            }
            onReleased?.invoke()
            invalidate()
            return true
        }

        private fun animateKnobToCenter() {
            val startX = knobOffsetX
            val startY = knobOffsetY
            snapBackAnimator?.cancel()
            snapBackAnimator =
                ValueAnimator.ofFloat(1f, 0f).apply {
                    duration = SNAP_BACK_DURATION_MS
                    interpolator = OvershootInterpolator(SNAP_BACK_OVERSHOOT_TENSION)
                    addUpdateListener {
                        val fraction = it.animatedValue as Float
                        knobOffsetX = startX * fraction
                        knobOffsetY = startY * fraction
                        invalidate()
                    }
                    start()
                }
        }

        override fun onDetachedFromWindow() {
            snapBackAnimator?.cancel()
            snapBackAnimator = null
            super.onDetachedFromWindow()
        }
    }
