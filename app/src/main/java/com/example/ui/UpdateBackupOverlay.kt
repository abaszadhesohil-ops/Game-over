package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.GameSnapshot
import com.example.game.GameStateMachine
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassTarnished
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.Parchment
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarningCrimson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UpdateBackupOverlay(
    snapshot: GameSnapshot,
    vm: GameStateMachine,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val st = snapshot.updateStatus
    val backupTimeText = if (st.lastBackupTimeMs > 0L) {
        val fmt = SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US)
        toPersianDigits(fmt.format(Date(st.lastBackupTimeMs)))
    } else {
        "هنوز ثبت نشده"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDC04060A))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodBrassPanel(
            accentBorder = if (st.vaultProtected) NeonGreen else BrassAmber,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 470.dp),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ShopIcons.ShieldLock,
                            contentDescription = "محافظت دستاوردها",
                            tint = NeonGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "بروزرسانی و پشتیبان",
                            style = MaterialTheme.typography.headlineMedium,
                            color = NeonGreen
                        )
                    }
                    BrassActionButton(
                        text = "بستن",
                        onClick = { vm.uiClick(); vm.closeUpdatePanel() },
                        icon = ShopIcons.CrossX,
                        accentColor = BrassAmber,
                        primary = false,
                        minHeight = 48.dp,
                        testTag = "close_update_panel_btn"
                    )
                }

                // Version & Vault status card
                CrtPanel(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "نسخه‌ی فعلی: ${toPersianDigits(st.appVersionName)} (کد ${toPersianDigits(st.appVersionCode.toString())})",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonGreen
                            )
                            Text(
                                text = if (st.vaultProtected) "محافظت فعال" else "نیاز به پشتیبان",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (st.vaultProtected) BrassBright else WarningCrimson
                            )
                        }
                        Text(
                            text = "آخرین پشتیبان تأییدشده: $backupTimeText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Parchment.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "ساختار ذخیره: نسخه ${toPersianDigits(st.saveSchemaVersion.toString())} (انتقال خودکار نسخه‌های قبلی)",
                            style = MaterialTheme.typography.labelSmall,
                            color = FridgeCyan.copy(alpha = 0.9f)
                        )
                    }
                }

                // Protected achievements summary grid
                Text(
                    text = "دستاوردهای محافظت‌شده در گاوصندوق:",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrassBright
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VaultStatTile(
                        icon = ShopIcons.SparkStar,
                        label = "پایان‌ها",
                        value = "${toPersianDigits(snapshot.endingsUnlocked.size.toString())}/۱۰",
                        tint = FridgeCyan,
                        modifier = Modifier.weight(1f)
                    )
                    VaultStatTile(
                        icon = ShopIcons.DiaryBook,
                        label = "دفترچه",
                        value = "${toPersianDigits(snapshot.diaryPagesUnlocked.size.toString())}/۷",
                        tint = BrassBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VaultStatTile(
                        icon = ShopIcons.Coin,
                        label = "بهترین سکه",
                        value = toPersianDigits(snapshot.bestCoins.toString()),
                        tint = BrassAmber,
                        modifier = Modifier.weight(1f)
                    )
                    VaultStatTile(
                        icon = ShopIcons.HandDeliver,
                        label = "مشتریان راضی",
                        value = toPersianDigits(snapshot.totalServed.toString()),
                        tint = NeonGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VaultStatTile(
                        icon = ShopIcons.BanishSalt,
                        label = "طردشده‌ها",
                        value = toPersianDigits(snapshot.banishedCount.toString()),
                        tint = WarningCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    VaultStatTile(
                        icon = ShopIcons.Clock,
                        label = "شب فعلی",
                        value = toPersianDigits(snapshot.night.toString()),
                        tint = Parchment,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (st.statusMessage.isNotEmpty()) {
                    val accent = if (st.isError) WarningCrimson else NeonGreen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = st.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (st.isError) WarningCrimson else NeonGreen,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                HorizontalDivider(color = BrassAmber.copy(alpha = 0.25f))

                // Main safe update & lock button
                NeonTerminalButton(
                    text = "بررسی بروزرسانی و قفل دستاوردها",
                    onClick = { vm.uiClick(heavy = true); vm.runUpdateProtectionCheck() },
                    icon = ShopIcons.Refresh,
                    active = true,
                    minHeight = 50.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "update_check_protect_btn"
                )

                // Zero-permission SAF export / import restore
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrassActionButton(
                        text = "خروجی پشتیبان",
                        onClick = { vm.uiClick(heavy = true); onExportBackup() },
                        icon = ShopIcons.ExportBackup,
                        accentColor = BrassBright,
                        primary = true,
                        minHeight = 50.dp,
                        modifier = Modifier.weight(1f),
                        testTag = "update_export_backup_btn"
                    )
                    BrassActionButton(
                        text = "بازیابی پشتیبان",
                        onClick = { vm.uiClick(heavy = true); onImportBackup() },
                        icon = ShopIcons.ImportRestore,
                        accentColor = FridgeCyan,
                        primary = false,
                        minHeight = 50.dp,
                        modifier = Modifier.weight(1f),
                        testTag = "update_import_backup_btn"
                    )
                }

                ParchmentCard(
                    borderColor = BrassTarnished.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text(
                        text = "دستاوردهای شما (پایان‌ها، دفترچه و رکوردها) هنگام بروزرسانی و حتی شروع «بازی تازه» در گاوصندوق داخلی حفظ می‌شوند. برای انتقال امن بین نسخه‌ها یا گوشی جدید، از دکمه‌ی «خروجی پشتیبان» استفاده کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun VaultStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    ParchmentCard(
        borderColor = tint.copy(alpha = 0.45f),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = tint
                )
            }
        }
    }
}
