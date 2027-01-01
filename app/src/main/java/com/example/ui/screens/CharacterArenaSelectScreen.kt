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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArenaId
import com.example.game.BotDifficulty
import com.example.game.CharacterDef
import com.example.game.CharacterId
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.HeroBadge
import com.example.game.HeroFilter
import com.example.game.HeroGuideData
import com.example.game.PlayerProfile
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun CharacterSelectScreen(
    profile: PlayerProfile,
    mode: GameMode,
    p2SelectedChar: CharacterId,
    onSelectP1: (CharacterId) -> Unit,
    onSelectP2: (CharacterId) -> Unit,
    onSelectSkin: (CharacterId, String) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onToggleFavorite: (CharacterId) -> Unit = {},
    onTryHeroInTraining: (CharacterId) -> Unit = {},
    onNextToArena: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val selectedDef = GameData.getCharacter(profile.selectedCharacter)
    val charSkins = GameData.getSkinsForCharacter(selectedDef.id)
    val activeSkinId = profile.selectedSkins[selectedDef.id] ?: GameData.getDefaultSkin(selectedDef.id).id
    var lockedHintDef by remember { mutableStateOf<CharacterDef?>(null) }
    var activeFilter by remember { mutableStateOf(HeroFilter.SEMUA) }
    var infoHeroId by remember { mutableStateOf<CharacterId?>(null) }

    val availableUnlockedIds = remember(profile.unlockedSecretChars) {
        GameData.playableCharacters
            .filter { !it.isSecret || profile.unlockedSecretChars.contains(it.id) }
            .map { it.id }
    }
    val displayedRoster = remember(activeFilter, profile.favoriteChars) {
        HeroGuideData.filterAndSort(GameData.playableCharacters, activeFilter, profile.favoriteChars)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF07090F), Color(0xFF171B26), ShadowDeep))
            )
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
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("btn_back_menu")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when (mode) {
                            GameMode.STORY -> "MODE CERITA: PILIH KARAKTER"
                            GameMode.TOURNAMENT -> "TURNAMEN: PILIH PETARUNG"
                            GameMode.TWO_PLAYER -> "2 PEMAIN: PILIH PETARUNG"
                            GameMode.SURVIVAL -> "SURVIVAL: PILIH PETARUNG"
                            GameMode.BOSS_RUSH -> "BOSS RUSH: PILIH PETARUNG"
                            GameMode.DUO_2V2 -> "2 LAWAN 2: PILIH PETARUNG"
                            GameMode.TRAINING -> "LATIHAN: PILIH PETARUNG"
                            GameMode.AI_VS_AI, GameMode.DUO_AI_VS_AI -> "AI VS AI: PILIH PETARUNG"
                            GameMode.CHAOS -> "MODE CHAOS: PILIH PETARUNG"
                            GameMode.ARCADE -> "MODE ARCADE: PILIH PETARUNG"
                            GameMode.VS_BOT -> "PILIH KARAKTER"
                        },
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp),
                        color = TextWhite
                    )
                }

                // Difficulty chips for Bot/Story mode
                if (mode != GameMode.TWO_PLAYER) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BotDifficulty.entries.forEach { diff ->
                            val selected = profile.difficulty == diff
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) EzaPurple else ShadowSurface)
                                    .border(1.dp, if (selected) Color.White else EzaPurple.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable { onSelectDifficulty(diff) }
                                    .padding(horizontal = 12.dp)
                                    .testTag("diff_${diff.name.lowercase()}")
                            ) {
                                Text(diff.label, style = MaterialTheme.typography.labelLarge, color = TextWhite)
                            }
                        }
                    }
                }
            }

            // Filter Chips + Random Hero P1/P2 bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                                .testTag("filter_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = filter.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color(0xFF7DD3FC) else TextWhite
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Random P1 button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EzaPurple.copy(alpha = 0.45f))
                            .border(1.dp, EzaPurpleBright.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable {
                                val pick = HeroGuideData.pickRandomHero(availableUnlockedIds, profile.selectedCharacter)
                                onSelectP1(pick)
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("btn_random_p1")
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = "Random P1", tint = TextWhite, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (mode == GameMode.TWO_PLAYER) "Acak P1" else "Random ?", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                    }
                    if (mode == GameMode.TWO_PLAYER) {
                        // Random P2 button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF7B29).copy(alpha = 0.35f))
                                .border(1.dp, Color(0xFFFFA552), RoundedCornerShape(10.dp))
                                .clickable {
                                    val pick = HeroGuideData.pickRandomHero(availableUnlockedIds, p2SelectedChar)
                                    onSelectP2(pick)
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("btn_random_p2")
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = "Random P2", tint = Color(0xFFFFA552), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Acak P2", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFA552))
                        }
                    }
                }
            }

            // Filtered & Favorite-sorted playable characters including Secret silhouettes ("?")
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(displayedRoster, key = { it.id.name }) { def ->
                    val isLockedSecret = def.isSecret && !profile.unlockedSecretChars.contains(def.id)
                    val isSelected = !isLockedSecret && def.id == profile.selectedCharacter
                    val isP2 = !isLockedSecret && mode == GameMode.TWO_PLAYER && def.id == p2SelectedChar
                    val isFav = profile.favoriteChars.contains(def.id)
                    val badge = HeroGuideData.badgeOf(def.id)
                    CharacterCard(
                        def = def,
                        isLockedSecret = isLockedSecret,
                        isSelected = isSelected,
                        isP2 = isP2,
                        isFavorite = isFav,
                        badge = badge,
                        modifier = Modifier
                            .width(114.dp)
                            .fillMaxHeight(),
                        onClick = {
                            if (isLockedSecret) {
                                lockedHintDef = def
                            } else {
                                onSelectP1(def.id)
                            }
                        }
                    )
                }
            }

            // Bottom Detail Strip + Skin Picker + Next Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ShadowSurface.copy(alpha = 0.94f))
                    .border(1.dp, selectedDef.primaryColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Text(
                        text = "${selectedDef.name} — ${selectedDef.spiritName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = selectedDef.glowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${selectedDef.roleSummary} • Ulti: ${selectedDef.ultimateName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedDef.passiveName.isNotEmpty()) {
                        Text(
                            text = "Pasif [${selectedDef.passiveName}]: ${selectedDef.passiveDesc}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCoin,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Skin:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        charSkins.forEach { skin ->
                            val unlocked = profile.unlockedSkinIds.contains(skin.id) || skin.isDefault
                            val equipped = skin.id == activeSkinId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (equipped) skin.auraColor.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.4f))
                                    .border(1.dp, if (equipped) Color.White else skin.auraColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable(enabled = unlocked) { onSelectSkin(selectedDef.id, skin.id) }
                                    .alpha(if (unlocked) 1f else 0.5f)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(skin.auraColor))
                                Spacer(Modifier.width(4.dp))
                                Text(skin.name.substringAfter(" "), style = MaterialTheme.typography.labelSmall, color = TextWhite, maxLines = 1)
                                if (!unlocked) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = TextMuted, modifier = Modifier.size(10.dp))
                                }
                            }
                        }
                    }
                }

                if (mode == GameMode.TWO_PLAYER) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, Color(0xFFFF7B29), RoundedCornerShape(10.dp))
                            .clickable {
                                val list = GameData.playableCharacters.filter {
                                    !it.isSecret || profile.unlockedSecretChars.contains(it.id)
                                }
                                val nextIdx = (list.indexOfFirst { it.id == p2SelectedChar } + 1) % list.size
                                onSelectP2(list[nextIdx].id)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("P2: ${p2SelectedChar.displayName}", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFA552))
                        Text("Ketuk ganti", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }

                // Info Hero + Favorite buttons for selected hero
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    val isFav = profile.favoriteChars.contains(selectedDef.id)
                    IconButton(
                        onClick = { onToggleFavorite(selectedDef.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, if (isFav) GoldCoin else Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .testTag("btn_char_select_favorite")
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Favorit",
                            tint = if (isFav) GoldCoin else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0E7490).copy(alpha = 0.35f))
                            .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(10.dp))
                            .clickable { infoHeroId = selectedDef.id }
                            .padding(horizontal = 10.dp)
                            .testTag("btn_char_select_info")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Info Hero", tint = Color(0xFF7DD3FC), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Info", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7DD3FC))
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(50.dp)
                        .width(142.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                        .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onNextToArena)
                        .testTag("btn_next_arena")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (mode == GameMode.STORY) "PILIH BAB" else "PILIH ARENA",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                            color = TextWhite
                        )
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextWhite, modifier = Modifier.size(20.dp))
                    }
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

        lockedHintDef?.let { secret ->
            val hint = when (secret.id) {
                CharacterId.BAYANGAN_EZA -> "Kalahkan Bayangan Eza di Mode Cerita Bab 9 (atau gunakan kode rahasia di Pengaturan)."
                CharacterId.KEPALA_SEKOLAH_IBLIS -> "Tamatkan Mode Cerita Bab 10 atau kalahkan Boss Rush (atau gunakan kode rahasia di Pengaturan)."
                else -> "Selesaikan tantangan khusus untuk membuka karakter ini."
            }
            AlertDialog(
                onDismissRequest = { lockedHintDef = null },
                containerColor = ShadowSurface,
                title = { Text("Karakter Rahasia", color = GoldCoin, fontWeight = FontWeight.Bold) },
                text = { Text(hint, color = TextWhite) },
                confirmButton = {
                    Button(onClick = { lockedHintDef = null }) {
                        Text("Mengerti")
                    }
                }
            )
        }
    }
}

