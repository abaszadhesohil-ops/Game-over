package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.EconomySystem
import com.example.game.GameSnapshot
import com.example.game.GameStateMachine
import com.example.game.GraphicsQuality
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassTarnished
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.Parchment
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarningCrimson

@Composable
fun NightIntroOverlay(snapshot: GameSnapshot, onStartNight: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC804060A))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodBrassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(ShopIcons.RadioWave, contentDescription = null, tint = FridgeCyan, modifier = Modifier.size(22.dp))
                    Text(
                        text = "شب ${toPersianDigits(snapshot.night.toString())}: ${snapshot.nightTitle}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrassBright
                    )
                }

                ParchmentCard(
                    borderColor = BrassTarnished,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("پیام رادیوی کهنه:", style = MaterialTheme.typography.labelLarge, color = NeonGreen)
                        Text(
                            text = "«${snapshot.activeRadioText}»",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Parchment,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                BrassActionButton(
                    text = "شروع شیفت",
                    onClick = onStartNight,
                    icon = ShopIcons.PlayArrow,
                    accentColor = BrassBright,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "start_night_button"
                )
            }
        }
    }
}

@Composable
fun ComputerTerminalOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8020704))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        CrtPanel(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(ShopIcons.CrtMonitor, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(22.dp))
                        Text("پایانه‌ی سفارش لوله", style = MaterialTheme.typography.headlineMedium, color = NeonGreen)
                    }
                    BrassActionButton(
                        text = "بستن",
                        onClick = { vm.uiClick(); vm.closeComputer() },
                        icon = ShopIcons.CrossX,
                        accentColor = WarningCrimson,
                        primary = false,
                        minHeight = 48.dp,
                        testTag = "close_computer_btn"
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    "سکه‌ی فعلی: ${toPersianDigits(snapshot.coins.toString())} (در صورت کمبود، سفارش نسیه مجاز است)",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonGreen.copy(alpha = 0.85f)
                )

                if (snapshot.pipeQueue.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xAA0C2817), RoundedCornerShape(10.dp))
                            .border(1.dp, BrassAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "در راه لوله: ${snapshot.pipeQueue.joinToString("، ") { "${vm.data.itemsById[it.itemId]?.name ?: it.itemId} (${toPersianDigits((it.remainingSec.toInt() + 1).toString())}ث)" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassBright
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(vm.data.items) { item ->
                        val locked = item.id == "black_bottle" && !snapshot.blackBottleAvailable
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xCC0A2214), RoundedCornerShape(12.dp))
                                .border(
                                    1.2.dp,
                                    if (locked) Color(0xFF4B5550) else NeonGreen.copy(alpha = 0.48f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (locked) Color.Gray else NeonGreen
                                )
                                Text(
                                    "خرید: ${toPersianDigits(item.buyPrice.toString())} | فروش: ${toPersianDigits(item.sellPrice.toString())} | ${item.modelDesc}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Parchment.copy(alpha = 0.78f)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            NeonTerminalButton(
                                text = if (locked) "شب ۵+" else "سفارش",
                                onClick = { vm.uiClick(heavy = true); vm.orderFromComputer(item.id) },
                                enabled = !locked,
                                active = !locked,
                                minHeight = 48.dp,
                                testTag = "order_${item.id}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiaryOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD205070B))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodBrassPanel(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(ShopIcons.DiaryBook, contentDescription = null, tint = BrassBright, modifier = Modifier.size(22.dp))
                        Text("دفترچه‌ی فرهاد و قانون‌ها", style = MaterialTheme.typography.headlineMedium, color = BrassBright)
                    }
                    BrassActionButton(
                        text = "بستن",
                        onClick = { vm.uiClick(); vm.toggleDiary() },
                        icon = ShopIcons.CrossX,
                        accentColor = BrassAmber,
                        primary = false,
                        minHeight = 48.dp,
                        testTag = "close_diary_btn"
                    )
                }
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = BrassAmber.copy(alpha = 0.35f))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("قانون‌های فعال:", style = MaterialTheme.typography.labelLarge, color = FridgeCyan)
                    }
                    items(snapshot.rulesForNight) { rule ->
                        ParchmentCard(
                            borderColor = if (rule.stamped) NeonGreen.copy(alpha = 0.72f) else WarningCrimson,
                            darkMode = rule.isFakeContradiction,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    rule.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Parchment,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (rule.stamped) ShopIcons.CheckSeal else ShopIcons.WarningSkull,
                                        contentDescription = if (rule.stamped) "مهردار" else "بی‌مهر",
                                        tint = if (rule.stamped) NeonGreen else WarningCrimson,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (rule.stamped) "مهردار" else "بی‌مهر!",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (rule.stamped) NeonGreen else WarningCrimson
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("صفحات دفترچه‌ی فرهاد:", style = MaterialTheme.typography.labelLarge, color = BrassBright)
                    }
                    items(vm.data.nights) { nd ->
                        val unlocked = nd.diaryPage in snapshot.diaryPagesUnlocked
                        ParchmentCard(
                            borderColor = if (unlocked) BrassAmber else BrassTarnished.copy(alpha = 0.4f),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "صفحه ${toPersianDigits(nd.diaryPage.toString())}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (unlocked) BrassBright else ParchmentMuted
                                )
                                Text(
                                    if (unlocked) nd.diaryText else "قفل است — پس از پایان شب ${toPersianDigits(nd.id.toString())} باز می‌شود.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (unlocked) Parchment else Parchment.copy(alpha = 0.46f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD004060A))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodBrassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(ShopIcons.PauseBars, contentDescription = null, tint = BrassBright, modifier = Modifier.size(30.dp))
                Text("توقف بازی", style = MaterialTheme.typography.headlineMedium, color = BrassBright)
                BrassActionButton(
                    text = "ادامه‌ی بازی",
                    onClick = { vm.uiClick(); vm.resumeGame() },
                    icon = ShopIcons.PlayArrow,
                    accentColor = BrassBright,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "resume_button"
                )
                BrassActionButton(
                    text = "تنظیمات",
                    onClick = { vm.uiClick(); vm.openSettings() },
                    icon = ShopIcons.SettingsGear,
                    accentColor = BrassAmber,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_settings_button"
                )
                NeonTerminalButton(
                    text = "نمایش مدل‌ها",
                    onClick = { vm.uiClick(); vm.openModelViewer() },
                    icon = ShopIcons.ModelCube,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_model_viewer_button"
                )
                BrassActionButton(
                    text = "شروع دوباره‌ی همین شب",
                    onClick = { vm.uiClick(heavy = true); vm.retryCurrentNight() },
                    icon = ShopIcons.Refresh,
                    accentColor = WarningCrimson,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_retry_button"
                )
                BrassActionButton(
                    text = "بازگشت به منوی اصلی",
                    onClick = { vm.uiClick(); vm.returnToMainMenu() },
                    icon = ShopIcons.BackArrow,
                    accentColor = ParchmentMuted,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_menu_button"
                )
            }
        }
    }
}

