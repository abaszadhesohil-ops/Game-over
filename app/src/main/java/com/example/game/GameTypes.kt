package com.example.game

enum class GameMode {
    LOADING,
    MENU,
    NIGHT_INTRO,
    PLAYING,
    PAUSE,
    SCARE,
    RESULTS,
    GAME_OVER,
    ENDING,
    MODEL_VIEWER
}

enum class ShopZone(val labelFa: String) {
    COUNTER("پیشخوان"),
    ENTRANCE("ورودی"),
    HALLWAY("راهرو"),
    STORAGE("انبار"),
    FRIDGE("یخچال"),
    SHELVES("قفسه‌ها"),
    BASEMENT("زیرزمین")
}

enum class CustomerState {
    NONE,
    ENTER,
    ASK,
    WAIT,
    RECEIVE,
    HAPPY,
    ANGRY,
    ATTACK,
    LEAVE
}

enum class GraphicsQuality(val labelFa: String) {
    LOW("کم"),
    MEDIUM("متوسط"),
    HIGH("زیاد")
}

enum class MonsterAnimMode(val labelFa: String) {
    ENTER("ورود"),
    IDLE("انتظار"),
    TALK("حرف زدن"),
    ANGRY("خشم"),
    ATTACK("حمله")
}

data class ItemDef(
    val id: String,
    val name: String,
    val sellPrice: Int,
    val buyPrice: Int,
    val location: ShopZone,
    val locationLabel: String,
    val modelDesc: String,
    val soundType: String,
    val isCold: Boolean
)

data class MonsterDef(
    val id: Int,
    val key: String,
    val name: String,
    val firstNight: Int,
    val orderItemId: String,
    val orderCount: Int,
    val orderLabel: String,
    val rule: String,
    val lines: List<String>,
    val thankLine: String,
    val angryLine: String,
    val clueLine: String,
    val backstory: String,
    val scareDesc: String,
    val soundHint: String,
    val appearance: String
)

data class NightDef(
    val id: Int,
    val title: String,
    val newMonsters: List<Int>,
    val monsterPool: List<Int>,
    val newRule: String,
    val event: String,
    val secret: String,
    val customers: Int,
    val patienceSeconds: Int,
    val maxRandomScares: Int,
    val radio: String,
    val diaryPage: Int,
    val diaryText: String
)

data class EndingDef(
    val id: Int,
    val title: String,
    val condition: String,
    val scene: String,
    val narrative: String,
    val palette: String
)

data class RuleEntry(
    val night: Int,
    val text: String,
    val stamped: Boolean,
    val isFakeContradiction: Boolean = false
)

data class InspectorQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int
)

data class HeldItem(
    val uid: Long,
    val itemId: String,
    val flipped: Boolean = false
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val scareIntensity: Float = 0.85f,
    val reduceFlashing: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val masterVolume: Float = 0.8f,
    val landscapeMode: Boolean = false
)

data class SaveData(
    val version: Int = 2,
    val night: Int = 1,
    val coins: Int = 500,
    val sanity: Int = 100,
    val damage: Int = 0,
    val trust: Int = 50,
    val diaryPagesUnlocked: Set<Int> = emptySet(),
    val endingsUnlocked: Set<Int> = emptySet(),
    val settings: GameSettings = GameSettings(),
    val warningAccepted: Boolean = false,
    val hasBasementKey: Boolean = false,
    val banishedCount: Int = 0,
    val totalServed: Int = 0,
    val hasActiveContinue: Boolean = false,
    val bestCoins: Int = 500,
    val lastAppVersionCode: Int = 1,
    val lastAppVersionName: String = "1.0"
)

data class AchievementsVault(
    val endingsUnlocked: Set<Int> = emptySet(),
    val diaryPagesUnlocked: Set<Int> = emptySet(),
    val maxBanished: Int = 0,
    val maxServed: Int = 0,
    val bestCoins: Int = 500,
    val hasBasementKeyEver: Boolean = false
)

data class UpdateBackupStatus(
    val appVersionName: String = "1.0",
    val appVersionCode: Int = 1,
    val saveSchemaVersion: Int = 2,
    val upgradedFromVersionName: String? = null,
    val migratedFromOldSchema: Boolean = false,
    val restoredFromBackup: Boolean = false,
    val lastBackupTimeMs: Long = 0L,
    val vaultProtected: Boolean = true,
    val statusMessage: String = "",
    val isError: Boolean = false
)

data class NightResults(
    val night: Int,
    val nightTitle: String,
    val salesIncome: Int,
    val purchaseCost: Int,
    val shiftBonus: Int,
    val damageNow: Int,
    val sanityNow: Int,
    val coinsNow: Int,
    val diaryPageUnlocked: Int,
    val diaryText: String,
    val customersServed: Int,
    val customersMissed: Int,
    val secretHint: String
)

data class PipeOrder(
    val itemId: String,
    val remainingSec: Float,
    val totalSec: Float,
    val isWrongItemEvent: Boolean = false
)

