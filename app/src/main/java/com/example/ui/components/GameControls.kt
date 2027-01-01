package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CharacterId
import com.example.game.CustomUiConfig
import com.example.game.SkillDef
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextWhite
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class LiveControlState(
    val moveX: Float = 0f,
    val jumpHeld: Boolean = false,
    val crouchHeld: Boolean = false,
    val blockHeld: Boolean = false,
    val punchHeld: Boolean = false,
    val kickHeld: Boolean = false,
    val ultHeld: Boolean = false
)

/**
 * Analog Joystick on bottom-left styled with an arcane rune ring.
 * - Drag Left/Right: Walk
 * - Drag Up: Jump
 * - Drag Down: Crouch / Block
 * - Double quick swipe Left/Right: Dash (1s cooldown enforced by engine)
 */
@Composable
fun AnalogJoystick(
    onMoveChange: (moveX: Float, jump: Boolean, crouch: Boolean) -> Unit,
    onDash: (dir: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var lastTapDir by remember { mutableStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastDragDir by remember { mutableStateOf(0) }

    Box(
        modifier = modifier
            .size(126.dp)
            .testTag("analog_joystick")
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.36f
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val rel = startOffset - center
                        val dist = hypot(rel.x, rel.y).coerceAtLeast(1f)
                        val clamped = if (dist > maxRadius) rel * (maxRadius / dist) else rel
                        knobOffset = clamped
                        val nx = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                        val ny = (clamped.y / maxRadius).coerceIn(-1f, 1f)
                        val dir = if (nx > 0.45f) 1 else if (nx < -0.45f) -1 else 0
                        val now = System.currentTimeMillis()
                        if (dir != 0 && dir == lastTapDir && now - lastTapTime < 340L) {
                            onDash(dir)
                            lastTapTime = 0L
                        } else if (dir != 0) {
                            lastTapDir = dir
                            lastTapTime = now
                        }
                        lastDragDir = dir
                        onMoveChange(nx, ny < -0.52f, ny > 0.52f)
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        lastDragDir = 0
                        onMoveChange(0f, false, false)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        lastDragDir = 0
                        onMoveChange(0f, false, false)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y).coerceAtLeast(1f)
                        val clamped = if (dist > maxRadius) raw * (maxRadius / dist) else raw
                        knobOffset = clamped
                        val nx = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                        val ny = (clamped.y / maxRadius).coerceIn(-1f, 1f)
                        val dir = if (nx > 0.65f) 1 else if (nx < -0.65f) -1 else 0
                        if (dir != 0 && dir != lastDragDir && abs(dragAmount.x) > 10f) {
                            val now = System.currentTimeMillis()
                            if (dir == lastTapDir && now - lastTapTime < 340L) {
                                onDash(dir)
                                lastTapTime = 0L
                            } else {
                                lastTapDir = dir
                                lastTapTime = now
                            }
                            lastDragDir = dir
                        }
                        onMoveChange(nx, ny < -0.52f, ny > 0.52f)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.width * 0.45f
            drawCircle(color = Color(0xFF140B29).copy(alpha = 0.66f), radius = r, center = c)
            drawRuneFrame(c, r, EzaPurpleBright.copy(alpha = 0.72f), active = true, tickCount = 8)
            val knobCenter = c + knobOffset
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFC4B5FD).copy(alpha = 0.92f), EzaPurple.copy(alpha = 0.80f)),
                    center = knobCenter,
                    radius = r * 0.44f
                ),
                radius = r * 0.40f,
                center = knobCenter
            )
            drawCircle(Color.White.copy(alpha = 0.78f), radius = r * 0.40f, center = knobCenter, style = Stroke(width = 2.4f))
        }
    }
}

