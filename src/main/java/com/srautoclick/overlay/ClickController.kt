package com.srautoclick.overlay

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.srautoclick.R
import com.srautoclick.data.TargetManager
import com.srautoclick.engine.ClickTarget
import com.srautoclick.engine.DelayUnits
import com.srautoclick.engine.DispatchFn
import com.srautoclick.engine.Runner
import com.srautoclick.engine.StopReason
import com.srautoclick.engine.SwipeTarget
import com.srautoclick.engine.TapTarget
import com.srautoclick.model.Configuration
import com.srautoclick.root.SuInputDispatcher
import com.srautoclick.service.ActiveOverlayMode
import com.srautoclick.service.EngineState
import com.srautoclick.settings.AppLocaleManager
import com.srautoclick.settings.SettingsStore
import com.srautoclick.settings.SwipeDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ClickController(
    private val context: Context,
    private val accessibilityService: AccessibilityService?,
    private val mode: ActiveOverlayMode,
    private val useRootDispatch: Boolean,
    private val onClosed: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val overlayType = OverlayParams.typeFor(useRootDispatch)
    private val density = context.resources.displayMetrics.density
    private val handler = Handler(Looper.getMainLooper())
    private val settingsStore = SettingsStore.get(context)
    private val targetManager = TargetManager(context)
    private val rootDispatcher = if (useRootDispatch) SuInputDispatcher() else null
    private val controllerScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var lastTargetSizeDp = settingsStore.settings.value.targetSizeDp
    private var lastControllerScalePct = settingsStore.settings.value.controllerScalePct

    private var runner: Runner? = null
    private var pendingStartRunnable: Runnable? = null
    private var barView: LinearLayout? = null
    private var barParams: WindowManager.LayoutParams? = null
    private var playGlyph: GlyphButton? = null
    private var eyeGlyph: GlyphButton? = null
    private var pageText: TextView? = null
    private var swipeLineView: SwipeLineView? = null
    private val activeHandles = mutableListOf<PointView>()
    private var targetsVisible = true
    private var destroyed = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                stopRunning(StopReason.SCREEN_OFF)
            }
        }
    }

    init {
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(screenReceiver, filter)
        }
        EngineState.setAntiDetection(settingsStore.settings.value.antiDetection)
        EngineState.setActiveMode(mode)
        setupInitialTargets()
        attachBar()
        renderCurrentPageTargets()
        controllerScope.launch {
            settingsStore.settings.collect { next ->
                if (destroyed) return@collect
                if (next.controllerScalePct != lastControllerScalePct) {
                    lastControllerScalePct = next.controllerScalePct
                    val prevLp = barParams
                    barView?.let { runCatching { windowManager.removeViewImmediate(it) } }
                    barView = null
                    attachBar(prevLp?.x, prevLp?.y)
                }
                if (next.targetSizeDp != lastTargetSizeDp) {
                    lastTargetSizeDp = next.targetSizeDp
                    renderCurrentPageTargets()
                }
            }
        }
    }

    private fun setupInitialTargets() {
        val dm = context.resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        val state = settingsStore.settings.value
        val cfg = when (mode) {
            ActiveOverlayMode.SINGLE -> state.singleConfig
            ActiveOverlayMode.MULTI -> state.multiConfig
            ActiveOverlayMode.SWIPE -> state.swipeConfig
            ActiveOverlayMode.NONE -> state.singleConfig
        }
        val configId = configIdFor(mode)
        targetManager.load(
            Configuration(
                id = configId,
                name = mode.name,
                stopConditionChecked = cfg.stopCondition,
                timeValue = cfg.timeSeconds,
                numberOfCycles = cfg.cycles,
                antiDetection = state.antiDetection
            )
        )
        when (mode) {
            ActiveOverlayMode.SINGLE -> {
                if (targetManager.targets.isEmpty() || targetManager.targets.size > 1 || !targetManager.targets[0].isTap()) {
                    targetManager.targets.clear()
                    targetManager.addTap(w / 2, h / 2, cfg.speedValue, cfg.speedUnit)
                } else {
                    targetManager.targets[0].setDelay(cfg.speedValue, cfg.speedUnit)
                }
            }
            ActiveOverlayMode.MULTI -> {
                if (targetManager.targets.isEmpty()) {
                    targetManager.addTap(w / 2, h / 2, cfg.speedValue, cfg.speedUnit)
                }
            }
            ActiveOverlayMode.SWIPE -> {
                val (sx, sy, ex, ey) = defaultSwipeCoords(w, h, cfg.swipeDirection)
                val durMs = DelayUnits.toMs(cfg.swipeDurationMs, cfg.swipeDurationUnit).coerceAtLeast(100)
                targetManager.targets.clear()
                targetManager.addSwipe(sx, sy, ex, ey, durMs, cfg.speedValue, cfg.speedUnit)
            }
            ActiveOverlayMode.NONE -> Unit
        }
    }

    private fun defaultSwipeCoords(w: Int, h: Int, dir: SwipeDirection): IntArray {
        return when (dir) {
            SwipeDirection.UP -> intArrayOf(w / 2, (h * 0.72f).roundToInt(), w / 2, (h * 0.28f).roundToInt())
            SwipeDirection.DOWN -> intArrayOf(w / 2, (h * 0.28f).roundToInt(), w / 2, (h * 0.72f).roundToInt())
            SwipeDirection.LEFT -> intArrayOf((w * 0.78f).roundToInt(), h / 2, (w * 0.22f).roundToInt(), h / 2)
            SwipeDirection.RIGHT -> intArrayOf((w * 0.22f).roundToInt(), h / 2, (w * 0.78f).roundToInt(), h / 2)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachBar(savedX: Int? = null, savedY: Int? = null) {
        val pct = settingsStore.settings.value.controllerScalePct.coerceIn(100, 300)
        val sizeScale = 1f + ((pct - 100) / 200f) * 1.1f
        val btnSize = (42f * density * sizeScale).roundToInt()
        val padH = (10f * density * sizeScale).roundToInt()
        val padV = (7f * density * sizeScale).roundToInt()
        val dm = context.resources.displayMetrics

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EB1B1E24"))
                cornerRadius = 24f * density
                setStroke((1.2f * density).roundToInt(), Color.parseColor("#33FFFFFF"))
            }
        }

        val playBtn = GlyphButton(context, GlyphType.PLAY, btnSize) {
            if (runner?.isRunning() == true || pendingStartRunnable != null) stopRunning(StopReason.USER_STOP) else startRunning()
        }
        playGlyph = playBtn
        container.addView(playBtn)

        if (mode == ActiveOverlayMode.MULTI) {
            container.addView(GlyphButton(context, GlyphType.ADD_TAP, btnSize) {
                if (runner?.isRunning() == true) return@GlyphButton
                val cfg = settingsStore.settings.value.multiConfig
                val offset = (targetManager.targets.size % 5) * (24 * density).roundToInt()
                targetManager.addTap(dm.widthPixels / 2 + offset, dm.heightPixels / 2 + offset, cfg.speedValue, cfg.speedUnit)
                saveCurrentTargets()
                renderCurrentPageTargets()
            })
            container.addView(GlyphButton(context, GlyphType.ADD_SWIPE, btnSize) {
                if (runner?.isRunning() == true) return@GlyphButton
                val cfg = settingsStore.settings.value.multiConfig
                targetManager.addSwipe(
                    dm.widthPixels / 2,
                    (dm.heightPixels * 0.65f).roundToInt(),
                    dm.widthPixels / 2,
                    (dm.heightPixels * 0.35f).roundToInt(),
                    cfg.swipeDurationMs,
                    cfg.speedValue,
                    cfg.speedUnit
                )
                saveCurrentTargets()
                renderCurrentPageTargets()
            })
            container.addView(GlyphButton(context, GlyphType.REMOVE, btnSize) {
                if (runner?.isRunning() == true || targetManager.targets.size <= 1) return@GlyphButton
                targetManager.removeLast()
                saveCurrentTargets()
                renderCurrentPageTargets()
            })
            container.addView(GlyphButton(context, GlyphType.PREV, btnSize) {
                if (runner?.isRunning() == true) return@GlyphButton
                targetManager.prevPage()
                renderCurrentPageTargets()
            })
            val pageTv = TextView(context).apply {
                setTextColor(Color.WHITE)
                textSize = 12f * sizeScale
                setPadding((4 * density).roundToInt(), 0, (4 * density).roundToInt(), 0)
                setOnClickListener {
                    if (runner?.isRunning() != true) showPageJumpDialog()
                }
            }
            pageText = pageTv
            container.addView(pageTv)
            container.addView(GlyphButton(context, GlyphType.NEXT, btnSize) {
                if (runner?.isRunning() == true) return@GlyphButton
                targetManager.nextPage()
                renderCurrentPageTargets()
            })
        }

        val eyeBtn = GlyphButton(context, GlyphType.EYE, btnSize) {
            if (!targetsVisible && (runner?.isRunning() == true || pendingStartRunnable != null)) {
                stopRunning(StopReason.USER_STOP)
                return@GlyphButton
            }
            applyTargetsVisibility(!targetsVisible)
        }
        eyeGlyph = eyeBtn
        container.addView(eyeBtn)

        container.addView(GlyphButton(context, GlyphType.CLOSE, btnSize) {
            destroy()
            onClosed()
        })

        val dragBtn = GlyphButton(context, GlyphType.DRAG, btnSize) {}
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        dragBtn.setOnTouchListener { _, event ->
            val lp = barParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = lp.x
                    startY = lp.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (event.rawX - downX).toInt()
                    lp.y = startY + (event.rawY - downY).toInt()
                    runCatching { windowManager.updateViewLayout(container, lp) }
                    true
                }
                else -> false
            }
        }
        container.addView(dragBtn)

        val params = OverlayParams.wrapContent(
            overlayType,
            savedX ?: (24 * density).roundToInt(),
            savedY ?: (dm.heightPixels * 0.14f).roundToInt()
        )
        barView = container
        barParams = params
        runCatching { windowManager.addView(container, params) }
        updatePageIndicator()
    }

    private fun renderCurrentPageTargets() {
        clearHandleViews()
        val lineView = ensureSwipeLineView()
        val targetSizeDp = settingsStore.settings.value.targetSizeDp
        val sizePx = (targetSizeDp * density).roundToInt()
        val half = sizePx / 2
        val radiusPx = (targetSizeDp * 0.42f * density).roundToInt()

        val pageItems = targetManager.pageTargets()
        for (target in pageItems) {
            val number = if (mode == ActiveOverlayMode.SINGLE) "" else (target.index + 1).toString()
            when (target) {
                is TapTarget -> {
                    target.radius = radiusPx
                    val lp = OverlayParams.square(overlayType, sizePx, target.x - half, target.y - half)
                    lateinit var pv: PointView
                    pv = PointView(
                        context = context,
                        windowManager = windowManager,
                        params = lp,
                        target = target,
                        badgeText = number,
                        onMoved = {
                            val (cx, cy) = pv.screenCenter()
                            if (cx > 0 || cy > 0) {
                                target.x = cx
                                target.y = cy
                                target.markDirty()
                                saveCurrentTargets()
                            }
                        },
                        onTap = {
                            if (runner?.isRunning() != true) {
                                TargetSettingsDialog.show(context, overlayType, target) {
                                    saveCurrentTargets()
                                }
                            }
                        }
                    )
                    pv.setVisible(targetsVisible)
                    runCatching { windowManager.addView(pv, lp) }
                    activeHandles.add(pv)
                }
                is SwipeTarget -> {
                    val lpStart = OverlayParams.square(overlayType, sizePx, target.x1 - half, target.y1 - half)
                    val lpEnd = OverlayParams.square(overlayType, sizePx, target.x2 - half, target.y2 - half)
                    lateinit var startPv: PointView
                    lateinit var endPv: PointView
                    startPv = PointView(
                        context = context,
                        windowManager = windowManager,
                        params = lpStart,
                        target = target,
                        badgeText = "${number}A",
                        isEndHandle = false,
                        onMoved = {
                            val (cx, cy) = startPv.screenCenter()
                            if (cx > 0 || cy > 0) {
                                target.x1 = cx
                                target.y1 = cy
                                target.markDirty()
                                refreshSwipeLines(lineView)
                                saveCurrentTargets()
                            }
                        },
                        onTap = {
                            if (runner?.isRunning() != true) {
                                TargetSettingsDialog.show(context, overlayType, target) {
                                    saveCurrentTargets()
                                }
                            }
                        }
                    )
                    endPv = PointView(
                        context = context,
                        windowManager = windowManager,
                        params = lpEnd,
                        target = target,
                        badgeText = "${number}B",
                        isEndHandle = true,
                        onMoved = {
                            val (cx, cy) = endPv.screenCenter()
                            if (cx > 0 || cy > 0) {
                                target.x2 = cx
                                target.y2 = cy
                                target.markDirty()
                                refreshSwipeLines(lineView)
                                saveCurrentTargets()
                            }
                        },
                        onTap = {
                            if (runner?.isRunning() != true) {
                                TargetSettingsDialog.show(context, overlayType, target) {
                                    saveCurrentTargets()
                                }
                            }
                        }
                    )
                    startPv.setVisible(targetsVisible)
                    endPv.setVisible(targetsVisible)
                    runCatching { windowManager.addView(startPv, lpStart) }
                    runCatching { windowManager.addView(endPv, lpEnd) }
                    activeHandles.add(startPv)
                    activeHandles.add(endPv)
                }
            }
        }
        refreshSwipeLines(lineView)
        updatePageIndicator()
        reapplyBarOnTop()
    }

    private fun reapplyBarOnTop() {
        val bar = barView ?: return
        val lp = barParams ?: return
        runCatching { windowManager.removeViewImmediate(bar) }
        runCatching { windowManager.addView(bar, lp) }
    }

    private fun ensureSwipeLineView(): SwipeLineView {
        swipeLineView?.let { return it }
        val view = SwipeLineView(context)
        runCatching { windowManager.addView(view, OverlayParams.fullscreen(overlayType)) }
        swipeLineView = view
        return view
    }

    private fun refreshSwipeLines(lineView: SwipeLineView) {
        val segs = targetManager.pageTargets()
            .filterIsInstance<SwipeTarget>()
            .map { SwipeLineView.Segment(it.x1, it.y1, it.x2, it.y2) }
        lineView.visibility = if (targetsVisible && segs.isNotEmpty()) View.VISIBLE else View.GONE
        lineView.updateSegments(segs)
    }

    private fun applyTargetsVisibility(visible: Boolean) {
        targetsVisible = visible
        eyeGlyph?.setActiveTint(if (visible) Color.WHITE else Color.parseColor("#88FFFFFF"))
        val hasSwipes = targetManager.pageTargets().any { it is SwipeTarget }
        swipeLineView?.visibility = if (visible && hasSwipes) View.VISIBLE else View.GONE
        for (h in activeHandles) h.setVisible(visible)
    }

    private fun clearHandleViews() {
        for (pv in activeHandles) {
            runCatching { windowManager.removeViewImmediate(pv) }
        }
        activeHandles.clear()
        swipeLineView?.let {
            it.updateSegments(emptyList())
            it.visibility = View.GONE
        }
    }

    private fun updatePageIndicator() {
        pageText?.text = "${targetManager.currentPage}/${targetManager.pageCount()}"
    }

    private fun showPageJumpDialog() {
        val localized = AppLocaleManager.wrapBaseContext(context)
        val themed = ContextThemeWrapper(localized, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        val input = EditText(themed).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(targetManager.currentPage.toString())
        }
        val dialog = AlertDialog.Builder(themed)
            .setTitle(localized.getString(R.string.page_jump_title))
            .setView(input)
            .setPositiveButton(localized.getString(R.string.save)) { _, _ ->
                val page = input.text.toString().toIntOrNull() ?: return@setPositiveButton
                targetManager.goToPage(page)
                renderCurrentPageTargets()
            }
            .setNegativeButton(localized.getString(R.string.cancel), null)
            .create()
        dialog.window?.setType(overlayType)
        dialog.show()
    }

    private fun startRunning() {
        pendingStartRunnable?.let { handler.removeCallbacks(it) }
        pendingStartRunnable = null

        val state = settingsStore.settings.value
        EngineState.setAntiDetection(state.antiDetection)
        val cfgState = when (mode) {
            ActiveOverlayMode.SINGLE -> state.singleConfig
            ActiveOverlayMode.MULTI -> state.multiConfig
            ActiveOverlayMode.SWIPE -> state.swipeConfig
            ActiveOverlayMode.NONE -> state.singleConfig
        }
        val snapshot = targetManager.pageTargets()
        if (snapshot.isEmpty()) return

        val cfg = Configuration(
            id = configIdFor(mode),
            name = mode.name,
            stopConditionChecked = cfgState.stopCondition,
            timeValue = cfgState.timeSeconds,
            numberOfCycles = cfgState.cycles,
            antiDetection = state.antiDetection
        )

        val dispatchFn: DispatchFn = { target: ClickTarget ->
            if (useRootDispatch) {
                rootDispatcher?.let { target.dispatchRoot(it, EngineState.antiDetection.value) }
            } else {
                accessibilityService?.let { target.dispatchAccessibility(it) }
            }
        }

        for (pv in activeHandles) pv.setTouchable(false)
        applyTargetsVisibility(false)
        EngineState.setRunning(true)
        playGlyph?.setGlyph(GlyphType.PAUSE)

        val newRunner = Runner(
            dispatch = dispatchFn,
            onStart = {},
            onStop = {
                EngineState.setRunning(false)
                playGlyph?.setGlyph(GlyphType.PLAY)
                applyTargetsVisibility(true)
                setHandlesTouchableDelayed(true)
            }
        )
        runner = newRunner

        val startTask = Runnable {
            pendingStartRunnable = null
            if (!destroyed) {
                newRunner.start(snapshot, cfg)
            }
        }
        pendingStartRunnable = startTask
        handler.postDelayed(startTask, 80L)
    }

    fun stopRunning(reason: String = StopReason.USER_STOP) {
        pendingStartRunnable?.let { handler.removeCallbacks(it) }
        pendingStartRunnable = null
        runner?.stop(reason)
        runner = null
        EngineState.setRunning(false)
        playGlyph?.setGlyph(GlyphType.PLAY)
        applyTargetsVisibility(true)
        setHandlesTouchableDelayed(true)
    }

    private fun setHandlesTouchableDelayed(touchable: Boolean) {
        handler.postDelayed({
            if (!destroyed) {
                for (pv in activeHandles) pv.setTouchable(touchable)
            }
        }, 120L)
    }

    private fun saveCurrentTargets() {
        targetManager.save(configIdFor(mode))
    }

    private fun configIdFor(m: ActiveOverlayMode): Int {
        val s = settingsStore.settings.value
        return when (m) {
            ActiveOverlayMode.SINGLE -> s.activeSinglePresetId
            ActiveOverlayMode.MULTI -> s.activeMultiPresetId
            ActiveOverlayMode.SWIPE -> s.activeSwipePresetId
            ActiveOverlayMode.NONE -> s.activeSinglePresetId
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        controllerScope.cancel()
        stopRunning(StopReason.USER_STOP)
        rootDispatcher?.stop()
        runCatching { context.unregisterReceiver(screenReceiver) }
        clearHandleViews()
        swipeLineView?.let { runCatching { windowManager.removeViewImmediate(it) } }
        swipeLineView = null
        barView?.let { runCatching { windowManager.removeViewImmediate(it) } }
        barView = null
        EngineState.setActiveMode(ActiveOverlayMode.NONE)
    }
}

