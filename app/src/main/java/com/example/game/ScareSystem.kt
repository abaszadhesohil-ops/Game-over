package com.example.game

import kotlin.random.Random

class ScareSystem(private val eventBus: EventBus) {
    var activeMonsterId: Int? = null
        private set
    var activeReason: String = ""
        private set
    var activeDuration: Float = 0.9f
        private set
    var activeElapsed: Float = 0f
        private set

    private var lastScareMonsterId: Int? = null
    private var cooldownRemaining: Float = 0f
    private var randomScaresDoneThisNight: Int = 0
    private var smallEventTimer: Float = 22f

    val isScaring: Boolean get() = activeMonsterId != null
    val progress: Float get() = if (activeDuration > 0f) (activeElapsed / activeDuration).coerceIn(0f, 1f) else 1f

    fun resetNight() {
        activeMonsterId = null
        activeReason = ""
        activeElapsed = 0f
        randomScaresDoneThisNight = 0
        smallEventTimer = 18f + Random.nextFloat() * 14f
        cooldownRemaining = 20f // brief grace at night start
    }

    fun canTriggerRandomScare(maxScares: Int): Boolean {
        return activeMonsterId == null && cooldownRemaining <= 0f && randomScaresDoneThisNight < maxScares
    }

    fun triggerScare(
        monsterId: Int,
        reason: String,
        intensity: Float,
        vibrationEnabled: Boolean,
        forced: Boolean = false
    ): Boolean {
        // Respect non-repeat and 60s cooldown for random scares; forced failure scares always fire (shifting if same monster)
        if (!forced && (cooldownRemaining > 0f || monsterId == lastScareMonsterId)) return false
        val finalMonsterId = if (forced && monsterId == lastScareMonsterId) {
            ((monsterId % 14) + 1)
        } else monsterId

        activeMonsterId = finalMonsterId
        activeReason = reason
        activeDuration = (0.65f + intensity.coerceIn(0.2f, 1f) * 0.5f).coerceIn(0.6f, 1.2f)
        activeElapsed = 0f
        lastScareMonsterId = finalMonsterId
        cooldownRemaining = 60f
        if (!forced) randomScaresDoneThisNight++

        eventBus.emit(GameEvent.PlaySound("jumpscare", intensity))
        eventBus.emit(GameEvent.CameraShake(0.9f * intensity, activeDuration))
        if (vibrationEnabled) {
            eventBus.emit(GameEvent.Vibrate((activeDuration * 420f).toLong().coerceIn(180L, 500L)))
        }
        return true
    }

    fun tickCooldownAndAmbient(
        dt: Float,
        zone: ShopZone,
        story: StorySystem,
        onSmallEvent: (String) -> Unit
    ) {
        if (cooldownRemaining > 0f) cooldownRemaining = (cooldownRemaining - dt).coerceAtLeast(0f)
        smallEventTimer -= dt
        if (smallEventTimer <= 0f) {
            smallEventTimer = 26f + Random.nextFloat() * 22f
            val list = story.locationAmbientEvents[zone].orEmpty()
            if (list.isNotEmpty()) {
                val chosen = list[Random.nextInt(list.size)]
                onSmallEvent(chosen)
            }
        }
    }

    fun tickActiveScare(dt: Float): Boolean {
        if (activeMonsterId == null) return true
        activeElapsed += dt
        if (activeElapsed >= activeDuration) {
            activeMonsterId = null
            activeElapsed = 0f
            return true
        }
        return false
    }
}
