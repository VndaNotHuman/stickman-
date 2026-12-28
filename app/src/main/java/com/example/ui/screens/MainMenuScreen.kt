package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.PlayerProfile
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

private data class OtherModeSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

/**
 * FIX 4: Clean fighting-game lobby redesign using Biru Malam / Ungu Aura Roh / Kuning Utama palette
 * and bundled Permanent Marker chalk font.
 * - Left: Equipped hero standing LARGE with floating spirit & purple aura (tap hero to change!).
 * - Right: 3 BIG buttons only (STORY, LAWAN BOT, MODE LAIN).
 * - MODE LAIN modal groups all 10 remaining modes cleanly without deleting any mode.
 * - Top bar: Level, Coins, Trophies, Settings.
 * - Bottom small bar: Upgrade, Skin, Misi, Monsterpedia, Replay.
 */
@Composable
fun MainMenuScreen(
    profile: PlayerProfile,
    onStartFlow: (GameMode) -> Unit,
    onOpenStory: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onOpenTournament: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenGacha: () -> Unit,
    onOpenRedeem: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiVsAi: () -> Unit,
    onOpenSurvival: () -> Unit,
    onOpenBossRush: () -> Unit,
    onOpenDuo: () -> Unit,
    onOpenTraining: () -> Unit,
    onOpenMonsterpedia: () -> Unit,
    onOpenReplays: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenDailyMissions: () -> Unit
) {
    var showModeLain by remember { mutableStateOf(false) }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(33L)
            animTime += 0.033f
        }
    }

    val heroDef = GameData.getCharacter(profile.selectedCharacter)
    val heroSkinId = profile.selectedSkins[heroDef.id] ?: GameData.getDefaultSkin(heroDef.id).id
    val heroSkin = GameData.getSkin(heroSkinId, heroDef.id)
    val heroUpg = profile.upgrades[heroDef.id]
    val dailyUnclaimed = profile.dailyMissionTypes.count { type ->
        (profile.dailyProgress[type] ?: 0) >= type.target && !profile.dailyClaimed.contains(type)
    }

    val previewFighter = remember(heroDef, heroSkin, heroUpg) {
        FighterState(
            slot = 0,
            team = 0,
            characterId = heroDef.id,
            skinId = heroSkin.id,
            skinRarity = heroSkin.rarity,
            auraTier = heroUpg?.auraTier ?: 0,
            auraColor = heroSkin.auraColor,
            scarfColor = heroSkin.scarfColor,
            eyeColor = heroSkin.eyeColor,
            x = 500f,
            y = 0f,
            facing = 1,
            hp = heroDef.maxHp.toFloat(),
            maxHp = heroDef.maxHp.toFloat(),
            energy = 85f,
            action = FighterAction.IDLE
        )
    }

    val otherModes = listOf(
        OtherModeSpec("Turnamen", "8 Peserta • 15.000 Koin", Icons.Default.EmojiEvents, GoldCoin, "btn_tournament") { showModeLain = false; onOpenTournament() },
        OtherModeSpec("2 Lawan 2 Duo AI", "Auto AI + Fusion Duo!", Icons.Default.Groups, SintaCyan, "btn_duo_2v2") { showModeLain = false; onOpenDuo() },
        OtherModeSpec("Survival", "Gelombang 50 Monster", Icons.Default.AllInclusive, Color(0xFF4ADE80), "btn_survival") { showModeLain = false; onOpenSurvival() },
        OtherModeSpec("Boss Rush", "8 Bos Beruntun", Icons.Default.Whatshot, BossCrimson, "btn_boss_rush") { showModeLain = false; onOpenBossRush() },
        OtherModeSpec("AI VS AI", "Tonton Pertarungan", Icons.Default.SmartToy, Color(0xFF60A5FA), "btn_ai_vs_ai") { showModeLain = false; onOpenAiVsAi() },
        OtherModeSpec("Latihan", "HP ∞ & Pengukur DPS", Icons.Default.FitnessCenter, Color(0xFF5EFF8A), "btn_training") { showModeLain = false; onOpenTraining() },
        OtherModeSpec("2 Pemain", "1 HP Berdua", Icons.Default.SportsKabaddi, Color(0xFF38BDF8), "btn_two_player") { showModeLain = false; onStartFlow(GameMode.TWO_PLAYER) },
        OtherModeSpec("Gacha Skin", "300 Koin / Putaran", Icons.Default.AutoAwesome, EzaPurpleBright, "btn_gacha") { showModeLain = false; onOpenGacha() },
        OtherModeSpec("Papan Peringkat", "Rekor Terbaikmu", Icons.Default.Leaderboard, GoldCoin, "btn_leaderboard") { showModeLain = false; onOpenLeaderboard() },
        OtherModeSpec("Redeem Kode", "Klaim Koin Gratis", Icons.Default.MonetizationOn, Color(0xFFFDE047), "btn_open_redeem") { showModeLain = false; onOpenRedeem() }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A0F29), Color(0xFF131B42), Color(0xFF21114A), Color(0xFF0A0F29))
                )
            )
    ) {
        // Subtle ambient purple spirit glow behind left hero stage
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(heroSkin.auraColor.copy(alpha = 0.28f), EzaPurple.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.28f, size.height * 0.56f),
                    radius = size.height * 0.65f
                ),
                radius = size.height * 0.65f,
                center = Offset(size.width * 0.28f, size.height * 0.56f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // === TOP BAR: Chalk Title + Level, Coins, Trophies, Settings ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STICKMAN ROH: BERLUTUT!",
                    fontFamily = ChalkFontFamily,
                    fontSize = 20.sp,
                    color = GoldCoin,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatPill(
                        text = "LV.${profile.level}",
                        accent = EzaPurpleBright,
                        progress = (profile.xp.toFloat() / GameData.XP_PER_LEVEL).coerceIn(0f, 1f)
                    )
                    StatPill(
                        text = "${profile.coins}",
                        icon = Icons.Default.MonetizationOn,
                        accent = GoldCoin
                    )
                    StatPill(
                        text = "${profile.trophies}",
                        icon = Icons.Default.EmojiEvents,
                        accent = Color(0xFFFFD166),
                        tag = "badge_trophies"
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ShadowSurface.copy(alpha = 0.92f))
                            .border(1.5.dp, EzaPurpleBright, CircleShape)
                            .testTag("btn_settings")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = TextWhite, modifier = Modifier.size(21.dp))
                    }
                }
            }

            // === CENTER: Left Equipped Hero Showcase | Right 3 Big Primary Buttons ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT: Large interactive hero standing with floating spirit (tap to swap character!)
                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onStartFlow(GameMode.VS_BOT) }
                        .testTag("btn_char_select")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val groundY = size.height * 0.84f
                        val scaleX = size.width / 1000f
                        val scaleY = size.height / 320f
                        drawSegmentedFighter(
                            f = previewFighter,
                            scaleX = scaleX,
                            groundY = groundY,
                            scaleY = scaleY,
                            animTime = animTime,
                            ox = 0f,
                            oy = 0f,
                            forcedKneelByEza = false
                        )
                    }
                    // Hero name pill bottom-center
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ShadowSurface.copy(alpha = 0.88f))
                            .border(1.5.dp, heroSkin.auraColor, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${heroDef.name.uppercase()} • ${heroDef.spiritName}",
                            color = TextWhite,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                        Text("GANTI ▸", color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }

                Spacer(Modifier.width(16.dp))

                // RIGHT: 3 BIG BOLD BUTTONS ONLY (Story, Lawan Bot, Mode Lain!)
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .padding(end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BigMenuButton(
                        title = "STORY",
                        subtitle = "10 Bab & Dialog Seru",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        bg = Brush.horizontalGradient(listOf(Color(0xFF6D28D9), Color(0xFF9333EA))),
                        contentColor = TextWhite,
                        borderColor = EzaPurpleBright,
                        tag = "btn_story_mode",
                        onClick = onOpenStory
                    )
                    BigMenuButton(
                        title = "LAWAN BOT",
                        subtitle = "1 vs 1 • Pilih Hero & Arena",
                        icon = Icons.Default.PlayArrow,
                        bg = Brush.horizontalGradient(listOf(Color(0xFF0369A1), Color(0xFF0284C7))),
                        contentColor = TextWhite,
                        borderColor = SintaCyan,
                        tag = "btn_play_bot",
                        onClick = { onStartFlow(GameMode.VS_BOT) }
                    )
                    BigMenuButton(
                        title = "MODE LAIN",
                        subtitle = "Turnamen, 2v2 Fusion, Survival, Boss Rush...",
                        icon = Icons.Default.Apps,
                        bg = Brush.horizontalGradient(listOf(GoldCoin, Color(0xFFF59E0B))),
                        contentColor = Color(0xFF0A0F29),
                        borderColor = Color.White,
                        tag = "btn_mode_lain",
                        onClick = { showModeLain = true }
                    )
                }
            }

            // === BOTTOM COMPACT BAR: Upgrade, Skin, Misi, Monsterpedia, Replay ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BottomNavButton("Upgrade", Icons.Default.Upgrade, Color(0xFF4ADE80), "btn_upgrade", Modifier.weight(1f), onClick = onOpenUpgrade)
                BottomNavButton("Skin", Icons.Default.Collections, EzaPurpleBright, "btn_skin_collection", Modifier.weight(1f), onClick = onOpenCollection)
                BottomNavButton(
                    label = "Misi",
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    accent = GoldCoin,
                    tag = "btn_daily_missions",
                    modifier = Modifier.weight(1f),
                    badge = if (dailyUnclaimed > 0) "!" else null,
                    onClick = onOpenDailyMissions
                )
                BottomNavButton("Monster", Icons.Default.Pets, Color(0xFFC084FC), "btn_monsterpedia", Modifier.weight(1f), onClick = onOpenMonsterpedia)
                BottomNavButton("Replay", Icons.Default.Replay, SintaCyan, "btn_replays", Modifier.weight(1f), onClick = onOpenReplays)
            }
        }

        // === MODE LAIN MODAL (ALL 10+ MODES INTACT) ===
        if (showModeLain) {
            Dialog(
                onDismissRequest = { showModeLain = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .fillMaxHeight(0.88f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF131B42), Color(0xFF0A0F29))))
                        .border(2.dp, GoldCoin, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MODE LAIN (SEMUA MODE)",
                                fontFamily = ChalkFontFamily,
                                fontSize = 20.sp,
                                color = GoldCoin
                            )
                            IconButton(
                                onClick = { showModeLain = false },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(ShadowSurface)
                                    .testTag("btn_close_mode_lain")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = TextWhite)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            otherModes.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { spec ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(62.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(ShadowSurface)
                                                .border(1.5.dp, spec.accent.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                                                .clickable(onClick = spec.onClick)
                                                .padding(horizontal = 12.dp)
                                                .testTag(spec.tag)
                                        ) {
                                            Icon(spec.icon, contentDescription = spec.title, tint = spec.accent, modifier = Modifier.size(24.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(spec.title, color = TextWhite, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(spec.subtitle, color = TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigMenuButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    bg: Brush,
    contentColor: Color,
    borderColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(2.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = title, tint = contentColor, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = ChalkFontFamily,
                fontSize = 21.sp,
                color = contentColor,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = contentColor.copy(alpha = 0.86f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BottomNavButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ShadowSurface.copy(alpha = 0.92f))
            .border(1.5.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        if (badge != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(BossCrimson)
            ) {
                Text(badge, color = TextWhite, fontSize = 9.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun StatPill(
    text: String,
    accent: Color,
    icon: ImageVector? = null,
    progress: Float? = null,
    tag: String? = null
) {
    val baseMod = Modifier
        .clip(RoundedCornerShape(50))
        .background(ShadowSurface.copy(alpha = 0.92f))
        .border(1.5.dp, accent, RoundedCornerShape(50))
        .padding(horizontal = 9.dp, vertical = 5.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = if (tag != null) baseMod.testTag(tag) else baseMod
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = accent)
        if (progress != null) {
            Spacer(Modifier.width(5.dp))
            Box(Modifier.width(30.dp).height(5.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.6f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(Brush.horizontalGradient(listOf(EzaPurple, EzaPurpleBright))))
            }
        }
    }
}