@Composable
fun ActionCluster1P(
    energyReady: Boolean,
    ultimateColor: Color,
    characterId: CharacterId = CharacterId.EZA,
    skills: List<SkillDef> = emptyList(),
    s1Cooldown: Float = 0f,
    s2Cooldown: Float = 0f,
    s3Cooldown: Float = 0f,
    onSkill1: () -> Unit = {},
    onSkill2: () -> Unit = {},
    onSkill3: () -> Unit = {},
    onPunch: () -> Unit,
    onKick: () -> Unit,
    onBlockChange: (Boolean) -> Unit,
    onJump: () -> Unit = {},
    onUltimate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ult_fx")
    val ultScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (energyReady) 1.10f else 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "ult_scale"
    )
    val flamePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "ult_flame_phase"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left sub-cluster: Skill 3 & 2 on top, Lompat & Skill 1 on bottom (zero overlap, wide arena!)
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (skills.size >= 3) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RuneSkillButton(
                        characterId = characterId,
                        slot = 3,
                        contentDesc = skills[2].name,
                        cooldownRemaining = s3Cooldown,
                        size = 60.dp,
                        testTag = "btn_skill_3",
                        onClick = onSkill3
                    )
                    RuneSkillButton(
                        characterId = characterId,
                        slot = 2,
                        contentDesc = skills[1].name,
                        cooldownRemaining = s2Cooldown,
                        size = 60.dp,
                        testTag = "btn_skill_2",
                        onClick = onSkill2
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                RuneBasicTapButton(
                    label = "Lompat",
                    accentColor = Color(0xFF2DD4BF),
                    size = 48.dp,
                    testTag = "btn_jump",
                    onClick = onJump,
                    drawIcon = { c, r, col -> drawUpArrowIcon(c, r, col) }
                )
                if (skills.isNotEmpty()) {
                    RuneSkillButton(
                        characterId = characterId,
                        slot = 1,
                        contentDesc = skills[0].name,
                        cooldownRemaining = s1Cooldown,
                        size = 60.dp,
                        testTag = "btn_skill_1",
                        onClick = onSkill1
                    )
                }
            }
        }

        // Right core cluster: Blok + glowing flaming Ulti on top, Pukul (56dp) + Tendang (56dp) on bottom
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                RuneBlockHoldButton(
                    size = 48.dp,
                    accentColor = SintaCyan,
                    testTag = "btn_block",
                    onPressChange = onBlockChange
                )
                RuneUltButton(
                    characterId = characterId,
                    energyReady = energyReady,
                    accentColor = if (energyReady) skillIconColor(characterId, 4) else Color(0xFF64748B),
                    fallbackColor = ultimateColor,
                    size = 62.dp,
                    pulseScale = ultScale,
                    flamePhase = flamePhase,
                    testTag = "btn_ultimate",
                    onClick = onUltimate
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RuneBasicTapButton(
                    label = "Pukul",
                    accentColor = Color(0xFFFF6E40),
                    size = 56.dp,
                    testTag = "btn_punch",
                    onClick = onPunch,
                    drawIcon = { c, r, col -> drawFistIcon(c, r, col) }
                )
                RuneBasicTapButton(
                    label = "Tendang",
                    accentColor = GoldCoin,
                    size = 56.dp,
                    testTag = "btn_kick",
                    onClick = onKick,
                    drawIcon = { c, r, col -> drawKickFootIcon(c, r, col) }
                )
            }
        }
    }
}

@Composable
internal fun RuneSkillButton(
    characterId: CharacterId,
    slot: Int,
    contentDesc: String,
    cooldownRemaining: Float,
    size: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val onCd = cooldownRemaining > 0.05f
    val ringColor = skillIconColor(characterId, slot)
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(if (pressed) 0.91f else 1f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        if (onCd) Color(0xFF1A1626).copy(alpha = 0.88f) else ringColor.copy(alpha = 0.36f),
                        Color(0xFF0E091C).copy(alpha = 0.94f)
                    )
                )
            )
            .testTag(testTag)
            .pointerInput(onCd) {
                if (onCd) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onClick()
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.47f
            drawRuneFrame(c, r, if (onCd) Color(0xFF6B7280).copy(alpha = 0.65f) else ringColor, active = !onCd, tickCount = 8)
        }
        SkillIconCanvas(
            characterId = characterId,
            slot = slot,
            onCooldown = onCd,
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp)
        )
        if (onCd) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f), CircleShape)
            ) {
                Text(
                    text = "${ceil(cooldownRemaining).toInt()}",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
        }
        // Screen-reader semantics carried by Box contentDescription via invisible zero-size icon not needed; testTag present
        @Suppress("UNUSED_EXPRESSION")
        contentDesc
    }
}

