package com.srautoclick.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.view.View

class SwipeLineView(context: Context) : View(context) {
    data class Segment(val x1: Int, val y1: Int, val x2: Int, val y2: Int)

    private var segments: List<Segment> = emptyList()
    private val selfLoc = IntArray(2)
    private val density = context.resources.displayMetrics.density

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(210, 26, 115, 232)
        strokeWidth = density * 3.5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        pathEffect = DashPathEffect(floatArrayOf(density * 8f, density * 6f), 0f)
    }

    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 46, 125, 50)
        strokeWidth = density * 3.5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    fun updateSegments(list: List<Segment>) {
        segments = list
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (segments.isEmpty()) return
        getLocationOnScreen(selfLoc)
        val ox = selfLoc[0].toFloat()
        val oy = selfLoc[1].toFloat()
        val headLen = density * 11f
        for (seg in segments) {
            val sx = seg.x1 - ox
            val sy = seg.y1 - oy
            val ex = seg.x2 - ox
            val ey = seg.y2 - oy
            canvas.drawLine(sx, sy, ex, ey, linePaint)
            val dx = ex - sx
            val dy = ey - sy
            val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (len > headLen) {
                val ux = dx / len
                val uy = dy / len
                val px = -uy
                val py = ux
                val bx = ex - ux * headLen
                val by = ey - uy * headLen
                canvas.drawLine(ex, ey, bx + px * headLen * 0.55f, by + py * headLen * 0.55f, arrowPaint)
                canvas.drawLine(ex, ey, bx - px * headLen * 0.55f, by - py * headLen * 0.55f, arrowPaint)
            }
        }
    }
}
