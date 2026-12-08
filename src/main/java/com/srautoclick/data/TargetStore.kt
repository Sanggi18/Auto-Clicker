package com.srautoclick.data

import android.content.Context
import com.srautoclick.model.TargetModel
import com.srautoclick.settings.SettingsStore
import org.json.JSONArray
import org.json.JSONObject

object TargetStore {
    fun keyFor(configId: Int): String = "configuration_targets_data_$configId"

    fun save(context: Context, configId: Int, targets: List<TargetModel>) {
        val array = JSONArray()
        for (t in targets) {
            val obj = JSONObject()
            obj.put("type", t.type)
            obj.put("xPos", t.xPos)
            obj.put("yPos", t.yPos)
            obj.put("xPos1", t.xPos1)
            obj.put("yPos1", t.yPos1)
            obj.put("delayValue", t.delayValue)
            obj.put("delayUnit", t.delayUnit)
            obj.put("duration", t.duration)
            array.put(obj)
        }
        SettingsStore.get(context).putRawString(keyFor(configId), array.toString())
    }

    fun load(context: Context, configId: Int): List<TargetModel> {
        val raw = SettingsStore.get(context).getRawString(keyFor(configId))
        if (raw.isEmpty()) return emptyList()
        return try {
            val result = mutableListOf<TargetModel>()
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    TargetModel(
                        type = obj.getInt("type"),
                        xPos = obj.getInt("xPos"),
                        yPos = obj.getInt("yPos"),
                        xPos1 = obj.getInt("xPos1"),
                        yPos1 = obj.getInt("yPos1"),
                        delayValue = obj.getInt("delayValue"),
                        delayUnit = obj.getInt("delayUnit"),
                        duration = obj.getInt("duration")
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}
