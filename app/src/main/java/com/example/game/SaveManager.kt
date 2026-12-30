package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class SaveManager(context: Context) {
    private val prefs = context.getSharedPreferences("seventh_shift_save", Context.MODE_PRIVATE)
    private val key = "save_json_v1"

    var wasCorrupted: Boolean = false
        private set

    fun load(): SaveData {
        wasCorrupted = false
        val raw = prefs.getString(key, null) ?: return SaveData()
        return try {
            val o = JSONObject(raw)
            if (!o.has("version")) {
                wasCorrupted = true
                return SaveData()
            }
            val diary = mutableSetOf<Int>()
            val diaryArr = o.optJSONArray("diary") ?: JSONArray()
            for (i in 0 until diaryArr.length()) diary.add(diaryArr.getInt(i))

            val endings = mutableSetOf<Int>()
            val endArr = o.optJSONArray("endings") ?: JSONArray()
            for (i in 0 until endArr.length()) endings.add(endArr.getInt(i))

            val sObj = o.optJSONObject("settings") ?: JSONObject()
            val qName = sObj.optString("graphicsQuality", GraphicsQuality.MEDIUM.name)
            val quality = GraphicsQuality.entries.firstOrNull { it.name == qName } ?: GraphicsQuality.MEDIUM

            val night = o.optInt("night", 1).coerceIn(1, 7)
            SaveData(
                version = o.optInt("version", 1),
                night = night,
                coins = o.optInt("coins", 500).coerceAtLeast(-2000),
                sanity = o.optInt("sanity", 100).coerceIn(0, 100),
                damage = o.optInt("damage", 0).coerceIn(0, 100),
                trust = o.optInt("trust", 50).coerceIn(0, 100),
                diaryPagesUnlocked = diary,
                endingsUnlocked = endings,
                settings = GameSettings(
                    graphicsQuality = quality,
                    scareIntensity = sObj.optDouble("scareIntensity", 0.85).toFloat().coerceIn(0.2f, 1f),
                    reduceFlashing = sObj.optBoolean("reduceFlashing", false),
                    vibrationEnabled = sObj.optBoolean("vibrationEnabled", true),
                    masterVolume = sObj.optDouble("masterVolume", 0.8).toFloat().coerceIn(0f, 1f)
                ),
                warningAccepted = o.optBoolean("warningAccepted", false),
                hasBasementKey = o.optBoolean("hasBasementKey", false),
                banishedCount = o.optInt("banishedCount", 0),
                totalServed = o.optInt("totalServed", 0),
                hasActiveContinue = o.optBoolean("hasActiveContinue", false)
            )
        } catch (_: Exception) {
            wasCorrupted = true
            SaveData()
        }
    }

    fun save(data: SaveData) {
        val o = JSONObject().apply {
            put("version", data.version)
            put("night", data.night)
            put("coins", data.coins)
            put("sanity", data.sanity)
            put("damage", data.damage)
            put("trust", data.trust)
            put("diary", JSONArray(data.diaryPagesUnlocked.toList().sorted()))
            put("endings", JSONArray(data.endingsUnlocked.toList().sorted()))
            put("warningAccepted", data.warningAccepted)
            put("hasBasementKey", data.hasBasementKey)
            put("banishedCount", data.banishedCount)
            put("totalServed", data.totalServed)
            put("hasActiveContinue", data.hasActiveContinue)
            put("settings", JSONObject().apply {
                put("graphicsQuality", data.settings.graphicsQuality.name)
                put("scareIntensity", data.settings.scareIntensity.toDouble())
                put("reduceFlashing", data.settings.reduceFlashing)
                put("vibrationEnabled", data.settings.vibrationEnabled)
                put("masterVolume", data.settings.masterVolume.toDouble())
            })
        }
        prefs.edit().putString(key, o.toString()).apply()
    }

    fun clearCorruptedAndReset(existingSettings: GameSettings, endings: Set<Int>): SaveData {
        wasCorrupted = false
        val fresh = SaveData(
            settings = existingSettings,
            endingsUnlocked = endings,
            warningAccepted = true,
            hasActiveContinue = false
        )
        save(fresh)
        return fresh
    }
}
