package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArenaId
import com.example.game.BattleEngine
import com.example.game.BattleInput
import com.example.game.BattleSnapshot
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.MatchResult
import com.example.game.RoundPhase
import com.example.game.SoundEffectsManager
import com.example.game.StatUpgrade
import com.example.ui.components.ActionCluster1P
import com.example.ui.components.AnalogJoystick
import com.example.ui.components.ArenaCanvas
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.components.SplitControls2P
import com.example.ui.theme.EnergyCyan
import com.example.ui.theme.EnergyCyanBright
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.HpRedDark
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextWhite

@Composable
fun BattleScreen(
    mode: GameMode,
    storyStageNumber: Int = 0,
    arenaId: ArenaId,
    difficulty: BotDifficulty,
    p1CharId: CharacterId,
    p1SkinId: String,
    p1Upgrade: StatUpgrade = StatUpgrade(),
    p2CharId: CharacterId,
    p2SkinId: String,
    p2Upgrade: StatUpgrade = StatUpgrade(),
    sfx: SoundEffectsManager,
    onMatchFinished: (BattleSnapshot) -> MatchResult,
    onNextStoryStage: (() -> Unit)? = null,
    onExitToMenu: () -> Unit
) {
    val engine = remember(mode, storyStageNumber, arenaId, difficulty, p1CharId, p1SkinId, p1Upgrade, p2CharId, p2SkinId, p2Upgrade) {
        BattleEngine(
            mode = mode,
            arenaId = arenaId,
            difficulty = difficulty,
            p1CharId = p1CharId,
            p1SkinId = p1SkinId,
            p1Upgrade = p1Upgrade,
            p2CharId = p2CharId,
            p2SkinId = p2SkinId,
            p2Upgrade = p2Upgrade,
            storyStageNumber = storyStageNumber,
            sfx = sfx
        )
    }

    var snapshot by remember { mutableStateOf(engine.getSnapshot()) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var matchResult by remember { mutableStateOf<MatchResult?>(null) }

    // Mutable input queues (sampled each 60Hz frame so rapid taps never get dropped)
    val p1MoveRef = remember { floatArrayOf(0f) }
    val p1CrouchRef = remember { booleanArrayOf(false) }
    val p1BlockRef = remember { booleanArrayOf(false) }
    val p1JumpQueue = remember { booleanArrayOf(false) }
    val p1DashQueue = remember { intArrayOf(0) }
    val p1PunchQueue = remember { booleanArrayOf(false) }
    val p1KickQueue = remember { booleanArrayOf(false) }
    val p1Skill1Queue = remember { booleanArrayOf(false) }
    val p1Skill2Queue = remember { booleanArrayOf(false) }
    val p1Skill3Queue = remember { booleanArrayOf(false) }
    val p1UltQueue = remember { booleanArrayOf(false) }

    val p2MoveRef = remember { floatArrayOf(0f) }
    val p2BlockRef = remember { booleanArrayOf(false) }
    val p2JumpQueue = remember { booleanArrayOf(false) }
    val p2PunchQueue = remember { booleanArrayOf(false) }
    val p2KickQueue = remember { booleanArrayOf(false) }
    val p2UltQueue = remember { booleanArrayOf(false) }

    BackHandler {
        if (matchResult != null) {
            onExitToMenu()
        } else {
            engine.togglePause()
            snapshot = engine.getSnapshot()
        }
    }

    // 60 FPS fixed-timestep game loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        var accumulator = 0f
        val fixedDt = 1f / 60f
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val rawDt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos
                animTime += rawDt
                accumulator += rawDt

                while (accumulator >= fixedDt) {
                    val p1In = BattleInput(
                        moveX = p1MoveRef[0],
                        jumpPressed = p1JumpQueue[0],
                        crouchHeld = p1CrouchRef[0],
                        dashDir = p1DashQueue[0],
                        punchPressed = p1PunchQueue[0],
                        kickPressed = p1KickQueue[0],
                        blockHeld = p1BlockRef[0],
                        skill1Pressed = p1Skill1Queue[0],
                        skill2Pressed = p1Skill2Queue[0],
                        skill3Pressed = p1Skill3Queue[0],
                        ultimatePressed = p1UltQueue[0]
                    )
                    p1JumpQueue[0] = false
                    p1DashQueue[0] = 0
                    p1PunchQueue[0] = false
                    p1KickQueue[0] = false
                    p1Skill1Queue[0] = false
                    p1Skill2Queue[0] = false
                    p1Skill3Queue[0] = false
                    p1UltQueue[0] = false

                    val p2In = if (mode == GameMode.TWO_PLAYER) {
                        BattleInput(
                            moveX = p2MoveRef[0],
                            jumpPressed = p2JumpQueue[0],
                            blockHeld = p2BlockRef[0],
                            punchPressed = p2PunchQueue[0],
                            kickPressed = p2KickQueue[0],
                            ultimatePressed = p2UltQueue[0]
                        ).also {
                            p2JumpQueue[0] = false
                            p2PunchQueue[0] = false
                            p2KickQueue[0] = false
                            p2UltQueue[0] = false
                        }
                    } else null

                    val next = engine.step(fixedDt, p1In, p2In)
                    snapshot = next
                    if (next.roundPhase == RoundPhase.MATCH_END && matchResult == null) {
                        matchResult = onMatchFinished(next)
                    }
                    accumulator -= fixedDt
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ShadowDeep)) {
        // 1. Live Arena & Fighters Canvas
        ArenaCanvas(
            snapshot = snapshot,
            animTime = animTime,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top HUD (HP, Energi, Round Wins, Timer, Pause)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FighterHudBar(fighter = snapshot.p1, alignRight = false, modifier = Modifier.weight(1f))

                // Center Timer & Pause
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ShadowSurface.copy(alpha = 0.92f))
                            .border(2.dp, EzaPurpleBright, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${snapshot.roundTimer.toInt().coerceAtLeast(0)}",
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                            color = if (snapshot.roundTimer <= 10f) HpRed else GoldCoin
                        )
                    }
                    Text(
                        text = when {
                            snapshot.p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS -> "FASE ${snapshot.p2.bossPhase}"
                            mode == GameMode.TOURNAMENT -> "TURNAMEN"
                            mode == GameMode.STORY -> "LV.$storyStageNumber"
                            else -> "R${snapshot.roundNumber}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (snapshot.p2.bossPhase == 3) Color(0xFFFF6D3A) else TextWhite
                    )
                }

                FighterHudBar(fighter = snapshot.p2, alignRight = true, modifier = Modifier.weight(1f))

                IconButton(
                    onClick = {
                        engine.togglePause()
                        snapshot = engine.getSnapshot()
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ShadowSurface.copy(alpha = 0.82f))
                        .border(1.5.dp, EzaPurpleBright.copy(alpha = 0.7f), CircleShape)
                        .testTag("btn_pause")
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Jeda", tint = TextWhite, modifier = Modifier.size(22.dp))
                }
            }

            // Combo counters
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 12.dp, end = 52.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (snapshot.p1.comboCount >= 2) {
                    ComboBadge(combo = snapshot.p1.comboCount, color = snapshot.p1.auraColor)
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (snapshot.p2.comboCount >= 2) {
                    ComboBadge(combo = snapshot.p2.comboCount, color = snapshot.p2.auraColor)
                }
            }
        }

        // 3. Dramatic Announcer Banner (RONDE 1, MULAI!, KO!, BERLUTUT!)
        AnimatedVisibility(
            visible = snapshot.bannerText.isNotEmpty() && matchResult == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val isBerlutut = snapshot.bannerText == "BERLUTUT!"
            Text(
                text = snapshot.bannerText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (isBerlutut) 68.sp else 54.sp,
                    letterSpacing = 2.5.sp
                ),
                color = if (isBerlutut) EzaMagentaRift else if (snapshot.bannerText == "KO!") GoldCoin else TextWhite,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = if (isBerlutut) 0.55f else 0.42f))
                    .padding(horizontal = 24.dp, vertical = 6.dp)
            )
        }

        // 4. Touch Controls (Bottom layer)
        if (!snapshot.isPaused && matchResult == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                if (mode == GameMode.TWO_PLAYER) {
                    SplitControls2P(
                        p1EnergyReady = snapshot.p1.energy >= 100f,
                        p2EnergyReady = snapshot.p2.energy >= 100f,
                        onP1Move = { p1MoveRef[0] = it },
                        onP1Jump = { p1JumpQueue[0] = true },
                        onP1Punch = { p1PunchQueue[0] = true },
                        onP1Kick = { p1KickQueue[0] = true },
                        onP1Block = { p1BlockRef[0] = it },
                        onP1Ult = { p1UltQueue[0] = true },
                        onP2Move = { p2MoveRef[0] = it },
                        onP2Jump = { p2JumpQueue[0] = true },
                        onP2Punch = { p2PunchQueue[0] = true },
                        onP2Kick = { p2KickQueue[0] = true },
                        onP2Block = { p2BlockRef[0] = it },
                        onP2Ult = { p2UltQueue[0] = true }
                    )
                } else {
                    AnalogJoystick(
                        onMoveChange = { mx, jump, crouch ->
                            p1MoveRef[0] = mx
                            if (jump) p1JumpQueue[0] = true
                            p1CrouchRef[0] = crouch
                        },
                        onDash = { dir -> p1DashQueue[0] = dir },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 18.dp, bottom = 12.dp)
                    )

                    val p1Skills = remember(p1CharId) { GameData.getCharacter(p1CharId).skills }
                    ActionCluster1P(
                        energyReady = snapshot.p1.energy >= 100f,
                        ultimateColor = snapshot.p1.auraColor,
                        skills = p1Skills,
                        s1Cooldown = snapshot.p1.skill1Cooldown,
                        s2Cooldown = snapshot.p1.skill2Cooldown,
                        s3Cooldown = snapshot.p1.skill3Cooldown,
                        onSkill1 = { p1Skill1Queue[0] = true },
                        onSkill2 = { p1Skill2Queue[0] = true },
                        onSkill3 = { p1Skill3Queue[0] = true },
                        onPunch = { p1PunchQueue[0] = true },
                        onKick = { p1KickQueue[0] = true },
                        onBlockChange = { p1BlockRef[0] = it },
                        onUltimate = { p1UltQueue[0] = true },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 10.dp)
                    )
                }
            }
        }

        // 5. Pause Overlay
        if (snapshot.isPaused && matchResult == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .width(280.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ShadowSurface)
                        .border(2.dp, EzaPurpleBright, RoundedCornerShape(18.dp))
                        .padding(20.dp)
                ) {
                    Text("JEDA", style = MaterialTheme.typography.displayMedium, color = EzaPurpleBright)
                    PauseButton("LANJUT", Icons.Default.PlayArrow, EzaPurple, "btn_resume") {
                        engine.setPaused(false)
                        snapshot = engine.getSnapshot()
                    }
                    PauseButton("ULANGI", Icons.Default.Refresh, GoldCoin, "btn_restart_match") {
                        engine.restartMatch()
                        snapshot = engine.getSnapshot()
                    }
                    PauseButton("KELUAR KE MENU", Icons.Default.Home, HpRed, "btn_quit_battle") {
                        onExitToMenu()
                    }
                }
            }
        }

        // 6. Match Result Overlay (MENANG / KALAH)
        matchResult?.let { result ->
            MatchResultOverlay(
                result = result,
                onPlayAgain = {
                    matchResult = null
                    engine.restartMatch()
                    snapshot = engine.getSnapshot()
                },
                onNextStage = if (result.hasNextStoryStage || (mode == GameMode.TOURNAMENT && onNextStoryStage != null)) {
                    {
                        matchResult = null
                        onNextStoryStage?.invoke()
                    }
                } else null,
                onBackToMenu = onExitToMenu
            )
        }
    }
}

