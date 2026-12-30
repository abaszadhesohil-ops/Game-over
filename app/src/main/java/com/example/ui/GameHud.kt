package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.CustomerState
import com.example.game.EconomySystem
import com.example.game.GameSnapshot
import com.example.game.GameStateMachine
import com.example.game.ShopZone
import com.example.ui.theme.AgedWoodDark
import com.example.ui.theme.AgedWoodHighlight
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassTarnished
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.Parchment
import com.example.ui.theme.ParchmentMuted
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
        // Extra hallucination pulse border when sanity is very low
        if (snapshot.hallucinationActive || snapshot.whisperActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.Transparent,
                                if (snapshot.hallucinationActive) Color(0x6E480A14) else Color(0x361A1026)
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
            // ===== TOP BAR: Aged Wood & Brass Status Plaque =====
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WoodBrassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    alpha = 0.90f
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatBadge(ShopIcons.Clock, clockStr, BrassBright)
                        StatBadge(ShopIcons.Coin, toPersianDigits(snapshot.coins.toString()), Color(0xFFF6C667))
                        StatBadge(
                            ShopIcons.SanityEye,
                            toPersianDigits("${snapshot.sanity}٪"),
                            if (snapshot.sanity < 35) WarningCrimson else FridgeCyan
                        )
                        StatBadge(
                            ShopIcons.DamageCrack,
                            toPersianDigits("${snapshot.damage}٪"),
                            if (snapshot.damage > 60) WarningCrimson else ParchmentMuted
                        )
                        BrassIconButton(
                            icon = ShopIcons.PauseBars,
                            contentDescription = "توقف",
                            tint = BrassBright,
                            testTag = "hud_pause_button"
                        ) {
                            vm.uiClick()
                            vm.pauseGame()
                        }
                    }
                }

                // Active Night plaque + utility tool strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xC8140F0B), RoundedCornerShape(10.dp))
                            .border(1.dp, BrassTarnished.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .weight(1f, fill = false)
                    ) {
                        Text(
                            text = "شب ${toPersianDigits(snapshot.night.toString())}: ${snapshot.nightTitle} (${toPersianDigits(snapshot.customersDoneThisNight.toString())}/${toPersianDigits(snapshot.customersTargetThisNight.toString())})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Parchment,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        HudToolButton(
                            icon = ShopIcons.DiaryBook,
                            label = "دفترچه",
                            active = snapshot.diaryOpen,
                            accent = BrassAmber,
                            tag = "hud_diary_button"
                        ) {
                            vm.uiClick()
                            vm.toggleDiary()
                        }

                        HudToolButton(
                            icon = ShopIcons.Flashlight,
                            label = "چراغ",
                            active = snapshot.flashlightOn,
                            accent = BrassBright,
                            tag = "hud_flashlight_button"
                        ) {
                            vm.uiClick()
                            vm.toggleFlashlight()
                        }

                        HudToolButton(
                            icon = ShopIcons.HideMask,
                            label = if (snapshot.hiding) "بیرون" else "پنهان",
                            active = snapshot.hiding,
                            accent = NeonGreen,
                            tag = "hud_hide_button"
                        ) {
                            vm.uiClick(heavy = true)
                            vm.toggleHide()
                        }
                    }
                }

                // Critical alerts & banners
                if (snapshot.pipeAttackActive) {
                    HudAlertBanner(
                        icon = ShopIcons.ValveWheel,
                        text = "خطر لوله! شیر را ببند (${toPersianDigits(snapshot.pipeValveTimer.toInt().coerceAtLeast(1).toString())} ثانیه)",
                        color = WarningCrimson
                    )
                }
                if (snapshot.powerOut) {
                    HudAlertBanner(
                        icon = ShopIcons.PowerBolt,
                        text = "برق قطع شده! به انبار برو و جعبه‌فیوز را بزن.",
                        color = WarningCrimson
                    )
                }
                if (snapshot.fridgeOpen && snapshot.night >= 5) {
                    HudAlertBanner(
                        icon = ShopIcons.FridgeSnow,
                        text = "یخچال باز است! (${toPersianDigits((5 - snapshot.fridgeOpenTimer.toInt()).coerceAtLeast(0).toString())} ثانیه)",
                        color = FridgeCyan
                    )
                }
                if (snapshot.statusBanner.isNotBlank()) {
                    HudAlertBanner(
                        icon = if (snapshot.statusIsWarning) ShopIcons.WarningSkull else ShopIcons.SparkStar,
                        text = snapshot.statusBanner,
                        color = if (snapshot.statusIsWarning) WarningCrimson else BrassAmber
                    )
                }
                if (snapshot.smallEventBanner.isNotBlank()) {
                    HudAlertBanner(
                        icon = ShopIcons.Bell,
                        text = snapshot.smallEventBanner,
                        color = Color(0xFFB398DC)
                    )
                }
                if (snapshot.tutorialHint.isNotBlank() && snapshot.statusBanner.isBlank()) {
                    HudAlertBanner(
                        icon = ShopIcons.CheckSeal,
                        text = snapshot.tutorialHint,
                        color = NeonGreen
                    )
                }

                // ===== ORDER BUBBLE (Redesigned Parchment + Brass + Neon Green Accent) =====
                val cust = snapshot.customer
                if (cust != null && (snapshot.zone == ShopZone.COUNTER || snapshot.zone == ShopZone.ENTRANCE)) {
                    val angry = cust.state == CustomerState.ANGRY || cust.state == CustomerState.ATTACK
                    val borderCol = if (angry) WarningCrimson else BrassAmber
                    ParchmentCard(
                        borderColor = borderCol,
                        darkMode = angry,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (angry) WarningCrimson else NeonGreen)
                                    )
                                    Text(
                                        text = if (cust.isMimicDisguisedAsId != null) {
                                            "مشتری آشنا... (${cust.mimicDiffHint})"
                                        } else {
                                            cust.monster.name
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (angry) WarningCrimson else BrassBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .background(Color(0xD0072013), RoundedCornerShape(8.dp))
                                        .border(1.dp, NeonGreen.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "سفارش: ${cust.monster.orderLabel}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeonGreen
                                    )
                                }
                            }

                            Text(
                                text = "«${cust.lineText}»",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Parchment
                            )

                            val patienceFrac = if (cust.maxPatience > 0f) (cust.patience / cust.maxPatience).coerceIn(0f, 1f) else 0f
                            OrnateProgressBar(
                                progress = patienceFrac,
                                fillColor = if (patienceFrac < 0.3f) WarningCrimson else BrassAmber,
                                height = 7.dp
                            )

                            if (cust.monster.id == 1 && cust.stareTimer > 0.4f) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(ShopIcons.SanityEye, contentDescription = null, tint = WarningCrimson, modifier = Modifier.size(14.dp))
                                    Text(
                                        "هشدار خیره شدن به مرد بلند: ${toPersianDigits(cust.stareTimer.toInt().toString())}/۳ ثانیه",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarningCrimson
                                    )
                                }
                            }
                            if (cust.monster.id == 8) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(ShopIcons.WarningSkull, contentDescription = null, tint = if (cust.barkCount >= 2) WarningCrimson else BrassAmber, modifier = Modifier.size(14.dp))
                                    Text(
                                        "پارس‌های سگ: ${toPersianDigits(cust.barkCount.toString())}/۳",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cust.barkCount >= 2) WarningCrimson else BrassAmber
                                    )
                                }
                            }
                        }
                    }
                } else if (cust != null && snapshot.zone in listOf(ShopZone.STORAGE, ShopZone.FRIDGE, ShopZone.SHELVES, ShopZone.BASEMENT)) {
                    HudAlertBanner(
                        icon = ShopIcons.Bell,
                        text = "از پشت مغازه پیشخوان دیده نمی‌شود... صدای مشتری می‌آید (صبر: ${toPersianDigits(cust.patience.toInt().toString())} ثانیه)",
                        color = ParchmentMuted
                    )
                }
            }

            // ===== BOTTOM AREA: Action Strip + Held Items + Zone Nav Dock =====
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ZoneActionStrip(snapshot, vm)

                // Held Items Tray (max 3)
                if (snapshot.heldItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        snapshot.heldItems.forEach { held ->
                            val def = vm.data.itemsById[held.itemId]
                            ParchmentCard(
                                borderColor = FridgeCyan.copy(alpha = 0.75f),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = (def?.name ?: held.itemId) + (if (held.flipped) " (پشت‌ورو)" else ""),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Parchment
                                    )
                                    if (held.itemId == "mirror") {
                                        BrassIconButton(
                                            icon = ShopIcons.MirrorFlip,
                                            contentDescription = "پشت‌ورو",
                                            tint = BrassBright,
                                            testTag = "flip_mirror_${held.uid}"
                                        ) {
                                            vm.uiClick()
                                            vm.flipHeldMirror(held.uid)
                                        }
                                    }
                                    if (snapshot.zone == ShopZone.COUNTER && snapshot.customer != null) {
                                        BrassActionButton(
                                            text = "تحویل",
                                            onClick = {
                                                vm.uiClick(heavy = true)
                                                vm.deliverItemToCustomer(held.uid)
                                            },
                                            icon = ShopIcons.HandDeliver,
                                            accentColor = BrassBright,
                                            primary = true,
                                            minHeight = 48.dp,
                                            testTag = "deliver_${held.itemId}"
                                        )
                                    }
                                    BrassIconButton(
                                        icon = ShopIcons.CrossX,
                                        contentDescription = "گذاشتن",
                                        tint = WarningCrimson,
                                        testTag = "drop_${held.uid}"
                                    ) {
                                        vm.uiClick()
                                        vm.dropHeldItem(held.uid)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Aged Wood & Brass Zone Navigation Bar
                WoodBrassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    alpha = 0.92f
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ZoneNavTab(ShopZone.COUNTER, ShopIcons.CounterStore, snapshot.zone == ShopZone.COUNTER) {
                            vm.uiClick(); vm.moveToZone(ShopZone.COUNTER)
                        }
                        ZoneNavTab(ShopZone.ENTRANCE, ShopIcons.DoorArch, snapshot.zone == ShopZone.ENTRANCE) {
                            vm.uiClick(); vm.moveToZone(ShopZone.ENTRANCE)
                        }
                        ZoneNavTab(ShopZone.HALLWAY, ShopIcons.HallwayKey, snapshot.zone == ShopZone.HALLWAY) {
                            vm.uiClick(); vm.moveToZone(ShopZone.HALLWAY)
                        }
                        ZoneNavTab(ShopZone.STORAGE, ShopIcons.CrtMonitor, snapshot.zone == ShopZone.STORAGE) {
                            vm.uiClick(); vm.moveToZone(ShopZone.STORAGE)
                        }
                        ZoneNavTab(ShopZone.FRIDGE, ShopIcons.FridgeSnow, snapshot.zone == ShopZone.FRIDGE) {
                            vm.uiClick(); vm.moveToZone(ShopZone.FRIDGE)
                        }
                        ZoneNavTab(ShopZone.SHELVES, ShopIcons.ShelfCrate, snapshot.zone == ShopZone.SHELVES) {
                            vm.uiClick(); vm.moveToZone(ShopZone.SHELVES)
                        }
                        if (snapshot.night >= 6) {
                            ZoneNavTab(ShopZone.BASEMENT, ShopIcons.BasementStairs, snapshot.zone == ShopZone.BASEMENT) {
                                vm.uiClick(); vm.moveToZone(ShopZone.BASEMENT)
                            }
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
                BrassActionButton(
                    text = "چای داغ (${toPersianDigits((snapshot.stock["hot_tea"] ?: 0).toString())})",
                    onClick = { vm.uiClick(); vm.pickupWorldItem("hot_tea") },
                    icon = ShopIcons.TeaCup,
                    accentColor = BrassAmber,
                    primary = false,
                    minHeight = 50.dp,
                    testTag = "pickup_hot_tea"
                )
                if (snapshot.phoneSilentRinging) {
                    BrassActionButton(
                        text = "پاسخ به تلفن بی‌صدا",
                        onClick = { vm.uiClick(heavy = true); vm.answerPhoneSilent() },
                        icon = ShopIcons.Phone,
                        accentColor = WarningCrimson,
                        primary = true,
                        textColor = Color.White,
                        minHeight = 50.dp,
                        testTag = "answer_phone"
                    )
                }
                val cust = snapshot.customer
                if (cust != null) {
                    if (!cust.greeted) {
                        NeonTerminalButton(
                            text = "سلام",
                            onClick = { vm.uiClick(); vm.greetCustomer() },
                            icon = ShopIcons.Bell,
                            active = false,
                            minHeight = 50.dp,
                            testTag = "greet_button"
                        )
                    }
                    if (cust.monster.id == 2) {
                        BrassActionButton(
                            text = "درباره‌ی آب بپرس",
                            onClick = { vm.uiClick(heavy = true); vm.mentionWaterToWetBride() },
                            icon = ShopIcons.WarningSkull,
                            accentColor = WarningCrimson,
                            primary = false,
                            minHeight = 50.dp,
                            testTag = "bride_water_trap"
                        )
                    }
                    if (cust.monster.id == 12) {
                        val q = cust.inspectorQuestion
                        q?.options?.forEachIndexed { idx, opt ->
                            BrassActionButton(
                                text = opt,
                                onClick = { vm.uiClick(); vm.answerInspectorQuestion(idx) },
                                icon = ShopIcons.CheckSeal,
                                accentColor = FridgeCyan,
                                primary = false,
                                minHeight = 50.dp,
                                testTag = "inspector_opt_$idx"
                            )
                        }
                        BrassActionButton(
                            text = "رشوه (${toPersianDigits(EconomySystem.INSPECTOR_BRIBE.toString())})",
                            onClick = { vm.uiClick(heavy = true); vm.bribeInspector() },
                            icon = ShopIcons.Coin,
                            accentColor = BrassAmber,
                            primary = true,
                            minHeight = 50.dp,
                            testTag = "inspector_bribe"
                        )
                    }
                    if (cust.monster.id == 14) {
                        BrassActionButton(
                            text = "دادن شیشه‌ی سیاه",
                            onClick = { vm.uiClick(heavy = true); vm.farhadChoiceGiveBlackBottle() },
                            icon = ShopIcons.BottleDark,
                            accentColor = Color(0xFFA78BFA),
                            primary = false,
                            minHeight = 50.dp,
                            testTag = "farhad_black_bottle"
                        )
                        BrassActionButton(
                            text = "پذیرش پیشنهاد فرهاد",
                            onClick = { vm.uiClick(heavy = true); vm.farhadChoiceAcceptOffer() },
                            icon = ShopIcons.WarningSkull,
                            accentColor = WarningCrimson,
                            primary = false,
                            minHeight = 50.dp,
                            testTag = "farhad_accept"
                        )
                        if (snapshot.hasBasementKey) {
                            BrassActionButton(
                                text = "سپردن کلید",
                                onClick = { vm.uiClick(heavy = true); vm.farhadChoiceGiveKey() },
                                icon = ShopIcons.HallwayKey,
                                accentColor = BrassBright,
                                primary = true,
                                minHeight = 50.dp,
                                testTag = "farhad_key"
                            )
                        }
                    }
                    BrassActionButton(
                        text = "راندن (نمک/آینه)",
                        onClick = { vm.uiClick(heavy = true); vm.banishCustomerWithSaltOrMirror() },
                        icon = ShopIcons.BanishSalt,
                        accentColor = Color(0xFFC4B5FD),
                        primary = false,
                        minHeight = 50.dp,
                        testTag = "banish_button"
                    )
                    BrassActionButton(
                        text = "رد کردن",
                        onClick = { vm.uiClick(heavy = true); vm.rejectCustomer() },
                        icon = ShopIcons.CrossX,
                        accentColor = WarningCrimson,
                        primary = false,
                        minHeight = 50.dp,
                        testTag = "reject_button"
                    )
                }
            }
            ShopZone.STORAGE -> {
                NeonTerminalButton(
                    text = "باز کردن کامپیوتر",
                    onClick = { vm.uiClick(); vm.openComputer() },
                    icon = ShopIcons.CrtMonitor,
                    active = true,
                    minHeight = 50.dp,
                    testTag = "open_computer_button"
                )
                if (snapshot.pipeAttackActive || snapshot.pipeHatchOpen) {
                    BrassActionButton(
                        text = "بستن شیر لوله!",
                        onClick = { vm.uiClick(heavy = true); vm.closePipeValve() },
                        icon = ShopIcons.ValveWheel,
                        accentColor = WarningCrimson,
                        primary = true,
                        textColor = Color.White,
                        minHeight = 50.dp,
                        testTag = "close_valve_button"
                    )
                }
                if (snapshot.powerOut) {
                    BrassActionButton(
                        text = "وصل جعبه‌فیوز!",
                        onClick = { vm.uiClick(heavy = true); vm.restorePowerAtFuseBox() },
                        icon = ShopIcons.PowerBolt,
                        accentColor = BrassBright,
                        primary = true,
                        minHeight = 50.dp,
                        testTag = "fuse_box_button"
                    )
                }
                snapshot.readyFromPipe.forEach { itemId ->
                    val name = vm.data.itemsById[itemId]?.name ?: itemId
                    BrassActionButton(
                        text = "برداشت از لوله: $name",
                        onClick = { vm.uiClick(); vm.collectFromPipe(itemId) },
                        icon = ShopIcons.HandDeliver,
                        accentColor = FridgeCyan,
                        primary = false,
                        minHeight = 50.dp,
                        testTag = "pipe_collect_$itemId"
                    )
                }
            }
            ShopZone.FRIDGE -> {
                BrassActionButton(
                    text = if (snapshot.fridgeOpen) "بستن آرام یخچال" else "باز کردن یخچال",
                    onClick = { vm.uiClick(); vm.toggleFridge() },
                    icon = ShopIcons.FridgeSnow,
                    accentColor = FridgeCyan,
                    primary = false,
                    minHeight = 50.dp,
                    testTag = "fridge_toggle_button"
                )
                if (snapshot.fridgeOpen) {
                    BrassActionButton(
                        text = "محکم بستن!",
                        onClick = { vm.uiClick(heavy = true); vm.closeFridgeSlam() },
                        icon = ShopIcons.DamageCrack,
                        accentColor = WarningCrimson,
                        primary = true,
                        textColor = Color.White,
                        minHeight = 50.dp,
                        testTag = "fridge_slam_button"
                    )
                }
                listOf("water", "red_soda", "milk").forEach { id ->
                    val def = vm.data.itemsById[id] ?: return@forEach
                    BrassActionButton(
                        text = "${def.name} (${toPersianDigits((snapshot.stock[id] ?: 0).toString())})",
                        onClick = { vm.uiClick(); vm.pickupWorldItem(id) },
                        icon = ShopIcons.BottleDark,
                        accentColor = FridgeCyan,
                        primary = false,
                        minHeight = 50.dp,
                        testTag = "pickup_$id"
                    )
                }
            }
            ShopZone.SHELVES -> {
                listOf("canned_food", "bread", "candle", "salt", "battery", "mirror", "bandage").forEach { id ->
                    val def = vm.data.itemsById[id] ?: return@forEach
                    BrassActionButton(
                        text = "${def.name} (${toPersianDigits((snapshot.stock[id] ?: 0).toString())})",
                        onClick = { vm.uiClick(); vm.pickupWorldItem(id) },
                        icon = ShopIcons.ShelfCrate,
                        accentColor = BrassAmber,
                        primary = false,
                        minHeight = 50.dp,
                        testTag = "pickup_$id"
                    )
                }
            }
            ShopZone.ENTRANCE -> {
                BrassActionButton(
                    text = "برگشت به پیشخوان",
                    onClick = { vm.uiClick(); vm.moveToZone(ShopZone.COUNTER) },
                    icon = ShopIcons.BackArrow,
                    accentColor = BrassAmber,
                    primary = false,
                    minHeight = 50.dp,
                    testTag = "back_counter_btn"
                )
            }
            ShopZone.HALLWAY -> {
                NeonTerminalButton(
                    text = "رفتن به انبار",
                    onClick = { vm.uiClick(); vm.moveToZone(ShopZone.STORAGE) },
                    icon = ShopIcons.CrtMonitor,
                    minHeight = 50.dp,
                    testTag = "hall_to_storage"
                )
                BrassActionButton(
                    text = "برگشت به پیشخوان",
                    onClick = { vm.uiClick(); vm.moveToZone(ShopZone.COUNTER) },
                    icon = ShopIcons.BackArrow,
                    accentColor = BrassAmber,
                    primary = false,
                    minHeight = 50.dp,
                    testTag = "hall_to_counter"
                )
            }
            ShopZone.BASEMENT -> {
                NeonTerminalButton(
                    text = "بالا رفتن به انبار",
                    onClick = { vm.uiClick(); vm.moveToZone(ShopZone.STORAGE) },
                    icon = ShopIcons.BackArrow,
                    minHeight = 50.dp,
                    testTag = "basement_to_storage"
                )
            }
        }
    }
}

