package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.GameSnapshot
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.BrassBright
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.Parchment
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarningCrimson

@Composable
fun MainMenuScreen(
    snapshot: GameSnapshot,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onOpenEndings: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenModelViewer: () -> Unit,
    onOpenUpdatePanel: () -> Unit,
    onToggleOrientation: () -> Unit,
    onAcceptWarning: () -> Unit,
    onResetCorrupted: () -> Unit
) {
    val glowAnim = rememberInfiniteTransition(label = "menu_title_glow")
    val flicker by glowAnim.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "title_flicker"
    )

    val isLandscape = snapshot.settings.landscapeMode

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x9904070C), Color(0x1E06090F), Color(0xE005070B))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        val wide = maxWidth > maxHeight

        val titleBlock: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .background(Color(0x70140E0A), RoundedCornerShape(999.dp))
                        .border(1.dp, NeonGreen.copy(alpha = 0.45f * flicker), RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ShopIcons.Bell,
                            contentDescription = null,
                            tint = NeonGreen.copy(alpha = flicker),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "شیفت شبانه • بدهی ۷۰۰۰ سکه",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen.copy(alpha = 0.92f * flicker)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "شیفت هفتم",
                    style = MaterialTheme.typography.displayLarge.copy(
                        shadow = Shadow(
                            color = BrassAmber.copy(alpha = 0.65f * flicker),
                            offset = Offset(0f, 4f),
                            blurRadius = 22f
                        )
                    ),
                    color = BrassBright
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "مغازه‌ی جاده‌ی کوهستانی • ۷ شب بقا • ۱۰ پایان",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Parchment.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center
                )

                if (snapshot.statusBanner.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    val bannerColor = if (snapshot.statusIsWarning) WarningCrimson else NeonGreen
                    Box(
                        modifier = Modifier
                            .background(bannerColor.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                            .border(1.dp, bannerColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = snapshot.statusBanner,
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        val buttonsDock: @Composable (Modifier) -> Unit = { mod ->
            WoodBrassPanel(
                modifier = mod,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // First button explicitly labeled "عمودی" to ensure portrait mode
                    NeonTerminalButton(
                        text = "عمودی",
                        onClick = onToggleOrientation,
                        icon = if (!isLandscape) ShopIcons.CheckSeal else ShopIcons.RotateScreen,
                        active = !isLandscape,
                        minHeight = 48.dp,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "menu_portrait_button"
                    )

                    if (snapshot.hasContinueSave) {
                        BrassActionButton(
                            text = "ادامه‌ی شیفت (شب ${toPersianDigits(snapshot.night.toString())})",
                            onClick = onContinue,
                            icon = ShopIcons.PlayArrow,
                            accentColor = BrassBright,
                            primary = true,
                            minHeight = 50.dp,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "menu_continue_button"
                        )
                    }

                    BrassActionButton(
                        text = "بازی تازه",
                        onClick = onNewGame,
                        icon = ShopIcons.Refresh,
                        accentColor = BrassAmber,
                        primary = !snapshot.hasContinueSave,
                        minHeight = 50.dp,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "menu_new_game_button"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrassActionButton(
                            text = "پایان‌ها (${toPersianDigits(snapshot.endingsUnlocked.size.toString())}/۱۰)",
                            onClick = onOpenEndings,
                            icon = ShopIcons.SparkStar,
                            accentColor = FridgeCyan,
                            primary = false,
                            minHeight = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "menu_endings_button"
                        )

                        BrassActionButton(
                            text = "تنظیمات",
                            onClick = onOpenSettings,
                            icon = ShopIcons.SettingsGear,
                            accentColor = BrassAmber,
                            primary = false,
                            minHeight = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "menu_settings_button"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonTerminalButton(
                            text = "بروزرسانی و پشتیبان",
                            onClick = onOpenUpdatePanel,
                            icon = ShopIcons.ShieldLock,
                            active = true,
                            minHeight = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "menu_update_backup_button"
                        )
                        NeonTerminalButton(
                            text = "نمایش مدل‌ها",
                            onClick = onOpenModelViewer,
                            icon = ShopIcons.ModelCube,
                            active = false,
                            minHeight = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "menu_model_viewer_button"
                        )
                    }
                }
            }
        }

        if (wide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                titleBlock(Modifier.weight(1f).padding(end = 16.dp))
                buttonsDock(Modifier.weight(1f).widthIn(max = 430.dp))
            }
        } else {
            titleBlock(Modifier.align(Alignment.TopCenter).padding(top = 24.dp))
            buttonsDock(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(bottom = 8.dp)
            )
        }
    }

    // Content warning modal styled as aged wood & crimson brass plaque
    if (snapshot.showWarningModal) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD804060A))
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
                    Icon(
                        imageVector = ShopIcons.WarningSkull,
                        contentDescription = "هشدار",
                        tint = WarningCrimson,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = "هشدار محتوای ترسناک",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WarningCrimson,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "«شیفت هفتم» شامل صحنه‌های ترسناک، جامپ‌اسکر ناگهانی، صداهای دلهره‌آور و چشمک نور است.\nدر بخش تنظیمات می‌توانید شدت ترس را کم کرده و کاهش نور چشمک‌زن را فعال کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Parchment.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    BrassActionButton(
                        text = "متوجه شدم",
                        onClick = onAcceptWarning,
                        icon = ShopIcons.CheckSeal,
                        accentColor = BrassAmber,
                        primary = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "accept_warning_button"
                    )
                }
            }
        }
    }

    // Corrupted save recovery modal
    if (snapshot.saveCorrupted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xDD04060A))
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
                    Icon(
                        imageVector = ShopIcons.DamageCrack,
                        contentDescription = "آسیب‌دیده",
                        tint = WarningCrimson,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "ذخیره‌ی بازی آسیب دیده",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WarningCrimson
                    )
                    Text(
                        text = "فایل ذخیره‌ی قبلی خوانده نشد. برای جلوگیری از بروز خطا می‌توانید بازی تازه را شروع کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentMuted,
                        textAlign = TextAlign.Center
                    )
                    BrassActionButton(
                        text = "شروع بازی تازه",
                        onClick = onResetCorrupted,
                        icon = ShopIcons.Refresh,
                        accentColor = BrassAmber,
                        primary = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "corrupted_reset_button"
                    )
                }
            }
        }
    }
}

fun toPersianDigits(input: String): String {
    val map = mapOf(
        '0' to '۰', '1' to '۱', '2' to '۲', '3' to '۳', '4' to '۴',
        '5' to '۵', '6' to '۶', '7' to '۷', '8' to '۸', '9' to '۹'
    )
    return input.map { map[it] ?: it }.joinToString("")
}
