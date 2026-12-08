package com.srautoclick.root

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.srautoclick.service.EngineState
import com.srautoclick.service.WorkerService

object ModeSwitch {
    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun grantOverlayWithRoot(context: Context): Boolean {
        if (hasOverlayPermission(context)) return true
        return try {
            val pkg = context.packageName
            val proc = Runtime.getRuntime().exec(
                arrayOf("su", "-c", "appops set $pkg SYSTEM_ALERT_WINDOW allow")
            )
            proc.waitFor()
            hasOverlayPermission(context)
        } catch (_: Exception) {
            false
        }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        if (EngineState.accessibilityConnected.value) return true
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        val list = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return list.any {
            it.resolveInfo?.serviceInfo?.packageName == context.packageName &&
                it.resolveInfo?.serviceInfo?.name == WorkerService::class.java.name
        }
    }

    fun isRootAvailable(): Boolean {
        return SuInputDispatcher().isAvailable()
    }
}
