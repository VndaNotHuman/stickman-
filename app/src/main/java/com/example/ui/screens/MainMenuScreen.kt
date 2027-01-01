package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import com.example.game.CharacterId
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
    onOpenArcade: () -> Unit,
    onSelectHero: (CharacterId) -> Unit = {}
) {
    var showModeLain by remember { mutableStateOf(false) }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(33L)
            animTime += 0.033f
        }
    }

    // Daftar hero di menu. Yang terkunci boleh dilihat, tapi tidak bisa dipilih untuk main.
    val heroes = GameData.playableCharacters
    var browseId by remember(profile.selectedCharacter) { mutableStateOf(profile.selectedCharacter) }
    val heroIndex = heroes.indexOfFirst { it.id == browseId }.coerceAtLeast(0)
    val heroDef = GameData.getCharacter(browseId)
    val locked = heroDef.isSecret && browseId !in profile.unlockedSecretChars
    fun move(step: Int) {
        if (heroes.isEmpty()) return
        val next = heroes[(heroIndex + step + heroes.size) % heroes.size]
        browseId = next.id
        if (!next.isSecret || next.id in profile.unlockedSecretChars) onSelectHero(next.id)
    }
    val background = remember {
        object {}.javaClass.classLoader?.getResourceAsStream("sprites/menu_bg.png")
            ?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }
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

    Box(Modifier.fillMaxSize().background(VoidBlack)) {
        if (background != null) {
            Image(background, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.None)
        }
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp, 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip("Lv ${profile.level}  ${profile.xp}/${GameData.XP_PER_LEVEL} XP", Icons.Default.Upgrade,
                    EzaPurpleBright, progress = (profile.xp.toFloat() / GameData.XP_PER_LEVEL).coerceIn(0f, 1f))
                Spacer(Modifier.weight(1f))
                StatChip("${profile.coins}", Icons.Default.MonetizationOn, GoldCoin)
                StatChip("${profile.trophies}", Icons.Default.EmojiEvents, GoldCoin, tag = "badge_trophies")
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(ShadowSurface).testTag("btn_settings")
                ) {
                    Icon(Icons.Default.Settings, "Pengaturan", tint = TextWhite, modifier = Modifier.size(22.dp))
                }
            }

            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1.1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        Text("STICKMAN", fontFamily = ChalkFontFamily, fontSize = 30.sp, color = Color(0xFFE5E7EB))
                        Text("ROH:", fontFamily = ChalkFontFamily, fontSize = 30.sp, color = Color(0xFFFF7A1A))
                    }
                    Text("BERLUTUT", fontFamily = ChalkFontFamily, fontSize = 16.sp, color = Color(0xFFD8B4FE))
                    Box(
                        Modifier.fillMaxWidth().weight(1f)
                            .pointerInput(browseId) {
                                var drag = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { drag = 0f },
                                    onDragEnd = { if (drag > 60f) move(-1) else if (drag < -60f) move(1) }
                                ) { _, amount -> drag += amount }
                            }
                            .clickable(enabled = !locked) { onStartFlow(GameMode.VS_BOT) }
                            .testTag("btn_char_select")
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawOval(heroSkin.auraColor.copy(alpha = 0.3f),
                                topLeft = Offset(size.width * 0.2f, size.height * 0.80f),
                                size = Size(size.width * 0.6f, size.height * 0.14f))
                            if (locked) drawContext.canvas.saveLayer(
                                Rect(Offset.Zero, size),
                                Paint().apply { colorFilter = ColorFilter.tint(Color(0xFF0B0614), BlendMode.SrcIn) }
                            )
                            drawSegmentedFighter(
                                f = previewFighter, scaleX = size.width / 1000f, groundY = size.height * 0.87f,
                                scaleY = size.height / 215f, animTime = animTime, ox = 0f, oy = 0f, forcedKneelByEza = false
                            )
                            if (locked) drawContext.canvas.restore()
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { move(-1) }, modifier = Modifier.testTag("btn_hero_prev")) {
                            Icon(Icons.Default.ChevronLeft, "Hero sebelumnya", tint = TextWhite, modifier = Modifier.size(34.dp))
                        }
                        Column(Modifier.width(190.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(heroDef.name.uppercase(), color = heroSkin.auraColor, fontWeight = FontWeight.Bold,
                                fontSize = 16.sp, maxLines = 1)
                            Text(
                                if (locked) "Terkunci: buka lewat hero rahasia / Redeem Kode" else "Elemen ${heroDef.element}",
                                color = TextWhite, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { move(1) }, modifier = Modifier.testTag("btn_hero_next")) {
                            Icon(Icons.Default.ChevronRight, "Hero berikutnya", tint = TextWhite, modifier = Modifier.size(34.dp))
                        }
                    }
                    // Titik posisi
                    Canvas(Modifier.fillMaxWidth(0.8f).height(5.dp)) {
                        val gap = size.width / heroes.size.coerceAtLeast(1)
                        for (i in heroes.indices) {
                            drawCircle(if (i == heroIndex) heroSkin.auraColor else Color(0x66FFFFFF),
                                radius = if (i == heroIndex) size.height / 2 else size.height / 3.5f,
                                center = Offset(gap * (i + 0.5f), size.height / 2))
                        }
                    }
                }

                Column(
                    Modifier.weight(0.9f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    MenuCard("Lawan Bot", "Mode Cepat vs AI", Icons.Default.PlayArrow, GoldCoin,
                        "btn_play_bot", Modifier.height(82.dp), primary = true) { onStartFlow(GameMode.VS_BOT) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MenuCard("Story", "Petualangan", Icons.AutoMirrored.Filled.MenuBook, EzaPurpleBright,
                            "btn_story_mode", Modifier.weight(1f), onClick = onOpenStory)
                        MenuCard("Mode Lain", "Arena • Latihan", Icons.Default.Apps, SintaCyan,
                            "btn_mode_lain", Modifier.weight(1f)) { showModeLain = true }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xE61A0B2E))
                    .border(1.dp, Color(0xFF7C3AED), RoundedCornerShape(16.dp))
            ) {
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
        modifier = modifier.fillMaxWidth().then(Modifier.heightIn(min = 66.dp)).clip(shape)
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
        modifier = modifier.height(58.dp).clickable(onClick = onClick).testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box {
            Icon(icon, null, tint = Color(0xFFD8B4FE), modifier = Modifier.size(30.dp))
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
