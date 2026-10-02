package com.tj.player.ui.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class EqualizerCurveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Levels normalized from -12dB to +12dB (values: -1.0f to +1.0f)
    private var bandLevels = FloatArray(10) { 0f }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1e2238")
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }

    private val zeroLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#333b5c")
        strokeWidth = 2f
        pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748b")
        textSize = 22f
        textAlign = Paint.Align.CENTER
    }

    private val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val curvePath = Path()
    private val fillPath = Path()

    private val bandLabels = arrayOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

    fun setBandLevels(levels: FloatArray) {
        if (levels.size == bandLevels.size) {
            System.arraycopy(levels, 0, bandLevels, 0, levels.size)
        } else {
            bandLevels = levels.copyOf()
        }
        invalidate()
    }

    fun setBandLevel(bandIndex: Int, normalizedLevel: Float) {
        if (bandIndex in bandLevels.indices) {
            bandLevels[bandIndex] = normalizedLevel.coerceIn(-1.0f, 1.0f)
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val bottomMargin = 32f
        val usableH = h - bottomMargin
        val midY = usableH / 2f

        // Draw horizontal grid lines: +12dB, +6dB, 0dB, -6dB, -12dB
        val quarterH = usableH / 4f
        canvas.drawLine(0f, quarterH, w, quarterH, gridPaint)
        canvas.drawLine(0f, midY, w, midY, zeroLinePaint)
        canvas.drawLine(0f, midY + quarterH, w, midY + quarterH, gridPaint)

        // Set up shaders for gradient curve and fill
        val linearShader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(Color.parseColor("#06b6d4"), Color.parseColor("#a855f7")),
            null,
            Shader.TileMode.CLAMP
        )
        curvePaint.shader = linearShader

        val fillShader = LinearGradient(
            0f, 0f, 0f, usableH,
            intArrayOf(Color.parseColor("#4006b6d4"), Color.parseColor("#05a855f7")),
            null,
            Shader.TileMode.CLAMP
        )
        fillPaint.shader = fillShader

        val n = bandLevels.size
        val points = mutableListOf<PointF>()

        val stepX = w / (n + 1)
        for (i in 0 until n) {
            val px = stepX * (i + 1)
            // level ranges from -1.0 (-12dB) to +1.0 (+12dB)
            val py = midY - (bandLevels[i] * (usableH / 2f - 10f))
            points.add(PointF(px, py))

            // Draw frequency text
            if (i < bandLabels.size) {
                canvas.drawText(bandLabels[i], px, h - 8f, textPaint)
            }
        }

        // Draw smooth cubic Bezier through points
        curvePath.reset()
        fillPath.reset()

        if (points.isNotEmpty()) {
            curvePath.moveTo(0f, midY)
            fillPath.moveTo(0f, usableH)
            fillPath.lineTo(0f, midY)

            for (i in 0 until points.size) {
                val current = points[i]
                val prev = if (i > 0) points[i - 1] else PointF(0f, midY)
                val cX = (prev.x + current.x) / 2f

                curvePath.cubicTo(cX, prev.y, cX, current.y, current.x, current.y)
                fillPath.cubicTo(cX, prev.y, cX, current.y, current.x, current.y)
            }

            val last = points.last()
            val finalControlX = (last.x + w) / 2f
            curvePath.cubicTo(finalControlX, last.y, finalControlX, midY, w, midY)
            fillPath.cubicTo(finalControlX, last.y, finalControlX, midY, w, midY)

            fillPath.lineTo(w, usableH)
            fillPath.close()

            canvas.drawPath(fillPath, fillPaint)
            canvas.drawPath(curvePath, curvePaint)

            // Draw glowing dots at band control points
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#06b6d4")
                style = Paint.Style.FILL
            }
            for (p in points) {
                canvas.drawCircle(p.x, p.y, 6f, dotPaint)
            }
        }
    }
}
