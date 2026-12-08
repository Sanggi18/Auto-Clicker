package com.srautoclick.engine

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import com.srautoclick.model.TargetModel
import com.srautoclick.root.RootDispatcher
import com.srautoclick.service.EngineState
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

class SwipeTarget(
    var x1: Int,
    var y1: Int,
    var x2: Int,
    var y2: Int,
    durationMs: Int
) : ClickTarget() {

    var duration: Int = normalizeDuration(durationMs)
        set(value) {
            field = normalizeDuration(value)
            extraDelay = field + 50
            markDirty()
        }

    init {
        extraDelay = duration + 50
    }

    override fun isTap(): Boolean = false

    override fun buildGesture(): GestureDescription {
        val anti = EngineState.antiDetection.value
        val (sx, sy, ex, ey) = resolveSwipePoints(anti)
        val dur = effectiveDuration(anti)
        extraDelay = dur + 50
        val path = Path().apply {
            moveTo(sx, sy)
            if (anti) {
                val dx = ex - sx
                val dy = ey - sy
                val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                val bend = Random.nextDouble(-20.0, 20.0).toFloat()
                val ctrlX = ((sx + ex) * 0.5f + (-dy / len) * bend).coerceAtLeast(0f)
                val ctrlY = ((sy + ey) * 0.5f + (dx / len) * bend).coerceAtLeast(0f)
                quadTo(ctrlX, ctrlY, ex, ey)
            } else {
                lineTo(ex, ey)
            }
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, dur.toLong())
        return GestureDescription.Builder().addStroke(stroke).build()
    }

    override fun dispatchRoot(dispatcher: RootDispatcher, antiDetection: Boolean) {
        val (sx, sy, ex, ey) = resolveSwipePoints(antiDetection)
        val dur = effectiveDuration(antiDetection)
        extraDelay = dur + 50
        dispatcher.swipe(sx.roundToInt(), sy.roundToInt(), ex.roundToInt(), ey.roundToInt(), dur)
    }

    private fun resolveSwipePoints(antiDetection: Boolean): FloatArray {
        return if (antiDetection) {
            val (sx, sy) = TapTarget(x1, y1, DEFAULT_RADIUS).randomPoint()
            val (ex, ey) = TapTarget(x2, y2, DEFAULT_RADIUS).randomPoint()
            floatArrayOf(sx, sy, ex, ey)
        } else {
            floatArrayOf(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat())
        }
    }

    private fun effectiveDuration(antiDetection: Boolean): Int {
        if (!antiDetection) return duration
        return (duration * Random.nextDouble(0.88, 1.14)).roundToInt().coerceAtLeast(100)
    }

    override fun toModel(): TargetModel {
        return TargetModel(1, x1, y1, x2, y2, delayValue, delayUnit, duration)
    }

    companion object {
        const val DEFAULT_RADIUS = 24

        fun normalizeDuration(value: Int): Int {
            if (value == 0) return 500
            return value.coerceAtLeast(100)
        }
    }
}
