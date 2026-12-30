package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.GameSnapshot
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.DampSurface
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.Parchment

@Composable
fun LoadingScreen(
    snapshot: GameSnapshot,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x9905070B), Color(0x550A1018), Color(0xDD06090F))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "شیفت هفتم",
                style = MaterialTheme.typography.displaySmall,
                color = BrassAmber
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "«فروشنده‌ی شب لازم است. حقوق خوب. سؤال نپرسید.»",
                style = MaterialTheme.typography.bodyMedium,
                color = Parchment.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }

        Surface(
            color = DampSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "نکته: ${snapshot.loadingTip}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Parchment,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { snapshot.loadingProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = BrassAmber,
                    trackColor = FridgeCyan.copy(alpha = 0.2f)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "در حال آماده‌سازی مغازه در باران... ${(snapshot.loadingProgress * 100).toInt()}٪",
                    style = MaterialTheme.typography.labelSmall,
                    color = Parchment.copy(alpha = 0.72f)
                )
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("skip_loading_button")
                ) {
                    Text("ورود سریع", color = FridgeCyan)
                }
            }
        }
    }
}
