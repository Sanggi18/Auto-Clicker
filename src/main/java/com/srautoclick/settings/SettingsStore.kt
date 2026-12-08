package com.srautoclick.settings

import android.content.Context
import com.srautoclick.R
import com.srautoclick.model.PresetItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode {
    SYSTEM, LIGHT, DARK, AMOLED
}

enum class DispatchMode {
    ACCESSIBILITY, ROOT
}

enum class SwipeDirection {
    UP, DOWN, LEFT, RIGHT
}

data class ModeConfigState(
    val speedValue: Int = 100,
    val speedUnit: Int = 0,
    val stopCondition: Int = 0,
    val timeSeconds: Int = 60,
    val cycles: Int = 10,
    val swipeDirection: SwipeDirection = SwipeDirection.UP,
    val swipeDurationMs: Int = 400,
    val swipeDurationUnit: Int = 0
)

data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageCode: String? = null,
    val dispatchMode: DispatchMode = DispatchMode.ACCESSIBILITY,
    val targetSizeDp: Float = 44f,
    val controllerScalePct: Int = 100,
    val antiDetection: Boolean = true,
    val singleConfig: ModeConfigState = ModeConfigState(speedValue = 100, speedUnit = 0),
    val multiConfig: ModeConfigState = ModeConfigState(speedValue = 300, speedUnit = 0),
    val swipeConfig: ModeConfigState = ModeConfigState(speedValue = 1500, speedUnit = 0, swipeDurationMs = 400),
    val singlePresets: List<PresetItem> = emptyList(),
    val multiPresets: List<PresetItem> = emptyList(),
    val swipePresets: List<PresetItem> = emptyList(),
    val activeSinglePresetId: Int = 100,
    val activeMultiPresetId: Int = 200,
    val activeSwipePresetId: Int = 300
)

