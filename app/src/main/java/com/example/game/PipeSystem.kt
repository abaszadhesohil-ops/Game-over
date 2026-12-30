package com.example.game

import kotlin.random.Random

class PipeSystem(private val eventBus: EventBus) {
    val queue = mutableListOf<PipeOrder>()
    val readyToCollect = mutableListOf<String>()
    var pipeAttackActive: Boolean = false
        private set
    var valveTimer: Float = 0f
        private set
    var knockCount: Int = 0
        private set
    var hatchOpen: Boolean = false
        private set

    fun reset() {
        queue.clear()
        readyToCollect.clear()
        pipeAttackActive = false
        valveTimer = 0f
        knockCount = 0
        hatchOpen = false
    }

    fun isBlackBottleUnlocked(night: Int): Boolean = night >= 5

    fun orderItem(itemId: String, night: Int, triggerWrongItem: Boolean = false) {
        val delay = Random.nextFloat() * 3f + 3f // 3 to 6 seconds
        val actualItem = if (triggerWrongItem && night == 2 && itemId != "salt") "salt" else itemId
        queue.add(PipeOrder(actualItem, delay, delay, isWrongItemEvent = (actualItem != itemId)))
        eventBus.emit(GameEvent.PlaySound("computer_key"))
    }

    fun startPipeAttack() {
        pipeAttackActive = true
        valveTimer = 4.0f
        knockCount = 3
        hatchOpen = true
        eventBus.emit(GameEvent.PlaySound("pipe_knock"))
        eventBus.emit(GameEvent.ToastMessage("لوله سه بار کوبید! سریع شیر لوله را در انبار ببند (۴ ثانیه)!", isWarning = true))
        eventBus.emit(GameEvent.CameraShake(0.35f, 0.5f))
    }

    fun closeValve(): Boolean {
        if (!pipeAttackActive && !hatchOpen) return false
        val wasAttack = pipeAttackActive
        pipeAttackActive = false
        valveTimer = 0f
        knockCount = 0
        hatchOpen = false
        eventBus.emit(GameEvent.PlaySound("pipe_valve"))
        if (wasAttack) {
            eventBus.emit(GameEvent.ToastMessage("شیر لوله بسته شد. فعلاً آرام است."))
        }
        return wasAttack
    }

    fun tick(dt: Float, onPipeFail: () -> Unit, onDelivered: (String, Boolean) -> Unit) {
        val iter = queue.iterator()
        while (iter.hasNext()) {
            val order = iter.next()
            val nextRem = order.remainingSec - dt
            if (nextRem <= 0f) {
                iter.remove()
                readyToCollect.add(order.itemId)
                eventBus.emit(GameEvent.PlaySound("pipe_drop"))
                onDelivered(order.itemId, order.isWrongItemEvent)
            } else {
                val idx = queue.indexOf(order)
                if (idx >= 0) queue[idx] = order.copy(remainingSec = nextRem)
            }
        }

        if (pipeAttackActive) {
            valveTimer -= dt
            if (valveTimer <= 0f) {
                pipeAttackActive = false
                valveTimer = 0f
                knockCount = 0
                onPipeFail()
            }
        }
    }

    fun popReadyItem(itemId: String): Boolean = readyToCollect.remove(itemId)
}
