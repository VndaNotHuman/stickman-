package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.MinionEntity
import com.example.game.SkillPhase
import com.example.game.SkinRarity
import com.example.ui.theme.BimoGreen
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.DewiYellow
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RakaFlame
import com.example.ui.theme.SintaCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 2D Segmented Skeletal Rig Renderer — Upgraded for all 13 playable fighters + 6 monsters/boss.
 * - Real torso rotation / windup-active-recovery pose bending
 * - Active lunging spirit beasts (claw, bite, leap, crash, roar)
 * - Weapons clearly visible in hand in ALL poses!
 * - Skin rarity effects (Langka trails, Epik burning aura, Elite hover-glide + armored larger spirit + Eza wings)
 */
fun DrawScope.drawSegmentedFighter(
    f: FighterState,
    scaleX: Float,
    groundY: Float,
    scaleY: Float,
    animTime: Float,
    ox: Float,
    oy: Float,
    forcedKneelByEza: Boolean
) {
    val wobbleX = if (f.hitWobbleTimer > 0f) sin(animTime * 68f) * 9f * (f.hitWobbleTimer / 0.25f) else 0f
    val cx = f.x * scaleX + ox + wobbleX
    val feetY = groundY - f.y * scaleY + oy
    val baseUnit = 1.32f * scaleY.coerceIn(0.68f, 1.38f)

    val sizeMult = when (f.characterId) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA -> 1.04f
        CharacterId.RAKA -> 1.06f
        CharacterId.SINTA -> 0.98f
        CharacterId.BIMO -> 0.92f
        CharacterId.DEWI -> 0.88f
        CharacterId.TANIA -> 0.98f
        CharacterId.GILANG -> 1.02f
        CharacterId.NADIA -> 0.96f
        CharacterId.FAJAR -> 1.04f
        CharacterId.KIAN -> 1.12f
        CharacterId.NARUTO -> 0.96f
        CharacterId.SASUKE -> 1.02f
        CharacterId.SAKURA -> 0.94f
        CharacterId.LUNA -> 0.97f
        CharacterId.TIKO -> 0.90f
        CharacterId.MELODI -> 0.95f
        CharacterId.KIRA -> 0.98f
        CharacterId.INKA -> 1.00f
        CharacterId.BESI -> 1.02f
        CharacterId.PASIR -> 1.00f
        CharacterId.DALANG -> 0.99f
        CharacterId.CACA -> 0.92f
        CharacterId.MORVA -> 1.00f
        CharacterId.JUSIN -> 1.02f
        CharacterId.SERA -> 0.98f
        CharacterId.DAMAR -> 1.00f
        CharacterId.OBITO -> 1.03f
        CharacterId.MADARA -> 1.06f
        CharacterId.KAKASHI -> 1.02f
        CharacterId.HASHIRAMA -> 1.05f
        CharacterId.KECOA_RAKSASA -> 0.72f
        CharacterId.TIKUS_GOT -> 0.80f
        CharacterId.GOLEM_BATU -> 1.34f
        CharacterId.KUNTILANAK_SEKOLAH -> 1.06f
        CharacterId.POCONG_KANTIN -> 1.02f
        CharacterId.KEPALA_SEKOLAH_IBLIS -> if (f.bossPhase >= 3) 1.38f else 1.15f
    }
    val u = baseUnit * sizeMult
    val isElite = f.skinRarity == SkinRarity.ELITE && !f.characterId.isMonster
    val isEpic = f.skinRarity == SkinRarity.EPIC && !f.characterId.isMonster
    val isRare = f.skinRarity == SkinRarity.RARE && !f.characterId.isMonster
    val hoverOffset = when {
        f.characterId == CharacterId.JUSIN && f.karmaUltTimer > 0f -> (22f + sin(animTime * 4f) * 5f) * u
        f.characterId == CharacterId.JUSIN -> (8f + sin(animTime * 3.5f + f.slot) * 3.5f) * u
        f.characterId == CharacterId.MADARA && f.juubiModeTimer > 0f -> (18f + sin(animTime * 4.5f) * 4f) * u
        isElite && f.action != FighterAction.FALL && !f.isKneeling -> (13f + sin(animTime * 5.2f + f.slot) * 4.5f) * u
        else -> 0f
    }
    val drawFeetY = feetY - hoverOffset
    // Untargetable states: Kamui vanish / Banish!
    if (f.banishTimer > 0f || f.kamuiHideTimer > 0f) {
        val swirlR = (28f + sin(animTime * 18f) * 6f) * u
        val sc = Offset(cx, drawFeetY - 46f * u)
        drawCircle(Color(0xFF0F172A).copy(alpha = 0.65f), radius = swirlR, center = sc)
        drawCircle(if (f.kamuiHideTimer > 0f) Color(0xFFEA580C) else Color(0xFF38BDF8), radius = swirlR, center = sc, style = Stroke(width = 3.5f * u))
        return
    }

    // Strong grounded contact shadow beneath feet
    val shadowScale = (1f - ((f.y + hoverOffset / scaleY.coerceAtLeast(0.5f)) / 300f)).coerceIn(0.32f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.52f * shadowScale),
        topLeft = Offset(cx - 34f * u * shadowScale, groundY - 7f + oy),
        size = Size(68f * u * shadowScale, 14f)
    )

    // Light trails for dashes & Rare/Epic/Elite skins
    val trailActive = f.ghostPositions.isNotEmpty() || ((isRare || isEpic || isElite) &&
        (f.action == FighterAction.WALK || f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || f.action == FighterAction.SKILL || f.action == FighterAction.DASH))
    for ((idx, pos) in f.ghostPositions.withIndex()) {
        val alpha = (if (isElite) 0.42f else if (isEpic) 0.34f else 0.28f) * (1f - idx / 6f)
        drawCircle(
            color = f.auraColor.copy(alpha = alpha),
            radius = (if (isElite) 26f else 22f) * u,
            center = Offset(pos.first * scaleX + ox, groundY - (pos.second + 54f) * scaleY + oy)
        )
    }
    if (trailActive && !f.characterId.isMonster) {
        val tDir = -f.facing.toFloat()
        for (i in 1..3) {
            val tx = cx + tDir * (14f + i * 14f) * u
            val ty = drawFeetY - (40f + sin(animTime * 14f + i) * 14f) * u
            drawCircle(color = f.auraColor.copy(alpha = 0.36f - i * 0.09f), radius = (11f - i * 2f) * u, center = Offset(tx, ty))
        }
    }

    // Floating active spirit beast (lunges forward & enlarges when attacking/skilling!)
    if (!f.characterId.isMonster) {
        if (hasPixelStyle(f.characterId)) {
            drawPixelSpirit(f, cx, drawFeetY, u, animTime)
        } else {
            drawFloatingSpirit(f, cx, drawFeetY, u, animTime)
        }
    }

    // Aura flare around fighter (scales with auraTier every 5 upgrade levels!)
    val energyRatio = (f.energy / 100f).coerceIn(0f, 1f)
    val tierBoost = f.auraTier * 0.09f
    val rarityBoost = when {
        isElite -> 0.30f
        isEpic -> 0.18f
        isRare -> 0.08f
        else -> 0f
    }
    val auraPulse = 1f + sin(animTime * (if (energyRatio >= 1f || isElite) 14f else 7f) + f.slot) * 0.12f
    val auraR = (58f + energyRatio * 24f) * (1f + tierBoost + rarityBoost) * u * auraPulse
    val auraAlpha = (0.38f + energyRatio * 0.24f + f.auraTier * 0.04f + rarityBoost * 0.4f).coerceIn(0.32f, 0.85f)
    if (hasPixelStyle(f.characterId)) {
        drawPixelAura(f, cx, drawFeetY, u, animTime)
    } else {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(f.auraColor.copy(alpha = auraAlpha), Color.Transparent),
                center = Offset(cx, drawFeetY - 52f * u),
                radius = auraR
            ),
            radius = auraR,
            center = Offset(cx, drawFeetY - 52f * u)
        )
        if (f.auraTier >= 1 && !f.characterId.isMonster) {
            drawCircle(
                color = f.scarfColor.copy(alpha = (0.28f + f.auraTier * 0.06f).coerceAtMost(0.75f)),
                radius = auraR * 0.78f,
                center = Offset(cx, drawFeetY - 52f * u),
                style = Stroke(width = (1.5f + f.auraTier * 0.45f) * u)
            )
        }

        // Continuous burning aura flames for Epik & Elite skins
        if (isEpic || isElite) {
            val flameCount = if (isElite) 6 else 4
            for (i in 0 until flameCount) {
                val phase = animTime * (7f + i) + i * 1.4f
                val fx = cx + sin(phase) * (24f + (i % 2) * 10f) * u
                val fy = drawFeetY - ((phase * 18f) % 92f) * u
                val r = (if (isElite) 9f else 6.5f) * u
                drawCircle(color = (if (isElite && i % 2 == 0) GoldCoin else f.auraColor).copy(alpha = 0.65f), radius = r, center = Offset(fx, fy))
            }
        }
    }

    // Monster vs Playable Human Rig
    if (f.characterId.isMonster) {
        when (f.characterId) {
            CharacterId.KECOA_RAKSASA -> drawKecoaRig(cx, feetY, u, f, animTime)
            CharacterId.TIKUS_GOT -> drawTikusRig(cx, feetY, u, f, animTime)
            CharacterId.GOLEM_BATU -> drawGolemRig(cx, feetY, u, f, animTime)
            CharacterId.KUNTILANAK_SEKOLAH -> drawKuntilanakRig(cx, feetY, u, f, animTime)
            CharacterId.POCONG_KANTIN -> drawPocongRig(cx, feetY, u, f, animTime)
            CharacterId.KEPALA_SEKOLAH_IBLIS -> drawBossKepsekRig(cx, feetY, u, f, animTime)
            else -> Unit
        }
    } else if (!drawFighterSprite(cx, drawFeetY, u, f, animTime)) {
        drawHumanSegmentedRig(cx, drawFeetY, u, f, animTime, forcedKneelByEza)
    }

    // Fire shield dome (Raka S3)
    if (f.fireShieldTimer > 0f) {
        val shieldR = 56f * u * auraPulse
        drawCircle(color = f.auraColor.copy(alpha = 0.25f), radius = shieldR, center = Offset(cx, drawFeetY - 50f * u))
        drawCircle(color = f.auraColor.copy(alpha = 0.80f), radius = shieldR, center = Offset(cx, drawFeetY - 50f * u), style = Stroke(width = 5f * u))
        for (i in 0..5) {
            val a = animTime * 7.5f + i * (2f * PI.toFloat() / 6f)
            drawCircle(GoldCoin.copy(alpha = 0.85f), radius = 6.5f * u, center = Offset(cx + cos(a) * shieldR, (drawFeetY - 50f * u) + sin(a) * shieldR * 0.78f))
        }
    }
    // Naruto Mode Kurama yellow chakra cloak!
    if (f.kuramaModeTimer > 0f) {
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFACC15).copy(alpha = 0.42f), Color.Transparent), center = Offset(cx, drawFeetY - 54f * u), radius = 78f * u),
            radius = 78f * u, center = Offset(cx, drawFeetY - 54f * u)
        )
        drawCircle(Color(0xFFFDE047).copy(alpha = 0.75f), radius = 58f * u * auraPulse, center = Offset(cx, drawFeetY - 54f * u), style = Stroke(width = 4f * u))
    }
    // Sasuke Jubah Susanoo purple ribcage!
    if (f.susanooTimer > 0f) {
        for (r in -1..1) {
            val ry = drawFeetY - (42f + r * 14f) * u
            drawArc(Color(0xFFA855F7).copy(alpha = 0.78f), 190f, 160f, false, Offset(cx - 42f * u, ry - 18f * u), Size(84f * u, 36f * u), style = Stroke(width = 6f * u, cap = StrokeCap.Round))
        }
    }
    // Fusion Duo dual-color glowing ring!
    if (f.isFusion && f.fusionPartnerChar != null) {
        val partnerColor = GameData.getCharacter(f.fusionPartnerChar).glowColor
        drawCircle(partnerColor.copy(alpha = 0.65f), radius = 66f * u * auraPulse, center = Offset(cx, drawFeetY - 52f * u), style = Stroke(width = 5f * u))
        drawCircle(f.auraColor.copy(alpha = 0.55f), radius = 74f * u, center = Offset(cx, drawFeetY - 52f * u), style = Stroke(width = 3f * u))
    }
    // Madara BLUE Susanoo giant ribcage + aura!
    if (f.blueSusanooTimer > 0f) {
        for (r in -1..2) {
            val ry = drawFeetY - (40f + r * 16f) * u
            drawArc(Color(0xFF3B82F6).copy(alpha = 0.85f), 185f, 170f, false, Offset(cx - 56f * u, ry - 22f * u), Size(112f * u, 44f * u), style = Stroke(width = 8f * u, cap = StrokeCap.Round))
        }
    }
    // Madara Juubi floating black Gudodama orbs!
    if (f.juubiModeTimer > 0f) {
        drawCircle(Color.White.copy(alpha = 0.35f), radius = 64f * u * auraPulse, center = Offset(cx, drawFeetY - 54f * u))
        for (i in 0..5) {
            val ang = animTime * 2.4f + i * (2f * PI.toFloat() / 6f)
            drawCircle(Color(0xFF09090B), radius = 7.5f * u, center = Offset(cx + cos(ang) * 48f * u, drawFeetY - 58f * u + sin(ang) * 32f * u))
        }
    }
    // Damar twin kodams floating behind shoulders!
    if (f.characterId == CharacterId.DAMAR) {
        val evilActive = f.kodamMode == 0 || f.damarUltTimer > 0f
        val goodActive = f.kodamMode == 1 || f.damarUltTimer > 0f
        if (f.damarUltTimer > 0f) {
            // Giant merged half-red half-white demon behind Damar!
            drawArc(Color(0xFFEF4444).copy(alpha = 0.72f), 90f, 180f, true, Offset(cx - 52f * u, drawFeetY - 126f * u), Size(104f * u, 88f * u))
            drawArc(Color(0xFFF8FAFC).copy(alpha = 0.72f), 270f, 180f, true, Offset(cx - 52f * u, drawFeetY - 126f * u), Size(104f * u, 88f * u))
        } else {
            val rEvil = if (evilActive) 18f * u else 10f * u
            val rGood = if (goodActive) 18f * u else 10f * u
            val bob = sin(animTime * 4.5f) * 4f * u
            drawCircle(Color(0xFFEF4444).copy(alpha = 0.88f), radius = rEvil, center = Offset(cx - 32f * u, drawFeetY - 78f * u + bob))
            drawCircle(Color(0xFFF8FAFC).copy(alpha = 0.88f), radius = rGood, center = Offset(cx + 32f * u, drawFeetY - 78f * u - bob))
        }
    }
    // Jusin cracked floating mirror behind + Cermin Karma golden barrier!
    if (f.characterId == CharacterId.JUSIN) {
        val mc = Offset(cx - f.facing * 26f * u, drawFeetY - 62f * u)
        drawOval(Color(0xFFE2E8F0).copy(alpha = 0.45f), Offset(mc.x - 16f * u, mc.y - 26f * u), Size(32f * u, 52f * u))
        drawOval(Color(0xFF38BDF8), Offset(mc.x - 16f * u, mc.y - 26f * u), Size(32f * u, 52f * u), style = Stroke(width = 2.6f * u))
        if (f.karmaUltTimer > 0f) {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.25f), radius = 64f * u * auraPulse, center = Offset(cx, drawFeetY - 52f * u))
            drawCircle(Color.White, radius = 64f * u * auraPulse, center = Offset(cx, drawFeetY - 52f * u), style = Stroke(width = 4.5f * u))
        }
    }
    // Generic Shield bubble (Jusin/Sera/Damar/Obito)
    if (f.genericShieldHp > 0f) {
        drawCircle(Color(0xFF7DD3FC).copy(alpha = 0.18f), radius = 56f * u, center = Offset(cx, drawFeetY - 50f * u))
        drawCircle(Color(0xFFE0F2FE).copy(alpha = 0.85f), radius = 56f * u, center = Offset(cx, drawFeetY - 50f * u), style = Stroke(width = 3.5f * u))
    }
    // Sera golden gate halo behind
    if (f.characterId == CharacterId.SERA) {
        drawArc(GoldCoin.copy(alpha = 0.65f), 180f, 180f, false, Offset(cx - 44f * u, drawFeetY - 122f * u), Size(88f * u, 88f * u), style = Stroke(width = 6f * u))
    }
    // Hashirama Sage Mode green-gold aura
    if (f.sageModeTimer > 0f) {
        drawCircle(Color(0xFF4ADE80).copy(alpha = 0.25f), radius = 68f * u * auraPulse, center = Offset(cx, drawFeetY - 54f * u))
        drawCircle(Color(0xFFD97706), radius = 60f * u, center = Offset(cx, drawFeetY - 54f * u), style = Stroke(width = 4f * u))
    }
    // Status markers above head!
    val markY = drawFeetY - 126f * u
    if (f.karmaMarkTimer > 0f) {
        drawCircle(Color(0xFF38BDF8), radius = 8f * u, center = Offset(cx, markY), style = Stroke(width = 2.5f * u))
    }
    if (f.graveLockTimer > 0f || f.seraChainTimer > 0f) {
        drawRect(GoldCoin, Offset(cx - 6f * u, markY - 8f * u), Size(12f * u, 14f * u), style = Stroke(width = 2.5f * u))
    }
    if (f.summonLockTimer > 0f) {
        drawLine(Color(0xFFEF4444), Offset(cx + 12f * u, markY - 6f * u), Offset(cx + 24f * u, markY + 6f * u), strokeWidth = 3f * u)
        drawLine(Color(0xFFEF4444), Offset(cx + 24f * u, markY - 6f * u), Offset(cx + 12f * u, markY + 6f * u), strokeWidth = 3f * u)
    }
    if (f.morvaRevivingTimer > 0f) {
        drawRect(Color(0xFF334155), Offset(cx - 32f * u, drawFeetY - 16f * u), Size(64f * u, 20f * u))
    }

    // Hexagonal Light Shield bubble (Fajar S2)
    if (f.lightShieldTimer > 0f) {
        val r = 58f * u * auraPulse
        val sc = Offset(cx, drawFeetY - 50f * u)
        val hex = Path().apply {
            for (i in 0..5) {
                val a = animTime * 1.4f + i * (PI.toFloat() / 3f)
                val pt = Offset(sc.x + cos(a) * r, sc.y + sin(a) * r)
                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
            close()
        }
        drawPath(hex, GoldCoin.copy(alpha = 0.20f))
        drawPath(hex, GoldCoin.copy(alpha = 0.92f), style = Stroke(width = 4.5f * u, join = StrokeJoin.Round))
    }

    // Healing rain drops (Sinta S3 / Sakura S3)
    if (f.rainHealTimer > 0f) {
        val rainCol = if (f.characterId == CharacterId.SAKURA) Color(0xFF4ADE80) else SintaCyan
        for (i in -3..3) {
            val dropX = cx + i * 13f * u
            val dropY = drawFeetY - 115f * u + ((animTime * 210f + (i + 4) * 29f) % 120f) * u
            drawLine(color = rainCol.copy(alpha = 0.85f), start = Offset(dropX, dropY), end = Offset(dropX - 2f * u, dropY + 14f * u), strokeWidth = 3f * u, cap = StrokeCap.Round)
        }
    }

    // Burn flames (Raka / Amaterasu black-purple flames!)
    if (f.burnTimer > 0f) {
        val outerCol = if (f.amaterasuBurn) Color(0xFF1A0526) else RakaFlame
        val innerCol = if (f.amaterasuBurn) Color(0xFFC026D3) else GoldCoin
        for (i in -1..1) {
            val fy = feetY - (28f + (i + 1) * 20f) * u + sin(animTime * 18f + i) * 6f
            drawCircle(outerCol.copy(alpha = 0.85f), radius = 12f * u, center = Offset(cx + i * 13f * u, fy))
            drawCircle(innerCol.copy(alpha = 0.9f), radius = 6f * u, center = Offset(cx + i * 13f * u, fy))
        }
    }

    // Poison bubbles (Tania!)
    if (f.poisonTimer > 0f) {
        for (i in -1..1) {
            val by = feetY - ((animTime * 60f + (i + 2) * 35f) % 85f) * u
            drawCircle(Color(0xFF4ADE80).copy(alpha = 0.72f), radius = 6f * u, center = Offset(cx + i * 16f * u, by))
            drawCircle(Color(0xFFA855F7).copy(alpha = 0.8f), radius = 6f * u, center = Offset(cx + i * 16f * u, by), style = Stroke(width = 1.6f * u))
        }
    }

    // Root vines around feet (Bimo)
    if (f.rootTimer > 0f) {
        val isIce = f.slowTimer > 0f && f.auraColor != BimoGreen
        for (i in -2..2) {
            val rx = cx + i * 11f * u
            val path = Path().apply {
                moveTo(rx, feetY + 2f)
                quadraticTo(rx + (if (i % 2 == 0) 9f else -9f) * u, feetY - 18f * u, rx - i * 4f * u, feetY - 36f * u)
            }
            drawPath(path, if (isIce) Color(0xFF0284C7) else Color(0xFF2D6A4F), style = Stroke(width = 6f * u, cap = StrokeCap.Round))
            drawPath(path, if (isIce) Color(0xFFE0F7FF) else BimoGreen, style = Stroke(width = 2.5f * u, cap = StrokeCap.Round))
        }
    }

    // Block shield arc
    if (f.isBlocking) {
        val shieldColor = if (f.characterId == CharacterId.SINTA) SintaCyan else f.auraColor
        drawArc(
            color = shieldColor.copy(alpha = 0.86f),
            startAngle = if (f.facing == 1) -75f else 105f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - 44f * u, feetY - 96f * u),
            size = Size(88f * u, 92f * u),
            style = Stroke(width = 7.5f * u, cap = StrokeCap.Round)
        )
    }

    // Speed boost golden aura ring
    if (f.speedBoostTimer > 0f) {
        drawCircle(GoldCoin.copy(alpha = 0.6f), radius = 48f * u * auraPulse, center = Offset(cx, feetY - 50f * u), style = Stroke(width = 2.5f))
    }

    // Stun spinning stars
    if (f.stunTimer > 0f) {
        val headY = feetY - 82f * u
        for (i in 0..2) {
            val a = animTime * 7f + i * (2f * PI.toFloat() / 3f)
            drawCircle(EzaMagentaRift, radius = 5.5f * u, center = Offset(cx + cos(a) * 24f * u, headY + sin(a) * 7f * u))
        }
    }
}