@Composable
fun SettingsOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    val s = snapshot.settings
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD804060A))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodBrassPanel(
            accentBorder = FridgeCyan,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(ShopIcons.SettingsGear, contentDescription = null, tint = FridgeCyan, modifier = Modifier.size(24.dp))
                    Text("تنظیمات بازی و گرافیک", style = MaterialTheme.typography.headlineMedium, color = FridgeCyan)
                }

                Text("کیفیت گرافیک (برای حداقل ۳۰ فریم بر ثانیه):", style = MaterialTheme.typography.labelLarge, color = Parchment)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GraphicsQuality.entries.forEach { q ->
                        BrassActionButton(
                            text = q.labelFa,
                            onClick = {
                                vm.uiClick()
                                vm.updateSettings(s.copy(graphicsQuality = q))
                            },
                            accentColor = if (s.graphicsQuality == q) BrassBright else BrassTarnished,
                            primary = s.graphicsQuality == q,
                            minHeight = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "quality_${q.name.lowercase()}"
                        )
                    }
                }

                Text("جهت صفحه:", style = MaterialTheme.typography.labelLarge, color = Parchment)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BrassActionButton(
                        text = "عمودی",
                        onClick = {
                            vm.uiClick()
                            vm.updateSettings(s.copy(landscapeMode = false))
                        },
                        icon = ShopIcons.RotateScreen,
                        accentColor = if (!s.landscapeMode) NeonGreen else BrassTarnished,
                        primary = !s.landscapeMode,
                        minHeight = 48.dp,
                        modifier = Modifier.weight(1f),
                        testTag = "orientation_portrait_btn"
                    )
                    BrassActionButton(
                        text = "افقی",
                        onClick = {
                            vm.uiClick()
                            vm.updateSettings(s.copy(landscapeMode = true))
                        },
                        icon = ShopIcons.RotateScreen,
                        accentColor = if (s.landscapeMode) NeonGreen else BrassTarnished,
                        primary = s.landscapeMode,
                        minHeight = 48.dp,
                        modifier = Modifier.weight(1f),
                        testTag = "orientation_landscape_btn"
                    )
                }

                Text("شدت ترس: ${toPersianDigits((s.scareIntensity * 100).toInt().toString())}٪", color = Parchment)
                Slider(
                    value = s.scareIntensity,
                    onValueChange = { vm.updateSettings(s.copy(scareIntensity = it)) },
                    valueRange = 0.2f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = BrassBright,
                        activeTrackColor = BrassAmber,
                        inactiveTrackColor = BrassTarnished.copy(alpha = 0.4f)
                    )
                )

                Text("حجم صدا: ${toPersianDigits((s.masterVolume * 100).toInt().toString())}٪", color = Parchment)
                Slider(
                    value = s.masterVolume,
                    onValueChange = { vm.updateSettings(s.copy(masterVolume = it)) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonGreen,
                        activeTrackColor = NeonGreen,
                        inactiveTrackColor = NeonGreenDim
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("کاهش نور چشمک‌زن و نویز فیلم", color = Parchment)
                    Switch(
                        checked = s.reduceFlashing,
                        onCheckedChange = {
                            vm.uiClick()
                            vm.updateSettings(s.copy(reduceFlashing = it))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF04140B),
                            checkedTrackColor = NeonGreen
                        ),
                        modifier = Modifier.testTag("toggle_reduce_flashing")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("لرزش (ویبره) دکمه‌ها و هشدار", color = Parchment)
                    Switch(
                        checked = s.vibrationEnabled,
                        onCheckedChange = {
                            vm.uiClick()
                            vm.updateSettings(s.copy(vibrationEnabled = it))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF04140B),
                            checkedTrackColor = NeonGreen
                        ),
                        modifier = Modifier.testTag("toggle_vibration")
                    )
                }

                NeonTerminalButton(
                    text = "بروزرسانی و محافظت دستاوردها",
                    onClick = { vm.uiClick(); vm.openUpdatePanel() },
                    icon = ShopIcons.ShieldLock,
                    active = true,
                    minHeight = 48.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_update_backup_btn"
                )

                BrassActionButton(
                    text = "بستن و ذخیره",
                    onClick = { vm.uiClick(heavy = true); vm.closeSettings() },
                    icon = ShopIcons.CheckSeal,
                    accentColor = BrassBright,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "close_settings_btn"
                )
            }
        }
    }
}

