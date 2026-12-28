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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AllyCommand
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
import com.example.game.StoryDialogLine
import com.example.game.TrainingBehavior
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
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun BattleScreen(
    mode: GameMode,
    storyStageNumber: Int = 0,
    storyTitle: String = "",
    storyPreDialog: List<StoryDialogLine> = emptyList(),
    storyPostDialog: List<StoryDialogLine> = emptyList(),
    arenaId: ArenaId,
    difficulty: BotDifficulty,
    p1CharId: CharacterId,
    p1SkinId: String,
    p1Upgrade: StatUpgrade = StatUpgrade(),
    p1MonsterId: String? = null,
    p2CharId: CharacterId,
    p2SkinId: String,
    p2Upgrade: StatUpgrade = StatUpgrade(),
    p2MonsterId: String? = null,
    p3CharId: CharacterId? = null,
    p3SkinId: String = "",
    p3Upgrade: StatUpgrade = StatUpgrade(),
    p4CharId: CharacterId? = null,
    p4SkinId: String = "",
    p4Upgrade: StatUpgrade = StatUpgrade(),
    initialTrainingBehavior: TrainingBehavior = TrainingBehavior.DIAM,
    sfx: SoundEffectsManager,
    onMatchFinished: (BattleSnapshot, BattleEngine) -> MatchResult,
    onNextStoryStage: (() -> Unit)? = null,
    onChangeChars: (() -> Unit)? = null,
    onWatchReplay: (() -> Unit)? = null,
    onExitToMenu: () -> Unit
) {
    val engine = remember(
        mode, storyStageNumber, arenaId, difficulty,
        p1CharId, p1SkinId, p1Upgrade, p1MonsterId,
        p2CharId, p2SkinId, p2Upgrade, p2MonsterId,
        p3CharId, p3SkinId, p3Upgrade,
        p4CharId, p4SkinId, p4Upgrade,
        initialTrainingBehavior
    ) {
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
            sfx = sfx,
            p1MonsterId = p1MonsterId,
            p2MonsterId = p2MonsterId,
            p3CharId = p3CharId,
            p3SkinId = p3SkinId,
            p3Upgrade = p3Upgrade,
            p4CharId = p4CharId,
            p4SkinId = p4SkinId,
            p4Upgrade = p4Upgrade,
            initialTrainingBehavior = initialTrainingBehavior
        )
    }

    var snapshot by remember(engine) { mutableStateOf(engine.getSnapshot()) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var matchResult by remember(engine) { mutableStateOf<MatchResult?>(null) }
    var showPreDialog by remember(engine, storyPreDialog) { mutableStateOf(storyPreDialog.isNotEmpty()) }
    var showPostDialog by remember(engine) { mutableStateOf(false) }

    val isAiSpectateMode = mode == GameMode.AI_VS_AI || mode == GameMode.DUO_AI_VS_AI
    val isDuoMode = mode == GameMode.DUO_2V2 || mode == GameMode.DUO_AI_VS_AI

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
        when {
            showPreDialog -> showPreDialog = false
            showPostDialog -> {
                showPostDialog = false
            }
            matchResult != null -> onExitToMenu()
            else -> {
                engine.togglePause()
                snapshot = engine.getSnapshot()
            }
        }
    }

    // 60 FPS fixed-timestep game loop
    LaunchedEffect(engine, showPreDialog) {
        if (showPreDialog) return@LaunchedEffect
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
                        val res = onMatchFinished(next, engine)
                        matchResult = res
                        if (res.playerWon && storyPostDialog.isNotEmpty()) {
                            showPostDialog = true
                        }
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

        // 2. Top HUD (HP bars, Timer, Wave/Boss badge, Pause)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Team Blue (Left): P1 (+ P3 in Duo)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FighterHudBar(fighter = snapshot.p1, alignRight = false, compact = isDuoMode, showRoundDots = !isDuoMode && mode != GameMode.SURVIVAL && mode != GameMode.BOSS_RUSH && mode != GameMode.TRAINING)
                    snapshot.p3?.let { ally ->
                        FighterHudBar(fighter = ally, alignRight = false, compact = true, showRoundDots = false)
                    }
                }

                // Center Timer & Mode Badge
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ShadowSurface.copy(alpha = 0.92f))
                            .border(2.dp, if (isAiSpectateMode) SintaCyan else EzaPurpleBright, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when (mode) {
                                GameMode.TRAINING -> "∞"
                                GameMode.SURVIVAL -> "G${snapshot.survivalWave}"
                                else -> "${snapshot.roundTimer.toInt().coerceAtLeast(0)}"
                            },
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp),
                            color = if (snapshot.roundTimer <= 10f && mode != GameMode.TRAINING && mode != GameMode.SURVIVAL) HpRed else GoldCoin
                        )
                    }
                    Text(
                        text = when {
                            mode == GameMode.SURVIVAL -> "KO ${snapshot.survivalKills}"
                            mode == GameMode.BOSS_RUSH -> "BOS ${snapshot.bossRushIndex + 1}/${snapshot.bossRushTotal}"
                            mode == GameMode.TRAINING -> "LATIHAN"
                            isAiSpectateMode -> "AI VS AI"
                            snapshot.p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS -> "FASE ${snapshot.p2.bossPhase}"
                            mode == GameMode.TOURNAMENT -> "TURNAMEN"
                            mode == GameMode.STORY -> "BAB $storyStageNumber"
                            mode == GameMode.DUO_2V2 -> "DUO 2v2"
                            else -> "R${snapshot.roundNumber}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (snapshot.p2.bossPhase == 3) Color(0xFFFF6D3A) else TextWhite
                    )
                }

                // Team Red (Right): P2 (+ P4 in Duo)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FighterHudBar(fighter = snapshot.p2, alignRight = true, compact = isDuoMode, showRoundDots = !isDuoMode && mode != GameMode.SURVIVAL && mode != GameMode.BOSS_RUSH && mode != GameMode.TRAINING)
                    snapshot.p4?.let { enemy2 ->
                        FighterHudBar(fighter = enemy2, alignRight = true, compact = true, showRoundDots = false)
                    }
                }

                IconButton(
                    onClick = {
                        engine.togglePause()
                        snapshot = engine.getSnapshot()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ShadowSurface.copy(alpha = 0.85f))
                        .border(1.5.dp, EzaPurpleBright.copy(alpha = 0.7f), CircleShape)
                        .testTag("btn_pause")
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Jeda", tint = TextWhite, modifier = Modifier.size(22.dp))
                }
            }

            // Combo counters + Training live DPS readout
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 10.dp, end = 52.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (snapshot.p1.comboCount >= 2) {
                    ComboBadge(combo = snapshot.p1.comboCount, color = snapshot.p1.auraColor)
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                if (mode == GameMode.TRAINING) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, SintaCyan.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        TrainingMetric("Pukulan", "${snapshot.trainingLastHitDmg}", GoldCoin)
                        TrainingMetric("Kombo", "${snapshot.p1.totalDamageDealt}", EzaPurpleBright)
                        TrainingMetric("DPS", "${snapshot.trainingDps}", SintaCyan)
                    }
                }

                if (snapshot.p2.comboCount >= 2) {
                    ComboBadge(combo = snapshot.p2.comboCount, color = snapshot.p2.auraColor)
                } else {
                    Spacer(Modifier.width(1.dp))
                }
            }

            // Quick Training Control Buttons (top-left under combo)
            if (mode == GameMode.TRAINING && !snapshot.isPaused && !showPreDialog && matchResult == null) {
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiniHudPill("Reset", Icons.Default.Refresh, SintaCyan, "btn_train_reset") {
                        engine.trainingResetPositions()
                        snapshot = engine.getSnapshot()
                    }
                    MiniHudPill("Ulti Penuh", Icons.Default.Bolt, GoldCoin, "btn_train_ult") {
                        engine.trainingFillUlt()
                        snapshot = engine.getSnapshot()
                    }
                    MiniHudPill("AI: ${snapshot.trainingBehavior.label}", null, EzaPurpleBright, "btn_train_behavior") {
                        val values = TrainingBehavior.entries
                        val next = values[(values.indexOf(snapshot.trainingBehavior) + 1) % values.size]
                        engine.setTrainingBehavior(next)
                        snapshot = engine.getSnapshot()
                    }
                    if (onChangeChars != null) {
                        MiniHudPill("Ganti Musuh", Icons.Default.SwapHoriz, Color(0xFF4ADE80), "btn_train_swap") {
                            onChangeChars()
                        }
                    }
                }
            }
        }

        // 3. Dramatic Announcer Banner
        AnimatedVisibility(
            visible = snapshot.bannerText.isNotEmpty() && matchResult == null && !showPreDialog && !showPostDialog,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val isBerlutut = snapshot.bannerText == "BERLUTUT!"
            Text(
                text = snapshot.bannerText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (isBerlutut) 66.sp else 50.sp,
                    letterSpacing = 2.sp
                ),
                color = if (isBerlutut) EzaMagentaRift else if (snapshot.bannerText == "KO!") GoldCoin else TextWhite,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = if (isBerlutut) 0.55f else 0.42f))
                    .padding(horizontal = 24.dp, vertical = 6.dp)
            )
        }

        // 4. Touch Controls OR AI vs AI / Spectate Control Bar
        if (!snapshot.isPaused && !showPreDialog && !showPostDialog && matchResult == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                if (isAiSpectateMode || snapshot.isSpectating) {
                    // Spectating / AI vs AI Control Bar (no joystick or skills!)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    ) {
                        if (snapshot.isSpectating && !isAiSpectateMode) {
                            Text(
                                "KAMU GUGUR • MENONTON REKAN AI",
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldCoin,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(ShadowSurface.copy(alpha = 0.92f))
                                .border(1.5.dp, SintaCyan.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            listOf(1f, 2f, 4f).forEach { spd ->
                                val active = snapshot.speedMultiplier == spd
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) SintaCyan else Color.Black.copy(alpha = 0.4f))
                                        .border(1.dp, SintaCyan, RoundedCornerShape(10.dp))
                                        .clickable {
                                            engine.setSpeedMultiplier(spd)
                                            snapshot = engine.getSnapshot()
                                        }
                                        .padding(horizontal = 14.dp)
                                        .testTag("btn_speed_${spd.toInt()}x")
                                ) {
                                    Text("${spd.toInt()}x", fontWeight = FontWeight.Black, color = if (active) ShadowDeep else TextWhite)
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EzaPurple.copy(alpha = 0.8f))
                                    .clickable {
                                        engine.togglePause()
                                        snapshot = engine.getSnapshot()
                                    }
                                    .padding(horizontal = 12.dp)
                                    .testTag("btn_ai_pause")
                            ) {
                                Text(if (snapshot.isPaused) "Lanjut" else "Jeda", fontWeight = FontWeight.Bold, color = TextWhite)
                            }
                            if (isAiSpectateMode) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(GoldCoin.copy(alpha = 0.9f))
                                        .clickable {
                                            engine.skipAiMatch()
                                            snapshot = engine.getSnapshot()
                                        }
                                        .padding(horizontal = 12.dp)
                                        .testTag("btn_ai_skip")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.FastForward, contentDescription = "Lewati", tint = ShadowDeep, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Lewati", fontWeight = FontWeight.Black, color = ShadowDeep)
                                    }
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HpRed.copy(alpha = 0.85f))
                                    .clickable(onClick = onExitToMenu)
                                    .padding(horizontal = 12.dp)
                                    .testTag("btn_ai_exit")
                            ) {
                                Text("Keluar", fontWeight = FontWeight.Bold, color = TextWhite)
                            }
                        }
                    }
                } else if (mode == GameMode.TWO_PLAYER) {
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

                    // Duo 2v2: AI command buttons removed (ally AI is fully autonomous!).
                    // Glowing FUSION! button appears when BOTH teammates are alive & energy == 100!
                    if (mode == GameMode.DUO_2V2 && snapshot.canFuseTeam0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(GoldCoin, Color(0xFFF59E0B), EzaPurpleBright)
                                    )
                                )
                                .border(2.5.dp, Color.White, RoundedCornerShape(16.dp))
                                .clickable {
                                    sfx.playElementUlt("SHADOW")
                                    engine.requestFusion(0)
                                    snapshot = engine.getSnapshot()
                                }
                                .padding(horizontal = 24.dp)
                                .testTag("btn_fusion_duo")
                        ) {
                            Text(
                                text = "⚡ FUSION!",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp
                                ),
                                color = Color(0xFF0A0F29)
                            )
                        }
                    }

                    // === Hero Special Controls & Status Badges (8 New Characters) ===
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (mode == GameMode.DUO_2V2 && snapshot.canFuseTeam0) 76.dp else 14.dp)
                    ) {
                        if (snapshot.p1.characterId == CharacterId.KAKASHI && snapshot.p1.copiedSkillCharId != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8))))
                                    .border(2.dp, Color.White, RoundedCornerShape(14.dp))
                                    .clickable {
                                        engine.triggerKakashiCopy(0)
                                        snapshot = engine.getSnapshot()
                                    }
                                    .padding(horizontal = 16.dp)
                                    .testTag("btn_kakashi_copy")
                            ) {
                                Text(
                                    "COPY: ${snapshot.p1.copiedSkillName.uppercase()}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (snapshot.p1.characterId == CharacterId.OBITO) {
                                StatusMiniBadge("KAMUI ${snapshot.p1.obitoKamuiCharges}/3", Color(0xFFEA580C))
                            }
                            if (snapshot.p1.characterId == CharacterId.KAKASHI && snapshot.p1.kakashiUpgradeTimer > 0f) {
                                StatusMiniBadge("★ UPG ${snapshot.p1.kakashiUpgradeTimer.toInt() + 1}s", GoldCoin)
                            }
                            if (snapshot.p1.characterId == CharacterId.DAMAR) {
                                val label = when {
                                    snapshot.p1.damarUltTimer > 0f -> "DUA IBLIS ${snapshot.p1.damarUltTimer.toInt() + 1}s"
                                    snapshot.p1.kodamMode == 0 -> "KODAM: RANGGA"
                                    else -> "KODAM: SINTA"
                                }
                                val col = when {
                                    snapshot.p1.damarUltTimer > 0f -> GoldCoin
                                    snapshot.p1.kodamMode == 0 -> Color(0xFFEF4444)
                                    else -> Color(0xFFE2E8F0)
                                }
                                StatusMiniBadge(label, col)
                            }
                            if (snapshot.p1.characterId == CharacterId.MORVA) {
                                StatusMiniBadge(
                                    if (snapshot.p1.morvaRevived) "DMG +30% • KENA +25%" else "BANGKIT SIAP",
                                    if (snapshot.p1.morvaRevived) Color(0xFFEF4444) else Color(0xFF4ADE80)
                                )
                            }
                            if (snapshot.p1.summonLockTimer > 0f) {
                                StatusMiniBadge("SUMMON KUNCI ${snapshot.p1.summonLockTimer.toInt() + 1}s", Color(0xFFEF4444))
                            }
                            if (snapshot.p2.summonLockTimer > 0f) {
                                StatusMiniBadge("MUSUH KUNCI ${snapshot.p2.summonLockTimer.toInt() + 1}s", GoldCoin)
                            }
                        }
                    }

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

        // 5. Story Pre-Dialog & Post-Dialog Overlays
        if (showPreDialog) {
            StoryDialogOverlay(
                chapterTitle = storyTitle.ifEmpty { "Bab $storyStageNumber" },
                lines = storyPreDialog,
                onFinish = { showPreDialog = false }
            )
        } else if (showPostDialog) {
            StoryDialogOverlay(
                chapterTitle = storyTitle.ifEmpty { "Bab $storyStageNumber" },
                lines = storyPostDialog,
                onFinish = { showPostDialog = false }
            )
        }

        // 6. Pause Overlay
        if (snapshot.isPaused && matchResult == null && !showPreDialog) {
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

        // 7. Match Result Overlay (hidden while post-dialog is playing)
        if (!showPostDialog) {
            matchResult?.let { result ->
                MatchResultOverlay(
                    result = result,
                    onPlayAgain = {
                        matchResult = null
                        showPreDialog = false
                        showPostDialog = false
                        engine.restartMatch()
                        snapshot = engine.getSnapshot()
                    },
                    onNextStage = if (result.hasNextStoryStage || (mode == GameMode.TOURNAMENT && onNextStoryStage != null)) {
                        {
                            matchResult = null
                            onNextStoryStage?.invoke()
                        }
                    } else null,
                    onChangeChars = onChangeChars,
                    onWatchReplay = onWatchReplay,
                    onBackToMenu = onExitToMenu
                )
            }
        }
    }
}