private fun DrawScope.drawFloatingSpirit(
    f: FighterState,
    cx: Float,
    feetY: Float,
    u: Float,
    animTime: Float
) {
    val dir = f.facing.toFloat()
    val fullEnergy = f.energy >= 100f
    val isElite = f.skinRarity == SkinRarity.ELITE
    val isEpic = f.skinRarity == SkinRarity.EPIC
    val lunge = f.spiritLunge.coerceIn(0f, 1.2f)
    val tierScale = 1f + f.auraTier * 0.055f
    val rarityScale = when {
        isElite -> 1.26f
        isEpic -> 1.12f
        else -> 1f
    }
    val spiritScale = (if (fullEnergy) 1.32f else 0.94f) * (1f + lunge * 0.36f) * tierScale * rarityScale * (1f + sin(animTime * 4f) * 0.05f) * u
    val bob = sin(animTime * 3.8f + f.slot) * 7f * u
    // When lunging/attacking, spirit surges FORWARD ahead of fighter!
    val sx = cx - dir * (if (isElite) 66f else 56f) * u + dir * lunge * 112f * u
    val sy = feetY - (if (isElite) 108f else 94f) * u + bob + lunge * 12f * u
    val c = f.auraColor
    val alpha = (if (fullEnergy || isElite || lunge > 0.1f) 0.96f else 0.68f + f.auraTier * 0.04f).coerceAtMost(0.98f)

    if (f.auraTier >= 1 || isEpic || isElite || lunge > 0.2f) {
        val haloR = (38f + f.auraTier * 4f + lunge * 22f + (if (isElite) 14f else 0f)) * spiritScale
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf((if (isElite) GoldCoin else c).copy(alpha = if (isElite || lunge > 0.2f) 0.56f else 0.36f), Color.Transparent),
                center = Offset(sx, sy - 6f * spiritScale),
                radius = haloR
            ),
            radius = haloR,
            center = Offset(sx, sy - 6f * spiritScale)
        )
    }

    when (f.characterId) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA -> {
            // Roh Serigala Bayangan Ungu
            val tailWave = sin(animTime * 6f) * 10f * spiritScale
            val tail = Path().apply {
                moveTo(sx - dir * 10f * spiritScale, sy + 12f * spiritScale)
                quadraticTo(sx - dir * 36f * spiritScale, sy + 4f * spiritScale + tailWave, sx - dir * 44f * spiritScale, sy - 16f * spiritScale + tailWave)
                lineTo(sx - dir * 24f * spiritScale, sy + 18f * spiritScale)
                close()
            }
            drawPath(tail, c.copy(alpha = alpha * 0.85f))
            drawOval(Color(0xFF15062B).copy(alpha = alpha), Offset(sx - 20f * spiritScale, sy - 6f * spiritScale), Size(40f * spiritScale, 30f * spiritScale))
            val head = Path().apply {
                moveTo(sx - dir * 6f * spiritScale, sy - 22f * spiritScale)
                lineTo(sx + dir * 2f * spiritScale, sy - 38f * spiritScale)
                lineTo(sx + dir * 8f * spiritScale, sy - 22f * spiritScale)
                lineTo(sx + dir * 15f * spiritScale, sy - 35f * spiritScale)
                lineTo(sx + dir * 18f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx + dir * 36f * spiritScale, sy - 10f * spiritScale)
                lineTo(sx + dir * 16f * spiritScale, sy - 2f * spiritScale)
                lineTo(sx - dir * 8f * spiritScale, sy - 2f * spiritScale)
                close()
            }
            drawPath(head, Color(0xFF15062B).copy(alpha = alpha))
            drawPath(head, c.copy(alpha = alpha), style = Stroke(width = 3f * spiritScale, join = StrokeJoin.Round))
            drawCircle(EzaMagentaRift, radius = 3.5f * spiritScale, center = Offset(sx + dir * 14f * spiritScale, sy - 14f * spiritScale))
            // Active lunging wolf claw!
            if (lunge > 0.2f) {
                for (i in -1..1) {
                    drawLine(c, Offset(sx + dir * 26f * spiritScale, sy + i * 10f * spiritScale), Offset(sx + dir * 56f * spiritScale, sy + (i * 12f + 10f) * spiritScale), strokeWidth = 5f * spiritScale, cap = StrokeCap.Round)
                }
            }
        }
        CharacterId.RAKA -> {
            // Roh Naga Api
            val wingFlap = sin(animTime * 8f) * 12f * spiritScale
            val wing = Path().apply {
                moveTo(sx, sy - 4f * spiritScale)
                lineTo(sx - dir * 34f * spiritScale, sy - 34f * spiritScale + wingFlap)
                lineTo(sx - dir * 22f * spiritScale, sy + 12f * spiritScale)
                close()
            }
            drawPath(wing, c.copy(alpha = alpha * 0.85f))
            val head = Path().apply {
                moveTo(sx - dir * 10f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx - dir * 22f * spiritScale, sy - 36f * spiritScale)
                lineTo(sx - dir * 2f * spiritScale, sy - 22f * spiritScale)
                lineTo(sx + dir * 6f * spiritScale, sy - 38f * spiritScale)
                lineTo(sx + dir * 14f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx + dir * 36f * spiritScale, sy - 10f * spiritScale)
                lineTo(sx + dir * 18f * spiritScale, sy + 4f * spiritScale)
                lineTo(sx - dir * 12f * spiritScale, sy + 6f * spiritScale)
                close()
            }
            drawPath(head, Color(0xFF3A070B).copy(alpha = alpha))
            drawPath(head, c.copy(alpha = alpha), style = Stroke(width = 3f * spiritScale))
            drawCircle(GoldCoin, radius = 3.5f * spiritScale, center = Offset(sx + dir * 12f * spiritScale, sy - 12f * spiritScale))
        }
        CharacterId.SINTA -> {
            // Roh Fenix Air
            val flap = sin(animTime * 7f) * 14f * spiritScale
            drawPath(Path().apply { moveTo(sx, sy); quadraticTo(sx - 28f * spiritScale, sy - 34f * spiritScale + flap, sx - 46f * spiritScale, sy - 8f * spiritScale + flap); lineTo(sx - 18f * spiritScale, sy + 12f * spiritScale); close() }, c.copy(alpha = alpha * 0.88f))
            drawPath(Path().apply { moveTo(sx, sy); quadraticTo(sx + 28f * spiritScale, sy - 34f * spiritScale + flap, sx + 46f * spiritScale, sy - 8f * spiritScale + flap); lineTo(sx + 18f * spiritScale, sy + 12f * spiritScale); close() }, f.scarfColor.copy(alpha = alpha * 0.88f))
            drawOval(Color(0xFF062647).copy(alpha = alpha), Offset(sx - 10f * spiritScale, sy - 18f * spiritScale), Size(20f * spiritScale, 32f * spiritScale))
            drawCircle(Color.White, radius = 3f * spiritScale, center = Offset(sx + dir * 4f * spiritScale, sy - 10f * spiritScale))
        }
        CharacterId.BIMO -> {
            // Roh Rusa Hijau bertanduk bercabang
            val antlerL = Path().apply { moveTo(sx - 6f * spiritScale, sy - 20f * spiritScale); lineTo(sx - 18f * spiritScale, sy - 42f * spiritScale); moveTo(sx - 12f * spiritScale, sy - 30f * spiritScale); lineTo(sx - 24f * spiritScale, sy - 32f * spiritScale) }
            val antlerR = Path().apply { moveTo(sx + 6f * spiritScale, sy - 20f * spiritScale); lineTo(sx + 18f * spiritScale, sy - 42f * spiritScale); moveTo(sx + 12f * spiritScale, sy - 30f * spiritScale); lineTo(sx + 24f * spiritScale, sy - 32f * spiritScale) }
            drawPath(antlerL, c.copy(alpha = alpha), style = Stroke(width = 3.2f * spiritScale, cap = StrokeCap.Round))
            drawPath(antlerR, c.copy(alpha = alpha), style = Stroke(width = 3.2f * spiritScale, cap = StrokeCap.Round))
            drawOval(Color(0xFF0A2E1A).copy(alpha = alpha), Offset(sx - 14f * spiritScale, sy - 20f * spiritScale), Size(28f * spiritScale, 30f * spiritScale))
            drawOval(c.copy(alpha = alpha), Offset(sx - 14f * spiritScale, sy - 20f * spiritScale), Size(28f * spiritScale, 30f * spiritScale), style = Stroke(width = 2.5f * spiritScale))
            drawCircle(Color(0xFFBAFFC9), radius = 3f * spiritScale, center = Offset(sx + dir * 7f * spiritScale, sy - 8f * spiritScale))
        }
        CharacterId.DEWI -> {
            // Roh Elang Petir Emas
            val flap = sin(animTime * 11f) * 14f * spiritScale
            drawPath(Path().apply { moveTo(sx, sy - 4f * spiritScale); lineTo(sx - 42f * spiritScale, sy - 24f * spiritScale + flap); lineTo(sx - 26f * spiritScale, sy + 6f * spiritScale); close() }, c.copy(alpha = alpha * 0.9f))
            drawPath(Path().apply { moveTo(sx, sy - 4f * spiritScale); lineTo(sx + 42f * spiritScale, sy - 24f * spiritScale + flap); lineTo(sx + 26f * spiritScale, sy + 6f * spiritScale); close() }, c.copy(alpha = alpha * 0.9f))
            drawCircle(Color(0xFF2B2103).copy(alpha = alpha), radius = 14f * spiritScale, center = Offset(sx, sy - 6f * spiritScale))
            drawPath(Path().apply { moveTo(sx + dir * 10f * spiritScale, sy - 10f * spiritScale); lineTo(sx + dir * 28f * spiritScale, sy - 3f * spiritScale); lineTo(sx + dir * 10f * spiritScale, sy + 2f * spiritScale); close() }, Color(0xFFFFA500).copy(alpha = alpha))
            drawCircle(Color.White, radius = 3f * spiritScale, center = Offset(sx + dir * 5f * spiritScale, sy - 9f * spiritScale))
        }
        CharacterId.TANIA -> {
            // Roh Ular Racun (coiling green-purple serpent head + fangs!)
            val coil = Path().apply {
                moveTo(sx - dir * 26f * spiritScale, sy + 28f * spiritScale)
                quadraticTo(sx - dir * 36f * spiritScale, sy - 12f * spiritScale, sx - dir * 8f * spiritScale, sy - 24f * spiritScale)
                quadraticTo(sx + dir * 16f * spiritScale, sy - 34f * spiritScale, sx + dir * 26f * spiritScale, sy - 14f * spiritScale)
            }
            drawPath(coil, f.scarfColor.copy(alpha = alpha * 0.85f), style = Stroke(width = 16f * spiritScale, cap = StrokeCap.Round))
            drawPath(coil, c.copy(alpha = alpha * 0.9f), style = Stroke(width = 8f * spiritScale, cap = StrokeCap.Round))
            // Open fanged snake jaw
            drawOval(Color(0xFF1A072B).copy(alpha = alpha), Offset(sx + dir * 12f * spiritScale - 14f * spiritScale, sy - 24f * spiritScale), Size(28f * spiritScale, 20f * spiritScale))
            drawCircle(Color(0xFF86EFAC), radius = 3.2f * spiritScale, center = Offset(sx + dir * 16f * spiritScale, sy - 18f * spiritScale))
            drawLine(Color.White, Offset(sx + dir * 22f * spiritScale, sy - 12f * spiritScale), Offset(sx + dir * 28f * spiritScale, sy - 2f * spiritScale), strokeWidth = 2.6f * spiritScale)
        }
        CharacterId.GILANG -> {
            // Roh Harimau Angin (teal striped tiger head & sweeping mane!)
            val mane = Path().apply {
                moveTo(sx - dir * 28f * spiritScale, sy - 8f * spiritScale)
                lineTo(sx - dir * 12f * spiritScale, sy - 32f * spiritScale)
                lineTo(sx + dir * 16f * spiritScale, sy - 22f * spiritScale)
                lineTo(sx + dir * 30f * spiritScale, sy - 6f * spiritScale)
                lineTo(sx + dir * 12f * spiritScale, sy + 16f * spiritScale)
                lineTo(sx - dir * 22f * spiritScale, sy + 12f * spiritScale)
                close()
            }
            drawPath(mane, c.copy(alpha = alpha * 0.86f))
            drawPath(mane, Color.White.copy(alpha = alpha * 0.9f), style = Stroke(width = 2.5f * spiritScale))
            drawCircle(Color.White, radius = 3.6f * spiritScale, center = Offset(sx + dir * 10f * spiritScale, sy - 8f * spiritScale))
        }
        CharacterId.NADIA -> {
            // Roh Rubah Es (icy white-blue fox head + flowing tails!)
            for (i in -1..1) {
                val tailWave = sin(animTime * 5f + i) * 8f * spiritScale
                drawLine(c.copy(alpha = alpha * 0.7f), Offset(sx, sy + 6f * spiritScale), Offset(sx - dir * (36f + i * 6f) * spiritScale, sy + (i * 12f - 8f) * spiritScale + tailWave), strokeWidth = 7f * spiritScale, cap = StrokeCap.Round)
            }
            val fox = Path().apply {
                moveTo(sx - dir * 12f * spiritScale, sy - 14f * spiritScale)
                lineTo(sx - dir * 6f * spiritScale, sy - 36f * spiritScale)
                lineTo(sx + dir * 4f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx + dir * 12f * spiritScale, sy - 34f * spiritScale)
                lineTo(sx + dir * 18f * spiritScale, sy - 12f * spiritScale)
                lineTo(sx + dir * 32f * spiritScale, sy - 4f * spiritScale)
                lineTo(sx - dir * 8f * spiritScale, sy + 6f * spiritScale)
                close()
            }
            drawPath(fox, Color(0xFFE0F7FF).copy(alpha = alpha * 0.95f))
            drawPath(fox, c.copy(alpha = alpha), style = Stroke(width = 2.4f * spiritScale))
            drawCircle(Color(0xFF0284C7), radius = 3f * spiritScale, center = Offset(sx + dir * 14f * spiritScale, sy - 10f * spiritScale))
        }
        CharacterId.FAJAR -> {
            // Roh Singa Cahaya (radiant golden lion mane & head!)
            for (i in 0..7) {
                val a = animTime * 2f + i * (PI.toFloat() / 4f)
                drawLine(GoldCoin.copy(alpha = alpha * 0.8f), Offset(sx, sy - 6f * spiritScale), Offset(sx + cos(a) * 32f * spiritScale, sy - 6f * spiritScale + sin(a) * 30f * spiritScale), strokeWidth = 6f * spiritScale, cap = StrokeCap.Round)
            }
            drawCircle(Color(0xFFFFFBEB).copy(alpha = alpha), radius = 17f * spiritScale, center = Offset(sx, sy - 6f * spiritScale))
            drawCircle(c, radius = 17f * spiritScale, center = Offset(sx, sy - 6f * spiritScale), style = Stroke(width = 3f * spiritScale))
            drawCircle(GoldCoin, radius = 3.5f * spiritScale, center = Offset(sx + dir * 8f * spiritScale, sy - 8f * spiritScale))
        }
        CharacterId.KIAN -> {
            // Roh Gorila Batu (massive boulder torso + glowing orange fists!)
            drawRoundRect(Color(0xFF3E2723).copy(alpha = alpha * 0.92f), Offset(sx - 26f * spiritScale, sy - 24f * spiritScale), Size(52f * spiritScale, 46f * spiritScale), CornerRadius(12f, 12f))
            drawRoundRect(c.copy(alpha = alpha), Offset(sx - 26f * spiritScale, sy - 24f * spiritScale), Size(52f * spiritScale, 46f * spiritScale), CornerRadius(12f, 12f), style = Stroke(width = 3f * spiritScale))
            drawCircle(GoldCoin, radius = 3.5f * spiritScale, center = Offset(sx + dir * 8f * spiritScale, sy - 10f * spiritScale))
            if (lunge > 0.1f) {
                drawCircle(c.copy(alpha = alpha), radius = 14f * spiritScale, center = Offset(sx + dir * 34f * spiritScale, sy + 2f * spiritScale))
            }
        }
        CharacterId.NARUTO -> {
            // Roh Rubah Ekor Sembilan (KYUUBI — 9 sweeping fiery orange tails!)
            for (i in -4..4) {
                val wave = sin(animTime * 7f + i * 0.7f) * 8f * spiritScale
                val tail = Path().apply {
                    moveTo(sx - dir * 6f * spiritScale, sy + 8f * spiritScale)
                    quadraticTo(sx - dir * (34f + (4 - kotlin.math.abs(i)) * 5f) * spiritScale, sy + i * 10f * spiritScale + wave, sx - dir * 56f * spiritScale, sy + i * 13f * spiritScale - wave * 0.5f)
                }
                drawPath(tail, Color(0xFFFF6D00).copy(alpha = alpha * 0.78f), style = Stroke(width = 7.5f * spiritScale, cap = StrokeCap.Round))
            }
            val head = Path().apply {
                moveTo(sx - dir * 10f * spiritScale, sy - 16f * spiritScale)
                lineTo(sx - dir * 4f * spiritScale, sy - 38f * spiritScale)
                lineTo(sx + dir * 6f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx + dir * 14f * spiritScale, sy - 36f * spiritScale)
                lineTo(sx + dir * 20f * spiritScale, sy - 14f * spiritScale)
                lineTo(sx + dir * 36f * spiritScale, sy - 4f * spiritScale)
                lineTo(sx - dir * 10f * spiritScale, sy + 8f * spiritScale)
                close()
            }
            drawPath(head, Color(0xFFFF8C00).copy(alpha = alpha * 0.94f))
            drawPath(head, Color(0xFFFFEA00), style = Stroke(width = 2.6f * spiritScale))
            drawCircle(Color.Red, radius = 3.5f * spiritScale, center = Offset(sx + dir * 14f * spiritScale, sy - 10f * spiritScale))
        }
        CharacterId.SASUKE -> {
            // Roh SUSANOO (giant armored purple samurai warrior!)
            val armor = Path().apply {
                moveTo(sx - 28f * spiritScale, sy + 24f * spiritScale)
                lineTo(sx - 34f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx - 18f * spiritScale, sy - 42f * spiritScale)
                lineTo(sx, sy - 50f * spiritScale)
                lineTo(sx + 18f * spiritScale, sy - 42f * spiritScale)
                lineTo(sx + 34f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx + 28f * spiritScale, sy + 24f * spiritScale)
                close()
            }
            drawPath(armor, Color(0xFF4C1D95).copy(alpha = alpha * 0.85f))
            drawPath(armor, c.copy(alpha = alpha), style = Stroke(width = 3.5f * spiritScale, join = StrokeJoin.Round))
            // Susanoo horned samurai helm
            drawLine(c, Offset(sx - 12f * spiritScale, sy - 34f * spiritScale), Offset(sx - 24f * spiritScale, sy - 56f * spiritScale), strokeWidth = 4f * spiritScale, cap = StrokeCap.Round)
            drawLine(c, Offset(sx + 12f * spiritScale, sy - 34f * spiritScale), Offset(sx + 24f * spiritScale, sy - 56f * spiritScale), strokeWidth = 4f * spiritScale, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFEA00), radius = 3.6f * spiritScale, center = Offset(sx + dir * 9f * spiritScale, sy - 26f * spiritScale))
            // Susanoo glowing sword on lunge
            if (lunge > 0.15f) {
                drawLine(Color(0xFFDDD6FE), Offset(sx + dir * 24f * spiritScale, sy - 12f * spiritScale), Offset(sx + dir * 74f * spiritScale, sy + 22f * spiritScale), strokeWidth = 8f * spiritScale, cap = StrokeCap.Round)
            }
        }
        CharacterId.SAKURA -> {
            // Roh Siput Katsuyu (cute giant white-blue healing slug!)
            drawOval(Color(0xFFE0F2FE).copy(alpha = alpha * 0.92f), Offset(sx - 24f * spiritScale, sy - 12f * spiritScale), Size(48f * spiritScale, 32f * spiritScale))
            drawOval(Color(0xFF38BDF8).copy(alpha = alpha * 0.88f), Offset(sx - 14f * spiritScale, sy - 6f * spiritScale), Size(18f * spiritScale, 14f * spiritScale))
            drawOval(Color(0xFF38BDF8).copy(alpha = alpha * 0.88f), Offset(sx - 2f * spiritScale, sy - 10f * spiritScale), Size(12f * spiritScale, 10f * spiritScale))
            // Antennae
            drawLine(Color(0xFF38BDF8), Offset(sx + dir * 18f * spiritScale, sy - 10f * spiritScale), Offset(sx + dir * 26f * spiritScale, sy - 26f * spiritScale), strokeWidth = 3f * spiritScale, cap = StrokeCap.Round)
            drawLine(Color(0xFF38BDF8), Offset(sx + dir * 14f * spiritScale, sy - 12f * spiritScale), Offset(sx + dir * 20f * spiritScale, sy - 28f * spiritScale), strokeWidth = 3f * spiritScale, cap = StrokeCap.Round)
        }
        else -> Unit
    }

    // Elite Spirit Armor crown & border
    if (isElite) {
        val crownY = sy - 46f * spiritScale
        val crown = Path().apply {
            moveTo(sx - 14f * spiritScale, crownY + 8f * spiritScale)
            lineTo(sx - 18f * spiritScale, crownY - 6f * spiritScale)
            lineTo(sx - 6f * spiritScale, crownY + 2f * spiritScale)
            lineTo(sx, crownY - 12f * spiritScale)
            lineTo(sx + 6f * spiritScale, crownY + 2f * spiritScale)
            lineTo(sx + 18f * spiritScale, crownY - 6f * spiritScale)
            lineTo(sx + 14f * spiritScale, crownY + 8f * spiritScale)
            close()
        }
        drawPath(crown, GoldCoin.copy(alpha = 0.95f))
    }
}

