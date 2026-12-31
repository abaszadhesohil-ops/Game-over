package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SaveLoadResult(
    val saveData: SaveData,
    val wasCorrupted: Boolean,
    val migratedFromV1: Boolean,
    val restoredFromBackup: Boolean,
    val upgradedFromVersionName: String?,
    val lastBackupTimeMs: Long
)

class SaveManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var wasCorrupted: Boolean = false
        private set

    var lastBackupTimeMs: Long
        get() = prefs.getLong(KEY_LAST_BACKUP_TIME_MS, 0L)
        private set(value) {
            prefs.edit().putLong(KEY_LAST_BACKUP_TIME_MS, value).apply()
        }

    fun load(
        currentVersionCode: Int = 1,
        currentVersionName: String = "1.0"
    ): SaveLoadResult {
        wasCorrupted = false
        val vault = loadVault()
        val prevAppVersionCode = prefs.getInt(KEY_LAST_APP_VERSION_CODE, 0)
        val prevAppVersionName = prefs.getString(KEY_LAST_APP_VERSION_NAME, null)

        val primaryRaw = prefs.getString(KEY_SAVE_V2, null)
        val backupRaw = prefs.getString(KEY_SAVE_BACKUP, null)
        val legacyV1Raw = prefs.getString(KEY_SAVE_V1, null)

        var parsed: SaveData? = null
        var migratedFromV1 = false
        var restoredFromBackup = false
        var corruptionDetected = false

        if (primaryRaw != null) {
            parsed = parseSaveObject(primaryRaw)
            if (parsed == null) corruptionDetected = true
        }

        if (parsed == null && backupRaw != null) {
            val fromBackup = parseSaveObject(backupRaw)
            if (fromBackup != null) {
                parsed = fromBackup
                restoredFromBackup = true
            } else {
                corruptionDetected = true
            }
        }

        if (parsed == null && legacyV1Raw != null) {
            val fromV1 = parseSaveObject(legacyV1Raw)
            if (fromV1 != null) {
                parsed = fromV1.copy(version = CURRENT_SAVE_VERSION)
                migratedFromV1 = true
            } else {
                corruptionDetected = true
            }
        }

        // Only surface corruption modal if we couldn't recover anything valid from primary, backup, or v1.
        wasCorrupted = corruptionDetected && parsed == null

        val base = parsed ?: SaveData(
            version = CURRENT_SAVE_VERSION,
            lastAppVersionCode = currentVersionCode,
            lastAppVersionName = currentVersionName
        )

        val mergedWithVault = applyVaultToSave(base, vault).copy(
            version = CURRENT_SAVE_VERSION,
            settings = base.settings.copy(landscapeMode = false),
            lastAppVersionCode = currentVersionCode,
            lastAppVersionName = currentVersionName
        )

        val upgradedFrom = when {
            prevAppVersionCode in 1 until currentVersionCode -> prevAppVersionName ?: "1.0"
            parsed != null && parsed.lastAppVersionCode in 1 until currentVersionCode -> parsed.lastAppVersionName
            else -> null
        }

        // Persist upgraded/migrated/recovered state immediately so double-buffer & vault stay synced.
        if (migratedFromV1 || restoredFromBackup || upgradedFrom != null || parsed != null || hasAnyVaultData(vault)) {
            saveInternal(mergedWithVault, vault, updateTimestamp = false)
            prefs.edit()
                .putInt(KEY_LAST_APP_VERSION_CODE, currentVersionCode)
                .putString(KEY_LAST_APP_VERSION_NAME, currentVersionName)
                .apply()
        } else {
            prefs.edit()
                .putInt(KEY_LAST_APP_VERSION_CODE, currentVersionCode)
                .putString(KEY_LAST_APP_VERSION_NAME, currentVersionName)
                .apply()
        }

        return SaveLoadResult(
            saveData = mergedWithVault,
            wasCorrupted = wasCorrupted,
            migratedFromV1 = migratedFromV1,
            restoredFromBackup = restoredFromBackup,
            upgradedFromVersionName = upgradedFrom,
            lastBackupTimeMs = lastBackupTimeMs
        )
    }

    fun save(data: SaveData) {
        val currentVault = loadVault()
        val updatedVault = mergeVault(currentVault, data)
        val normalized = applyVaultToSave(data, updatedVault).copy(version = CURRENT_SAVE_VERSION)
        saveInternal(normalized, updatedVault, updateTimestamp = false)
    }

    fun mergeWithVault(data: SaveData): SaveData {
        val vault = loadVault()
        return applyVaultToSave(data, vault).copy(version = CURRENT_SAVE_VERSION)
    }

    fun loadVault(): AchievementsVault {
        val raw = prefs.getString(KEY_VAULT, null) ?: return AchievementsVault()
        return try {
            val o = JSONObject(raw)
            AchievementsVault(
                endingsUnlocked = readIntSet(o.optJSONArray("endings")),
                diaryPagesUnlocked = readIntSet(o.optJSONArray("diary")),
                maxBanished = o.optInt("maxBanished", 0).coerceAtLeast(0),
                maxServed = o.optInt("maxServed", 0).coerceAtLeast(0),
                bestCoins = o.optInt("bestCoins", 500).coerceAtLeast(0),
                hasBasementKeyEver = o.optBoolean("hasBasementKeyEver", false)
            )
        } catch (_: Exception) {
            AchievementsVault()
        }
    }

    fun verifyAndCreateProtectedSnapshot(
        current: SaveData,
        versionCode: Int,
        versionName: String
    ): UpdateBackupStatus {
        val vault = mergeVault(loadVault(), current)
        val normalized = applyVaultToSave(current, vault).copy(
            version = CURRENT_SAVE_VERSION,
            lastAppVersionCode = versionCode,
            lastAppVersionName = versionName
        )
        val nowMs = System.currentTimeMillis()
        saveInternal(normalized, vault, updateTimestamp = true, timestampMs = nowMs)
        prefs.edit()
            .putInt(KEY_LAST_APP_VERSION_CODE, versionCode)
            .putString(KEY_LAST_APP_VERSION_NAME, versionName)
            .apply()

        val primaryOk = prefs.getString(KEY_SAVE_V2, null)?.let { parseSaveObject(it) != null } == true
        val backupOk = prefs.getString(KEY_SAVE_BACKUP, null)?.let { parseSaveObject(it) != null } == true
        val vaultOk = prefs.getString(KEY_VAULT, null) != null

        return if (primaryOk && backupOk && vaultOk) {
            UpdateBackupStatus(
                appVersionName = versionName,
                appVersionCode = versionCode,
                saveSchemaVersion = CURRENT_SAVE_VERSION,
                lastBackupTimeMs = nowMs,
                vaultProtected = true,
                statusMessage = "نسخه ${versionName} به‌روز است. همه‌ی دستاوردها در گاوصندوق و نسخه‌ی پشتیبان قفل شدند.",
                isError = false
            )
        } else {
            UpdateBackupStatus(
                appVersionName = versionName,
                appVersionCode = versionCode,
                saveSchemaVersion = CURRENT_SAVE_VERSION,
                lastBackupTimeMs = lastBackupTimeMs,
                vaultProtected = vaultOk,
                statusMessage = "بررسی پشتیبان با خطا مواجه شد. لطفاً فایل پشتیبان خارجی ذخیره کنید.",
                isError = true
            )
        }
    }

    fun exportBackupJson(
        data: SaveData,
        versionCode: Int,
        versionName: String
    ): String {
        val vault = mergeVault(loadVault(), data)
        val normalized = applyVaultToSave(data, vault).copy(
            version = CURRENT_SAVE_VERSION,
            lastAppVersionCode = versionCode,
            lastAppVersionName = versionName
        )
        val nowMs = System.currentTimeMillis()
        saveInternal(normalized, vault, updateTimestamp = true, timestampMs = nowMs)

        return JSONObject().apply {
            put("format", BACKUP_FORMAT_TAG)
            put("schemaVersion", CURRENT_SAVE_VERSION)
            put("appVersionCode", versionCode)
            put("appVersionName", versionName)
            put("exportedAtMs", nowMs)
            put("save", encodeSave(normalized))
            put("vault", encodeVault(vault))
        }.toString(2)
    }

    fun importAndMergeBackupJson(
        raw: String,
        current: SaveData,
        currentVersionCode: Int,
        currentVersionName: String
    ): Result<SaveData> {
        return try {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > MAX_BACKUP_CHARS) {
                return Result.failure(IllegalArgumentException("فایل پشتیبان خالی یا بیش از حد بزرگ است."))
            }
            val root = JSONObject(trimmed)

            val incomingSave: SaveData
            val incomingVault: AchievementsVault

            if (root.optString("format") == BACKUP_FORMAT_TAG && root.has("save")) {
                val saveObj = root.getJSONObject("save")
                incomingSave = parseSaveObject(saveObj.toString())
                    ?: return Result.failure(IllegalArgumentException("بخش ذخیره در فایل پشتیبان معتبر نیست."))
                incomingVault = if (root.has("vault")) {
                    parseVaultObject(root.getJSONObject("vault"))
                } else {
                    mergeVault(AchievementsVault(), incomingSave)
                }
            } else if (root.has("version")) {
                // Allow importing a raw v1/v2 save JSON directly as well
                incomingSave = parseSaveObject(trimmed)
                    ?: return Result.failure(IllegalArgumentException("ساختار فایل ذخیره معتبر نیست."))
                incomingVault = mergeVault(AchievementsVault(), incomingSave)
            } else {
                return Result.failure(IllegalArgumentException("این فایل پشتیبان معتبر «شیفت هفتم» نیست."))
            }

            // Never shrink achievements: union endings/diary, take max counters.
            val currentVault = loadVault()
            val combinedVault = AchievementsVault(
                endingsUnlocked = currentVault.endingsUnlocked + incomingVault.endingsUnlocked + incomingSave.endingsUnlocked + current.endingsUnlocked,
                diaryPagesUnlocked = currentVault.diaryPagesUnlocked + incomingVault.diaryPagesUnlocked + incomingSave.diaryPagesUnlocked + current.diaryPagesUnlocked,
                maxBanished = maxOf(currentVault.maxBanished, incomingVault.maxBanished, incomingSave.banishedCount, current.banishedCount),
                maxServed = maxOf(currentVault.maxServed, incomingVault.maxServed, incomingSave.totalServed, current.totalServed),
                bestCoins = maxOf(currentVault.bestCoins, incomingVault.bestCoins, incomingSave.bestCoins, current.bestCoins, incomingSave.coins, current.coins),
                hasBasementKeyEver = currentVault.hasBasementKeyEver || incomingVault.hasBasementKeyEver || incomingSave.hasBasementKey || current.hasBasementKey
            )

            // Restore active run if current has none, or if backup is at a higher night/more progress.
            val preferIncomingRun = (!current.hasActiveContinue && incomingSave.hasActiveContinue) ||
                (incomingSave.hasActiveContinue && incomingSave.night >= current.night)

            val runBase = if (preferIncomingRun) incomingSave else current
            val merged = applyVaultToSave(runBase, combinedVault).copy(
                version = CURRENT_SAVE_VERSION,
                settings = current.settings.copy(landscapeMode = false),
                warningAccepted = current.warningAccepted || incomingSave.warningAccepted,
                hasBasementKey = current.hasBasementKey || incomingSave.hasBasementKey,
                lastAppVersionCode = currentVersionCode,
                lastAppVersionName = currentVersionName
            )

            saveInternal(merged, combinedVault, updateTimestamp = true)
            wasCorrupted = false
            Result.success(merged)
        } catch (_: Exception) {
            Result.failure(IllegalArgumentException("خواندن فایل پشتیبان ممکن نشد. از صحت فایل مطمئن شوید."))
        }
    }

    fun clearCorruptedAndReset(existingSettings: GameSettings, endings: Set<Int>): SaveData {
        wasCorrupted = false
        val existingVault = loadVault()
        val combinedEndings = existingVault.endingsUnlocked + endings
        val updatedVault = existingVault.copy(endingsUnlocked = combinedEndings)
        val fresh = SaveData(
            version = CURRENT_SAVE_VERSION,
            settings = existingSettings.copy(landscapeMode = false),
            endingsUnlocked = combinedEndings,
            diaryPagesUnlocked = updatedVault.diaryPagesUnlocked,
            banishedCount = updatedVault.maxBanished,
            totalServed = updatedVault.maxServed,
            bestCoins = updatedVault.bestCoins,
            warningAccepted = true,
            hasActiveContinue = false
        )
        saveInternal(fresh, updatedVault, updateTimestamp = false)
        return fresh
    }

    private fun saveInternal(
        data: SaveData,
        vault: AchievementsVault,
        updateTimestamp: Boolean,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val encodedSave = encodeSave(data).toString()
        val encodedVault = encodeVault(vault).toString()
        val editor = prefs.edit()
            .putString(KEY_SAVE_V2, encodedSave)
            .putString(KEY_SAVE_BACKUP, encodedSave)
            .putString(KEY_VAULT, encodedVault)
        if (updateTimestamp) {
            editor.putLong(KEY_LAST_BACKUP_TIME_MS, timestampMs)
        }
        editor.apply()
    }

    private fun parseSaveObject(raw: String): SaveData? {
        return try {
            val o = JSONObject(raw)
            if (!o.has("version")) return null
            val diary = readIntSet(o.optJSONArray("diary"))
            val endings = readIntSet(o.optJSONArray("endings"))

            val sObj = o.optJSONObject("settings") ?: JSONObject()
            val qName = sObj.optString("graphicsQuality", GraphicsQuality.MEDIUM.name)
            val quality = GraphicsQuality.entries.firstOrNull { it.name == qName } ?: GraphicsQuality.MEDIUM
            val coins = o.optInt("coins", 500).coerceAtLeast(-2000)

            SaveData(
                version = o.optInt("version", 1),
                night = o.optInt("night", 1).coerceIn(1, 7),
                coins = coins,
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
                    masterVolume = sObj.optDouble("masterVolume", 0.8).toFloat().coerceIn(0f, 1f),
                    landscapeMode = false
                ),
                warningAccepted = o.optBoolean("warningAccepted", false),
                hasBasementKey = o.optBoolean("hasBasementKey", false),
                banishedCount = o.optInt("banishedCount", 0).coerceAtLeast(0),
                totalServed = o.optInt("totalServed", 0).coerceAtLeast(0),
                hasActiveContinue = o.optBoolean("hasActiveContinue", false),
                bestCoins = o.optInt("bestCoins", coins).coerceAtLeast(coins).coerceAtLeast(0),
                lastAppVersionCode = o.optInt("lastAppVersionCode", 1).coerceAtLeast(1),
                lastAppVersionName = o.optString("lastAppVersionName", "1.0").ifBlank { "1.0" }
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseVaultObject(o: JSONObject): AchievementsVault {
        return AchievementsVault(
            endingsUnlocked = readIntSet(o.optJSONArray("endings")),
            diaryPagesUnlocked = readIntSet(o.optJSONArray("diary")),
            maxBanished = o.optInt("maxBanished", 0).coerceAtLeast(0),
            maxServed = o.optInt("maxServed", 0).coerceAtLeast(0),
            bestCoins = o.optInt("bestCoins", 500).coerceAtLeast(0),
            hasBasementKeyEver = o.optBoolean("hasBasementKeyEver", false)
        )
    }

    private fun encodeSave(data: SaveData): JSONObject = JSONObject().apply {
        put("version", CURRENT_SAVE_VERSION)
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
        put("bestCoins", data.bestCoins)
        put("lastAppVersionCode", data.lastAppVersionCode)
        put("lastAppVersionName", data.lastAppVersionName)
        put("settings", JSONObject().apply {
            put("graphicsQuality", data.settings.graphicsQuality.name)
            put("scareIntensity", data.settings.scareIntensity.toDouble())
            put("reduceFlashing", data.settings.reduceFlashing)
            put("vibrationEnabled", data.settings.vibrationEnabled)
            put("masterVolume", data.settings.masterVolume.toDouble())
            put("landscapeMode", data.settings.landscapeMode)
        })
    }

    private fun encodeVault(vault: AchievementsVault): JSONObject = JSONObject().apply {
        put("endings", JSONArray(vault.endingsUnlocked.toList().sorted()))
        put("diary", JSONArray(vault.diaryPagesUnlocked.toList().sorted()))
        put("maxBanished", vault.maxBanished)
        put("maxServed", vault.maxServed)
        put("bestCoins", vault.bestCoins)
        put("hasBasementKeyEver", vault.hasBasementKeyEver)
    }

    private fun mergeVault(vault: AchievementsVault, data: SaveData): AchievementsVault {
        return AchievementsVault(
            endingsUnlocked = vault.endingsUnlocked + data.endingsUnlocked,
            diaryPagesUnlocked = vault.diaryPagesUnlocked + data.diaryPagesUnlocked,
            maxBanished = maxOf(vault.maxBanished, data.banishedCount),
            maxServed = maxOf(vault.maxServed, data.totalServed),
            bestCoins = maxOf(vault.bestCoins, data.bestCoins, data.coins),
            hasBasementKeyEver = vault.hasBasementKeyEver || data.hasBasementKey
        )
    }

    private fun applyVaultToSave(data: SaveData, vault: AchievementsVault): SaveData {
        return data.copy(
            endingsUnlocked = data.endingsUnlocked + vault.endingsUnlocked,
            diaryPagesUnlocked = data.diaryPagesUnlocked + vault.diaryPagesUnlocked,
            banishedCount = maxOf(data.banishedCount, vault.maxBanished),
            totalServed = maxOf(data.totalServed, vault.maxServed),
            bestCoins = maxOf(data.bestCoins, vault.bestCoins, data.coins)
        )
    }

    private fun hasAnyVaultData(vault: AchievementsVault): Boolean {
        return vault.endingsUnlocked.isNotEmpty() ||
            vault.diaryPagesUnlocked.isNotEmpty() ||
            vault.maxBanished > 0 ||
            vault.maxServed > 0 ||
            vault.hasBasementKeyEver
    }

    private fun readIntSet(arr: JSONArray?): Set<Int> {
        if (arr == null) return emptySet()
        val out = mutableSetOf<Int>()
        for (i in 0 until arr.length()) {
            val v = arr.optInt(i, -1)
            if (v >= 0) out.add(v)
        }
        return out
    }

    companion object {
        const val PREFS_NAME = "seventh_shift_save"
        const val CURRENT_SAVE_VERSION = 2
        const val KEY_SAVE_V1 = "save_json_v1"
        const val KEY_SAVE_V2 = "save_json_v2"
        const val KEY_SAVE_BACKUP = "save_backup_json"
        const val KEY_VAULT = "achievements_vault_json"
        const val KEY_LAST_APP_VERSION_CODE = "last_app_version_code"
        const val KEY_LAST_APP_VERSION_NAME = "last_app_version_name"
        const val KEY_LAST_BACKUP_TIME_MS = "last_backup_time_ms"
        const val BACKUP_FORMAT_TAG = "seventh_shift_backup"
        private const val MAX_BACKUP_CHARS = 512_000
    }
}
