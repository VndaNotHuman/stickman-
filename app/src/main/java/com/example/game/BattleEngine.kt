package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.SintaCyan
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class BattleEngine(
    private val mode: GameMode,
    private val arenaId: ArenaId,
    private val difficulty: BotDifficulty,
    private val p1CharId: CharacterId,
    private val p1SkinId: String,
    private val p2CharId: CharacterId,
    private val p2SkinId: String,
    private val sfx: SoundEffectsManager? = null
) {
    private val worldMinX = 72f
    private val worldMaxX = 928f
    private val baseSpeed = 290f
    private val gravity = 1620f
    private val baseJumpVy = 670f
    private val dashSpeed = 760f
    private val dashDuration = 0.16f
    private val dashCooldownTime = 1.0f
    private val punchDuration = 0.26f
    private val punchCooldown = 0.30f
    private val punchRange = 108f
    private val punchDamage = 5f
    private val kickDuration = 0.38f
    private val kickCooldown = 0.60f
    private val kickRange = 142f
    private val kickDamage = 10f
    private val itemSpawnInterval = 8.0f

    private var nextId = 1
    private var itemSpawnTimer = 4.5f
    private var botThinkTimer = 0.35f
    private var botInput = BattleInput()

    private var snapshot: BattleSnapshot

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
            totalDamageDealt = totalDmg
        )
    }

    private fun createInitialDesks(): List<CanteenDesk> {
        return if (GameData.getArena(arenaId).hasDestructibleDesks) {
            listOf(
                CanteenDesk(id = 1, x = 260f, hp = 2, broken = false),
                CanteenDesk(id = 2, x = 500f, hp = 2, broken = false),
                CanteenDesk(id = 3, x = 740f, hp = 2, broken = false)
            )
        } else {
            emptyList()
        }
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
            arenaId = arenaId,
            difficulty = difficulty,
            p1 = p1,
            p2 = p2,
            roundNumber = roundNumber,
            roundTimer = 60f,
            roundPhase = RoundPhase.INTRO,
            phaseTimer = 1.4f,
            bannerText = "RONDE $roundNumber",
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
        var ultCasterSlot = snapshot.ultimateCasterSlot
        var ultTitle = snapshot.ultimateTitle
        var ultIsEza = snapshot.ultimateIsEza
        var shake = max(0f, snapshot.screenShake - dt * 28f)
        var elapsed = snapshot.elapsedMatchTime
        val items = snapshot.items.toMutableList()
        val particles = snapshot.particles.toMutableList()
        val slashes = snapshot.slashes.toMutableList()
        val texts = snapshot.floatingTexts.toMutableList()
        val desks = snapshot.desks.toMutableList()

        // Update particles, slashes, floating texts regardless of round phase for juicy KO fadeout
        updateFx(dt, particles, slashes, texts)

        if (phase == RoundPhase.INTRO) {
            phaseTimer -= dt
            bannerText = if (phaseTimer > 0.45f) "RONDE ${snapshot.roundNumber}" else "MULAI!"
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
                floatingTexts = texts
            )
            return snapshot
        }

        if (phase == RoundPhase.ROUND_END) {
            phaseTimer -= dt
            // Gravity still settles fallen fighter
            p1 = applyPassiveTimersAndGravity(p1, dt)
            p2 = applyPassiveTimersAndGravity(p2, dt)
            if (phaseTimer <= 0f) {
                if (p1.roundWins >= 2 || p2.roundWins >= 2) {
                    phase = RoundPhase.MATCH_END
                    bannerText = if (p1.roundWins >= 2) "MENANG!" else "KALAH"
                } else {
                    itemSpawnTimer = 4.5f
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
                p1 = p1,
                p2 = p2,
                roundPhase = phase,
                phaseTimer = phaseTimer,
                bannerText = bannerText,
                ultimateOverlayTimer = ultOverlayTimer,
                screenShake = shake,
                particles = particles,
                slashes = slashes,
                floatingTexts = texts
            )
            return snapshot
        }

        // === FIGHT PHASE (60Hz step order matching logika_543099e4.txt) ===
        elapsed += dt
        roundTimer = max(0f, roundTimer - dt)

        // 1. Read joystick & buttons + 4. Bot decides action
        val p2Input = if (mode == GameMode.TWO_PLAYER) {
            rawP2Input ?: BattleInput()
        } else {
            updateBotAi(dt, p2, p1, items)
        }

        // Check facing: always auto-face opponent unless attacking or kneeling
        if (p1.action != FighterAction.PUNCH && p1.action != FighterAction.KICK && p1.action != FighterAction.ULTIMATE && p1.stunTimer <= 0f) {
            p1 = p1.copy(facing = if (p2.x >= p1.x) 1 else -1)
        }
        if (p2.action != FighterAction.PUNCH && p2.action != FighterAction.KICK && p2.action != FighterAction.ULTIMATE && p2.stunTimer <= 0f) {
            p2 = p2.copy(facing = if (p1.x >= p2.x) 1 else -1)
        }

        // 2 & 3. Move players + gravity
        p1 = updateFighter(p1, rawP1Input, dt, particles)
        p2 = updateFighter(p2, p2Input, dt, particles)

        // Prevent exact overlap when standing close on ground
        val distX = p2.x - p1.x
        val minSpacing = 44f
        if (abs(distX) < minSpacing && abs(p1.y - p2.y) < 55f) {
            val push = (minSpacing - abs(distX)) * 0.5f
            val dir = if (distX >= 0f) 1f else -1f
            p1 = p1.copy(x = (p1.x - dir * push).coerceIn(worldMinX, worldMaxX))
            p2 = p2.copy(x = (p2.x + dir * push).coerceIn(worldMinX, worldMaxX))
        }

        // Check Ultimate triggers (when energy >= 100)
        if (rawP1Input.ultimatePressed && canTriggerUltimate(p1)) {
            val res = triggerUltimate(p1, p2, particles, slashes, texts)
            p1 = res.caster
            p2 = res.target
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = 0
            ultTitle = res.title
            ultIsEza = res.isEza
            shake = if (res.isEza) 18f else 13f
            if (res.isEza) bannerText = "BERLUTUT!"
        } else if (p2Input.ultimatePressed && canTriggerUltimate(p2)) {
            val res = triggerUltimate(p2, p1, particles, slashes, texts)
            p2 = res.caster
            p1 = res.target
            ultOverlayTimer = res.overlayDuration
            ultCasterSlot = 1
            ultTitle = res.title
            ultIsEza = res.isEza
            shake = if (res.isEza) 18f else 13f
            if (res.isEza) bannerText = "BERLUTUT!"
        }

        // 5 & 6. Hitbox detection, HP damage, energy gain, combo
        val p1Hit = resolveAttackHit(p1, p2, particles, slashes, texts, desks)
        p1 = p1Hit.attacker
        p2 = p1Hit.defender
        shake = max(shake, p1Hit.shake)

        val p2Hit = resolveAttackHit(p2, p1, particles, slashes, texts, desks)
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

        // Update items & pickups & Buku Tebal projectiles
        val itemIter = items.listIterator()
        val projectilesToAdd = mutableListOf<ArenaItem>()
        while (itemIter.hasNext()) {
            var item = itemIter.next()
            item = item.copy(bobPhase = item.bobPhase + dt * 4f)
            if (item.isProjectile) {
                val nextX = item.x + item.vx * dt
                item = item.copy(x = nextX)
                val target = if (item.ownerSlot == 0) p2 else p1
                if (abs(nextX - target.x) < 42f && target.y < 95f) {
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
                val p1Touches = abs(item.x - p1.x) < 48f && p1.y < 70f
                val p2Touches = abs(item.x - p2.x) < 48f && p2.y < 70f
                if (p1Touches || p2Touches) {
                    val pickerIsP1 = if (p1Touches && p2Touches) abs(item.x - p1.x) <= abs(item.x - p2.x) else p1Touches
                    if (pickerIsP1) {
                        val picked = applyItemEffect(item, p1, p2, particles, texts, projectilesToAdd)
                        p1 = picked
                    } else {
                        val picked = applyItemEffect(item, p2, p1, particles, texts, projectilesToAdd)
                        p2 = picked
                    }
                    sfx?.playItem()
                    itemIter.remove()
                } else {
                    itemIter.set(item)
                }
            }
        }
        items.addAll(projectilesToAdd)

        // Reset combo if opponent hitstun/stun expired
        if (p2.hitstunTimer <= 0f && p2.stunTimer <= 0f && p1.comboCount > 0) {
            p1 = p1.copy(comboCount = 0)
        }
        if (p1.hitstunTimer <= 0f && p1.stunTimer <= 0f && p2.comboCount > 0) {
            p2 = p2.copy(comboCount = 0)
        }

        // Clear BERLUTUT banner once overlay finishes
        if (ultOverlayTimer <= 0f && bannerText == "BERLUTUT!") {
            bannerText = ""
        }

        // Check KO or Timeout
        val p1Ko = p1.hp <= 0f
        val p2Ko = p2.hp <= 0f
        val timeUp = roundTimer <= 0f
        if (p1Ko || p2Ko || timeUp) {
            sfx?.playKo()
            shake = 18f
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
            phaseTimer = 1.65f
        }

        snapshot = snapshot.copy(
            p1 = p1,
            p2 = p2,
            roundTimer = roundTimer,
            roundPhase = phase,
            phaseTimer = phaseTimer,
            bannerText = bannerText,
            ultimateOverlayTimer = ultOverlayTimer,
            ultimateCasterSlot = ultCasterSlot,
            ultimateTitle = ultTitle,
            ultimateIsEza = ultIsEza,
            screenShake = shake,
            elapsedMatchTime = elapsed,
            items = items,
            particles = particles,
            slashes = slashes,
            floatingTexts = texts,
            desks = desks
        )
        return snapshot
    }

    private fun canTriggerUltimate(f: FighterState): Boolean {
        return f.energy >= 100f && f.stunTimer <= 0f && f.hitstunTimer <= 0f && f.action != FighterAction.FALL && f.action != FighterAction.ULTIMATE
    }

    private data class UltResult(
        val caster: FighterState,
        val target: FighterState,
        val overlayDuration: Float,
        val title: String,
        val isEza: Boolean
    )

    private fun triggerUltimate(
        caster: FighterState,
        target: FighterState,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>
    ): UltResult {
        val def = GameData.getCharacter(caster.characterId)
        val isEza = caster.characterId == CharacterId.EZA
        sfx?.playUltimate(isEza)

        var newCaster = caster.copy(
            energy = 0f,
            action = FighterAction.ULTIMATE,
            actionTimer = 0f,
            actionDuration = if (isEza) 0.85f else 0.65f,
            attackHitApplied = true,
            vx = 0f,
            ultCutsceneTimer = if (isEza) 1.35f else 0.85f
        )
        var newTarget = target

        slashes.add(
            SlashEffect(
                x = if (isEza) target.x else (caster.x + target.x) * 0.5f,
                y = target.y + 65f,
                facing = caster.facing,
                color = if (isEza) EzaPurpleBright else caster.auraColor,
                isKick = false,
                isUltimate = true,
                life = 0.7f,
                maxLife = 0.7f
            )
        )
        spawnBurst(particles, target.x, target.y + 50f, if (isEza) EzaMagentaRift else caster.auraColor, 34)

        if (isEza) {
            // Eza Ultimate BERLUTUT: stun 2 detik, layar gelap, roh ungu muncul, musuh berlutut!
            newTarget = newTarget.copy(
                stunTimer = 2.0f,
                hitstunTimer = 0.4f,
                action = FighterAction.STUN,
                isBlocking = false,
                isKneeling = true,
                vx = 0f,
                hitFlashTimer = 0.35f
            )
            texts.add(
                FloatingText(
                    id = nextId++,
                    text = "BERLUTUT! STUN 2s",
                    x = target.x,
                    y = target.y + 135f,
                    color = EzaPurpleBright,
                    scale = 1.4f,
                    life = 1.4f,
                    maxLife = 1.4f
                )
            )
            return UltResult(newCaster, newTarget, 1.35f, "BERLUTUT!", true)
        } else {
            // Other characters: 25 damage, no stun!
            val dmg = 25f
            val blockedFactor = if (newTarget.isBlocking) GameData.getCharacter(newTarget.characterId).blockDamageFactor else 1f
            val finalDmg = (dmg * blockedFactor).coerceAtLeast(1f)
            newTarget = applyDamage(
                newTarget,
                finalDmg,
                if (newTarget.x >= caster.x) 1 else -1,
                true,
                particles,
                texts,
                "-${finalDmg.toInt()}!"
            )
            newCaster = newCaster.copy(
                totalDamageDealt = newCaster.totalDamageDealt + finalDmg.toInt(),
                comboCount = newCaster.comboCount + 1,
                maxCombo = max(newCaster.maxCombo, newCaster.comboCount + 1)
            )
            return UltResult(newCaster, newTarget, 0.85f, def.ultimateName, false)
        }
    }

    private fun applyPassiveTimersAndGravity(f: FighterState, dt: Float): FighterState {
        var nf = f.copy(
            attackCooldown = max(0f, f.attackCooldown - dt),
            dashCooldown = max(0f, f.dashCooldown - dt),
            dashTimer = max(0f, f.dashTimer - dt),
            hitstunTimer = max(0f, f.hitstunTimer - dt),
            stunTimer = max(0f, f.stunTimer - dt),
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
            if (y <= 0f) {
                y = 0f
                vy = 0f
            }
        }
        x = x.coerceIn(worldMinX, worldMaxX)
        nf = nf.copy(x = x, y = y, vy = vy, vx = nf.vx * (1f - (dt * 7f).coerceAtMost(0.9f)))
        return nf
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
            speedBoostTimer = max(0f, fighter.speedBoostTimer - dt),
            hitFlashTimer = max(0f, fighter.hitFlashTimer - dt),
            ultCutsceneTimer = max(0f, fighter.ultCutsceneTimer - dt)
        )

        // Update ghost trail for dash
        val newGhosts = if (f.dashTimer > 0f) {
            (listOf(f.x to f.y) + f.ghostPositions).take(5)
        } else {
            f.ghostPositions.dropLast(1)
        }
        f = f.copy(ghostPositions = newGhosts)

        // Bimo passive heal: +1 HP/s, pauses when in hitstun/stun
        if (def.healPerSec > 0f && f.hp > 0f && f.hp < f.maxHp && f.hitstunTimer <= 0f && f.stunTimer <= 0f) {
            val acc = f.healAccumulator + def.healPerSec * dt
            if (acc >= 1f) {
                val gain = acc.toInt()
                f = f.copy(hp = (f.hp + gain).coerceAtMost(f.maxHp), healAccumulator = acc - gain)
                particles.add(
                    Particle(
                        x = f.x + (Random.nextFloat() - 0.5f) * 32f,
                        y = f.y + 40f,
                        vx = 0f,
                        vy = 60f,
                        color = Color(0xFF56FF8E),
                        size = 5f,
                        life = 0.55f,
                        maxLife = 0.55f
                    )
                )
            } else {
                f = f.copy(healAccumulator = acc)
            }
        }

        // Check stunned (BERLUTUT!)
        if (f.stunTimer > 0f) {
            f = f.copy(
                action = FighterAction.STUN,
                isBlocking = false,
                isKneeling = true,
                vx = 0f
            )
            return applyGravityOnly(f, dt)
        } else if (f.isKneeling) {
            f = f.copy(isKneeling = false)
        }

        // Check hitstun
        if (f.hitstunTimer > 0f) {
            f = f.copy(action = FighterAction.HIT, isBlocking = false)
            return applyPhysicsAndGravity(f, dt)
        }

        // Check locked attack / ultimate animation
        val isAttacking = f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || f.action == FighterAction.ULTIMATE
        if (isAttacking) {
            val nextTimer = f.actionTimer + dt
            if (nextTimer >= f.actionDuration) {
                f = f.copy(action = FighterAction.IDLE, actionTimer = 0f, actionDuration = 0f, attackHitApplied = false)
            } else {
                f = f.copy(actionTimer = nextTimer, vx = f.vx * (1f - (dt * 9f).coerceAtMost(0.9f)))
                return applyPhysicsAndGravity(f, dt)
            }
        }

        // Dash execution
        if (f.dashTimer > 0f) {
            f = f.copy(action = FighterAction.DASH)
            return applyPhysicsAndGravity(f, dt)
        }

        // Start Dash on double swipe
        if (input.dashDir != 0 && f.dashCooldown <= 0f && !input.blockHeld) {
            sfx?.playDash()
            spawnBurst(particles, f.x, f.y + 30f, f.auraColor, 8)
            f = f.copy(
                vx = input.dashDir * dashSpeed,
                dashTimer = dashDuration,
                dashCooldown = dashCooldownTime,
                action = FighterAction.DASH,
                isBlocking = false,
                isCrouching = false
            )
            return applyPhysicsAndGravity(f, dt)
        }

        // Start Attacks
        if (input.punchPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            f = f.copy(
                action = FighterAction.PUNCH,
                actionTimer = 0f,
                actionDuration = punchDuration,
                attackHitApplied = false,
                attackCooldown = punchCooldown,
                vx = f.facing * 55f,
                isBlocking = false,
                isCrouching = false
            )
            return applyPhysicsAndGravity(f, dt)
        }
        if (input.kickPressed && f.attackCooldown <= 0f && !input.blockHeld) {
            f = f.copy(
                action = FighterAction.KICK,
                actionTimer = 0f,
                actionDuration = kickDuration,
                attackHitApplied = false,
                attackCooldown = kickCooldown,
                vx = f.facing * 85f,
                isBlocking = false,
                isCrouching = false
            )
            return applyPhysicsAndGravity(f, dt)
        }

        // Block / Crouch (cannot walk while blocking)
        val blocking = input.blockHeld || input.crouchHeld
        if (blocking && f.y <= 1f) {
            f = f.copy(
                isBlocking = true,
                isCrouching = input.crouchHeld,
                action = if (input.crouchHeld) FighterAction.CROUCH else FighterAction.BLOCK,
                vx = 0f
            )
            return applyPhysicsAndGravity(f, dt)
        } else {
            f = f.copy(isBlocking = false, isCrouching = false)
        }

        // Movement
        val boost = if (f.speedBoostTimer > 0f) 1.45f else 1.0f
        val moveSpeed = baseSpeed * def.speedMultiplier * boost
        val vx = input.moveX * moveSpeed
        var vy = f.vy
        if (input.jumpPressed && f.y <= 1f) {
            vy = baseJumpVy * def.jumpMultiplier
            spawnBurst(particles, f.x, 4f, Color.White.copy(alpha = 0.6f), 6)
        }
        val nextAction = when {
            f.y > 2f || vy > 0f -> FighterAction.JUMP
            abs(input.moveX) > 0.15f -> FighterAction.WALK
            else -> FighterAction.IDLE
        }
        val walkPhase = if (nextAction == FighterAction.WALK) f.walkPhase + dt * 11f * def.speedMultiplier * boost else f.walkPhase + dt * 2.5f

        f = f.copy(vx = vx, vy = vy, action = nextAction, walkPhase = walkPhase)
        return applyPhysicsAndGravity(f, dt)
    }

    private fun applyGravityOnly(f: FighterState, dt: Float): FighterState {
        var y = f.y
        var vy = f.vy
        if (y > 0f || vy > 0f) {
            vy -= gravity * dt
            y += vy * dt
            if (y <= 0f) {
                y = 0f
                vy = 0f
            }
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
            if (y <= 0f) {
                y = 0f
                vy = 0f
            }
        }
        return f.copy(x = x, y = y, vy = vy)
    }

    private data class HitResolution(
        val attacker: FighterState,
        val defender: FighterState,
        val shake: Float
    )

    private fun resolveAttackHit(
        attacker: FighterState,
        defender: FighterState,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>,
        desks: MutableList<CanteenDesk>
    ): HitResolution {
        if (attacker.attackHitApplied) return HitResolution(attacker, defender, 0f)
        if (attacker.action != FighterAction.PUNCH && attacker.action != FighterAction.KICK) {
            return HitResolution(attacker, defender, 0f)
        }
        val activeStart = if (attacker.action == FighterAction.PUNCH) 0.06f else 0.11f
        if (attacker.actionTimer < activeStart) return HitResolution(attacker, defender, 0f)

        val isKick = attacker.action == FighterAction.KICK
        val range = if (isKick) kickRange else punchRange

        // Add slash visual once at swing peak
        slashes.add(
            SlashEffect(
                x = attacker.x + attacker.facing * (if (isKick) 68f else 52f),
                y = attacker.y + (if (isKick) 48f else 66f),
                facing = attacker.facing,
                color = attacker.auraColor,
                isKick = isKick,
                isUltimate = false,
                life = if (isKick) 0.24f else 0.18f,
                maxLife = if (isKick) 0.24f else 0.18f
            )
        )

        // Check destructible canteen desks!
        for (i in desks.indices) {
            val d = desks[i]
            if (!d.broken) {
                val dx = (d.x - attacker.x) * attacker.facing
                if (dx > -10f && dx <= range + 25f && attacker.y < 85f) {
                    val newHp = d.hp - 1
                    desks[i] = d.copy(hp = newHp, broken = newHp <= 0)
                    spawnBurst(particles, d.x, 30f, Color(0xFFB07A48), if (newHp <= 0) 16 else 7, isDebris = true)
                    if (newHp <= 0) {
                        texts.add(FloatingText(nextId++, "HANCUR!", d.x, 65f, GoldCoin, 0.9f, 0.7f, 0.7f))
                    }
                }
            }
        }

        // Check opponent hitbox (only hits if in front and within range & height)
        val dx = (defender.x - attacker.x) * attacker.facing
        val dy = abs(defender.y - attacker.y)
        val hit = dx >= -16f && dx <= range && dy <= 95f

        var newAttacker = attacker.copy(attackHitApplied = true)
        var newDefender = defender
        var shake = 0f

        if (hit) {
            val atkDef = GameData.getCharacter(attacker.characterId)
            val baseDmg = if (isKick) kickDamage else punchDamage
            val newCombo = newAttacker.comboCount + 1
            // Combo 5+ boosts damage!
            val comboBonus = if (newCombo >= 5) 1.0f + ((newCombo - 4) * 0.12f).coerceAtMost(0.8f) else 1.0f
            var dmg = baseDmg * atkDef.damageMultiplier * comboBonus

            val blocked = newDefender.isBlocking
            if (blocked) {
                val defDef = GameData.getCharacter(newDefender.characterId)
                dmg *= defDef.blockDamageFactor
                sfx?.playBlock()
                spawnBurst(particles, newDefender.x - attacker.facing * 20f, newDefender.y + 58f, SintaCyan, 10)
            } else {
                if (isKick) sfx?.playKick() else sfx?.playPunch()
                spawnBurst(particles, newDefender.x, newDefender.y + 58f, attacker.auraColor, if (isKick) 16 else 10)
            }

            val finalDmg = dmg.coerceAtLeast(1f)
            val label = if (blocked) "BLOK -${finalDmg.toInt()}" else if (newCombo >= 5) "-${finalDmg.toInt()}!" else "-${finalDmg.toInt()}"
            newDefender = applyDamage(
                defender = newDefender,
                dmg = finalDmg,
                knockDir = attacker.facing,
                isHeavy = isKick,
                particles = particles,
                texts = texts,
                label = label,
                blocked = blocked
            )

            // Energy gain: hit landed +10, hurt +5
            newAttacker = newAttacker.copy(
                energy = (newAttacker.energy + 10f).coerceAtMost(100f),
                comboCount = newCombo,
                maxCombo = max(newAttacker.maxCombo, newCombo),
                totalDamageDealt = newAttacker.totalDamageDealt + finalDmg.toInt()
            )
            shake = if (isKick) 9f else 4.5f
        } else {
            // Miss sound is subtle whoosh
            if (isKick) sfx?.playDash()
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
        // Lower HP = stronger knockback!
        val kbMultiplier = 1f + (1f - hpRatio) * 1.15f
        val kbVx = if (blocked) {
            knockDir * 90f
        } else if (isHeavy) {
            knockDir * 330f * kbMultiplier
        } else {
            knockDir * 135f * kbMultiplier
        }
        val kbVy = if (!blocked && isHeavy) 230f * (0.9f + (1f - hpRatio) * 0.35f) else defender.vy
        val hitstun = if (blocked) 0.10f else 0.20f

        texts.add(
            FloatingText(
                id = nextId++,
                text = label,
                x = defender.x + (Random.nextFloat() - 0.5f) * 20f,
                y = defender.y + 105f,
                color = if (blocked) SintaCyan else if (isHeavy) GoldCoin else HpRed,
                scale = if (isHeavy) 1.25f else 1.0f,
                life = 0.72f,
                maxLife = 0.72f
            )
        )
        if (!blocked) {
            spawnBurst(particles, defender.x, defender.y + 52f, Color.White, 5)
        }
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
                projectilesToAdd.add(
                    ArenaItem(
                        id = nextId++,
                        type = ItemType.BUKU_TEBAL,
                        x = picker.x + dir * 32f,
                        y = picker.y + 45f,
                        isProjectile = true,
                        vx = dir * 680f,
                        ownerSlot = picker.slot
                    )
                )
                texts.add(FloatingText(nextId++, "LEMPAR BUKU!", picker.x, picker.y + 120f, Color(0xFFFF8855), 1.1f))
                picker
            }
        }
    }

    private fun updateBotAi(
        dt: Float,
        bot: FighterState,
        player: FighterState,
        items: List<ArenaItem>
    ): BattleInput {
        botThinkTimer -= dt
        if (botThinkTimer > 0f) {
            return botInput.copy(punchPressed = false, kickPressed = false, jumpPressed = false, ultimatePressed = false, dashDir = 0)
        }
        botThinkTimer = difficulty.thinkInterval

        // Energy full -> immediately Ultimate!
        if (bot.energy >= 100f) {
            botInput = BattleInput(ultimatePressed = true)
            return botInput
        }

        val dist = abs(player.x - bot.x)
        val dirToPlayer = if (player.x >= bot.x) 1f else -1f
        val hpRatio = bot.hp / bot.maxHp

        // Low HP -> block more often
        val blockOdds = if (hpRatio < 0.35f) difficulty.blockChance + 0.25f else difficulty.blockChance
        val roll = Random.nextFloat()

        // Go grab nearby item if safe
        val nearbyItem = items.firstOrNull { !it.isProjectile && abs(it.x - bot.x) < 180f }
        if (nearbyItem != null && dist > 160f && hpRatio < 0.7f) {
            val dirItem = if (nearbyItem.x >= bot.x) 1f else -1f
            botInput = BattleInput(moveX = dirItem)
            return botInput
        }

        botInput = when {
            dist > 145f -> {
                val jump = roll < 0.22f
                val dash = difficulty == BotDifficulty.HARD && dist > 300f && roll > 0.78f && bot.dashCooldown <= 0f
                BattleInput(
                    moveX = dirToPlayer,
                    jumpPressed = jump,
                    dashDir = if (dash) dirToPlayer.toInt() else 0
                )
            }
            player.action == FighterAction.PUNCH || player.action == FighterAction.KICK -> {
                if (roll < blockOdds + 0.18f) BattleInput(blockHeld = true) else BattleInput(moveX = -dirToPlayer * 0.6f)
            }
            else -> {
                when {
                    roll < blockOdds -> BattleInput(blockHeld = true)
                    roll < blockOdds + 0.42f -> BattleInput(punchPressed = true)
                    roll < blockOdds + 0.76f -> BattleInput(kickPressed = true)
                    else -> BattleInput(moveX = -dirToPlayer * 0.5f, jumpPressed = roll > 0.92f)
                }
            }
        }
        return botInput
    }

    private fun updateFx(
        dt: Float,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>
    ) {
        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            val life = p.life - dt
            if (life <= 0f) {
                pIter.remove()
            } else {
                val vy = if (p.isDebris) p.vy - 980f * dt else p.vy * 0.94f
                val y = (p.y + vy * dt).coerceAtLeast(0f)
                pIter.set(p.copy(x = p.x + p.vx * dt, y = y, vy = vy, life = life))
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
    }

    private fun spawnBurst(
        particles: MutableList<Particle>,
        x: Float,
        y: Float,
        color: Color,
        count: Int,
        isDebris: Boolean = false
    ) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.28318f
            val speed = if (isDebris) Random.nextFloat() * 260f + 90f else Random.nextFloat() * 240f + 60f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = kotlin.math.cos(angle) * speed,
                    vy = if (isDebris) Random.nextFloat() * 280f + 160f else kotlin.math.sin(angle) * speed,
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