private fun DrawScope.drawHumanSegmentedRig(
    cx: Float,
    feetY: Float,
    u: Float,
    f: FighterState,
    animTime: Float,
    forcedKneelByEza: Boolean
) {
    val dir = f.facing.toFloat()
    val bodyColor = when {
        f.hitFlashTimer > 0f -> Color.White
        f.characterId == CharacterId.NARUTO -> Color(0xFFFF6D00)
        f.characterId == CharacterId.SASUKE -> Color(0xFF1E3A8A)
        f.characterId == CharacterId.SAKURA -> Color(0xFFBE185D)
        else -> Color(0xFF0E091A)
    }
    val rimColor = if (f.hitFlashTimer > 0f) Color.White else f.auraColor
    val isKneel = f.isKneeling || forcedKneelByEza
    val isCrouch = f.isCrouching || isKneel || f.skillPhase == SkillPhase.WINDUP
    val fallen = f.action == FighterAction.FALL

    val torsoWidth = when (f.characterId) {
        CharacterId.RAKA, CharacterId.KIAN -> 24f * u
        CharacterId.BIMO -> 26f * u
        CharacterId.SINTA, CharacterId.NADIA, CharacterId.TANIA -> 14f * u
        CharacterId.DEWI, CharacterId.SAKURA -> 13f * u
        else -> 16f * u
    }
    val torsoHeight = when (f.characterId) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA, CharacterId.FAJAR -> 33f * u
        CharacterId.BIMO, CharacterId.DEWI, CharacterId.NARUTO, CharacterId.SAKURA -> 25f * u
        else -> 30f * u
    }
    val legLength = when (f.characterId) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA -> 39f * u
        CharacterId.BIMO -> 26f * u
        CharacterId.DEWI, CharacterId.NARUTO, CharacterId.SAKURA -> 29f * u
        else -> 34f * u
    }

    val crouchDrop = if (isKneel) legLength * 0.56f else if (f.skillPhase == SkillPhase.WINDUP) 10f * u else if (isCrouch) legLength * 0.45f else 0f
    val stride = if (f.action == FighterAction.WALK) sin(f.walkPhase) * 16f * u else 0f
    val breath = sin(animTime * 4f + f.slot) * 2.2f * u

    // Dynamic body lean from windup -> lunge -> recovery + hit wobble!
    val dynamicLean = f.torsoLeanDeg + (if (f.hitWobbleTimer > 0f) -dir * 16f * (f.hitWobbleTimer / 0.25f) else 0f)

    val hipY = if (fallen) feetY - 10f * u else feetY - legLength + crouchDrop + breath * 0.4f
    val hip = Offset(cx, hipY)

    fun drawPart(a: Offset, b: Offset, width: Float, customCol: Color = bodyColor) {
        drawLine(rimColor, a, b, strokeWidth = width + 4.2f * u, cap = StrokeCap.Round)
        drawLine(customCol, a, b, strokeWidth = width, cap = StrokeCap.Round)
    }

    // Legs (with wide attack stance when attacking or in skill phase!)
    val wideStance = f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || f.action == FighterAction.SKILL || f.skillPhase != SkillPhase.NONE
    val footL = when {
        fallen -> Offset(cx + dir * 32f * u, feetY - 4f * u)
        isKneel -> Offset(cx - dir * 16f * u, feetY)
        f.action == FighterAction.KICK -> Offset(cx - dir * 14f * u, feetY)
        wideStance -> Offset(cx - dir * 20f * u, feetY)
        else -> Offset(cx - 12f * u - stride, feetY)
    }
    val footR = when {
        fallen -> Offset(cx + dir * 20f * u, feetY - 12f * u)
        isKneel -> Offset(cx + dir * 16f * u, feetY)
        f.action == FighterAction.KICK -> Offset(cx + dir * 52f * u, hipY - 6f * u)
        wideStance -> Offset(cx + dir * 20f * u, feetY)
        else -> Offset(cx + 12f * u + stride, feetY)
    }
    val legThick = if (f.characterId == CharacterId.BIMO || f.characterId == CharacterId.KIAN) 11f * u else if (f.characterId == CharacterId.RAKA) 10f * u else 8f * u
    val legCol = if (f.characterId == CharacterId.NARUTO) Color(0xFF111827) else if (f.characterId == CharacterId.SASUKE) Color(0xFF1E293B) else bodyColor
    drawPart(hip, footL, legThick, legCol)
    drawPart(hip, footR, legThick, legCol)

    // Rotate upper body (torso, scarf, arms, weapon, head!) around the hip pivot!
    rotate(degrees = if (fallen) 0f else dynamicLean, pivot = hip) {
        val shoulder = Offset(if (fallen) cx - dir * 32f * u else cx, if (fallen) feetY - 14f * u else hipY - torsoHeight)
        val head = Offset(if (fallen) cx - dir * 48f * u else shoulder.x + (if (isKneel) dir * 6f * u else 0f), if (fallen) feetY - 18f * u else shoulder.y - 18f * u)

        // Back accessories (scarf, wings, long hair, twin tails)
        when (f.characterId) {
            CharacterId.EZA, CharacterId.BAYANGAN_EZA -> {
                if (f.skinRarity == SkinRarity.ELITE) {
                    val flap = sin(animTime * 7f + f.slot) * 14f * u
                    val wingL = Path().apply {
                        moveTo(shoulder.x - 4f * u, shoulder.y + 4f * u)
                        quadraticTo(shoulder.x - 42f * u, shoulder.y - 36f * u + flap, shoulder.x - 74f * u, shoulder.y - 8f * u + flap)
                        lineTo(shoulder.x - 52f * u, shoulder.y + 20f * u + flap * 0.5f)
                        lineTo(shoulder.x - 16f * u, shoulder.y + 28f * u)
                        close()
                    }
                    drawPath(wingL, Color(0xFF190638).copy(alpha = 0.94f))
                    drawPath(wingL, f.auraColor, style = Stroke(width = 3.2f * u, join = StrokeJoin.Round))
                } else {
                    val wave = sin(animTime * 10f + f.slot) * 9f * u
                    drawPath(Path().apply { moveTo(shoulder.x, shoulder.y + 2f * u); quadraticTo(shoulder.x - dir * 28f * u, shoulder.y + 10f * u + wave, shoulder.x - dir * 56f * u, shoulder.y + 26f * u - wave * 0.6f) }, f.scarfColor, style = Stroke(width = 10f * u, cap = StrokeCap.Round))
                }
            }
            CharacterId.GILANG, CharacterId.FAJAR, CharacterId.TANIA -> {
                val wave = sin(animTime * 10f + f.slot) * 8f * u
                drawPath(Path().apply { moveTo(shoulder.x, shoulder.y + 2f * u); quadraticTo(shoulder.x - dir * 26f * u, shoulder.y + 8f * u + wave, shoulder.x - dir * 52f * u, shoulder.y + 18f * u - wave * 0.5f) }, f.scarfColor, style = Stroke(width = 9f * u, cap = StrokeCap.Round))
            }
            CharacterId.SINTA, CharacterId.NADIA -> {
                val wave = sin(animTime * 6f + f.slot) * 5f * u
                val longHair = Path().apply {
                    moveTo(head.x - dir * 6f * u, head.y - 10f * u)
                    quadraticTo(shoulder.x - dir * 24f * u, hipY - 12f * u + wave, hip.x - dir * 20f * u, hipY + 10f * u + wave)
                    lineTo(hip.x - dir * 4f * u, hipY + 4f * u)
                    lineTo(head.x, head.y)
                    close()
                }
                drawPath(longHair, if (f.characterId == CharacterId.NADIA) Color(0xFFCCF0FF) else bodyColor)
                drawPath(longHair, rimColor, style = Stroke(width = 2.4f * u))
            }
            CharacterId.DEWI -> {
                val bounce = sin(animTime * 10f + f.slot) * 6f * u
                drawPath(Path().apply { moveTo(head.x - 10f * u, head.y - 6f * u); quadraticTo(head.x - 28f * u, head.y + 8f * u + bounce, head.x - 22f * u, head.y + 26f * u + bounce) }, rimColor, style = Stroke(width = 8f * u, cap = StrokeCap.Round))
                drawPath(Path().apply { moveTo(head.x + 10f * u, head.y - 6f * u); quadraticTo(head.x + 26f * u, head.y + 8f * u - bounce, head.x + 20f * u, head.y + 24f * u - bounce) }, rimColor, style = Stroke(width = 8f * u, cap = StrokeCap.Round))
            }
            else -> Unit
        }

        // Solid Torso
        if (!fallen) {
            val torsoRect = Path().apply {
                moveTo(shoulder.x - torsoWidth * 0.6f, shoulder.y)
                lineTo(shoulder.x + torsoWidth * 0.6f, shoulder.y)
                lineTo(hip.x + torsoWidth * 0.45f, hip.y + 4f * u)
                lineTo(hip.x - torsoWidth * 0.45f, hip.y + 4f * u)
                close()
            }
            drawPath(torsoRect, bodyColor)
            drawPath(torsoRect, rimColor, style = Stroke(width = 3f * u, join = StrokeJoin.Round))

            // Sakura Seratus Segel black marks spreading over body!
            if (f.sealTimer > 0f) {
                for (i in -1..1) {
                    drawLine(Color(0xFF1A0526), Offset(shoulder.x + i * 6f * u, shoulder.y + 4f * u), Offset(hip.x + i * 5f * u, hip.y), strokeWidth = 2.6f * u)
                }
            }
            if (f.characterId == CharacterId.RAKA) {
                drawLine(f.scarfColor, Offset(shoulder.x - 8f * u, shoulder.y + 2f * u), Offset(hip.x - 10f * u, hip.y + 6f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
                drawLine(f.scarfColor, Offset(shoulder.x + 8f * u, shoulder.y + 2f * u), Offset(hip.x + 10f * u, hip.y + 6f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
            }
            if (f.characterId == CharacterId.SASUKE) {
                // Purple rope belt!
                drawLine(Color(0xFFA855F7), Offset(hip.x - 12f * u, hip.y - 2f * u), Offset(hip.x + 12f * u, hip.y - 2f * u), strokeWidth = 6f * u, cap = StrokeCap.Round)
            }
            if (f.characterId == CharacterId.SINTA) {
                val skirt = Path().apply {
                    moveTo(hip.x - torsoWidth * 0.55f, hip.y - 2f * u)
                    lineTo(hip.x + torsoWidth * 0.55f, hip.y - 2f * u)
                    lineTo(hip.x + torsoWidth * 1.15f, hip.y + 18f * u)
                    lineTo(hip.x - torsoWidth * 1.15f, hip.y + 18f * u)
                    close()
                }
                drawPath(skirt, f.scarfColor.copy(alpha = 0.9f))
                drawPath(skirt, rimColor, style = Stroke(width = 2.5f * u))
            }
        } else {
            drawPart(shoulder, hip, torsoWidth * 0.8f)
        }

        // Arms positioned by Attack / SkillPhase (Windup -> Active -> Recovery!)
        val isWindup = f.skillPhase == SkillPhase.WINDUP
        val isActive = f.skillPhase == SkillPhase.ACTIVE || f.action == FighterAction.PUNCH
        val frontHand = when {
            f.action == FighterAction.ULTIMATE -> Offset(shoulder.x + dir * 32f * u, shoulder.y - 26f * u)
            isWindup -> Offset(shoulder.x - dir * 24f * u, shoulder.y + 6f * u)
            isActive -> Offset(shoulder.x + dir * 50f * u, shoulder.y + 2f * u)
            f.action == FighterAction.BLOCK -> Offset(shoulder.x + dir * 26f * u, shoulder.y + 10f * u)
            else -> Offset(shoulder.x + dir * 24f * u - stride * 0.35f, shoulder.y + 14f * u)
        }
        val backHand = when {
            f.action == FighterAction.ULTIMATE -> Offset(shoulder.x - dir * 32f * u, shoulder.y - 26f * u)
            isWindup -> Offset(shoulder.x + dir * 18f * u, shoulder.y + 2f * u)
            isActive -> Offset(shoulder.x - dir * 18f * u, shoulder.y + 14f * u)
            f.action == FighterAction.BLOCK -> Offset(shoulder.x + dir * 20f * u, shoulder.y - 4f * u)
            else -> Offset(shoulder.x - dir * 18f * u + stride * 0.35f, shoulder.y + 20f * u)
        }
        val armThick = if (f.characterId == CharacterId.RAKA || f.characterId == CharacterId.KIAN) 10f * u else if (f.characterId == CharacterId.BIMO) 9.5f * u else 7.5f * u
        drawPart(shoulder, backHand, armThick)
        drawPart(shoulder, frontHand, armThick)

        // === ALWAYS-VISIBLE CHARACTER WEAPON IN HAND ===
        drawFighterWeapon(f, frontHand, backHand, dir, u, animTime)

        // Head
        val headR = if (f.characterId == CharacterId.BIMO || f.characterId == CharacterId.DEWI || f.characterId == CharacterId.NARUTO) 16f * u else 15f * u
        drawCircle(rimColor, radius = headR + 2.8f * u, center = head)
        drawCircle(Color(0xFF0E091A), radius = headR, center = head)

        // Hairstyles & headgear
        when (f.characterId) {
            CharacterId.EZA, CharacterId.BAYANGAN_EZA, CharacterId.GILANG -> {
                val spikes = Path().apply {
                    moveTo(head.x - 12f * u, head.y - 8f * u); lineTo(head.x - 16f * u, head.y - 26f * u)
                    lineTo(head.x - 4f * u, head.y - 16f * u); lineTo(head.x + 2f * u, head.y - 30f * u)
                    lineTo(head.x + 8f * u, head.y - 16f * u); lineTo(head.x + 17f * u, head.y - 24f * u)
                    lineTo(head.x + 12f * u, head.y - 6f * u); close()
                }
                drawPath(spikes, Color(0xFF0E091A))
                drawPath(spikes, rimColor, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))
            }
            CharacterId.RAKA -> {
                val mohawk = Path().apply {
                    moveTo(head.x - 6f * u, head.y - headR); lineTo(head.x - 2f * u, head.y - headR - 18f * u)
                    lineTo(head.x + 10f * u, head.y - headR - 14f * u); lineTo(head.x + 12f * u, head.y - headR + 2f * u); close()
                }
                drawPath(mohawk, f.scarfColor)
                drawPath(mohawk, GoldCoin, style = Stroke(width = 1.8f * u))
            }
            CharacterId.BIMO -> {
                drawArc(f.scarfColor, 180f, 180f, true, Offset(head.x - headR * 1.05f, head.y - headR * 1.15f), Size(headR * 2.1f, headR * 1.4f))
                drawLine(rimColor, Offset(head.x - dir * 8f * u, head.y - 6f * u), Offset(head.x - dir * 24f * u, head.y - 4f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
            }
            CharacterId.DEWI -> {
                drawArc(GoldCoin, 180f, 180f, false, Offset(head.x - headR * 1.05f, head.y - headR * 1.15f), Size(headR * 2.1f, headR * 1.6f), style = Stroke(width = 4f * u))
                drawCircle(GoldCoin, radius = 6.5f * u, center = Offset(head.x - 3f * u, head.y + 1f * u))
                drawCircle(Color(0xFF1A1030), radius = 3.5f * u, center = Offset(head.x - 3f * u, head.y + 1f * u))
            }
            CharacterId.FAJAR -> {
                drawLine(GoldCoin, Offset(head.x - 14f * u, head.y - 8f * u), Offset(head.x + 14f * u, head.y - 8f * u), strokeWidth = 4.5f * u)
            }
            CharacterId.NARUTO -> {
                // Yellow spiky hair + blue ninja headband!
                val yh = Path().apply {
                    moveTo(head.x - 14f * u, head.y - 6f * u); lineTo(head.x - 19f * u, head.y - 24f * u)
                    lineTo(head.x - 6f * u, head.y - 16f * u); lineTo(head.x + 1f * u, head.y - 30f * u)
                    lineTo(head.x + 8f * u, head.y - 16f * u); lineTo(head.x + 19f * u, head.y - 24f * u)
                    lineTo(head.x + 14f * u, head.y - 6f * u); close()
                }
                drawPath(yh, Color(0xFFFFD600))
                drawPath(yh, Color(0xFFFF8C00), style = Stroke(width = 1.8f * u))
                drawRect(Color(0xFF1E3A8A), Offset(head.x - 15f * u, head.y - 10f * u), Size(30f * u, 6f * u))
                drawRect(Color(0xFFE2E8F0), Offset(head.x - 6f * u, head.y - 9.5f * u), Size(14f * u, 5f * u))
            }
            CharacterId.SASUKE -> {
                val bh = Path().apply {
                    moveTo(head.x - 16f * u, head.y - 2f * u); lineTo(head.x - 22f * u, head.y - 19f * u)
                    lineTo(head.x - 8f * u, head.y - 15f * u); lineTo(head.x + 2f * u, head.y - 29f * u)
                    lineTo(head.x + 10f * u, head.y - 15f * u); lineTo(head.x + 22f * u, head.y - 19f * u)
                    lineTo(head.x + 15f * u, head.y - 2f * u); close()
                }
                drawPath(bh, Color(0xFF0F172A))
                drawPath(bh, Color(0xFFA855F7), style = Stroke(width = 1.6f * u))
            }
            CharacterId.SAKURA -> {
                val ph = Path().apply {
                    moveTo(head.x - 16f * u, head.y + 8f * u)
                    quadraticTo(head.x - 18f * u, head.y - 22f * u, head.x, head.y - 21f * u)
                    quadraticTo(head.x + 18f * u, head.y - 22f * u, head.x + 16f * u, head.y + 8f * u)
                    lineTo(head.x + 12f * u, head.y - 8f * u)
                    lineTo(head.x - 12f * u, head.y - 8f * u)
                    close()
                }
                drawPath(ph, Color(0xFFFF6BB5))
                if (f.sealTimer > 0f || f.byakugouHits >= 3) {
                    // Glowing dark Byakugo diamond on forehead!
                    drawCircle(Color(0xFF1A0526), radius = 4f * u, center = Offset(head.x + dir * 2f * u, head.y - 9f * u))
                    drawCircle(Color(0xFF00F5D4), radius = 2f * u, center = Offset(head.x + dir * 2f * u, head.y - 9f * u))
                }
            }
            CharacterId.LUNA -> {
                drawArc(Color(0xFF1E1B4B), 180f, 180f, true, Offset(head.x - 24f * u, head.y - 28f * u), Size(48f * u, 22f * u))
                drawArc(Color(0xFFC084FC), 180f, 180f, false, Offset(head.x - 24f * u, head.y - 28f * u), Size(48f * u, 22f * u), style = Stroke(width = 2.4f * u))
            }
            CharacterId.TIKO -> {
                drawArc(Color(0xFF334155), 180f, 180f, true, Offset(head.x - headR * 1.1f, head.y - headR * 1.15f), Size(headR * 2.2f, headR * 1.3f))
                drawLine(GoldCoin, Offset(head.x - 12f * u, head.y - 8f * u), Offset(head.x + 12f * u, head.y - 8f * u), strokeWidth = 3f * u)
            }
            CharacterId.MELODI -> {
                drawOval(Color(0xFFF472B6), Offset(head.x - 20f * u, head.y - 20f * u), Size(40f * u, 18f * u))
            }
            CharacterId.KIRA -> {
                drawPath(Path().apply { moveTo(head.x - 14f * u, head.y + 4f * u); lineTo(head.x - 10f * u, head.y - 24f * u); lineTo(head.x + 10f * u, head.y - 24f * u); lineTo(head.x + 14f * u, head.y + 4f * u); close() }, Color(0xFFE2E8F0))
            }
            CharacterId.INKA -> {
                drawOval(Color(0xFF0F172A), Offset(head.x - 18f * u, head.y - 24f * u), Size(36f * u, 14f * u))
                drawOval(Color(0xFF818CF8), Offset(head.x - 18f * u, head.y - 24f * u), Size(36f * u, 14f * u), style = Stroke(width = 2f * u))
            }
            CharacterId.BESI -> {
                drawRect(Color(0xFF64748B), Offset(head.x - 14f * u, head.y - 10f * u), Size(28f * u, 6f * u))
                drawCircle(Color(0xFF60A5FA), radius = 4f * u, center = Offset(head.x + dir * 4f * u, head.y - 7f * u))
            }
            CharacterId.PASIR -> {
                drawOval(Color(0xFFD97706), Offset(head.x - 18f * u, head.y - 20f * u), Size(36f * u, 16f * u))
            }
            CharacterId.DALANG -> {
                drawPath(Path().apply { moveTo(head.x - 17f * u, head.y + 4f * u); lineTo(head.x, head.y - 28f * u); lineTo(head.x + 17f * u, head.y + 4f * u); close() }, Color(0xFF3B0764))
                drawPath(Path().apply { moveTo(head.x - 17f * u, head.y + 4f * u); lineTo(head.x, head.y - 28f * u); lineTo(head.x + 17f * u, head.y + 4f * u); close() }, Color(0xFFC084FC), style = Stroke(width = 2f * u))
            }
            CharacterId.CACA -> {
                drawCircle(Color(0xFFFACC15), radius = 6f * u, center = Offset(head.x - 13f * u, head.y - 12f * u))
                drawCircle(Color(0xFF38BDF8), radius = 6f * u, center = Offset(head.x + 13f * u, head.y - 12f * u))
                // Capsule backpack behind shoulder
                drawRoundRect(Color(0xFF0284C7), Offset(head.x - dir * 34f * u, head.y + 18f * u), Size(18f * u, 26f * u), CornerRadius(6f, 6f))
                drawCircle(Color(0xFFFACC15), radius = 4.5f * u, center = Offset(head.x - dir * 25f * u, head.y + 27f * u))
            }
            CharacterId.MORVA -> {
                // Dark hood + tattered long hair
                drawArc(Color(0xFF09090B), 180f, 180f, true, Offset(head.x - 16f * u, head.y - 16f * u), Size(32f * u, 26f * u))
                drawLine(Color(0xFFEF4444).copy(alpha = 0.7f), Offset(head.x - dir * 12f * u, head.y + 8f * u), Offset(head.x - dir * 26f * u, head.y + 42f * u), strokeWidth = 6f * u)
            }
            CharacterId.JUSIN -> {
                // Blindfold band
                drawRect(Color(0xFF475569), Offset(head.x - 13f * u, head.y - 4f * u), Size(26f * u, 6f * u))
            }
            CharacterId.SERA -> {
                drawArc(GoldCoin, 180f, 180f, false, Offset(head.x - 15f * u, head.y - 22f * u), Size(30f * u, 14f * u), style = Stroke(width = 2.6f * u))
            }
            CharacterId.OBITO -> {
                // Full orange swirl mask!
                drawCircle(Color(0xFFEA580C), radius = 14f * u, center = head)
                drawCircle(Color(0xFF111827), radius = 9f * u, center = head, style = Stroke(width = 2f * u))
            }
            CharacterId.MADARA -> {
                val hairCol = if (f.juubiModeTimer > 0f) Color(0xFFF8FAFC) else Color(0xFF09090B)
                drawPath(Path().apply { moveTo(head.x - 18f * u, head.y + 12f * u); lineTo(head.x - dir * 28f * u, head.y - 10f * u); lineTo(head.x, head.y - 24f * u); lineTo(head.x + dir * 14f * u, head.y - 14f * u); close() }, hairCol)
            }
            CharacterId.KAKASHI -> {
                drawPath(Path().apply { moveTo(head.x - 12f * u, head.y - 8f * u); lineTo(head.x - dir * 10f * u, head.y - 26f * u); lineTo(head.x + dir * 14f * u, head.y - 20f * u); lineTo(head.x + 12f * u, head.y - 6f * u); close() }, Color(0xFFE2E8F0))
                drawRect(Color(0xFF1E293B), Offset(head.x - 12f * u, head.y + 2f * u), Size(24f * u, 10f * u))
            }
            CharacterId.HASHIRAMA -> {
                drawRect(Color(0xFF09090B), Offset(head.x - 14f * u, head.y - 6f * u), Size(5f * u, 28f * u))
                drawRect(Color(0xFF991B1B), Offset(head.x - 13f * u, head.y - 12f * u), Size(26f * u, 5f * u))
            }
            else -> Unit
        }

        // Glowing anime eye facing opponent
        val ex = head.x + dir * 5f * u
        val ey = head.y - 1f * u
        drawPath(Path().apply { moveTo(ex - dir * 2f * u, ey - 4.5f * u); lineTo(ex + dir * 8.5f * u, ey + 1f * u); lineTo(ex - dir * 1f * u, ey + 3.5f * u); close() }, f.eyeColor)
    }
}

private fun DrawScope.drawFighterWeapon(
    f: FighterState,
    frontHand: Offset,
    backHand: Offset,
    dir: Float,
    u: Float,
    animTime: Float
) {
    val c = f.auraColor
    when (f.characterId) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA, CharacterId.GILANG -> {
            // Glowing shadow/wind claws attached to BOTH hands!
            for (h in listOf(frontHand, backHand)) {
                for (i in -1..1) {
                    drawLine(c, h, Offset(h.x + dir * 18f * u, h.y + (i * 6f - 2f) * u), strokeWidth = 3.2f * u, cap = StrokeCap.Round)
                }
            }
        }
        CharacterId.RAKA -> {
            // Blazing dragon gauntlets
            for (h in listOf(frontHand, backHand)) {
                drawCircle(c.copy(alpha = 0.72f), radius = 12f * u, center = h)
                drawCircle(GoldCoin, radius = 6.5f * u, center = h)
            }
        }
        CharacterId.SINTA -> {
            // Water Staff with glowing swirling orb tip
            val tip = Offset(frontHand.x + dir * 24f * u, frontHand.y - 36f * u)
            drawLine(Color(0xFF0284C7), Offset(frontHand.x - dir * 10f * u, frontHand.y + 18f * u), tip, strokeWidth = 5f * u, cap = StrokeCap.Round)
            drawCircle(c.copy(alpha = 0.75f), radius = 9.5f * u, center = tip)
            drawCircle(Color.White, radius = 4.5f * u, center = tip)
        }
        CharacterId.BIMO -> {
            // Wooden Forest Shield with glowing antler emblem!
            drawOval(Color(0xFF5C3A21), Offset(frontHand.x - 10f * u, frontHand.y - 16f * u), Size(20f * u, 32f * u))
            drawOval(c, Offset(frontHand.x - 10f * u, frontHand.y - 16f * u), Size(20f * u, 32f * u), style = Stroke(width = 3f * u))
        }
        CharacterId.DEWI -> {
            // Golden Lightning Bow!
            val bowPath = Path().apply {
                moveTo(frontHand.x + dir * 2f * u, frontHand.y - 26f * u)
                quadraticTo(frontHand.x + dir * 22f * u, frontHand.y, frontHand.x + dir * 2f * u, frontHand.y + 26f * u)
            }
            drawPath(bowPath, c, style = Stroke(width = 4.5f * u, cap = StrokeCap.Round))
            drawLine(Color.White.copy(alpha = 0.9f), Offset(frontHand.x + dir * 2f * u, frontHand.y - 25f * u), Offset(frontHand.x + dir * 2f * u, frontHand.y + 25f * u), strokeWidth = 1.6f * u)
        }
        CharacterId.TANIA -> {
            // Curving Poison Whip!
            val wave = sin(animTime * 12f) * 14f * u
            val whip = Path().apply {
                moveTo(frontHand.x, frontHand.y)
                quadraticTo(frontHand.x + dir * 32f * u, frontHand.y - 16f * u + wave, frontHand.x + dir * 56f * u, frontHand.y + 10f * u - wave * 0.5f)
            }
            drawPath(whip, f.scarfColor, style = Stroke(width = 5f * u, cap = StrokeCap.Round))
            drawPath(whip, c, style = Stroke(width = 2.4f * u, cap = StrokeCap.Round))
        }
        CharacterId.NADIA -> {
            // Wide Icy War Fan!
            val fan = Path().apply {
                moveTo(frontHand.x, frontHand.y)
                lineTo(frontHand.x + dir * 28f * u, frontHand.y - 20f * u)
                lineTo(frontHand.x + dir * 32f * u, frontHand.y + 10f * u)
                close()
            }
            drawPath(fan, Color(0xFFE0F7FF).copy(alpha = 0.9f))
            drawPath(fan, c, style = Stroke(width = 2.5f * u, join = StrokeJoin.Round))
        }
        CharacterId.FAJAR -> {
            // Radiant Light Sword!
            val tip = Offset(frontHand.x + dir * 48f * u, frontHand.y - 22f * u)
            drawLine(GoldCoin, frontHand, tip, strokeWidth = 8f * u, cap = StrokeCap.Round)
            drawLine(Color.White, frontHand, tip, strokeWidth = 3.2f * u, cap = StrokeCap.Round)
        }
        CharacterId.KIAN -> {
            // Huge Boulder Gauntlets!
            for (h in listOf(frontHand, backHand)) {
                drawRoundRect(Color(0xFF475569), Offset(h.x - 13f * u, h.y - 13f * u), Size(26f * u, 26f * u), CornerRadius(7f, 7f))
                drawRoundRect(c, Offset(h.x - 13f * u, h.y - 13f * u), Size(26f * u, 26f * u), CornerRadius(7f, 7f), style = Stroke(width = 2.6f * u))
            }
        }
        CharacterId.NARUTO -> {
            // Spinning Chakra Rasengan glow in hand during skill/attack!
            if (f.skillPhase != SkillPhase.NONE || f.action == FighterAction.PUNCH) {
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.85f), radius = 14f * u, center = frontHand)
                drawCircle(Color.White, radius = 6.5f * u, center = frontHand)
            }
        }
        CharacterId.SASUKE -> {
            // Glowing Purple/Blue Katana Blade ALWAYS visible!
            val tip = Offset(frontHand.x + dir * 56f * u, frontHand.y - 18f * u)
            drawLine(c, frontHand, tip, strokeWidth = 6.5f * u, cap = StrokeCap.Round)
            drawLine(Color.White, frontHand, tip, strokeWidth = 2.4f * u, cap = StrokeCap.Round)
            // Hilt guard
            drawLine(Color(0xFF1E293B), frontHand - Offset(0f, 7f * u), frontHand + Offset(0f, 7f * u), strokeWidth = 4f * u)
        }
        CharacterId.SAKURA -> {
            // Iconic RED COMBAT GLOVES clearly visible!
            for (h in listOf(frontHand, backHand)) {
                drawCircle(Color(0xFFDC2626), radius = 9.5f * u, center = h)
                drawCircle(Color(0xFFFF8A8A), radius = 4f * u, center = h + Offset(0f, -2f * u))
            }
        }
        CharacterId.LUNA -> {
            // Magic black umbrella held forward
            val tip = Offset(frontHand.x + dir * 34f * u, frontHand.y - 26f * u)
            drawLine(Color(0xFF3B0764), frontHand, tip, strokeWidth = 5f * u, cap = StrokeCap.Round)
            drawArc(Color(0xFF1E1B4B), -180f, 180f, true, Offset(tip.x - 24f * u, tip.y - 12f * u), Size(48f * u, 24f * u))
            drawArc(c, -180f, 180f, false, Offset(tip.x - 24f * u, tip.y - 12f * u), Size(48f * u, 24f * u), style = Stroke(width = 2.6f * u))
        }
        CharacterId.TIKO -> {
            // Golden pocket watch glowing in hand
            val wp = Offset(frontHand.x + dir * 12f * u, frontHand.y - 4f * u)
            drawCircle(GoldCoin, radius = 10f * u, center = wp)
            drawCircle(Color(0xFF1E293B), radius = 7f * u, center = wp)
            drawLine(GoldCoin, wp, Offset(wp.x, wp.y - 5f * u), strokeWidth = 2f * u)
        }
        CharacterId.MELODI -> {
            // Electric guitar body & neck!
            val neckEnd = Offset(frontHand.x + dir * 38f * u, frontHand.y - 22f * u)
            drawLine(Color(0xFF0F172A), backHand, neckEnd, strokeWidth = 6f * u, cap = StrokeCap.Round)
            drawOval(Color(0xFFEC4899), Offset(frontHand.x - 14f * u, frontHand.y - 10f * u), Size(28f * u, 20f * u))
            drawOval(Color.White, Offset(frontHand.x - 14f * u, frontHand.y - 10f * u), Size(28f * u, 20f * u), style = Stroke(width = 2f * u))
        }
        CharacterId.KIRA -> {
            // Glowing hand mirror!
            drawOval(Color(0xFFE2E8F0), Offset(frontHand.x + dir * 4f * u, frontHand.y - 16f * u), Size(14f * u, 24f * u))
            drawOval(Color(0xFF38BDF8), Offset(frontHand.x + dir * 6f * u, frontHand.y - 14f * u), Size(10f * u, 20f * u), style = Stroke(width = 2f * u))
        }
        CharacterId.INKA -> {
            // Giant Ink Brush!
            val tip = Offset(frontHand.x + dir * 48f * u, frontHand.y - 20f * u)
            drawLine(Color(0xFF78350F), frontHand - Offset(dir * 10f * u, -10f * u), tip, strokeWidth = 6f * u, cap = StrokeCap.Round)
            drawCircle(Color(0xFF0F172A), radius = 11f * u, center = tip)
            drawCircle(Color(0xFF818CF8), radius = 5f * u, center = tip)
        }
        CharacterId.BESI -> {
            // Floating iron magnet horseshoe orbs
            drawArc(Color(0xFFEF4444), 180f, 180f, false, Offset(frontHand.x - 8f * u, frontHand.y - 12f * u), Size(22f * u, 22f * u), style = Stroke(width = 6f * u))
            drawCircle(Color(0xFF94A3B8), radius = 6f * u, center = Offset(backHand.x - dir * 10f * u, backHand.y - 22f * u + sin(animTime * 8f) * 6f * u))
        }
        CharacterId.PASIR -> {
            // Sand bottle glowing on hip/hand
            drawRoundRect(Color(0xFFD97706), Offset(frontHand.x - 6f * u, frontHand.y - 12f * u), Size(14f * u, 22f * u), CornerRadius(5f, 5f))
            drawRoundRect(GoldCoin, Offset(frontHand.x - 6f * u, frontHand.y - 12f * u), Size(14f * u, 22f * u), CornerRadius(5f, 5f), style = Stroke(width = 2f * u))
        }
        CharacterId.DALANG -> {
            // Purple cross control bar + dangling threads
            drawLine(Color(0xFFC084FC), Offset(frontHand.x - 10f * u, frontHand.y - 8f * u), Offset(frontHand.x + 14f * u, frontHand.y - 8f * u), strokeWidth = 4f * u, cap = StrokeCap.Round)
            drawLine(Color(0xFFE879F9).copy(alpha = 0.8f), Offset(frontHand.x, frontHand.y - 8f * u), Offset(frontHand.x + dir * 24f * u, frontHand.y + 18f * u), strokeWidth = 1.8f * u)
        }
        CharacterId.CACA -> {
            // Glowing gacha capsule in hand
            val cp = Offset(frontHand.x + dir * 6f * u, frontHand.y)
            drawCircle(Color(0xFFFACC15), radius = 8f * u, center = cp)
            drawArc(Color(0xFF38BDF8), 180f, 180f, true, Offset(cp.x - 8f * u, cp.y - 8f * u), Size(16f * u, 16f * u))
        }
        CharacterId.MORVA -> {
            // Small dark scythe w/ crimson blade!
            drawLine(Color(0xFF475569), Offset(frontHand.x, frontHand.y + 18f * u), Offset(frontHand.x + dir * 18f * u, frontHand.y - 22f * u), strokeWidth = 4f * u)
            drawArc(Color(0xFFEF4444), 190f, 120f, false, Offset(frontHand.x + dir * 4f * u - 14f * u, frontHand.y - 30f * u), Size(32f * u, 24f * u), style = Stroke(width = 5f * u, cap = StrokeCap.Round))
        }
        CharacterId.SERA -> {
            // Glowing soul lantern!
            val lp = Offset(frontHand.x + dir * 10f * u, frontHand.y + 6f * u)
            drawCircle(Color(0xFFFDE047), radius = 9f * u, center = lp)
            drawCircle(Color.White, radius = 4.5f * u, center = lp)
        }
        CharacterId.MADARA -> {
            // Large Gunbai war fan or Rikudo black staff in Juubi mode!
            if (f.juubiModeTimer > 0f) {
                drawLine(Color(0xFF09090B), Offset(frontHand.x - dir * 16f * u, frontHand.y + 26f * u), Offset(frontHand.x + dir * 24f * u, frontHand.y - 30f * u), strokeWidth = 4.5f * u)
            } else {
                drawOval(Color(0xFFF8FAFC), Offset(frontHand.x + dir * 4f * u - 12f * u, frontHand.y - 26f * u), Size(24f * u, 30f * u))
                drawOval(Color(0xFFB91C1C), Offset(frontHand.x + dir * 4f * u - 12f * u, frontHand.y - 26f * u), Size(24f * u, 30f * u), style = Stroke(width = 2.5f * u))
            }
        }
        CharacterId.KAKASHI -> {
            // Blue crackling Raikiri orb on hand!
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.72f), radius = 10f * u, center = frontHand)
            drawCircle(Color.White, radius = 5f * u, center = frontHand)
        }
        else -> Unit
    }
}

