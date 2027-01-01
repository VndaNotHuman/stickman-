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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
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
import com.example.game.CharacterId
import com.example.game.GameData
import com.example.game.PlayerProfile
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun SkinCollectionScreen(
    profile: PlayerProfile,
    onEquipSkin: (CharacterId, String) -> Unit,
    onBuySkin: (CharacterId, String, Int) -> Boolean = { _, _, _ -> false },
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var filterChar by remember { mutableStateOf<CharacterId?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackColor by remember { mutableStateOf(Color(0xFF4ADE80)) }

    val availableSkins = remember {
        GameData.skins.filter { !it.characterId.isMonster || it.characterId.isSecretPlayable }
    }
    val filteredSkins = remember(filterChar, availableSkins) {
        if (filterChar == null) availableSkins else availableSkins.filter { it.characterId == filterChar }
    }
    val ownedCount = availableSkins.count { profile.unlockedSkinIds.contains(it.id) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF07090F), Color(0xFF171B26), ShadowDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    feedback?.let { msg ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(feedbackColor.copy(alpha = 0.2f))
                                .border(1.dp, feedbackColor, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = feedbackColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ShadowSurface)
                            .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = "Koin", tint = GoldCoin, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${profile.coins} • $ownedCount/${availableSkins.size}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    SkinFilterChip("Semua", filterChar == null) { filterChar = null }
                }
                rowItems(GameData.playableCharacters, key = { it.id.name }) { c ->
                    SkinFilterChip(c.name, filterChar == c.id) { filterChar = c.id }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredSkins, key = { it.id }) { skin ->
                    val owned = profile.unlockedSkinIds.contains(skin.id) || skin.isDefault
                    val equipped = (profile.selectedSkins[skin.characterId] ?: GameData.getDefaultSkin(skin.characterId).id) == skin.id
                    val rarityColor = Color(skin.rarity.badgeColor)
                    val charDef = GameData.getCharacter(skin.characterId)
                    val canBuy = !owned && skin.unlockPriceCoins > 0

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (owned) ShadowSurface.copy(alpha = 0.94f) else Color(0xFF07090F))
                            .border(
                                width = if (equipped) 2.5.dp else 1.5.dp,
                                color = when {
                                    equipped -> Color(0xFF5EFF8A)
                                    owned -> rarityColor
                                    canBuy -> GoldCoin.copy(alpha = 0.7f)
                                    else -> Color.White.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                if (owned) {
                                    onEquipSkin(skin.characterId, skin.id)
                                    feedback = "${skin.name} dipakai!"
                                    feedbackColor = Color(0xFF4ADE80)
                                } else if (canBuy) {
                                    val ok = onBuySkin(skin.characterId, skin.id, skin.unlockPriceCoins)
                                    if (ok) {
                                        feedback = "${skin.name} dibeli!"
                                        feedbackColor = Color(0xFF4ADE80)
                                    } else {
                                        feedback = "Koin tidak cukup"
                                        feedbackColor = HpRed
                                    }
                                }
                            }
                            .padding(10.dp)
                            .testTag("skin_card_${skin.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(rarityColor.copy(alpha = if (owned) 0.25f else 0.12f))
                                .border(1.dp, rarityColor.copy(alpha = if (owned) 1f else 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (skin.isDefault) "GRATIS" else skin.rarity.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = rarityColor
                            )
                        }
                        Spacer(Modifier.height(6.dp))

                        Box(contentAlignment = Alignment.Center) {
                            CharacterPortraitBadge(
                                characterId = charDef.id,
                                borderColor = if (owned || canBuy) skin.auraColor else Color.DarkGray,
                                auraColor = skin.auraColor,
                                isSilhouette = !owned && !canBuy,
                                modifier = Modifier.size(60.dp)
                            )
                            if (!owned && !canBuy) {
                                Text("?", style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp), color = rarityColor)
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (owned || canBuy) skin.name else "???",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = if (owned || canBuy) TextWhite else TextMuted,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        when {
                            equipped -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Dipakai", tint = Color(0xFF5EFF8A), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("DIPAKAI", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color(0xFF5EFF8A))
                            }
                            owned -> Text("Ketuk untuk pakai", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GoldCoin)
                            canBuy -> Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GoldCoin.copy(alpha = 0.22f))
                                    .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("Beli ${skin.unlockPriceCoins}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = GoldCoin)
                            }
                            else -> Text(skin.achievementLabel ?: "Dari Gacha", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color(0xFF7B2CBF) else ShadowSurface.copy(alpha = 0.85f))
            .border(1.dp, if (selected) GoldCoin else Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = TextWhite, maxLines = 1)
    }
}
