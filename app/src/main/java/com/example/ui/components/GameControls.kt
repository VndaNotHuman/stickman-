package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.SkillDef
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextWhite
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot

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
 * Analog Joystick on bottom-left:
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
            .size(134.dp)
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
            drawCircle(color = Color(0xFF130B29).copy(alpha = 0.68f), radius = r, center = c)
            drawCircle(color = EzaPurpleBright.copy(alpha = 0.55f), radius = r, center = c, style = Stroke(width = 3f))
            // Directional notches
            val notchR = r * 0.72f
            drawCircle(Color.White.copy(alpha = 0.25f), radius = 4f, center = Offset(c.x, c.y - notchR))
            drawCircle(Color.White.copy(alpha = 0.25f), radius = 4f, center = Offset(c.x, c.y + notchR))
            drawCircle(Color.White.copy(alpha = 0.25f), radius = 4f, center = Offset(c.x - notchR, c.y))
            drawCircle(Color.White.copy(alpha = 0.25f), radius = 4f, center = Offset(c.x + notchR, c.y))

            val knobCenter = c + knobOffset
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EzaPurpleBright.copy(alpha = 0.9f), EzaPurple.copy(alpha = 0.72f)),
                    center = knobCenter,
                    radius = r * 0.44f
                ),
                radius = r * 0.42f,
                center = knobCenter
            )
            drawCircle(Color.White.copy(alpha = 0.75f), radius = r * 0.42f, center = knobCenter, style = Stroke(width = 2.5f))
        }
    }
}

@Composable
fun ActionCluster1P(
    energyReady: Boolean,
    ultimateColor: Color,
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
    onUltimate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ult_pulse")
    val ultScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (energyReady) 1.12f else 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "ult_scale"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left arc of 3 compact circular Skill buttons (3s / 6s / 10s CD)
        if (skills.size >= 3) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkillCooldownButton(
                        skill = skills[2],
                        cooldownRemaining = s3Cooldown,
                        icon = Icons.Default.Flare,
                        accentColor = ultimateColor,
                        size = 48.dp,
                        testTag = "btn_skill_3",
                        onClick = onSkill3
                    )
                    SkillCooldownButton(
                        skill = skills[1],
                        cooldownRemaining = s2Cooldown,
                        icon = Icons.Default.ElectricBolt,
                        accentColor = ultimateColor,
                        size = 48.dp,
                        testTag = "btn_skill_2",
                        onClick = onSkill2
                    )
                }
                SkillCooldownButton(
                    skill = skills[0],
                    cooldownRemaining = s1Cooldown,
                    icon = Icons.Default.LocalFireDepartment,
                    accentColor = ultimateColor,
                    size = 48.dp,
                    testTag = "btn_skill_1",
                    onClick = onSkill1
                )
            }
        }

        // Right core cluster: BLOK + largest ULTI on top, PUKUL + TENDANG on bottom
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                HoldActionButton(
                    label = "BLOK",
                    icon = Icons.Default.Shield,
                    accentColor = SintaCyan,
                    size = 56.dp,
                    testTag = "btn_block",
                    onPressChange = onBlockChange
                )
                TapActionButton(
                    label = "ULTI",
                    icon = Icons.Default.AutoAwesome,
                    accentColor = if (energyReady) EzaMagentaRift else ultimateColor.copy(alpha = 0.65f),
                    size = 74.dp,
                    enabled = energyReady,
                    pulseScale = ultScale,
                    testTag = "btn_ultimate",
                    onClick = onUltimate
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TapActionButton(
                    label = "PUKUL",
                    icon = Icons.Default.FrontHand,
                    accentColor = Color(0xFFFF6E40),
                    size = 58.dp,
                    testTag = "btn_punch",
                    onClick = onPunch
                )
                TapActionButton(
                    label = "TENDANG",
                    icon = Icons.Default.Bolt,
                    accentColor = GoldCoin,
                    size = 58.dp,
                    testTag = "btn_kick",
                    onClick = onKick
                )
            }
        }
    }
}

