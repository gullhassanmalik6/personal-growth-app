package com.ghm.personalgrowth.ui.fitness

import com.ghm.personalgrowth.ui.PgColors

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class ActivityRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val parts = listOf(
        0.56f to PgColors.success,
        0.20f to PgColors.orange,
        0.18f to PgColors.purple,
        0.06f to PgColors.slate
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val stroke = width * 0.14f
        paint.strokeWidth = stroke
        val inset = stroke / 2f + 2f
        val oval = RectF(inset, inset, width - inset, height - inset)
        var start = -90f
        parts.forEach { (fraction, color) ->
            paint.color = color
            val sweep = fraction * 360f
            canvas.drawArc(oval, start, sweep, false, paint)
            start += sweep
        }
    }
}
