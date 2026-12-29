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
import com.example.game.ChainBindEffect
import com.example.game.CharacterId
import com.example.game.CloneEntity
import com.example.game.FighterAction
import com.example.game.GameData
import com.example.game.GroundCrack
import com.example.game.GroundSpikeEffect
import com.example.game.IceWallEffect
import com.example.game.ItemType
import com.example.game.LightningBolt
import com.example.game.PoisonPool
import com.example.game.ProjectileKind
import com.example.game.SkinRarity
import com.example.game.SlashEffect
import com.example.game.TornadoEffect
import com.example.game.WhirlpoolEffect
import com.example.ui.theme.EzaMagentaRift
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
    modifier: Modifier = Modifier,
    screenShakeEnabled: Boolean = true
) {
    val activeShake = if (screenShakeEnabled) snapshot.screenShake else 0f
    val shakeX = if (activeShake > 0.2f) (Random.nextFloat() - 0.5f) * activeShake * 2f else 0f
    val shakeY = if (activeShake > 0.2f) (Random.nextFloat() - 0.5f) * activeShake * 2f else 0f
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
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val groundY = h * 0.80f
            val scaleX = w / 1000f
            val scaleY = h / 460f

            // Twilight spirit magic world sky, floating islands, crystal spires, ruined temple & fireflies
            drawTwilightSpiritBackdrop(w, h, groundY, animTime)

            // Textured stone stage floor with rune lines, perspective magic circle & small glowing crystals
            drawTwilightSpiritFloor(
                w = w,
                h = h,
                groundY = groundY,
                animTime = animTime,
                ultActive = snapshot.ultimateOverlayTimer > 0f || snapshot.ultimateCutInTimer > 0f,
                ultColor = snapshot.ultimateCasterColor
            )

            // Ultimate darken + unique cinematic animation for ALL 13 characters!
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

            // === Global Ultimate Backdrops: Mugen Tsukuyomi Moon, Pohon Shinju, Seribu Tangan Buddha ===
            if (snapshot.mugenMoonGlobalTimer > 0f) {
                val mx = w * 0.5f; val my = h * 0.24f; val mr = (h * 0.22f)
                drawRect(Color(0xFF7F1D1D).copy(alpha = 0.28f), size = Size(w, h))
                drawCircle(Color(0xFFDC2626), radius = mr, center = Offset(mx, my))
                drawCircle(Color(0xFF09090B), radius = mr * 0.72f, center = Offset(mx, my), style = Stroke(width = 4f))
                drawCircle(Color(0xFF09090B), radius = mr * 0.44f, center = Offset(mx, my), style = Stroke(width = 3.5f))
                drawCircle(Color(0xFF09090B), radius = mr * 0.16f, center = Offset(mx, my))
            }
            if (snapshot.shinjuBgGlobalTimer > 0f) {
                val tx = w * 0.5f
                drawRoundRect(Color(0xFF3F2E21).copy(alpha = 0.85f), Offset(tx - w * 0.05f, h * 0.15f), Size(w * 0.10f, groundY - h * 0.15f), CornerRadius(12f, 12f))
                drawCircle(Color(0xFF15803D).copy(alpha = 0.55f), radius = w * 0.20f, center = Offset(tx, h * 0.18f))
                for (r in -2..2) {
                    drawLine(Color(0xFF5C4033), Offset(tx, groundY - 22f), Offset(tx + r * w * 0.16f, groundY + 6f), strokeWidth = 10f, cap = StrokeCap.Round)
                }
            }
            if (snapshot.buddhaBgGlobalTimer > 0f) {
                val bx = w * 0.5f; val by = groundY - h * 0.34f
                for (i in 0..14) {
                    val ang = -PI.toFloat() * 0.92f + i * (PI.toFloat() * 0.84f / 14f)
                    val len = h * (0.40f + (i % 3) * 0.06f)
                    drawLine(Color(0xFFD97706).copy(alpha = 0.70f), Offset(bx, by), Offset(bx + cos(ang) * len, by + sin(ang) * len), strokeWidth = 12f, cap = StrokeCap.Round)
                }
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.45f), radius = h * 0.20f, center = Offset(bx, by))
                drawCircle(Color(0xFF92400E).copy(alpha = 0.85f), radius = h * 0.10f, center = Offset(bx, by - h * 0.12f))
            }

            // Ground cracks
            for (crack in snapshot.cracks) {
                drawGroundCrack(crack, scaleX, groundY, shakeX, shakeY)
            }

            // Poison pools (Tania Skill 2)
            for (pool in snapshot.poisonPools) {
                drawPoisonPool(pool, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
            }

            // Whirlpools (Sinta Skill 2)
            for (wp in snapshot.whirlpools) {
                drawWhirlpool(wp, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
            }

            // Ground spikes (Kian rock / Nadia ice / Fajar sword / Bimo root)
            for (spike in snapshot.spikes) {
                drawGroundSpike(spike, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Ice walls (Nadia Skill 3)
            for (wall in snapshot.iceWalls) {
                drawIceWall(wall, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
            }

            // Ink walls (Inka Skill 2)
            for (iw in snapshot.inkWalls) {
                val ix = iw.x * scaleX + shakeX
                val alpha = (iw.life / iw.maxLife).coerceIn(0.25f, 1f)
                val hpRatio = (iw.hp / iw.maxHp).coerceIn(0f, 1f)
                val wh = 128f * scaleY * (0.4f + 0.6f * hpRatio)
                drawRoundRect(Color(0xFF0F172A).copy(alpha = alpha * 0.94f), Offset(ix - 18f * scaleX, groundY - wh + shakeY), Size(36f * scaleX, wh), CornerRadius(8f, 8f))
                drawRoundRect(Color(0xFF818CF8).copy(alpha = alpha), Offset(ix - 18f * scaleX, groundY - wh + shakeY), Size(36f * scaleX, wh), CornerRadius(8f, 8f), style = Stroke(width = 3f))
            }

            // Black holes (Luna Ultimate)
            for (bh in snapshot.blackHoles) {
                val bx = bh.x * scaleX + shakeX
                val by = groundY - bh.y * scaleY + shakeY
                val pulse = 1f + sin(animTime * 14f) * 0.12f
                drawCircle(Brush.radialGradient(listOf(Color.Black, Color(0xFF6B21A8).copy(alpha = 0.85f), Color.Transparent), center = Offset(bx, by), radius = 110f * scaleY * pulse), radius = 110f * scaleY * pulse, center = Offset(bx, by))
                drawCircle(Color(0xFFE879F9), radius = 38f * scaleY * pulse, center = Offset(bx, by), style = Stroke(width = 4f))
                drawCircle(Color.Black, radius = 28f * scaleY, center = Offset(bx, by))
            }

            // Sand hands (Pasir Skill 2)
            for (sh in snapshot.sandHands) {
                val sx = sh.x * scaleX + shakeX
                val alpha = (sh.life / sh.maxLife).coerceIn(0f, 1f)
                val hHand = 88f * scaleY * alpha
                drawOval(Color(0xFFD97706).copy(alpha = alpha * 0.9f), Offset(sx - 28f * scaleX, groundY - hHand + shakeY), Size(56f * scaleX, hHand))
                for (i in -2..2) {
                    drawLine(Color(0xFFFDE047).copy(alpha = alpha), Offset(sx + i * 10f * scaleX, groundY - hHand * 0.7f + shakeY), Offset(sx + i * 12f * scaleX, groundY - hHand * 1.15f + shakeY), strokeWidth = 8f * scaleX, cap = StrokeCap.Round)
                }
            }

            // Desks
            for (desk in snapshot.desks) {
                drawDesk(desk, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Items
            for (item in snapshot.items) {
                drawArenaItem(item, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Boss summoned Kecoa minions
            for (minion in snapshot.minions) {
                drawMinionKecoa(minion, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Clones (Naruto Kage Bunshin & shadow clones)
            for (clone in snapshot.clones) {
                drawCloneEntity(clone, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
            }

            // Segmented 2D Fighters & 50 Monsters (including Duo 2v2 slots p3/p4!)
            val allFighters = listOfNotNull(snapshot.p1, snapshot.p2, snapshot.p3, snapshot.p4)
            val orderedFighters = allFighters.sortedBy {
                if (it.action == FighterAction.PUNCH || it.action == FighterAction.KICK || it.action == FighterAction.SKILL || it.action == FighterAction.ULTIMATE) 1 else 0
            }
            for (fighter in orderedFighters) {
                if (fighter.isDead) continue
                // Ground contact shadow right beneath fighter so landing spot is unmistakable
                val altFactor = (1f - fighter.y / 260f).coerceIn(0.32f, 1f)
                val fx = fighter.x * scaleX + shakeX
                val shW = (if (fighter.monsterId != null) 78f else 62f) * scaleX * altFactor
                val shH = 14f * scaleY * altFactor
                drawOval(
                    color = Color(0xFF04020B).copy(alpha = 0.62f * altFactor),
                    topLeft = Offset(fx - shW * 0.5f, groundY + shakeY - shH * 0.5f),
                    size = Size(shW, shH)
                )
                // Crisp directional speed lines & element trail on fast moves / skills / ult
                val isFast = kotlin.math.abs(fighter.vx) > 220f ||
                    fighter.action == FighterAction.DASH ||
                    fighter.action == FighterAction.SKILL ||
                    fighter.action == FighterAction.ULTIMATE
                if (isFast) {
                    val dir = if (kotlin.math.abs(fighter.vx) > 20f) {
                        if (fighter.vx > 0f) -1f else 1f
                    } else -fighter.facing.toFloat()
                    val cy = groundY - (fighter.y + 52f) * scaleY + shakeY
                    for (i in 0..4) {
                        val oyLine = (i - 2) * 14f * scaleY
                        val len = (36f + (i % 3) * 26f) * scaleX
                        val startX = fx + dir * (16f + (i % 2) * 14f) * scaleX
                        drawLine(
                            color = fighter.auraColor.copy(alpha = 0.42f - i * 0.05f),
                            start = Offset(startX, cy + oyLine),
                            end = Offset(startX + dir * len, cy + oyLine),
                            strokeWidth = (3.5f - (i % 2) * 1f) * scaleY.coerceIn(0.75f, 1.3f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                val isChained = snapshot.chains.isNotEmpty() &&
                    ((snapshot.ultimateCasterSlot == 0 && fighter.team == 1) || (snapshot.ultimateCasterSlot == 1 && fighter.team == 0))
                if (fighter.monsterId != null) {
                    drawMonsterFighter(fighter, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
                } else {
                    drawSegmentedFighter(fighter, scaleX, groundY, scaleY, animTime, shakeX, shakeY, isChained)
                    drawFighterStatusOverlays(
                        f = fighter,
                        cx = fighter.x * scaleX + shakeX,
                        footY = groundY - fighter.y * scaleY + shakeY,
                        scaleY = scaleY
                    )
                }
            }

            // Dalang's 2 floating puppets — always visible while Dalang is alive!
            for (pup in snapshot.dalangPuppets) {
                val owner = allFighters.firstOrNull { it.slot == pup.ownerSlot }
                val px = pup.x * scaleX + shakeX
                val py = groundY - pup.y * scaleY + shakeY
                val sc = (if (pup.giant) 1.75f else 1.0f) * scaleY
                if (owner != null && !owner.isDead) {
                    drawLine(Color(0xFFE879F9).copy(alpha = 0.65f), Offset(owner.x * scaleX + shakeX, groundY - (owner.y + 72f) * scaleY + shakeY), Offset(px, py), strokeWidth = 2f)
                }
                drawCircle(pup.color.copy(alpha = 0.45f), radius = 24f * sc, center = Offset(px, py))
                drawCircle(Color(0xFF1E1B4B), radius = 14f * sc, center = Offset(px, py))
                drawCircle(Color(0xFFE879F9), radius = 14f * sc, center = Offset(px, py), style = Stroke(width = 2.6f))
                drawCircle(Color(0xFFFEF08A), radius = 3.2f * sc, center = Offset(px + pup.facing * 5f * sc, py - 2f * sc))
                drawLine(Color(0xFFE879F9), Offset(px, py + 14f * sc), Offset(px, py + 34f * sc), strokeWidth = 4f * sc, cap = StrokeCap.Round)
            }

            // Rising purple spiked chains (Eza BERLUTUT!)
            for (chain in snapshot.chains) {
                drawChainBind(chain, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
            }

            // Tornadoes (Gilang Skill 2)
            for (tor in snapshot.tornadoes) {
                drawTornado(tor, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
            }

            // Skill Beams & Poison Whip
            for (beam in snapshot.beams) {
                drawBeamEffect(beam, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
            }

            // Active Projectiles
            for (pr in snapshot.projectiles) {
                drawProjectile(pr, scaleX, groundY, scaleY, animTime, shakeX, shakeY)
            }

            // Lightning bolts
            for (bolt in snapshot.bolts) {
                drawLightningBolt(bolt, scaleX, groundY, shakeX)
            }

            // Wide glowing tapered slashes & afterglow
            for (slash in snapshot.slashes) {
                drawSlash(slash, scaleX, groundY, scaleY, shakeX, shakeY)
            }

            // Flying particles (sparks, debris, leaves, snow)
            for (p in snapshot.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val px = p.x * scaleX + shakeX
                val py = groundY - p.y * scaleY + shakeY
                when {
                    p.isSnow -> {
                        val r = p.size * (0.6f + 0.4f * alpha)
                        drawCircle(Color.White.copy(alpha = alpha * 0.9f), radius = r, center = Offset(px, py))
                        drawLine(Color(0xFFCCF2FF).copy(alpha = alpha), Offset(px - r * 1.4f, py), Offset(px + r * 1.4f, py), strokeWidth = 1.6f)
                        drawLine(Color(0xFFCCF2FF).copy(alpha = alpha), Offset(px, py - r * 1.4f), Offset(px, py + r * 1.4f), strokeWidth = 1.6f)
                    }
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
                        // Directional mana spark shard (sharp diamond/streak instead of plain circle)
                        val spd = kotlin.math.hypot(p.vx, p.vy)
                        if (spd > 28f) {
                            val nx = p.vx / spd
                            val ny = -p.vy / spd
                            val len = (p.size * 2.4f + (spd * 0.025f)).coerceAtMost(28f) * alpha
                            val tx = px - nx * len
                            val ty = py - ny * len
                            drawLine(
                                color = p.color.copy(alpha = alpha * 0.85f),
                                start = Offset(tx, ty),
                                end = Offset(px, py),
                                strokeWidth = (p.size * 0.8f * alpha).coerceAtLeast(1.8f),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color.White.copy(alpha = alpha * 0.9f),
                                start = Offset(px - nx * len * 0.45f, py - ny * len * 0.45f),
                                end = Offset(px, py),
                                strokeWidth = (p.size * 0.35f * alpha).coerceAtLeast(1f),
                                cap = StrokeCap.Round
                            )
                        } else {
                            // Ambient glowing mana diamond
                            val sr = p.size * (0.55f + 0.55f * alpha)
                            val diamond = Path().apply {
                                moveTo(px, py - sr * 1.35f)
                                lineTo(px + sr * 0.9f, py)
                                lineTo(px, py + sr * 1.35f)
                                lineTo(px - sr * 0.9f, py)
                                close()
                            }
                            drawPath(diamond, p.color.copy(alpha = alpha * 0.78f))
                            drawPath(diamond, Color.White.copy(alpha = alpha * 0.55f), style = Stroke(width = 1.2f))
                        }
                    }
                }
            }

            // Big "BERLUTUT!" label directly above stunned/kneeling enemy
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            val statusTarget = listOfNotNull(snapshot.p1, snapshot.p2, snapshot.p3, snapshot.p4)
                .firstOrNull { !it.isDead && (it.stunTimer > 0f || it.freezeTimer > 0f) }
            if (statusTarget != null) {
                val tx = statusTarget.x * scaleX + shakeX
                val ty = groundY - 146f * scaleY + shakeY
                val label = when {
                    statusTarget.freezeTimer > 0f -> "BEKU!"
                    statusTarget.isKneeling -> "BERLUTUT!"
                    else -> "STUN!"
                }
                paint.textSize = 42f * scaleY.coerceIn(0.8f, 1.4f)
                paint.style = android.graphics.Paint.Style.STROKE
                paint.strokeWidth = 9f
                paint.color = android.graphics.Color.argb(245, 20, 4, 38)
                drawContext.canvas.nativeCanvas.drawText(label, tx, ty, paint)
                paint.style = android.graphics.Paint.Style.FILL
                paint.color = when {
                    statusTarget.freezeTimer > 0f -> android.graphics.Color.rgb(125, 211, 252)
                    statusTarget.isKneeling -> android.graphics.Color.rgb(255, 70, 210)
                    else -> android.graphics.Color.rgb(255, 224, 90)
                }
                drawContext.canvas.nativeCanvas.drawText(label, tx, ty, paint)
            }

            // Floating damage numbers
            for (ft in snapshot.floatingTexts) {
                val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                val fx = ft.x * scaleX + shakeX
                val fy = groundY - ft.y * scaleY + shakeY
                paint.textSize = 27f * ft.scale * scaleY.coerceIn(0.75f, 1.45f)
                paint.style = android.graphics.Paint.Style.STROKE
                paint.strokeWidth = 6.5f
                paint.color = android.graphics.Color.argb((alpha * 235).toInt(), 10, 4, 24)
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

            // Elite white-gold radial burst flash on Ultimate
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
    drawRect(Color(0xFF060212).copy(alpha = ((if (isElite) 0.84f else 0.74f) * intensity).coerceIn(0f, 0.88f)), size = Size(w, h))

    if (isElite) {
        for (i in 0..3) {
            val sx = w * (i * 0.28f + 0.08f)
            drawLine(
                color = GoldCoin.copy(alpha = 0.28f * intensity),
                start = Offset(sx, 0f),
                end = Offset(sx - w * 0.18f, h),
                strokeWidth = 10f * intensity
            )
        }
    }

    when (casterChar) {
        CharacterId.EZA -> {
            // Sky rift + purple chains + giant shadow hand (or armored Dragon Claw for Elite!)
            val rift = Path().apply {
                moveTo(w * 0.5f, 0f)
                lineTo(w * 0.44f, h * 0.26f)
                lineTo(w * 0.56f, h * 0.46f)
                lineTo(targetX, groundY)
            }
            drawPath(rift, ultColor.copy(alpha = 0.65f * intensity), style = Stroke(width = (if (isElite) 50f else 36f) * intensity))
            drawPath(rift, Color.White.copy(alpha = 0.88f * intensity), style = Stroke(width = 6f * intensity))

            val ringR = 60f + progress * w * 0.46f
            drawOval(ultColor.copy(alpha = intensity * 0.9f), Offset(targetX - ringR, groundY - 18f), Size(ringR * 2f, 36f), style = Stroke(width = if (isElite) 12f else 8f))
            if (isElite) {
                drawOval(GoldCoin.copy(alpha = intensity * 0.82f), Offset(targetX - ringR * 0.72f, groundY - 12f), Size(ringR * 1.44f, 24f), style = Stroke(width = 6f))
            }
            val handY = (progress * 1.4f).coerceAtMost(1f) * (groundY - 115f)
            val palmW = if (isElite) 144f else 112f
            val palmH = if (isElite) 104f else 90f
            drawRoundRect((if (isElite) GoldCoin else ultColor).copy(alpha = 0.92f), Offset(targetX - palmW * 0.5f, handY - palmH), Size(palmW, palmH), CornerRadius(20f, 20f))
            drawRoundRect(Color(0xFF14042E), Offset(targetX - palmW * 0.44f, handY - palmH + 8f), Size(palmW * 0.88f, palmH - 16f), CornerRadius(16f, 16f))
            for (i in -2..2) {
                val claw = Path().apply {
                    moveTo(targetX + i * 24f, handY)
                    quadraticTo(targetX + i * 30f, handY + 34f, targetX + i * 18f, handY + 58f)
                }
                drawPath(claw, ultColor, style = Stroke(width = 16f, cap = StrokeCap.Round))
                drawPath(claw, if (isElite) GoldCoin else Color.White.copy(alpha = 0.8f), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
            }
        }
        CharacterId.RAKA -> {
            val beamX = w * progress
            val core = if (isElite) Color.White else GoldCoin
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, ultColor.copy(alpha = 0.88f * intensity), core.copy(alpha = 0.96f * intensity), ultColor.copy(alpha = 0.88f * intensity), Color.Transparent)),
                topLeft = Offset(0f, groundY - 175f),
                size = Size(beamX.coerceAtLeast(180f), 170f)
            )
            // Roaring fire dragon head silhouette leading the wave
            drawCircle(ultColor.copy(alpha = intensity * 0.9f), radius = 78f, center = Offset(beamX, groundY - 82f))
            drawCircle(core.copy(alpha = intensity), radius = 48f, center = Offset(beamX + 12f, groundY - 84f))
        }
        CharacterId.SINTA -> {
            val waveX = progress * (w + 260f) - 120f
            val waveH = if (isElite) 275f else 230f
            val wavePath = Path().apply {
                moveTo(waveX - 260f, groundY)
                quadraticTo(waveX - 130f, groundY - waveH, waveX + 85f, groundY - waveH * 0.84f)
                quadraticTo(waveX + 20f, groundY - 80f, waveX + 130f, groundY)
                close()
            }
            drawPath(wavePath, ultColor.copy(alpha = 0.84f * intensity))
            drawPath(wavePath, (if (isElite) GoldCoin else Color.White).copy(alpha = 0.94f * intensity), style = Stroke(width = 10f))
        }
        CharacterId.BIMO -> {
            for (i in -4..4) {
                val rx = targetX + i * 24f
                val rh = (progress * 1.6f).coerceAtMost(1f) * (165f + sin(i * 2.1f) * 38f)
                drawLine(Color(0xFF1B4332), Offset(rx, groundY), Offset(rx + i * 9f, groundY - rh), strokeWidth = 17f, cap = StrokeCap.Round)
                drawLine(ultColor, Offset(rx, groundY), Offset(rx + i * 9f, groundY - rh), strokeWidth = 6f, cap = StrokeCap.Round)
            }
        }
        CharacterId.DEWI -> {
            val flash = if (sin(animTime * 45f) > 0.15f) 0.42f else 0.14f
            drawRect(ultColor.copy(alpha = flash * intensity), size = Size(w, h))
            for (i in 0..3) {
                val lx = w * (0.2f + i * 0.2f)
                drawLine(Color.White.copy(alpha = intensity * 0.85f), Offset(lx, 0f), Offset(lx + sin(animTime * 30f + i) * 34f, groundY), strokeWidth = 8f)
            }
        }
        CharacterId.TANIA -> {
            // Coiling giant poison snake rings around target!
            for (i in 0..3) {
                val ry = 22f + i * 16f
                val rx = (75f + i * 28f) * (0.65f + 0.35f * progress)
                val cy = groundY - 40f - i * 40f
                val col = if (i % 2 == 0) Color(0xFF42E85E) else Color(0xFFAA4BFF)
                drawOval(col.copy(alpha = intensity * 0.85f), Offset(targetX - rx, cy - ry), Size(rx * 2f, ry * 2f), style = Stroke(width = 16f))
                drawOval(Color.White.copy(alpha = intensity * 0.55f), Offset(targetX - rx, cy - ry), Size(rx * 2f, ry * 2f), style = Stroke(width = 3.5f))
            }
        }
        CharacterId.GILANG -> {
            // Cross-hatched rapid emerald slash storm across the arena!
            for (i in 0..9) {
                val a = i * 36f + animTime * 120f
                val r = 130f + (i % 3) * 65f
                rotate(degrees = a, pivot = Offset(targetX, groundY - 75f)) {
                    drawLine(ultColor.copy(alpha = intensity * 0.88f), Offset(targetX - r, groundY - 75f), Offset(targetX + r, groundY - 75f), strokeWidth = 14f, cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = intensity * 0.92f), Offset(targetX - r * 0.78f, groundY - 75f), Offset(targetX + r * 0.78f, groundY - 75f), strokeWidth = 4f, cap = StrokeCap.Round)
                }
            }
        }
        CharacterId.NADIA -> {
            // Howling blizzard white-cyan vortex
            drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF0A2B4F).copy(alpha = 0.5f * intensity), Color(0xFFD8F6FF).copy(alpha = 0.35f * intensity))), size = Size(w, h))
            for (i in 0..16) {
                val ang = animTime * 7f + i * 0.38f
                val rad = 50f + (i % 5) * 44f
                val sx = targetX + cos(ang) * rad * 1.4f
                val sy = (groundY - 90f) + sin(ang) * rad * 0.65f
                drawCircle(Color.White.copy(alpha = intensity * 0.88f), radius = 6f + (i % 3) * 3f, center = Offset(sx, sy))
            }
        }
        CharacterId.FAJAR -> {
            // Golden magic circle + colossal sky sword drop!
            drawOval(GoldCoin.copy(alpha = intensity * 0.9f), Offset(targetX - 110f, groundY - 18f), Size(220f, 36f), style = Stroke(width = 8f))
            drawOval(Color.White.copy(alpha = intensity * 0.9f), Offset(targetX - 75f, groundY - 12f), Size(150f, 24f), style = Stroke(width = 4f))
            val swordY = (progress * 1.35f).coerceAtMost(1f) * groundY - 40f
            val blade = Path().apply {
                moveTo(targetX - 28f, swordY - 260f)
                lineTo(targetX + 28f, swordY - 260f)
                lineTo(targetX + 22f, swordY - 32f)
                lineTo(targetX, swordY + 12f)
                lineTo(targetX - 22f, swordY - 32f)
                close()
            }
            drawPath(blade, Color(0xFFFFF8D1).copy(alpha = intensity * 0.96f))
            drawPath(blade, GoldCoin.copy(alpha = intensity), style = Stroke(width = 8f))
            drawLine(GoldCoin, Offset(targetX - 80f, swordY - 260f), Offset(targetX + 80f, swordY - 260f), strokeWidth = 18f, cap = StrokeCap.Round)
        }
        CharacterId.KIAN -> {
            // Exploding golden-orange boulder punch shockwave rings!
            for (i in 0..3) {
                val r = (55f + (progress * 380f) + i * 52f) % 420f
                drawCircle(
                    color = (if (i % 2 == 0) Color(0xFFFF7A00) else GoldCoin).copy(alpha = (1f - r / 420f) * intensity * 0.9f),
                    radius = r,
                    center = Offset(targetX, groundY - 72f),
                    style = Stroke(width = 16f)
                )
            }
        }
        CharacterId.NARUTO -> {
            // Massive blue-orange swirling Rasenshuriken vortex burst!
            val cx = targetX
            val cy = groundY - 82f
            val r = 65f + progress * 240f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, Color(0xFF38BDF8), Color(0xFFFF6D00).copy(alpha = 0.65f), Color.Transparent), center = Offset(cx, cy), radius = r),
                radius = r,
                center = Offset(cx, cy)
            )
            rotate(degrees = animTime * 900f, pivot = Offset(cx, cy)) {
                for (i in 0..3) {
                    val a = i * 90f
                    rotate(degrees = a, pivot = Offset(cx, cy)) {
                        drawOval(Color(0xFFCCF2FF).copy(alpha = intensity * 0.95f), Offset(cx - r * 0.72f, cy - 18f), Size(r * 1.44f, 36f), style = Stroke(width = 6f))
                    }
                }
            }
        }
        CharacterId.SASUKE -> {
            // Colossal armored purple Susanoo torso + huge sweeping sword slash across whole screen!
            val sx = w * 0.5f
            val sy = groundY - 160f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFA855F7).copy(alpha = 0.72f * intensity), Color(0xFF3B0764).copy(alpha = 0.35f * intensity), Color.Transparent), center = Offset(sx, sy), radius = 280f),
                radius = 280f,
                center = Offset(sx, sy)
            )
            // Glowing Susanoo eyes
            drawOval(Color(0xFFFFE57F).copy(alpha = intensity), Offset(sx - 44f, sy - 68f), Size(32f, 14f))
            drawOval(Color(0xFFFFE57F).copy(alpha = intensity), Offset(sx + 12f, sy - 68f), Size(32f, 14f))
            // Colossal Susanoo sword arc
            val arcR = 190f + progress * w * 0.35f
            drawArc(
                color = Color(0xFFD8B4FE).copy(alpha = intensity * 0.95f),
                startAngle = -140f + progress * 40f,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(targetX - arcR, groundY - 90f - arcR * 0.65f),
                size = Size(arcR * 2f, arcR * 1.3f),
                style = Stroke(width = 34f * intensity, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = intensity),
                startAngle = -135f + progress * 40f,
                sweepAngle = 190f,
                useCenter = false,
                topLeft = Offset(targetX - arcR, groundY - 90f - arcR * 0.65f),
                size = Size(arcR * 2f, arcR * 1.3f),
                style = Stroke(width = 10f * intensity, cap = StrokeCap.Round)
            )
        }
        CharacterId.SAKURA -> {
            // Violent pink-crimson-teal Byakugo shockwave burst!
            val r = 50f + progress * w * 0.52f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.95f * intensity), Color(0xFFFF6BB5).copy(alpha = 0.85f * intensity), Color(0xFF00F5D4).copy(alpha = 0.4f * intensity), Color.Transparent), center = Offset(targetX, groundY - 40f), radius = r),
                radius = r,
                center = Offset(targetX, groundY - 40f)
            )
            drawOval(Color(0xFF1F0A24).copy(alpha = intensity * 0.9f), Offset(targetX - r * 0.85f, groundY - 24f), Size(r * 1.7f, 48f), style = Stroke(width = 14f))
            drawOval(Color(0xFFFF9BD2).copy(alpha = intensity), Offset(targetX - r * 0.72f, groundY - 18f), Size(r * 1.44f, 36f), style = Stroke(width = 7f))
        }
        else -> {
            // Monster / Boss crimson shock flash
            drawCircle(
                brush = Brush.radialGradient(listOf(ultColor.copy(alpha = 0.75f * intensity), Color.Transparent), center = Offset(targetX, groundY - 60f), radius = 260f),
                radius = 260f,
                center = Offset(targetX, groundY - 60f)
            )
        }
    }
}

private fun DrawScope.drawPoisonPool(pool: PoisonPool, scaleX: Float, groundY: Float, scaleY: Float, animTime: Float, ox: Float, oy: Float) {
    val alpha = (pool.life / pool.maxLife).coerceIn(0f, 1f)
    val cx = pool.x * scaleX + ox
    val rw = 95f * scaleX
    drawOval(Color(0xFF22C55E).copy(alpha = alpha * 0.72f), Offset(cx - rw, groundY + oy - 10f * scaleY), Size(rw * 2f, 22f * scaleY))
    drawOval(Color(0xFFA855F7).copy(alpha = alpha * 0.75f), Offset(cx - rw * 0.65f, groundY + oy - 7f * scaleY), Size(rw * 1.3f, 14f * scaleY))
    for (i in 0..4) {
        val bx = cx + sin(animTime * 4f + i * 1.7f) * rw * 0.65f
        val by = groundY + oy - ((animTime * 35f + i * 14f) % 34f) * scaleY
        drawCircle(Color(0xFF86EFAC).copy(alpha = alpha * 0.85f), radius = 5f * scaleY, center = Offset(bx, by))
    }
}

private fun DrawScope.drawTornado(tor: TornadoEffect, scaleX: Float, groundY: Float, scaleY: Float, animTime: Float, ox: Float, oy: Float) {
    val alpha = (tor.life / tor.maxLife).coerceIn(0f, 1f)
    val cx = tor.x * scaleX + ox
    for (i in 0..6) {
        val frac = i / 6f
        val rx = (22f + frac * 48f) * scaleX
        val ry = 10f * scaleY
        val cy = groundY + oy - (14f + i * 26f) * scaleY
        val sway = sin(animTime * 16f + i * 0.9f) * 10f * scaleX
        drawArc(
            color = (if (i % 2 == 0) tor.color else Color.White).copy(alpha = alpha * (0.9f - frac * 0.25f)),
            startAngle = animTime * 420f + i * 65f,
            sweepAngle = 230f,
            useCenter = false,
            topLeft = Offset(cx + sway - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = (7f + frac * 4f) * scaleY, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawIceWall(wall: IceWallEffect, scaleX: Float, groundY: Float, scaleY: Float, animTime: Float, ox: Float, oy: Float) {
    val alpha = (wall.life / wall.maxLife).coerceIn(0f, 1f)
    val cx = wall.x * scaleX + ox
    val baseY = groundY + oy
    for (i in -2..2) {
        val sx = cx + i * 11f * scaleX
        val h = (95f - kotlin.math.abs(i) * 14f) * scaleY
        val shard = Path().apply {
            moveTo(sx - 9f * scaleX, baseY)
            lineTo(sx, baseY - h)
            lineTo(sx + 9f * scaleX, baseY)
            close()
        }
        drawPath(shard, Color(0xFF38BDF8).copy(alpha = alpha * 0.8f))
        drawPath(shard, Color(0xFFE0F7FF).copy(alpha = alpha * 0.95f), style = Stroke(width = 2.5f))
    }
    if (sin(animTime * 12f) > 0f) {
        drawCircle(Color.White.copy(alpha = alpha * 0.6f), radius = 8f * scaleY, center = Offset(cx, baseY - 62f * scaleY))
    }
}

private fun DrawScope.drawCloneEntity(clone: CloneEntity, scaleX: Float, groundY: Float, scaleY: Float, animTime: Float, ox: Float, oy: Float) {
    val alpha = (clone.life / clone.maxLife).coerceIn(0.25f, 1f)
    val cx = clone.x * scaleX + ox
    val baseY = groundY - clone.y * scaleY + oy
    val u = scaleY.coerceIn(0.65f, 1.35f)
    val f = clone.facing.toFloat()

    // Caca random 50:50 summon -> render ACTUAL character or monster sprite!
    if (clone.kind == "CACA_SUMMON" && clone.summonCharId != null) {
        val fake = com.example.game.FighterState(
            slot = clone.ownerSlot,
            team = clone.ownerTeam,
            characterId = clone.summonCharId,
            monsterId = clone.summonMonsterId,
            skinId = GameData.getDefaultSkin(clone.summonCharId).id,
            auraColor = clone.color,
            scarfColor = clone.color,
            eyeColor = Color.White,
            x = clone.x,
            y = clone.y,
            facing = clone.facing,
            hp = clone.hp,
            maxHp = clone.maxHp,
            action = FighterAction.WALK,
            walkPhase = animTime * 8f,
            hitFlashTimer = clone.hitFlashTimer
        )
        if (clone.summonMonsterId != null) {
            drawMonsterFighter(fake, scaleX, groundY, scaleY, animTime, ox, oy)
        } else {
            drawSegmentedFighter(fake, scaleX, groundY, scaleY, animTime, ox, oy, false)
        }
        // Small HP bar above summon
        val ratio = (clone.hp / clone.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        drawRect(Color.Black.copy(alpha = 0.7f), Offset(cx - 26f * u, baseY - 122f * u), Size(52f * u, 6f * u))
        drawRect(if (clone.controlledTimer > 0f) Color(0xFFE879F9) else Color(0xFF4ADE80), Offset(cx - 26f * u, baseY - 122f * u), Size(52f * u * ratio, 6f * u))
        return
    }

    // Inka Ink Wolf summon!
    if (clone.kind == "INK_WOLF") {
        val bodyCol = Color(0xFF0F172A).copy(alpha = alpha * 0.94f)
        drawOval(bodyCol, Offset(cx - 32f * u, baseY - 46f * u), Size(64f * u, 28f * u))
        drawOval(Color(0xFF818CF8).copy(alpha = alpha), Offset(cx - 32f * u, baseY - 46f * u), Size(64f * u, 28f * u), style = Stroke(width = 3f * u))
        drawCircle(bodyCol, radius = 16f * u, center = Offset(cx + f * 28f * u, baseY - 48f * u))
        drawPath(Path().apply {
            moveTo(cx + f * 18f * u, baseY - 58f * u)
            lineTo(cx + f * 24f * u, baseY - 76f * u)
            lineTo(cx + f * 32f * u, baseY - 58f * u)
            close()
        }, bodyCol)
        drawCircle(Color(0xFF818CF8), radius = 3.5f * u, center = Offset(cx + f * 34f * u, baseY - 50f * u))
        drawLine(bodyCol, Offset(cx - 18f * u, baseY - 22f * u), Offset(cx - 22f * u, baseY), strokeWidth = 7f * u, cap = StrokeCap.Round)
        drawLine(bodyCol, Offset(cx + 18f * u, baseY - 22f * u), Offset(cx + 22f * u, baseY), strokeWidth = 7f * u, cap = StrokeCap.Round)
        return
    }
    // Morva Mini Reaper Angel (flying!)
    if (clone.kind == "MORVA_ANGEL") {
        val wingFlap = sin(animTime * 16f + clone.id) * 14f * u
        drawPath(Path().apply { moveTo(cx, baseY - 12f * u); lineTo(cx - 28f * u, baseY - 26f * u + wingFlap); lineTo(cx - 14f * u, baseY); close() }, Color(0xFF09090B).copy(alpha = 0.9f))
        drawPath(Path().apply { moveTo(cx, baseY - 12f * u); lineTo(cx + 28f * u, baseY - 26f * u + wingFlap); lineTo(cx + 14f * u, baseY); close() }, Color(0xFF09090B).copy(alpha = 0.9f))
        drawCircle(Color(0xFF1F2937), radius = 14f * u, center = Offset(cx, baseY - 14f * u))
        drawCircle(Color(0xFFEF4444), radius = 4f * u, center = Offset(cx + f * 5f * u, baseY - 16f * u))
        drawRect(Color.Black.copy(alpha = 0.65f), Offset(cx - 18f * u, baseY - 38f * u), Size(36f * u, 5f * u))
        drawRect(Color(0xFFEF4444), Offset(cx - 18f * u, baseY - 38f * u), Size(36f * u * (clone.hp / clone.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f), 5f * u))
        return
    }
    // Obito White Zetsu summon
    if (clone.kind == "ZETSU_PUTIH") {
        drawRoundRect(Color(0xFFE2E8F0), Offset(cx - 12f * u, baseY - 62f * u), Size(24f * u, 42f * u), CornerRadius(8f, 8f))
        drawCircle(Color(0xFFF8FAFC), radius = 13f * u, center = Offset(cx, baseY - 74f * u))
        drawCircle(Color(0xFF4ADE80), radius = 15f * u, center = Offset(cx, baseY - 74f * u), style = Stroke(width = 3f * u))
        drawRect(Color.Black.copy(alpha = 0.65f), Offset(cx - 20f * u, baseY - 98f * u), Size(40f * u, 5f * u))
        drawRect(Color(0xFF4ADE80), Offset(cx - 20f * u, baseY - 98f * u), Size(40f * u * (clone.hp / clone.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f), 5f * u))
        return
    }
    // Madara Wood Clone (with optional mini blue Susanoo!)
    if (clone.kind == "MADARA_CLONE") {
        if (clone.miniSusanooTimer > 0f) {
            drawCircle(Color(0xFF3B82F6).copy(alpha = 0.32f), radius = 38f * u, center = Offset(cx, baseY - 46f * u))
            drawCircle(Color(0xFF3B82F6), radius = 38f * u, center = Offset(cx, baseY - 46f * u), style = Stroke(width = 3.5f * u))
        }
        drawRoundRect(Color(0xFF991B1B), Offset(cx - 14f * u, baseY - 66f * u), Size(28f * u, 46f * u), CornerRadius(8f, 8f))
        drawCircle(Color(0xFF1E293B), radius = 13f * u, center = Offset(cx, baseY - 78f * u))
        drawRect(Color.Black.copy(alpha = 0.65f), Offset(cx - 22f * u, baseY - 102f * u), Size(44f * u, 5f * u))
        drawRect(Color(0xFF3B82F6), Offset(cx - 22f * u, baseY - 102f * u), Size(44f * u * (clone.hp / clone.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f), 5f * u))
        return
    }
    // Hashirama Wood Golem (large wooden shield guardian!)
    if (clone.kind == "WOOD_GOLEM") {
        drawRoundRect(Color(0xFF92400E), Offset(cx - 26f * u, baseY - 88f * u), Size(52f * u, 70f * u), CornerRadius(12f, 12f))
        drawCircle(Color(0xFFB45309), radius = 20f * u, center = Offset(cx, baseY - 102f * u))
        drawCircle(Color(0xFF4ADE80), radius = 4f * u, center = Offset(cx + f * 7f * u, baseY - 104f * u))
        drawRect(Color.Black.copy(alpha = 0.7f), Offset(cx - 28f * u, baseY - 130f * u), Size(56f * u, 6f * u))
        drawRect(Color(0xFF4ADE80), Offset(cx - 28f * u, baseY - 130f * u), Size(56f * u * (clone.hp / clone.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f), 6f * u))
        return
    }
    // Jusin Mirror Clone
    if (clone.kind == "JUSIN_CLONE") {
        drawOval(Color(0xFFE2E8F0).copy(alpha = 0.65f * alpha), Offset(cx - 16f * u, baseY - 84f * u), Size(32f * u, 80f * u))
        drawOval(Color(0xFF38BDF8).copy(alpha = alpha), Offset(cx - 16f * u, baseY - 84f * u), Size(32f * u, 80f * u), style = Stroke(width = 3f * u))
        return
    }

    val suitCol = when {
        clone.isKurama -> Color(0xFFFACC15)
        clone.isNaruto -> Color(0xFFFF6D00)
        clone.kind == "KIRA_MIRROR" -> Color(0xFFCBD5E1)
        else -> clone.color
    }
    val headY = baseY - 76f * u
    val hipY = baseY - 34f * u

    drawCircle(clone.color.copy(alpha = alpha * 0.36f), radius = 44f * u, center = Offset(cx, baseY - 46f * u))
    drawLine(suitCol.copy(alpha = alpha * 0.85f), Offset(cx, hipY), Offset(cx + f * 12f * u, baseY - 46f * u), strokeWidth = 10f * u, cap = StrokeCap.Round)
    drawLine(suitCol.copy(alpha = alpha * 0.85f), Offset(cx, hipY), Offset(cx - f * 14f * u, baseY - 4f * u), strokeWidth = 8f * u, cap = StrokeCap.Round)
    drawLine(suitCol.copy(alpha = alpha * 0.85f), Offset(cx, hipY), Offset(cx + f * 14f * u, baseY - 4f * u), strokeWidth = 8f * u, cap = StrokeCap.Round)
    drawLine(suitCol.copy(alpha = alpha * 0.85f), Offset(cx + f * 6f * u, baseY - 58f * u), Offset(cx + f * 38f * u, baseY - 54f * u), strokeWidth = 7f * u, cap = StrokeCap.Round)
    drawCircle(Color(0xFF0E0918).copy(alpha = alpha), radius = 14f * u, center = Offset(cx + f * 4f * u, headY))
    drawCircle(suitCol.copy(alpha = alpha), radius = 14f * u, center = Offset(cx + f * 4f * u, headY), style = Stroke(width = 2.6f * u))
    if (clone.isNaruto) {
        val sp = Path().apply {
            moveTo(cx - 10f * u, headY - 10f * u)
            lineTo(cx + 4f * u, headY - 26f * u)
            lineTo(cx + 18f * u, headY - 10f * u)
            close()
        }
        drawPath(sp, (if (clone.isKurama) Color(0xFFFDE047) else Color(0xFFFFD600)).copy(alpha = alpha))
    }
    if (clone.maxHp > 0f && (clone.kind == "KIRA_MIRROR" || clone.isNaruto)) {
        val ratio = (clone.hp / clone.maxHp).coerceIn(0f, 1f)
        drawRect(Color.Black.copy(alpha = 0.6f), Offset(cx - 20f * u, baseY - 106f * u), Size(40f * u, 5f * u))
        drawRect(suitCol, Offset(cx - 20f * u, baseY - 106f * u), Size(40f * u * ratio, 5f * u))
    }
    if (sin(animTime * 20f) > 0f) {
        drawCircle(Color.White.copy(alpha = alpha * 0.7f), radius = 6f * u, center = Offset(cx + f * 42f * u, baseY - 54f * u))
    }
}

private fun DrawScope.drawChainBind(chain: ChainBindEffect, scaleX: Float, groundY: Float, scaleY: Float, animTime: Float, ox: Float, oy: Float) {
    val alpha = (chain.life / chain.maxLife).coerceIn(0f, 1f)
    val tx = chain.x * scaleX + ox
    val baseY = groundY + oy
    val u = scaleY.coerceIn(0.65f, 1.4f)
    val sway = sin(animTime * 18f) * 3f * u
    val paths = listOf(
        Pair(Offset(tx - 110f * scaleX, baseY + 6f), Offset(tx + 12f * u, baseY - 54f * u + sway)),
        Pair(Offset(tx + 110f * scaleX, baseY + 6f), Offset(tx - 12f * u, baseY - 54f * u - sway)),
        Pair(Offset(tx - 65f * scaleX, baseY + 6f), Offset(tx + 18f * u, baseY - 28f * u)),
        Pair(Offset(tx + 65f * scaleX, baseY + 6f), Offset(tx - 18f * u, baseY - 28f * u))
    )
    for ((a, b) in paths) {
        drawLine(chain.color.copy(alpha = alpha * 0.5f), a, b, strokeWidth = 14f * u, cap = StrokeCap.Round)
        drawLine(chain.color.copy(alpha = alpha), a, b, strokeWidth = 7f * u, cap = StrokeCap.Round)
        // Chain link rings along the line
        for (k in 1..4) {
            val t = k / 5f
            val lx = a.x + (b.x - a.x) * t
            val ly = a.y + (b.y - a.y) * t
            drawOval(Color(0xFFE5A9FF).copy(alpha = alpha), Offset(lx - 7f * u, ly - 5f * u), Size(14f * u, 10f * u), style = Stroke(width = 2.6f * u))
        }
    }
    // Wrapping chain collar around kneeling target
    drawOval(chain.color.copy(alpha = alpha), Offset(tx - 30f * u, baseY - 52f * u), Size(60f * u, 18f * u), style = Stroke(width = 6f * u))
    drawOval(Color(0xFFFFD6FF).copy(alpha = alpha), Offset(tx - 30f * u, baseY - 52f * u), Size(60f * u, 18f * u), style = Stroke(width = 2f * u))
}

private fun DrawScope.drawGroundSpike(spike: GroundSpikeEffect, scaleX: Float, groundY: Float, scaleY: Float, ox: Float, oy: Float) {
    val alpha = (spike.life / spike.maxLife).coerceIn(0f, 1f)
    val t = 1f - alpha
    val rise = (t * 4.5f).coerceAtMost(1f)
    val cx = spike.x * scaleX + ox
    val baseY = groundY + oy
    val u = scaleY.coerceIn(0.65f, 1.4f)
    when (spike.kind) {
        "SWORD" -> {
            val dropY = (1f - rise) * 280f * u
            val p = Path().apply {
                moveTo(cx - 18f * u, baseY - dropY - 190f * u)
                lineTo(cx + 18f * u, baseY - dropY - 190f * u)
                lineTo(cx + 14f * u, baseY - dropY - 22f * u)
                lineTo(cx, baseY - dropY + 4f * u)
                lineTo(cx - 14f * u, baseY - dropY - 22f * u)
                close()
            }
            drawPath(p, Color(0xFFFFF8D1).copy(alpha = alpha))
            drawPath(p, spike.color.copy(alpha = alpha), style = Stroke(width = 5f * u))
            drawLine(GoldCoin.copy(alpha = alpha), Offset(cx - 42f * u, baseY - dropY - 190f * u), Offset(cx + 42f * u, baseY - dropY - 190f * u), strokeWidth = 10f * u, cap = StrokeCap.Round)
        }
        "ICE" -> {
            for (i in -2..2) {
                val sx = cx + i * 24f * scaleX
                val h = (78f - kotlin.math.abs(i) * 14f) * rise * u
                val p = Path().apply {
                    moveTo(sx - 12f * u, baseY)
                    lineTo(sx, baseY - h)
                    lineTo(sx + 12f * u, baseY)
                    close()
                }
                drawPath(p, spike.color.copy(alpha = alpha * 0.85f))
                drawPath(p, Color.White.copy(alpha = alpha), style = Stroke(width = 2.5f))
            }
        }
        "ROOT" -> {
            for (i in -2..2) {
                val rx = cx + i * 18f * scaleX
                val h = (90f + (i % 2) * 20f) * rise * u
                drawLine(Color(0xFF1B4332).copy(alpha = alpha), Offset(rx, baseY), Offset(rx + i * 8f * u, baseY - h), strokeWidth = 12f * u, cap = StrokeCap.Round)
                drawLine(spike.color.copy(alpha = alpha), Offset(rx, baseY), Offset(rx + i * 8f * u, baseY - h), strokeWidth = 4.5f * u, cap = StrokeCap.Round)
            }
        }
        else -> { // ROCK
            for (i in -2..2) {
                val sx = cx + i * 26f * scaleX
                val h = (84f - kotlin.math.abs(i) * 12f) * rise * u
                val p = Path().apply {
                    moveTo(sx - 16f * u, baseY)
                    lineTo(sx - 6f * u, baseY - h)
                    lineTo(sx + 8f * u, baseY - h * 0.85f)
                    lineTo(sx + 16f * u, baseY)
                    close()
                }
                drawPath(p, Color(0xFF57534E).copy(alpha = alpha))
                drawPath(p, spike.color.copy(alpha = alpha), style = Stroke(width = 3.5f * u, join = StrokeJoin.Round))
            }
        }
    }
}

private fun DrawScope.drawGroundCrack(crack: GroundCrack, scaleX: Float, groundY: Float, ox: Float, oy: Float) {
    val alpha = (crack.life / crack.maxLife).coerceIn(0f, 1f)
    val cx = crack.x * scaleX + ox
    val p = Path().apply {
        moveTo(cx - 82f, groundY + oy + 8f)
        lineTo(cx - 34f, groundY + oy - 5f)
        lineTo(cx, groundY + oy + 16f)
        lineTo(cx + 40f, groundY + oy - 3f)
        lineTo(cx + 86f, groundY + oy + 10f)
    }
    drawPath(p, crack.color.copy(alpha = alpha * 0.92f), style = Stroke(width = 5.5f))
    drawPath(p, Color.White.copy(alpha = alpha * 0.72f), style = Stroke(width = 2.2f))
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

private fun DrawScope.drawTwilightSpiritBackdrop(w: Float, h: Float, groundY: Float, animTime: Float) {
    // 1. Muted deep-purple to midnight-blue dusk sky gradient (so bright stickmen & effects pop!)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A1038),
                Color(0xFF28194E),
                Color(0xFF1C234B),
                Color(0xFF131934)
            ),
            startY = 0f,
            endY = groundY
        ),
        size = Size(w, groundY + 8f)
    )

    // 2. Soft dusk horizon mist & subtle spirit moon
    val moonX = w * 0.50f
    val moonY = h * 0.24f
    val moonR = h * 0.14f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF9F8AE6).copy(alpha = 0.20f), Color(0xFF4A3D82).copy(alpha = 0.08f), Color.Transparent),
            center = Offset(moonX, moonY),
            radius = moonR * 3.1f
        ),
        radius = moonR * 3.1f,
        center = Offset(moonX, moonY)
    )
    drawCircle(color = Color(0xFFCBBFF2).copy(alpha = 0.28f), radius = moonR * 0.85f, center = Offset(moonX, moonY))
    drawCircle(color = Color(0xFF241748).copy(alpha = 0.35f), radius = moonR * 0.72f, center = Offset(moonX + moonR * 0.24f, moonY - moonR * 0.14f))

    // 3. Distant floating stone islands (muted dusk silhouette with soft underside & mana wisps)
    fun drawFloatingIsland(cx: Float, cy: Float, iw: Float, ih: Float, bobPhase: Float, withTower: Boolean, withArch: Boolean) {
        val by = cy + sin(animTime * 0.7f + bobPhase) * 4.5f
        val islandPath = Path().apply {
            moveTo(cx - iw * 0.5f, by)
            lineTo(cx + iw * 0.5f, by)
            lineTo(cx + iw * 0.34f, by + ih * 0.42f)
            lineTo(cx + iw * 0.08f, by + ih)
            lineTo(cx - iw * 0.18f, by + ih * 0.62f)
            lineTo(cx - iw * 0.40f, by + ih * 0.35f)
            close()
        }
        drawPath(islandPath, Color(0xFF1A1633).copy(alpha = 0.84f))
        // Subtle glowing moss/rune rim on top
        drawLine(Color(0xFF6B5BA8).copy(alpha = 0.36f), Offset(cx - iw * 0.48f, by), Offset(cx + iw * 0.48f, by), strokeWidth = 2.5f)
        // Tiny mana crystal beneath island
        drawLine(Color(0xFF56C9E6).copy(alpha = 0.26f), Offset(cx + iw * 0.08f, by + ih * 0.85f), Offset(cx + iw * 0.08f, by + ih + 10f), strokeWidth = 2.5f, cap = StrokeCap.Round)

        if (withTower) {
            val tw = iw * 0.22f
            val th = ih * 1.45f
            val spire = Path().apply {
                moveTo(cx - tw * 0.5f, by)
                lineTo(cx - tw * 0.28f, by - th * 0.68f)
                lineTo(cx, by - th)
                lineTo(cx + tw * 0.28f, by - th * 0.68f)
                lineTo(cx + tw * 0.5f, by)
                close()
            }
            drawPath(spire, Color(0xFF3A4982).copy(alpha = 0.72f))
            drawLine(Color(0xFF7AD7F0).copy(alpha = 0.42f), Offset(cx, by - th), Offset(cx, by - th * 0.25f), strokeWidth = 2f)
        }
        if (withArch) {
            val aw = iw * 0.46f
            val ah = ih * 0.95f
            drawRect(Color(0xFF231D40).copy(alpha = 0.82f), Offset(cx - aw * 0.5f, by - ah), Size(aw * 0.22f, ah))
            drawRect(Color(0xFF231D40).copy(alpha = 0.82f), Offset(cx + aw * 0.28f, by - ah), Size(aw * 0.22f, ah))
            drawRect(Color(0xFF2A224B).copy(alpha = 0.82f), Offset(cx - aw * 0.62f, by - ah - 7f), Size(aw * 1.24f, 8f))
            // Faint archway glow
            drawLine(Color(0xFF9F7AEA).copy(alpha = 0.28f), Offset(cx - aw * 0.3f, by - ah + 4f), Offset(cx + aw * 0.3f, by - ah + 4f), strokeWidth = 2f)
        }
    }

    drawFloatingIsland(w * 0.16f, h * 0.26f, w * 0.13f, h * 0.09f, 0.2f, withTower = true, withArch = false)
    drawFloatingIsland(w * 0.83f, h * 0.22f, w * 0.14f, h * 0.10f, 1.8f, withTower = true, withArch = false)
    drawFloatingIsland(w * 0.34f, h * 0.36f, w * 0.10f, h * 0.07f, 3.1f, withTower = false, withArch = true)
    drawFloatingIsland(w * 0.67f, h * 0.33f, w * 0.09f, h * 0.06f, 4.4f, withTower = false, withArch = false)

    // 4. Distant ruined magic temple silhouette along the horizon
    val ridge = Path().apply {
        moveTo(0f, groundY)
        lineTo(0f, h * 0.58f)
        lineTo(w * 0.12f, h * 0.50f)
        lineTo(w * 0.24f, h * 0.59f)
        lineTo(w * 0.38f, h * 0.48f)
        lineTo(w * 0.50f, h * 0.44f)
        lineTo(w * 0.62f, h * 0.49f)
        lineTo(w * 0.78f, h * 0.56f)
        lineTo(w * 0.90f, h * 0.47f)
        lineTo(w, h * 0.55f)
        lineTo(w, groundY)
        close()
    }
    drawPath(ridge, Color(0xFF14112A).copy(alpha = 0.78f))

    // Distant central ruined temple columns & arched portal
    val tCx = w * 0.50f
    val tW = w * 0.24f
    val tH = h * 0.24f
    drawArc(
        color = Color(0xFF231B45).copy(alpha = 0.75f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(tCx - tW * 0.38f, groundY - tH * 1.15f),
        size = Size(tW * 0.76f, tH * 1.15f),
        style = Stroke(width = 14f)
    )
    drawRect(Color(0xFF1F183D).copy(alpha = 0.75f), Offset(tCx - tW * 0.44f, groundY - tH * 0.9f), Size(14f, tH * 0.9f))
    drawRect(Color(0xFF1F183D).copy(alpha = 0.75f), Offset(tCx + tW * 0.44f - 14f, groundY - tH * 0.76f), Size(14f, tH * 0.76f))
    // Subtle pulsing portal mist
    val portalPulse = 0.10f + 0.05f * sin(animTime * 1.6f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF8B5CF6).copy(alpha = portalPulse), Color.Transparent),
            center = Offset(tCx, groundY - tH * 0.48f),
            radius = tW * 0.45f
        ),
        radius = tW * 0.45f,
        center = Offset(tCx, groundY - tH * 0.48f)
    )

    // 5. Flanking cracked rune stone pillars
    val pillarPositions = listOf(0.08f, 0.23f, 0.77f, 0.92f)
    val pillarHeights = listOf(0.31f, 0.22f, 0.24f, 0.30f)
    val runePulse = 0.32f + 0.18f * sin(animTime * 2.1f)
    pillarPositions.forEachIndexed { idx, fx ->
        val px = w * fx
        val pw = (if (idx == 0 || idx == 3) 26f else 20f)
        val ph = h * pillarHeights[idx]
        val col = Color(0xFF1F1A3B).copy(alpha = 0.90f)
        drawRoundRect(col, Offset(px - pw * 0.5f, groundY - ph), Size(pw, ph), CornerRadius(3f, 3f))
        // Cracked diagonal notch
        drawLine(Color(0xFF0E0B20), Offset(px - pw * 0.4f, groundY - ph * 0.58f), Offset(px + pw * 0.2f, groundY - ph * 0.48f), strokeWidth = 2.4f)
        // Subtle glowing vertical rune line
        drawLine(
            color = (if (idx % 2 == 0) Color(0xFF7C3AED) else Color(0xFF38BDF8)).copy(alpha = runePulse),
            start = Offset(px, groundY - ph * 0.80f),
            end = Offset(px, groundY - ph * 0.20f),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )
    }

    // 6. Lightweight drifting spirit fireflies / mana motes (22 deterministic particles, zero alloc)
    for (i in 0 until 22) {
        val seed = i * 1.73f
        val baseX = ((i * 0.047f + 0.03f) + sin(animTime * 0.45f + seed) * 0.025f).coerceIn(0.01f, 0.99f)
        val drift = (animTime * (0.018f + (i % 4) * 0.006f) + i * 0.19f) % 1f
        val x = w * baseX
        val y = groundY * (1f - drift * 0.92f)
        val alpha = sin(drift * PI.toFloat()).coerceIn(0f, 1f) * (0.35f + 0.25f * sin(animTime * 3f + seed))
        val col = when (i % 3) {
            0 -> Color(0xFFA78BFA)
            1 -> Color(0xFF67E8F9)
            else -> Color(0xFFE9D5FF)
        }
        val r = 2.2f + (i % 3) * 1.1f
        drawCircle(col.copy(alpha = alpha * 0.45f), radius = r * 2.4f, center = Offset(x, y))
        drawCircle(Color.White.copy(alpha = alpha * 0.85f), radius = r * 0.65f, center = Offset(x, y))
    }

    // Soft horizon fog layer to push background back
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xFF281D4D).copy(alpha = 0.28f), Color(0xFF150F2E).copy(alpha = 0.56f)),
            startY = h * 0.52f,
            endY = groundY
        ),
        topLeft = Offset(0f, h * 0.52f),
        size = Size(w, groundY - h * 0.52f)
    )
}

