package com.ghm.personalgrowth.ui.fitness

import com.ghm.personalgrowth.ui.PgColors

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class MacroRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private var progress = 0.72f
    private var progressColor = PgColors.success
    private var trackColor = PgColors.soft
    private var parts: List<Pair<Float, Int>>? = null

    fun setProgress(fraction: Float, color: Int, track: Int) {
        progress = fraction.coerceIn(0f, 1f)
        progressColor = color
        trackColor = track
        parts = null
        paint.strokeCap = Paint.Cap.ROUND
        invalidate()
    }

    fun setParts(segments: List<Pair<Float, Int>>) {
        parts = segments
        paint.strokeCap = Paint.Cap.BUTT
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val stroke = width * 0.12f
        paint.strokeWidth = stroke
        val inset = stroke / 2f + 2f
        val oval = RectF(inset, inset, width - inset, height - inset)
        val segments = parts
        if (segments == null) {
            paint.color = trackColor
            canvas.drawArc(oval, -90f, 360f, false, paint)
            if (progress > 0f) {
                paint.color = progressColor
                canvas.drawArc(oval, -90f, progress * 360f, false, paint)
            }
            return
        }
        val total = segments.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(0.001f)
        var start = -90f
        segments.forEach { (fraction, color) ->
            val sweep = fraction / total * 360f
            if (sweep > 0f) {
                paint.color = color
                canvas.drawArc(oval, start, sweep, false, paint)
                start += sweep
            }
        }
    }
}
