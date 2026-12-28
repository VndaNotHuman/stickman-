package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RakaFlame
import com.example.ui.theme.SintaCyan
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Modular kit extensions for:
 * - CC Immunity (2s slow/freeze/root/blind/reverse, 8s mind control)
 * - Passives for all 22 characters
 * - Reworked Naruto, Sasuke, Sakura (Perang Shinobi)
 * - 9 new characters (Luna, Tiko, Melodi, Kira, Inka, Besi, Pasir, Dalang, Caca)
 * - Caca 50:50 random summons (max 2, 40% HP / 60% dmg)
 * - Dalang 2 floating puppets + Mind Control (cannot control Fusion!)
 * - Fusion Duo (2v2 only, 10s, max 1500 HP, once per team per match)
 */
object HeroKitExtensions {

    private const val WORLD_MIN_X = 76f
    private const val WORLD_MAX_X = 924f

    fun applySlowSafe(target: FighterState, duration: Float): FighterState {
        if (target.slowImmuneTimer > 0f || target.sandBodyTimer > 0f) return target
        val dur = duration.coerceAtMost(3.5f)
        return target.copy(slowTimer = max(target.slowTimer, dur), slowImmuneTimer = dur + 2.0f)
    }

    fun applyFreezeSafe(target: FighterState, duration: Float): FighterState {
        if (target.freezeImmuneTimer > 0f || target.sandBodyTimer > 0f) return target
        val dur = duration.coerceAtMost(2.5f)
        return target.copy(freezeTimer = max(target.freezeTimer, dur), freezeImmuneTimer = dur + 2.0f, vx = 0f)
    }

    fun applyRootSafe(target: FighterState, duration: Float): FighterState {
        if (target.rootImmuneTimer > 0f || target.sandBodyTimer > 0f) return target
        val dur = duration.coerceAtMost(2.0f)
        return target.copy(rootTimer = max(target.rootTimer, dur), rootImmuneTimer = dur + 2.0f, vx = 0f)
    }

    fun applyBlindSafe(target: FighterState, duration: Float): FighterState {
        if (target.blindImmuneTimer > 0f || target.sandBodyTimer > 0f) return target
        val dur = duration.coerceAtMost(2.5f)
        return target.copy(blindTimer = max(target.blindTimer, dur), blindImmuneTimer = dur + 2.0f)
    }

    fun applyReverseSafe(target: FighterState, duration: Float): FighterState {
        if (target.reverseImmuneTimer > 0f || target.sandBodyTimer > 0f) return target
        val dur = duration.coerceAtMost(2.0f)
        return target.copy(reverseTimer = max(target.reverseTimer, dur), reverseImmuneTimer = dur + 2.0f)
    }

    fun applyMindControlSafe(target: FighterState, bySlot: Int, duration: Float): FighterState {
        // Dalang CANNOT mind-control a fusion fighter!
        if (target.isFusion || target.controlImmuneTimer > 0f || target.sandBodyTimer > 0f) return target
        val dur = duration.coerceAtMost(5.0f)
        return target.copy(
            mindControlledTimer = dur,
            mindControlledBySlot = bySlot,
            controlImmuneTimer = dur + 8.0f
        )
    }

    fun tickHeroPassives(
        f: FighterState,
        dt: Float,
        elapsed: Float,
        clones: MutableList<CloneEntity>,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ): FighterState {
        var nf = f.copy(
            slowImmuneTimer = max(0f, f.slowImmuneTimer - dt),
            freezeImmuneTimer = max(0f, f.freezeImmuneTimer - dt),
            rootImmuneTimer = max(0f, f.rootImmuneTimer - dt),
            blindTimer = max(0f, f.blindTimer - dt),
            blindImmuneTimer = max(0f, f.blindImmuneTimer - dt),
            reverseTimer = max(0f, f.reverseTimer - dt),
            reverseImmuneTimer = max(0f, f.reverseImmuneTimer - dt),
            controlImmuneTimer = max(0f, f.controlImmuneTimer - dt),
            ezaSpeedTimer = max(0f, f.ezaSpeedTimer - dt),
            sintaWetSlowTimer = max(0f, f.sintaWetSlowTimer - dt),
            bimoNoHitTimer = f.bimoNoHitTimer + dt,
            passiveCooldownTimer = max(0f, f.passiveCooldownTimer - dt),
            gilangNoHitTimer = f.gilangNoHitTimer + dt,
            nadiaStackTimer = max(0f, f.nadiaStackTimer - dt),
            kuramaModeTimer = max(0f, f.kuramaModeTimer - dt),
            sharinganMarkTimer = max(0f, f.sharinganMarkTimer - dt),
            susanooTimer = max(0f, f.susanooTimer - dt),
            heavyGravityTimer = max(0f, f.heavyGravityTimer - dt),
            timeFrozenTimer = max(0f, f.timeFrozenTimer - dt),
            tikoFreezeLockTimer = max(0f, f.tikoFreezeLockTimer - dt),
            melodyBuffTimer = max(0f, f.melodyBuffTimer - dt),
            inkMarkTimer = max(0f, f.inkMarkTimer - dt),
            drawingTimer = max(0f, f.drawingTimer - dt),
            ironAttractTimer = max(0f, f.ironAttractTimer - dt),
            magnetAttachTimer = max(0f, f.magnetAttachTimer - dt),
            sandBodyTimer = max(0f, f.sandBodyTimer - dt),
            threadMarkTimer = max(0f, f.threadMarkTimer - dt),
            mindControlledTimer = max(0f, f.mindControlledTimer - dt),
            dalangControllingTimer = max(0f, f.dalangControllingTimer - dt)
        )

        if (nf.ezaSpeedTimer <= 0f && nf.ezaSpeedStacks > 0) nf = nf.copy(ezaSpeedStacks = 0)
        if (nf.nadiaStackTimer <= 0f && nf.nadiaHitStack > 0) nf = nf.copy(nadiaHitStack = 0)
        if (nf.mindControlledTimer <= 0f && nf.mindControlledBySlot != -1) nf = nf.copy(mindControlledBySlot = -1)
        if (nf.dalangControllingTimer <= 0f && nf.dalangControlTargetSlot != -1) {
            nf = nf.copy(dalangControlTargetSlot = -1, dalangControlDmgTaken = 0f)
        }

        // Bimo passive: no hit 6s -> restore small shield (max 60 HP)
        if (nf.characterId == CharacterId.BIMO && nf.bimoNoHitTimer >= 6.0f && nf.bimoShieldHp < 60f) {
            nf = nf.copy(bimoShieldHp = 60f, bimoShieldMaxHp = max(nf.bimoShieldMaxHp, 60f), bimoShieldTimer = max(nf.bimoShieldTimer, 5f), bimoNoHitTimer = 0f)
            texts.add(FloatingText(nextId(), "AKAR PERISAI!", nf.x, nf.y + 132f, Color(0xFF4ADE80), 0.9f))
        }

        // Gilang passive: wind barrier restores after 5s no hit
        if (nf.characterId == CharacterId.GILANG && nf.gilangNoHitTimer >= 5.0f && nf.gilangStoneShield < 50f) {
            nf = nf.copy(gilangStoneShield = 50f, gilangNoHitTimer = 0f)
        }

        // Kian passive: idle 2.5s -> camo stealth
        val isIdle = nf.action == FighterAction.IDLE && abs(nf.vx) < 10f
        if (nf.characterId == CharacterId.KIAN) {
            val idle = if (isIdle) nf.kianIdleTimer + dt else 0f
            nf = nf.copy(kianIdleTimer = idle, kianInvisible = idle >= 2.5f)
        }

        // Naruto reworked passive: auto-spawn 1 bunshin (100 HP) every 12s (max 1 passive bunshin)
        if (nf.characterId == CharacterId.NARUTO && !nf.isDead && !nf.isCacaSummon) {
            val nextT = nf.narutoPassiveTimer + dt
            val hasPassive = clones.any { it.ownerSlot == nf.slot && it.isPassive && it.hp > 0f }
            if (nextT >= 12.0f && !hasPassive) {
                val isKurama = nf.kuramaModeTimer > 0f
                clones.add(
                    CloneEntity(
                        id = nextId(),
                        x = (nf.x - nf.facing * 56f).coerceIn(WORLD_MIN_X, WORLD_MAX_X),
                        y = 0f,
                        vx = nf.facing * 120f,
                        vy = 0f,
                        facing = nf.facing,
                        ownerSlot = nf.slot,
                        ownerTeam = nf.team,
                        color = if (isKurama) Color(0xFFFACC15) else Color(0xFFFF6D00),
                        life = 14.0f,
                        maxLife = 14.0f,
                        isNaruto = true,
                        isKurama = isKurama,
                        isPassive = true,
                        kind = "NARUTO",
                        hp = if (isKurama) 150f else 100f,
                        maxHp = if (isKurama) 150f else 100f,
                        damage = if (isKurama) 30f else 16f,
                        displayName = "Bunshin"
                    )
                )
                texts.add(FloatingText(nextId(), "BUNSHIN PASIF!", nf.x, nf.y + 132f, if (isKurama) GoldCoin else Color(0xFFFF922B), 0.9f))
                nf = nf.copy(narutoPassiveTimer = 0f)
            } else {
                nf = nf.copy(narutoPassiveTimer = nextT)
            }
        }

        // Track HP history (last 5 seconds) for Tiko's Time Rewind Ult
        if (nf.characterId == CharacterId.TIKO || nf.isFusion) {
            val trimmed = nf.hpHistory.filter { elapsed - it.first <= 5.5f }
            val lastSample = trimmed.lastOrNull()?.first ?: -10f
            if (elapsed - lastSample >= 0.45f) {
                nf = nf.copy(hpHistory = trimmed + (elapsed to nf.hp))
            }
        }

        // Fusion timer tick
        if (nf.isFusion && nf.fusionTimer > 0f) {
            nf = nf.copy(fusionTimer = max(0f, nf.fusionTimer - dt))
        }

        return nf
    }

