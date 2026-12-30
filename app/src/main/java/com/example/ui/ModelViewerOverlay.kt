package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.game.GameSnapshot
import com.example.game.GameStateMachine
import com.example.game.MonsterAnimMode
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.BrassBright
import com.example.ui.theme.FridgeCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.Parchment

@Composable
fun ModelViewerOverlay(snapshot: GameSnapshot, vm: GameStateMachine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        WoodBrassPanel(
            accentBorder = FridgeCyan,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            alpha = 0.90f
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ShopIcons.ModelCube, contentDescription = null, tint = FridgeCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "نمایش مدل‌ها (کشیدن = چرخش، پینچ = زوم)",
                            style = MaterialTheme.typography.labelLarge,
                            color = FridgeCyan
                        )
                    }
                    val subtitle = if (snapshot.viewerIsMonster) {
                        val m = vm.data.monstersById[snapshot.viewerMonsterId]
                        "${m?.name ?: ""} — ${m?.appearance ?: ""}"
                    } else {
                        val it = vm.data.itemsById[snapshot.viewerItemId]
                        "${it?.name ?: ""} — ${it?.modelDesc ?: ""}"
                    }
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Parchment.copy(alpha = 0.88f)
                    )
                }
                Spacer(Modifier.width(8.dp))
                BrassActionButton(
                    text = "بستن",
                    onClick = { vm.uiClick(); vm.closeModelViewer() },
                    icon = ShopIcons.CrossX,
                    accentColor = BrassAmber,
                    primary = false,
                    minHeight = 48.dp,
                    testTag = "close_model_viewer_btn"
                )
            }
        }

        WoodBrassPanel(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(10.dp),
            alpha = 0.92f
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (snapshot.viewerIsMonster) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MonsterAnimMode.entries.forEach { m ->
                            val active = snapshot.viewerAnimMode == m
                            NeonTerminalButton(
                                text = m.labelFa,
                                onClick = { vm.uiClick(); vm.setViewerAnimMode(m) },
                                active = active,
                                minHeight = 48.dp,
                                testTag = "viewer_anim_${m.name.lowercase()}"
                            )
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
                        BrassActionButton(
                            text = m.name,
                            onClick = { vm.uiClick(); vm.setViewerMonster(m.id) },
                            accentColor = if (active) BrassBright else BrassAmber,
                            primary = active,
                            minHeight = 48.dp,
                            testTag = "viewer_monster_${m.id}"
                        )
                    }
                }

                // 12 Items strip
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    vm.data.items.forEach { it ->
                        val active = !snapshot.viewerIsMonster && snapshot.viewerItemId == it.id
                        NeonTerminalButton(
                            text = it.name,
                            onClick = { vm.uiClick(); vm.setViewerItem(it.id) },
                            active = active,
                            minHeight = 48.dp,
                            testTag = "viewer_item_${it.id}"
                        )
                    }
                }
            }
        }
    }
}
