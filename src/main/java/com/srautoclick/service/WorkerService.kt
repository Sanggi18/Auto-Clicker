package com.srautoclick.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.srautoclick.overlay.ClickController

class WorkerService : AccessibilityService() {

    private var controller: ClickController? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        EngineState.setAccessibilityConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onInterrupt() {
    }

    override fun onDestroy() {
        EngineState.setAccessibilityConnected(false)
        controller?.destroy()
        controller = null
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ENABLE_SINGLE -> switchController(ActiveOverlayMode.SINGLE)
            ACTION_ENABLE_MULTI -> switchController(ActiveOverlayMode.MULTI)
            ACTION_ENABLE_SWIPE -> switchController(ActiveOverlayMode.SWIPE)
            ACTION_DISABLE -> controller?.stopRunning()
            ACTION_CLOSE_BAR -> {
                controller?.destroy()
                controller = null
            }
        }
        return START_STICKY
    }

    private fun switchController(mode: ActiveOverlayMode) {
        controller?.destroy()
        controller = ClickController(
            context = this,
            accessibilityService = this,
            mode = mode,
            useRootDispatch = false,
            onClosed = { controller = null }
        )
    }

    companion object {
        const val ACTION_ENABLE_SINGLE = "enable_single_mode"
        const val ACTION_ENABLE_MULTI = "enable_multi_mode"
        const val ACTION_ENABLE_SWIPE = "enable_swipe_mode"
        const val ACTION_DISABLE = "disable_mode"
        const val ACTION_CLOSE_BAR = "close_controller_bar"

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, WorkerService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }
}
