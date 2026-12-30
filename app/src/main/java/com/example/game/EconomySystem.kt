package com.example.game

class EconomySystem(private val eventBus: EventBus) {
    companion object {
        const val STARTING_COINS = 500
        const val SHOP_DEBT = 7000
        const val RICH_ESCAPE_EXTRA = 3000
        const val INSPECTOR_BRIBE = 240
    }

    var coins: Int = STARTING_COINS
        private set
    var nightSalesIncome: Int = 0
        private set
    var nightPurchaseCost: Int = 0
        private set

    fun loadCoins(value: Int) {
        coins = value
    }

    fun resetNightTallies() {
        nightSalesIncome = 0
        nightPurchaseCost = 0
    }

    /**
     * Allows credit (نسیه) if coins are insufficient so the player can never get soft-locked.
     */
    fun buyItem(item: ItemDef): Boolean {
        val boughtOnCredit = coins < item.buyPrice
        coins -= item.buyPrice
        nightPurchaseCost += item.buyPrice
        eventBus.emit(GameEvent.PlaySound("computer_beep"))
        if (boughtOnCredit) {
            eventBus.emit(GameEvent.ToastMessage("«${item.name}» به صورت نسیه سفارش داده شد!", isWarning = true))
        }
        return boughtOnCredit
    }

    fun recordSale(itemSellPrice: Int, night: Int, greeted: Boolean, patienceRatio: Float): Int {
        // Balanced so skilled play across 7 nights (49 customers + 7 shift bonuses) comfortably passes 7,000 debt
        val shiftTip = 90 + night * 18
        val greetBonus = if (greeted) 35 else 0
        val speedBonus = (patienceRatio.coerceIn(0f, 1f) * 45f).toInt()
        val total = itemSellPrice + shiftTip + greetBonus + speedBonus
        coins += total
        nightSalesIncome += total
        eventBus.emit(GameEvent.PlaySound("coin"))
        return total
    }

    fun recordSpecialServiceReward(night: Int, bonus: Int = 180): Int {
        val total = bonus + night * 22
        coins += total
        nightSalesIncome += total
        eventBus.emit(GameEvent.PlaySound("coin"))
        return total
    }

    fun payInspectorBribe(): Boolean {
        coins -= INSPECTOR_BRIBE
        nightPurchaseCost += INSPECTOR_BRIBE
        eventBus.emit(GameEvent.PlaySound("coin"))
        return true
    }

    fun awardNightShiftPaycheck(night: Int, damage: Int): Int {
        val base = 360 + night * 115
        val cleanBonus = if (damage < 25) 180 else if (damage < 55) 70 else 0
        val total = base + cleanBonus
        coins += total
        return total
    }

    fun applyFinalDebtSettlement(): Int {
        val netAfterDebt = coins - SHOP_DEBT
        return netAfterDebt
    }
}
