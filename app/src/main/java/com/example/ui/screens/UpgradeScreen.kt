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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upgrade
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CharacterId
import com.example.game.GameData
import com.example.game.HeroBadge
import com.example.game.HeroFilter
import com.example.game.HeroGuideData
import com.example.game.PlayerProfile
import com.example.game.StatUpgrade
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.theme.EnergyCyanBright
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

enum class UpgradeStatType { DAMAGE, HP, SPEED, ENERGY }

@Composable
fun UpgradeScreen(
    profile: PlayerProfile,
    onUpgradeStat: (CharacterId, UpgradeStatType) -> Boolean,
    onToggleFavorite: (CharacterId) -> Unit = {},
    onTryHeroInTraining: (CharacterId) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedChar by remember { mutableStateOf(profile.selectedCharacter) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var feedbackColor by remember { mutableStateOf(HpRed) }
    var activeFilter by remember { mutableStateOf(HeroFilter.SEMUA) }
    var infoHeroId by remember { mutableStateOf<CharacterId?>(null) }
    val displayedHeroes = remember(activeFilter, profile.favoriteChars) {
        HeroGuideData.filterAndSort(GameData.playableCharacters, activeFilter, profile.favoriteChars)
    }

    val charDef = GameData.getCharacter(selectedChar)
    val upg = profile.upgrades[selectedChar] ?: StatUpgrade()
    val skin = GameData.getSkin(profile.selectedSkins[selectedChar], selectedChar)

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_upgrade_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Text("UPGRADE KARAKTER", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    feedbackMsg?.let { msg ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(feedbackColor.copy(alpha = 0.22f))
                                .border(1.dp, feedbackColor, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(msg, style = MaterialTheme.typography.labelLarge, color = feedbackColor)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ShadowSurface)
                            .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = "Koin", tint = GoldCoin, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${profile.coins}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                    }
                }
            }

            // Filter chips row
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(HeroFilter.entries) { filter ->
                    val isSel = activeFilter == filter
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) Color(0xFF0E7490).copy(alpha = 0.45f) else ShadowSurface)
                            .border(1.dp, if (isSel) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                            .clickable { activeFilter = filter }
                            .padding(horizontal = 12.dp)
                            .testTag("upg_filter_${filter.name.lowercase()}")
                    ) {
                        Text(filter.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color(0xFF7DD3FC) else TextWhite)
                    }
                }
            }

            // Character Tabs (Filtered + Favorites sorted first)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayedHeroes, key = { it.id.name }) { c ->
                    val isSel = c.id == selectedChar
                    val isFav = profile.favoriteChars.contains(c.id)
                    val badge = HeroGuideData.badgeOf(c.id)
                    Box(
                        modifier = Modifier
                            .width(126.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSel) c.primaryColor.copy(alpha = 0.35f) else ShadowSurface.copy(alpha = 0.85f))
                            .border(1.dp, if (isSel) c.glowColor else Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .clickable {
                                selectedChar = c.id
                                feedbackMsg = null
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("tab_upgrade_${c.id.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            CharacterPortraitBadge(
                                characterId = c.id,
                                borderColor = c.glowColor,
                                auraColor = c.primaryColor,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(c.name, style = MaterialTheme.typography.labelLarge, color = TextWhite, maxLines = 1)
                        }
                        if (isFav) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Favorit",
                                tint = GoldCoin,
                                modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(12.dp)
                            )
                        } else if (badge != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (badge == HeroBadge.BARU) Color(0xFF16A34A) else Color(0xFFF59E0B))
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            ) {
                                Text(badge.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                    }
                }
            }

            // Main Split: Character Preview + 4 Upgrade Rows
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left summary card
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .width(210.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ShadowSurface.copy(alpha = 0.92f))
                        .border(1.dp, skin.auraColor, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    CharacterPortraitBadge(
                        characterId = charDef.id,
                        borderColor = skin.auraColor,
                        auraColor = skin.auraColor,
                        modifier = Modifier.size(96.dp)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(charDef.name.uppercase(), style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                        Text(charDef.spiritName, style = MaterialTheme.typography.labelSmall, color = skin.auraColor)
                    }
                    // Aura tier badge (grows every 5 levels!)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(skin.auraColor.copy(alpha = 0.16f))
                            .border(1.dp, skin.auraColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AURA ROH TIER ${upg.auraTier}", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = GoldCoin)
                        }
                        val nextTierAt = ((upg.auraTier + 1) * 5) - upg.totalLevelsAboveBase
                        Text(
                            text = if (upg.auraTier >= 8) "Aura Maksimal!" else "+$nextTierAt lv lagi aura membesar!",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextMuted
                        )
                    }
                    // Info Hero Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0E7490).copy(alpha = 0.32f))
                            .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(10.dp))
                            .clickable { infoHeroId = selectedChar }
                            .testTag("btn_upgrade_hero_info")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Info Hero", tint = Color(0xFF7DD3FC), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Info Hero", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7DD3FC))
                    }
                }

                // Right 4 stat upgrade cards
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tryUpgrade = { stat: UpgradeStatType ->
                        val ok = onUpgradeStat(selectedChar, stat)
                        if (ok) {
                            feedbackMsg = "Upgrade Berhasil!"
                            feedbackColor = Color(0xFF5EFF8A)
                        } else {
                            feedbackMsg = "Koin tidak cukup"
                            feedbackColor = HpRed
                        }
                    }

                    UpgradeStatRow(
                        label = "Damage",
                        icon = Icons.Default.Bolt,
                        accent = Color(0xFFFF6E40),
                        currentLv = upg.damageLv,
                        currentVal = "${(upg.damageMult * 100).toInt()}%",
                        nextVal = "${(((1f + upg.damageLv * 0.025f).coerceAtMost(1.5f)) * 100).toInt()}%",
                        coins = profile.coins,
                        tag = "btn_upg_damage",
                        modifier = Modifier.weight(1f),
                        onClick = { tryUpgrade(UpgradeStatType.DAMAGE) }
                    )
                    UpgradeStatRow(
                        label = "HP Maksimal",
                        icon = Icons.Default.Favorite,
                        accent = HpRed,
                        currentLv = upg.hpLv,
                        currentVal = "${(charDef.maxHp * (1f + upg.hpBonusRatio)).toInt()}",
                        nextVal = "${(charDef.maxHp * (1f + (upg.hpLv * (0.20f / 19f)).coerceAtMost(0.20f))).toInt()}",
                        coins = profile.coins,
                        tag = "btn_upg_hp",
                        modifier = Modifier.weight(1f),
                        onClick = { tryUpgrade(UpgradeStatType.HP) }
                    )
                    UpgradeStatRow(
                        label = "Kecepatan",
                        icon = Icons.Default.Speed,
                        accent = EnergyCyanBright,
                        currentLv = upg.speedLv,
                        currentVal = "${(upg.speedMult * 100).toInt()}%",
                        nextVal = "${((1f + upg.speedLv * 0.01f) * 100).toInt()}%",
                        coins = profile.coins,
                        tag = "btn_upg_speed",
                        modifier = Modifier.weight(1f),
                        onClick = { tryUpgrade(UpgradeStatType.SPEED) }
                    )
                    UpgradeStatRow(
                        label = "Energi",
                        icon = Icons.Default.FlashOn,
                        accent = EzaPurpleBright,
                        currentLv = upg.energyLv,
                        currentVal = "${(upg.energyGainMult * 100).toInt()}%",
                        nextVal = "${((1f + upg.energyLv * 0.02f) * 100).toInt()}%",
                        coins = profile.coins,
                        tag = "btn_upg_energy",
                        modifier = Modifier.weight(1f),
                        onClick = { tryUpgrade(UpgradeStatType.ENERGY) }
                    )
                }
            }
        }

        infoHeroId?.let { hid ->
            HeroInfoDialog(
                characterId = hid,
                isFavorite = profile.favoriteChars.contains(hid),
                skinId = profile.selectedSkins[hid],
                onToggleFavorite = onToggleFavorite,
                onTryInTraining = {
                    infoHeroId = null
                    onTryHeroInTraining(it)
                },
                onDismiss = { infoHeroId = null }
            )
        }
    }
}

