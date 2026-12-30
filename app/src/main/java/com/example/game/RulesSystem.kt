package com.example.game

class RulesSystem(private val data: DataLoader) {

    fun rulesForNight(night: Int): List<RuleEntry> {
        val list = mutableListOf<RuleEntry>()
        for (n in 1..night.coerceAtMost(7)) {
            val nd = data.nightsById[n] ?: continue
            list.add(
                RuleEntry(
                    night = n,
                    text = nd.newRule,
                    stamped = true,
                    isFakeContradiction = false
                )
            )
        }
        if (night == 6) {
            // Unstamped contradictory fake rules on Night 6
            list.add(
                RuleEntry(
                    night = 6,
                    text = "به همه‌ی مشتری‌ها اول نوشیدنی سرد بده (بدون مهر).",
                    stamped = false,
                    isFakeContradiction = true
                )
            )
            list.add(
                RuleEntry(
                    night = 6,
                    text = "اگر همزاد آمد، شیشه‌ی سیاه را به او بده (بدون مهر).",
                    stamped = false,
                    isFakeContradiction = true
                )
            )
        }
        return list
    }

    fun checkDeliveryCompliance(
        monster: MonsterDef,
        item: ItemDef,
        flipped: Boolean,
        requestedItemId: String,
        greeted: Boolean,
        flashlightOn: Boolean,
        night: Int
    ): Pair<Boolean, String> {
        // Night 1+ greeting rule
        if (night <= 5 && !greeted && monster.id !in listOf(8, 9, 12, 13, 14)) {
            return false to "اول سلام نکردی!"
        }
        return when (monster.id) {
            3 -> false to "مقلد را باید رد کنی، نه اینکه جنس بدهی!"
            4 -> {
                if (item.isCold) false to "به پیرمرد بی‌سایه نوشیدنی سرد دادی!"
                else if (item.id != "hot_tea") false to "پیرمرد چای داغ می‌خواست."
                else true to ""
            }
            6 -> {
                if (item.id != "mirror") false to "نقاب‌فروش آینه می‌خواست."
                else if (!flipped) false to "آینه را پشت‌ورو نکردی!"
                else true to ""
            }
            7 -> {
                if (flashlightOn) false to "چراغ‌قوه روشن بود و چشمش سوخت!"
                else if (item.id != "milk") false to "خزنده‌ی سقف شیر می‌خواست."
                else true to ""
            }
            13 -> false to "همزاد را نباید راه بدهی! باید ردش کنی."
            else -> {
                if (item.id == requestedItemId) true to ""
                else false to "جنس اشتباه تحویل دادی."
            }
        }
    }
}
