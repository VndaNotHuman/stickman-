package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.MonsterCatalog
import com.example.game.MonsterTier
import com.example.game.PlayerProfile
import com.example.ui.components.MonsterBadge
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * BAGIAN 2: Monsterpedia listing all 50 monsters. Undiscovered monsters show silhouette "?".
 */
@Composable
fun MonsterpediaScreen(
    profile: PlayerProfile,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tierFilter by remember { mutableStateOf<MonsterTier?>(null) }
    val filtered = remember(tierFilter) {
        if (tierFilter == null) MonsterCatalog.allMonsters else MonsterCatalog.allMonsters.filter { it.tier == tierFilter }
    }
    val foundCount = MonsterCatalog.allMonsters.count { profile.discoveredMonsterIds.contains(it.id) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A0419), ShadowDeep)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_monsterpedia_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Text("MONSTERPEDIA", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
                }
                Text("Ditemukan: $foundCount / 50", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    TierChip("Semua (50)", tierFilter == null, GoldCoin) { tierFilter = null }
                }
                rowItems(MonsterTier.entries) { tier ->
                    TierChip(tier.label, tierFilter == tier, Color(tier.colorHex)) { tierFilter = tier }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { m ->
                    val found = profile.discoveredMonsterIds.contains(m.id)
                    val tierCol = Color(m.tier.colorHex)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(ShadowSurface.copy(alpha = if (found) 0.94f else 0.65f))
                            .border(1.5.dp, if (found) tierCol else Color.DarkGray, RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("#${m.number}", color = TextMuted, fontSize = 10.sp)
                            Text(m.tier.label.uppercase(), color = tierCol, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.height(4.dp))
                        MonsterBadge(m, discovered = found, modifier = Modifier.size(62.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (found) m.name else "???",
                            color = if (found) TextWhite else TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (found) "HP ${m.maxHp} • DMG ${m.damage}" else "Belum ditemui",
                            color = if (found) tierCol else TextMuted,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TierChip(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) color.copy(alpha = 0.28f) else ShadowSurface)
            .border(1.5.dp, if (selected) color else Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
    ) {
        Text(label, color = if (selected) color else TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
