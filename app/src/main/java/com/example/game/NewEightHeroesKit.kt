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
 * Combat logic, passives, counters, summons, and ultimates for the 8 new heroes:
 * MORVA, JUSIN, SERA, DAMAR, OBITO, MADARA, KAKASHI, HASHIRAMA.
 */
object NewEightHeroesKit {

    const val WORLD_MIN_X = 76f
    const val WORLD_MAX_X = 924f

    val NEW_EIGHT_SET = setOf(
        CharacterId.MORVA, CharacterId.JUSIN, CharacterId.SERA, CharacterId.DAMAR,
        CharacterId.OBITO, CharacterId.MADARA, CharacterId.KAKASHI, CharacterId.HASHIRAMA
    )

    val SUMMON_KINDS = setOf(
        "MORVA_ANGEL", "CACA_SUMMON", "ZETSU_PUTIH", "MADARA_CLONE", "WOOD_GOLEM"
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
     * Triggers Obito passive Kamui Escape if available and not locked by Sera.
     */
    fun tryObitoKamuiEscape(
        f: FighterState,
        isLowHpTrigger: Boolean,
        texts: MutableList<FloatingText>,
        particles: MutableList<Particle>,
        nextId: () -> Int
    ): FighterState? {
        if (f.characterId != CharacterId.OBITO || f.isDead) return null
        if (f.obitoKamuiCharges <= 0 || f.kamuiHideTimer > 0f) return null
        if (isAntiKamuiLocked(f)) return null
        if (isLowHpTrigger && f.obitoLowHpKamuiUsed) return null

        val nextHp = if (isLowHpTrigger) max(f.hp, 300f).coerceAtMost(f.maxHp) else f.hp
        val cleansed = applyCleanse(f).copy(
            hp = nextHp,
            obitoKamuiCharges = (f.obitoKamuiCharges - 1).coerceAtLeast(0),
            obitoLowHpKamuiUsed = f.obitoLowHpKamuiUsed || isLowHpTrigger,
            kamuiHideTimer = 1.5f,
            kamuiNextDmgBoost = true,
            vx = 0f,
            vy = 0f,
            action = FighterAction.DASH
        )
        val shielded = addGenericShield(cleansed, 100f, 3.0f)
        val label = if (isLowHpTrigger) "KAMUI! (+300 HP)" else "KAMUI KABUR! (${shielded.obitoKamuiCharges}/3)"
        texts.add(FloatingText(nextId(), label, f.x, 164f, Color(0xFFFF7A00), 1.25f, 1.3f, 1.3f))
        repeat(16) {
            val a = Random.nextFloat() * 6.28f
            particles.add(Particle(f.x, f.y + 42f, cos(a) * 140f, sin(a) * 140f, Color(0xFFEA580C), 5f, 0.55f, 0.55f))
        }
        return shielded
    }

    /**
     * Cancels Jusin's meditating ultimate if hit by hard stun (Sera Ulti stun, Kakashi Giant Dog, Kakashi Kamui).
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
     * Applies stun safely considering Juubi/Sage/DamarUlt stun immunity and Obito Kamui Escape.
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
        // Obito passive Kamui Escape vs stun!
        val escaped = tryObitoKamuiEscape(target, isLowHpTrigger = false, texts, particles, nextId)
        if (escaped != null) return escaped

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
        bonusBurnDur: Float = 0f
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

        // Compute outgoing modifiers
        var dmg = rawDamage
        if (attacker != null && !isDot && !isReflected) {
            if (attacker.morvaRevived && attacker.characterId == CharacterId.MORVA) dmg *= 1.30f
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
            if (isPercentDamage && dmg > 100f) {
                dmg = 100f
                texts.add(FloatingText(nextId(), "ANTI VONIS! (MAKS 100)", target.x, 166f, GoldCoin, 0.9f, 0.9f, 0.9f))
            }
            if (effectiveExecute) {
                effectiveExecute = false
                texts.add(FloatingText(nextId(), "KEBAL EKSEKUSI!", target.x, 180f, GoldCoin, 1.0f, 1.0f, 1.0f))
            }
        }

        // Execute check (Morva Ulti: <=35% HP instant kill)
        if (effectiveExecute && target.hp <= target.maxHp * 0.35f) {
            // Check Obito Kamui escape before executing
            val escaped = tryObitoKamuiEscape(target, isLowHpTrigger = false, texts, particles, nextId)
            if (escaped != null) {
                fighters[targetSlot] = escaped
                return 0f
            }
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

        val totalDealt = dmg.coerceAtLeast(1f)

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

        val newHp = (target.hp - remaining).coerceAtLeast(0f)

        // Obito low HP < 50 Kamui Escape (1x, counts against 3 charges)
        if (target.characterId == CharacterId.OBITO && newHp > 0f && newHp < 50f) {
            val escaped = tryObitoKamuiEscape(target.copy(hp = newHp), isLowHpTrigger = true, texts, particles, nextId)
            if (escaped != null) {
                fighters[targetSlot] = escaped
                return remaining
            }
        }

        // Lethal check: Obito Kamui Escape -> Morva Revive -> Real Death
        if (newHp <= 0f) {
            val obitoSaved = tryObitoKamuiEscape(target, isLowHpTrigger = false, texts, particles, nextId)
            if (obitoSaved != null) {
                fighters[targetSlot] = obitoSaved
                return remaining
            }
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

            // Jusin Passive: >80 dmg heals 50% (CD 4s), not during Ulti
            if (target.characterId == CharacterId.JUSIN && target.karmaUltTimer <= 0f &&
                target.karmaPassiveCd <= 0f && remaining > 80f
            ) {
                val healAmt = remaining * 0.5f
                target = healSafe(target, healAmt).copy(karmaPassiveCd = 4.0f)
                texts.add(FloatingText(nextId(), "KARMA +${healAmt.toInt()}", target.x, 152f, Color(0xFF38BDF8), 0.95f, 0.85f, 0.85f))
            }

            // Sera Passive: >150 dmg grants 120 HP shield (CD 5s)
            if (target.characterId == CharacterId.SERA && target.seraShieldCd <= 0f && remaining > 150f) {
                target = addGenericShield(target, 120f, 5.0f).copy(seraShieldCd = 5.0f)
                texts.add(FloatingText(nextId(), "PERISAI +120!", target.x, 154f, GoldCoin, 0.95f, 0.85f, 0.85f))
            }
        }

        // Damar Evil active / Ulti 30% lifesteal + passive burn when Evil inactive
        if (!isReflected && !isDot && attacker != null && attackerSlot != targetSlot && attacker.characterId == CharacterId.DAMAR) {
            var updAtt = fighters[attackerSlot] ?: attacker
            if (updAtt.kodamMode == 0 || updAtt.damarUltTimer > 0f) {
                val steal = remaining * 0.30f
                if (steal >= 1f) updAtt = healSafe(updAtt, steal)
                if (updAtt.damarUltTimer > 0f) {
                    target = if (target.sageModeTimer <= 0f) target.copy(burnTimer = max(target.burnTimer, 2.0f)) else target
                }
            } else {
                // Good active -> Evil inactive applies small burn 10/s for 2s
                target = if (target.sageModeTimer <= 0f) target.copy(burnTimer = max(target.burnTimer, 2.0f)) else target
            }
            fighters[attackerSlot] = updAtt
        }

        fighters[targetSlot] = target

        // Show floating text (Morva % label!)
        if (showPercentLabel && pctLabelValue > 0) {
            texts.add(FloatingText(nextId(), "-${remaining.toInt()} ($pctLabelValue%)", target.x, 142f, Color(0xFFEF4444), 1.15f, 0.95f, 0.95f))
        } else if (!isDot) {
            val col = if (isPercentDamage) Color(0xFFEF4444) else Color.White
            texts.add(FloatingText(nextId(), "-${remaining.toInt()}", target.x, 134f, col, 1.0f, 0.72f, 0.72f))
        }
        return remaining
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

        // Morva revive completion -> HP 100%, graveyard explosion 100 dmg + 40% slow 2s
        if (prevRevive > 0f && f.morvaRevivingTimer <= 0f && f.characterId == CharacterId.MORVA) {
            f = f.copy(hp = f.maxHp)
            fighters[slot] = f
            texts.add(FloatingText(nextId(), "MORVA BANGKIT! (100% HP)", f.x, 180f, Color(0xFFEF4444), 1.3f, 1.4f, 1.4f))
            repeat(26) {
                val a = Random.nextFloat() * 6.28f
                particles.add(Particle(f.x, 22f, cos(a) * 180f, abs(sin(a)) * 220f, Color(0xFF7F1D1D), 7f, 0.7f, 0.7f, isDebris = true))
            }
            for (ei in fighters.indices) {
                val e = fighters[ei] ?: continue
                if (e.team != f.team && !e.isDead && abs(e.x - f.x) < 230f) {
                    applySmartDamage(slot, ei, fighters, 100f, texts = texts, particles = particles, nextId = nextId)
                    val updE = fighters[ei]
                    if (updE != null && !updE.isDead && updE.sageModeTimer <= 0f) {
                        fighters[ei] = HeroKitExtensions.applySlowSafe(updE, 2.0f)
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
        // Obito Zetsu CD starts ONLY after Zetsu disappears
        if (f.characterId == CharacterId.OBITO && f.obitoZetsuCdPending) {
            val hasZetsu = clones.any { it.ownerSlot == slot && it.kind == "ZETSU_PUTIH" }
            if (!hasZetsu) {
                f = f.copy(obitoZetsuCdPending = false, skill2Cooldown = 6.0f)
            }
        }

        // Passive heal & energy ticks
        var healAcc = f.passiveHealAcc
        var energyAcc = f.passiveEnergyAcc
        when (f.characterId) {
            CharacterId.MADARA -> {
                val hRate = if (f.juubiModeTimer > 0f) 47f else 12f // 12 + 35 in Juubi!
                healAcc += hRate * dt
                energyAcc += 2.0f * dt // 2%/s even in Juubi mode
            }
            CharacterId.HASHIRAMA -> {
                val hRate = if (f.sageModeTimer > 0f) 50f else 20f // 20 + 30 in Sage!
                healAcc += hRate * dt
                energyAcc += 1.5f * dt
            }
            CharacterId.DAMAR -> {
                val hRate = when {
                    f.damarUltTimer > 0f -> 40f
                    f.kodamMode == 1 -> 30f
                    else -> 15f // inactive Good kodam helps!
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

        // Sera Ulti Chain poison: 45 dmg/s for 6s
        if (f.seraChainTimer > 0f) {
            var acc = f.seraChainTickAcc + dt
            if (acc >= 1.0f) {
                acc -= 1.0f
                val casterSlot = if (f.seraChainBySlot in fighters.indices) f.seraChainBySlot else -1
                fighters[slot] = f.copy(seraChainTickAcc = acc)
                applySmartDamage(casterSlot, slot, fighters, 45f, isDot = true, texts = texts, particles = particles, nextId = nextId)
                texts.add(FloatingText(nextId(), "-45", f.x, 140f, Color(0xFFFDE047), 0.9f, 0.65f, 0.65f))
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
                applySmartDamage(-1, slot, fighters, 40f, isDot = true, texts = texts, particles = particles, nextId = nextId)
                texts.add(FloatingText(nextId(), "ZZZ -40", f.x, 146f, Color(0xFFDC2626), 0.95f, 0.7f, 0.7f))
                f = fighters[slot] ?: return
            } else {
                f = f.copy(poisonTickAcc = acc)
            }
        }

        // Damar Ulti merged demon auto-strike every 2s for 100 dmg (5 hits)
        if (f.characterId == CharacterId.DAMAR && f.damarUltTimer > 0f) {
            var acc = f.damarUltStrikeAcc + dt
            if (acc >= 2.0f) {
                acc -= 2.0f
                val tgt = nearestEnemySlot(slot, fighters)
                if (tgt != null) {
                    val te = fighters[tgt]!!
                    beams.add(BeamEffect(f.x, f.y + 82f, te.x, te.y + 44f, Color(0xFFEF4444), 10f, 0.25f, 0.25f))
                    fighters[slot] = f.copy(damarUltStrikeAcc = acc)
                    applySmartDamage(slot, tgt, fighters, 100f, texts = texts, particles = particles, nextId = nextId)
                    f = fighters[slot] ?: return
                } else f = f.copy(damarUltStrikeAcc = acc)
            } else {
                f = f.copy(damarUltStrikeAcc = acc)
            }
        }

        // Madara Juubi Gudodama auto-strike every 2s for 90 dmg (prioritizes Hashirama Wood Golem!)
        if (f.characterId == CharacterId.MADARA && f.juubiModeTimer > 0f) {
            var acc = f.juubiGudodamaAcc + dt
            if (acc >= 2.0f) {
                acc -= 2.0f
                val golemIdx = clones.indexOfFirst { it.ownerTeam != f.team && it.kind == "WOOD_GOLEM" }
                if (golemIdx >= 0) {
                    val g = clones[golemIdx]
                    beams.add(BeamEffect(f.x, f.y + 92f, g.x, g.y + 44f, Color(0xFF0F172A), 14f, 0.25f, 0.25f))
                    val nextHp = g.hp - 90f
                    if (nextHp <= 0f) clones.removeAt(golemIdx) else clones[golemIdx] = g.copy(hp = nextHp, hitFlashTimer = 0.15f)
                    texts.add(FloatingText(nextId(), "TAMENG GOLEM -90", g.x, 148f, Color(0xFF4ADE80), 0.9f, 0.7f, 0.7f))
                    f = f.copy(juubiGudodamaAcc = acc)
                } else {
                    val tgt = nearestEnemySlot(slot, fighters)
                    if (tgt != null) {
                        val te = fighters[tgt]!!
                        beams.add(BeamEffect(f.x, f.y + 92f, te.x, te.y + 42f, Color(0xFF0F172A), 14f, 0.25f, 0.25f))
                        fighters[slot] = f.copy(juubiGudodamaAcc = acc)
                        applySmartDamage(slot, tgt, fighters, 90f, texts = texts, particles = particles, nextId = nextId)
                        f = fighters[slot] ?: return
                    } else f = f.copy(juubiGudodamaAcc = acc)
                }
            } else {
                f = f.copy(juubiGudodamaAcc = acc)
            }
        }

        // Obito Ulti Pohon Shinju: 7s roots, 50 dmg/s + slow 40% + drains energy to heal Obito (max 400 HP)
        if (f.characterId == CharacterId.OBITO && f.shinjuUltTimer > 0f) {
            var acc = f.shinjuTickAcc + dt
            if (acc >= 1.0f) {
                acc -= 1.0f
                fighters[slot] = f.copy(shinjuTickAcc = acc)
                for (ei in fighters.indices) {
                    val e = fighters[ei] ?: continue
                    if (e.team != f.team && !e.isDead) {
                        val drained = e.energy
                        fighters[ei] = HeroKitExtensions.applySlowSafe(e.copy(energy = 0f), 1.5f)
                        applySmartDamage(slot, ei, fighters, 50f, isDot = true, texts = texts, particles = particles, nextId = nextId)
                        val curObito = fighters[slot] ?: return
                        if (drained > 0f && curObito.shinjuHealedTotal < 400f) {
                            val healAmt = min(drained * 1.6f, 400f - curObito.shinjuHealedTotal)
                            fighters[slot] = healSafe(curObito, healAmt).copy(shinjuHealedTotal = curObito.shinjuHealedTotal + healAmt)
                            texts.add(FloatingText(nextId(), "SHINJU +${healAmt.toInt()} HP", curObito.x, 162f, Color(0xFF4ADE80), 0.9f, 0.7f, 0.7f))
                        }
                    }
                }
                f = fighters[slot] ?: return
            } else {
                f = f.copy(shinjuTickAcc = acc)
            }
        }

        // Hashirama Ulti Buddha rapid multi-hit flurry (10 hits -> 350 total 1v1, 200 each 2v2, pierces Susanoo & shields!)
        if (f.characterId == CharacterId.HASHIRAMA && f.buddhaHitsLeft > 0) {
            var acc = f.buddhaHitAcc + dt
            if (acc >= 0.14f) {
                acc -= 0.14f
                val enemies = fighters.indices.filter { ei ->
                    val e = fighters[ei]
                    e != null && e.team != f.team && !e.isDead && e.kamuiHideTimer <= 0f
                }
                val perHit = if (enemies.size >= 2) 20f else 35f
                fighters[slot] = f.copy(buddhaHitsLeft = f.buddhaHitsLeft - 1, buddhaHitAcc = acc)
                enemies.forEach { ei ->
                    val e = fighters[ei] ?: return@forEach
                    applySmartDamage(slot, ei, fighters, perHit, piercesShield = true, piercesSusanoo = true, texts = texts, particles = particles, nextId = nextId)
                    particles.add(Particle(e.x + Random.nextFloat() * 34f - 17f, e.y + 42f + Random.nextFloat() * 36f, Random.nextFloat() * 80f - 40f, 90f, Color(0xFFD97706), 7f, 0.35f, 0.35f))
                }
                f = fighters[slot] ?: return
            } else {
                f = f.copy(buddhaHitAcc = acc)
            }
        }

        fighters[slot] = f
    }

    /**
     * Kakashi Copy Ninja passive hook: called whenever any fighter uses Skill 1/2/3.
     */
    fun notifyEnemySkillUsed(
        casterSlot: Int,
        skillSlot: Int,
        fighters: Array<FighterState?>,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ) {
        val caster = fighters[casterSlot] ?: return
        if (skillSlot !in 1..3) return
        val cDef = GameData.getCharacter(caster.characterId)
        val skName = cDef.skills.firstOrNull { it.slot == skillSlot }?.name ?: "Skill $skillSlot"
        for (i in fighters.indices) {
            val k = fighters[i] ?: continue
            if (k.characterId == CharacterId.KAKASHI && k.team != caster.team && !k.isDead) {
                fighters[i] = k.copy(
                    copiedSkillCharId = caster.characterId,
                    copiedSkillSlot = skillSlot,
                    copiedSkillName = skName
                )
                texts.add(FloatingText(nextId(), "COPY: $skName!", k.x, 172f, Color(0xFF38BDF8), 1.05f, 1.1f, 1.1f))
            }
        }
    }

    /**
     * Handles Kakashi casting his copied skill (+20% dmg, exact effect!).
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
    ): Boolean {
        val k = fighters[slot] ?: return false
        val copiedChar = k.copiedSkillCharId ?: return false
        val copiedSlot = k.copiedSkillSlot
        if (copiedSlot !in 1..3 || k.isDead || isUntargetable(k)) return false

        texts.add(FloatingText(nextId(), "COPY ${k.copiedSkillName.uppercase()}! (+20%)", k.x, 178f, Color(0xFF38BDF8), 1.2f, 1.2f, 1.2f))
        // Clear copy slot before executing
        fighters[slot] = k.copy(copiedSkillCharId = null, copiedSkillSlot = 0, copiedSkillName = "")

        val tgt = nearestEnemySlot(slot, fighters) ?: return true
        // If copying Damar S3 (Ganti Kodam): animation only!
        if (copiedChar == CharacterId.DAMAR && copiedSlot == 3) {
            texts.add(FloatingText(nextId(), "(TANPA KODAM)", k.x, 152f, Color.White, 0.9f, 0.9f, 0.9f))
            return true
        }
        // If copying one of the 8 new heroes, reuse their exact kit at 1.2x damage!
        if (copiedChar in NEW_EIGHT_SET) {
            handleNewHeroSkill(
                slot = slot,
                skillSlot = copiedSlot,
                asCharOverride = copiedChar,
                dmgMultOverride = 1.20f,
                fighters = fighters,
                clones = clones,
                projectiles = projectiles,
                beams = beams,
                particles = particles,
                texts = texts,
                nextId = nextId
            )
            return true
        }
        // Otherwise deal copied skill signature strike at +20% dmg!
        val baseDmg = when (copiedSlot) { 1 -> 125f; 2 -> 150f; else -> 175f } * 1.20f
        val te = fighters[tgt] ?: return true
        beams.add(BeamEffect(k.x, k.y + 48f, te.x, te.y + 44f, Color(0xFF38BDF8), 12f, 0.3f, 0.3f))
        applySmartDamage(slot, tgt, fighters, baseDmg, texts = texts, particles = particles, nextId = nextId)
        return true
    }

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
                1 -> { // Tangan Kubur: 20% max HP, cap 350
                    val raw = min(target.maxHp * 0.20f, 350f) * dmgMultOverride
                    beams.add(BeamEffect(target.x, 0f, target.x, 120f, Color(0xFF334155), 28f, 0.35f, 0.35f))
                    applySmartDamage(slot, tgt, fighters, raw, isPercentDamage = true, showPercentLabel = true, pctLabelValue = 20, texts = texts, particles = particles, nextId = nextId)
                    if (!isCopy) f = fighters[slot]!!.copy(skill1Cooldown = 5.0f, morvaAngelDmgDealtPct = f.morvaAngelDmgDealtPct)
                }
                2 -> { // Panggil 2 Malaikat Maut (HP 180, 7s, 2%/hit max 18%)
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
                3 -> { // Sedot Nyawa: 220 dmg, heal 350 HP
                    beams.add(BeamEffect(target.x, target.y + 44f, f.x, f.y + 44f, Color(0xFFDC2626), 14f, 0.38f, 0.38f))
                    applySmartDamage(slot, tgt, fighters, 220f * dmgMultOverride, texts = texts, particles = particles, nextId = nextId)
                    f = healSafe(fighters[slot] ?: return true, 350f)
                    texts.add(FloatingText(nextId(), "+350 HP", f.x, 152f, Color(0xFF4ADE80), 1.0f, 0.85f, 0.85f))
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
                    applySmartDamage(slot, tgt, fighters, 80f * dmgMultOverride, texts = texts, particles = particles, nextId = nextId)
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
                    applySmartDamage(slot, tgt, fighters, 160f * dmgMultOverride, texts = texts, particles = particles, nextId = nextId)
                    texts.add(FloatingText(nextId(), "SEGEL 7 DTK!", target.x, 166f, GoldCoin, 1.05f, 1.0f, 1.0f))
                    if (!isCopy) f = fighters[slot]!!.copy(skill1Cooldown = 6.0f)
                }
                2 -> { // Lentera Jiwa: 170 dmg + slow 50% 3s + remove ALL enemy summons (+80 HP each!)
                    applySmartDamage(slot, tgt, fighters, 170f * dmgMultOverride, texts = texts, particles = particles, nextId = nextId)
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
                        applySmartDamage(slot, tgt, fighters, 210f * mult, onBonusBurn = true, bonusBurnDur = 3.0f, texts = texts, particles = particles, nextId = nextId)
                        texts.add(FloatingText(nextId(), "RANGGA SERANG!", target.x, 162f, RakaFlame, 1.05f, 0.9f, 0.9f))
                    } else { // Good: 140 dmg + heal 150 HP (225 if empowered!)
                        applySmartDamage(slot, tgt, fighters, 140f * mult, texts = texts, particles = particles, nextId = nextId)
                        val healAmt = 150f * mult
                        f = healSafe(fighters[slot] ?: return true, healAmt)
                        texts.add(FloatingText(nextId(), "SINTA +${healAmt.toInt()} HP", f.x, 162f, Color(0xFF4ADE80), 1.05f, 0.9f, 0.9f))
                    }
                    if (!isCopy) f = fighters[slot]!!.copy(kodamEmpowered = false, skill1Cooldown = 5.0f)
                }
                2 -> {
                    if (f.kodamMode == 0) { // Evil: 180 dmg + fear 2s (no fear on boss!)
                        applySmartDamage(slot, tgt, fighters, 180f * mult, texts = texts, particles = particles, nextId = nextId)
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

            CharacterId.OBITO -> when (skillSlot) {
                1 -> { // Kamui Sedot Chakra: teleport behind + 150 dmg + drain 40% energy (or 150 HP if 0!)
                    val behindX = (target.x - target.facing * 60f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
                    f = f.copy(x = behindX, facing = if (behindX < target.x) 1 else -1)
                    fighters[slot] = f
                    val avail = target.energy
                    if (avail > 1f) {
                        val drained = min(avail, 40f)
                        fighters[tgt] = target.copy(energy = (avail - drained).coerceAtLeast(0f))
                        f = addEnergySafe(f, drained)
                        texts.add(FloatingText(nextId(), "SEDOT ${drained.toInt()}% CHAKRA!", f.x, 164f, Color(0xFFEA580C), 1.0f, 0.95f, 0.95f))
                    } else {
                        f = healSafe(f, 150f)
                        texts.add(FloatingText(nextId(), "SEDOT +150 HP!", f.x, 164f, Color(0xFF4ADE80), 1.0f, 0.95f, 0.95f))
                    }
                    fighters[slot] = f
                    applySmartDamage(slot, tgt, fighters, 150f * dmgMultOverride, texts = texts, particles = particles, nextId = nextId)
                    if (!isCopy) f = fighters[slot]!!.copy(skill1Cooldown = 5.0f)
                }
                2 -> { // Keluarkan Zetsu Putih (tap again to absorb!)
                    val existingIdx = clones.indexOfFirst { it.ownerSlot == slot && it.kind == "ZETSU_PUTIH" }
                    if (existingIdx >= 0) {
                        val z = clones.removeAt(existingIdx)
                        f = healSafe(f, z.hp)
                        texts.add(FloatingText(nextId(), "SERAP ZETSU +${z.hp.toInt()} HP", f.x, 164f, Color(0xFF4ADE80), 1.05f, 1.0f, 1.0f))
                        if (!isCopy) f = f.copy(obitoZetsuCdPending = false, skill2Cooldown = 6.0f)
                    } else {
                        if (f.summonLockTimer > 0f && !isCopy) {
                            texts.add(FloatingText(nextId(), "SUMMON TERKUNCI!", f.x, 160f, GoldCoin, 1.0f, 0.9f, 0.9f))
                            return true
                        }
                        f = f.copy(hp = (f.hp - 80f).coerceAtLeast(1f))
                        clones.add(
                            CloneEntity(
                                id = nextId(), x = f.x + f.facing * 42f, y = 0f, vx = 0f, vy = 0f, facing = f.facing,
                                ownerSlot = slot, ownerTeam = f.team, color = Color(0xFFE2E8F0),
                                life = 24f, maxLife = 24f, kind = "ZETSU_PUTIH", hp = 150f, maxHp = 150f,
                                damage = 80f, attackCooldown = 1.1f, skillCooldown = 4.0f, displayName = "Zetsu"
                            )
                        )
                        texts.add(FloatingText(nextId(), "ZETSU PUTIH!", f.x, 166f, Color(0xFFE2E8F0), 1.1f, 0.95f, 0.95f))
                        if (!isCopy) f = f.copy(obitoZetsuCdPending = true, skill2Cooldown = 0.8f)
                    }
                }
                3 -> { // Bakufu Ranbu: piercing fire vortex 180 + burn 30/s x 3s
                    projectiles.add(
                        ArenaProjectile(
                            id = nextId(), kind = ProjectileKind.BAKUFU_FIRE, ownerSlot = slot, ownerTeam = f.team,
                            x = f.x + f.facing * 32f, y = f.y + 42f, vx = f.facing * 430f,
                            damage = 180f * dmgMultOverride, color = Color(0xFFFF4D00), radius = 32f, life = 1.8f, pierce = true
                        )
                    )
                    texts.add(FloatingText(nextId(), "BAKUFU RANBU!", f.x, 168f, RakaFlame, 1.15f, 0.9f, 0.9f))
                    if (!isCopy) f = f.copy(skill3Cooldown = 5.0f)
                }
            }

            CharacterId.MADARA -> when (skillSlot) {
                1 -> { // Mokuton Akar Kayu (or Lempar Gudodama in Juubi mode!)
                    if (f.juubiModeTimer > 0f) {
                        projectiles.add(
                            ArenaProjectile(
                                id = nextId(), kind = ProjectileKind.GUDODAMA_ORB, ownerSlot = slot, ownerTeam = f.team,
                                x = f.x + f.facing * 30f, y = f.y + 52f, vx = f.facing * 590f,
                                damage = 220f * dmgMultOverride, color = Color(0xFF09090B), radius = 20f, life = 2.0f, pierce = true
                            )
                        )
                        texts.add(FloatingText(nextId(), "GUDODAMA!", f.x, 168f, Color.White, 1.15f, 0.85f, 0.85f))
                    } else {
                        applySmartDamage(slot, tgt, fighters, 180f * dmgMultOverride, texts = texts, particles = particles, nextId = nextId)
                        val updT = fighters[tgt]
                        if (updT != null && !updT.isDead && !isBoss(updT)) {
                            fighters[tgt] = HeroKitExtensions.applyRootSafe(updT, 1.5f)
                        }
                        texts.add(FloatingText(nextId(), "AKAR KAYU!", target.x, 162f, Color(0xFF92400E), 1.05f, 0.9f, 0.9f))
                    }
                    if (!isCopy) f = fighters[slot]!!.copy(skill1Cooldown = 5.0f)
                }
                2 -> { // Kloning Kayu (250 HP, 10s, 70 dmg, mini Susanoo -40%!)
                    if (f.summonLockTimer > 0f && !isCopy) {
                        texts.add(FloatingText(nextId(), "SUMMON TERKUNCI!", f.x, 160f, GoldCoin, 1.0f, 0.9f, 0.9f))
                        return true
                    }
                    if (clones.any { it.ownerSlot == slot && it.kind == "MADARA_CLONE" }) return true
                    clones.add(
                        CloneEntity(
                            id = nextId(), x = f.x + f.facing * 44f, y = 0f, vx = 0f, vy = 0f, facing = f.facing,
                            ownerSlot = slot, ownerTeam = f.team, color = Color(0xFF3B82F6),
                            life = 10.0f, maxLife = 10.0f, kind = "MADARA_CLONE", hp = 250f, maxHp = 250f,
                            damage = 70f, attackCooldown = 0.85f, miniSusanooTimer = 6.0f, displayName = "Kloning"
                        )
                    )
                    texts.add(FloatingText(nextId(), "KLONING KAYU!", f.x, 164f, Color(0xFF3B82F6), 1.1f, 0.95f, 0.95f))
                    if (!isCopy) f = f.copy(skill2Cooldown = 6.0f)
                }
                3 -> { // Susanoo Biru 6s (-40% dmg, +40% basic attack!)
                    f = f.copy(blueSusanooTimer = 6.0f)
                    texts.add(FloatingText(nextId(), "SUSANOO BIRU!", f.x, 172f, Color(0xFF3B82F6), 1.2f, 1.0f, 1.0f))
                    if (!isCopy) f = f.copy(skill3Cooldown = 6.0f)
                }
            }

            CharacterId.KAKASHI -> when (skillSlot) {
                1 -> { // Raikiri (Upg: Kamui Raikiri 260 pierce + 1.5s stun!)
                    val upg = f.kakashiUpgradeTimer > 0f && !isCopy
                    val destX = (target.x - target.facing * 54f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
                    f = f.copy(x = destX, facing = if (destX < target.x) 1 else -1)
                    fighters[slot] = f
                    val dmg = (if (upg) 260f else 200f) * dmgMultOverride
                    applySmartDamage(slot, tgt, fighters, dmg, piercesShield = upg, texts = texts, particles = particles, nextId = nextId)
                    val updT = fighters[tgt]
                    if (updT != null && !updT.isDead) {
                        fighters[tgt] = applyStunSmart(updT, if (upg) 1.5f else 1.0f, isHardStun = false, texts, particles, nextId)
                    }
                    texts.add(FloatingText(nextId(), if (upg) "KAMUI RAIKIRI!" else "RAIKIRI!", f.x, 168f, Color(0xFF38BDF8), 1.15f, 0.9f, 0.9f))
                    if (!isCopy) f = fighters[slot]!!.copy(skill1Cooldown = 4.0f)
                }
                2 -> { // Anjing Ninja (Upg: Anjing Raksasa 180 + 3s HARD stun!)
                    val upg = f.kakashiUpgradeTimer > 0f && !isCopy
                    val dmg = (if (upg) 180f else 120f) * dmgMultOverride
                    applySmartDamage(slot, tgt, fighters, dmg, texts = texts, particles = particles, nextId = nextId)
                    val updT = fighters[tgt]
                    if (updT != null && !updT.isDead) {
                        if (isBoss(updT)) {
                            fighters[tgt] = HeroKitExtensions.applySlowSafe(updT, if (upg) 3.0f else 2.0f)
                        } else {
                            fighters[tgt] = applyStunSmart(updT, if (upg) 3.0f else 2.0f, isHardStun = upg, texts, particles, nextId)
                        }
                    }
                    texts.add(FloatingText(nextId(), if (upg) "ANJING RAKSASA!" else "ANJING NINJA!", target.x, 166f, Color(0xFF94A3B8), 1.1f, 0.95f, 0.95f))
                    if (!isCopy) f = fighters[slot]!!.copy(skill2Cooldown = 7.0f)
                }
                3 -> { // Kamui banish (2.5s / 180, Upg: 3.5s / 250 AoE! Hard stun cancels Jusin!)
                    val upg = f.kakashiUpgradeTimer > 0f && !isCopy
                    val banishTargets = if (upg) {
                        fighters.indices.filter { ei ->
                            val e = fighters[ei]
                            e != null && e.team != f.team && !e.isDead && abs(e.x - target.x) < 170f
                        }
                    } else listOf(tgt)
                    banishTargets.forEach { ei ->
                        val e = fighters[ei] ?: return@forEach
                        if (e.characterId == CharacterId.OBITO && e.kamuiHideTimer > 0f) return@forEach
                        val cancelled = cancelJusinUltByHardStun(e, texts, nextId)
                        fighters[ei] = HeroKitExtensions.applySlowSafe(cancelled.copy(banishTimer = if (upg) 3.5f else 2.5f), if (upg) 3.0f else 2.0f)
                        applySmartDamage(slot, ei, fighters, (if (upg) 250f else 180f) * dmgMultOverride, texts = texts, particles = particles, nextId = nextId)
                    }
                    texts.add(FloatingText(nextId(), if (upg) "KAMUI BESAR!" else "KAMUI!", target.x, 170f, Color(0xFF38BDF8), 1.2f, 1.0f, 1.0f))
                    if (!isCopy) f = fighters[slot]!!.copy(skill3Cooldown = 7.0f)
                }
            }

            CharacterId.HASHIRAMA -> when (skillSlot) {
                1 -> { // Mokuton Hutan Kayu (Sage: 180 + 2s root; AoE if close!)
                    val sage = f.sageModeTimer > 0f && !isCopy
                    val dmg = (if (sage) 180f else 140f) * dmgMultOverride
                    val rootDur = if (sage) 2.0f else 1.5f
                    fighters.indices.forEach { ei ->
                        val e = fighters[ei] ?: return@forEach
                        if (e.team != f.team && !e.isDead && abs(e.x - target.x) < 180f) {
                            applySmartDamage(slot, ei, fighters, dmg, texts = texts, particles = particles, nextId = nextId)
                            val updE = fighters[ei]
                            if (updE != null && !updE.isDead && !isBoss(updE)) {
                                fighters[ei] = HeroKitExtensions.applyRootSafe(updE, rootDur)
                            }
                        }
                    }
                    texts.add(FloatingText(nextId(), "HUTAN KAYU!", target.x, 166f, Color(0xFF22C55E), 1.1f, 0.95f, 0.95f))
                    if (!isCopy) f = fighters[slot]!!.copy(skill1Cooldown = 6.0f)
                }
                2 -> { // Naga Kayu Penekan Juubi: 130 + drain 20% (Sage 30%) + trim transformation 3s!
                    val sage = f.sageModeTimer > 0f && !isCopy
                    val drainPct = if (sage) 30f else 20f
                    val drained = min(target.energy, drainPct)
                    var updT = target.copy(energy = (target.energy - drained).coerceAtLeast(0f))
                    val wasTransformed = updT.juubiModeTimer > 0f || updT.damarUltTimer > 0f ||
                        updT.kuramaModeTimer > 0f || updT.sageModeTimer > 0f || updT.blueSusanooTimer > 0f
                    if (wasTransformed) {
                        updT = updT.copy(
                            juubiModeTimer = (updT.juubiModeTimer - 3.0f).coerceAtLeast(0f),
                            damarUltTimer = (updT.damarUltTimer - 3.0f).coerceAtLeast(0f),
                            kuramaModeTimer = (updT.kuramaModeTimer - 3.0f).coerceAtLeast(0f),
                            sageModeTimer = (updT.sageModeTimer - 3.0f).coerceAtLeast(0f),
                            blueSusanooTimer = (updT.blueSusanooTimer - 3.0f).coerceAtLeast(0f)
                        )
                        if (!isBoss(updT)) updT = HeroKitExtensions.applyRootSafe(updT, 2.0f)
                        texts.add(FloatingText(nextId(), "POTONG MODE -3 DTK!", updT.x, 180f, GoldCoin, 1.2f, 1.2f, 1.2f))
                    }
                    fighters[tgt] = updT
                    f = addEnergySafe(f, drained)
                    fighters[slot] = f
                    applySmartDamage(slot, tgt, fighters, 130f * dmgMultOverride, texts = texts, particles = particles, nextId = nextId)
                    if (!isCopy) f = fighters[slot]!!.copy(skill2Cooldown = 7.0f)
                }
                3 -> { // Golem Kayu (HP 250 / Sage 350, dmg 60 / Sage 80, shield vs Gudodama!)
                    if (f.summonLockTimer > 0f && !isCopy) {
                        texts.add(FloatingText(nextId(), "SUMMON TERKUNCI!", f.x, 160f, GoldCoin, 1.0f, 0.9f, 0.9f))
                        return true
                    }
                    if (clones.any { it.ownerSlot == slot && it.kind == "WOOD_GOLEM" }) return true
                    val sage = f.sageModeTimer > 0f && !isCopy
                    val gHp = if (sage) 350f else 250f
                    val gDmg = if (sage) 80f else 60f
                    clones.add(
                        CloneEntity(
                            id = nextId(), x = f.x + f.facing * 52f, y = 0f, vx = 0f, vy = 0f, facing = f.facing,
                            ownerSlot = slot, ownerTeam = f.team, color = Color(0xFFB45309),
                            life = 10.0f, maxLife = 10.0f, kind = "WOOD_GOLEM", hp = gHp, maxHp = gHp,
                            damage = gDmg, attackCooldown = 0.9f, displayName = "Golem Kayu"
                        )
                    )
                    texts.add(FloatingText(nextId(), "GOLEM KAYU!", f.x, 168f, Color(0xFF4ADE80), 1.15f, 1.0f, 1.0f))
                    if (!isCopy) f = f.copy(skill3Cooldown = 9.0f)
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
        nextId: () -> Int
    ): Boolean {
        var f = fighters[slot] ?: return false
        if (f.characterId !in NEW_EIGHT_SET) return false
        val tgt = nearestEnemySlot(slot, fighters) ?: return false
        val target = fighters[tgt] ?: return false

        when (f.characterId) {
            CharacterId.MORVA -> { // VONIS KEMATIAN: 35% max HP + execute if <=35% HP!
                val raw = target.maxHp * 0.35f
                beams.add(BeamEffect(target.x - 40f, 180f, target.x + 40f, 10f, Color(0xFFEF4444), 26f, 0.55f, 0.55f))
                applySmartDamage(slot, tgt, fighters, raw, isPercentDamage = true, isExecute = true, showPercentLabel = true, pctLabelValue = 35, texts = texts, particles = particles, nextId = nextId)
            }
            CharacterId.JUSIN -> { // CERMIN KARMA: 10s meditate reflect 100% + 20 HP/s
                f = f.copy(karmaUltTimer = 10.0f, vx = 0f, vy = 0f)
                fighters[slot] = f
                texts.add(FloatingText(nextId(), "CERMIN KARMA (10 DTK)!", f.x, 182f, Color(0xFF38BDF8), 1.3f, 1.5f, 1.5f))
            }
            CharacterId.SERA -> { // RANTAI GERBANG: 100 dmg + 2s hard stun + 6s chain (45/s poison, seal, anti-revive, anti-kamui) + 10s summon lock + 200 shield!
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
                applySmartDamage(slot, tgt, fighters, 100f, texts = texts, particles = particles, nextId = nextId)
                updT = fighters[tgt] ?: return true
                if (!updT.isDead && !isBoss(updT)) {
                    fighters[tgt] = applyStunSmart(updT, 2.0f, isHardStun = true, texts, particles, nextId)
                }
                texts.add(FloatingText(nextId(), "RANTAI GERBANG!", target.x, 182f, GoldCoin, 1.3f, 1.4f, 1.4f))
            }
            CharacterId.DAMAR -> { // DUA IBLIS BERSATU: 10s merged demon!
                f = addGenericShield(
                    f.copy(
                        kodamSavedModeBeforeUlt = f.kodamMode,
                        damarUltTimer = 10.0f,
                        damarUltStrikeAcc = 0.01f
                    ), 250f, 10.0f
                )
                f = applyCleanse(f)
                fighters[slot] = f
                texts.add(FloatingText(nextId(), "DUA IBLIS BERSATU!", f.x, 182f, Color(0xFFFF3B4E), 1.3f, 1.4f, 1.4f))
            }
            CharacterId.OBITO -> { // POHON SHINJU: 7s roots draining all enemies
                f = f.copy(shinjuUltTimer = 7.0f, shinjuTickAcc = 0f, shinjuHealedTotal = 0f)
                fighters[slot] = f
                texts.add(FloatingText(nextId(), "POHON SHINJU!", f.x, 184f, Color(0xFF4ADE80), 1.35f, 1.4f, 1.4f))
            }
            CharacterId.MADARA -> { // JINCHURIKI JUUBI + MUGEN TSUKUYOMI
                f = f.copy(juubiModeTimer = 12.0f, mugenMoonTimer = 4.0f, juubiGudodamaAcc = 0f)
                fighters[slot] = f
                for (ei in fighters.indices) {
                    val e = fighters[ei] ?: continue
                    if (e.team != f.team && !e.isDead) {
                        // Hashirama is immune to genjutsu! Obito in Kamui & stun immune skip!
                        if (e.characterId == CharacterId.HASHIRAMA) {
                            texts.add(FloatingText(nextId(), "KEBAL GENJUTSU!", e.x, 174f, Color(0xFF4ADE80), 1.15f, 1.3f, 1.3f))
                            continue
                        }
                        if (e.juubiModeTimer > 0f || e.sageModeTimer > 0f || e.kamuiHideTimer > 0f || e.damarUltTimer > 0f) continue
                        val obitoSaved = tryObitoKamuiEscape(e, isLowHpTrigger = false, texts, particles, nextId)
                        if (obitoSaved != null) {
                            fighters[ei] = obitoSaved
                            continue
                        }
                        val sleepDur = if (isBoss(e)) 2.5f else 3.5f
                        fighters[ei] = e.copy(sleepTimer = sleepDur, energy = 0f, vx = 0f, action = FighterAction.STUN)
                        texts.add(FloatingText(nextId(), "MUGEN TSUKUYOMI!", e.x, 180f, Color(0xFFDC2626), 1.2f, 1.4f, 1.4f))
                    }
                }
            }
            CharacterId.KAKASHI -> { // SUSANOO KAKASHI: Kamui Shuriken 380 (200 splash) + 12s upgrade!
                f = f.copy(kakashiUpgradeTimer = 12.0f) // resets to 12s, never stacks to 24s!
                fighters[slot] = f
                projectiles.add(
                    ArenaProjectile(
                        id = nextId(), kind = ProjectileKind.KAMUI_SHURIKEN, ownerSlot = slot, ownerTeam = f.team,
                        x = f.x + f.facing * 42f, y = f.y + 68f, vx = f.facing * 520f,
                        damage = 380f, color = Color(0xFF38BDF8), radius = 44f, life = 2.0f, pierce = true, applySlow = true
                    )
                )
                for (ei in fighters.indices) {
                    val e = fighters[ei] ?: continue
                    if (e.team != f.team && !e.isDead) {
                        val d = if (ei == tgt) 380f else if (abs(e.x - target.x) < 200f) 200f else 0f
                        if (d > 0f) {
                            applySmartDamage(slot, ei, fighters, d, texts = texts, particles = particles, nextId = nextId)
                            val updE = fighters[ei]
                            if (updE != null && !updE.isDead) fighters[ei] = HeroKitExtensions.applySlowSafe(updE, 3.0f)
                        }
                    }
                }
                texts.add(FloatingText(nextId(), "SUSANOO + UPGRADE 12 DTK!", f.x, 182f, Color(0xFF38BDF8), 1.25f, 1.4f, 1.4f))
            }
            CharacterId.HASHIRAMA -> { // SERIBU TANGAN BUDDHA + SAGE MODE 10s
                f = f.copy(sageModeTimer = 10.0f, buddhaHitsLeft = 10, buddhaHitAcc = 0f)
                fighters[slot] = f
                texts.add(FloatingText(nextId(), "SERIBU TANGAN BUDDHA!", f.x, 186f, Color(0xFFD97706), 1.35f, 1.5f, 1.5f))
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
