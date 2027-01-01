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
import com.example.ui.theme.GameBodyFontFamily
import com.example.ui.theme.ShadowBorder
import com.example.ui.theme.VoidBlack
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
    onOpenDailyMissions: () -> Unit,
    onOpenChaos: () -> Unit,
    onOpenArcade: () -> Unit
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
        OtherModeSpec("Mode Arcade", "8 Stage • Bos 8000 HP!", Icons.Default.EmojiEvents, Color(0xFFFFB703), "btn_arcade_mode") { showModeLain = false; onOpenArcade() },
        OtherModeSpec("Mode Chaos", "Efek Acak Tiap 15 Detik!", Icons.Default.AutoAwesome, Color(0xFFF43F5E), "btn_chaos_mode") { showModeLain = false; onOpenChaos() },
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

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(ShadowDeep, VoidBlack)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp, 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "STICKMAN ROH: BERLUTUT!", fontFamily = ChalkFontFamily, fontSize = 20.sp, color = GoldCoin,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                )
                StatChip("Lv ${profile.level}", Icons.Default.Upgrade, EzaPurpleBright,
                    progress = (profile.xp.toFloat() / GameData.XP_PER_LEVEL).coerceIn(0f, 1f))
                StatChip("${profile.coins}", Icons.Default.MonetizationOn, GoldCoin)
                StatChip("${profile.trophies}", Icons.Default.EmojiEvents, GoldCoin, tag = "badge_trophies")
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(ShadowSurface).testTag("btn_settings")
                ) {
                    Icon(Icons.Default.Settings, "Pengaturan", tint = TextWhite, modifier = Modifier.size(20.dp))
                }
            }

            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val stage = RoundedCornerShape(18.dp)
                Box(
                    Modifier.weight(1.1f).fillMaxHeight().clip(stage)
                        .background(Brush.verticalGradient(listOf(ShadowSurface, heroSkin.auraColor.copy(alpha = 0.18f))))
                        .border(1.dp, ShadowBorder, stage)
                        .clickable { onStartFlow(GameMode.VS_BOT) }
                        .testTag("btn_char_select")
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawSegmentedFighter(
                            f = previewFighter, scaleX = size.width / 1000f, groundY = size.height * 0.80f,
                            scaleY = size.height / 320f, animTime = animTime, ox = 0f, oy = 0f, forcedKneelByEza = false
                        )
                    }
                    Column(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${heroDef.name.uppercase()} • ${heroDef.spiritName}", color = TextWhite,
                            fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        Text("Ketuk untuk ganti", color = TextMuted, fontSize = 10.sp)
                    }
                }

                Column(
                    Modifier.weight(0.9f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    MenuCard("Lawan Bot", "1 vs 1, pilih hero & arena", Icons.Default.PlayArrow, GoldCoin,
                        "btn_play_bot", primary = true) { onStartFlow(GameMode.VS_BOT) }
                    MenuCard("Story", "10 bab & dialog", Icons.AutoMirrored.Filled.MenuBook, EzaPurpleBright,
                        "btn_story_mode", onClick = onOpenStory)
                    MenuCard("Mode Lain", "Turnamen, 2v2, Survival, dll.", Icons.Default.Apps, SintaCyan,
                        "btn_mode_lain") { showModeLain = true }
                }
            }

            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ShadowSurface)) {
                NavItem("Upgrade", Icons.Default.Upgrade, "btn_upgrade", Modifier.weight(1f), onClick = onOpenUpgrade)
                NavItem("Skin", Icons.Default.Collections, "btn_skin_collection", Modifier.weight(1f), onClick = onOpenCollection)
                NavItem("Misi", Icons.AutoMirrored.Filled.Assignment, "btn_daily_missions", Modifier.weight(1f),
                    badge = dailyUnclaimed > 0, onClick = onOpenDailyMissions)
                NavItem("Monster", Icons.Default.Pets, "btn_monsterpedia", Modifier.weight(1f), onClick = onOpenMonsterpedia)
                NavItem("Replay", Icons.Default.Replay, "btn_replays", Modifier.weight(1f), onClick = onOpenReplays)
            }
        }

        if (showModeLain) {
            Dialog(onDismissRequest = { showModeLain = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Column(
                    Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.88f).clip(RoundedCornerShape(20.dp))
                        .background(ShadowDeep).border(1.dp, ShadowBorder, RoundedCornerShape(20.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Mode Lain", fontFamily = ChalkFontFamily, fontSize = 20.sp, color = GoldCoin, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showModeLain = false }, modifier = Modifier.testTag("btn_close_mode_lain")) {
                            Icon(Icons.Default.Close, "Tutup", tint = TextWhite)
                        }
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        otherModes.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach {
                                    MenuCard(it.title, it.subtitle, it.icon, it.accent, it.tag, Modifier.weight(1f), onClick = it.onClick)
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

@Composable
private fun MenuCard(
    title: String, subtitle: String, icon: ImageVector, accent: Color, tag: String,
    modifier: Modifier = Modifier, primary: Boolean = false, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().height(62.dp).clip(shape)
            .background(if (primary) GoldCoin else ShadowSurface)
            .border(1.dp, if (primary) GoldCoin else ShadowBorder, shape)
            .clickable(onClick = onClick).testTag(tag).padding(horizontal = 14.dp)
    ) {
        Icon(icon, null, tint = if (primary) VoidBlack else accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (primary) VoidBlack else TextWhite, fontFamily = GameBodyFontFamily,
                fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = if (primary) VoidBlack.copy(alpha = 0.75f) else TextMuted,
                fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NavItem(
    label: String, icon: ImageVector, tag: String, modifier: Modifier, badge: Boolean = false, onClick: () -> Unit
) {
    Column(
        modifier = modifier.height(50.dp).clickable(onClick = onClick).testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box {
            Icon(icon, null, tint = TextWhite, modifier = Modifier.size(20.dp))
            if (badge) Box(Modifier.align(Alignment.TopEnd).size(7.dp).clip(CircleShape).background(BossCrimson))
        }
        Text(label, color = TextMuted, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun StatChip(text: String, icon: ImageVector, tint: Color, progress: Float? = null, tag: String = "") {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(ShadowSurface).padding(horizontal = 10.dp, vertical = 6.dp).testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Column {
            Text(text, color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            if (progress != null) Box(Modifier.width(30.dp).height(3.dp).background(ShadowBorder)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(tint))
            }
        }
    }
}