    fun applyPassiveOnMeleeHit(
        attacker: FighterState,
        defender: FighterState,
        isKick: Boolean,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ): Pair<FighterState, FighterState> {
        var a = attacker
        var d = defender

        // Eza passive: speed stack on hit (max 3 stacks = +15% speed)
        if ((a.characterId == CharacterId.EZA || a.characterId == CharacterId.BAYANGAN_EZA) && a.ezaSpeedStacks < 3) {
            a = a.copy(ezaSpeedStacks = a.ezaSpeedStacks + 1, ezaSpeedTimer = 4.0f)
        }

        // Sinta passive: wet slow on hit
        if (a.characterId == CharacterId.SINTA && a.passiveCooldownTimer <= 0f) {
            d = applySlowSafe(d, 1.5f)
            a = a.copy(passiveCooldownTimer = 5.0f)
        }

        // Nadia passive: 3 hits apply brief slow
        if (a.characterId == CharacterId.NADIA) {
            val st = a.nadiaHitStack + 1
            if (st >= 3) {
                d = applySlowSafe(d, 1.5f)
                a = a.copy(nadiaHitStack = 0, nadiaStackTimer = 0f)
            } else {
                a = a.copy(nadiaHitStack = st, nadiaStackTimer = 4.0f)
            }
        }

        // Sasuke reworked passive: Sharingan mark -> +20 next melee, CD 6s
        if (a.characterId == CharacterId.SASUKE) {
            if (d.sharinganMarkTimer > 0f) {
                d = d.copy(hp = (d.hp - 20f).coerceAtLeast(0f), sharinganMarkTimer = 0f)
                texts.add(FloatingText(nextId(), "SHARINGAN -20!", d.x, d.y + 132f, Color(0xFFEF4444), 0.95f))
            } else if (a.passiveCooldownTimer <= 0f) {
                d = d.copy(sharinganMarkTimer = 4.5f)
                a = a.copy(passiveCooldownTimer = 6.0f)
                texts.add(FloatingText(nextId(), "TANDA SHARINGAN", d.x, d.y + 138f, Color(0xFFEF4444), 0.85f))
            }
        }

        // Sakura reworked passive: every 4 melee hits = +30 HP & extra knockback
        if (a.characterId == CharacterId.SAKURA) {
            val hits = a.byakugouHits + 1
            if (hits >= 4) {
                val healed = (a.hp + 30f).coerceAtMost(a.maxHp)
                a = a.copy(byakugouHits = 0, hp = healed)
                d = d.copy(vx = a.facing * 420f, vy = max(d.vy, 180f))
                texts.add(FloatingText(nextId(), "BYAKUGOU +30!", a.x, a.y + 136f, Color(0xFF4ADE80), 1.0f))
            } else {
                a = a.copy(byakugouHits = hits)
            }
        }

        // Melodi passive: every 3 hits = +15% dmg/speed buff 3s
        if (a.characterId == CharacterId.MELODI) {
            val hits = a.melodyHits + 1
            if (hits >= 3) {
                a = a.copy(melodyHits = 0, melodyBuffTimer = 3.5f)
                texts.add(FloatingText(nextId(), "RITME +15%!", a.x, a.y + 132f, Color(0xFFF472B6), 0.95f))
            } else {
                a = a.copy(melodyHits = hits)
            }
        }

        // Inka passive: ink mark -> +15% bonus dmg on next skill
        if (a.characterId == CharacterId.INKA) {
            d = d.copy(inkMarkTimer = 4.0f)
        }

        // Pasir passive: kick has chance to blind briefly
        if (a.characterId == CharacterId.PASIR && isKick && a.passiveCooldownTimer <= 0f) {
            d = applyBlindSafe(d, 1.5f)
            a = a.copy(passiveCooldownTimer = 7.0f)
            texts.add(FloatingText(nextId(), "SILAU PASIR!", d.x, d.y + 136f, Color(0xFFEAB308), 0.9f))
        }

        // Dalang passive: thread mark slows slightly
        if (a.characterId == CharacterId.DALANG && a.passiveCooldownTimer <= 0f) {
            d = applySlowSafe(d.copy(threadMarkTimer = 4.0f), 1.2f)
            a = a.copy(passiveCooldownTimer = 6.5f)
        }

        // Besi passive: magnet pull slightly on kick
        if (a.characterId == CharacterId.BESI && isKick) {
            d = d.copy(magnetAttachTimer = 3.0f)
        }

        // Sasuke Susanoo cloak 3rd hit = AoE knockback
        if (a.susanooTimer > 0f && a.susanooHitsLeft > 0) {
            val rem = a.susanooHitsLeft - 1
            if (rem == 0) {
                d = d.copy(vx = a.facing * 520f, vy = 260f)
                texts.add(FloatingText(nextId(), "SUSANOO HEBAS!", d.x, d.y + 145f, Color(0xFFC084FC), 1.15f))
                a = a.copy(susanooHitsLeft = 0, susanooTimer = 0f)
            } else {
                a = a.copy(susanooHitsLeft = rem)
            }
        }

        // Reset target no-hit timers on receiving hit
        d = d.copy(bimoNoHitTimer = 0f, gilangNoHitTimer = 0f)

        return a to d
    }

