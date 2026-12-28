package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.game.ArenaId
import com.example.game.ArenaItem
import com.example.game.BattleSnapshot
import com.example.game.CanteenDesk
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.ItemType
import com.example.game.SlashEffect
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.SintaCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ArenaCanvas(
    snapshot: BattleSnapshot,
    animTime: Float,
    modifier: Modifier = Modifier
) {
    val arenaDef = GameData.getArena(snapshot.arenaId)
    val shakeX = if (snapshot.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * snapshot.screenShake * 2f else 0f
    val shakeY = if (snapshot.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * snapshot.screenShake * 2f else 0f

    Box(modifier = modifier.fillMaxSize()) {
        // Real sliced anime arena art from the attached asset sheet!
        Image(
            painter = painterResource(id = arenaDef.backdropRes),
            contentDescription = arenaDef.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val groundY = h * 0.79f
            val scaleX = w / 1000f
            val scaleY = h / 460f

            // Atmospheric readability overlay + arena-specific live details
            drawArenaAtmosphere(snapshot.arenaId, w, h, groundY, animTime)

            // Eza's Ultimate BERLUTUT: dark sky, pink rift lightning, giant purple shadow titan!
            if (snapshot.ultimateOverlayTimer > 0f) {
                val intensity = (snapshot.ultimateOverlayTimer / (if (snapshot.ultimateIsEza) 1.35f else 0.85f)).coerceIn(0f, 1f)
                drawUltimateBackdrop(
                    isEza = snapshot.ultimateIsEza,
                    casterColor = if (snapshot.ultimateCasterSlot == 0) snapshot.p1.auraColor else snapshot.p2.auraColor,
                    intensity = intensity,
                    animTime = animTime,
                    w = w,
                    h = h,
                    groundY = groundY
                )
            }

            // Ground stage platform & subtle shadow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.28f),
                        Color(0xFF0A0516).copy(alpha = 0.78f),
                        Color(0xFF05020C).copy(alpha = 0.96f)
                    ),
                    startY = groundY - 6f,
                    endY = h
                ),
                topLeft = Offset(0f, groundY - 6f),
                size = Size(w, h - groundY + 6f)
            )
            // Glowing battle line
            drawLine(
                color = if (snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateIsEza) {
                    EzaMagentaRift.copy(alpha = 0.9f)
                } else {
                    EzaPurpleBright.copy(alpha = 0.55f)
                },
                start = Offset(0f, groundY),
                end = Offset(w, groundY),
                strokeWidth = 3f
            )

            // Apply subtle screen shake for fighters/FX
            val ox = shakeX
            val oy = shakeY

            // Destructible Kantin desks
            for (desk in snapshot.desks) {
                drawDesk(desk, scaleX, groundY, scaleY, ox, oy)
            }

            // Arena items
            for (item in snapshot.items) {
                drawArenaItem(item, scaleX, groundY, scaleY, ox, oy)
            }

            // Fighters (draw idle/target first, attacker on top)
            val p1First = snapshot.p2.action == FighterAction.PUNCH || snapshot.p2.action == FighterAction.KICK || snapshot.p2.action == FighterAction.ULTIMATE
            if (p1First) {
                drawFighter(snapshot.p1, scaleX, groundY, scaleY, animTime, ox, oy, snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateIsEza && snapshot.ultimateCasterSlot == 1)
                drawFighter(snapshot.p2, scaleX, groundY, scaleY, animTime, ox, oy, snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateIsEza && snapshot.ultimateCasterSlot == 0)
            } else {
                drawFighter(snapshot.p2, scaleX, groundY, scaleY, animTime, ox, oy, snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateIsEza && snapshot.ultimateCasterSlot == 0)
                drawFighter(snapshot.p1, scaleX, groundY, scaleY, animTime, ox, oy, snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateIsEza && snapshot.ultimateCasterSlot == 1)
            }

            // Slash & Ultimate wave arcs
            for (slash in snapshot.slashes) {
                drawSlash(slash, scaleX, groundY, scaleY, ox, oy)
            }

            // Particles & wood debris
            for (p in snapshot.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val px = p.x * scaleX + ox
                val py = groundY - p.y * scaleY + oy
                if (p.isDebris) {
                    rotate(degrees = (1f - alpha) * 280f, pivot = Offset(px, py)) {
                        drawRect(
                            color = p.color.copy(alpha = alpha),
                            topLeft = Offset(px - p.size * 1.2f, py - p.size * 0.5f),
                            size = Size(p.size * 2.4f, p.size)
                        )
                    }
                } else {
                    drawCircle(
                        color = p.color.copy(alpha = alpha),
                        radius = p.size * (0.4f + 0.6f * alpha),
                        center = Offset(px, py)
                    )
                }
            }

            // Floating damage / item / combo numbers
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            for (ft in snapshot.floatingTexts) {
                val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                val fx = ft.x * scaleX + ox
                val fy = groundY - ft.y * scaleY + oy
                paint.textSize = (26f * ft.scale * (scaleY.coerceIn(0.75f, 1.45f)))
                paint.style = android.graphics.Paint.Style.STROKE
                paint.strokeWidth = 6f
                paint.color = android.graphics.Color.argb((alpha * 230).toInt(), 10, 4, 24)
                drawContext.canvas.nativeCanvas.drawText(ft.text, fx, fy, paint)

                paint.style = android.graphics.Paint.Style.FILL
                paint.color = android.graphics.Color.argb(
                    (alpha * 255).toInt(),
                    (ft.color.red * 255).toInt(),
                    (ft.color.green * 255).toInt(),
                    (ft.color.blue * 255).toInt()
                )
                drawContext.canvas.nativeCanvas.drawText(ft.text, fx, fy, paint)
            }

            // Low HP pulsing red edge vignette (HP < 25%)
            val p1Low = (snapshot.p1.hp / snapshot.p1.maxHp) < 0.25f && snapshot.p1.hp > 0f
            val p2Low = (snapshot.p2.hp / snapshot.p2.maxHp) < 0.25f && snapshot.p2.hp > 0f
            if (p1Low || p2Low) {
                val pulse = 0.22f + 0.16f * sin(animTime * 8f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, HpRed.copy(alpha = pulse)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.65f
                    ),
                    size = Size(w, h)
                )
            }
        }
    }
}

