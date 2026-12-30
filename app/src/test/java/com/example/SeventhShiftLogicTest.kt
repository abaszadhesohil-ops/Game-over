package com.example

import com.example.game.EconomySystem
import com.example.game.EndingDef
import com.example.game.EndingProgressFlags
import com.example.game.EndingSystem
import com.example.game.EventBus
import com.example.game.ItemDef
import com.example.game.DataLoader
import com.example.game.MonsterDef
import com.example.game.NightDef
import com.example.game.RulesSystem
import com.example.game.ShopZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeventhShiftLogicTest {

    @Test
    fun economy_allowsReaching7000DebtAnd10000RichEscape() {
        val bus = EventBus()
        val eco = EconomySystem(bus)
        val customersPerNight = listOf(4, 5, 6, 7, 8, 9, 10)
        for (nightIdx in customersPerNight.indices) {
            val night = nightIdx + 1
            repeat(customersPerNight[nightIdx]) {
                eco.buyItem(
                    ItemDef(
                        id = "candle", name = "شمع", sellPrice = 14, buyPrice = 7,
                        location = ShopZone.SHELVES, locationLabel = "قفسه",
                        modelDesc = "", soundType = "", isCold = false
                    )
                )
                eco.recordSale(itemSellPrice = 14, night = night, greeted = true, patienceRatio = 0.7f)
            }
            eco.awardNightShiftPaycheck(night = night, damage = 10)
        }
        assertTrue(
            "Expected coins (${eco.coins}) to clear debt (7000) and reach Rich Escape (10000)",
            eco.coins >= EconomySystem.SHOP_DEBT + EconomySystem.RICH_ESCAPE_EXTRA
        )
    }

    @Test
    fun economy_allowsCreditOrderWithoutSoftLock() {
        val eco = EconomySystem(EventBus())
        eco.loadCoins(2)
        val boughtOnCredit = eco.buyItem(
            ItemDef(
                id = "black_bottle", name = "شیشه‌ی سیاه", sellPrice = 90, buyPrice = 45,
                location = ShopZone.STORAGE, locationLabel = "لوله",
                modelDesc = "", soundType = "", isCold = false
            )
        )
        assertTrue(boughtOnCredit)
        assertEquals(-43, eco.coins)
    }
}
