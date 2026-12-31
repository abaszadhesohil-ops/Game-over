package com.example.game

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameStateMachine(private val context: Context) {
    val data = DataLoader(context)
    val eventBus = EventBus()
    val saveManager = SaveManager(context)
    val economy = EconomySystem(eventBus)
    val sanity = SanitySystem()
    val rules = RulesSystem(data)
    val story = StorySystem(data)
    val pipe = PipeSystem(eventBus)
    val scare = ScareSystem(eventBus)
    val customers = CustomerSystem(data)
    val endings = EndingSystem(data)
    val audio = AudioEngine()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var eventJob: Job? = null

    private val initialLoad: SaveLoadResult = saveManager.load(
        currentVersionCode = BuildConfig.VERSION_CODE,
        currentVersionName = BuildConfig.VERSION_NAME
    )
    private var saveData: SaveData = initialLoad.saveData
    private val stock = mutableMapOf<String, Int>()
    private val heldItems = mutableListOf<HeldItem>()
    private var nextHeldUid = 1L

    private var mode: GameMode = GameMode.LOADING
    private var loadingElapsed = 0f
    private var loadingTip = story.loadingTips.first()
    private var loadingTipTimer = 0f

    private var currentNight = saveData.night.coerceIn(1, 7)
    private var damage = saveData.damage
    private var trust = saveData.trust
    private var zone = ShopZone.COUNTER
    private var hiding = false
    private var flashlightOn = false
    private var powerOut = false
    private var fridgeOpen = false
    private var fridgeOpenTimer = 0f
    private var snowInStorage = false
    private var photosFlipped = false
    private var phoneSilentRinging = false
    private var shopAliveNight7 = false
    private var event02Triggered = false
    private var event04Triggered = false
    private var pipeEventTimer = 28f
    private var clockHourFloat = 0f
    private var nightElapsedSec = 0f
    private var nightDurationSec = 180f // brisk playable shift paced around customer count

    private var computerOpen = false
    private var diaryOpen = false
    private var settingsOpen = false
    private var endingsGalleryOpen = false
    private var updatePanelOpen = false
    private var updateStatus = UpdateBackupStatus(
        appVersionName = BuildConfig.VERSION_NAME,
        appVersionCode = BuildConfig.VERSION_CODE,
        saveSchemaVersion = SaveManager.CURRENT_SAVE_VERSION,
        upgradedFromVersionName = initialLoad.upgradedFromVersionName,
        migratedFromOldSchema = initialLoad.migratedFromV1,
        restoredFromBackup = initialLoad.restoredFromBackup,
        lastBackupTimeMs = initialLoad.lastBackupTimeMs,
        vaultProtected = true,
        statusMessage = when {
            initialLoad.upgradedFromVersionName != null ->
                "بروزرسانی از نسخه ${initialLoad.upgradedFromVersionName} انجام شد! دستاوردها حفظ شدند."
            initialLoad.migratedFromV1 ->
                "ذخیره‌ی قدیمی با موفقیت ارتقا یافت و دستاوردها حفظ شدند."
            initialLoad.restoredFromBackup ->
                "ذخیره‌ی اصلی از نسخه‌ی پشتیبان بازیابی شد و دستاوردها حفظ شدند."
            else -> ""
        }
    )
    private var statusBanner = updateStatus.statusMessage
    private var statusIsWarning = false
    private var statusTimer = if (updateStatus.statusMessage.isNotEmpty()) 6f else 0f
    private var smallEventBanner = ""
    private var smallEventTimer = 0f
    private var nightResults: NightResults? = null
    private var gameOverReason = ""
    private var activeEnding: EndingDef? = null
    private var endingElapsedSec = 0f
    private var endingFlags = EndingProgressFlags()
    private var activeBanishesThisRun = 0
    private var previousModeBeforePause: GameMode = GameMode.PLAYING
    private var previousModeBeforeScare: GameMode = GameMode.PLAYING
    private var modeBeforeViewer: GameMode = GameMode.MENU

    private var viewerIsMonster = true
    private var viewerMonsterId = 1
    private var viewerItemId = "water"
    private var viewerAnimMode = MonsterAnimMode.IDLE

    // Camera signals consumed by GL renderer
    @Volatile var cameraYawLook: Float = 0f
    @Volatile var cameraPitchLook: Float = 0f
    @Volatile var cameraShakeAmount: Float = 0f
    @Volatile var cameraShakeTimer: Float = 0f

    private val _snapshot = MutableStateFlow(buildSnapshot())
    val snapshot: StateFlow<GameSnapshot> = _snapshot.asStateFlow()

    init {
        initDefaultStock()
        economy.loadCoins(saveData.coins)
        sanity.set(saveData.sanity)
        audio.masterVolume = saveData.settings.masterVolume
        audio.start()

        eventJob = scope.launch {
            eventBus.events.collect { ev -> handleEvent(ev) }
        }
        startLoop()
    }

    private fun initDefaultStock() {
        stock.clear()
        for (item in data.items) {
            stock[item.id] = when (item.id) {
                "black_bottle" -> 0
                "candle", "bandage", "water", "hot_tea" -> 2
                else -> 1
            }
        }
    }

    private fun startLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(33) // ~30Hz logic tick; GL renders at 60Hz independently
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastNs = nowNs
                update(dt)
            }
        }
    }

    private fun handleEvent(ev: GameEvent) {
        when (ev) {
            is GameEvent.PlaySound -> audio.play(ev.type, ev.param)
            is GameEvent.Vibrate -> vibrate(ev.durationMs)
            is GameEvent.ToastMessage -> showBanner(ev.text, ev.isWarning)
            is GameEvent.CameraShake -> {
                cameraShakeAmount = maxOf(cameraShakeAmount, ev.amount)
                cameraShakeTimer = maxOf(cameraShakeTimer, ev.duration)
            }
            is GameEvent.TriggerScare -> {
                triggerScareInternal(ev.monsterId, ev.reason, forced = !ev.isSmall)
            }
            is GameEvent.ZoneChanged -> {
                audio.play("footstep", if (Random.nextFloat() < 0.4f) 1f else 0f)
            }
            is GameEvent.RadioMessage -> {
                audio.play("radio")
            }
        }
    }

    private fun vibrate(durationMs: Long) {
        if (!saveData.settings.vibrationEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    private fun showBanner(text: String, isWarning: Boolean = false, duration: Float = 3.2f) {
        statusBanner = text
        statusIsWarning = isWarning
        statusTimer = duration
    }

    fun uiClick(heavy: Boolean = false) {
        audio.play("ui_click")
        vibrate(if (heavy) 24L else 12L)
    }

    private fun update(dt: Float) {
        if (cameraShakeTimer > 0f) {
            cameraShakeTimer = (cameraShakeTimer - dt).coerceAtLeast(0f)
            if (cameraShakeTimer <= 0f) cameraShakeAmount = 0f
        }
        if (statusTimer > 0f) {
            statusTimer -= dt
            if (statusTimer <= 0f) statusBanner = ""
        }
        if (smallEventTimer > 0f) {
            smallEventTimer -= dt
            if (smallEventTimer <= 0f) smallEventBanner = ""
        }

        // Audio ambience updates
        audio.whisperActive = mode == GameMode.PLAYING && sanity.whisperActive
        audio.sanityLevel = sanity.sanity.toFloat()
        audio.fridgeProximity = if (zone == ShopZone.FRIDGE || fridgeOpen) 0.85f else 0.12f
        audio.endingMusicActive = mode == GameMode.ENDING

        when (mode) {
            GameMode.LOADING -> {
                loadingElapsed += dt
                loadingTipTimer += dt
                if (loadingTipTimer > 3.2f) {
                    loadingTipTimer = 0f
                    loadingTip = story.loadingTips[(story.loadingTips.indexOf(loadingTip) + 1) % story.loadingTips.size]
                }
                if (loadingElapsed >= 10.0f) {
                    mode = GameMode.MENU
                }
            }
            GameMode.PLAYING -> updatePlaying(dt)
            GameMode.SCARE -> {
                val done = scare.tickActiveScare(dt)
                if (done) {
                    mode = previousModeBeforeScare
                    if (damage >= 100) {
                        enterGameOver("مغازه کاملاً خراب شد. باید همین شب را از نو شروع کنی.")
                    }
                }
            }
            GameMode.ENDING -> {
                endingElapsedSec += dt
            }
            GameMode.MENU, GameMode.NIGHT_INTRO, GameMode.PAUSE, GameMode.RESULTS, GameMode.GAME_OVER, GameMode.MODEL_VIEWER -> {
                // Timers strictly paused
            }
        }

        _snapshot.value = buildSnapshot()
    }

    private fun updatePlaying(dt: Float) {
        val nightDef = data.nightsById[currentNight] ?: data.nights.first()

        // Progress game clock from 00 to 06
        nightElapsedSec += dt
        val customerFraction = if (customers.totalTarget > 0) {
            customers.customersDone.toFloat() / customers.totalTarget.toFloat()
        } else 0f
        val timeFraction = (nightElapsedSec / nightDurationSec).coerceIn(0f, 0.99f)
        clockHourFloat = (maxOf(customerFraction * 0.95f, timeFraction) * 6f).coerceIn(0f, 6f)

        // Hour 02: suspicious event without attack
        if (!event02Triggered && clockHourFloat >= 2f) {
            event02Triggered = true
            when (currentNight) {
                1 -> {
                    phoneSilentRinging = true
                    showBanner("تلفن پیشخوان بی‌صدا لرزید... کسی پشت خط نفس می‌کشد.", true, 4f)
                }
                2 -> {
                    showBanner("صدای نجوای اسمت از لوله‌ی انبار به گوش رسید.", true, 4f)
                }
                3 -> {
                    photosFlipped = true
                    showBanner("تمام عکس‌های قدیمی راهرو رو به دیوار برگشته‌اند!", true, 4f)
                }
                4 -> {
                    showBanner("نور چراغ سقف چند بار لرزید... مراقب جعبه‌فیوز باش.", true, 4f)
                }
                5 -> {
                    snowInStorage = true
                    showBanner("داخل انبار برف بی‌صدا می‌بارد...", true, 4f)
                }
                6 -> {
                    showBanner("دفترچه‌ی قانون‌ها خودبه‌خود ورق خورد... فقط به مهردارها اعتماد کن!", true, 4f)
                }
                7 -> {
                    shopAliveNight7 = true
                    showBanner("دیوارهای چوبی مغازه مثل قفسه‌ی سینه نفس می‌کشند...", true, 4f)
                }
            }
        }

        // Hour 04: special night event
        if (!event04Triggered && clockHourFloat >= 4f) {
            event04Triggered = true
            when (currentNight) {
                1 -> {
                    phoneSilentRinging = true
                    smallEventBanner = "زنگ تلفن بی‌صدا در پیشخوان"
                    smallEventTimer = 5f
                }
                2 -> {
                    pipe.orderItem("water", night = 2, triggerWrongItem = true)
                    showBanner("رویداد ویژه: لوله بی‌اجازه چیزی پایین فرستاد!", true, 4f)
                }
                3 -> {
                    photosFlipped = true
                    saveData = saveData.copy(diaryPagesUnlocked = saveData.diaryPagesUnlocked + 3)
                    showBanner("دفترچه‌ی قدیمی آقا فرهاد در راهرو پیدا شد!", false, 4f)
                }
                4 -> {
                    powerOut = true
                    audio.play("pipe_knock")
                    showBanner("برق مغازه قطع شد! به انبار برو و جعبه‌فیوز را وصل کن!", true, 5f)
                }
                5 -> {
                    snowInStorage = true
                    showBanner("سرما بیشتر شد؛ در یخچال را بیش از ۵ ثانیه باز نگذار!", true, 4f)
                }
                6 -> {
                    showBanner("رویداد ویژه: قانون‌های متناقض بی‌مهر در دفترچه ظاهر شدند!", true, 5f)
                }
                7 -> {
                    shopAliveNight7 = true
                    showBanner("شیفت هفتم: مغازه زنده شد. سرنوشتت را امشب رقم بزن.", true, 5f)
                }
            }
        }

        // Sanity passive drain/recovery
        sanity.tick(dt, currentNight, powerOut, zone == ShopZone.BASEMENT, hiding, flashlightOn)

        // Ambient random events & scare cooldown
        scare.tickCooldownAndAmbient(dt, zone, story) { eventText ->
            smallEventBanner = eventText
            smallEventTimer = 4.2f
            if (scare.canTriggerRandomScare(nightDef.maxRandomScares) && Random.nextFloat() < 0.25f) {
                val randMonster = nightDef.monsterPool[Random.nextInt(nightDef.monsterPool.size)]
                triggerScareInternal(randMonster, eventText, forced = false)
            }
        }

        // Pipe orders & attacks (Nights 2+)
        pipe.tick(
            dt = dt,
            onPipeFail = {
                if (sanity.sanity < 30) {
                    endingFlags = endingFlags.copy(fellInPipeLowSanity = true)
                    triggerEndingNow()
                } else {
                    applyPenalty(9, "شیر لوله بسته نشد! موجود لوله حمله کرد.")
                }
            },
            onDelivered = { itemId, isWrong ->
                val name = data.itemsById[itemId]?.name ?: itemId
                if (isWrong) {
                    showBanner("جنس اشتباه از لوله ریخت: «$name»!", true)
                } else {
                    showBanner("«$name» از لوله آماده برداشت است! (انبار)")
                }
            }
        )

        if (currentNight >= 2 && !pipe.pipeAttackActive) {
            pipeEventTimer -= dt
            if (pipeEventTimer <= 0f) {
                pipeEventTimer = 38f + Random.nextFloat() * 18f
                pipe.startPipeAttack()
            }
        }

        // Fridge 5-second open rule (strict from Night 5, gentle warning before)
        if (fridgeOpen) {
            fridgeOpenTimer += dt
            if (currentNight >= 5 && fridgeOpenTimer >= 5.0f) {
                fridgeOpen = false
                fridgeOpenTimer = 0f
                applyPenalty(10, "در یخچال بیش از ۵ ثانیه باز ماند! نازنین عصبانی شد.")
            }
        }

        // Customer timers & special checks
        val pausePatience = computerOpen || diaryOpen || settingsOpen || endingsGalleryOpen || updatePanelOpen
        customers.tickTimers(
            dt = dt,
            pausePatience = pausePatience,
            onTimeout = {
                val m = customers.activeMonster ?: return@tickTimers
                if (m.id == 13) {
                    endingFlags = endingFlags.copy(doppelgangerWon = true)
                    triggerEndingNow()
                } else if (m.id == 10 && currentNight == 7) {
                    endingFlags = endingFlags.copy(lostToFridgeGirlNight7 = true)
                    triggerEndingNow()
                } else {
                    customers.completeAngry()
                    applyPenalty(m.id, "${m.name} بی‌صبر شد و حمله کرد!")
                }
            },
            onLeaveDone = {
                checkNightCompletion(nightDef)
            }
        )

        // Tall man stare rule (more than 3s looking straight at him at counter)
        if (customers.activeMonster?.id == 1 && customers.state == CustomerState.WAIT && zone == ShopZone.COUNTER && !hiding) {
            val lookingAtFace = kotlin.math.abs(cameraYawLook) < 0.25f && cameraPitchLook > -0.15f
            if (lookingAtFace) {
                if (customers.addStareTime(dt)) {
                    customers.resetStareTimer()
                    applyPenalty(1, "بیش از ۳ ثانیه به صورت مرد بلند خیره شدی!")
                }
            } else {
                customers.resetStareTimer()
            }
        }

        // Smiling dog bark rule (feed before 3rd bark)
        if (customers.tickBark(dt)) {
            audio.play("pipe_knock", 0.6f)
            showBanner("سگ خندان پارس کرد! (${customers.barkCount}/۳)", true, 2.5f)
            if (customers.barkCount >= 3) {
                customers.completeAngry("دیر شد!")
                applyPenalty(8, "پیش از سومین پارس به سگ غذا ندادی!")
            }
        }

        // Spawn next customer if ready
        if (customers.activeMonster == null && customers.spawnCooldown <= 0f) {
            if (!customers.trySpawnNext(nightDef, sanity.sanity, story, eventBus)) {
                checkNightCompletion(nightDef)
            }
        }
    }

    private fun applyPenalty(monsterId: Int, reason: String) {
        sanity.change(-20)
        damage = (damage + 15).coerceAtMost(100)
        trust = (trust - 6).coerceAtLeast(0)
        showBanner(reason, true, 3.8f)
        triggerScareInternal(monsterId, reason, forced = true)
    }

    private fun triggerScareInternal(monsterId: Int, reason: String, forced: Boolean) {
        val triggered = scare.triggerScare(
            monsterId = monsterId,
            reason = reason,
            intensity = saveData.settings.scareIntensity,
            vibrationEnabled = saveData.settings.vibrationEnabled,
            forced = forced
        )
        if (triggered) {
            previousModeBeforeScare = if (mode == GameMode.SCARE) GameMode.PLAYING else mode
            mode = GameMode.SCARE
        }
    }

    private fun checkNightCompletion(nightDef: NightDef) {
        if (customers.hasMoreOrActive()) return
        clockHourFloat = 6f
        val shiftBonus = economy.awardNightShiftPaycheck(currentNight, damage)
        val unlockedDiary = saveData.diaryPagesUnlocked + nightDef.diaryPage
        saveData = saveData.copy(
            diaryPagesUnlocked = unlockedDiary,
            trust = trust,
            damage = damage,
            sanity = sanity.sanity,
            coins = economy.coins,
            bestCoins = maxOf(saveData.bestCoins, economy.coins)
        )
        saveManager.save(saveData)

        if (currentNight >= 7) {
            // Evaluate ending immediately after Night 7 completes!
            triggerEndingNow()
            return
        }

        nightResults = NightResults(
            night = currentNight,
            nightTitle = nightDef.title,
            salesIncome = economy.nightSalesIncome,
            purchaseCost = economy.nightPurchaseCost,
            shiftBonus = shiftBonus,
            damageNow = damage,
            sanityNow = sanity.sanity,
            coinsNow = economy.coins,
            diaryPageUnlocked = nightDef.diaryPage,
            diaryText = nightDef.diaryText,
            customersServed = customers.customersServed,
            customersMissed = customers.customersMissed,
            secretHint = nightDef.secret
        )
        mode = GameMode.RESULTS
        computerOpen = false
        diaryOpen = false
    }

    private fun triggerEndingNow() {
        val chosen = endings.evaluate(
            flags = endingFlags.copy(
                banishedAllWithSaltMirror = activeBanishesThisRun >= 6
            ),
            diaryPagesUnlocked = saveData.diaryPagesUnlocked,
            trust = trust,
            coins = economy.coins
        )
        activeEnding = chosen
        endingElapsedSec = 0f
        saveData = saveData.copy(
            endingsUnlocked = saveData.endingsUnlocked + chosen.id,
            hasActiveContinue = false
        )
        saveManager.save(saveData)
        mode = GameMode.ENDING
        computerOpen = false
        diaryOpen = false
    }

    private fun enterGameOver(reason: String) {
        gameOverReason = reason
        mode = GameMode.GAME_OVER
        computerOpen = false
        diaryOpen = false
    }

    // ---- Public UI / Touch Actions ----

    fun skipLoading() {
        if (mode == GameMode.LOADING) {
            mode = GameMode.MENU
            _snapshot.value = buildSnapshot()
        }
    }

    fun acceptHorrorWarning() {
        saveData = saveData.copy(warningAccepted = true)
        saveManager.save(saveData)
        _snapshot.value = buildSnapshot()
    }

    fun dismissCorruptedSaveAndStartFresh() {
        saveData = saveManager.clearCorruptedAndReset(saveData.settings, saveData.endingsUnlocked)
        startNewGame()
    }

    fun startNewGame() {
        currentNight = 1
        damage = 0
        trust = 50
        sanity.set(100)
        economy.loadCoins(EconomySystem.STARTING_COINS)
        endingFlags = EndingProgressFlags()
        activeBanishesThisRun = 0
        initDefaultStock()
        val preserved = saveManager.mergeWithVault(
            saveData.copy(
                night = 1,
                coins = EconomySystem.STARTING_COINS,
                sanity = 100,
                damage = 0,
                trust = 50,
                hasBasementKey = false,
                hasActiveContinue = true
            )
        )
        saveData = preserved
        saveManager.save(saveData)
        beginNightIntro(1)
    }

    fun continueGame() {
        currentNight = saveData.night.coerceIn(1, 7)
        economy.loadCoins(saveData.coins)
        sanity.set(saveData.sanity)
        damage = saveData.damage
        trust = saveData.trust
        beginNightIntro(currentNight)
    }

    private fun beginNightIntro(nightNum: Int) {
        currentNight = nightNum.coerceIn(1, 7)
        val nightDef = data.nightsById[currentNight] ?: data.nights.first()
        economy.resetNightTallies()
        pipe.reset()
        scare.resetNight()
        heldItems.clear()
        zone = ShopZone.COUNTER
        hiding = false
        flashlightOn = false
        powerOut = false
        fridgeOpen = false
        fridgeOpenTimer = 0f
        snowInStorage = false
        photosFlipped = false
        phoneSilentRinging = false
        shopAliveNight7 = currentNight == 7
        event02Triggered = false
        event04Triggered = false
        clockHourFloat = 0f
        nightElapsedSec = 0f
        pipeEventTimer = 32f
        computerOpen = false
        diaryOpen = false
        customers.buildNightQueue(nightDef)

        // Auto-save at start of every night
        saveData = saveData.copy(
            night = currentNight,
            coins = economy.coins,
            sanity = sanity.sanity,
            damage = damage,
            trust = trust,
            hasActiveContinue = true
        )
        saveManager.save(saveData)

        mode = GameMode.NIGHT_INTRO
        eventBus.emit(GameEvent.RadioMessage(nightDef.radio))
        _snapshot.value = buildSnapshot()
    }

    fun startPlayingFromIntro() {
        mode = GameMode.PLAYING
        showBanner("شب $currentNight آغاز شد. مراقب قانون‌ها باش!")
        _snapshot.value = buildSnapshot()
    }

    fun proceedToNextNight() {
        if (currentNight < 7) {
            beginNightIntro(currentNight + 1)
        } else {
            triggerEndingNow()
        }
    }

    fun retryCurrentNight() {
        // Loss only restarts the current night
        damage = saveData.damage.coerceAtMost(40)
        sanity.set(maxOf(saveData.sanity, 65))
        beginNightIntro(currentNight)
    }

    fun moveToZone(target: ShopZone) {
        if (target == ShopZone.BASEMENT && currentNight < 6) {
            showBanner("دریچه‌ی زیرزمین قفل است. فقط در شب ۶ و ۷ باز می‌شود.", true)
            return
        }
        if (target == ShopZone.BASEMENT && !saveData.hasBasementKey && currentNight == 6 && !pipe.hatchOpen) {
            showBanner("برای باز کردن زیرزمین به کلید سگ خندان نیاز داری!", true)
            return
        }
        if (fridgeOpen && zone == ShopZone.FRIDGE && target != ShopZone.FRIDGE) {
            closeFridgeGently()
        }
        if (zone != target) {
            zone = target
            hiding = false
            cameraYawLook = 0f
            cameraPitchLook = 0f
            eventBus.emit(GameEvent.ZoneChanged(target))
            _snapshot.value = buildSnapshot()
        }
    }

    fun toggleHide() {
        if (zone != ShopZone.COUNTER) {
            zone = ShopZone.COUNTER
        }
        hiding = !hiding
        if (hiding) showBanner("زیر پیشخوان پنهان شدی.")
        _snapshot.value = buildSnapshot()
    }

    fun toggleFlashlight() {
        flashlightOn = !flashlightOn
        audio.play("computer_key")
        if (flashlightOn && customers.activeMonster?.id == 7 && zone == ShopZone.COUNTER) {
            applyPenalty(7, "چراغ‌قوه را روی خزنده‌ی سقف روشن کردی!")
        }
        _snapshot.value = buildSnapshot()
    }

    fun openComputer() {
        zone = ShopZone.STORAGE
        computerOpen = true
        audio.play("computer_beep")
        _snapshot.value = buildSnapshot()
    }

    fun closeComputer() {
        computerOpen = false
        _snapshot.value = buildSnapshot()
    }

    fun orderFromComputer(itemId: String) {
        val item = data.itemsById[itemId] ?: return
        if (itemId == "black_bottle" && !pipe.isBlackBottleUnlocked(currentNight)) {
            showBanner("شیشه‌ی سیاه بعد از شب ۵ از لوله باز می‌شود.", true)
            return
        }
        economy.buyItem(item)
        pipe.orderItem(itemId, currentNight)
        showBanner("سفارش «${item.name}» ثبت شد؛ تا چند ثانیه دیگر از لوله می‌ریزد.")
        _snapshot.value = buildSnapshot()
    }

    fun collectFromPipe(itemId: String) {
        if (heldItems.size >= 3) {
            showBanner("دستت پر است! (حداکثر ۳ جنس)", true)
            return
        }
        if (pipe.popReadyItem(itemId)) {
            heldItems.add(HeldItem(nextHeldUid++, itemId))
            audio.play("pickup")
            val name = data.itemsById[itemId]?.name ?: itemId
            showBanner("«$name» را از لوله برداشتی.")
            _snapshot.value = buildSnapshot()
        }
    }

    fun toggleFridge() {
        fridgeOpen = !fridgeOpen
        fridgeOpenTimer = 0f
        audio.play("fridge_suck")
        if (!fridgeOpen) {
            showBanner("در یخچال را آرام بستی.")
        }
        _snapshot.value = buildSnapshot()
    }

    fun closeFridgeGently() {
        if (fridgeOpen) {
            fridgeOpen = false
            fridgeOpenTimer = 0f
            audio.play("fridge_suck")
            showBanner("در یخچال به آرامی بسته شد.")
            _snapshot.value = buildSnapshot()
        }
    }

    fun closeFridgeSlam() {
        if (fridgeOpen) {
            fridgeOpen = false
            fridgeOpenTimer = 0f
            if (customers.activeMonster?.id == 10 || currentNight >= 5) {
                applyPenalty(10, "در یخچال را محکم کوبیدی!")
            }
            _snapshot.value = buildSnapshot()
        }
    }

    fun closePipeValve() {
        if (pipe.closeValve()) {
            trust = (trust + 6).coerceAtMost(100)
            economy.recordSpecialServiceReward(currentNight, 60)
        }
        _snapshot.value = buildSnapshot()
    }

    fun restorePowerAtFuseBox() {
        if (powerOut) {
            powerOut = false
            audio.play("computer_beep")
            showBanner("جعبه‌فیوز وصل شد! برق مغازه برگشت.")
            _snapshot.value = buildSnapshot()
        }
    }

    fun pickupWorldItem(itemId: String) {
        if (heldItems.size >= 3) {
            showBanner("حداکثر سه جنس در دست جا می‌شود!", true)
            return
        }
        val item = data.itemsById[itemId] ?: return
        val available = stock[itemId] ?: 0
        if (available <= 0) {
            // Order via credit hint or directly tell player to use computer
            showBanner("این جنس تمام شده! از کامپیوتر انبار سفارش بده.", true)
            return
        }
        if (item.location == ShopZone.FRIDGE && !fridgeOpen) {
            fridgeOpen = true
            fridgeOpenTimer = 0f
            audio.play("fridge_suck")
        }
        stock[itemId] = available - 1
        heldItems.add(HeldItem(nextHeldUid++, itemId))
        audio.play("pickup")
        showBanner("«${item.name}» برداشته شد.")
        _snapshot.value = buildSnapshot()
    }

    fun dropHeldItem(uid: Long) {
        val removed = heldItems.firstOrNull { it.uid == uid } ?: return
        heldItems.remove(removed)
        stock[removed.itemId] = (stock[removed.itemId] ?: 0) + 1
        audio.play("pickup")
        _snapshot.value = buildSnapshot()
    }

    fun flipHeldMirror(uid: Long) {
        val idx = heldItems.indexOfFirst { it.uid == uid && it.itemId == "mirror" }
        if (idx >= 0) {
            heldItems[idx] = heldItems[idx].copy(flipped = !heldItems[idx].flipped)
            showBanner(if (heldItems[idx].flipped) "آینه پشت‌ورو شد!" else "آینه رو به جلو شد.")
            _snapshot.value = buildSnapshot()
        }
    }

    fun greetCustomer() {
        val m = customers.activeMonster ?: return
        customers.markGreeted()
        trust = (trust + 2).coerceAtMost(100)
        audio.play("door_bell", 0.5f)
        showBanner("به ${m.name} سلام کردی.")
        _snapshot.value = buildSnapshot()
    }

    fun answerPhoneSilent() {
        phoneSilentRinging = false
        sanity.change(-4)
        audio.play("radio")
        showBanner("از پشت تلفن فقط صدای باران و «نازنین...» آمد.")
        _snapshot.value = buildSnapshot()
    }

    fun deliverItemToCustomer(uid: Long) {
        val m = customers.activeMonster ?: return
        val held = heldItems.firstOrNull { it.uid == uid } ?: return
        val itemDef = data.itemsById[held.itemId] ?: return

        val (ok, failReason) = rules.checkDeliveryCompliance(
            monster = m,
            item = itemDef,
            flipped = held.flipped,
            requestedItemId = customers.requestedItemId,
            greeted = customers.greeted,
            flashlightOn = flashlightOn,
            night = currentNight
        )

        heldItems.remove(held)

        if (!ok) {
            if (m.id == 13) {
                endingFlags = endingFlags.copy(doppelgangerWon = true)
                triggerEndingNow()
                return
            }
            if (m.id == 10 && currentNight == 7) {
                endingFlags = endingFlags.copy(lostToFridgeGirlNight7 = true)
                triggerEndingNow()
                return
            }
            customers.completeAngry()
            applyPenalty(m.id, failReason)
            _snapshot.value = buildSnapshot()
            return
        }

        val patienceRatio = if (customers.maxPatience > 0f) customers.patience / customers.maxPatience else 1f
        val earned = economy.recordSale(itemDef.sellPrice, currentNight, customers.greeted, patienceRatio)
        val done = customers.incrementDeliveredCount()

        if (done) {
            trust = (trust + 7).coerceAtMost(100)
            sanity.change(4)
            customers.completeHappy(isServed = true)
            saveData = saveData.copy(
                totalServed = saveData.totalServed + 1,
                bestCoins = maxOf(saveData.bestCoins, economy.coins),
                hasBasementKey = saveData.hasBasementKey || m.id == 8
            )
            saveManager.save(saveData)
            if (m.id == 8) {
                showBanner("+$earned سکه! سگ خندان کلید زیرزمین را به تو داد!", false, 4f)
            } else {
                showBanner("+$earned سکه! سفارش درست تحویل داده شد.")
            }
        } else {
            showBanner("+$earned سکه! (${customers.deliveredCount}/${customers.requestedCount} تحویل شد)")
        }
        _snapshot.value = buildSnapshot()
    }

    fun banishCustomerWithSaltOrMirror() {
        val m = customers.activeMonster ?: return
        val hasSalt = heldItems.any { it.itemId == "salt" }
        val hasMirror = heldItems.any { it.itemId == "mirror" }
        if (!hasSalt && !hasMirror) {
            showBanner("برای راندن موجود به نمک یا آینه نیاز داری.", true)
            return
        }
        val toConsume = heldItems.firstOrNull { it.itemId == "salt" } ?: heldItems.firstOrNull { it.itemId == "mirror" }
        if (toConsume != null) heldItems.remove(toConsume)
        activeBanishesThisRun++
        saveData = saveData.copy(banishedCount = saveData.banishedCount + 1)
        saveManager.save(saveData)
        customers.completeHappy(isServed = false)
        showBanner("${m.name} با نمک و آینه رانده شد!")
        _snapshot.value = buildSnapshot()
    }

    fun mentionWaterToWetBride() {
        if (customers.activeMonster?.id != 2) return
        customers.completeAngry("گفتم از آب حرف نزن!")
        applyPenalty(2, "قانون عروس خیس را شکستی!")
        _snapshot.value = buildSnapshot()
    }

    fun rejectCustomer() {
        val m = customers.activeMonster ?: return
        if (m.id == 3 || m.id == 13) {
            val earned = economy.recordSpecialServiceReward(currentNight, 150)
            trust = (trust + 8).coerceAtMost(100)
            sanity.change(6)
            customers.completeHappy(isServed = true)
            saveData = saveData.copy(
                totalServed = saveData.totalServed + 1,
                bestCoins = maxOf(saveData.bestCoins, economy.coins)
            )
            saveManager.save(saveData)
            showBanner("درست تشخیص دادی! ${m.name} رد شد (+$earned سکه).")
        } else {
            trust = (trust - 4).coerceAtLeast(0)
            customers.completeAngry("چرا ردم کردی؟")
            showBanner("${m.name} را رد کردی.", true)
        }
        _snapshot.value = buildSnapshot()
    }

    fun answerInspectorQuestion(optionIndex: Int) {
        val m = customers.activeMonster ?: return
        if (m.id != 12) return
        val q = story.inspectorQuestions.getOrNull(customers.inspectorStep) ?: return
        if (optionIndex != q.correctIndex) {
            customers.completeAngry("دروغ ثبت شد.")
            applyPenalty(12, "به سؤال بازرس جواب نادرست دادی!")
        } else {
            val finished = customers.advanceInspectorStep(story)
            if (finished) {
                val earned = economy.recordSpecialServiceReward(currentNight, 220)
                trust = (trust + 8).coerceAtMost(100)
                customers.completeHappy(isServed = true)
                showBanner("+$earned سکه! پرونده مرتب است.")
            } else {
                showBanner("پاسخ درست بود! سؤال بعدی...")
            }
        }
        _snapshot.value = buildSnapshot()
    }

    fun bribeInspector() {
        val m = customers.activeMonster ?: return
        if (m.id != 12) return
        economy.payInspectorBribe()
        customers.completeHappy(isServed = true)
        showBanner("با ${EconomySystem.INSPECTOR_BRIBE} سکه بازرس را آرام کردی.")
        _snapshot.value = buildSnapshot()
    }

    fun farhadChoiceGiveBlackBottle() {
        if (customers.activeMonster?.id != 14) return
        val bb = heldItems.firstOrNull { it.itemId == "black_bottle" }
        if (bb == null) {
            showBanner("ابتدا «شیشه‌ی سیاه» را از کامپیوتر سفارش بده و بردار!", true)
            return
        }
        heldItems.remove(bb)
        endingFlags = endingFlags.copy(gaveBlackBottleToFarhad = true)
        customers.completeHappy(isServed = true)
        showBanner("خاطره‌ی شیشه‌ی سیاه را به آقا فرهاد پس دادی...")
        triggerEndingNow()
    }

    fun farhadChoiceAcceptOffer() {
        if (customers.activeMonster?.id != 14) return
        endingFlags = endingFlags.copy(acceptedFarhadOffer = true)
        triggerEndingNow()
    }

    fun farhadChoiceGiveKey() {
        if (customers.activeMonster?.id != 14) return
        trust = (trust + 12).coerceAtMost(100)
        customers.completeHappy(isServed = true)
        showBanner("کلید زیرزمین را به آقا فرهاد سپردی.")
        _snapshot.value = buildSnapshot()
    }

    fun toggleDiary() {
        diaryOpen = !diaryOpen
        if (diaryOpen) computerOpen = false
        _snapshot.value = buildSnapshot()
    }

    fun openSettings() {
        settingsOpen = true
        _snapshot.value = buildSnapshot()
    }

    fun closeSettings() {
        settingsOpen = false
        _snapshot.value = buildSnapshot()
    }

    fun updateSettings(newSettings: GameSettings) {
        saveData = saveData.copy(settings = newSettings)
        saveManager.save(saveData)
        audio.masterVolume = newSettings.masterVolume
        _snapshot.value = buildSnapshot()
    }

    fun openEndingsGallery() {
        endingsGalleryOpen = true
        _snapshot.value = buildSnapshot()
    }

    fun closeEndingsGallery() {
        endingsGalleryOpen = false
        _snapshot.value = buildSnapshot()
    }

    fun openUpdatePanel() {
        settingsOpen = false
        endingsGalleryOpen = false
        updatePanelOpen = true
        updateStatus = updateStatus.copy(
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            lastBackupTimeMs = saveManager.lastBackupTimeMs
        )
        _snapshot.value = buildSnapshot()
    }

    fun closeUpdatePanel() {
        updatePanelOpen = false
        _snapshot.value = buildSnapshot()
    }

    fun runUpdateProtectionCheck() {
        updateStatus = saveManager.verifyAndCreateProtectedSnapshot(
            current = saveData.copy(
                coins = if (mode == GameMode.PLAYING || mode == GameMode.PAUSE) economy.coins else saveData.coins,
                sanity = if (mode == GameMode.PLAYING || mode == GameMode.PAUSE) sanity.sanity else saveData.sanity,
                damage = if (mode == GameMode.PLAYING || mode == GameMode.PAUSE) damage else saveData.damage,
                trust = if (mode == GameMode.PLAYING || mode == GameMode.PAUSE) trust else saveData.trust,
                bestCoins = maxOf(saveData.bestCoins, economy.coins)
            ),
            versionCode = BuildConfig.VERSION_CODE,
            versionName = BuildConfig.VERSION_NAME
        )
        saveData = saveManager.mergeWithVault(saveData)
        _snapshot.value = buildSnapshot()
    }

    fun exportBackupJson(): String {
        val currentSnapshotSave = saveData.copy(
            coins = if (mode == GameMode.PLAYING || mode == GameMode.PAUSE) economy.coins else saveData.coins,
            sanity = if (mode == GameMode.PLAYING || mode == GameMode.PAUSE) sanity.sanity else saveData.sanity,
            damage = if (mode == GameMode.PLAYING || mode == GameMode.PAUSE) damage else saveData.damage,
            trust = if (mode == GameMode.PLAYING || mode == GameMode.PAUSE) trust else saveData.trust,
            bestCoins = maxOf(saveData.bestCoins, economy.coins)
        )
        return saveManager.exportBackupJson(
            data = currentSnapshotSave,
            versionCode = BuildConfig.VERSION_CODE,
            versionName = BuildConfig.VERSION_NAME
        )
    }

    fun importBackupJson(raw: String) {
        val result = saveManager.importAndMergeBackupJson(
            raw = raw,
            current = saveData,
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME
        )
        result.onSuccess { merged ->
            saveData = merged
            currentNight = merged.night.coerceIn(1, 7)
            economy.loadCoins(merged.coins)
            sanity.set(merged.sanity)
            damage = merged.damage
            trust = merged.trust
            updateStatus = updateStatus.copy(
                lastBackupTimeMs = saveManager.lastBackupTimeMs,
                vaultProtected = true,
                statusMessage = "پشتیبان با موفقیت بازیابی و ادغام شد! دستاوردهای قبلی و جدید هر دو حفظ شدند.",
                isError = false
            )
            showBanner("دستاوردها از فایل پشتیبان بازیابی شدند!")
        }.onFailure { err ->
            updateStatus = updateStatus.copy(
                statusMessage = err.message ?: "خطا در بازیابی فایل پشتیبان.",
                isError = true
            )
        }
        _snapshot.value = buildSnapshot()
    }

    fun reportBackupMessage(message: String, isError: Boolean) {
        updateStatus = updateStatus.copy(
            lastBackupTimeMs = saveManager.lastBackupTimeMs,
            statusMessage = message,
            isError = isError
        )
        _snapshot.value = buildSnapshot()
    }

    fun replayEnding(endingId: Int) {
        val def = data.endingsById[endingId] ?: return
        endingsGalleryOpen = false
        activeEnding = def
        endingElapsedSec = 0f
        mode = GameMode.ENDING
        _snapshot.value = buildSnapshot()
    }

    fun skipEndingCutscene() {
        mode = GameMode.MENU
        activeEnding = null
        _snapshot.value = buildSnapshot()
    }

    fun pauseGame() {
        if (mode == GameMode.PLAYING || mode == GameMode.NIGHT_INTRO) {
            previousModeBeforePause = mode
            mode = GameMode.PAUSE
            _snapshot.value = buildSnapshot()
        }
    }

    fun resumeGame() {
        if (mode == GameMode.PAUSE) {
            mode = previousModeBeforePause
            _snapshot.value = buildSnapshot()
        }
    }

    fun returnToMainMenu() {
        computerOpen = false
        diaryOpen = false
        settingsOpen = false
        endingsGalleryOpen = false
        updatePanelOpen = false
        mode = GameMode.MENU
        _snapshot.value = buildSnapshot()
    }

    fun openModelViewer() {
        modeBeforeViewer = mode
        settingsOpen = false
        updatePanelOpen = false
        mode = GameMode.MODEL_VIEWER
        _snapshot.value = buildSnapshot()
    }

    fun closeModelViewer() {
        mode = modeBeforeViewer
        _snapshot.value = buildSnapshot()
    }

    fun setViewerMonster(id: Int) {
        viewerIsMonster = true
        viewerMonsterId = id.coerceIn(1, 14)
        _snapshot.value = buildSnapshot()
    }

    fun setViewerItem(id: String) {
        viewerIsMonster = false
        viewerItemId = id
        _snapshot.value = buildSnapshot()
    }

    fun setViewerAnimMode(animMode: MonsterAnimMode) {
        viewerAnimMode = animMode
        _snapshot.value = buildSnapshot()
    }

    fun onAppBackgrounded() {
        if (mode == GameMode.PLAYING) {
            previousModeBeforePause = mode
            mode = GameMode.PAUSE
        }
        audio.pause()
        _snapshot.value = buildSnapshot()
    }

    fun onAppForegrounded() {
        audio.resume()
    }

    fun release() {
        tickJob?.cancel()
        eventJob?.cancel()
        audio.release()
    }

    private fun buildSnapshot(): GameSnapshot {
        val nightDef = data.nightsById[currentNight] ?: data.nights.first()
        val custSnap = customers.snapshot(story)
        val tutorial = story.tutorialHint(
            night = currentNight,
            zone = zone,
            hasCustomer = custSnap != null,
            greeted = custSnap?.greeted == true,
            hasItem = heldItems.isNotEmpty()
        )
        return GameSnapshot(
            mode = mode,
            loadingProgress = (loadingElapsed / 10f).coerceIn(0f, 1f),
            loadingTip = loadingTip,
            showWarningModal = !saveData.warningAccepted && mode == GameMode.MENU,
            saveCorrupted = saveManager.wasCorrupted && mode == GameMode.MENU,
            night = currentNight,
            nightTitle = nightDef.title,
            clockHourFloat = clockHourFloat,
            coins = economy.coins,
            debt = EconomySystem.SHOP_DEBT,
            sanity = sanity.sanity,
            damage = damage,
            trust = trust,
            zone = zone,
            hiding = hiding,
            flashlightOn = flashlightOn,
            powerOut = powerOut,
            fridgeOpen = fridgeOpen,
            fridgeOpenTimer = fridgeOpenTimer,
            pipeAttackActive = pipe.pipeAttackActive,
            pipeValveTimer = pipe.valveTimer,
            pipeKnockCount = pipe.knockCount,
            pipeHatchOpen = pipe.hatchOpen,
            blackBottleAvailable = pipe.isBlackBottleUnlocked(currentNight),
            hasBasementKey = saveData.hasBasementKey,
            snowInStorage = snowInStorage,
            photosFlipped = photosFlipped,
            phoneSilentRinging = phoneSilentRinging,
            shopAliveNight7 = shopAliveNight7,
            heldItems = heldItems.toList(),
            stock = stock.toMap(),
            pipeQueue = pipe.queue.toList(),
            readyFromPipe = pipe.readyToCollect.toList(),
            customer = custSnap,
            customersDoneThisNight = customers.customersDone,
            customersTargetThisNight = customers.totalTarget,
            activeRadioText = nightDef.radio,
            activeDiaryPage = currentNight,
            diaryPagesUnlocked = saveData.diaryPagesUnlocked,
            rulesForNight = rules.rulesForNight(currentNight),
            endingsUnlocked = saveData.endingsUnlocked,
            settings = saveData.settings,
            hasContinueSave = saveData.hasActiveContinue,
            computerOpen = computerOpen,
            diaryOpen = diaryOpen,
            settingsOpen = settingsOpen,
            endingsGalleryOpen = endingsGalleryOpen,
            updatePanelOpen = updatePanelOpen,
            updateStatus = updateStatus,
            totalServed = saveData.totalServed,
            banishedCount = saveData.banishedCount,
            bestCoins = maxOf(saveData.bestCoins, economy.coins),
            statusBanner = statusBanner,
            statusIsWarning = statusIsWarning,
            tutorialHint = tutorial,
            whisperActive = sanity.whisperActive,
            hallucinationActive = sanity.hallucinationActive,
            activeScareMonsterId = scare.activeMonsterId,
            activeScareText = scare.activeReason,
            activeScareProgress = scare.progress,
            smallEventBanner = smallEventBanner,
            nightResults = nightResults,
            gameOverReason = gameOverReason,
            activeEnding = activeEnding,
            endingElapsedSec = endingElapsedSec,
            viewerIsMonster = viewerIsMonster,
            viewerMonsterId = viewerMonsterId,
            viewerItemId = viewerItemId,
            viewerAnimMode = viewerAnimMode
        )
    }
}
