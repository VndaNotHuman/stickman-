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
import com.example.game.MinionEntity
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
 * 2D Segmented Skeletal Rig Renderer.
 * Every character, spirit, monster, and boss uses distinct articulated silhouettes rotated from real pivots
 * (leher, bahu, siku, pinggul, lutut, pangkal sayap, pangkal ekor).
 * See ASSET_PARTS_MANIFEST.md for the exact optional PNG slice names, sizes, and pivots.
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
    val cx = f.x * scaleX + ox
    val feetY = groundY - f.y * scaleY + oy
    val baseUnit = 1.32f * scaleY.coerceIn(0.68f, 1.38f)

    // Distinct silhouette scale per fighter / monster / boss phase
    val sizeMult = when (f.characterId) {
        CharacterId.EZA -> 1.04f
        CharacterId.RAKA -> 1.06f
        CharacterId.SINTA -> 0.98f
        CharacterId.BIMO -> 0.90f
        CharacterId.DEWI -> 0.86f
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
    val hoverOffset = if (isElite && f.action != FighterAction.FALL && !f.isKneeling) {
        (13f + sin(animTime * 5.2f + f.slot) * 4.5f) * u
    } else 0f
    val drawFeetY = feetY - hoverOffset

    // Strong grounded contact shadow beneath feet
    val shadowScale = (1f - ((f.y + hoverOffset / scaleY.coerceAtLeast(0.5f)) / 300f)).coerceIn(0.32f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.52f * shadowScale),
        topLeft = Offset(cx - 34f * u * shadowScale, groundY - 7f + oy),
        size = Size(68f * u * shadowScale, 14f)
    )

    // Rare / Epic / Elite light trails during dash, walk, or attack
    val trailActive = f.ghostPositions.isNotEmpty() || ((isRare || isEpic || isElite) &&
        (f.action == FighterAction.WALK || f.action == FighterAction.PUNCH || f.action == FighterAction.KICK || f.action == FighterAction.DASH))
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
            drawCircle(
                color = f.auraColor.copy(alpha = 0.38f - i * 0.1f),
                radius = (11f - i * 2f) * u,
                center = Offset(tx, ty)
            )
        }
    }

    // Playable fighters ALWAYS have their floating spirit behind them (grows HUGE at 100% energy, auraTier & Elite!)
    if (!f.characterId.isMonster) {
        drawFloatingSpirit(f, cx, drawFeetY, u, animTime)
    }

    // Aura flare around fighter (visibly grows bigger & brighter every 5 stat upgrade levels!)
    val energyRatio = (f.energy / 100f).coerceIn(0f, 1f)
    val tierBoost = f.auraTier * 0.11f
    val rarityBoost = when {
        isElite -> 0.30f
        isEpic -> 0.18f
        isRare -> 0.08f
        else -> 0f
    }
    val auraPulse = 1f + sin(animTime * (if (energyRatio >= 1f || isElite) 14f else 7f) + f.slot) * 0.12f
    val auraR = (58f + energyRatio * 24f) * (1f + tierBoost + rarityBoost) * u * auraPulse
    val auraAlpha = (0.38f + energyRatio * 0.24f + f.auraTier * 0.045f + rarityBoost * 0.4f).coerceIn(0.32f, 0.85f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(f.auraColor.copy(alpha = auraAlpha), Color.Transparent),
            center = Offset(cx, drawFeetY - 52f * u),
            radius = auraR
        ),
        radius = auraR,
        center = Offset(cx, drawFeetY - 52f * u)
    )
    // Extra outer aura ring for high upgrade auraTier (>= 1)
    if (f.auraTier >= 1 && !f.characterId.isMonster) {
        drawCircle(
            color = f.scarfColor.copy(alpha = (0.28f + f.auraTier * 0.06f).coerceAtMost(0.75f)),
            radius = auraR * 0.78f,
            center = Offset(cx, drawFeetY - 52f * u),
            style = Stroke(width = (1.5f + f.auraTier * 0.5f) * u)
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
            drawCircle(
                color = (if (isElite && i % 2 == 0) GoldCoin else f.auraColor).copy(alpha = 0.65f),
                radius = r,
                center = Offset(fx, fy)
            )
        }
    }

    // Monster-specific rigs (completely different bodies!)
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
    } else {
        drawHumanSegmentedRig(cx, drawFeetY, u, f, animTime, forcedKneelByEza)
    }

    // Fire shield ring (Raka Skill 3)
    if (f.fireShieldTimer > 0f) {
        val shieldR = 54f * u * auraPulse
        drawCircle(
            color = f.auraColor.copy(alpha = 0.72f),
            radius = shieldR,
            center = Offset(cx, drawFeetY - 50f * u),
            style = Stroke(width = 4.5f * u)
        )
        for (i in 0..5) {
            val a = animTime * 7.5f + i * (2f * PI.toFloat() / 6f)
            val oxF = cx + cos(a) * shieldR
            val oyF = (drawFeetY - 50f * u) + sin(a) * shieldR * 0.75f
            drawCircle(GoldCoin.copy(alpha = 0.85f), radius = 6.5f * u, center = Offset(oxF, oyF))
            drawCircle(f.auraColor, radius = 9f * u, center = Offset(oxF, oyF), style = Stroke(width = 2f * u))
        }
    }

    // Healing rain drops (Sinta Skill 3)
    if (f.rainHealTimer > 0f) {
        for (i in -3..3) {
            val dropX = cx + i * 13f * u
            val dropY = drawFeetY - 115f * u + ((animTime * 210f + (i + 4) * 29f) % 120f) * u
            drawLine(
                color = SintaCyan.copy(alpha = 0.85f),
                start = Offset(dropX, dropY),
                end = Offset(dropX - 2f * u, dropY + 14f * u),
                strokeWidth = 3f * u,
                cap = StrokeCap.Round
            )
        }
    }

    // Burn flames (Raka ult / Boss Fase 3)
    if (f.burnTimer > 0f) {
        for (i in -1..1) {
            val fy = feetY - (28f + (i + 1) * 20f) * u + sin(animTime * 18f + i) * 5f
            drawCircle(RakaFlame.copy(alpha = 0.72f), radius = 10f * u, center = Offset(cx + i * 12f * u, fy))
            drawCircle(GoldCoin.copy(alpha = 0.85f), radius = 5f * u, center = Offset(cx + i * 12f * u, fy))
        }
    }

    // Root vines around feet (Bimo HUTAN HIDUP)
    if (f.rootTimer > 0f) {
        for (i in -2..2) {
            val rx = cx + i * 11f * u
            val path = Path().apply {
                moveTo(rx, feetY + 2f)
                quadraticTo(rx + (if (i % 2 == 0) 9f else -9f) * u, feetY - 18f * u, rx - i * 4f * u, feetY - 36f * u)
            }
            drawPath(path, Color(0xFF2D6A4F), style = Stroke(width = 6f * u, cap = StrokeCap.Round))
            drawPath(path, BimoGreen, style = Stroke(width = 2.5f * u, cap = StrokeCap.Round))
        }
    }

    // Block shield arc (brighter for Sinta)
    if (f.isBlocking) {
        val shieldColor = if (f.characterId == CharacterId.SINTA) SintaCyan else f.auraColor
        drawArc(
            color = shieldColor.copy(alpha = 0.82f),
            startAngle = if (f.facing == 1) -75f else 105f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - 42f * u, feetY - 96f * u),
            size = Size(84f * u, 92f * u),
            style = Stroke(width = 7f * u, cap = StrokeCap.Round)
        )
    }

    // Speed boost golden aura ring
    if (f.speedBoostTimer > 0f) {
        drawCircle(GoldCoin.copy(alpha = 0.6f), radius = 48f * u * auraPulse, center = Offset(cx, feetY - 50f * u), style = Stroke(width = 2.5f))
    }

    // Stun spinning stars & glowing kneeling ring (Eza BERLUTUT!)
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
    val tierScale = 1f + f.auraTier * 0.06f
    val rarityScale = when {
        isElite -> 1.28f
        isEpic -> 1.12f
        else -> 1f
    }
    val spiritScale = (if (fullEnergy) 1.38f else 0.94f) * tierScale * rarityScale * (1f + sin(animTime * 4f) * 0.05f) * u
    val bob = sin(animTime * 3.5f + f.slot) * 8f * u
    val sx = cx - dir * (if (isElite) 66f else 56f) * u
    val sy = feetY - (if (isElite) 108f else 94f) * u + bob
    val c = f.auraColor
    val alpha = (if (fullEnergy || isElite) 0.95f else 0.68f + f.auraTier * 0.04f).coerceAtMost(0.98f)

    // Glowing halo behind spirit for upgraded auraTier or Epic/Elite
    if (f.auraTier >= 1 || isEpic || isElite) {
        val haloR = (38f + f.auraTier * 4f + (if (isElite) 14f else 0f)) * spiritScale
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf((if (isElite) GoldCoin else c).copy(alpha = if (isElite) 0.55f else 0.36f), Color.Transparent),
                center = Offset(sx, sy - 6f * spiritScale),
                radius = haloR
            ),
            radius = haloR,
            center = Offset(sx, sy - 6f * spiritScale)
        )
    }

    when (f.characterId) {
        CharacterId.EZA -> {
            // Roh Serigala Bayangan Ungu (snout, pointed wolf ears, body, swinging bushy tail)
            val tailWave = sin(animTime * 6f) * 10f * spiritScale
            val tail = Path().apply {
                moveTo(sx - dir * 10f * spiritScale, sy + 12f * spiritScale)
                quadraticTo(sx - dir * 36f * spiritScale, sy + 4f * spiritScale + tailWave, sx - dir * 44f * spiritScale, sy - 16f * spiritScale + tailWave)
                lineTo(sx - dir * 24f * spiritScale, sy + 18f * spiritScale)
                close()
            }
            drawPath(tail, c.copy(alpha = alpha * 0.85f))
            // Wolf torso & head
            drawOval(Color(0xFF15062B).copy(alpha = alpha), Offset(sx - 20f * spiritScale, sy - 6f * spiritScale), Size(40f * spiritScale, 30f * spiritScale))
            val head = Path().apply {
                moveTo(sx - dir * 6f * spiritScale, sy - 22f * spiritScale)
                lineTo(sx + dir * 2f * spiritScale, sy - 38f * spiritScale) // ear 1
                lineTo(sx + dir * 8f * spiritScale, sy - 22f * spiritScale)
                lineTo(sx + dir * 15f * spiritScale, sy - 35f * spiritScale) // ear 2
                lineTo(sx + dir * 18f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx + dir * 34f * spiritScale, sy - 10f * spiritScale) // snout
                lineTo(sx + dir * 16f * spiritScale, sy - 2f * spiritScale)
                lineTo(sx - dir * 8f * spiritScale, sy - 2f * spiritScale)
                close()
            }
            drawPath(head, Color(0xFF15062B).copy(alpha = alpha))
            drawPath(head, c.copy(alpha = alpha), style = Stroke(width = 3f * spiritScale, join = StrokeJoin.Round))
            drawCircle(EzaMagentaRift, radius = 3.2f * spiritScale, center = Offset(sx + dir * 14f * spiritScale, sy - 14f * spiritScale))
        }
        CharacterId.RAKA -> {
            // Roh Naga Api Merah bertanduk dua + sayap api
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
                lineTo(sx - dir * 22f * spiritScale, sy - 36f * spiritScale) // horn 1
                lineTo(sx - dir * 2f * spiritScale, sy - 22f * spiritScale)
                lineTo(sx + dir * 6f * spiritScale, sy - 38f * spiritScale) // horn 2
                lineTo(sx + dir * 14f * spiritScale, sy - 18f * spiritScale)
                lineTo(sx + dir * 34f * spiritScale, sy - 10f * spiritScale) // dragon jaw
                lineTo(sx + dir * 18f * spiritScale, sy + 4f * spiritScale)
                lineTo(sx - dir * 12f * spiritScale, sy + 6f * spiritScale)
                close()
            }
            drawPath(head, Color(0xFF3A070B).copy(alpha = alpha))
            drawPath(head, RakaFlame.copy(alpha = alpha), style = Stroke(width = 3f * spiritScale))
            drawCircle(GoldCoin, radius = 3.2f * spiritScale, center = Offset(sx + dir * 12f * spiritScale, sy - 12f * spiritScale))
        }
        CharacterId.SINTA -> {
            // Roh Phoenix Air Biru sayap lebar
            val flap = sin(animTime * 7f) * 14f * spiritScale
            val leftW = Path().apply {
                moveTo(sx, sy)
                quadraticTo(sx - 28f * spiritScale, sy - 34f * spiritScale + flap, sx - 44f * spiritScale, sy - 8f * spiritScale + flap)
                lineTo(sx - 18f * spiritScale, sy + 12f * spiritScale)
                close()
            }
            val rightW = Path().apply {
                moveTo(sx, sy)
                quadraticTo(sx + 28f * spiritScale, sy - 34f * spiritScale + flap, sx + 44f * spiritScale, sy - 8f * spiritScale + flap)
                lineTo(sx + 18f * spiritScale, sy + 12f * spiritScale)
                close()
            }
            drawPath(leftW, SintaCyan.copy(alpha = alpha * 0.85f))
            drawPath(rightW, c.copy(alpha = alpha * 0.85f))
            drawOval(Color(0xFF062647).copy(alpha = alpha), Offset(sx - 10f * spiritScale, sy - 18f * spiritScale), Size(20f * spiritScale, 32f * spiritScale))
            drawCircle(Color.White, radius = 3f * spiritScale, center = Offset(sx + dir * 4f * spiritScale, sy - 10f * spiritScale))
        }
        CharacterId.BIMO -> {
            // Roh Rusa Hijau bertanduk bercabang banyak
            val antlerL = Path().apply {
                moveTo(sx - 6f * spiritScale, sy - 20f * spiritScale)
                lineTo(sx - 18f * spiritScale, sy - 42f * spiritScale)
                moveTo(sx - 12f * spiritScale, sy - 30f * spiritScale)
                lineTo(sx - 24f * spiritScale, sy - 32f * spiritScale)
                moveTo(sx - 14f * spiritScale, sy - 35f * spiritScale)
                lineTo(sx - 6f * spiritScale, sy - 44f * spiritScale)
            }
            val antlerR = Path().apply {
                moveTo(sx + 6f * spiritScale, sy - 20f * spiritScale)
                lineTo(sx + 18f * spiritScale, sy - 42f * spiritScale)
                moveTo(sx + 12f * spiritScale, sy - 30f * spiritScale)
                lineTo(sx + 24f * spiritScale, sy - 32f * spiritScale)
                moveTo(sx + 14f * spiritScale, sy - 35f * spiritScale)
                lineTo(sx + 6f * spiritScale, sy - 44f * spiritScale)
            }
            drawPath(antlerL, BimoGreen.copy(alpha = alpha), style = Stroke(width = 3.2f * spiritScale, cap = StrokeCap.Round))
            drawPath(antlerR, BimoGreen.copy(alpha = alpha), style = Stroke(width = 3.2f * spiritScale, cap = StrokeCap.Round))
            drawOval(Color(0xFF0A2E1A).copy(alpha = alpha), Offset(sx - 14f * spiritScale, sy - 20f * spiritScale), Size(28f * spiritScale, 30f * spiritScale))
            drawOval(c.copy(alpha = alpha), Offset(sx - 14f * spiritScale, sy - 20f * spiritScale), Size(28f * spiritScale, 30f * spiritScale), style = Stroke(width = 2.5f * spiritScale))
            drawCircle(Color(0xFFBAFFC9), radius = 3f * spiritScale, center = Offset(sx + dir * 7f * spiritScale, sy - 8f * spiritScale))
        }
        CharacterId.DEWI -> {
            // Roh Elang Petir Kuning paruh tajam
            val flap = sin(animTime * 11f) * 14f * spiritScale
            val wingL = Path().apply {
                moveTo(sx, sy - 4f * spiritScale)
                lineTo(sx - 40f * spiritScale, sy - 24f * spiritScale + flap)
                lineTo(sx - 26f * spiritScale, sy + 6f * spiritScale)
                close()
            }
            val wingR = Path().apply {
                moveTo(sx, sy - 4f * spiritScale)
                lineTo(sx + 40f * spiritScale, sy - 24f * spiritScale + flap)
                lineTo(sx + 26f * spiritScale, sy + 6f * spiritScale)
                close()
            }
            drawPath(wingL, DewiYellow.copy(alpha = alpha * 0.9f))
            drawPath(wingR, DewiYellow.copy(alpha = alpha * 0.9f))
            drawCircle(Color(0xFF2B2103).copy(alpha = alpha), radius = 14f * spiritScale, center = Offset(sx, sy - 6f * spiritScale))
            // Sharp beak
            val beak = Path().apply {
                moveTo(sx + dir * 10f * spiritScale, sy - 10f * spiritScale)
                lineTo(sx + dir * 27f * spiritScale, sy - 3f * spiritScale)
                lineTo(sx + dir * 10f * spiritScale, sy + 2f * spiritScale)
                close()
            }
            drawPath(beak, Color(0xFFFFA500).copy(alpha = alpha))
            drawCircle(Color.White, radius = 3f * spiritScale, center = Offset(sx + dir * 5f * spiritScale, sy - 9f * spiritScale))
        }
        else -> Unit
    }

    // Elite Spirit Armor plates & golden crest!
    if (isElite) {
        val armorPlate = Path().apply {
            moveTo(sx - 20f * spiritScale, sy - 8f * spiritScale)
            lineTo(sx, sy - 20f * spiritScale)
            lineTo(sx + 20f * spiritScale, sy - 8f * spiritScale)
            lineTo(sx + 14f * spiritScale, sy + 6f * spiritScale)
            lineTo(sx - 14f * spiritScale, sy + 6f * spiritScale)
            close()
        }
        drawPath(armorPlate, GoldCoin.copy(alpha = 0.85f), style = Stroke(width = 3.2f * spiritScale, join = StrokeJoin.Round))
        // Floating golden crown above armored spirit
        val crownY = sy - 42f * spiritScale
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
    } else if (isEpic) {
        // Epik spirit horn crest
        drawLine(f.scarfColor, Offset(sx, sy - 26f * spiritScale), Offset(sx + dir * 16f * spiritScale, sy - 44f * spiritScale), strokeWidth = 3f * spiritScale, cap = StrokeCap.Round)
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
    val bodyColor = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF0E091A)
    val rimColor = if (f.hitFlashTimer > 0f) Color.White else f.auraColor
    val isKneel = f.isKneeling || forcedKneelByEza
    val isCrouch = f.isCrouching || isKneel
    val fallen = f.action == FighterAction.FALL

    // Proportions unique to each silhouette!
    val torsoWidth = when (f.characterId) {
        CharacterId.RAKA -> 24f * u // kekar lebar!
        CharacterId.BIMO -> 26f * u // pendek gemuk!
        CharacterId.SINTA -> 14f * u // ramping!
        CharacterId.DEWI -> 13f * u // kecil lincah!
        else -> 16f * u // Eza kurus tinggi!
    }
    val torsoHeight = when (f.characterId) {
        CharacterId.EZA -> 34f * u
        CharacterId.BIMO -> 24f * u
        CharacterId.DEWI -> 24f * u
        else -> 30f * u
    }
    val legLength = when (f.characterId) {
        CharacterId.EZA -> 40f * u
        CharacterId.BIMO -> 26f * u
        CharacterId.DEWI -> 28f * u
        else -> 34f * u
    }
    val crouchDrop = if (isCrouch) legLength * 0.56f else 0f
    val stride = if (f.action == FighterAction.WALK) sin(f.walkPhase) * 16f * u else 0f
    val breath = sin(animTime * 4f + f.slot) * 2.2f * u

    val hipY = if (fallen) feetY - 10f * u else feetY - legLength + crouchDrop + breath * 0.4f
    val shoulderY = if (fallen) feetY - 14f * u else hipY - torsoHeight
    val hip = Offset(cx, hipY)
    val shoulder = Offset(if (fallen) cx - dir * 32f * u else cx, shoulderY)
    val head = Offset(if (fallen) cx - dir * 48f * u else shoulder.x + (if (isKneel) dir * 6f * u else 0f), if (fallen) feetY - 18f * u else shoulderY - 18f * u)

    // Helper for shaded rounded segmented parts (NOT thin lines!)
    fun drawPart(a: Offset, b: Offset, width: Float) {
        drawLine(rimColor, a, b, strokeWidth = width + 4.5f * u, cap = StrokeCap.Round)
        drawLine(bodyColor, a, b, strokeWidth = width, cap = StrokeCap.Round)
    }

    // Back accessories (hair, flowing scarf)
    when (f.characterId) {
        CharacterId.EZA -> {
            if (f.skinRarity == SkinRarity.ELITE) {
                // Eza Elite: Sayap Bayangan Raksasa menggantikan syal!
                val flap = sin(animTime * 7f + f.slot) * 14f * u
                val wingL = Path().apply {
                    moveTo(shoulder.x - 4f * u, shoulder.y + 4f * u)
                    quadraticTo(shoulder.x - 42f * u, shoulder.y - 36f * u + flap, shoulder.x - 74f * u, shoulder.y - 8f * u + flap)
                    lineTo(shoulder.x - 52f * u, shoulder.y + 20f * u + flap * 0.5f)
                    lineTo(shoulder.x - 32f * u, shoulder.y + 12f * u)
                    lineTo(shoulder.x - 16f * u, shoulder.y + 28f * u)
                    close()
                }
                val wingR = Path().apply {
                    moveTo(shoulder.x + 4f * u, shoulder.y + 4f * u)
                    quadraticTo(shoulder.x + 36f * u, shoulder.y - 30f * u - flap * 0.4f, shoulder.x + 56f * u, shoulder.y - 4f * u - flap * 0.4f)
                    lineTo(shoulder.x + 36f * u, shoulder.y + 22f * u)
                    lineTo(shoulder.x + 12f * u, shoulder.y + 20f * u)
                    close()
                }
                drawPath(wingL, Color(0xFF190638).copy(alpha = 0.94f))
                drawPath(wingL, f.auraColor, style = Stroke(width = 3.2f * u, join = StrokeJoin.Round))
                drawPath(wingR, Color(0xFF190638).copy(alpha = 0.85f))
                drawPath(wingR, GoldCoin, style = Stroke(width = 2.6f * u, join = StrokeJoin.Round))
            } else {
                // Long billowing syal Eza
                val wave = sin(animTime * 10f + f.slot) * 9f * u
                val scarf = Path().apply {
                    moveTo(shoulder.x, shoulder.y + 2f * u)
                    quadraticTo(shoulder.x - dir * 28f * u, shoulder.y + 10f * u + wave, shoulder.x - dir * 56f * u, shoulder.y + 26f * u - wave * 0.6f)
                }
                drawPath(scarf, f.scarfColor, style = Stroke(width = 10f * u, cap = StrokeCap.Round))
            }
        }
        CharacterId.SINTA -> {
            // Waist-length hair Sinta flowing behind!
            val wave = sin(animTime * 6f + f.slot) * 5f * u
            val longHair = Path().apply {
                moveTo(head.x - dir * 6f * u, head.y - 10f * u)
                quadraticTo(shoulder.x - dir * 22f * u, hipY - 14f * u + wave, hip.x - dir * 18f * u, hipY + 8f * u + wave)
                lineTo(hip.x - dir * 6f * u, hipY + 4f * u)
                lineTo(head.x, head.y)
                close()
            }
            drawPath(longHair, bodyColor)
            drawPath(longHair, rimColor, style = Stroke(width = 2.5f * u))
        }
        CharacterId.DEWI -> {
            // Twin-tails Dewi!
            val bounce = sin(animTime * 10f + f.slot) * 6f * u
            val tailL = Path().apply {
                moveTo(head.x - 10f * u, head.y - 6f * u)
                quadraticTo(head.x - 28f * u, head.y + 8f * u + bounce, head.x - 22f * u, head.y + 26f * u + bounce)
            }
            val tailR = Path().apply {
                moveTo(head.x + 10f * u, head.y - 6f * u)
                quadraticTo(head.x + 26f * u, head.y + 8f * u - bounce, head.x + 20f * u, head.y + 24f * u - bounce)
            }
            drawPath(tailL, rimColor, style = Stroke(width = 8f * u, cap = StrokeCap.Round))
            drawPath(tailL, bodyColor, style = Stroke(width = 5f * u, cap = StrokeCap.Round))
            drawPath(tailR, rimColor, style = Stroke(width = 8f * u, cap = StrokeCap.Round))
            drawPath(tailR, bodyColor, style = Stroke(width = 5f * u, cap = StrokeCap.Round))
        }
        else -> Unit
    }

    // Legs (with knee joint!)
    val footL = when {
        fallen -> Offset(cx + dir * 32f * u, feetY - 4f * u)
        isKneel -> Offset(cx - dir * 16f * u, feetY)
        f.action == FighterAction.KICK -> Offset(cx - dir * 14f * u, feetY)
        else -> Offset(cx - 12f * u - stride, feetY)
    }
    val footR = when {
        fallen -> Offset(cx + dir * 20f * u, feetY - 12f * u)
        isKneel -> Offset(cx + dir * 16f * u, feetY)
        f.action == FighterAction.KICK -> Offset(cx + dir * 50f * u, hipY - 6f * u)
        else -> Offset(cx + 12f * u + stride, feetY)
    }
    val legThick = if (f.characterId == CharacterId.BIMO) 11f * u else if (f.characterId == CharacterId.RAKA) 10f * u else 8f * u
    drawPart(hip, footL, legThick)
    drawPart(hip, footR, legThick)

    // Torso shape (solid trapezoid / capsule!)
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

        // Raka open vest lapels!
        if (f.characterId == CharacterId.RAKA) {
            drawLine(f.scarfColor, Offset(shoulder.x - 8f * u, shoulder.y + 2f * u), Offset(hip.x - 10f * u, hip.y + 6f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
            drawLine(f.scarfColor, Offset(shoulder.x + 8f * u, shoulder.y + 2f * u), Offset(hip.x + 10f * u, hip.y + 6f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
        }

        // Sinta pleated school skirt!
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

    // Arms (rotated from shoulder!)
    val backHand = when (f.action) {
        FighterAction.PUNCH -> Offset(shoulder.x - dir * 16f * u, shoulder.y + 14f * u)
        FighterAction.ULTIMATE -> Offset(shoulder.x - dir * 28f * u, shoulder.y - 22f * u)
        FighterAction.BLOCK -> Offset(shoulder.x + dir * 22f * u, shoulder.y - 4f * u)
        else -> Offset(shoulder.x - dir * 18f * u + stride * 0.4f, shoulder.y + 22f * u)
    }
    val frontHand = when (f.action) {
        FighterAction.PUNCH -> Offset(shoulder.x + dir * 48f * u, shoulder.y + 2f * u)
        FighterAction.ULTIMATE -> Offset(shoulder.x + dir * 28f * u, shoulder.y - 22f * u)
        FighterAction.BLOCK -> Offset(shoulder.x + dir * 26f * u, shoulder.y + 12f * u)
        else -> Offset(shoulder.x + dir * 18f * u - stride * 0.4f, shoulder.y + 16f * u)
    }
    val armThick = if (f.characterId == CharacterId.RAKA) 10f * u else if (f.characterId == CharacterId.BIMO) 9.5f * u else 7.5f * u
    drawPart(shoulder, backHand, armThick)
    drawPart(shoulder, frontHand, armThick)

    // Head
    val headR = if (f.characterId == CharacterId.BIMO || f.characterId == CharacterId.DEWI) 16f * u else 15f * u
    drawCircle(rimColor, radius = headR + 2.8f * u, center = head)
    drawCircle(bodyColor, radius = headR, center = head)

    // Distinct hairstyles & headgear!
    when (f.characterId) {
        CharacterId.EZA -> {
            // Spiky hair jabrik ke atas!
            val spikes = Path().apply {
                moveTo(head.x - 12f * u, head.y - 8f * u)
                lineTo(head.x - 16f * u, head.y - 26f * u)
                lineTo(head.x - 4f * u, head.y - 16f * u)
                lineTo(head.x + 2f * u, head.y - 30f * u)
                lineTo(head.x + 8f * u, head.y - 16f * u)
                lineTo(head.x + 17f * u, head.y - 24f * u)
                lineTo(head.x + 12f * u, head.y - 6f * u)
                close()
            }
            drawPath(spikes, bodyColor)
            drawPath(spikes, rimColor, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))
        }
        CharacterId.RAKA -> {
            // Bold mohawk!
            val mohawk = Path().apply {
                moveTo(head.x - 6f * u, head.y - headR)
                lineTo(head.x - 2f * u, head.y - headR - 18f * u)
                lineTo(head.x + 10f * u, head.y - headR - 14f * u)
                lineTo(head.x + 12f * u, head.y - headR + 2f * u)
                close()
            }
            drawPath(mohawk, f.scarfColor)
            drawPath(mohawk, GoldCoin, style = Stroke(width = 1.8f * u))
        }
        CharacterId.BIMO -> {
            // Backwards cap (topi kebalik!)
            drawArc(f.scarfColor, 180f, 180f, true, Offset(head.x - headR * 1.05f, head.y - headR * 1.15f), Size(headR * 2.1f, headR * 1.4f))
            drawLine(rimColor, Offset(head.x - dir * 8f * u, head.y - 6f * u), Offset(head.x - dir * 24f * u, head.y - 4f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
        }
        CharacterId.DEWI -> {
            // Headphones over head!
            drawArc(GoldCoin, 180f, 180f, false, Offset(head.x - headR * 1.05f, head.y - headR * 1.15f), Size(headR * 2.1f, headR * 1.6f), style = Stroke(width = 4f * u))
            drawCircle(GoldCoin, radius = 6.5f * u, center = Offset(head.x - 3f * u, head.y + 1f * u))
            drawCircle(Color(0xFF1A1030), radius = 3.5f * u, center = Offset(head.x - 3f * u, head.y + 1f * u))
        }
        else -> Unit
    }

    // Glowing anime eye facing opponent
    val ex = head.x + dir * 5f * u
    val ey = head.y - 1f * u
    val eye = Path().apply {
        moveTo(ex - dir * 2f * u, ey - 4.5f * u)
        lineTo(ex + dir * 8.5f * u, ey + 1f * u)
        lineTo(ex - dir * 1f * u, ey + 3.5f * u)
        close()
    }
    drawPath(eye, f.eyeColor)
}

// === MONSTERS & BOSS RIGS (Bukan stickman diganti warna!) ===

private fun DrawScope.drawKecoaRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val shell = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF5A331C)
    val rim = Color(0xFFB08968)
    val flap = sin(animTime * 28f) * 8f * u
    // 6 scuttling legs
    for (i in -1..1) {
        val wiggle = sin(animTime * 18f + i * 2f) * 5f * u
        drawLine(rim, Offset(cx + i * 10f * u, feetY - 18f * u), Offset(cx + i * 16f * u + wiggle, feetY), strokeWidth = 3f * u, cap = StrokeCap.Round)
    }
    // Wing fluttering above shell
    drawOval(Color(0xFFD4A373).copy(alpha = 0.65f), Offset(cx - 24f * u, feetY - 40f * u + flap * 0.4f), Size(44f * u, 16f * u))
    // Oval segmented cockroach shell
    drawOval(rim, Offset(cx - 26f * u, feetY - 34f * u), Size(52f * u, 28f * u))
    drawOval(shell, Offset(cx - 23f * u, feetY - 31f * u), Size(46f * u, 22f * u))
    // Long waving antennae
    val ant = sin(animTime * 14f) * 6f * u
    drawLine(rim, Offset(cx + dir * 20f * u, feetY - 24f * u), Offset(cx + dir * 42f * u, feetY - 42f * u + ant), strokeWidth = 2.5f * u)
    drawLine(rim, Offset(cx + dir * 18f * u, feetY - 22f * u), Offset(cx + dir * 38f * u, feetY - 34f * u - ant), strokeWidth = 2.5f * u)
    drawCircle(f.eyeColor, radius = 3.5f * u, center = Offset(cx + dir * 16f * u, feetY - 22f * u))
}

private fun DrawScope.drawTikusRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val fur = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF4A4E69)
    val rim = f.auraColor
    // Long curved tail
    val tailWave = sin(animTime * 10f) * 8f * u
    val tail = Path().apply {
        moveTo(cx - dir * 24f * u, feetY - 24f * u)
        quadraticTo(cx - dir * 56f * u, feetY - 12f * u + tailWave, cx - dir * 64f * u, feetY - 36f * u - tailWave)
    }
    drawPath(tail, Color(0xFFEF8C9C), style = Stroke(width = 4.5f * u, cap = StrokeCap.Round))
    // Hunched rodent body
    drawOval(rim, Offset(cx - 28f * u, feetY - 46f * u), Size(54f * u, 36f * u))
    drawOval(fur, Offset(cx - 25f * u, feetY - 43f * u), Size(48f * u, 30f * u))
    // Round mouse ears
    drawCircle(rim, radius = 10f * u, center = Offset(cx + dir * 10f * u, feetY - 52f * u))
    drawCircle(fur, radius = 8f * u, center = Offset(cx + dir * 10f * u, feetY - 52f * u))
    // Pointed snout
    val snout = Path().apply {
        moveTo(cx + dir * 18f * u, feetY - 42f * u)
        lineTo(cx + dir * 40f * u, feetY - 32f * u)
        lineTo(cx + dir * 18f * u, feetY - 24f * u)
        close()
    }
    drawPath(snout, fur)
    drawCircle(Color(0xFFFF4D6D), radius = 3.5f * u, center = Offset(cx + dir * 20f * u, feetY - 35f * u))
    // Feet
    drawLine(fur, Offset(cx - 10f * u, feetY - 12f * u), Offset(cx - 14f * u, feetY), strokeWidth = 7f * u, cap = StrokeCap.Round)
    drawLine(fur, Offset(cx + 12f * u, feetY - 12f * u), Offset(cx + 16f * u, feetY), strokeWidth = 7f * u, cap = StrokeCap.Round)
}

