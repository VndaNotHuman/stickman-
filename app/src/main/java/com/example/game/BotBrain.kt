package com.example.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

/**
 * Local offline AI brain for all bot-controlled slots.
 * Uses ZERO stat cheats: same HP (5000), same damage, same energy gain as players.
 * Difficulty only changes reaction speed, block chance, combo length, spacing, baiting, and Ult timing.
 */
class BotBrain(
    private val worldMinX: Float = 76f,
    private val worldMaxX: Float = 924f
) {
    enum class HeroRange { MELEE, MID, RANGED }

    private enum class ComboStep { PUNCH, KICK, SKILL1, SKILL2, SKILL3 }

    private class SlotState {
        var thinkTimer: Float = 0.25f
        var heldInput: BattleInput = BattleInput()
        var skillCooldownTry: Float = 0.7f
        val comboQueue: ArrayDeque<ComboStep> = ArrayDeque()
        var comboTimeout: Float = 0f
        var punishTimer: Float = 0f
        var baitTimer: Float = 0f
        var baitPhase: Int = 1 // +1 step in, -1 step out
        var consecutiveBlocks: Int = 0
        var blockFatigueTimer: Float = 0f
        var blockHoldTimer: Float = 0f
        var prevTargetAction: FighterAction = FighterAction.IDLE
        var prevTargetHitstun: Float = 0f
        var lastX: Float = 0f
        var stuckTimer: Float = 0f
        var didBlockLastHit: Boolean = false
        var lastHitWobble: Float = 0f
        // Diagnostic counters (useful for tests & verification)
        var blocksTriggered: Int = 0
        var punishesTriggered: Int = 0
        var combosStarted: Int = 0
        var smartUltsTriggered: Int = 0
        var baitsTriggered: Int = 0
    }

    private val states = Array(4) { SlotState() }

    fun reset() {
        for (i in 0..3) states[i] = SlotState()
    }

    fun getStats(slot: Int): BotStatsSnapshot {
        val st = states.getOrNull(slot) ?: return BotStatsSnapshot()
        return BotStatsSnapshot(
            blocksTriggered = st.blocksTriggered,
            punishesTriggered = st.punishesTriggered,
            combosStarted = st.combosStarted,
            smartUltsTriggered = st.smartUltsTriggered,
            baitsTriggered = st.baitsTriggered
        )
    }

    data class BotStatsSnapshot(
        val blocksTriggered: Int = 0,
        val punishesTriggered: Int = 0,
        val combosStarted: Int = 0,
        val smartUltsTriggered: Int = 0,
        val baitsTriggered: Int = 0
    )

    fun rangeArchetype(charId: CharacterId): HeroRange = when (charId) {
        CharacterId.RAKA, CharacterId.BIMO, CharacterId.GILANG, CharacterId.KIAN -> HeroRange.MELEE
        CharacterId.SINTA, CharacterId.DEWI, CharacterId.NADIA, CharacterId.MELODI,
        CharacterId.KIRA, CharacterId.INKA, CharacterId.BESI, CharacterId.PASIR,
        CharacterId.DALANG, CharacterId.CACA, CharacterId.MORVA, CharacterId.SERA,
        CharacterId.JUSIN -> HeroRange.RANGED
        else -> HeroRange.MID
    }

    private fun isCloseRangeUlt(charId: CharacterId): Boolean = when (charId) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA, CharacterId.RAKA, CharacterId.BIMO,
        CharacterId.TANIA, CharacterId.GILANG, CharacterId.FAJAR, CharacterId.KIAN,
        CharacterId.KEPALA_SEKOLAH_IBLIS -> true
        else -> false
    }

    private fun preferredSkillRange(charId: CharacterId, slot: Int): Float = when (rangeArchetype(charId)) {
        HeroRange.MELEE -> when (slot) {
            1 -> if (charId == CharacterId.GILANG) 390f else 220f
            2 -> if (charId == CharacterId.GILANG) 320f else 210f
            else -> 210f
        }
        HeroRange.MID -> when (slot) {
            1 -> 330f
            2 -> 320f
            else -> 360f
        }
        HeroRange.RANGED -> when (slot) {
            1 -> 470f
            2 -> 420f
            else -> 400f
        }
    }

    fun update(
        slot: Int,
        dt: Float,
        bot: FighterState,
        target: FighterState,
        projectiles: List<ArenaProjectile>,
        items: List<ArenaItem>,
        diff: BotDifficulty,
        allyCmd: AllyCommand,
        playerSkillSpamCount: Int,
        enemyUltActive: Boolean = false
    ): BattleInput {
        val st = states[slot]
        val dist = abs(target.x - bot.x)
        val dirTo = if (target.x >= bot.x) 1f else -1f
        val hpRatio = (bot.hp / bot.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)

        // Update timers continuously
        if (st.skillCooldownTry > 0f) st.skillCooldownTry = max(0f, st.skillCooldownTry - dt)
        if (st.punishTimer > 0f) st.punishTimer = max(0f, st.punishTimer - dt)
        if (st.baitTimer > 0f) st.baitTimer = max(0f, st.baitTimer - dt)
        if (st.blockFatigueTimer > 0f) {
            st.blockFatigueTimer = max(0f, st.blockFatigueTimer - dt)
            if (st.blockFatigueTimer <= 0f) st.consecutiveBlocks = 0
        }
        if (st.blockHoldTimer > 0f) st.blockHoldTimer = max(0f, st.blockHoldTimer - dt)
        if (st.comboTimeout > 0f) {
            st.comboTimeout = max(0f, st.comboTimeout - dt)
            if (st.comboTimeout <= 0f) st.comboQueue.clear()
        }

        // Detect successful block! (bot was blocking and just took hitWobble)
        val justBlockedHit = bot.isBlocking && bot.hitWobbleTimer > st.lastHitWobble && bot.hitWobbleTimer > 0f
        st.lastHitWobble = bot.hitWobbleTimer
        if (justBlockedHit) {
            st.didBlockLastHit = true
            st.consecutiveBlocks++
            st.blockFatigueTimer = 2.6f
            st.punishTimer = 0.72f
            st.comboQueue.clear()
            // Shorten reaction so Extreme/Hard punish right after blocking!
            if (diff == BotDifficulty.MAX || diff == BotDifficulty.HARD) {
                st.thinkTimer = st.thinkTimer.coerceAtMost(0.06f)
            }
        }

        // If bot got hit (unblocked), cancel current combo and reassess
        if (bot.hitstunTimer > 0f && !bot.isBlocking && bot.armorTimer <= 0f) {
            st.comboQueue.clear()
            st.didBlockLastHit = false
        }

        // Anti-stuck detector
        if (abs(bot.x - st.lastX) < 3f && abs(st.heldInput.moveX) > 0.2f && bot.rootTimer <= 0f && bot.freezeTimer <= 0f) {
            st.stuckTimer += dt
        } else {
            st.stuckTimer = 0f
        }
        st.lastX = bot.x

        // Detect enemy attack whiff or recovery opening
        val targetFinishedAttack = (st.prevTargetAction == FighterAction.PUNCH ||
            st.prevTargetAction == FighterAction.KICK ||
            st.prevTargetAction == FighterAction.SKILL) &&
            (target.action == FighterAction.IDLE || target.skillPhase == SkillPhase.RECOVERY)
        st.prevTargetAction = target.action
        st.prevTargetHitstun = target.hitstunTimer

        if (targetFinishedAttack && dist < 245f && (diff == BotDifficulty.HARD || diff == BotDifficulty.MAX)) {
            st.punishTimer = max(st.punishTimer, 0.55f)
            st.thinkTimer = st.thinkTimer.coerceAtMost(0.08f)
        }

        // Ally explicit defend command (kept for compatibility)
        if (allyCmd == AllyCommand.BERTAHAN) {
            return if (dist < 220f) BattleInput(blockHeld = true) else BattleInput()
        }

        // Mid-air attack trigger: if bot jumped and hasn't used its 1 air attack yet, strike when close!
        if (bot.y > 18f && !bot.airAttackUsed && bot.attackCooldown <= 0f && bot.dashTimer <= 0f && dist <= 165f) {
            val wantAirAttack = when (diff) {
                BotDifficulty.EASY -> Random.nextFloat() < 0.08f
                BotDifficulty.MEDIUM -> Random.nextFloat() < 0.25f
                BotDifficulty.HARD -> target.isBlocking || dist <= 145f || Random.nextFloat() < 0.55f
                BotDifficulty.MAX -> true
            }
            if (wantAirAttack) {
                val useAirKick = dist > 110f || target.isBlocking || Random.nextFloat() < 0.55f
                st.heldInput = BattleInput(
                    moveX = dirTo * 0.4f,
                    punchPressed = !useAirKick,
                    kickPressed = useAirKick
                )
                return st.heldInput
            }
        }

        // Urgent Ult escape reaction: Hard & Extreme DASH away from player Ulti (same 1.8s cooldown — zero cheating!)
        if (enemyUltActive && bot.dashCooldown <= 0f && bot.dashTimer <= 0f && bot.rootTimer <= 0f && bot.freezeTimer <= 0f && bot.stunTimer <= 0f) {
            val escapeChance = when (diff) {
                BotDifficulty.EASY -> 0.05f
                BotDifficulty.MEDIUM -> 0.25f
                BotDifficulty.HARD -> 0.72f
                BotDifficulty.MAX -> 0.92f
            }
            if (dist < 460f && Random.nextFloat() < escapeChance) {
                val awayDir = if (isNearWall(bot.x, -dirTo)) dirTo.toInt() else (-dirTo).toInt()
                st.comboQueue.clear()
                st.thinkTimer = diff.thinkInterval
                st.heldInput = BattleInput(moveX = awayDir.toFloat(), dashDir = awayDir)
                return st.heldInput
            }
        }

        // Check incoming visible threats (melee/skill/ult or approaching projectile)
        val incomingProjectile = findApproachingProjectile(bot, projectiles)
        val targetIsAttacking = isTargetAttackThreat(bot, target, dist)
        val visibleThreat = targetIsAttacking || incomingProjectile != null

        // Fast-path urgent reaction interrupt for Hard/Extreme so bot doesn't stand idle eating hits
        if (visibleThreat && st.thinkTimer > diff.thinkInterval * 0.45f && (diff == BotDifficulty.HARD || diff == BotDifficulty.MAX)) {
            st.thinkTimer = diff.thinkInterval * 0.35f
        }

        // Throttle full decision ticks by difficulty thinkInterval
        st.thinkTimer -= dt
        if (st.thinkTimer > 0f) {
            val holdBlock = st.blockHoldTimer > 0f && (visibleThreat || st.heldInput.blockHeld)
            return st.heldInput.copy(
                punchPressed = false,
                kickPressed = false,
                jumpPressed = false,
                skill1Pressed = false,
                skill2Pressed = false,
                skill3Pressed = false,
                ultimatePressed = false,
                dashDir = 0,
                blockHeld = holdBlock
            )
        }
        st.thinkTimer = (diff.thinkInterval * (0.88f + Random.nextFloat() * 0.24f)).coerceAtLeast(0.08f)

        // Rule 1: Never blindly hit meditating Jusin (Cermin Karma)
        if (target.characterId == CharacterId.JUSIN && target.karmaUltTimer > 0f) {
            st.comboQueue.clear()
            val away = escapeAwareMove(bot, -dirTo)
            st.heldInput = BattleInput(moveX = away, blockHeld = dist < 210f)
            return st.heldInput
        }

        // Rule 2: Smart Damar stance switching
        if (bot.characterId == CharacterId.DAMAR && bot.damarUltTimer <= 0f && bot.skill3Cooldown <= 0f) {
            if ((hpRatio < 0.45f && bot.kodamMode == 0) || (hpRatio > 0.72f && bot.kodamMode == 1)) {
                st.heldInput = BattleInput(skill3Pressed = true)
                return st.heldInput
            }
        }

        // Rule 3: Smart Ultimate Decision (never fire blindly into empty air!)
        if (bot.energy >= 100f && bot.freezeTimer <= 0f && bot.stunTimer <= 0f && bot.hitstunTimer <= 0f && bot.action != FighterAction.FALL) {
            val targetCcOrCombo = target.stunTimer > 0f || target.freezeTimer > 0f || target.rootTimer > 0f || target.hitstunTimer > 0f || target.comboCount >= 2 || bot.comboCount >= 2
            val targetLow = (target.hp / target.maxHp.coerceAtLeast(1f)) < 0.32f
            val ultDecision = shouldCastUltimate(bot, target, dist, hpRatio, targetCcOrCombo, targetLow, diff)
            if (ultDecision) {
                st.comboQueue.clear()
                st.smartUltsTriggered++
                st.heldInput = BattleInput(ultimatePressed = true)
                return st.heldInput
            }
        }

        // Rule 4: Anti-stuck corner escape
        if (st.stuckTimer > 0.65f) {
            st.stuckTimer = 0f
            val toCenter = if (bot.x < (worldMinX + worldMaxX) * 0.5f) 1f else -1f
            st.heldInput = BattleInput(
                moveX = toCenter,
                jumpPressed = true,
                dashDir = if (bot.dashCooldown <= 0f) toCenter.toInt() else 0
            )
            return st.heldInput
        }

        // Rule 5: Punish right after successful block or enemy whiff!
        if (st.punishTimer > 0f && !targetIsAttacking && incomingProjectile == null && dist < 245f) {
            val punishRoll = Random.nextFloat()
            if (punishRoll < diff.punishChance || st.didBlockLastHit && punishRoll < diff.punishChance + 0.12f) {
                st.punishTimer = 0f
                st.didBlockLastHit = false
                st.blockHoldTimer = 0f
                st.punishesTriggered++
                if (dist > 135f && bot.dashCooldown <= 0f) {
                    enqueueCombo(bot, diff, includeSkills = true)
                    st.heldInput = BattleInput(moveX = dirTo, dashDir = dirTo.toInt())
                    return st.heldInput
                }
                enqueueCombo(bot, diff, includeSkills = true)
                return executeNextComboStep(bot, target, dist, dirTo, st)
            }
        }

        // Rule 6: Reactive Defense (block / jump projectile / retreat) — NEVER 100% invincible!
        if (visibleThreat && st.comboQueue.isEmpty()) {
            // Guard fatigue lowers repeated consecutive blocks so player can always open up even Extreme!
            val fatiguePenalty = when {
                st.consecutiveBlocks >= 3 -> 0.30f
                st.consecutiveBlocks == 2 -> 0.18f
                else -> 0f
            }
            val lowHpBonus = if (hpRatio < diff.retreatHpRatio) 0.08f else 0f
            val spamBonus = if (playerSkillSpamCount >= 2 && diff != BotDifficulty.EASY) 0.08f else 0f
            val effectiveBlockChance = (diff.blockChance + lowHpBonus + spamBonus - fatiguePenalty).coerceIn(0.08f, 0.88f)
            val roll = Random.nextFloat()

            if (incomingProjectile != null) {
                when {
                    roll < effectiveBlockChance * 0.55f && bot.y <= 1f -> {
                        st.blocksTriggered++
                        st.blockHoldTimer = 0.28f
                        st.heldInput = BattleInput(blockHeld = true)
                        return st.heldInput
                    }
                    roll < effectiveBlockChance && bot.y <= 1f -> {
                        // Jump over projectile cleanly
                        st.heldInput = BattleInput(moveX = dirTo * 0.5f, jumpPressed = true)
                        return st.heldInput
                    }
                    (diff == BotDifficulty.HARD || diff == BotDifficulty.MAX) && bot.dashCooldown <= 0f && roll < effectiveBlockChance + 0.10f -> {
                        val dashSide = if (rangeArchetype(bot.characterId) == HeroRange.MELEE) dirTo.toInt() else (-dirTo).toInt()
                        val safeDir = if (isNearWall(bot.x, dashSide.toFloat())) -dashSide else dashSide
                        st.heldInput = BattleInput(dashDir = safeDir)
                        return st.heldInput
                    }
                }
            } else if (targetIsAttacking) {
                when {
                    roll < effectiveBlockChance -> {
                        st.blocksTriggered++
                        st.blockHoldTimer = 0.30f
                        st.heldInput = BattleInput(blockHeld = true)
                        return st.heldInput
                    }
                    roll < effectiveBlockChance + 0.14f && diff != BotDifficulty.EASY -> {
                        val evade = escapeAwareMove(bot, -dirTo)
                        st.heldInput = BattleInput(
                            moveX = evade,
                            jumpPressed = isNearWall(bot.x, -dirTo) && bot.y <= 1f,
                            dashDir = if (bot.dashCooldown <= 0f && Random.nextFloat() < 0.45f && !isNearWall(bot.x, -dirTo)) (-dirTo).toInt() else 0
                        )
                        return st.heldInput
                    }
                }
            }
        }

        // Rule 7: Continue active connected combo! Stop immediately if blocked or out of range.
        if (st.comboQueue.isNotEmpty()) {
            val targetEscaped = dist > 265f && !isSkillStep(st.comboQueue.first())
            val blockedLast = target.isBlocking && st.comboQueue.size < diff.comboMaxLen
            if (targetEscaped || blockedLast) {
                st.comboQueue.clear()
                // Adapt strategy on block: step back / mixup instead of blindly mashing into guard
                if (blockedLast) {
                    val back = escapeAwareMove(bot, -dirTo)
                    st.heldInput = BattleInput(moveX = back * 0.85f, jumpPressed = isNearWall(bot.x, -dirTo) && bot.y <= 1f)
                    return st.heldInput
                }
            } else {
                return executeNextComboStep(bot, target, dist, dirTo, st)
            }
        }

        // Rule 8: Pick up nearby Arena item if hurt and relatively safe
        val nearbyItem = if (bot.monsterId == null) items.firstOrNull { abs(it.x - bot.x) < 175f } else null
        if (nearbyItem != null && dist > 180f && hpRatio < 0.72f) {
            val itemDir = if (nearbyItem.x >= bot.x) 1f else -1f
            st.heldInput = BattleInput(moveX = itemDir)
            return st.heldInput
        }

        // Rule 9: Smart Hero-Specific Skill Usage (range-gated!)
        val canUseSkills = bot.monsterId == null || bot.characterId == CharacterId.BAYANGAN_EZA || bot.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS
        if (canUseSkills && st.skillCooldownTry <= 0f) {
            val skillRoll = Random.nextFloat()
            if (skillRoll < diff.skillChance) {
                val chosenSkill = pickSmartSkill(bot, target, dist, hpRatio)
                if (chosenSkill != 0) {
                    st.skillCooldownTry = when (diff) {
                        BotDifficulty.EASY -> 2.1f + Random.nextFloat() * 1.1f
                        BotDifficulty.MEDIUM -> 1.4f + Random.nextFloat() * 0.8f
                        BotDifficulty.HARD -> 0.95f + Random.nextFloat() * 0.55f
                        BotDifficulty.MAX -> 0.70f + Random.nextFloat() * 0.40f
                    }
                    st.heldInput = skillInput(chosenSkill)
                    return st.heldInput
                }
            } else {
                st.skillCooldownTry = 0.8f
            }
        }

        // Rule 10: Archetype Spacing, Baiting & Offensive Combo Initiation
        val archetype = rangeArchetype(bot.characterId)
        val roll = Random.nextFloat()

        // Bait & feint at mid-edge range for HARD / EXTREME
        if (dist in 155f..240f && (diff == BotDifficulty.HARD || diff == BotDifficulty.MAX) && st.baitTimer > 0f) {
            val move = escapeAwareMove(bot, dirTo * st.baitPhase * 0.85f)
            if (Random.nextFloat() < 0.5f) st.baitPhase = -st.baitPhase
            st.heldInput = BattleInput(moveX = move)
            return st.heldInput
        }
        if (dist in 155f..240f && roll < diff.baitChance * 0.35f && (diff == BotDifficulty.HARD || diff == BotDifficulty.MAX)) {
            st.baitTimer = 0.55f
            st.baitPhase = -1
            st.baitsTriggered++
            st.heldInput = BattleInput(moveX = escapeAwareMove(bot, -dirTo * 0.85f))
            return st.heldInput
        }

        when (archetype) {
            HeroRange.MELEE -> when {
                dist > 145f -> {
                    val chaseChance = when (diff) {
                        BotDifficulty.EASY -> 0.08f
                        BotDifficulty.MEDIUM -> 0.22f
                        BotDifficulty.HARD -> 0.42f
                        BotDifficulty.MAX -> 0.65f
                    }
                    val dash = if (bot.dashCooldown <= 0f && dist > 195f && roll < chaseChance) dirTo.toInt() else 0
                    val jumpIn = bot.y <= 1f && dist in 150f..265f && roll < when {
                        target.isBlocking && (diff == BotDifficulty.HARD || diff == BotDifficulty.MAX) -> 0.55f
                        diff == BotDifficulty.EASY -> 0.06f
                        else -> 0.22f
                    }
                    st.heldInput = BattleInput(moveX = dirTo, jumpPressed = jumpIn, dashDir = dash)
                }
                else -> {
                    if (target.isBlocking && bot.y <= 1f && (diff == BotDifficulty.HARD || diff == BotDifficulty.MAX) && roll < 0.48f) {
                        // Jump-in mixup to pressure grounded blocking opponent with an Air Attack!
                        st.heldInput = BattleInput(moveX = dirTo * 0.6f, jumpPressed = true)
                    } else if (target.isBlocking && roll < 0.65f) {
                        val safeBack = escapeAwareMove(bot, -dirTo)
                        st.heldInput = BattleInput(moveX = safeBack * 0.7f, jumpPressed = isNearWall(bot.x, -dirTo) && bot.y <= 1f)
                    } else {
                        enqueueCombo(bot, diff, includeSkills = canUseSkills)
                        return executeNextComboStep(bot, target, dist, dirTo, st)
                    }
                }
            }

            HeroRange.RANGED -> when {
                dist < 145f -> {
                    // Retreat to keep zoner advantage — escape over wall if cornered!
                    if (isNearWall(bot.x, -dirTo)) {
                        st.heldInput = BattleInput(
                            moveX = dirTo,
                            jumpPressed = bot.y <= 1f,
                            dashDir = if (bot.dashCooldown <= 0f) dirTo.toInt() else 0
                        )
                    } else if (roll < 0.35f && !target.isBlocking) {
                        // Self-defense pushback combo if corner-pressured
                        enqueueCombo(bot, diff, includeSkills = canUseSkills)
                        return executeNextComboStep(bot, target, dist, dirTo, st)
                    } else {
                        val back = escapeAwareMove(bot, -dirTo)
                        st.heldInput = BattleInput(
                            moveX = back,
                            dashDir = if (bot.dashCooldown <= 0f && roll > 0.72f) (-dirTo).toInt() else 0
                        )
                    }
                }
                dist > 395f -> {
                    st.heldInput = BattleInput(moveX = dirTo, jumpPressed = roll < 0.16f && bot.y <= 1f)
                }
                else -> {
                    // Sweet spot (145..395): weave slightly, throw skills, or poke if close enough
                    val microStep = when {
                        dist < 235f -> escapeAwareMove(bot, -dirTo * 0.65f)
                        dist > 340f -> dirTo * 0.55f
                        else -> if (roll < 0.5f) -dirTo * 0.3f else dirTo * 0.3f
                    }
                    st.heldInput = BattleInput(moveX = microStep)
                }
            }

            HeroRange.MID -> when {
                dist > 250f -> {
                    val chaseChance = when (diff) {
                        BotDifficulty.EASY -> 0.06f
                        BotDifficulty.MEDIUM -> 0.22f
                        BotDifficulty.HARD -> 0.40f
                        BotDifficulty.MAX -> 0.60f
                    }
                    val dash = if (bot.dashCooldown <= 0f && dist > 275f && roll < chaseChance) dirTo.toInt() else 0
                    st.heldInput = BattleInput(moveX = dirTo, jumpPressed = roll < 0.18f && bot.y <= 1f, dashDir = dash)
                }
                dist <= 150f -> {
                    if (target.isBlocking && bot.y <= 1f && (diff == BotDifficulty.HARD || diff == BotDifficulty.MAX) && roll < 0.42f) {
                        st.heldInput = BattleInput(moveX = dirTo * 0.6f, jumpPressed = true)
                    } else if (target.isBlocking && roll < 0.62f) {
                        val back = escapeAwareMove(bot, -dirTo)
                        st.heldInput = BattleInput(moveX = back * 0.8f)
                    } else {
                        enqueueCombo(bot, diff, includeSkills = canUseSkills)
                        return executeNextComboStep(bot, target, dist, dirTo, st)
                    }
                }
                else -> {
                    // Mid sweet spot (150..250): approach decisively to combo
                    st.heldInput = BattleInput(moveX = dirTo * 0.75f, jumpPressed = roll < 0.10f && bot.y <= 1f)
                }
            }
        }
        return st.heldInput
    }

    private fun shouldCastUltimate(
        bot: FighterState,
        target: FighterState,
        dist: Float,
        hpRatio: Float,
        targetCcOrCombo: Boolean,
        targetLow: Boolean,
        diff: BotDifficulty
    ): Boolean {
        // Easy bot occasionally throws Ulti poorly/far
        if (diff == BotDifficulty.EASY && Random.nextFloat() > diff.ultSmartness) {
            return dist < 580f
        }
        // Self-buff / defensive Ultis
        if (bot.characterId == CharacterId.JUSIN) return hpRatio < 0.65f || dist < 340f
        if (bot.characterId == CharacterId.DAMAR) return hpRatio < 0.75f && dist < 440f
        if (bot.characterId == CharacterId.CACA) return dist < 520f

        val maxGoodRange = if (isCloseRangeUlt(bot.characterId)) {
            if (targetCcOrCombo) 275f else 235f
        } else {
            if (targetCcOrCombo) 460f else 420f
        }
        if (dist > maxGoodRange) return false

        // Smart window check: wait for good opening on Hard/Extreme!
        val goodWindow = targetCcOrCombo || targetLow || !target.isBlocking
        return when (diff) {
            BotDifficulty.EASY -> true
            BotDifficulty.MEDIUM -> goodWindow || Random.nextFloat() < 0.30f
            BotDifficulty.HARD -> goodWindow || (dist < 170f && Random.nextFloat() < 0.35f)
            BotDifficulty.MAX -> goodWindow && (targetCcOrCombo || targetLow || dist < (maxGoodRange * 0.85f))
        }
    }

    private fun pickSmartSkill(bot: FighterState, target: FighterState, dist: Float, hpRatio: Float): Int {
        val candidates = mutableListOf<Int>()
        if (bot.skill1Cooldown <= 0f && dist <= preferredSkillRange(bot.characterId, 1)) candidates.add(1)
        if (bot.skill2Cooldown <= 0f && dist <= preferredSkillRange(bot.characterId, 2)) {
            // Avoid wasting healing/shield skills only when already at full HP if better attack exists
            val skipShield = (bot.characterId == CharacterId.FAJAR && hpRatio > 0.90f && candidates.isNotEmpty())
            if (!skipShield) candidates.add(2)
        }
        if (bot.skill3Cooldown <= 0f && dist <= preferredSkillRange(bot.characterId, 3)) {
            val isDefensiveS3 = (bot.characterId == CharacterId.BIMO && hpRatio > 0.85f)
            if (!isDefensiveS3 || candidates.isEmpty()) candidates.add(3)
        }
        if (candidates.isEmpty()) return 0
        // Prioritize finishing/heavy skill when target is CC'd or low HP
        if ((target.stunTimer > 0f || target.freezeTimer > 0f || target.rootTimer > 0f) && 3 in candidates) return 3
        if (target.isBlocking && 2 in candidates) return 2
        return candidates.random()
    }

    private fun enqueueCombo(bot: FighterState, diff: BotDifficulty, includeSkills: Boolean) {
        val st = states[bot.slot]
        st.comboQueue.clear()
        st.combosStarted++
        st.comboTimeout = 2.6f
        val maxLen = diff.comboMaxLen
        when (diff) {
            BotDifficulty.EASY -> {
                st.comboQueue.add(ComboStep.PUNCH)
                if (maxLen >= 2) st.comboQueue.add(ComboStep.KICK)
            }
            BotDifficulty.MEDIUM -> {
                st.comboQueue.add(ComboStep.PUNCH)
                st.comboQueue.add(ComboStep.PUNCH)
                if (includeSkills && bot.skill1Cooldown <= 0f && Random.nextFloat() < 0.6f) {
                    st.comboQueue.add(ComboStep.SKILL1)
                } else {
                    st.comboQueue.add(ComboStep.KICK)
                }
            }
            BotDifficulty.HARD -> {
                st.comboQueue.add(ComboStep.PUNCH)
                st.comboQueue.add(ComboStep.PUNCH)
                st.comboQueue.add(ComboStep.KICK)
                if (includeSkills) {
                    when {
                        bot.skill2Cooldown <= 0f -> st.comboQueue.add(ComboStep.SKILL2)
                        bot.skill1Cooldown <= 0f -> st.comboQueue.add(ComboStep.SKILL1)
                        bot.skill3Cooldown <= 0f -> st.comboQueue.add(ComboStep.SKILL3)
                    }
                }
            }
            BotDifficulty.MAX -> {
                st.comboQueue.add(ComboStep.PUNCH)
                st.comboQueue.add(ComboStep.PUNCH)
                st.comboQueue.add(ComboStep.KICK)
                if (includeSkills) {
                    if (bot.skill1Cooldown <= 0f) st.comboQueue.add(ComboStep.SKILL1)
                    if (st.comboQueue.size < maxLen && bot.skill2Cooldown <= 0f) st.comboQueue.add(ComboStep.SKILL2)
                    if (st.comboQueue.size < maxLen && bot.skill3Cooldown <= 0f) st.comboQueue.add(ComboStep.SKILL3)
                }
            }
        }
        while (st.comboQueue.size > maxLen) st.comboQueue.removeLast()
    }

    private fun executeNextComboStep(
        bot: FighterState,
        target: FighterState,
        dist: Float,
        dirTo: Float,
        st: SlotState
    ): BattleInput {
        val next = st.comboQueue.firstOrNull() ?: return BattleInput()
        val isMeleeStep = next == ComboStep.PUNCH || next == ComboStep.KICK
        if (isMeleeStep && dist > 152f) {
            st.heldInput = BattleInput(moveX = dirTo)
            return st.heldInput
        }
        val ready = when (next) {
            ComboStep.PUNCH, ComboStep.KICK -> bot.attackCooldown <= 0.04f && bot.action != FighterAction.SKILL && bot.action != FighterAction.ULTIMATE
            ComboStep.SKILL1 -> bot.skill1Cooldown <= 0f && dist <= preferredSkillRange(bot.characterId, 1)
            ComboStep.SKILL2 -> bot.skill2Cooldown <= 0f && dist <= preferredSkillRange(bot.characterId, 2)
            ComboStep.SKILL3 -> bot.skill3Cooldown <= 0f && dist <= preferredSkillRange(bot.characterId, 3)
        }
        if (!ready) {
            // Skip unavailable skill steps so combo never stalls
            if (!isMeleeStep) {
                st.comboQueue.removeFirst()
                st.heldInput = BattleInput(moveX = dirTo * 0.4f)
                return st.heldInput
            }
            // Wait briefly while keeping close pressure
            st.thinkTimer = 0.06f
            st.heldInput = BattleInput(moveX = if (dist > 115f) dirTo * 0.7f else 0f)
            return st.heldInput
        }
        st.comboQueue.removeFirst()
        st.comboTimeout = 1.4f
        val inp = when (next) {
            ComboStep.PUNCH -> BattleInput(punchPressed = true)
            ComboStep.KICK -> BattleInput(kickPressed = true)
            ComboStep.SKILL1 -> BattleInput(skill1Pressed = true)
            ComboStep.SKILL2 -> BattleInput(skill2Pressed = true)
            ComboStep.SKILL3 -> BattleInput(skill3Pressed = true)
        }
        // Keep tight timing between connected combo hits!
        st.thinkTimer = if (isMeleeStep) 0.14f else 0.24f
        st.heldInput = inp
        return inp
    }

    private fun isSkillStep(step: ComboStep): Boolean =
        step == ComboStep.SKILL1 || step == ComboStep.SKILL2 || step == ComboStep.SKILL3

    private fun skillInput(slot: Int): BattleInput = when (slot) {
        1 -> BattleInput(skill1Pressed = true)
        2 -> BattleInput(skill2Pressed = true)
        else -> BattleInput(skill3Pressed = true)
    }

    private fun isTargetAttackThreat(bot: FighterState, target: FighterState, dist: Float): Boolean {
        val atk = target.action
        if (atk != FighterAction.PUNCH && atk != FighterAction.KICK && atk != FighterAction.SKILL && atk != FighterAction.ULTIMATE) return false
        val range = when (atk) {
            FighterAction.PUNCH -> 170f
            FighterAction.KICK -> 195f
            FighterAction.SKILL -> 360f
            else -> 460f
        }
        // Only treat attack as visible threat if target faces toward bot (or it's a skill/ult)
        val facingBot = (bot.x - target.x) * target.facing >= -25f
        return dist <= range && (facingBot || atk == FighterAction.SKILL || atk == FighterAction.ULTIMATE)
    }

    private fun findApproachingProjectile(bot: FighterState, projectiles: List<ArenaProjectile>): ArenaProjectile? {
        for (pr in projectiles) {
            if (pr.ownerTeam == bot.team) continue
            if (pr.orbitTimer > 0f) continue
            val dx = bot.x - pr.x
            if (abs(dx) > 260f) continue
            val movingToward = (dx > 0f && pr.vx > 0f) || (dx < 0f && pr.vx < 0f)
            if (!movingToward) continue
            if (abs(pr.y - (bot.y + 52f)) < pr.radius + 78f) return pr
        }
        return null
    }

    private fun isNearWall(x: Float, moveDir: Float): Boolean {
        return (moveDir < 0f && x <= worldMinX + 95f) || (moveDir > 0f && x >= worldMaxX - 95f)
    }

    private fun escapeAwareMove(bot: FighterState, desiredMove: Float): Float {
        if (isNearWall(bot.x, desiredMove)) {
            return if (bot.x <= (worldMinX + worldMaxX) * 0.5f) 0.85f else -0.85f
        }
        return desiredMove
    }
}
