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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.game.ArenaId
import com.example.game.ArenaItem
import com.example.game.BattleSnapshot
import com.example.game.CanteenDesk
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.GameData
import com.example.game.GroundCrack
import com.example.game.ItemType
import com.example.game.LightningBolt
import com.example.game.SlashEffect
import com.example.ui.theme.BimoGreen
import com.example.ui.theme.DewiYellow
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.RakaFlame
import com.example.ui.theme.SintaBlue
import com.example.ui.theme.SintaCyan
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
    val focusShift = (500f - snapshot.cameraFocusX) * (snapshot.cameraZoom - 1f) * 0.45f

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = snapshot.cameraZoom
                scaleY = snapshot.cameraZoom
                translationX = focusShift
            }
    ) {
        Image(
            painter = painterResource(id = arenaDef.backdropRes),
            contentDescription = arenaDef.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val groundY = h * 0.80f
            val scaleX = w / 1000f
            val scaleY = h / 460f

            drawArenaAtmosphere(snapshot.arenaId, w, h, groundY, animTime)

            // Ground stage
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
            drawLine(
                color = if (snapshot.ultimateOverlayTimer > 0f) EzaMagentaRift else EzaPurpleBright.copy(alpha = 0.55f),
                start = Offset(0f, groundY),
                end = Offset(w, groundY),
                strokeWidth = 3f
            )

            // Ultimate darken + unique cinematic animation!
            if (snapshot.ultimateOverlayTimer > 0f) {
                val intensity = (snapshot.ultimateOverlayTimer / snapshot.ultimateOverlayDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                val targetX = (if (snapshot.ultimateCasterSlot == 0) snapshot.p2.x else snapshot.p1.x) * scaleX
                drawUniqueUltimateCinematic(
                    casterChar = snapshot.ultimateCasterChar,
                    progress = snapshot.ultimateWaveProgress,
                    intensity = intensity,
                    targetX = targetX,
                    groundY = groundY,
                    w = w,
                    h = h,
                    animTime = animTime
                )
            }

            // Ground cracks (Eza / Bimo / Boss!)
            for (crack in snapshot.cracks) {
                drawGroundCrack(crack, scaleX, groundY, shakeX, shakeY)
            }

            // Desks
            for (desk in snapshot.desks) {
                drawDesk(desk, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Items
            for (item in snapshot.items) {
                drawArenaItem(item, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Boss summoned Kecoa minions!
            for (minion in snapshot.minions) {
                drawMinionKecoa(minion, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Segmented 2D Fighters
            val p1First = snapshot.p2.action == FighterAction.PUNCH || snapshot.p2.action == FighterAction.KICK || snapshot.p2.action == FighterAction.ULTIMATE
            if (p1First) {
                drawSegmentedFighter(snapshot.p1, scaleX, groundY, scaleY, animTime, shakeX, shakeY, snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateCasterChar == CharacterId.EZA && snapshot.ultimateCasterSlot == 1)
                drawSegmentedFighter(snapshot.p2, scaleX, groundY, scaleY, animTime, shakeX, shakeY, snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateCasterChar == CharacterId.EZA && snapshot.ultimateCasterSlot == 0)
            } else {
                drawSegmentedFighter(snapshot.p2, scaleX, groundY, scaleY, animTime, shakeX, shakeY, snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateCasterChar == CharacterId.EZA && snapshot.ultimateCasterSlot == 0)
                drawSegmentedFighter(snapshot.p1, scaleX, groundY, scaleY, animTime, shakeX, shakeY, snapshot.ultimateOverlayTimer > 0f && snapshot.ultimateCasterChar == CharacterId.EZA && snapshot.ultimateCasterSlot == 1)
            }

            // Dewi lightning bolts
            for (bolt in snapshot.bolts) {
                drawLightningBolt(bolt, scaleX, groundY, shakeX)
            }

            // Slashes & particles
            for (slash in snapshot.slashes) {
                drawSlash(slash, scaleX, groundY, scaleY, shakeX, shakeY)
            }
            for (p in snapshot.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val px = p.x * scaleX + shakeX
                val py = groundY - p.y * scaleY + shakeY
                if (p.isDebris) {
                    rotate(degrees = (1f - alpha) * 280f, pivot = Offset(px, py)) {
                        drawRect(p.color.copy(alpha = alpha), Offset(px - p.size * 1.2f, py - p.size * 0.5f), Size(p.size * 2.4f, p.size))
                    }
                } else {
                    drawCircle(p.color.copy(alpha = alpha), radius = p.size * (0.4f + 0.6f * alpha), center = Offset(px, py))
                }
            }

            // Big "BERLUTUT!" label directly above kneeling enemy's head during stun!
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            val stunnedTarget = if (snapshot.p2.stunTimer > 0f) snapshot.p2 else if (snapshot.p1.stunTimer > 0f) snapshot.p1 else null
            if (stunnedTarget != null) {
                val tx = stunnedTarget.x * scaleX + shakeX
                val ty = groundY - 140f * scaleY + shakeY
                paint.textSize = 40f * scaleY.coerceIn(0.8f, 1.4f)
                paint.style = android.graphics.Paint.Style.STROKE
                paint.strokeWidth = 8f
                paint.color = android.graphics.Color.argb(240, 20, 4, 38)
                drawContext.canvas.nativeCanvas.drawText("BERLUTUT!", tx, ty, paint)
                paint.style = android.graphics.Paint.Style.FILL
                paint.color = android.graphics.Color.rgb(255, 70, 210)
                drawContext.canvas.nativeCanvas.drawText("BERLUTUT!", tx, ty, paint)
            }

            // Floating numbers
            for (ft in snapshot.floatingTexts) {
                val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                val fx = ft.x * scaleX + shakeX
                val fy = groundY - ft.y * scaleY + shakeY
                paint.textSize = 26f * ft.scale * scaleY.coerceIn(0.75f, 1.45f)
                paint.style = android.graphics.Paint.Style.STROKE
                paint.strokeWidth = 6f
                paint.color = android.graphics.Color.argb((alpha * 230).toInt(), 10, 4, 24)
                drawContext.canvas.nativeCanvas.drawText(ft.text, fx, fy, paint)
                paint.style = android.graphics.Paint.Style.FILL
                paint.color = android.graphics.Color.argb((alpha * 255).toInt(), (ft.color.red * 255).toInt(), (ft.color.green * 255).toInt(), (ft.color.blue * 255).toInt())
                drawContext.canvas.nativeCanvas.drawText(ft.text, fx, fy, paint)
            }

            // Low HP pulsing red edge vignette
            val p1Low = (snapshot.p1.hp / snapshot.p1.maxHp) < 0.25f && snapshot.p1.hp > 0f
            val p2Low = (snapshot.p2.hp / snapshot.p2.maxHp) < 0.25f && snapshot.p2.hp > 0f
            if (p1Low || p2Low) {
                val pulse = 0.22f + 0.16f * sin(animTime * 8f)
                drawRect(
                    brush = Brush.radialGradient(colors = listOf(Color.Transparent, HpRed.copy(alpha = pulse)), center = Offset(w * 0.5f, h * 0.5f), radius = w * 0.65f),
                    size = Size(w, h)
                )
            }
        }
    }
}

private fun DrawScope.drawUniqueUltimateCinematic(
    casterChar: CharacterId,
    progress: Float,
    intensity: Float,
    targetX: Float,
    groundY: Float,
    w: Float,
    h: Float,
    animTime: Float
) {
    // Dark dramatic overlay for all ultimates
    drawRect(Color(0xFF060212).copy(alpha = (0.72f * intensity).coerceIn(0f, 0.78f)), size = Size(w, h))

    when (casterChar) {
        CharacterId.EZA -> {
            // Sky rift + GIANT SHADOW HAND pressing enemy into the ground!
            val rift = Path().apply {
                moveTo(w * 0.5f, 0f)
                lineTo(w * 0.44f, h * 0.26f)
                lineTo(w * 0.56f, h * 0.46f)
                lineTo(targetX, groundY)
            }
            drawPath(rift, EzaMagentaRift.copy(alpha = 0.55f * intensity), style = Stroke(width = 34f * intensity))
            drawPath(rift, Color.White.copy(alpha = 0.85f * intensity), style = Stroke(width = 6f * intensity))

            // Expanding purple shockwave ring on floor
            val ringR = (60f + progress * w * 0.42f)
            drawOval(
                color = EzaPurpleBright.copy(alpha = intensity * 0.85f),
                topLeft = Offset(targetX - ringR, groundY - 18f),
                size = Size(ringR * 2f, 36f),
                style = Stroke(width = 8f)
            )
            // Giant shadow hand descending on target!
            val handY = (progress * 1.4f).coerceAtMost(1f) * (groundY - 115f)
            val palmW = 110f
            val palmH = 90f
            drawRoundRect(EzaPurple.copy(alpha = 0.9f), Offset(targetX - palmW * 0.5f, handY - palmH), Size(palmW, palmH), CornerRadius(24f, 24f))
            drawRoundRect(Color(0xFF14042E), Offset(targetX - palmW * 0.45f, handY - palmH + 6f), Size(palmW * 0.9f, palmH - 12f), CornerRadius(20f, 20f))
            for (i in -2..2) {
                drawLine(EzaMagentaRift, Offset(targetX + i * 20f, handY), Offset(targetX + i * 22f, handY + 46f), strokeWidth = 14f, cap = StrokeCap.Round)
            }
        }
        CharacterId.RAKA -> {
            // Sweeping flame dragon beam across arena!
            val beamX = w * progress
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, RakaFlame.copy(alpha = 0.78f * intensity), GoldCoin.copy(alpha = 0.92f * intensity), RakaFlame.copy(alpha = 0.78f * intensity), Color.Transparent)),
                topLeft = Offset(0f, groundY - 145f),
                size = Size(beamX.coerceAtLeast(180f), 140f)
            )
            drawCircle(GoldCoin.copy(alpha = intensity), radius = 48f, center = Offset(beamX, groundY - 78f))
        }
        CharacterId.SINTA -> {
            // Giant sweeping ocean wave rushing across arena!
            val waveX = progress * (w + 260f) - 120f
            val wavePath = Path().apply {
                moveTo(waveX - 240f, groundY)
                quadraticTo(waveX - 120f, groundY - 220f, waveX + 80f, groundY - 180f)
                quadraticTo(waveX + 20f, groundY - 80f, waveX + 120f, groundY)
                close()
            }
            drawPath(wavePath, SintaBlue.copy(alpha = 0.82f * intensity))
            drawPath(wavePath, SintaCyan.copy(alpha = 0.92f * intensity), style = Stroke(width = 8f))
        }
        CharacterId.BIMO -> {
            // Giant rising tree roots & glowing emerald flash!
            for (i in -3..3) {
                val rx = targetX + i * 26f
                val rh = (progress * 1.6f).coerceAtMost(1f) * (140f + sin(i * 2f) * 35f)
                drawLine(Color(0xFF2D6A4F), Offset(rx, groundY), Offset(rx + i * 8f, groundY - rh), strokeWidth = 14f, cap = StrokeCap.Round)
                drawLine(BimoGreen, Offset(rx, groundY), Offset(rx + i * 8f, groundY - rh), strokeWidth = 5f, cap = StrokeCap.Round)
            }
        }
        CharacterId.DEWI -> {
            // Yellow storm sky flash!
            val flash = if (sin(animTime * 45f) > 0.2f) 0.35f else 0.12f
            drawRect(DewiYellow.copy(alpha = flash * intensity), size = Size(w, h))
        }
        else -> Unit
    }
}

private fun DrawScope.drawGroundCrack(crack: GroundCrack, scaleX: Float, groundY: Float, ox: Float, oy: Float) {
    val alpha = (crack.life / crack.maxLife).coerceIn(0f, 1f)
    val cx = crack.x * scaleX + ox
    val p = Path().apply {
        moveTo(cx - 75f, groundY + oy + 8f)
        lineTo(cx - 32f, groundY + oy - 4f)
        lineTo(cx, groundY + oy + 14f)
        lineTo(cx + 38f, groundY + oy - 2f)
        lineTo(cx + 80f, groundY + oy + 10f)
    }
    drawPath(p, crack.color.copy(alpha = alpha * 0.9f), style = Stroke(width = 5f))
    drawPath(p, Color.White.copy(alpha = alpha * 0.7f), style = Stroke(width = 2f))
}

private fun DrawScope.drawLightningBolt(bolt: LightningBolt, scaleX: Float, groundY: Float, ox: Float) {
    val alpha = (bolt.life / bolt.maxLife).coerceIn(0f, 1f)
    val bx = bolt.x * scaleX + ox
    val r = Random(bolt.seed)
    val path = Path().apply {
        moveTo(bx + (r.nextFloat() - 0.5f) * 30f, 0f)
        var cy = 0f
        while (cy < groundY) {
            cy += groundY / 7f
            lineTo(bx + (r.nextFloat() - 0.5f) * 52f, cy.coerceAtMost(groundY))
        }
    }
    drawPath(path, DewiYellow.copy(alpha = alpha * 0.8f), style = Stroke(width = 16f))
    drawPath(path, Color.White.copy(alpha = alpha), style = Stroke(width = 5f))
}

private fun DrawScope.drawArenaAtmosphere(arenaId: ArenaId, w: Float, h: Float, groundY: Float, animTime: Float) {
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF0A0518).copy(alpha = 0.28f), Color(0xFF0B0619).copy(alpha = 0.18f), Color(0xFF080412).copy(alpha = 0.52f))),
        size = Size(w, h)
    )
    if (arenaId == ArenaId.SEKOLAH) {
        val poleX = w * 0.52f
        val poleTop = h * 0.10f
        drawLine(Color(0xFFEAEAEA), Offset(poleX, groundY), Offset(poleX, poleTop), strokeWidth = 4f)
        val wave = sin(animTime * 5f) * 6f
        val redPath = Path().apply {
            moveTo(poleX + 2f, poleTop + 4f)
            quadraticTo(poleX + 24f, poleTop + 4f + wave, poleX + 46f, poleTop + 6f - wave * 0.5f)
            lineTo(poleX + 46f, poleTop + 17f - wave * 0.5f)
            quadraticTo(poleX + 24f, poleTop + 17f + wave, poleX + 2f, poleTop + 17f)
            close()
        }
        val whitePath = Path().apply {
            moveTo(poleX + 2f, poleTop + 17f)
            quadraticTo(poleX + 24f, poleTop + 17f + wave, poleX + 46f, poleTop + 17f - wave * 0.5f)
            lineTo(poleX + 46f, poleTop + 30f - wave * 0.5f)
            quadraticTo(poleX + 24f, poleTop + 30f + wave, poleX + 2f, poleTop + 30f)
            close()
        }
        drawPath(redPath, Color(0xFFE62129))
        drawPath(whitePath, Color.White)
    } else if (arenaId == ArenaId.KOTA) {
        drawLine(EzaMagentaRift.copy(alpha = 0.16f), Offset(w * 0.18f, groundY), Offset(w * 0.34f, 0f), strokeWidth = 65f)
        drawLine(SintaCyan.copy(alpha = 0.14f), Offset(w * 0.82f, groundY), Offset(w * 0.68f, 0f), strokeWidth = 65f)
    }
}