@Composable
fun EndingsGalleryOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDC04060A))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodBrassPanel(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(ShopIcons.SparkStar, contentDescription = null, tint = BrassBright, modifier = Modifier.size(22.dp))
                        Text("گالری ۱۰ پایان", style = MaterialTheme.typography.headlineMedium, color = BrassBright)
                    }
                    BrassActionButton(
                        text = "بستن",
                        onClick = { vm.uiClick(); vm.closeEndingsGallery() },
                        icon = ShopIcons.CrossX,
                        accentColor = BrassAmber,
                        primary = false,
                        minHeight = 48.dp,
                        testTag = "close_endings_btn"
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(vm.data.endings) { end ->
                        val unlocked = end.id in snapshot.endingsUnlocked
                        ParchmentCard(
                            borderColor = if (unlocked) BrassBright else BrassTarnished.copy(alpha = 0.35f),
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = unlocked) {
                                    vm.uiClick(heavy = true)
                                    vm.replayEnding(end.id)
                                }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) ShopIcons.CheckSeal else ShopIcons.HallwayKey,
                                        contentDescription = null,
                                        tint = if (unlocked) NeonGreen else ParchmentMuted.copy(alpha = 0.5f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "پایان ${toPersianDigits(end.id.toString())}: ${if (unlocked) end.title else "؟؟؟"}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (unlocked) BrassBright else Parchment.copy(alpha = 0.55f)
                                    )
                                }
                                Text(
                                    if (unlocked) end.scene else "شرط: ${end.condition}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Parchment.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NightResultsOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    val r = snapshot.nightResults ?: return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDC04060A))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodBrassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    "پایان شب ${toPersianDigits(r.night.toString())}: ${r.nightTitle}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrassBright
                )
                Text("درآمد فروش و انعام: +${toPersianDigits(r.salesIncome.toString())} سکه", color = NeonGreen)
                Text("پاداش شیفت: +${toPersianDigits(r.shiftBonus.toString())} سکه", color = NeonGreen)
                Text("هزینه‌ی خرید: -${toPersianDigits(r.purchaseCost.toString())} سکه", color = WarningCrimson)
                OrnateProgressBar(
                    progress = (r.coinsNow.toFloat() / EconomySystem.SHOP_DEBT.toFloat()).coerceIn(0f, 1f),
                    fillColor = BrassBright,
                    height = 10.dp
                )
                Text(
                    "موجودی فعلی: ${toPersianDigits(r.coinsNow.toString())} / ${toPersianDigits(EconomySystem.SHOP_DEBT.toString())}",
                    color = BrassAmber,
                    style = MaterialTheme.typography.labelLarge
                )
                HorizontalDivider(color = BrassAmber.copy(alpha = 0.25f))
                ParchmentCard(
                    borderColor = FridgeCyan.copy(alpha = 0.65f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("صفحه‌ی ${toPersianDigits(r.diaryPageUnlocked.toString())} دفترچه:", style = MaterialTheme.typography.labelLarge, color = FridgeCyan)
                        Text(r.diaryText, style = MaterialTheme.typography.bodyMedium, color = Parchment)
                    }
                }
                Spacer(Modifier.height(4.dp))
                BrassActionButton(
                    text = "شروع شب بعد",
                    onClick = { vm.uiClick(heavy = true); vm.proceedToNextNight() },
                    icon = ShopIcons.PlayArrow,
                    accentColor = BrassBright,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "next_night_button"
                )
            }
        }
    }
}

