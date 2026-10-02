package com.tj.player.ui.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View

class VerticalSliderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Range: -1.0f (-12 dB) to +1.0f (+12 dB)
    var value: Float = 0f
        set(v) {
            field = v.coerceIn(-1.0f, 1.0f)
            invalidate()
            onValueChanged?.invoke(field)
        }

    var onValueChanged: ((Float) -> Unit)? = null

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#232538")
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
    }

    private val centerTickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#475569")
        strokeWidth = 3f
    }

    private val activeTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
    }

    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#f8fafc")
        style = Paint.Style.FILL
    }

    private val thumbBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#06b6d4")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    private val thumbGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3306b6d4")
        style = Paint.Style.FILL
    }

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            value = 0f
            return true
        }
    })

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val padding = 20f
        val top = padding
        val bottom = h - padding
        val usableH = bottom - top
        val centerY = top + usableH / 2f

        // Draw background track
        canvas.drawLine(cx, top, cx, bottom, trackPaint)

        // Draw 0dB center tick
        canvas.drawLine(cx - 10f, centerY, cx + 10f, centerY, centerTickPaint)

        // Compute thumb Y from value (-1.0 at bottom, +1.0 at top)
        val thumbY = centerY - (value * (usableH / 2f))

        // Set up active track gradient
        val shader = LinearGradient(
            0f, top, 0f, bottom,
            intArrayOf(Color.parseColor("#a855f7"), Color.parseColor("#06b6d4")),
            null,
            Shader.TileMode.CLAMP
        )
        activeTrackPaint.shader = shader

        // Draw active section between center (0dB) and thumb
        if (value != 0f) {
            canvas.drawLine(cx, centerY, cx, thumbY, activeTrackPaint)
        }

        // Draw thumb
        canvas.drawCircle(cx, thumbY, 18f, thumbGlowPaint)
        canvas.drawCircle(cx, thumbY, 10f, thumbPaint)
        canvas.drawCircle(cx, thumbY, 10f, thumbBorderPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent.requestDisallowInterceptTouchEvent(true)
                val padding = 20f
                val usableH = height - 2 * padding
                val centerY = padding + usableH / 2f

                // Invert touch Y: top is +1.0, bottom is -1.0
                val deltaY = centerY - event.y
                val normalized = (deltaY / (usableH / 2f)).coerceIn(-1.0f, 1.0f)

                // Snap to zero if very close to center
                value = if (kotlin.math.abs(normalized) < 0.05f) 0f else normalized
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
