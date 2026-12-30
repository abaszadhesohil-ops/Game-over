package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.GameSnapshot
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.DampSurface
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.NightCharcoal
import com.example.ui.theme.Parchment
import com.example.ui.theme.WarningCrimson

@Composable
fun MainMenuScreen(
    snapshot: GameSnapshot,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onOpenEndings: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenModelViewer: () -> Unit,
    onAcceptWarning: () -> Unit,
    onResetCorrupted: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x8806090F), Color(0x2806090F), Color(0xD8080C12))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "شیفت هفتم",
                style = MaterialTheme.typography.displaySmall,
                color = BrassAmber
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "جاده‌ی کوهستانی • ۷ شب • بدهی ۷۰۰۰ سکه",
                style = MaterialTheme.typography.bodyMedium,
                color = Parchment.copy(alpha = 0.85f)
            )
        }

        Surface(
            color = DampSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.35f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(bottom = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (snapshot.hasContinueSave) {
                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("menu_continue_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "ادامه")
                        Spacer(Modifier.width(8.dp))
                        Text("ادامه (شب ${toPersianDigits(snapshot.night.toString())})", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Button(
                    onClick = onNewGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("menu_new_game_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (snapshot.hasContinueSave) Color(0xFF283444) else BrassAmber,
                        contentColor = if (snapshot.hasContinueSave) Parchment else Color(0xFF1A1206)
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "بازی تازه")
                    Spacer(Modifier.width(8.dp))
                    Text("بازی تازه", style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenEndings,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("menu_endings_button"),
                        border = BorderStroke(1.dp, FridgeCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "پایان‌ها", tint = FridgeCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("پایان‌ها (${toPersianDigits(snapshot.endingsUnlocked.size.toString())}/۱۰)", color = Parchment)
                    }

                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("menu_settings_button"),
                        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "تنظیمات", tint = BrassAmber)
                        Spacer(Modifier.width(6.dp))
                        Text("تنظیمات", color = Parchment)
                    }
                }

                TextButton(
                    onClick = onOpenModelViewer,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 48.dp)
                        .testTag("menu_model_viewer_button")
                ) {
                    Icon(Icons.Rounded.ViewInAr, contentDescription = "نمایش مدل‌ها", tint = FridgeCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("نمایش مدل‌ها (منوی توسعه)", color = FridgeCyan)
                }
            }
        }
    }

    if (snapshot.showWarningModal) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = NightCharcoal,
            icon = { Icon(Icons.Rounded.Warning, contentDescription = "هشدار", tint = WarningCrimson) },
            title = { Text("هشدار محتوای ترسناک", color = Parchment) },
            text = {
                Text(
                    "«شیفت هفتم» شامل صحنه‌های ترسناک، جامپ‌اسکر ناگهانی، صداهای دلهره‌آور و چشمک نور است.\nدر بخش تنظیمات می‌توانید شدت ترس را کم کرده و کاهش نور چشمک‌زن را فعال کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Parchment.copy(alpha = 0.9f),
                    textAlign = TextAlign.Start
                )
            },
            confirmButton = {
                Button(
                    onClick = onAcceptWarning,
                    colors = ButtonDefaults.buttonColors(containerColor = BrassAmber),
                    modifier = Modifier.testTag("accept_warning_button")
                ) {
                    Text("متوجه شدم")
                }
            }
        )
    }

    if (snapshot.saveCorrupted) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = NightCharcoal,
            title = { Text("ذخیره‌ی بازی آسیب دیده", color = WarningCrimson) },
            text = {
                Text(
                    "فایل ذخیره‌ی قبلی خوانده نشد. برای جلوگیری از بروز خطا می‌توانید بازی تازه را شروع کنید.",
                    color = Parchment
                )
            },
            confirmButton = {
                Button(onClick = onResetCorrupted, colors = ButtonDefaults.buttonColors(containerColor = BrassAmber)) {
                    Text("شروع بازی تازه")
                }
            }
        )
    }
}

fun toPersianDigits(input: String): String {
    val map = mapOf(
        '0' to '۰', '1' to '۱', '2' to '۲', '3' to '۳', '4' to '۴',
        '5' to '۵', '6' to '۶', '7' to '۷', '8' to '۸', '9' to '۹'
    )
    return input.map { map[it] ?: it }.joinToString("")
}
