package com.srautoclick.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ActiveOverlayMode {
    NONE, SINGLE, MULTI, SWIPE
}

object EngineState {
    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    private val _activeMode = MutableStateFlow(ActiveOverlayMode.NONE)
    val activeMode: StateFlow<ActiveOverlayMode> = _activeMode.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _antiDetection = MutableStateFlow(false)
    val antiDetection: StateFlow<Boolean> = _antiDetection.asStateFlow()

    fun setAccessibilityConnected(connected: Boolean) {
        _accessibilityConnected.value = connected
    }

    fun setActiveMode(mode: ActiveOverlayMode) {
        _activeMode.value = mode
        if (mode == ActiveOverlayMode.NONE) {
            _isRunning.value = false
        }
    }

    fun setRunning(running: Boolean) {
        _isRunning.value = running
    }

    fun setAntiDetection(enabled: Boolean) {
        _antiDetection.value = enabled
    }
}
