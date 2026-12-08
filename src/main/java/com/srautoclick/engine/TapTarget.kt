package com.srautoclick.engine

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import com.srautoclick.model.TargetModel
import com.srautoclick.root.RootDispatcher
import com.srautoclick.service.EngineState
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class TapTarget(
    var x: Int,
    var y: Int,
    var radius: Int = DEFAULT_RADIUS
) : ClickTarget() {

    init {
        extraDelay = 10
    }

    override fun isTap(): Boolean = true

    override fun buildGesture(): GestureDescription {
        val anti = EngineState.antiDetection.value
        val (tx, ty) = resolveTapPoint(anti)
        val holdMs = resolveHoldMs(anti)
        extraDelay = holdMs
        val path = Path().apply {
            moveTo(tx, ty)
            if (anti) {
                val dx = Random.nextDouble(-1.5, 1.5).toFloat()
                val dy = Random.nextDouble(-1.5, 1.5).toFloat()
                lineTo((tx + dx).coerceAtLeast(0f), (ty + dy).coerceAtLeast(0f))
            }
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, holdMs.toLong())
        return GestureDescription.Builder().addStroke(stroke).build()
    }

    override fun dispatchRoot(dispatcher: RootDispatcher, antiDetection: Boolean) {
        val (tx, ty) = resolveTapPoint(antiDetection)
        val ix = tx.roundToInt()
        val iy = ty.roundToInt()
        if (antiDetection) {
            val holdMs = resolveHoldMs(true)
            extraDelay = holdMs
            val ex = (ix + Random.nextInt(-1, 2)).coerceAtLeast(0)
            val ey = (iy + Random.nextInt(-1, 2)).coerceAtLeast(0)
            dispatcher.tap(ix, iy, holdMs, ex, ey)
        } else {
            extraDelay = 10
            dispatcher.tap(ix, iy)
        }
    }

    fun randomPoint(): Pair<Float, Float> {
        val rMax = radius.coerceAtLeast(8).toDouble()
        val sigma = rMax * 0.34
        var dx = nextGaussian() * sigma
        var dy = nextGaussian() * sigma
        val dist = hypot(dx, dy)
        if (dist > rMax && dist > 0.0) {
            val scale = rMax / dist
            dx *= scale
            dy *= scale
        }
        return Pair(
            (x + dx).toFloat().coerceAtLeast(0f),
            (y + dy).toFloat().coerceAtLeast(0f)
        )
    }

    private fun resolveTapPoint(antiDetection: Boolean): Pair<Float, Float> {
        return if (antiDetection) randomPoint() else Pair(x.toFloat(), y.toFloat())
    }

    private fun resolveHoldMs(antiDetection: Boolean): Int {
        if (!antiDetection) return 10
        return if (delayMs < 80) Random.nextInt(14, 26) else Random.nextInt(22, 52)
    }

    private fun nextGaussian(): Double {
        val u1 = Random.nextDouble().coerceIn(1e-7, 1.0)
        val u2 = Random.nextDouble()
        val angle = 2.0 * Math.PI * u2
        val mag = sqrt(-2.0 * ln(u1))
        return if (Random.nextBoolean()) mag * cos(angle) else mag * sin(angle)
    }

    override fun toModel(): TargetModel {
        return TargetModel(0, x, y, -1, -1, delayValue, delayUnit, 0)
    }

    companion object {
        const val DEFAULT_RADIUS = 24
    }
}
