package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.MonsterCatalog
import com.example.game.MonsterDef
import com.example.game.MonsterTier
import kotlin.math.cos
import kotlin.math.sin

/**
 * BAGIAN 2: Procedural Canvas renderer for all 50 monsters + status overlays
 * (Bimo brown shield, Nadia freeze ice block, Kian armor aura, Sakura green regen glow).
 */
@Composable
fun MonsterBadge(
    monster: MonsterDef,
    discovered: Boolean,
    modifier: Modifier = Modifier
) {
    val tierCol = Color(monster.tier.colorHex)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (!discovered) Brush.verticalGradient(listOf(Color(0xFF0A0614), Color(0xFF05020A)))
                else Brush.radialGradient(listOf(monster.glowColor.copy(alpha = 0.45f), Color(0xFF0B051A)))
            )
            .border(1.5.dp, if (!discovered) Color.DarkGray else tierCol, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = (size.minDimension / 68f)
            drawMonsterShape(
                shape = monster.shape,
                cx = size.width * 0.5f,
                groundY = size.height * 0.80f,
                u = u,
                facing = 1,
                primary = if (!discovered) Color(0xFF07040D) else monster.primaryColor,
                glow = if (!discovered) Color(0xFF1F1630) else monster.glowColor,
                animTime = 0f,
                isSilhouette = !discovered,
                isFlash = false
            )
        }
        if (!discovered) {
            Text(
                text = "?",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

fun DrawScope.drawMonsterFighter(
    f: FighterState,
    scaleX: Float,
    groundY: Float,
    scaleY: Float,
    animTime: Float,
    shakeX: Float,
    shakeY: Float
) {
    if (f.isDead) return
    val m = MonsterCatalog.getById(f.monsterId) ?: return
    val cx = f.x * scaleX + shakeX
    val baseFootY = groundY - f.y * scaleY + shakeY
    val u = (scaleY * 1.15f) * when (m.tier) {
        MonsterTier.BOS -> 1.48f
        MonsterTier.ELITE -> 1.24f
        MonsterTier.KUAT -> 1.12f
        MonsterTier.SEDANG -> 1.0f
        MonsterTier.LEMAH -> 0.88f
    }

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(cx - 28f * u, groundY - 6f + shakeY),
        size = Size(56f * u, 14f)
    )

    // Tier aura
    val pulse = 0.85f + 0.15f * sin(animTime * 4f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(m.glowColor.copy(alpha = 0.36f * pulse), Color.Transparent),
            center = Offset(cx, baseFootY - 40f * u),
            radius = 52f * u
        ),
        radius = 52f * u,
        center = Offset(cx, baseFootY - 40f * u)
    )

    val lunge = when (f.action) {
        FighterAction.PUNCH, FighterAction.KICK, FighterAction.SKILL, FighterAction.ULTIMATE -> f.facing * 12f * u
        else -> 0f
    }
    val bob = if (f.action == FighterAction.WALK) sin(animTime * 11f) * 4f * u else sin(animTime * 3.5f) * 2.5f * u

    drawMonsterShape(
        shape = m.shape,
        cx = cx + lunge,
        groundY = baseFootY - bob,
        u = u,
        facing = f.facing,
        primary = m.primaryColor,
        glow = m.glowColor,
        animTime = animTime,
        isSilhouette = false,
        isFlash = f.hitFlashTimer > 0f
    )

    drawFighterStatusOverlays(f, cx, baseFootY, scaleY)
}

