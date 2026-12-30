package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.CustomerState
import com.example.game.EconomySystem
import com.example.game.GameSnapshot
import com.example.game.GameStateMachine
import com.example.game.ShopZone
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CrtGreen
import com.example.ui.theme.DampSurface
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.Parchment
import com.example.ui.theme.WarningCrimson

@Composable
fun GameHud(
    snapshot: GameSnapshot,
    vm: GameStateMachine
) {
    val hour = snapshot.clockHourFloat.toInt().coerceIn(0, 6)
    val minute = ((snapshot.clockHourFloat - hour) * 60f).toInt().coerceIn(0, 59)
    val clockStr = toPersianDigits("%02d:%02d".format(hour, minute))

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle sanity hallucination vignette
        if (snapshot.hallucinationActive || snapshot.whisperActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.Transparent,
                                if (snapshot.hallucinationActive) Color(0x66480C18) else Color(0x33181426)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ===== TOP BAR: Clock, Coins, Sanity, Damage, Utility Buttons =====
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = DampSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatPill(Icons.Rounded.Schedule, clockStr, BrassAmber)
                        StatPill(Icons.Rounded.MonetizationOn, toPersianDigits(snapshot.coins.toString()), Color(0xFFF6C667))
                        StatPill(
                            Icons.Rounded.Psychology,
                            toPersianDigits("${snapshot.sanity}٪"),
                            if (snapshot.sanity < 35) WarningCrimson else FridgeCyan
                        )
                        StatPill(
                            Icons.Rounded.Warning,
                            toPersianDigits("${snapshot.damage}٪"),
                            if (snapshot.damage > 60) WarningCrimson else Parchment.copy(alpha = 0.78f)
                        )
                        IconButton(
                            onClick = { vm.pauseGame() },
                            modifier = Modifier.testTag("hud_pause_button")
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = "توقف", tint = Parchment)
                        }
                    }
                }

                // Active Night / Utility row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0x99121922),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "شب ${toPersianDigits(snapshot.night.toString())}: ${snapshot.nightTitle} (${toPersianDigits(snapshot.customersDoneThisNight.toString())}/${toPersianDigits(snapshot.customersTargetThisNight.toString())})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Parchment.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallToolButton(
                            icon = Icons.Rounded.AutoStories,
                            label = "دفترچه",
                            active = snapshot.diaryOpen,
                            tag = "hud_diary_button"
                        ) { vm.toggleDiary() }

                        SmallToolButton(
                            icon = Icons.Rounded.FlashlightOn,
                            label = "چراغ",
                            active = snapshot.flashlightOn,
                            tag = "hud_flashlight_button"
                        ) { vm.toggleFlashlight() }

                        SmallToolButton(
                            icon = Icons.Rounded.VisibilityOff,
                            label = if (snapshot.hiding) "بیرون" else "پنهان",
                            active = snapshot.hiding,
                            tag = "hud_hide_button"
                        ) { vm.toggleHide() }
                    }
                }

                // Alerts: Pipe attack 4s, Power out, Fridge open 5s, Status banner, Tutorial hint
                if (snapshot.pipeAttackActive) {
                    AlertChip(
                        text = "خطر لوله! شیر را ببند (${toPersianDigits(snapshot.pipeValveTimer.toInt().coerceAtLeast(1).toString())} ثانیه)",
                        color = WarningCrimson
                    )
                }
                if (snapshot.powerOut) {
                    AlertChip("برق قطع شده! به انبار برو و جعبه‌فیوز را بزن.", WarningCrimson)
                }
                if (snapshot.fridgeOpen && snapshot.night >= 5) {
                    AlertChip(
                        "یخچال باز است! (${toPersianDigits((5 - snapshot.fridgeOpenTimer.toInt()).coerceAtLeast(0).toString())} ثانیه)",
                        FridgeCyan
                    )
                }
                if (snapshot.statusBanner.isNotBlank()) {
                    AlertChip(
                        text = snapshot.statusBanner,
                        color = if (snapshot.statusIsWarning) WarningCrimson else BrassAmber
                    )
                }
                if (snapshot.smallEventBanner.isNotBlank()) {
                    AlertChip(snapshot.smallEventBanner, Color(0xFF9F84C4))
                }
                if (snapshot.tutorialHint.isNotBlank() && snapshot.statusBanner.isBlank()) {
                    AlertChip(snapshot.tutorialHint, CrtGreen)
                }

                // Active Customer Panel (visible at Counter or Entrance, behind counter only audio cues!)
                val cust = snapshot.customer
                if (cust != null && (snapshot.zone == ShopZone.COUNTER || snapshot.zone == ShopZone.ENTRANCE)) {
                    Surface(
                        color = DampSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (cust.state == CustomerState.ANGRY || cust.state == CustomerState.ATTACK) WarningCrimson else BrassAmber.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (cust.isMimicDisguisedAsId != null) {
                                        "مشتری آشنا... (${cust.mimicDiffHint})"
                                    } else {
                                        cust.monster.name
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrassAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "سفارش: ${cust.monster.orderLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FridgeCyan
                                )
                            }

                            Text(
                                text = "«${cust.lineText}»",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Parchment
                            )

                            val patienceFrac = if (cust.maxPatience > 0f) (cust.patience / cust.maxPatience).coerceIn(0f, 1f) else 0f
                            LinearProgressIndicator(
                                progress = { patienceFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (patienceFrac < 0.3f) WarningCrimson else BrassAmber,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )

                            if (cust.monster.id == 1 && cust.stareTimer > 0.4f) {
                                Text(
                                    "هشدار خیره شدن به مرد بلند: ${toPersianDigits(cust.stareTimer.toInt().toString())}/۳ ثانیه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningCrimson
                                )
                            }
                            if (cust.monster.id == 8) {
                                Text(
                                    "پارس‌های سگ: ${toPersianDigits(cust.barkCount.toString())}/۳",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (cust.barkCount >= 2) WarningCrimson else BrassAmber
                                )
                            }
                        }
                    }
                } else if (cust != null && snapshot.zone in listOf(ShopZone.STORAGE, ShopZone.FRIDGE, ShopZone.SHELVES, ShopZone.BASEMENT)) {
                    Surface(
                        color = Color(0x99121922),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "از پشت مغازه پیشخوان دیده نمی‌شود... فقط صدای مشتری شنیده می‌شود (صبر: ${toPersianDigits(cust.patience.toInt().toString())} ثانیه)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Parchment.copy(alpha = 0.8f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // ===== BOTTOM AREA: Zone Actions + Held Items + Zone Navigation =====
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Zone-specific action strip
                ZoneActionStrip(snapshot, vm)

                // Held Items (max 3)
                if (snapshot.heldItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        snapshot.heldItems.forEach { held ->
                            val def = vm.data.itemsById[held.itemId]
                            Surface(
                                color = Color(0xDD1A2430),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FridgeCyan.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = (def?.name ?: held.itemId) + (if (held.flipped) " (پشت‌ورو)" else ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Parchment
                                    )
                                    if (held.itemId == "mirror") {
                                        IconButton(
                                            onClick = { vm.flipHeldMirror(held.uid) },
                                            modifier = Modifier.testTag("flip_mirror_${held.uid}")
                                        ) {
                                            Icon(Icons.Rounded.Flip, contentDescription = "پشت‌ورو", tint = BrassAmber, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (snapshot.zone == ShopZone.COUNTER && snapshot.customer != null) {
                                        Button(
                                            onClick = { vm.deliverItemToCustomer(held.uid) },
                                            colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("deliver_${held.itemId}")
                                        ) {
                                            Text("تحویل")
                                        }
                                    }
                                    IconButton(
                                        onClick = { vm.dropHeldItem(held.uid) },
                                        modifier = Modifier.testTag("drop_${held.uid}")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "گذاشتن", tint = WarningCrimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Large Bottom Zone Navigation Bar
                Surface(
                    color = DampSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ZoneNavBtn(ShopZone.COUNTER, Icons.Rounded.Storefront, snapshot.zone == ShopZone.COUNTER) { vm.moveToZone(ShopZone.COUNTER) }
                        ZoneNavBtn(ShopZone.ENTRANCE, Icons.Rounded.MeetingRoom, snapshot.zone == ShopZone.ENTRANCE) { vm.moveToZone(ShopZone.ENTRANCE) }
                        ZoneNavBtn(ShopZone.HALLWAY, Icons.Rounded.MeetingRoom, snapshot.zone == ShopZone.HALLWAY) { vm.moveToZone(ShopZone.HALLWAY) }
                        ZoneNavBtn(ShopZone.STORAGE, Icons.Rounded.Computer, snapshot.zone == ShopZone.STORAGE) { vm.moveToZone(ShopZone.STORAGE) }
                        ZoneNavBtn(ShopZone.FRIDGE, Icons.Rounded.Kitchen, snapshot.zone == ShopZone.FRIDGE) { vm.moveToZone(ShopZone.FRIDGE) }
                        ZoneNavBtn(ShopZone.SHELVES, Icons.Rounded.Inventory2, snapshot.zone == ShopZone.SHELVES) { vm.moveToZone(ShopZone.SHELVES) }
                        if (snapshot.night >= 6) {
                            ZoneNavBtn(ShopZone.BASEMENT, Icons.Rounded.Waves, snapshot.zone == ShopZone.BASEMENT) { vm.moveToZone(ShopZone.BASEMENT) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoneActionStrip(snapshot: GameSnapshot, vm: GameStateMachine) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (snapshot.zone) {
            ShopZone.COUNTER -> {
                // Samovar hot tea pickup directly from counter
                ActionChipButton("برداشت چای داغ (${snapshot.stock["hot_tea"] ?: 0})", BrassAmber, "pickup_hot_tea") {
                    vm.pickupWorldItem("hot_tea")
                }
                if (snapshot.phoneSilentRinging) {
                    ActionChipButton("پاسخ به تلفن بی‌صدا", WarningCrimson, "answer_phone") {
                        vm.answerPhoneSilent()
                    }
                }
                val cust = snapshot.customer
                if (cust != null) {
                    if (!cust.greeted) {
                        ActionChipButton("سلام", CrtGreen, "greet_button") { vm.greetCustomer() }
                    }
                    if (cust.monster.id == 2) {
                        ActionChipButton("درباره‌ی آب بپرس", WarningCrimson, "bride_water_trap") {
                            vm.mentionWaterToWetBride()
                        }
                    }
                    if (cust.monster.id == 12) {
                        val q = cust.inspectorQuestion
                        q?.options?.forEachIndexed { idx, opt ->
                            ActionChipButton(opt, FridgeCyan, "inspector_opt_$idx") {
                                vm.answerInspectorQuestion(idx)
                            }
                        }
                        ActionChipButton("رشوه (${toPersianDigits(EconomySystem.INSPECTOR_BRIBE.toString())})", BrassAmber, "inspector_bribe") {
                            vm.bribeInspector()
                        }
                    }
                    if (cust.monster.id == 14) {
                        ActionChipButton("دادن شیشه‌ی سیاه", Color(0xFF9F7AEA), "farhad_black_bottle") {
                            vm.farhadChoiceGiveBlackBottle()
                        }
                        ActionChipButton("پذیرش پیشنهاد فرهاد", WarningCrimson, "farhad_accept") {
                            vm.farhadChoiceAcceptOffer()
                        }
                        if (snapshot.hasBasementKey) {
                            ActionChipButton("سپردن کلید", BrassAmber, "farhad_key") {
                                vm.farhadChoiceGiveKey()
                            }
                        }
                    }
                    ActionChipButton("راندن (نمک/آینه)", Color(0xFFBCA8E0), "banish_button") {
                        vm.banishCustomerWithSaltOrMirror()
                    }
                    ActionChipButton("رد کردن", WarningCrimson, "reject_button") {
                        vm.rejectCustomer()
                    }
                }
            }
            ShopZone.STORAGE -> {
                ActionChipButton("باز کردن کامپیوتر", CrtGreen, "open_computer_button") { vm.openComputer() }
                if (snapshot.pipeAttackActive || snapshot.pipeHatchOpen) {
                    ActionChipButton("بستن شیر لوله!", WarningCrimson, "close_valve_button") { vm.closePipeValve() }
                }
                if (snapshot.powerOut) {
                    ActionChipButton("وصل جعبه‌فیوز!", BrassAmber, "fuse_box_button") { vm.restorePowerAtFuseBox() }
                }
                snapshot.readyFromPipe.forEach { itemId ->
                    val name = vm.data.itemsById[itemId]?.name ?: itemId
                    ActionChipButton("برداشت از لوله: $name", FridgeCyan, "pipe_collect_$itemId") {
                        vm.collectFromPipe(itemId)
                    }
                }
            }
            ShopZone.FRIDGE -> {
                ActionChipButton(
                    if (snapshot.fridgeOpen) "بستن آرام یخچال" else "باز کردن یخچال",
                    FridgeCyan,
                    "fridge_toggle_button"
                ) { vm.toggleFridge() }
                if (snapshot.fridgeOpen) {
                    ActionChipButton("محکم بستن!", WarningCrimson, "fridge_slam_button") { vm.closeFridgeSlam() }
                }
                listOf("water", "red_soda", "milk").forEach { id ->
                    val def = vm.data.itemsById[id] ?: return@forEach
                    ActionChipButton("${def.name} (${snapshot.stock[id] ?: 0})", FridgeCyan, "pickup_$id") {
                        vm.pickupWorldItem(id)
                    }
                }
            }
            ShopZone.SHELVES -> {
                listOf("canned_food", "bread", "candle", "salt", "battery", "mirror", "bandage").forEach { id ->
                    val def = vm.data.itemsById[id] ?: return@forEach
                    ActionChipButton("${def.name} (${snapshot.stock[id] ?: 0})", BrassAmber, "pickup_$id") {
                        vm.pickupWorldItem(id)
                    }
                }
            }
            ShopZone.ENTRANCE -> {
                ActionChipButton("برگشت به پیشخوان", BrassAmber, "back_counter_btn") { vm.moveToZone(ShopZone.COUNTER) }
            }
            ShopZone.HALLWAY -> {
                ActionChipButton("رفتن به انبار", CrtGreen, "hall_to_storage") { vm.moveToZone(ShopZone.STORAGE) }
                ActionChipButton("برگشت به پیشخوان", BrassAmber, "hall_to_counter") { vm.moveToZone(ShopZone.COUNTER) }
            }
            ShopZone.BASEMENT -> {
                ActionChipButton("بالا رفتن به انبار", CrtGreen, "basement_to_storage") { vm.moveToZone(ShopZone.STORAGE) }
            }
        }
    }
}

@Composable
private fun StatPill(icon: ImageVector, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = value, tint = color, modifier = Modifier.size(16.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun SmallToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) BrassAmber else Color(0xB8182230),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (active) Color(0xFF1A1206) else Parchment, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) Color(0xFF1A1206) else Parchment)
        }
    }
}

@Composable
private fun ActionChipButton(label: String, accent: Color, tag: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, accent),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color(0xD8111822),
            contentColor = Parchment
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Icon(Icons.Rounded.FrontHand, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ZoneNavBtn(zone: ShopZone, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) BrassAmber else Color(0xFF1D2735),
            contentColor = if (selected) Color(0xFF1A1206) else Parchment
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("zone_btn_${zone.name.lowercase()}")
    ) {
        Icon(icon, contentDescription = zone.labelFa, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(zone.labelFa, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun AlertChip(text: String, color: Color) {
    Surface(
        color = Color(0xDD141820),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