// === MONSTERS & BOSS RIGS ===

private fun DrawScope.drawKecoaRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val shell = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF5A331C)
    val rim = Color(0xFFB08968)
    val flap = sin(animTime * 28f) * 8f * u
    for (i in -1..1) {
        val wiggle = sin(animTime * 18f + i * 2f) * 5f * u
        drawLine(rim, Offset(cx + i * 10f * u, feetY - 18f * u), Offset(cx + i * 16f * u + wiggle, feetY), strokeWidth = 3f * u, cap = StrokeCap.Round)
    }
    drawOval(Color(0xFFD4A373).copy(alpha = 0.65f), Offset(cx - 24f * u, feetY - 40f * u + flap * 0.4f), Size(44f * u, 16f * u))
    drawOval(rim, Offset(cx - 26f * u, feetY - 34f * u), Size(52f * u, 28f * u))
    drawOval(shell, Offset(cx - 23f * u, feetY - 31f * u), Size(46f * u, 22f * u))
    val ant = sin(animTime * 14f) * 6f * u
    drawLine(rim, Offset(cx + dir * 20f * u, feetY - 24f * u), Offset(cx + dir * 42f * u, feetY - 42f * u + ant), strokeWidth = 2.5f * u)
    drawLine(rim, Offset(cx + dir * 18f * u, feetY - 22f * u), Offset(cx + dir * 38f * u, feetY - 34f * u - ant), strokeWidth = 2.5f * u)
    drawCircle(f.eyeColor, radius = 3.5f * u, center = Offset(cx + dir * 16f * u, feetY - 22f * u))
}

