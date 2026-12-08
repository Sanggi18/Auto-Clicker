package com.srautoclick.engine

import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import com.srautoclick.model.Configuration
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

typealias DispatchFn = (ClickTarget) -> Unit

class Runner(
    private val dispatch: DispatchFn,
    private val onStart: () -> Unit,
    private val onStop: (String) -> Unit
) : Runnable {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    @Volatile
    private var thread: Thread? = null
    @Volatile
    private var timer: CountDownTimer? = null
    private var targets: List<ClickTarget> = emptyList()
    private var config: Configuration? = null
    private var cycleCount: Int = 0

    fun start(targetSnapshot: List<ClickTarget>, configuration: Configuration) {
        if (targetSnapshot.isEmpty() || running.getAndSet(true)) return
        targets = targetSnapshot.toList()
        config = configuration
        cycleCount = 0
        if (configuration.stopConditionChecked == 1 && configuration.timeValue > 0) {
            mainHandler.post {
                if (!running.get()) return@post
                timer?.cancel()
                timer = object : CountDownTimer(configuration.timeValue * 1000L, 1000L) {
                    override fun onTick(millisUntilFinished: Long) {}
                    override fun onFinish() {
                        stop(StopReason.TIME_UP)
                    }
                }.start()
            }
        }
        thread = Thread(this, "SRAutoClickRunner").also { it.start() }
    }

    fun stop(reason: String) {
        if (!running.getAndSet(false)) return
        mainHandler.post {
            timer?.cancel()
            timer = null
        }
        thread?.interrupt()
        thread = null
        mainHandler.post { onStop(reason) }
    }

    fun isRunning(): Boolean = running.get()

    override fun run() {
        mainHandler.post { onStart() }
        if (targets.size == 1) {
            runSingle()
        } else {
            runMulti()
        }
    }

    private fun runSingle() {
        val target = targets[0]
        val cfg = config ?: return
        while (running.get()) {
            dispatch(target)
            if (!running.get()) break
            if (cfg.stopConditionChecked == 2) {
                cycleCount++
                if (cycleCount >= cfg.numberOfCycles.coerceAtLeast(1)) {
                    stop(StopReason.CYCLES_DONE)
                    return
                }
            }
            sleepMs(computeWaitMs(target, cfg.antiDetection))
        }
    }

    private fun runMulti() {
        val cfg = config ?: return
        var idx = 0
        while (running.get()) {
            val target = targets[idx]
            dispatch(target)
            if (!running.get()) break
            idx++
            if (idx >= targets.size) {
                idx = 0
                if (cfg.stopConditionChecked == 2) {
                    cycleCount++
                    if (cycleCount >= cfg.numberOfCycles.coerceAtLeast(1)) {
                        stop(StopReason.CYCLES_DONE)
                        return
                    }
                }
            }
            sleepMs(computeWaitMs(target, cfg.antiDetection))
        }
    }

    private fun computeWaitMs(target: ClickTarget, antiDetection: Boolean): Int {
        val base = (target.delayMs + target.extraDelay).coerceAtLeast(10)
        if (!antiDetection) return base
        val sigma = (base * 0.12).coerceIn(3.0, 55.0)
        val maxShift = (base / 4).coerceAtMost(150)
        val jitter = (nextGaussian() * sigma).roundToInt().coerceIn(-maxShift, maxShift)
        val microPause = if (base >= 80 && Random.nextInt(85) == 0) Random.nextInt(35, 110) else 0
        return (base + jitter + microPause).coerceAtLeast(12)
    }

    private fun nextGaussian(): Double {
        val u1 = Random.nextDouble().coerceIn(1e-7, 1.0)
        val u2 = Random.nextDouble()
        return sqrt(-2.0 * ln(u1)) * cos(2.0 * Math.PI * u2)
    }

    private fun sleepMs(ms: Int) {
        val safe = ms.coerceAtLeast(10)
        try {
            Thread.sleep(safe.toLong())
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
