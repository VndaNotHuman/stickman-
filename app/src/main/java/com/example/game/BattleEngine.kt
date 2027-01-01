package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.RakaFlame
import com.example.ui.theme.SintaCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class BattleEngine(
    private val mode: GameMode,
    private val arenaId: ArenaId,
    private val difficulty: BotDifficulty,
    private val p1CharId: CharacterId,
    private val p1SkinId: String,
    private val p1Upgrade: StatUpgrade = StatUpgrade(),
    private val p2CharId: CharacterId,
    private val p2SkinId: String,
    private val p2Upgrade: StatUpgrade = StatUpgrade(),
    private val storyStageNumber: Int = 0,
    private val sfx: SoundEffectsManager? = null,
    private val p1MonsterId: String? = null,
    private val p2MonsterId: String? = null,
    private val p3CharId: CharacterId? = null,
    private val p3SkinId: String = "",
    private val p3Upgrade: StatUpgrade = StatUpgrade(),
    private val p4CharId: CharacterId? = null,
    private val p4SkinId: String = "",
    private val p4Upgrade: StatUpgrade = StatUpgrade(),
    private val initialTrainingBehavior: TrainingBehavior = TrainingBehavior.DIAM,
    private val arcadeStage: Int = 0,
    private val arcadeStartingHp: Float? = null,
    private val arcadeBoss: Boolean = false
) {
    private val worldMinX = 76f
    private val worldMaxX = 924f
    private val baseSpeed = 285f
    private val gravity = 1620f
    private val baseJumpVy = 670f
    private val dashSpeed = 820f
    private val dashDuration = 0.20f
    private val dashCooldownTime = 1.8f

    // BAGIAN 1: Basic attack pre-mult damage 30-50
    private val punchDuration = 0.28f
    private val punchCooldown = 0.34f
    private val punchRange = 130f
    private val punchDamage = 34f
    private val kickDuration = 0.40f
    private val kickCooldown = 0.58f
    private val kickRange = 164f
    private val kickDamage = 48f

    // Serangan Udara (Air Punch & Air Kick — max 1x per lompat, damage <= ground basic)
    private val airPunchDuration = 0.22f
    private val airPunchRange = 118f
    private val airPunchDamage = 30f
    private val airKickDuration = 0.34f
    private val airKickRange = 152f
    private val airKickDamage = 44f
    private val airKickLungeVx = 260f
    private val airLandingLag = 0.14f
    private val itemSpawnInterval = 9.0f

    private var nextId = 1
    private var itemSpawnTimer = 5.0f

    // Per-slot AI timers & counter memory
    private val aiThinkTimers = floatArrayOf(0.30f, 0.34f, 0.38f, 0.40f)
    private val aiInputs = Array(4) { BattleInput() }
    private val aiSkillCooldownTry = floatArrayOf(0.9f, 1.0f, 1.1f, 1.2f)
    private val eliteBigMoveUsed = booleanArrayOf(false, false, false, false)
    private var monsterSpecialTimer = 3.2f
    private var kuntiLaughTimer = 0f

    private var lastPlayerSkillSlot = -1
    private var playerSkillSpamCount = 0
    private var aiCounterTimer = 0f
    private var p1PunchComboStep = 0

    // Pending multi-hit queues (strictly capped totals!)
    private var pendingLightningStrikes = 0
    private var pendingLightningTimer = 0f
    private var pendingLightningCasterSlot = -1
    private var pendingLightningColor = Color(0xFFFFD028)

    private var pendingClaws = 0
    private var pendingClawTimer = 0f
    private var pendingClawCasterSlot = -1

    private var pendingTenSlashes = 0
    private var pendingTenSlashTimer = 0f
    private var pendingTenSlashCasterSlot = -1

    private var pendingStonePunches = 0
    private var pendingStonePunchTimer = 0f
    private var pendingStonePunchCasterSlot = -1
    private var pendingStonePunchDmg = 18f

    // Per-cast & cooldown tracking for defender energy gain (fixes multi-hit Ulti energy bug)
    private var castSeq = 0
    private val lastDefenderEnergyTime = HashMap<Pair<Int, String>, Float>()
    private val castDefenderEnergyAccum = HashMap<Pair<Int, String>, Float>()
    private val castDefenderEnergyTime = HashMap<Pair<Int, String>, Float>()
    // Smart offline bot brain (zero stat cheats!)
    private val botBrain = BotBrain(worldMinX, worldMaxX)

    fun getBotStats(slot: Int): BotBrain.BotStatsSnapshot = botBrain.getStats(slot)

    // Sinta Ulti: 3 fast wide homing tsunami waves (3 x 350 = 1050 final HP dmg + 3s slow)
    private var pendingSintaWaves = 0
    private var pendingSintaWaveTimer = 0f
    private var pendingSintaCasterSlot = -1
    private var pendingSintaCastId = ""

    private var pendingLightningCastId = ""
    private var pendingClawCastId = ""
    private var pendingTenSlashCastId = ""
    private var pendingStonePunchCastId = ""
    private fun nextCastId(prefix: String): String = "${prefix}_${++castSeq}"

    // Combat juice timers
    private var hitstopTimer = 0f
    private var hitShake = 0f
    val isHitstop: Boolean get() = hitstopTimer > 0f
    private var koSlowMoTimer = 0f

    // Training DPS tracking
    private val trainingHitLog = mutableListOf<Pair<Float, Int>>()
    private var totalUltimatesByPlayer = 0
    private var duoCommandCount = 0
    private var monstersDefeatedThisMatch = 0
    private val defeatedMonsterIds = mutableSetOf<String>()

    // Boss rush & survival tracking
    private val bossRushLineup = MonsterCatalog.getBossRushLineup()
    private var bossRushIdx = 0
    private var survivalWaveNum = 1
    private var survivalKills = 0
    private var currentP2MonsterId: String? = if (mode == GameMode.BOSS_RUSH) bossRushLineup.firstOrNull()?.id else if (mode == GameMode.SURVIVAL) MonsterCatalog.pickForSurvivalWave(1).id else p2MonsterId

    // Replay frame buffer (Bagian 11: full BattleSnapshot cache + rich JSON ReplayFrame)
    private val replayFrames = mutableListOf<ReplayFrame>()
    private val recordedSnapshots = mutableListOf<BattleSnapshot>()
    private var replayAccum = 0f
    private var snapshotAccum = 0f
    private var fusionUsedTeam0 = false
    private var fusionUsedTeam1 = false
    private var pendingUltSlot = -1

    private var snapshot: BattleSnapshot
    private val isDuoMode = mode == GameMode.DUO_2V2 || mode == GameMode.DUO_AI_VS_AI
    private val roundsNeededToWin: Int = when (mode) {
        GameMode.STORY, GameMode.TOURNAMENT, GameMode.SURVIVAL, GameMode.BOSS_RUSH, GameMode.TRAINING,
        GameMode.AI_VS_AI, GameMode.DUO_2V2, GameMode.DUO_AI_VS_AI, GameMode.ARCADE -> 1
        else -> 2
    }

    init {
        snapshot = createInitialSnapshot(1, 0, 0, 0f, 0, 0)
        // Track initial monster encounter for Monsterpedia
        currentP2MonsterId?.let { defeatedMonsterIds.add(it) }
    }

    fun getSnapshot(): BattleSnapshot = snapshot
    fun getPlayerUltimatesUsed(): Int = totalUltimatesByPlayer
    fun getDuoCommandCount(): Int = duoCommandCount
    fun getMonstersDefeatedCount(): Int = monstersDefeatedThisMatch
    fun getEncounteredMonsterIds(): Set<String> = defeatedMonsterIds.toSet()

    fun togglePause() {
        if (snapshot.roundPhase != RoundPhase.MATCH_END) snapshot = snapshot.copy(isPaused = !snapshot.isPaused)
    }

    fun setPaused(paused: Boolean) { snapshot = snapshot.copy(isPaused = paused) }

    fun setSpeedMultiplier(mult: Float) {
        snapshot = snapshot.copy(speedMultiplier = mult.coerceIn(0.5f, 4f))
    }

    fun setAllyCommand(cmd: AllyCommand) {
        duoCommandCount++
        snapshot = snapshot.copy(allyCommand = cmd)
    }

    fun requestFusion(team: Int) {
        if (!isDuoMode || snapshot.roundPhase != RoundPhase.FIGHT) return
        if (team == 0 && fusionUsedTeam0) return
        if (team == 1 && fusionUsedTeam1) return
        val fighters = arrayOf(snapshot.p1, snapshot.p2, snapshot.p3, snapshot.p4)
        val particles = snapshot.particles.toMutableList()
        val texts = snapshot.floatingTexts.toMutableList()
        val fused = HeroKitExtensions.tryFuseTeam(team, fighters, particles, texts) { nextId++ }
        if (fused) {
            if (team == 0) fusionUsedTeam0 = true else fusionUsedTeam1 = true
            sfx?.playElementUlt("SHADOW")
            snapshot = snapshot.copy(
                p1 = fighters[0]!!,
                p2 = fighters[1]!!,
                p3 = fighters[2],
                p4 = fighters[3],
                particles = particles,
                floatingTexts = texts,
                screenShake = 18f,
                fusionUsedTeam0 = fusionUsedTeam0,
                fusionUsedTeam1 = fusionUsedTeam1,
                canFuseTeam0 = false,
                canFuseTeam1 = false
            )
        }
    }

    fun triggerKakashiCopy(slot: Int = 0) {
        // Removed with collab heroes
    }

    fun setTrainingBehavior(behavior: TrainingBehavior) {
        snapshot = snapshot.copy(trainingBehavior = behavior)
    }

    fun trainingResetPositions() {
        if (mode != GameMode.TRAINING) return
        val p1 = snapshot.p1.copy(x = 280f, y = 0f, vx = 0f, vy = 0f, hp = snapshot.p1.maxHp, freezeTimer = 0f, rootTimer = 0f, stunTimer = 0f)
        val p2 = snapshot.p2.copy(x = 700f, y = 0f, vx = 0f, vy = 0f, hp = snapshot.p2.maxHp, freezeTimer = 0f, rootTimer = 0f, stunTimer = 0f)
        trainingHitLog.clear()
        snapshot = snapshot.copy(p1 = p1, p2 = p2, trainingDps = 0, trainingLastHitDmg = 0)
    }

    fun trainingFillUlt() {
        if (mode != GameMode.TRAINING) return
        snapshot = snapshot.copy(p1 = snapshot.p1.copy(energy = 100f))
    }

    fun skipAiMatch() {
        if (mode != GameMode.AI_VS_AI && mode != GameMode.DUO_AI_VS_AI) return
        var safety = 0
        while (snapshot.roundPhase != RoundPhase.MATCH_END && safety < 2400) {
            stepSingle(0.08f, BattleInput(), null)
            safety++
        }
        if (snapshot.roundPhase != RoundPhase.MATCH_END) {
            val t0Hp = snapshot.p1.hp + (snapshot.p3?.hp ?: 0f)
            val t1Hp = snapshot.p2.hp + (snapshot.p4?.hp ?: 0f)
            snapshot = snapshot.copy(
                roundPhase = RoundPhase.MATCH_END,
                bannerText = if (t0Hp >= t1Hp) "TIM 1 MENANG!" else "TIM 2 MENANG!"
            )
        }
    }

    private fun toReplayFighter(f: FighterState): ReplayFighterFrame = ReplayFighterFrame(
        x = f.x, y = f.y, hp = f.hp, maxHp = f.maxHp, energy = f.energy,
        facing = f.facing, action = f.action, charId = f.characterId,
        monsterId = f.monsterId, skinId = f.skinId,
        skillSlotActive = f.skillSlotActive, skillPhase = f.skillPhase,
        isBlocking = f.isBlocking, isKneeling = f.isKneeling,
        isDead = f.isDead, hitFlash = f.hitFlashTimer > 0f,
        auraHex = (f.auraColor.value shr 32).toLong(),
        scarfHex = (f.scarfColor.value shr 32).toLong(),
        eyeHex = (f.eyeColor.value shr 32).toLong(),
        displayName = f.displayNameOverride ?: "",
        isFusion = f.isFusion,
        fusionPartner = f.fusionPartnerChar,
        kuramaActive = f.kuramaModeTimer > 0f,
        susanooActive = f.susanooTimer > 0f
    )

    fun getRecordedReplay(winnerName: String): ReplayRecord {
        val m1 = MonsterCatalog.getById(p1MonsterId)
        val m2 = MonsterCatalog.getById(currentP2MonsterId)
        val p1Label = m1?.name ?: GameData.getCharacter(p1CharId).name
        val p2Label = m2?.name ?: GameData.getCharacter(p2CharId).name
        val repId = "rep_${System.currentTimeMillis()}"
        ReplayMemoryCache.put(repId, recordedSnapshots.toList())
        return ReplayRecord(
            id = repId,
            title = if (isDuoMode) "$p1Label+Tim vs $p2Label+Tim" else "$p1Label vs $p2Label",
            date = GameData.todayKey(),
            arenaId = arenaId,
            p1Char = p1CharId,
            p2Char = p2CharId,
            p3Char = p3CharId,
            p4Char = p4CharId,
            p1MonsterId = p1MonsterId,
            p2MonsterId = currentP2MonsterId,
            is2v2 = isDuoMode,
            winnerName = winnerName,
            durationSec = snapshot.elapsedMatchTime.toInt().coerceAtLeast(1),
            frames = replayFrames.toList()
        )
    }

    fun restartMatch() {
        clearQueues()
        itemSpawnTimer = 5.0f
        monsterSpecialTimer = 3.2f
        kuntiLaughTimer = 0f
        lastPlayerSkillSlot = -1
        playerSkillSpamCount = 0
        aiCounterTimer = 0f
        p1PunchComboStep = 0
        totalUltimatesByPlayer = 0
        duoCommandCount = 0
        monstersDefeatedThisMatch = 0
        survivalWaveNum = 1
        survivalKills = 0
        bossRushIdx = 0
        replayFrames.clear()
        recordedSnapshots.clear()
        replayAccum = 0f
        snapshotAccum = 0f
        fusionUsedTeam0 = false
        fusionUsedTeam1 = false
        pendingUltSlot = -1
        trainingHitLog.clear()
        for (i in 0..3) {
            aiThinkTimers[i] = 0.30f + i * 0.04f
            aiInputs[i] = BattleInput()
            aiSkillCooldownTry[i] = 0.9f
            eliteBigMoveUsed[i] = false
        }
        currentP2MonsterId = when (mode) {
            GameMode.BOSS_RUSH -> bossRushLineup.firstOrNull()?.id
            GameMode.SURVIVAL -> MonsterCatalog.pickForSurvivalWave(1).id
            else -> p2MonsterId
        }
        snapshot = createInitialSnapshot(1, 0, 0, 0f, 0, 0)
    }

    private fun clearQueues() {
        pendingLightningStrikes = 0
        pendingClaws = 0
        pendingTenSlashes = 0
        pendingStonePunches = 0
        pendingLightningCastId = ""
        pendingClawCastId = ""
        pendingTenSlashCastId = ""
        pendingStonePunchCastId = ""
        lastDefenderEnergyTime.clear()
        castDefenderEnergyAccum.clear()
        castDefenderEnergyTime.clear()
        hitstopTimer = 0f
        koSlowMoTimer = 0f
    }

    private fun createFighter(
        slot: Int,
        team: Int,
        charId: CharacterId,
        monsterId: String?,
        skinId: String,
        upg: StatUpgrade,
        x: Float,
        facing: Int,
        wins: Int,
        maxCombo: Int,
        totalDmg: Int,
        isBossEncounter: Boolean = false
    ): FighterState {
        val monsterDef = MonsterCatalog.getById(monsterId)
        if (monsterDef != null) {
            val baseHp = if (monsterDef.tier == MonsterTier.BOS) 3000f else monsterDef.maxHp.toFloat()
            val mappedDef = GameData.getCharacter(monsterDef.mappedCharacterId)
            return FighterState(
                slot = slot,
                team = team,
                characterId = monsterDef.mappedCharacterId,
                monsterId = monsterDef.id,
                displayNameOverride = monsterDef.name,
                skinId = GameData.getDefaultSkin(monsterDef.mappedCharacterId).id,
                skinRarity = if (monsterDef.tier == MonsterTier.BOS || monsterDef.tier == MonsterTier.ELITE) SkinRarity.ELITE else SkinRarity.COMMON,
                auraTier = 0,
                auraColor = monsterDef.glowColor,
                scarfColor = monsterDef.primaryColor,
                eyeColor = monsterDef.glowColor,
                x = x,
                y = 0f,
                facing = facing,
                hp = baseHp,
                maxHp = baseHp,
                energy = 0f,
                energyGainMult = 1f,
                damageBonusMult = (monsterDef.damage / 42f).coerceIn(0.6f, 2.2f),
                speedBonusMult = monsterDef.speedMult / mappedDef.speedMultiplier.coerceAtLeast(0.5f),
                roundWins = wins,
                maxCombo = maxCombo,
                totalDamageDealt = totalDmg,
                bossPhase = 1
            )
        }
        val def = GameData.getCharacter(charId)
        val skin = GameData.getSkin(skinId, charId)
        // Boss encounter as Kepsek Iblis = 3000 HP; playable secret = 1200 HP!
        val rawBaseHp = if (isBossEncounter && charId == CharacterId.KEPALA_SEKOLAH_IBLIS) 3000f else def.maxHp.toFloat()
        val maxHp = (rawBaseHp * (1f + upg.hpBonusRatio)).toInt().toFloat()
        return FighterState(
            slot = slot,
            team = team,
            characterId = charId,
            monsterId = null,
            skinId = skin.id,
            skinRarity = skin.rarity,
            auraTier = upg.auraTier,
            auraColor = skin.auraColor,
            scarfColor = skin.scarfColor,
            eyeColor = skin.eyeColor,
            x = x,
            y = 0f,
            facing = facing,
            hp = maxHp,
            maxHp = maxHp,
            energy = 0f,
            energyGainMult = upg.energyGainMult,
            damageBonusMult = upg.damageMult,
            speedBonusMult = upg.speedMult,
            roundWins = wins,
            maxCombo = maxCombo,
            totalDamageDealt = totalDmg,
            bossPhase = 1
        )
    }

    private fun createInitialDesks(): List<CanteenDesk> {
        return if (GameData.getArena(arenaId).hasDestructibleDesks) {
            listOf(CanteenDesk(1, 260f, 2, false), CanteenDesk(2, 500f, 2, false), CanteenDesk(3, 740f, 2, false))
        } else emptyList()
    }

    private fun createInitialSnapshot(
        roundNumber: Int,
        p1Wins: Int,
        p2Wins: Int,
        elapsed: Float,
        p1MaxCombo: Int,
        p1TotalDmg: Int
    ): BattleSnapshot {
        val bossFlag = (mode == GameMode.STORY && storyStageNumber == 10) ||
            (mode == GameMode.BOSS_RUSH && currentP2MonsterId == "kepsek_iblis_boss") ||
            (mode == GameMode.ARCADE && arcadeBoss)

        val rawP1 = createFighter(0, 0, p1CharId, p1MonsterId, p1SkinId, p1Upgrade, if (isDuoMode) 220f else 260f, 1, p1Wins, p1MaxCombo, p1TotalDmg)
        val p1 = if (mode == GameMode.ARCADE && arcadeStartingHp != null) {
            rawP1.copy(hp = arcadeStartingHp.coerceIn(1f, rawP1.maxHp))
        } else rawP1
        val rawP2 = createFighter(1, 1, p2CharId, currentP2MonsterId, p2SkinId, p2Upgrade, if (isDuoMode) 700f else 740f, -1, p2Wins, 0, 0, isBossEncounter = bossFlag)
        val p2 = if (mode == GameMode.ARCADE && arcadeBoss) rawP2.copy(isArcadeBoss = true) else rawP2
        val p3 = if (isDuoMode) {
            val id = p3CharId ?: CharacterId.RAKA
            createFighter(2, 0, id, null, p3SkinId.ifBlank { GameData.getDefaultSkin(id).id }, p3Upgrade, 320f, 1, 0, 0, 0)
        } else null
        val p4 = if (isDuoMode) {
            val id = p4CharId ?: CharacterId.NADIA
            createFighter(3, 1, id, null, p4SkinId.ifBlank { GameData.getDefaultSkin(id).id }, p4Upgrade, 810f, -1, 0, 0, 0)
        } else null

        val banner = when (mode) {
            GameMode.TOURNAMENT -> if (p2CharId == CharacterId.KEPALA_SEKOLAH_IBLIS) "FINAL!" else "TURNAMEN"
            GameMode.STORY -> "BAB $storyStageNumber"
            GameMode.SURVIVAL -> "GELOMBANG $survivalWaveNum"
            GameMode.BOSS_RUSH -> "BOS ${bossRushIdx + 1}/8"
            GameMode.ARCADE -> if (arcadeBoss) "BOS ARCADE!" else "STAGE $arcadeStage"
            GameMode.TRAINING -> "LATIHAN"
            GameMode.DUO_2V2, GameMode.DUO_AI_VS_AI -> "2 LAWAN 2!"
            GameMode.AI_VS_AI -> "AI VS AI"
            else -> "RONDE $roundNumber"
        }

        return BattleSnapshot(
            mode = mode,
            storyStageNumber = storyStageNumber,
            arenaId = arenaId,
            difficulty = difficulty,
            p1 = p1,
            p2 = p2,
            p3 = p3,
            p4 = p4,
            allyCommand = snapshotOrDefaultAllyCommand(),
            speedMultiplier = if (mode == GameMode.AI_VS_AI || mode == GameMode.DUO_AI_VS_AI) 1f else 1f,
            survivalWave = survivalWaveNum,
            survivalKills = survivalKills,
            bossRushIndex = bossRushIdx,
            bossRushTotal = bossRushLineup.size,
            arcadeStage = if (mode == GameMode.ARCADE) arcadeStage else 0,
            trainingBehavior = initialTrainingBehavior,
            roundNumber = roundNumber,
            roundTimer = when {
                mode == GameMode.TRAINING -> 999f
                bossFlag || mode == GameMode.BOSS_RUSH -> 120f
                else -> 90f
            },
            roundPhase = if (mode == GameMode.TRAINING) RoundPhase.FIGHT else RoundPhase.INTRO,
            phaseTimer = if (mode == GameMode.TRAINING) 0f else 1.25f,
            bannerText = banner,
            elapsedMatchTime = elapsed,
            desks = createInitialDesks()
        )
    }

    private fun snapshotOrDefaultAllyCommand(): AllyCommand = AllyCommand.BEBAS

    private fun slashStyleFor(charId: CharacterId): String = when (charId) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA, CharacterId.GILANG -> "CLAW"
        CharacterId.TANIA -> "WHIP"
        CharacterId.NADIA -> "FAN"
        CharacterId.FAJAR -> "SWORD"
        CharacterId.KIAN, CharacterId.RAKA -> "FIST"
        else -> "ARC"
    }

    fun step(dt: Float, rawP1Input: BattleInput, rawP2Input: BattleInput?): BattleSnapshot {
        if (snapshot.isPaused || snapshot.roundPhase == RoundPhase.MATCH_END) return snapshot
        val scaled = dt * snapshot.speedMultiplier
        // Sub-step cleanly when playing at 2x or 4x speed so physics/hitboxes never tunnel!
        val steps = if (snapshot.speedMultiplier >= 3f) 4 else if (snapshot.speedMultiplier >= 1.8f) 2 else 1
        val subDt = (scaled / steps).coerceAtMost(0.05f)
        repeat(steps) {
            if (snapshot.roundPhase != RoundPhase.MATCH_END) {
                stepSingle(subDt, rawP1Input, rawP2Input)
            }
        }
        return snapshot
    }

    private fun stepSingle(dt: Float, rawP1Input: BattleInput, rawP2Input: BattleInput?) {
        val fighters = arrayOfNulls<FighterState>(4)
        fighters[0] = snapshot.p1
        fighters[1] = snapshot.p2
        fighters[2] = snapshot.p3
        fighters[3] = snapshot.p4

        var roundTimer = snapshot.roundTimer
        var phase = snapshot.roundPhase
        var phaseTimer = snapshot.phaseTimer
        var bannerText = snapshot.bannerText
        var ultCutInTimer = snapshot.ultimateCutInTimer
        // 0.5s ULTI cut-in FREEZE: timer, cooldowns, bots, physics, and ALL fighters pause completely!
        if (ultCutInTimer > 0f) {
            val nextCutIn = max(0f, ultCutInTimer - dt)
            if (nextCutIn > 0f) {
                snapshot = snapshot.copy(ultimateCutInTimer = nextCutIn)
                return
            }
            ultCutInTimer = 0f
        }
        // Brief hitstop freeze on heavy skill / Ulti impacts (NOT on basic punches)
        if (hitstopTimer > 0f) {
            hitstopTimer = max(0f, hitstopTimer - dt)
            val decayedShake = max(hitShake, max(0f, snapshot.screenShake - dt * 16f))
            hitShake = 0f
            snapshot = snapshot.copy(screenShake = decayedShake)
            return
        }
        var ultOverlayTimer = max(0f, snapshot.ultimateOverlayTimer - dt)
        val ultDuration = snapshot.ultimateOverlayDuration.coerceAtLeast(0.1f)
        var ultCasterSlot = snapshot.ultimateCasterSlot
        var ultCasterChar = snapshot.ultimateCasterChar
        var ultCasterRarity = snapshot.ultimateCasterSkinRarity
        var ultCasterColor = snapshot.ultimateCasterColor
        var ultTitle = snapshot.ultimateTitle
        val ultWaveProgress = if (ultOverlayTimer > 0f) (1f - ultOverlayTimer / ultDuration).coerceIn(0f, 1f) else 0f
        var nextEliteFlash = max(0f, snapshot.eliteFlashTimer - dt)
        var shake = max(0f, snapshot.screenShake - dt * 28f)
        var elapsed = snapshot.elapsedMatchTime
        var isSpectating = snapshot.isSpectating

        val items = snapshot.items.toMutableList()
        val projectiles = snapshot.projectiles.toMutableList()
        val beams = snapshot.beams.toMutableList()
        val whirlpools = snapshot.whirlpools.toMutableList()
        val poisonPools = snapshot.poisonPools.toMutableList()
        val tornadoes = snapshot.tornadoes.toMutableList()
        val iceWalls = snapshot.iceWalls.toMutableList()
        val clones = snapshot.clones.toMutableList()
        val chains = snapshot.chains.toMutableList()
        val spikes = snapshot.spikes.toMutableList()
        val minions = snapshot.minions.toMutableList()
        val cracks = snapshot.cracks.toMutableList()
        val bolts = snapshot.bolts.toMutableList()
        val particles = snapshot.particles.toMutableList()
        val slashes = snapshot.slashes.toMutableList()
        val texts = snapshot.floatingTexts.toMutableList()
        val desks = snapshot.desks.toMutableList()
        val inkWalls = snapshot.inkWalls.toMutableList()
        val blackHoles = snapshot.blackHoles.toMutableList()
        val sandHands = snapshot.sandHands.toMutableList()

        updateFx(dt, particles, slashes, texts, cracks, bolts, beams, chains, spikes)

        val focusFighter = if (ultCasterSlot in 0..3) fighters[ultCasterSlot] else null
        val targetZoom = if (ultOverlayTimer > 0.25f) 1.16f else 1.0f
        val targetFocusX = if (ultOverlayTimer > 0.25f && focusFighter != null) focusFighter.x else 500f
        val camZoom = snapshot.cameraZoom + (targetZoom - snapshot.cameraZoom) * (dt * 8f).coerceAtMost(1f)
        val camFocusX = snapshot.cameraFocusX + (targetFocusX - snapshot.cameraFocusX) * (dt * 6f).coerceAtMost(1f)

        if (phase == RoundPhase.INTRO) {
            phaseTimer -= dt
            if (phaseTimer <= 0.45f) bannerText = "MULAI!"
            if (phaseTimer <= 0f) {
                phase = RoundPhase.FIGHT
                bannerText = ""
                sfx?.playRoundStart()
            }
            snapshot = snapshot.copy(
                roundPhase = phase, phaseTimer = phaseTimer, bannerText = bannerText,
                particles = particles, slashes = slashes, floatingTexts = texts,
                cracks = cracks, bolts = bolts, beams = beams, chains = chains, spikes = spikes,
                cameraZoom = camZoom, cameraFocusX = camFocusX
            )
            return
        }

        if (phase == RoundPhase.ROUND_END) {
            val simDt = if (koSlowMoTimer > 0f) dt * 0.25f else dt
            if (koSlowMoTimer > 0f) {
                koSlowMoTimer = max(0f, koSlowMoTimer - dt)
            }
            phaseTimer -= dt
            for (s in 0..3) fighters[s] = fighters[s]?.let { applyPassiveTimersAndGravity(it, simDt) }
            if (phaseTimer <= 0f) {
                val p1 = fighters[0]!!
                val p2 = fighters[1]!!
                if (p1.roundWins >= roundsNeededToWin || p2.roundWins >= roundsNeededToWin) {
                    phase = RoundPhase.MATCH_END
                    bannerText = when {
                        mode == GameMode.AI_VS_AI || mode == GameMode.DUO_AI_VS_AI ->
                            if (p1.roundWins >= roundsNeededToWin) "TIM 1 MENANG!" else "TIM 2 MENANG!"
                        p1.roundWins >= roundsNeededToWin -> "MENANG!"
                        else -> "KALAH"
                    }
                } else {
                    clearQueues()
                    itemSpawnTimer = 5.0f
                    snapshot = createInitialSnapshot(snapshot.roundNumber + 1, p1.roundWins, p2.roundWins, elapsed, p1.maxCombo, p1.totalDamageDealt)
                    return
                }
            }
            snapshot = snapshot.copy(
                p1 = fighters[0]!!, p2 = fighters[1]!!, p3 = fighters[2], p4 = fighters[3],
                roundPhase = phase, phaseTimer = phaseTimer, bannerText = bannerText,
                ultimateOverlayTimer = ultOverlayTimer, ultimateWaveProgress = ultWaveProgress,
                eliteFlashTimer = nextEliteFlash, cameraZoom = camZoom, cameraFocusX = camFocusX,
                screenShake = shake, particles = particles, slashes = slashes, floatingTexts = texts,
                cracks = cracks, bolts = bolts, beams = beams, whirlpools = whirlpools,
                poisonPools = poisonPools, tornadoes = tornadoes, iceWalls = iceWalls,
                clones = clones, chains = chains, spikes = spikes, minions = minions, projectiles = projectiles
            )
            return
        }

        // === FIGHT PHASE ===
        elapsed += dt
        if (mode != GameMode.TRAINING) roundTimer = max(0f, roundTimer - dt)

        // Boss 3-phase logic (bagian 1: Fase 2 & 3 add HP boost!)
        fighters[1]?.let { boss ->
            if (!boss.isDead && (boss.monsterId == "kepsek_iblis_boss" || (boss.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS && boss.maxHp >= 2500f))) {
                val hpRatio = boss.hp / boss.maxHp
                if (boss.bossPhase == 1 && hpRatio <= 0.67f && !boss.bossBoostedPhase2) {
                    val boostedHp = (boss.hp + 250f).coerceAtMost(boss.maxHp)
                    fighters[1] = boss.copy(bossPhase = 2, bossSummonedPhase2 = true, bossBoostedPhase2 = true, hp = boostedHp)
                    minions.add(MinionEntity(nextId++, (boss.x - 130f).coerceIn(worldMinX, worldMaxX), 90f, vy = 120f))
                    minions.add(MinionEntity(nextId++, (boss.x + 110f).coerceIn(worldMinX, worldMaxX), 120f, vy = 120f))
                    texts.add(FloatingText(nextId++, "FASE 2: +250 HP & KECOA!", boss.x, 175f, BossCrimson, 1.3f, 1.5f, 1.5f))
                    spawnBurst(particles, boss.x, 60f, Color(0xFFFF7B29), 28)
                    shake = 14f; sfx?.playElementUlt("FIRE")
                } else if (boss.bossPhase < 3 && hpRatio <= 0.34f && !boss.bossBoostedPhase3) {
                    val boostedHp = (boss.hp + 250f).coerceAtMost(boss.maxHp)
                    fighters[1] = boss.copy(bossPhase = 3, bossBoostedPhase3 = true, hp = boostedHp, auraColor = Color(0xFFFF3D00))
                    texts.add(FloatingText(nextId++, "FASE 3: AMUKAN IBLIS! +250 HP", boss.x, 185f, Color(0xFFFF4D00), 1.4f, 1.6f, 1.6f))
                    spawnBurst(particles, boss.x, 80f, BossCrimson, 36)
                    cracks.add(GroundCrack(boss.x, 3.0f, 3.0f, BossCrimson))
                    shake = 18f; sfx?.playElementUlt("FIRE")
                }
            }
        }

        // Elite monsters big move (<30% HP, max 250 dmg!)
        for (slot in listOf(1, 3)) {
            val f = fighters[slot] ?: continue
            if (f.isDead || eliteBigMoveUsed[slot]) continue
            val m = MonsterCatalog.getById(f.monsterId)
            if (m != null && m.tier == MonsterTier.ELITE && f.hp / f.maxHp <= 0.30f) {
                eliteBigMoveUsed[slot] = true
                val targetSlot = findNearestEnemySlot(slot, fighters) ?: continue
                val target = fighters[targetSlot] ?: continue
                val dir = if (target.x >= f.x) 1 else -1
                val dmg = 230f // capped <= 250f for Elite big move
                fighters[targetSlot] = applyDamage(target, dmg, dir, true, particles, texts, "${m.bigMove ?: "JURUS!"} -${dmg.toInt()}", isUltimate = true, maxCap = 250f)
                texts.add(FloatingText(nextId++, m.bigMove ?: "JURUS ELITE!", f.x, 160f, GoldCoin, 1.35f, 1.4f, 1.4f))
                cracks.add(GroundCrack(target.x, 2.5f, 2.5f, m.glowColor))
                spawnBurst(particles, target.x, 55f, m.glowColor, 34)
                shake = 16f; sfx?.playElementUlt("SHADOW")
            }
        }

        // Process multi-hit queues (including Sinta's 3 homing Tsunami waves!)
        processPendingQueues(dt, fighters, particles, slashes, texts, bolts, projectiles, shake).also { shake = it }

        // Status ticks + Hero Passives + Fusion expiration
        for (s in 0..3) {
            val f = fighters[s] ?: continue
            if (f.isDead) continue
            var nf = applyStatusTicks(f, dt, particles, texts)
            nf = HeroKitExtensions.tickHeroPassives(nf, dt, elapsed, clones, texts) { nextId++ }
            fighters[s] = nf
            if (nf.fireShieldTimer > 0f && nf.fireShieldTickAcc < dt) {
                val targetSlot = findNearestEnemySlot(s, fighters)
                val target = targetSlot?.let { fighters[it] }
                if (target != null && abs(nf.x - target.x) < 130f) {
                    val dmg = 14f * nf.damageBonusMult
                    fighters[targetSlot] = applyDamage(target, dmg, nf.facing, false, particles, texts, "🔥 -${dmg.toInt()}", blocked = target.isBlocking, customColor = RakaFlame)
                }
            }
        }
        // Tick 4 original heroes' passives, shields, revives, chains!
        for (s in 0..3) {
            NewEightHeroesKit.tickAllNewEffects(s, fighters, clones, particles, texts, beams, dt) { nextId++ }
        }
        if (isDuoMode) {
            HeroKitExtensions.splitExpiredFusion(0, fighters, texts) { nextId++ }
            HeroKitExtensions.splitExpiredFusion(1, fighters, texts) { nextId++ }
        }
        // Update new hero hazards: inkWalls, blackHoles, sandHands
        val iw2Iter = inkWalls.listIterator()
        while (iw2Iter.hasNext()) {
            val w = iw2Iter.next()
            val nl = w.life - dt
            if (nl <= 0f || w.hp <= 0f) iw2Iter.remove() else iw2Iter.set(w.copy(life = nl))
        }
        val bhIter = blackHoles.listIterator()
        while (bhIter.hasNext()) {
            val bh = bhIter.next()
            val nl = bh.life - dt
            if (nl <= 0f) bhIter.remove() else {
                var acc = bh.tickAcc + dt
                val tick = acc >= 0.4f
                if (tick) acc -= 0.4f
                for (s in 0..3) {
                    val en = fighters[s] ?: continue
                    if (en.isDead || en.team == bh.ownerTeam) continue
                    val pull = if (bh.x >= en.x) 1f else -1f
                    val pulledX = (en.x + pull * 190f * dt).coerceIn(worldMinX, worldMaxX)
                    fighters[s] = if (tick && abs(en.x - bh.x) < 185f) {
                        applyDamage(en.copy(x = pulledX), 26f, pull.toInt(), false, particles, texts, "GRAVITASI -26", customColor = bh.color)
                    } else en.copy(x = pulledX)
                }
                bhIter.set(bh.copy(life = nl, tickAcc = acc))
            }
        }
        val shIter = sandHands.listIterator()
        while (shIter.hasNext()) {
            val sh = shIter.next()
            val nl = sh.life - dt
            if (nl <= 0f) shIter.remove() else shIter.set(sh.copy(life = nl))
        }

        // Track player skill spam for Smart Counter AI
        val p1SkillPressed = when {
            rawP1Input.skill1Pressed -> 1
            rawP1Input.skill2Pressed -> 2
            rawP1Input.skill3Pressed -> 3
            else -> -1
        }
        if (p1SkillPressed != -1 && mode != GameMode.TWO_PLAYER && mode != GameMode.AI_VS_AI && mode != GameMode.DUO_AI_VS_AI) {
            if (p1SkillPressed == lastPlayerSkillSlot) playerSkillSpamCount++ else { lastPlayerSkillSlot = p1SkillPressed; playerSkillSpamCount = 1 }
            if (playerSkillSpamCount >= 2 || rawP1Input.ultimatePressed) aiCounterTimer = 0.72f
        }

        // Gather inputs for all active fighters
        val inputs = Array(4) { BattleInput() }
        if (mode == GameMode.AI_VS_AI || mode == GameMode.DUO_AI_VS_AI) {
            for (s in 0..3) {
                val f = fighters[s] ?: continue
                if (f.isDead) continue
                val targetSlot = findNearestEnemySlot(s, fighters) ?: continue
                val target = fighters[targetSlot] ?: continue
                val res = updateAiForSlot(s, dt, f, target, items, particles, texts, difficulty, AllyCommand.SERANG)
                fighters[s] = res.updatedBot
                inputs[s] = res.input
            }
        } else {
            // Slot 0: player (unless dead/spectating)
            fighters[0]?.let { p1 ->
                if (!p1.isDead) inputs[0] = rawP1Input else isSpectating = isDuoMode && (fighters[2]?.isDead == false)
            }
            // Slot 1: 2P / Training dummy / AI enemy 1
            fighters[1]?.let { p2 ->
                if (!p2.isDead) {
                    inputs[1] = when (mode) {
                        GameMode.TWO_PLAYER -> rawP2Input ?: BattleInput()
                        GameMode.TRAINING -> updateTrainingDummy(dt, p2, fighters[0]!!, items, particles, texts)
                        else -> {
                            val targetSlot = findNearestEnemySlot(1, fighters) ?: 0
                            val target = fighters[targetSlot] ?: fighters[0]!!
                            val res = updateAiForSlot(1, dt, p2, target, items, particles, texts, difficulty, AllyCommand.BEBAS)
                            fighters[1] = res.updatedBot
                            res.input
                        }
                    }
                }
            }
            // Slot 2: Duo Ally AI (always autonomous: attacks nearest enemy, uses skills/ult!)
            fighters[2]?.let { p3 ->
                if (!p3.isDead) {
                    val targetSlot = findNearestEnemySlot(2, fighters) ?: 1
                    val target = fighters[targetSlot] ?: fighters[1]!!
                    val res = updateAiForSlot(2, dt, p3, target, items, particles, texts, difficulty, AllyCommand.SERANG)
                    fighters[2] = res.updatedBot
                    inputs[2] = res.input
                }
            }
            // Slot 3: Duo Enemy 2 AI (split aggro!)
            fighters[3]?.let { p4 ->
                if (!p4.isDead) {
                    val targetSlot = findSplitAggroTarget(3, fighters) ?: 0
                    val target = fighters[targetSlot] ?: fighters[0]!!
                    val res = updateAiForSlot(3, dt, p4, target, items, particles, texts, difficulty, AllyCommand.BEBAS)
                    fighters[3] = res.updatedBot
                    inputs[3] = res.input
                }
            }
        }
        // Apply Melodi reverse-control debuff & Dalang mind-control steering
        for (s in 0..3) {
            val f = fighters[s] ?: continue
            if (f.reverseTimer > 0f) inputs[s] = inputs[s].copy(moveX = -inputs[s].moveX)
            if (f.mindControlledTimer > 0f && !f.isDead && !f.isFusion) {
                val allyTarget = fighters.firstOrNull { it != null && it.slot != s && !it.isDead && it.team == f.team }
                val dirToAlly = if (allyTarget != null && allyTarget.x >= f.x) 1f else -1f
                inputs[s] = BattleInput(moveX = dirToAlly, punchPressed = Random.nextFloat() < 0.08f)
            }
            // Fear (Damar Evil S2): run away from nearest enemy, cannot attack!
            if (f.fearTimer > 0f && !f.isDead && f.bossPhase <= 1) {
                val nearest = findNearestEnemySlot(s, fighters)?.let { fighters[it] }
                val away = if (nearest != null && f.x < nearest.x) -1f else 1f
                inputs[s] = BattleInput(moveX = away)
            }
            // Hard locks: sleep, banish, kamuiHide, morvaReviving, Jusin meditating Ult!
            if (f.sleepTimer > 0f || f.banishTimer > 0f || f.kamuiHideTimer > 0f || f.morvaRevivingTimer > 0f || f.karmaUltTimer > 0f) {
                inputs[s] = BattleInput()
            }
        }
        // AI Auto-Fusion in 2v2!
        if (isDuoMode) {
            val team1Ready = !fusionUsedTeam1 && fighters[1]?.isDead == false && fighters[3]?.isDead == false && (fighters[1]?.energy ?: 0f) >= 100f && (fighters[3]?.energy ?: 0f) >= 100f
            if (team1Ready) {
                if (HeroKitExtensions.tryFuseTeam(1, fighters, particles, texts) { nextId++ }) fusionUsedTeam1 = true
            }
            val team0AiReady = (mode == GameMode.DUO_AI_VS_AI) && !fusionUsedTeam0 && fighters[0]?.isDead == false && fighters[2]?.isDead == false && (fighters[0]?.energy ?: 0f) >= 100f && (fighters[2]?.energy ?: 0f) >= 100f
            if (team0AiReady) {
                if (HeroKitExtensions.tryFuseTeam(0, fighters, particles, texts) { nextId++ }) fusionUsedTeam0 = true
            }
        }

        // Face nearest enemy
        for (s in 0..3) {
            val f = fighters[s] ?: continue
            if (f.isDead || f.freezeTimer > 0f || f.stunTimer > 0f) continue
            if (f.action != FighterAction.PUNCH && f.action != FighterAction.KICK && f.action != FighterAction.SKILL && f.action != FighterAction.ULTIMATE) {
                val targetSlot = findNearestEnemySlot(s, fighters)
                val target = targetSlot?.let { fighters[it] }
                if (target != null) fighters[s] = f.copy(facing = if (target.x >= f.x) 1 else -1)
            }
        }

        // Trigger active skills for all 4 slots (freezeTimer blocks skills! rootTimer ALLOWS skills!)
        for (s in 0..3) {
            val f = fighters[s] ?: continue
            val inp = inputs[s]
            if (f.isDead || f.freezeTimer > 0f || f.stunTimer > 0f || f.hitstunTimer > 0f || f.dashTimer > 0f || f.landingLagTimer > 0f || f.action == FighterAction.FALL) continue
            if (f.monsterId != null && f.characterId != CharacterId.BAYANGAN_EZA && f.characterId != CharacterId.KEPALA_SEKOLAH_IBLIS) continue
            val targetSlot = findNearestEnemySlot(s, fighters) ?: continue
            val target = fighters[targetSlot] ?: continue

            val skillDefCd = GameData.getCharacter(f.characterId).skills.getOrNull(
                when {
                    inp.skill1Pressed && f.skill1Cooldown <= 0f -> 0
                    inp.skill2Pressed && f.skill2Cooldown <= 0f -> 1
                    inp.skill3Pressed && f.skill3Cooldown <= 0f -> 2
                    else -> -1
                }
            )?.cooldown?.coerceAtMost(7.0f) ?: 5.0f
            val (skillSlot, cd) = when {
                inp.skill1Pressed && f.skill1Cooldown <= 0f -> 1 to skillDefCd.coerceAtMost(7.0f)
                inp.skill2Pressed && f.skill2Cooldown <= 0f -> 2 to skillDefCd.coerceAtMost(7.0f)
                inp.skill3Pressed && f.skill3Cooldown <= 0f -> 3 to skillDefCd.coerceAtMost(7.0f)
                else -> 0 to 0f
            }
            if (skillSlot > 0) {
                val handledNew = NewEightHeroesKit.handleNewHeroSkill(
                    slot = s, skillSlot = skillSlot, fighters = fighters,
                    clones = clones, projectiles = projectiles, beams = beams,
                    particles = particles, texts = texts, nextId = { nextId++ }
                )
                if (handledNew) {
                    shake = max(shake, 10f)
                    sfx?.playElementSkill(GameData.getCharacter(f.characterId).element)
                    continue
                }
                val allySlot = if (isDuoMode) when (s) { 0 -> 2; 2 -> 0; 1 -> 3; else -> 1 } else -1
                val ally = if (allySlot in 0..3) fighters[allySlot] else null
                sfx?.playElementSkill(GameData.getCharacter(f.characterId).element)
                val extRes = HeroKitExtensions.handleExtendedSkill(
                    slot = skillSlot, cStart = f.copy(
                        facing = if (target.x >= f.x) 1 else -1,
                        action = FighterAction.SKILL, actionTimer = 0f, actionDuration = 0.44f,
                        skillPhase = SkillPhase.WINDUP, skillSlotActive = skillSlot,
                        skillAnimTimer = 0f, skillAnimDuration = 0.44f,
                        energy = (f.energy + 9f * f.energyGainMult).coerceAtMost(100f)
                    ), tStart = target, ally = ally, fighters = fighters,
                    particles = particles, slashes = slashes, texts = texts,
                    projectiles = projectiles, beams = beams, clones = clones,
                    cracks = cracks, spikes = spikes, inkWalls = inkWalls,
                    blackHoles = blackHoles, sandHands = sandHands,
                    applyDmg = { df, dmg, d, heavy, col -> applyDamage(df, dmg, d, heavy, particles, texts, "-${dmg.toInt()}", customColor = col) },
                    addCombo = { atk, dealt -> addComboAndDamage(atk, dealt, texts) },
                    nextId = { nextId++ }, sfx = sfx
                )
                val res = if (extRes != null) {
                    SkillResult(extRes.first, extRes.second, extRes.third)
                } else {
                    triggerSkill(skillSlot, f, target, particles, slashes, texts, projectiles, beams, whirlpools, poisonPools, tornadoes, iceWalls, clones, cracks, spikes)
                }
                fighters[s] = when (skillSlot) {
                    1 -> res.caster.copy(skill1Cooldown = cd)
                    2 -> res.caster.copy(skill2Cooldown = cd)
                    else -> res.caster.copy(skill3Cooldown = cd)
                }
                // Gilang passive: Deru Angin counts active skills too!
                fighters[s]?.let { cur ->
                    if (cur.characterId == CharacterId.GILANG && cur.gilangWindBuffTimer <= 0f) {
                        val cnt = cur.gilangActionCount + 1
                        fighters[s] = if (cnt >= 4) {
                            texts.add(FloatingText(nextId++, "DERU ANGIN!", cur.x, cur.y + 136f, Color(0xFF2DD4BF), 0.98f))
                            cur.copy(gilangActionCount = 0, gilangWindBuffTimer = 3.0f, speedBoostTimer = max(cur.speedBoostTimer, 3.0f))
                        } else cur.copy(gilangActionCount = cnt)
                    }
                }
                fighters[targetSlot] = res.target
                shake = max(shake, res.shake)
            }
        }

        // Update physics / movement / gravity for all 4 slots
        for (s in 0..3) {
            val f = fighters[s] ?: continue
            if (!f.isDead) {
                val updated = updateFighter(f, inputs[s], dt, particles)
                // Dash MUST stop immediately when hitting an arena wall or an opponent (never pass through!)
                fighters[s] = if (updated.dashTimer > 0f) {
                    val hitWall = (updated.vx < 0f && updated.x <= worldMinX + 0.5f) ||
                        (updated.vx > 0f && updated.x >= worldMaxX - 0.5f)
                    val hitEnemy = fighters.any { other ->
                        other != null && other.slot != s && !other.isDead && other.team != updated.team &&
                            abs(other.x - updated.x) <= 50f && abs(other.y - updated.y) < 58f &&
                            (other.x - updated.x) * updated.vx > 0f
                    }
                    if (hitWall || hitEnemy) {
                        val clampedX = if (hitEnemy) {
                            val blocker = fighters.first { other ->
                                other != null && other.slot != s && !other.isDead && other.team != updated.team &&
                                    abs(other.x - updated.x) <= 50f && abs(other.y - updated.y) < 58f &&
                                    (other.x - updated.x) * updated.vx > 0f
                            }!!
                            if (updated.vx > 0f) (blocker.x - 48f).coerceIn(worldMinX, worldMaxX)
                            else (blocker.x + 48f).coerceIn(worldMinX, worldMaxX)
                        } else updated.x
                        updated.copy(x = clampedX, vx = 0f, dashTimer = 0f, action = if (updated.y > 2f) FighterAction.JUMP else FighterAction.IDLE)
                    } else updated
                } else updated
            }
        }

        // Update arena hazards (whirlpools, poison pools, tornadoes, ice walls, clones, projectiles) with team awareness!
        updateHazards(dt, fighters, whirlpools, poisonPools, tornadoes, iceWalls, clones, projectiles, particles, slashes, texts).also { shake = max(shake, it) }

        // Boss minions
        if (minions.isNotEmpty()) {
            val target = fighters[0]!!
            val mIter = minions.listIterator()
            while (mIter.hasNext()) {
                val m = mIter.next()
                val dir = if (target.x >= m.x) 1 else -1
                var my = m.y; var vy = m.vy; var newJumpCd = m.jumpCooldown - dt
                if (my <= 1f && newJumpCd <= 0f) { vy = 430f; newJumpCd = 1.6f + Random.nextFloat() * 0.8f }
                vy -= gravity * dt; my = max(0f, my + vy * dt); if (my <= 0f) vy = 0f
                val mx = (m.x + dir * 130f * dt).coerceIn(worldMinX, worldMaxX)
                var newAtkCd = m.attackCooldown - dt
                if (abs(target.x - mx) < 42f && abs(target.y - my) < 50f && newAtkCd <= 0f) {
                    newAtkCd = 1.25f
                    fighters[0] = applyDamage(fighters[0]!!, 22f, dir, false, particles, texts, "KECOA -22", blocked = fighters[0]!!.isBlocking)
                    sfx?.playPunch()
                }
                mIter.set(m.copy(x = mx, y = my, vy = vy, facing = dir, attackCooldown = newAtkCd, jumpCooldown = newJumpCd, hitFlashTimer = max(0f, m.hitFlashTimer - dt), animPhase = m.animPhase + dt * 12f))
            }
        }

        // Fighter spacing between living fighters
        for (i in 0..3) {
            for (j in (i + 1)..3) {
                val a = fighters[i] ?: continue
                val b = fighters[j] ?: continue
                if (a.isDead || b.isDead) continue
                val distX = b.x - a.x
                val minSpacing = 48f
                if (abs(distX) < minSpacing && abs(a.y - b.y) < 55f) {
                    val push = (minSpacing - abs(distX)) * 0.5f
                    val dir = if (distX >= 0f) 1f else -1f
                    fighters[i] = a.copy(x = (a.x - dir * push).coerceIn(worldMinX, worldMaxX))
                    fighters[j] = b.copy(x = (b.x + dir * push).coerceIn(worldMinX, worldMaxX))
                }
            }
        }

        // Ultimate triggers (0.5s freeze cut-in first, then execute!)
        for (s in 0..3) {
            val f = fighters[s] ?: continue
            val executingPending = pendingUltSlot == s
            if (!executingPending && (f.isDead || !inputs[s].ultimatePressed || !canTriggerUltimate(f))) continue
            if (executingPending && f.isDead) {
                pendingUltSlot = -1
                continue
            }
            val targetSlot = findNearestEnemySlot(s, fighters) ?: run {
                if (executingPending) pendingUltSlot = -1
                continue
            }
            val target = fighters[targetSlot] ?: continue
            val allySlot = if (isDuoMode) when (s) { 0 -> 2; 2 -> 0; 1 -> 3; else -> 1 } else -1
            val ally = if (allySlot in 0..3) fighters[allySlot] else null
            val def = GameData.getCharacter(f.characterId)

            // Phase 1: Start 0.5s full-screen freeze cut-in before executing the Ultimate!
            if (!executingPending && pendingUltSlot == -1) {
                pendingUltSlot = s
                sfx?.playElementUlt(def.element)
                snapshot = snapshot.copy(
                    ultimateCutInTimer = 0.50f,
                    ultimateCutInDuration = 0.50f,
                    ultimateCasterSlot = s,
                    ultimateCasterChar = f.characterId,
                    ultimateCasterSkinRarity = f.skinRarity,
                    ultimateCasterColor = f.auraColor,
                    ultimateTitle = def.ultimateName
                )
                return
            }

            // Phase 2: Cut-in finished — execute the Ultimate!
            pendingUltSlot = -1
            if (f.characterId in NewEightHeroesKit.NEW_EIGHT_SET) {
                fighters[s] = f.copy(
                    energy = 0f, action = FighterAction.ULTIMATE, actionTimer = 0f,
                    actionDuration = 0.78f, ultCutsceneTimer = 1.25f, usedUltimateThisMatch = true,
                    vx = 0f
                )
                NewEightHeroesKit.handleNewHeroUltimate(
                    slot = s, fighters = fighters, clones = clones, projectiles = projectiles,
                    beams = beams, particles = particles, texts = texts, nextId = { nextId++ }
                )
                sfx?.playElementUlt(def.element)
                if (s == 0 && mode != GameMode.AI_VS_AI && mode != GameMode.DUO_AI_VS_AI) totalUltimatesByPlayer++
                ultOverlayTimer = 1.25f
                ultCasterSlot = s
                ultCasterChar = f.characterId
                ultCasterRarity = f.skinRarity
                ultCasterColor = f.auraColor
                ultTitle = def.ultimateName
                shake = 22f
                bannerText = def.ultimateName
                break
            }
            val extUlt = HeroKitExtensions.handleExtendedUltimate(
                cStart = f.copy(
                    energy = 0f, action = FighterAction.ULTIMATE, actionTimer = 0f,
                    actionDuration = 0.78f, ultCutsceneTimer = 1.25f, usedUltimateThisMatch = true,
                    vx = 0f
                ),
                tStart = target, ally = ally, fighters = fighters,
                particles = particles, slashes = slashes, texts = texts,
                clones = clones, cracks = cracks, blackHoles = blackHoles,
                applyDmg = { df, dmg, d, heavy, col -> applyDamage(df, dmg, d, heavy, particles, texts, "-${dmg.toInt()}", isUltimate = true, customColor = col, maxCap = 1050f, scaleForRoster = false) },
                addCombo = { atk, dealt -> addComboAndDamage(atk, dealt, texts) },
                nextId = { nextId++ }
            )
            val res = if (extUlt != null) {
                sfx?.playElementUlt(def.element)
                UltResult(extUlt.first, extUlt.second, 1.25f, def.ultimateName)
            } else {
                triggerUltimate(f, target, particles, slashes, texts, cracks, bolts, chains, spikes)
            }
            fighters[s] = res.caster
            fighters[targetSlot] = res.target
            if (s == 0 && mode != GameMode.AI_VS_AI && mode != GameMode.DUO_AI_VS_AI) totalUltimatesByPlayer++
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = s
            ultCasterChar = f.characterId
            ultCasterRarity = f.skinRarity
            ultCasterColor = f.auraColor
            ultTitle = res.title
            shake = 20f
            if (f.skinRarity == SkinRarity.ELITE) nextEliteFlash = 0.42f
            bannerText = res.title
            break
        }

        // Melee hitboxes for all living fighters
        for (s in 0..3) {
            val attacker = fighters[s] ?: continue
            if (attacker.isDead) continue
            val targetSlot = findNearestEnemySlot(s, fighters) ?: continue
            val defender = fighters[targetSlot] ?: continue
            val res = resolveAttackHit(attacker, defender, particles, slashes, texts, desks, if (s == 0) minions else mutableListOf(), cracks, clones)
            fighters[s] = res.attacker
            fighters[targetSlot] = res.defender
            shake = max(shake, res.shake)
        }

        // Update items (Nasi Kantin max heal 150!)
        itemSpawnTimer -= dt
        if (itemSpawnTimer <= 0f && mode != GameMode.TRAINING) {
            itemSpawnTimer = itemSpawnInterval
            if (items.size < 2) {
                val chosen = ItemType.entries.random()
                val spawnX = Random.nextFloat() * (worldMaxX - worldMinX - 180f) + worldMinX + 90f
                items.add(ArenaItem(nextId++, chosen, spawnX, 0f))
                spawnBurst(particles, spawnX, 26f, Color(chosen.colorHex), 10)
            }
        }
        val itemIter = items.listIterator()
        while (itemIter.hasNext()) {
            val item = itemIter.next()
            var consumed = false
            for (s in 0..3) {
                val f = fighters[s] ?: continue
                if (f.isDead || f.monsterId != null) continue
                if (abs(item.x - f.x) < 48f && f.y < 75f) {
                    val oppSlot = findNearestEnemySlot(s, fighters)
                    val opp = oppSlot?.let { fighters[it] } ?: fighters[1]!!
                    fighters[s] = applyItemEffect(item, f, opp, particles, texts, projectiles)
                    sfx?.playItem()
                    consumed = true
                    break
                }
            }
            if (consumed) itemIter.remove() else itemIter.set(item.copy(bobPhase = item.bobPhase + dt * 4f))
        }

        // Reset combo if enemy recovered
        for (s in 0..3) {
            val f = fighters[s] ?: continue
            val opp = findNearestEnemySlot(s, fighters)?.let { fighters[it] }
            if (opp != null && opp.hitstunTimer <= 0f && opp.stunTimer <= 0f && opp.freezeTimer <= 0f && f.comboCount > 0) {
                fighters[s] = f.copy(comboCount = 0)
            }
        }

        // Training mode infinite HP & live DPS
        var trainingDps = snapshot.trainingDps
        if (mode == GameMode.TRAINING) {
            fighters[0] = fighters[0]?.let { if (it.hp < it.maxHp * 0.4f) it.copy(hp = it.maxHp) else it }
            fighters[1] = fighters[1]?.let { if (it.hp < it.maxHp * 0.35f) it.copy(hp = it.maxHp) else it }
            trainingHitLog.removeAll { elapsed - it.first > 3.0f }
            val sum = trainingHitLog.sumOf { it.second }
            trainingDps = (sum / 3.0f).toInt()
        }

        // Record rich ReplayFrame every 0.12s (for JSON persistence) AND full BattleSnapshot every 0.06s (for exact 1:1 playback!)
        replayAccum += dt
        if (replayAccum >= 0.12f && mode != GameMode.TRAINING && replayFrames.size < 500) {
            replayAccum = 0f
            val a = fighters[0]!!
            val b = fighters[1]!!
            replayFrames.add(
                ReplayFrame(
                    t = elapsed,
                    p1 = toReplayFighter(a),
                    p2 = toReplayFighter(b),
                    p3 = fighters[2]?.let { toReplayFighter(it) },
                    p4 = fighters[3]?.let { toReplayFighter(it) },
                    isUltMoment = ultOverlayTimer > 0f,
                    banner = if (ultOverlayTimer > 0f) ultTitle else "",
                    ultCasterSlot = ultCasterSlot,
                    ultCasterChar = ultCasterChar,
                    ultTitle = if (ultOverlayTimer > 0f) ultTitle else ""
                )
            )
        }
        snapshotAccum += dt
        if (snapshotAccum >= 0.06f && mode != GameMode.TRAINING && recordedSnapshots.size < 1000) {
            snapshotAccum = 0f
            recordedSnapshots.add(snapshot)
        }

        // Mark dead fighters (and disappear Caca summons if Caca dies! If Fusion dies, both stay dead!)
        for (s in 0..3) {
            val f = fighters[s] ?: continue
            if (f.hp <= 0f && !f.isDead && mode != GameMode.TRAINING) {
                fighters[s] = f.copy(isDead = true, hp = 0f, action = FighterAction.FALL, vx = -f.facing * 180f, vy = 220f)
                // Defeat spirit smoke puffs & soul sparks (instead of vanishing blankly or lying flat!)
                for (i in 0..17) {
                    val ang = Random.nextFloat() * PI.toFloat() * 2f
                    val spd = 45f + Random.nextFloat() * 145f
                    val isSoulSpark = i % 3 == 0
                    particles.add(
                        Particle(
                            x = f.x + (Random.nextFloat() - 0.5f) * 32f,
                            y = f.y + 38f + (Random.nextFloat() - 0.5f) * 46f,
                            vx = cos(ang) * spd * 0.65f,
                            vy = 55f + Random.nextFloat() * 120f,
                            color = if (isSoulSpark) f.auraColor else Color(0xFFC4B5FD),
                            size = if (isSoulSpark) 5f + Random.nextFloat() * 4f else 11f + Random.nextFloat() * 8f,
                            life = if (isSoulSpark) 0.72f else 0.95f,
                            maxLife = if (isSoulSpark) 0.72f else 0.95f
                        )
                    )
                }
                if (f.characterId == CharacterId.CACA) {
                    clones.removeAll { it.ownerSlot == s && it.kind == "CACA_SUMMON" }
                }
                f.monsterId?.let { monstersDefeatedThisMatch++; defeatedMonsterIds.add(it) }
                if (s == 0 && isDuoMode && fighters[2]?.isDead == false) isSpectating = true
            }
        }

        if (ultOverlayTimer <= 0f && bannerText == ultTitle && bannerText.isNotEmpty()) bannerText = ""

        // Check Survival / Boss Rush wave transition OR KO!
        val team0Alive = (fighters[0]?.isDead == false) || (fighters[2]?.isDead == false)
        val team1Alive = (fighters[1]?.isDead == false) || (fighters[3]?.isDead == false)
        val timeUp = mode != GameMode.TRAINING && roundTimer <= 0f

        if (mode == GameMode.SURVIVAL && !team1Alive && team0Alive) {
            // Advance survival wave: heal 15%, KEEP energy & cooldowns!
            survivalKills++
            survivalWaveNum++
            val nextMonster = MonsterCatalog.pickForSurvivalWave(survivalWaveNum)
            currentP2MonsterId = nextMonster.id
            defeatedMonsterIds.add(nextMonster.id)
            val p1 = fighters[0]!!
            val healedHp = (p1.hp + p1.maxHp * 0.15f).coerceAtMost(p1.maxHp)
            fighters[0] = p1.copy(hp = healedHp, x = 260f, y = 0f, vx = 0f, vy = 0f)
            fighters[1] = createFighter(1, 1, nextMonster.mappedCharacterId, nextMonster.id, "", StatUpgrade(), 760f, -1, 0, 0, 0)
            roundTimer = 90f
            bannerText = if (survivalWaveNum % 10 == 0) "ELITE! GELOMBANG $survivalWaveNum" else "GELOMBANG $survivalWaveNum"
            texts.add(FloatingText(nextId++, "+15% HP!", p1.x, 140f, Color(0xFF4ADE80), 1.3f, 1.4f, 1.4f))
            sfx?.playRoundStart()
        } else if (mode == GameMode.BOSS_RUSH && !team1Alive && team0Alive) {
            if (bossRushIdx + 1 < bossRushLineup.size) {
                bossRushIdx++
                val nextBoss = bossRushLineup[bossRushIdx]
                currentP2MonsterId = nextBoss.id
                defeatedMonsterIds.add(nextBoss.id)
                val p1 = fighters[0]!!
                val healedHp = (p1.hp + p1.maxHp * 0.30f).coerceAtMost(p1.maxHp)
                fighters[0] = p1.copy(hp = healedHp, x = 260f, y = 0f, vx = 0f, vy = 0f)
                fighters[1] = createFighter(1, 1, nextBoss.mappedCharacterId, nextBoss.id, "", StatUpgrade(), 760f, -1, 0, 0, 0, isBossEncounter = nextBoss.tier == MonsterTier.BOS)
                eliteBigMoveUsed[1] = false
                roundTimer = 120f
                bannerText = "BOS ${bossRushIdx + 1}/8: ${nextBoss.name}"
                texts.add(FloatingText(nextId++, "+30% HP!", p1.x, 140f, Color(0xFF4ADE80), 1.3f, 1.4f, 1.4f))
                sfx?.playRoundStart()
            } else {
                sfx?.playKo(); clearQueues()
                fighters[0] = fighters[0]!!.copy(roundWins = 1)
                bannerText = "BOSS RUSH TAMAT!"
                phase = RoundPhase.ROUND_END; phaseTimer = 1.4f
            }
        } else if (mode != GameMode.TRAINING && (!team0Alive || !team1Alive || timeUp)) {
            sfx?.playKo(); shake = 18f; clearQueues()
            val t0Hp = (fighters[0]?.hp ?: 0f) + (fighters[2]?.hp ?: 0f)
            val t1Hp = (fighters[1]?.hp ?: 0f) + (fighters[3]?.hp ?: 0f)
            val team0Won = when {
                !team1Alive && team0Alive -> true
                !team0Alive && team1Alive -> false
                else -> t0Hp >= t1Hp
            }
            if (team0Won) {
                fighters[0] = fighters[0]!!.copy(roundWins = fighters[0]!!.roundWins + 1)
                bannerText = if (!team1Alive) "K.O." else "WAKTU HABIS!"
            } else {
                fighters[1] = fighters[1]!!.copy(roundWins = fighters[1]!!.roundWins + 1)
                bannerText = if (!team0Alive) "K.O." else "WAKTU HABIS!"
            }
            if (!team0Alive || !team1Alive) {
                koSlowMoTimer = 1.0f
                phaseTimer = 1.8f
            } else {
                phaseTimer = 1.4f
            }
            phase = RoundPhase.ROUND_END
        }

        snapshot = snapshot.copy(
            p1 = fighters[0]!!, p2 = fighters[1]!!, p3 = fighters[2], p4 = fighters[3],
            isSpectating = isSpectating,
            survivalWave = survivalWaveNum,
            survivalKills = survivalKills,
            bossRushIndex = bossRushIdx,
            trainingDps = trainingDps,
            roundTimer = roundTimer, roundPhase = phase, phaseTimer = phaseTimer,
            bannerText = bannerText,
            ultimateOverlayTimer = ultOverlayTimer,
            ultimateOverlayDuration = if (ultOverlayTimer > 0f) snapshot.ultimateOverlayDuration.coerceAtLeast(ultOverlayTimer) else 1.2f,
            ultimateCutInTimer = ultCutInTimer,
            ultimateCasterSlot = ultCasterSlot,
            ultimateCasterChar = ultCasterChar,
            ultimateCasterSkinRarity = ultCasterRarity,
            ultimateCasterColor = ultCasterColor,
            ultimateTitle = ultTitle,
            ultimateWaveProgress = ultWaveProgress,
            eliteFlashTimer = nextEliteFlash,
            cameraZoom = camZoom,
            cameraFocusX = camFocusX,
            screenShake = shake,
            elapsedMatchTime = elapsed,
            items = items,
            projectiles = projectiles,
            beams = beams,
            whirlpools = whirlpools,
            poisonPools = poisonPools,
            tornadoes = tornadoes,
            iceWalls = iceWalls,
            clones = clones,
            chains = chains,
            spikes = spikes,
            minions = minions,
            cracks = cracks,
            bolts = bolts,
            particles = particles,
            slashes = slashes,
            floatingTexts = texts,
            desks = desks,
            inkWalls = inkWalls,
            blackHoles = blackHoles,
            sandHands = sandHands,
            dalangPuppets = HeroKitExtensions.buildDalangPuppets(fighters, elapsed),
            canFuseTeam0 = isDuoMode && !fusionUsedTeam0 && fighters[0]?.isDead == false && fighters[2]?.isDead == false && (fighters[0]?.energy ?: 0f) >= 100f && (fighters[2]?.energy ?: 0f) >= 100f,
            canFuseTeam1 = isDuoMode && !fusionUsedTeam1 && fighters[1]?.isDead == false && fighters[3]?.isDead == false && (fighters[1]?.energy ?: 0f) >= 100f && (fighters[3]?.energy ?: 0f) >= 100f,
            fusionUsedTeam0 = fusionUsedTeam0,
            fusionUsedTeam1 = fusionUsedTeam1,
            mugenMoonGlobalTimer = fighters.maxOfOrNull { it?.mugenMoonTimer ?: 0f } ?: 0f,
            shinjuBgGlobalTimer = fighters.maxOfOrNull { it?.shinjuUltTimer ?: 0f } ?: 0f,
            buddhaBgGlobalTimer = fighters.maxOfOrNull { if ((it?.buddhaHitsLeft ?: 0) > 0) 1.5f else 0f } ?: 0f
        )
    }

    private fun findNearestEnemySlot(slot: Int, fighters: Array<FighterState?>): Int? {
        val me = fighters[slot] ?: return null
        var bestSlot: Int? = null
        var bestDist = Float.MAX_VALUE
        for (i in 0..3) {
            val other = fighters[i] ?: continue
            if (other.isDead || other.team == me.team || NewEightHeroesKit.isUntargetable(other)) continue
            // Deprioritize meditating Jusin if another teammate is alive!
            val d = abs(other.x - me.x) + if (other.characterId == CharacterId.JUSIN && other.karmaUltTimer > 0f) 9000f else 0f
            if (d < bestDist) { bestDist = d; bestSlot = i }
        }
        return bestSlot
    }

    private fun findSplitAggroTarget(slot: Int, fighters: Array<FighterState?>): Int? {
        val me = fighters[slot] ?: return null
        // Enemy 2 prefers player's ally (slot 2) if alive to split aggro naturally!
        val ally = fighters[2]
        if (ally != null && !ally.isDead && ally.team != me.team) return 2
        return findNearestEnemySlot(slot, fighters)
    }

    private fun processPendingQueues(
        dt: Float, fighters: Array<FighterState?>,
        particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>, bolts: MutableList<LightningBolt>,
        projectiles: MutableList<ArenaProjectile>, currentShake: Float
    ): Float {
        var shake = currentShake
        if (pendingLightningStrikes > 0) {
            pendingLightningTimer -= dt
            if (pendingLightningTimer <= 0f) {
                pendingLightningTimer = 0.21f; pendingLightningStrikes--
                val c = fighters.getOrNull(pendingLightningCasterSlot)
                val tSlot = c?.let { findNearestEnemySlot(it.slot, fighters) }
                val t = tSlot?.let { fighters[it] }
                if (c != null && t != null) {
                    val dmg = (245f * c.damageBonusMult).coerceAtMost(262f)
                    bolts.add(LightningBolt(t.x + (Random.nextFloat() - 0.5f) * 26f, 0.34f, 0.34f, Random.nextInt(), pendingLightningColor))
                    fighters[tSlot] = applyDamage(t, dmg, t.facing * -1, true, particles, texts, "⚡ -${dmg.toInt()}", isUltimate = true, scaleForRoster = false, maxCap = 500f, sourceKey = "dewi_ult", castId = pendingLightningCastId)
                    fighters[c.slot] = addComboAndDamage(c, dmg.toInt(), texts)
                    spawnBurst(particles, t.x, t.y + 40f, pendingLightningColor, 14)
                    sfx?.playUltHit(); shake = max(shake, 12f)
                }
            }
        }
        if (pendingClaws > 0) {
            pendingClawTimer -= dt
            if (pendingClawTimer <= 0f) {
                pendingClawTimer = 0.14f; pendingClaws--
                val c = fighters.getOrNull(pendingClawCasterSlot)
                val tSlot = c?.let { findNearestEnemySlot(it.slot, fighters) }
                val t = tSlot?.let { fighters[it] }
                if (c != null && t != null) {
                    slashes.add(SlashEffect(c.x + c.facing * 76f, c.y + 62f, c.facing, c.auraColor, true, false, 0.26f, 0.26f, style = "CLAW", scale = 1.15f))
                    if (abs(t.x - c.x) < 205f) {
                        val dmg = 38f * c.damageBonusMult // 3x38 = 114 total (<=120!)
                        fighters[tSlot] = applyDamage(t, dmg, c.facing, false, particles, texts, "-${dmg.toInt()}", customColor = c.auraColor, sourceKey = "eza_claw", castId = pendingClawCastId)
                        fighters[c.slot] = addComboAndDamage(c, dmg.toInt(), texts)
                        sfx?.playSkillHit(); shake = max(shake, 7f)
                    }
                }
            }
        }
        if (pendingTenSlashes > 0) {
            pendingTenSlashTimer -= dt
            if (pendingTenSlashTimer <= 0f) {
                pendingTenSlashTimer = 0.08f; pendingTenSlashes--
                val c = fighters.getOrNull(pendingTenSlashCasterSlot)
                val tSlot = c?.let { findNearestEnemySlot(it.slot, fighters) }
                val t = tSlot?.let { fighters[it] }
                if (c != null && t != null) {
                    val side = if (pendingTenSlashes % 2 == 0) 1 else -1
                    val dashX = (t.x - side * 52f).coerceIn(worldMinX, worldMaxX)
                    slashes.add(SlashEffect(t.x, t.y + 60f, side, c.auraColor, true, true, 0.22f, 0.22f, style = "CROSS", scale = 0.95f))
                    // Buffed multi-hit: 10 * 34 = 340 pre-mult * 0.7 = 238 total scaled!
                    val dmg = (98f * c.damageBonusMult).coerceAtMost(105f)
                    fighters[tSlot] = applyDamage(t, dmg, side, pendingTenSlashes == 0, particles, texts, "-${dmg.toInt()}", isUltimate = true, customColor = c.auraColor, maxCap = 500f, scaleForRoster = false, sourceKey = "gilang_ult", castId = pendingTenSlashCastId)
                    fighters[c.slot] = addComboAndDamage(c.copy(x = dashX, facing = side, spiritLunge = 1f), dmg.toInt(), texts)
                    sfx?.playUltHit(); shake = max(shake, 11f)
                }
            }
        }
        if (pendingStonePunches > 0) {
            pendingStonePunchTimer -= dt
            if (pendingStonePunchTimer <= 0f) {
                pendingStonePunchTimer = if (pendingStonePunches > 8) 0.06f else 0.09f; pendingStonePunches--
                val c = fighters.getOrNull(pendingStonePunchCasterSlot)
                val tSlot = c?.let { findNearestEnemySlot(it.slot, fighters) }
                val t = tSlot?.let { fighters[it] }
                if (c != null && t != null) {
                    slashes.add(SlashEffect(c.x + c.facing * 72f, c.y + 58f, c.facing, c.auraColor, false, false, 0.2f, 0.2f, style = "FIST", scale = 0.85f))
                    if (abs(t.x - c.x) < 210f) {
                        val isUlt = pendingStonePunchDmg == 17.5f
                        val scale = if (isUlt) 0.70f else 1.0f
                        val dmg = if (isUlt) (48.75f * c.damageBonusMult).coerceAtMost(52.5f)
                            else (pendingStonePunchDmg * c.damageBonusMult * scale).coerceAtMost(400f)
                        fighters[tSlot] = applyDamage(t, dmg, c.facing, pendingStonePunches == 0, particles, texts, "-${dmg.toInt()}", isUltimate = isUlt, scaleForRoster = !isUlt, customColor = c.auraColor, sourceKey = if (isUlt) "kian_ult" else "kian_s1", castId = pendingStonePunchCastId)
                        fighters[c.slot] = addComboAndDamage(c.copy(spiritLunge = 0.9f), dmg.toInt(), texts)
                        spawnBurst(particles, t.x, t.y + 54f, c.auraColor, 6, isDebris = true)
                        if (isUlt) sfx?.playUltHit() else sfx?.playSkillHit(); shake = max(shake, if (isUlt) 10f else 7f)
                    }
                }
            }
        }
        // Sinta Ulti: spawn follow-up wide homing Tsunami waves!
        if (pendingSintaWaves > 0) {
            pendingSintaWaveTimer -= dt
            if (pendingSintaWaveTimer <= 0f) {
                pendingSintaWaves--
                pendingSintaWaveTimer = 0.16f
                val c = fighters.getOrNull(pendingSintaCasterSlot)
                val tSlot = c?.let { findNearestEnemySlot(it.slot, fighters) }
                val t = tSlot?.let { fighters[it] }
                if (c != null && !c.isDead && t != null) {
                    val dir = if (t.x >= c.x) 1 else -1
                    val waveDmg = 350f * c.damageBonusMult
                    projectiles.add(
                        ArenaProjectile(
                            id = nextId++,
                            kind = ProjectileKind.TSUNAMI_WAVE,
                            ownerSlot = c.slot,
                            ownerTeam = c.team,
                            x = (c.x + dir * 48f).coerceIn(worldMinX, worldMaxX),
                            y = max(36f, t.y + 42f).coerceAtMost(140f),
                            vx = dir * 790f,
                            vy = 0f,
                            damage = waveDmg,
                            color = SintaCyan,
                            radius = 64f,
                            life = 1.6f,
                            pierce = true,
                            knockHeavy = true,
                            applySlow = true
                        )
                    )
                    sfx?.playDash()
                    shake = max(shake, 11f)
                }
            }
        }
        return shake
    }

    private fun updateHazards(
        dt: Float, fighters: Array<FighterState?>,
        whirlpools: MutableList<WhirlpoolEffect>, poisonPools: MutableList<PoisonPool>,
        tornadoes: MutableList<TornadoEffect>, iceWalls: MutableList<IceWallEffect>,
        clones: MutableList<CloneEntity>, projectiles: MutableList<ArenaProjectile>,
        particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>
    ): Float {
        var shake = 0f
        val wIter = whirlpools.listIterator()
        while (wIter.hasNext()) {
            val wp = wIter.next(); val life = wp.life - dt
            if (life <= 0f) wIter.remove() else {
                var tick = wp.tickAcc + dt
                val doTick = tick >= 0.45f
                if (doTick) tick -= 0.45f
                val casterMult = fighters.getOrNull(wp.ownerSlot)?.damageBonusMult ?: 1f
                for (s in 0..3) {
                    val t = fighters[s] ?: continue
                    if (t.isDead || t.team == wp.ownerTeam) continue
                    val pullDir = if (wp.x >= t.x) 1f else -1f
                    val pulledX = (t.x + pullDir * 130f * dt).coerceIn(worldMinX, worldMaxX)
                    if (doTick && abs(t.x - wp.x) < 165f) {
                        val dmg = 34f * casterMult
                        fighters[s] = applyDamage(t.copy(x = pulledX), dmg, pullDir.toInt(), false, particles, texts, "PUSAR -${dmg.toInt()}", customColor = wp.color)
                        fighters.getOrNull(wp.ownerSlot)?.let { fighters[wp.ownerSlot] = addComboAndDamage(it, dmg.toInt(), texts) }
                    } else fighters[s] = t.copy(x = pulledX)
                }
                wIter.set(wp.copy(life = life, tickAcc = tick))
            }
        }
        val ppIter = poisonPools.listIterator()
        while (ppIter.hasNext()) {
            val pool = ppIter.next(); val life = pool.life - dt
            if (life <= 0f) ppIter.remove() else {
                var tick = pool.tickAcc + dt
                val doTick = tick >= 0.55f
                if (doTick) tick -= 0.55f
                val casterMult = fighters.getOrNull(pool.ownerSlot)?.damageBonusMult ?: 1f
                if (doTick) {
                    for (s in 0..3) {
                        val t = fighters[s] ?: continue
                        if (t.isDead || t.team == pool.ownerTeam) continue
                        if (abs(t.x - pool.x) < 110f && t.y < 60f) {
                            val dmg = 18f * casterMult
                            fighters[s] = applyDamage(t, dmg, t.facing * -1, false, particles, texts, "RACUN -${dmg.toInt()}", customColor = Color(0xFF4ADE80)).copy(poisonTimer = 3.0f)
                        }
                    }
                }
                ppIter.set(pool.copy(life = life, tickAcc = tick))
            }
        }
        val tIter = tornadoes.listIterator()
        while (tIter.hasNext()) {
            val tor = tIter.next(); val life = tor.life - dt; val nx = tor.x + tor.vx * dt
            if (life <= 0f || nx < 30f || nx > 970f) tIter.remove() else {
                var tick = tor.tickAcc + dt
                val doTick = tick >= 0.35f
                if (doTick) tick -= 0.35f
                val casterMult = fighters.getOrNull(tor.ownerSlot)?.damageBonusMult ?: 1f
                if (doTick) {
                    for (s in 0..3) {
                        val t = fighters[s] ?: continue
                        if (t.isDead || t.team == tor.ownerTeam) continue
                        if (abs(t.x - nx) < 70f) {
                            val dmg = 18f * casterMult
                            fighters[s] = applyDamage(t, dmg, if (tor.vx >= 0) 1 else -1, false, particles, texts, "ANGIN -${dmg.toInt()}", customColor = tor.color).copy(vy = 260f)
                        }
                    }
                }
                tIter.set(tor.copy(x = nx, life = life, tickAcc = tick))
            }
        }
        val iwIter = iceWalls.listIterator()
        while (iwIter.hasNext()) {
            val wall = iwIter.next(); val life = wall.life - dt
            if (life <= 0f) iwIter.remove() else {
                for (s in 0..3) {
                    val enemy = fighters[s] ?: continue
                    if (enemy.isDead || enemy.team == wall.ownerTeam) continue
                    if (abs(enemy.x - wall.x) < 42f && enemy.y < 95f) {
                        val push = if (enemy.x >= wall.x) 1 else -1
                        fighters[s] = applyDamage(enemy.copy(x = (wall.x + push * 52f).coerceIn(worldMinX, worldMaxX), slowTimer = max(enemy.slowTimer, 2.5f)), 24f, push, false, particles, texts, "BEKU -24", customColor = wall.color)
                    }
                }
                iwIter.set(wall.copy(life = life))
            }
        }
        val clIter = clones.listIterator()
        while (clIter.hasNext()) {
            val cl = clIter.next(); val life = cl.life - dt
            if (life <= 0f || cl.hp <= 0f) {
                // Kira passive: Pecahan Kaca — dying mirror damages nearest enemy for 70 dmg!
                if (cl.kind == "KIRA_MIRROR") {
                    val eSlot = fighters.indices.filter { s ->
                        val f = fighters[s]; f != null && !f.isDead && f.team != cl.ownerTeam && !NewEightHeroesKit.isUntargetable(f)
                    }.minByOrNull { s -> abs((fighters[s]?.x ?: 0f) - cl.x) }
                    if (eSlot != null && abs((fighters[eSlot]?.x ?: 0f) - cl.x) < 280f) {
                        val e = fighters[eSlot]!!
                        fighters[eSlot] = applyDamage(e, 70f, if (e.x >= cl.x) 1 else -1, false, particles, texts, "KACA -70", customColor = Color(0xFFE2E8F0))
                        spawnBurst(particles, cl.x, cl.y + 45f, Color(0xFFE2E8F0), 10)
                    }
                }
                // Caca passive: Hoki — expiring/dying summon reduces S2 & S3 cooldowns by 2.5s!
                if (cl.kind == "CACA_SUMMON") {
                    val owner = fighters.getOrNull(cl.ownerSlot)
                    if (owner != null && !owner.isDead && owner.characterId == CharacterId.CACA) {
                        fighters[cl.ownerSlot] = owner.copy(
                            skill2Cooldown = max(0f, owner.skill2Cooldown - 2.5f),
                            skill3Cooldown = max(0f, owner.skill3Cooldown - 2.5f)
                        )
                        texts.add(FloatingText(nextId++, "HOKI -2.5s CD!", owner.x, owner.y + 136f, GoldCoin, 0.92f))
                    }
                }
                clIter.remove()
            } else {
                val targetSlot = fighters.indices.filter { s ->
                    val f = fighters[s]; f != null && !f.isDead && f.team != cl.ownerTeam && !NewEightHeroesKit.isUntargetable(f)
                }.minByOrNull { s -> abs((fighters[s]?.x ?: 0f) - cl.x) }
                val tgt = targetSlot?.let { fighters[it] }
                val ownerDead = fighters.getOrNull(cl.ownerSlot)?.isDead == true
                if (ownerDead && cl.kind in NewEightHeroesKit.SUMMON_KINDS) { clIter.remove(); continue }
                val isPersistent = cl.kind == "CACA_SUMMON" || cl.kind == "KIRA_MIRROR" || cl.kind == "INK_WOLF" ||
                    cl.kind == "MORVA_ANGEL"
                val nextVx = if (isPersistent && tgt != null) {
                    val d = tgt.x - cl.x
                    if (abs(d) > (if (cl.kind == "CACA_SUMMON" && !HeroKitExtensions.isTankSummon(cl)) 110f else 46f)) (if (d >= 0) 1f else -1f) * (if (cl.kind == "MORVA_ANGEL") 245f else 210f) else 0f
                } else cl.vx
                val nextFacing = if (tgt != null) (if (tgt.x >= cl.x) 1 else -1) else cl.facing
                val nx = (cl.x + nextVx * dt).coerceIn(worldMinX, worldMaxX)
                val ny = if (cl.kind == "MORVA_ANGEL") 72f + sin((life * 5f + cl.id).toDouble()).toFloat() * 14f else max(0f, cl.y + cl.vy * dt)
                var atkCd = max(0f, cl.attackCooldown - dt)
                var skCd = max(0f, cl.skillCooldown - dt)
                var hitApplied = cl.hitApplied
                var ultUsed = cl.ultUsed
                val reach = if (cl.kind == "CACA_SUMMON" && !HeroKitExtensions.isTankSummon(cl)) 125f else 68f
                val ctrlTimer = max(0f, cl.controlledTimer - dt)
                val canAttack = if (isPersistent) atkCd <= 0f else !hitApplied
                if (canAttack) {
                    val casterMult = fighters.getOrNull(cl.ownerSlot)?.damageBonusMult ?: 1f
                    for (s in 0..3) {
                        val t = fighters[s] ?: continue
                        if (t.isDead || t.team == cl.ownerTeam || NewEightHeroesKit.isUntargetable(t)) continue
                        if (abs(nx - t.x) < reach && (cl.kind == "MORVA_ANGEL" || abs(ny - t.y) < 78f)) {
                            hitApplied = true
                            atkCd = if (isPersistent) (if (cl.kind == "MORVA_ANGEL") 0.85f else 1.05f) else 99f
                            when (cl.kind) {
                                "MORVA_ANGEL" -> {
                                    val owner = fighters.getOrNull(cl.ownerSlot)
                                    if (owner != null && owner.morvaAngelDmgDealtPct < 9f) {
                                        fighters[cl.ownerSlot] = owner.copy(morvaAngelDmgDealtPct = owner.morvaAngelDmgDealtPct + 1f)
                                        val pctDmg = t.maxHp * 0.01f
                                        NewEightHeroesKit.applySmartDamage(cl.ownerSlot, s, fighters, pctDmg, isPercentDamage = true, showPercentLabel = true, pctLabelValue = 1, texts = texts, particles = particles, nextId = { nextId++ })
                                    }
                                }
                                "JUSIN_CLONE" -> {
                                    NewEightHeroesKit.applySmartDamage(cl.ownerSlot, s, fighters, cl.damage, texts = texts, particles = particles, nextId = { nextId++ })
                                    clIter.remove()
                                    break
                                }
                                else -> {
                                    var dmg = cl.damage * casterMult
                                    if (cl.kind == "CACA_SUMMON") {
                                        // Ulti sekali per panggilan, skill tiap 5 detik
                                        if (!ultUsed && cl.maxLife - life >= 6f) {
                                            ultUsed = true
                                            dmg *= 6f
                                            texts.add(FloatingText(nextId++, "ULTI ${cl.displayName.uppercase()}!", nx, ny + 150f, cl.color, 1.2f))
                                        } else if (skCd <= 0f) {
                                            skCd = 5f
                                            dmg *= 2.5f
                                            texts.add(FloatingText(nextId++, "SKILL!", nx, ny + 132f, cl.color, 1.0f))
                                        }
                                    }
                                    NewEightHeroesKit.applySmartDamage(cl.ownerSlot, s, fighters, dmg, texts = texts, particles = particles, nextId = { nextId++ })
                                    fighters.getOrNull(cl.ownerSlot)?.let { fighters[cl.ownerSlot] = addComboAndDamage(it, dmg.toInt(), texts) }
                                }
                            }
                            slashes.add(SlashEffect(t.x, t.y + 56f, nextFacing, cl.color, false, false, 0.2f, 0.2f, scale = 0.85f))
                            sfx?.playPunch(); break
                        }
                    }
                }
                if (cl.kind != "JUSIN_CLONE" || !hitApplied) {
                    clIter.set(cl.copy(x = nx, y = ny, vx = nextVx, facing = nextFacing, life = life, attackCooldown = atkCd, skillCooldown = skCd, hitApplied = hitApplied, ultUsed = ultUsed, controlledTimer = ctrlTimer, miniSusanooTimer = max(0f, cl.miniSusanooTimer - dt), hitFlashTimer = max(0f, cl.hitFlashTimer - dt)))
                }
            }
        }
        val prIter = projectiles.listIterator()
        while (prIter.hasNext()) {
            val pr = prIter.next(); val life = pr.life - dt
            if (life <= 0f) { prIter.remove(); continue }
            val caster = fighters.getOrNull(pr.ownerSlot) ?: continue
            val targetSlot = findNearestEnemySlot(pr.ownerSlot, fighters)
            val target = targetSlot?.let { fighters[it] }
            if (pr.orbitTimer > 0f && target != null) {
                val nextAngle = pr.orbitAngle + dt * 6.5f
                val ox = caster.x + cos(nextAngle) * 58f
                val oy = caster.y + 62f + sin(nextAngle) * 30f
                val nextOrbit = pr.orbitTimer - dt
                if (nextOrbit <= 0f) {
                    val dirX = target.x - ox; val dirY = (target.y + 52f) - oy
                    val len = hypot(dirX, dirY).coerceAtLeast(1f)
                    val spd = if (pr.kind == ProjectileKind.SHARP_LEAF) 720f else 640f
                    prIter.set(pr.copy(x = ox, y = oy, vx = dirX / len * spd, vy = dirY / len * spd, orbitTimer = 0f, orbitAngle = nextAngle, life = life))
                } else prIter.set(pr.copy(x = ox, y = oy, orbitTimer = nextOrbit, orbitAngle = nextAngle, life = life))
                continue
            }
            // Slight vertical/horizontal homing for Sinta's TSUNAMI_WAVE (still dodgeable with timed jump/dash!)
            var curVx = pr.vx
            var curVy = pr.vy
            if (pr.kind == ProjectileKind.TSUNAMI_WAVE && target != null) {
                val wantDir = if (target.x >= pr.x) 1f else -1f
                if ((curVx > 0f && wantDir < 0f && abs(target.x - pr.x) > 40f) ||
                    (curVx < 0f && wantDir > 0f && abs(target.x - pr.x) > 40f)) {
                    curVx += (wantDir * 790f - curVx) * (dt * 2.2f).coerceAtMost(1f)
                }
                val dy = (target.y + 48f) - pr.y
                curVy = (dy * 3.8f).coerceIn(-220f, 220f)
            }
            val nx = pr.x + curVx * dt; val ny = (pr.y + curVy * dt).coerceIn(18f, 180f.takeIf { pr.kind == ProjectileKind.TSUNAMI_WAVE } ?: 999f)
            if (pr.kind != ProjectileKind.TSUNAMI_WAVE && iceWalls.any { it.ownerTeam != pr.ownerTeam && abs(nx - it.x) < 28f && ny < 105f }) {
                spawnBurst(particles, nx, ny, Color(0xFFCCF2FF), 10); prIter.remove(); continue
            }
            var hitAny = false
            var nextHitSlots = pr.hitSlots
            for (s in 0..3) {
                val t = fighters[s] ?: continue
                if (t.isDead || t.team == pr.ownerTeam) continue
                if (s in nextHitSlots) continue
                val vReach = if (pr.kind == ProjectileKind.TSUNAMI_WAVE) pr.radius + 70f else pr.radius + 52f
                val hReach = if (pr.kind == ProjectileKind.TSUNAMI_WAVE) pr.radius + 42f else pr.radius + 32f
                if (abs(nx - t.x) < hReach && abs(ny - (t.y + 52f)) < vReach) {
                    val isTsunami = pr.kind == ProjectileKind.TSUNAMI_WAVE
                    val isUlt = isTsunami || pr.kind == ProjectileKind.RASENSHURIKEN
                    val label = if (isTsunami) "TSUNAMI -${pr.damage.toInt()}" else "-${pr.damage.toInt()}"
                    val res = applyDamage(
                        t, pr.damage, if (curVx >= 0) 1 else -1, pr.knockHeavy, particles, texts, label,
                        blocked = t.isBlocking && !isTsunami, // Tsunami hits hard; player can still dodge/jump/dash or reduce via block below!
                        isUltimate = isUlt, customColor = pr.color,
                        sourceKey = if (isTsunami) "sinta_ult" else "proj_${pr.ownerSlot}",
                        castId = if (isTsunami) pendingSintaCastId else "",
                        scaleForRoster = !isTsunami
                    ).let {
                        val slowed = if (pr.applySlow) HeroKitExtensions.applySlowSafe(it, if (isTsunami) 3.0f else 2.5f) else it
                        slowed
                    }
                    // If target actively blocked Tsunami, cut damage safely (fair counterplay!)
                    val finalTarget = if (isTsunami && t.isBlocking) {
                        val refunded = (t.hp - res.hp) * (1f - GameData.getCharacter(t.characterId).blockDamageFactor)
                        res.copy(hp = (res.hp + refunded).coerceAtMost(res.maxHp))
                    } else res
                    fighters[s] = finalTarget
                    fighters[pr.ownerSlot] = addComboAndDamage(fighters[pr.ownerSlot]!!, if (isTsunami) (t.hp - finalTarget.hp).toInt().coerceAtLeast(1) else pr.damage.toInt(), texts)
                    hitAny = true
                    nextHitSlots = nextHitSlots + s
                    shake = max(shake, if (pr.knockHeavy) 12f else 4f)
                    if (isTsunami) {
                        spawnBurst(particles, t.x, t.y + 52f, SintaCyan, 16)
                        sfx?.playUltHit()
                    } else sfx?.playKick()
                    if (!pr.pierce) break
                }
            }
            if (hitAny && !pr.pierce) prIter.remove()
            else if (nx < -90f || nx > 1090f) prIter.remove()
            else prIter.set(pr.copy(x = nx, y = ny, vx = curVx, vy = curVy, life = life, phase = pr.phase + dt * 10f, hitSlots = nextHitSlots))
        }
        return shake
    }

    private fun addComboAndDamage(attacker: FighterState, dealt: Int, texts: MutableList<FloatingText>): FighterState {
        val nextCombo = attacker.comboCount + 1
        if (attacker.slot == 0 && mode == GameMode.TRAINING) {
            trainingHitLog.add(snapshot.elapsedMatchTime to dealt)
            snapshot = snapshot.copy(trainingLastHitDmg = dealt)
        }
        when (nextCombo) {
            5 -> texts.add(FloatingText(nextId++, "BAGUS! 5x", attacker.x, attacker.y + 150f, Color(0xFF6CE5FF), 1.3f, 1.0f, 1.0f))
            10 -> texts.add(FloatingText(nextId++, "HEBAT! 10x", attacker.x, attacker.y + 155f, GoldCoin, 1.45f, 1.15f, 1.15f))
            20 -> texts.add(FloatingText(nextId++, "GILA! 20x", attacker.x, attacker.y + 160f, EzaMagentaRift, 1.65f, 1.25f, 1.25f))
        }
        return attacker.copy(
            comboCount = nextCombo,
            maxCombo = max(attacker.maxCombo, nextCombo),
            totalDamageDealt = attacker.totalDamageDealt + dealt
        )
    }

    private data class SkillResult(val caster: FighterState, val target: FighterState, val shake: Float)

    private fun rollRakaCrit(caster: FighterState, baseDmg: Float, texts: MutableList<FloatingText>): Float {
        if (caster.characterId == CharacterId.RAKA && Random.nextFloat() < 0.25f) {
            texts.add(FloatingText(nextId++, "KRITIKAL!", caster.x, caster.y + 165f, GoldCoin, 1.35f, 1.0f, 1.0f))
            sfx?.playCrit()
            return (baseDmg * 1.5f).coerceAtMost(400f)
        }
        return baseDmg
    }

    private fun triggerSkill(
        slot: Int, caster: FighterState, target: FighterState,
        particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>, projectiles: MutableList<ArenaProjectile>,
        beams: MutableList<BeamEffect>, whirlpools: MutableList<WhirlpoolEffect>,
        poisonPools: MutableList<PoisonPool>, tornadoes: MutableList<TornadoEffect>,
        iceWalls: MutableList<IceWallEffect>, clones: MutableList<CloneEntity>,
        cracks: MutableList<GroundCrack>, spikes: MutableList<GroundSpikeEffect>
    ): SkillResult {
        val dir = if (target.x >= caster.x) 1 else -1
        var c = caster.copy(
            facing = dir, action = FighterAction.SKILL, actionTimer = 0f, actionDuration = 0.44f,
            skillPhase = SkillPhase.WINDUP, skillSlotActive = slot, skillAnimTimer = 0f, skillAnimDuration = 0.44f,
            torsoLeanDeg = -18f * dir, spiritLunge = 1.0f,
            energy = (caster.energy + 9f * caster.energyGainMult).coerceAtMost(100f)
        )
        var t = target
        val col = caster.auraColor
        val mult = caster.damageBonusMult
        var shake = 7f

        when (caster.characterId) {
            CharacterId.EZA, CharacterId.BAYANGAN_EZA -> when (slot) {
                1 -> { pendingClaws = 3; pendingClawTimer = 0.04f; pendingClawCasterSlot = caster.slot; pendingClawCastId = nextCastId("eza_claw"); texts.add(FloatingText(nextId++, "CAKAR BAYANGAN!", c.x, c.y + 132f, col, 1.05f)); sfx?.playDash() }
                2 -> {
                    val behindX = (t.x - t.facing * 92f).coerceIn(worldMinX, worldMaxX)
                    c = c.copy(x = behindX, facing = if (t.x >= behindX) 1 else -1, ghostPositions = listOf(c.x to c.y))
                    if (abs(t.x - behindX) < 170f) t = t.copy(slowTimer = max(t.slowTimer, 2.2f))
                    spawnBurst(particles, behindX, c.y + 52f, col, 16)
                    texts.add(FloatingText(nextId++, "LANGKAH BAYANGAN!", c.x, c.y + 132f, col, 1.05f)); sfx?.playDash()
                }
                3 -> {
                    // 3 * 52 = 156 total (<=180!)
                    repeat(3) { i -> projectiles.add(ArenaProjectile(nextId++, ProjectileKind.SPIRIT_ORB, c.slot, c.team, c.x, c.y + 62f, 0f, 0f, 52f * mult, col, 13f, 4.0f, orbitTimer = 0.5f + i * 0.26f, orbitAngle = i * 2.09f)) }
                    texts.add(FloatingText(nextId++, "BOLA ROH!", c.x, c.y + 132f, col, 1.05f)); sfx?.playItem()
                }
            }
            CharacterId.RAKA -> when (slot) {
                1 -> {
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 64f, c.x + dir * 255f, c.y + 64f, col, 40f, 0.36f, 0.36f))
                    if ((t.x - c.x) * dir in -10f..265f) {
                        val dmg = 100f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = RakaFlame).copy(burnTimer = 5.0f, burnTickAcc = 0f)
                        c = addComboAndDamage(c, dmg.toInt(), texts); sfx?.playBurn()
                    }
                    sfx?.playKick()
                }
                2 -> {
                    c = c.copy(vy = 320f); cracks.add(GroundCrack(c.x, 2.0f, 2.0f, col))
                    if (abs(t.x - c.x) < 210f) {
                        val dmg = 128f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = RakaFlame).copy(burnTimer = 5.0f, burnTickAcc = 0f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 10f; sfx?.playKo()
                }
                3 -> {
                    c = c.copy(fireShieldTimer = 4.0f, fireShieldTickAcc = 0f)
                    if (abs(t.x - c.x) < 190f) {
                        val dmg = rollRakaCrit(c, 130f * mult, texts)
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin).copy(burnTimer = 5.0f, burnTickAcc = 0f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    texts.add(FloatingText(nextId++, "PERISAI API!", c.x, c.y + 132f, col, 1.05f)); sfx?.playBurn()
                }
            }
            CharacterId.SINTA -> when (slot) {
                1 -> {
                    // 3 * 36 = 108 total (<=120!)
                    repeat(3) { i -> projectiles.add(ArenaProjectile(nextId++, ProjectileKind.WATER_ARROW, c.slot, c.team, c.x + dir * (28f + i * 26f), c.y + 58f + (i - 1) * 14f, dir * 680f, 0f, 36f * mult, col, 13f, 2.5f, pierce = true, applySlow = true)) }
                    texts.add(FloatingText(nextId++, "PANAH AIR!", c.x, c.y + 132f, col, 1.05f)); sfx?.playDash()
                }
                2 -> {
                    whirlpools.add(WhirlpoolEffect(t.x, col, c.slot, c.team, 1.5f, 1.5f))
                    texts.add(FloatingText(nextId++, "PUSARAN AIR!", t.x, 145f, col, 1.1f)); sfx?.playItem()
                }
                3 -> {
                    // BAGIAN 1: NO heal on Sinta S3! Pure water burst damage + knockback!
                    beams.add(BeamEffect(c.x + dir * 20f, c.y + 60f, c.x + dir * 320f, c.y + 60f, SintaCyan, 48f, 0.42f, 0.42f))
                    if ((t.x - c.x) * dir in -10f..330f) {
                        val dmg = 148f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "ARUS -${dmg.toInt()}", customColor = SintaCyan).copy(vx = dir * 520f, slowTimer = 2.0f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    texts.add(FloatingText(nextId++, "GELOMBANG ARUS!", c.x, c.y + 132f, SintaCyan, 1.1f)); sfx?.playKick()
                }
            }
            CharacterId.BIMO -> when (slot) {
                1 -> {
                    val nx = (c.x + dir * 150f).coerceIn(worldMinX, worldMaxX)
                    c = c.copy(x = nx, vx = dir * 240f)
                    if (abs(t.x - nx) < 126f) {
                        val dmg = 104f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playKick(); shake = 9f
                }
                2 -> {
                    // BAGIAN 1: Bimo root 1.5s (can't move, CAN use skills!)
                    val dmg = 110f * mult
                    t = applyDamage(t, dmg, dir, false, particles, texts, "AKAR -${dmg.toInt()}", customColor = col).copy(rootTimer = 1.5f)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    spikes.add(GroundSpikeEffect(nextId++, t.x, col, "ROOT", 1.5f, 1.5f))
                    sfx?.playRoot()
                }
                3 -> {
                    // BAGIAN 1: Bimo 200 HP brown shield bar (8s) + buffed sharp leaves (5 * 28 = 140!)
                    c = c.copy(bimoShieldHp = 200f, bimoShieldMaxHp = 200f, bimoShieldTimer = 8.0f)
                    repeat(5) { i -> projectiles.add(ArenaProjectile(nextId++, ProjectileKind.SHARP_LEAF, c.slot, c.team, c.x, c.y + 62f, 0f, 0f, 28f * mult, col, 11f, 4.0f, orbitTimer = 0.42f + i * 0.15f, orbitAngle = i * 1.25f)) }
                    texts.add(FloatingText(nextId++, "PERISAI 200 HP!", c.x, c.y + 138f, Color(0xFFB45309), 1.15f)); sfx?.playRoot()
                }
            }
            CharacterId.DEWI -> when (slot) {
                1 -> {
                    val endX = if (dir == 1) 990f else 10f
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 64f, endX, c.y + 64f, col, 28f, 0.36f, 0.36f))
                    if ((t.x - c.x) * dir > -10f && abs(t.y - c.y) < 120f) {
                        val dmg = 110f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "⚡ -${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 9f; sfx?.playKick()
                }
                2 -> {
                    val passX = (t.x + dir * 98f).coerceIn(worldMinX, worldMaxX)
                    beams.add(BeamEffect(c.x, c.y + 52f, passX, c.y + 52f, col, 20f, 0.32f, 0.32f))
                    c = c.copy(x = passX, facing = -dir)
                    val dmg = 120f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin).copy(slowTimer = 1.6f)
                    c = addComboAndDamage(c, dmg.toInt(), texts); sfx?.playDash()
                }
                3 -> {
                    projectiles.add(ArenaProjectile(nextId++, ProjectileKind.LIGHTNING_ORB, c.slot, c.team, c.x + dir * 42f, c.y + 58f, dir * 320f, 0f, 160f * mult, col, 30f, 4.0f, knockHeavy = true))
                    texts.add(FloatingText(nextId++, "BOLA PETIR!", c.x, c.y + 132f, col, 1.1f)); sfx?.playItem()
                }
            }
            CharacterId.TANIA -> when (slot) {
                1 -> {
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 58f, c.x + dir * 285f, c.y + 52f, Color(0xFF42E85E), 22f, 0.38f, 0.38f, isWhip = true))
                    if ((t.x - c.x) * dir in -10f..295f) {
                        val dmg = 95f * mult
                        t = applyDamage(t, dmg, dir, false, particles, texts, "CAMBUK -${dmg.toInt()}", customColor = Color(0xFF4ADE80)).copy(poisonTimer = 3.5f, slowTimer = 2.0f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playDash()
                }
                2 -> { poisonPools.add(PoisonPool(nextId++, t.x, c.slot, c.team, Color(0xFF22C55E), 3.6f, 3.6f)); texts.add(FloatingText(nextId++, "GENANGAN RACUN!", t.x, 145f, Color(0xFF4ADE80), 1.05f)); sfx?.playItem() }
                3 -> {
                    val lungeX = (t.x - dir * 68f).coerceIn(worldMinX, worldMaxX)
                    c = c.copy(x = lungeX, spiritLunge = 1f)
                    val dmg = 148f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "GIGIT -${dmg.toInt()}", customColor = Color(0xFF86EFAC)).copy(poisonTimer = 4.0f)
                    c = addComboAndDamage(c, dmg.toInt(), texts); shake = 9f; sfx?.playKick()
                }
            }
            CharacterId.GILANG -> when (slot) {
                1 -> { projectiles.add(ArenaProjectile(nextId++, ProjectileKind.WIND_CLAW, c.slot, c.team, c.x + dir * 32f, c.y + 56f, dir * 740f, 0f, 96f * mult, col, 22f, 2.5f, pierce = true)); sfx?.playDash() }
                2 -> { tornadoes.add(TornadoEffect(nextId++, c.x + dir * 60f, dir * 210f, c.slot, c.team, col, 2.8f, 2.8f)); texts.add(FloatingText(nextId++, "TORNADO!", c.x, c.y + 132f, col, 1.1f)); sfx?.playDash() }
                3 -> {
                    val nx = (t.x - dir * 56f).coerceIn(worldMinX, worldMaxX)
                    c = c.copy(x = nx, vy = 320f, spiritLunge = 1f)
                    val dmg = 152f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                    c = addComboAndDamage(c, dmg.toInt(), texts); shake = 9f; sfx?.playKick()
                }
            }
            CharacterId.NADIA -> when (slot) {
                1 -> {
                    // 3 * 36 = 108 total + ice floor slow 50%!
                    repeat(3) { i -> projectiles.add(ArenaProjectile(nextId++, ProjectileKind.ICE_WAVE, c.slot, c.team, c.x + dir * (28f + i * 24f), c.y + 56f + (i - 1) * 18f, dir * 660f, (i - 1) * 35f, 36f * mult, col, 16f, 2.4f, applySlow = true)) }
                    texts.add(FloatingText(nextId++, "KIPAS BEKU!", c.x, c.y + 132f, col, 1.05f)); sfx?.playFreeze()
                }
                2 -> {
                    spikes.add(GroundSpikeEffect(nextId++, t.x, col, "ICE", 1.8f, 1.8f))
                    repeat(18) { particles.add(Particle(t.x + (Random.nextFloat() - 0.5f) * 120f, 180f + Random.nextFloat() * 80f, 0f, -260f, Color.White, 6f, 0.8f, 0.8f, isSnow = true)) }
                    if (abs(t.x - c.x) < 420f) {
                        val dmg = 128f * mult
                        t = applyDamage(t, dmg, dir, false, particles, texts, "ES -${dmg.toInt()}", customColor = Color(0xFFCCF2FF)).copy(slowTimer = 3.5f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playFreeze()
                }
                3 -> {
                    // BAGIAN 1: Beku Total freezes 2.0s (no move, no skill!) + Ice Wall!
                    val wx = (c.x + dir * 92f).coerceIn(worldMinX, worldMaxX)
                    iceWalls.add(IceWallEffect(nextId++, wx, c.slot, c.team, col, 3.8f, 3.8f))
                    if (abs(t.x - c.x) < 420f) {
                        val dmg = 135f * mult
                        t = applyDamage(t, dmg, dir, false, particles, texts, "BEKU TOTAL!", customColor = Color(0xFFE0F7FF)).copy(freezeTimer = 2.0f, slowTimer = 4.0f, vx = 0f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playFreeze()
                }
            }
            CharacterId.FAJAR -> when (slot) {
                1 -> { projectiles.add(ArenaProjectile(nextId++, ProjectileKind.LIGHT_SLASH, c.slot, c.team, c.x + dir * 36f, c.y + 58f, dir * 720f, 0f, 108f * mult, col, 28f, 2.5f, pierce = true)); sfx?.playDash() }
                2 -> { c = c.copy(lightShieldTimer = 3.5f); texts.add(FloatingText(nextId++, "PERISAI CAHAYA!", c.x, c.y + 132f, GoldCoin, 1.1f)); sfx?.playItem() }
                3 -> {
                    val nx = (t.x - dir * 58f).coerceIn(worldMinX, worldMaxX)
                    c = c.copy(x = nx, vy = 320f, spiritLunge = 1f)
                    val dmg = 152f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                    c = addComboAndDamage(c, dmg.toInt(), texts); shake = 9f; sfx?.playKick()
                }
            }
            CharacterId.KIAN -> when (slot) {
                1 -> {
                    // 6 * 18 = 108 total (<=120!)
                    pendingStonePunches = 6; pendingStonePunchTimer = 0.04f; pendingStonePunchCasterSlot = caster.slot; pendingStonePunchDmg = 18f; pendingStonePunchCastId = nextCastId("kian_s1")
                    texts.add(FloatingText(nextId++, "TINJU BERUNTUN!", c.x, c.y + 132f, col, 1.05f)); sfx?.playPunch()
                }
                2 -> {
                    spikes.add(GroundSpikeEffect(nextId++, c.x + dir * 105f, col, "ROCK", 1.2f, 1.2f))
                    cracks.add(GroundCrack(c.x + dir * 105f, 2.0f, 2.0f, col))
                    if (abs(t.x - (c.x + dir * 105f)) < 150f) {
                        val dmg = 135f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin).copy(vy = 380f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 10f; sfx?.playKo()
                }
                3 -> {
                    // BAGIAN 1: Kian Skill 3 = 180 pre-mult + Super Armor -50% dmg taken!
                    c = c.copy(armorTimer = 2.0f)
                    slashes.add(SlashEffect(c.x + dir * 68f, c.y + 72f, dir, col, true, false, 0.32f, 0.32f, style = "FIST", scale = 1.25f))
                    if (abs(t.x - c.x) < 185f) {
                        val dmg = 180f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "UPPERCUT -${dmg.toInt()}", customColor = GoldCoin).copy(vy = 480f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 12f; sfx?.playKick()
                }
            }
            CharacterId.KEPALA_SEKOLAH_IBLIS -> when (slot) {
                1 -> {
                    val dmg = 108f * mult
                    if (abs(t.x - c.x) < 220f) { t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = BossCrimson); c = addComboAndDamage(c, dmg.toInt(), texts) }
                    sfx?.playKick()
                }
                2 -> {
                    val dmg = 128f * mult
                    if (abs(t.x - c.x) < 260f) { t = applyDamage(t, dmg, dir, true, particles, texts, "API -${dmg.toInt()}", customColor = RakaFlame).copy(burnTimer = 5.0f); c = addComboAndDamage(c, dmg.toInt(), texts) }
                    sfx?.playBurn()
                }
                3 -> {
                    val dmg = 155f * mult
                    if (abs(t.x - c.x) < 280f) { t = applyDamage(t, dmg, dir, true, particles, texts, "MURKA -${dmg.toInt()}", customColor = BossCrimson); c = addComboAndDamage(c, dmg.toInt(), texts) }
                    shake = 12f; sfx?.playKo()
                }
            }
            else -> slashes.add(SlashEffect(c.x + dir * 68f, c.y + 60f, dir, col, true, false, 0.25f, 0.25f, style = slashStyleFor(caster.characterId)))
        }
        return SkillResult(c, t, shake)
    }

    private fun applyStatusTicks(f: FighterState, dt: Float, particles: MutableList<Particle>, texts: MutableList<FloatingText>): FighterState {
        var nf = f
        // BAGIAN 1: Burn ticks 10 HP/s for 5s (orange floating number!)
        if (nf.burnTimer > 0f && nf.hp > 0f) {
            val nextBurn = max(0f, nf.burnTimer - dt)
            val acc = nf.burnTickAcc + dt
            val isAma = nf.amaterasuBurn
            if (Random.nextFloat() < 0.35f) particles.add(Particle(nf.x + (Random.nextFloat() - 0.5f) * 32f, nf.y + 30f + Random.nextFloat() * 44f, 0f, 75f, if (isAma) Color(0xFF1F0938) else RakaFlame, 5.5f, 0.4f, 0.4f))
            nf = if (acc >= 1.0f) {
                val burnDmg = if (isAma) 15f else 10f
                texts.add(FloatingText(nextId++, "-${burnDmg.toInt()}", nf.x, nf.y + 92f, if (isAma) Color(0xFFC084FC) else Color(0xFFFF8C00), 0.95f, 0.65f, 0.65f))
                nf.copy(hp = (nf.hp - burnDmg).coerceAtLeast(0f), burnTimer = nextBurn, burnTickAcc = acc - 1.0f, amaterasuBurn = if (nextBurn > 0f) isAma else false)
            } else nf.copy(burnTimer = nextBurn, burnTickAcc = acc)
        }
        if (nf.poisonTimer > 0f && nf.hp > 0f) {
            val nextP = max(0f, nf.poisonTimer - dt)
            val acc = nf.poisonTickAcc + dt
            nf = if (acc >= 1.0f) {
                texts.add(FloatingText(nextId++, "☠ -14", nf.x, nf.y + 84f, Color(0xFF4ADE80), 0.85f, 0.6f, 0.6f))
                nf.copy(hp = (nf.hp - 14f).coerceAtLeast(0f), poisonTimer = nextP, poisonTickAcc = acc - 1.0f)
            } else nf.copy(poisonTimer = nextP, poisonTickAcc = acc)
        }
        // Regen status tick: +20 HP/s for 10s (green "+20" floating text!)
        if (nf.regenTimer > 0f && nf.hp > 0f) {
            val nextR = max(0f, nf.regenTimer - dt)
            val acc = nf.regenTickAcc + dt
            if (Random.nextFloat() < 0.25f) particles.add(Particle(nf.x + (Random.nextFloat() - 0.5f) * 32f, nf.y + 38f, 0f, 55f, Color(0xFF4ADE80), 5f, 0.48f, 0.48f))
            nf = if (acc >= 1.0f) {
                val healedHp = (nf.hp + 20f).coerceAtMost(nf.maxHp)
                texts.add(FloatingText(nextId++, "+20", nf.x, nf.y + 112f, Color(0xFF4ADE80), 1.05f, 0.7f, 0.7f))
                nf.copy(hp = healedHp, regenTimer = nextR, regenTickAcc = acc - 1.0f)
            } else nf.copy(regenTimer = nextR, regenTickAcc = acc)
        }
        if (nf.bimoShieldTimer > 0f) {
            val ns = max(0f, nf.bimoShieldTimer - dt)
            nf = nf.copy(bimoShieldTimer = ns, bimoShieldHp = if (ns <= 0f) 0f else nf.bimoShieldHp)
        }
        if (nf.armorTimer > 0f) nf = nf.copy(armorTimer = max(0f, nf.armorTimer - dt))
        if (nf.freezeTimer > 0f) nf = nf.copy(freezeTimer = max(0f, nf.freezeTimer - dt))
        if (nf.fireShieldTimer > 0f) {
            val nextShield = max(0f, nf.fireShieldTimer - dt)
            var acc = nf.fireShieldTickAcc + dt
            if (acc >= 0.8f) acc -= 0.8f
            nf = nf.copy(fireShieldTimer = nextShield, fireShieldTickAcc = acc)
        }
        if (nf.lightShieldTimer > 0f) nf = nf.copy(lightShieldTimer = max(0f, nf.lightShieldTimer - dt))
        if (nf.rainHealTimer > 0f) nf = nf.copy(rainHealTimer = max(0f, nf.rainHealTimer - dt))
        if (nf.slowTimer > 0f) nf = nf.copy(slowTimer = max(0f, nf.slowTimer - dt))
        if (nf.sealTimer > 0f) nf = nf.copy(sealTimer = max(0f, nf.sealTimer - dt))
        return nf
    }

    private fun canTriggerUltimate(f: FighterState): Boolean {
        return f.energy >= 100f && f.freezeTimer <= 0f && f.stunTimer <= 0f && f.hitstunTimer <= 0f && f.dashTimer <= 0f && f.landingLagTimer <= 0f && f.action != FighterAction.FALL && f.action != FighterAction.ULTIMATE
    }

    private data class UltResult(val caster: FighterState, val target: FighterState, val overlayDuration: Float, val title: String)

    private fun triggerUltimate(
        caster: FighterState, target: FighterState,
        particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>, cracks: MutableList<GroundCrack>,
        bolts: MutableList<LightningBolt>, chains: MutableList<ChainBindEffect>,
        spikes: MutableList<GroundSpikeEffect>
    ): UltResult {
        val def = GameData.getCharacter(caster.characterId)
        val isEza = caster.characterId == CharacterId.EZA || caster.characterId == CharacterId.BAYANGAN_EZA
        val col = caster.auraColor
        val mult = caster.damageBonusMult
        // BAGIAN 1: ALL ultimates scaled * 0.70f and capped <= 500!
        val ultScale = 0.70f
        sfx?.playElementUlt(def.element)

        val overlayDur = if (isEza) 1.55f else 1.25f
        val dir = if (target.x >= caster.x) 1 else -1
        var newCaster = caster.copy(
            energy = 0f, action = FighterAction.ULTIMATE, actionTimer = 0f, actionDuration = 0.78f,
            torsoLeanDeg = 20f * dir, spiritLunge = 1.0f, attackHitApplied = true, vx = 0f, ultCutsceneTimer = overlayDur,
            usedUltimateThisMatch = true
        )
        var newTarget = target
        slashes.add(SlashEffect(if (isEza) target.x else (caster.x + target.x) * 0.5f, target.y + 70f, caster.facing, col, false, true, 0.85f, 0.85f, style = slashStyleFor(caster.characterId), scale = 1.25f))

        when (caster.characterId) {
            CharacterId.EZA, CharacterId.BAYANGAN_EZA -> {
                val dmg = (975f * mult * ultScale).coerceAtMost(1050f)
                chains.add(ChainBindEffect(target.x, col, 2.0f, 2.0f))
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "BERLUTUT! -${dmg.toInt()}", isUltimate = true, maxCap = 1050f, scaleForRoster = false)
                    .copy(stunTimer = 2.0f, hitstunTimer = 0.4f, action = FighterAction.STUN, isBlocking = false, isKneeling = true, vx = 0f)
                newCaster = newCaster.copy(ezaBuffTimer = 2.6f, totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                cracks.add(GroundCrack(newTarget.x, 3.5f, 3.5f, col))
                spawnBurst(particles, newTarget.x, 32f, col, 48)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.RAKA -> {
                val raw = rollRakaCrit(caster, 300f * mult, texts)
                val dmg = (975f * mult * ultScale).coerceAtMost(1050f)
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "🔥 -${dmg.toInt()}", isUltimate = true, maxCap = 1050f, scaleForRoster = false).copy(burnTimer = 5.0f, burnTickAcc = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.SINTA -> {
                // Buffed Gelombang Fenix: 3 fast wide homing tsunami waves (3 x 350 = 1050 final HP dmg + 3s slow!)
                pendingSintaCastId = nextCastId("sinta_ult")
                pendingSintaCasterSlot = caster.slot
                pendingSintaWaves = 3
                pendingSintaWaveTimer = 0.01f // fires immediately!
                spawnBurst(particles, caster.x + dir * 40f, caster.y + 62f, SintaCyan, 24)
                texts.add(FloatingText(nextId++, "GELOMBANG FENIX!", caster.x, caster.y + 150f, SintaCyan, 1.35f))
                return UltResult(newCaster, newTarget, 0.72f, def.ultimateName)
            }
            CharacterId.BIMO -> {
                val dmg = (975f * mult * ultScale).coerceAtMost(1050f)
                spikes.add(GroundSpikeEffect(nextId++, newTarget.x, col, "ROOT", 1.5f, 1.5f))
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "AKAR -${dmg.toInt()}", isUltimate = true, maxCap = 1050f, scaleForRoster = false, sourceKey = "bimo_ult", castId = nextCastId("bimo_ult")).copy(rootTimer = 1.5f, vx = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.DEWI -> {
                pendingLightningCastId = nextCastId("dewi_ult")
                pendingLightningStrikes = 4; pendingLightningTimer = 0.21f; pendingLightningCasterSlot = caster.slot; pendingLightningColor = col
                bolts.add(LightningBolt(newTarget.x, 0.34f, 0.34f, Random.nextInt(), col))
                val dmg = (68f * mult * ultScale).coerceAtMost(500f)
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "⚡ -${dmg.toInt()}", isUltimate = true, maxCap = 500f, sourceKey = "dewi_ult", castId = pendingLightningCastId)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.TANIA -> {
                val dmg = (975f * mult * ultScale).coerceAtMost(1050f)
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "ULAR -${dmg.toInt()}", isUltimate = true, maxCap = 1050f, scaleForRoster = false).copy(stunTimer = 1.4f, poisonTimer = 4.5f, vx = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.GILANG -> {
                pendingTenSlashCastId = nextCastId("gilang_ult")
                pendingTenSlashes = 10; pendingTenSlashTimer = 0.05f; pendingTenSlashCasterSlot = caster.slot
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.NADIA -> {
                val dmg = (975f * mult * ultScale).coerceAtMost(1050f)
                spikes.add(GroundSpikeEffect(nextId++, newTarget.x, col, "ICE", 2.0f, 2.0f))
                repeat(32) { particles.add(Particle(newTarget.x + (Random.nextFloat() - 0.5f) * 260f, 180f + Random.nextFloat() * 140f, (Random.nextFloat() - 0.5f) * 160f, -260f, Color.White, 6.5f, 1.0f, 1.0f, isSnow = true)) }
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "BADAI SALJU!", isUltimate = true, maxCap = 1050f, scaleForRoster = false).copy(freezeTimer = 1.5f, slowTimer = 5.0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.FAJAR -> {
                val dmg = (975f * mult * ultScale).coerceAtMost(1050f)
                spikes.add(GroundSpikeEffect(nextId++, newTarget.x, GoldCoin, "SWORD", 1.5f, 1.5f))
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "CAHAYA -${dmg.toInt()}", isUltimate = true, maxCap = 1050f, scaleForRoster = false).copy(stunTimer = 1.4f, vx = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.KIAN -> {
                // BAGIAN 1: Kian Ult = 350 pre-mult + Super Armor -50% dmg taken!
                newCaster = newCaster.copy(armorTimer = 2.8f)
                pendingStonePunchCastId = nextCastId("kian_ult")
                pendingStonePunches = 20; pendingStonePunchTimer = 0.04f; pendingStonePunchCasterSlot = caster.slot; pendingStonePunchDmg = 17.5f
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            else -> {
                val isBoss = caster.monsterId == "kepsek_iblis_boss" || caster.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS
                val dmg = (if (isBoss) 300f else 250f) * ultScale
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "-${dmg.toInt()}!", isUltimate = true, maxCap = if (isBoss) 300f else 250f)
                if (isBoss) newTarget = newTarget.copy(burnTimer = 5.0f)
                cracks.add(GroundCrack(newTarget.x, 2.0f, 2.0f, BossCrimson))
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
        }
    }

    private fun applyPassiveTimersAndGravity(f: FighterState, dt: Float): FighterState {
        val nf = f.copy(
            attackCooldown = max(0f, f.attackCooldown - dt),
            skill1Cooldown = max(0f, f.skill1Cooldown - dt),
            skill2Cooldown = max(0f, f.skill2Cooldown - dt),
            skill3Cooldown = max(0f, f.skill3Cooldown - dt),
            dashCooldown = max(0f, f.dashCooldown - dt),
            dashTimer = max(0f, f.dashTimer - dt),
            hitstunTimer = max(0f, f.hitstunTimer - dt),
            hitWobbleTimer = max(0f, f.hitWobbleTimer - dt),
            stunTimer = max(0f, f.stunTimer - dt),
            freezeTimer = max(0f, f.freezeTimer - dt),
            rootTimer = max(0f, f.rootTimer - dt),
            slowTimer = max(0f, f.slowTimer - dt),
            armorTimer = max(0f, f.armorTimer - dt),
            ezaBuffTimer = max(0f, f.ezaBuffTimer - dt),
            speedBoostTimer = max(0f, f.speedBoostTimer - dt),
            hitFlashTimer = max(0f, f.hitFlashTimer - dt),
            ultCutsceneTimer = max(0f, f.ultCutsceneTimer - dt),
            spiritLunge = max(0f, f.spiritLunge - dt * 2.2f),
            torsoLeanDeg = f.torsoLeanDeg * (1f - (dt * 9f).coerceAtMost(1f)),
            actionTimer = f.actionTimer + dt
        )
        var vy = nf.vy; var y = nf.y
        val x = (nf.x + nf.vx * dt).coerceIn(worldMinX, worldMaxX)
        if (y > 0f || vy > 0f) { vy -= gravity * dt; y += vy * dt; if (y <= 0f) { y = 0f; vy = 0f } }
        return nf.copy(x = x, y = y, vy = vy, vx = nf.vx * (1f - (dt * 7f).coerceAtMost(0.9f)))
    }

    private fun updateFighter(fighter: FighterState, input: BattleInput, dt: Float, particles: MutableList<Particle>): FighterState {
        val def = GameData.getCharacter(fighter.characterId)
        var f = fighter.copy(
            attackCooldown = max(0f, fighter.attackCooldown - dt),
            skill1Cooldown = max(0f, fighter.skill1Cooldown - dt),
            skill2Cooldown = max(0f, fighter.skill2Cooldown - dt),
            skill3Cooldown = max(0f, fighter.skill3Cooldown - dt),
            dashCooldown = max(0f, fighter.dashCooldown - dt),
            dashTimer = max(0f, fighter.dashTimer - dt),
            landingLagTimer = max(0f, fighter.landingLagTimer - dt),
            hitstunTimer = max(0f, fighter.hitstunTimer - dt),
            hitWobbleTimer = max(0f, fighter.hitWobbleTimer - dt),
            stunTimer = max(0f, fighter.stunTimer - dt),
            rootTimer = max(0f, fighter.rootTimer - dt),
            ezaBuffTimer = max(0f, fighter.ezaBuffTimer - dt),
            speedBoostTimer = max(0f, fighter.speedBoostTimer - dt),
            hitFlashTimer = max(0f, fighter.hitFlashTimer - dt),
            ultCutsceneTimer = max(0f, fighter.ultCutsceneTimer - dt),
            spiritLunge = max(0f, fighter.spiritLunge - dt * 2.2f)
        )

        val leaveTrail = f.dashTimer > 0f || (f.skinRarity != SkinRarity.COMMON && f.action == FighterAction.WALK && Random.nextFloat() < 0.35f)
        f = f.copy(ghostPositions = if (leaveTrail) (listOf(f.x to f.y) + f.ghostPositions).take(5) else f.ghostPositions.dropLast(1))

        // BAGIAN 1: Nadia Beku Total freezes completely (no move, no skill!)
        if (f.freezeTimer > 0f) return applyGravityOnly(f.copy(action = FighterAction.IDLE, isBlocking = false, vx = 0f, skillPhase = SkillPhase.NONE), dt)

        if (f.stunTimer > 0f) return applyGravityOnly(f.copy(action = FighterAction.STUN, isBlocking = false, isKneeling = true, vx = 0f, skillPhase = SkillPhase.NONE, torsoLeanDeg = 14f * f.facing), dt)
        else if (f.isKneeling) f = f.copy(isKneeling = false)

        if (f.hitstunTimer > 0f && f.armorTimer <= 0f) return applyPhysicsAndGravity(f.copy(action = FighterAction.HIT, isBlocking = false, isAirAttack = false, skillPhase = SkillPhase.NONE, torsoLeanDeg = -16f * f.facing), dt)

        if (f.action == FighterAction.SKILL) {
            val nextT = f.skillAnimTimer + dt
            val nextPhase = when { nextT < 0.12f -> SkillPhase.WINDUP; nextT < 0.28f -> SkillPhase.ACTIVE; else -> SkillPhase.RECOVERY }
            val lean = when (nextPhase) { SkillPhase.WINDUP -> -18f * f.facing; SkillPhase.ACTIVE -> 22f * f.facing; else -> 6f * f.facing }
            if (nextT >= f.skillAnimDuration) f = f.copy(action = FighterAction.IDLE, skillPhase = SkillPhase.NONE, skillAnimTimer = 0f, skillSlotActive = 0, torsoLeanDeg = 0f)
            else return applyPhysicsAndGravity(f.copy(skillAnimTimer = nextT, skillPhase = nextPhase, torsoLeanDeg = lean, vx = f.vx * 0.9f), dt)
        }

        val isAttacking = f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || f.action == FighterAction.ULTIMATE
        if (isAttacking) {
            val wasAir = f.y > 2f
            val nextTimer = f.actionTimer + dt
            val frac = (nextTimer / f.actionDuration.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
            val phase = when { frac < 0.26f -> SkillPhase.WINDUP; frac < 0.65f -> SkillPhase.ACTIVE; else -> SkillPhase.RECOVERY }
            val lean = when (phase) {
                SkillPhase.WINDUP -> -12f * f.facing
                SkillPhase.ACTIVE -> (if (f.action == FighterAction.KICK) 24f else 18f) * f.facing
                else -> 4f * f.facing
            }
            if (nextTimer >= f.actionDuration) {
                f = f.copy(
                    action = if (f.y > 2f) FighterAction.JUMP else FighterAction.IDLE,
                    actionTimer = 0f,
                    actionDuration = 0f,
                    attackHitApplied = false,
                    isAirAttack = false,
                    skillPhase = SkillPhase.NONE,
                    torsoLeanDeg = 0f
                )
            } else {
                // Keep horizontal lunge alive during Air Kick so it glides forward in mid-air!
                val dragFactor = if (f.isAirAttack && f.action == FighterAction.KICK) {
                    1f - (dt * 1.4f).coerceAtMost(0.25f)
                } else {
                    1f - (dt * 9f).coerceAtMost(0.9f)
                }
                val next = applyPhysicsAndGravity(
                    f.copy(actionTimer = nextTimer, skillPhase = phase, torsoLeanDeg = lean, vx = f.vx * dragFactor),
                    dt
                )
                return if (wasAir && next.y <= 0.01f) {
                    spawnManaFootSparks(particles, next.x, f.auraColor, 8)
                    val lag = if (next.airAttackUsed) airLandingLag else 0f
                    next.copy(
                        airAttackUsed = false,
                        isAirAttack = false,
                        landingLagTimer = max(next.landingLagTimer, lag)
                    )
                } else next
            }
        }

        // During Dash: CANNOT punch, kick, use skills, or Ulti (handled by returning early!)
        // Immediately after dashTimer expires, attacks/skills/combos work seamlessly on the next frame.
        if (f.dashTimer > 0f) {
            val wasAir = f.y > 2f
            val moved = applyPhysicsAndGravity(f.copy(action = FighterAction.DASH, torsoLeanDeg = 24f * f.facing), dt)
            return if (wasAir && moved.y <= 0.01f) {
                spawnManaFootSparks(particles, moved.x, f.auraColor, 8)
                moved.copy(airAttackUsed = false, isAirAttack = false)
            } else moved
        }

        // Short recovery lag after landing from an Air Attack
        if (f.landingLagTimer > 0f && f.y <= 1f) {
            return applyPhysicsAndGravity(
                f.copy(
                    action = FighterAction.IDLE,
                    vx = f.vx * (1f - (dt * 12f).coerceAtMost(0.9f)),
                    isBlocking = false,
                    isCrouching = false,
                    torsoLeanDeg = 6f * f.facing
                ),
                dt
            )
        }

        val rooted = f.rootTimer > 0f
        if (!rooted && input.dashDir != 0 && f.dashCooldown <= 0f && !input.blockHeld) {
            sfx?.playDash()
            return applyPhysicsAndGravity(
                f.copy(
                    vx = input.dashDir * dashSpeed,
                    dashTimer = dashDuration,
                    dashCooldown = dashCooldownTime,
                    action = FighterAction.DASH,
                    isBlocking = false,
                    isCrouching = false,
                    torsoLeanDeg = 24f * input.dashDir
                ),
                dt
            )
        }
        val airborne = f.y > 4f
        if (input.punchPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            if (airborne) {
                if (!f.airAttackUsed) {
                    return applyPhysicsAndGravity(
                        f.copy(
                            action = FighterAction.PUNCH,
                            actionTimer = 0f,
                            actionDuration = airPunchDuration,
                            skillPhase = SkillPhase.WINDUP,
                            attackHitApplied = false,
                            attackCooldown = airPunchDuration,
                            isAirAttack = true,
                            airAttackUsed = true,
                            spiritLunge = 0.65f,
                            isBlocking = false,
                            isCrouching = false
                        ),
                        dt
                    )
                }
            } else {
                return applyPhysicsAndGravity(
                    f.copy(
                        action = FighterAction.PUNCH,
                        actionTimer = 0f,
                        actionDuration = punchDuration,
                        skillPhase = SkillPhase.WINDUP,
                        attackHitApplied = false,
                        attackCooldown = punchCooldown,
                        isAirAttack = false,
                        spiritLunge = 0.7f,
                        vx = if (rooted) 0f else f.facing * 70f,
                        isBlocking = false,
                        isCrouching = false
                    ),
                    dt
                )
            }
        }
        if (input.kickPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            if (airborne) {
                if (!f.airAttackUsed) {
                    return applyPhysicsAndGravity(
                        f.copy(
                            action = FighterAction.KICK,
                            actionTimer = 0f,
                            actionDuration = airKickDuration,
                            skillPhase = SkillPhase.WINDUP,
                            attackHitApplied = false,
                            attackCooldown = airKickDuration,
                            isAirAttack = true,
                            airAttackUsed = true,
                            spiritLunge = 0.9f,
                            vx = if (rooted) 0f else f.facing * airKickLungeVx,
                            isBlocking = false,
                            isCrouching = false
                        ),
                        dt
                    )
                }
            } else {
                return applyPhysicsAndGravity(
                    f.copy(
                        action = FighterAction.KICK,
                        actionTimer = 0f,
                        actionDuration = kickDuration,
                        skillPhase = SkillPhase.WINDUP,
                        attackHitApplied = false,
                        attackCooldown = kickCooldown,
                        isAirAttack = false,
                        spiritLunge = 0.9f,
                        vx = if (rooted) 0f else f.facing * 100f,
                        isBlocking = false,
                        isCrouching = false
                    ),
                    dt
                )
            }
        }

        val blocking = input.blockHeld || input.crouchHeld
        if (blocking && f.y <= 1f) {
            return applyPhysicsAndGravity(f.copy(isBlocking = true, isCrouching = input.crouchHeld, action = if (input.crouchHeld) FighterAction.CROUCH else FighterAction.BLOCK, vx = 0f, torsoLeanDeg = 0f), dt)
        } else f = f.copy(isBlocking = false, isCrouching = false)

        val ezaSpeedBonus = 1f + f.ezaSpeedStacks * 0.06f
        val gilangWindBonus = if (f.gilangWindBuffTimer > 0f) 1.18f else 1f
        val melodiBonus = if (f.melodyBuffTimer > 0f) 1.12f else 1f
        val boost = (if (f.speedBoostTimer > 0f) 1.35f else 1.0f) * ezaSpeedBonus * gilangWindBonus * melodiBonus
        // Nadia ice slow = 50% speed!
        val slow = if (f.slowTimer > 0f) 0.50f else 1.0f
        val moveSpeed = if (rooted) 0f else baseSpeed * def.speedMultiplier * f.speedBonusMult * boost * slow
        val vx = input.moveX * moveSpeed
        var vy = f.vy
        if (!rooted && input.jumpPressed && f.y <= 1f) {
            vy = baseJumpVy * def.jumpMultiplier
            spawnManaFootSparks(particles, f.x, f.auraColor, 7)
        }
        val wasAirborne = f.y > 2f
        val nextAction = when { f.y > 2f || vy > 0f -> FighterAction.JUMP; !rooted && abs(input.moveX) > 0.15f -> FighterAction.WALK; else -> FighterAction.IDLE }
        val walkPhase = if (nextAction == FighterAction.WALK) f.walkPhase + dt * 11f * def.speedMultiplier * boost else f.walkPhase + dt * 2.5f
        val walkLean = if (nextAction == FighterAction.WALK) input.moveX * 8f else 0f
        val moved = applyPhysicsAndGravity(f.copy(vx = vx, vy = vy, action = nextAction, walkPhase = walkPhase, torsoLeanDeg = walkLean), dt)
        if (wasAirborne && moved.y <= 0.01f && f.vy < -60f) {
            spawnManaFootSparks(particles, moved.x, f.auraColor, 8)
            val lag = if (f.airAttackUsed) airLandingLag else 0f
            return moved.copy(
                landTimer = 0.12f,
                airAttackUsed = false,
                isAirAttack = false,
                landingLagTimer = max(moved.landingLagTimer, lag)
            )
        }
        return moved
    }

    private fun spawnManaFootSparks(particles: MutableList<Particle>, x: Float, color: Color, count: Int) {
        if (particles.size > 90) return
        repeat(count) { i ->
            val spread = if (i % 2 == 0) 1f else -1f
            val vx = spread * (35f + Random.nextFloat() * 90f)
            val vy = 22f + Random.nextFloat() * 68f
            particles.add(
                Particle(
                    x = x + spread * (6f + Random.nextFloat() * 12f),
                    y = 4f,
                    vx = vx,
                    vy = vy,
                    color = if (i % 3 == 0) Color(0xFFA7F3D0) else color.copy(alpha = 0.92f),
                    size = 3.2f + Random.nextFloat() * 2.6f,
                    life = 0.34f + Random.nextFloat() * 0.16f,
                    maxLife = 0.5f
                )
            )
        }
    }

    private fun applyGravityOnly(f: FighterState, dt: Float): FighterState {
        var y = f.y; var vy = f.vy
        if (y > 0f || vy > 0f) { vy -= gravity * dt; y += vy * dt; if (y <= 0f) { y = 0f; vy = 0f } }
        return f.copy(y = y, vy = vy)
    }

    private fun applyPhysicsAndGravity(old: FighterState, dt: Float): FighterState {
        val f = old.copy(landTimer = max(0f, old.landTimer - dt))
        val x = (f.x + f.vx * dt).coerceIn(worldMinX, worldMaxX)
        var y = f.y; var vy = f.vy
        if (y > 0f || vy > 0f) { vy -= gravity * dt; y += vy * dt; if (y <= 0f) { y = 0f; vy = 0f } }
        return f.copy(x = x, y = y, vy = vy)
    }

    private data class HitResolution(val attacker: FighterState, val defender: FighterState, val shake: Float)

    private fun resolveAttackHit(
        attacker: FighterState, defender: FighterState,
        particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>, desks: MutableList<CanteenDesk>,
        minions: MutableList<MinionEntity>, cracks: MutableList<GroundCrack>,
        clones: MutableList<CloneEntity>
    ): HitResolution {
        if (attacker.attackHitApplied) return HitResolution(attacker, defender, 0f)
        if (attacker.action != FighterAction.PUNCH && attacker.action != FighterAction.KICK) return HitResolution(attacker, defender, 0f)
        if (attacker.actionTimer < (if (attacker.action == FighterAction.PUNCH) 0.06f else 0.11f)) return HitResolution(attacker, defender, 0f)

        val isKick = attacker.action == FighterAction.KICK
        val isAir = attacker.isAirAttack
        val range = when {
            isAir && isKick -> airKickRange
            isAir -> airPunchRange
            isKick -> kickRange
            else -> punchRange
        }
        val verticalTol = if (isAir) 125f else 105f
        val fxColor = if (attacker.bossPhase == 3) RakaFlame else attacker.auraColor

        slashes.add(SlashEffect(attacker.x + attacker.facing * (if (isKick) 78f else 62f), attacker.y + (if (isKick) 54f else 74f), attacker.facing, fxColor, isKick, false, if (isKick) 0.28f else 0.22f, if (isKick) 0.28f else 0.22f, style = slashStyleFor(attacker.characterId), scale = if (isKick) 1.2f else 1.0f))

        for (i in desks.indices) {
            val d = desks[i]
            if (!d.broken && (d.x - attacker.x) * attacker.facing in -10f..(range + 25f) && attacker.y < 85f) {
                val newHp = d.hp - 1; desks[i] = d.copy(hp = newHp, broken = newHp <= 0)
                if (newHp <= 0) texts.add(FloatingText(nextId++, "HANCUR!", d.x, 65f, GoldCoin, 0.95f))
            }
        }
        if (minions.isNotEmpty()) {
            val mIter = minions.listIterator()
            while (mIter.hasNext()) {
                val m = mIter.next()
                if ((m.x - attacker.x) * attacker.facing in -18f..range && abs(m.y - attacker.y) <= 95f) {
                    val newHp = m.hp - (if (isKick) 150f else 100f)
                    if (newHp <= 0f) { texts.add(FloatingText(nextId++, "KECOA KO!", m.x, m.y + 52f, GoldCoin, 0.95f)); mIter.remove() }
                    else mIter.set(m.copy(hp = newHp, hitFlashTimer = 0.14f, x = (m.x + attacker.facing * 45f).coerceIn(worldMinX, worldMaxX)))
                }
            }
        }

        // Panggilan Caca yang berdiri di depan menerima pukulan lebih dulu
        val blocker = clones.filter {
            val distance = (it.x - attacker.x) * attacker.facing
            it.kind == "CACA_SUMMON" && it.ownerTeam != attacker.team && distance in -18f..range &&
                distance <= (defender.x - attacker.x) * attacker.facing + 20f && abs(it.y - attacker.y) <= 95f
        }.minByOrNull { abs(it.x - attacker.x) }
        if (blocker != null) {
            val index = clones.indexOf(blocker)
            val incoming = if (isKick) 260f else 180f
            val absorbed = minOf(blocker.shieldHp, incoming)
            clones[index] = blocker.copy(
                shieldHp = blocker.shieldHp - absorbed,
                hp = blocker.hp - (incoming - absorbed),
                hitFlashTimer = 0.14f
            )
            texts.add(FloatingText(nextId++, "-${(incoming - absorbed).toInt()}", blocker.x, blocker.y + 120f, blocker.color, 0.9f))
            return HitResolution(attacker.copy(attackHitApplied = true), defender, 3f)
        }

        val hit = (defender.x - attacker.x) * attacker.facing in -18f..range && abs(defender.y - attacker.y) <= verticalTol
        var newAttacker = attacker.copy(attackHitApplied = true)
        var newDefender = defender
        var shake = 0f

        if (hit) {
            val atkDef = GameData.getCharacter(attacker.characterId)
            val baseDmg = when {
                isAir && isKick -> airKickDamage
                isAir -> airPunchDamage
                isKick -> kickDamage
                else -> punchDamage
            }
            val newCombo = newAttacker.comboCount + 1
            // BAGIAN 1: EXACT BALANCE MULTIPLIERS!
            // comboBonus cap +0.30 (1.3x max), ezaBonus = 1.3x EXACT, other bonuses max 1.3x!
            val comboBonus = if (newCombo >= 5) 1.0f + ((newCombo - 4) * 0.06f).coerceAtMost(0.30f) else 1.0f
            val ezaBonus = if ((attacker.characterId == CharacterId.EZA || attacker.characterId == CharacterId.BAYANGAN_EZA) && (defender.stunTimer > 0f || attacker.ezaBuffTimer > 0f)) 1.30f else 1.0f
            val sealBonus = if (attacker.sealTimer > 0f) 1.30f else 1.0f
            val bossPhase3Bonus = if (attacker.bossPhase == 3) 1.30f else 1.0f
            val madaraSusanooBasicBonus = if (attacker.blueSusanooTimer > 0f) 1.40f else 1.0f
            val juubiBonus = if (attacker.juubiModeTimer > 0f) 1.40f else 1.0f
            val sageBonus = if (attacker.sageModeTimer > 0f) 1.30f else 1.0f
            val morvaBonus = if (attacker.morvaRevived && attacker.characterId == CharacterId.MORVA) 1.20f else 1.0f
            val fajarBonus = if (attacker.characterId == CharacterId.FAJAR && attacker.hp > attacker.maxHp * 0.50f) 1.10f else 1.0f
            val kianMomentumBonus = if (attacker.characterId == CharacterId.KIAN) 1f + attacker.kianMomentumStacks * 0.04f else 1.0f
            val melodiDmgBonus = if (attacker.melodyBuffTimer > 0f) 1.12f else 1.0f
            var dmg = baseDmg * atkDef.damageMultiplier * attacker.damageBonusMult * comboBonus * ezaBonus * sealBonus * bossPhase3Bonus * madaraSusanooBasicBonus * juubiBonus * sageBonus * morvaBonus * fajarBonus * kianMomentumBonus * melodiDmgBonus

            val blocked = newDefender.isBlocking
            if (blocked) { dmg *= GameData.getCharacter(newDefender.characterId).blockDamageFactor; sfx?.playBlock() }
            else { if (isKick) sfx?.playKick() else sfx?.playPunch(); spawnBurst(particles, newDefender.x, newDefender.y + 62f, fxColor, if (isKick) 15 else 10) }

            if (newDefender.lightShieldTimer > 0f) {
                dmg *= 0.5f; newAttacker = newAttacker.copy(hp = (newAttacker.hp - 18f).coerceAtLeast(1f))
                texts.add(FloatingText(nextId++, "PANTUL!", newDefender.x, newDefender.y + 130f, GoldCoin, 0.95f))
            }
            val finalDmg = dmg.coerceIn(1f, 400f)
            val label = when { blocked -> "BLOK -${finalDmg.toInt()}"; ezaBonus > 1f -> "x1.3 -${finalDmg.toInt()}!"; else -> "-${finalDmg.toInt()}" }
            newDefender = applyDamage(newDefender, finalDmg, attacker.facing, isKick, particles, texts, label, blocked = blocked, sourceKey = if (isKick) "kick_${attacker.slot}" else "punch_${attacker.slot}", isBasic = true)
            if (!blocked && attacker.bossPhase == 3) newDefender = newDefender.copy(burnTimer = max(newDefender.burnTimer, 5.0f))

            if (!blocked) {
                val (pa, pd) = HeroKitExtensions.applyPassiveOnMeleeHit(newAttacker, newDefender, isKick, texts) { nextId++ }
                newAttacker = pa
                newDefender = pd
            }

            newAttacker = addComboAndDamage(newAttacker.copy(energy = (newAttacker.energy + 9f * newAttacker.energyGainMult).coerceAtMost(100f)), (finalDmg * 0.45f).toInt().coerceAtLeast(1), texts)
            shake = if (isKick) 5.5f else 3.5f
        } else sfx?.playMiss()
        return HitResolution(newAttacker, newDefender, shake)
    }

    private fun applyDamage(
        defender: FighterState, dmg: Float, knockDir: Int, isHeavy: Boolean,
        particles: MutableList<Particle>, texts: MutableList<FloatingText>, label: String,
        blocked: Boolean = false, isUltimate: Boolean = false, customColor: Color? = null,
        maxCap: Float = if (isUltimate) 500f else 400f,
        sourceKey: String = if (isUltimate) "ult" else "skill",
        castId: String = "",
        isBasic: Boolean = false,
        scaleForRoster: Boolean = true
    ): FighterState {
        // Kian super armor: -50% damage taken & uninterruptible!
        // Pasir sandBodyTimer: intangible evade!
        if (defender.sandBodyTimer > 0f && !isUltimate) {
            texts.add(FloatingText(nextId++, "PASIR!", defender.x, defender.y + 124f, Color(0xFFFDE047), 0.9f))
            return defender
        }
        // Untargetable states (Kamui vanish, Banish, Morva reviving) take 0 damage!
        if (NewEightHeroesKit.isUntargetable(defender)) return defender
        // Proportional scaling for uniform 5000 HP roster (45% of legacy damage)
        val rawCapped = dmg.coerceAtMost(maxCap)
        var adjDmg = if (scaleForRoster) rawCapped * 0.45f else rawCapped
        if (defender.armorTimer > 0f) adjDmg *= 0.5f
        if (defender.kuramaModeTimer > 0f) adjDmg *= 0.85f
        if (defender.susanooTimer > 0f) adjDmg *= 0.75f
        if (defender.blueSusanooTimer > 0f) adjDmg *= 0.60f
        if (defender.morvaRevived && defender.characterId == CharacterId.MORVA) adjDmg *= 1.25f
        if (defender.characterId == CharacterId.DAMAR && defender.kodamMode == 0 && defender.damarUltTimer <= 0f) adjDmg *= 1.10f
        if (defender.characterId == CharacterId.BESI) {
            adjDmg *= if (sourceKey.startsWith("proj_")) 0.80f else if (isBasic) 1.08f else 1.0f
        }
        if (defender.characterId == CharacterId.KIAN && defender.kianMomentumStacks > 0) {
            adjDmg *= (1f - defender.kianMomentumStacks * 0.04f).coerceAtLeast(0.80f)
        }

        // Jusin Ulti Cermin Karma: blocks damage completely!
        if (defender.characterId == CharacterId.JUSIN && defender.karmaUltTimer > 0f) {
            texts.add(FloatingText(nextId++, "PANTUL!", defender.x, defender.y + 126f, Color(0xFF38BDF8), 1.15f))
            return defender
        }

        // Dalang mind-control break if taking >= 150 dmg
        val nextDalangDmg = if (defender.dalangControllingTimer > 0f) defender.dalangControlDmgTaken + adjDmg else 0f
        val brokeControl = defender.dalangControllingTimer > 0f && nextDalangDmg >= 150f

        // Generic Shield (Jusin/Sera/Damar) & Bimo 200 HP brown shield absorb damage before HP!
        var genShieldLeft = defender.genericShieldHp
        if (genShieldLeft > 0f) {
            val absorbed = min(genShieldLeft, adjDmg)
            genShieldLeft -= absorbed
            adjDmg -= absorbed
            if (absorbed > 0f) texts.add(FloatingText(nextId++, "PERISAI -${absorbed.toInt()}", defender.x, defender.y + 104f, Color(0xFF38BDF8), 0.9f))
        }
        var shieldLeft = defender.bimoShieldHp
        if (shieldLeft > 0f) {
            val absorbed = min(shieldLeft, adjDmg)
            shieldLeft -= absorbed
            adjDmg -= absorbed
            if (absorbed > 0f) texts.add(FloatingText(nextId++, "PERISAI -${absorbed.toInt()}", defender.x, defender.y + 104f, Color(0xFFB45309), 0.9f))
        }

        var nextHp = (defender.hp - adjDmg).coerceAtLeast(0f)
        var nextRevived = defender.morvaRevived
        var nextReviving = defender.morvaRevivingTimer
        // Morva 1st death revive!
        if (nextHp <= 0f && defender.characterId == CharacterId.MORVA && !nextRevived && !defender.isFusion && !defender.isCacaSummon && !NewEightHeroesKit.isAntiReviveLocked(defender)) {
            nextHp = 1f; nextRevived = true; nextReviving = 1.5f
            texts.add(FloatingText(nextId++, "BANGKIT DARI KUBUR!", defender.x, 178f, Color(0xFFEF4444), 1.3f))
        }
        val noKnock = defender.rootTimer > 0f || defender.armorTimer > 0f || defender.freezeTimer > 0f || defender.sageModeTimer > 0f || defender.juubiModeTimer > 0f
        val dmgScale = (adjDmg / 40f).coerceIn(0.6f, 2.2f)
        val baseKb = when {
            blocked -> 90f
            isUltimate -> 340f
            isHeavy -> 250f
            else -> 120f
        }
        val kbVx = if (noKnock) 0f else knockDir * baseKb * dmgScale
        val kbVy = if (!blocked && (isHeavy || isUltimate) && !noKnock) (if (isUltimate) 280f else 220f) else defender.vy
        val hitstun = if (defender.armorTimer > 0f) 0f else if (blocked) 0.10f else 0.20f

        // Jeda sangat singkat supaya pukulan biasa terasa berbobot
        if (!blocked && isBasic) {
            hitstopTimer = max(hitstopTimer, if (isHeavy) 0.07f else 0.04f)
        }

        // Hitstop & distinct SFX for non-basic skills/Ultis only (never on basic punches!)
        if (!blocked && !isBasic) {
            if (isUltimate) {
                hitstopTimer = max(hitstopTimer, 0.14f)
                sfx?.playUltHit()
            } else {
                hitstopTimer = max(hitstopTimer, 0.09f)
                sfx?.playSkillHit()
            }
        }

        val oldInt = rawCapped.toInt()
        val newInt = adjDmg.toInt().coerceAtLeast(1)
        val displayLabel = if (oldInt > 0 && label.contains("-$oldInt")) {
            label.replace("-$oldInt", "-$newInt")
        } else label

        val textCol = when { blocked -> SintaCyan; isUltimate -> HpRed; adjDmg >= 65f -> GoldCoin; customColor != null -> customColor; else -> Color.White }
        texts.add(FloatingText(nextId++, displayLabel, defender.x + (Random.nextFloat() - 0.5f) * 24f, defender.y + 120f, textCol, if (isUltimate) 1.45f else if (adjDmg >= 65f) 1.25f else 1.0f, 0.85f, 0.85f))
        if (!blocked) {
            hitShake = max(hitShake, if (isUltimate) 14f else if (!isBasic) 8f else if (isHeavy) 5f else 2f)
            val hitX = defender.x - knockDir * 16f
            val hitY = defender.y + if (isHeavy) 46f else 68f
            spawnBurst(particles, hitX, hitY, Color.White, if (isUltimate) 10 else 4)
            repeat(min(if (isHeavy || isUltimate) 8 else 5, max(0, 110 - particles.size))) {
                particles.add(Particle(hitX, hitY, knockDir * (220f + Random.nextFloat() * 260f), (Random.nextFloat() - 0.5f) * 260f, Color(0xFFFFE082), 3f + Random.nextFloat() * 4f, 0.22f, 0.22f))
            }
        }

        // Defender energy gain fix: damage-based, >=0.5s cooldown per source, max 15% per single cast!
        val energyAdd = if (NewEightHeroesKit.isEnergyGainSealed(defender) || adjDmg <= 0f) {
            0f
        } else {
            val now = snapshot.elapsedMatchTime
            val cdKey = defender.slot to sourceKey
            val lastTime = lastDefenderEnergyTime[cdKey]
            val canGainByCd = lastTime == null || (now - lastTime) >= 0.5f
            if (!canGainByCd) {
                0f
            } else {
                val effCastId = castId.ifEmpty { sourceKey }
                val capKey = defender.slot to effCastId
                val lastCastTime = castDefenderEnergyTime[capKey]
                val prevAccum = if (lastCastTime == null || (now - lastCastTime) > 2.5f) 0f else (castDefenderEnergyAccum[capKey] ?: 0f)
                val remainingCap = (15f - prevAccum).coerceAtLeast(0f)
                val rawGain = (adjDmg / defender.maxHp.coerceAtLeast(1f)) * 100f * 1.2f * defender.energyGainMult
                val allowed = rawGain.coerceAtMost(remainingCap)
                if (allowed > 0f) {
                    lastDefenderEnergyTime[cdKey] = now
                    castDefenderEnergyAccum[capKey] = prevAccum + allowed
                    castDefenderEnergyTime[capKey] = now
                }
                allowed
            }
        }
        var resDef = defender.copy(
            hp = nextHp, bimoShieldHp = shieldLeft, genericShieldHp = genShieldLeft,
            energy = (defender.energy + energyAdd).coerceAtMost(100f),
            vx = kbVx, vy = kbVy,
            hitstunTimer = max(defender.hitstunTimer, hitstun),
            hitWobbleTimer = if (blocked) 0.08f else 0.22f,
            hitFlashTimer = 0.15f,
            comboCount = if (!blocked && defender.armorTimer <= 0f) 0 else defender.comboCount,
            dalangControlDmgTaken = if (brokeControl) 0f else nextDalangDmg,
            dalangControllingTimer = if (brokeControl) 0f else defender.dalangControllingTimer,
            morvaRevived = nextRevived, morvaRevivingTimer = nextReviving
        )
        // Jusin Passive heal on >80 dmg (nerfed: 30% heal, CD 5.5s)
        if (resDef.characterId == CharacterId.JUSIN && resDef.karmaUltTimer <= 0f && resDef.karmaPassiveCd <= 0f && adjDmg > 80f && nextHp > 0f) {
            resDef = NewEightHeroesKit.healSafe(resDef, adjDmg * 0.30f).copy(karmaPassiveCd = 5.5f)
        }
        // Sera Passive 100 shield on >150 dmg (nerfed: 100 shield, CD 6s)
        if (resDef.characterId == CharacterId.SERA && resDef.seraShieldCd <= 0f && adjDmg > 150f && nextHp > 0f) {
            resDef = NewEightHeroesKit.addGenericShield(resDef, 100f, 5.0f).copy(seraShieldCd = 6.0f)
        }
        return resDef
    }

    private fun applyItemEffect(
        item: ArenaItem, picker: FighterState, opponent: FighterState,
        particles: MutableList<Particle>, texts: MutableList<FloatingText>, projectiles: MutableList<ArenaProjectile>
    ): FighterState = when (item.type) {
        ItemType.NASI_KANTIN -> {
            // BAGIAN 1: Direct heal max 150!
            val healed = min(150f, picker.maxHp - picker.hp)
            texts.add(FloatingText(nextId++, "+${healed.toInt()} HP", picker.x, picker.y + 120f, Color(0xFF4EFF8A), 1.15f))
            picker.copy(hp = (picker.hp + 150f).coerceAtMost(picker.maxHp))
        }
        ItemType.BOLA_TES_ROH -> { texts.add(FloatingText(nextId++, "+30 ENERGI", picker.x, picker.y + 120f, SintaCyan, 1.15f)); picker.copy(energy = (picker.energy + 30f).coerceAtMost(100f)) }
        ItemType.SEPATU_LARI -> { texts.add(FloatingText(nextId++, "CEPAT 5s!", picker.x, picker.y + 120f, GoldCoin, 1.15f)); picker.copy(speedBoostTimer = 5.0f) }
        ItemType.BUKU_TEBAL -> {
            val dir = if (opponent.x >= picker.x) 1f else -1f
            projectiles.add(ArenaProjectile(nextId++, ProjectileKind.BOOK, picker.slot, picker.team, picker.x + dir * 32f, picker.y + 48f, dir * 680f, 0f, 75f, Color(0xFFFF6D3A), 16f, 2.5f))
            texts.add(FloatingText(nextId++, "LEMPAR BUKU!", picker.x, picker.y + 120f, Color(0xFFFF8855), 1.1f)); picker
        }
    }

    private fun updateTrainingDummy(dt: Float, dummy: FighterState, player: FighterState, items: List<ArenaItem>, particles: MutableList<Particle>, texts: MutableList<FloatingText>): BattleInput {
        return when (snapshot.trainingBehavior) {
            TrainingBehavior.DIAM -> BattleInput()
            TrainingBehavior.BERGERAK -> {
                val moveDir = if (sin(snapshot.elapsedMatchTime * 1.6f) >= 0f) 0.7f else -0.7f
                BattleInput(moveX = moveDir)
            }
            TrainingBehavior.MENYERANG -> {
                val d = abs(player.x - dummy.x); val dir = if (player.x >= dummy.x) 1f else -1f
                if (d > 140f) BattleInput(moveX = dir) else BattleInput(punchPressed = Random.nextFloat() < 0.08f)
            }
            TrainingBehavior.AI_SULIT -> updateAiForSlot(1, dt, dummy, player, items, particles, texts, BotDifficulty.HARD, AllyCommand.SERANG).input
        }
    }

    private data class AiResult(val input: BattleInput, val updatedBot: FighterState)

    private fun updateAiForSlot(
        slot: Int, dt: Float, bot: FighterState, target: FighterState, items: List<ArenaItem>,
        particles: MutableList<Particle>, texts: MutableList<FloatingText>,
        diff: BotDifficulty, allyCmd: AllyCommand
    ): AiResult {
        var newBot = bot
        if (slot == 1 && aiCounterTimer > 0f) aiCounterTimer = max(0f, aiCounterTimer - dt)
        if (aiSkillCooldownTry[slot] > 0f) aiSkillCooldownTry[slot] = max(0f, aiSkillCooldownTry[slot] - dt)

        if (allyCmd == AllyCommand.BERTAHAN) {
            val dist = abs(target.x - bot.x)
            return if (dist < 220f) AiResult(BattleInput(blockHeld = true), newBot) else AiResult(BattleInput(), newBot)
        }

        if (bot.characterId == CharacterId.KUNTILANAK_SEKOLAH && bot.monsterId == null) {
            if (kuntiLaughTimer > 0f) {
                kuntiLaughTimer -= dt
                if (kuntiLaughTimer <= 0f) {
                    val behindX = (target.x - target.facing * 95f).coerceIn(worldMinX, worldMaxX)
                    newBot = newBot.copy(x = behindX, facing = if (target.x >= behindX) 1 else -1)
                    return AiResult(BattleInput(kickPressed = true), newBot)
                }
                return AiResult(BattleInput(), newBot)
            }
            monsterSpecialTimer -= dt
            if (monsterSpecialTimer <= 0f) { monsterSpecialTimer = 4.8f; kuntiLaughTimer = 0.6f; texts.add(FloatingText(nextId++, "HIHIHI...", bot.x, bot.y + 135f, Color(0xFFE0FBFC), 1.2f)); return AiResult(BattleInput(), newBot) }
        }

        // Delegate smart offline AI to BotBrain (zero stat cheats!)
        val enemyUltActive = (pendingUltSlot != -1 && pendingUltSlot != slot && (pendingUltSlot % 2) != bot.team) ||
            (target.action == FighterAction.ULTIMATE && target.actionTimer < 0.7f)
        val input = botBrain.update(
            slot = slot,
            dt = dt,
            bot = newBot,
            target = target,
            projectiles = snapshot.projectiles,
            items = items,
            diff = diff,
            allyCmd = allyCmd,
            playerSkillSpamCount = playerSkillSpamCount,
            enemyUltActive = enemyUltActive
        )
        aiInputs[slot] = input
        return AiResult(input, newBot)
    }

    private fun updateFx(
        dt: Float, particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>, cracks: MutableList<GroundCrack>,
        bolts: MutableList<LightningBolt>, beams: MutableList<BeamEffect>,
        chains: MutableList<ChainBindEffect>, spikes: MutableList<GroundSpikeEffect>
    ) {
        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            val p = pIter.next(); val life = p.life - dt
            if (life <= 0f) pIter.remove() else {
                val vy = when { p.isDebris -> p.vy - 980f * dt; p.isSnow -> p.vy * 0.98f; else -> p.vy * 0.94f }
                pIter.set(p.copy(x = p.x + p.vx * dt, y = (p.y + vy * dt).coerceAtLeast(0f), vy = vy, life = life))
            }
        }
        val sIter = slashes.listIterator(); while (sIter.hasNext()) { val s = sIter.next(); val l = s.life - dt; if (l <= 0f) sIter.remove() else sIter.set(s.copy(life = l)) }
        val tIter = texts.listIterator(); while (tIter.hasNext()) { val t = tIter.next(); val l = t.life - dt; if (l <= 0f) tIter.remove() else tIter.set(t.copy(y = t.y + 42f * dt, life = l)) }
        val cIter = cracks.listIterator(); while (cIter.hasNext()) { val c = cIter.next(); val l = c.life - dt; if (l <= 0f) cIter.remove() else cIter.set(c.copy(life = l)) }
        val bIter = bolts.listIterator(); while (bIter.hasNext()) { val b = bIter.next(); val l = b.life - dt; if (l <= 0f) bIter.remove() else bIter.set(b.copy(life = l)) }
        val bmIter = beams.listIterator(); while (bmIter.hasNext()) { val bm = bmIter.next(); val l = bm.life - dt; if (l <= 0f) bmIter.remove() else bmIter.set(bm.copy(life = l)) }
        val chIter = chains.listIterator(); while (chIter.hasNext()) { val ch = chIter.next(); val l = ch.life - dt; if (l <= 0f) chIter.remove() else chIter.set(ch.copy(life = l)) }
        val spIter = spikes.listIterator(); while (spIter.hasNext()) { val sp = spIter.next(); val l = sp.life - dt; if (l <= 0f) spIter.remove() else spIter.set(sp.copy(life = l)) }
    }

    private fun spawnBurst(particles: MutableList<Particle>, x: Float, y: Float, color: Color, count: Int, isDebris: Boolean = false, isLeaf: Boolean = false) {
        if (particles.size >= 110) return
        val allowed = min(count, 110 - particles.size)
        repeat(allowed) {
            val angle = Random.nextFloat() * 6.28318f
            val speed = if (isDebris) Random.nextFloat() * 280f + 95f else Random.nextFloat() * 260f + 65f
            particles.add(Particle(x, y, cos(angle) * speed, if (isDebris) Random.nextFloat() * 300f + 170f else sin(angle) * speed, color, if (isDebris) Random.nextFloat() * 8f + 5f else Random.nextFloat() * 6f + 3f, if (isDebris) 0.7f else 0.48f, if (isDebris) 0.7f else 0.58f, isDebris = isDebris, isLeaf = isLeaf))
        }
    }
}