private fun DrawScope.drawTikusRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val fur = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF4A4E69)
    val rim = f.auraColor
    val tailWave = sin(animTime * 10f) * 8f * u
    drawPath(Path().apply { moveTo(cx - dir * 24f * u, feetY - 24f * u); quadraticTo(cx - dir * 56f * u, feetY - 12f * u + tailWave, cx - dir * 64f * u, feetY - 36f * u - tailWave) }, Color(0xFFEF8C9C), style = Stroke(width = 4.5f * u, cap = StrokeCap.Round))
    drawOval(rim, Offset(cx - 28f * u, feetY - 46f * u), Size(54f * u, 36f * u))
    drawOval(fur, Offset(cx - 25f * u, feetY - 43f * u), Size(48f * u, 30f * u))
    drawCircle(rim, radius = 10f * u, center = Offset(cx + dir * 10f * u, feetY - 52f * u))
    drawCircle(fur, radius = 8f * u, center = Offset(cx + dir * 10f * u, feetY - 52f * u))
    drawPath(Path().apply { moveTo(cx + dir * 18f * u, feetY - 42f * u); lineTo(cx + dir * 40f * u, feetY - 32f * u); lineTo(cx + dir * 18f * u, feetY - 24f * u); close() }, fur)
    drawCircle(Color(0xFFFF4D6D), radius = 3.5f * u, center = Offset(cx + dir * 20f * u, feetY - 35f * u))
    drawLine(fur, Offset(cx - 10f * u, feetY - 12f * u), Offset(cx - 14f * u, feetY), strokeWidth = 7f * u, cap = StrokeCap.Round)
    drawLine(fur, Offset(cx + 12f * u, feetY - 12f * u), Offset(cx + 16f * u, feetY), strokeWidth = 7f * u, cap = StrokeCap.Round)
}