@Composable
internal fun RuneUltButton(
    characterId: CharacterId,
    energyReady: Boolean,
    accentColor: Color,
    fallbackColor: Color,
    size: Dp,
    pulseScale: Float,
    flamePhase: Float,
    testTag: String,
    onClick: () -> Unit
) {
    val activeCol = if (accentColor.alpha > 0f) accentColor else fallbackColor
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(if (energyReady) pulseScale else 1f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (energyReady) {
                        listOf(activeCol.copy(alpha = 0.58f), Color(0xFF280D3E).copy(alpha = 0.94f))
                    } else {
                        listOf(Color(0xFF1A1626).copy(alpha = 0.80f), Color(0xFF0C0814).copy(alpha = 0.88f))
                    }
                )
            )
            .testTag(testTag)
            .pointerInput(energyReady) {
                if (!energyReady) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onClick()
                    waitForUpOrCancellation()
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.46f
            if (energyReady) {
                // Animated flickering mana flame arcs around the outer rim!
                rotate(degrees = flamePhase, pivot = c) {
                    for (i in 0 until 6) {
                        val a = i * 60f
                        drawArc(
                            color = (if (i % 2 == 0) activeCol else GoldCoin).copy(alpha = 0.88f),
                            startAngle = a,
                            sweepAngle = 36f,
                            useCenter = false,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 4.6f, cap = StrokeCap.Round)
                        )
                    }
                }
                // Inner glowing mana spikes
                for (i in 0 until 8) {
                    val ang = (flamePhase * 0.6f + i * 45f) * (PI.toFloat() / 180f)
                    val p0 = Offset(c.x + cos(ang) * r * 0.84f, c.y + sin(ang) * r * 0.84f)
                    val p1 = Offset(c.x + cos(ang) * r * 0.99f, c.y + sin(ang) * r * 0.99f)
                    drawLine(Color.White.copy(alpha = 0.72f), p0, p1, strokeWidth = 2.2f, cap = StrokeCap.Round)
                }
                drawRuneFrame(c, r * 0.86f, activeCol, active = true, tickCount = 12)
            } else {
                // Flat, dim rune frame when charging
                drawCircle(Color(0xFF475569).copy(alpha = 0.48f), radius = r, center = c, style = Stroke(width = 2.2f))
            }
        }
        SkillIconCanvas(
            characterId = characterId,
            slot = 4,
            onCooldown = !energyReady,
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp)
                .alpha(if (energyReady) 1f else 0.42f)
        )
    }
}

@Composable
internal fun RuneBasicTapButton(
    label: String,
    accentColor: Color,
    size: Dp,
    testTag: String,
    onClick: () -> Unit,
    drawIcon: DrawScope.(center: Offset, radius: Float, color: Color) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(if (pressed) 0.90f else 1f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (pressed) 0.65f else 0.34f),
                        Color(0xFF100A22).copy(alpha = 0.92f)
                    )
                )
            )
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnClick()
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.47f
            drawRuneFrame(c, r, accentColor, active = true, tickCount = 6)
            drawIcon(c, this.size.minDimension * 0.25f, TextWhite)
        }
        @Suppress("UNUSED_EXPRESSION")
        label
    }
}

@Composable
internal fun RuneBlockHoldButton(
    size: Dp,
    accentColor: Color,
    testTag: String,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(if (pressed) 0.91f else 1f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (pressed) 0.72f else 0.34f),
                        Color(0xFF100A22).copy(alpha = 0.92f)
                    )
                )
            )
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChange(false)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.47f
            drawRuneFrame(c, r, accentColor, active = true, tickCount = 6)
            drawRuneShieldIcon(c, this.size.minDimension * 0.26f, TextWhite, accentColor)
        }
    }
}

private fun DrawScope.drawRuneFrame(center: Offset, radius: Float, color: Color, active: Boolean, tickCount: Int) {
    if (active) {
        drawCircle(color = color.copy(alpha = 0.22f), radius = radius, center = center, style = Stroke(width = 7f))
    }
    drawCircle(color = color, radius = radius - 1.5f, center = center, style = Stroke(width = if (active) 2.8f else 2f))
    drawCircle(color = color.copy(alpha = if (active) 0.55f else 0.25f), radius = radius - 5.5f, center = center, style = Stroke(width = 1.2f))
    for (i in 0 until tickCount) {
        val ang = (i * (360f / tickCount) - 90f) * (PI.toFloat() / 180f)
        val p0 = Offset(center.x + cos(ang) * (radius - 7f), center.y + sin(ang) * (radius - 7f))
        val p1 = Offset(center.x + cos(ang) * (radius - 1f), center.y + sin(ang) * (radius - 1f))
        drawLine(if (active) Color.White.copy(alpha = 0.8f) else color.copy(alpha = 0.4f), p0, p1, strokeWidth = 1.8f, cap = StrokeCap.Round)
    }
}

