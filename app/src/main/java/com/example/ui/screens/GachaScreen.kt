package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.example.game.GachaResult
import com.example.game.GameData
import com.example.game.PlayerProfile
import com.example.game.SkinRarity
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GachaScreen(
    profile: PlayerProfile,
    lastResult: GachaResult?,
    onRollGacha: () -> Unit,
    onOpenCollection: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val canAfford = profile.coins >= GameData.GACHA_COST
    var shortCoinMsg by remember { mutableStateOf(false) }
    var showReveal by remember { mutableStateOf(false) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(lastResult?.timestamp) {
        if (lastResult != null) {
            showReveal = true
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(durationMillis = if (lastResult.skin.rarity == SkinRarity.ELITE) 1100 else 700))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF0A0419), Color(0xFF1F0A42), ShadowDeep)))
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ShadowSurface)
                            .border(1.5.dp, EzaPurpleBright, RoundedCornerShape(50))
                            .clickable(onClick = onOpenCollection)
                            .padding(horizontal = 12.dp)
                            .testTag("btn_open_collection")
                    ) {
                        Icon(Icons.Default.Collections, contentDescription = "Koleksi Skin", tint = EzaPurpleBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("KOLEKSI", style = MaterialTheme.typography.labelLarge, color = TextWhite)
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
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: Summon panel
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .width(252.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ShadowSurface.copy(alpha = 0.92f))
                        .border(2.dp, EzaPurpleBright, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text("Peluang Drop (15 Skin)", style = MaterialTheme.typography.titleMedium, color = EzaPurpleBright)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("• Langka: 60%", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF1CA8FF), fontWeight = FontWeight.Bold)
                        Text("• Epik: 30%", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFC74BFF), fontWeight = FontWeight.Bold)
                        Text("• Elite: 10%", style = MaterialTheme.typography.bodyMedium, color = GoldCoin, fontWeight = FontWeight.Bold)
                        Text("Duplikat → +${GameData.DUPLICATE_REFUND} Koin", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }

                    if (shortCoinMsg) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(HpRed.copy(alpha = 0.2f))
                                .border(1.5.dp, HpRed, RoundedCornerShape(10.dp))
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Koin tidak cukup", style = MaterialTheme.typography.labelLarge, color = HpRed)
                        }
                    } else if (lastResult != null) {
                        val charDef = GameData.getCharacter(lastResult.skin.characterId)
                        val rarityColor = Color(lastResult.skin.rarity.badgeColor)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(lastResult.skin.auraColor.copy(alpha = 0.2f))
                                .border(2.dp, rarityColor, RoundedCornerShape(12.dp))
                                .padding(8.dp)
                        ) {
                            Text(lastResult.skin.rarity.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = rarityColor)
                            Image(
                                painter = painterResource(id = charDef.portraitRes),
                                contentDescription = lastResult.skin.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(48.dp).clip(CircleShape).border(2.dp, lastResult.skin.auraColor, CircleShape)
                            )
                            Text(lastResult.skin.name, style = MaterialTheme.typography.titleMedium, color = TextWhite, textAlign = TextAlign.Center, maxLines = 1)
                            Text(
                                text = if (lastResult.isDuplicate) "Duplikat → +${lastResult.refundCoins} Koin" else "TERBUKA!",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lastResult.isDuplicate) GoldCoin else Color(0xFF5EFF8A)
                            )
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
                                else Brush.horizontalGradient(listOf(Color(0xFF423A4F), Color(0xFF2F283B)))
                            )
                            .border(1.5.dp, if (canAfford) GoldCoin else HpRed, RoundedCornerShape(12.dp))
                            .clickable {
                                if (canAfford) {
                                    shortCoinMsg = false
                                    onRollGacha()
                                } else {
                                    shortCoinMsg = true
                                }
                            }
                            .testTag("btn_spin_gacha")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TextWhite, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "PUTAR • ${GameData.GACHA_COST} KOIN",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canAfford) TextWhite else Color(0xFFFFB4B4)
                            )
                        }
                    }
                }

                // Right: Skin preview grid (unowned shown as silhouette + ?)
                Column(modifier = Modifier.weight(1f)) {
                    val unlockedCount = GameData.gachaPool.count { profile.unlockedSkinIds.contains(it.id) }
                    Text(
                        text = "Koleksi Gacha ($unlockedCount / ${GameData.gachaPool.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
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
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 114.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(GameData.gachaPool, key = { it.id }) { skin ->
                            val unlocked = profile.unlockedSkinIds.contains(skin.id)
                            val rarityColor = Color(skin.rarity.badgeColor)
                            val charDef = GameData.getCharacter(skin.characterId)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (unlocked) ShadowSurface.copy(alpha = 0.88f) else Color(0xFF0A0614))
                                    .border(1.5.dp, if (unlocked) rarityColor else Color.Gray.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(8.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = painterResource(id = charDef.portraitRes),
                                        contentDescription = if (unlocked) skin.name else "Terkunci",
                                        contentScale = ContentScale.Crop,
                                        colorFilter = if (unlocked) null else silhouetteFilter,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(2.dp, if (unlocked) skin.auraColor else Color.DarkGray, RoundedCornerShape(10.dp))
                                    )
                                    if (!unlocked) {
                                        Text("?", style = MaterialTheme.typography.headlineLarge, color = rarityColor)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (unlocked) skin.name else "???",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) TextWhite else TextMuted,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                                Text(skin.rarity.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = rarityColor)
                            }
                        }
                    }
                }
            }
        }

        // Dramatic Reveal Overlay (Epik light sweep / Elite dark-screen explosion burst + huge ELITE!)
        AnimatedVisibility(
            visible = showReveal && lastResult != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut()
        ) {
            lastResult?.let { res ->
                val isElite = res.skin.rarity == SkinRarity.ELITE
                val isEpic = res.skin.rarity == SkinRarity.EPIC
                val rarityColor = Color(res.skin.rarity.badgeColor)
                val charDef = GameData.getCharacter(res.skin.characterId)

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (isElite) 0.90f else if (isEpic) 0.78f else 0.65f))
                        .clickable { showReveal = false }
                ) {
                    // Radial explosion / sweep canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val p = burstProgress.value
                        if (isElite) {
                            val rayCount = 12
                            for (i in 0 until rayCount) {
                                val a = i * (2f * PI.toFloat() / rayCount) + p * 0.4f
                                val r = size.width * (0.25f + p * 0.55f)
                                drawLine(
                                    color = (if (i % 2 == 0) GoldCoin else res.skin.auraColor).copy(alpha = (1f - p * 0.45f) * 0.85f),
                                    start = c,
                                    end = Offset(c.x + cos(a) * r, c.y + sin(a) * r),
                                    strokeWidth = 22f * (1f - p * 0.5f)
                                )
                            }
                        } else if (isEpic) {
                            val sweepX = size.width * p
                            drawLine(
                                brush = Brush.horizontalGradient(listOf(Color.Transparent, rarityColor.copy(alpha = 0.75f), Color.White, Color.Transparent)),
                                start = Offset(sweepX - 180f, 0f),
                                end = Offset(sweepX + 80f, size.height),
                                strokeWidth = 140f
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(ShadowSurface.copy(alpha = 0.95f))
                            .border(if (isElite) 4.dp else 2.5.dp, rarityColor, RoundedCornerShape(22.dp))
                            .padding(horizontal = 36.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = if (isElite) "★ ELITE ★" else res.skin.rarity.label.uppercase(),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = if (isElite) 54.sp else 36.sp),
                            color = rarityColor
                        )
                        Image(
                            painter = painterResource(id = charDef.portraitRes),
                            contentDescription = res.skin.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (isElite) 110.dp else 88.dp)
                                .clip(CircleShape)
                                .border(4.dp, res.skin.auraColor, CircleShape)
                        )
                        Text(res.skin.name, style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                        Text(
                            text = if (res.isDuplicate) "Duplikat → +${res.refundCoins} Koin" else "SKIN BARU TERBUKA!",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (res.isDuplicate) GoldCoin else Color(0xFF5EFF8A)
                        )
                        Text("Ketuk layar untuk tutup", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
        }
    }
}
