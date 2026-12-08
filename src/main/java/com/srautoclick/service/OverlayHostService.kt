package com.srautoclick.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.srautoclick.overlay.ClickController

class OverlayHostService : Service() {

    private var controller: ClickController? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        controller?.destroy()
        controller = null
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            WorkerService.ACTION_ENABLE_SINGLE -> switchController(ActiveOverlayMode.SINGLE)
            WorkerService.ACTION_ENABLE_MULTI -> switchController(ActiveOverlayMode.MULTI)
            WorkerService.ACTION_ENABLE_SWIPE -> switchController(ActiveOverlayMode.SWIPE)
            WorkerService.ACTION_DISABLE -> controller?.stopRunning()
            WorkerService.ACTION_CLOSE_BAR -> {
                controller?.destroy()
                controller = null
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun switchController(mode: ActiveOverlayMode) {
        controller?.destroy()
        controller = ClickController(
            context = this,
            accessibilityService = null,
            mode = mode,
            useRootDispatch = true,
            onClosed = {
                controller = null
                stopSelf()
            }
        )
    }

    companion object {
        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, OverlayHostService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }
}