class SettingsStore private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("share_prefs", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<SettingsState> = _settings.asStateFlow()

    private fun load(): SettingsState {
        val theme = parseEnum(prefs.getString("theme_mode", ThemeMode.SYSTEM.name), ThemeMode.SYSTEM)
        val dispatch = parseEnum(prefs.getString("dispatch_mode_name", DispatchMode.ACCESSIBILITY.name), DispatchMode.ACCESSIBILITY)
        val singleDef = loadModeConfig("single", 100, 0, 400)
        val multiDef = loadModeConfig("multi", 300, 0, 500)
        val swipeDef = loadModeConfig("swipe", 1500, 0, 400)
        val singlePresets = loadPresets("single", 100, singleDef)
        val multiPresets = loadPresets("multi", 200, multiDef)
        val swipePresets = loadPresets("swipe", 300, swipeDef)
        val singleId = prefs.getInt("single_active_preset", singlePresets.first().id).let { id ->
            if (singlePresets.any { it.id == id }) id else singlePresets.first().id
        }
        val multiId = prefs.getInt("multi_active_preset", multiPresets.first().id).let { id ->
            if (multiPresets.any { it.id == id }) id else multiPresets.first().id
        }
        val swipeId = prefs.getInt("swipe_active_preset", swipePresets.first().id).let { id ->
            if (swipePresets.any { it.id == id }) id else swipePresets.first().id
        }
        return SettingsState(
            themeMode = theme,
            languageCode = prefs.getString("app_language", null),
            dispatchMode = dispatch,
            targetSizeDp = prefs.getFloat("target_size_dp", 44f).coerceIn(28f, 64f),
            controllerScalePct = prefs.getInt("controller_scale_pct", 100).coerceIn(100, 300),
            antiDetection = prefs.getBoolean("anti_detection", true),
            singleConfig = singlePresets.first { it.id == singleId }.config,
            multiConfig = multiPresets.first { it.id == multiId }.config,
            swipeConfig = swipePresets.first { it.id == swipeId }.config,
            singlePresets = singlePresets,
            multiPresets = multiPresets,
            swipePresets = swipePresets,
            activeSinglePresetId = singleId,
            activeMultiPresetId = multiId,
            activeSwipePresetId = swipeId
        )
    }

    private fun loadModeConfig(prefix: String, defSpeed: Int, defUnit: Int, defSwipeDur: Int): ModeConfigState {
        val dir = parseEnum(prefs.getString("${prefix}_swipe_dir", SwipeDirection.UP.name), SwipeDirection.UP)
        val durUnit = prefs.getInt("${prefix}_swipe_dur_unit", 0).coerceIn(0, 2)
        val rawDur = prefs.getInt("${prefix}_swipe_dur", defSwipeDur)
        val safeDur = if (durUnit == 0) rawDur.coerceAtLeast(100) else rawDur.coerceAtLeast(1)
        return ModeConfigState(
            speedValue = prefs.getInt("${prefix}_speed_val", defSpeed).coerceAtLeast(1),
            speedUnit = prefs.getInt("${prefix}_speed_unit", defUnit).coerceIn(0, 2),
            stopCondition = prefs.getInt("${prefix}_stop_cond", 0).coerceIn(0, 2),
            timeSeconds = prefs.getInt("${prefix}_time_sec", 60).coerceAtLeast(1),
            cycles = prefs.getInt("${prefix}_cycles", 10).coerceAtLeast(1),
            swipeDirection = dir,
            swipeDurationMs = safeDur,
            swipeDurationUnit = durUnit
        )
    }

    private fun loadPresets(prefix: String, baseId: Int, fallbackConfig: ModeConfigState): List<PresetItem> {
        val raw = prefs.getString("${prefix}_presets_json", null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val arr = JSONArray(raw)
                val list = mutableListOf<PresetItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dir = parseEnum(o.optString("dir", SwipeDirection.UP.name), SwipeDirection.UP)
                    list.add(
                        PresetItem(
                            id = o.getInt("id"),
                            name = o.getString("name"),
                            config = ModeConfigState(
                                speedValue = o.optInt("speedValue", fallbackConfig.speedValue).coerceAtLeast(1),
                                speedUnit = o.optInt("speedUnit", fallbackConfig.speedUnit).coerceIn(0, 2),
                                stopCondition = o.optInt("stopCondition", 0).coerceIn(0, 2),
                                timeSeconds = o.optInt("timeSeconds", 60).coerceAtLeast(1),
                                cycles = o.optInt("cycles", 10).coerceAtLeast(1),
                                swipeDirection = dir,
                                swipeDurationMs = o.optInt("swipeDurationMs", fallbackConfig.swipeDurationMs).coerceAtLeast(1),
                                swipeDurationUnit = o.optInt("swipeDurationUnit", 0).coerceIn(0, 2)
                            )
                        )
                    )
                }
                list
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        val defList = listOf(PresetItem(id = baseId, name = defaultPresetLabel(), config = fallbackConfig))
        savePresets(prefix, defList)
        return defList
    }

    private fun defaultPresetLabel(): String {
        return AppLocaleManager.wrapBaseContext(appContext).getString(R.string.preset_default)
    }

    private fun savePresets(prefix: String, list: List<PresetItem>) {
        val arr = JSONArray()
        for (p in list) {
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("speedValue", p.config.speedValue)
                    put("speedUnit", p.config.speedUnit)
                    put("stopCondition", p.config.stopCondition)
                    put("timeSeconds", p.config.timeSeconds)
                    put("cycles", p.config.cycles)
                    put("dir", p.config.swipeDirection.name)
                    put("swipeDurationMs", p.config.swipeDurationMs)
                    put("swipeDurationUnit", p.config.swipeDurationUnit)
                }
            )
        }
        prefs.edit().putString("${prefix}_presets_json", arr.toString()).apply()
    }

    private fun <T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return try {
            java.lang.Enum.valueOf(fallback.declaringJavaClass, raw)
        } catch (_: Exception) {
            fallback
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setLanguage(code: String?) {
        if (code == null) prefs.edit().remove("app_language").commit()
        else prefs.edit().putString("app_language", code).commit()
        _settings.value = _settings.value.copy(languageCode = code)
    }

    fun setDispatchMode(mode: DispatchMode) {
        prefs.edit().putString("dispatch_mode_name", mode.name).apply()
        _settings.value = _settings.value.copy(dispatchMode = mode)
    }

    fun setTargetSizeDp(dp: Float) {
        val clamped = dp.coerceIn(28f, 64f)
        prefs.edit().putFloat("target_size_dp", clamped).apply()
        _settings.value = _settings.value.copy(targetSizeDp = clamped)
    }

    fun setControllerScalePct(pct: Int) {
        val clamped = pct.coerceIn(100, 300)
        prefs.edit().putInt("controller_scale_pct", clamped).apply()
        _settings.value = _settings.value.copy(controllerScalePct = clamped)
    }

    fun setAntiDetection(enabled: Boolean) {
        prefs.edit().putBoolean("anti_detection", enabled).apply()
        _settings.value = _settings.value.copy(antiDetection = enabled)
    }

    fun updateSingleConfig(cfg: ModeConfigState) {
        saveModeConfig("single", cfg)
        val cur = _settings.value
        val updatedPresets = cur.singlePresets.map { if (it.id == cur.activeSinglePresetId) it.copy(config = cfg) else it }
        savePresets("single", updatedPresets)
        _settings.value = cur.copy(singleConfig = cfg, singlePresets = updatedPresets)
    }

    fun updateMultiConfig(cfg: ModeConfigState) {
        saveModeConfig("multi", cfg)
        val cur = _settings.value
        val updatedPresets = cur.multiPresets.map { if (it.id == cur.activeMultiPresetId) it.copy(config = cfg) else it }
        savePresets("multi", updatedPresets)
        _settings.value = cur.copy(multiConfig = cfg, multiPresets = updatedPresets)
    }

    fun updateSwipeConfig(cfg: ModeConfigState) {
        saveModeConfig("swipe", cfg)
        val cur = _settings.value
        val updatedPresets = cur.swipePresets.map { if (it.id == cur.activeSwipePresetId) it.copy(config = cfg) else it }
        savePresets("swipe", updatedPresets)
        _settings.value = cur.copy(swipeConfig = cfg, swipePresets = updatedPresets)
    }

    fun selectPreset(modeKey: String, presetId: Int) {
        val cur = _settings.value
        when (modeKey) {
            "single" -> {
                val target = cur.singlePresets.firstOrNull { it.id == presetId } ?: return
                prefs.edit().putInt("single_active_preset", presetId).apply()
                saveModeConfig("single", target.config)
                _settings.value = cur.copy(activeSinglePresetId = presetId, singleConfig = target.config)
            }
            "multi" -> {
                val target = cur.multiPresets.firstOrNull { it.id == presetId } ?: return
                prefs.edit().putInt("multi_active_preset", presetId).apply()
                saveModeConfig("multi", target.config)
                _settings.value = cur.copy(activeMultiPresetId = presetId, multiConfig = target.config)
            }
            "swipe" -> {
                val target = cur.swipePresets.firstOrNull { it.id == presetId } ?: return
                prefs.edit().putInt("swipe_active_preset", presetId).apply()
                saveModeConfig("swipe", target.config)
                _settings.value = cur.copy(activeSwipePresetId = presetId, swipeConfig = target.config)
            }
        }
    }

    fun saveCurrentPreset(modeKey: String) {
        val cur = _settings.value
        when (modeKey) {
            "single" -> {
                val next = cur.singlePresets.map { if (it.id == cur.activeSinglePresetId) it.copy(config = cur.singleConfig) else it }
                savePresets("single", next)
                _settings.value = cur.copy(singlePresets = next)
            }
            "multi" -> {
                val next = cur.multiPresets.map { if (it.id == cur.activeMultiPresetId) it.copy(config = cur.multiConfig) else it }
                savePresets("multi", next)
                _settings.value = cur.copy(multiPresets = next)
            }
            "swipe" -> {
                val next = cur.swipePresets.map { if (it.id == cur.activeSwipePresetId) it.copy(config = cur.swipeConfig) else it }
                savePresets("swipe", next)
                _settings.value = cur.copy(swipePresets = next)
            }
        }
    }

    fun createPreset(modeKey: String, name: String) {
        val clean = name.trim().ifEmpty { return }
        val cur = _settings.value
        when (modeKey) {
            "single" -> {
                val nextId = (cur.singlePresets.maxOfOrNull { it.id } ?: 100) + 1
                val nextList = cur.singlePresets + PresetItem(nextId, clean, cur.singleConfig)
                savePresets("single", nextList)
                prefs.edit().putInt("single_active_preset", nextId).apply()
                _settings.value = cur.copy(singlePresets = nextList, activeSinglePresetId = nextId)
            }
            "multi" -> {
                val nextId = (cur.multiPresets.maxOfOrNull { it.id } ?: 200) + 1
                val nextList = cur.multiPresets + PresetItem(nextId, clean, cur.multiConfig)
                savePresets("multi", nextList)
                prefs.edit().putInt("multi_active_preset", nextId).apply()
                _settings.value = cur.copy(multiPresets = nextList, activeMultiPresetId = nextId)
            }
            "swipe" -> {
                val nextId = (cur.swipePresets.maxOfOrNull { it.id } ?: 300) + 1
                val nextList = cur.swipePresets + PresetItem(nextId, clean, cur.swipeConfig)
                savePresets("swipe", nextList)
                prefs.edit().putInt("swipe_active_preset", nextId).apply()
                _settings.value = cur.copy(swipePresets = nextList, activeSwipePresetId = nextId)
            }
        }
    }

    fun renamePreset(modeKey: String, presetId: Int, newName: String) {
        val clean = newName.trim().ifEmpty { return }
        val cur = _settings.value
        when (modeKey) {
            "single" -> {
                val next = cur.singlePresets.map { if (it.id == presetId) it.copy(name = clean) else it }
                savePresets("single", next)
                _settings.value = cur.copy(singlePresets = next)
            }
            "multi" -> {
                val next = cur.multiPresets.map { if (it.id == presetId) it.copy(name = clean) else it }
                savePresets("multi", next)
                _settings.value = cur.copy(multiPresets = next)
            }
            "swipe" -> {
                val next = cur.swipePresets.map { if (it.id == presetId) it.copy(name = clean) else it }
                savePresets("swipe", next)
                _settings.value = cur.copy(swipePresets = next)
            }
        }
    }

    private fun saveModeConfig(prefix: String, cfg: ModeConfigState) {
        val durUnit = cfg.swipeDurationUnit.coerceIn(0, 2)
        val safeDur = if (durUnit == 0) cfg.swipeDurationMs.coerceAtLeast(100) else cfg.swipeDurationMs.coerceAtLeast(1)
        prefs.edit()
            .putInt("${prefix}_speed_val", cfg.speedValue.coerceAtLeast(1))
            .putInt("${prefix}_speed_unit", cfg.speedUnit.coerceIn(0, 2))
            .putInt("${prefix}_stop_cond", cfg.stopCondition.coerceIn(0, 2))
            .putInt("${prefix}_time_sec", cfg.timeSeconds.coerceAtLeast(1))
            .putInt("${prefix}_cycles", cfg.cycles.coerceAtLeast(1))
            .putString("${prefix}_swipe_dir", cfg.swipeDirection.name)
            .putInt("${prefix}_swipe_dur", safeDur)
            .putInt("${prefix}_swipe_dur_unit", durUnit)
            .apply()
    }

    fun getRawString(key: String, default: String = ""): String {
        return prefs.getString(key, default) ?: default
    }

    fun putRawString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    companion object {
        @Volatile
        private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore {
            return instance ?: synchronized(this) {
                instance ?: SettingsStore(context).also { instance = it }
            }
        }
    }
}