private fun DrawScope.drawGolemRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val stone = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF475569)
    val rim = Color(0xFFCBD5E1)
    val sway = sin(animTime * 2.5f) * 3f * u
    val punchReach = if (f.action == FighterAction.PUNCH || f.action == FighterAction.KICK) dir * 32f * u else 0f
    drawRoundRect(stone, Offset(cx - 24f * u, feetY - 28f * u), Size(20f * u, 28f * u), CornerRadius(6f, 6f))
    drawRoundRect(stone, Offset(cx + 4f * u, feetY - 28f * u), Size(20f * u, 28f * u), CornerRadius(6f, 6f))
    drawRoundRect(rim, Offset(cx - 34f * u, feetY - 76f * u + sway), Size(68f * u, 52f * u), CornerRadius(14f, 14f))
    drawRoundRect(stone, Offset(cx - 30f * u, feetY - 72f * u + sway), Size(60f * u, 44f * u), CornerRadius(12f, 12f))
    drawRoundRect(rim, Offset(cx + dir * 20f * u + punchReach - 14f * u, feetY - 56f * u + sway), Size(28f * u, 28f * u), CornerRadius(8f, 8f))
    drawRoundRect(stone, Offset(cx + dir * 20f * u + punchReach - 11f * u, feetY - 53f * u + sway), Size(22f * u, 22f * u), CornerRadius(6f, 6f))
    drawRoundRect(stone, Offset(cx - 16f * u, feetY - 94f * u + sway), Size(32f * u, 22f * u), CornerRadius(7f, 7f))
    drawCircle(EzaPurpleBright, radius = 4f * u, center = Offset(cx + dir * 6f * u, feetY - 83f * u + sway))
}

