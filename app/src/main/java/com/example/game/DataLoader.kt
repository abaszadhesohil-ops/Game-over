package com.example.game

import android.content.Context
import org.json.JSONArray

class DataLoader(context: Context) {
    val items: List<ItemDef>
    val itemsById: Map<String, ItemDef>
    val monsters: List<MonsterDef>
    val monstersById: Map<Int, MonsterDef>
    val nights: List<NightDef>
    val nightsById: Map<Int, NightDef>
    val endings: List<EndingDef>
    val endingsById: Map<Int, EndingDef>

    init {
        items = parseItems(context.assets.open("data/items.json").bufferedReader().use { it.readText() })
        itemsById = items.associateBy { it.id }

        monsters = parseMonsters(context.assets.open("data/monsters.json").bufferedReader().use { it.readText() })
        monstersById = monsters.associateBy { it.id }

        nights = parseNights(context.assets.open("data/nights.json").bufferedReader().use { it.readText() })
        nightsById = nights.associateBy { it.id }

        endings = parseEndings(context.assets.open("data/endings.json").bufferedReader().use { it.readText() })
        endingsById = endings.associateBy { it.id }
    }

    private fun parseItems(json: String): List<ItemDef> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val loc = when (o.getString("location")) {
                "FRIDGE" -> ShopZone.FRIDGE
                "COUNTER" -> ShopZone.COUNTER
                "STORAGE" -> ShopZone.STORAGE
                else -> ShopZone.SHELVES
            }
            ItemDef(
                id = o.getString("id"),
                name = o.getString("name"),
                sellPrice = o.getInt("sellPrice"),
                buyPrice = o.getInt("buyPrice"),
                location = loc,
                locationLabel = o.getString("locationLabel"),
                modelDesc = o.getString("modelDesc"),
                soundType = o.getString("soundType"),
                isCold = o.optBoolean("isCold", false)
            )
        }
    }

    private fun parseMonsters(json: String): List<MonsterDef> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val linesArr = o.getJSONArray("lines")
            val lines = List(linesArr.length()) { idx -> linesArr.getString(idx) }
            MonsterDef(
                id = o.getInt("id"),
                key = o.getString("key"),
                name = o.getString("name"),
                firstNight = o.getInt("firstNight"),
                orderItemId = o.getString("orderItemId"),
                orderCount = o.getInt("orderCount"),
                orderLabel = o.getString("orderLabel"),
                rule = o.getString("rule"),
                lines = lines,
                thankLine = o.getString("thankLine"),
                angryLine = o.getString("angryLine"),
                clueLine = o.getString("clueLine"),
                backstory = o.getString("backstory"),
                scareDesc = o.getString("scareDesc"),
                soundHint = o.getString("soundHint"),
                appearance = o.getString("appearance")
            )
        }
    }

    private fun parseNights(json: String): List<NightDef> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val nm = o.getJSONArray("newMonsters")
            val pool = o.getJSONArray("monsterPool")
            NightDef(
                id = o.getInt("id"),
                title = o.getString("title"),
                newMonsters = List(nm.length()) { nm.getInt(it) },
                monsterPool = List(pool.length()) { pool.getInt(it) },
                newRule = o.getString("newRule"),
                event = o.getString("event"),
                secret = o.getString("secret"),
                customers = o.getInt("customers"),
                patienceSeconds = o.getInt("patienceSeconds"),
                maxRandomScares = o.getInt("maxRandomScares"),
                radio = o.getString("radio"),
                diaryPage = o.getInt("diaryPage"),
                diaryText = o.getString("diaryText")
            )
        }
    }

    private fun parseEndings(json: String): List<EndingDef> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            EndingDef(
                id = o.getInt("id"),
                title = o.getString("title"),
                condition = o.getString("condition"),
                scene = o.getString("scene"),
                narrative = o.getString("narrative"),
                palette = o.getString("palette")
            )
        }
    }
}