    /**
     * Handles Reworked Naruto/Sasuke/Sakura, all 9 new heroes, AND Fusion Duo skills!
     * Returns null if caller should use the legacy BattleEngine branch.
     */
    fun handleExtendedSkill(
        slot: Int,
        cStart: FighterState,
        tStart: FighterState,
        ally: FighterState?,
        fighters: Array<FighterState?>,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>,
        projectiles: MutableList<ArenaProjectile>,
        beams: MutableList<BeamEffect>,
        clones: MutableList<CloneEntity>,
        cracks: MutableList<GroundCrack>,
        spikes: MutableList<GroundSpikeEffect>,
        inkWalls: MutableList<InkWallEffect>,
        blackHoles: MutableList<BlackHoleEffect>,
        sandHands: MutableList<SandHandEffect>,
        applyDmg: (FighterState, Float, Int, Boolean, Color?) -> FighterState,
        addCombo: (FighterState, Int) -> FighterState,
        nextId: () -> Int,
        sfx: SoundEffectsManager?
    ): Triple<FighterState, FighterState, Float>? {
        val dir = if (tStart.x >= cStart.x) 1 else -1
        var c = cStart
        var t = tStart
        val col = c.auraColor
        val mult = c.damageBonusMult
        var shake = 7f

        // === FUSION DUO OVERRIDE ===
        if (c.isFusion && c.fusionPartnerChar != null) {
            val partner = c.fusionPartnerChar
            when (slot) {
                1 -> {
                    val base = GameData.getCharacter(c.characterId)
                    val dmg = (115f * mult).coerceAtMost(400f)
                    projectiles.add(ArenaProjectile(nextId(), ProjectileKind.SPIRIT_ORB, c.slot, c.team, c.x + dir * 36f, c.y + 56f, dir * 680f, 0f, dmg, base.glowColor, 22f, 2.6f, knockHeavy = true))
                    texts.add(FloatingText(nextId(), "${base.name.uppercase()} S1!", c.x, c.y + 140f, base.glowColor, 1.1f))
                    sfx?.playDash()
                    return Triple(c, t, 8f)
                }
                2 -> {
                    val pDef = GameData.getCharacter(partner)
                    val dmg = (120f * mult).coerceAtMost(400f)
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 60f, c.x + dir * 310f, c.y + 60f, pDef.glowColor, 36f, 0.36f, 0.36f))
                    if ((t.x - c.x) * dir in -10f..320f) {
                        t = applyDmg(t, dmg, dir, true, pDef.glowColor)
                        c = addCombo(c, dmg.toInt())
                    }
                    texts.add(FloatingText(nextId(), "${pDef.name.uppercase()} S2!", c.x, c.y + 140f, pDef.glowColor, 1.1f))
                    sfx?.playKick()
                    return Triple(c, t, 9f)
                }
                3 -> {
                    // Combined element S3 (150–180 dmg!)
                    val dmg = (172f * mult).coerceAtMost(400f)
                    when (c.fusionSpecialTag) {
                        "NARUTO_SASUKE" -> {
                            projectiles.add(ArenaProjectile(nextId(), ProjectileKind.BIJUU_RASENGAN, c.slot, c.team, c.x + dir * 40f, c.y + 58f, dir * 660f, 0f, dmg, Color(0xFFC084FC), 30f, 2.8f, knockHeavy = true))
                            clones.add(CloneEntity(nextId(), (t.x - dir * 90f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), 0f, dir * 340f, 0f, dir, c.slot, c.team, Color(0xFFA855F7), 2.5f, 2.5f, isNaruto = true, isKurama = true, isSusanoo = true, kind = "NARUTO", hp = 200f, maxHp = 200f, damage = 32f))
                            texts.add(FloatingText(nextId(), "RASENGAN AMATERASU!", c.x, c.y + 150f, Color(0xFFC084FC), 1.3f))
                            sfx?.playElementUlt("SHADOW")
                        }
                        "RAKA_SINTA" -> {
                            beams.add(BeamEffect(c.x + dir * 20f, c.y + 62f, c.x + dir * 340f, c.y + 62f, Color(0xFFE0F2FE), 52f, 0.48f, 0.48f))
                            if (abs(t.x - c.x) < 350f) {
                                t = applySlowSafe(applyDmg(t, dmg, dir, true, Color(0xFF38BDF8)).copy(burnTimer = 4f), 2.5f)
                                c = addCombo(c, dmg.toInt())
                            }
                            texts.add(FloatingText(nextId(), "UAP MENDIDIH!", c.x, c.y + 150f, Color(0xFF7DD3FC), 1.25f))
                            sfx?.playBurn()
                        }
                        "NADIA_EZA" -> {
                            cracks.add(GroundCrack(t.x, 2.5f, 2.5f, Color(0xFF67E8F9)))
                            t = applyFreezeSafe(applyDmg(t, dmg, dir, true, Color(0xFF67E8F9)).copy(stunTimer = 1.2f), 1.8f)
                            c = addCombo(c, dmg.toInt())
                            texts.add(FloatingText(nextId(), "PETIR BEKU!", c.x, c.y + 150f, Color(0xFF67E8F9), 1.25f))
                            sfx?.playFreeze()
                        }
                        "DALANG_CACA" -> {
                            spawnCacaSummon(c, fighters, clones, texts, nextId)
                            t = applyMindControlSafe(applyDmg(t, 120f * mult, dir, false, Color(0xFFA855F7)), c.slot, 2.8f)
                            texts.add(FloatingText(nextId(), "GACHA WAYANG!", c.x, c.y + 150f, Color(0xFFE879F9), 1.25f))
                            sfx?.playItem()
                        }
                        "KIRA_INKA" -> {
                            clones.add(CloneEntity(nextId(), (c.x + dir * 70f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), 0f, dir * 240f, 0f, dir, c.slot, c.team, Color(0xFFE2E8F0), 6.0f, 6.0f, kind = "KIRA_MIRROR", hp = 200f, maxHp = 200f, damage = 28f))
                            clones.add(CloneEntity(nextId(), (c.x - dir * 50f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), 0f, dir * 320f, 0f, dir, c.slot, c.team, Color(0xFF1E1B4B), 6.0f, 6.0f, kind = "INK_WOLF", hp = 220f, maxHp = 220f, damage = 32f))
                            texts.add(FloatingText(nextId(), "CERMIN TINTA!", c.x, c.y + 150f, Color(0xFFCBD5E1), 1.25f))
                            sfx?.playDash()
                        }
                        else -> {
                            slashes.add(SlashEffect((c.x + t.x) * 0.5f, t.y + 64f, dir, col, true, true, 0.42f, 0.42f, style = "CROSS", scale = 1.4f))
                            t = applyDmg(t, dmg, dir, true, col)
                            c = addCombo(c, dmg.toInt())
                            texts.add(FloatingText(nextId(), "${c.fusionName}!", c.x, c.y + 150f, GoldCoin, 1.25f))
                            sfx?.playKo()
                        }
                    }
                    return Triple(c, t, 14f)
                }
            }
        }

        // === REWORKED NARUTO (Mode Kurama Perang Shinobi) ===
        if (c.characterId == CharacterId.NARUTO) {
            val isKurama = c.kuramaModeTimer > 0f
            val activeBunshins = clones.count { it.ownerSlot == c.slot && it.isNaruto && it.hp > 0f }
            when (slot) {
                1 -> {
                    val base = if (isKurama) 130f else 90f
                    val total = (base + min(2, activeBunshins) * 30f).coerceAtMost(if (isKurama) 190f else 150f) * mult
                    val pKind = if (isKurama) ProjectileKind.BIJUU_RASENGAN else ProjectileKind.RASENGAN
                    val pCol = if (isKurama) Color(0xFFFACC15) else Color(0xFF38BDF8)
                    projectiles.add(ArenaProjectile(nextId(), pKind, c.slot, c.team, c.x + dir * 40f, c.y + 56f, dir * 640f, 0f, total, pCol, if (isKurama) 28f else 22f, 2.7f, knockHeavy = true))
                    texts.add(FloatingText(nextId(), if (isKurama) "RASENGAN BIJUU!" else "RASENGAN!", c.x, c.y + 136f, pCol, 1.12f))
                    sfx?.playDash()
                }
                2 -> {
                    // Kage Bunshin: 2 clones 250 HP (revive only dead/replace oldest)
                    val bCol = if (isKurama) Color(0xFFFACC15) else Color(0xFFFF6D00)
                    clones.removeAll { it.ownerSlot == c.slot && it.isNaruto && !it.isPassive }
                    repeat(2) { i ->
                        val off = if (i == 0) -65f else 65f
                        clones.add(
                            CloneEntity(
                                id = nextId(),
                                x = (c.x + off).coerceIn(WORLD_MIN_X, WORLD_MAX_X),
                                y = 0f,
                                vx = dir * 240f,
                                vy = 0f,
                                facing = dir,
                                ownerSlot = c.slot,
                                ownerTeam = c.team,
                                color = bCol,
                                life = 10.0f,
                                maxLife = 10.0f,
                                isNaruto = true,
                                isKurama = isKurama,
                                kind = "NARUTO",
                                hp = if (isKurama) 300f else 250f,
                                maxHp = if (isKurama) 300f else 250f,
                                damage = if (isKurama) 33f else 18f,
                                displayName = "Bunshin"
                            )
                        )
                    }
                    texts.add(FloatingText(nextId(), "KAGE BUNSHIN!", c.x, c.y + 138f, bCol, 1.15f))
                    sfx?.playItem()
                }
                3 -> {
                    // Mode Bijuu 5s: yellow chakra, +20% spd/dmg, -15% dmg taken, turn bunshins yellow ONCE (+15 dmg, +50 HP)
                    c = c.copy(kuramaModeTimer = 5.0f, speedBoostTimer = max(c.speedBoostTimer, 5.0f), auraColor = Color(0xFFFACC15))
                    for (i in clones.indices) {
                        val cl = clones[i]
                        if (cl.ownerSlot == c.slot && cl.isNaruto && !cl.isKurama) {
                            clones[i] = cl.copy(isKurama = true, color = Color(0xFFFACC15), hp = cl.hp + 50f, maxHp = cl.maxHp + 50f, damage = cl.damage + 15f)
                        }
                    }
                    texts.add(FloatingText(nextId(), "MODE BIJUU 5s!", c.x, c.y + 148f, GoldCoin, 1.28f))
                    sfx?.playElementUlt("FIRE")
                    shake = 10f
                }
            }
            return Triple(c, t, shake)
        }

        // === REWORKED SASUKE (Rinnegan Perang Shinobi) ===
        if (c.characterId == CharacterId.SASUKE) {
            when (slot) {
                1 -> {
                    // Jubah Susanoo: 3 hits or 6s, -25% dmg taken, +20% atk, long reach
                    c = c.copy(susanooTimer = 6.0f, susanooHitsLeft = 3, auraColor = Color(0xFFA855F7))
                    texts.add(FloatingText(nextId(), "JUBAH SUSANOO!", c.x, c.y + 145f, Color(0xFFC084FC), 1.22f))
                    sfx?.playItem()
                    shake = 8f
                }
                2 -> {
                    // Amaterasu: 20/s x 4s = 80
                    t = t.copy(burnTimer = 4.0f, burnTickAcc = 0f, amaterasuBurn = true)
                    texts.add(FloatingText(nextId(), "AMATERASU!", t.x, t.y + 142f, Color(0xFFC084FC), 1.18f))
                    sfx?.playBurn()
                }
                3 -> {
                    // Tukar Amaterasu: swap positions + 70 + 10/s x 3s
                    val oldCx = c.x
                    val oldTx = t.x
                    c = c.copy(x = oldTx, facing = if (oldCx >= oldTx) 1 else -1)
                    val dmg = 70f * mult
                    t = applyDmg(t.copy(x = oldCx, burnTimer = 3.0f, amaterasuBurn = true), dmg, -dir, true, Color(0xFFA855F7))
                    c = addCombo(c, dmg.toInt())
                    texts.add(FloatingText(nextId(), "AMENOTEJIKARA!", c.x, c.y + 145f, Color(0xFFC084FC), 1.2f))
                    sfx?.playDash()
                    shake = 9f
                }
            }
            return Triple(c, t, shake)
        }

        // === REWORKED SAKURA (Byakugou Perang Shinobi) ===
        if (c.characterId == CharacterId.SAKURA) {
            when (slot) {
                1 -> {
                    // Tanah Retak 110 + slow 30% 2s
                    cracks.add(GroundCrack(c.x + dir * 75f, 2.5f, 2.5f, Color(0xFFF472B6)))
                    if (abs(t.x - (c.x + dir * 75f)) < 200f) {
                        val dmg = 110f * mult
                        t = applySlowSafe(applyDmg(t, dmg, dir, true, Color(0xFFF472B6)), 2.0f)
                        c = addCombo(c, dmg.toInt())
                    }
                    texts.add(FloatingText(nextId(), "TANAH RETAK!", c.x, c.y + 140f, Color(0xFFF472B6), 1.15f))
                    sfx?.playKo()
                    shake = 11f
                }
                2 -> {
                    // Sembuhin: 100 self + 70 ally, OR 120 solo
                    val hasAliveAlly = ally != null && !ally.isDead
                    val selfHeal = if (hasAliveAlly) 100f else 120f
                    c = c.copy(hp = (c.hp + selfHeal).coerceAtMost(c.maxHp))
                    texts.add(FloatingText(nextId(), "+${selfHeal.toInt()} HP", c.x, c.y + 136f, Color(0xFF4ADE80), 1.15f))
                    if (hasAliveAlly && ally != null) {
                        fighters[ally.slot] = ally.copy(hp = (ally.hp + 70f).coerceAtMost(ally.maxHp))
                        texts.add(FloatingText(nextId(), "+70 HP", ally.x, ally.y + 136f, Color(0xFF4ADE80), 1.1f))
                    }
                    sfx?.playRegen()
                }
                3 -> {
                    // Pukulan Sakura: 160 + wall bounce +30
                    val dmg = 160f * mult
                    if (abs(t.x - c.x) < 220f) {
                        val hitWall = t.x + dir * 240f !in WORLD_MIN_X..WORLD_MAX_X
                        val total = if (hitWall) dmg + 30f else dmg
                        t = applyDmg(t, total, dir, true, Color(0xFFFF6BB5)).copy(vx = dir * 640f, vy = 260f)
                        c = addCombo(c, total.toInt())
                        if (hitWall) texts.add(FloatingText(nextId(), "PANTUL DINDING +30!", t.x, t.y + 150f, GoldCoin, 1.15f))
                    }
                    texts.add(FloatingText(nextId(), "SHANNARO!", c.x, c.y + 145f, Color(0xFFFF6BB5), 1.25f))
                    sfx?.playKo()
                    shake = 13f
                }
            }
            return Triple(c, t, shake)
        }

        // === 9 NEW CHARACTERS ===
        when (c.characterId) {
            CharacterId.LUNA -> when (slot) {
                1 -> { // Tarik Gravitasi
                    t = applyDmg(t.copy(x = (c.x + dir * 88f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)), 95f * mult, -dir, false, Color(0xFFC084FC))
                    c = addCombo(c, (95f * mult).toInt())
                    texts.add(FloatingText(nextId(), "TARIK GRAVITASI!", c.x, c.y + 138f, Color(0xFFC084FC), 1.1f)); sfx?.playDash()
                }
                2 -> { // Melayang / Tolak
                    t = applyDmg(t.copy(vy = 520f), 115f * mult, dir, true, Color(0xFFA855F7))
                    c = c.copy(vy = 220f)
                    c = addCombo(c, (115f * mult).toInt())
                    texts.add(FloatingText(nextId(), "TOLAK GRAVITASI!", c.x, c.y + 138f, Color(0xFFA855F7), 1.1f)); sfx?.playKick()
                }
                3 -> { // Zona Gravitasi Berat
                    t = applySlowSafe(applyDmg(t.copy(heavyGravityTimer = 3.5f), 135f * mult, dir, false, Color(0xFF9333EA)), 3.0f)
                    c = addCombo(c, (135f * mult).toInt())
                    cracks.add(GroundCrack(t.x, 3.0f, 3.0f, Color(0xFF9333EA)))
                    texts.add(FloatingText(nextId(), "GRAVITASI BERAT!", t.x, t.y + 142f, Color(0xFFC084FC), 1.15f)); sfx?.playKo()
                }
            }
            CharacterId.TIKO -> when (slot) {
                1 -> { // Lambat Waktu
                    t = applySlowSafe(applyDmg(t, 85f * mult, dir, false, GoldCoin), 3.0f)
                    c = addCombo(c, (85f * mult).toInt())
                    texts.add(FloatingText(nextId(), "WAKTU LAMBAT!", t.x, t.y + 138f, GoldCoin, 1.1f)); sfx?.playFreeze()
                }
                2 -> { // Mundur Diri (rewind small HP + blink back)
                    val oldHp = c.hpHistory.firstOrNull()?.second ?: c.hp
                    val rewindHp = max(c.hp, (c.hp + (oldHp - c.hp).coerceAtLeast(0f) * 0.45f)).coerceAtMost(c.maxHp)
                    c = c.copy(hp = rewindHp, x = (c.x - dir * 130f).coerceIn(WORLD_MIN_X, WORLD_MAX_X))
                    texts.add(FloatingText(nextId(), "PUTAR BALIK!", c.x, c.y + 140f, GoldCoin, 1.15f)); sfx?.playDash()
                }
                3 -> { // Hentikan Sebentar (time freeze 1.6s)
                    t = applyFreezeSafe(applyDmg(t.copy(timeFrozenTimer = 1.6f), 125f * mult, dir, false, GoldCoin), 1.6f)
                    c = addCombo(c, (125f * mult).toInt())
                    texts.add(FloatingText(nextId(), "BERHENTI!", t.x, t.y + 148f, GoldCoin, 1.25f)); sfx?.playFreeze()
                }
            }
            CharacterId.MELODI -> when (slot) {
                1 -> { // Gelombang Suara
                    projectiles.add(ArenaProjectile(nextId(), ProjectileKind.SOUND_WAVE, c.slot, c.team, c.x + dir * 32f, c.y + 58f, dir * 640f, 0f, 95f * mult, Color(0xFFF472B6), 20f, 2.5f, pierce = true))
                    texts.add(FloatingText(nextId(), "NADA SONIK!", c.x, c.y + 136f, Color(0xFFF472B6), 1.08f)); sfx?.playItem()
                }
                2 -> { // Akor Kebisingan (reverse controls 2s)
                    t = applyReverseSafe(applyDmg(t, 110f * mult, dir, false, Color(0xFFEC4899)), 2.0f)
                    c = addCombo(c, (110f * mult).toInt())
                    texts.add(FloatingText(nextId(), "TERBALIK!", t.x, t.y + 142f, Color(0xFFF472B6), 1.15f)); sfx?.playKick()
                }
                3 -> { // Distorsi Gitar (heavy wave + knockback)
                    beams.add(BeamEffect(c.x + dir * 20f, c.y + 58f, c.x + dir * 340f, c.y + 58f, Color(0xFFF472B6), 44f, 0.4f, 0.4f))
                    if (abs(t.x - c.x) < 350f) {
                        t = applyDmg(t, 150f * mult, dir, true, Color(0xFFEC4899))
                        c = addCombo(c, (150f * mult).toInt())
                    }
                    texts.add(FloatingText(nextId(), "DISTORSI!", c.x, c.y + 142f, Color(0xFFF472B6), 1.2f)); sfx?.playKo()
                }
            }
            CharacterId.KIRA -> when (slot) {
                1 -> { // Pantulan Cahaya (mirror laser)
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 62f, c.x + dir * 300f, c.y + 62f, Color(0xFFE2E8F0), 28f, 0.34f, 0.34f))
                    if (abs(t.x - c.x) < 310f) {
                        t = applyBlindSafe(applyDmg(t, 100f * mult, dir, false, Color(0xFFE2E8F0)), 1.5f)
                        c = addCombo(c, (100f * mult).toInt())
                    }
                    texts.add(FloatingText(nextId(), "PANTULAN!", c.x, c.y + 136f, Color(0xFFE2E8F0), 1.08f)); sfx?.playDash()
                }
                2 -> { // Bayangan Cermin (mirror clone 180 HP)
                    clones.add(CloneEntity(nextId(), (c.x + dir * 60f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), 0f, dir * 280f, 0f, dir, c.slot, c.team, Color(0xFFE2E8F0), 6.5f, 6.5f, kind = "KIRA_MIRROR", hp = 180f, maxHp = 180f, damage = 26f, displayName = "Cermin"))
                    texts.add(FloatingText(nextId(), "KLON CERMIN!", c.x, c.y + 138f, Color(0xFFE2E8F0), 1.1f)); sfx?.playItem()
                }
                3 -> { // Tukar Posisi Cermin
                    val ox = c.x; val tx = t.x
                    c = c.copy(x = tx, facing = if (ox >= tx) 1 else -1)
                    t = applyDmg(t.copy(x = ox), 135f * mult, -dir, true, Color(0xFF94A3B8))
                    c = addCombo(c, (135f * mult).toInt())
                    texts.add(FloatingText(nextId(), "ILUSI CERMIN!", c.x, c.y + 140f, Color(0xFFE2E8F0), 1.15f)); sfx?.playDash()
                }
            }
            CharacterId.INKA -> when (slot) {
                1 -> { // Tebasan Tinta (bonus if ink marked)
                    val bonus = if (t.inkMarkTimer > 0f) 1.15f else 1f
                    projectiles.add(ArenaProjectile(nextId(), ProjectileKind.INK_SLASH, c.slot, c.team, c.x + dir * 32f, c.y + 56f, dir * 700f, 0f, 105f * mult * bonus, Color(0xFF312E81), 22f, 2.5f, pierce = true))
                    texts.add(FloatingText(nextId(), "PEDANG TINTA!", c.x, c.y + 136f, Color(0xFF818CF8), 1.08f)); sfx?.playDash()
                }
                2 -> { // Dinding Tinta (250 HP wall)
                    inkWalls.add(InkWallEffect(nextId(), (c.x + dir * 88f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), c.slot, c.team, 250f, 250f, 5.5f, 5.5f))
                    texts.add(FloatingText(nextId(), "DINDING TINTA!", c.x, c.y + 138f, Color(0xFF6366F1), 1.1f)); sfx?.playRoot()
                }
                3 -> { // Serigala Tinta (200 HP ink wolf summon)
                    clones.add(CloneEntity(nextId(), (c.x + dir * 68f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), 0f, dir * 330f, 0f, dir, c.slot, c.team, Color(0xFF1E1B4B), 7.0f, 7.0f, kind = "INK_WOLF", hp = 200f, maxHp = 200f, damage = 32f, displayName = "Serigala Tinta"))
                    texts.add(FloatingText(nextId(), "SERIGALA TINTA!", c.x, c.y + 142f, Color(0xFF818CF8), 1.15f)); sfx?.playKick()
                }
            }
            CharacterId.BESI -> when (slot) {
                1 -> { // Pecahan Besi
                    repeat(3) { i ->
                        projectiles.add(ArenaProjectile(nextId(), ProjectileKind.IRON_SHARD, c.slot, c.team, c.x + dir * 32f, c.y + 52f + (i - 1) * 14f, dir * 720f, 0f, 34f * mult, Color(0xFF94A3B8), 12f, 2.4f))
                    }
                    texts.add(FloatingText(nextId(), "PECAHAN BESI!", c.x, c.y + 136f, Color(0xFFCBD5E1), 1.08f)); sfx?.playDash()
                }
                2 -> { // Tarik Magnet
                    t = applyDmg(t.copy(x = (c.x + dir * 76f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), magnetAttachTimer = 3.5f), 110f * mult, -dir, false, Color(0xFF60A5FA))
                    c = addCombo(c, (110f * mult).toInt())
                    texts.add(FloatingText(nextId(), "MAGNET TARIK!", t.x, t.y + 140f, Color(0xFF60A5FA), 1.15f)); sfx?.playKick()
                }
                3 -> { // Tolak Besi Raksasa
                    t = applyDmg(t, 155f * mult, dir, true, Color(0xFF94A3B8)).copy(vx = dir * 580f, vy = 220f)
                    c = addCombo(c, (155f * mult).toInt())
                    texts.add(FloatingText(nextId(), "HANTAMAN BESI!", c.x, c.y + 142f, Color(0xFFCBD5E1), 1.18f)); sfx?.playKo(); shake = 11f
                }
            }
            CharacterId.PASIR -> when (slot) {
                1 -> { // Semburan Pasir (blind)
                    projectiles.add(ArenaProjectile(nextId(), ProjectileKind.SAND_BLAST, c.slot, c.team, c.x + dir * 34f, c.y + 56f, dir * 640f, 0f, 95f * mult, Color(0xFFEAB308), 22f, 2.4f))
                    if (abs(t.x - c.x) < 250f) t = applyBlindSafe(t, 1.8f)
                    texts.add(FloatingText(nextId(), "BADAI PASIR!", c.x, c.y + 136f, Color(0xFFFDE047), 1.08f)); sfx?.playDash()
                }
                2 -> { // Tangan Pasir (grab + root 1.5s)
                    sandHands.add(SandHandEffect(nextId(), t.x, c.slot, Color(0xFFD97706), 1.5f, 1.5f))
                    t = applyRootSafe(applyDmg(t, 118f * mult, dir, false, Color(0xFFF59E0B)), 1.5f)
                    c = addCombo(c, (118f * mult).toInt())
                    texts.add(FloatingText(nextId(), "TANGAN PASIR!", t.x, t.y + 142f, Color(0xFFFBBF24), 1.15f)); sfx?.playRoot()
                }
                3 -> { // Tubuh Pasir (intangible 2.2s + teleport)
                    c = c.copy(sandBodyTimer = 2.2f, x = (t.x - dir * 82f).coerceIn(WORLD_MIN_X, WORLD_MAX_X))
                    texts.add(FloatingText(nextId(), "TUBUH PASIR!", c.x, c.y + 142f, Color(0xFFFDE047), 1.15f)); sfx?.playDash()
                }
            }
            CharacterId.DALANG -> when (slot) {
                1 -> { // Benang Tajam
                    beams.add(BeamEffect(c.x + dir * 24f, c.y + 62f, c.x + dir * 290f, c.y + 56f, Color(0xFFC084FC), 16f, 0.32f, 0.32f, isWhip = true))
                    if (abs(t.x - c.x) < 300f) {
                        t = applyDmg(t.copy(threadMarkTimer = 4.5f), 100f * mult, dir, false, Color(0xFFC084FC))
                        c = addCombo(c, (100f * mult).toInt())
                    }
                    texts.add(FloatingText(nextId(), "BENANG WAYANG!", c.x, c.y + 136f, Color(0xFFC084FC), 1.08f)); sfx?.playDash()
                }
                2 -> { // Serangan Wayang Kembar (2 floating puppets slash!)
                    slashes.add(SlashEffect(t.x - 28f, t.y + 64f, 1, Color(0xFFA855F7), false, false, 0.3f, 0.3f, style = "CROSS", scale = 1.1f))
                    slashes.add(SlashEffect(t.x + 28f, t.y + 64f, -1, Color(0xFFE879F9), false, false, 0.3f, 0.3f, style = "CROSS", scale = 1.1f))
                    t = applyDmg(t, 128f * mult, dir, true, Color(0xFFA855F7))
                    c = addCombo(c, (128f * mult).toInt())
                    texts.add(FloatingText(nextId(), "DUA WAYANG!", t.x, t.y + 142f, Color(0xFFE879F9), 1.15f)); sfx?.playKick()
                }
                3 -> { // Kendali Wayang: mind control enemy (3s / 5s if >=2 enemies+summons) OR latch 160/4s
                    val enemyCount = fighters.count { it != null && !it.isDead && it.team != c.team } +
                        clones.count { it.ownerTeam != c.team && it.hp > 0f }
                    val dur = if (enemyCount >= 2) 5.0f else 3.0f
                    val controllableSummon = clones.indexOfFirst { it.ownerTeam != c.team && it.hp > 0f && it.controlledTimer <= 0f }
                    if (controllableSummon >= 0 && t.isFusion) {
                        val sc = clones[controllableSummon]
                        clones[controllableSummon] = sc.copy(ownerTeam = c.team, ownerSlot = c.slot, controlledBySlot = c.slot, controlledTimer = 5.0f, facing = -sc.facing)
                        texts.add(FloatingText(nextId(), "SUMMON DIKENDALIKAN!", sc.x, sc.y + 142f, Color(0xFFE879F9), 1.2f))
                    } else if (!t.isFusion && t.controlImmuneTimer <= 0f) {
                        t = applyMindControlSafe(t, c.slot, dur)
                        c = c.copy(dalangControllingTimer = dur, dalangControlTargetSlot = t.slot, dalangControlDmgTaken = 0f)
                        texts.add(FloatingText(nextId(), "BONEKA ${dur.toInt()}s!", t.x, t.y + 148f, Color(0xFFE879F9), 1.25f))
                    } else {
                        t = applyDmg(t, 160f * mult, dir, true, Color(0xFFA855F7))
                        c = addCombo(c, (160f * mult).toInt())
                        texts.add(FloatingText(nextId(), "JERAT WAYANG -160!", t.x, t.y + 145f, Color(0xFFC084FC), 1.2f))
                    }
                    sfx?.playItem()
                }
            }
            CharacterId.CACA -> when (slot) {
                1 -> { // Lempar Kapsul
                    projectiles.add(ArenaProjectile(nextId(), ProjectileKind.CAPSULE, c.slot, c.team, c.x + dir * 32f, c.y + 56f, dir * 650f, 0f, 92f * mult, Color(0xFF38BDF8), 16f, 2.4f))
                    texts.add(FloatingText(nextId(), "KAPSUL GACHA!", c.x, c.y + 136f, Color(0xFFFACC15), 1.08f)); sfx?.playDash()
                }
                2 -> { // Panggil Acak 50:50 (max 2 alive, 40% HP / 60% dmg, summon can't summon!)
                    if (!c.isCacaSummon) {
                        spawnCacaSummon(c, fighters, clones, texts, nextId)
                        sfx?.playItem()
                    } else {
                        t = applyDmg(t, 90f * mult, dir, false, Color(0xFF38BDF8))
                    }
                }
                3 -> { // Panggil Cepat + Ledakan Kapsul
                    if (!c.isCacaSummon) spawnCacaSummon(c, fighters, clones, texts, nextId)
                    if (abs(t.x - c.x) < 230f) {
                        t = applyDmg(t, 115f * mult, dir, true, GoldCoin)
                        c = addCombo(c, (115f * mult).toInt())
                    }
                    texts.add(FloatingText(nextId(), "GACHA COMBO!", c.x, c.y + 145f, GoldCoin, 1.2f)); sfx?.playKick()
                }
            }
            else -> return null
        }
        return Triple(c, t, shake)
    }

    fun handleExtendedUltimate(
        cStart: FighterState,
        tStart: FighterState,
        ally: FighterState?,
        fighters: Array<FighterState?>,
        particles: MutableList<Particle>,
        slashes: MutableList<SlashEffect>,
        texts: MutableList<FloatingText>,
        clones: MutableList<CloneEntity>,
        cracks: MutableList<GroundCrack>,
        blackHoles: MutableList<BlackHoleEffect>,
        applyDmg: (FighterState, Float, Int, Boolean, Color?) -> FighterState,
        addCombo: (FighterState, Int) -> FighterState,
        nextId: () -> Int
    ): Pair<FighterState, FighterState>? {
        val dir = if (tStart.x >= cStart.x) 1 else -1
        var c = cStart
        var t = tStart
        val mult = c.damageBonusMult
        val ultScale = 0.70f

        when (c.characterId) {
            CharacterId.NARUTO -> {
                // Kurama Cengkeram: 2.5s grip + bunshins beat 340
                val dmg = (340f * mult * ultScale).coerceAtMost(500f)
                t = applyDmg(t, dmg, dir, true, Color(0xFFFACC15)).copy(stunTimer = 2.0f, vx = 0f)
                c = addCombo(c.copy(kuramaModeTimer = 6.0f), dmg.toInt())
                cracks.add(GroundCrack(t.x, 3.2f, 3.2f, Color(0xFFFACC15)))
                texts.add(FloatingText(nextId(), "KURAMA CENGKERAM!", t.x, t.y + 156f, GoldCoin, 1.35f))
                return c to t
            }
            CharacterId.SASUKE -> {
                // Susanoo Sempurna: giant straight slash 340
                val dmg = (340f * mult * ultScale).coerceAtMost(500f)
                slashes.add(SlashEffect(t.x, t.y + 72f, dir, Color(0xFFA855F7), true, true, 0.9f, 0.9f, style = "SWORD", scale = 2.1f))
                t = applyDmg(t, dmg, dir, true, Color(0xFFA855F7)).copy(vx = dir * 600f, vy = 260f)
                c = addCombo(c.copy(susanooTimer = 5.0f, susanooHitsLeft = 3), dmg.toInt())
                texts.add(FloatingText(nextId(), "SUSANOO SEMPURNA!", t.x, t.y + 158f, Color(0xFFC084FC), 1.35f))
                return c to t
            }
            CharacterId.SAKURA -> {
                // Katsuyu: 300 acid + heal self & ally 100
                val dmg = (300f * mult * ultScale).coerceAtMost(500f)
                t = applyDmg(t, dmg, dir, true, Color(0xFF86EFAC)).copy(poisonTimer = 4.0f)
                c = addCombo(c.copy(hp = (c.hp + 100f).coerceAtMost(c.maxHp)), dmg.toInt())
                if (ally != null && !ally.isDead) {
                    fighters[ally.slot] = ally.copy(hp = (ally.hp + 100f).coerceAtMost(ally.maxHp))
                    texts.add(FloatingText(nextId(), "KATSUYU +100!", ally.x, ally.y + 145f, Color(0xFF4ADE80), 1.15f))
                }
                texts.add(FloatingText(nextId(), "KATSUYU ASAM!", t.x, t.y + 155f, Color(0xFF4ADE80), 1.3f))
                return c to t
            }
            CharacterId.LUNA -> {
                val dmg = (290f * mult * ultScale).coerceAtMost(500f)
                blackHoles.add(BlackHoleEffect(nextId(), (c.x + t.x) * 0.5f, 80f, c.slot, c.team, Color(0xFF9333EA), 3.2f, 3.2f))
                t = applyDmg(t, dmg, dir, true, Color(0xFFC084FC))
                return addCombo(c, dmg.toInt()) to t
            }
            CharacterId.TIKO -> {
                val dmg = (270f * mult * ultScale).coerceAtMost(500f)
                val oldHp = c.hpHistory.firstOrNull()?.second ?: c.hp
                c = c.copy(hp = max(c.hp, min(c.maxHp, oldHp + 150f)))
                t = applyFreezeSafe(applyDmg(t, dmg, dir, true, GoldCoin), 2.2f)
                texts.add(FloatingText(nextId(), "HENTI WAKTU!", t.x, t.y + 155f, GoldCoin, 1.35f))
                return addCombo(c, dmg.toInt()) to t
            }
            CharacterId.MELODI -> {
                val dmg = (310f * mult * ultScale).coerceAtMost(500f)
                t = applyReverseSafe(applyDmg(t, dmg, dir, true, Color(0xFFF472B6)).copy(stunTimer = 1.3f), 2.0f)
                texts.add(FloatingText(nextId(), "KONSER TERAKHIR!", t.x, t.y + 155f, Color(0xFFF472B6), 1.3f))
                return addCombo(c, dmg.toInt()) to t
            }
            CharacterId.KIRA -> {
                val dmg = (300f * mult * ultScale).coerceAtMost(500f)
                repeat(2) { i ->
                    clones.add(CloneEntity(nextId(), (t.x + if (i == 0) -75f else 75f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), 0f, if (i == 0) 320f else -320f, 0f, if (i == 0) 1 else -1, c.slot, c.team, Color(0xFFE2E8F0), 4.5f, 4.5f, kind = "KIRA_MIRROR", hp = 160f, maxHp = 160f, damage = 26f))
                }
                t = applyBlindSafe(applyDmg(t, dmg, dir, true, Color(0xFFE2E8F0)), 2.0f)
                return addCombo(c, dmg.toInt()) to t
            }
            CharacterId.INKA -> {
                val dmg = (320f * mult * ultScale).coerceAtMost(500f)
                cracks.add(GroundCrack(t.x, 3.0f, 3.0f, Color(0xFF312E81)))
                clones.add(CloneEntity(nextId(), (c.x + dir * 70f).coerceIn(WORLD_MIN_X, WORLD_MAX_X), 0f, dir * 350f, 0f, dir, c.slot, c.team, Color(0xFF1E1B4B), 6.0f, 6.0f, kind = "INK_WOLF", hp = 260f, maxHp = 260f, damage = 38f))
                t = applyDmg(t, dmg, dir, true, Color(0xFF818CF8))
                return addCombo(c, dmg.toInt()) to t
            }
            CharacterId.BESI -> {
                val dmg = (325f * mult * ultScale).coerceAtMost(500f)
                cracks.add(GroundCrack(t.x, 3.0f, 3.0f, Color(0xFF94A3B8)))
                t = applyDmg(t, dmg, dir, true, Color(0xFFCBD5E1)).copy(stunTimer = 1.4f, vx = dir * 560f)
                return addCombo(c, dmg.toInt()) to t
            }
            CharacterId.PASIR -> {
                val dmg = (315f * mult * ultScale).coerceAtMost(500f)
                t = applyBlindSafe(applyRootSafe(applyDmg(t, dmg, dir, true, Color(0xFFEAB308)), 1.8f), 2.0f)
                texts.add(FloatingText(nextId(), "KUBURAN PASIR!", t.x, t.y + 155f, GoldCoin, 1.3f))
                return addCombo(c, dmg.toInt()) to t
            }
            CharacterId.DALANG -> {
                val dmg = (310f * mult * ultScale).coerceAtMost(500f)
                t = applyDmg(t, dmg, dir, true, Color(0xFFC084FC)).copy(stunTimer = 1.6f)
                texts.add(FloatingText(nextId(), "PENTAS WAYANG!", t.x, t.y + 155f, Color(0xFFE879F9), 1.35f))
                return addCombo(c, dmg.toInt()) to t
            }
            CharacterId.CACA -> {
                // Ult Jackpot: summon 2 units immediately + capsule blast
                if (!c.isCacaSummon) {
                    spawnCacaSummon(c, fighters, clones, texts, nextId)
                    spawnCacaSummon(c, fighters, clones, texts, nextId)
                }
                val dmg = (265f * mult * ultScale).coerceAtMost(500f)
                t = applyDmg(t, dmg, dir, true, GoldCoin)
                texts.add(FloatingText(nextId(), "JACKPOT GACHA!", c.x, c.y + 155f, GoldCoin, 1.35f))
                return addCombo(c, dmg.toInt()) to t
            }
            else -> return null
        }
    }

    /**
     * Pure 50:50 random Character vs Monster summon for Caca (max 2 alive, 40% HP / 60% dmg, NO pity!).
     */
    fun spawnCacaSummon(
        caster: FighterState,
        fighters: Array<FighterState?>,
        clones: MutableList<CloneEntity>,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ) {
        val current = clones.filter { it.ownerSlot == caster.slot && it.kind == "CACA_SUMMON" && it.hp > 0f }
        if (current.size >= 2) {
            clones.remove(current.first())
        }
        val rollChar = Random.nextBoolean() // EXACT 50:50!
        val spawnX = (caster.x + caster.facing * (70f + Random.nextFloat() * 35f)).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
        if (rollChar) {
            val pool = GameData.playableCharacters.filter { it.id != CharacterId.CACA && !it.isSecret }
            val picked = pool.random()
            val sHp = (picked.maxHp * 0.40f).coerceAtLeast(180f)
            val sDmg = (34f * picked.damageMultiplier * 0.60f).coerceAtLeast(14f)
            clones.add(
                CloneEntity(
                    id = nextId(),
                    x = spawnX, y = 0f, vx = caster.facing * 200f, vy = 0f,
                    facing = caster.facing, ownerSlot = caster.slot, ownerTeam = caster.team,
                    color = picked.glowColor, life = 16f, maxLife = 16f,
                    kind = "CACA_SUMMON", hp = sHp, maxHp = sHp, damage = sDmg,
                    summonCharId = picked.id, displayName = picked.name
                )
            )
            texts.add(FloatingText(nextId(), "GACHA: ${picked.name.uppercase()}!", spawnX, 148f, picked.glowColor, 1.15f))
        } else {
            val picked = MonsterCatalog.allMonsters.random()
            val sHp = (picked.maxHp * 0.40f).coerceIn(160f, 650f)
            val sDmg = (picked.damage * 0.60f).coerceIn(14f, 48f)
            clones.add(
                CloneEntity(
                    id = nextId(),
                    x = spawnX, y = 0f, vx = caster.facing * 180f, vy = 0f,
                    facing = caster.facing, ownerSlot = caster.slot, ownerTeam = caster.team,
                    color = picked.glowColor, life = 16f, maxLife = 16f,
                    kind = "CACA_SUMMON", hp = sHp, maxHp = sHp, damage = sDmg,
                    summonCharId = picked.mappedCharacterId, summonMonsterId = picked.id,
                    displayName = picked.name
                )
            )
            texts.add(FloatingText(nextId(), "GACHA: ${picked.name.uppercase()}!", spawnX, 148f, picked.glowColor, 1.12f))
        }
    }

    /**
     * Dalang's 2 floating puppets — ALWAYS visible behind/beside Dalang while alive!
     */
    fun buildDalangPuppets(fighters: Array<FighterState?>, animTime: Float): List<DalangPuppetVisual> {
        val list = mutableListOf<DalangPuppetVisual>()
        for (f in fighters) {
            if (f == null || f.isDead || f.characterId != CharacterId.DALANG) continue
            val isGiant = f.action == FighterAction.ULTIMATE
            val attacking = f.action == FighterAction.SKILL || f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || isGiant
            val bob0 = kotlin.math.sin(animTime * 4.2f + f.slot) * 10f
            val bob1 = kotlin.math.sin(animTime * 4.2f + f.slot + 2.1f) * 10f
            val reach = if (attacking) 52f else 0f
            list.add(
                DalangPuppetVisual(
                    ownerSlot = f.slot,
                    index = 0,
                    x = (f.x - f.facing * 42f + f.facing * reach).coerceIn(WORLD_MIN_X, WORLD_MAX_X),
                    y = f.y + 88f + bob0,
                    facing = f.facing,
                    attacking = attacking,
                    giant = isGiant,
                    color = f.auraColor
                )
            )
            list.add(
                DalangPuppetVisual(
                    ownerSlot = f.slot,
                    index = 1,
                    x = (f.x + f.facing * 36f + f.facing * reach * 0.7f).coerceIn(WORLD_MIN_X, WORLD_MAX_X),
                    y = f.y + 108f + bob1,
                    facing = f.facing,
                    attacking = attacking,
                    giant = isGiant,
                    color = Color(0xFFE879F9)
                )
            )
        }
        return list
    }

    /**
     * Try activating Fusion Duo for a team (2v2 only, both alive, both energy == 100, once per match).
     */
    fun tryFuseTeam(
        team: Int,
        fighters: Array<FighterState?>,
        particles: MutableList<Particle>,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ): Boolean {
        val mainSlot = if (team == 0) 0 else 1
        val allySlot = if (team == 0) 2 else 3
        val a = fighters[mainSlot] ?: return false
        val b = fighters[allySlot] ?: return false
        if (a.isDead || b.isDead || a.isFusion || b.isFusion) return false
        if (a.energy < 100f || b.energy < 100f) return false

        val info = GameData.buildFusionInfo(a.characterId, b.characterId)
        val combinedHp = (a.hp + b.hp).coerceAtMost(1500f)
        val combinedMax = (a.maxHp + b.maxHp).coerceAtMost(1500f)
        val midX = ((a.x + b.x) * 0.5f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
        fighters[mainSlot] = a.copy(
            x = midX,
            hp = combinedHp,
            maxHp = combinedMax,
            energy = 0f,
            damageBonusMult = max(a.damageBonusMult, b.damageBonusMult) * 1.15f,
            isFusion = true,
            fusionPartnerChar = b.characterId,
            fusionPartnerSkinId = b.skinId,
            fusionTimer = 10.0f,
            fusionName = info.name,
            fusionSpecialTag = info.tag,
            displayNameOverride = info.name,
            stunTimer = 0f,
            freezeTimer = 0f,
            mindControlledTimer = 0f,
            mindControlledBySlot = -1
        )
        // Partner stays merged/hidden inside mainSlot during fusion
        fighters[allySlot] = b.copy(isDead = true, hp = 0f, energy = 0f, x = midX)
        texts.add(FloatingText(nextId(), "FUSION: ${info.name}!", midX, 172f, GoldCoin, 1.45f, 1.8f, 1.8f))
        repeat(28) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 110f + Random.nextFloat() * 240f
            particles.add(Particle(midX, 68f, kotlin.math.cos(ang) * spd, kotlin.math.sin(ang) * spd, info.color1, 7f, 0.7f, 0.7f))
        }
        return true
    }

    /**
     * Splits fusion cleanly when fusionTimer hits 0 (if fusion died, BOTH stay dead!).
     */
    fun splitExpiredFusion(
        team: Int,
        fighters: Array<FighterState?>,
        texts: MutableList<FloatingText>,
        nextId: () -> Int
    ) {
        val mainSlot = if (team == 0) 0 else 1
        val allySlot = if (team == 0) 2 else 3
        val fused = fighters[mainSlot] ?: return
        val partner = fighters[allySlot] ?: return
        if (!fused.isFusion || fused.fusionTimer > 0f) return
        if (fused.isDead || fused.hp <= 0f) return

        val mainDef = GameData.getCharacter(fused.characterId)
        val partnerDef = GameData.getCharacter(partner.characterId)
        val halfHp = (fused.hp * 0.5f).coerceAtLeast(1f)
        val mainMax = mainDef.maxHp.toFloat()
        val partnerMax = partnerDef.maxHp.toFloat()
        fighters[mainSlot] = fused.copy(
            hp = halfHp.coerceAtMost(mainMax),
            maxHp = mainMax,
            x = (fused.x - 36f).coerceIn(WORLD_MIN_X, WORLD_MAX_X),
            isFusion = false,
            fusionPartnerChar = null,
            fusionPartnerSkinId = "",
            fusionTimer = 0f,
            fusionName = "",
            fusionSpecialTag = "",
            displayNameOverride = null
        )
        fighters[allySlot] = partner.copy(
            isDead = false,
            hp = halfHp.coerceAtMost(partnerMax),
            maxHp = partnerMax,
            x = (fused.x + 36f).coerceIn(WORLD_MIN_X, WORLD_MAX_X),
            action = FighterAction.IDLE
        )
        texts.add(FloatingText(nextId(), "FUSION BERAKHIR!", fused.x, 152f, GoldCoin, 1.15f))
    }
}
