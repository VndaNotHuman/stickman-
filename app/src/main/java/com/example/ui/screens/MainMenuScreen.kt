package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.PlayerProfile
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

private data class MenuCardSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val isNew: Boolean = false,
    val isLocked: Boolean = false,
    val onClick: () -> Unit
)

/**
 * BAGIAN 16: Clean, spacious Main Menu with Top Stats Bar, wide Daily Missions Banner,
 * and 3-section scrollable 2-column equal card grid (BERTARUNG, LAINNYA, KARAKTER).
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
    val dailyDone = profile.dailyMissionTypes.count { type ->
        (profile.dailyProgress[type] ?: 0) >= type.target
    }
    val dailyUnclaimed = profile.dailyMissionTypes.count { type ->
        (profile.dailyProgress[type] ?: 0) >= type.target && !profile.dailyClaimed.contains(type)
    }

    val battleCards = listOf(
        MenuCardSpec("MODE CERITA", "10 Bab & Dialog", Icons.AutoMirrored.Filled.MenuBook, Color(0xFFFF3B6B), "btn_story_mode", onClick = onOpenStory),
        MenuCardSpec("TURNAMEN", "8 Peserta • 15.000 Koin", Icons.Default.EmojiEvents, GoldCoin, "btn_tournament", onClick = onOpenTournament),
        MenuCardSpec("2 LAWAN 2", "Duo + Perintah AI", Icons.Default.Groups, SintaCyan, "btn_duo_2v2", isNew = true, onClick = onOpenDuo),
        MenuCardSpec("SURVIVAL", "Gelombang 50 Monster", Icons.Default.AllInclusive, Color(0xFF4ADE80), "btn_survival", isNew = true, onClick = onOpenSurvival),
        MenuCardSpec("BOSS RUSH", "8 Bos Beruntun", Icons.Default.Whatshot, BossCrimson, "btn_boss_rush", isNew = true, onClick = onOpenBossRush),
        MenuCardSpec("VS BOT", "Latih Kombo & Naik Lv", Icons.Default.PlayArrow, EzaPurpleBright, "btn_play_bot", onClick = { onStartFlow(GameMode.VS_BOT) }),
        MenuCardSpec("2 PEMAIN", "1 HP Berdua", Icons.Default.SportsKabaddi, Color(0xFF38BDF8), "btn_two_player", onClick = { onStartFlow(GameMode.TWO_PLAYER) })
    )

    val otherCards = listOf(
        MenuCardSpec("AI VS AI", "Tonton Pertarungan", Icons.Default.SmartToy, SintaCyan, "btn_ai_vs_ai", isNew = true, onClick = onOpenAiVsAi),
        MenuCardSpec("LATIHAN", "HP ∞ & Pengukur DPS", Icons.Default.FitnessCenter, Color(0xFF5EFF8A), "btn_training", isNew = true, onClick = onOpenTraining),
        MenuCardSpec("MONSTERPEDIA", "${profile.discoveredMonsterIds.size}/50 Monster", Icons.Default.Pets, Color(0xFFC084FC), "btn_monsterpedia", isNew = true, onClick = onOpenMonsterpedia),
        MenuCardSpec("REPLAY", "5 Rekaman Terakhir", Icons.Default.Replay, Color(0xFF60A5FA), "btn_replays", isNew = true, onClick = onOpenReplays),
        MenuCardSpec("PERINGKAT", "Rekor Pribadi Terbaik", Icons.Default.Leaderboard, GoldCoin, "btn_leaderboard", isNew = true, onClick = onOpenLeaderboard),
        MenuCardSpec("REDEEM KODE", "Klaim Koin Gratis", Icons.Default.MonetizationOn, GoldCoin, "btn_open_redeem", onClick = onOpenRedeem)
    )

    val characterCards = listOf(
        MenuCardSpec("PILIH KARAKTER", "13 Hero + 2 Rahasia", Icons.Default.SportsKabaddi, EzaMagentaRift, "btn_char_select", onClick = { onStartFlow(GameMode.VS_BOT) }),
        MenuCardSpec("UPGRADE", "Stat Level 1–20", Icons.Default.Upgrade, Color(0xFF5EFF8A), "btn_upgrade", onClick = onOpenUpgrade),
        MenuCardSpec("KOLEKSI SKIN", "Beli & Pakai Permanen", Icons.Default.Collections, EzaPurpleBright, "btn_skin_collection", onClick = onOpenCollection),
        MenuCardSpec("GACHA SKIN", "300 Koin / Putaran", Icons.Default.AutoAwesome, GoldCoin, "btn_gacha", onClick = onOpenGacha)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF06020F), Color(0xFF14082E), Color(0xFF080316))))
    ) {
        // Subtle hero backdrop on right
        Image(
            painter = painterResource(id = R.drawable.hero_spirits_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.65f)
                .align(Alignment.CenterEnd)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ShadowDeep.copy(alpha = 0.96f),
                            ShadowDeep.copy(alpha = 0.86f),
                            ShadowDeep.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar: Logo compact + Stats + Gear Icon top-right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_stickman_roh),
                        contentDescription = "Stickman Roh: Berlutut!",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(42.dp).width(120.dp)
                    )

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
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ShadowSurface.copy(alpha = 0.9f))
                        .border(1.5.dp, EzaPurple.copy(alpha = 0.8f), CircleShape)
                        .testTag("btn_settings")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = TextWhite, modifier = Modifier.size(22.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            // Scrollable content: Wide Misi Harian Banner + 3 Sections (2-col grid, 16dp spacing)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // Wide Misi Harian Banner above grid
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF2B1055), Color(0xFF5B187F))))
                            .border(2.dp, if (dailyUnclaimed > 0) GoldCoin else EzaPurpleBright, RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenDailyMissions)
                            .padding(horizontal = 16.dp)
                            .testTag("btn_daily_missions")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = "Misi Harian", tint = GoldCoin, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("MISI HARIAN & MINGGUAN", style = MaterialTheme.typography.titleMedium, color = TextWhite, fontWeight = FontWeight.Black)
                                    if (dailyUnclaimed > 0) {
                                        Box(
                                            Modifier.clip(RoundedCornerShape(50)).background(BossCrimson).padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text("KLAIM!", fontSize = 9.sp, fontWeight = FontWeight.Black, color = TextWhite)
                                        }
                                    }
                                }
                                Text(
                                    text = "Selesai hari ini: $dailyDone/3 • Mingguan: ${profile.weeklyProgress}/15",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                    color = Color(0xFFE9D5FF)
                                )
                            }
                        }
                        Text("BUKA ▸", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                    }
                }

                // Section 1: BERTARUNG
                item {
                    MenuSection("BERTARUNG", EzaMagentaRift, battleCards)
                }

                // Section 2: LAINNYA
                item {
                    MenuSection("LAINNYA", SintaCyan, otherCards)
                }

                // Section 3: KARAKTER
                item {
                    MenuSection("KARAKTER", GoldCoin, characterCards)
                }
            }
        }
    }
}

@Composable
private fun MenuSection(
    header: String,
    accent: Color,
    cards: List<MenuCardSpec>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(4.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(accent))
            Text(header, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp), color = accent)
        }
        val rows = cards.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                pair.forEach { spec ->
                    MenuGridCard(spec = spec, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MenuGridCard(
    spec: MenuCardSpec,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ShadowSurface.copy(alpha = 0.92f))
            .border(1.5.dp, spec.accent.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .clickable(onClick = spec.onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag(spec.tag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(spec.accent.copy(alpha = 0.18f))
            ) {
                Icon(
                    imageVector = if (spec.isLocked) Icons.Default.Lock else spec.icon,
                    contentDescription = spec.title,
                    tint = if (spec.isLocked) TextMuted else spec.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Black),
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (spec.isNew) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BossCrimson)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text("BARU", fontSize = 8.sp, fontWeight = FontWeight.Black, color = TextWhite)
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
        .background(ShadowSurface.copy(alpha = 0.9f))
        .border(1.5.dp, accent, RoundedCornerShape(50))
        .padding(horizontal = 10.dp, vertical = 5.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = if (tag != null) baseMod.testTag(tag) else baseMod
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = accent)
        if (progress != null) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.width(38.dp).height(5.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.6f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift))))
            }
        }
    }
}