@Composable
private fun TrainingMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Black), color = color)
    }
}

@Composable
private fun MiniHudPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ShadowSurface.copy(alpha = 0.88f))
            .border(1.5.dp, accent, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextWhite)
    }
}

@Composable
private fun FighterHudBar(
    fighter: FighterState,
    alignRight: Boolean,
    compact: Boolean = false,
    showRoundDots: Boolean = true,
    modifier: Modifier = Modifier
) {
    val def = GameData.getCharacter(fighter.characterId)
    val displayName = fighter.displayNameOverride ?: def.name
    val hpRatio = (fighter.hp / fighter.maxHp).coerceIn(0f, 1f)
    val energyRatio = (fighter.energy / 100f).coerceIn(0f, 1f)
    val avatarSize = if (compact) 30.dp else 40.dp
    val barHeight = if (compact) 13.dp else 17.dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!alignRight) {
            AvatarDot(fighter.characterId, def.isPlayable && fighter.monsterId == null, def.portraitRes, fighter.auraColor, avatarSize)
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (!alignRight) {
                    Text(
                        displayName.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = if (compact) 10.sp else 12.sp),
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showRoundDots) RoundDots(wins = fighter.roundWins, accent = fighter.auraColor)
                } else {
                    if (showRoundDots) RoundDots(wins = fighter.roundWins, accent = fighter.auraColor)
                    Text(
                        displayName.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = if (compact) 10.sp else 12.sp),
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(1.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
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
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 8.sp else 10.sp, fontWeight = FontWeight.Bold),
                    color = TextWhite,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            if (!compact) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(7.dp)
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
        }
        if (alignRight) {
            AvatarDot(fighter.characterId, def.isPlayable && fighter.monsterId == null, def.portraitRes, fighter.auraColor, avatarSize)
        }
    }
}

@Composable
private fun AvatarDot(
    characterId: CharacterId,
    isPlayable: Boolean,
    resId: Int,
    borderColor: Color,
    size: androidx.compose.ui.unit.Dp
) {
    if (isPlayable) {
        CharacterPortraitBadge(
            characterId = characterId,
            borderColor = borderColor,
            auraColor = borderColor,
            modifier = Modifier.size(size)
        )
    } else {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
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
        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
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

@Composable
private fun StatusMiniBadge(text: String, accent: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .border(1.2.dp, accent, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = accent,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp
        )
    }
}
