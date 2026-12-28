package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.RakaFlame
import com.example.ui.theme.SintaCyan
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
    private val sfx: SoundEffectsManager? = null
) {
    private val worldMinX = 76f
    private val worldMaxX = 924f
    private val baseSpeed = 290f
    private val gravity = 1620f
    private val baseJumpVy = 670f
    private val dashSpeed = 760f
    private val dashDuration = 0.16f
    private val dashCooldownTime = 0.95f
    private val punchDuration = 0.28f
    private val punchCooldown = 0.30f
    private val punchRange = 128f
    private val punchDamage = 50f // 10x HP scale
    private val kickDuration = 0.40f
    private val kickCooldown = 0.56f
    private val kickRange = 164f
    private val kickDamage = 100f // 10x HP scale
    private val itemSpawnInterval = 8.0f

    private var nextId = 1
    private var itemSpawnTimer = 4.5f
    private var botThinkTimer = 0.32f
    private var botInput = BattleInput()
    private var monsterSpecialTimer = 3.2f
    private var kuntiLaughTimer = 0f

    // Smart Counter AI state
    private var lastPlayerSkillSlot = -1
    private var playerSkillSpamCount = 0
    private var aiCounterTimer = 0f
    private var aiSkillCooldownTry = 0.9f
    private var p1PunchComboStep = 0

    // Pending multi-hit queues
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
    private var pendingStonePunchDmg = 28f

    private var pendingShurikens = 0
    private var pendingShurikenTimer = 0f
    private var pendingShurikenCasterSlot = -1

    private var snapshot: BattleSnapshot
    private val roundsNeededToWin: Int = if (mode == GameMode.STORY || mode == GameMode.TOURNAMENT) 1 else 2

    init {
        snapshot = createInitialSnapshot(1, 0, 0, 0f, 0, 0)
    }

    fun getSnapshot(): BattleSnapshot = snapshot

    fun togglePause() {
        if (snapshot.roundPhase != RoundPhase.MATCH_END) snapshot = snapshot.copy(isPaused = !snapshot.isPaused)
    }

    fun setPaused(paused: Boolean) {
        snapshot = snapshot.copy(isPaused = paused)
    }

    fun restartMatch() {
        clearQueues()
        itemSpawnTimer = 4.5f
        botThinkTimer = 0.32f
        monsterSpecialTimer = 3.2f
        kuntiLaughTimer = 0f
        lastPlayerSkillSlot = -1
        playerSkillSpamCount = 0
        aiCounterTimer = 0f
        p1PunchComboStep = 0
        botInput = BattleInput()
        snapshot = createInitialSnapshot(1, 0, 0, 0f, 0, 0)
    }

    private fun clearQueues() {
        pendingLightningStrikes = 0
        pendingClaws = 0
        pendingTenSlashes = 0
        pendingStonePunches = 0
        pendingShurikens = 0
    }

    private fun createFighter(
        slot: Int,
        charId: CharacterId,
        skinId: String,
        upg: StatUpgrade,
        x: Float,
        facing: Int,
        wins: Int,
        maxCombo: Int,
        totalDmg: Int
    ): FighterState {
        val def = GameData.getCharacter(charId)
        val skin = GameData.getSkin(skinId, charId)
        val maxHp = def.maxHp.toFloat() + upg.bonusHp
        return FighterState(
            slot = slot,
            characterId = charId,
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
        val p1 = createFighter(0, p1CharId, p1SkinId, p1Upgrade, 260f, 1, p1Wins, p1MaxCombo, p1TotalDmg)
        val p2 = createFighter(1, p2CharId, p2SkinId, p2Upgrade, 740f, -1, p2Wins, 0, 0)
        return BattleSnapshot(
            mode = mode,
            storyStageNumber = storyStageNumber,
            arenaId = arenaId,
            difficulty = difficulty,
            p1 = p1,
            p2 = p2,
            roundNumber = roundNumber,
            roundTimer = if (p2CharId == CharacterId.KEPALA_SEKOLAH_IBLIS) 120f else 60f,
            roundPhase = RoundPhase.INTRO,
            phaseTimer = 1.35f,
            bannerText = when {
                mode == GameMode.TOURNAMENT -> if (p2CharId == CharacterId.KEPALA_SEKOLAH_IBLIS) "FINAL!" else "TURNAMEN"
                mode == GameMode.STORY -> "LEVEL $storyStageNumber"
                else -> "RONDE $roundNumber"
            },
            elapsedMatchTime = elapsed,
            desks = createInitialDesks()
        )
    }

    private fun slashStyleFor(charId: CharacterId): String = when (charId) {
        CharacterId.EZA, CharacterId.GILANG -> "CLAW"
        CharacterId.TANIA -> "WHIP"
        CharacterId.NADIA -> "FAN"
        CharacterId.FAJAR, CharacterId.SASUKE -> "SWORD"
        CharacterId.KIAN, CharacterId.SAKURA, CharacterId.RAKA -> "FIST"
        else -> "ARC"
    }

    fun step(dt: Float, rawP1Input: BattleInput, rawP2Input: BattleInput?): BattleSnapshot {
        if (snapshot.isPaused || snapshot.roundPhase == RoundPhase.MATCH_END) return snapshot

        var p1 = snapshot.p1
        var p2 = snapshot.p2
        var roundTimer = snapshot.roundTimer
        var phase = snapshot.roundPhase
        var phaseTimer = snapshot.phaseTimer
        var bannerText = snapshot.bannerText
        var ultOverlayTimer = max(0f, snapshot.ultimateOverlayTimer - dt)
        val ultDuration = snapshot.ultimateOverlayDuration.coerceAtLeast(0.1f)
        var ultCasterSlot = snapshot.ultimateCasterSlot
        var ultCasterChar = snapshot.ultimateCasterChar
        var ultCasterRarity = snapshot.ultimateCasterSkinRarity
        var ultCasterColor = snapshot.ultimateCasterColor
        var ultTitle = snapshot.ultimateTitle
        var ultWaveProgress = if (ultOverlayTimer > 0f) (1f - ultOverlayTimer / ultDuration).coerceIn(0f, 1f) else 0f
        val eliteFlash = max(0f, snapshot.eliteFlashTimer - dt)
        var shake = max(0f, snapshot.screenShake - dt * 28f)
        var elapsed = snapshot.elapsedMatchTime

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

        updateFx(dt, particles, slashes, texts, cracks, bolts, beams, chains, spikes)

        val targetZoom = if (ultOverlayTimer > 0.25f) 1.18f else 1.0f
        val targetFocusX = when {
            ultOverlayTimer > 0.25f && ultCasterSlot == 0 -> p1.x
            ultOverlayTimer > 0.25f && ultCasterSlot == 1 -> p2.x
            else -> 500f
        }
        val camZoom = snapshot.cameraZoom + (targetZoom - snapshot.cameraZoom) * (dt * 8f).coerceAtMost(1f)
        val camFocusX = snapshot.cameraFocusX + (targetFocusX - snapshot.cameraFocusX) * (dt * 6f).coerceAtMost(1f)

        if (phase == RoundPhase.INTRO) {
            phaseTimer -= dt
            bannerText = if (phaseTimer > 0.45f) {
                when {
                    mode == GameMode.TOURNAMENT -> if (p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) "FINAL BOSS!" else "TURNAMEN"
                    mode == GameMode.STORY -> if (p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) "BOSS FINAL!" else "LEVEL $storyStageNumber"
                    else -> "RONDE ${snapshot.roundNumber}"
                }
            } else "MULAI!"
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
            return snapshot
        }

        if (phase == RoundPhase.ROUND_END) {
            phaseTimer -= dt
            p1 = applyPassiveTimersAndGravity(p1, dt)
            p2 = applyPassiveTimersAndGravity(p2, dt)
            if (phaseTimer <= 0f) {
                if (p1.roundWins >= roundsNeededToWin || p2.roundWins >= roundsNeededToWin) {
                    phase = RoundPhase.MATCH_END
                    bannerText = if (p1.roundWins >= roundsNeededToWin) "MENANG!" else "KALAH"
                } else {
                    clearQueues()
                    itemSpawnTimer = 4.5f
                    snapshot = createInitialSnapshot(snapshot.roundNumber + 1, p1.roundWins, p2.roundWins, elapsed, p1.maxCombo, p1.totalDamageDealt)
                    return snapshot
                }
            }
            snapshot = snapshot.copy(
                p1 = p1, p2 = p2, roundPhase = phase, phaseTimer = phaseTimer, bannerText = bannerText,
                ultimateOverlayTimer = ultOverlayTimer, ultimateWaveProgress = ultWaveProgress,
                eliteFlashTimer = eliteFlash, cameraZoom = camZoom, cameraFocusX = camFocusX,
                screenShake = shake, particles = particles, slashes = slashes, floatingTexts = texts,
                cracks = cracks, bolts = bolts, beams = beams, whirlpools = whirlpools,
                poisonPools = poisonPools, tornadoes = tornadoes, iceWalls = iceWalls,
                clones = clones, chains = chains, spikes = spikes, minions = minions, projectiles = projectiles
            )
            return snapshot
        }

        // === FIGHT PHASE ===
        elapsed += dt
        roundTimer = max(0f, roundTimer - dt)

        // Boss 3-phase logic
        if (p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) {
            val hpRatio = p2.hp / p2.maxHp
            if (p2.bossPhase == 1 && hpRatio <= 0.67f && !p2.bossSummonedPhase2) {
                p2 = p2.copy(bossPhase = 2, bossSummonedPhase2 = true)
                minions.add(MinionEntity(nextId++, (p2.x - 130f).coerceIn(worldMinX, worldMaxX), 90f, vy = 120f))
                minions.add(MinionEntity(nextId++, (p2.x + 110f).coerceIn(worldMinX, worldMaxX), 120f, vy = 120f))
                texts.add(FloatingText(nextId++, "FASE 2: PANGGIL KECOA!", p2.x, 165f, BossCrimson, 1.35f, 1.5f, 1.5f))
                spawnBurst(particles, p2.x, 60f, Color(0xFFFF7B29), 28)
                shake = 14f
                sfx?.playUltimate(false)
            } else if (p2.bossPhase < 3 && hpRatio <= 0.34f) {
                p2 = p2.copy(bossPhase = 3, auraColor = Color(0xFFFF3D00))
                texts.add(FloatingText(nextId++, "FASE 3: AMUKAN IBLIS!", p2.x, 180f, Color(0xFFFF4D00), 1.45f, 1.6f, 1.6f))
                spawnBurst(particles, p2.x, 80f, BossCrimson, 36)
                cracks.add(GroundCrack(p2.x, 3.0f, 3.0f, BossCrimson))
                shake = 18f
                sfx?.playUltimate(true)
            }
        }

        // === PENDING MULTI-HIT QUEUES ===
        if (pendingLightningStrikes > 0) {
            pendingLightningTimer -= dt
            if (pendingLightningTimer <= 0f) {
                pendingLightningTimer = 0.21f
                pendingLightningStrikes--
                val casterIsP1 = pendingLightningCasterSlot == 0
                val caster = if (casterIsP1) p1 else p2
                val target = if (casterIsP1) p2 else p1
                val dmg = 50f * caster.damageBonusMult
                bolts.add(LightningBolt(target.x + (Random.nextFloat() - 0.5f) * 26f, 0.34f, 0.34f, Random.nextInt(), pendingLightningColor))
                val res = applyDamage(target, dmg, target.facing * -1, true, particles, texts, "⚡ -${dmg.toInt()}", isUltimate = true)
                if (casterIsP1) {
                    p2 = res
                    p1 = addComboAndDamage(p1, dmg.toInt(), texts)
                } else {
                    p1 = res
                    p2 = addComboAndDamage(p2, dmg.toInt(), texts)
                }
                spawnBurst(particles, target.x, target.y + 40f, pendingLightningColor, 16)
                sfx?.playKick()
                shake = max(shake, 9f)
            }
        }

        if (pendingClaws > 0) {
            pendingClawTimer -= dt
            if (pendingClawTimer <= 0f) {
                pendingClawTimer = 0.14f
                pendingClaws--
                val caster = if (pendingClawCasterSlot == 0) p1 else p2
                val target = if (pendingClawCasterSlot == 0) p2 else p1
                slashes.add(SlashEffect(caster.x + caster.facing * 76f, caster.y + 62f + (pendingClaws - 1) * 14f, caster.facing, caster.auraColor, true, false, 0.28f, 0.28f, style = "CLAW", scale = 1.15f))
                if (abs(target.x - caster.x) < 200f) {
                    val dmg = 60f * caster.damageBonusMult
                    val res = applyDamage(target, dmg, caster.facing, false, particles, texts, "-${dmg.toInt()}", customColor = caster.auraColor)
                    if (pendingClawCasterSlot == 0) {
                        p2 = res
                        p1 = addComboAndDamage(p1, dmg.toInt(), texts)
                    } else {
                        p1 = res
                        p2 = addComboAndDamage(p2, dmg.toInt(), texts)
                    }
                    spawnBurst(particles, target.x, target.y + 52f, caster.auraColor, 14)
                    shake = max(shake, 6.5f)
                    sfx?.playPunch()
                }
            }
        }

        if (pendingTenSlashes > 0) {
            pendingTenSlashTimer -= dt
            if (pendingTenSlashTimer <= 0f) {
                pendingTenSlashTimer = 0.08f
                pendingTenSlashes--
                val casterIsP1 = pendingTenSlashCasterSlot == 0
                val caster = if (casterIsP1) p1 else p2
                val target = if (casterIsP1) p2 else p1
                val side = if (pendingTenSlashes % 2 == 0) 1 else -1
                val dashX = (target.x - side * 52f).coerceIn(worldMinX, worldMaxX)
                slashes.add(SlashEffect(target.x, target.y + 60f + (Random.nextFloat() - 0.5f) * 34f, side, caster.auraColor, true, true, 0.24f, 0.24f, style = "CROSS", scale = 0.95f))
                val dmg = 26f * caster.damageBonusMult
                val res = applyDamage(target, dmg, side, pendingTenSlashes == 0, particles, texts, "-${dmg.toInt()}", isUltimate = true, customColor = caster.auraColor)
                if (casterIsP1) {
                    p1 = addComboAndDamage(p1.copy(x = dashX, facing = side, spiritLunge = 1f), dmg.toInt(), texts)
                    p2 = res
                } else {
                    p2 = addComboAndDamage(p2.copy(x = dashX, facing = side, spiritLunge = 1f), dmg.toInt(), texts)
                    p1 = res
                }
                spawnBurst(particles, target.x, target.y + 56f, caster.auraColor, 10)
                sfx?.playPunch()
                shake = max(shake, 7f)
            }
        }

        if (pendingStonePunches > 0) {
            pendingStonePunchTimer -= dt
            if (pendingStonePunchTimer <= 0f) {
                pendingStonePunchTimer = if (pendingStonePunches > 8) 0.06f else 0.09f
                pendingStonePunches--
                val casterIsP1 = pendingStonePunchCasterSlot == 0
                val caster = if (casterIsP1) p1 else p2
                val target = if (casterIsP1) p2 else p1
                slashes.add(SlashEffect(caster.x + caster.facing * 72f, caster.y + 58f + (Random.nextFloat() - 0.5f) * 36f, caster.facing, caster.auraColor, false, false, 0.22f, 0.22f, style = "FIST", scale = 0.85f))
                if (abs(target.x - caster.x) < 210f) {
                    val dmg = pendingStonePunchDmg * caster.damageBonusMult
                    val isLast = pendingStonePunches == 0
                    val res = applyDamage(target, dmg, caster.facing, isLast, particles, texts, "-${dmg.toInt()}", isUltimate = pendingStonePunchDmg <= 20f, customColor = caster.auraColor)
                    if (casterIsP1) {
                        p2 = res
                        p1 = addComboAndDamage(p1.copy(spiritLunge = 0.9f), dmg.toInt(), texts)
                    } else {
                        p1 = res
                        p2 = addComboAndDamage(p2.copy(spiritLunge = 0.9f), dmg.toInt(), texts)
                    }
                    spawnBurst(particles, target.x, target.y + 54f, caster.auraColor, 8, isDebris = true)
                    sfx?.playPunch()
                    shake = max(shake, 6f)
                }
            }
        }

        if (pendingShurikens > 0) {
            pendingShurikenTimer -= dt
            if (pendingShurikenTimer <= 0f) {
                pendingShurikenTimer = 0.09f
                pendingShurikens--
                val caster = if (pendingShurikenCasterSlot == 0) p1 else p2
                val target = if (pendingShurikenCasterSlot == 0) p2 else p1
                val dir = if (target.x >= caster.x) 1f else -1f
                projectiles.add(
                    ArenaProjectile(
                        id = nextId++,
                        kind = ProjectileKind.SHURIKEN,
                        ownerSlot = caster.slot,
                        x = caster.x + dir * 34f,
                        y = caster.y + 58f + (pendingShurikens - 2) * 8f,
                        vx = dir * 740f,
                        vy = 0f,
                        damage = 38f * caster.damageBonusMult,
                        color = caster.auraColor,
                        radius = 12f,
                        life = 2.6f
                    )
                )
                sfx?.playDash()
            }
        }

        // Status ticks (burn, Amaterasu black flames, poison, fire shield, light shield, rain heal, seal)
        p1 = applyStatusTicks(p1, dt, particles, texts)
        if (p1.fireShieldTimer > 0f && abs(p1.x - p2.x) < 128f && p1.fireShieldTickAcc < dt) {
            val dmg = 18f * p1.damageBonusMult
            p2 = applyDamage(p2, dmg, p1.facing, false, particles, texts, "🔥 -${dmg.toInt()}", blocked = p2.isBlocking, customColor = p1.auraColor)
        }
        p2 = applyStatusTicks(p2, dt, particles, texts)
        if (p2.fireShieldTimer > 0f && abs(p2.x - p1.x) < 128f && p2.fireShieldTickAcc < dt) {
            val dmg = 18f * p2.damageBonusMult
            p1 = applyDamage(p1, dmg, p2.facing, false, particles, texts, "🔥 -${dmg.toInt()}", blocked = p1.isBlocking, customColor = p2.auraColor)
        }

        // Track player skill spam for Smart Counter AI
        val p1SkillPressed = when {
            rawP1Input.skill1Pressed -> 1
            rawP1Input.skill2Pressed -> 2
            rawP1Input.skill3Pressed -> 3
            else -> -1
        }
        if (p1SkillPressed != -1 && mode != GameMode.TWO_PLAYER) {
            if (p1SkillPressed == lastPlayerSkillSlot) {
                playerSkillSpamCount++
            } else {
                lastPlayerSkillSlot = p1SkillPressed
                playerSkillSpamCount = 1
            }
            if (playerSkillSpamCount >= 2 || rawP1Input.ultimatePressed) {
                aiCounterTimer = 0.72f
            }
        }

        // Read P2 / Smart AI input
        val p2Input = if (mode == GameMode.TWO_PLAYER) {
            rawP2Input ?: BattleInput()
        } else {
            val aiRes = updateBotOrMonsterAi(dt, p2, p1, items, particles, texts)
            p2 = aiRes.updatedBot
            aiRes.input
        }

        if (p1.action != FighterAction.PUNCH && p1.action != FighterAction.KICK && p1.action != FighterAction.SKILL && p1.action != FighterAction.ULTIMATE && p1.stunTimer <= 0f) {
            p1 = p1.copy(facing = if (p2.x >= p1.x) 1 else -1)
        }
        if (p2.action != FighterAction.PUNCH && p2.action != FighterAction.KICK && p2.action != FighterAction.SKILL && p2.action != FighterAction.ULTIMATE && p2.stunTimer <= 0f) {
            p2 = p2.copy(facing = if (p1.x >= p2.x) 1 else -1)
        }

        // Active Skills for P1 (3s / 6s / 10s cooldowns)
        if (p1.stunTimer <= 0f && p1.hitstunTimer <= 0f && p1.action != FighterAction.FALL) {
            if (rawP1Input.skill1Pressed && p1.skill1Cooldown <= 0f) {
                val res = triggerSkill(1, p1, p2, particles, slashes, texts, projectiles, beams, whirlpools, poisonPools, tornadoes, iceWalls, clones, cracks, spikes)
                p1 = res.caster.copy(skill1Cooldown = 3.0f)
                p2 = res.target
                shake = max(shake, res.shake)
            } else if (rawP1Input.skill2Pressed && p1.skill2Cooldown <= 0f) {
                val res = triggerSkill(2, p1, p2, particles, slashes, texts, projectiles, beams, whirlpools, poisonPools, tornadoes, iceWalls, clones, cracks, spikes)
                p1 = res.caster.copy(skill2Cooldown = 6.0f)
                p2 = res.target
                shake = max(shake, res.shake)
            } else if (rawP1Input.skill3Pressed && p1.skill3Cooldown <= 0f) {
                val res = triggerSkill(3, p1, p2, particles, slashes, texts, projectiles, beams, whirlpools, poisonPools, tornadoes, iceWalls, clones, cracks, spikes)
                p1 = res.caster.copy(skill3Cooldown = 10.0f)
                p2 = res.target
                shake = max(shake, res.shake)
            }
        }

        // Active Skills for P2 (Smart AI or 2P)
        if (p2.stunTimer <= 0f && p2.hitstunTimer <= 0f && p2.action != FighterAction.FALL && !p2.characterId.isMonster) {
            if (p2Input.skill1Pressed && p2.skill1Cooldown <= 0f) {
                val res = triggerSkill(1, p2, p1, particles, slashes, texts, projectiles, beams, whirlpools, poisonPools, tornadoes, iceWalls, clones, cracks, spikes)
                p2 = res.caster.copy(skill1Cooldown = 3.0f)
                p1 = res.target
                shake = max(shake, res.shake)
            } else if (p2Input.skill2Pressed && p2.skill2Cooldown <= 0f) {
                val res = triggerSkill(2, p2, p1, particles, slashes, texts, projectiles, beams, whirlpools, poisonPools, tornadoes, iceWalls, clones, cracks, spikes)
                p2 = res.caster.copy(skill2Cooldown = 6.0f)
                p1 = res.target
                shake = max(shake, res.shake)
            } else if (p2Input.skill3Pressed && p2.skill3Cooldown <= 0f) {
                val res = triggerSkill(3, p2, p1, particles, slashes, texts, projectiles, beams, whirlpools, poisonPools, tornadoes, iceWalls, clones, cracks, spikes)
                p2 = res.caster.copy(skill3Cooldown = 10.0f)
                p1 = res.target
                shake = max(shake, res.shake)
            }
        }

        // Move fighters + gravity + pose phases
        p1 = updateFighter(p1, rawP1Input, dt, particles)
        p2 = updateFighter(p2, p2Input, dt, particles)

        // Update whirlpools (Sinta Skill 2)
        val wIter = whirlpools.listIterator()
        while (wIter.hasNext()) {
            val wp = wIter.next()
            val life = wp.life - dt
            if (life <= 0f) wIter.remove() else {
                val target = if (wp.ownerSlot == 0) p2 else p1
                val pullDir = if (wp.x >= target.x) 1f else -1f
                val pulledX = (target.x + pullDir * 145f * dt).coerceIn(worldMinX, worldMaxX)
                var tick = wp.tickAcc + dt
                if (tick >= 0.45f) {
                    tick -= 0.45f
                    if (abs(target.x - wp.x) < 165f) {
                        val dmg = 34f * (if (wp.ownerSlot == 0) p1.damageBonusMult else p2.damageBonusMult)
                        val res = applyDamage(target.copy(x = pulledX), dmg, pullDir.toInt(), false, particles, texts, "PUSAR -${dmg.toInt()}", customColor = wp.color)
                        if (wp.ownerSlot == 0) {
                            p2 = res
                            p1 = addComboAndDamage(p1, dmg.toInt(), texts)
                        } else {
                            p1 = res
                            p2 = addComboAndDamage(p2, dmg.toInt(), texts)
                        }
                    }
                } else {
                    if (wp.ownerSlot == 0) p2 = target.copy(x = pulledX) else p1 = target.copy(x = pulledX)
                }
                wIter.set(wp.copy(life = life, tickAcc = tick))
            }
        }

        // Update poison pools (Tania Skill 2)
        val ppIter = poisonPools.listIterator()
        while (ppIter.hasNext()) {
            val pool = ppIter.next()
            val life = pool.life - dt
            if (life <= 0f) ppIter.remove() else {
                val target = if (pool.ownerSlot == 0) p2 else p1
                var tick = pool.tickAcc + dt
                if (tick >= 0.45f) {
                    tick -= 0.45f
                    if (abs(target.x - pool.x) < 110f && target.y < 60f) {
                        val dmg = 30f * (if (pool.ownerSlot == 0) p1.damageBonusMult else p2.damageBonusMult)
                        val res = applyDamage(target, dmg, target.facing * -1, false, particles, texts, "RACUN -${dmg.toInt()}", customColor = Color(0xFF4ADE80))
                            .copy(poisonTimer = 3.0f)
                        if (pool.ownerSlot == 0) {
                            p2 = res
                            p1 = addComboAndDamage(p1, dmg.toInt(), texts)
                        } else {
                            p1 = res
                            p2 = addComboAndDamage(p2, dmg.toInt(), texts)
                        }
                    }
                }
                ppIter.set(pool.copy(life = life, tickAcc = tick))
            }
        }

        // Update tornadoes (Gilang Skill 2)
        val tIter = tornadoes.listIterator()
        while (tIter.hasNext()) {
            val tor = tIter.next()
            val life = tor.life - dt
            val nx = tor.x + tor.vx * dt
            if (life <= 0f || nx < 30f || nx > 970f) tIter.remove() else {
                val target = if (tor.ownerSlot == 0) p2 else p1
                var tick = tor.tickAcc + dt
                if (abs(target.x - nx) < 68f && tick >= 0.25f) {
                    tick -= 0.25f
                    val dmg = 26f * (if (tor.ownerSlot == 0) p1.damageBonusMult else p2.damageBonusMult)
                    val res = applyDamage(target, dmg, if (tor.vx >= 0) 1 else -1, false, particles, texts, "ANGIN -${dmg.toInt()}", customColor = tor.color)
                        .copy(vy = 320f)
                    if (tor.ownerSlot == 0) {
                        p2 = res
                        p1 = addComboAndDamage(p1, dmg.toInt(), texts)
                    } else {
                        p1 = res
                        p2 = addComboAndDamage(p2, dmg.toInt(), texts)
                    }
                }
                tIter.set(tor.copy(x = nx, life = life, tickAcc = tick))
            }
        }

        // Update ice walls (Nadia Skill 3)
        val iwIter = iceWalls.listIterator()
        while (iwIter.hasNext()) {
            val wall = iwIter.next()
            val life = wall.life - dt
            if (life <= 0f) iwIter.remove() else {
                val enemy = if (wall.ownerSlot == 0) p2 else p1
                if (abs(enemy.x - wall.x) < 42f && enemy.y < 95f) {
                    val push = if (enemy.x >= wall.x) 1 else -1
                    val dmg = 45f
                    val res = enemy.copy(x = (wall.x + push * 52f).coerceIn(worldMinX, worldMaxX), slowTimer = 2.0f)
                    if (wall.ownerSlot == 0) p2 = applyDamage(res, dmg, push, false, particles, texts, "BEKU -${dmg.toInt()}", customColor = wall.color)
                    else p1 = applyDamage(res, dmg, push, false, particles, texts, "BEKU -${dmg.toInt()}", customColor = wall.color)
                }
                iwIter.set(wall.copy(life = life))
            }
        }

        // Update clones (Naruto Kage Bunshin & assist clones)
        val clIter = clones.listIterator()
        while (clIter.hasNext()) {
            val cl = clIter.next()
            val life = cl.life - dt
            if (life <= 0f) clIter.remove() else {
                val nx = (cl.x + cl.vx * dt).coerceIn(worldMinX, worldMaxX)
                val ny = max(0f, cl.y + cl.vy * dt)
                val target = if (cl.ownerSlot == 0) p2 else p1
                var hitApplied = cl.hitApplied
                if (!hitApplied && abs(nx - target.x) < 58f && abs(ny - target.y) < 76f) {
                    hitApplied = true
                    val dmg = 45f * (if (cl.ownerSlot == 0) p1.damageBonusMult else p2.damageBonusMult)
                    val res = applyDamage(target, dmg, cl.facing, false, particles, texts, "BUNSHIN -${dmg.toInt()}", customColor = cl.color)
                    if (cl.ownerSlot == 0) {
                        p2 = res
                        p1 = addComboAndDamage(p1, dmg.toInt(), texts)
                    } else {
                        p1 = res
                        p2 = addComboAndDamage(p2, dmg.toInt(), texts)
                    }
                    slashes.add(SlashEffect(target.x, target.y + 56f, cl.facing, cl.color, false, false, 0.2f, 0.2f, scale = 0.85f))
                    spawnBurst(particles, target.x, target.y + 54f, cl.color, 10)
                    sfx?.playPunch()
                }
                clIter.set(cl.copy(x = nx, y = ny, life = life, hitApplied = hitApplied))
            }
        }

        // Update projectiles
        val prIter = projectiles.listIterator()
        while (prIter.hasNext()) {
            val pr = prIter.next()
            val life = pr.life - dt
            if (life <= 0f) {
                prIter.remove()
                continue
            }
            val caster = if (pr.ownerSlot == 0) p1 else p2
            val target = if (pr.ownerSlot == 0) p2 else p1
            if (pr.orbitTimer > 0f) {
                val nextAngle = pr.orbitAngle + dt * 6.5f
                val ox = caster.x + cos(nextAngle) * 58f
                val oy = caster.y + 62f + sin(nextAngle) * 30f
                val nextOrbit = pr.orbitTimer - dt
                if (nextOrbit <= 0f) {
                    val dirX = target.x - ox
                    val dirY = (target.y + 52f) - oy
                    val len = hypot(dirX, dirY).coerceAtLeast(1f)
                    val spd = if (pr.kind == ProjectileKind.SHARP_LEAF) 720f else 640f
                    prIter.set(pr.copy(x = ox, y = oy, vx = dirX / len * spd, vy = dirY / len * spd, orbitTimer = 0f, orbitAngle = nextAngle, life = life))
                } else {
                    prIter.set(pr.copy(x = ox, y = oy, orbitTimer = nextOrbit, orbitAngle = nextAngle, life = life))
                }
                continue
            }

            val nx = pr.x + pr.vx * dt
            val ny = pr.y + pr.vy * dt

            // Ice wall blocks enemy projectiles!
            val hitWall = iceWalls.firstOrNull { it.ownerSlot != pr.ownerSlot && abs(nx - it.x) < 28f && ny < 105f }
            if (hitWall != null) {
                spawnBurst(particles, nx, ny, Color(0xFFCCF2FF), 10)
                prIter.remove()
                continue
            }

            if (abs(nx - target.x) < pr.radius + 32f && abs(ny - (target.y + 52f)) < pr.radius + 52f) {
                val big = pr.damage >= 100f || pr.knockHeavy
                val res = applyDamage(target, pr.damage, if (pr.vx >= 0) 1 else -1, big, particles, texts, "-${pr.damage.toInt()}", isUltimate = pr.kind == ProjectileKind.RASENSHURIKEN, customColor = if (big) GoldCoin else pr.color)
                    .let { if (pr.applySlow) it.copy(slowTimer = max(it.slowTimer, 2.2f)) else it }
                if (pr.ownerSlot == 0) {
                    p2 = res
                    p1 = addComboAndDamage(p1, pr.damage.toInt(), texts)
                } else {
                    p1 = res
                    p2 = addComboAndDamage(p2, pr.damage.toInt(), texts)
                }
                spawnBurst(particles, nx, ny, pr.color, if (pr.kind == ProjectileKind.RASENSHURIKEN) 38 else if (big) 24 else 14)
                shake = max(shake, if (pr.kind == ProjectileKind.RASENSHURIKEN) 18f else if (big) 11f else 4.5f)
                sfx?.playKick()
                if (!pr.pierce) prIter.remove() else prIter.set(pr.copy(x = nx, y = ny, life = 0.08f, phase = pr.phase + dt * 10f))
            } else if (nx < -60f || nx > 1060f) {
                prIter.remove()
            } else {
                prIter.set(pr.copy(x = nx, y = ny, life = life, phase = pr.phase + dt * 10f))
            }
        }

        // Boss minions
        if (minions.isNotEmpty()) {
            val mIter = minions.listIterator()
            while (mIter.hasNext()) {
                val m = mIter.next()
                val dir = if (p1.x >= m.x) 1 else -1
                var my = m.y
                var vy = m.vy
                var newJumpCd = m.jumpCooldown - dt
                if (my <= 1f && newJumpCd <= 0f) { vy = 430f; newJumpCd = 1.6f + Random.nextFloat() * 0.8f }
                vy -= gravity * dt
                my = max(0f, my + vy * dt)
                if (my <= 0f) vy = 0f
                val mx = (m.x + dir * 135f * dt).coerceIn(worldMinX, worldMaxX)
                var newAtkCd = m.attackCooldown - dt
                if (abs(p1.x - mx) < 42f && abs(p1.y - my) < 50f && newAtkCd <= 0f) {
                    newAtkCd = 1.15f
                    p1 = applyDamage(p1, 30f, dir, false, particles, texts, "KECOA -30", blocked = p1.isBlocking)
                    sfx?.playPunch()
                }
                mIter.set(m.copy(x = mx, y = my, vy = vy, facing = dir, attackCooldown = newAtkCd, jumpCooldown = newJumpCd, hitFlashTimer = max(0f, m.hitFlashTimer - dt), animPhase = m.animPhase + dt * 12f))
            }
        }

        // Fighter spacing
        val distX = p2.x - p1.x
        val minSpacing = if (p2.characterId == CharacterId.GOLEM_BATU || p2.bossPhase == 3) 64f else 52f
        if (abs(distX) < minSpacing && abs(p1.y - p2.y) < 60f) {
            val push = (minSpacing - abs(distX)) * 0.5f
            val dir = if (distX >= 0f) 1f else -1f
            p1 = p1.copy(x = (p1.x - dir * push).coerceIn(worldMinX, worldMaxX))
            p2 = p2.copy(x = (p2.x + dir * push).coerceIn(worldMinX, worldMaxX))
        }

        // Ultimate triggers
        var nextEliteFlash = eliteFlash
        if (rawP1Input.ultimatePressed && canTriggerUltimate(p1)) {
            val res = triggerUltimate(p1, p2, particles, slashes, texts, cracks, bolts, chains, spikes)
            p1 = res.caster
            p2 = res.target
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = 0
            ultCasterChar = p1.characterId
            ultCasterRarity = p1.skinRarity
            ultCasterColor = p1.auraColor
            ultTitle = res.title
            ultWaveProgress = 0f
            shake = if (p1.skinRarity == SkinRarity.ELITE || p1.characterId == CharacterId.SAKURA || p1.characterId == CharacterId.SASUKE) 24f else 18f
            if (p1.skinRarity == SkinRarity.ELITE) nextEliteFlash = 0.45f
            bannerText = res.title
        } else if (p2Input.ultimatePressed && canTriggerUltimate(p2)) {
            val res = triggerUltimate(p2, p1, particles, slashes, texts, cracks, bolts, chains, spikes)
            p2 = res.caster
            p1 = res.target
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = 1
            ultCasterChar = p2.characterId
            ultCasterRarity = p2.skinRarity
            ultCasterColor = p2.auraColor
            ultTitle = res.title
            ultWaveProgress = 0f
            shake = 18f
            bannerText = res.title
        }

        // Hitboxes (punch/kick)
        val p1Hit = resolveAttackHit(p1, p2, particles, slashes, texts, desks, minions, cracks, clones)
        p1 = p1Hit.attacker
        p2 = p1Hit.defender
        shake = max(shake, p1Hit.shake)

        val p2Hit = resolveAttackHit(p2, p1, particles, slashes, texts, desks, mutableListOf(), cracks, clones)
        p2 = p2Hit.attacker
        p1 = p2Hit.defender
        shake = max(shake, p2Hit.shake)

        // Item spawn every 8s
        itemSpawnTimer -= dt
        if (itemSpawnTimer <= 0f) {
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
            val p1Touches = abs(item.x - p1.x) < 50f && p1.y < 75f
            val p2Touches = abs(item.x - p2.x) < 50f && p2.y < 75f && !p2.characterId.isMonster
            if (p1Touches || p2Touches) {
                if (p1Touches) p1 = applyItemEffect(item, p1, p2, particles, texts, projectiles)
                else p2 = applyItemEffect(item, p2, p1, particles, texts, projectiles)
                sfx?.playItem()
                itemIter.remove()
            } else {
                itemIter.set(item.copy(bobPhase = item.bobPhase + dt * 4f))
            }
        }

        if (p2.hitstunTimer <= 0f && p2.stunTimer <= 0f && p1.comboCount > 0) p1 = p1.copy(comboCount = 0)
        if (p1.hitstunTimer <= 0f && p1.stunTimer <= 0f && p2.comboCount > 0) p2 = p2.copy(comboCount = 0)
        if (ultOverlayTimer <= 0f && bannerText == ultTitle && bannerText.isNotEmpty()) bannerText = ""

        val p1Ko = p1.hp <= 0f
        val p2Ko = p2.hp <= 0f
        val timeUp = roundTimer <= 0f
        if (p1Ko || p2Ko || timeUp) {
            sfx?.playKo()
            shake = 18f
            clearQueues()
            val p1WonRound = when {
                p2Ko && !p1Ko -> true
                p1Ko && !p2Ko -> false
                else -> p1.hp >= p2.hp
            }
            if (p1WonRound) {
                p1 = p1.copy(roundWins = p1.roundWins + 1)
                if (p2Ko) p2 = p2.copy(action = FighterAction.FALL, actionTimer = 0f, vy = 220f, vx = -p2.facing * 220f)
                bannerText = if (p2Ko) "KO!" else "WAKTU HABIS!"
            } else {
                p2 = p2.copy(roundWins = p2.roundWins + 1)
                if (p1Ko) p1 = p1.copy(action = FighterAction.FALL, actionTimer = 0f, vy = 220f, vx = -p1.facing * 220f)
                bannerText = if (p1Ko) "KO!" else "WAKTU HABIS!"
            }
            phase = RoundPhase.ROUND_END
            phaseTimer = 1.6f
        }

        snapshot = snapshot.copy(
            p1 = p1, p2 = p2, roundTimer = roundTimer, roundPhase = phase, phaseTimer = phaseTimer,
            bannerText = bannerText,
            ultimateOverlayTimer = ultOverlayTimer,
            ultimateOverlayDuration = if (ultOverlayTimer > 0f) snapshot.ultimateOverlayDuration.coerceAtLeast(ultOverlayTimer) else 1.2f,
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
            desks = desks
        )
        return snapshot
    }

    private fun addComboAndDamage(attacker: FighterState, dealt: Int, texts: MutableList<FloatingText>): FighterState {
        val nextCombo = attacker.comboCount + 1
        when (nextCombo) {
            5 -> texts.add(FloatingText(nextId++, "BAGUS! 5x", attacker.x, attacker.y + 150f, Color(0xFF6CE5FF), 1.35f, 1.0f, 1.0f))
            10 -> texts.add(FloatingText(nextId++, "HEBAT! 10x", attacker.x, attacker.y + 155f, GoldCoin, 1.5f, 1.15f, 1.15f))
            20 -> texts.add(FloatingText(nextId++, "GILA! 20x", attacker.x, attacker.y + 160f, EzaMagentaRift, 1.7f, 1.25f, 1.25f))
        }
        return attacker.copy(
            comboCount = nextCombo,
            maxCombo = max(attacker.maxCombo, nextCombo),
            totalDamageDealt = attacker.totalDamageDealt + dealt
        )
    }

    private data class SkillResult(val caster: FighterState, val target: FighterState, val shake: Float)

    private fun triggerSkill(
        slot: Int,
        caster: FighterState,
        target: FighterState,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>,
        projectiles: MutableList<ArenaProjectile>,
        beams: MutableList<BeamEffect>,
        whirlpools: MutableList<WhirlpoolEffect>,
        poisonPools: MutableList<PoisonPool>,
        tornadoes: MutableList<TornadoEffect>,
        iceWalls: MutableList<IceWallEffect>,
        clones: MutableList<CloneEntity>,
        cracks: MutableList<GroundCrack>,
        spikes: MutableList<GroundSpikeEffect>
    ): SkillResult {
        val dir = if (target.x >= caster.x) 1 else -1
        var c = caster.copy(
            facing = dir,
            action = FighterAction.SKILL,
            actionTimer = 0f,
            actionDuration = 0.44f,
            skillPhase = SkillPhase.WINDUP,
            skillSlotActive = slot,
            skillAnimTimer = 0f,
            skillAnimDuration = 0.44f,
            torsoLeanDeg = -18f * dir,
            spiritLunge = 1.0f,
            energy = (caster.energy + 8f * caster.energyGainMult).coerceAtMost(100f)
        )
        var t = target
        val col = caster.auraColor
        val mult = caster.damageBonusMult
        var shake = 7f
        val style = slashStyleFor(caster.characterId)

        when (caster.characterId) {
            CharacterId.EZA -> when (slot) {
                1 -> {
                    pendingClaws = 3; pendingClawTimer = 0.04f; pendingClawCasterSlot = caster.slot
                    texts.add(FloatingText(nextId++, "CAKAR BAYANGAN!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playDash()
                }
                2 -> {
                    val behindX = (t.x - t.facing * 92f).coerceIn(worldMinX, worldMaxX)
                    spawnBurst(particles, c.x, c.y + 52f, col, 18)
                    c = c.copy(x = behindX, facing = if (t.x >= behindX) 1 else -1, ghostPositions = listOf(c.x to c.y))
                    if (abs(t.x - behindX) < 170f) t = t.copy(slowTimer = 2.0f)
                    spawnBurst(particles, behindX, c.y + 52f, col, 18)
                    texts.add(FloatingText(nextId++, "LANGKAH BAYANGAN!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playDash()
                }
                3 -> {
                    repeat(3) { i ->
                        projectiles.add(ArenaProjectile(nextId++, ProjectileKind.SPIRIT_ORB, c.slot, c.x, c.y + 62f, 0f, 0f, 55f * mult, col, 13f, 4.0f, orbitTimer = 0.5f + i * 0.26f, orbitAngle = i * 2.09f))
                    }
                    texts.add(FloatingText(nextId++, "BOLA ROH!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playItem()
                }
            }
            CharacterId.RAKA -> when (slot) {
                1 -> {
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 64f, c.x + dir * 255f, c.y + 64f, col, 42f, 0.36f, 0.36f))
                    spawnBurst(particles, c.x + dir * 135f, c.y + 64f, col, 24)
                    if ((t.x - c.x) * dir in -10f..265f) {
                        val dmg = 110f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin).copy(burnTimer = 2.5f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playKick()
                }
                2 -> {
                    c = c.copy(vy = 340f)
                    cracks.add(GroundCrack(c.x, 2.0f, 2.0f, col))
                    beams.add(BeamEffect(c.x - 195f, 18f, c.x + 195f, 18f, col, 28f, 0.4f, 0.4f))
                    spawnBurst(particles, c.x, 20f, col, 30, isDebris = true)
                    if (abs(t.x - c.x) < 210f) {
                        val dmg = 125f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 11f
                    sfx?.playKo()
                }
                3 -> {
                    c = c.copy(fireShieldTimer = 3.5f, fireShieldTickAcc = 0f)
                    spawnBurst(particles, c.x, c.y + 52f, col, 24)
                    texts.add(FloatingText(nextId++, "PERISAI API!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playItem()
                }
            }
            CharacterId.SINTA -> when (slot) {
                1 -> {
                    repeat(3) { i ->
                        projectiles.add(ArenaProjectile(nextId++, ProjectileKind.WATER_ARROW, c.slot, c.x + dir * (28f + i * 26f), c.y + 58f + (i - 1) * 14f, dir * 700f, 0f, 52f * mult, col, 13f, 2.5f, pierce = true, applySlow = true))
                    }
                    texts.add(FloatingText(nextId++, "PANAH AIR!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playDash()
                }
                2 -> {
                    whirlpools.add(WhirlpoolEffect(t.x, col, c.slot, 1.5f, 1.5f))
                    texts.add(FloatingText(nextId++, "PUSARAN AIR!", t.x, 145f, col, 1.1f))
                    sfx?.playItem()
                }
                3 -> {
                    c = c.copy(hp = (c.hp + 160f).coerceAtMost(c.maxHp), rainHealTimer = 1.6f)
                    texts.add(FloatingText(nextId++, "+160 HP!", c.x, c.y + 132f, SintaCyan, 1.25f))
                    repeat(20) { particles.add(Particle(c.x + (Random.nextFloat() - 0.5f) * 90f, c.y + 150f + Random.nextFloat() * 60f, 0f, -240f, col, 5f, 0.7f, 0.7f)) }
                    sfx?.playItem()
                }
            }
            CharacterId.BIMO -> when (slot) {
                1 -> {
                    val nx = (c.x + dir * 155f).coerceIn(worldMinX, worldMaxX)
                    spawnBurst(particles, c.x, c.y + 40f, col, 16, isLeaf = true)
                    c = c.copy(x = nx, vx = dir * 260f)
                    if (abs(t.x - nx) < 126f) {
                        val dmg = 125f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playKick(); shake = 9f
                }
                2 -> {
                    val dmg = 70f * mult
                    t = applyDamage(t, dmg, dir, false, particles, texts, "IKAT -${dmg.toInt()}", customColor = col).copy(rootTimer = 1.8f)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    spikes.add(GroundSpikeEffect(nextId++, t.x, col, "ROOT", 1.8f, 1.8f))
                    cracks.add(GroundCrack(t.x, 1.8f, 1.8f, col))
                    sfx?.playPunch()
                }
                3 -> {
                    repeat(5) { i ->
                        projectiles.add(ArenaProjectile(nextId++, ProjectileKind.SHARP_LEAF, c.slot, c.x, c.y + 62f, 0f, 0f, 44f * mult, col, 11f, 4.0f, orbitTimer = 0.42f + i * 0.15f, orbitAngle = i * 1.25f))
                    }
                    texts.add(FloatingText(nextId++, "DAUN TAJAM!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playDash()
                }
            }
            CharacterId.DEWI -> when (slot) {
                1 -> {
                    val endX = if (dir == 1) 990f else 10f
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 64f, endX, c.y + 64f, col, 30f, 0.36f, 0.36f))
                    if ((t.x - c.x) * dir > -10f && abs(t.y - c.y) < 120f) {
                        val dmg = 140f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "⚡ -${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 10f; sfx?.playKick()
                }
                2 -> {
                    val passX = (t.x + dir * 98f).coerceIn(worldMinX, worldMaxX)
                    beams.add(BeamEffect(c.x, c.y + 52f, passX, c.y + 52f, col, 20f, 0.32f, 0.32f))
                    c = c.copy(x = passX, facing = -dir)
                    val dmg = 105f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin).copy(slowTimer = 1.6f)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    spawnBurst(particles, passX, c.y + 52f, col, 18)
                    sfx?.playDash()
                }
                3 -> {
                    projectiles.add(ArenaProjectile(nextId++, ProjectileKind.LIGHTNING_ORB, c.slot, c.x + dir * 42f, c.y + 58f, dir * 300f, 0f, 165f * mult, col, 32f, 4.0f, knockHeavy = true))
                    texts.add(FloatingText(nextId++, "BOLA PETIR!", c.x, c.y + 132f, col, 1.1f))
                    sfx?.playItem()
                }
            }
            CharacterId.TANIA -> when (slot) {
                1 -> {
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 58f, c.x + dir * 290f, c.y + 52f, Color(0xFF42E85E), 22f, 0.38f, 0.38f, isWhip = true))
                    if ((t.x - c.x) * dir in -10f..300f) {
                        val dmg = 100f * mult
                        t = applyDamage(t, dmg, dir, false, particles, texts, "CAMBUK -${dmg.toInt()}", customColor = Color(0xFF4ADE80)).copy(poisonTimer = 3.5f, slowTimer = 2.0f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playDash()
                }
                2 -> {
                    poisonPools.add(PoisonPool(nextId++, t.x, c.slot, Color(0xFF22C55E), 3.6f, 3.6f))
                    texts.add(FloatingText(nextId++, "GENANGAN RACUN!", t.x, 145f, Color(0xFF4ADE80), 1.05f))
                    sfx?.playItem()
                }
                3 -> {
                    val lungeX = (t.x - dir * 68f).coerceIn(worldMinX, worldMaxX)
                    c = c.copy(x = lungeX, spiritLunge = 1f)
                    slashes.add(SlashEffect(t.x, t.y + 62f, dir, Color(0xFFAA4BFF), true, false, 0.32f, 0.32f, style = "CLAW", scale = 1.2f))
                    val dmg = 150f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "GIGIT -${dmg.toInt()}", customColor = Color(0xFF86EFAC)).copy(poisonTimer = 4.0f)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    shake = 10f; sfx?.playKick()
                }
            }
            CharacterId.GILANG -> when (slot) {
                1 -> {
                    projectiles.add(ArenaProjectile(nextId++, ProjectileKind.WIND_CLAW, c.slot, c.x + dir * 32f, c.y + 56f, dir * 740f, 0f, 95f * mult, col, 22f, 2.5f, pierce = true))
                    texts.add(FloatingText(nextId++, "CAKAR ANGIN!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playDash()
                }
                2 -> {
                    tornadoes.add(TornadoEffect(nextId++, c.x + dir * 60f, dir * 210f, c.slot, col, 2.8f, 2.8f))
                    texts.add(FloatingText(nextId++, "TORNADO!", c.x, c.y + 132f, col, 1.1f))
                    sfx?.playDash()
                }
                3 -> {
                    val nx = (t.x - dir * 56f).coerceIn(worldMinX, worldMaxX)
                    c = c.copy(x = nx, vy = 320f, spiritLunge = 1f)
                    slashes.add(SlashEffect(t.x, t.y + 64f, dir, col, true, false, 0.3f, 0.3f, style = "CLAW", scale = 1.3f))
                    val dmg = 145f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    shake = 10f; sfx?.playKick()
                }
            }
            CharacterId.NADIA -> when (slot) {
                1 -> {
                    repeat(3) { i ->
                        projectiles.add(ArenaProjectile(nextId++, ProjectileKind.ICE_WAVE, c.slot, c.x + dir * (28f + i * 24f), c.y + 56f + (i - 1) * 18f, dir * 660f, (i - 1) * 35f, 52f * mult, col, 16f, 2.4f, applySlow = true))
                    }
                    texts.add(FloatingText(nextId++, "KIPAS BEKU!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playDash()
                }
                2 -> {
                    c = c.copy(vy = 360f)
                    spikes.add(GroundSpikeEffect(nextId++, t.x, col, "ICE", 1.4f, 1.4f))
                    repeat(18) { particles.add(Particle(t.x + (Random.nextFloat() - 0.5f) * 120f, 180f + Random.nextFloat() * 80f, (Random.nextFloat() - 0.5f) * 40f, -260f, Color.White, 6f, 0.8f, 0.8f, isSnow = true)) }
                    if (abs(t.x - c.x) < 420f) {
                        val dmg = 110f * mult
                        t = applyDamage(t, dmg, dir, false, particles, texts, "BEKU -${dmg.toInt()}", customColor = Color(0xFFCCF2FF)).copy(rootTimer = 1.4f, slowTimer = 2.5f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playKick()
                }
                3 -> {
                    val wx = (c.x + dir * 92f).coerceIn(worldMinX, worldMaxX)
                    iceWalls.add(IceWallEffect(nextId++, wx, c.slot, col, 4.0f, 4.0f))
                    texts.add(FloatingText(nextId++, "DINDING ES!", wx, 135f, col, 1.1f))
                    sfx?.playItem()
                }
            }
            CharacterId.FAJAR -> when (slot) {
                1 -> {
                    projectiles.add(ArenaProjectile(nextId++, ProjectileKind.LIGHT_SLASH, c.slot, c.x + dir * 36f, c.y + 58f, dir * 720f, 0f, 110f * mult, col, 28f, 2.5f, pierce = true))
                    texts.add(FloatingText(nextId++, "TEBASAN CAHAYA!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playDash()
                }
                2 -> {
                    c = c.copy(lightShieldTimer = 3.5f)
                    spawnBurst(particles, c.x, c.y + 56f, GoldCoin, 20)
                    texts.add(FloatingText(nextId++, "PERISAI CAHAYA!", c.x, c.y + 132f, GoldCoin, 1.1f))
                    sfx?.playItem()
                }
                3 -> {
                    val nx = (t.x - dir * 58f).coerceIn(worldMinX, worldMaxX)
                    c = c.copy(x = nx, vy = 320f, spiritLunge = 1f)
                    slashes.add(SlashEffect(t.x, t.y + 62f, dir, GoldCoin, true, false, 0.34f, 0.34f, style = "SWORD", scale = 1.35f))
                    val dmg = 148f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    shake = 10f; sfx?.playKick()
                }
            }
            CharacterId.KIAN -> when (slot) {
                1 -> {
                    pendingStonePunches = 6; pendingStonePunchTimer = 0.04f; pendingStonePunchCasterSlot = caster.slot; pendingStonePunchDmg = 28f
                    texts.add(FloatingText(nextId++, "TINJU BERUNTUN!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playPunch()
                }
                2 -> {
                    spikes.add(GroundSpikeEffect(nextId++, c.x + dir * 105f, col, "ROCK", 1.2f, 1.2f))
                    cracks.add(GroundCrack(c.x + dir * 105f, 2.0f, 2.0f, col))
                    spawnBurst(particles, c.x + dir * 105f, 20f, col, 22, isDebris = true)
                    if (abs(t.x - (c.x + dir * 105f)) < 145f) {
                        val dmg = 130f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin).copy(vy = 420f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 11f; sfx?.playKo()
                }
                3 -> {
                    slashes.add(SlashEffect(c.x + dir * 68f, c.y + 72f, dir, col, true, false, 0.32f, 0.32f, style = "FIST", scale = 1.2f))
                    if (abs(t.x - c.x) < 180f) {
                        val dmg = 155f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "UPPERCUT -${dmg.toInt()}", customColor = GoldCoin).copy(vy = 540f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 12f; sfx?.playKick()
                }
            }
            CharacterId.NARUTO -> when (slot) {
                1 -> {
                    projectiles.add(ArenaProjectile(nextId++, ProjectileKind.RASENGAN, c.slot, c.x + dir * 38f, c.y + 56f, dir * 590f, 0f, 115f * mult, Color(0xFF38BDF8), 24f, 2.8f, knockHeavy = true))
                    texts.add(FloatingText(nextId++, "RASENGAN!", c.x, c.y + 132f, Color(0xFF38BDF8), 1.15f))
                    sfx?.playDash()
                }
                2 -> {
                    // Kage Bunshin: 3 attacking clones from left, right, and above!
                    clones.add(CloneEntity(nextId++, (t.x - 140f).coerceIn(worldMinX, worldMaxX), 0f, 380f, 0f, 1, c.slot, Color(0xFFFF6D00), 1.1f, 1.1f, isNaruto = true))
                    clones.add(CloneEntity(nextId++, (t.x + 140f).coerceIn(worldMinX, worldMaxX), 0f, -380f, 0f, -1, c.slot, Color(0xFFFF6D00), 1.1f, 1.1f, isNaruto = true))
                    clones.add(CloneEntity(nextId++, t.x, 220f, 0f, -340f, dir, c.slot, Color(0xFFFF6D00), 1.1f, 1.1f, isNaruto = true))
                    texts.add(FloatingText(nextId++, "KAGE BUNSHIN!", c.x, c.y + 138f, GoldCoin, 1.15f))
                    sfx?.playItem()
                }
                3 -> {
                    projectiles.add(ArenaProjectile(nextId++, ProjectileKind.GIANT_SHURIKEN, c.slot, c.x + dir * 40f, c.y + 58f, dir * 610f, 0f, 155f * mult, Color(0xFF38BDF8), 28f, 3.2f, pierce = true, knockHeavy = true))
                    texts.add(FloatingText(nextId++, "SHURIKEN RAKSASA!", c.x, c.y + 132f, Color(0xFF38BDF8), 1.1f))
                    sfx?.playKick()
                }
            }
            CharacterId.SASUKE -> when (slot) {
                1 -> {
                    val passX = (t.x + dir * 88f).coerceIn(worldMinX, worldMaxX)
                    beams.add(BeamEffect(c.x, c.y + 54f, passX, c.y + 54f, Color(0xFF38BDF8), 22f, 0.34f, 0.34f))
                    c = c.copy(x = passX, facing = -dir)
                    val dmg = 120f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "CHIDORI -${dmg.toInt()}", customColor = Color(0xFF60A5FA))
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    spawnBurst(particles, t.x, t.y + 56f, Color(0xFF38BDF8), 24)
                    shake = 10f; sfx?.playKick()
                }
                2 -> {
                    val dmg = 90f * mult
                    t = applyDamage(t, dmg, dir, false, particles, texts, "AMATERASU!", customColor = Color(0xFFC084FC)).copy(burnTimer = 4.0f, amaterasuBurn = true)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    spawnBurst(particles, t.x, t.y + 42f, Color(0xFF1F0938), 26)
                    sfx?.playItem()
                }
                3 -> {
                    val behindX = (t.x - t.facing * 72f).coerceIn(worldMinX, worldMaxX)
                    spawnBurst(particles, c.x, c.y + 52f, Color(0xFFA855F7), 20)
                    c = c.copy(x = behindX, facing = if (t.x >= behindX) 1 else -1)
                    slashes.add(SlashEffect(t.x, t.y + 62f, c.facing, Color(0xFFC084FC), true, false, 0.3f, 0.3f, style = "SWORD", scale = 1.3f))
                    val dmg = 140f * mult
                    t = applyDamage(t, dmg, c.facing, true, particles, texts, "-${dmg.toInt()}", customColor = Color(0xFFA855F7))
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    spawnBurst(particles, behindX, c.y + 52f, Color(0xFFC084FC), 18)
                    sfx?.playDash()
                }
            }
            CharacterId.SAKURA -> when (slot) {
                1 -> {
                    c = c.copy(vy = 320f)
                    cracks.add(GroundCrack(c.x + dir * 65f, 2.4f, 2.4f, col))
                    spawnBurst(particles, c.x + dir * 65f, 20f, Color(0xFFA8A29E), 28, isDebris = true)
                    if (abs(t.x - (c.x + dir * 65f)) < 175f) {
                        val dmg = 130f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "HANCUR -${dmg.toInt()}", customColor = GoldCoin).copy(vy = 340f)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 12f; sfx?.playKo()
                }
                2 -> {
                    pendingShurikens = 5; pendingShurikenTimer = 0.04f; pendingShurikenCasterSlot = caster.slot
                    texts.add(FloatingText(nextId++, "SHURIKEN x5!", c.x, c.y + 132f, col, 1.05f))
                    sfx?.playDash()
                }
                3 -> {
                    c = c.copy(hp = (c.hp + 220f).coerceAtMost(c.maxHp), rainHealTimer = 1.6f)
                    texts.add(FloatingText(nextId++, "+220 HP!", c.x, c.y + 132f, Color(0xFF4ADE80), 1.3f))
                    spawnBurst(particles, c.x, c.y + 56f, Color(0xFF4ADE80), 22)
                    sfx?.playItem()
                }
            }
            else -> {
                slashes.add(SlashEffect(c.x + dir * 68f, c.y + 60f, dir, col, true, false, 0.25f, 0.25f, style = style))
            }
        }
        return SkillResult(c, t, shake)
    }

    private fun applyStatusTicks(f: FighterState, dt: Float, particles: MutableList<Particle>, texts: MutableList<FloatingText>): FighterState {
        var nf = f
        if (nf.burnTimer > 0f && nf.hp > 0f) {
            val nextBurn = max(0f, nf.burnTimer - dt)
            val acc = nf.burnTickAcc + dt
            val isAma = nf.amaterasuBurn
            if (Random.nextFloat() < 0.38f) {
                particles.add(Particle(nf.x + (Random.nextFloat() - 0.5f) * 36f, nf.y + 30f + Random.nextFloat() * 48f, 0f, 82f, if (isAma) Color(0xFF1F0938) else RakaFlame, 6f, 0.4f, 0.4f))
            }
            nf = if (acc >= 0.5f) {
                val burnDmg = if (isAma) 32f else 25f
                texts.add(FloatingText(nextId++, if (isAma) "🔥 -32" else "🔥 -25", nf.x, nf.y + 92f, if (isAma) Color(0xFFC084FC) else RakaFlame, 0.85f, 0.5f, 0.5f))
                nf.copy(hp = (nf.hp - burnDmg).coerceAtLeast(0f), burnTimer = nextBurn, burnTickAcc = acc - 0.5f, amaterasuBurn = if (nextBurn > 0f) isAma else false)
            } else nf.copy(burnTimer = nextBurn, burnTickAcc = acc)
        }
        if (nf.poisonTimer > 0f && nf.hp > 0f) {
            val nextP = max(0f, nf.poisonTimer - dt)
            val acc = nf.poisonTickAcc + dt
            if (Random.nextFloat() < 0.32f) {
                particles.add(Particle(nf.x + (Random.nextFloat() - 0.5f) * 32f, nf.y + 34f + Random.nextFloat() * 42f, 0f, 65f, Color(0xFF4ADE80), 5.5f, 0.42f, 0.42f))
            }
            nf = if (acc >= 0.5f) {
                texts.add(FloatingText(nextId++, "☠ -24", nf.x, nf.y + 84f, Color(0xFF4ADE80), 0.85f, 0.5f, 0.5f))
                nf.copy(hp = (nf.hp - 24f).coerceAtLeast(0f), poisonTimer = nextP, poisonTickAcc = acc - 0.5f)
            } else nf.copy(poisonTimer = nextP, poisonTickAcc = acc)
        }
        if (nf.fireShieldTimer > 0f) {
            val nextShield = max(0f, nf.fireShieldTimer - dt)
            var acc = nf.fireShieldTickAcc + dt
            if (acc >= 0.5f) acc -= 0.5f
            if (Random.nextFloat() < 0.45f) particles.add(Particle(nf.x + (Random.nextFloat() - 0.5f) * 56f, nf.y + 20f + Random.nextFloat() * 70f, 0f, 65f, nf.auraColor, 5f, 0.35f, 0.35f))
            nf = nf.copy(fireShieldTimer = nextShield, fireShieldTickAcc = acc)
        }
        if (nf.lightShieldTimer > 0f) nf = nf.copy(lightShieldTimer = max(0f, nf.lightShieldTimer - dt))
        if (nf.rainHealTimer > 0f) nf = nf.copy(rainHealTimer = max(0f, nf.rainHealTimer - dt))
        if (nf.slowTimer > 0f) nf = nf.copy(slowTimer = max(0f, nf.slowTimer - dt))
        if (nf.sealTimer > 0f) nf = nf.copy(sealTimer = max(0f, nf.sealTimer - dt))
        return nf
    }

    private fun canTriggerUltimate(f: FighterState): Boolean {
        return f.energy >= 100f && f.stunTimer <= 0f && f.hitstunTimer <= 0f && f.action != FighterAction.FALL && f.action != FighterAction.ULTIMATE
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
        val isEza = caster.characterId == CharacterId.EZA
        val isElite = caster.skinRarity == SkinRarity.ELITE
        val col = caster.auraColor
        val mult = caster.damageBonusMult
        sfx?.playUltimate(isEza || isElite)

        val overlayDur = if (isEza) 1.60f else 1.32f
        val dir = if (target.x >= caster.x) 1 else -1
        var newCaster = caster.copy(
            energy = 0f,
            action = FighterAction.ULTIMATE,
            actionTimer = 0f,
            actionDuration = 0.78f,
            torsoLeanDeg = 20f * dir,
            spiritLunge = 1.0f,
            attackHitApplied = true,
            vx = 0f,
            ultCutsceneTimer = overlayDur
        )
        var newTarget = target

        slashes.add(SlashEffect(if (isEza) target.x else (caster.x + target.x) * 0.5f, target.y + 70f, caster.facing, col, false, true, 0.90f, 0.90f, style = slashStyleFor(caster.characterId), scale = 1.25f))

        when (caster.characterId) {
            CharacterId.EZA -> {
                val dmg = 350f * mult
                chains.add(ChainBindEffect(target.x, col, 2.0f, 2.0f))
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "BERLUTUT! -${dmg.toInt()}", isUltimate = true)
                    .copy(stunTimer = 2.0f, hitstunTimer = 0.4f, action = FighterAction.STUN, isBlocking = false, isKneeling = true, vx = 0f)
                newCaster = newCaster.copy(ezaBuffTimer = 2.6f, totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                cracks.add(GroundCrack(newTarget.x, 3.5f, 3.5f, col))
                spawnBurst(particles, newTarget.x, 32f, col, 52)
                return UltResult(newCaster, newTarget, overlayDur, "BERLUTUT!")
            }
            CharacterId.RAKA -> {
                val dmg = 260f * mult
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "🔥 -${dmg.toInt()}", isUltimate = true).copy(burnTimer = 3.5f, burnTickAcc = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                spawnBurst(particles, newTarget.x, newTarget.y + 50f, col, 46)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.SINTA -> {
                val dmg = 250f * mult
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "OMBAK -${dmg.toInt()}", isUltimate = true).copy(vx = dir * 680f, vy = 260f, slowTimer = 2.5f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                spawnBurst(particles, newTarget.x, newTarget.y + 45f, col, 46)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.BIMO -> {
                val dmg = 250f * mult
                spikes.add(GroundSpikeEffect(nextId++, newTarget.x, col, "ROOT", 2.5f, 2.5f))
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "TERIKAT -${dmg.toInt()}", isUltimate = true).copy(rootTimer = 2.6f, vx = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                cracks.add(GroundCrack(newTarget.x, 2.5f, 2.5f, col))
                spawnBurst(particles, newTarget.x, 20f, col, 42, isLeaf = true)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.DEWI -> {
                pendingLightningStrikes = 4; pendingLightningTimer = 0.21f; pendingLightningCasterSlot = caster.slot; pendingLightningColor = col
                bolts.add(LightningBolt(newTarget.x, 0.34f, 0.34f, Random.nextInt(), col))
                val dmg = 50f * mult
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "⚡ -${dmg.toInt()}", isUltimate = true)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                spawnBurst(particles, newTarget.x, newTarget.y + 50f, col, 24)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.TANIA -> {
                val dmg = 300f * mult
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "ULAR -${dmg.toInt()}", isUltimate = true).copy(stunTimer = 1.4f, poisonTimer = 4.5f, vx = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                spawnBurst(particles, newTarget.x, newTarget.y + 50f, Color(0xFF42E85E), 48)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.GILANG -> {
                pendingTenSlashes = 10; pendingTenSlashTimer = 0.05f; pendingTenSlashCasterSlot = caster.slot
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.NADIA -> {
                val dmg = 260f * mult
                spikes.add(GroundSpikeEffect(nextId++, newTarget.x, col, "ICE", 2.0f, 2.0f))
                repeat(32) { particles.add(Particle(newTarget.x + (Random.nextFloat() - 0.5f) * 260f, 180f + Random.nextFloat() * 140f, (Random.nextFloat() - 0.5f) * 160f, -260f, Color.White, 6.5f, 1.0f, 1.0f, isSnow = true)) }
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "BEKU -${dmg.toInt()}", isUltimate = true).copy(rootTimer = 2.0f, slowTimer = 3.5f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.FAJAR -> {
                val dmg = 280f * mult
                spikes.add(GroundSpikeEffect(nextId++, newTarget.x, GoldCoin, "SWORD", 1.5f, 1.5f))
                cracks.add(GroundCrack(newTarget.x, 2.8f, 2.8f, GoldCoin))
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "CAHAYA -${dmg.toInt()}", isUltimate = true).copy(stunTimer = 1.4f, vx = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                spawnBurst(particles, newTarget.x, 40f, GoldCoin, 46)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.KIAN -> {
                pendingStonePunches = 20; pendingStonePunchTimer = 0.04f; pendingStonePunchCasterSlot = caster.slot; pendingStonePunchDmg = 14f
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.NARUTO -> {
                val dmg = 320f * mult
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "RASENSHURIKEN -${dmg.toInt()}", isUltimate = true).copy(vx = dir * 640f, vy = 320f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                cracks.add(GroundCrack(newTarget.x, 3.0f, 3.0f, Color(0xFF38BDF8)))
                spawnBurst(particles, newTarget.x, 54f, Color(0xFF38BDF8), 32)
                spawnBurst(particles, newTarget.x, 54f, Color(0xFFFF6D00), 28)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.SASUKE -> {
                val dmg = 300f * mult
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "SUSANOO -${dmg.toInt()}", isUltimate = true).copy(vx = dir * 560f, vy = 290f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                cracks.add(GroundCrack(newTarget.x, 3.2f, 3.2f, Color(0xFFA855F7)))
                spawnBurst(particles, newTarget.x, 60f, Color(0xFFC084FC), 52)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            CharacterId.SAKURA -> {
                val dmg = 320f * mult
                newCaster = newCaster.copy(sealTimer = 4.0f, totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                cracks.add(GroundCrack(newTarget.x, 3.5f, 3.5f, Color(0xFFFF6BB5)))
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "SHANNARO! -${dmg.toInt()}", isUltimate = true).copy(vx = dir * 700f, vy = 380f)
                spawnBurst(particles, newTarget.x, 42f, Color(0xFFFF6BB5), 40)
                spawnBurst(particles, newTarget.x, 22f, Color(0xFFA8A29E), 24, isDebris = true)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
            else -> {
                val dmg = if (caster.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) 280f else 220f
                newTarget = applyDamage(newTarget, dmg, dir, true, particles, texts, "-${dmg.toInt()}!", isUltimate = true)
                if (caster.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) newTarget = newTarget.copy(burnTimer = 2.5f)
                cracks.add(GroundCrack(newTarget.x, 2.0f, 2.0f, BossCrimson))
                spawnBurst(particles, newTarget.x, 40f, col, 36)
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
            rootTimer = max(0f, f.rootTimer - dt),
            slowTimer = max(0f, f.slowTimer - dt),
            ezaBuffTimer = max(0f, f.ezaBuffTimer - dt),
            speedBoostTimer = max(0f, f.speedBoostTimer - dt),
            hitFlashTimer = max(0f, f.hitFlashTimer - dt),
            ultCutsceneTimer = max(0f, f.ultCutsceneTimer - dt),
            spiritLunge = max(0f, f.spiritLunge - dt * 2.2f),
            torsoLeanDeg = f.torsoLeanDeg * (1f - (dt * 9f).coerceAtMost(1f)),
            actionTimer = f.actionTimer + dt
        )
        var vy = nf.vy
        var y = nf.y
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

        val leaveTrail = f.dashTimer > 0f || (f.skinRarity != SkinRarity.COMMON && f.action == FighterAction.WALK && Random.nextFloat() < 0.4f)
        val newGhosts = if (leaveTrail) (listOf(f.x to f.y) + f.ghostPositions).take(5) else f.ghostPositions.dropLast(1)
        f = f.copy(ghostPositions = newGhosts)

        // Passive heal (Bimo 10 HP/s, Naruto 5 HP/s)
        if (def.healPerSec > 0f && f.hp > 0f && f.hp < f.maxHp && f.hitstunTimer <= 0f && f.stunTimer <= 0f) {
            val acc = f.healAccumulator + def.healPerSec * dt
            if (acc >= 1f) {
                val gain = acc.toInt()
                f = f.copy(hp = (f.hp + gain).coerceAtMost(f.maxHp), healAccumulator = acc - gain)
                particles.add(Particle(f.x + (Random.nextFloat() - 0.5f) * 32f, f.y + 40f, 0f, 60f, Color(0xFF56FF8E), 5f, 0.55f, 0.55f))
            } else f = f.copy(healAccumulator = acc)
        }

        if (f.stunTimer > 0f) return applyGravityOnly(f.copy(action = FighterAction.STUN, isBlocking = false, isKneeling = true, vx = 0f, skillPhase = SkillPhase.NONE, torsoLeanDeg = 14f * f.facing), dt)
        else if (f.isKneeling) f = f.copy(isKneeling = false)

        if (f.hitstunTimer > 0f) return applyPhysicsAndGravity(f.copy(action = FighterAction.HIT, isBlocking = false, skillPhase = SkillPhase.NONE, torsoLeanDeg = -16f * f.facing), dt)

        // Skill Windup -> Active -> Recovery animation sequence
        if (f.action == FighterAction.SKILL) {
            val nextT = f.skillAnimTimer + dt
            val nextPhase = when {
                nextT < 0.12f -> SkillPhase.WINDUP
                nextT < 0.28f -> SkillPhase.ACTIVE
                else -> SkillPhase.RECOVERY
            }
            val lean = when (nextPhase) {
                SkillPhase.WINDUP -> -18f * f.facing
                SkillPhase.ACTIVE -> 22f * f.facing
                else -> 6f * f.facing
            }
            if (nextT >= f.skillAnimDuration) {
                f = f.copy(action = FighterAction.IDLE, skillPhase = SkillPhase.NONE, skillAnimTimer = 0f, skillSlotActive = 0, torsoLeanDeg = 0f)
            } else {
                return applyPhysicsAndGravity(f.copy(skillAnimTimer = nextT, skillPhase = nextPhase, torsoLeanDeg = lean, vx = f.vx * 0.9f), dt)
            }
        }

        val isAttacking = f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || f.action == FighterAction.ULTIMATE
        if (isAttacking) {
            val nextTimer = f.actionTimer + dt
            val frac = (nextTimer / f.actionDuration.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
            val phase = when {
                frac < 0.26f -> SkillPhase.WINDUP
                frac < 0.65f -> SkillPhase.ACTIVE
                else -> SkillPhase.RECOVERY
            }
            val lean = when (phase) {
                SkillPhase.WINDUP -> -12f * f.facing
                SkillPhase.ACTIVE -> (if (f.action == FighterAction.KICK) 24f else 18f) * f.facing
                else -> 4f * f.facing
            }
            if (nextTimer >= f.actionDuration) f = f.copy(action = FighterAction.IDLE, actionTimer = 0f, actionDuration = 0f, attackHitApplied = false, skillPhase = SkillPhase.NONE, torsoLeanDeg = 0f)
            else return applyPhysicsAndGravity(f.copy(actionTimer = nextTimer, skillPhase = phase, torsoLeanDeg = lean, vx = f.vx * (1f - (dt * 9f).coerceAtMost(0.9f))), dt)
        }

        if (f.dashTimer > 0f) return applyPhysicsAndGravity(f.copy(action = FighterAction.DASH, torsoLeanDeg = 22f * f.facing), dt)

        val rooted = f.rootTimer > 0f
        if (!rooted && input.dashDir != 0 && f.dashCooldown <= 0f && !input.blockHeld) {
            sfx?.playDash()
            spawnBurst(particles, f.x, f.y + 30f, f.auraColor, 10)
            return applyPhysicsAndGravity(f.copy(vx = input.dashDir * dashSpeed, dashTimer = dashDuration, dashCooldown = dashCooldownTime, action = FighterAction.DASH, isBlocking = false, isCrouching = false, torsoLeanDeg = 24f * input.dashDir), dt)
        }

        if (input.punchPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            return applyPhysicsAndGravity(f.copy(action = FighterAction.PUNCH, actionTimer = 0f, actionDuration = punchDuration, skillPhase = SkillPhase.WINDUP, attackHitApplied = false, attackCooldown = punchCooldown, spiritLunge = 0.7f, vx = if (rooted) 0f else f.facing * 75f, isBlocking = false, isCrouching = false), dt)
        }
        if (input.kickPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            return applyPhysicsAndGravity(f.copy(action = FighterAction.KICK, actionTimer = 0f, actionDuration = kickDuration, skillPhase = SkillPhase.WINDUP, attackHitApplied = false, attackCooldown = kickCooldown, spiritLunge = 0.9f, vx = if (rooted) 0f else f.facing * 105f, isBlocking = false, isCrouching = false), dt)
        }

        val blocking = input.blockHeld || input.crouchHeld
        if (blocking && f.y <= 1f) {
            return applyPhysicsAndGravity(f.copy(isBlocking = true, isCrouching = input.crouchHeld, action = if (input.crouchHeld) FighterAction.CROUCH else FighterAction.BLOCK, vx = 0f, torsoLeanDeg = 0f), dt)
        } else f = f.copy(isBlocking = false, isCrouching = false)

        val boost = if (f.speedBoostTimer > 0f) 1.45f else 1.0f
        val slow = if (f.slowTimer > 0f) 0.58f else 1.0f
        val moveSpeed = if (rooted) 0f else baseSpeed * def.speedMultiplier * f.speedBonusMult * boost * slow
        val vx = input.moveX * moveSpeed
        var vy = f.vy
        if (!rooted && input.jumpPressed && f.y <= 1f) {
            vy = baseJumpVy * def.jumpMultiplier
            spawnBurst(particles, f.x, 4f, f.auraColor.copy(alpha = 0.7f), 6)
        }
        val nextAction = when {
            f.y > 2f || vy > 0f -> FighterAction.JUMP
            !rooted && abs(input.moveX) > 0.15f -> FighterAction.WALK
            else -> FighterAction.IDLE
        }
        val walkPhase = if (nextAction == FighterAction.WALK) f.walkPhase + dt * 11f * def.speedMultiplier * boost else f.walkPhase + dt * 2.5f
        val walkLean = if (nextAction == FighterAction.WALK) input.moveX * 8f else 0f
        return applyPhysicsAndGravity(f.copy(vx = vx, vy = vy, action = nextAction, walkPhase = walkPhase, torsoLeanDeg = walkLean), dt)
    }

    private fun applyGravityOnly(f: FighterState, dt: Float): FighterState {
        var y = f.y; var vy = f.vy
        if (y > 0f || vy > 0f) { vy -= gravity * dt; y += vy * dt; if (y <= 0f) { y = 0f; vy = 0f } }
        return f.copy(y = y, vy = vy)
    }

    private fun applyPhysicsAndGravity(f: FighterState, dt: Float): FighterState {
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
        val activeStart = if (attacker.action == FighterAction.PUNCH) 0.06f else 0.11f
        if (attacker.actionTimer < activeStart) return HitResolution(attacker, defender, 0f)

        val isKick = attacker.action == FighterAction.KICK
        val range = if (isKick) kickRange else punchRange
        val fxColor = if (attacker.bossPhase == 3) RakaFlame else attacker.auraColor

        slashes.add(
            SlashEffect(
                x = attacker.x + attacker.facing * (if (isKick) 78f else 62f),
                y = attacker.y + (if (isKick) 54f else 74f),
                facing = attacker.facing,
                color = fxColor,
                isKick = isKick,
                isUltimate = false,
                life = if (isKick) 0.30f else 0.24f,
                maxLife = if (isKick) 0.30f else 0.24f,
                style = slashStyleFor(attacker.characterId),
                scale = if (isKick) 1.25f else 1.05f
            )
        )

        // Sakura basic punch cracks ground on every punch!
        if (attacker.characterId == CharacterId.SAKURA && !isKick) {
            cracks.add(GroundCrack(attacker.x + attacker.facing * 64f, 1.5f, 1.5f, Color(0xFFFF9BD2)))
        }
        // Naruto basic punch occasionally spawns an assist Bunshin!
        if (attacker.characterId == CharacterId.NARUTO && !isKick) {
            if (attacker.slot == 0) {
                p1PunchComboStep++
                if (p1PunchComboStep % 3 == 0) {
                    clones.add(CloneEntity(nextId++, (attacker.x - attacker.facing * 52f).coerceIn(worldMinX, worldMaxX), 0f, attacker.facing * 360f, 0f, attacker.facing, attacker.slot, Color(0xFFFF6D00), 0.75f, 0.75f, isNaruto = true))
                }
            }
        }

        for (i in desks.indices) {
            val d = desks[i]
            if (!d.broken && (d.x - attacker.x) * attacker.facing in -10f..(range + 25f) && attacker.y < 85f) {
                val newHp = d.hp - 1
                desks[i] = d.copy(hp = newHp, broken = newHp <= 0)
                spawnBurst(particles, d.x, 30f, Color(0xFFB07A48), if (newHp <= 0) 16 else 7, isDebris = true)
                if (newHp <= 0) texts.add(FloatingText(nextId++, "HANCUR!", d.x, 65f, GoldCoin, 0.95f))
            }
        }

        var hitMinion = false
        if (attacker.slot == 0 && minions.isNotEmpty()) {
            val mIter = minions.listIterator()
            while (mIter.hasNext()) {
                val m = mIter.next()
                if ((m.x - attacker.x) * attacker.facing in -18f..range && abs(m.y - attacker.y) <= 95f) {
                    val newHp = m.hp - (if (isKick) 150f else 100f)
                    hitMinion = true
                    spawnBurst(particles, m.x, m.y + 20f, Color(0xFFB08968), 8)
                    if (newHp <= 0f) { texts.add(FloatingText(nextId++, "KECOA KO!", m.x, m.y + 52f, GoldCoin, 0.95f)); mIter.remove() }
                    else mIter.set(m.copy(hp = newHp, hitFlashTimer = 0.14f, x = (m.x + attacker.facing * 45f).coerceIn(worldMinX, worldMaxX)))
                }
            }
        }

        val hit = (defender.x - attacker.x) * attacker.facing in -18f..range && abs(defender.y - attacker.y) <= 105f
        var newAttacker = attacker.copy(attackHitApplied = true)
        var newDefender = defender
        var shake = if (hitMinion) 4f else 0f

        if (hit) {
            val atkDef = GameData.getCharacter(attacker.characterId)
            val baseDmg = if (isKick) kickDamage else punchDamage
            val newCombo = newAttacker.comboCount + 1
            val comboBonus = if (newCombo >= 5) 1.0f + ((newCombo - 4) * 0.10f).coerceAtMost(0.7f) else 1.0f
            val ezaBonus = if (attacker.characterId == CharacterId.EZA && (defender.stunTimer > 0f || attacker.ezaBuffTimer > 0f)) 2.0f else 1.0f
            val sealBonus = if (attacker.sealTimer > 0f) 1.35f else 1.0f
            val bossPhase3Bonus = if (attacker.bossPhase == 3) 1.3f else 1.0f
            var dmg = baseDmg * atkDef.damageMultiplier * attacker.damageBonusMult * comboBonus * ezaBonus * sealBonus * bossPhase3Bonus

            val blocked = newDefender.isBlocking
            if (blocked) {
                dmg *= GameData.getCharacter(newDefender.characterId).blockDamageFactor
                sfx?.playBlock()
                spawnBurst(particles, newDefender.x - attacker.facing * 20f, newDefender.y + 62f, newDefender.auraColor, 12)
            } else {
                if (isKick) sfx?.playKick() else sfx?.playPunch()
                val count = if (attacker.skinRarity == SkinRarity.ELITE) 26 else if (attacker.skinRarity == SkinRarity.EPIC) 20 else if (isKick) 16 else 12
                spawnBurst(particles, newDefender.x, newDefender.y + 62f, fxColor, count)
            }

            // Fajar Light Shield halves incoming damage & reflects!
            if (newDefender.lightShieldTimer > 0f) {
                dmg *= 0.5f
                newAttacker = newAttacker.copy(hp = (newAttacker.hp - 25f).coerceAtLeast(1f))
                texts.add(FloatingText(nextId++, "PANTUL!", newDefender.x, newDefender.y + 130f, GoldCoin, 0.95f))
            }

            val finalDmg = dmg.coerceAtLeast(1f)
            val label = when {
                blocked -> "BLOK -${finalDmg.toInt()}"
                ezaBonus > 1f -> "2x -${finalDmg.toInt()}!"
                else -> "-${finalDmg.toInt()}"
            }
            newDefender = applyDamage(newDefender, finalDmg, attacker.facing, isKick, particles, texts, label, blocked = blocked)
            if (!blocked && attacker.bossPhase == 3) newDefender = newDefender.copy(burnTimer = max(newDefender.burnTimer, 2.0f))

            newAttacker = addComboAndDamage(
                newAttacker.copy(energy = (newAttacker.energy + 10f * newAttacker.energyGainMult).coerceAtMost(100f)),
                finalDmg.toInt(),
                texts
            )
            shake = if (isKick) 10.5f else 5.5f
        } else if (isKick && !hitMinion) sfx?.playDash()
        return HitResolution(newAttacker, newDefender, shake)
    }

    private fun applyDamage(
        defender: FighterState, dmg: Float, knockDir: Int, isHeavy: Boolean,
        particles: MutableList<Particle>, texts: MutableList<FloatingText>, label: String,
        blocked: Boolean = false, isUltimate: Boolean = false, customColor: Color? = null
    ): FighterState {
        val nextHp = (defender.hp - dmg).coerceAtLeast(0f)
        val hpRatio = (nextHp / defender.maxHp).coerceIn(0f, 1f)
        val kbMultiplier = 1f + (1f - hpRatio) * 1.1f
        val kbVx = if (defender.rootTimer > 0f) 0f else if (blocked) knockDir * 95f else if (isHeavy) knockDir * 330f * kbMultiplier else knockDir * 138f * kbMultiplier
        val kbVy = if (!blocked && isHeavy && defender.rootTimer <= 0f) 220f else defender.vy
        val hitstun = if (blocked) 0.10f else 0.22f

        val textCol = when {
            blocked -> SintaCyan
            isUltimate -> HpRed
            dmg >= 100f -> GoldCoin
            customColor != null -> customColor
            else -> Color.White
        }
        val textScale = when {
            isUltimate -> 1.55f
            dmg >= 100f -> 1.32f
            else -> 1.0f
        }

        texts.add(FloatingText(nextId++, label, defender.x + (Random.nextFloat() - 0.5f) * 24f, defender.y + 120f, textCol, textScale, 0.85f, 0.85f))
        if (!blocked) spawnBurst(particles, defender.x, defender.y + 58f, Color.White, 7)
        return defender.copy(
            hp = nextHp,
            energy = (defender.energy + 5f * defender.energyGainMult).coerceAtMost(100f),
            vx = kbVx,
            vy = kbVy,
            hitstunTimer = max(defender.hitstunTimer, hitstun),
            hitWobbleTimer = if (blocked) 0.08f else 0.24f,
            hitFlashTimer = 0.16f,
            comboCount = if (!blocked) 0 else defender.comboCount
        )
    }

    private fun applyItemEffect(
        item: ArenaItem, picker: FighterState, opponent: FighterState,
        particles: MutableList<Particle>, texts: MutableList<FloatingText>, projectiles: MutableList<ArenaProjectile>
    ): FighterState {
        return when (item.type) {
            ItemType.NASI_KANTIN -> {
                val healed = min(200f, picker.maxHp - picker.hp)
                texts.add(FloatingText(nextId++, "+${healed.toInt()} HP", picker.x, picker.y + 120f, Color(0xFF4EFF8A), 1.15f))
                spawnBurst(particles, picker.x, picker.y + 50f, Color(0xFF4EFF8A), 14)
                picker.copy(hp = (picker.hp + 200f).coerceAtMost(picker.maxHp))
            }
            ItemType.BOLA_TES_ROH -> {
                texts.add(FloatingText(nextId++, "+30 ENERGI", picker.x, picker.y + 120f, SintaCyan, 1.15f))
                spawnBurst(particles, picker.x, picker.y + 50f, SintaCyan, 14)
                picker.copy(energy = (picker.energy + 30f).coerceAtMost(100f))
            }
            ItemType.SEPATU_LARI -> {
                texts.add(FloatingText(nextId++, "CEPAT 5s!", picker.x, picker.y + 120f, GoldCoin, 1.15f))
                spawnBurst(particles, picker.x, picker.y + 30f, GoldCoin, 12)
                picker.copy(speedBoostTimer = 5.0f)
            }
            ItemType.BUKU_TEBAL -> {
                val dir = if (opponent.x >= picker.x) 1f else -1f
                projectiles.add(ArenaProjectile(nextId++, ProjectileKind.BOOK, picker.slot, picker.x + dir * 32f, picker.y + 48f, dir * 680f, 0f, 80f, Color(0xFFFF6D3A), 16f, 2.5f))
                texts.add(FloatingText(nextId++, "LEMPAR BUKU!", picker.x, picker.y + 120f, Color(0xFFFF8855), 1.1f))
                picker
            }
        }
    }

    private data class AiResult(val input: BattleInput, val updatedBot: FighterState)

    private fun updateBotOrMonsterAi(
        dt: Float, bot: FighterState, player: FighterState, items: List<ArenaItem>,
        particles: MutableList<Particle>, texts: MutableList<FloatingText>
    ): AiResult {
        var newBot = bot
        if (aiCounterTimer > 0f) aiCounterTimer = max(0f, aiCounterTimer - dt)
        if (aiSkillCooldownTry > 0f) aiSkillCooldownTry = max(0f, aiSkillCooldownTry - dt)

        if (kuntiLaughTimer > 0f) {
            kuntiLaughTimer -= dt
            if (kuntiLaughTimer <= 0f) {
                val behindX = (player.x - player.facing * 95f).coerceIn(worldMinX, worldMaxX)
                spawnBurst(particles, bot.x, 55f, Color(0xFF98F5E1), 16)
                newBot = newBot.copy(x = behindX, facing = if (player.x >= behindX) 1 else -1)
                spawnBurst(particles, behindX, 55f, Color(0xFF98F5E1), 16)
                botInput = BattleInput(kickPressed = true)
                return AiResult(botInput, newBot)
            }
            return AiResult(BattleInput(), newBot)
        }
        if (bot.characterId == CharacterId.KUNTILANAK_SEKOLAH) {
            monsterSpecialTimer -= dt
            if (monsterSpecialTimer <= 0f) {
                monsterSpecialTimer = 4.6f
                kuntiLaughTimer = 0.65f
                texts.add(FloatingText(nextId++, "HIHIHI...", bot.x, bot.y + 135f, Color(0xFFE0FBFC), 1.25f))
                return AiResult(BattleInput(), newBot)
            }
        }
        if (bot.characterId == CharacterId.POCONG_KANTIN && bot.y <= 1f && bot.hitstunTimer <= 0f && bot.stunTimer <= 0f) {
            val dir = if (player.x >= bot.x) 1f else -1f
            botInput = BattleInput(moveX = dir, jumpPressed = true, kickPressed = abs(player.x - bot.x) < 130f)
            return AiResult(botInput, newBot)
        }

        botThinkTimer -= dt
        if (botThinkTimer > 0f) {
            return AiResult(
                botInput.copy(
                    punchPressed = false, kickPressed = false, jumpPressed = false,
                    skill1Pressed = false, skill2Pressed = false, skill3Pressed = false,
                    ultimatePressed = false, dashDir = 0
                ),
                newBot
            )
        }
        botThinkTimer = when (bot.characterId) {
            CharacterId.TIKUS_GOT -> 0.30f
            CharacterId.KECOA_RAKSASA -> 0.36f
            CharacterId.GOLEM_BATU -> 0.68f
            else -> (difficulty.thinkInterval * 0.85f).coerceAtLeast(0.18f)
        }

        // AI always fires Ultimate when energy is full!
        if (bot.energy >= 100f) {
            botInput = BattleInput(ultimatePressed = true)
            return AiResult(botInput, newBot)
        }

        val dist = abs(player.x - bot.x)
        val dirToPlayer = if (player.x >= bot.x) 1f else -1f
        val hpRatio = bot.hp / bot.maxHp

        // === SMART COUNTER AI ===
        if (!bot.characterId.isMonster && aiCounterTimer > 0f && playerSkillSpamCount >= 2) {
            val roll = Random.nextFloat()
            if (roll < 0.45f && bot.dashCooldown <= 0f) {
                texts.add(FloatingText(nextId++, "COUNTER!", bot.x, bot.y + 138f, GoldCoin, 1.0f, 0.7f, 0.7f))
                val dodgeDir = if (dist < 180f) (-dirToPlayer).toInt() else dirToPlayer.toInt()
                botInput = BattleInput(dashDir = dodgeDir)
                return AiResult(botInput, newBot)
            } else if (roll < 0.78f && dist < 240f) {
                botInput = BattleInput(blockHeld = true)
                return AiResult(botInput, newBot)
            } else {
                // Counter attack with an available skill!
                val counterSkill = when {
                    bot.skill1Cooldown <= 0f -> BattleInput(skill1Pressed = true)
                    bot.skill2Cooldown <= 0f -> BattleInput(skill2Pressed = true)
                    bot.skill3Cooldown <= 0f -> BattleInput(skill3Pressed = true)
                    else -> BattleInput(kickPressed = true)
                }
                botInput = counterSkill
                aiCounterTimer = 0f
                return AiResult(botInput, newBot)
            }
        }

        // AI uses ALL 3 skills smartly!
        if (!bot.characterId.isMonster && aiSkillCooldownTry <= 0f) {
            aiSkillCooldownTry = 1.2f + Random.nextFloat() * 1.1f
            val useHeal = (bot.characterId == CharacterId.SINTA || bot.characterId == CharacterId.SAKURA) && hpRatio < 0.65f && bot.skill3Cooldown <= 0f
            if (useHeal) {
                botInput = BattleInput(skill3Pressed = true)
                return AiResult(botInput, newBot)
            }
            val skillRoll = Random.nextFloat()
            when {
                bot.skill3Cooldown <= 0f && skillRoll < 0.28f && dist < 440f -> {
                    botInput = BattleInput(skill3Pressed = true); return AiResult(botInput, newBot)
                }
                bot.skill2Cooldown <= 0f && skillRoll < 0.62f && dist < 420f -> {
                    botInput = BattleInput(skill2Pressed = true); return AiResult(botInput, newBot)
                }
                bot.skill1Cooldown <= 0f && dist < 380f -> {
                    botInput = BattleInput(skill1Pressed = true); return AiResult(botInput, newBot)
                }
            }
        }

        if (bot.characterId == CharacterId.TIKUS_GOT && hpRatio < 0.35f && dist < 240f) {
            botInput = BattleInput(moveX = -dirToPlayer, jumpPressed = Random.nextFloat() < 0.35f); return AiResult(botInput, newBot)
        }
        if (bot.characterId == CharacterId.KECOA_RAKSASA) {
            botInput = BattleInput(moveX = dirToPlayer, jumpPressed = Random.nextFloat() < 0.55f, punchPressed = dist < 115f); return AiResult(botInput, newBot)
        }

        val blockOdds = if (hpRatio < 0.35f) difficulty.blockChance + 0.22f else difficulty.blockChance
        val roll = Random.nextFloat()
        val nearbyItem = if (!bot.characterId.isMonster) items.firstOrNull { abs(it.x - bot.x) < 180f } else null
        if (nearbyItem != null && dist > 160f && hpRatio < 0.7f) {
            botInput = BattleInput(moveX = if (nearbyItem.x >= bot.x) 1f else -1f); return AiResult(botInput, newBot)
        }

        botInput = when {
            dist > 152f -> BattleInput(moveX = dirToPlayer, jumpPressed = roll < 0.24f, dashDir = if (roll > 0.85f && bot.dashCooldown <= 0f) dirToPlayer.toInt() else 0)
            player.action == FighterAction.PUNCH || player.action == FighterAction.KICK || player.action == FighterAction.SKILL ->
                if (roll < blockOdds + 0.18f) BattleInput(blockHeld = true) else BattleInput(moveX = -dirToPlayer * 0.5f, dashDir = if (roll > 0.86f && bot.dashCooldown <= 0f) (-dirToPlayer).toInt() else 0)
            else -> when {
                roll < blockOdds -> BattleInput(blockHeld = true)
                roll < blockOdds + 0.44f -> BattleInput(punchPressed = true)
                roll < blockOdds + 0.78f -> BattleInput(kickPressed = true)
                else -> BattleInput(moveX = -dirToPlayer * 0.5f, jumpPressed = roll > 0.92f)
            }
        }
        return AiResult(botInput, newBot)
    }

    private fun updateFx(
        dt: Float, particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>, cracks: MutableList<GroundCrack>,
        bolts: MutableList<LightningBolt>, beams: MutableList<BeamEffect>,
        chains: MutableList<ChainBindEffect>, spikes: MutableList<GroundSpikeEffect>
    ) {
        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            val life = p.life - dt
            if (life <= 0f) pIter.remove() else {
                val vy = when {
                    p.isDebris -> p.vy - 980f * dt
                    p.isSnow -> p.vy * 0.98f
                    else -> p.vy * 0.94f
                }
                pIter.set(p.copy(x = p.x + p.vx * dt, y = (p.y + vy * dt).coerceAtLeast(0f), vy = vy, life = life))
            }
        }
        val sIter = slashes.listIterator()
        while (sIter.hasNext()) { val s = sIter.next(); val l = s.life - dt; if (l <= 0f) sIter.remove() else sIter.set(s.copy(life = l)) }
        val tIter = texts.listIterator()
        while (tIter.hasNext()) { val t = tIter.next(); val l = t.life - dt; if (l <= 0f) tIter.remove() else tIter.set(t.copy(y = t.y + 42f * dt, life = l)) }
        val cIter = cracks.listIterator()
        while (cIter.hasNext()) { val c = cIter.next(); val l = c.life - dt; if (l <= 0f) cIter.remove() else cIter.set(c.copy(life = l)) }
        val bIter = bolts.listIterator()
        while (bIter.hasNext()) { val b = bIter.next(); val l = b.life - dt; if (l <= 0f) bIter.remove() else bIter.set(b.copy(life = l)) }
        val bmIter = beams.listIterator()
        while (bmIter.hasNext()) { val bm = bmIter.next(); val l = bm.life - dt; if (l <= 0f) bmIter.remove() else bmIter.set(bm.copy(life = l)) }
        val chIter = chains.listIterator()
        while (chIter.hasNext()) { val ch = chIter.next(); val l = ch.life - dt; if (l <= 0f) chIter.remove() else chIter.set(ch.copy(life = l)) }
        val spIter = spikes.listIterator()
        while (spIter.hasNext()) { val sp = spIter.next(); val l = sp.life - dt; if (l <= 0f) spIter.remove() else spIter.set(sp.copy(life = l)) }
    }

    private fun spawnBurst(particles: MutableList<Particle>, x: Float, y: Float, color: Color, count: Int, isDebris: Boolean = false, isLeaf: Boolean = false) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.28318f
            val speed = if (isDebris) Random.nextFloat() * 280f + 95f else Random.nextFloat() * 260f + 65f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = if (isDebris) Random.nextFloat() * 300f + 170f else sin(angle) * speed,
                    color = color,
                    size = if (isDebris) Random.nextFloat() * 8f + 5f else Random.nextFloat() * 6.5f + 3f,
                    life = if (isDebris) 0.72f else 0.44f + Random.nextFloat() * 0.22f,
                    maxLife = if (isDebris) 0.72f else 0.66f,
                    isDebris = isDebris,
                    isLeaf = isLeaf
                )
            )
        }
    }
}
