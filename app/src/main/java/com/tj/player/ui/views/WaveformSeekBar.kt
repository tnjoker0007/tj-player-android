package com.tj.player.ui.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.sin

class WaveformSeekBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var progress: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    var onSeekListener: ((Float) -> Unit)? = null
    var onSeekTracking: ((Boolean) -> Unit)? = null

    private val playedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
    }

    private val unplayedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#2a2d42")
    }

    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#ffffff")
        style = Paint.Style.FILL
    }

    private val numBars = 55
    private val wavePattern = FloatArray(numBars) { i ->
        // Procedural waveform envelope for rich music visualization
        val normalized = i.toFloat() / numBars
        val base = 0.35f + 0.55f * sin(normalized * Math.PI.toFloat()).coerceAtLeast(0f)
        val jitter = 0.15f * sin((i * 13.7f)).coerceAtLeast(-0.5f)
        (base + jitter).coerceIn(0.15f, 1.0f)
    }

    private var isUserSeeking = false

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val barSpacing = w / numBars
        val barWidth = (barSpacing * 0.6f).coerceAtLeast(4f)
        playedPaint.strokeWidth = barWidth
        unplayedPaint.strokeWidth = barWidth

        val playedShader = LinearGradient(
            0f, 0f, w * progress, 0f,
            intArrayOf(Color.parseColor("#06b6d4"), Color.parseColor("#a855f7")),
            null,
            Shader.TileMode.CLAMP
        )
        playedPaint.shader = playedShader

        val centerY = h / 2f
        val maxAmplitude = (h / 2f) - 8f

        for (i in 0 until numBars) {
            val barX = barSpacing * i + barSpacing / 2f
            val barRatio = i.toFloat() / numBars
            val barHeight = wavePattern[i] * maxAmplitude

            val paint = if (barRatio <= progress) playedPaint else unplayedPaint
            canvas.drawLine(
                barX,
                centerY - barHeight,
                barX,
                centerY + barHeight,
                paint
            )
        }

        // Draw scrub thumb position
        val thumbX = (w * progress).coerceIn(8f, w - 8f)
        if (isUserSeeking) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4006b6d4")
                style = Paint.Style.FILL
            }
            canvas.drawCircle(thumbX, centerY, 16f, haloPaint)
            canvas.drawCircle(thumbX, centerY, 8f, thumbPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                isUserSeeking = true
                parent.requestDisallowInterceptTouchEvent(true)
                onSeekTracking?.invoke(true)
                updateFromTouch(event.x)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updateFromTouch(event.x)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isUserSeeking = false
                parent.requestDisallowInterceptTouchEvent(false)
                updateFromTouch(event.x)
                onSeekTracking?.invoke(false)
                onSeekListener?.invoke(progress)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun updateFromTouch(touchX: Float) {
        val newProgress = (touchX / width.toFloat()).coerceIn(0f, 1f)
        progress = newProgress
        if (isUserSeeking) {
            onSeekListener?.invoke(newProgress)
        }
    }
}