internal fun DrawScope.drawFistIcon(c: Offset, r: Float, col: Color) {
    // Stylized closed punch fist silhouette
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.55f),
        size = Size(r * 1.56f, r * 1.15f),
        cornerRadius = CornerRadius(r * 0.36f, r * 0.36f)
    )
    // Knuckle dividers
    val dark = Color(0xFF1A0F28)
    drawLine(dark, Offset(c.x - r * 0.32f, c.y - r * 0.55f), Offset(c.x - r * 0.32f, c.y + r * 0.05f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawLine(dark, Offset(c.x + r * 0.05f, c.y - r * 0.55f), Offset(c.x + r * 0.05f, c.y + r * 0.05f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawLine(dark, Offset(c.x + r * 0.40f, c.y - r * 0.55f), Offset(c.x + r * 0.40f, c.y + r * 0.05f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    // Wrapped thumb bar across bottom
    drawLine(dark, Offset(c.x - r * 0.62f, c.y + r * 0.14f), Offset(c.x + r * 0.42f, c.y + r * 0.14f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
    // Wrist base
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - r * 0.45f, c.y + r * 0.48f),
        size = Size(r * 0.90f, r * 0.36f),
        cornerRadius = CornerRadius(r * 0.15f, r * 0.15f)
    )
}

internal fun DrawScope.drawKickFootIcon(c: Offset, r: Float, col: Color) {
    // Stylized dynamic kicking leg/foot silhouette
    val leg = Path().apply {
        moveTo(c.x - r * 0.85f, c.y + r * 0.45f)
        lineTo(c.x - r * 0.35f, c.y - r * 0.58f)
        lineTo(c.x + r * 0.08f, c.y - r * 0.42f)
        lineTo(c.x - r * 0.15f, c.y + r * 0.08f)
        lineTo(c.x + r * 0.82f, c.y - r * 0.10f)
        lineTo(c.x + r * 0.90f, c.y + r * 0.25f)
        lineTo(c.x + r * 0.18f, c.y + r * 0.55f)
        close()
    }
    drawPath(leg, col)
    // Motion lines behind boot
    drawLine(col.copy(alpha = 0.7f), Offset(c.x + r * 0.15f, c.y - r * 0.52f), Offset(c.x + r * 0.68f, c.y - r * 0.58f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawLine(col.copy(alpha = 0.55f), Offset(c.x + r * 0.28f, c.y - r * 0.78f), Offset(c.x + r * 0.64f, c.y - r * 0.80f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawRuneShieldIcon(c: Offset, r: Float, col: Color, accent: Color) {
    val shield = Path().apply {
        moveTo(c.x, c.y - r * 0.85f)
        lineTo(c.x + r * 0.72f, c.y - r * 0.52f)
        lineTo(c.x + r * 0.56f, c.y + r * 0.32f)
        lineTo(c.x, c.y + r * 0.92f)
        lineTo(c.x - r * 0.56f, c.y + r * 0.32f)
        lineTo(c.x - r * 0.72f, c.y - r * 0.52f)
        close()
    }
    drawPath(shield, col.copy(alpha = 0.92f), style = Stroke(width = r * 0.20f, join = StrokeJoin.Round))
    drawPath(shield, accent.copy(alpha = 0.35f))
    // Inner rune cross diamond
    val inner = Path().apply {
        moveTo(c.x, c.y - r * 0.35f)
        lineTo(c.x + r * 0.24f, c.y)
        lineTo(c.x, c.y + r * 0.38f)
        lineTo(c.x - r * 0.24f, c.y)
        close()
    }
    drawPath(inner, col)
}

internal fun DrawScope.drawUpArrowIcon(c: Offset, r: Float, col: Color) {
    val arrow = Path().apply {
        moveTo(c.x, c.y - r * 0.78f)
        lineTo(c.x + r * 0.68f, c.y + r * 0.08f)
        lineTo(c.x + r * 0.24f, c.y + r * 0.08f)
        lineTo(c.x + r * 0.24f, c.y + r * 0.72f)
        lineTo(c.x - r * 0.24f, c.y + r * 0.72f)
        lineTo(c.x - r * 0.24f, c.y + r * 0.08f)
        lineTo(c.x - r * 0.68f, c.y + r * 0.08f)
        close()
    }
    drawPath(arrow, col)
}

@Composable
fun SplitControls2P(
    p1EnergyReady: Boolean,
    p2EnergyReady: Boolean,
    onP1Move: (Float) -> Unit,
    onP1Jump: () -> Unit,
    onP1Punch: () -> Unit,
    onP1Kick: () -> Unit,
    onP1Block: (Boolean) -> Unit,
    onP1Ult: () -> Unit,
    onP2Move: (Float) -> Unit,
    onP2Jump: () -> Unit,
    onP2Punch: () -> Unit,
    onP2Kick: () -> Unit,
    onP2Block: (Boolean) -> Unit,
    onP2Ult: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        // Player 1 Side
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.Start) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RuneBasicTapButton("P", Color(0xFFFF6E40), 48.dp, "p1_punch", onP1Punch) { c, r, col -> drawFistIcon(c, r, col) }
                RuneBasicTapButton("T", GoldCoin, 48.dp, "p1_kick", onP1Kick) { c, r, col -> drawKickFootIcon(c, r, col) }
                RuneBlockHoldButton(48.dp, SintaCyan, "p1_block", onP1Block)
                RuneBasicTapButton("U", if (p1EnergyReady) GoldCoin else Color(0xFF64748B), 48.dp, "p1_ult", { if (p1EnergyReady) onP1Ult() }) { c, r, col ->
                    if (p1EnergyReady) {
                        drawCircle(Color(0xFFE879F9).copy(alpha = 0.45f), radius = r * 1.1f, center = c)
                    }
                    drawCircle(if (p1EnergyReady) GoldCoin else col.copy(alpha = 0.35f), radius = r * 0.66f, center = c, style = Stroke(width = if (p1EnergyReady) 4.5f else 2.5f))
                    drawCircle(if (p1EnergyReady) Color(0xFFFFF59D) else col.copy(alpha = 0.2f), radius = r * 0.32f, center = c)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniHoldBtn("L", Icons.AutoMirrored.Filled.KeyboardArrowLeft, EzaPurpleBright, "p1_left") { held -> onP1Move(if (held) -1f else 0f) }
                RuneBasicTapButton("J", Color(0xFF2DD4BF), 48.dp, "p1_jump", onP1Jump) { c, r, col -> drawUpArrowIcon(c, r, col) }
                MiniHoldBtn("R", Icons.AutoMirrored.Filled.KeyboardArrowRight, EzaPurpleBright, "p1_right") { held -> onP1Move(if (held) 1f else 0f) }
            }
        }
        // Player 2 Side
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RuneBasicTapButton("U", if (p2EnergyReady) GoldCoin else Color(0xFF64748B), 48.dp, "p2_ult", { if (p2EnergyReady) onP2Ult() }) { c, r, col ->
                    if (p2EnergyReady) {
                        drawCircle(Color(0xFFE879F9).copy(alpha = 0.45f), radius = r * 1.1f, center = c)
                    }
                    drawCircle(if (p2EnergyReady) GoldCoin else col.copy(alpha = 0.35f), radius = r * 0.66f, center = c, style = Stroke(width = if (p2EnergyReady) 4.5f else 2.5f))
                    drawCircle(if (p2EnergyReady) Color(0xFFFFF59D) else col.copy(alpha = 0.2f), radius = r * 0.32f, center = c)
                }
                RuneBlockHoldButton(48.dp, SintaCyan, "p2_block", onP2Block)
                RuneBasicTapButton("T", GoldCoin, 48.dp, "p2_kick", onP2Kick) { c, r, col -> drawKickFootIcon(c, r, col) }
                RuneBasicTapButton("P", Color(0xFFFF6E40), 48.dp, "p2_punch", onP2Punch) { c, r, col -> drawFistIcon(c, r, col) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniHoldBtn("L", Icons.AutoMirrored.Filled.KeyboardArrowLeft, Color(0xFFFF7B29), "p2_left") { held -> onP2Move(if (held) -1f else 0f) }
                RuneBasicTapButton("J", Color(0xFF2DD4BF), 48.dp, "p2_jump", onP2Jump) { c, r, col -> drawUpArrowIcon(c, r, col) }
                MiniHoldBtn("R", Icons.AutoMirrored.Filled.KeyboardArrowRight, Color(0xFFFF7B29), "p2_right") { held -> onP2Move(if (held) 1f else 0f) }
            }
        }
    }
}

@Composable
internal fun MiniHoldBtn(
    desc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    size: Dp = 48.dp,
    onDoubleTap: (() -> Unit)? = null,
    onChange: (Boolean) -> Unit
) {
    var lastTapMs by remember { mutableLongStateOf(0L) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF140B2D).copy(alpha = 0.86f))
            .border(1.dp, accent, CircleShape)
            .testTag(tag)
            .pointerInput(onDoubleTap) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val now = System.currentTimeMillis()
                    if (onDoubleTap != null) {
                        if (now - lastTapMs in 1..320L) {
                            onDoubleTap()
                            lastTapMs = 0L
                        } else {
                            lastTapMs = now
                        }
                    }
                    onChange(true)
                    waitForUpOrCancellation()
                    onChange(false)
                }
            }
    ) {
        Icon(icon, contentDescription = desc, tint = TextWhite, modifier = Modifier.size(size * 0.46f))
    }
}

internal fun baseButtonDp1P(key: String): Dp = when (key) {
    "left", "right" -> 58.dp
    "jump", "block" -> 48.dp
    "punch", "kick" -> 56.dp
    "skill1", "skill2", "skill3" -> 58.dp
    "ult" -> 62.dp
    else -> 52.dp
}

internal fun baseButtonDp2P(): Dp = 48.dp

/**
 * Individually positioned 1P battle controls driven by CustomUiConfig.
 * Hitboxes exactly match visual bounds, transparency (min 0.25f), and scale (0.70f..1.35f).
 */
@Composable
fun CustomBattleControls1P(
    config: CustomUiConfig,
    energyReady: Boolean,
    ultimateColor: Color,
    characterId: CharacterId,
    skills: List<SkillDef>,
    s1Cooldown: Float,
    s2Cooldown: Float,
    s3Cooldown: Float,
    onMoveChange: (Float) -> Unit,
    onDash: (Int) -> Unit = {},
    onJump: () -> Unit,
    onBlockChange: (Boolean) -> Unit,
    onPunch: () -> Unit,
    onKick: () -> Unit,
    onSkill1: () -> Unit,
    onSkill2: () -> Unit,
    onSkill3: () -> Unit,
    onUltimate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ult_fx_custom")
    val ultScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (energyReady) 1.10f else 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "ult_scale_custom"
    )
    val flamePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "ult_flame_custom"
    )
    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    val alpha = config.alpha.coerceIn(CustomUiConfig.MIN_ALPHA, CustomUiConfig.MAX_ALPHA)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cw = constraints.maxWidth.toFloat()
        val ch = constraints.maxHeight.toFloat()
        val density = androidx.compose.ui.platform.LocalDensity.current

        @Composable
        fun placeBtn(key: String, content: @Composable (Dp) -> Unit) {
            val pos = config.pos1P(key)
            val perScale = config.scale1P(key)
            val btnDp = (baseButtonDp1P(key) * perScale).coerceIn(48.dp, 92.dp)
            val halfPx = with(density) { (btnDp / 2f).toPx() }
            val maxX = (cw - halfPx * 2f).coerceAtLeast(0f)
            val maxY = (ch - halfPx * 2f).coerceAtLeast(0f)
            val ox = (pos.nx * cw - halfPx).coerceIn(0f, maxX).toInt()
            val oy = (pos.ny * ch - halfPx).coerceIn(0f, maxY).toInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(ox, oy) }
                    .alpha(alpha)
            ) {
                content(btnDp)
            }
        }

        placeBtn("left") { sz ->
            MiniHoldBtn(
                desc = "Kiri",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                accent = EzaPurpleBright,
                tag = "btn_left",
                size = sz,
                onDoubleTap = { onDash(-1) }
            ) { held ->
                leftHeld = held
                onMoveChange(if (leftHeld && !rightHeld) -1f else if (rightHeld && !leftHeld) 1f else 0f)
            }
        }
        placeBtn("right") { sz ->
            MiniHoldBtn(
                desc = "Kanan",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                accent = EzaPurpleBright,
                tag = "btn_right",
                size = sz,
                onDoubleTap = { onDash(1) }
            ) { held ->
                rightHeld = held
                onMoveChange(if (rightHeld && !leftHeld) 1f else if (leftHeld && !rightHeld) -1f else 0f)
            }
        }
        placeBtn("jump") { sz ->
            RuneBasicTapButton("Lompat", Color(0xFF2DD4BF), sz, "btn_jump", onJump) { c, r, col ->
                drawUpArrowIcon(c, r, col)
            }
        }
        placeBtn("block") { sz ->
            RuneBlockHoldButton(sz, SintaCyan, "btn_block", onBlockChange)
        }
        placeBtn("punch") { sz ->
            RuneBasicTapButton("Pukul", Color(0xFFFF6E40), sz, "btn_punch", onPunch) { c, r, col ->
                drawFistIcon(c, r, col)
            }
        }
        placeBtn("kick") { sz ->
            RuneBasicTapButton("Tendang", GoldCoin, sz, "btn_kick", onKick) { c, r, col ->
                drawKickFootIcon(c, r, col)
            }
        }
        if (skills.isNotEmpty()) {
            placeBtn("skill1") { sz ->
                RuneSkillButton(characterId, 1, skills[0].name, s1Cooldown, sz, "btn_skill_1", onSkill1)
            }
        }
        if (skills.size >= 2) {
            placeBtn("skill2") { sz ->
                RuneSkillButton(characterId, 2, skills[1].name, s2Cooldown, sz, "btn_skill_2", onSkill2)
            }
        }
        if (skills.size >= 3) {
            placeBtn("skill3") { sz ->
                RuneSkillButton(characterId, 3, skills[2].name, s3Cooldown, sz, "btn_skill_3", onSkill3)
            }
        }
        placeBtn("ult") { sz ->
            RuneUltButton(
                characterId = characterId,
                energyReady = energyReady,
                accentColor = if (energyReady) skillIconColor(characterId, 4) else Color(0xFF64748B),
                fallbackColor = ultimateColor,
                size = sz,
                pulseScale = ultScale,
                flamePhase = flamePhase,
                testTag = "btn_ultimate",
                onClick = onUltimate
            )
        }
    }
}