@Composable
private fun StatBadge(icon: ImageVector, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = value, tint = color, modifier = Modifier.size(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
private fun BrassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x88140F0B))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun HudToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hud_tool_scale"
    )
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (active) Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.72f)))
                else Brush.verticalGradient(listOf(AgedWoodHighlight.copy(alpha = 0.92f), AgedWoodDark.copy(alpha = 0.96f)))
            )
            .border(1.4.dp, if (active) Color.White.copy(alpha = 0.65f) else accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = accent),
                onClick = onClick
            )
            .testTag(tag)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF140D05) else accent,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (active) Color(0xFF140D05) else Parchment
            )
        }
    }
}

@Composable
private fun ZoneNavTab(
    zone: ShopZone,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "zone_nav_scale"
    )
    Box(
        modifier = Modifier
            .heightIn(min = 50.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) Brush.verticalGradient(listOf(BrassBright, BrassAmber))
                else Brush.verticalGradient(listOf(Color(0xD8241A13), Color(0xE816100C)))
            )
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.6f) else BrassTarnished.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = BrassBright),
                onClick = onClick
            )
            .testTag("zone_btn_${zone.name.lowercase()}")
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(NeonGreen)
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = zone.labelFa,
                tint = if (selected) Color(0xFF1A1005) else BrassAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = zone.labelFa,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color(0xFF1A1005) else Parchment
            )
        }
    }
}

@Composable
private fun HudAlertBanner(icon: ImageVector, text: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xDE16100E), RoundedCornerShape(11.dp))
            .border(1.3.dp, color.copy(alpha = 0.85f), RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
