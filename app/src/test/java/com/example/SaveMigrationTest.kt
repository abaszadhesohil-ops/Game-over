package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameSettings
import com.example.game.GraphicsQuality
import com.example.game.SaveData
import com.example.game.SaveManager
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SaveMigrationTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SaveManager.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun migratesLegacyV1SaveWithoutLosingAchievements() {
        val prefs = context.getSharedPreferences(SaveManager.PREFS_NAME, Context.MODE_PRIVATE)
        val v1Json = JSONObject().apply {
            put("version", 1)
            put("night", 4)
            put("coins", 1850)
            put("sanity", 62)
            put("damage", 15)
            put("trust", 73)
            put("diary", JSONArray(listOf(1, 2, 3)))
            put("endings", JSONArray(listOf(2, 5)))
            put("warningAccepted", true)
            put("hasBasementKey", true)
            put("banishedCount", 3)
            put("totalServed", 14)
            put("hasActiveContinue", true)
            put("settings", JSONObject().apply {
                put("graphicsQuality", GraphicsQuality.HIGH.name)
                put("landscapeMode", true)
            })
        }
        prefs.edit().putString(SaveManager.KEY_SAVE_V1, v1Json.toString()).commit()

        val manager = SaveManager(context)
        val result = manager.load(currentVersionCode = 2, currentVersionName = "1.1")

        assertTrue(result.migratedFromV1)
        assertFalse(result.wasCorrupted)
        assertEquals(SaveManager.CURRENT_SAVE_VERSION, result.saveData.version)
        assertEquals(4, result.saveData.night)
        assertEquals(1850, result.saveData.coins)
        assertEquals(setOf(1, 2, 3), result.saveData.diaryPagesUnlocked)
        assertEquals(setOf(2, 5), result.saveData.endingsUnlocked)
        assertEquals(3, result.saveData.banishedCount)
        assertEquals(14, result.saveData.totalServed)
        assertFalse("Should always open in portrait by default", result.saveData.settings.landscapeMode)
        assertEquals(GraphicsQuality.HIGH, result.saveData.settings.graphicsQuality)
    }

    @Test
    fun recoversFromCorruptedPrimaryUsingDoubleBufferedBackup() {
        val manager = SaveManager(context)
        val original = SaveData(
            night = 5,
            coins = 2600,
            endingsUnlocked = setOf(1, 4, 7),
            diaryPagesUnlocked = setOf(1, 2, 3, 4),
            banishedCount = 4,
            totalServed = 19,
            bestCoins = 2900,
            hasActiveContinue = true
        )
        manager.save(original)

        // Corrupt primary save only
        context.getSharedPreferences(SaveManager.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(SaveManager.KEY_SAVE_V2, "{broken-json")
            .commit()

        val result = manager.load(currentVersionCode = 1, currentVersionName = "1.0")
        assertTrue(result.restoredFromBackup)
        assertFalse(result.wasCorrupted)
        assertEquals(5, result.saveData.night)
        assertEquals(setOf(1, 4, 7), result.saveData.endingsUnlocked)
        assertEquals(setOf(1, 2, 3, 4), result.saveData.diaryPagesUnlocked)
        assertEquals(2900, result.saveData.bestCoins)
    }

    @Test
    fun exportAndMergeRestoreNeverShrinksAchievements() {
        val manager = SaveManager(context)
        val olderRun = SaveData(
            night = 6,
            coins = 3100,
            endingsUnlocked = setOf(1, 2, 6),
            diaryPagesUnlocked = setOf(1, 2, 5),
            banishedCount = 5,
            totalServed = 22,
            bestCoins = 3400,
            hasActiveContinue = true
        )
        val exported = manager.exportBackupJson(olderRun, versionCode = 1, versionName = "1.0")

        // Simulate a newer install where player unlocked a different ending & diary page
        val currentRun = SaveData(
            night = 2,
            coins = 900,
            endingsUnlocked = setOf(3, 9),
            diaryPagesUnlocked = setOf(4),
            banishedCount = 2,
            totalServed = 8,
            bestCoins = 1200,
            settings = GameSettings(graphicsQuality = GraphicsQuality.LOW),
            hasActiveContinue = true
        )
        manager.save(currentRun)

        val mergedResult = manager.importAndMergeBackupJson(
            raw = exported,
            current = currentRun,
            currentVersionCode = 2,
            currentVersionName = "1.1"
        )
        assertTrue(mergedResult.isSuccess)
        val merged = mergedResult.getOrThrow()

        assertEquals(setOf(1, 2, 3, 6, 9), merged.endingsUnlocked)
        assertEquals(setOf(1, 2, 4, 5), merged.diaryPagesUnlocked)
        assertEquals(5, merged.banishedCount)
        assertEquals(22, merged.totalServed)
        assertEquals(3400, merged.bestCoins)
        assertEquals(6, merged.night)
        assertEquals(GraphicsQuality.LOW, merged.settings.graphicsQuality)
    }

    @Test
    fun detectsVersionUpgradeAndPreservesVaultOnReset() {
        val manager = SaveManager(context)
        val initial = SaveData(
            night = 3,
            coins = 1400,
            endingsUnlocked = setOf(8),
            diaryPagesUnlocked = setOf(1, 2),
            banishedCount = 2,
            totalServed = 11,
            bestCoins = 1700,
            lastAppVersionCode = 1,
            lastAppVersionName = "1.0"
        )
        manager.save(initial)
        context.getSharedPreferences(SaveManager.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(SaveManager.KEY_LAST_APP_VERSION_CODE, 1)
            .putString(SaveManager.KEY_LAST_APP_VERSION_NAME, "1.0")
            .commit()

        val upgraded = manager.load(currentVersionCode = 2, currentVersionName = "1.1")
        assertNotNull(upgraded.upgradedFromVersionName)
        assertEquals("1.0", upgraded.upgradedFromVersionName)
        assertEquals(setOf(8), upgraded.saveData.endingsUnlocked)

        val reset = manager.clearCorruptedAndReset(GameSettings(), emptySet())
        assertEquals(setOf(8), reset.endingsUnlocked)
        assertEquals(setOf(1, 2), reset.diaryPagesUnlocked)
        assertEquals(1700, reset.bestCoins)
        assertEquals(11, reset.totalServed)
    }
}