private fun DrawScope.drawGolemRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val stone = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF475569)
    val rim = Color(0xFFCBD5E1)
    val sway = sin(animTime * 2.5f) * 3f * u
    val punchReach = if (f.action == FighterAction.PUNCH || f.action == FighterAction.KICK) dir * 32f * u else 0f
    // Thick stone legs
    drawRoundRect(stone, Offset(cx - 24f * u, feetY - 28f * u), Size(20f * u, 28f * u), CornerRadius(6f, 6f))
    drawRoundRect(stone, Offset(cx + 4f * u, feetY - 28f * u), Size(20f * u, 28f * u), CornerRadius(6f, 6f))
    // Massive boulder chest
    drawRoundRect(rim, Offset(cx - 34f * u, feetY - 76f * u + sway), Size(68f * u, 52f * u), CornerRadius(14f, 14f))
    drawRoundRect(stone, Offset(cx - 30f * u, feetY - 72f * u + sway), Size(60f * u, 44f * u), CornerRadius(12f, 12f))
    // Huge fist
    drawRoundRect(rim, Offset(cx + dir * 20f * u + punchReach - 14f * u, feetY - 56f * u + sway), Size(28f * u, 28f * u), CornerRadius(8f, 8f))
    drawRoundRect(stone, Offset(cx + dir * 20f * u + punchReach - 11f * u, feetY - 53f * u + sway), Size(22f * u, 22f * u), CornerRadius(6f, 6f))
    // Rune head & glowing purple eyes
    drawRoundRect(stone, Offset(cx - 16f * u, feetY - 94f * u + sway), Size(32f * u, 22f * u), CornerRadius(7f, 7f))
    drawCircle(EzaPurpleBright, radius = 4f * u, center = Offset(cx + dir * 6f * u, feetY - 83f * u + sway))
}

