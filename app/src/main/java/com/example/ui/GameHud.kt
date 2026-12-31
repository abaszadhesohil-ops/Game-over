package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

/**
 * Clean, uncluttered horror shop HUD:
 * - Only 4 core thumb buttons stay visible at the bottom (حرکت / دفترچه / چراغ / پنهان).
 * - Extra contextual buttons slide in dynamically only when you approach/open an object
 *   or face a customer, ringing phone, pipe valve, or fuse box.
 */
@Composable
fun GameHud(
    snapshot: GameSnapshot,
    vm: GameStateMachine
) {
    val hour = snapshot.clockHourFloat.toInt().coerceIn(0, 6)
    val minute = ((snapshot.clockHourFloat - hour) * 60f).toInt().coerceIn(0, 59)
    val clockStr = toPersianDigits("%02d:%02d".format(hour, minute))

    var zoneMenuOpen by remember { mutableStateOf(false) }
    var shelfPickerOpen by remember { mutableStateOf(false) }

    // Automatically close pickers when changing zone
    LaunchedEffect(snapshot.zone) {
        zoneMenuOpen = false
        shelfPickerOpen = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Low-sanity edge hallucination tint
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
            // ===== MINIMAL TOP STATUS STRIP =====
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WoodBrassPanel(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        alpha = 0.80f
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
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Small unobtrusive pause icon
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

                // Critical alerts & banners (only when active)
                AnimatedVisibility(visible = snapshot.pipeAttackActive) {
                    HudAlertBanner(
                        icon = ShopIcons.ValveWheel,
                        text = "خطر لوله! شیر را ببند (${toPersianDigits(snapshot.pipeValveTimer.toInt().coerceAtLeast(1).toString())}ث)",
                        color = WarningCrimson
                    )
                }
                AnimatedVisibility(visible = snapshot.powerOut) {
                    HudAlertBanner(
                        icon = ShopIcons.PowerBolt,
                        text = "برق قطع شد! به انبار برو.",
                        color = WarningCrimson
                    )
                }
                AnimatedVisibility(visible = snapshot.fridgeOpen && snapshot.night >= 5) {
                    HudAlertBanner(
                        icon = ShopIcons.FridgeSnow,
                        text = "یخچال باز است! (${toPersianDigits((5 - snapshot.fridgeOpenTimer.toInt()).coerceAtLeast(0).toString())}ث)",
                        color = FridgeCyan
                    )
                }
                AnimatedVisibility(visible = snapshot.statusBanner.isNotBlank()) {
                    HudAlertBanner(
                        icon = if (snapshot.statusIsWarning) ShopIcons.WarningSkull else ShopIcons.SparkStar,
                        text = snapshot.statusBanner,
                        color = if (snapshot.statusIsWarning) WarningCrimson else BrassAmber
                    )
                }
                AnimatedVisibility(visible = snapshot.smallEventBanner.isNotBlank()) {
                    HudAlertBanner(
                        icon = ShopIcons.Bell,
                        text = snapshot.smallEventBanner,
                        color = Color(0xFFB398DC)
                    )
                }

                // Compact Order Bubble (ONLY when near counter/entrance and customer exists)
                val cust = snapshot.customer
                AnimatedVisibility(
                    visible = cust != null && (snapshot.zone == ShopZone.COUNTER || snapshot.zone == ShopZone.ENTRANCE),
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically()
                ) {
                    if (cust != null) {
                        val angry = cust.state == CustomerState.ANGRY || cust.state == CustomerState.ATTACK
                        val borderCol = if (angry) WarningCrimson else BrassAmber
                        ParchmentCard(
                            borderColor = borderCol,
                            darkMode = angry,
                            contentPadding = PaddingValues(11.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 500.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                                                .size(7.dp)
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
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = cust.monster.orderLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = NeonGreen
                                        )
                                    }
                                }

                                Text(
                                    text = "«${cust.lineText}»",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Parchment,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                val patienceFrac = if (cust.maxPatience > 0f) (cust.patience / cust.maxPatience).coerceIn(0f, 1f) else 0f
                                OrnateProgressBar(
                                    progress = patienceFrac,
                                    fillColor = if (patienceFrac < 0.3f) WarningCrimson else BrassAmber,
                                    height = 6.dp
                                )

                                if (cust.monster.id == 1 && cust.stareTimer > 0.4f) {
                                    Text(
                                        "خیره نشو! ${toPersianDigits(cust.stareTimer.toInt().toString())}/۳",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarningCrimson
                                    )
                                }
                                if (cust.monster.id == 8 && cust.barkCount > 0) {
                                    Text(
                                        "پارس سگ: ${toPersianDigits(cust.barkCount.toString())}/۳",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cust.barkCount >= 2) WarningCrimson else BrassAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ===== BOTTOM: DYNAMIC PROXIMITY BUTTONS + 4 CORE BUTTONS =====
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Pop-up Zone Drawer (ONLY when "حرکت" button is tapped!)
                AnimatedVisibility(
                    visible = zoneMenuOpen,
                    enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Bottom),
                    exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom)
                ) {
                    WoodBrassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                        alpha = 0.94f
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ZoneNavTab(ShopZone.COUNTER, ShopIcons.CounterStore, snapshot.zone == ShopZone.COUNTER) {
                                vm.uiClick(); vm.moveToZone(ShopZone.COUNTER); zoneMenuOpen = false
                            }
                            ZoneNavTab(ShopZone.ENTRANCE, ShopIcons.DoorArch, snapshot.zone == ShopZone.ENTRANCE) {
                                vm.uiClick(); vm.moveToZone(ShopZone.ENTRANCE); zoneMenuOpen = false
                            }
                            ZoneNavTab(ShopZone.HALLWAY, ShopIcons.HallwayKey, snapshot.zone == ShopZone.HALLWAY) {
                                vm.uiClick(); vm.moveToZone(ShopZone.HALLWAY); zoneMenuOpen = false
                            }
                            ZoneNavTab(ShopZone.STORAGE, ShopIcons.CrtMonitor, snapshot.zone == ShopZone.STORAGE) {
                                vm.uiClick(); vm.moveToZone(ShopZone.STORAGE); zoneMenuOpen = false
                            }
                            ZoneNavTab(ShopZone.FRIDGE, ShopIcons.FridgeSnow, snapshot.zone == ShopZone.FRIDGE) {
                                vm.uiClick(); vm.moveToZone(ShopZone.FRIDGE); zoneMenuOpen = false
                            }
                            ZoneNavTab(ShopZone.SHELVES, ShopIcons.ShelfCrate, snapshot.zone == ShopZone.SHELVES) {
                                vm.uiClick(); vm.moveToZone(ShopZone.SHELVES); zoneMenuOpen = false
                            }
                            if (snapshot.night >= 6) {
                                ZoneNavTab(ShopZone.BASEMENT, ShopIcons.BasementStairs, snapshot.zone == ShopZone.BASEMENT) {
                                    vm.uiClick(); vm.moveToZone(ShopZone.BASEMENT); zoneMenuOpen = false
                                }
                            }
                        }
                    }
                }

                // Expandable shelf item picker (ONLY when near shelves and tapped!)
                AnimatedVisibility(
                    visible = shelfPickerOpen && snapshot.zone == ShopZone.SHELVES,
                    enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Bottom),
                    exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        listOf("canned_food", "bread", "candle", "salt", "battery", "mirror", "bandage").forEach { id ->
                            val def = vm.data.itemsById[id] ?: return@forEach
                            BrassActionButton(
                                text = "${def.name} (${toPersianDigits((snapshot.stock[id] ?: 0).toString())})",
                                onClick = { vm.uiClick(); vm.pickupWorldItem(id) },
                                icon = ShopIcons.ShelfCrate,
                                accentColor = BrassAmber,
                                primary = false,
                                minHeight = 48.dp,
                                testTag = "pickup_$id"
                            )
                        }
                    }
                }

                // Held items (ONLY visible when actually holding something!)
                AnimatedVisibility(
                    visible = snapshot.heldItems.isNotEmpty(),
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        snapshot.heldItems.forEach { held ->
                            val def = vm.data.itemsById[held.itemId]
                            ParchmentCard(
                                borderColor = FridgeCyan.copy(alpha = 0.78f),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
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

                // Dynamic Proximity Context Action Strip (appears ONLY when near an interactive object or customer!)
                if (!zoneMenuOpen && !snapshot.hiding) {
                    ProximityContextButtons(
                        snapshot = snapshot,
                        vm = vm,
                        shelfPickerOpen = shelfPickerOpen,
                        onToggleShelfPicker = { shelfPickerOpen = !shelfPickerOpen }
                    )
                }

                // ===== EXACTLY 4 CORE BUTTONS (Clean, Spacious, Thumb-Friendly) =====
                WoodBrassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 500.dp),
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    alpha = 0.88f
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoreHudButton(
                            icon = ShopIcons.CompassMove,
                            label = if (zoneMenuOpen) "بستن" else snapshot.zone.labelFa,
                            active = zoneMenuOpen,
                            accent = BrassBright,
                            tag = "hud_zones_toggle_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            vm.uiClick()
                            zoneMenuOpen = !zoneMenuOpen
                        }

                        CoreHudButton(
                            icon = ShopIcons.DiaryBook,
                            label = "دفترچه",
                            active = snapshot.diaryOpen,
                            accent = BrassAmber,
                            tag = "hud_diary_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            vm.uiClick()
                            vm.toggleDiary()
                        }

                        CoreHudButton(
                            icon = ShopIcons.Flashlight,
                            label = "چراغ",
                            active = snapshot.flashlightOn,
                            accent = FridgeCyan,
                            tag = "hud_flashlight_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            vm.uiClick()
                            vm.toggleFlashlight()
                        }

                        CoreHudButton(
                            icon = ShopIcons.HideMask,
                            label = if (snapshot.hiding) "بیرون" else "پنهان",
                            active = snapshot.hiding,
                            accent = NeonGreen,
                            tag = "hud_hide_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            vm.uiClick(heavy = true)
                            vm.toggleHide()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Only renders buttons that are contextually nearby or urgent in the current zone.
 * Keeps the screen serene and uncluttered when idle!
 */
@Composable
private fun ProximityContextButtons(
    snapshot: GameSnapshot,
    vm: GameStateMachine,
    shelfPickerOpen: Boolean,
    onToggleShelfPicker: () -> Unit
) {
    var lookingNearSamovar by remember { mutableStateOf(false) }
    LaunchedEffect(snapshot.zone, snapshot.customer != null) {
        if (snapshot.zone == ShopZone.COUNTER && snapshot.customer != null) {
            while (true) {
                lookingNearSamovar = vm.cameraYawLook <= -0.12f
                kotlinx.coroutines.delay(140)
            }
        } else {
            lookingNearSamovar = true
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        when (snapshot.zone) {
            ShopZone.COUNTER -> {
                if (snapshot.phoneSilentRinging) {
                    BrassActionButton(
                        text = "پاسخ به تلفن",
                        onClick = { vm.uiClick(heavy = true); vm.answerPhoneSilent() },
                        icon = ShopIcons.Phone,
                        accentColor = WarningCrimson,
                        primary = true,
                        textColor = Color.White,
                        minHeight = 48.dp,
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
                            active = true,
                            minHeight = 48.dp,
                            testTag = "greet_button"
                        )
                    }
                    if (cust.monster.id == 2) {
                        BrassActionButton(
                            text = "پرسش آب",
                            onClick = { vm.uiClick(heavy = true); vm.mentionWaterToWetBride() },
                            icon = ShopIcons.WarningSkull,
                            accentColor = WarningCrimson,
                            primary = false,
                            minHeight = 48.dp,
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
                                minHeight = 48.dp,
                                testTag = "inspector_opt_$idx"
                            )
                        }
                        BrassActionButton(
                            text = "رشوه (${toPersianDigits(EconomySystem.INSPECTOR_BRIBE.toString())})",
                            onClick = { vm.uiClick(heavy = true); vm.bribeInspector() },
                            icon = ShopIcons.Coin,
                            accentColor = BrassAmber,
                            primary = true,
                            minHeight = 48.dp,
                            testTag = "inspector_bribe"
                        )
                    }
                    if (cust.monster.id == 14) {
                        BrassActionButton(
                            text = "شیشه‌ی سیاه",
                            onClick = { vm.uiClick(heavy = true); vm.farhadChoiceGiveBlackBottle() },
                            icon = ShopIcons.BottleDark,
                            accentColor = Color(0xFFA78BFA),
                            primary = false,
                            minHeight = 48.dp,
                            testTag = "farhad_black_bottle"
                        )
                        BrassActionButton(
                            text = "پیشنهاد فرهاد",
                            onClick = { vm.uiClick(heavy = true); vm.farhadChoiceAcceptOffer() },
                            icon = ShopIcons.WarningSkull,
                            accentColor = WarningCrimson,
                            primary = false,
                            minHeight = 48.dp,
                            testTag = "farhad_accept"
                        )
                        if (snapshot.hasBasementKey) {
                            BrassActionButton(
                                text = "سپردن کلید",
                                onClick = { vm.uiClick(heavy = true); vm.farhadChoiceGiveKey() },
                                icon = ShopIcons.HallwayKey,
                                accentColor = BrassBright,
                                primary = true,
                                minHeight = 48.dp,
                                testTag = "farhad_key"
                            )
                        }
                    }
                    BrassActionButton(
                        text = "راندن",
                        onClick = { vm.uiClick(heavy = true); vm.banishCustomerWithSaltOrMirror() },
                        icon = ShopIcons.BanishSalt,
                        accentColor = Color(0xFFC4B5FD),
                        primary = false,
                        minHeight = 48.dp,
                        testTag = "banish_button"
                    )
                    BrassActionButton(
                        text = "رد کردن",
                        onClick = { vm.uiClick(heavy = true); vm.rejectCustomer() },
                        icon = ShopIcons.CrossX,
                        accentColor = WarningCrimson,
                        primary = false,
                        minHeight = 48.dp,
                        testTag = "reject_button"
                    )
                }
                // Samovar hot tea button appears when looking near the samovar or no customer waiting
                if (lookingNearSamovar || cust == null) {
                    BrassActionButton(
                        text = "چای داغ (${toPersianDigits((snapshot.stock["hot_tea"] ?: 0).toString())})",
                        onClick = { vm.uiClick(); vm.pickupWorldItem("hot_tea") },
                        icon = ShopIcons.TeaCup,
                        accentColor = BrassAmber,
                        primary = false,
                        minHeight = 48.dp,
                        testTag = "pickup_hot_tea"
                    )
                }
            }
            ShopZone.STORAGE -> {
                NeonTerminalButton(
                    text = "کامپیوتر",
                    onClick = { vm.uiClick(); vm.openComputer() },
                    icon = ShopIcons.CrtMonitor,
                    active = true,
                    minHeight = 48.dp,
                    testTag = "open_computer_button"
                )
                if (snapshot.pipeAttackActive || snapshot.pipeHatchOpen) {
                    BrassActionButton(
                        text = "بستن شیر!",
                        onClick = { vm.uiClick(heavy = true); vm.closePipeValve() },
                        icon = ShopIcons.ValveWheel,
                        accentColor = WarningCrimson,
                        primary = true,
                        textColor = Color.White,
                        minHeight = 48.dp,
                        testTag = "close_valve_button"
                    )
                }
                if (snapshot.powerOut) {
                    BrassActionButton(
                        text = "وصل فیوز!",
                        onClick = { vm.uiClick(heavy = true); vm.restorePowerAtFuseBox() },
                        icon = ShopIcons.PowerBolt,
                        accentColor = BrassBright,
                        primary = true,
                        minHeight = 48.dp,
                        testTag = "fuse_box_button"
                    )
                }
                snapshot.readyFromPipe.forEach { itemId ->
                    val name = vm.data.itemsById[itemId]?.name ?: itemId
                    BrassActionButton(
                        text = "برداشت: $name",
                        onClick = { vm.uiClick(); vm.collectFromPipe(itemId) },
                        icon = ShopIcons.HandDeliver,
                        accentColor = FridgeCyan,
                        primary = false,
                        minHeight = 48.dp,
                        testTag = "pipe_collect_$itemId"
                    )
                }
            }
            ShopZone.FRIDGE -> {
                BrassActionButton(
                    text = if (snapshot.fridgeOpen) "بستن آرام" else "باز کردن یخچال",
                    onClick = { vm.uiClick(); vm.toggleFridge() },
                    icon = ShopIcons.FridgeSnow,
                    accentColor = FridgeCyan,
                    primary = !snapshot.fridgeOpen,
                    minHeight = 48.dp,
                    testTag = "fridge_toggle_button"
                )
                // Extra drink & slam buttons appear ONLY once the fridge door is actually open!
                if (snapshot.fridgeOpen) {
                    BrassActionButton(
                        text = "محکم بستن!",
                        onClick = { vm.uiClick(heavy = true); vm.closeFridgeSlam() },
                        icon = ShopIcons.DamageCrack,
                        accentColor = WarningCrimson,
                        primary = true,
                        textColor = Color.White,
                        minHeight = 48.dp,
                        testTag = "fridge_slam_button"
                    )
                    listOf("water", "red_soda", "milk").forEach { id ->
                        val def = vm.data.itemsById[id] ?: return@forEach
                        BrassActionButton(
                            text = "${def.name} (${toPersianDigits((snapshot.stock[id] ?: 0).toString())})",
                            onClick = { vm.uiClick(); vm.pickupWorldItem(id) },
                            icon = ShopIcons.BottleDark,
                            accentColor = FridgeCyan,
                            primary = false,
                            minHeight = 48.dp,
                            testTag = "pickup_$id"
                        )
                    }
                }
            }
            ShopZone.SHELVES -> {
                BrassActionButton(
                    text = if (shelfPickerOpen) "بستن قفسه" else "برداشت کالا",
                    onClick = { vm.uiClick(); onToggleShelfPicker() },
                    icon = ShopIcons.ShelfCrate,
                    accentColor = BrassBright,
                    primary = !shelfPickerOpen,
                    minHeight = 48.dp,
                    testTag = "shelf_toggle_button"
                )
            }
            ShopZone.ENTRANCE -> {
                BrassActionButton(
                    text = "برگشت به پیشخوان",
                    onClick = { vm.uiClick(); vm.moveToZone(ShopZone.COUNTER) },
                    icon = ShopIcons.BackArrow,
                    accentColor = BrassAmber,
                    primary = false,
                    minHeight = 48.dp,
                    testTag = "back_counter_btn"
                )
            }
            ShopZone.HALLWAY -> {
                NeonTerminalButton(
                    text = "رفتن به انبار",
                    onClick = { vm.uiClick(); vm.moveToZone(ShopZone.STORAGE) },
                    icon = ShopIcons.CrtMonitor,
                    minHeight = 48.dp,
                    testTag = "hall_to_storage"
                )
            }
            ShopZone.BASEMENT -> {
                NeonTerminalButton(
                    text = "بالا رفتن به انبار",
                    onClick = { vm.uiClick(); vm.moveToZone(ShopZone.STORAGE) },
                    icon = ShopIcons.BackArrow,
                    minHeight = 48.dp,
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
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xB818120D))
            .border(1.2.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun CoreHudButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "core_hud_scale"
    )
    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.72f)))
                else Brush.verticalGradient(listOf(AgedWoodHighlight.copy(alpha = 0.92f), AgedWoodDark.copy(alpha = 0.96f)))
            )
            .border(
                width = if (active) 1.8.dp else 1.2.dp,
                color = if (active) Color.White.copy(alpha = 0.65f) else accent.copy(alpha = 0.52f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = accent),
                onClick = onClick
            )
            .testTag(tag)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF140D05) else accent,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (active) Color(0xFF140D05) else Parchment,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            .heightIn(min = 48.dp)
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
            .background(Color(0xD816100E), RoundedCornerShape(11.dp))
            .border(1.3.dp, color.copy(alpha = 0.85f), RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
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