sealed class GameEvent {
    data class PlaySound(val type: String, val param: Float = 1f) : GameEvent()
    data class TriggerScare(val monsterId: Int, val reason: String, val isSmall: Boolean = false) : GameEvent()
    data class Vibrate(val durationMs: Long) : GameEvent()
    data class ToastMessage(val text: String, val isWarning: Boolean = false) : GameEvent()
    data class CameraShake(val amount: Float, val duration: Float) : GameEvent()
    data class ZoneChanged(val zone: ShopZone) : GameEvent()
    data class RadioMessage(val text: String) : GameEvent()
}

data class ActiveCustomerSnapshot(
    val monster: MonsterDef,
    val state: CustomerState,
    val lineText: String,
    val patience: Float,
    val maxPatience: Float,
    val greeted: Boolean,
    val requestedItemId: String,
    val requestedCount: Int,
    val deliveredCount: Int,
    val isMimicDisguisedAsId: Int? = null,
    val mimicDiffHint: String = "",
    val barkCount: Int = 0,
    val stareTimer: Float = 0f,
    val inspectorStep: Int = 0,
    val inspectorQuestion: InspectorQuestion? = null,
    val clueRevealed: String? = null
)

data class EndingProgressFlags(
    val doppelgangerWon: Boolean = false,
    val fellInPipeLowSanity: Boolean = false,
    val lostToFridgeGirlNight7: Boolean = false,
    val gaveBlackBottleToFarhad: Boolean = false,
    val acceptedFarhadOffer: Boolean = false,
    val banishedAllWithSaltMirror: Boolean = false
)

data class GameSnapshot(
    val mode: GameMode = GameMode.LOADING,
    val loadingProgress: Float = 0f,
    val loadingTip: String = "در باران، صداهای پشت در را دست‌کم نگیر.",
    val showWarningModal: Boolean = false,
    val saveCorrupted: Boolean = false,
    val night: Int = 1,
    val nightTitle: String = "آشنایی",
    val clockHourFloat: Float = 0f, // 0f..6f (00:00..06:00)
    val coins: Int = 500,
    val debt: Int = 7000,
    val sanity: Int = 100,
    val damage: Int = 0,
    val trust: Int = 50,
    val zone: ShopZone = ShopZone.COUNTER,
    val hiding: Boolean = false,
    val flashlightOn: Boolean = false,
    val powerOut: Boolean = false,
    val fridgeOpen: Boolean = false,
    val fridgeOpenTimer: Float = 0f,
    val pipeAttackActive: Boolean = false,
    val pipeValveTimer: Float = 0f,
    val pipeKnockCount: Int = 0,
    val pipeHatchOpen: Boolean = false,
    val blackBottleAvailable: Boolean = false,
    val hasBasementKey: Boolean = false,
    val snowInStorage: Boolean = false,
    val photosFlipped: Boolean = false,
    val phoneSilentRinging: Boolean = false,
    val shopAliveNight7: Boolean = false,
    val heldItems: List<HeldItem> = emptyList(),
    val stock: Map<String, Int> = emptyMap(),
    val pipeQueue: List<PipeOrder> = emptyList(),
    val readyFromPipe: List<String> = emptyList(),
    val customer: ActiveCustomerSnapshot? = null,
    val customersDoneThisNight: Int = 0,
    val customersTargetThisNight: Int = 4,
    val activeRadioText: String = "",
    val activeDiaryPage: Int = 1,
    val diaryPagesUnlocked: Set<Int> = emptySet(),
    val rulesForNight: List<RuleEntry> = emptyList(),
    val endingsUnlocked: Set<Int> = emptySet(),
    val settings: GameSettings = GameSettings(),
    val hasContinueSave: Boolean = false,
    val computerOpen: Boolean = false,
    val diaryOpen: Boolean = false,
    val settingsOpen: Boolean = false,
    val endingsGalleryOpen: Boolean = false,
    val updatePanelOpen: Boolean = false,
    val updateStatus: UpdateBackupStatus = UpdateBackupStatus(),
    val totalServed: Int = 0,
    val banishedCount: Int = 0,
    val bestCoins: Int = 500,
    val statusBanner: String = "",
    val statusIsWarning: Boolean = false,
    val tutorialHint: String = "",
    val whisperActive: Boolean = false,
    val hallucinationActive: Boolean = false,
    val activeScareMonsterId: Int? = null,
    val activeScareText: String = "",
    val activeScareProgress: Float = 0f,
    val smallEventBanner: String = "",
    val nightResults: NightResults? = null,
    val gameOverReason: String = "",
    val activeEnding: EndingDef? = null,
    val endingElapsedSec: Float = 0f,
    val viewerIsMonster: Boolean = true,
    val viewerMonsterId: Int = 1,
    val viewerItemId: String = "water",
    val viewerAnimMode: MonsterAnimMode = MonsterAnimMode.IDLE
)
