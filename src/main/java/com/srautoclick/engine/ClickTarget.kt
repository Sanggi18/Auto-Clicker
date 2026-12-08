package com.srautoclick.engine

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import com.srautoclick.model.TargetModel
import com.srautoclick.root.RootDispatcher
import com.srautoclick.service.EngineState

abstract class ClickTarget {
    var index: Int = 0
    var delayValue: Int = 100
    var delayUnit: Int = 0
    var delayMs: Int = 100
    var extraDelay: Int = 10

    private var cachedGesture: GestureDescription? = null
    private var dirty: Boolean = true

    protected abstract fun buildGesture(): GestureDescription
    abstract fun isTap(): Boolean
    abstract fun toModel(): TargetModel
    abstract fun dispatchRoot(dispatcher: RootDispatcher, antiDetection: Boolean)

    fun setDelay(value: Int, unit: Int) {
        delayValue = value.coerceAtLeast(1)
        delayUnit = unit.coerceIn(0, 2)
        delayMs = DelayUnits.toMs(delayValue, delayUnit)
    }

    fun markDirty() {
        dirty = true
    }

    fun dispatchAccessibility(service: AccessibilityService) {
        if (dirty || cachedGesture == null || EngineState.antiDetection.value) {
            cachedGesture = buildGesture()
            dirty = false
        }
        val gesture = cachedGesture ?: return
        try {
            service.dispatchGesture(gesture, null, null)
        } catch (_: Exception) {
        }
    }
}
