package com.locationjoystick.feature.joystick.impl

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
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

private fun withAlpha(
    argb: Int,
    alpha: Int,
): Int = (argb and 0x00FFFFFF) or (alpha shl 24)

private const val SNAP_BACK_DURATION_MS = 180L
private const val SNAP_BACK_OVERSHOOT_TENSION = 1.5f
private const val MIN_HANDLE_TOUCH_TARGET_DP = 48f

// The stick fades as a whole when a route or roam owns movement; the move handle stays at full strength.
private const val IGNORED_LAYER_ALPHA = 115
private const val INNER_RING_FRACTION = 0.6f
private const val CHEVRON_RADIUS_FRACTION = 0.84f
private const val CHEVRON_HALF_WIDTH_DP = 4f
private const val GLOW_RADIUS_KNOB_FRACTION = 1.9f
private const val GLOW_ALPHA_MIN = 140
private const val GLOW_ALPHA_FORCE_BOOST = 115
private const val KNOB_HIGHLIGHT_ARGB = 0xFFFFD0A8.toInt()
private const val KNOB_SHADE_ARGB = 0xFFE07A35.toInt()
private const val DISC_TOP_ARGB = 0x42FFFFFF
private const val DISC_EDGE_ARGB = 0x571E1E28
private const val HANDLE_BG_ARGB = 0x8C141420.toInt()
private const val HANDLE_DOT_ARGB = 0xD9FFFFFF.toInt()
private const val RIM_ALPHA = 140
private const val RIM_WIDTH_DP = 1.5f
private const val INNER_RING_ALPHA = 77
private const val CHEVRON_WIDTH_DP = 1.5f
private const val CHEVRON_ALPHA = 165
private const val KNOB_RIM_WIDTH_DP = 1.25f
private const val KNOB_RIM_ALPHA = 180
private const val RIM_LOCKED_ALPHA = 240
private const val LOCKED_TINT_ALPHA = 60
private const val IGNORED_KNOB_ARGB = 0x99FFFFFF.toInt()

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

        /** When true, the rim and disc tint turn accent colour and the knob stays at its last position. */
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
                invalidate()
            }

        /**
         * When true, a higher-priority engine (playing route or running roam) owns movement.
         * The stick stays visible but fades, with a plain white knob, so ignored input
         * reads as a disabled control rather than a warning colour.
         */
        var inputIgnored: Boolean = false
            set(value) {
                if (field == value) return
                field = value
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
        private val density = resources.displayMetrics.density

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val strokePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
        private val chevronPath = Path()

        // Shaders hold absolute coordinates, so they are rebuilt whenever the view size changes.
        private var discShader: Shader? = null
        private var knobShader: Shader? = null
        private var glowShader: Shader? = null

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

            discShader =
                RadialGradient(
                    centerX,
                    centerY - outerRadius * 0.3f,
                    outerRadius * 1.3f,
                    DISC_TOP_ARGB,
                    DISC_EDGE_ARGB,
                    Shader.TileMode.CLAMP,
                )
            knobShader =
                RadialGradient(
                    -knobRadius * 0.3f,
                    -knobRadius * 0.35f,
                    knobRadius * 1.3f,
                    intArrayOf(KNOB_HIGHLIGHT_ARGB, accentArgb, KNOB_SHADE_ARGB),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            glowShader =
                RadialGradient(
                    0f,
                    0f,
                    knobRadius * GLOW_RADIUS_KNOB_FRACTION,
                    intArrayOf(accentArgb, withAlpha(accentArgb, 0)),
                    floatArrayOf(0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )

            // Drag handle sits at top-left; radius is ~13% of the view width
            handleRadius = w * 0.13f
            handleCx = handleRadius * 1.1f
            handleCy = handleRadius * 1.1f
            handleHitRadius = max(handleRadius, MIN_HANDLE_TOUCH_TARGET_DP / 2f * resources.displayMetrics.density)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val layer =
                if (inputIgnored) {
                    canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), IGNORED_LAYER_ALPHA)
                } else {
                    -1
                }
            drawDisc(canvas)
            drawKnob(canvas)
            if (layer >= 0) canvas.restoreToCount(layer)
            drawHandle(canvas)
        }

        private fun drawDisc(canvas: Canvas) {
            fillPaint.shader = discShader
            canvas.drawCircle(centerX, centerY, outerRadius, fillPaint)
            fillPaint.shader = null
            if (isLocked) {
                fillPaint.color = withAlpha(accentArgb, LOCKED_TINT_ALPHA)
                canvas.drawCircle(centerX, centerY, outerRadius, fillPaint)
            }

            strokePaint.strokeWidth = RIM_WIDTH_DP * density
            strokePaint.color =
                if (isLocked) {
                    withAlpha(accentArgb, RIM_LOCKED_ALPHA)
                } else {
                    withAlpha(Color.WHITE, RIM_ALPHA)
                }
            canvas.drawCircle(centerX, centerY, outerRadius, strokePaint)

            strokePaint.strokeWidth = density
            strokePaint.color = withAlpha(Color.WHITE, INNER_RING_ALPHA)
            canvas.drawCircle(centerX, centerY, outerRadius * INNER_RING_FRACTION, strokePaint)

            // Four chevrons point at the cardinal directions.
            strokePaint.strokeWidth = CHEVRON_WIDTH_DP * density
            strokePaint.color = withAlpha(Color.WHITE, CHEVRON_ALPHA)
            val half = CHEVRON_HALF_WIDTH_DP * density
            val tipY = centerY - outerRadius * CHEVRON_RADIUS_FRACTION
            chevronPath.rewind()
            chevronPath.moveTo(centerX - half, tipY + half * 0.8f)
            chevronPath.lineTo(centerX, tipY)
            chevronPath.lineTo(centerX + half, tipY + half * 0.8f)
            for (i in 0 until 4) {
                canvas.save()
                canvas.rotate(90f * i, centerX, centerY)
                canvas.drawPath(chevronPath, strokePaint)
                canvas.restore()
            }
        }

        private fun drawKnob(canvas: Canvas) {
            canvas.save()
            canvas.translate(centerX + knobOffsetX, centerY + knobOffsetY)
            if (inputIgnored) {
                fillPaint.color = IGNORED_KNOB_ARGB
            } else {
                val force = hypot(knobOffsetX, knobOffsetY) / (outerRadius - knobRadius)
                fillPaint.shader = glowShader
                fillPaint.alpha = (GLOW_ALPHA_MIN + GLOW_ALPHA_FORCE_BOOST * force.coerceIn(0f, 1f)).toInt()
                canvas.drawCircle(0f, 0f, knobRadius * GLOW_RADIUS_KNOB_FRACTION, fillPaint)
                fillPaint.alpha = 255
                fillPaint.shader = knobShader
            }
            canvas.drawCircle(0f, 0f, knobRadius, fillPaint)
            fillPaint.shader = null

            strokePaint.strokeWidth = KNOB_RIM_WIDTH_DP * density
            strokePaint.color = withAlpha(Color.WHITE, KNOB_RIM_ALPHA)
            canvas.drawCircle(0f, 0f, knobRadius, strokePaint)
            canvas.restore()
        }

        /** Six dots on a dark disc. Quieter than a bright grip, still findable on any app. */
        private fun drawHandle(canvas: Canvas) {
            fillPaint.color = HANDLE_BG_ARGB
            canvas.drawCircle(handleCx, handleCy, handleRadius, fillPaint)
            fillPaint.color = HANDLE_DOT_ARGB
            val step = handleRadius * 0.3f
            for (col in intArrayOf(-1, 1)) {
                for (row in -1..1) {
                    canvas.drawCircle(handleCx + col * step, handleCy + row * step, handleRadius * 0.11f, fillPaint)
                }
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
