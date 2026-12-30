package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.EconomySystem
import com.example.game.GameSnapshot
import com.example.game.GameStateMachine
import com.example.game.GraphicsQuality
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.CrtDarkBg
import com.example.ui.theme.CrtGreen
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.NightCharcoal
import com.example.ui.theme.Parchment
import com.example.ui.theme.WarningCrimson

@Composable
fun NightIntroOverlay(snapshot: GameSnapshot, onStartNight: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB05070B))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = NightCharcoal,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "شب ${toPersianDigits(snapshot.night.toString())}: ${snapshot.nightTitle}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrassAmber
                )
                Text("پیام رادیو:", style = MaterialTheme.typography.labelLarge, color = FridgeCyan)
                Text(
                    text = "«${snapshot.activeRadioText}»",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Parchment,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onStartNight,
                    colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("start_night_button")
                ) {
                    Text("شروع شیفت", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ComputerTerminalOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC020805))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Surface(
            color = CrtDarkBg,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, CrtGreen),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("پایانه‌ی سفارش لوله", style = MaterialTheme.typography.titleMedium, color = CrtGreen)
                    TextButton(onClick = { vm.closeComputer() }, modifier = Modifier.testTag("close_computer_btn")) {
                        Text("بستن", color = WarningCrimson)
                    }
                }
                Text(
                    "سکه‌ی فعلی: ${toPersianDigits(snapshot.coins.toString())} (در صورت کمبود، سفارش نسیه مجاز است)",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrtGreen.copy(alpha = 0.8f)
                )
                if (snapshot.pipeQueue.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "در راه لوله: ${snapshot.pipeQueue.joinToString("، ") { "${vm.data.itemsById[it.itemId]?.name ?: it.itemId} (${toPersianDigits((it.remainingSec.toInt() + 1).toString())}ث)" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassAmber
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vm.data.items) { item ->
                        val locked = item.id == "black_bottle" && !snapshot.blackBottleAvailable
                        Surface(
                            color = Color(0xFF0D2818),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (locked) Color.Gray else CrtGreen.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.labelLarge, color = if (locked) Color.Gray else CrtGreen)
                                    Text(
                                        "خرید: ${toPersianDigits(item.buyPrice.toString())} | فروش: ${toPersianDigits(item.sellPrice.toString())} | ${item.modelDesc}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Parchment.copy(alpha = 0.72f)
                                    )
                                }
                                Button(
                                    onClick = { vm.orderFromComputer(item.id) },
                                    enabled = !locked,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrtGreen, contentColor = CrtDarkBg),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("order_${item.id}")
                                ) {
                                    Text(if (locked) "شب ۵+" else "سفارش")
                                }
                            }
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
            .background(Color(0xCC06090F))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Surface(
            color = Color(0xFF201A14),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, BrassAmber),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("دفترچه‌ی فرهاد و قانون‌ها", style = MaterialTheme.typography.titleMedium, color = BrassAmber)
                    TextButton(onClick = { vm.toggleDiary() }, modifier = Modifier.testTag("close_diary_btn")) {
                        Text("بستن", color = Parchment)
                    }
                }
                HorizontalDivider(color = BrassAmber.copy(alpha = 0.3f))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("قانون‌های فعال:", style = MaterialTheme.typography.labelLarge, color = FridgeCyan)
                    }
                    items(snapshot.rulesForNight) { rule ->
                        Surface(
                            color = if (rule.isFakeContradiction) Color(0xFF33181C) else Color(0xFF2A221A),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (rule.stamped) CrtGreen.copy(alpha = 0.6f) else WarningCrimson)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(rule.text, style = MaterialTheme.typography.bodyMedium, color = Parchment, modifier = Modifier.weight(1f))
                                Text(
                                    if (rule.stamped) "مهردار ✓" else "بی‌مهر!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rule.stamped) CrtGreen else WarningCrimson
                                )
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("صفحات دفترچه‌ی فرهاد:", style = MaterialTheme.typography.labelLarge, color = BrassAmber)
                    }
                    items(vm.data.nights) { nd ->
                        val unlocked = nd.diaryPage in snapshot.diaryPagesUnlocked
                        Surface(
                            color = Color(0xFF2C241B),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text("صفحه ${toPersianDigits(nd.diaryPage.toString())}", style = MaterialTheme.typography.labelLarge, color = BrassAmber)
                                Text(
                                    if (unlocked) nd.diaryText else "قفل است — پس از پایان شب ${toPersianDigits(nd.id.toString())} باز می‌شود.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (unlocked) Parchment else Parchment.copy(alpha = 0.45f)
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
            .background(Color(0xC805070B))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = NightCharcoal,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("توقف بازی", style = MaterialTheme.typography.headlineMedium, color = BrassAmber)
                Button(
                    onClick = { vm.resumeGame() },
                    colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("resume_button")
                ) { Text("ادامه") }
                OutlinedButton(
                    onClick = { vm.openSettings() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("تنظیمات", color = Parchment) }
                OutlinedButton(
                    onClick = { vm.openModelViewer() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("نمایش مدل‌ها", color = FridgeCyan) }
                OutlinedButton(
                    onClick = { vm.retryCurrentNight() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("شروع دوباره‌ی همین شب", color = WarningCrimson) }
                TextButton(
                    onClick = { vm.returnToMainMenu() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("بازگشت به منوی اصلی", color = Parchment.copy(alpha = 0.78f)) }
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
            .background(Color(0xD006090F))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = NightCharcoal,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, FridgeCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("تنظیمات", style = MaterialTheme.typography.headlineMedium, color = FridgeCyan)

                Text("کیفیت گرافیک:", style = MaterialTheme.typography.labelLarge, color = Parchment)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        Button(
                            onClick = { vm.updateSettings(s.copy(graphicsQuality = q)) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (s.graphicsQuality == q) BrassAmber else Color(0xFF202A38),
                                contentColor = if (s.graphicsQuality == q) Color(0xFF1A1206) else Parchment
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text(q.labelFa) }
                    }
                }

                Text("شدت ترس: ${toPersianDigits((s.scareIntensity * 100).toInt().toString())}٪", color = Parchment)
                Slider(
                    value = s.scareIntensity,
                    onValueChange = { vm.updateSettings(s.copy(scareIntensity = it)) },
                    valueRange = 0.2f..1f
                )

                Text("حجم صدا: ${toPersianDigits((s.masterVolume * 100).toInt().toString())}٪", color = Parchment)
                Slider(
                    value = s.masterVolume,
                    onValueChange = { vm.updateSettings(s.copy(masterVolume = it)) },
                    valueRange = 0f..1f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("کاهش نور چشمک‌زن", color = Parchment)
                    Switch(checked = s.reduceFlashing, onCheckedChange = { vm.updateSettings(s.copy(reduceFlashing = it)) })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("لرزش (ویبره)", color = Parchment)
                    Switch(checked = s.vibrationEnabled, onCheckedChange = { vm.updateSettings(s.copy(vibrationEnabled = it)) })
                }

                Button(
                    onClick = { vm.closeSettings() },
                    colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("close_settings_btn")
                ) { Text("بستن و ذخیره") }
            }
        }
    }
}

@Composable
fun EndingsGalleryOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD805070B))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Surface(
            color = NightCharcoal,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("گالری ۱۰ پایان", style = MaterialTheme.typography.titleMedium, color = BrassAmber)
                    TextButton(onClick = { vm.closeEndingsGallery() }) { Text("بستن", color = Parchment) }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vm.data.endings) { end ->
                        val unlocked = end.id in snapshot.endingsUnlocked
                        Surface(
                            color = Color(0xFF1B2430),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (unlocked) BrassAmber else Color.White.copy(alpha = 0.1f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = unlocked) { vm.replayEnding(end.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "پایان ${toPersianDigits(end.id.toString())}: ${if (unlocked) end.title else "؟؟؟"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (unlocked) BrassAmber else Parchment.copy(alpha = 0.5f)
                                )
                                Text(
                                    if (unlocked) end.scene else "شرط: ${end.condition}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Parchment.copy(alpha = 0.78f)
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
            .background(Color(0xD805070B))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = NightCharcoal,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, BrassAmber),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("پایان شب ${toPersianDigits(r.night.toString())}: ${r.nightTitle}", style = MaterialTheme.typography.headlineMedium, color = BrassAmber)
                Text("درآمد فروش و انعام: +${toPersianDigits(r.salesIncome.toString())} سکه", color = CrtGreen)
                Text("پاداش شیفت: +${toPersianDigits(r.shiftBonus.toString())} سکه", color = CrtGreen)
                Text("هزینه‌ی خرید: -${toPersianDigits(r.purchaseCost.toString())} سکه", color = WarningCrimson)
                Text("موجودی فعلی: ${toPersianDigits(r.coinsNow.toString())} / ${toPersianDigits(EconomySystem.SHOP_DEBT.toString())}", color = BrassAmber)
                HorizontalDivider(color = Parchment.copy(alpha = 0.2f))
                Text("صفحه‌ی ${toPersianDigits(r.diaryPageUnlocked.toString())} دفترچه:", style = MaterialTheme.typography.labelLarge, color = FridgeCyan)
                Text(r.diaryText, style = MaterialTheme.typography.bodyMedium, color = Parchment)
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { vm.proceedToNextNight() },
                    colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("next_night_button")
                ) { Text("شروع شب بعد") }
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
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xFF1F0D10),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, WarningCrimson),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("شب باخته شد", style = MaterialTheme.typography.headlineMedium, color = WarningCrimson)
                Text(snapshot.gameOverReason, style = MaterialTheme.typography.bodyLarge, color = Parchment, textAlign = TextAlign.Center)
                Button(
                    onClick = { vm.retryCurrentNight() },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningCrimson),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("retry_night_button")
                ) { Text("تلاش دوباره‌ی همین شب", color = Color.White) }
                TextButton(onClick = { vm.returnToMainMenu() }) {
                    Text("منوی اصلی", color = Parchment.copy(alpha = 0.8f))
                }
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
            .padding(20.dp)
    ) {
        Surface(
            color = Color(0xCC0A0E14),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.6f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("پایان ${toPersianDigits(end.id.toString())}: ${end.title}", style = MaterialTheme.typography.headlineMedium, color = BrassAmber)
                Text(end.scene, style = MaterialTheme.typography.labelLarge, color = FridgeCyan, textAlign = TextAlign.Center)
                Text(end.narrative, style = MaterialTheme.typography.bodyLarge, color = Parchment, textAlign = TextAlign.Center)
                OutlinedButton(
                    onClick = { vm.skipEndingCutscene() },
                    border = BorderStroke(1.dp, BrassAmber),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("skip_ending_btn")
                ) {
                    Text("رد کردن و بازگشت به منو", color = Parchment)
                }
            }
        }
    }
}

@Composable
fun ScareOverlay(snapshot: GameSnapshot) {
    val alphaBg = if (snapshot.settings.reduceFlashing) 0.3f else 0.55f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF42060A).copy(alpha = alphaBg))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text(
            text = snapshot.activeScareText,
            style = MaterialTheme.typography.titleMedium,
            color = Parchment,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 32.dp)
        )
    }
}
