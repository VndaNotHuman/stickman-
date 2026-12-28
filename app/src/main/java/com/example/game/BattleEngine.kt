package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BimoGreen
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.DewiYellow
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurpleBright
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

    // Dewi 5-strike lightning queue
    private var pendingLightningStrikes = 0
    private var pendingLightningTimer = 0f
    private var pendingLightningCasterSlot = -1

    private var snapshot: BattleSnapshot

    // Story fights are single decisive boss/monster rounds (or best-of-3 in VS_BOT/2P)
    private val roundsNeededToWin: Int = if (mode == GameMode.STORY) 1 else 2

    init {
        snapshot = createInitialSnapshot(roundNumber = 1, p1Wins = 0, p2Wins = 0, elapsed = 0f, p1MaxCombo = 0, p1TotalDmg = 0)
    }

    fun getSnapshot(): BattleSnapshot = snapshot

    fun togglePause() {
        if (snapshot.roundPhase != RoundPhase.MATCH_END) {
            snapshot = snapshot.copy(isPaused = !snapshot.isPaused)
        }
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
        botInput = BattleInput()
        snapshot = createInitialSnapshot(roundNumber = 1, p1Wins = 0, p2Wins = 0, elapsed = 0f, p1MaxCombo = 0, p1TotalDmg = 0)
    }

    private fun createFighter(slot: Int, charId: CharacterId, skinId: String, x: Float, facing: Int, wins: Int, maxCombo: Int, totalDmg: Int): FighterState {
        val def = GameData.getCharacter(charId)
        val skin = GameData.getSkin(skinId, charId)
        return FighterState(
            slot = slot,
            characterId = charId,
            skinId = skin.id,
            auraColor = skin.auraColor,
            scarfColor = skin.scarfColor,
            eyeColor = skin.eyeColor,
            x = x,
            y = 0f,
            facing = facing,
            hp = def.maxHp.toFloat(),
            maxHp = def.maxHp.toFloat(),
            energy = 0f,
            roundWins = wins,
            maxCombo = maxCombo,
            totalDamageDealt = totalDmg,
            bossPhase = 1
        )
    }

    private fun createInitialDesks(): List<CanteenDesk> {
        return if (GameData.getArena(arenaId).hasDestructibleDesks) {
            listOf(
                CanteenDesk(id = 1, x = 260f, hp = 2, broken = false),
                CanteenDesk(id = 2, x = 500f, hp = 2, broken = false),
                CanteenDesk(id = 3, x = 740f, hp = 2, broken = false)
            )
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
        val p1 = createFighter(0, p1CharId, p1SkinId, 260f, 1, p1Wins, p1MaxCombo, p1TotalDmg)
        val p2 = createFighter(1, p2CharId, p2SkinId, 740f, -1, p2Wins, 0, 0)
        return BattleSnapshot(
            mode = mode,
            storyStageNumber = storyStageNumber,
            arenaId = arenaId,
            difficulty = difficulty,
            p1 = p1,
            p2 = p2,
            roundNumber = roundNumber,
            roundTimer = if (mode == GameMode.STORY && p2CharId == CharacterId.KEPALA_SEKOLAH_IBLIS) 120f else 60f,
            roundPhase = RoundPhase.INTRO,
            phaseTimer = 1.4f,
            bannerText = if (mode == GameMode.STORY) "LEVEL $storyStageNumber" else "RONDE $roundNumber",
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
        var ultTitle = snapshot.ultimateTitle
        var ultWaveProgress = if (ultOverlayTimer > 0f) (1f - ultOverlayTimer / ultDuration).coerceIn(0f, 1f) else 0f
        var shake = max(0f, snapshot.screenShake - dt * 28f)
        var elapsed = snapshot.elapsedMatchTime

        val items = snapshot.items.toMutableList()
        val minions = snapshot.minions.toMutableList()
        val cracks = snapshot.cracks.toMutableList()
        val bolts = snapshot.bolts.toMutableList()
        val particles = snapshot.particles.toMutableList()
        val slashes = snapshot.slashes.toMutableList()
        val texts = snapshot.floatingTexts.toMutableList()
        val desks = snapshot.desks.toMutableList()

        updateFx(dt, particles, slashes, texts, cracks, bolts)

        // Smooth camera zoom during ultimate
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
                if (mode == GameMode.STORY) {
                    if (p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) "BOSS FINAL!" else "LEVEL $storyStageNumber"
                } else "RONDE ${snapshot.roundNumber}"
            } else "MULAI!"
            if (phaseTimer <= 0f) {
                phase = RoundPhase.FIGHT
                bannerText = ""
                sfx?.playRoundStart()
            }
            snapshot = snapshot.copy(
                roundPhase = phase,
                phaseTimer = phaseTimer,
                bannerText = bannerText,
                particles = particles,
                slashes = slashes,
                floatingTexts = texts,
                cracks = cracks,
                bolts = bolts,
                cameraZoom = camZoom,
                cameraFocusX = camFocusX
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
                    itemSpawnTimer = 4.5f
                    pendingLightningStrikes = 0
                    snapshot = createInitialSnapshot(
                        roundNumber = snapshot.roundNumber + 1,
                        p1Wins = p1.roundWins,
                        p2Wins = p2.roundWins,
                        elapsed = elapsed,
                        p1MaxCombo = p1.maxCombo,
                        p1TotalDmg = p1.totalDamageDealt
                    )
                    return snapshot
                }
            }
            snapshot = snapshot.copy(
                p1 = p1, p2 = p2,
                roundPhase = phase, phaseTimer = phaseTimer, bannerText = bannerText,
                ultimateOverlayTimer = ultOverlayTimer, ultimateWaveProgress = ultWaveProgress,
                cameraZoom = camZoom, cameraFocusX = camFocusX,
                screenShake = shake, particles = particles, slashes = slashes, floatingTexts = texts,
                cracks = cracks, bolts = bolts, minions = minions
            )
            return snapshot
        }

        // === FIGHT PHASE ===
        elapsed += dt
        roundTimer = max(0f, roundTimer - dt)

        // Boss 3-phase check (Kepala Sekolah Iblis)
        if (p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) {
            val hpRatio = p2.hp / p2.maxHp
            if (p2.bossPhase == 1 && hpRatio <= 0.67f && !p2.bossSummonedPhase2) {
                p2 = p2.copy(bossPhase = 2, bossSummonedPhase2 = true)
                minions.add(MinionEntity(id = nextId++, x = (p2.x - 130f).coerceIn(worldMinX, worldMaxX), y = 90f, vy = 120f))
                minions.add(MinionEntity(id = nextId++, x = (p2.x + 110f).coerceIn(worldMinX, worldMaxX), y = 120f, vy = 120f))
                texts.add(FloatingText(nextId++, "FASE 2: PANGGIL KECOA!", p2.x, 165f, BossCrimson, 1.35f, 1.5f, 1.5f))
                spawnBurst(particles, p2.x, 60f, Color(0xFFFF7B29), 26)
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

        // Handle pending Dewi 5-strike lightning barrage!
        if (pendingLightningStrikes > 0) {
            pendingLightningTimer -= dt
            if (pendingLightningTimer <= 0f) {
                pendingLightningTimer = 0.22f
                pendingLightningStrikes--
                val casterIsP1 = pendingLightningCasterSlot == 0
                val target = if (casterIsP1) p2 else p1
                bolts.add(LightningBolt(target.x + (Random.nextFloat() - 0.5f) * 24f, 0.30f, 0.30f, Random.nextInt()))
                val dmgRes = applyDamage(target, 5f, target.facing * -1, true, particles, texts, "⚡ -5")
                if (casterIsP1) {
                    p2 = dmgRes
                    p1 = p1.copy(totalDamageDealt = p1.totalDamageDealt + 5, comboCount = p1.comboCount + 1, maxCombo = max(p1.maxCombo, p1.comboCount + 1))
                } else {
                    p1 = dmgRes
                }
                spawnBurst(particles, target.x, target.y + 40f, DewiYellow, 12)
                sfx?.playKick()
                shake = max(shake, 8f)
            }
        }

        // Burn DOT ticking (Raka NAGA MEMBARA 3s or Boss Fase 3 fire)
        p1 = applyBurnDot(p1, dt, particles, texts)
        p2 = applyBurnDot(p2, dt, particles, texts)

        // Read P2 / Monster AI input
        val p2Input = if (mode == GameMode.TWO_PLAYER) {
            rawP2Input ?: BattleInput()
        } else {
            val aiRes = updateBotOrMonsterAi(dt, p2, p1, items, particles, texts)
            p2 = aiRes.updatedBot
            aiRes.input
        }

        // Auto face opponent
        if (p1.action != FighterAction.PUNCH && p1.action != FighterAction.KICK && p1.action != FighterAction.ULTIMATE && p1.stunTimer <= 0f) {
            p1 = p1.copy(facing = if (p2.x >= p1.x) 1 else -1)
        }
        if (p2.action != FighterAction.PUNCH && p2.action != FighterAction.KICK && p2.action != FighterAction.ULTIMATE && p2.stunTimer <= 0f) {
            p2 = p2.copy(facing = if (p1.x >= p2.x) 1 else -1)
        }

        // Move fighters + gravity
        p1 = updateFighter(p1, rawP1Input, dt, particles)
        p2 = updateFighter(p2, p2Input, dt, particles)

        // Update Boss minions (Kecoa Raksasa summoned in Fase 2)
        if (minions.isNotEmpty()) {
            val mIter = minions.listIterator()
            while (mIter.hasNext()) {
                var m = mIter.next()
                val dir = if (p1.x >= m.x) 1 else -1
                var my = m.y
                var vy = m.vy
                val jumpCd = m.jumpCooldown - dt
                val atkCd = m.attackCooldown - dt
                var newJumpCd = jumpCd
                if (my <= 1f && jumpCd <= 0f) {
                    vy = 430f
                    newJumpCd = 1.6f + Random.nextFloat() * 0.8f
                }
                vy -= gravity * dt
                my = max(0f, my + vy * dt)
                if (my <= 0f) vy = 0f

                val mx = (m.x + dir * 135f * dt).coerceIn(worldMinX, worldMaxX)
                var newAtkCd = atkCd
                if (abs(p1.x - mx) < 42f && abs(p1.y - my) < 50f && atkCd <= 0f) {
                    newAtkCd = 1.15f
                    p1 = applyDamage(p1, 3f, dir, false, particles, texts, "KECOA -3", blocked = p1.isBlocking)
                    sfx?.playPunch()
                }
                mIter.set(
                    m.copy(
                        x = mx, y = my, vy = vy, facing = dir,
                        attackCooldown = newAtkCd, jumpCooldown = newJumpCd,
                        hitFlashTimer = max(0f, m.hitFlashTimer - dt),
                        animPhase = m.animPhase + dt * 12f
                    )
                )
            }
        }

        // Spacing push
        val distX = p2.x - p1.x
        val minSpacing = if (p2.characterId == CharacterId.GOLEM_BATU || p2.bossPhase == 3) 64f else 50f
        if (abs(distX) < minSpacing && abs(p1.y - p2.y) < 60f) {
            val push = (minSpacing - abs(distX)) * 0.5f
            val dir = if (distX >= 0f) 1f else -1f
            p1 = p1.copy(x = (p1.x - dir * push).coerceIn(worldMinX, worldMaxX))
            p2 = p2.copy(x = (p2.x + dir * push).coerceIn(worldMinX, worldMaxX))
        }

        // Ultimate Triggers (all unique!)
        if (rawP1Input.ultimatePressed && canTriggerUltimate(p1)) {
            val res = triggerUltimate(p1, p2, particles, slashes, texts, cracks, bolts)
            p1 = res.caster
            p2 = res.target
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = 0
            ultCasterChar = p1.characterId
            ultTitle = res.title
            ultWaveProgress = 0f
            shake = if (p1.characterId == CharacterId.EZA) 20f else 14f
            bannerText = res.title
        } else if (p2Input.ultimatePressed && canTriggerUltimate(p2)) {
            val res = triggerUltimate(p2, p1, particles, slashes, texts, cracks, bolts)
            p2 = res.caster
            p1 = res.target
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = 1
            ultCasterChar = p2.characterId
            ultTitle = res.title
            ultWaveProgress = 0f
            shake = if (p2.characterId == CharacterId.EZA) 20f else 14f
            bannerText = res.title
        }

        // Hitboxes (player can also hit minions!)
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
            if (items.count { !it.isProjectile } < 2) {
                val chosen = ItemType.entries.random()
                val spawnX = Random.nextFloat() * (worldMaxX - worldMinX - 180f) + worldMinX + 90f
                items.add(ArenaItem(id = nextId++, type = chosen, x = spawnX, y = 0f))
                spawnBurst(particles, spawnX, 26f, Color(chosen.colorHex), 10)
            }
        }

        // Update items & projectiles
        val itemIter = items.listIterator()
        val projectilesToAdd = mutableListOf<ArenaItem>()
        while (itemIter.hasNext()) {
            var item = itemIter.next().copy(bobPhase = 0f)
            val prev = items[itemIter.nextIndex() - 1]
            item = prev.copy(bobPhase = prev.bobPhase + dt * 4f)
            if (item.isProjectile) {
                val nextX = item.x + item.vx * dt
                item = item.copy(x = nextX)
                val target = if (item.ownerSlot == 0) p2 else p1
                if (abs(nextX - target.x) < 46f && target.y < 100f) {
                    val dmgRes = applyDamage(target, 8f, if (item.vx >= 0) 1 else -1, true, particles, texts, "BUKU -8")
                    if (item.ownerSlot == 0) {
                        p2 = dmgRes
                        p1 = p1.copy(totalDamageDealt = p1.totalDamageDealt + 8)
                    } else {
                        p1 = dmgRes
                    }
                    shake = max(shake, 8f)
                    sfx?.playKick()
                    itemIter.remove()
                } else if (nextX < -40f || nextX > 1040f) {
                    itemIter.remove()
                } else {
                    itemIter.set(item)
                }
            } else {
                val p1Touches = abs(item.x - p1.x) < 50f && p1.y < 75f
                val p2Touches = abs(item.x - p2.x) < 50f && p2.y < 75f && !p2.characterId.isMonster
                if (p1Touches || p2Touches) {
                    val pickerIsP1 = if (p1Touches && p2Touches) abs(item.x - p1.x) <= abs(item.x - p2.x) else p1Touches
                    if (pickerIsP1) p1 = applyItemEffect(item, p1, p2, particles, texts, projectilesToAdd)
                    else p2 = applyItemEffect(item, p2, p1, particles, texts, projectilesToAdd)
                    sfx?.playItem()
                    itemIter.remove()
                } else {
                    itemIter.set(item)
                }
            }
        }
        items.addAll(projectilesToAdd)

        // Reset combo if hitstun/stun expired
        if (p2.hitstunTimer <= 0f && p2.stunTimer <= 0f && p1.comboCount > 0) p1 = p1.copy(comboCount = 0)
        if (p1.hitstunTimer <= 0f && p1.stunTimer <= 0f && p2.comboCount > 0) p2 = p2.copy(comboCount = 0)

        // Clear ultimate banner once cutscene ends
        if (ultOverlayTimer <= 0f && bannerText == ultTitle && bannerText.isNotEmpty()) {
            bannerText = ""
        }

        // Check KO or Timeout
        val p1Ko = p1.hp <= 0f
        val p2Ko = p2.hp <= 0f
        val timeUp = roundTimer <= 0f
        if (p1Ko || p2Ko || timeUp) {
            sfx?.playKo()
            shake = 18f
            pendingLightningStrikes = 0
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
            ultimateTitle = ultTitle,
            ultimateWaveProgress = ultWaveProgress,
            cameraZoom = camZoom,
            cameraFocusX = camFocusX,
            screenShake = shake,
            elapsedMatchTime = elapsed,
            items = items,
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

    private fun applyBurnDot(
        f: FighterState,
        dt: Float,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>
    ): FighterState {
        if (f.burnTimer <= 0f || f.hp <= 0f) return f
        val nextBurn = max(0f, f.burnTimer - dt)
        val acc = f.burnTickAcc + dt
        if (Random.nextFloat() < 0.35f) {
            particles.add(
                Particle(f.x + (Random.nextFloat() - 0.5f) * 34f, f.y + 32f + Random.nextFloat() * 45f, 0f, 80f, RakaFlame, 5.5f, 0.4f, 0.4f)
            )
        }
        return if (acc >= 0.5f) {
            val nextHp = (f.hp - 2.5f).coerceAtLeast(0f)
            texts.add(FloatingText(nextId++, "🔥 -2", f.x, f.y + 92f, RakaFlame, 0.85f, 0.5f, 0.5f))
            f.copy(hp = nextHp, burnTimer = nextBurn, burnTickAcc = acc - 0.5f)
        } else {
            f.copy(burnTimer = nextBurn, burnTickAcc = acc)
        }
    }

    private fun canTriggerUltimate(f: FighterState): Boolean {
        return f.energy >= 100f && f.stunTimer <= 0f && f.hitstunTimer <= 0f && f.action != FighterAction.FALL && f.action != FighterAction.ULTIMATE
    }

    private data class UltResult(val caster: FighterState, val target: FighterState, val overlayDuration: Float, val title: String)

    private fun triggerUltimate(
        caster: FighterState,
        target: FighterState,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>,
        cracks: MutableList<GroundCrack>,
        bolts: MutableList<LightningBolt>
    ): UltResult {
        val def = GameData.getCharacter(caster.characterId)
        val isEza = caster.characterId == CharacterId.EZA
        sfx?.playUltimate(isEza)

        val overlayDur = if (isEza) 1.55f else 1.2f
        var newCaster = caster.copy(
            energy = 0f,
            action = FighterAction.ULTIMATE,
            actionTimer = 0f,
            actionDuration = 0.72f,
            attackHitApplied = true,
            vx = 0f,
            ultCutsceneTimer = overlayDur
        )
        var newTarget = target

        slashes.add(
            SlashEffect(
                x = if (isEza) target.x else (caster.x + target.x) * 0.5f,
                y = target.y + 70f,
                facing = caster.facing,
                color = caster.auraColor,
                isKick = false,
                isUltimate = true,
                life = 0.85f,
                maxLife = 0.85f
            )
        )

        when (caster.characterId) {
            CharacterId.EZA -> {
                // BERLUTUT!: 35 dmg, ground crack, stun 2s, Eza gets 2x damage buff!
                val dmg = 35f
                newTarget = applyDamage(newTarget, dmg, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "BERLUTUT! -35")
                newTarget = newTarget.copy(
                    stunTimer = 2.0f,
                    hitstunTimer = 0.4f,
                    action = FighterAction.STUN,
                    isBlocking = false,
                    isKneeling = true,
                    vx = 0f
                )
                newCaster = newCaster.copy(ezaBuffTimer = 2.4f, totalDamageDealt = newCaster.totalDamageDealt + 35)
                cracks.add(GroundCrack(newTarget.x, 3.5f, 3.5f, EzaMagentaRift))
                spawnBurst(particles, newTarget.x, 30f, EzaPurpleBright, 42)
                return UltResult(newCaster, newTarget, overlayDur, "BERLUTUT!")
            }
            CharacterId.RAKA -> {
                // NAGA MEMBARA: 25 dmg + burn 3s!
                val dmg = 25f
                newTarget = applyDamage(newTarget, dmg, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "🔥 -25")
                newTarget = newTarget.copy(burnTimer = 3.0f, burnTickAcc = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + 25)
                spawnBurst(particles, newTarget.x, newTarget.y + 50f, RakaFlame, 38)
                return UltResult(newCaster, newTarget, overlayDur, "NAGA MEMBARA")
            }
            CharacterId.SINTA -> {
                // OMBAK PHOENIX: 25 dmg + huge push to edge!
                val pushDir = if (newTarget.x >= caster.x) 1 else -1
                newTarget = applyDamage(newTarget, 25f, pushDir, true, particles, texts, "OMBAK -25")
                newTarget = newTarget.copy(vx = pushDir * 680f, vy = 260f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + 25)
                spawnBurst(particles, newTarget.x, newTarget.y + 45f, SintaCyan, 38)
                return UltResult(newCaster, newTarget, overlayDur, "OMBAK PHOENIX")
            }
            CharacterId.BIMO -> {
                // HUTAN HIDUP: 25 dmg + root 2.5s (cannot walk!)
                newTarget = applyDamage(newTarget, 25f, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "TERIKAT -25")
                newTarget = newTarget.copy(rootTimer = 2.5f, vx = 0f)
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + 25)
                cracks.add(GroundCrack(newTarget.x, 2.5f, 2.5f, BimoGreen))
                spawnBurst(particles, newTarget.x, 20f, BimoGreen, 34)
                return UltResult(newCaster, newTarget, overlayDur, "HUTAN HIDUP")
            }
            CharacterId.DEWI -> {
                // HUJAN PETIR: 5 lightning bolts (5 dmg each = 25 total!)
                pendingLightningStrikes = 4
                pendingLightningTimer = 0.22f
                pendingLightningCasterSlot = caster.slot
                bolts.add(LightningBolt(newTarget.x, 0.30f, 0.30f, Random.nextInt()))
                newTarget = applyDamage(newTarget, 5f, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "⚡ -5")
                newCaster = newCaster.copy(totalDamageDealt = newCaster.totalDamageDealt + 5)
                spawnBurst(particles, newTarget.x, newTarget.y + 50f, DewiYellow, 20)
                return UltResult(newCaster, newTarget, overlayDur, "HUJAN PETIR")
            }
            else -> {
                // Monster / Boss ultimate
                newTarget = applyDamage(newTarget, 20f, if (newTarget.x >= caster.x) 1 else -1, true, particles, texts, "-20!")
                if (caster.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS) {
                    newTarget = newTarget.copy(burnTimer = 2.0f)
                }
                cracks.add(GroundCrack(newTarget.x, 2.0f, 2.0f, BossCrimson))
                spawnBurst(particles, newTarget.x, 40f, caster.auraColor, 34)
                return UltResult(newCaster, newTarget, overlayDur, def.ultimateName)
            }
        }
    }

    private fun applyPassiveTimersAndGravity(f: FighterState, dt: Float): FighterState {
        val nf = f.copy(
            attackCooldown = max(0f, f.attackCooldown - dt),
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
        var x = nf.x + nf.vx * dt
        if (y > 0f || vy > 0f) {
            vy -= gravity * dt
            y += vy * dt
            if (y <= 0f) { y = 0f; vy = 0f }
        }
        x = x.coerceIn(worldMinX, worldMaxX)
        return nf.copy(x = x, y = y, vy = vy, vx = nf.vx * (1f - (dt * 7f).coerceAtMost(0.9f)))
    }

    private fun updateFighter(
        fighter: FighterState,
        input: BattleInput,
        dt: Float,
        particles: MutableList<Particle>
    ): FighterState {
        val def = GameData.getCharacter(fighter.characterId)
        var f = fighter.copy(
            attackCooldown = max(0f, fighter.attackCooldown - dt),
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

        val newGhosts = if (f.dashTimer > 0f) (listOf(f.x to f.y) + f.ghostPositions).take(5) else f.ghostPositions.dropLast(1)
        f = f.copy(ghostPositions = newGhosts)

        // Bimo passive heal: +1 HP/s
        if (def.healPerSec > 0f && f.hp > 0f && f.hp < f.maxHp && f.hitstunTimer <= 0f && f.stunTimer <= 0f) {
            val acc = f.healAccumulator + def.healPerSec * dt
            if (acc >= 1f) {
                val gain = acc.toInt()
                f = f.copy(hp = (f.hp + gain).coerceAtMost(f.maxHp), healAccumulator = acc - gain)
                particles.add(Particle(f.x + (Random.nextFloat() - 0.5f) * 32f, f.y + 40f, 0f, 60f, Color(0xFF56FF8E), 5f, 0.55f, 0.55f))
            } else {
                f = f.copy(healAccumulator = acc)
            }
        }

        // Stun (BERLUTUT!)
        if (f.stunTimer > 0f) {
            return applyGravityOnly(f.copy(action = FighterAction.STUN, isBlocking = false, isKneeling = true, vx = 0f), dt)
        } else if (f.isKneeling) {
            f = f.copy(isKneeling = false)
        }

        if (f.hitstunTimer > 0f) {
            return applyPhysicsAndGravity(f.copy(action = FighterAction.HIT, isBlocking = false), dt)
        }

        val isAttacking = f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || f.action == FighterAction.ULTIMATE
        if (isAttacking) {
            val nextTimer = f.actionTimer + dt
            if (nextTimer >= f.actionDuration) {
                f = f.copy(action = FighterAction.IDLE, actionTimer = 0f, actionDuration = 0f, attackHitApplied = false)
            } else {
                return applyPhysicsAndGravity(f.copy(actionTimer = nextTimer, vx = f.vx * (1f - (dt * 9f).coerceAtMost(0.9f))), dt)
            }
        }

        if (f.dashTimer > 0f) {
            return applyPhysicsAndGravity(f.copy(action = FighterAction.DASH), dt)
        }

        val rooted = f.rootTimer > 0f

        if (!rooted && input.dashDir != 0 && f.dashCooldown <= 0f && !input.blockHeld) {
            sfx?.playDash()
            spawnBurst(particles, f.x, f.y + 30f, f.auraColor, 8)
            return applyPhysicsAndGravity(
                f.copy(vx = input.dashDir * dashSpeed, dashTimer = dashDuration, dashCooldown = dashCooldownTime, action = FighterAction.DASH, isBlocking = false, isCrouching = false),
                dt
            )
        }

        if (input.punchPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            return applyPhysicsAndGravity(
                f.copy(action = FighterAction.PUNCH, actionTimer = 0f, actionDuration = punchDuration, attackHitApplied = false, attackCooldown = punchCooldown, vx = if (rooted) 0f else f.facing * 55f, isBlocking = false, isCrouching = false),
                dt
            )
        }
        if (input.kickPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            return applyPhysicsAndGravity(
                f.copy(action = FighterAction.KICK, actionTimer = 0f, actionDuration = kickDuration, attackHitApplied = false, attackCooldown = kickCooldown, vx = if (rooted) 0f else f.facing * 85f, isBlocking = false, isCrouching = false),
                dt
            )
        }

        val blocking = input.blockHeld || input.crouchHeld
        if (blocking && f.y <= 1f) {
            return applyPhysicsAndGravity(
                f.copy(isBlocking = true, isCrouching = input.crouchHeld, action = if (input.crouchHeld) FighterAction.CROUCH else FighterAction.BLOCK, vx = 0f),
                dt
            )
        } else {
            f = f.copy(isBlocking = false, isCrouching = false)
        }

        val boost = if (f.speedBoostTimer > 0f) 1.45f else 1.0f
        val moveSpeed = if (rooted) 0f else baseSpeed * def.speedMultiplier * boost
        val vx = input.moveX * moveSpeed
        var vy = f.vy
        if (!rooted && input.jumpPressed && f.y <= 1f) {
            vy = baseJumpVy * def.jumpMultiplier
            spawnBurst(particles, f.x, 4f, Color.White.copy(alpha = 0.6f), 6)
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
        var y = f.y
        var vy = f.vy
        if (y > 0f || vy > 0f) {
            vy -= gravity * dt
            y += vy * dt
            if (y <= 0f) { y = 0f; vy = 0f }
        }
        return f.copy(y = y, vy = vy)
    }

    private fun applyPhysicsAndGravity(f: FighterState, dt: Float): FighterState {
        val x = (f.x + f.vx * dt).coerceIn(worldMinX, worldMaxX)
        var y = f.y
        var vy = f.vy
        if (y > 0f || vy > 0f) {
            vy -= gravity * dt
            y += vy * dt
            if (y <= 0f) { y = 0f; vy = 0f }
        }
        return f.copy(x = x, y = y, vy = vy)
    }

    private data class HitResolution(val attacker: FighterState, val defender: FighterState, val shake: Float)

    private fun resolveAttackHit(
        attacker: FighterState,
        defender: FighterState,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>,
        desks: MutableList<CanteenDesk>,
        minions: MutableList<MinionEntity>
    ): HitResolution {
        if (attacker.attackHitApplied) return HitResolution(attacker, defender, 0f)
        if (attacker.action != FighterAction.PUNCH && attacker.action != FighterAction.KICK) return HitResolution(attacker, defender, 0f)
        val activeStart = if (attacker.action == FighterAction.PUNCH) 0.06f else 0.11f
        if (attacker.actionTimer < activeStart) return HitResolution(attacker, defender, 0f)

        val isKick = attacker.action == FighterAction.KICK
        val range = if (isKick) kickRange else punchRange

        slashes.add(
            SlashEffect(
                x = attacker.x + attacker.facing * (if (isKick) 74f else 56f),
                y = attacker.y + (if (isKick) 54f else 74f),
                facing = attacker.facing,
                color = if (attacker.bossPhase == 3) RakaFlame else attacker.auraColor,
                isKick = isKick,
                isUltimate = false,
                life = if (isKick) 0.24f else 0.18f,
                maxLife = if (isKick) 0.24f else 0.18f
            )
        )

        // Desks
        for (i in desks.indices) {
            val d = desks[i]
            if (!d.broken) {
                val dx = (d.x - attacker.x) * attacker.facing
                if (dx > -10f && dx <= range + 25f && attacker.y < 85f) {
                    val newHp = d.hp - 1
                    desks[i] = d.copy(hp = newHp, broken = newHp <= 0)
                    spawnBurst(particles, d.x, 30f, Color(0xFFB07A48), if (newHp <= 0) 16 else 7, isDebris = true)
                    if (newHp <= 0) texts.add(FloatingText(nextId++, "HANCUR!", d.x, 65f, GoldCoin, 0.9f, 0.7f, 0.7f))
                }
            }
        }

        // Hit summoned Kecoa minions if player attacks!
        var hitMinion = false
        if (attacker.slot == 0 && minions.isNotEmpty()) {
            val mIter = minions.listIterator()
            while (mIter.hasNext()) {
                val m = mIter.next()
                val dx = (m.x - attacker.x) * attacker.facing
                if (dx >= -18f && dx <= range && abs(m.y - attacker.y) <= 95f) {
                    val newHp = m.hp - (if (isKick) 15f else 10f)
                    hitMinion = true
                    spawnBurst(particles, m.x, m.y + 20f, Color(0xFFB08968), 8)
                    if (newHp <= 0f) {
                        texts.add(FloatingText(nextId++, "KECOA KO!", m.x, m.y + 52f, GoldCoin, 0.95f, 0.7f, 0.7f))
                        mIter.remove()
                    } else {
                        mIter.set(m.copy(hp = newHp, hitFlashTimer = 0.14f, x = (m.x + attacker.facing * 45f).coerceIn(worldMinX, worldMaxX)))
                    }
                }
            }
        }

        val dx = (defender.x - attacker.x) * attacker.facing
        val dy = abs(defender.y - attacker.y)
        val hit = dx >= -18f && dx <= range && dy <= 105f

        var newAttacker = attacker.copy(attackHitApplied = true)
        var newDefender = defender
        var shake = if (hitMinion) 4f else 0f

        if (hit) {
            val atkDef = GameData.getCharacter(attacker.characterId)
            val baseDmg = if (isKick) kickDamage else punchDamage
            val newCombo = newAttacker.comboCount + 1
            val comboBonus = if (newCombo >= 5) 1.0f + ((newCombo - 4) * 0.12f).coerceAtMost(0.8f) else 1.0f
            // Eza deals 2x damage while target is stunned by BERLUTUT!
            val ezaBonus = if (attacker.characterId == CharacterId.EZA && (defender.stunTimer > 0f || attacker.ezaBuffTimer > 0f)) 2.0f else 1.0f
            val bossPhase3Bonus = if (attacker.bossPhase == 3) 1.3f else 1.0f
            var dmg = baseDmg * atkDef.damageMultiplier * comboBonus * ezaBonus * bossPhase3Bonus

            val blocked = newDefender.isBlocking
            if (blocked) {
                dmg *= GameData.getCharacter(newDefender.characterId).blockDamageFactor
                sfx?.playBlock()
                spawnBurst(particles, newDefender.x - attacker.facing * 20f, newDefender.y + 62f, SintaCyan, 10)
            } else {
                if (isKick) sfx?.playKick() else sfx?.playPunch()
                spawnBurst(particles, newDefender.x, newDefender.y + 62f, if (attacker.bossPhase == 3) RakaFlame else attacker.auraColor, if (isKick) 16 else 10)
            }

            val finalDmg = dmg.coerceAtLeast(1f)
            val label = when {
                blocked -> "BLOK -${finalDmg.toInt()}"
                ezaBonus > 1f -> "2x -${finalDmg.toInt()}!"
                newCombo >= 5 -> "-${finalDmg.toInt()}!"
                else -> "-${finalDmg.toInt()}"
            }
            newDefender = applyDamage(newDefender, finalDmg, attacker.facing, isKick, particles, texts, label, blocked = blocked)

            // Kepala Sekolah Iblis Fase 3: every hit inflicts fire burn!
            if (!blocked && attacker.bossPhase == 3) {
                newDefender = newDefender.copy(burnTimer = max(newDefender.burnTimer, 2.0f))
            }

            newAttacker = newAttacker.copy(
                energy = (newAttacker.energy + 10f).coerceAtMost(100f),
                comboCount = newCombo,
                maxCombo = max(newAttacker.maxCombo, newCombo),
                totalDamageDealt = newAttacker.totalDamageDealt + finalDmg.toInt()
            )
            shake = if (isKick) 10f else 5f
        } else if (isKick && !hitMinion) {
            sfx?.playDash()
        }
        return HitResolution(newAttacker, newDefender, shake)
    }

    private fun applyDamage(
        defender: FighterState,
        dmg: Float,
        knockDir: Int,
        isHeavy: Boolean,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>,
        label: String,
        blocked: Boolean = false
    ): FighterState {
        val nextHp = (defender.hp - dmg).coerceAtLeast(0f)
        val hpRatio = (nextHp / defender.maxHp).coerceIn(0f, 1f)
        val kbMultiplier = 1f + (1f - hpRatio) * 1.15f
        val kbVx = if (defender.rootTimer > 0f) 0f else if (blocked) knockDir * 90f else if (isHeavy) knockDir * 330f * kbMultiplier else knockDir * 135f * kbMultiplier
        val kbVy = if (!blocked && isHeavy && defender.rootTimer <= 0f) 225f else defender.vy
        val hitstun = if (blocked) 0.10f else 0.20f

        texts.add(
            FloatingText(
                id = nextId++,
                text = label,
                x = defender.x + (Random.nextFloat() - 0.5f) * 20f,
                y = defender.y + 115f,
                color = if (blocked) SintaCyan else if (isHeavy) GoldCoin else HpRed,
                scale = if (isHeavy) 1.25f else 1.0f,
                life = 0.72f,
                maxLife = 0.72f
            )
        )
        if (!blocked) spawnBurst(particles, defender.x, defender.y + 56f, Color.White, 5)
        return defender.copy(
            hp = nextHp,
            energy = (defender.energy + 5f).coerceAtMost(100f),
            vx = kbVx,
            vy = kbVy,
            hitstunTimer = max(defender.hitstunTimer, hitstun),
            hitFlashTimer = 0.14f,
            comboCount = if (!blocked) 0 else defender.comboCount
        )
    }

    private fun applyItemEffect(
        item: ArenaItem,
        picker: FighterState,
        opponent: FighterState,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>,
        projectilesToAdd: MutableList<ArenaItem>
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
                projectilesToAdd.add(ArenaItem(id = nextId++, type = ItemType.BUKU_TEBAL, x = picker.x + dir * 32f, y = picker.y + 45f, isProjectile = true, vx = dir * 680f, ownerSlot = picker.slot))
                texts.add(FloatingText(nextId++, "LEMPAR BUKU!", picker.x, picker.y + 120f, Color(0xFFFF8855), 1.1f))
                picker
            }
        }
    }

    private data class AiResult(val input: BattleInput, val updatedBot: FighterState)

    private fun updateBotOrMonsterAi(
        dt: Float,
        bot: FighterState,
        player: FighterState,
        items: List<ArenaItem>,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>
    ): AiResult {
        var newBot = bot

        // Kuntilanak laugh -> teleport behind player!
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
                texts.add(FloatingText(nextId++, "HIHIHI...", bot.x, bot.y + 135f, Color(0xFFE0FBFC), 1.25f, 0.8f, 0.8f))
                return AiResult(BattleInput(), newBot)
            }
        }

        // Pocong continuously hops!
        if (bot.characterId == CharacterId.POCONG_KANTIN && bot.y <= 1f && bot.hitstunTimer <= 0f && bot.stunTimer <= 0f) {
            val dir = if (player.x >= bot.x) 1f else -1f
            botInput = BattleInput(moveX = dir, jumpPressed = true, kickPressed = abs(player.x - bot.x) < 130f)
            return AiResult(botInput, newBot)
        }

        botThinkTimer -= dt
        if (botThinkTimer > 0f) {
            return AiResult(botInput.copy(punchPressed = false, kickPressed = false, jumpPressed = false, ultimatePressed = false, dashDir = 0), newBot)
        }
        botThinkTimer = when (bot.characterId) {
            CharacterId.TIKUS_GOT -> 0.32f
            CharacterId.KECOA_RAKSASA -> 0.38f
            CharacterId.GOLEM_BATU -> 0.72f
            else -> difficulty.thinkInterval
        }

        if (bot.energy >= 100f) {
            botInput = BattleInput(ultimatePressed = true)
            return AiResult(botInput, newBot)
        }

        val dist = abs(player.x - bot.x)
        val dirToPlayer = if (player.x >= bot.x) 1f else -1f
        val hpRatio = bot.hp / bot.maxHp

        // Tikus Got retreats when HP low!
        if (bot.characterId == CharacterId.TIKUS_GOT && hpRatio < 0.35f && dist < 240f) {
            botInput = BattleInput(moveX = -dirToPlayer, jumpPressed = Random.nextFloat() < 0.35f)
            return AiResult(botInput, newBot)
        }

        // Kecoa loves jumping!
        if (bot.characterId == CharacterId.KECOA_RAKSASA) {
            botInput = BattleInput(
                moveX = dirToPlayer,
                jumpPressed = Random.nextFloat() < 0.55f,
                punchPressed = dist < 115f
            )
            return AiResult(botInput, newBot)
        }

        val blockOdds = if (hpRatio < 0.35f) difficulty.blockChance + 0.22f else difficulty.blockChance
        val roll = Random.nextFloat()

        val nearbyItem = if (!bot.characterId.isMonster) items.firstOrNull { !it.isProjectile && abs(it.x - bot.x) < 180f } else null
        if (nearbyItem != null && dist > 160f && hpRatio < 0.7f) {
            botInput = BattleInput(moveX = if (nearbyItem.x >= bot.x) 1f else -1f)
            return AiResult(botInput, newBot)
        }

        botInput = when {
            dist > 152f -> BattleInput(moveX = dirToPlayer, jumpPressed = roll < 0.22f)
            player.action == FighterAction.PUNCH || player.action == FighterAction.KICK -> {
                if (roll < blockOdds + 0.16f) BattleInput(blockHeld = true) else BattleInput(moveX = -dirToPlayer * 0.5f)
            }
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
        dt: Float,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>,
        cracks: MutableList<GroundCrack>,
        bolts: MutableList<LightningBolt>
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
        while (sIter.hasNext()) {
            val s = sIter.next()
            val life = s.life - dt
            if (life <= 0f) sIter.remove() else sIter.set(s.copy(life = life))
        }
        val tIter = texts.listIterator()
        while (tIter.hasNext()) {
            val t = tIter.next()
            val life = t.life - dt
            if (life <= 0f) tIter.remove() else tIter.set(t.copy(y = t.y + 42f * dt, life = life))
        }
        val cIter = cracks.listIterator()
        while (cIter.hasNext()) {
            val c = cIter.next()
            val life = c.life - dt
            if (life <= 0f) cIter.remove() else cIter.set(c.copy(life = life))
        }
        val bIter = bolts.listIterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            val life = b.life - dt
            if (life <= 0f) bIter.remove() else bIter.set(b.copy(life = life))
        }
    }

    private fun spawnBurst(
        particles: MutableList<Particle>,
        x: Float, y: Float, color: Color, count: Int, isDebris: Boolean = false
    ) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.28318f
            val speed = if (isDebris) Random.nextFloat() * 260f + 90f else Random.nextFloat() * 240f + 60f
            particles.add(
                Particle(
                    x = x, y = y,
                    vx = cos(angle) * speed,
                    vy = if (isDebris) Random.nextFloat() * 280f + 160f else sin(angle) * speed,
                    color = color,
                    size = if (isDebris) Random.nextFloat() * 8f + 5f else Random.nextFloat() * 6f + 3f,
                    life = if (isDebris) 0.7f else 0.38f + Random.nextFloat() * 0.18f,
                    maxLife = if (isDebris) 0.7f else 0.56f,
                    isDebris = isDebris
                )
            )
        }
    }
}
