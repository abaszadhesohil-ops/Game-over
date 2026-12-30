package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.GameSnapshot
import com.example.game.GameStateMachine
import com.example.game.MonsterAnimMode
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.DampSurface
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.Parchment

@Composable
fun ModelViewerOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        Surface(
            color = DampSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, FridgeCyan.copy(alpha = 0.4f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("نمایش مدل‌ها (کشیدن = چرخش، پینچ = زوم)", style = MaterialTheme.typography.labelLarge, color = FridgeCyan)
                    val subtitle = if (snapshot.viewerIsMonster) {
                        val m = vm.data.monstersById[snapshot.viewerMonsterId]
                        "${m?.name ?: ""} — ${m?.appearance ?: ""}"
                    } else {
                        val it = vm.data.itemsById[snapshot.viewerItemId]
                        "${it?.name ?: ""} — ${it?.modelDesc ?: ""}"
                    }
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Parchment.copy(alpha = 0.85f))
                }
                TextButton(
                    onClick = { vm.closeModelViewer() },
                    modifier = Modifier.testTag("close_model_viewer_btn")
                ) {
                    Text("بستن", color = BrassAmber)
                }
            }
        }

        Surface(
            color = DampSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.35f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (snapshot.viewerIsMonster) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MonsterAnimMode.entries.forEach { m ->
                            Button(
                                onClick = { vm.setViewerAnimMode(m) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (snapshot.viewerAnimMode == m) FridgeCyan else Color(0xFF1F2A38),
                                    contentColor = if (snapshot.viewerAnimMode == m) Color(0xFF06161C) else Parchment
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(m.labelFa, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }

                // 14 Monsters strip
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    vm.data.monsters.forEach { m ->
                        val active = snapshot.viewerIsMonster && snapshot.viewerMonsterId == m.id
                        Button(
                            onClick = { vm.setViewerMonster(m.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) BrassAmber else Color(0xFF202A38),
                                contentColor = if (active) Color(0xFF1A1206) else Parchment
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(m.name, style = MaterialTheme.typography.labelSmall) }
                    }
                }

                // 12 Items strip
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    vm.data.items.forEach { it ->
                        val active = !snapshot.viewerIsMonster && snapshot.viewerItemId == it.id
                        Button(
                            onClick = { vm.setViewerItem(it.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) FridgeCyan else Color(0xFF1A242F),
                                contentColor = if (active) Color(0xFF06181F) else Parchment
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(it.name, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}
