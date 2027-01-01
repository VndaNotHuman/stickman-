package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BattleSnapshot
import com.example.game.BotDifficulty
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.ReplayFighterFrame
import com.example.game.ReplayMemoryCache
import com.example.game.ReplayRecord
import com.example.game.RoundPhase
import com.example.ui.components.ArenaCanvas
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.delay

/**
 * Full-fidelity Replay System (last 5 replays rendered using the REAL ArenaCanvas!).
 * Plays exact recorded BattleSnapshot frames when available in memory, and reconstructs
 * full-sprite arena snapshots from JSON metadata for persisted replays across restarts.
 */
@Composable
fun ReplayScreen(
    replays: List<ReplayRecord>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var activeReplay by remember { mutableStateOf<ReplayRecord?>(null) }

    if (activeReplay != null) {
        ReplayPlayerView(activeReplay!!) { activeReplay = null }
        return
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF131B42), ShadowDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("btn_replay_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                }
                Text(
                    "REPLAY PERTARUNGAN (5 TERAKHIR)",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp),
                    color = GoldCoin
                )
            }

            if (replays.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada replay tersimpan. Mainkan pertarungan dulu!", color = TextMuted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(replays, key = { it.id }) { rep ->
                        val hasFullCache = ReplayMemoryCache.get(rep.id) != null
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ShadowSurface)
                                .border(1.5.dp, if (hasFullCache) GoldCoin else EzaPurple, RoundedCornerShape(14.dp))
                                .clickable { activeReplay = rep }
                                .padding(14.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(rep.title, color = TextWhite, fontWeight = FontWeight.Black, fontSize = 15.sp)
                                Text(
                                    "Pemenang: ${rep.winnerName} • ${rep.durationSec}dtk • ${rep.date}" +
                                        (if (rep.is2v2) " • 2v2" else "") +
                                        (if (hasFullCache) " • FULL FX" else ""),
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PlayCircle, contentDescription = "Putar", tint = GoldCoin)
                                Spacer(Modifier.width(4.dp))
                                Text("TONTON", color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun reconstructFighter(
    slot: Int,
    team: Int,
    ff: ReplayFighterFrame,
    fallbackChar: com.example.game.CharacterId,
    fallbackMonster: String?,
    animTime: Float
): FighterState {
    val cid = ff.charId
    val def = GameData.getCharacter(cid)
    return FighterState(
        slot = slot,
        team = team,
        characterId = if (ff.displayName.isNotEmpty() || ff.skinId.isNotEmpty()) cid else fallbackChar,
        monsterId = ff.monsterId ?: fallbackMonster,
        displayNameOverride = ff.displayName.ifBlank { null },
        skinId = ff.skinId.ifBlank { GameData.getDefaultSkin(cid).id },
        auraColor = Color(ff.auraHex.toULong() shl 32),
        scarfColor = Color(ff.scarfHex.toULong() shl 32),
        eyeColor = Color(ff.eyeHex.toULong() shl 32),
        x = ff.x,
        y = ff.y,
        facing = ff.facing,
        hp = ff.hp,
        maxHp = ff.maxHp.coerceAtLeast(1f),
        energy = ff.energy,
        action = ff.action,
        skillSlotActive = ff.skillSlotActive,
        skillPhase = ff.skillPhase,
        isBlocking = ff.isBlocking,
        isKneeling = ff.isKneeling,
        isDead = ff.isDead,
        hitFlashTimer = if (ff.hitFlash) 0.12f else 0f,
        walkPhase = animTime * 10f,
        isFusion = ff.isFusion,
        fusionPartnerChar = ff.fusionPartner,
        kuramaModeTimer = if (ff.kuramaActive) 2f else 0f,
        susanooTimer = if (ff.susanooActive) 2f else 0f
    )
}

@Composable
private fun ReplayPlayerView(replay: ReplayRecord, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    var speed by remember { mutableFloatStateOf(1f) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }

    val cachedSnapshots = remember(replay.id) { ReplayMemoryCache.get(replay.id) }
    val maxT = remember(replay, cachedSnapshots) {
        cachedSnapshots?.lastOrNull()?.elapsedMatchTime
            ?: replay.frames.lastOrNull()?.t
            ?: 1f
    }

    val currentSnapshot: BattleSnapshot? = remember(elapsed, replay, cachedSnapshots, animTime) {
        if (!cachedSnapshots.isNullOrEmpty()) {
            cachedSnapshots.lastOrNull { it.elapsedMatchTime <= elapsed } ?: cachedSnapshots.first()
        } else {
            val f = replay.frames.lastOrNull { it.t <= elapsed } ?: replay.frames.firstOrNull()
                ?: return@remember null
            val p1 = reconstructFighter(0, 0, f.p1, replay.p1Char, replay.p1MonsterId, animTime)
            val p2 = reconstructFighter(1, 1, f.p2, replay.p2Char, replay.p2MonsterId, animTime)
            val p3 = f.p3?.let { reconstructFighter(2, 0, it, replay.p3Char ?: replay.p1Char, null, animTime) }
            val p4 = f.p4?.let { reconstructFighter(3, 1, it, replay.p4Char ?: replay.p2Char, null, animTime) }
            BattleSnapshot(
                mode = if (replay.is2v2) GameMode.DUO_2V2 else GameMode.VS_BOT,
                arenaId = replay.arenaId,
                difficulty = BotDifficulty.MEDIUM,
                p1 = p1,
                p2 = p2,
                p3 = p3,
                p4 = p4,
                roundPhase = RoundPhase.FIGHT,
                bannerText = f.banner,
                ultimateOverlayTimer = if (f.isUltMoment) 0.8f else 0f,
                ultimateOverlayDuration = 1.2f,
                ultimateCasterSlot = f.ultCasterSlot,
                ultimateCasterChar = f.ultCasterChar,
                ultimateTitle = f.ultTitle,
                elapsedMatchTime = f.t
            )
        }
    }

    LaunchedEffect(speed, replay) {
        while (elapsed < maxT) {
            delay(33L)
            val ultSlow = if ((currentSnapshot?.ultimateOverlayTimer ?: 0f) > 0f) 0.45f else 1f
            elapsed = (elapsed + 0.033f * speed * ultSlow).coerceAtMost(maxT)
            animTime += 0.033f * speed
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0A0F29))) {
        // REAL ArenaCanvas rendering real backdrop, sprites, effects, summons, puppets & fusion!
        if (currentSnapshot != null) {
            ArenaCanvas(
                snapshot = currentSnapshot,
                animTime = animTime,
                modifier = Modifier.fillMaxSize()
            )

            // Replay HUD bars (2 fighters or 4 fighters in 2v2!)
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ReplayHpBar(
                        label = currentSnapshot.p1.displayNameOverride ?: GameData.getCharacter(currentSnapshot.p1.characterId).name,
                        hp = currentSnapshot.p1.hp,
                        maxHp = currentSnapshot.p1.maxHp,
                        color = SintaCyan,
                        alignRight = false
                    )
                    currentSnapshot.p3?.let { p3 ->
                        if (!p3.isDead) {
                            ReplayHpBar(
                                label = p3.displayNameOverride ?: GameData.getCharacter(p3.characterId).name,
                                hp = p3.hp,
                                maxHp = p3.maxHp,
                                color = Color(0xFF60A5FA),
                                alignRight = false
                            )
                        }
                    }
                }
                Spacer(Modifier.width(18.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("REPLAY", color = GoldCoin, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                    ReplayHpBar(
                        label = currentSnapshot.p2.displayNameOverride ?: GameData.getCharacter(currentSnapshot.p2.characterId).name,
                        hp = currentSnapshot.p2.hp,
                        maxHp = currentSnapshot.p2.maxHp,
                        color = BossCrimson,
                        alignRight = true
                    )
                    currentSnapshot.p4?.let { p4 ->
                        if (!p4.isDead) {
                            ReplayHpBar(
                                label = p4.displayNameOverride ?: GameData.getCharacter(p4.characterId).name,
                                hp = p4.hp,
                                maxHp = p4.maxHp,
                                color = Color(0xFFFB7185),
                                alignRight = true
                            )
                        }
                    }
                }
            }

            if (currentSnapshot.bannerText.isNotEmpty()) {
                Text(
                    currentSnapshot.bannerText,
                    color = GoldCoin,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Bottom controls (0.5x / 1x / 2x / 4x + TUTUP)
        Row(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.55f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.5f, 1f, 2f, 4f).forEach { sp ->
                    val act = speed == sp
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (act) EzaPurple else ShadowSurface)
                            .border(1.5.dp, if (act) GoldCoin else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .clickable { speed = sp }
                            .padding(horizontal = 12.dp)
                    ) {
                        Text("${sp}x", color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text("${elapsed.toInt()}s / ${maxT.toInt()}s", color = GoldCoin, fontWeight = FontWeight.Bold)
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = BossCrimson),
                modifier = Modifier.height(48.dp).testTag("btn_close_replay")
            ) {
                Text("TUTUP", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReplayHpBar(
    label: String,
    hp: Float,
    maxHp: Float,
    color: Color,
    alignRight: Boolean
) {
    Column(horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start) {
        Text(
            "$label ${hp.toInt()}/${maxHp.toInt()}",
            color = TextWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.65f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth((hp / maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f))
                    .height(8.dp)
                    .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(color, RoundedCornerShape(4.dp))
            )
        }
    }
}