private fun DrawScope.drawTwilightSpiritFloor(
    w: Float,
    h: Float,
    groundY: Float,
    animTime: Float,
    ultActive: Boolean,
    ultColor: Color
) {
    val floorH = h - groundY + 10f
    // Textured arcane stone floor base
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF261E44),
                Color(0xFF1A1332),
                Color(0xFF0E091E)
            ),
            startY = groundY - 6f,
            endY = h
        ),
        topLeft = Offset(0f, groundY - 6f),
        size = Size(w, floorH)
    )

    // Perspective stone tile seams
    val seamCol = Color(0xFF3E3168).copy(alpha = 0.42f)
    for (i in -6..6) {
        val topX = w * 0.5f + i * (w * 0.068f)
        val botX = w * 0.5f + i * (w * 0.145f)
        drawLine(seamCol, Offset(topX, groundY), Offset(botX, h), strokeWidth = 1.6f)
    }
    drawLine(seamCol.copy(alpha = 0.34f), Offset(0f, groundY + floorH * 0.30f), Offset(w, groundY + floorH * 0.30f), strokeWidth = 1.4f)
    drawLine(seamCol.copy(alpha = 0.28f), Offset(0f, groundY + floorH * 0.64f), Offset(w, groundY + floorH * 0.64f), strokeWidth = 1.4f)

    // Glowing arcane floor rune circle in perspective
    val runeCol = if (ultActive) ultColor else Color(0xFF8B5CF6)
    val glowAlpha = if (ultActive) 0.72f else (0.34f + 0.12f * sin(animTime * 2.2f))
    val cx = w * 0.5f
    val cy = groundY + floorH * 0.28f
    val rx = w * 0.34f
    val ry = floorH * 0.28f
    drawOval(runeCol.copy(alpha = glowAlpha * 0.22f), Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f))
    drawOval(runeCol.copy(alpha = glowAlpha), Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = Stroke(width = 3f))
    drawOval(Color(0xFF38BDF8).copy(alpha = glowAlpha * 0.78f), Offset(cx - rx * 0.76f, cy - ry * 0.76f), Size(rx * 1.52f, ry * 1.52f), style = Stroke(width = 2f))
    // Rotating rune ticks along ellipse
    for (i in 0 until 12) {
        val ang = animTime * 0.35f + i * (PI.toFloat() * 2f / 12f)
        val px = cx + cos(ang) * rx * 0.88f
        val py = cy + sin(ang) * ry * 0.88f
        drawCircle(runeCol.copy(alpha = glowAlpha * 0.9f), radius = 3.2f, center = Offset(px, py))
    }

    // Glowing recessed edge line
    drawLine(
        color = runeCol.copy(alpha = if (ultActive) 0.95f else 0.55f),
        start = Offset(0f, groundY),
        end = Offset(w, groundY),
        strokeWidth = 3f
    )
    drawLine(
        color = Color(0xFF93C5FD).copy(alpha = 0.25f),
        start = Offset(0f, groundY + 2f),
        end = Offset(w, groundY + 2f),
        strokeWidth = 1.5f
    )

    // Small glowing crystals sprouting near arena edges
    val crystalSpots = listOf(0.05f, 0.14f, 0.86f, 0.95f)
    crystalSpots.forEachIndexed { idx, fx ->
        val bx = w * fx
        val by = groundY + 2f
        val ch = if (idx == 0 || idx == 3) 22f else 15f
        val cCol = if (idx % 2 == 0) Color(0xFF38BDF8) else Color(0xFFA855F7)
        val shard = Path().apply {
            moveTo(bx - 7f, by)
            lineTo(bx - 2f, by - ch)
            lineTo(bx + 7f, by)
            close()
        }
        drawPath(shard, cCol.copy(alpha = 0.72f))
        drawPath(shard, Color.White.copy(alpha = 0.55f), style = Stroke(width = 1.4f))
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
    val dir = if (pr.vx >= 0f) 1f else -1f
    when (pr.kind) {
        ProjectileKind.BOOK -> {
            rotate(degrees = pr.phase * 140f, pivot = Offset(cx, cy)) {
                drawRoundRect(Color(0xFFD94A27), Offset(cx - 12f, cy - 14f), Size(24f, 28f), CornerRadius(3f, 3f))
                drawRect(Color(0xFFFFF4DC), Offset(cx - 8f, cy - 12f), Size(18f, 24f))
            }
        }
        ProjectileKind.SPIRIT_ORB -> {
            drawCircle(brush = Brush.radialGradient(listOf(pr.color.copy(alpha = 0.85f), Color.Transparent), center = Offset(cx, cy), radius = r * 2.2f), radius = r * 2.2f, center = Offset(cx, cy))
            drawCircle(pr.color, radius = r, center = Offset(cx, cy))
            drawCircle(Color.White, radius = r * 0.45f, center = Offset(cx, cy))
        }
        ProjectileKind.WATER_ARROW -> {
            val arrow = Path().apply {
                moveTo(cx + dir * r * 1.9f, cy)
                lineTo(cx - dir * r * 1.2f, cy - r * 0.6f)
                lineTo(cx - dir * r * 0.6f, cy)
                lineTo(cx - dir * r * 1.2f, cy + r * 0.6f)
                close()
            }
            drawPath(arrow, pr.color)
            drawPath(arrow, Color.White.copy(alpha = 0.85f), style = Stroke(width = 2.5f))
        }
        ProjectileKind.SHARP_LEAF -> {
            rotate(degrees = animTime * 540f + pr.phase * 57f, pivot = Offset(cx, cy)) {
                val leaf = Path().apply {
                    moveTo(cx - r * 1.5f, cy)
                    quadraticTo(cx, cy - r * 0.9f, cx + r * 1.5f, cy)
                    quadraticTo(cx, cy + r * 0.9f, cx - r * 1.5f, cy)
                    close()
                }
                drawPath(leaf, pr.color)
                drawPath(leaf, Color.White.copy(alpha = 0.7f), style = Stroke(width = 2f))
            }
        }
        ProjectileKind.LIGHTNING_ORB -> {
            val pulse = 1f + sin(animTime * 28f) * 0.14f
            drawCircle(brush = Brush.radialGradient(listOf(pr.color.copy(alpha = 0.88f), Color.Transparent), center = Offset(cx, cy), radius = r * 2.3f * pulse), radius = r * 2.3f * pulse, center = Offset(cx, cy))
            drawCircle(pr.color, radius = r * pulse, center = Offset(cx, cy))
            drawCircle(Color.White, radius = r * 0.55f, center = Offset(cx, cy))
        }
        ProjectileKind.WIND_CLAW -> {
            for (i in -1..1) {
                drawArc(
                    color = if (i == 0) Color.White else pr.color,
                    startAngle = if (dir > 0) -55f else 125f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.4f + i * 6f, cy - r * 1.2f + i * 8f),
                    size = Size(r * 2.8f, r * 2.4f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }
        }
        ProjectileKind.ICE_WAVE -> {
            val wave = Path().apply {
                moveTo(cx + dir * r * 1.8f, cy)
                lineTo(cx - dir * r * 1.1f, cy - r * 1.1f)
                lineTo(cx - dir * r * 0.3f, cy)
                lineTo(cx - dir * r * 1.1f, cy + r * 1.1f)
                close()
            }
            drawPath(wave, pr.color.copy(alpha = 0.88f))
            drawPath(wave, Color.White, style = Stroke(width = 3f))
        }
        ProjectileKind.LIGHT_SLASH -> {
            drawArc(
                color = pr.color,
                startAngle = if (dir > 0) -70f else 110f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - r * 1.6f, cy - r * 1.8f),
                size = Size(r * 3.2f, r * 3.6f),
                style = Stroke(width = 14f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White,
                startAngle = if (dir > 0) -60f else 120f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(cx - r * 1.6f, cy - r * 1.8f),
                size = Size(r * 3.2f, r * 3.6f),
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
        }
        ProjectileKind.RASENGAN -> {
            drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color(0xFF38BDF8), pr.color.copy(alpha = 0.25f), Color.Transparent), center = Offset(cx, cy), radius = r * 2.2f), radius = r * 2.2f, center = Offset(cx, cy))
            rotate(degrees = animTime * 900f, pivot = Offset(cx, cy)) {
                drawArc(Color.White, 0f, 200f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(width = 4f, cap = StrokeCap.Round))
                drawArc(Color(0xFF93C5FD), 180f, 150f, false, Offset(cx - r * 0.7f, cy - r * 0.7f), Size(r * 1.4f, r * 1.4f), style = Stroke(width = 3f, cap = StrokeCap.Round))
            }
        }
        ProjectileKind.GIANT_SHURIKEN, ProjectileKind.SHURIKEN -> {
            val spin = animTime * (if (pr.kind == ProjectileKind.GIANT_SHURIKEN) 880f else 1100f)
            rotate(degrees = spin, pivot = Offset(cx, cy)) {
                for (i in 0..3) {
                    rotate(degrees = i * 90f, pivot = Offset(cx, cy)) {
                        val blade = Path().apply {
                            moveTo(cx, cy)
                            lineTo(cx + r * 0.35f, cy - r * 0.35f)
                            lineTo(cx + r * 1.5f, cy)
                            lineTo(cx + r * 0.35f, cy + r * 0.35f)
                            close()
                        }
                        drawPath(blade, if (pr.kind == ProjectileKind.GIANT_SHURIKEN) pr.color else Color(0xFFE2E8F0))
                        drawPath(blade, Color.White, style = Stroke(width = 2f))
                    }
                }
                drawCircle(Color(0xFF0F172A), radius = r * 0.28f, center = Offset(cx, cy))
            }
        }
        ProjectileKind.RASENSHURIKEN -> {
            drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color(0xFF38BDF8), Color(0xFFFF6D00).copy(alpha = 0.6f), Color.Transparent), center = Offset(cx, cy), radius = r * 2.5f), radius = r * 2.5f, center = Offset(cx, cy))
            rotate(degrees = animTime * 1100f, pivot = Offset(cx, cy)) {
                for (i in 0..3) {
                    rotate(degrees = i * 90f, pivot = Offset(cx, cy)) {
                        drawOval(Color(0xFFCCF2FF), Offset(cx - r * 1.7f, cy - r * 0.36f), Size(r * 3.4f, r * 0.72f), style = Stroke(width = 5f))
                    }
                }
            }
            drawCircle(Color.White, radius = r * 0.68f, center = Offset(cx, cy))
        }
        ProjectileKind.BIJUU_RASENGAN -> {
            drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color(0xFFFACC15), Color(0xFFFF6D00).copy(alpha = 0.65f), Color.Transparent), center = Offset(cx, cy), radius = r * 2.5f), radius = r * 2.5f, center = Offset(cx, cy))
            rotate(degrees = animTime * 1100f, pivot = Offset(cx, cy)) {
                drawArc(Color.White, 0f, 220f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
        }
        ProjectileKind.SOUND_WAVE -> {
            for (i in 0..2) {
                drawArc(pr.color.copy(alpha = 0.9f - i * 0.25f), if (dir > 0) -60f else 120f, 120f, false, Offset(cx - (r + i * 10f), cy - (r + i * 10f)), Size((r + i * 10f) * 2f, (r + i * 10f) * 2f), style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
        }
        ProjectileKind.IRON_SHARD -> {
            val p = Path().apply {
                moveTo(cx + dir * r * 1.4f, cy)
                lineTo(cx - dir * r, cy - r * 0.7f)
                lineTo(cx - dir * r, cy + r * 0.7f)
                close()
            }
            drawPath(p, Color(0xFF94A3B8))
            drawPath(p, Color.White, style = Stroke(width = 2f))
        }
        ProjectileKind.SAND_BLAST -> {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFDE047), Color(0xFFD97706).copy(alpha = 0.6f), Color.Transparent), center = Offset(cx, cy), radius = r * 1.9f), radius = r * 1.9f, center = Offset(cx, cy))
        }
        ProjectileKind.INK_SLASH -> {
            drawArc(Color(0xFF0F172A), if (dir > 0) -75f else 105f, 150f, false, Offset(cx - r * 1.5f, cy - r * 1.5f), Size(r * 3f, r * 3f), style = Stroke(width = 16f, cap = StrokeCap.Round))
            drawArc(Color(0xFF818CF8), if (dir > 0) -65f else 115f, 130f, false, Offset(cx - r * 1.5f, cy - r * 1.5f), Size(r * 3f, r * 3f), style = Stroke(width = 5f, cap = StrokeCap.Round))
        }
        ProjectileKind.THREAD_SHOT -> {
            drawLine(pr.color, Offset(cx - dir * r * 1.8f, cy), Offset(cx + dir * r * 1.8f, cy), strokeWidth = 4f, cap = StrokeCap.Round)
        }
        ProjectileKind.CAPSULE -> {
            drawCircle(Color(0xFFFACC15), radius = r, center = Offset(cx, cy))
            drawArc(Color(0xFF38BDF8), 180f, 180f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
            drawCircle(Color.White, radius = r, center = Offset(cx, cy), style = Stroke(width = 2.2f))
        }
        ProjectileKind.MIRROR_SHARD -> {
            rotate(degrees = animTime * 420f, pivot = Offset(cx, cy)) {
                val p = Path().apply { moveTo(cx, cy - r * 1.3f); lineTo(cx + r * 0.8f, cy); lineTo(cx, cy + r * 1.3f); lineTo(cx - r * 0.8f, cy); close() }
                drawPath(p, Color(0xFFE0F2FE))
                drawPath(p, Color(0xFF38BDF8), style = Stroke(width = 2.5f))
            }
        }
        ProjectileKind.BAKUFU_FIRE -> {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFEA00), Color(0xFFFF4D00), Color.Transparent), center = Offset(cx, cy), radius = r * 2.1f), radius = r * 2.1f, center = Offset(cx, cy))
            drawCircle(Color(0xFFFF4D00), radius = r, center = Offset(cx, cy), style = Stroke(width = 5f))
        }
        ProjectileKind.GUDODAMA_ORB -> {
            drawCircle(Color(0xFF09090B), radius = r, center = Offset(cx, cy))
            drawCircle(Color.White, radius = r, center = Offset(cx, cy), style = Stroke(width = 2.8f))
        }
        ProjectileKind.KAMUI_SHURIKEN -> {
            rotate(degrees = animTime * 720f, pivot = Offset(cx, cy)) {
                for (i in 0..3) {
                    rotate(degrees = i * 90f, pivot = Offset(cx, cy)) {
                        drawPath(Path().apply { moveTo(cx, cy); lineTo(cx + r * 1.5f, cy - r * 0.35f); lineTo(cx + r * 0.6f, cy + r * 0.3f); close() }, Color(0xFF38BDF8))
                    }
                }
                drawCircle(Color(0xFF09090B), radius = r * 0.4f, center = Offset(cx, cy))
            }
        }
        ProjectileKind.WOOD_DRAGON_HEAD, ProjectileKind.SEAL_CHAIN_PROJ -> {
            drawCircle(pr.color, radius = r, center = Offset(cx, cy))
            drawCircle(Color.White, radius = r * 0.45f, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawBeamEffect(beam: BeamEffect, scaleX: Float, groundY: Float, scaleY: Float, animTime: Float, ox: Float, oy: Float) {
    val alpha = (beam.life / beam.maxLife).coerceIn(0f, 1f)
    val start = Offset(beam.x1 * scaleX + ox, groundY - beam.y1 * scaleY + oy)
    val end = Offset(beam.x2 * scaleX + ox, groundY - beam.y2 * scaleY + oy)
    if (beam.isWhip) {
        val midX = (start.x + end.x) * 0.5f
        val midY = (start.y + end.y) * 0.5f + sin(animTime * 36f) * 32f * scaleY
        val p = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(midX, midY, end.x, end.y)
        }
        drawPath(p, beam.color.copy(alpha = alpha * 0.85f), style = Stroke(width = beam.width * scaleY * (0.4f + 0.6f * alpha), cap = StrokeCap.Round))
        drawPath(p, Color(0xFFD8FFB8).copy(alpha = alpha), style = Stroke(width = beam.width * 0.32f * scaleY * alpha, cap = StrokeCap.Round))
        drawCircle(Color(0xFFA855F7).copy(alpha = alpha), radius = 14f * scaleY, center = end)
    } else {
        drawLine(beam.color.copy(alpha = alpha * 0.85f), start, end, strokeWidth = beam.width * scaleY * (0.5f + 0.5f * alpha), cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = alpha * 0.95f), start, end, strokeWidth = beam.width * 0.34f * scaleY * alpha, cap = StrokeCap.Round)
    }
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
    val alpha = (slash.life / slash.maxLife).coerceIn(0f, 1f)
    val t = 1f - alpha
    val cx = slash.x * scaleX + ox
    val cy = groundY - slash.y * scaleY + oy
    val mult = slash.scale * scaleY
    val r = (if (slash.isUltimate) 155f + t * 110f else if (slash.isKick) 88f + t * 38f else 64f + t * 28f) * mult
    val startA = if (slash.facing == 1) -78f else 102f

    when (slash.style) {
        "CROSS" -> {
            for (deg in listOf(-35f, 35f)) {
                rotate(degrees = deg, pivot = Offset(cx, cy)) {
                    drawLine(slash.color.copy(alpha = alpha * 0.85f), Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 18f * alpha, cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = alpha), Offset(cx - r * 0.82f, cy), Offset(cx + r * 0.82f, cy), strokeWidth = 6f * alpha, cap = StrokeCap.Round)
                }
            }
        }
        "CLAW" -> {
            for (i in -1..1) {
                drawArc(
                    color = slash.color.copy(alpha = alpha * 0.9f),
                    startAngle = startA,
                    sweepAngle = 152f,
                    useCenter = false,
                    topLeft = Offset(cx - r + i * 9f, cy - r * 0.7f + i * 14f),
                    size = Size(r * 2f, r * 1.4f),
                    style = Stroke(width = (10f + (1 - kotlin.math.abs(i)) * 4f) * alpha, cap = StrokeCap.Round)
                )
            }
            drawArc(
                color = Color.White.copy(alpha = alpha * 0.88f),
                startAngle = startA + 10f,
                sweepAngle = 132f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r * 0.7f),
                size = Size(r * 2f, r * 1.4f),
                style = Stroke(width = 4.5f * alpha, cap = StrokeCap.Round)
            )
        }
        "FIST" -> {
            drawCircle(slash.color.copy(alpha = alpha * 0.35f), radius = r * 0.88f, center = Offset(cx, cy))
            drawCircle(slash.color.copy(alpha = alpha), radius = r * 0.88f, center = Offset(cx, cy), style = Stroke(width = 16f * alpha))
            drawCircle(Color.White.copy(alpha = alpha), radius = r * 0.65f, center = Offset(cx, cy), style = Stroke(width = 5f * alpha))
        }
        else -> {
            // Wide glowing tapered arc with lingering white inner core!
            val glowW = (if (slash.isUltimate) 42f else if (slash.isKick) 26f else 18f) * alpha
            val coreW = (if (slash.isUltimate) 12f else if (slash.isKick) 7f else 5f) * alpha
            drawArc(
                color = slash.color.copy(alpha = alpha * 0.38f),
                startAngle = startA - 8f,
                sweepAngle = 172f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r * 0.72f),
                size = Size(r * 2f, r * 1.44f),
                style = Stroke(width = glowW * 1.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = slash.color.copy(alpha = alpha * 0.94f),
                startAngle = startA,
                sweepAngle = 156f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r * 0.72f),
                size = Size(r * 2f, r * 1.44f),
                style = Stroke(width = glowW, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = alpha * 0.96f),
                startAngle = startA + 12f,
                sweepAngle = 132f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r * 0.72f),
                size = Size(r * 2f, r * 1.44f),
                style = Stroke(width = coreW, cap = StrokeCap.Round)
            )
        }
    }
}
