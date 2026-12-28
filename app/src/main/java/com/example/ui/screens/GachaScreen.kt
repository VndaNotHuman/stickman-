package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GachaResult
import com.example.game.GameData
import com.example.game.PlayerProfile
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun GachaScreen(
    profile: PlayerProfile,
    lastResult: GachaResult?,
    onRollGacha: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val canAfford = profile.coins >= GameData.GACHA_COST

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(listOf(Color(0xFF0A0419), Color(0xFF1F0A42), ShadowDeep))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_gacha_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Text("GACHA ROH & SKIN", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ShadowSurface)
                        .border(1.5.dp, GoldCoin, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = "Koin", tint = GoldCoin, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${profile.coins}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: Summon panel
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .width(248.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ShadowSurface.copy(alpha = 0.92f))
                        .border(2.dp, EzaPurpleBright, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text("Peluang Drop", style = MaterialTheme.typography.titleMedium, color = EzaPurpleBright)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("• Roh Biasa: 94.9%", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        Text("• Roh Langka: 5.0%", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4CC9F0))
                        Text("• Eza Ungu Kaisar: 0.1%", style = MaterialTheme.typography.bodyMedium, color = EzaMagentaRift, fontWeight = FontWeight.Bold)
                    }

                    AnimatedVisibility(visible = lastResult != null, enter = scaleIn()) {
                        lastResult?.let { res ->
                            val charDef = GameData.getCharacter(res.skin.characterId)
                            val rarityColor = Color(res.skin.rarity.badgeColor)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(res.skin.auraColor.copy(alpha = 0.2f))
                                    .border(2.dp, rarityColor, RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            ) {
                                Text(res.skin.rarity.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = rarityColor)
                                Spacer(Modifier.height(4.dp))
                                Image(
                                    painter = painterResource(id = charDef.portraitRes),
                                    contentDescription = res.skin.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, res.skin.auraColor, CircleShape)
                                )
                                Text(res.skin.name, style = MaterialTheme.typography.titleMedium, color = TextWhite, textAlign = TextAlign.Center)
                                if (res.isDuplicate) {
                                    Text("Duplikat → +${res.refundCoins} Koin", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                                } else {
                                    Text("TERBUKA!", style = MaterialTheme.typography.labelSmall, color = Color(0xFF5EFF8A))
                                }
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (canAfford) Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift))
                                else Brush.horizontalGradient(listOf(Color.DarkGray, Color.Gray))
                            )
                            .border(1.5.dp, if (canAfford) Color.White else Color.Gray, RoundedCornerShape(12.dp))
                            .clickable(enabled = canAfford, onClick = onRollGacha)
                            .testTag("btn_spin_gacha")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TextWhite, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (canAfford) "PUTAR • ${GameData.GACHA_COST} KOIN" else "KOIN KURANG",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextWhite
                            )
                        }
                    }
                }

                // Right: Skin Collection Grid
                Column(modifier = Modifier.weight(1f)) {
                    val unlockedCount = GameData.gachaPool.count { profile.unlockedSkinIds.contains(it.id) }
                    Text(
                        text = "Koleksi Gacha ($unlockedCount / ${GameData.gachaPool.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 116.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(GameData.gachaPool) { skin ->
                            val unlocked = profile.unlockedSkinIds.contains(skin.id)
                            val rarityColor = Color(skin.rarity.badgeColor)
                            val charDef = GameData.getCharacter(skin.characterId)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ShadowSurface.copy(alpha = 0.85f))
                                    .border(1.5.dp, if (unlocked) skin.auraColor else Color.Gray.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .alpha(if (unlocked) 1f else 0.55f)
                                    .padding(8.dp)
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Image(
                                        painter = painterResource(id = charDef.portraitRes),
                                        contentDescription = skin.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(2.dp, skin.auraColor, RoundedCornerShape(10.dp))
                                    )
                                    if (!unlocked) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = "Terkunci",
                                            tint = GoldCoin,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                                                .padding(2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(skin.name, style = MaterialTheme.typography.labelSmall, color = TextWhite, maxLines = 1, textAlign = TextAlign.Center)
                                Text(skin.rarity.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = rarityColor)
                            }
                        }
                    }
                }
            }
        }
    }
}