fun DrawScope.drawFighterStatusOverlays(
    f: FighterState,
    cx: Float,
    footY: Float,
    scaleY: Float
) {
    val u = scaleY.coerceIn(0.7f, 1.4f)
    // Sakura green regen aura
    if (f.regenTimer > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF4ADE80).copy(alpha = 0.32f), Color.Transparent),
                center = Offset(cx, footY - 48f * u),
                radius = 52f * u
            ),
            radius = 52f * u,
            center = Offset(cx, footY - 48f * u)
        )
    }
    // Kian super armor golden shield aura (-50% dmg!)
    if (f.armorTimer > 0f) {
        drawCircle(
            color = Color(0xFFFFC93C).copy(alpha = 0.72f),
            radius = 48f * u,
            center = Offset(cx, footY - 50f * u),
            style = Stroke(width = 4.5f * u)
        )
    }
    // Bimo 200 HP brown shield ring + mini shield bar
    if (f.bimoShieldHp > 0f) {
        drawCircle(
            color = Color(0xFFB45309).copy(alpha = 0.75f),
            radius = 46f * u,
            center = Offset(cx, footY - 48f * u),
            style = Stroke(width = 4f * u)
        )
        val frac = (f.bimoShieldHp / f.bimoShieldMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        drawRect(Color.Black.copy(alpha = 0.65f), Offset(cx - 28f * u, footY - 118f * u), Size(56f * u, 7f * u))
        drawRect(Color(0xFFD97706), Offset(cx - 28f * u, footY - 118f * u), Size(56f * u * frac, 7f * u))
    }
    // Nadia Beku Total crystal block!
    if (f.freezeTimer > 0f) {
        val icePath = Path().apply {
            moveTo(cx - 28f * u, footY)
            lineTo(cx - 34f * u, footY - 58f * u)
            lineTo(cx - 12f * u, footY - 102f * u)
            lineTo(cx + 22f * u, footY - 96f * u)
            lineTo(cx + 34f * u, footY - 46f * u)
            lineTo(cx + 28f * u, footY)
            close()
        }
        drawPath(icePath, Color(0xFF7DD3FC).copy(alpha = 0.48f))
        drawPath(icePath, Color(0xFFE0F7FF).copy(alpha = 0.90f), style = Stroke(width = 2.6f * u))
    }
    // Bimo Root vines around feet
    if (f.rootTimer > 0f) {
        drawLine(Color(0xFF15803D), Offset(cx - 26f * u, footY - 2f), Offset(cx + 26f * u, footY - 14f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
        drawLine(Color(0xFF22C55E), Offset(cx + 24f * u, footY - 2f), Offset(cx - 24f * u, footY - 16f * u), strokeWidth = 4f * u, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawMonsterShape(
    shape: String,
    cx: Float,
    groundY: Float,
    u: Float,
    facing: Int,
    primary: Color,
    glow: Color,
    animTime: Float,
    isSilhouette: Boolean,
    isFlash: Boolean
) {
    val body = if (isFlash) Color.White else primary
    val rim = if (isFlash) Color.White else glow
    val dir = facing.toFloat()

    when (shape) {
        "SLIME" -> {
            val p = Path().apply {
                moveTo(cx - 26f * u, groundY)
                quadraticTo(cx - 30f * u, groundY - 44f * u, cx, groundY - 46f * u)
                quadraticTo(cx + 30f * u, groundY - 44f * u, cx + 26f * u, groundY)
                close()
            }
            drawPath(p, body)
            drawPath(p, rim, style = Stroke(width = 2.2f * u))
            if (!isSilhouette) {
                drawCircle(rim, 4f * u, Offset(cx + dir * 7f * u, groundY - 24f * u))
                drawCircle(rim, 3.2f * u, Offset(cx - dir * 5f * u, groundY - 22f * u))
            }
        }
        "BAT" -> {
            val flap = sin(animTime * 14f) * 14f * u
            val y = groundY - 44f * u
            val wings = Path().apply {
                moveTo(cx, y)
                lineTo(cx - 36f * u, y - 16f * u + flap)
                lineTo(cx - 22f * u, y + 10f * u)
                lineTo(cx, y + 6f * u)
                lineTo(cx + 22f * u, y + 10f * u)
                lineTo(cx + 36f * u, y - 16f * u + flap)
                close()
            }
            drawPath(wings, body)
            drawPath(wings, rim, style = Stroke(width = 2f * u, join = StrokeJoin.Round))
            drawCircle(body, 12f * u, Offset(cx, y))
            if (!isSilhouette) drawCircle(rim, 2.8f * u, Offset(cx + dir * 5f * u, y - 2f * u))
        }
        "SPIDER" -> {
            val y = groundY - 26f * u
            for (i in -2..2) {
                if (i == 0) continue
                val sx = i.toFloat() * 14f * u
                drawLine(rim, Offset(cx, y), Offset(cx + sx, groundY - 2f), strokeWidth = 3f * u, cap = StrokeCap.Round)
            }
            drawOval(body, Offset(cx - 20f * u, y - 14f * u), Size(40f * u, 28f * u))
            drawOval(rim, Offset(cx - 20f * u, y - 14f * u), Size(40f * u, 28f * u), style = Stroke(width = 2f * u))
            if (!isSilhouette) {
                drawCircle(rim, 2.8f * u, Offset(cx + dir * 8f * u, y - 4f * u))
                drawCircle(rim, 2.4f * u, Offset(cx + dir * 13f * u, y - 1f * u))
            }
        }
        "DRAGON" -> {
            val y = groundY - 46f * u
            // Wings
            val w = Path().apply {
                moveTo(cx - dir * 6f * u, y)
                lineTo(cx - dir * 38f * u, y - 28f * u)
                lineTo(cx - dir * 24f * u, y + 6f * u)
                close()
            }
            drawPath(w, body)
            drawPath(w, rim, style = Stroke(width = 2.2f * u))
            // Body + snout
            drawOval(body, Offset(cx - 20f * u, y - 18f * u), Size(40f * u, 44f * u))
            drawPath(Path().apply {
                moveTo(cx, y - 28f * u)
                lineTo(cx + dir * 28f * u, y - 18f * u)
                lineTo(cx + dir * 6f * u, y - 8f * u)
                close()
            }, body)
            drawOval(rim, Offset(cx - 20f * u, y - 18f * u), Size(40f * u, 44f * u), style = Stroke(width = 2f * u))
            if (!isSilhouette) drawCircle(Color(0xFFFFEA00), 3.4f * u, Offset(cx + dir * 10f * u, y - 20f * u))
        }
        "GOLEM", "BEAR", "TREE" -> {
            // Wide towering heavy silhouette
            drawRoundRect(body, Offset(cx - 28f * u, groundY - 76f * u), Size(56f * u, 54f * u))
            drawRoundRect(rim, Offset(cx - 28f * u, groundY - 76f * u), Size(56f * u, 54f * u), style = Stroke(width = 2.5f * u))
            drawRect(body, Offset(cx - 22f * u, groundY - 24f * u), Size(16f * u, 24f * u))
            drawRect(body, Offset(cx + 6f * u, groundY - 24f * u), Size(16f * u, 24f * u))
            drawCircle(body, 14f * u, Offset(cx, groundY - 84f * u))
            drawCircle(rim, 14f * u, Offset(cx, groundY - 84f * u), style = Stroke(width = 2f * u))
            if (!isSilhouette) drawCircle(rim, 3.2f * u, Offset(cx + dir * 5f * u, groundY - 84f * u))
        }
        "GHOST", "WITCH" -> {
            val robe = Path().apply {
                moveTo(cx - 18f * u, groundY - 74f * u)
                lineTo(cx + 18f * u, groundY - 74f * u)
                lineTo(cx + 26f * u, groundY - 8f * u)
                lineTo(cx + 8f * u, groundY)
                lineTo(cx - 8f * u, groundY - 12f * u)
                lineTo(cx - 24f * u, groundY - 4f * u)
                close()
            }
            drawPath(robe, body)
            drawPath(robe, rim, style = Stroke(width = 2f * u))
            drawCircle(body, 13f * u, Offset(cx, groundY - 82f * u))
            if (shape == "WITCH") {
                val hat = Path().apply {
                    moveTo(cx - 20f * u, groundY - 90f * u)
                    lineTo(cx, groundY - 118f * u)
                    lineTo(cx + 20f * u, groundY - 90f * u)
                    close()
                }
                drawPath(hat, body)
                drawPath(hat, rim, style = Stroke(width = 2f * u))
            }
            if (!isSilhouette) drawCircle(rim, 3f * u, Offset(cx + dir * 4f * u, groundY - 82f * u))
        }
        "DEMON", "BOSS", "SHADOW_EZA" -> {
            // Horned terrifying boss silhouette!
            val cape = Path().apply {
                moveTo(cx - 24f * u, groundY - 82f * u)
                lineTo(cx + 24f * u, groundY - 82f * u)
                lineTo(cx + 32f * u, groundY)
                lineTo(cx - 32f * u, groundY)
                close()
            }
            drawPath(cape, body)
            drawPath(cape, rim, style = Stroke(width = 2.6f * u))
            drawCircle(body, 16f * u, Offset(cx, groundY - 92f * u))
            // Twin horns
            drawLine(rim, Offset(cx - 10f * u, groundY - 102f * u), Offset(cx - 24f * u, groundY - 124f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
            drawLine(rim, Offset(cx + 10f * u, groundY - 102f * u), Offset(cx + 24f * u, groundY - 124f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
            if (!isSilhouette) {
                drawCircle(rim, 3.8f * u, Offset(cx - 5f * u, groundY - 92f * u))
                drawCircle(rim, 3.8f * u, Offset(cx + 5f * u, groundY - 92f * u))
            }
        }
        else -> {
            // Agile humanoid/beast fighter silhouette (WOLF, KNIGHT, SKULL, CAT, TIGER, SNAKE, etc.)
            drawRoundRect(body, Offset(cx - 16f * u, groundY - 62f * u), Size(32f * u, 40f * u))
            drawRoundRect(rim, Offset(cx - 16f * u, groundY - 62f * u), Size(32f * u, 40f * u), style = Stroke(width = 2.2f * u))
            drawLine(body, Offset(cx - 10f * u, groundY - 22f * u), Offset(cx - 14f * u, groundY), strokeWidth = 7f * u, cap = StrokeCap.Round)
            drawLine(body, Offset(cx + 10f * u, groundY - 22f * u), Offset(cx + 14f * u, groundY), strokeWidth = 7f * u, cap = StrokeCap.Round)
            drawCircle(body, 14f * u, Offset(cx, groundY - 76f * u))
            drawCircle(rim, 14f * u, Offset(cx, groundY - 76f * u), style = Stroke(width = 2.2f * u))
            // Pointed ears/crest
            val ang = if (dir > 0) -0.5f else 3.64f
            drawLine(rim, Offset(cx, groundY - 88f * u), Offset(cx + cos(ang) * 16f * u, groundY - 102f * u), strokeWidth = 3.5f * u, cap = StrokeCap.Round)
            if (!isSilhouette) {
                drawCircle(rim, 3f * u, Offset(cx + dir * 5f * u, groundY - 76f * u))
            }
        }
    }
}
