package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CharacterId
import com.example.game.GameData
import com.example.game.PlayerProfile
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun SkinCollectionScreen(
    profile: PlayerProfile,
    onEquipSkin: (CharacterId, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var filterChar by remember { mutableStateOf<CharacterId?>(null) }

    val filteredSkins = remember(filterChar) {
        if (filterChar == null) GameData.gachaPool else GameData.gachaPool.filter { it.characterId == filterChar }
    }
    val ownedCount = GameData.gachaPool.count { profile.unlockedSkinIds.contains(it.id) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF0A0419), Color(0xFF1A0938), ShadowDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_collection_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Text("KOLEKSI SKIN", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ShadowSurface)
                        .border(1.5.dp, GoldCoin, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Dimiliki: $ownedCount / ${GameData.gachaPool.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldCoin
                    )
                }
            }

            // Filter chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChipBtn("Semua", filterChar == null, Modifier.height(48.dp)) { filterChar = null }
                GameData.playableCharacters.forEach { c ->
                    FilterChipBtn(c.name, filterChar == c.id, Modifier.height(48.dp)) { filterChar = c.id }
                }
            }

            // Skins Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 142.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredSkins, key = { it.id }) { skin ->
                    val owned = profile.unlockedSkinIds.contains(skin.id)
                    val equipped = (profile.selectedSkins[skin.characterId] ?: GameData.getDefaultSkin(skin.characterId).id) == skin.id
                    val rarityColor = Color(skin.rarity.badgeColor)
                    val charDef = GameData.getCharacter(skin.characterId)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (owned) ShadowSurface.copy(alpha = 0.94f) else Color(0xFF0A0614))
                            .border(
                                width = if (equipped) 2.5.dp else 1.5.dp,
                                color = when {
                                    equipped -> Color(0xFF5EFF8A)
                                    owned -> rarityColor
                                    else -> Color.White.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = owned) { onEquipSkin(skin.characterId, skin.id) }
                            .padding(10.dp)
                            .testTag("skin_card_${skin.id}")
                    ) {
                        // Rarity Label pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(rarityColor.copy(alpha = if (owned) 0.25f else 0.12f))
                                .border(1.dp, rarityColor.copy(alpha = if (owned) 1f else 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = skin.rarity.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = rarityColor
                            )
                        }
                        Spacer(Modifier.height(6.dp))

                        // Portrait or BLACK SILHOUETTE with "?"
                        Box(contentAlignment = Alignment.Center) {
                            val silhouetteFilter = remember {
                                ColorFilter.colorMatrix(
                                    ColorMatrix(
                                        floatArrayOf(
                                            0f, 0f, 0f, 0f, 8f,
                                            0f, 0f, 0f, 0f, 6f,
                                            0f, 0f, 0f, 0f, 16f,
                                            0f, 0f, 0f, 1f, 0f
                                        )
                                    )
                                )
                            }
                            Image(
                                painter = painterResource(id = charDef.portraitRes),
                                contentDescription = if (owned) skin.name else "Skin belum dimiliki",
                                contentScale = ContentScale.Crop,
                                colorFilter = if (owned) null else silhouetteFilter,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(2.dp, if (owned) skin.auraColor else Color.DarkGray, RoundedCornerShape(12.dp))
                            )
                            if (!owned) {
                                Text(
                                    text = "?",
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                                    color = rarityColor
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (owned) skin.name else "???",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = if (owned) TextWhite else TextMuted,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        if (equipped) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Dipakai", tint = Color(0xFF5EFF8A), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("DIPAKAI", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color(0xFF5EFF8A))
                            }
                        } else if (owned) {
                            Text("Ketuk untuk pakai", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = GoldCoin)
                        } else {
                            Text("Dari Gacha", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipBtn(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color(0xFF7B2CBF) else ShadowSurface.copy(alpha = 0.85f))
            .border(1.5.dp, if (selected) GoldCoin else Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = TextWhite, maxLines = 1)
    }
}
