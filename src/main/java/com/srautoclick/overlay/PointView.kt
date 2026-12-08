package com.srautoclick.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.srautoclick.engine.ClickTarget
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class PointView(
    context: Context,
    private val windowManager: WindowManager,
    val params: WindowManager.LayoutParams,
    private val target: ClickTarget,
    private val badgeText: String,
    private val isEndHandle: Boolean = false,
    private val onMoved: () -> Unit,
    private val onTap: () -> Unit
) : View(context), View.OnTouchListener {

    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private val screenLoc = IntArray(2)
    private val density = resources.displayMetrics.density

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isEndHandle) Color.argb(64, 46, 125, 50) else Color.argb(56, 0, 0, 0)
        style = Paint.Style.FILL
    }
    private val outerShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 0, 0, 0)
        style = Paint.Style.STROKE
        strokeWidth = density * 3.8f
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isEndHandle) Color.parseColor("#A5D6A7") else Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = density * 2.2f
    }
    private val dotOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 0, 0, 0)
        style = Paint.Style.FILL
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(density * 2f, 0f, 0f, Color.BLACK)
    }

    init {
        setOnTouchListener(this)
    }

    fun setTouchable(touchable: Boolean) {
        params.flags = if (touchable) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        runCatching { windowManager.updateViewLayout(this, params) }
    }

    fun setVisible(visible: Boolean) {
        visibility = if (visible) VISIBLE else GONE
    }

    fun screenCenter(): Pair<Int, Int> {
        getLocationOnScreen(screenLoc)
        val cx = screenLoc[0] + (if (width > 0) width / 2 else params.width / 2)
        val cy = screenLoc[1] + (if (height > 0) height / 2 else params.height / 2)
        return Pair(cx, cy)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        onMoved()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = (minOf(width, height) / 2f) - (density * 2.4f)
        if (r <= 2f) return
        canvas.drawCircle(cx, cy, r, fillPaint)
        canvas.drawCircle(cx, cy, r, outerShadowPaint)
        canvas.drawCircle(cx, cy, r, ringPaint)
        if (badgeText.isNotEmpty()) {
            textPaint.textSize = r * 0.85f
            val baseline = cy - ((textPaint.descent() + textPaint.ascent()) / 2f)
            canvas.drawText(badgeText, cx, baseline, textPaint)
        } else {
            canvas.drawCircle(cx, cy, density * 4.2f, dotOutlinePaint)
            canvas.drawCircle(cx, cy, density * 2.8f, dotPaint)
        }
    }

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                startX = params.x
                startY = params.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                params.x = startX + (event.rawX - downX).toInt()
                params.y = startY + (event.rawY - downY).toInt()
                runCatching { windowManager.updateViewLayout(this, params) }
                onMoved()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val moved = abs(event.rawX - downX) > 10f || abs(event.rawY - downY) > 10f
                if (!moved) {
                    onTap()
                } else {
                    target.markDirty()
                    onMoved()
                }
                return true
            }
        }
        return false
    }
}