private fun DrawScope.drawKuntilanakRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val hover = 14f * u + sin(animTime * 4f) * 8f * u
    val dressColor = if (f.hitFlashTimer > 0f) Color.White else Color(0xFFE0FBFC)
    val dress = Path().apply {
        moveTo(cx - 14f * u, feetY - 74f * u - hover); lineTo(cx + 14f * u, feetY - 74f * u - hover)
        lineTo(cx + 28f * u, feetY - 6f * u - hover); lineTo(cx + 8f * u, feetY - 14f * u - hover)
        lineTo(cx, feetY - 2f * u - hover); lineTo(cx - 12f * u, feetY - 14f * u - hover); lineTo(cx - 28f * u, feetY - 4f * u - hover); close()
    }
    drawPath(dress, dressColor.copy(alpha = 0.88f))
    drawPath(dress, Color(0xFF98F5E1), style = Stroke(width = 2.5f * u))
    val hy = feetY - 88f * u - hover
    drawCircle(Color(0xFF0A0614), radius = 15f * u, center = Offset(cx, hy))
    drawPath(Path().apply { moveTo(cx - 15f * u, hy - 4f * u); lineTo(cx + 15f * u, hy - 4f * u); lineTo(cx + 20f * u, hy + 46f * u); lineTo(cx - 20f * u, hy + 46f * u); close() }, Color(0xFF0A0614))
    drawCircle(Color(0xFFFF2E63), radius = 3.5f * u, center = Offset(cx + dir * 5f * u, hy + 2f * u))
}