@Composable
fun GameOverOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE8100406))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodBrassPanel(
            accentBorder = WarningCrimson,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(ShopIcons.WarningSkull, contentDescription = null, tint = WarningCrimson, modifier = Modifier.size(42.dp))
                Text("شب باخته شد", style = MaterialTheme.typography.headlineMedium, color = WarningCrimson)
                Text(
                    snapshot.gameOverReason,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Parchment,
                    textAlign = TextAlign.Center
                )
                BrassActionButton(
                    text = "تلاش دوباره‌ی همین شب",
                    onClick = { vm.uiClick(heavy = true); vm.retryCurrentNight() },
                    icon = ShopIcons.Refresh,
                    accentColor = WarningCrimson,
                    primary = true,
                    textColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "retry_night_button"
                )
                BrassActionButton(
                    text = "بازگشت به منوی اصلی",
                    onClick = { vm.uiClick(); vm.returnToMainMenu() },
                    icon = ShopIcons.BackArrow,
                    accentColor = ParchmentMuted,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "gameover_menu_button"
                )
            }
        }
    }
}

@Composable
fun EndingCutsceneOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    val end = snapshot.activeEnding ?: return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp)
    ) {
        WoodBrassPanel(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 500.dp),
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(ShopIcons.SparkStar, contentDescription = null, tint = BrassBright, modifier = Modifier.size(28.dp))
                Text(
                    "پایان ${toPersianDigits(end.id.toString())}: ${end.title}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrassBright,
                    textAlign = TextAlign.Center
                )
                Text(end.scene, style = MaterialTheme.typography.labelLarge, color = FridgeCyan, textAlign = TextAlign.Center)
                Text(end.narrative, style = MaterialTheme.typography.bodyLarge, color = Parchment, textAlign = TextAlign.Center)
                BrassActionButton(
                    text = "رد کردن و بازگشت به منو",
                    onClick = { vm.uiClick(); vm.skipEndingCutscene() },
                    icon = ShopIcons.BackArrow,
                    accentColor = BrassAmber,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "skip_ending_btn"
                )
            }
        }
    }
}

@Composable
fun ScareOverlay(snapshot: GameSnapshot) {
    val alphaBg = if (snapshot.settings.reduceFlashing) 0.28f else 0.56f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color(0xFF5A070C).copy(alpha = alphaBg))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        ParchmentCard(
            borderColor = WarningCrimson,
            darkMode = true,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier.padding(bottom = 26.dp)
        ) {
            Text(
                text = snapshot.activeScareText,
                style = MaterialTheme.typography.titleMedium,
                color = Parchment,
                textAlign = TextAlign.Center
            )
        }
    }
}
