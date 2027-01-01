package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArcadeProgress
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.PlayerProfile
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.components.drawSegmentedFighter
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.ChalkFontFamily
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.delay

@Composable
fun ArcadeSetupScreen(
    profile: PlayerProfile,
    onContinueRun: (ArcadeProgress) -> Unit,
    onStartNewRun: (CharacterId) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val savedRun = profile.arcadeProgress?.takeIf { !it.completed }
    val selectableHeroes = remember(profile.unlockedSecretChars) {
        GameData.playableCharacters.filter { !it.isSecret || profile.unlockedSecretChars.contains(it.id) }
    }
    var selectedHero by remember {
        mutableStateOf(
            if (selectableHeroes.any { it.id == profile.selectedCharacter }) profile.selectedCharacter
            else selectableHeroes.firstOrNull()?.id ?: CharacterId.EZA
        )
    }
    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(33L)
            animTime += 0.033f
        }
    }

    val heroDef = GameData.getCharacter(selectedHero)
    val heroSkinId = profile.selectedSkins[selectedHero] ?: GameData.getDefaultSkin(selectedHero).id
    val heroSkin = GameData.getSkin(heroSkinId, selectedHero)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A0F29), Color(0xFF1A1038), Color(0xFF0C122D))
                )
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ShadowSurface)
                            .border(1.5.dp, EzaPurpleBright, CircleShape)
                            .testTag("btn_arcade_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Column {
                        Text(
                            text = "MODE ARCADE (8 STAGE)",
                            fontFamily = ChalkFontFamily,
                            fontSize = 20.sp,
                            color = GoldCoin
                        )
                        Text(
                            text = "Lawan 8 hero acak • Menang +30% HP • Stage 8 Bos 8000 HP!",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Saved run resume banner if mid-run exists
            if (savedRun != null) {
                val savedHero = GameData.getCharacter(savedRun.heroId)
                val savedOpp = GameData.getCharacter(savedRun.currentOpponent)
                val mins = savedRun.elapsedSeconds / 60
                val secs = savedRun.elapsedSeconds % 60
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF211342))
                        .border(2.dp, GoldCoin, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PROGRES TERSIMPAN • STAGE ${savedRun.stageNumber}/${savedRun.totalStages}",
                            color = GoldCoin,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "${savedHero.name} vs ${savedOpp.name} • Sisa HP ${savedRun.currentHp.toInt()} • Waktu ${"%02d:%02d".format(mins, secs)} • Ulang ${savedRun.retries}x",
                            color = TextWhite,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.horizontalGradient(listOf(EzaPurple, EzaPurpleBright)))
                                .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
                                .clickable { onContinueRun(savedRun) }
                                .padding(horizontal = 14.dp)
                                .testTag("btn_arcade_continue")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Lanjutkan", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ShadowSurface)
                                .border(1.5.dp, BossCrimson, RoundedCornerShape(10.dp))
                                .clickable { onStartNewRun(selectedHero) }
                                .padding(horizontal = 12.dp)
                                .testTag("btn_arcade_restart")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = BossCrimson, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mulai dari Awal", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Main content: Left Hero Preview | Right Hero Grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left preview panel
                Column(
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ShadowSurface.copy(alpha = 0.9f))
                        .border(1.5.dp, heroSkin.auraColor, RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = heroDef.name.uppercase(),
                        fontFamily = ChalkFontFamily,
                        fontSize = 18.sp,
                        color = GoldCoin,
                        maxLines = 1
                    )
                    val previewFighter = remember(heroDef, heroSkin) {
                        FighterState(
                            slot = 0,
                            team = 0,
                            characterId = heroDef.id,
                            skinId = heroSkin.id,
                            skinRarity = heroSkin.rarity,
                            auraColor = heroSkin.auraColor,
                            scarfColor = heroSkin.scarfColor,
                            eyeColor = heroSkin.eyeColor,
                            x = 500f,
                            y = 0f,
                            facing = 1,
                            hp = heroDef.maxHp.toFloat(),
                            maxHp = heroDef.maxHp.toFloat(),
                            energy = 60f,
                            action = FighterAction.IDLE
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(heroSkin.auraColor.copy(alpha = 0.25f), Color.Transparent),
                                    center = Offset(size.width * 0.5f, size.height * 0.6f),
                                    radius = size.minDimension * 0.55f
                                ),
                                radius = size.minDimension * 0.55f,
                                center = Offset(size.width * 0.5f, size.height * 0.6f)
                            )
                            drawSegmentedFighter(
                                f = previewFighter,
                                scaleX = size.width / 1000f,
                                groundY = size.height * 0.88f,
                                scaleY = size.height / 240f,
                                animTime = animTime,
                                ox = 0f,
                                oy = 0f,
                                forcedKneelByEza = false
                            )
                        }
                    }
                    Text(
                        text = "HP ${heroDef.maxHp} • Kesulitan naik tiap 2 stage",
                        color = TextMuted,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(GoldCoin, Color(0xFFF59E0B))))
                            .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                            .clickable { onStartNewRun(selectedHero) }
                            .testTag("btn_arcade_start")
                    ) {
                        Text(
                            text = if (savedRun != null) "ARCADE BARU" else "MULAI ARCADE",
                            color = ShadowDeep,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                }

                // Right hero grid
                Column(
                    modifier = Modifier
                        .weight(0.64f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ShadowSurface.copy(alpha = 0.82f))
                        .border(1.5.dp, SintaCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "PILIH 1 HERO UNTUK 8 STAGE",
                        color = SintaCyan,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 76.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(selectableHeroes, key = { it.id.name }) { hero ->
                            val isSelected = hero.id == selectedHero
                            val skin = GameData.getDefaultSkin(hero.id)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) EzaPurple.copy(alpha = 0.35f) else Color(0xFF0E132B))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) GoldCoin else Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedHero = hero.id }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                    .testTag("arcade_hero_${hero.id.name.lowercase()}")
                            ) {
                                CharacterPortraitBadge(
                                    characterId = hero.id,
                                    borderColor = if (isSelected) GoldCoin else skin.auraColor,
                                    auraColor = skin.auraColor,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = hero.name,
                                    color = if (isSelected) GoldCoin else TextWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArcadeCompleteScreen(
    progress: ArcadeProgress,
    onPlayAgain: () -> Unit,
    onBackToMenu: () -> Unit
) {
    BackHandler(onBack = onBackToMenu)
    val hero = GameData.getCharacter(progress.heroId)
    val mins = progress.elapsedSeconds / 60
    val secs = progress.elapsedSeconds % 60
    val timeText = "%02d:%02d".format(mins, secs)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF2B1252), Color(0xFF0A0F29), ShadowDeep)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .width(500.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ShadowSurface.copy(alpha = 0.94f))
                .border(2.5.dp, GoldCoin, RoundedCornerShape(22.dp))
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = "Tamat Arcade",
                tint = GoldCoin,
                modifier = Modifier.size(46.dp)
            )
            Text(
                text = "TAMAT ARCADE!",
                fontFamily = ChalkFontFamily,
                fontSize = 30.sp,
                color = GoldCoin
            )
            Text(
                text = "Semua 8 Stage termasuk Bos Akhir 8000 HP berhasil dikalahkan!",
                color = TextMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0C122D))
                    .border(1.dp, EzaPurpleBright.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("HERO", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(hero.name, color = EzaPurpleBright, fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TOTAL WAKTU", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(timeText, color = SintaCyan, fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ULANG", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${progress.retries}x", color = GoldCoin, fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(GoldCoin, Color(0xFFF59E0B))))
                        .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                        .clickable(onClick = onPlayAgain)
                        .testTag("btn_arcade_play_again")
                ) {
                    Text("Main Lagi", color = ShadowDeep, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1A1E3D))
                        .border(1.5.dp, EzaPurpleBright, RoundedCornerShape(12.dp))
                        .clickable(onClick = onBackToMenu)
                        .testTag("btn_arcade_menu")
                ) {
                    Text("Kembali ke Menu", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
