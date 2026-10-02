package com.tj.player.ui.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class RotaryKnobView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var value: Int = 0
        set(v) {
            field = v.coerceIn(0, 100)
            invalidate()
            onValueChanged?.invoke(field)
        }

    var onValueChanged: ((Int) -> Unit)? = null

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 10f
        color = Color.parseColor("#2d3148")
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#06b6d4")
    }

    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#1f2133")
    }

    private val knobBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#373b54")
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#06b6d4")
    }

    private val startAngle = 135f
    private val sweepAngle = 270f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(cx, cy) - 20f

        val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

        // Draw track arc
        canvas.drawArc(arcRect, startAngle, sweepAngle, false, trackPaint)

        // Draw progress arc
        val currentSweep = (value / 100f) * sweepAngle
        canvas.drawArc(arcRect, startAngle, currentSweep, false, progressPaint)

        // Draw inner knob circle
        val knobRadius = radius - 16f
        canvas.drawCircle(cx, cy, knobRadius, knobPaint)
        canvas.drawCircle(cx, cy, knobRadius, knobBorderPaint)

        // Draw indicator dot
        val angleDeg = startAngle + currentSweep
        val angleRad = Math.toRadians(angleDeg.toDouble())
        val dotDist = knobRadius - 18f
        val dotX = (cx + dotDist * cos(angleRad)).toFloat()
        val dotY = (cy + dotDist * sin(angleRad)).toFloat()
        canvas.drawCircle(dotX, dotY, 7f, dotPaint)
    }

    private var lastTouchY = 0f

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchY = event.y
                parent.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val deltaY = lastTouchY - event.y
                lastTouchY = event.y
                val step = (deltaY * 0.8f).toInt()
                value = (value + step).coerceIn(0, 100)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