@Composable
private fun CharacterCard(
    def: CharacterDef,
    isLockedSecret: Boolean,
    isSelected: Boolean,
    isP2: Boolean,
    isFavorite: Boolean = false,
    badge: HeroBadge? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor = when {
        isLockedSecret -> Color.Gray.copy(alpha = 0.5f)
        isSelected -> def.glowColor
        isP2 -> Color(0xFFFF7B29)
        else -> def.primaryColor.copy(alpha = 0.35f)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isLockedSecret -> Color(0xFF07090F)
                    isSelected -> def.primaryColor.copy(alpha = 0.25f)
                    else -> ShadowSurface.copy(alpha = 0.88f)
                }
            )
            .border(if (isSelected) 3.dp else 1.5.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("char_${def.id.name.lowercase()}")
    ) {
        if (isLockedSecret) {
            Column(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
                ) {
                    Text("?", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                }
                Spacer(Modifier.height(8.dp))
                Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = GoldCoin, modifier = Modifier.size(16.dp))
                Text("RAHASIA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMuted)
            }
        } else {
            CharacterPortraitBadge(
                characterId = def.id,
                borderColor = if (isSelected) def.glowColor else def.primaryColor,
                auraColor = def.primaryColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .size(76.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )
            if (def.isSecret) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF9333EA))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text("RAHASIA", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = TextWhite)
                }
            } else if (badge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (badge == HeroBadge.BARU) Color(0xFF16A34A) else Color(0xFFF59E0B))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                        .testTag("badge_${def.id.name.lowercase()}")
                ) {
                    Text(badge.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = Color.Black)
                }
            }
            if (isSelected || isP2 || isFavorite) {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isFavorite) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Favorit",
                            tint = GoldCoin,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (isSelected || isP2) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) def.primaryColor else Color(0xFFFF7B29))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(if (isSelected) "P1" else "P2", style = MaterialTheme.typography.labelSmall, color = TextWhite)
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = def.name.uppercase(),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 15.sp),
                    color = if (isSelected) def.glowColor else TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "HP ${def.maxHp}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ArenaSelectScreen(
    profile: PlayerProfile,
    onSelectArena: (ArenaId) -> Unit,
    onStartBattle: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val selectedArena = GameData.getArena(profile.selectedArena)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF07090F), Color(0xFF171B26), ShadowDeep))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("btn_back_char")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Text("PILIH ARENA", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
                }
                Text("Level Akun: ${profile.level}", style = MaterialTheme.typography.labelLarge, color = EzaPurpleBright)
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(GameData.arenas) { arena ->
                    val unlocked = profile.level >= arena.unlockLevel
                    val selected = profile.selectedArena == arena.id
                    Box(
                        modifier = Modifier
                            .width(210.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ShadowSurface)
                            .border(
                                width = if (selected) 3.dp else 1.5.dp,
                                color = if (selected) EzaMagentaRift else if (unlocked) EzaPurple.copy(alpha = 0.6f) else Color.Gray.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = unlocked) { onSelectArena(arena.id) }
                            .alpha(if (unlocked) 1f else 0.55f)
                            .testTag("arena_${arena.id.name.lowercase()}")
                    ) {
                        Image(
                            painter = painterResource(id = arena.backdropRes),
                            contentDescription = arena.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))
                                )
                        )
                        if (!unlocked) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.78f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = GoldCoin, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Lv. ${arena.unlockLevel}", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Text(arena.name.uppercase(), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp), color = if (selected) GoldCoin else TextWhite)
                            Text(arena.subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextMuted, maxLines = 2)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Terpilih: ${selectedArena.name} — ${selectedArena.subtitle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = EzaPurpleBright,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(52.dp)
                        .width(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                        .border(1.dp, Color.White, RoundedCornerShape(14.dp))
                        .clickable(onClick = onStartBattle)
                        .testTag("btn_start_fight")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextWhite, modifier = Modifier.size(26.dp))
                        Text("BERTARUNG!", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp), color = TextWhite)
                    }
                }
            }
        }
    }
}