private fun DrawScope.drawArenaAtmosphere(
    arenaId: ArenaId,
    w: Float,
    h: Float,
    groundY: Float,
    animTime: Float
) {
    // Soft dark scrim so glowing stickman spirits pop cleanly against any bright school scene
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0A0518).copy(alpha = 0.28f),
                Color(0xFF0B0619).copy(alpha = 0.18f),
                Color(0xFF080412).copy(alpha = 0.52f)
            )
        ),
        size = Size(w, h)
    )

    when (arenaId) {
        ArenaId.SEKOLAH -> {
            // Waving Merah-Putih flag accent beside flagpole
            val poleX = w * 0.52f
            val poleTop = h * 0.10f
            drawLine(Color(0xFFEAEAEA), Offset(poleX, groundY), Offset(poleX, poleTop), strokeWidth = 4f)
            val wave = sin(animTime * 5f) * 6f
            val flagW = 46f
            val flagH = 26f
            val redPath = Path().apply {
                moveTo(poleX + 2f, poleTop + 4f)
                quadraticTo(poleX + flagW * 0.5f, poleTop + 4f + wave, poleX + flagW, poleTop + 6f - wave * 0.5f)
                lineTo(poleX + flagW, poleTop + flagH * 0.5f + 4f - wave * 0.5f)
                quadraticTo(poleX + flagW * 0.5f, poleTop + flagH * 0.5f + 4f + wave, poleX + 2f, poleTop + flagH * 0.5f + 4f)
                close()
            }
            val whitePath = Path().apply {
                moveTo(poleX + 2f, poleTop + flagH * 0.5f + 4f)
                quadraticTo(poleX + flagW * 0.5f, poleTop + flagH * 0.5f + 4f + wave, poleX + flagW, poleTop + flagH * 0.5f + 4f - wave * 0.5f)
                lineTo(poleX + flagW, poleTop + flagH + 4f - wave * 0.5f)
                quadraticTo(poleX + flagW * 0.5f, poleTop + flagH + 4f + wave, poleX + 2f, poleTop + flagH + 4f)
                close()
            }
            drawPath(redPath, Color(0xFFE62129))
            drawPath(whitePath, Color.White)
        }
        ArenaId.ATAP -> {
            // Subtle sunset dust motes
            for (i in 0..8) {
                val mx = ((i * 137f + animTime * 18f) % w)
                val my = (h * 0.2f + sin(animTime + i) * 35f + i * 22f).coerceAtMost(groundY - 20f)
                drawCircle(GoldCoin.copy(alpha = 0.25f), radius = 3f, center = Offset(mx, my))
            }
        }
        ArenaId.KOTA -> {
            // Neon cyan/magenta skyline glow beams
            drawLine(
                color = EzaMagentaRift.copy(alpha = 0.16f),
                start = Offset(w * 0.18f, groundY),
                end = Offset(w * 0.34f, 0f),
                strokeWidth = 65f
            )
            drawLine(
                color = SintaCyan.copy(alpha = 0.14f),
                start = Offset(w * 0.82f, groundY),
                end = Offset(w * 0.68f, 0f),
                strokeWidth = 65f
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawUltimateBackdrop(
    isEza: Boolean,
    casterColor: Color,
    intensity: Float,
    animTime: Float,
    w: Float,
    h: Float,
    groundY: Float
) {
    // Screen goes dramatic dark
    drawRect(
        color = Color(0xFF070212).copy(alpha = (0.78f * intensity).coerceIn(0f, 0.82f)),
        size = Size(w, h)
    )

    if (isEza) {
        // Pink & purple sky rift!
        val riftPath = Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(w * 0.44f + sin(animTime * 20f) * 6f, h * 0.22f)
            lineTo(w * 0.55f, h * 0.38f)
            lineTo(w * 0.42f, h * 0.56f)
            lineTo(w * 0.51f, groundY)
        }
        drawPath(riftPath, EzaMagentaRift.copy(alpha = 0.45f * intensity), style = Stroke(width = 36f * intensity))
        drawPath(riftPath, Color.White.copy(alpha = 0.88f * intensity), style = Stroke(width = 7f * intensity))

        // Giant looming purple shadow spirit titan silhouette behind the fighters
        val cx = w * 0.5f
        val cy = h * 0.44f
        val titanR = h * 0.26f
        // Aura flare
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(EzaPurple.copy(alpha = 0.55f * intensity), Color.Transparent),
                center = Offset(cx, cy),
                radius = titanR * 2.1f
            ),
            radius = titanR * 2.1f,
            center = Offset(cx, cy)
        )
        // Titan head & shoulders
        drawOval(
            color = Color(0xFF0E0322).copy(alpha = 0.92f * intensity),
            topLeft = Offset(cx - titanR * 1.3f, cy - titanR * 0.05f),
            size = Size(titanR * 2.6f, titanR * 1.8f)
        )
        drawCircle(
            color = Color(0xFF0E0322).copy(alpha = 0.95f * intensity),
            radius = titanR * 0.62f,
            center = Offset(cx, cy - titanR * 0.2f)
        )
        // Glowing menacing purple eyes
        val eyeY = cy - titanR * 0.22f
        val eyeOffset = titanR * 0.25f
        val leftEye = Path().apply {
            moveTo(cx - eyeOffset - 22f, eyeY - 12f)
            lineTo(cx - eyeOffset + 18f, eyeY + 2f)
            lineTo(cx - eyeOffset - 10f, eyeY + 10f)
            close()
        }
        val rightEye = Path().apply {
            moveTo(cx + eyeOffset + 22f, eyeY - 12f)
            lineTo(cx + eyeOffset - 18f, eyeY + 2f)
            lineTo(cx + eyeOffset + 10f, eyeY + 10f)
            close()
        }
        drawPath(leftEye, EzaMagentaRift.copy(alpha = intensity))
        drawPath(rightEye, EzaMagentaRift.copy(alpha = intensity))
    } else {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(casterColor.copy(alpha = 0.45f * intensity), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.55f
            ),
            size = Size(w, h)
        )
    }
}