/**
 * Individually positioned 2-Player battle controls driven by CustomUiConfig.
 * Both P1 and P2 controls respect saved drag positions, transparency, and button size.
 */
@Composable
fun CustomBattleControls2P(
    config: CustomUiConfig,
    p1EnergyReady: Boolean,
    p2EnergyReady: Boolean,
    onP1Move: (Float) -> Unit,
    onP1Dash: (Int) -> Unit = {},
    onP1Jump: () -> Unit,
    onP1Punch: () -> Unit,
    onP1Kick: () -> Unit,
    onP1Block: (Boolean) -> Unit,
    onP1Ult: () -> Unit,
    onP2Move: (Float) -> Unit,
    onP2Dash: (Int) -> Unit = {},
    onP2Jump: () -> Unit,
    onP2Punch: () -> Unit,
    onP2Kick: () -> Unit,
    onP2Block: (Boolean) -> Unit,
    onP2Ult: () -> Unit,
    modifier: Modifier = Modifier
) {
    var p1L by remember { mutableStateOf(false) }
    var p1R by remember { mutableStateOf(false) }
    var p2L by remember { mutableStateOf(false) }
    var p2R by remember { mutableStateOf(false) }
    val alpha = config.alpha.coerceIn(CustomUiConfig.MIN_ALPHA, CustomUiConfig.MAX_ALPHA)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cw = constraints.maxWidth.toFloat()
        val ch = constraints.maxHeight.toFloat()
        val density = androidx.compose.ui.platform.LocalDensity.current

        @Composable
        fun placeBtn(key: String, content: @Composable (Dp) -> Unit) {
            val pos = config.pos2P(key)
            val perScale = config.scale2P(key)
            val btnDp = (baseButtonDp2P() * perScale).coerceIn(48.dp, 76.dp)
            val halfPx = with(density) { (btnDp / 2f).toPx() }
            val maxX = (cw - halfPx * 2f).coerceAtLeast(0f)
            val maxY = (ch - halfPx * 2f).coerceAtLeast(0f)
            val ox = (pos.nx * cw - halfPx).coerceIn(0f, maxX).toInt()
            val oy = (pos.ny * ch - halfPx).coerceIn(0f, maxY).toInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(ox, oy) }
                    .alpha(alpha)
            ) {
                content(btnDp)
            }
        }

        // Player 1
        placeBtn("p1_left") { sz ->
            MiniHoldBtn("P1 Kiri", Icons.AutoMirrored.Filled.KeyboardArrowLeft, EzaPurpleBright, "p1_left", sz, onDoubleTap = { onP1Dash(-1) }) { h ->
                p1L = h; onP1Move(if (p1L && !p1R) -1f else if (p1R && !p1L) 1f else 0f)
            }
        }
        placeBtn("p1_right") { sz ->
            MiniHoldBtn("P1 Kanan", Icons.AutoMirrored.Filled.KeyboardArrowRight, EzaPurpleBright, "p1_right", sz, onDoubleTap = { onP1Dash(1) }) { h ->
                p1R = h; onP1Move(if (p1R && !p1L) 1f else if (p1L && !p1R) -1f else 0f)
            }
        }
        placeBtn("p1_jump") { sz ->
            RuneBasicTapButton("P1 Lompat", Color(0xFF2DD4BF), sz, "p1_jump", onP1Jump) { c, r, col -> drawUpArrowIcon(c, r, col) }
        }
        placeBtn("p1_block") { sz -> RuneBlockHoldButton(sz, SintaCyan, "p1_block", onP1Block) }
        placeBtn("p1_punch") { sz ->
            RuneBasicTapButton("P1 Pukul", Color(0xFFFF6E40), sz, "p1_punch", onP1Punch) { c, r, col -> drawFistIcon(c, r, col) }
        }
        placeBtn("p1_kick") { sz ->
            RuneBasicTapButton("P1 Tendang", GoldCoin, sz, "p1_kick", onP1Kick) { c, r, col -> drawKickFootIcon(c, r, col) }
        }
        placeBtn("p1_ult") { sz ->
            RuneBasicTapButton("P1 Ulti", if (p1EnergyReady) GoldCoin else Color(0xFF64748B), sz, "p1_ult", { if (p1EnergyReady) onP1Ult() }) { c, r, col ->
                if (p1EnergyReady) {
                    drawCircle(Color(0xFFE879F9).copy(alpha = 0.45f), radius = r * 1.1f, center = c)
                }
                drawCircle(if (p1EnergyReady) GoldCoin else col.copy(alpha = 0.35f), radius = r * 0.66f, center = c, style = Stroke(width = if (p1EnergyReady) 4.5f else 2.5f))
                drawCircle(if (p1EnergyReady) Color(0xFFFFF59D) else col.copy(alpha = 0.2f), radius = r * 0.32f, center = c)
            }
        }

        // Player 2
        placeBtn("p2_left") { sz ->
            MiniHoldBtn("P2 Kiri", Icons.AutoMirrored.Filled.KeyboardArrowLeft, Color(0xFFFF7B29), "p2_left", sz, onDoubleTap = { onP2Dash(-1) }) { h ->
                p2L = h; onP2Move(if (p2L && !p2R) -1f else if (p2R && !p2L) 1f else 0f)
            }
        }
        placeBtn("p2_right") { sz ->
            MiniHoldBtn("P2 Kanan", Icons.AutoMirrored.Filled.KeyboardArrowRight, Color(0xFFFF7B29), "p2_right", sz, onDoubleTap = { onP2Dash(1) }) { h ->
                p2R = h; onP2Move(if (p2R && !p2L) 1f else if (p2L && !p2R) -1f else 0f)
            }
        }
        placeBtn("p2_jump") { sz ->
            RuneBasicTapButton("P2 Lompat", Color(0xFF2DD4BF), sz, "p2_jump", onP2Jump) { c, r, col -> drawUpArrowIcon(c, r, col) }
        }
        placeBtn("p2_block") { sz -> RuneBlockHoldButton(sz, SintaCyan, "p2_block", onP2Block) }
        placeBtn("p2_punch") { sz ->
            RuneBasicTapButton("P2 Pukul", Color(0xFFFF6E40), sz, "p2_punch", onP2Punch) { c, r, col -> drawFistIcon(c, r, col) }
        }
        placeBtn("p2_kick") { sz ->
            RuneBasicTapButton("P2 Tendang", GoldCoin, sz, "p2_kick", onP2Kick) { c, r, col -> drawKickFootIcon(c, r, col) }
        }
        placeBtn("p2_ult") { sz ->
            RuneBasicTapButton("P2 Ulti", if (p2EnergyReady) GoldCoin else Color(0xFF64748B), sz, "p2_ult", { if (p2EnergyReady) onP2Ult() }) { c, r, col ->
                if (p2EnergyReady) {
                    drawCircle(Color(0xFFE879F9).copy(alpha = 0.45f), radius = r * 1.1f, center = c)
                }
                drawCircle(if (p2EnergyReady) GoldCoin else col.copy(alpha = 0.35f), radius = r * 0.66f, center = c, style = Stroke(width = if (p2EnergyReady) 4.5f else 2.5f))
                drawCircle(if (p2EnergyReady) Color(0xFFFFF59D) else col.copy(alpha = 0.2f), radius = r * 0.32f, center = c)
            }
        }
    }
}
