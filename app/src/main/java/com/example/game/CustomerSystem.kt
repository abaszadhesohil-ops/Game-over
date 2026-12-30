package com.example.game

import kotlin.random.Random

class CustomerSystem(private val data: DataLoader) {
    private val queue = mutableListOf<Int>()
    var activeMonster: MonsterDef? = null
        private set
    var state: CustomerState = CustomerState.NONE
        private set
    var lineText: String = ""
        private set
    var patience: Float = 0f
        private set
    var maxPatience: Float = 56f
        private set
    var greeted: Boolean = false
        private set
    var requestedItemId: String = ""
        private set
    var requestedCount: Int = 1
        private set
    var deliveredCount: Int = 0
        private set
    var isMimicDisguisedAsId: Int? = null
        private set
    var mimicDiffHint: String = ""
        private set
    var barkCount: Int = 0
        private set
    var barkTimer: Float = 0f
        private set
    var stareTimer: Float = 0f
        private set
    var inspectorStep: Int = 0
        private set
    var clueRevealed: String? = null
        private set
    var stateTimer: Float = 0f
        private set
    var spawnCooldown: Float = 0f
        private set
    var previousMonsterId: Int = 1
        private set
    var previousItemId: String = "candle"
        private set
    var customersDone: Int = 0
        private set
    var customersServed: Int = 0
        private set
    var customersMissed: Int = 0
        private set
    var totalTarget: Int = 4
        private set

    private val mimicHints = listOf(
        "دست چپش یک انگشت اضافه دارد.",
        "لبخندش از مشتری قبلی کشیده‌تر است.",
        "مردمک چشمش کمی جابه‌جا شده.",
        "صدایش با نیم‌ثانیه تأخیر تکرار می‌شود."
    )

    fun buildNightQueue(night: NightDef) {
        queue.clear()
        totalTarget = night.customers
        customersDone = 0
        customersServed = 0
        customersMissed = 0
        activeMonster = null
        state = CustomerState.NONE
        spawnCooldown = 3.2f

        val pool = night.monsterPool.filter { it != 14 && it != 13 && it != 12 && it != 9 }
        val guaranteed = mutableListOf<Int>()

        // Always feature new monsters on their debut night
        for (m in night.newMonsters) {
            if (m != 9 && m != 13) guaranteed.add(m)
        }
        // Nights 6 & 7: Inspector (12) and Farhad (14 on night 7) always appear
        if (night.id == 6 && 12 !in guaranteed) guaranteed.add(12)
        if (night.id == 7) {
            if (10 !in guaranteed) guaranteed.add(10) // Fridge Girl available for Ending 3
            if (12 !in guaranteed) guaranteed.add(12)
            if (14 !in guaranteed) guaranteed.add(14)
        }
        // Night 4 always includes Smiling Dog (8) for basement key
        if (night.id == 4 && 8 !in guaranteed) guaranteed.add(8)

        queue.addAll(guaranteed.take(night.customers))
        while (queue.size < night.customers) {
            queue.add(pool[Random.nextInt(pool.size)])
        }
        // Keep Farhad (14) last on Night 7 for climatic finale
        if (night.id == 7 && 14 in queue) {
            queue.remove(14)
            queue.add(14)
        }
        // Make sure Mimic (3) isn't the very first customer
        if (queue.isNotEmpty() && queue[0] == 3 && queue.size > 1) {
            queue[0] = 1
            queue[1] = 3
        }
    }

    fun hasMoreOrActive(): Boolean = activeMonster != null || queue.isNotEmpty()

    fun trySpawnNext(night: NightDef, sanity: Int, story: StorySystem, eventBus: EventBus): Boolean {
        if (activeMonster != null) return false
        if (queue.isEmpty()) return false

        // Night 6+: Doppelganger can slip in when sanity < 30
        val nextId = if (night.id >= 6 && sanity < 30 && Random.nextFloat() < 0.32f) {
            13
        } else {
            queue.removeAt(0)
        }

        val monster = data.monstersById[nextId] ?: return false
        activeMonster = monster
        state = CustomerState.ENTER
        stateTimer = 1.6f
        maxPatience = night.patienceSeconds.toFloat()
        patience = maxPatience
        greeted = false
        clueRevealed = null
        stareTimer = 0f
        barkCount = 0
        barkTimer = 11f
        inspectorStep = 0
        deliveredCount = 0
        isMimicDisguisedAsId = null
        mimicDiffHint = ""

        if (monster.id == 3) {
            isMimicDisguisedAsId = previousMonsterId
            requestedItemId = previousItemId
            requestedCount = 1
            mimicDiffHint = mimicHints[Random.nextInt(mimicHints.size)]
        } else {
            requestedItemId = monster.orderItemId
            requestedCount = monster.orderCount.coerceAtLeast(1)
        }
        lineText = monster.lines.firstOrNull().orEmpty()
        eventBus.emit(GameEvent.PlaySound("door_bell"))
        if (monster.id == 12) {
            lineText = story.inspectorQuestions.first().prompt
        }
        return true
    }

