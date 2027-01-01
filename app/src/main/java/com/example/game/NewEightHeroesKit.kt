package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RakaFlame
import com.example.ui.theme.SintaCyan
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Combat logic, passives, counters, summons, and ultimates for the 4 original heroes:
 * MORVA, JUSIN, SERA, DAMAR.
 */
object NewEightHeroesKit {

    const val WORLD_MIN_X = 76f
    const val WORLD_MAX_X = 924f

    val NEW_EIGHT_SET = setOf(
        CharacterId.MORVA, CharacterId.JUSIN, CharacterId.SERA, CharacterId.DAMAR
    )

    val SUMMON_KINDS = setOf(
        "MORVA_ANGEL", "CACA_SUMMON"
    )

    fun isBoss(f: FighterState): Boolean = f.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS && f.maxHp >= 2500f

    fun isAntiHealSealed(f: FighterState): Boolean = f.seraSealTimer > 0f || f.seraChainTimer > 0f

    fun isEnergyGainSealed(f: FighterState): Boolean = f.seraSealTimer > 0f || f.seraChainTimer > 0f

    fun isAntiReviveLocked(f: FighterState): Boolean = f.graveLockTimer > 0f || f.seraChainTimer > 0f

    fun isAntiKamuiLocked(f: FighterState): Boolean = f.graveLockTimer > 0f || f.seraChainTimer > 0f

    fun isUntargetable(f: FighterState): Boolean =
        f.banishTimer > 0f || f.kamuiHideTimer > 0f || f.morvaRevivingTimer > 0f

    fun isStunImmune(f: FighterState): Boolean =
        f.juubiModeTimer > 0f || f.sageModeTimer > 0f || f.damarUltTimer > 0f ||
            (f.characterId == CharacterId.DAMAR && f.slowImmuneTimer > 0f && f.skillAnimTimer > 0f)

    fun healSafe(f: FighterState, amount: Float): FighterState {
        if (amount <= 0f || isAntiHealSealed(f) || f.isDead) return f
        return f.copy(hp = (f.hp + amount).coerceAtMost(f.maxHp))
    }

    fun addEnergySafe(f: FighterState, amount: Float): FighterState {
        if (amount <= 0f || isEnergyGainSealed(f) || f.isDead) return f
        return f.copy(energy = (f.energy + amount).coerceIn(0f, 100f))
    }

    fun addGenericShield(f: FighterState, amount: Float, duration: Float): FighterState {
        val nextHp = max(f.genericShieldHp, amount)
        val nextMax = max(f.genericShieldMaxHp, nextHp)
        return f.copy(
            genericShieldHp = nextHp,
            genericShieldMaxHp = nextMax,
            genericShieldTimer = max(f.genericShieldTimer, duration)
        )
    }

    fun applyCleanse(f: FighterState): FighterState = f.copy(
        burnTimer = 0f, amaterasuBurn = false, poisonTimer = 0f, slowTimer = 0f,
        freezeTimer = 0f, stunTimer = 0f, rootTimer = 0f, blindTimer = 0f,
        reverseTimer = 0f, fearTimer = 0f, sleepTimer = 0f, heavyGravityTimer = 0f,
        karmaMarkTimer = 0f, seraSealTimer = 0f, graveLockTimer = 0f, seraChainTimer = 0f
    )

    /**
     * Cancels Jusin's meditating ultimate if hit by hard stun (Sera Ulti stun).
     */
    fun cancelJusinUltByHardStun(
        target: FighterState,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ): FighterState {
        if (target.characterId != CharacterId.JUSIN || target.karmaUltTimer <= 0f) return target
        texts.add(FloatingText(nextId(), "CERMIN BATAL! (+50% ULTI)", target.x, 178f, Color(0xFF38BDF8), 1.25f, 1.3f, 1.3f))
        return target.copy(
            karmaUltTimer = 0f,
            energy = max(target.energy, 50f),
            action = FighterAction.STUN
        )
    }

    /**
     * Applies stun safely considering DamarUlt stun immunity.
     */
    fun applyStunSmart(
        target: FighterState,
        duration: Float,
        isHardStun: Boolean,
        texts: MutableList<FloatingText>,
        particles: MutableList<Particle>,
        nextId: () -> Int
    ): FighterState {
        if (target.isDead || isUntargetable(target)) return target
        if (target.juubiModeTimer > 0f || target.sageModeTimer > 0f || target.damarUltTimer > 0f) {
            texts.add(FloatingText(nextId(), "KEBAL STUN!", target.x, 152f, GoldCoin, 0.9f, 0.7f, 0.7f))
            return target
        }
        // Damar 1s stun immunity right after switching kodam
        if (target.characterId == CharacterId.DAMAR && target.passiveCooldownTimer > 0f && duration > 0f) {
            texts.add(FloatingText(nextId(), "KEBAL STUN!", target.x, 152f, GoldCoin, 0.9f, 0.6f, 0.6f))
            return target
        }

        // Jusin meditating Ulti: normal stuns do NOT cancel it! Only hard stuns cancel!
        if (target.characterId == CharacterId.JUSIN && target.karmaUltTimer > 0f) {
            return if (isHardStun) {
                cancelJusinUltByHardStun(target, texts, nextId).copy(stunTimer = max(target.stunTimer, duration))
            } else {
                target
            }
        }
        return target.copy(stunTimer = max(target.stunTimer, duration), action = FighterAction.STUN, vx = 0f)
    }