private enum class GlyphType {
    PLAY, PAUSE, ADD_TAP, ADD_SWIPE, REMOVE, PREV, NEXT, EYE, CLOSE, DRAG
}

@SuppressLint("ViewConstructor")
private class GlyphButton(
    context: Context,
    private var glyph: GlyphType,
    private val sizePx: Int,
    onClick: () -> Unit
) : View(context) {

    private var tint = when (glyph) {
        GlyphType.PLAY -> Color.parseColor("#66BB6A")
        GlyphType.PAUSE -> Color.parseColor("#FFA726")
        GlyphType.CLOSE -> Color.parseColor("#EF5350")
        else -> Color.WHITE
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = context.resources.displayMetrics.density * 2.1f
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.FILL
    }

    private val path = Path()

    init {
        val gap = (context.resources.displayMetrics.density * 3f).roundToInt()
        layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
            marginStart = gap
            marginEnd = gap
        }
        isClickable = true
        isFocusable = false
        if (glyph != GlyphType.DRAG) {
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.alpha = 0.55f
                        onClick()
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.alpha = 1f
                        true
                    }
                    else -> true
                }
            }
        }
    }

    fun setGlyph(next: GlyphType) {
        glyph = next
        tint = when (next) {
            GlyphType.PLAY -> Color.parseColor("#66BB6A")
            GlyphType.PAUSE -> Color.parseColor("#FFA726")
            GlyphType.CLOSE -> Color.parseColor("#EF5350")
            else -> Color.WHITE
        }
        strokePaint.color = tint
        fillPaint.color = tint
        invalidate()
    }

    fun setActiveTint(color: Int) {
        tint = color
        strokePaint.color = color
        fillPaint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) * 0.25f
        path.reset()
        when (glyph) {
            GlyphType.PLAY -> {
                path.moveTo(cx - r * 0.55f, cy - r * 0.85f)
                path.lineTo(cx + r * 0.85f, cy)
                path.lineTo(cx - r * 0.55f, cy + r * 0.85f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }
            GlyphType.PAUSE -> {
                val bw = r * 0.36f
                canvas.drawRect(cx - r * 0.65f, cy - r * 0.8f, cx - r * 0.65f + bw, cy + r * 0.8f, fillPaint)
                canvas.drawRect(cx + r * 0.65f - bw, cy - r * 0.8f, cx + r * 0.65f, cy + r * 0.8f, fillPaint)
            }
            GlyphType.ADD_TAP -> {
                canvas.drawLine(cx - r * 0.75f, cy, cx + r * 0.75f, cy, strokePaint)
                canvas.drawLine(cx, cy - r * 0.75f, cx, cy + r * 0.75f, strokePaint)
            }
            GlyphType.ADD_SWIPE -> {
                canvas.drawLine(cx - r * 0.7f, cy + r * 0.6f, cx + r * 0.7f, cy - r * 0.6f, strokePaint)
                canvas.drawLine(cx + r * 0.7f, cy - r * 0.6f, cx + r * 0.1f, cy - r * 0.6f, strokePaint)
                canvas.drawLine(cx + r * 0.7f, cy - r * 0.6f, cx + r * 0.7f, cy, strokePaint)
            }
            GlyphType.REMOVE -> {
                canvas.drawLine(cx - r * 0.7f, cy, cx + r * 0.7f, cy, strokePaint)
            }
            GlyphType.PREV -> {
                path.moveTo(cx + r * 0.35f, cy - r * 0.65f)
                path.lineTo(cx - r * 0.45f, cy)
                path.lineTo(cx + r * 0.35f, cy + r * 0.65f)
                canvas.drawPath(path, strokePaint)
            }
            GlyphType.NEXT -> {
                path.moveTo(cx - r * 0.35f, cy - r * 0.65f)
                path.lineTo(cx + r * 0.45f, cy)
                path.lineTo(cx - r * 0.35f, cy + r * 0.65f)
                canvas.drawPath(path, strokePaint)
            }
            GlyphType.EYE -> {
                canvas.drawCircle(cx, cy, r * 0.7f, strokePaint)
                canvas.drawCircle(cx, cy, r * 0.25f, fillPaint)
            }
            GlyphType.CLOSE -> {
                canvas.drawLine(cx - r * 0.65f, cy - r * 0.65f, cx + r * 0.65f, cy + r * 0.65f, strokePaint)
                canvas.drawLine(cx + r * 0.65f, cy - r * 0.65f, cx - r * 0.65f, cy + r * 0.65f, strokePaint)
            }
            GlyphType.DRAG -> {
                val dotR = sizePx * 0.048f
                val dx = r * 0.42f
                val dy = r * 0.48f
                for (ix in listOf(-1f, 1f)) {
                    for (iy in listOf(-1f, 0f, 1f)) {
                        canvas.drawCircle(cx + ix * dx, cy + iy * dy, dotR, fillPaint)
                    }
                }
            }
        }
    }
}