private fun DrawScope.drawDesk(
    desk: CanteenDesk,
    scaleX: Float,
    groundY: Float,
    scaleY: Float,
    ox: Float,
    oy: Float
) {
    if (desk.broken) return
    val cx = desk.x * scaleX + ox
    val baseY = groundY + oy
    val deskW = 64f * scaleX
    val deskH = 30f * scaleY
    val wood = if (desk.hp == 2) Color(0xFFB37942) else Color(0xFF7D4F25)
    val darkWood = Color(0xFF5A3718)
    // Legs
    drawLine(darkWood, Offset(cx - deskW * 0.4f, baseY), Offset(cx - deskW * 0.4f, baseY - deskH), strokeWidth = 4f)
    drawLine(darkWood, Offset(cx + deskW * 0.4f, baseY), Offset(cx + deskW * 0.4f, baseY - deskH), strokeWidth = 4f)
    // Tabletop
    drawRoundRect(
        color = wood,
        topLeft = Offset(cx - deskW * 0.5f, baseY - deskH - 7f),
        size = Size(deskW, 9f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Crack line if damaged
    if (desk.hp == 1) {
        drawLine(Color.Black, Offset(cx - 8f, baseY - deskH - 7f), Offset(cx + 6f, baseY - deskH + 2f), strokeWidth = 2.5f)
    }
    // Small stool beside desk
    drawRoundRect(
        color = darkWood,
        topLeft = Offset(cx - deskW * 0.22f, baseY - deskH * 0.55f),
        size = Size(deskW * 0.44f, 6f),
        cornerRadius = CornerRadius(2f, 2f)
    )
}

private fun DrawScope.drawArenaItem(
    item: ArenaItem,
    scaleX: Float,
    groundY: Float,
    scaleY: Float,
    ox: Float,
    oy: Float
) {
    val bob = if (item.isProjectile) 0f else sin(item.bobPhase) * 6f
    val cx = item.x * scaleX + ox
    val cy = groundY - (item.y + 24f) * scaleY + bob + oy
    val c = Color(item.type.colorHex)

    // Glow halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, cy),
            radius = 30f
        ),
        radius = 30f,
        center = Offset(cx, cy)
    )

    when (item.type) {
        ItemType.NASI_KANTIN -> {
            // Rice bowl!
            drawArc(Color(0xFFE0E0E0), 0f, 180f, true, Offset(cx - 14f, cy - 6f), Size(28f, 20f))
            drawCircle(Color.White, radius = 9f, center = Offset(cx - 4f, cy + 1f))
            drawCircle(Color.White, radius = 9f, center = Offset(cx + 4f, cy + 1f))
            drawCircle(Color(0xFFFFC93C), radius = 4f, center = Offset(cx, cy - 2f))
        }
        ItemType.BOLA_TES_ROH -> {
            // Glowing spirit orb
            drawCircle(SintaCyan, radius = 14f, center = Offset(cx, cy))
            drawCircle(Color.White, radius = 7f, center = Offset(cx - 3f, cy - 3f))
            drawCircle(SintaCyan.copy(alpha = 0.9f), radius = 19f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
        }
        ItemType.SEPATU_LARI -> {
            // Running sneaker icon
            val path = Path().apply {
                moveTo(cx - 14f, cy + 8f)
                lineTo(cx + 15f, cy + 8f)
                lineTo(cx + 12f, cy - 2f)
                lineTo(cx + 2f, cy - 4f)
                lineTo(cx - 4f, cy - 11f)
                lineTo(cx - 14f, cy - 6f)
                close()
            }
            drawPath(path, GoldCoin)
            drawPath(path, Color.Black, style = Stroke(width = 2f))
            drawLine(Color.White, Offset(cx - 12f, cy + 6f), Offset(cx + 13f, cy + 6f), strokeWidth = 2.5f)
        }
        ItemType.BUKU_TEBAL -> {
            // Heavy textbook (rotates when thrown!)
            rotate(degrees = if (item.isProjectile) item.bobPhase * 120f else -10f, pivot = Offset(cx, cy)) {
                drawRoundRect(Color(0xFFD94A27), Offset(cx - 12f, cy - 14f), Size(24f, 28f), CornerRadius(3f, 3f))
                drawRect(Color(0xFFFFF4DC), Offset(cx - 8f, cy - 12f), Size(18f, 24f))
                drawRect(Color(0xFFB33214), Offset(cx - 12f, cy - 14f), Size(7f, 28f))
            }
        }
    }
}

private fun DrawScope.drawFighter(
    f: FighterState,
    scaleX: Float,
    groundY: Float,
    scaleY: Float,
    animTime: Float,
    ox: Float,
    oy: Float,
    forcedKneelByEza: Boolean
) {
    val dir = f.facing.toFloat()
    val isBoss = f.characterId == CharacterId.MONSTER_BENCANA
    val bodyScale = if (isBoss) 1.25f else 1.0f

    // Draw dash ghost afterimages
    for ((idx, pos) in f.ghostPositions.withIndex()) {
        val alpha = 0.28f * (1f - idx / 6f)
        drawCircle(
            color = f.auraColor.copy(alpha = alpha),
            radius = 22f * bodyScale,
            center = Offset(pos.first * scaleX + ox, groundY - (pos.second + 55f) * scaleY + oy)
        )
    }

    val cx = f.x * scaleX + ox
    val feetY = groundY - f.y * scaleY + oy
    val unit = 1.05f * scaleY.coerceIn(0.68f, 1.38f) * bodyScale

    // Ground contact shadow
    val shadowScale = (1f - (f.y / 280f)).coerceIn(0.35f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.45f * shadowScale),
        topLeft = Offset(cx - 28f * unit * shadowScale, groundY - 6f + oy),
        size = Size(56f * unit * shadowScale, 12f)
    )

    // Animated Spirit Aura flames around fighter!
    val auraPulse = 1f + sin(animTime * 9f + f.slot * 2f) * 0.1f
    val auraCenterY = feetY - 52f * unit
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(f.auraColor.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, auraCenterY),
            radius = 66f * unit * auraPulse
        ),
        radius = 66f * unit * auraPulse,
        center = Offset(cx, auraCenterY)
    )
    // Flame tongues rising up behind stickman
    for (i in -2..2) {
        val flicker = sin(animTime * 14f + i * 1.7f + f.slot) * 10f * unit
        val fx = cx + i * 11f * unit
        val flamePath = Path().apply {
            moveTo(fx - 8f * unit, feetY - 12f * unit)
            quadraticTo(fx - dir * 8f * unit, feetY - 62f * unit + flicker, fx + flicker * 0.4f, feetY - 98f * unit + flicker)
            quadraticTo(fx + dir * 10f * unit, feetY - 58f * unit, fx + 8f * unit, feetY - 12f * unit)
            close()
        }
        drawPath(flamePath, f.auraColor.copy(alpha = 0.38f))
    }

    // Speed boost golden aura ring
    if (f.speedBoostTimer > 0f) {
        drawCircle(
            color = GoldCoin.copy(alpha = 0.65f),
            radius = 48f * unit * auraPulse,
            center = Offset(cx, auraCenterY),
            style = Stroke(width = 3f)
        )
    }

    // Articulated Stickman Pose calculation
    val crouchDrop = if (f.isCrouching || f.isKneeling || forcedKneelByEza) 24f * unit else 0f
    val fallen = f.action == FighterAction.FALL
    val stride = if (f.action == FighterAction.WALK) sin(f.walkPhase) * 18f * unit else 0f
    val breath = sin(animTime * 4f + f.slot) * 2.5f * unit

    val hipY = if (fallen) feetY - 10f * unit else feetY - 40f * unit + crouchDrop + breath * 0.4f
    val shoulderY = if (fallen) feetY - 14f * unit else hipY - 32f * unit
    val hip = Offset(cx, hipY)
    val shoulder = Offset(
        if (fallen) cx - dir * 32f * unit else cx + (if (f.action == FighterAction.PUNCH || f.action == FighterAction.KICK) dir * 7f * unit else 0f),
        shoulderY
    )
    val head = Offset(
        if (fallen) cx - dir * 50f * unit else shoulder.x + (if (f.isKneeling || forcedKneelByEza) dir * 6f * unit else 0f),
        if (fallen) feetY - 18f * unit else shoulder.y - 22f * unit
    )

    val outlineColor = if (f.hitFlashTimer > 0f) Color.White else f.auraColor
    val bodyColor = if (f.hitFlashTimer > 0f) Color.White else Color(0xFF0A0614)

    // Flowing scarf behind shoulders!
    val scarfWave = sin(animTime * 11f + f.slot) * 9f * unit
    val scarfPath = Path().apply {
        moveTo(shoulder.x, shoulder.y + 3f * unit)
        quadraticTo(
            shoulder.x - dir * 24f * unit,
            shoulder.y + 8f * unit + scarfWave,
            shoulder.x - dir * 48f * unit,
            shoulder.y + 22f * unit - scarfWave * 0.6f
        )
    }
    drawPath(scarfPath, f.scarfColor, style = Stroke(width = 9f * unit, cap = StrokeCap.Round))

    // Legs
    val leftFoot: Offset
    val rightFoot: Offset
    when {
        fallen -> {
            leftFoot = Offset(cx + dir * 34f * unit, feetY - 4f * unit)
            rightFoot = Offset(cx + dir * 22f * unit, feetY - 12f * unit)
        }
        f.isKneeling || forcedKneelByEza -> {
            leftFoot = Offset(cx - dir * 18f * unit, feetY)
            rightFoot = Offset(cx + dir * 18f * unit, feetY)
        }
        f.action == FighterAction.KICK -> {
            leftFoot = Offset(cx - dir * 14f * unit, feetY)
            rightFoot = Offset(cx + dir * 52f * unit, hipY - 4f * unit)
        }
        f.action == FighterAction.JUMP -> {
            leftFoot = Offset(cx - dir * 14f * unit, feetY - 8f * unit)
            rightFoot = Offset(cx + dir * 18f * unit, feetY - 16f * unit)
        }
        else -> {
            leftFoot = Offset(cx - 14f * unit - stride, feetY)
            rightFoot = Offset(cx + 14f * unit + stride, feetY)
        }
    }

    // Arms
    val backHand: Offset
    val frontHand: Offset
    when {
        fallen -> {
            backHand = Offset(shoulder.x - dir * 14f * unit, feetY - 4f * unit)
            frontHand = Offset(shoulder.x + dir * 10f * unit, feetY - 6f * unit)
        }
        f.action == FighterAction.PUNCH -> {
            backHand = Offset(shoulder.x - dir * 16f * unit, shoulder.y + 16f * unit)
            frontHand = Offset(shoulder.x + dir * 50f * unit, shoulder.y + 2f * unit)
        }
        f.action == FighterAction.BLOCK -> {
            backHand = Offset(shoulder.x + dir * 22f * unit, shoulder.y - 4f * unit)
            frontHand = Offset(shoulder.x + dir * 26f * unit, shoulder.y + 12f * unit)
        }
        f.action == FighterAction.ULTIMATE -> {
            backHand = Offset(shoulder.x - dir * 28f * unit, shoulder.y - 26f * unit)
            frontHand = Offset(shoulder.x + dir * 28f * unit, shoulder.y - 26f * unit)
        }
        f.isKneeling || forcedKneelByEza -> {
            backHand = Offset(shoulder.x + dir * 8f * unit, feetY - 16f * unit)
            frontHand = Offset(shoulder.x + dir * 18f * unit, feetY - 10f * unit)
        }
        else -> {
            backHand = Offset(shoulder.x - dir * 18f * unit + stride * 0.5f, shoulder.y + 24f * unit)
            frontHand = Offset(shoulder.x + dir * 20f * unit - stride * 0.5f, shoulder.y + 18f * unit)
        }
    }

    // Helper draws outer spirit glow stroke + solid dark shadow stick body
    fun drawLimb(a: Offset, b: Offset, thickness: Float) {
        drawLine(outlineColor, a, b, strokeWidth = (thickness + 5f) * unit, cap = StrokeCap.Round)
        drawLine(bodyColor, a, b, strokeWidth = thickness * unit, cap = StrokeCap.Round)
    }

    // Legs & torso & arms
    drawLimb(hip, leftFoot, 9f)
    drawLimb(hip, rightFoot, 9f)
    drawLimb(shoulder, hip, 12f)
    drawLimb(shoulder, backHand, 7.5f)
    drawLimb(shoulder, frontHand, 8f)

    // Boss horns / wings for Monster Bencana
    if (isBoss) {
        val wingL = Path().apply {
            moveTo(shoulder.x, shoulder.y)
            lineTo(shoulder.x - dir * 56f * unit, shoulder.y - 34f * unit)
            lineTo(shoulder.x - dir * 32f * unit, shoulder.y + 16f * unit)
            close()
        }
        drawPath(wingL, outlineColor.copy(alpha = 0.65f))
    }

    // Head with crisp aura rim
    val headR = 19f * unit
    drawCircle(outlineColor, radius = headR + 2.8f * unit, center = head)
    drawCircle(bodyColor, radius = headR, center = head)

    if (isBoss) {
        // Demon horns
        drawLine(outlineColor, head + Offset(-9f * unit, -12f * unit), head + Offset(-18f * unit, -30f * unit), strokeWidth = 5f * unit, cap = StrokeCap.Round)
        drawLine(outlineColor, head + Offset(9f * unit, -12f * unit), head + Offset(18f * unit, -30f * unit), strokeWidth = 5f * unit, cap = StrokeCap.Round)
    }

    // Menacing glowing anime eyes facing opponent
    val ex = head.x + dir * 6f * unit
    val ey = head.y - 1f * unit
    val eyePath = Path().apply {
        moveTo(ex - dir * 2f * unit, ey - 5f * unit)
        lineTo(ex + dir * 9f * unit, ey + 1f * unit)
        lineTo(ex - dir * 1f * unit, ey + 4f * unit)
        close()
    }
    drawPath(eyePath, f.eyeColor)

    // Shield bubble when blocking (extra bright for Sinta!)
    if (f.isBlocking) {
        val shieldColor = if (f.characterId == CharacterId.SINTA) SintaCyan else f.auraColor
        drawArc(
            color = shieldColor.copy(alpha = 0.78f),
            startAngle = if (f.facing == 1) -75f else 105f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - 42f * unit, feetY - 98f * unit),
            size = Size(84f * unit, 92f * unit),
            style = Stroke(width = 7f * unit, cap = StrokeCap.Round)
        )
    }

    // Stun spinning ring above head (for Eza BERLUTUT!)
    if (f.stunTimer > 0f) {
        val stunY = head.y - 30f * unit
        for (i in 0..2) {
            val angle = animTime * 7f + i * (2f * PI.toFloat() / 3f)
            drawCircle(
                color = EzaMagentaRift,
                radius = 5.5f * unit,
                center = Offset(head.x + cos(angle) * 20f * unit, stunY + sin(angle) * 7f * unit)
            )
        }
    }
}

