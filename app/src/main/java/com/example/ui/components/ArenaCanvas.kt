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
import com.example.game.ArenaProjectile
import com.example.game.BattleSnapshot
import com.example.game.BeamEffect
import com.example.game.CanteenDesk
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.GameData
import com.example.game.GroundCrack
import com.example.game.ItemType
import com.example.game.LightningBolt
import com.example.game.ProjectileKind
import com.example.game.SkinRarity
import com.example.game.SlashEffect
import com.example.game.WhirlpoolEffect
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
                    skinRarity = snapshot.ultimateCasterSkinRarity,
                    ultColor = snapshot.ultimateCasterColor,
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

            // Whirlpools (Sinta Skill 2)
            for (wp in snapshot.whirlpools) {
                drawWhirlpool(wp, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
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

            // Skill Beams (Raka fire breath, Dewi lightning laser & dash!)
            for (beam in snapshot.beams) {
                drawBeamEffect(beam, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Active Projectiles (Books, Spirit Orbs, Water Arrows, Sharp Leaves, Lightning Orb!)
            for (pr in snapshot.projectiles) {
                drawProjectile(pr, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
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
                when {
                    p.isLeaf -> {
                        rotate(degrees = (1f - alpha) * 340f + px * 0.5f, pivot = Offset(px, py)) {
                            val leaf = Path().apply {
                                moveTo(px - p.size * 1.4f, py)
                                quadraticTo(px, py - p.size * 0.9f, px + p.size * 1.4f, py)
                                quadraticTo(px, py + p.size * 0.9f, px - p.size * 1.4f, py)
                                close()
                            }
                            drawPath(leaf, p.color.copy(alpha = alpha))
                        }
                    }
                    p.isDebris -> {
                        rotate(degrees = (1f - alpha) * 280f, pivot = Offset(px, py)) {
                            drawRect(p.color.copy(alpha = alpha), Offset(px - p.size * 1.2f, py - p.size * 0.5f), Size(p.size * 2.4f, p.size))
                        }
                    }
                    else -> {
                        drawCircle(p.color.copy(alpha = alpha), radius = p.size * (0.4f + 0.6f * alpha), center = Offset(px, py))
                    }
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

            // Elite white-gold radial burst flash on Ultimate!
            if (snapshot.eliteFlashTimer > 0f) {
                val fa = (snapshot.eliteFlashTimer / 0.35f).coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = fa * 0.85f), GoldCoin.copy(alpha = fa * 0.45f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = w * 0.72f
                    ),
                    size = Size(w, h)
                )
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
    skinRarity: SkinRarity,
    ultColor: Color,
    progress: Float,
    intensity: Float,
    targetX: Float,
    groundY: Float,
    w: Float,
    h: Float,
    animTime: Float
) {
    val isElite = skinRarity == SkinRarity.ELITE
    // Dark dramatic overlay for all ultimates
    drawRect(Color(0xFF060212).copy(alpha = ((if (isElite) 0.84f else 0.72f) * intensity).coerceIn(0f, 0.88f)), size = Size(w, h))

    // Extra diagonal light streaks for Elite skin ultimates
    if (isElite) {
        for (i in 0..3) {
            val sx = w * (i * 0.28f + 0.08f)
            drawLine(
                color = GoldCoin.copy(alpha = 0.26f * intensity),
                start = Offset(sx, 0f),
                end = Offset(sx - w * 0.18f, h),
                strokeWidth = 10f * intensity
            )
        }
    }

    when (casterChar) {
        CharacterId.EZA -> {
            // Sky rift + giant shadow hand (OR Armored DRAGON CLAW for Eza Elite!)
            val rift = Path().apply {
                moveTo(w * 0.5f, 0f)
                lineTo(w * 0.44f, h * 0.26f)
                lineTo(w * 0.56f, h * 0.46f)
                lineTo(targetX, groundY)
            }
            drawPath(rift, ultColor.copy(alpha = 0.62f * intensity), style = Stroke(width = (if (isElite) 48f else 34f) * intensity))
            drawPath(rift, Color.White.copy(alpha = 0.88f * intensity), style = Stroke(width = 6f * intensity))

            // Expanding shockwave ring on floor
            val ringR = (60f + progress * w * 0.46f)
            drawOval(
                color = ultColor.copy(alpha = intensity * 0.88f),
                topLeft = Offset(targetX - ringR, groundY - 18f),
                size = Size(ringR * 2f, 36f),
                style = Stroke(width = if (isElite) 12f else 8f)
            )
            if (isElite) {
                drawOval(
                    color = GoldCoin.copy(alpha = intensity * 0.82f),
                    topLeft = Offset(targetX - ringR * 0.72f, groundY - 12f),
                    size = Size(ringR * 1.44f, 24f),
                    style = Stroke(width = 6f)
                )
            }
            val handY = (progress * 1.4f).coerceAtMost(1f) * (groundY - 115f)
            if (isElite) {
                // Eza Elite: TANGAN NAGA RAKSASA berarmor emas & ungu!
                val palmW = 144f
                val palmH = 104f
                drawRoundRect(GoldCoin.copy(alpha = 0.92f), Offset(targetX - palmW * 0.5f, handY - palmH), Size(palmW, palmH), CornerRadius(18f, 18f))
                drawRoundRect(Color(0xFF190438), Offset(targetX - palmW * 0.44f, handY - palmH + 8f), Size(palmW * 0.88f, palmH - 16f), CornerRadius(14f, 14f))
                // Dragon scales diamond
                val crest = Path().apply {
                    moveTo(targetX, handY - palmH + 18f)
                    lineTo(targetX + 26f, handY - palmH * 0.5f)
                    lineTo(targetX, handY - 16f)
                    lineTo(targetX - 26f, handY - palmH * 0.5f)
                    close()
                }
                drawPath(crest, ultColor.copy(alpha = 0.9f))
                drawPath(crest, GoldCoin, style = Stroke(width = 4f))
                // Curved sharp dragon claws
                for (i in -2..2) {
                    val claw = Path().apply {
                        moveTo(targetX + i * 26f, handY)
                        quadraticTo(targetX + i * 32f, handY + 34f, targetX + i * 18f, handY + 62f)
                    }
                    drawPath(claw, ultColor, style = Stroke(width = 16f, cap = StrokeCap.Round))
                    drawPath(claw, GoldCoin, style = Stroke(width = 5f, cap = StrokeCap.Round))
                }
            } else {
                val palmW = 110f
                val palmH = 90f
                drawRoundRect(ultColor.copy(alpha = 0.9f), Offset(targetX - palmW * 0.5f, handY - palmH), Size(palmW, palmH), CornerRadius(24f, 24f))
                drawRoundRect(Color(0xFF14042E), Offset(targetX - palmW * 0.45f, handY - palmH + 6f), Size(palmW * 0.9f, palmH - 12f), CornerRadius(20f, 20f))
                for (i in -2..2) {
                    drawLine(ultColor, Offset(targetX + i * 20f, handY), Offset(targetX + i * 22f, handY + 46f), strokeWidth = 14f, cap = StrokeCap.Round)
                }
            }
        }
        CharacterId.RAKA -> {
            // Sweeping flame dragon beam across arena recolored by skin!
            val beamX = w * progress
            val core = if (isElite) Color.White else GoldCoin
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, ultColor.copy(alpha = 0.85f * intensity), core.copy(alpha = 0.95f * intensity), ultColor.copy(alpha = 0.85f * intensity), Color.Transparent)),
                topLeft = Offset(0f, groundY - (if (isElite) 175f else 145f)),
                size = Size(beamX.coerceAtLeast(180f), if (isElite) 170f else 140f)
            )
            drawCircle(core.copy(alpha = intensity), radius = if (isElite) 62f else 48f, center = Offset(beamX, groundY - 78f))
        }
        CharacterId.SINTA -> {
            // Giant sweeping ocean wave rushing across arena recolored by skin!
            val waveX = progress * (w + 260f) - 120f
            val waveH = if (isElite) 265f else 220f
            val wavePath = Path().apply {
                moveTo(waveX - 240f, groundY)
                quadraticTo(waveX - 120f, groundY - waveH, waveX + 80f, groundY - waveH * 0.82f)
                quadraticTo(waveX + 20f, groundY - 80f, waveX + 120f, groundY)
                close()
            }
            drawPath(wavePath, ultColor.copy(alpha = 0.82f * intensity))
            drawPath(wavePath, (if (isElite) GoldCoin else Color.White).copy(alpha = 0.92f * intensity), style = Stroke(width = if (isElite) 11f else 8f))
        }
        CharacterId.BIMO -> {
            // Giant rising tree roots & glowing emerald flash recolored by skin!
            for (i in -3..3) {
                val rx = targetX + i * 26f
                val rh = (progress * 1.6f).coerceAtMost(1f) * ((if (isElite) 185f else 140f) + sin(i * 2f) * 35f)
                drawLine(Color(0xFF1B4332), Offset(rx, groundY), Offset(rx + i * 8f, groundY - rh), strokeWidth = if (isElite) 18f else 14f, cap = StrokeCap.Round)
                drawLine(ultColor, Offset(rx, groundY), Offset(rx + i * 8f, groundY - rh), strokeWidth = 6f, cap = StrokeCap.Round)
            }
        }
        CharacterId.DEWI -> {
            // Storm sky flash recolored by skin!
            val flash = if (sin(animTime * 45f) > 0.2f) (if (isElite) 0.45f else 0.35f) else 0.14f
            drawRect(ultColor.copy(alpha = flash * intensity), size = Size(w, h))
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
    drawPath(path, bolt.color.copy(alpha = alpha * 0.85f), style = Stroke(width = 16f))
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
    val bob = sin(item.bobPhase) * 6f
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
            rotate(degrees = -10f, pivot = Offset(cx, cy)) {
                drawRoundRect(Color(0xFFD94A27), Offset(cx - 12f, cy - 14f), Size(24f, 28f), CornerRadius(3f, 3f))
                drawRect(Color(0xFFFFF4DC), Offset(cx - 8f, cy - 12f), Size(18f, 24f))
            }
        }
    }
}

private fun DrawScope.drawProjectile(pr: ArenaProjectile, scaleX: Float, groundY: Float, scaleY: Float, animTime: Float, ox: Float, oy: Float) {
    val cx = pr.x * scaleX + ox
    val cy = groundY - pr.y * scaleY + oy
    val r = pr.radius * scaleY.coerceIn(0.75f, 1.35f)
    when (pr.kind) {
        ProjectileKind.BOOK -> {
            rotate(degrees = pr.phase * 140f, pivot = Offset(cx, cy)) {
                drawRoundRect(Color(0xFFD94A27), Offset(cx - 12f, cy - 14f), Size(24f, 28f), CornerRadius(3f, 3f))
                drawRect(Color(0xFFFFF4DC), Offset(cx - 8f, cy - 12f), Size(18f, 24f))
            }
        }
        ProjectileKind.SPIRIT_ORB -> {
            drawCircle(brush = Brush.radialGradient(listOf(pr.color.copy(alpha = 0.85f), Color.Transparent), center = Offset(cx, cy), radius = r * 2.1f), radius = r * 2.1f, center = Offset(cx, cy))
            drawCircle(pr.color, radius = r, center = Offset(cx, cy))
            drawCircle(Color.White, radius = r * 0.45f, center = Offset(cx, cy))
        }
        ProjectileKind.WATER_ARROW -> {
            val dir = if (pr.vx >= 0f) 1f else -1f
            val arrow = Path().apply {
                moveTo(cx + dir * r * 1.8f, cy)
                lineTo(cx - dir * r * 1.2f, cy - r * 0.55f)
                lineTo(cx - dir * r * 0.6f, cy)
                lineTo(cx - dir * r * 1.2f, cy + r * 0.55f)
                close()
            }
            drawPath(arrow, pr.color)
            drawPath(arrow, Color.White.copy(alpha = 0.85f), style = Stroke(width = 2f))
        }
        ProjectileKind.SHARP_LEAF -> {
            rotate(degrees = animTime * 520f + pr.phase * 57f, pivot = Offset(cx, cy)) {
                val leaf = Path().apply {
                    moveTo(cx - r * 1.4f, cy)
                    quadraticTo(cx, cy - r * 0.9f, cx + r * 1.4f, cy)
                    quadraticTo(cx, cy + r * 0.9f, cx - r * 1.4f, cy)
                    close()
                }
                drawPath(leaf, pr.color)
                drawPath(leaf, Color.White.copy(alpha = 0.65f), style = Stroke(width = 2f))
            }
        }
        ProjectileKind.LIGHTNING_ORB -> {
            val pulse = 1f + sin(animTime * 28f) * 0.14f
            drawCircle(brush = Brush.radialGradient(listOf(pr.color.copy(alpha = 0.85f), Color.Transparent), center = Offset(cx, cy), radius = r * 2.2f * pulse), radius = r * 2.2f * pulse, center = Offset(cx, cy))
            drawCircle(pr.color, radius = r * pulse, center = Offset(cx, cy))
            drawCircle(Color.White, radius = r * 0.55f, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawBeamEffect(beam: BeamEffect, scaleX: Float, groundY: Float, scaleY: Float, ox: Float, oy: Float) {
    val alpha = (beam.life / beam.maxLife).coerceIn(0f, 1f)
    val start = Offset(beam.x1 * scaleX + ox, groundY - beam.y1 * scaleY + oy)
    val end = Offset(beam.x2 * scaleX + ox, groundY - beam.y2 * scaleY + oy)
    drawLine(beam.color.copy(alpha = alpha * 0.85f), start, end, strokeWidth = beam.width * scaleY * (0.5f + 0.5f * alpha), cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = alpha * 0.95f), start, end, strokeWidth = beam.width * 0.34f * scaleY * alpha, cap = StrokeCap.Round)
}

private fun DrawScope.drawWhirlpool(wp: WhirlpoolEffect, scaleX: Float, groundY: Float, scaleY: Float, animTime: Float, ox: Float, oy: Float) {
    val alpha = (wp.life / wp.maxLife).coerceIn(0f, 1f)
    val cx = wp.x * scaleX + ox
    val cy = groundY - 40f * scaleY + oy
    for (i in 0..3) {
        val rx = (28f + i * 18f) * scaleX
        val ry = (12f + i * 14f) * scaleY
        val startAngle = animTime * (260f + i * 50f) + i * 90f
        drawArc(
            color = wp.color.copy(alpha = alpha * (0.85f - i * 0.14f)),
            startAngle = startAngle,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(cx - rx, cy - ry + (2 - i) * 14f * scaleY),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 6f * scaleY, cap = StrokeCap.Round)
        )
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
