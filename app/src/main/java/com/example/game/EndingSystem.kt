package com.example.game

class EndingSystem(private val data: DataLoader) {

    /**
     * Evaluates endings strictly in order 1..10; first match wins per specification Section 9.
     */
    fun evaluate(
        flags: EndingProgressFlags,
        diaryPagesUnlocked: Set<Int>,
        trust: Int,
        coins: Int
    ): EndingDef {
        val id = when {
            flags.doppelgangerWon -> 1
            flags.fellInPipeLowSanity -> 2
            flags.lostToFridgeGirlNight7 -> 3
            diaryPagesUnlocked.size >= 7 && flags.gaveBlackBottleToFarhad -> 4
            flags.acceptedFarhadOffer -> 5
            trust >= 80 -> 6
            flags.banishedAllWithSaltMirror -> 7
            coins >= EconomySystem.SHOP_DEBT + EconomySystem.RICH_ESCAPE_EXTRA -> 8
            coins >= EconomySystem.SHOP_DEBT -> 9
            else -> 10
        }
        return data.endingsById[id] ?: data.endings.last()
    }
}