private fun DrawScope.drawKuntilanakRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val hover = 14f * u + sin(animTime * 4f) * 8f * u
    val dressColor = if (f.hitFlashTimer > 0f) Color.White else Color(0xFFE0FBFC)
    // Floating tattered white dress
    val dress = Path().apply {
        moveTo(cx - 14f * u, feetY - 74f * u - hover)
        lineTo(cx + 14f * u, feetY - 74f * u - hover)
        lineTo(cx + 28f * u, feetY - 6f * u - hover)
        lineTo(cx + 8f * u, feetY - 14f * u - hover)
        lineTo(cx, feetY - 2f * u - hover)
        lineTo(cx - 12f * u, feetY - 14f * u - hover)
        lineTo(cx - 28f * u, feetY - 4f * u - hover)
        close()
    }
    drawPath(dress, dressColor.copy(alpha = 0.88f))
    drawPath(dress, Color(0xFF98F5E1), style = Stroke(width = 2.5f * u))
    // Head & long black hair curtain covering face
    val hy = feetY - 88f * u - hover
    drawCircle(Color(0xFF0A0614), radius = 15f * u, center = Offset(cx, hy))
    val hair = Path().apply {
        moveTo(cx - 15f * u, hy - 4f * u)
        lineTo(cx + 15f * u, hy - 4f * u)
        lineTo(cx + 20f * u, hy + 46f * u)
        lineTo(cx - 20f * u, hy + 46f * u)
        close()
    }
    drawPath(hair, Color(0xFF0A0614))
    drawCircle(Color(0xFFFF2E63), radius = 3.5f * u, center = Offset(cx + dir * 5f * u, hy + 2f * u))
}

