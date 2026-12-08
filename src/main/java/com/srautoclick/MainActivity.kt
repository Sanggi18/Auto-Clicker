package com.srautoclick

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.srautoclick.root.ModeSwitch
import com.srautoclick.service.ActiveOverlayMode
import com.srautoclick.service.EngineState
import com.srautoclick.service.OverlayHostService
import com.srautoclick.service.WorkerService
import com.srautoclick.settings.AppLocaleManager
import com.srautoclick.settings.DispatchMode
import com.srautoclick.settings.SettingsStore
import com.srautoclick.ui.HomeScreen
import com.srautoclick.ui.SettingsScreen
import com.srautoclick.ui.theme.SRAutoClickTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var settingsStore: SettingsStore
    private val accessibilityReadyState = mutableStateOf(false)
    private val overlayReadyState = mutableStateOf(false)

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocaleManager.wrapBaseContext(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settingsStore = SettingsStore.get(this)
        refreshPermissionFlags()

        setContent {
            val settings by settingsStore.settings.collectAsStateWithLifecycle()
            val activeMode by EngineState.activeMode.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            val currentConfig = LocalConfiguration.current
            val localizedContext = remember(settings.languageCode, currentConfig) {
                AppLocaleManager.createLocalizedContext(this@MainActivity, settings.languageCode)
            }
            var showSettings by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(settings.dispatchMode) {
                if (settings.dispatchMode == DispatchMode.ROOT && !overlayReadyState.value) {
                    val granted = withContext(Dispatchers.IO) { ModeSwitch.grantOverlayWithRoot(this@MainActivity) }
                    if (granted) refreshPermissionFlags()
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration
            ) {
                SRAutoClickTheme(themeMode = settings.themeMode) {
                    if (showSettings) {
                        SettingsScreen(
                            settingsStore = settingsStore,
                            accessibilityReady = accessibilityReadyState.value,
                            overlayReady = overlayReadyState.value,
                            onRequestOverlayPermission = ::openOverlaySettings,
                            onRequestAccessibility = ::openAccessibilitySettings,
                            onRefreshPermissions = ::refreshPermissionFlags,
                            onStopActiveOverlay = { stopActiveOverlay(settings.dispatchMode) },
                            onLanguageChanged = { recreate() },
                            onBack = { showSettings = false }
                        )
                    } else {
                        HomeScreen(
                            settings = settings,
                            activeMode = activeMode,
                            accessibilityReady = accessibilityReadyState.value,
                            overlayReady = overlayReadyState.value,
                            onStartMode = { mode ->
                                scope.launch {
                                    launchMode(mode, settings.dispatchMode, localizedContext)
                                }
                            },
                            onStopMode = { stopActiveOverlay(settings.dispatchMode) },
                            onSingleConfigChange = settingsStore::updateSingleConfig,
                            onMultiConfigChange = settingsStore::updateMultiConfig,
                            onSwipeConfigChange = settingsStore::updateSwipeConfig,
                            onSelectPreset = settingsStore::selectPreset,
                            onSavePreset = settingsStore::saveCurrentPreset,
                            onCreatePreset = settingsStore::createPreset,
                            onRenamePreset = settingsStore::renamePreset,
                            onTargetSizeChange = settingsStore::setTargetSizeDp,
                            onControllerScaleChange = settingsStore::setControllerScalePct,
                            onAntiDetectionChange = {
                                settingsStore.setAntiDetection(it)
                                EngineState.setAntiDetection(it)
                            },
                            onOpenPermissionSettings = {
                                if (settings.dispatchMode == DispatchMode.ROOT) {
                                    scope.launch {
                                        val granted = withContext(Dispatchers.IO) {
                                            ModeSwitch.grantOverlayWithRoot(this@MainActivity)
                                        }
                                        refreshPermissionFlags()
                                        if (!granted) openOverlaySettings()
                                    }
                                } else {
                                    openAccessibilitySettings()
                                }
                            },
                            onSettingsClick = { showSettings = true }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionFlags()
    }

    private fun refreshPermissionFlags() {
        accessibilityReadyState.value = ModeSwitch.isAccessibilityEnabled(this)
        overlayReadyState.value = ModeSwitch.hasOverlayPermission(this)
    }

    private suspend fun launchMode(mode: ActiveOverlayMode, dispatchMode: DispatchMode, uiContext: Context) {
        val action = when (mode) {
            ActiveOverlayMode.SINGLE -> WorkerService.ACTION_ENABLE_SINGLE
            ActiveOverlayMode.MULTI -> WorkerService.ACTION_ENABLE_MULTI
            ActiveOverlayMode.SWIPE -> WorkerService.ACTION_ENABLE_SWIPE
            ActiveOverlayMode.NONE -> return
        }
        if (dispatchMode == DispatchMode.ROOT) {
            val hasOverlay = overlayReadyState.value || withContext(Dispatchers.IO) {
                ModeSwitch.grantOverlayWithRoot(this@MainActivity)
            }.also { refreshPermissionFlags() }
            if (!hasOverlay) {
                Toast.makeText(uiContext, uiContext.getString(R.string.overlay_permission_needed), Toast.LENGTH_SHORT).show()
                openOverlaySettings()
                return
            }
            OverlayHostService.sendAction(this, action)
        } else {
            if (!ModeSwitch.isAccessibilityEnabled(this)) {
                Toast.makeText(uiContext, uiContext.getString(R.string.accessibility_needed), Toast.LENGTH_SHORT).show()
                openAccessibilitySettings()
                return
            }
            WorkerService.sendAction(this, action)
        }
    }

    private fun stopActiveOverlay(dispatchMode: DispatchMode) {
        if (EngineState.activeMode.value == ActiveOverlayMode.NONE) return
        if (dispatchMode == DispatchMode.ROOT) {
            OverlayHostService.sendAction(this, WorkerService.ACTION_CLOSE_BAR)
        } else {
            WorkerService.sendAction(this, WorkerService.ACTION_CLOSE_BAR)
        }
    }

    private fun openAccessibilitySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun openOverlaySettings() {
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }
}