private fun DrawScope.drawSlash(
    slash: SlashEffect,
    scaleX: Float,
    groundY: Float,
    scaleY: Float,
    ox: Float,
    oy: Float
) {
    val t = 1f - (slash.life / slash.maxLife).coerceIn(0f, 1f)
    val alpha = (slash.life / slash.maxLife).coerceIn(0f, 1f)
    val cx = slash.x * scaleX + ox
    val cy = groundY - slash.y * scaleY + oy
    val radius = when {
        slash.isUltimate -> (135f + t * 90f) * scaleY
        slash.isKick -> (68f + t * 28f) * scaleY
        else -> (48f + t * 20f) * scaleY
    }
    drawArc(
        color = slash.color.copy(alpha = alpha * 0.9f),
        startAngle = if (slash.facing == 1) -70f else 110f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx - radius, cy - radius * 0.72f),
        size = Size(radius * 2f, radius * 1.44f),
        style = Stroke(
            width = (if (slash.isUltimate) 22f else if (slash.isKick) 14f else 10f) * alpha,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
    drawArc(
        color = Color.White.copy(alpha = alpha * 0.85f),
        startAngle = if (slash.facing == 1) -55f else 125f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(cx - radius * 0.9f, cy - radius * 0.65f),
        size = Size(radius * 1.8f, radius * 1.3f),
        style = Stroke(width = (if (slash.isUltimate) 8f else 4f) * alpha, cap = StrokeCap.Round)
    )
}