private fun DrawScope.drawPocongRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val wrap = if (f.hitFlashTimer > 0f) Color.White else Color(0xFFEDE8DF)
    val tilt = sin(animTime * 6f) * 6f
    rotate(degrees = tilt, pivot = Offset(cx, feetY)) {
        // Tied white shroud body
        drawRoundRect(Color(0xFFB0A899), Offset(cx - 19f * u, feetY - 84f * u), Size(38f * u, 80f * u), CornerRadius(18f * u, 18f * u))
        drawRoundRect(wrap, Offset(cx - 16f * u, feetY - 81f * u), Size(32f * u, 74f * u), CornerRadius(16f * u, 16f * u))
        // Rope ties (kepala atas, leher, lutut)
        drawLine(Color(0xFF6B5B4A), Offset(cx - 12f * u, feetY - 86f * u), Offset(cx + 12f * u, feetY - 86f * u), strokeWidth = 4f * u)
        drawLine(Color(0xFF6B5B4A), Offset(cx - 16f * u, feetY - 58f * u), Offset(cx + 16f * u, feetY - 58f * u), strokeWidth = 3f * u)
        drawLine(Color(0xFF6B5B4A), Offset(cx - 15f * u, feetY - 22f * u), Offset(cx + 15f * u, feetY - 22f * u), strokeWidth = 3f * u)
        // Top knot ears
        drawOval(wrap, Offset(cx - 10f * u, feetY - 102f * u), Size(20f * u, 18f * u))
        // Dark eerie face window + glowing yellow eyes
        drawCircle(Color(0xFF1A1412), radius = 10f * u, center = Offset(cx + dir * 4f * u, feetY - 68f * u))
        drawCircle(GoldCoin, radius = 3f * u, center = Offset(cx + dir * 7f * u, feetY - 70f * u))
    }
}