@Composable
private fun SkillCooldownButton(
    skill: SkillDef,
    cooldownRemaining: Float,
    icon: ImageVector,
    accentColor: Color,
    size: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val onCd = cooldownRemaining > 0.05f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (onCd) 0.18f else 0.56f),
                        Color(0xFF140B2D).copy(alpha = 0.90f)
                    )
                )
            )
            .border(2.dp, if (onCd) Color.Gray else accentColor, CircleShape)
            .testTag(testTag)
            .pointerInput(onCd) {
                if (onCd) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onClick()
                    waitForUpOrCancellation()
                }
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(2.dp)
        ) {
            Icon(icon, contentDescription = skill.name, tint = if (onCd) Color.White.copy(alpha = 0.35f) else TextWhite, modifier = Modifier.size(18.dp))
            Text(
                text = "S${skill.slot}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = if (onCd) Color.White.copy(alpha = 0.35f) else TextWhite,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
        if (onCd) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.66f), CircleShape)
            ) {
                Text(
                    text = "${ceil(cooldownRemaining).toInt()}",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
        }
    }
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
        modifier = modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        // Player 1 Side
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.Start) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniTapBtn("P", Icons.Default.FrontHand, Color(0xFFFF6E40), "p1_punch", onP1Punch)
                MiniTapBtn("T", Icons.Default.Bolt, GoldCoin, "p1_kick", onP1Kick)
                MiniHoldBtn("B", Icons.Default.Shield, SintaCyan, "p1_block", onP1Block)
                MiniTapBtn("U", Icons.Default.AutoAwesome, EzaMagentaRift, "p1_ult", onP1Ult, enabled = p1EnergyReady)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniHoldBtn("L", Icons.AutoMirrored.Filled.KeyboardArrowLeft, EzaPurpleBright, "p1_left") { held -> onP1Move(if (held) -1f else 0f) }
                MiniTapBtn("J", Icons.Default.KeyboardArrowUp, EzaPurpleBright, "p1_jump", onP1Jump)
                MiniHoldBtn("R", Icons.AutoMirrored.Filled.KeyboardArrowRight, EzaPurpleBright, "p1_right") { held -> onP1Move(if (held) 1f else 0f) }
            }
        }
        // Player 2 Side
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniTapBtn("U", Icons.Default.AutoAwesome, EzaMagentaRift, "p2_ult", onP2Ult, enabled = p2EnergyReady)
                MiniHoldBtn("B", Icons.Default.Shield, SintaCyan, "p2_block", onP2Block)
                MiniTapBtn("T", Icons.Default.Bolt, GoldCoin, "p2_kick", onP2Kick)
                MiniTapBtn("P", Icons.Default.FrontHand, Color(0xFFFF6E40), "p2_punch", onP2Punch)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniHoldBtn("L", Icons.AutoMirrored.Filled.KeyboardArrowLeft, Color(0xFFFF7B29), "p2_left") { held -> onP2Move(if (held) -1f else 0f) }
                MiniTapBtn("J", Icons.Default.KeyboardArrowUp, Color(0xFFFF7B29), "p2_jump", onP2Jump)
                MiniHoldBtn("R", Icons.AutoMirrored.Filled.KeyboardArrowRight, Color(0xFFFF7B29), "p2_right") { held -> onP2Move(if (held) 1f else 0f) }
            }
        }
    }
}

@Composable
private fun TapActionButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    size: Dp,
    enabled: Boolean = true,
    pulseScale: Float = 1f,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(pulseScale)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.52f), Color(0xFF140B2D).copy(alpha = 0.88f))
                )
            )
            .border(2.5.dp, accentColor, CircleShape)
            .testTag(testTag)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onClick()
                    waitForUpOrCancellation()
                }
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = TextWhite, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = TextWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    size: Dp,
    testTag: String,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(if (pressed) 0.92f else 1f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (pressed) 0.8f else 0.42f),
                        Color(0xFF140B2D).copy(alpha = 0.88f)
                    )
                )
            )
            .border(2.5.dp, accentColor, CircleShape)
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = TextWhite, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = TextWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniTapBtn(
    desc: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(Color(0xFF140B2D).copy(alpha = 0.82f))
            .border(2.dp, accent, CircleShape)
            .testTag(tag)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onClick()
                    waitForUpOrCancellation()
                }
            }
    ) {
        Icon(icon, contentDescription = desc, tint = TextWhite, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun MiniHoldBtn(
    desc: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onChange: (Boolean) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xFF140B2D).copy(alpha = 0.82f))
            .border(2.dp, accent, CircleShape)
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onChange(true)
                    waitForUpOrCancellation()
                    onChange(false)
                }
            }
    ) {
        Icon(icon, contentDescription = desc, tint = TextWhite, modifier = Modifier.size(22.dp))
    }
}