    fun markGreeted() {
        greeted = true
        val m = activeMonster ?: return
        if (m.id != 12 && m.lines.size > 1) {
            lineText = m.lines[1]
        }
    }

    fun advanceDialogLine() {
        val m = activeMonster ?: return
        if (m.id == 12) return
        val idx = m.lines.indexOf(lineText)
        lineText = m.lines[(idx + 1).coerceAtLeast(0) % m.lines.size]
    }

    fun advanceInspectorStep(story: StorySystem): Boolean {
        inspectorStep++
        return if (inspectorStep >= story.inspectorQuestions.size) {
            true
        } else {
            lineText = story.inspectorQuestions[inspectorStep].prompt
            false
        }
    }

    fun incrementDeliveredCount(): Boolean {
        deliveredCount++
        return deliveredCount >= requestedCount
    }

    fun completeHappy(isServed: Boolean = true) {
        val m = activeMonster ?: return
        state = CustomerState.HAPPY
        stateTimer = 2.6f
        lineText = "${m.thankLine}\n(${m.clueLine})"
        clueRevealed = m.clueLine
        if (isServed) customersServed++
        if (m.id != 3 && m.id != 9 && m.id != 12 && m.id != 13 && m.id != 14) {
            previousMonsterId = m.id
            previousItemId = requestedItemId
        }
    }

    fun completeAngry(reasonLine: String? = null) {
        val m = activeMonster ?: return
        state = CustomerState.ANGRY
        stateTimer = 1.6f
        lineText = reasonLine ?: m.angryLine
        customersMissed++
    }

    fun beginAttack() {
        state = CustomerState.ATTACK
        stateTimer = 1.1f
    }

    fun beginLeave() {
        state = CustomerState.LEAVE
        stateTimer = 1.2f
    }

    fun finishCustomer() {
        activeMonster = null
        state = CustomerState.NONE
        clueRevealed = null
        customersDone++
        spawnCooldown = 3.5f + Random.nextFloat() * 2.5f
    }

    fun addStareTime(dt: Float): Boolean {
        if (activeMonster?.id != 1) return false
        stareTimer += dt
        return stareTimer >= 3.0f
    }

    fun resetStareTimer() {
        stareTimer = (stareTimer - 1.5f).coerceAtLeast(0f)
    }

    fun tickBark(dt: Float): Boolean {
        if (activeMonster?.id != 8 || state != CustomerState.WAIT) return false
        barkTimer -= dt
        if (barkTimer <= 0f) {
            barkCount++
            barkTimer = 11f
            return true
        }
        return false
    }

    fun tickTimers(dt: Float, pausePatience: Boolean, onTimeout: () -> Unit, onLeaveDone: () -> Unit) {
        if (activeMonster == null) {
            if (spawnCooldown > 0f) spawnCooldown -= dt
            return
        }
        when (state) {
            CustomerState.ENTER -> {
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = CustomerState.ASK
                    stateTimer = 1.1f
                }
            }
            CustomerState.ASK -> {
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = CustomerState.WAIT
                }
            }
            CustomerState.WAIT -> {
                if (!pausePatience) {
                    patience -= dt
                    if (patience <= 0f) {
                        patience = 0f
                        onTimeout()
                    }
                }
            }
            CustomerState.RECEIVE, CustomerState.HAPPY, CustomerState.ANGRY, CustomerState.ATTACK, CustomerState.LEAVE -> {
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    if (state == CustomerState.HAPPY || state == CustomerState.ANGRY || state == CustomerState.ATTACK) {
                        beginLeave()
                    } else {
                        finishCustomer()
                        onLeaveDone()
                    }
                }
            }
            CustomerState.NONE -> {}
        }
    }

    fun snapshot(story: StorySystem): ActiveCustomerSnapshot? {
        val m = activeMonster ?: return null
        val q = if (m.id == 12 && inspectorStep < story.inspectorQuestions.size) {
            story.inspectorQuestions[inspectorStep]
        } else null
        return ActiveCustomerSnapshot(
            monster = m,
            state = state,
            lineText = lineText,
            patience = patience,
            maxPatience = maxPatience,
            greeted = greeted,
            requestedItemId = requestedItemId,
            requestedCount = requestedCount,
            deliveredCount = deliveredCount,
            isMimicDisguisedAsId = isMimicDisguisedAsId,
            mimicDiffHint = mimicDiffHint,
            barkCount = barkCount,
            stareTimer = stareTimer,
            inspectorStep = inspectorStep,
            inspectorQuestion = q,
            clueRevealed = clueRevealed
        )
    }
}