@Composable
private fun FighterHudBar(
    fighter: FighterState,
    alignRight: Boolean,
    modifier: Modifier = Modifier
) {
    val def = GameData.getCharacter(fighter.characterId)
    val hpRatio = (fighter.hp / fighter.maxHp).coerceIn(0f, 1f)
    val energyRatio = (fighter.energy / 100f).coerceIn(0f, 1f)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!alignRight) {
            AvatarDot(fighter.characterId, def.isPlayable, def.portraitRes, fighter.auraColor)
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!alignRight) {
                    Text(def.name.uppercase(), style = MaterialTheme.typography.labelLarge, color = TextWhite)
                    RoundDots(wins = fighter.roundWins, accent = fighter.auraColor)
                } else {
                    RoundDots(wins = fighter.roundWins, accent = fighter.auraColor)
                    Text(def.name.uppercase(), style = MaterialTheme.typography.labelLarge, color = TextWhite)
                }
            }
            Spacer(Modifier.height(2.dp))
            // HP Bar with exact remaining HP numbers (e.g., 850/1000)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(hpRatio)
                        .background(Brush.horizontalGradient(listOf(HpRedDark, HpRed)))
                )
                Text(
                    text = "${fighter.hp.toInt().coerceAtLeast(0)}/${fighter.maxHp.toInt()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = TextWhite,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Spacer(Modifier.height(3.dp))
            // Energy Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(1.dp, if (energyRatio >= 1f) EzaMagentaRift else EnergyCyan.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(energyRatio)
                        .background(
                            Brush.horizontalGradient(
                                if (energyRatio >= 1f) listOf(EzaPurple, EzaMagentaRift) else listOf(EnergyCyan, EnergyCyanBright)
                            )
                        )
                )
            }
        }
        if (alignRight) {
            AvatarDot(fighter.characterId, def.isPlayable, def.portraitRes, fighter.auraColor)
        }
    }
}

@Composable
private fun AvatarDot(characterId: CharacterId, isPlayable: Boolean, resId: Int, borderColor: Color) {
    if (isPlayable) {
        CharacterPortraitBadge(
            characterId = characterId,
            borderColor = borderColor,
            auraColor = borderColor,
            modifier = Modifier.size(42.dp)
        )
    } else {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .border(2.dp, borderColor, CircleShape)
        )
    }
}

@Composable
private fun RoundDots(wins: Int, accent: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(2) { idx ->
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (idx < wins) GoldCoin else Color.Black.copy(alpha = 0.5f))
                    .border(1.dp, accent, CircleShape)
            )
        }
    }
}

@Composable
private fun ComboBadge(combo: Int, color: Color) {
    Text(
        text = "${combo}x COMBO!" + if (combo >= 5) " 🔥" else "",
        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
        color = if (combo >= 5) GoldCoin else color
    )
}

@Composable
private fun PauseButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.25f))
            .border(1.5.dp, accent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = TextWhite, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = TextWhite)
    }
}
