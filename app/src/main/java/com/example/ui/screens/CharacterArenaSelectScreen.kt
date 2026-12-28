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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArenaId
import com.example.game.BotDifficulty
import com.example.game.CharacterDef
import com.example.game.CharacterId
import com.example.game.GameData
import com.example.game.GameMode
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
    onNextToArena: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val selectedDef = GameData.getCharacter(profile.selectedCharacter)
    val charSkins = GameData.getSkinsForCharacter(selectedDef.id)
    val activeSkinId = profile.selectedSkins[selectedDef.id] ?: GameData.getDefaultSkin(selectedDef.id).id

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0A0518), Color(0xFF1A0A35), ShadowDeep))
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_menu")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when (mode) {
                            GameMode.STORY -> "MODE CERITA: PILIH KARAKTER"
                            GameMode.TOURNAMENT -> "TURNAMEN: PILIH PETARUNG"
                            GameMode.TWO_PLAYER -> "2 PEMAIN: PILIH PETARUNG"
                            GameMode.VS_BOT -> "PILIH KARAKTER"
                        },
                        style = MaterialTheme.typography.headlineLarge,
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
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) EzaPurple else ShadowSurface)
                                    .border(1.5.dp, if (selected) Color.White else EzaPurple.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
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

            // 13 Characters horizontal scroll list
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(GameData.playableCharacters, key = { it.id.name }) { def ->
                    val isSelected = def.id == profile.selectedCharacter
                    val isP2 = mode == GameMode.TWO_PLAYER && def.id == p2SelectedChar
                    CharacterCard(
                        def = def,
                        isSelected = isSelected,
                        isP2 = isP2,
                        modifier = Modifier
                            .width(108.dp)
                            .fillMaxHeight(),
                        onClick = { onSelectP1(def.id) }
                    )
                }
            }

            // Bottom Detail Strip + Skin Picker + Next Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ShadowSurface.copy(alpha = 0.94f))
                    .border(1.5.dp, selectedDef.primaryColor, RoundedCornerShape(14.dp))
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
                    Spacer(Modifier.height(4.dp))
                    // Skin selector pills
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Skin:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        charSkins.forEach { skin ->
                            val unlocked = profile.unlockedSkinIds.contains(skin.id)
                            val equipped = skin.id == activeSkinId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (equipped) skin.auraColor.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.4f))
                                    .border(1.dp, if (equipped) Color.White else skin.auraColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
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

                // In 2P mode allow quick cycling P2 character right beside the Start button
                if (mode == GameMode.TWO_PLAYER) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, Color(0xFFFF7B29), RoundedCornerShape(10.dp))
                            .clickable {
                                val list = GameData.playableCharacters
                                val nextIdx = (list.indexOfFirst { it.id == p2SelectedChar } + 1) % list.size
                                onSelectP2(list[nextIdx].id)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("P2: ${p2SelectedChar.displayName}", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFA552))
                        Text("Ketuk ganti", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(50.dp)
                        .width(142.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                        .border(2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onNextToArena)
                        .testTag("btn_next_arena")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (mode == GameMode.STORY) "PILIH LEVEL" else "PILIH ARENA",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                            color = TextWhite
                        )
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextWhite, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterCard(
    def: CharacterDef,
    isSelected: Boolean,
    isP2: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor = when {
        isSelected -> def.glowColor
        isP2 -> Color(0xFFFF7B29)
        else -> def.primaryColor.copy(alpha = 0.35f)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) def.primaryColor.copy(alpha = 0.25f) else ShadowSurface.copy(alpha = 0.88f))
            .border(if (isSelected) 3.dp else 1.5.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("char_${def.id.name.lowercase()}")
    ) {
        CharacterPortraitBadge(
            characterId = def.id,
            borderColor = if (isSelected) def.glowColor else def.primaryColor,
            auraColor = def.primaryColor,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .size(78.dp)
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
        if (def.isCollab) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFF6D00))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text("COLLAB", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = TextWhite)
            }
        }
        if (isSelected || isP2) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) def.primaryColor else Color(0xFFFF7B29))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(if (isSelected) "P1" else "P2", style = MaterialTheme.typography.labelSmall, color = TextWhite)
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text = def.name.uppercase(),
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 18.sp),
                color = if (isSelected) def.glowColor else TextWhite,
                maxLines = 1
            )
            Text(
                text = "HP ${def.maxHp} • x${def.damageMultiplier}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted,
                maxLines = 1
            )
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
                Brush.verticalGradient(listOf(Color(0xFF0A0518), Color(0xFF1A0A35), ShadowDeep))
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_char")) {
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
                                    .clip(RoundedCornerShape(8.dp))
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
                        .border(2.dp, Color.White, RoundedCornerShape(14.dp))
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