    /**
     * Deals damage with full rule enforcement:
     * - Untargetable (Kamui / Banish / Morva Reviving) -> 0 dmg
     * - Jusin Ulti Cermin Karma -> 100% reflect back to attacker (incl. Morva %, execute, DoT!)
     * - Jusin Karma Mark -> 50% target / 50% attacker split
     * - Sera Anti Vonis -> % dmg capped at 100, immune to execute, >150 dmg grants 120 shield (CD 5s)
     * - Morva revived -> +25% dmg taken, +30% dmg dealt
     * - Madara Blue Susanoo -> -40% dmg taken (unless piercesSusanoo!)
     * - Damar Evil active (non-ult) -> +10% dmg taken
     * - Sera Grave Lock -> +30% dmg taken from Sera
     * - Jusin passive -> >80 dmg heals 50% (CD 4s)
     * - Generic Shield & Bimo Shield absorption (unless piercesShield!)
     * - Obito Kamui Escape on lethal / HP < 50
     * - Morva Revive on 1st death (unless Fusion / Caca Summon / Sera Grave Lock / Sera Chain!)
     */
    fun applySmartDamage(
        attackerSlot: Int,
        targetSlot: Int,
        fighters: Array<FighterState?>,
        rawDamage: Float,
        isPercentDamage: Boolean = false,
        isExecute: Boolean = false,
        piercesShield: Boolean = false,
        piercesSusanoo: Boolean = false,
        isReflected: Boolean = false,
        isDot: Boolean = false,
        showPercentLabel: Boolean = false,
        pctLabelValue: Int = 0,
        texts: MutableList<FloatingText>,
        particles: MutableList<Particle>,
        nextId: () -> Int,
        onBonusBurn: Boolean = false,
        bonusBurnDur: Float = 0f,
        isUltimate: Boolean = false,
        chaosDamageX2: Boolean = false
    ): Float {
        var target = fighters[targetSlot] ?: return 0f
        if (target.isDead || isUntargetable(target)) return 0f
        var attacker = if (attackerSlot in fighters.indices) fighters[attackerSlot] else null

        // === Jusin Ulti: Cermin Karma 100% Reflect ===
        if (!isReflected && target.characterId == CharacterId.JUSIN && target.karmaUltTimer > 0f && attacker != null && attackerSlot != targetSlot) {
            texts.add(FloatingText(nextId(), "PANTUL!", target.x, 162f, Color(0xFF38BDF8), 1.2f, 0.9f, 0.9f))
            val reflectedDmg = applySmartDamage(
                attackerSlot = targetSlot,
                targetSlot = attackerSlot,
                fighters = fighters,
                rawDamage = rawDamage,
                isPercentDamage = isPercentDamage,
                isExecute = isExecute,
                piercesShield = piercesShield,
                piercesSusanoo = piercesSusanoo,
                isReflected = true,
                isDot = isDot,
                showPercentLabel = showPercentLabel,
                pctLabelValue = pctLabelValue,
                texts = texts,
                particles = particles,
                nextId = nextId,
                onBonusBurn = onBonusBurn,
                bonusBurnDur = bonusBurnDur
            )
            return 0f.also {
                val updatedJusin = fighters[targetSlot]
                if (updatedJusin != null && reflectedDmg > 0f) {
                    fighters[targetSlot] = updatedJusin.copy(totalDamageDealt = updatedJusin.totalDamageDealt + reflectedDmg.toInt())
                }
            }
        }

        // Compute outgoing modifiers (scale non-percent, non-reflected, non-ultimate damage by 0.45x for 5000 HP)
        var dmg = if (!isPercentDamage && !isReflected && !isUltimate) rawDamage * 0.45f else rawDamage
        if (chaosDamageX2) dmg *= 2f
        if (attacker != null && !isDot && !isReflected) {
            if (attacker.morvaRevived && attacker.characterId == CharacterId.MORVA) dmg *= 1.20f
            if (attacker.kamuiNextDmgBoost) {
                dmg *= 1.30f
                fighters[attackerSlot] = attacker.copy(kamuiNextDmgBoost = false)
                attacker = fighters[attackerSlot]
            }
            if ((attacker?.juubiModeTimer ?: 0f) > 0f) dmg *= 1.40f
            if ((attacker?.sageModeTimer ?: 0f) > 0f) dmg *= 1.30f
        }

        // Target vulnerability modifiers
        if (target.morvaRevived && target.characterId == CharacterId.MORVA) dmg *= 1.25f
        if (target.characterId == CharacterId.DAMAR && target.kodamMode == 0 && target.damarUltTimer <= 0f) dmg *= 1.10f
        if (attacker != null && attacker.characterId == CharacterId.SERA && target.graveLockTimer > 0f) dmg *= 1.30f
        if (target.blueSusanooTimer > 0f && !piercesSusanoo && !isDot) dmg *= 0.60f
        if (target.susanooTimer > 0f && !piercesSusanoo && !isDot) dmg *= 0.70f
        if (target.armorTimer > 0f && !piercesShield && !isDot) dmg *= 0.50f
        if (target.isBlocking && !piercesShield && !isDot && !isPercentDamage && !isExecute) {
            dmg *= GameData.getCharacter(target.characterId).blockDamageFactor
        }

        // Sera Passive: % dmg capped at 100, immune to execute
        var effectiveExecute = isExecute
        if (target.characterId == CharacterId.SERA) {
            if (isPercentDamage && dmg > 150f) {
                dmg = 150f
                texts.add(FloatingText(nextId(), "ANTI VONIS! (MAKS 150)", target.x, 166f, GoldCoin, 0.9f, 0.9f, 0.9f))
            }
            if (effectiveExecute) {
                effectiveExecute = false
                texts.add(FloatingText(nextId(), "KEBAL EKSEKUSI!", target.x, 180f, GoldCoin, 1.0f, 1.0f, 1.0f))
            }
        }

        // Execute check (Morva Ulti: <=15% HP instant kill tuned for 5000 HP)
        if (effectiveExecute && target.hp <= target.maxHp * 0.15f) {
            dmg = target.hp + 999f
            texts.add(FloatingText(nextId(), "EKSEKUSI!", target.x, 182f, Color(0xFFEF4444), 1.45f, 1.3f, 1.3f))
        }

        // === Jusin Karma Mark: Split 50% dmg & 100% burn/effects back to attacker ===
        if (!isReflected && !isDot && attacker != null && attackerSlot != targetSlot && attacker.karmaMarkTimer > 0f) {
            val half = dmg * 0.5f
            dmg = half
            val selfBurn = if (onBonusBurn) attacker.copy(burnTimer = max(attacker.burnTimer, bonusBurnDur)) else attacker
            fighters[attackerSlot] = selfBurn
            texts.add(FloatingText(nextId(), "KARMA 50/50!", attacker.x, 158f, Color(0xFF38BDF8), 0.9f, 0.8f, 0.8f))
            applySmartDamage(
                attackerSlot = targetSlot,
                targetSlot = attackerSlot,
                fighters = fighters,
                rawDamage = half,
                isReflected = true,
                isDot = false,
                texts = texts,
                particles = particles,
                nextId = nextId
            )
            // Reload target in case modified
            target = fighters[targetSlot] ?: return 0f
        } else if (onBonusBurn && !target.isDead && target.sageModeTimer <= 0f && target.damarUltTimer <= 0f) {
            target = target.copy(burnTimer = max(target.burnTimer, bonusBurnDur))
        }

        // Guarantee unblocked non-DoT Ulti hits stay >= 50 HP when raw hit >= 50f
        var totalDealt = dmg.coerceAtLeast(1f)
        if (isUltimate && !isDot && !target.isBlocking && rawDamage >= 50f) {
            totalDealt = totalDealt.coerceAtLeast(50f)
        }

        // Shield absorption (skipped if piercesShield or execute)
        var remaining = totalDealt
        if (!piercesShield && !effectiveExecute) {
            if (target.genericShieldHp > 0f) {
                val absShield = min(target.genericShieldHp, remaining)
                remaining -= absShield
                target = target.copy(genericShieldHp = (target.genericShieldHp - absShield).coerceAtLeast(0f))
            }
            if (remaining > 0f && target.bimoShieldHp > 0f) {
                val absBimo = min(target.bimoShieldHp, remaining)
                remaining -= absBimo
                target = target.copy(bimoShieldHp = (target.bimoShieldHp - absBimo).coerceAtLeast(0f))
            }
        }

        val oldHp = target.hp
        val newHp = (target.hp - remaining).coerceAtLeast(0f)
        val actualHpLost = (oldHp - newHp).toInt()

        // Lethal check: Morva Revive -> Real Death
        if (newHp <= 0f) {
            val canMorvaRevive = target.characterId == CharacterId.MORVA &&
                !target.morvaRevived &&
                !target.isFusion &&
                !target.isCacaSummon &&
                !isAntiReviveLocked(target)
            if (canMorvaRevive) {
                target = target.copy(
                    hp = 1f,
                    morvaRevived = true,
                    morvaRevivingTimer = 1.5f,
                    vx = 0f,
                    vy = 0f,
                    stunTimer = 0f,
                    freezeTimer = 0f,
                    sleepTimer = 0f,
                    action = FighterAction.IDLE
                )
                fighters[targetSlot] = target
                texts.add(FloatingText(nextId(), "BANGKIT DARI KUBUR!", target.x, 178f, Color(0xFFEF4444), 1.35f, 1.5f, 1.5f))
                return remaining
            }
            target = target.copy(hp = 0f, isDead = true, action = FighterAction.FALL)
        } else {
            target = target.copy(hp = newHp, hitFlashTimer = 0.14f)

            // Jusin Passive: >80 dmg heals 30% (CD 5.5s), not during Ulti
            if (target.characterId == CharacterId.JUSIN && target.karmaUltTimer <= 0f &&
                target.karmaPassiveCd <= 0f && remaining > 80f
            ) {
                val healAmt = remaining * 0.30f
                target = healSafe(target, healAmt).copy(karmaPassiveCd = 5.5f)
                texts.add(FloatingText(nextId(), "KARMA +${healAmt.toInt()}", target.x, 152f, Color(0xFF38BDF8), 0.95f, 0.85f, 0.85f))
            }

            // Sera Passive: >150 dmg grants 100 HP shield (CD 6s)
            if (target.characterId == CharacterId.SERA && target.seraShieldCd <= 0f && remaining > 150f) {
                target = addGenericShield(target, 100f, 5.0f).copy(seraShieldCd = 6.0f)
                texts.add(FloatingText(nextId(), "PERISAI +100!", target.x, 154f, GoldCoin, 0.95f, 0.85f, 0.85f))
            }
        }

        // Damar Evil active / Ulti 15% lifesteal + passive burn when Evil inactive
        if (!isReflected && !isDot && attacker != null && attackerSlot != targetSlot && attacker.characterId == CharacterId.DAMAR) {
            var updAtt = fighters[attackerSlot] ?: attacker
            if (updAtt.kodamMode == 0 || updAtt.damarUltTimer > 0f) {
                val steal = remaining * 0.15f
                if (steal >= 1f) updAtt = healSafe(updAtt, steal)
                if (updAtt.damarUltTimer > 0f) {
                    target = if (target.sageModeTimer <= 0f) target.copy(burnTimer = max(target.burnTimer, 2.0f)) else target
                }
            } else {
                // Good active -> Evil inactive applies small burn 8/s for 2s
                target = if (target.sageModeTimer <= 0f) target.copy(burnTimer = max(target.burnTimer, 2.0f)) else target
            }
            fighters[attackerSlot] = updAtt
        }

        fighters[targetSlot] = target

        // Keep attacker's totalDamageDealt synced with exact HP subtracted
        if (attackerSlot in fighters.indices && attackerSlot != targetSlot && actualHpLost > 0) {
            val curAtt = fighters[attackerSlot]
            if (curAtt != null) {
                fighters[attackerSlot] = curAtt.copy(totalDamageDealt = curAtt.totalDamageDealt + actualHpLost)
            }
        }

        // Show floating text matching exact HP subtracted (Morva % label!)
        if (showPercentLabel && pctLabelValue > 0) {
            texts.add(FloatingText(nextId(), "-$actualHpLost ($pctLabelValue%)", target.x, 142f, Color(0xFFEF4444), 1.15f, 0.95f, 0.95f))
        } else if (!isDot) {
            val col = if (isPercentDamage || isUltimate) Color(0xFFEF4444) else Color.White
            texts.add(FloatingText(nextId(), "-$actualHpLost", target.x, 134f, col, if (isUltimate) 1.3f else 1.0f, 0.72f, 0.72f))
        }
        return actualHpLost.toFloat()
    }