private fun DrawScope.drawBossKepsekRig(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float) {
    val dir = f.facing.toFloat()
    val coat = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF18050E)
    val rim = if (f.bossPhase >= 3) RakaFlame else BossCrimson
    val capeWave = sin(animTime * 8f) * 12f * u

    // Flowing demon principal cape
    val cape = Path().apply {
        moveTo(cx - dir * 10f * u, feetY - 76f * u)
        quadraticTo(cx - dir * 48f * u, feetY - 40f * u + capeWave, cx - dir * 56f * u, feetY - 4f * u)
        lineTo(cx + dir * 12f * u, feetY - 4f * u)
        close()
    }
    drawPath(cape, rim.copy(alpha = 0.65f))

    // Tall principal coat body
    drawRoundRect(rim, Offset(cx - 24f * u, feetY - 78f * u), Size(48f * u, 74f * u), CornerRadius(10f, 10f))
    drawRoundRect(coat, Offset(cx - 20f * u, feetY - 74f * u), Size(40f * u, 68f * u), CornerRadius(8f, 8f))
    // Golden tie!
    drawLine(GoldCoin, Offset(cx + dir * 2f * u, feetY - 70f * u), Offset(cx + dir * 4f * u, feetY - 36f * u), strokeWidth = 5f * u)

    // Punching giant demon arm
    val reach = if (f.action == FighterAction.PUNCH || f.action == FighterAction.KICK) dir * 34f * u else dir * 14f * u
    drawLine(rim, Offset(cx, feetY - 62f * u), Offset(cx + reach, feetY - 48f * u), strokeWidth = 14f * u, cap = StrokeCap.Round)
    drawLine(coat, Offset(cx, feetY - 62f * u), Offset(cx + reach, feetY - 48f * u), strokeWidth = 9f * u, cap = StrokeCap.Round)

    // Head + devil horns + fiery eyes
    val head = Offset(cx, feetY - 94f * u)
    drawCircle(rim, radius = 20f * u, center = head)
    drawCircle(coat, radius = 17f * u, center = head)
    // Devil horns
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
