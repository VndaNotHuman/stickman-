package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.InputBuffer
import com.example.ui.components.RuneSkillButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import com.example.game.AllyCommand
import com.example.game.ArenaId
import com.example.game.BattleEngine
import com.example.game.BattleInput
import com.example.game.BattleSnapshot
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.CustomUiConfig
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.MatchResult
import com.example.game.RoundPhase
import com.example.game.SoundEffectsManager
import com.example.game.StatUpgrade
import com.example.game.StoryDialogLine
import com.example.game.TrainingBehavior
import com.example.ui.components.ArenaCanvas
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.components.CustomBattleControls1P
import com.example.ui.components.CustomBattleControls2P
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
    onExitToMenu: () -> Unit,
    screenShakeEnabled: Boolean = true,
    customUi: CustomUiConfig = CustomUiConfig(),
    arcadeStage: Int = 0,
    arcadeStartingHp: Float? = null,
    arcadeBoss: Boolean = false,
    onArcadeRetry: (() -> Unit)? = null,
    onArcadeNextStage: (() -> Unit)? = null
) {
    val engine = remember(
        mode, storyStageNumber, arenaId, difficulty,
        p1CharId, p1SkinId, p1Upgrade, p1MonsterId,
        p2CharId, p2SkinId, p2Upgrade, p2MonsterId,
        p3CharId, p3SkinId, p3Upgrade,
        p4CharId, p4SkinId, p4Upgrade,
        initialTrainingBehavior,
        arcadeStage, arcadeStartingHp, arcadeBoss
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
            initialTrainingBehavior = initialTrainingBehavior,
            arcadeStage = arcadeStage,
            arcadeStartingHp = arcadeStartingHp,
            arcadeBoss = arcadeBoss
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
    val p2DashQueue = remember { intArrayOf(0) }
    val p2JumpQueue = remember { booleanArrayOf(false) }
    val p2PunchQueue = remember { booleanArrayOf(false) }
    val p2KickQueue = remember { booleanArrayOf(false) }
    val p2UltQueue = remember { booleanArrayOf(false) }
    val p2Skill1Queue = remember { booleanArrayOf(false) }
    val p2Skill2Queue = remember { booleanArrayOf(false) }
    val p2Skill3Queue = remember { booleanArrayOf(false) }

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

    val p1Buffer = remember(engine) { InputBuffer() }
    val p2Buffer = remember(engine) { InputBuffer() }

    // Tutorial sekali saja, saat pertama masuk Training
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("stickman_roh_prefs", Context.MODE_PRIVATE) }
    var tutorialStep by remember(engine) {
        mutableStateOf(if (mode == GameMode.TRAINING && !prefs.getBoolean("tutorial_done", false)) 0 else -1)
    }
    fun finishTutorial() {
        tutorialStep = -1
        prefs.edit().putBoolean("tutorial_done", true).apply()
    }
    LaunchedEffect(tutorialStep) {
        if (tutorialStep == tutorialSteps.lastIndex) engine.trainingFillUlt()
    }

    // Layar tetap nyala selama bertarung
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Auto-pause saat keluar aplikasi
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(engine, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && matchResult == null && !engine.getSnapshot().isPaused) {
                engine.togglePause()
                snapshot = engine.getSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 60 FPS fixed-timestep game loop
    LaunchedEffect(engine, showPreDialog) {
        if (showPreDialog) return@LaunchedEffect
        var lastNanos = 0L
        var accumulator = 0f
        var koSlow = 0f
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
                    val p1Raw = BattleInput(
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
                    val frozen = snapshot.isPaused || snapshot.ultimateCutInTimer > 0f || engine.isHitstop
                    val p1In = p1Buffer.apply(p1Raw, snapshot.p1, frozen, fixedDt)
                    if (tutorialStep >= 0 && !frozen && tutorialSteps[tutorialStep].done(p1Raw)) {
                        if (tutorialStep == tutorialSteps.lastIndex) finishTutorial() else tutorialStep++
                    }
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
                            dashDir = p2DashQueue[0],
                            blockHeld = p2BlockRef[0],
                            punchPressed = p2PunchQueue[0],
                            kickPressed = p2KickQueue[0],
                            skill1Pressed = p2Skill1Queue[0],
                            skill2Pressed = p2Skill2Queue[0],
                            skill3Pressed = p2Skill3Queue[0],
                            ultimatePressed = p2UltQueue[0]
                        ).also {
                            p2Skill1Queue[0] = false
                            p2Skill2Queue[0] = false
                            p2Skill3Queue[0] = false
                            p2DashQueue[0] = 0
                            p2JumpQueue[0] = false
                            p2PunchQueue[0] = false
                            p2KickQueue[0] = false
                            p2UltQueue[0] = false
                        }
                    } else null

                    val next = engine.step(fixedDt * (if (koSlow > 0f) 0.35f else 1f), p1In, p2In?.let { p2Buffer.apply(it, snapshot.p2, frozen, fixedDt) })
                    koSlow = if (next.roundPhase == RoundPhase.ROUND_END && snapshot.roundPhase != RoundPhase.ROUND_END) 0.6f else (koSlow - fixedDt).coerceAtLeast(0f)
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
            screenShakeEnabled = screenShakeEnabled,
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

                // Center Glowing Crystal Timer with rotating rune circle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val isUrgent = snapshot.roundTimer <= 10f && mode != GameMode.TRAINING && mode != GameMode.SURVIVAL
                    val crystalColor = when {
                        isUrgent -> HpRed
                        isAiSpectateMode -> SintaCyan
                        else -> Color(0xFF7DD3FC)
                    }
                    val timerText = when (mode) {
                        GameMode.TRAINING -> "∞"
                        GameMode.SURVIVAL -> "G${snapshot.survivalWave}"
                        else -> "${snapshot.roundTimer.toInt().coerceAtLeast(0)}"
                    }
                    CrystalTimerBadge(
                        text = timerText,
                        crystalColor = crystalColor,
                        animTime = animTime,
                        isUrgent = isUrgent
                    )
                    Text(
                        text = when {
                            mode == GameMode.SURVIVAL -> "KO ${snapshot.survivalKills}"
                            mode == GameMode.BOSS_RUSH -> "BOS ${snapshot.bossRushIndex + 1}/${snapshot.bossRushTotal}"
                            mode == GameMode.ARCADE && snapshot.p2.isArcadeBoss -> "BOS ${snapshot.arcadeStage}/${snapshot.arcadeTotalStages}"
                            mode == GameMode.ARCADE -> "STAGE ${snapshot.arcadeStage}/${snapshot.arcadeTotalStages}"
                            mode == GameMode.CHAOS -> "CHAOS"
                            mode == GameMode.TRAINING -> "LATIHAN"
                            isAiSpectateMode -> "AI VS AI"
                            snapshot.p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS -> "FASE ${snapshot.p2.bossPhase}"
                            mode == GameMode.TOURNAMENT -> "TURNAMEN"
                            mode == GameMode.STORY -> "BAB $storyStageNumber"
                            mode == GameMode.DUO_2V2 -> "DUO 2v2"
                            else -> "R${snapshot.roundNumber}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = when {
                            snapshot.p2.isArcadeBoss -> GoldCoin
                            mode == GameMode.CHAOS -> Color(0xFFF43F5E)
                            snapshot.p2.bossPhase == 3 -> Color(0xFFFF6D3A)
                            else -> Color(0xFFE9D5FF)
                        }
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
                        .border(1.dp, EzaPurpleBright.copy(alpha = 0.7f), CircleShape)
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

            // Small Dash Ready / Cooldown Indicator (visible in all playable modes)
            if (!isAiSpectateMode && !snapshot.isSpectating && !snapshot.isPaused && !showPreDialog && matchResult == null) {
                Row(
                    modifier = Modifier.padding(top = 4.dp, start = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val p1DashCd = snapshot.p1.dashCooldown
                    val p1DashReady = p1DashCd <= 0.05f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (p1DashReady) SintaCyan.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, if (p1DashReady) SintaCyan else Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("badge_p1_dash")
                    ) {
                        Text(
                            text = if (p1DashReady) "⚡ DASH SIAP" else "DASH ${String.format("%.1f", p1DashCd)}d",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (p1DashReady) SintaCyan else TextMuted
                        )
                    }
                    if (mode == GameMode.CHAOS) {
                        val activeEff = snapshot.chaosEffect
                        val effColor = if (activeEff != null) Color(activeEff.colorHex) else Color(0xFFE879F9)
                        val effText = if (activeEff != null) {
                            "${activeEff.shortLabel} ${ceil(snapshot.chaosEffectTimer).toInt().coerceAtLeast(1)}d"
                        } else {
                            "CHAOS ${ceil(snapshot.chaosNextTimer).toInt().coerceAtLeast(1)}d"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(effColor.copy(alpha = if (activeEff != null) 0.28f else 0.16f))
                                .border(1.2.dp, effColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("badge_chaos_timer")
                        ) {
                            Text(
                                text = effText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = effColor
                            )
                        }
                    }
                    if (mode == GameMode.TWO_PLAYER) {
                        val p2DashCd = snapshot.p2.dashCooldown
                        val p2DashReady = p2DashCd <= 0.05f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (p2DashReady) GoldCoin.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, if (p2DashReady) GoldCoin else Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("badge_p2_dash")
                        ) {
                            Text(
                                text = if (p2DashReady) "P2 DASH SIAP" else "P2 ${String.format("%.1f", p2DashCd)}d",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (p2DashReady) GoldCoin else TextMuted
                            )
                        }
                    }
                }
            }

            // Quick Training Control Buttons + Dash & Air Attack Tips
            if (mode == GameMode.TRAINING && !snapshot.isPaused && !showPreDialog && matchResult == null) {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                Text(
                    text = "Tips: 2x Kiri/Kanan = Dash (CD 1.8d) • Lompat + Pukul/Tendang = Serangan Udara (1x/lompat)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldCoin,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .testTag("training_dash_air_tip")
                )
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
            val isKo = snapshot.bannerText == "K.O." || snapshot.bannerText == "KO!"
            Text(
                text = snapshot.bannerText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = when {
                        isKo -> 78.sp
                        isBerlutut -> 66.sp
                        else -> 50.sp
                    },
                    letterSpacing = if (isKo) 6.sp else 2.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = when {
                    isBerlutut -> EzaMagentaRift
                    isKo -> GoldCoin
                    else -> TextWhite
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = if (isKo) 0.62f else if (isBerlutut) 0.55f else 0.42f))
                    .padding(horizontal = if (isKo) 36.dp else 24.dp, vertical = if (isKo) 10.dp else 6.dp)
            )
        }

        // 3b. Mode Chaos Big Center Effect Announcement Banner
        val chaosEff = snapshot.chaosEffect
        AnimatedVisibility(
            visible = mode == GameMode.CHAOS && snapshot.chaosAnnounceTimer > 0f && chaosEff != null && matchResult == null && !snapshot.isPaused,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            if (chaosEff != null) {
                val effColor = Color(chaosEff.colorHex)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(2.5.dp, effColor, RoundedCornerShape(16.dp))
                        .padding(horizontal = 26.dp, vertical = 12.dp)
                        .testTag("chaos_announce_banner")
                ) {
                    Text(
                        text = "EFEK CHAOS!",
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Black),
                        color = GoldCoin
                    )
                    Text(
                        text = chaosEff.title,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp, fontWeight = FontWeight.Black),
                        color = effColor
                    )
                }
            }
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(ShadowSurface.copy(alpha = 0.92f))
                                .border(1.dp, SintaCyan.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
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
                                        .border(1.dp, SintaCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            engine.setSpeedMultiplier(spd)
                                            snapshot = engine.getSnapshot()
                                        }
                                        .padding(horizontal = 14.dp)
                                        .testTag("btn_speed_${spd.toInt()}x")
                                ) {
                                    Text("${spd.toInt()}x", fontWeight = FontWeight.Bold, color = if (active) ShadowDeep else TextWhite)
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
                                        Text("Lewati", fontWeight = FontWeight.Bold, color = ShadowDeep)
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
                    CustomBattleControls2P(
                        config = customUi,
                        p1EnergyReady = snapshot.p1.energy >= 100f,
                        p2EnergyReady = snapshot.p2.energy >= 100f,
                        onP1Move = { p1MoveRef[0] = it },
                        onP1Dash = { dir -> p1DashQueue[0] = dir },
                        onP1Jump = { p1JumpQueue[0] = true },
                        onP1Punch = { p1PunchQueue[0] = true },
                        onP1Kick = { p1KickQueue[0] = true },
                        onP1Block = { p1BlockRef[0] = it },
                        onP1Ult = { p1UltQueue[0] = true },
                        onP2Move = { p2MoveRef[0] = it },
                        onP2Dash = { dir -> p2DashQueue[0] = dir },
                        onP2Jump = { p2JumpQueue[0] = true },
                        onP2Punch = { p2PunchQueue[0] = true },
                        onP2Kick = { p2KickQueue[0] = true },
                        onP2Block = { p2BlockRef[0] = it },
                        onP2Ult = { p2UltQueue[0] = true }
                    )
                    // Baris skill untuk kedua pemain, di bawah bar HP
                    listOf(
                        Triple(p1CharId, snapshot.p1, listOf(p1Skill1Queue, p1Skill2Queue, p1Skill3Queue)),
                        Triple(p2CharId, snapshot.p2, listOf(p2Skill1Queue, p2Skill2Queue, p2Skill3Queue))
                    ).forEachIndexed { player, (charId, fighter, queues) ->
                        val skills = GameData.getCharacter(charId).skills
                        val cooldowns = listOf(fighter.skill1Cooldown, fighter.skill2Cooldown, fighter.skill3Cooldown)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .align(if (player == 0) Alignment.TopStart else Alignment.TopEnd)
                                .padding(top = 88.dp, start = 10.dp, end = 10.dp)
                        ) {
                            skills.take(3).forEachIndexed { i, skill ->
                                RuneSkillButton(charId, i + 1, skill.name, cooldowns[i], 48.dp, "p${player + 1}_skill_${i + 1}") {
                                    queues[i][0] = true
                                }
                            }
                        }
                    }
                } else {
                    val p1Skills = remember(p1CharId) { GameData.getCharacter(p1CharId).skills }
                    CustomBattleControls1P(
                        config = customUi,
                        energyReady = snapshot.p1.energy >= 100f,
                        ultimateColor = snapshot.p1.auraColor,
                        characterId = p1CharId,
                        skills = p1Skills,
                        s1Cooldown = snapshot.p1.skill1Cooldown,
                        s2Cooldown = snapshot.p1.skill2Cooldown,
                        s3Cooldown = snapshot.p1.skill3Cooldown,
                        onMoveChange = { mx -> p1MoveRef[0] = mx },
                        onDash = { dir -> p1DashQueue[0] = dir },
                        onJump = { p1JumpQueue[0] = true },
                        onBlockChange = { p1BlockRef[0] = it },
                        onPunch = { p1PunchQueue[0] = true },
                        onKick = { p1KickQueue[0] = true },
                        onSkill1 = { p1Skill1Queue[0] = true },
                        onSkill2 = { p1Skill2Queue[0] = true },
                        onSkill3 = { p1Skill3Queue[0] = true },
                        onUltimate = { p1UltQueue[0] = true }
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(GoldCoin, Color(0xFFF59E0B), EzaPurpleBright)
                                    )
                                )
                                .border(1.dp, Color.White, RoundedCornerShape(14.dp))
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
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                ),
                                color = Color(0xFF0E1118)
                            )
                        }
                    }

                    // === Hero Special Controls & Status Badges ===
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (mode == GameMode.DUO_2V2 && snapshot.canFuseTeam0) 76.dp else 14.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                }
            }
        }

        // 4b. Dramatic 0.5s ULTI Freeze Eye-Slice Cut-In Overlay
        if (snapshot.ultimateCutInTimer > 0f && !showPreDialog && matchResult == null) {
            val dur = snapshot.ultimateCutInDuration.coerceAtLeast(0.1f)
            val progress = (1f - snapshot.ultimateCutInTimer / dur).coerceIn(0f, 1f)
            UltimateCutInOverlay(
                casterName = GameData.getCharacter(snapshot.ultimateCasterChar).name,
                ultTitle = snapshot.ultimateTitle.ifEmpty { "JURUS PAMUNGKAS!" },
                ultColor = snapshot.ultimateCasterColor,
                progress = progress
            )
        }

        if (tutorialStep >= 0 && matchResult == null) {
            TutorialOverlay(
                step = tutorialStep,
                onSkip = { finishTutorial() },
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 110.dp)
            )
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(ShadowSurface)
                        .border(1.dp, EzaPurpleBright.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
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
                    onNextStage = if (result.hasNextStoryStage || (mode == GameMode.TOURNAMENT && onNextStoryStage != null && (result.tournamentCanAdvance || result.tournamentFinalWin))) {
                        {
                            matchResult = null
                            onNextStoryStage?.invoke()
                        }
                    } else null,
                    onChangeChars = onChangeChars,
                    onWatchReplay = onWatchReplay,
                    onBackToMenu = onExitToMenu,
                    arcadeStage = if (mode == GameMode.ARCADE) snapshot.arcadeStage else 0,
                    onArcadeRetry = if (mode == GameMode.ARCADE && onArcadeRetry != null) {
                        {
                            matchResult = null
                            onArcadeRetry()
                        }
                    } else null,
                    onArcadeNextStage = if (mode == GameMode.ARCADE && onArcadeNextStage != null) {
                        {
                            matchResult = null
                            onArcadeNextStage()
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun TrainingMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = color)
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
            .border(1.dp, accent, RoundedCornerShape(10.dp))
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
private fun CrystalTimerBadge(
    text: String,
    crystalColor: Color,
    animTime: Float,
    isUrgent: Boolean
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(56.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val pulse = 1f + sin(animTime * (if (isUrgent) 8f else 3.2f)) * (if (isUrgent) 0.08f else 0.045f)
            val outerR = size.minDimension * 0.47f
            // Rotating rune circle around crystal
            rotate(degrees = animTime * 38f, pivot = c) {
                drawCircle(crystalColor.copy(alpha = 0.45f), radius = outerR, center = c, style = Stroke(width = 1.6f))
                for (i in 0 until 8) {
                    val ang = i * (PI.toFloat() * 2f / 8f)
                    val p0 = Offset(c.x + cos(ang) * (outerR - 4f), c.y + sin(ang) * (outerR - 4f))
                    val p1 = Offset(c.x + cos(ang) * (outerR + 2f), c.y + sin(ang) * (outerR + 2f))
                    drawLine(crystalColor.copy(alpha = 0.85f), p0, p1, strokeWidth = 2f, cap = StrokeCap.Round)
                }
            }
            // Glowing diamond crystal body
            val dr = size.minDimension * 0.37f * pulse
            val diamond = Path().apply {
                moveTo(c.x, c.y - dr * 1.12f)
                lineTo(c.x + dr * 0.92f, c.y)
                lineTo(c.x, c.y + dr * 1.12f)
                lineTo(c.x - dr * 0.92f, c.y)
                close()
            }
            drawPath(
                diamond,
                Brush.linearGradient(
                    colors = listOf(Color(0xFF171B26), crystalColor.copy(alpha = 0.65f), Color(0xFF0E1118)),
                    start = Offset(c.x - dr, c.y - dr),
                    end = Offset(c.x + dr, c.y + dr)
                )
            )
            drawPath(diamond, crystalColor, style = Stroke(width = 2.6f))
            // Inner crystal highlight facet
            drawLine(Color.White.copy(alpha = 0.55f), Offset(c.x - dr * 0.48f, c.y - dr * 0.08f), Offset(c.x, c.y - dr * 0.88f), strokeWidth = 1.6f)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            color = if (isUrgent) Color(0xFFFFD6D6) else GoldCoin
        )
    }
}

@Composable
private fun UltimateCutInOverlay(
    casterName: String,
    ultTitle: String,
    ultColor: Color,
    progress: Float
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07090F).copy(alpha = 0.78f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bandY = h * 0.46f
            val bandH = h * 0.30f * (0.65f + 0.35f * sin(progress * PI.toFloat()).coerceIn(0f, 1f))
            // Diagonal dramatic cut-in slash band
            val band = Path().apply {
                moveTo(0f, bandY - bandH * 0.68f)
                lineTo(w, bandY - bandH * 0.36f)
                lineTo(w, bandY + bandH * 0.68f)
                lineTo(0f, bandY + bandH * 0.36f)
                close()
            }
            drawPath(
                band,
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF07090F), ultColor.copy(alpha = 0.65f), Color(0xFF07090F))
                )
            )
            drawLine(ultColor, Offset(0f, bandY - bandH * 0.68f), Offset(w, bandY - bandH * 0.36f), strokeWidth = 5f)
            drawLine(Color.White.copy(alpha = 0.9f), Offset(0f, bandY + bandH * 0.36f), Offset(w, bandY + bandH * 0.68f), strokeWidth = 4f)

            // Horizontal high-speed cut lines
            for (i in 0..7) {
                val ly = bandY - bandH * 0.5f + i * (bandH * 0.14f)
                val slide = ((progress * 1.8f + i * 0.21f) % 1f) * w * 0.5f
                drawLine(Color.White.copy(alpha = 0.24f), Offset(slide, ly), Offset(slide + w * 0.35f, ly + 8f), strokeWidth = 2.4f)
            }

            // Close-up stylized glowing hero eye-slice centered in the banner!
            val ex = w * 0.34f
            val ey = bandY
            val ew = h * 0.30f
            val eh = bandH * 0.36f
            // Dark silhouette brow & mask shadow
            val eyeShape = Path().apply {
                moveTo(ex - ew * 0.52f, ey + eh * 0.10f)
                quadraticTo(ex - ew * 0.05f, ey - eh * 1.08f, ex + ew * 0.56f, ey - eh * 0.22f)
                quadraticTo(ex + ew * 0.04f, ey + eh * 0.95f, ex - ew * 0.52f, ey + eh * 0.10f)
                close()
            }
            drawPath(eyeShape, Color(0xFF07090F))
            // Glowing fierce iris & slit pupil
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, ultColor, Color.Transparent),
                    center = Offset(ex + ew * 0.04f, ey),
                    radius = eh * 0.85f
                ),
                radius = eh * 0.85f,
                center = Offset(ex + ew * 0.04f, ey)
            )
            drawOval(
                color = Color.White,
                topLeft = Offset(ex - eh * 0.22f, ey - eh * 0.22f),
                size = Size(eh * 0.44f, eh * 0.44f)
            )
            drawPath(eyeShape, ultColor, style = Stroke(width = 5f))
            // Glowing energy flare streak out of eye
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(ex - ew * 0.7f, ey + 6f),
                end = Offset(ex + ew * 1.6f, ey - 10f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 36.dp)
        ) {
            Text(
                text = casterName.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp),
                color = Color.White.copy(alpha = 0.88f)
            )
            Text(
                text = ultTitle.uppercase(),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                color = GoldCoin
            )
        }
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
    val hpRatio = (fighter.hp / fighter.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    // Delayed trailing damage bar: shrinks smoothly behind instant HP loss
    var targetTrail by remember(fighter.slot) { mutableFloatStateOf(hpRatio) }
    LaunchedEffect(hpRatio) {
        if (hpRatio >= targetTrail) {
            targetTrail = hpRatio
        } else {
            kotlinx.coroutines.delay(130L)
            targetTrail = hpRatio
        }
    }
    val trailRatio by animateFloatAsState(
        targetValue = targetTrail,
        animationSpec = tween(durationMillis = if (targetTrail > hpRatio) 0 else 480),
        label = "hp_trail"
    )
    val energyRatio = (fighter.energy / 100f).coerceIn(0f, 1f)
    val avatarSize = if (compact) 34.dp else 44.dp
    val barHeight = if (compact) 15.dp else 20.dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = if (compact) 10.sp else 12.sp, fontWeight = FontWeight.Bold),
                        color = Color(0xFFF3E8FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showRoundDots) RoundDots(wins = fighter.roundWins, accent = fighter.auraColor)
                } else {
                    if (showRoundDots) RoundDots(wins = fighter.roundWins, accent = fighter.auraColor)
                    Text(
                        displayName.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = if (compact) 10.sp else 12.sp, fontWeight = FontWeight.Bold),
                        color = Color(0xFFF3E8FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(1.dp))
            // Horizontal Spell Scroll HP Bar with left & right mana crystals
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScrollEndCrystal(color = if (alignRight) Color(0xFF38BDF8) else fighter.auraColor, height = barHeight + 4.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF171B26), Color(0xFF0E1118))
                            )
                        )
                        .border(1.4.dp, Color(0xFFC4B5FD).copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                ) {
                    // Delayed red/crimson trailing damage ghost bar
                    Box(
                        modifier = Modifier
                            .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                            .fillMaxHeight()
                            .fillMaxWidth(trailRatio.coerceAtLeast(hpRatio))
                            .background(Color(0xFFDC2626).copy(alpha = 0.78f))
                    )
                    // Current live HP fill
                    Box(
                        modifier = Modifier
                            .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                            .fillMaxHeight()
                            .fillMaxWidth(hpRatio)
                            .background(
                                Brush.horizontalGradient(
                                    if (alignRight) listOf(Color(0xFFF43F5E), Color(0xFFBE123C))
                                    else listOf(Color(0xFF7C3AED), Color(0xFFEC4899))
                                )
                            )
                    )
                    Text(
                        text = "${fighter.hp.toInt().coerceAtLeast(0)}/${fighter.maxHp.toInt()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 8.sp else 10.sp, fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                ScrollEndCrystal(color = if (alignRight) fighter.auraColor else Color(0xFF38BDF8), height = barHeight + 4.dp)
            }
            if (!compact) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF0E1118).copy(alpha = 0.85f))
                        .border(1.dp, if (energyRatio >= 1f) EzaMagentaRift else EnergyCyan.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                            .fillMaxHeight()
                            .fillMaxWidth(energyRatio)
                            .background(
                                Brush.horizontalGradient(
                                    if (energyRatio >= 1f) listOf(EzaPurple, GoldCoin) else listOf(EnergyCyan, EnergyCyanBright)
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
private fun ScrollEndCrystal(color: Color, height: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(width = 10.dp, height = height)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(w, h * 0.5f)
            lineTo(w * 0.5f, h)
            lineTo(0f, h * 0.5f)
            close()
        }
        drawPath(path, color)
        drawPath(path, Color.White.copy(alpha = 0.75f), style = Stroke(width = 1.2f))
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
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        if (isPlayable) {
            CharacterPortraitBadge(
                characterId = characterId,
                borderColor = borderColor,
                auraColor = borderColor,
                modifier = Modifier.fillMaxSize().padding(3.dp)
            )
        } else {
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(CircleShape)
            )
        }
        // Circular rune ring frame around portrait
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.48f
            drawCircle(borderColor, radius = r, center = c, style = Stroke(width = 2.2f))
            for (i in 0 until 8) {
                val ang = i * (PI.toFloat() * 2f / 8f)
                val px = c.x + cos(ang) * r
                val py = c.y + sin(ang) * r
                drawCircle(Color.White.copy(alpha = 0.8f), radius = 1.6f, center = Offset(px, py))
            }
        }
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
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.25f))
            .border(1.dp, accent, RoundedCornerShape(14.dp))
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
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .border(1.2.dp, accent, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = accent,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}
