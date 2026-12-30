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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.GameSnapshot
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.BrassBright
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.Parchment
import com.example.ui.theme.ParchmentMuted

@Composable
fun LoadingScreen(
    snapshot: GameSnapshot,
    onSkip: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "sign_pulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "glow_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xAA04060A), Color(0x440A1018), Color(0xE805070B))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // Hanging vintage brass & wood signboard title
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .border(1.5.dp, BrassAmber.copy(alpha = 0.55f * glowAlpha), RoundedCornerShape(16.dp))
                    .background(Color(0x88160F0B), RoundedCornerShape(16.dp))
                    .padding(horizontal = 28.dp, vertical = 16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = ShopIcons.Bell,
                            contentDescription = null,
                            tint = BrassBright.copy(alpha = glowAlpha),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "شبانه • جاده‌ی کوهستانی",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen.copy(alpha = 0.85f * glowAlpha)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "شیفت هفتم",
                        style = MaterialTheme.typography.displayLarge.copy(
                            shadow = Shadow(
                                color = BrassAmber.copy(alpha = 0.65f * glowAlpha),
                                offset = Offset(0f, 3f),
                                blurRadius = 18f
                            )
                        ),
                        color = BrassBright
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "«فروشنده‌ی شب لازم است. حقوق خوب. سؤال نپرسید.»",
                style = MaterialTheme.typography.bodyMedium,
                color = Parchment.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
        }

        // Bottom aged wood & brass progress panel
        WoodBrassPanel(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(bottom = 8.dp),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = ShopIcons.SparkStar,
                        contentDescription = null,
                        tint = BrassAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = snapshot.loadingTip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Parchment,
                        textAlign = TextAlign.Center
                    )
                }

                OrnateProgressBar(
                    progress = snapshot.loadingProgress,
                    fillColor = BrassAmber,
                    height = 11.dp
                )

                Text(
                    text = "در حال آماده‌سازی مغازه در باران... ${toPersianDigits((snapshot.loadingProgress * 100).toInt().toString())}٪",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentMuted,
                    modifier = Modifier.alpha(0.9f)
                )

                NeonTerminalButton(
                    text = "ورود سریع",
                    onClick = onSkip,
                    icon = ShopIcons.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "skip_loading_button"
                )
            }
        }
    }
}