private fun DrawScope.drawDesk(desk: CanteenDesk, scaleX: Float, groundY: Float, scaleY: Float, ox: Float, oy: Float) {
    if (desk.broken) return
    val cx = desk.x * scaleX + ox
    val baseY = groundY + oy
    val deskW = 64f * scaleX
    val deskH = 30f * scaleY
    val wood = if (desk.hp == 2) Color(0xFFB37942) else Color(0xFF7D4F25)
    val darkWood = Color(0xFF5A3718)
    drawLine(darkWood, Offset(cx - deskW * 0.4f, baseY), Offset(cx - deskW * 0.4f, baseY - deskH), strokeWidth = 4f)
    drawLine(darkWood, Offset(cx + deskW * 0.4f, baseY), Offset(cx + deskW * 0.4f, baseY - deskH), strokeWidth = 4f)
    drawRoundRect(wood, Offset(cx - deskW * 0.5f, baseY - deskH - 7f), Size(deskW, 9f), CornerRadius(3f, 3f))
    if (desk.hp == 1) drawLine(Color.Black, Offset(cx - 8f, baseY - deskH - 7f), Offset(cx + 6f, baseY - deskH + 2f), strokeWidth = 2.5f)
}

private fun DrawScope.drawArenaItem(item: ArenaItem, scaleX: Float, groundY: Float, scaleY: Float, ox: Float, oy: Float) {
    val bob = if (item.isProjectile) 0f else sin(item.bobPhase) * 6f
    val cx = item.x * scaleX + ox
    val cy = groundY - (item.y + 24f) * scaleY + bob + oy
    val c = Color(item.type.colorHex)
    drawCircle(brush = Brush.radialGradient(listOf(c.copy(alpha = 0.55f), Color.Transparent), center = Offset(cx, cy), radius = 30f), radius = 30f, center = Offset(cx, cy))
    when (item.type) {
        ItemType.NASI_KANTIN -> {
            drawArc(Color(0xFFE0E0E0), 0f, 180f, true, Offset(cx - 14f, cy - 6f), Size(28f, 20f))
            drawCircle(Color.White, radius = 9f, center = Offset(cx - 4f, cy + 1f))
            drawCircle(Color.White, radius = 9f, center = Offset(cx + 4f, cy + 1f))
            drawCircle(GoldCoin, radius = 4f, center = Offset(cx, cy - 2f))
        }
        ItemType.BOLA_TES_ROH -> {
            drawCircle(SintaCyan, radius = 14f, center = Offset(cx, cy))
            drawCircle(Color.White, radius = 7f, center = Offset(cx - 3f, cy - 3f))
        }
        ItemType.SEPATU_LARI -> {
            val path = Path().apply {
                moveTo(cx - 14f, cy + 8f); lineTo(cx + 15f, cy + 8f); lineTo(cx + 12f, cy - 2f); lineTo(cx + 2f, cy - 4f); lineTo(cx - 4f, cy - 11f); lineTo(cx - 14f, cy - 6f); close()
            }
            drawPath(path, GoldCoin)
        }
        ItemType.BUKU_TEBAL -> {
            rotate(degrees = if (item.isProjectile) item.bobPhase * 120f else -10f, pivot = Offset(cx, cy)) {
                drawRoundRect(Color(0xFFD94A27), Offset(cx - 12f, cy - 14f), Size(24f, 28f), CornerRadius(3f, 3f))
                drawRect(Color(0xFFFFF4DC), Offset(cx - 8f, cy - 12f), Size(18f, 24f))
            }
        }
    }
}

private fun DrawScope.drawSlash(slash: SlashEffect, scaleX: Float, groundY: Float, scaleY: Float, ox: Float, oy: Float) {
    val t = 1f - (slash.life / slash.maxLife).coerceIn(0f, 1f)
    val alpha = (slash.life / slash.maxLife).coerceIn(0f, 1f)
    val cx = slash.x * scaleX + ox
    val cy = groundY - slash.y * scaleY + oy
    val radius = (if (slash.isUltimate) 135f + t * 90f else if (slash.isKick) 68f + t * 28f else 48f + t * 20f) * scaleY
    drawArc(
        color = slash.color.copy(alpha = alpha * 0.9f),
        startAngle = if (slash.facing == 1) -70f else 110f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx - radius, cy - radius * 0.72f),
        size = Size(radius * 2f, radius * 1.44f),
        style = Stroke(width = (if (slash.isUltimate) 22f else if (slash.isKick) 14f else 10f) * alpha, cap = StrokeCap.Round)
    )
}