private fun DrawScope.drawPocongRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val wrap = if (f.hitFlashTimer > 0f) Color.White else Color(0xFFEDE8DF)
    val tilt = sin(animTime * 6f) * 6f
    rotate(degrees = tilt, pivot = Offset(cx, feetY)) {
        drawRoundRect(Color(0xFFB0A899), Offset(cx - 19f * u, feetY - 84f * u), Size(38f * u, 80f * u), CornerRadius(18f * u, 18f * u))
        drawRoundRect(wrap, Offset(cx - 16f * u, feetY - 81f * u), Size(32f * u, 74f * u), CornerRadius(16f * u, 16f * u))
        drawLine(Color(0xFF6B5B4A), Offset(cx - 12f * u, feetY - 86f * u), Offset(cx + 12f * u, feetY - 86f * u), strokeWidth = 4f * u)
        drawLine(Color(0xFF6B5B4A), Offset(cx - 16f * u, feetY - 58f * u), Offset(cx + 16f * u, feetY - 58f * u), strokeWidth = 3f * u)
        drawLine(Color(0xFF6B5B4A), Offset(cx - 15f * u, feetY - 22f * u), Offset(cx + 15f * u, feetY - 22f * u), strokeWidth = 3f * u)
        drawOval(wrap, Offset(cx - 10f * u, feetY - 102f * u), Size(20f * u, 18f * u))
        drawCircle(Color(0xFF1A1412), radius = 10f * u, center = Offset(cx + dir * 4f * u, feetY - 68f * u))
        drawCircle(GoldCoin, radius = 3f * u, center = Offset(cx + dir * 7f * u, feetY - 70f * u))
    }
}

private fun DrawScope.drawBossKepsekRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val coat = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF18050E)
    val rim = if (f.bossPhase >= 3) RakaFlame else BossCrimson
    val capeWave = sin(animTime * 8f) * 12f * u
    drawPath(Path().apply { moveTo(cx - dir * 10f * u, feetY - 76f * u); quadraticTo(cx - dir * 48f * u, feetY - 40f * u + capeWave, cx - dir * 56f * u, feetY - 4f * u); lineTo(cx + dir * 12f * u, feetY - 4f * u); close() }, rim.copy(alpha = 0.65f))
    drawRoundRect(rim, Offset(cx - 24f * u, feetY - 78f * u), Size(48f * u, 74f * u), CornerRadius(10f, 10f))
    drawRoundRect(coat, Offset(cx - 20f * u, feetY - 74f * u), Size(40f * u, 68f * u), CornerRadius(8f, 8f))
    drawLine(GoldCoin, Offset(cx + dir * 2f * u, feetY - 70f * u), Offset(cx + dir * 4f * u, feetY - 36f * u), strokeWidth = 5f * u)
    val reach = if (f.action == FighterAction.PUNCH || f.action == FighterAction.KICK) dir * 34f * u else dir * 14f * u
    drawLine(rim, Offset(cx, feetY - 62f * u), Offset(cx + reach, feetY - 48f * u), strokeWidth = 14f * u, cap = StrokeCap.Round)
    drawLine(coat, Offset(cx, feetY - 62f * u), Offset(cx + reach, feetY - 48f * u), strokeWidth = 9f * u, cap = StrokeCap.Round)
    val head = Offset(cx, feetY - 94f * u)
    drawCircle(rim, radius = 20f * u, center = head)
    drawCircle(coat, radius = 17f * u, center = head)
    drawLine(rim, head + Offset(-10f * u, -10f * u), head + Offset(-22f * u, -34f * u), strokeWidth = 6f * u, cap = StrokeCap.Round)
    drawLine(rim, head + Offset(10f * u, -10f * u), head + Offset(22f * u, -34f * u), strokeWidth = 6f * u, cap = StrokeCap.Round)
    drawCircle(if (f.bossPhase >= 3) GoldCoin else EzaMagentaRift, radius = 4.5f * u, center = head + Offset(dir * 7f * u, -1f * u))
}

fun DrawScope.drawMinionKecoa(
    m: MinionEntity,
    scaleX: Float,
    groundY: Float,
    scaleY: Float,
    ox: Float,
    oy: Float
) {
    val cx = m.x * scaleX + ox
    val feetY = groundY - m.y * scaleY + oy
    val u = 0.65f * scaleY.coerceIn(0.65f, 1.35f)
    val shell = if (m.hitFlashTimer > 0f) Color.White else Color(0xFF6B3E26)
    drawOval(Color.Black.copy(alpha = 0.4f), Offset(cx - 16f * u, groundY - 4f + oy), Size(32f * u, 8f))
    drawOval(Color(0xFFB08968), Offset(cx - 20f * u, feetY - 24f * u), Size(40f * u, 22f * u))
    drawOval(shell, Offset(cx - 17f * u, feetY - 21f * u), Size(34f * u, 16f * u))
    drawCircle(GoldCoin, radius = 3f * u, center = Offset(cx + m.facing * 12f * u, feetY - 14f * u))
}