@Composable
private fun UpgradeStatRow(
    label: String,
    icon: ImageVector,
    accent: Color,
    currentLv: Int,
    currentVal: String,
    nextVal: String,
    coins: Int,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isMax = currentLv >= GameData.MAX_STAT_LEVEL
    val cost = GameData.upgradeCost(currentLv)
    val canAfford = coins >= cost

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ShadowSurface.copy(alpha = 0.90f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.dp, accent, CircleShape)
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                    Text(
                        text = "Lv. $currentLv / ${GameData.MAX_STAT_LEVEL}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMax) GoldCoin else accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (isMax) "Stat: $currentVal (MAKS)" else "Sekarang: $currentVal  →  Berikutnya: $nextVal",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = TextMuted
                )
            }
        }

        // Upgrade Button (keep clickable even when short so user sees "Koin tidak cukup" feedback!)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(142.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    when {
                        isMax -> Brush.horizontalGradient(listOf(Color(0xFF171B26), Color(0xFF171B26)))
                        canAfford -> Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift))
                        else -> Brush.horizontalGradient(listOf(Color(0xFF212736), Color(0xFF171B26)))
                    }
                )
                .border(1.dp, if (isMax) Color.Gray else if (canAfford) GoldCoin else HpRed.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .clickable(enabled = !isMax, onClick = onClick)
                .testTag(tag)
        ) {
            if (isMax) {
                Text("MAKSIMAL", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
            } else {
                Icon(Icons.Default.Upgrade, contentDescription = "Upgrade", tint = TextWhite, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("$cost Koin", style = MaterialTheme.typography.labelLarge, color = if (canAfford) GoldCoin else Color(0xFFFFB4B4))
            }
        }
    }
}
