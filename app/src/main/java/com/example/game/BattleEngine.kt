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
    private val dashCooldownTime = 1.0f
    private val punchDuration = 0.26f
    private val punchCooldown = 0.30f
    private val punchRange = 122f
    private val punchDamage = 5f
    private val kickDuration = 0.38f
    private val kickCooldown = 0.60f
    private val kickRange = 158f
    private val kickDamage = 10f
    private val itemSpawnInterval = 8.0f

    private var nextId = 1
    private var itemSpawnTimer = 4.5f
    private var botThinkTimer = 0.35f
    private var botInput = BattleInput()
    private var monsterSpecialTimer = 3.2f
    private var kuntiLaughTimer = 0f

    private var pendingLightningStrikes = 0
    private var pendingLightningTimer = 0f
    private var pendingLightningCasterSlot = -1
    private var pendingLightningColor = Color(0xFFFFD028)

    // Eza Skill 1 Cakar Bayangan 3-hit queue
    private var pendingClaws = 0
    private var pendingClawTimer = 0f
    private var pendingClawCasterSlot = -1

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
        itemSpawnTimer = 4.5f
        botThinkTimer = 0.35f
        monsterSpecialTimer = 3.2f
        kuntiLaughTimer = 0f
        pendingLightningStrikes = 0
        pendingClaws = 0
        botInput = BattleInput()
        snapshot = createInitialSnapshot(1, 0, 0, 0f, 0, 0)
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
        val maxHp = def.maxHp.toFloat() + (if (slot == 0) upg.bonusHp else 0f)
        return FighterState(
            slot = slot,
            characterId = charId,
            skinId = skin.id,
            skinRarity = skin.rarity,
            auraTier = if (slot == 0) upg.auraTier else 0,
            auraColor = skin.auraColor,
            scarfColor = skin.scarfColor,
            eyeColor = skin.eyeColor,
            x = x,
            y = 0f,
            facing = facing,
            hp = maxHp,
            maxHp = maxHp,
            energy = 0f,
            energyGainMult = if (slot == 0) upg.energyGainMult else 1f,
            damageBonusMult = if (slot == 0) upg.damageMult else 1f,
            speedBonusMult = if (slot == 0) upg.speedMult else 1f,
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
        val p2 = createFighter(1, p2CharId, p2SkinId, StatUpgrade(), 740f, -1, p2Wins, 0, 0)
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
        val minions = snapshot.minions.toMutableList()
        val cracks = snapshot.cracks.toMutableList()
        val bolts = snapshot.bolts.toMutableList()
        val particles = snapshot.particles.toMutableList()
        val slashes = snapshot.slashes.toMutableList()
        val texts = snapshot.floatingTexts.toMutableList()
        val desks = snapshot.desks.toMutableList()

        updateFx(dt, particles, slashes, texts, cracks, bolts, beams)

        val targetZoom = if (ultOverlayTimer > 0.25f) 1.20f else 1.0f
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
            snapshot = snapshot.copy(roundPhase = phase, phaseTimer = phaseTimer, bannerText = bannerText, particles = particles, slashes = slashes, floatingTexts = texts, cracks = cracks, bolts = bolts, beams = beams, cameraZoom = camZoom, cameraFocusX = camFocusX)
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
                    itemSpawnTimer = 4.5f
                    pendingLightningStrikes = 0
                    pendingClaws = 0
                    snapshot = createInitialSnapshot(snapshot.roundNumber + 1, p1.roundWins, p2.roundWins, elapsed, p1.maxCombo, p1.totalDamageDealt)
                    return snapshot
                }
            }
            snapshot = snapshot.copy(p1 = p1, p2 = p2, roundPhase = phase, phaseTimer = phaseTimer, bannerText = bannerText, ultimateOverlayTimer = ultOverlayTimer, ultimateWaveProgress = ultWaveProgress, eliteFlashTimer = eliteFlash, cameraZoom = camZoom, cameraFocusX = camFocusX, screenShake = shake, particles = particles, slashes = slashes, floatingTexts = texts, cracks = cracks, bolts = bolts, beams = beams, whirlpools = whirlpools, minions = minions, projectiles = projectiles)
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

        // Pending Dewi 5-hit lightning
        if (pendingLightningStrikes > 0) {
            pendingLightningTimer -= dt
            if (pendingLightningTimer <= 0f) {
                pendingLightningTimer = 0.21f
                pendingLightningStrikes--
                val casterIsP1 = pendingLightningCasterSlot == 0
                val target = if (casterIsP1) p2 else p1
                bolts.add(LightningBolt(target.x + (Random.nextFloat() - 0.5f) * 24f, 0.32f, 0.32f, Random.nextInt(), pendingLightningColor))
                val dmgRes = applyDamage(target, 5f, target.facing * -1, true, particles, texts, "⚡ -5", isUltimate = true)
                if (casterIsP1) {
                    p2 = dmgRes
                    p1 = addComboAndDamage(p1, 5, texts)
                } else p1 = dmgRes
                spawnBurst(particles, target.x, target.y + 40f, pendingLightningColor, 14)
                sfx?.playKick()
                shake = max(shake, 9f)
            }
        }

        // Pending Eza Skill 1 Cakar Bayangan 3-hit
        if (pendingClaws > 0) {
            pendingClawTimer -= dt
            if (pendingClawTimer <= 0f) {
                pendingClawTimer = 0.14f
                pendingClaws--
                val caster = if (pendingClawCasterSlot == 0) p1 else p2
                val target = if (pendingClawCasterSlot == 0) p2 else p1
                slashes.add(SlashEffect(caster.x + caster.facing * 72f, caster.y + 62f + (pendingClaws - 1) * 14f, caster.facing, caster.auraColor, true, false, 0.24f, 0.24f))
                if (abs(target.x - caster.x) < 190f) {
                    val dmg = (6f * caster.damageBonusMult)
                    val res = applyDamage(target, dmg, caster.facing, false, particles, texts, "-${dmg.toInt()}", customColor = caster.auraColor)
                    if (pendingClawCasterSlot == 0) {
                        p2 = res
                        p1 = addComboAndDamage(p1, dmg.toInt(), texts)
                    } else p1 = res
                    spawnBurst(particles, target.x, target.y + 52f, caster.auraColor, 12)
                    shake = max(shake, 6f)
                    sfx?.playPunch()
                }
            }
        }

        // Burn, Fire Shield, Rain Heal DOT/HOT
        p1 = applyStatusTicks(p1, p2, dt, particles, texts).also { res ->
            if (p1.fireShieldTimer > 0f && abs(p1.x - p2.x) < 120f && p1.fireShieldTickAcc + dt >= 0.5f) {
                p2 = applyDamage(p2, 1.5f, p1.facing, false, particles, texts, "🔥 -2", blocked = p2.isBlocking, customColor = p1.auraColor)
            }
        }
        p2 = applyStatusTicks(p2, p1, dt, particles, texts)

        // Read P2 / AI input
        val p2Input = if (mode == GameMode.TWO_PLAYER) {
            rawP2Input ?: BattleInput()
        } else {
            val aiRes = updateBotOrMonsterAi(dt, p2, p1, items, particles, texts)
            p2 = aiRes.updatedBot
            aiRes.input
        }

        if (p1.action != FighterAction.PUNCH && p1.action != FighterAction.KICK && p1.action != FighterAction.ULTIMATE && p1.stunTimer <= 0f) {
            p1 = p1.copy(facing = if (p2.x >= p1.x) 1 else -1)
        }
        if (p2.action != FighterAction.PUNCH && p2.action != FighterAction.KICK && p2.action != FighterAction.ULTIMATE && p2.stunTimer <= 0f) {
            p2 = p2.copy(facing = if (p1.x >= p2.x) 1 else -1)
        }

        // Active Skills for P1 (3 unique skills with exact 3s / 6s / 10s cooldowns!)
        if (p1.stunTimer <= 0f && p1.hitstunTimer <= 0f && p1.action != FighterAction.FALL) {
            if (rawP1Input.skill1Pressed && p1.skill1Cooldown <= 0f) {
                val res = triggerSkill(1, p1, p2, particles, slashes, texts, projectiles, beams, whirlpools, cracks)
                p1 = res.caster.copy(skill1Cooldown = 3.0f)
                p2 = res.target
                shake = max(shake, res.shake)
            } else if (rawP1Input.skill2Pressed && p1.skill2Cooldown <= 0f) {
                val res = triggerSkill(2, p1, p2, particles, slashes, texts, projectiles, beams, whirlpools, cracks)
                p1 = res.caster.copy(skill2Cooldown = 6.0f)
                p2 = res.target
                shake = max(shake, res.shake)
            } else if (rawP1Input.skill3Pressed && p1.skill3Cooldown <= 0f) {
                val res = triggerSkill(3, p1, p2, particles, slashes, texts, projectiles, beams, whirlpools, cracks)
                p1 = res.caster.copy(skill3Cooldown = 10.0f)
                p2 = res.target
                shake = max(shake, res.shake)
            }
        }

        // Move fighters + gravity
        p1 = updateFighter(p1, rawP1Input, dt, particles)
        p2 = updateFighter(p2, p2Input, dt, particles)

        // Update whirlpools (Sinta Skill 2 pulls enemy inward!)
        val wIter = whirlpools.listIterator()
        while (wIter.hasNext()) {
            var wp = wIter.next()
            val life = wp.life - dt
            if (life <= 0f) wIter.remove() else {
                val target = if (wp.ownerSlot == 0) p2 else p1
                val pullDir = if (wp.x >= target.x) 1f else -1f
                val pulledX = (target.x + pullDir * 140f * dt).coerceIn(worldMinX, worldMaxX)
                var tick = wp.tickAcc + dt
                if (tick >= 0.45f) {
                    tick -= 0.45f
                    if (abs(target.x - wp.x) < 160f) {
                        val dmg = 3.3f * (if (wp.ownerSlot == 0) p1.damageBonusMult else 1f)
                        val res = applyDamage(target.copy(x = pulledX), dmg, pullDir.toInt(), false, particles, texts, "PUSAR -${dmg.toInt()}", customColor = wp.color)
                        if (wp.ownerSlot == 0) {
                            p2 = res
                            p1 = addComboAndDamage(p1, dmg.toInt(), texts)
                        } else p1 = res
                    }
                } else {
                    if (wp.ownerSlot == 0) p2 = target.copy(x = pulledX) else p1 = target.copy(x = pulledX)
                }
                wIter.set(wp.copy(life = life, tickAcc = tick))
            }
        }

        // Update projectiles (Book, Spirit Orbs, Water Arrows, Sharp Leaves, Lightning Orb!)
        val prIter = projectiles.listIterator()
        while (prIter.hasNext()) {
            var pr = prIter.next()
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
                    val len = kotlin.math.hypot(dirX, dirY).coerceAtLeast(1f)
                    val spd = if (pr.kind == ProjectileKind.SHARP_LEAF) 720f else 620f
                    prIter.set(pr.copy(x = ox, y = oy, vx = dirX / len * spd, vy = dirY / len * spd, orbitTimer = 0f, orbitAngle = nextAngle, life = life))
                } else {
                    prIter.set(pr.copy(x = ox, y = oy, orbitTimer = nextOrbit, orbitAngle = nextAngle, life = life))
                }
                continue
            }

            val nx = pr.x + pr.vx * dt
            val ny = pr.y + pr.vy * dt
            if (abs(nx - target.x) < pr.radius + 32f && abs(ny - (target.y + 52f)) < pr.radius + 48f) {
                val big = pr.damage >= 10f
                val res = applyDamage(target, pr.damage, if (pr.vx >= 0) 1 else -1, big, particles, texts, "-${pr.damage.toInt()}", customColor = if (big) GoldCoin else pr.color)
                if (pr.ownerSlot == 0) {
                    p2 = res
                    p1 = addComboAndDamage(p1, pr.damage.toInt(), texts)
                } else p1 = res
                spawnBurst(particles, nx, ny, pr.color, if (pr.kind == ProjectileKind.LIGHTNING_ORB) 28 else 12)
                if (pr.kind == ProjectileKind.LIGHTNING_ORB) shake = max(shake, 11f) else shake = max(shake, 4f)
                sfx?.playKick()
                prIter.remove()
            } else if (nx < -60f || nx > 1060f) {
                prIter.remove()
            } else {
                prIter.set(pr.copy(x = nx, y = ny, life = life, phase = pr.phase + dt * 10f))
            }
        }

        // Minions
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
                    p1 = applyDamage(p1, 3f, dir, false, particles, texts, "KECOA -3", blocked = p1.isBlocking)
                    sfx?.playPunch()
                }
                mIter.set(m.copy(x = mx, y = my, vy = vy, facing = dir, attackCooldown = newAtkCd, jumpCooldown = newJumpCd, hitFlashTimer = max(0f, m.hitFlashTimer - dt), animPhase = m.animPhase + dt * 12f))
            }
        }

        // Spacing
        val distX = p2.x - p1.x
        val minSpacing = if (p2.characterId == CharacterId.GOLEM_BATU || p2.bossPhase == 3) 64f else 50f
        if (abs(distX) < minSpacing && abs(p1.y - p2.y) < 60f) {
            val push = (minSpacing - abs(distX)) * 0.5f
            val dir = if (distX >= 0f) 1f else -1f
            p1 = p1.copy(x = (p1.x - dir * push).coerceIn(worldMinX, worldMaxX))
            p2 = p2.copy(x = (p2.x + dir * push).coerceIn(worldMinX, worldMaxX))
        }

        // Ultimate triggers
        var nextEliteFlash = eliteFlash
        if (rawP1Input.ultimatePressed && canTriggerUltimate(p1)) {
            val res = triggerUltimate(p1, p2, particles, slashes, texts, cracks, bolts)
            p1 = res.caster
            p2 = res.target
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = 0
            ultCasterChar = p1.characterId
            ultCasterRarity = p1.skinRarity
            ultCasterColor = p1.auraColor
            ultTitle = res.title
            ultWaveProgress = 0f
            shake = if (p1.skinRarity == SkinRarity.ELITE) 26f else if (p1.characterId == CharacterId.EZA) 20f else 15f
            if (p1.skinRarity == SkinRarity.ELITE) nextEliteFlash = 0.45f
            bannerText = res.title
        } else if (p2Input.ultimatePressed && canTriggerUltimate(p2)) {
            val res = triggerUltimate(p2, p1, particles, slashes, texts, cracks, bolts)
            p2 = res.caster
            p1 = res.target
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = 1
            ultCasterChar = p2.characterId
            ultCasterRarity = p2.skinRarity
            ultCasterColor = p2.auraColor
            ultTitle = res.title
            ultWaveProgress = 0f
            shake = 16f
            bannerText = res.title
        }

        // Hitboxes
        val p1Hit = resolveAttackHit(p1, p2, particles, slashes, texts, desks, minions)
        p1 = p1Hit.attacker
        p2 = p1Hit.defender
        shake = max(shake, p1Hit.shake)

        val p2Hit = resolveAttackHit(p2, p1, particles, slashes, texts, desks, mutableListOf())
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
            pendingLightningStrikes = 0
            pendingClaws = 0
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
        cracks: MutableList<GroundCrack>
    ): SkillResult {
        var c = caster
        var t = target
        val col = caster.auraColor
        val mult = caster.damageBonusMult
        val dir = if (target.x >= caster.x) 1 else -1
        var shake = 6f

        when (caster.characterId) {
            CharacterId.EZA -> when (slot) {
                1 -> {
                    // Cakar Bayangan: 3 slashes x 6 dmg!
                    pendingClaws = 3
                    pendingClawTimer = 0.02f
                    pendingClawCasterSlot = caster.slot
                    texts.add(FloatingText(nextId++, "CAKAR BAYANGAN!", c.x, c.y + 130f, col, 1.05f))
                    sfx?.playDash()
                }
                2 -> {
                    // Langkah Bayangan: teleport behind enemy, leave shadow ghost!
                    val behindX = (t.x - t.facing * 92f).coerceIn(worldMinX, worldMaxX)
                    spawnBurst(particles, c.x, c.y + 52f, col, 18)
                    c = c.copy(x = behindX, facing = if (t.x >= behindX) 1 else -1, ghostPositions = listOf(c.x to c.y, c.x to c.y))
                    spawnBurst(particles, behindX, c.y + 52f, col, 18)
                    texts.add(FloatingText(nextId++, "LANGKAH BAYANGAN!", c.x, c.y + 130f, col, 1.05f))
                    sfx?.playDash()
                }
                3 -> {
                    // Bola Roh: 3 orbs orbit then shoot enemy (5 dmg each)
                    repeat(3) { i ->
                        projectiles.add(ArenaProjectile(nextId++, ProjectileKind.SPIRIT_ORB, c.slot, c.x, c.y + 62f, 0f, 0f, 5f * mult, col, 13f, 4.0f, orbitTimer = 0.55f + i * 0.28f, orbitAngle = i * 2.09f))
                    }
                    texts.add(FloatingText(nextId++, "BOLA ROH!", c.x, c.y + 130f, col, 1.05f))
                    sfx?.playItem()
                }
            }
            CharacterId.RAKA -> when (slot) {
                1 -> {
                    // Semburan Api: short fire breath forward (10 dmg)
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 64f, c.x + dir * 235f, c.y + 64f, col, 38f, 0.34f, 0.34f))
                    spawnBurst(particles, c.x + dir * 130f, c.y + 64f, col, 22)
                    if ((t.x - c.x) * dir in -10f..245f) {
                        val dmg = 10f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playKick()
                }
                2 -> {
                    // Tinju Membara: jump slam ground, flame spreads left & right (12 dmg)
                    c = c.copy(vy = 320f)
                    cracks.add(GroundCrack(c.x, 2.0f, 2.0f, col))
                    beams.add(BeamEffect(c.x - 190f, 18f, c.x + 190f, 18f, col, 26f, 0.38f, 0.38f))
                    spawnBurst(particles, c.x, 20f, col, 28)
                    if (abs(t.x - c.x) < 205f) {
                        val dmg = 12f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 10f
                    sfx?.playKo()
                }
                3 -> {
                    // Perisai Api: 3s fire shield damaging nearby enemy (3 dmg/s)
                    c = c.copy(fireShieldTimer = 3.0f, fireShieldTickAcc = 0f)
                    spawnBurst(particles, c.x, c.y + 52f, col, 22)
                    texts.add(FloatingText(nextId++, "PERISAI API!", c.x, c.y + 130f, col, 1.05f))
                    sfx?.playItem()
                }
            }
            CharacterId.SINTA -> when (slot) {
                1 -> {
                    // Panah Air: 3 straight water arrows (5 dmg each)
                    repeat(3) { i ->
                        projectiles.add(ArenaProjectile(nextId++, ProjectileKind.WATER_ARROW, c.slot, c.x + dir * (28f + i * 26f), c.y + 58f + (i - 1) * 14f, dir * 690f, 0f, 5f * mult, col, 12f, 2.5f))
                    }
                    texts.add(FloatingText(nextId++, "PANAH AIR!", c.x, c.y + 130f, col, 1.05f))
                    sfx?.playDash()
                }
                2 -> {
                    // Pusaran Air: whirlpool at enemy pulls them inward (10 dmg total)
                    whirlpools.add(WhirlpoolEffect(t.x, col, c.slot, 1.4f, 1.4f))
                    texts.add(FloatingText(nextId++, "PUSARAN AIR!", t.x, 145f, col, 1.1f))
                    sfx?.playItem()
                }
                3 -> {
                    // Hujan Penyembuh: +15 HP with blue rain droplets!
                    c = c.copy(hp = (c.hp + 15f).coerceAtMost(c.maxHp), rainHealTimer = 1.6f)
                    texts.add(FloatingText(nextId++, "+15 HP!", c.x, c.y + 130f, SintaCyan, 1.25f))
                    repeat(18) { particles.add(Particle(c.x + (Random.nextFloat() - 0.5f) * 90f, c.y + 150f + Random.nextFloat() * 60f, 0f, -240f, col, 5f, 0.7f, 0.7f)) }
                    sfx?.playItem()
                }
            }
            CharacterId.BIMO -> when (slot) {
                1 -> {
                    // Tanduk Seruduk: dash ram 12 dmg + knockback!
                    val nx = (c.x + dir * 145f).coerceIn(worldMinX, worldMaxX)
                    spawnBurst(particles, c.x, c.y + 40f, col, 14, isLeaf = true)
                    c = c.copy(x = nx, vx = dir * 260f)
                    if (abs(t.x - nx) < 120f) {
                        val dmg = 12f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    sfx?.playKick()
                    shake = 9f
                }
                2 -> {
                    // Akar Pengikat: bind enemy feet 1.5s + 6 dmg
                    val dmg = 6f * mult
                    t = applyDamage(t, dmg, dir, false, particles, texts, "IKAT -${dmg.toInt()}", customColor = col).copy(rootTimer = 1.5f)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    cracks.add(GroundCrack(t.x, 1.5f, 1.5f, col))
                    sfx?.playPunch()
                }
                3 -> {
                    // Daun Tajam: 5 orbiting leaves launch at enemy (4 dmg each)
                    repeat(5) { i ->
                        projectiles.add(ArenaProjectile(nextId++, ProjectileKind.SHARP_LEAF, c.slot, c.x, c.y + 62f, 0f, 0f, 4f * mult, col, 11f, 4.0f, orbitTimer = 0.45f + i * 0.16f, orbitAngle = i * 1.25f))
                    }
                    texts.add(FloatingText(nextId++, "DAUN TAJAM!", c.x, c.y + 130f, col, 1.05f))
                    sfx?.playDash()
                }
            }
            CharacterId.DEWI -> when (slot) {
                1 -> {
                    // Petir Lurus: screen-wide straight lightning laser (14 dmg)!
                    val endX = if (dir == 1) 990f else 10f
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 64f, endX, c.y + 64f, col, 28f, 0.36f, 0.36f))
                    if ((t.x - c.x) * dir > -10f && abs(t.y - c.y) < 120f) {
                        val dmg = 14f * mult
                        t = applyDamage(t, dmg, dir, true, particles, texts, "⚡ -${dmg.toInt()}", customColor = GoldCoin)
                        c = addComboAndDamage(c, dmg.toInt(), texts)
                    }
                    shake = 10f
                    sfx?.playKick()
                }
                2 -> {
                    // Sayap Kilat: lightning dash straight through enemy (10 dmg)!
                    val passX = (t.x + dir * 98f).coerceIn(worldMinX, worldMaxX)
                    beams.add(BeamEffect(c.x, c.y + 52f, passX, c.y + 52f, col, 18f, 0.32f, 0.32f))
                    c = c.copy(x = passX, facing = -dir)
                    val dmg = 10f * mult
                    t = applyDamage(t, dmg, dir, true, particles, texts, "-${dmg.toInt()}", customColor = GoldCoin)
                    c = addComboAndDamage(c, dmg.toInt(), texts)
                    spawnBurst(particles, passX, c.y + 52f, col, 18)
                    sfx?.playDash()
                }
                3 -> {
                    // Bola Petir: big slow lightning orb explodes on hit (16 dmg)!
                    projectiles.add(ArenaProjectile(nextId++, ProjectileKind.LIGHTNING_ORB, c.slot, c.x + dir * 42f, c.y + 58f, dir * 290f, 0f, 16f * mult, col, 32f, 4.0f))
                    texts.add(FloatingText(nextId++, "BOLA PETIR!", c.x, c.y + 130f, col, 1.1f))
                    sfx?.playItem()
                }
            }
            else -> Unit
        }
        return SkillResult(c, t, shake)
    }

    private fun applyStatusTicks(f: FighterState, enemy: FighterState, dt: Float, particles: MutableList<Particle>, texts: MutableList<FloatingText>): FighterState {
        var nf = f
        if (nf.burnTimer > 0f && nf.hp > 0f) {
            val nextBurn = max(0f, nf.burnTimer - dt)
            val acc = nf.burnTickAcc + dt
            if (Random.nextFloat() < 0.35f) particles.add(Particle(nf.x + (Random.nextFloat() - 0.5f) * 34f, nf.y + 32f + Random.nextFloat() * 45f, 0f, 80f, RakaFlame, 5.5f, 0.4f, 0.4f))
            nf = if (acc >= 0.5f) {
                texts.add(FloatingText(nextId++, "🔥 -2", nf.x, nf.y + 92f, RakaFlame, 0.85f, 0.5f, 0.5f))
                nf.copy(hp = (nf.hp - 2.5f).coerceAtLeast(0f), burnTimer = nextBurn, burnTickAcc = acc - 0.5f)
            } else nf.copy(burnTimer = nextBurn, burnTickAcc = acc)
        }
        if (nf.fireShieldTimer > 0f) {
            val nextShield = max(0f, nf.fireShieldTimer - dt)
            var acc = nf.fireShieldTickAcc + dt
            if (acc >= 0.5f) acc -= 0.5f
            if (Random.nextFloat() < 0.45f) particles.add(Particle(nf.x + (Random.nextFloat() - 0.5f) * 56f, nf.y + 20f + Random.nextFloat() * 70f, 0f, 65f, nf.auraColor, 5f, 0.35f, 0.35f))
            nf = nf.copy(fireShieldTimer = nextShield, fireShieldTickAcc = acc)
        }
        if (nf.rainHealTimer > 0f) {
            nf = nf.copy(rainHealTimer = max(0f, nf.rainHealTimer - dt))
        }
        return nf
    }

    private fun canTriggerUltimate(f: FighterState): Boolean {
        return f.energy >= 100f && f.stunTimer <= 0f && f.hitstunTimer <= 0f && f.action != FighterAction.FALL && f.action != FighterAction.ULTIMATE
    }

    private data class UltResult(val caster: FighterState, val target: FighterState, val overlayDuration: Float, val title: String)

    private fun triggerUltimate(
        caster: FighterState, target: FighterState,
        particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>, cracks: MutableList<GroundCrack>, bolts: MutableList<LightningBolt>
    ): UltResult {
        val def = GameData.getCharacter(caster.characterId)
        val isEza = caster.characterId == CharacterId.EZA
        val isElite = caster.skinRarity == SkinRarity.ELITE
        val col = caster.auraColor
        sfx?.playUltimate(isEza || isElite)

        val overlayDur = if (isEza) 1.55f else 1.25f
        var newCaster = caster.copy(energy = 0f, action = FighterAction.ULTIMATE, actionTimer = 0f, actionDuration = 0.72f, attackHitApplied = true, vx = 0f, ultCutsceneTimer = overlayDur)
        var newTarget = target

        slashes.add(SlashEffect(if (isEza) target.x else (caster.x + target.x) * 0.5f, target.y + 70f, caster.facing, col, false, true, 0.85f, 0.85f))

        when (caster.characterId) {
            CharacterId.EZA -> {
                val dmg = 35f * caster.damageBonusMult
                newTarget = applyDamage(newTarget, dmg, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "BERLUTUT! -${dmg.toInt()}", isUltimate = true)
                    .copy(stunTimer = 2.0f, hitstunTimer = 0.4f, action = FighterAction.STUN, isBlocking = false, isKneeling = true, vx = 0f)
                newCaster = newCaster.copy(ezaBuffTimer = 2.4f, totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                cracks.add(GroundCrack(newTarget.x, 3.5f, 3.5f, col))
                spawnBurst(particles, newTarget.x, 30f, col, 48)
                return UltResult(newCaster, newTarget, overlayDur, "BERLUTUT!")
            }
            CharacterId.RAKA -> {
                val dmg = 25f * caster.damageBonusMult
                newTarget = applyDamage(newTarget, dmg, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "🔥 -${dmg.toInt()}", isUltimate = true)
                    .copy(burnTimer = 3.0f, burnTickAcc = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                spawnBurst(particles, newTarget.x, newTarget.y + 50f, col, 42)
                return UltResult(newCaster, newTarget, overlayDur, "NAGA MEMBARA")
            }
            CharacterId.SINTA -> {
                val pushDir = if (newTarget.x >= caster.x) 1 else -1
                val dmg = 25f * caster.damageBonusMult
                newTarget = applyDamage(newTarget, dmg, pushDir, true, particles, texts, "OMBAK -${dmg.toInt()}", isUltimate = true).copy(vx = pushDir * 680f, vy = 260f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                spawnBurst(particles, newTarget.x, newTarget.y + 45f, col, 42)
                return UltResult(newCaster, newTarget, overlayDur, "OMBAK PHOENIX")
            }
            CharacterId.BIMO -> {
                val dmg = 25f * caster.damageBonusMult
                newTarget = applyDamage(newTarget, dmg, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "TERIKAT -${dmg.toInt()}", isUltimate = true).copy(rootTimer = 2.5f, vx = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                cracks.add(GroundCrack(newTarget.x, 2.5f, 2.5f, col))
                spawnBurst(particles, newTarget.x, 20f, col, 38, isLeaf = true)
                return UltResult(newCaster, newTarget, overlayDur, "HUTAN HIDUP")
            }
            CharacterId.DEWI -> {
                pendingLightningStrikes = 4
                pendingLightningTimer = 0.21f
                pendingLightningCasterSlot = caster.slot
                pendingLightningColor = col
                bolts.add(LightningBolt(newTarget.x, 0.32f, 0.32f, Random.nextInt(), col))
                val dmg = 5f * caster.damageBonusMult
                newTarget = applyDamage(newTarget, dmg, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "⚡ -${dmg.toInt()}", isUltimate = true)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + dmg.toInt())
                spawnBurst(particles, newTarget.x, newTarget.y + 50f, col, 22)
                return UltResult(newCaster, newTarget, overlayDur, "HUJAN PETIR")
            }
            else -> {
                newTarget = applyDamage(newTarget, 20f, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "-20!", isUltimate = true)
                if (caster.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) newTarget = newTarget.copy(burnTimer = 2.0f)
                cracks.add(GroundCrack(newTarget.x, 2.0f, 2.0f, BossCrimson))
                spawnBurst(particles, newTarget.x, 40f, col, 34)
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
            stunTimer = max(0f, f.stunTimer - dt),
            rootTimer = max(0f, f.rootTimer - dt),
            ezaBuffTimer = max(0f, f.ezaBuffTimer - dt),
            speedBoostTimer = max(0f, f.speedBoostTimer - dt),
            hitFlashTimer = max(0f, f.hitFlashTimer - dt),
            ultCutsceneTimer = max(0f, f.ultCutsceneTimer - dt),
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
            stunTimer = max(0f, fighter.stunTimer - dt),
            rootTimer = max(0f, fighter.rootTimer - dt),
            ezaBuffTimer = max(0f, fighter.ezaBuffTimer - dt),
            speedBoostTimer = max(0f, fighter.speedBoostTimer - dt),
            hitFlashTimer = max(0f, fighter.hitFlashTimer - dt),
            ultCutsceneTimer = max(0f, fighter.ultCutsceneTimer - dt)
        )

        // Langka / Epik / Elite leave light trail while running or dashing!
        val leaveTrail = f.dashTimer > 0f || (f.skinRarity != SkinRarity.COMMON && f.action == FighterAction.WALK && Random.nextFloat() < 0.4f)
        val newGhosts = if (leaveTrail) (listOf(f.x to f.y) + f.ghostPositions).take(5) else f.ghostPositions.dropLast(1)
        f = f.copy(ghostPositions = newGhosts)

        // Bimo passive heal
        if (def.healPerSec > 0f && f.hp > 0f && f.hp < f.maxHp && f.hitstunTimer <= 0f && f.stunTimer <= 0f) {
            val acc = f.healAccumulator + def.healPerSec * dt
            if (acc >= 1f) {
                val gain = acc.toInt()
                f = f.copy(hp = (f.hp + gain).coerceAtMost(f.maxHp), healAccumulator = acc - gain)
                particles.add(Particle(f.x + (Random.nextFloat() - 0.5f) * 32f, f.y + 40f, 0f, 60f, Color(0xFF56FF8E), 5f, 0.55f, 0.55f))
            } else f = f.copy(healAccumulator = acc)
        }

        if (f.stunTimer > 0f) return applyGravityOnly(f.copy(action = FighterAction.STUN, isBlocking = false, isKneeling = true, vx = 0f), dt)
        else if (f.isKneeling) f = f.copy(isKneeling = false)

        if (f.hitstunTimer > 0f) return applyPhysicsAndGravity(f.copy(action = FighterAction.HIT, isBlocking = false), dt)

        val isAttacking = f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || f.action == FighterAction.ULTIMATE
        if (isAttacking) {
            val nextTimer = f.actionTimer + dt
            if (nextTimer >= f.actionDuration) f = f.copy(action = FighterAction.IDLE, actionTimer = 0f, actionDuration = 0f, attackHitApplied = false)
            else return applyPhysicsAndGravity(f.copy(actionTimer = nextTimer, vx = f.vx * (1f - (dt * 9f).coerceAtMost(0.9f))), dt)
        }

        if (f.dashTimer > 0f) return applyPhysicsAndGravity(f.copy(action = FighterAction.DASH), dt)

        val rooted = f.rootTimer > 0f
        if (!rooted && input.dashDir != 0 && f.dashCooldown <= 0f && !input.blockHeld) {
            sfx?.playDash()
            spawnBurst(particles, f.x, f.y + 30f, f.auraColor, 10)
            return applyPhysicsAndGravity(f.copy(vx = input.dashDir * dashSpeed, dashTimer = dashDuration, dashCooldown = dashCooldownTime, action = FighterAction.DASH, isBlocking = false, isCrouching = false), dt)
        }

        if (input.punchPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            return applyPhysicsAndGravity(f.copy(action = FighterAction.PUNCH, actionTimer = 0f, actionDuration = punchDuration, attackHitApplied = false, attackCooldown = punchCooldown, vx = if (rooted) 0f else f.facing * 55f, isBlocking = false, isCrouching = false), dt)
        }
        if (input.kickPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            return applyPhysicsAndGravity(f.copy(action = FighterAction.KICK, actionTimer = 0f, actionDuration = kickDuration, attackHitApplied = false, attackCooldown = kickCooldown, vx = if (rooted) 0f else f.facing * 85f, isBlocking = false, isCrouching = false), dt)
        }

        val blocking = input.blockHeld || input.crouchHeld
        if (blocking && f.y <= 1f) {
            return applyPhysicsAndGravity(f.copy(isBlocking = true, isCrouching = input.crouchHeld, action = if (input.crouchHeld) FighterAction.CROUCH else FighterAction.BLOCK, vx = 0f), dt)
        } else f = f.copy(isBlocking = false, isCrouching = false)

        val boost = if (f.speedBoostTimer > 0f) 1.45f else 1.0f
        val moveSpeed = if (rooted) 0f else baseSpeed * def.speedMultiplier * f.speedBonusMult * boost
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
        return applyPhysicsAndGravity(f.copy(vx = vx, vy = vy, action = nextAction, walkPhase = walkPhase), dt)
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
        texts: MutableList<FloatingText>, desks: MutableList<CanteenDesk>, minions: MutableList<MinionEntity>
    ): HitResolution {
        if (attacker.attackHitApplied) return HitResolution(attacker, defender, 0f)
        if (attacker.action != FighterAction.PUNCH && attacker.action != FighterAction.KICK) return HitResolution(attacker, defender, 0f)
        val activeStart = if (attacker.action == FighterAction.PUNCH) 0.06f else 0.11f
        if (attacker.actionTimer < activeStart) return HitResolution(attacker, defender, 0f)

        val isKick = attacker.action == FighterAction.KICK
        val range = if (isKick) kickRange else punchRange
        val fxColor = if (attacker.bossPhase == 3) RakaFlame else attacker.auraColor

        slashes.add(SlashEffect(attacker.x + attacker.facing * (if (isKick) 74f else 56f), attacker.y + (if (isKick) 54f else 74f), attacker.facing, fxColor, isKick, false, if (isKick) 0.24f else 0.18f, if (isKick) 0.24f else 0.18f))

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
                    val newHp = m.hp - (if (isKick) 15f else 10f)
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
            val comboBonus = if (newCombo >= 5) 1.0f + ((newCombo - 4) * 0.12f).coerceAtMost(0.8f) else 1.0f
            val ezaBonus = if (attacker.characterId == CharacterId.EZA && (defender.stunTimer > 0f || attacker.ezaBuffTimer > 0f)) 2.0f else 1.0f
            val bossPhase3Bonus = if (attacker.bossPhase == 3) 1.3f else 1.0f
            var dmg = baseDmg * atkDef.damageMultiplier * attacker.damageBonusMult * comboBonus * ezaBonus * bossPhase3Bonus

            val blocked = newDefender.isBlocking
            if (blocked) {
                dmg *= GameData.getCharacter(newDefender.characterId).blockDamageFactor
                sfx?.playBlock()
                spawnBurst(particles, newDefender.x - attacker.facing * 20f, newDefender.y + 62f, newDefender.auraColor, 10)
            } else {
                if (isKick) sfx?.playKick() else sfx?.playPunch()
                // Epik & Elite skins explode with extra particles on hit!
                val count = if (attacker.skinRarity == SkinRarity.ELITE) 24 else if (attacker.skinRarity == SkinRarity.EPIC) 18 else if (isKick) 14 else 10
                spawnBurst(particles, newDefender.x, newDefender.y + 62f, fxColor, count)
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
            shake = if (isKick) 10f else 5f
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
        val kbMultiplier = 1f + (1f - hpRatio) * 1.15f
        val kbVx = if (defender.rootTimer > 0f) 0f else if (blocked) knockDir * 90f else if (isHeavy) knockDir * 320f * kbMultiplier else knockDir * 130f * kbMultiplier
        val kbVy = if (!blocked && isHeavy && defender.rootTimer <= 0f) 215f else defender.vy
        val hitstun = if (blocked) 0.10f else 0.20f

        val textCol = when {
            blocked -> SintaCyan
            isUltimate -> HpRed
            dmg >= 10f -> GoldCoin
            customColor != null -> customColor
            else -> Color.White
        }
        val textScale = when {
            isUltimate -> 1.55f
            dmg >= 10f -> 1.3f
            else -> 1.0f
        }

        texts.add(FloatingText(nextId++, label, defender.x + (Random.nextFloat() - 0.5f) * 24f, defender.y + 118f, textCol, textScale, 0.80f, 0.80f))
        if (!blocked) spawnBurst(particles, defender.x, defender.y + 56f, Color.White, 5)
        return defender.copy(
            hp = nextHp,
            energy = (defender.energy + 5f * defender.energyGainMult).coerceAtMost(100f),
            vx = kbVx,
            vy = kbVy,
            hitstunTimer = max(defender.hitstunTimer, hitstun),
            hitFlashTimer = 0.15f,
            comboCount = if (!blocked) 0 else defender.comboCount
        )
    }

    private fun applyItemEffect(
        item: ArenaItem, picker: FighterState, opponent: FighterState,
        particles: MutableList<Particle>, texts: MutableList<FloatingText>, projectiles: MutableList<ArenaProjectile>
    ): FighterState {
        return when (item.type) {
            ItemType.NASI_KANTIN -> {
                val healed = min(20f, picker.maxHp - picker.hp)
                texts.add(FloatingText(nextId++, "+${healed.toInt()} HP", picker.x, picker.y + 120f, Color(0xFF4EFF8A), 1.15f))
                spawnBurst(particles, picker.x, picker.y + 50f, Color(0xFF4EFF8A), 12)
                picker.copy(hp = (picker.hp + 20f).coerceAtMost(picker.maxHp))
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
                projectiles.add(ArenaProjectile(nextId++, ProjectileKind.BOOK, picker.slot, picker.x + dir * 32f, picker.y + 48f, dir * 680f, 0f, 8f, Color(0xFFFF6D3A), 16f, 2.5f))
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
        if (botThinkTimer > 0f) return AiResult(botInput.copy(punchPressed = false, kickPressed = false, jumpPressed = false, ultimatePressed = false, dashDir = 0), newBot)
        botThinkTimer = when (bot.characterId) {
            CharacterId.TIKUS_GOT -> 0.32f
            CharacterId.KECOA_RAKSASA -> 0.38f
            CharacterId.GOLEM_BATU -> 0.72f
            else -> difficulty.thinkInterval
        }
        if (bot.energy >= 100f) { botInput = BattleInput(ultimatePressed = true); return AiResult(botInput, newBot) }
        val dist = abs(player.x - bot.x)
        val dirToPlayer = if (player.x >= bot.x) 1f else -1f
        val hpRatio = bot.hp / bot.maxHp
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
            dist > 152f -> BattleInput(moveX = dirToPlayer, jumpPressed = roll < 0.22f)
            player.action == FighterAction.PUNCH || player.action == FighterAction.KICK -> if (roll < blockOdds + 0.16f) BattleInput(blockHeld = true) else BattleInput(moveX = -dirToPlayer * 0.5f)
            else -> when {
                roll < blockOdds -> BattleInput(blockHeld = true)
                roll < blockOdds + 0.42f -> BattleInput(punchPressed = true)
                roll < blockOdds + 0.76f -> BattleInput(kickPressed = true)
                else -> BattleInput(moveX = -dirToPlayer * 0.5f, jumpPressed = roll > 0.92f)
            }
        }
        return AiResult(botInput, newBot)
    }

    private fun updateFx(
        dt: Float, particles: MutableList<Particle>, slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>, cracks: MutableList<GroundCrack>,
        bolts: MutableList<LightningBolt>, beams: MutableList<BeamEffect>
    ) {
        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            val life = p.life - dt
            if (life <= 0f) pIter.remove() else {
                val vy = if (p.isDebris) p.vy - 980f * dt else p.vy * 0.94f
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
    }

    private fun spawnBurst(particles: MutableList<Particle>, x: Float, y: Float, color: Color, count: Int, isDebris: Boolean = false, isLeaf: Boolean = false) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.28318f
            val speed = if (isDebris) Random.nextFloat() * 260f + 90f else Random.nextFloat() * 240f + 60f
            particles.add(Particle(x, y, cos(angle) * speed, if (isDebris) Random.nextFloat() * 280f + 160f else sin(angle) * speed, color, if (isDebris) Random.nextFloat() * 8f + 5f else Random.nextFloat() * 6f + 3f, if (isDebris) 0.7f else 0.42f + Random.nextFloat() * 0.2f, if (isDebris) 0.7f else 0.62f, isDebris, isLeaf))
        }
    }
}