    /**
     * Ticks timers, passive regen/chakra, Morva revive explosion, Sera chain poison,
     * Damar merged demon auto-strikes, Madara Gudodama auto-strikes, Obito Shinju drain,
     * Hashirama Buddha multi-hit flurry!
     */
    fun tickAllNewEffects(
        slot: Int,
        fighters: Array<FighterState?>,
        clones: MutableList<CloneEntity>,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>,
        beams: MutableList<BeamEffect>,
        dt: Float,
        chaosDamageX2: Boolean = false,
        nextId: () -> Int
    ) {
        var f = fighters[slot] ?: return
        if (f.isDead) return

        // Tick shared timers
        val prevRevive = f.morvaRevivingTimer
        val prevGenericShield = f.genericShieldTimer
        f = f.copy(
            genericShieldTimer = (f.genericShieldTimer - dt).coerceAtLeast(0f),
            genericShieldHp = if (f.genericShieldTimer - dt <= 0f) 0f else f.genericShieldHp,
            fearTimer = (f.fearTimer - dt).coerceAtLeast(0f),
            sleepTimer = (f.sleepTimer - dt).coerceAtLeast(0f),
            banishTimer = (f.banishTimer - dt).coerceAtLeast(0f),
            kamuiHideTimer = (f.kamuiHideTimer - dt).coerceAtLeast(0f),
            morvaRevivingTimer = (f.morvaRevivingTimer - dt).coerceAtLeast(0f),
            karmaPassiveCd = (f.karmaPassiveCd - dt).coerceAtLeast(0f),
            karmaMarkTimer = (f.karmaMarkTimer - dt).coerceAtLeast(0f),
            karmaUltTimer = (f.karmaUltTimer - dt).coerceAtLeast(0f),
            seraSealTimer = (f.seraSealTimer - dt).coerceAtLeast(0f),
            graveLockTimer = (f.graveLockTimer - dt).coerceAtLeast(0f),
            seraChainTimer = (f.seraChainTimer - dt).coerceAtLeast(0f),
            summonLockTimer = (f.summonLockTimer - dt).coerceAtLeast(0f),
            seraShieldCd = (f.seraShieldCd - dt).coerceAtLeast(0f),
            damarUltTimer = (f.damarUltTimer - dt).coerceAtLeast(0f),
            shinjuUltTimer = (f.shinjuUltTimer - dt).coerceAtLeast(0f),
            blueSusanooTimer = (f.blueSusanooTimer - dt).coerceAtLeast(0f),
            juubiModeTimer = (f.juubiModeTimer - dt).coerceAtLeast(0f),
            mugenMoonTimer = (f.mugenMoonTimer - dt).coerceAtLeast(0f),
            kakashiUpgradeTimer = (f.kakashiUpgradeTimer - dt).coerceAtLeast(0f),
            sageModeTimer = (f.sageModeTimer - dt).coerceAtLeast(0f)
        )

        // Restore Damar pre-ult kodam when ult ends
        if (f.characterId == CharacterId.DAMAR && f.damarUltTimer <= 0f && f.kodamSavedModeBeforeUlt >= 0 && prevGenericShield >= 0f && f.damarUltStrikeAcc > 0f) {
            f = f.copy(kodamMode = f.kodamSavedModeBeforeUlt, damarUltStrikeAcc = 0f)
        }

        // Morva revive completion -> HP 60%, graveyard explosion 75 dmg + slow 1.5s
        if (prevRevive > 0f && f.morvaRevivingTimer <= 0f && f.characterId == CharacterId.MORVA) {
            f = f.copy(hp = f.maxHp * 0.60f)
            fighters[slot] = f
            texts.add(FloatingText(nextId(), "MORVA BANGKIT! (60% HP)", f.x, 180f, Color(0xFFEF4444), 1.3f, 1.4f, 1.4f))
            repeat(26) {
                val a = Random.nextFloat() * 6.28f
                particles.add(Particle(f.x, 22f, cos(a) * 180f, abs(sin(a)) * 220f, Color(0xFF7F1D1D), 7f, 0.7f, 0.7f, isDebris = true))
            }
            for (ei in fighters.indices) {
                val e = fighters[ei] ?: continue
                if (e.team != f.team && !e.isDead && abs(e.x - f.x) < 230f) {
                    applySmartDamage(slot, ei, fighters, 75f, texts = texts, particles = particles, nextId = nextId)
                    val updE = fighters[ei]
                    if (updE != null && !updE.isDead && updE.sageModeTimer <= 0f) {
                        fighters[ei] = HeroKitExtensions.applySlowSafe(updE, 1.5f)
                    }
                }
            }
            f = fighters[slot] ?: return
        }

        // Morva angel CD starts ONLY after both angels disappear
        if (f.characterId == CharacterId.MORVA && f.morvaAngelCdPending) {
            val hasAngel = clones.any { it.ownerSlot == slot && it.kind == "MORVA_ANGEL" }
            if (!hasAngel) {
                f = f.copy(morvaAngelCdPending = false, skill2Cooldown = 7.0f)
            }
        }
        // Passive heal & energy ticks
        var healAcc = f.passiveHealAcc
        var energyAcc = f.passiveEnergyAcc
        when (f.characterId) {
            CharacterId.DAMAR -> {
                val hRate = when {
                    f.damarUltTimer > 0f -> 28f
                    f.kodamMode == 1 -> 18f
                    else -> 10f // inactive Good kodam helps!
                }
                healAcc += hRate * dt
            }
            CharacterId.JUSIN -> {
                if (f.karmaUltTimer > 0f) healAcc += 20f * dt
            }
            else -> {}
        }
        if (healAcc >= 1f) {
            val h = healAcc.toInt().toFloat()
            healAcc -= h
            f = healSafe(f, h)
        }
        if (energyAcc >= 1f) {
            val e = energyAcc.toInt().toFloat()
            energyAcc -= e
            f = addEnergySafe(f, e)
        }
        f = f.copy(passiveHealAcc = healAcc, passiveEnergyAcc = energyAcc)

        // Sera Ulti Chain poison: 70 dmg/s for 6s (total 600 + 420 = 1020 dmg!)
        if (f.seraChainTimer > 0f) {
            var acc = f.seraChainTickAcc + dt
            if (acc >= 1.0f) {
                acc -= 1.0f
                val casterSlot = if (f.seraChainBySlot in fighters.indices) f.seraChainBySlot else -1
                fighters[slot] = f.copy(seraChainTickAcc = acc)
                val lost = applySmartDamage(casterSlot, slot, fighters, 60f, isDot = true, isUltimate = true, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                texts.add(FloatingText(nextId(), "-${lost.toInt()}", f.x, 140f, Color(0xFFFDE047), 0.95f, 0.65f, 0.65f))
                f = fighters[slot] ?: return
            } else {
                f = f.copy(seraChainTickAcc = acc)
            }
        }

        // Sleep Mugen Tsukuyomi DoT: 40 dmg/s
        if (f.sleepTimer > 0f) {
            var acc = f.poisonTickAcc + dt
            if (acc >= 1.0f) {
                acc -= 1.0f
                fighters[slot] = f.copy(poisonTickAcc = acc)
                val lost = applySmartDamage(-1, slot, fighters, 40f, isDot = true, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                texts.add(FloatingText(nextId(), "ZZZ -${lost.toInt()}", f.x, 146f, Color(0xFFDC2626), 0.95f, 0.7f, 0.7f))
                f = fighters[slot] ?: return
            } else {
                f = f.copy(poisonTickAcc = acc)
            }
        }

        // Damar Ulti merged demon auto-strike every 2s for 200 dmg (5 hits = 1000 dmg!)
        if (f.characterId == CharacterId.DAMAR && f.damarUltTimer > 0f) {
            var acc = f.damarUltStrikeAcc + dt
            if (acc >= 2.0f) {
                acc -= 2.0f
                val tgt = nearestEnemySlot(slot, fighters)
                if (tgt != null) {
                    val te = fighters[tgt]!!
                    beams.add(BeamEffect(f.x, f.y + 82f, te.x, te.y + 44f, Color(0xFFEF4444), 10f, 0.25f, 0.25f))
                    fighters[slot] = f.copy(damarUltStrikeAcc = acc)
                    applySmartDamage(slot, tgt, fighters, 200f, isUltimate = true, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                    f = fighters[slot] ?: return
                } else f = f.copy(damarUltStrikeAcc = acc)
            } else {
                f = f.copy(damarUltStrikeAcc = acc)
            }
        }

        fighters[slot] = f
    }

    /**
     * Kept as no-op after collab hero removal.
     */
    fun notifyEnemySkillUsed(
        casterSlot: Int,
        skillSlot: Int,
        fighters: Array<FighterState?>,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ) {
        // No-op
    }

    /**
     * Kept as no-op after collab hero removal.
     */
    fun castKakashiCopiedSkill(
        slot: Int,
        fighters: Array<FighterState?>,
        clones: MutableList<CloneEntity>,
        projectiles: MutableList<ArenaProjectile>,
        beams: MutableList<BeamEffect>,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ): Boolean = false

    /**
     * Handles Skill 1 / 2 / 3 for all 8 new characters (and Kakashi copies!).
     */
    fun handleNewHeroSkill(
        slot: Int,
        skillSlot: Int,
        asCharOverride: CharacterId? = null,
        dmgMultOverride: Float = 1.0f,
        fighters: Array<FighterState?>,
        clones: MutableList<CloneEntity>,
        projectiles: MutableList<ArenaProjectile>,
        beams: MutableList<BeamEffect>,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>,
        chaosDamageX2: Boolean = false,
        nextId: () -> Int
    ): Boolean {
        var f = fighters[slot] ?: return false
        val charId = asCharOverride ?: f.characterId
        if (charId !in NEW_EIGHT_SET) return false
        val tgt = nearestEnemySlot(slot, fighters) ?: return false
        val target = fighters[tgt] ?: return false
        val mult = dmgMultOverride * (if (f.characterId == CharacterId.DAMAR && f.kodamEmpowered) 1.5f else 1f)
        val isCopy = asCharOverride != null

        when (charId) {
            CharacterId.MORVA -> when (skillSlot) {
                1 -> { // Tangan Kubur: 4% max HP (200 dmg vs 5000 HP, cap 220)
                    val raw = min(target.maxHp * 0.04f, 220f) * dmgMultOverride
                    beams.add(BeamEffect(target.x, 0f, target.x, 120f, Color(0xFF334155), 28f, 0.35f, 0.35f))
                    applySmartDamage(slot, tgt, fighters, raw, isPercentDamage = true, showPercentLabel = true, pctLabelValue = 4, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                    if (!isCopy) f = fighters[slot]!!.copy(skill1Cooldown = 5.0f, morvaAngelDmgDealtPct = f.morvaAngelDmgDealtPct)
                }
                2 -> { // Panggil 2 Malaikat Maut (HP 180, 7s, 1%/hit max 9%)
                    if (f.summonLockTimer > 0f && !isCopy) {
                        texts.add(FloatingText(nextId(), "SUMMON TERKUNCI!", f.x, 160f, GoldCoin, 1.0f, 0.9f, 0.9f))
                        return true
                    }
                    if (clones.any { it.ownerSlot == slot && it.kind == "MORVA_ANGEL" }) return true
                    repeat(2) { idx ->
                        clones.add(
                            CloneEntity(
                                id = nextId(), x = f.x + (if (idx == 0) -36f else 36f), y = 78f + idx * 14f,
                                vx = 0f, vy = 0f, facing = f.facing, ownerSlot = slot, ownerTeam = f.team,
                                color = Color(0xFFEF4444), life = 7.0f, maxLife = 7.0f,
                                kind = "MORVA_ANGEL", hp = 180f, maxHp = 180f, attackCooldown = 0.7f,
                                displayName = "Malaikat"
                            )
                        )
                    }
                    texts.add(FloatingText(nextId(), "MALAIKAT MAUT!", f.x, 168f, Color(0xFFEF4444), 1.15f, 1.0f, 1.0f))
                    if (!isCopy) f = f.copy(morvaAngelCdPending = true, morvaAngelDmgDealtPct = 0f, skill2Cooldown = 0.2f)
                }
                3 -> { // Sedot Nyawa: 220 * 0.45 = 99 dmg, heal 160 HP
                    beams.add(BeamEffect(target.x, target.y + 44f, f.x, f.y + 44f, Color(0xFFDC2626), 14f, 0.38f, 0.38f))
                    applySmartDamage(slot, tgt, fighters, 220f * dmgMultOverride, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                    f = healSafe(fighters[slot] ?: return true, 160f)
                    texts.add(FloatingText(nextId(), "+160 HP", f.x, 152f, Color(0xFF4ADE80), 1.0f, 0.85f, 0.85f))
                    if (!isCopy) f = f.copy(skill3Cooldown = 6.0f)
                }
            }

            CharacterId.JUSIN -> when (skillSlot) {
                1 -> { // Pecahan Cermin: 170 dmg (220 +3s mark if marked!)
                    val marked = target.karmaMarkTimer > 0f
                    val dmg = (if (marked) 220f else 170f) * dmgMultOverride
                    projectiles.add(
                        ArenaProjectile(
                            id = nextId(), kind = ProjectileKind.MIRROR_SHARD, ownerSlot = slot, ownerTeam = f.team,
                            x = f.x + f.facing * 26f, y = f.y + 44f, vx = f.facing * 560f,
                            damage = dmg, color = Color(0xFF38BDF8), radius = 16f, life = 2.0f
                        )
                    )
                    if (marked) {
                        fighters[tgt] = target.copy(karmaMarkTimer = target.karmaMarkTimer + 3.0f)
                        texts.add(FloatingText(nextId(), "MARK +3 DTK!", target.x, 162f, Color(0xFF38BDF8), 1.0f, 0.9f, 0.9f))
                    }
                    if (!isCopy) f = f.copy(skill1Cooldown = 4.0f)
                }
                2 -> { // Tarikan Karma: pull (not boss!), 80 dmg, mark 6s
                    if (!isBoss(target)) {
                        val pullX = (f.x + f.facing * 62f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
                        fighters[tgt] = target.copy(x = pullX, karmaMarkTimer = 6.0f)
                    } else {
                        fighters[tgt] = target.copy(karmaMarkTimer = 6.0f)
                    }
                    beams.add(BeamEffect(f.x, f.y + 44f, target.x, target.y + 44f, Color(0xFFE2E8F0), 8f, 0.28f, 0.28f, isWhip = true))
                    applySmartDamage(slot, tgt, fighters, 80f * dmgMultOverride, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                    texts.add(FloatingText(nextId(), "TARIKAN KARMA!", target.x, 166f, Color(0xFF38BDF8), 1.1f, 1.0f, 1.0f))
                    if (!isCopy) f = fighters[slot]!!.copy(skill2Cooldown = 7.0f)
                }
                3 -> { // Langkah Cermin: teleport behind + clone 80 dmg (3s) + shield 180 (4s)
                    val oldX = f.x
                    val behindX = (target.x - target.facing * 68f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
                    clones.add(
                        CloneEntity(
                            id = nextId(), x = oldX, y = 0f, vx = 0f, vy = 0f, facing = f.facing,
                            ownerSlot = slot, ownerTeam = f.team, color = Color(0xFFCBD5E1),
                            life = 3.0f, maxLife = 3.0f, kind = "JUSIN_CLONE", hp = 40f, maxHp = 40f,
                            damage = 80f * dmgMultOverride, attackCooldown = 0.45f, displayName = "Bayangan"
                        )
                    )
                    f = addGenericShield(f.copy(x = behindX, facing = if (behindX < target.x) 1 else -1), 180f, 4.0f)
                    texts.add(FloatingText(nextId(), "LANGKAH CERMIN!", f.x, 162f, Color(0xFF38BDF8), 1.0f, 0.85f, 0.85f))
                    if (!isCopy) f = f.copy(skill3Cooldown = 7.0f)
                }
            }

            CharacterId.SERA -> when (skillSlot) {
                1 -> { // Rantai Segel: 160 dmg + seal 7s
                    fighters[tgt] = target.copy(seraSealTimer = 7.0f)
                    beams.add(BeamEffect(f.x, f.y + 44f, target.x, target.y + 44f, GoldCoin, 10f, 0.35f, 0.35f, isWhip = true))
                    applySmartDamage(slot, tgt, fighters, 160f * dmgMultOverride, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                    texts.add(FloatingText(nextId(), "SEGEL 7 DTK!", target.x, 166f, GoldCoin, 1.05f, 1.0f, 1.0f))
                    if (!isCopy) f = fighters[slot]!!.copy(skill1Cooldown = 6.0f)
                }
                2 -> { // Lentera Jiwa: 170 dmg + slow 50% 3s + remove ALL enemy summons (+80 HP each!)
                    applySmartDamage(slot, tgt, fighters, 170f * dmgMultOverride, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                    val updT = fighters[tgt]
                    if (updT != null && !updT.isDead) {
                        fighters[tgt] = HeroKitExtensions.applySlowSafe(updT, 3.0f)
                    }
                    val removedCount = clones.count { it.ownerTeam != f.team && it.kind in SUMMON_KINDS }
                    clones.removeAll { it.ownerTeam != f.team && it.kind in SUMMON_KINDS }
                    f = fighters[slot] ?: return true
                    if (removedCount > 0) {
                        val h = removedCount * 80f
                        f = healSafe(f, h)
                        texts.add(FloatingText(nextId(), "HAPUS $removedCount SUMMON (+${h.toInt()} HP)", f.x, 174f, Color(0xFFFDE047), 1.15f, 1.2f, 1.2f))
                    }
                    if (!isCopy) f = f.copy(skill2Cooldown = 9.0f)
                }
                3 -> { // Kunci Kubur: mark 10s (+30% dmg from Sera, anti-revive, anti-Kamui)
                    fighters[tgt] = target.copy(graveLockTimer = 10.0f, graveLockBySlot = slot)
                    texts.add(FloatingText(nextId(), "KUNCI KUBUR!", target.x, 170f, Color(0xFFFDE047), 1.15f, 1.2f, 1.2f))
                    if (!isCopy) f = f.copy(skill3Cooldown = 10.0f)
                }
            }

            CharacterId.DAMAR -> when (skillSlot) {
                1 -> {
                    if (f.kodamMode == 0 || f.damarUltTimer > 0f) { // Evil: 210 + burn 20/s x 3s
                        applySmartDamage(slot, tgt, fighters, 210f * mult, onBonusBurn = true, bonusBurnDur = 3.0f, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                        texts.add(FloatingText(nextId(), "RANGGA SERANG!", target.x, 162f, RakaFlame, 1.05f, 0.9f, 0.9f))
                    } else { // Good: 140 dmg + heal 150 HP (225 if empowered!)
                        applySmartDamage(slot, tgt, fighters, 140f * mult, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                        val healAmt = 150f * mult
                        f = healSafe(fighters[slot] ?: return true, healAmt)
                        texts.add(FloatingText(nextId(), "SINTA +${healAmt.toInt()} HP", f.x, 162f, Color(0xFF4ADE80), 1.05f, 0.9f, 0.9f))
                    }
                    if (!isCopy) f = fighters[slot]!!.copy(kodamEmpowered = false, skill1Cooldown = 5.0f)
                }
                2 -> {
                    if (f.kodamMode == 0) { // Evil: 180 dmg + fear 2s (no fear on boss!)
                        applySmartDamage(slot, tgt, fighters, 180f * mult, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                        val updT = fighters[tgt]
                        if (updT != null && !updT.isDead && !isBoss(updT)) {
                            fighters[tgt] = updT.copy(fearTimer = 2.0f)
                            texts.add(FloatingText(nextId(), "TAKUT!", updT.x, 166f, Color(0xFFEF4444), 1.1f, 0.9f, 0.9f))
                        }
                    } else { // Good: shield 280 HP (4s) + ally 150 HP in 2v2!
                        f = addGenericShield(f, 280f * mult, 4.0f)
                        texts.add(FloatingText(nextId(), "PERISAI CAHAYA!", f.x, 162f, Color.White, 1.05f, 0.9f, 0.9f))
                        for (ai in fighters.indices) {
                            val ally = fighters[ai]
                            if (ally != null && ai != slot && ally.team == f.team && !ally.isDead) {
                                fighters[ai] = addGenericShield(ally, 150f * mult, 4.0f)
                            }
                        }
                    }
                    if (!isCopy) f = f.copy(kodamEmpowered = false, skill2Cooldown = 8.0f)
                }
                3 -> { // Ganti Kodam (CD 2s): empower next skill +50% + 1s stun immunity + cleanse if switching to Good
                    val nextMode = if (f.kodamMode == 0) 1 else 0
                    val base = if (nextMode == 1) applyCleanse(f) else f
                    f = base.copy(
                        kodamMode = nextMode,
                        kodamEmpowered = true,
                        passiveCooldownTimer = 1.0f, // 1s stun immunity!
                        skill3Cooldown = 2.0f
                    )
                    val label = if (nextMode == 0) "KODAM: RANGGA!" else "KODAM: SINTA!"
                    val col = if (nextMode == 0) RakaFlame else Color(0xFFF8FAFC)
                    texts.add(FloatingText(nextId(), label, f.x, 166f, col, 1.1f, 0.95f, 0.95f))
                }
            }

            else -> return false
        }

        fighters[slot] = f
        return true
    }

    /**
     * Handles Ultimates for all 8 new characters!
     */
    fun handleNewHeroUltimate(
        slot: Int,
        fighters: Array<FighterState?>,
        clones: MutableList<CloneEntity>,
        projectiles: MutableList<ArenaProjectile>,
        beams: MutableList<BeamEffect>,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>,
        chaosDamageX2: Boolean = false,
        nextId: () -> Int
    ): Boolean {
        var f = fighters[slot] ?: return false
        if (f.characterId !in NEW_EIGHT_SET) return false
        val tgt = nearestEnemySlot(slot, fighters) ?: return false
        val target = fighters[tgt] ?: return false

        when (f.characterId) {
            CharacterId.MORVA -> { // VONIS KEMATIAN: 20% max HP (1000 dmg vs 5000 HP) + execute if <=15% HP!
                val raw = target.maxHp * 0.20f
                beams.add(BeamEffect(target.x - 40f, 180f, target.x + 40f, 10f, Color(0xFFEF4444), 26f, 0.55f, 0.55f))
                applySmartDamage(slot, tgt, fighters, raw, isPercentDamage = true, isExecute = true, showPercentLabel = true, pctLabelValue = 20, isUltimate = true, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
            }
            CharacterId.JUSIN -> { // CERMIN KARMA: 10s meditate reflect 100% + 20 HP/s
                f = f.copy(karmaUltTimer = 10.0f, vx = 0f, vy = 0f)
                fighters[slot] = f
                texts.add(FloatingText(nextId(), "CERMIN KARMA (10 DTK)!", f.x, 182f, Color(0xFF38BDF8), 1.3f, 1.5f, 1.5f))
            }
            CharacterId.SERA -> { // RANTAI GERBANG: 480 raw (624 w/ graveLock +30%) + 6s chain (60 raw = 78/s w/ graveLock, total ~1014-1092!) + hard stun + seal + summon lock + 200 shield
                f = addGenericShield(f, 200f, 6.0f)
                fighters[slot] = f
                var updT = target.copy(
                    seraChainTimer = 6.0f,
                    seraChainBySlot = slot,
                    seraChainTickAcc = 0f,
                    seraSealTimer = max(target.seraSealTimer, 6.0f),
                    graveLockTimer = max(target.graveLockTimer, 6.0f),
                    summonLockTimer = 10.0f
                )
                fighters[tgt] = updT
                // Remove summons of this target
                clones.removeAll { it.ownerSlot == tgt && it.kind in SUMMON_KINDS }
                applySmartDamage(slot, tgt, fighters, 480f, isUltimate = true, chaosDamageX2 = chaosDamageX2, texts = texts, particles = particles, nextId = nextId)
                updT = fighters[tgt] ?: return true
                if (!updT.isDead && !isBoss(updT)) {
                    fighters[tgt] = applyStunSmart(updT, 2.0f, isHardStun = true, texts, particles, nextId)
                }
                texts.add(FloatingText(nextId(), "RANTAI GERBANG!", target.x, 182f, GoldCoin, 1.3f, 1.4f, 1.4f))
            }
            CharacterId.DAMAR -> { // DUA IBLIS BERSATU: 10s merged demon (5 strikes x 200 = 1000 dmg)!
                f = addGenericShield(
                    f.copy(
                        kodamSavedModeBeforeUlt = f.kodamMode,
                        damarUltTimer = 10.0f,
                        damarUltStrikeAcc = 0.25f
                    ), 250f, 10.0f
                )
                f = applyCleanse(f)
                fighters[slot] = f
                texts.add(FloatingText(nextId(), "DUA IBLIS BERSATU!", f.x, 182f, Color(0xFFFF3B4E), 1.3f, 1.4f, 1.4f))
            }
            else -> return false
        }
        return true
    }

    /**
     * AI helper for the new 8 heroes & countering Jusin Ulti!
     */
    fun filterInputAgainstJusinUlt(slot: Int, fighters: Array<FighterState?>, input: BattleInput): BattleInput {
        val f = fighters[slot] ?: return input
        val tgt = nearestEnemySlot(slot, fighters) ?: return input
        val target = fighters[tgt] ?: return input
        // If target is Jusin meditating -> stop attacking! Step back and wait!
        if (target.characterId == CharacterId.JUSIN && target.karmaUltTimer > 0f) {
            val away = if (f.x < target.x) -0.7f else 0.7f
            return BattleInput(moveX = away, blockHeld = true)
        }
        return input
    }

    fun pickSmartDamarInput(f: FighterState, rawInput: BattleInput): BattleInput {
        if (f.characterId != CharacterId.DAMAR || f.damarUltTimer > 0f || f.skill3Cooldown > 0f) return rawInput
        val hpRatio = f.hp / f.maxHp.coerceAtLeast(1f)
        // Low HP & Evil -> switch to Good! Healthy & Good -> switch to Evil!
        if (hpRatio < 0.45f && f.kodamMode == 0) return rawInput.copy(skill3Pressed = true)
        if (hpRatio > 0.70f && f.kodamMode == 1) return rawInput.copy(skill3Pressed = true)
        return rawInput
    }

    private fun nearestEnemySlot(slot: Int, fighters: Array<FighterState?>): Int? {
        val me = fighters[slot] ?: return null
        var best: Int? = null
        var bestDist = Float.MAX_VALUE
        for (i in fighters.indices) {
            val e = fighters[i] ?: continue
            if (e.team == me.team || e.isDead || isUntargetable(e)) continue
            // If enemy Jusin is meditating & another non-Jusin enemy is alive, prefer the other!
            val dist = abs(e.x - me.x) + if (e.characterId == CharacterId.JUSIN && e.karmaUltTimer > 0f) 9000f else 0f
            if (dist < bestDist) {
                bestDist = dist
                best = i
            }
        }
        return best
    }
}
