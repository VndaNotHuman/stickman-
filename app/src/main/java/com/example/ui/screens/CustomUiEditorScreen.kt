package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArenaId
import com.example.game.BattleEngine
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.CustomUiConfig
import com.example.game.CustomUiPreset
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.UiPos
import com.example.ui.components.ArenaCanvas
import com.example.ui.components.SkillIconCanvas
import com.example.ui.components.baseButtonDp1P
import com.example.ui.components.baseButtonDp2P
import com.example.ui.components.drawFistIcon
import com.example.ui.components.drawKickFootIcon
import com.example.ui.components.drawRuneShieldIcon
import com.example.ui.components.drawUpArrowIcon
import com.example.ui.components.skillIconColor
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * Interactive Custom UI Layout Editor rendered directly over the real battle arena:
 * - Drag ANY 1P or 2P button freely to any screen spot (active button scales up + glows)
 * - Live transparency slider (0.25..1.0, never completely invisible)
 * - Live button size slider (0.70..1.35)
 * - Exactly 3 presets: "Standar", "Jempol Kanan", "Minimalis"
 * - "Simpan", "Batal", "Reset ke Bawaan"
 */
@Composable
fun CustomUiEditorScreen(
    initialConfig: CustomUiConfig,
    previewHeroId: CharacterId,
    arenaId: ArenaId,
    onSave: (CustomUiConfig) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)

    var draft by remember { mutableStateOf(initialConfig.clamped()) }
    var editing2P by remember { mutableStateOf(false) }
    var activeDragKey by remember { mutableStateOf<String?>(null) }
    var selectedKey by remember { mutableStateOf("ult") }
    var animTime by remember { mutableFloatStateOf(0f) }

    val previewSnap = remember(previewHeroId, arenaId) {
        BattleEngine(
            mode = GameMode.TRAINING,
            arenaId = arenaId,
            difficulty = BotDifficulty.MEDIUM,
            p1CharId = previewHeroId,
            p1SkinId = GameData.getDefaultSkin(previewHeroId).id,
            p2CharId = if (previewHeroId == CharacterId.RAKA) CharacterId.SINTA else CharacterId.RAKA,
            p2SkinId = GameData.getDefaultSkin(if (previewHeroId == CharacterId.RAKA) CharacterId.SINTA else CharacterId.RAKA).id
        ).getSnapshot()
    }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { ns ->
                if (last != 0L) animTime += ((ns - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = ns
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ShadowDeep)) {
        // Real Arena Backdrop so users position controls with real combat context
        ArenaCanvas(
            snapshot = previewSnap,
            animTime = animTime,
            screenShakeEnabled = false,
            modifier = Modifier.fillMaxSize()
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.24f)))

        // Draggable controls layer
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val cw = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val ch = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val density = LocalDensity.current
            val keys = if (editing2P) CustomUiConfig.KEYS_2P else CustomUiConfig.KEYS_1P

            keys.forEach { key ->
                val isDragging = activeDragKey == key
                val isSelected = selectedKey == key
                val baseDp = if (editing2P) baseButtonDp2P() else baseButtonDp1P(key)
                val perScale = if (editing2P) draft.scale2P(key) else draft.scale1P(key)
                val maxBtnDp = if (editing2P) 76.dp else 92.dp
                val btnDp = (baseDp * perScale).coerceIn(48.dp, maxBtnDp)
                val btnPx = with(density) { btnDp.toPx() }
                val halfPx = btnPx / 2f
                val maxX = (cw - btnPx).coerceAtLeast(0f)
                val maxY = (ch - btnPx).coerceAtLeast(0f)
                val pos = if (editing2P) draft.pos2P(key) else draft.pos1P(key)
                val ox = (pos.nx * cw - halfPx).coerceIn(0f, maxX).toInt()
                val oy = (pos.ny * ch - halfPx).coerceIn(0f, maxY).toInt()
                val animScale by animateFloatAsState(
                    targetValue = when {
                        isDragging -> 1.15f
                        isSelected -> 1.06f
                        else -> 1f
                    },
                    label = "drag_scale_$key"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(ox, oy) }
                        .size(btnDp)
                        .scale(animScale)
                        .alpha(if (isDragging || isSelected) (draft.alpha + 0.25f).coerceAtMost(1f) else draft.alpha)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDragging -> GoldCoin.copy(alpha = 0.40f)
                                isSelected -> SintaCyan.copy(alpha = 0.30f)
                                key.startsWith("p2_") -> Color(0xFFFF7B29).copy(alpha = 0.24f)
                                else -> Color(0xFF0E1118).copy(alpha = 0.80f)
                            }
                        )
                        .border(
                            width = when {
                                isDragging -> 3.5.dp
                                isSelected -> 3.dp
                                else -> 2.dp
                            },
                            color = when {
                                isDragging -> GoldCoin
                                isSelected -> SintaCyan
                                else -> editorAccentColor(key, previewHeroId)
                            },
                            shape = CircleShape
                        )
                        .pointerInput(key, editing2P) {
                            detectTapGestures(onTap = { selectedKey = key })
                        }
                        .pointerInput(key, editing2P, cw, ch) {
                            detectDragGestures(
                                onDragStart = {
                                    selectedKey = key
                                    activeDragKey = key
                                },
                                onDragEnd = { if (activeDragKey == key) activeDragKey = null },
                                onDragCancel = { if (activeDragKey == key) activeDragKey = null },
                                onDrag = { change, drag ->
                                    change.consume()
                                    val cur = if (editing2P) draft.pos2P(key) else draft.pos1P(key)
                                    val nextPos = UiPos(
                                        nx = cur.nx + drag.x / cw,
                                        ny = cur.ny + drag.y / ch
                                    ).clamped()
                                    draft = if (editing2P) {
                                        draft.copy(positions2P = draft.positions2P + (key to nextPos))
                                    } else {
                                        draft.copy(positions1P = draft.positions1P + (key to nextPos))
                                    }
                                }
                            )
                        }
                        .testTag("editor_btn_$key")
                ) {
                    EditorButtonVisual(key = key, heroId = previewHeroId)
                    Text(
                        text = CustomUiConfig.labelForKey(key),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isSelected) GoldCoin else Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 3.dp)
                    )
                }
            }

            // Compact top editor toolbar (leaves lower 65%+ completely open for dragging!)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp, start = 12.dp, end = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ShadowSurface.copy(alpha = 0.92f))
                    .border(1.dp, EzaPurpleBright.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Row 1: Title + 1P/2P toggle + Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Terpilih: ${CustomUiConfig.labelForKey(selectedKey)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = if (activeDragKey != null) GoldCoin else SintaCyan
                        )
                        // 1P / 2P mode tabs
                        listOf(false to "1P", true to "2P").forEach { (is2P, label) ->
                            val sel = editing2P == is2P
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) EzaPurple else Color.Black.copy(alpha = 0.35f))
                                    .border(1.dp, if (sel) Color.White else EzaPurple.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        editing2P = is2P
                                        activeDragKey = null
                                        selectedKey = if (is2P) "p1_ult" else "ult"
                                    }
                                    .padding(horizontal = 12.dp)
                                    .testTag(if (is2P) "btn_editor_tab_2p" else "btn_editor_tab_1p")
                            ) {
                                Text(label, color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Reset ke Bawaan
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GoldCoin.copy(alpha = 0.16f))
                                .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable {
                                    draft = CustomUiConfig.fromPreset(CustomUiPreset.STANDAR)
                                    activeDragKey = null
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("btn_custom_ui_reset")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset ke Bawaan", tint = GoldCoin, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", color = GoldCoin, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        // Batal
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HpRed.copy(alpha = 0.22f))
                                .border(1.dp, HpRed, RoundedCornerShape(10.dp))
                                .clickable(onClick = onCancel)
                                .padding(horizontal = 10.dp)
                                .testTag("btn_custom_ui_cancel")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Batal", tint = HpRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Batal", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        // Simpan
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                                .border(1.dp, Color.White, RoundedCornerShape(10.dp))
                                .clickable { onSave(draft.clamped()) }
                                .padding(horizontal = 12.dp)
                                .testTag("btn_custom_ui_save")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Simpan", tint = TextWhite, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Simpan", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Row 2: 3 Preset chips + Transparency slider + Size slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Exactly 3 presets: Standar, Jempol Kanan, Minimalis
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CustomUiPreset.entries.forEach { preset ->
                            val selected = draft.preset == preset
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) SintaCyan.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.35f))
                                    .border(1.dp, if (selected) SintaCyan else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        draft = CustomUiConfig.fromPreset(preset)
                                        activeDragKey = null
                                    }
                                    .padding(horizontal = 10.dp)
                                    .testTag("btn_preset_${preset.name.lowercase()}")
                            ) {
                                Text(preset.label, color = if (selected) SintaCyan else TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Transparency Slider (min 0.25f so buttons are never completely invisible)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Transparansi: ${(draft.alpha * 100).toInt()}%",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = draft.alpha,
                            onValueChange = { draft = draft.copy(alpha = it.coerceIn(CustomUiConfig.MIN_ALPHA, CustomUiConfig.MAX_ALPHA)) },
                            valueRange = CustomUiConfig.MIN_ALPHA..CustomUiConfig.MAX_ALPHA,
                            colors = SliderDefaults.colors(thumbColor = SintaCyan, activeTrackColor = SintaCyan),
                            modifier = Modifier.height(26.dp).testTag("slider_ui_alpha")
                        )
                    }

                    // Per-Button Size Slider (only resizes the currently selected button!)
                    val selectedScale = if (editing2P) draft.scale2P(selectedKey) else draft.scale1P(selectedKey)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ukuran ${CustomUiConfig.labelForKey(selectedKey)}: ${(selectedScale * 100).toInt()}%",
                            color = GoldCoin,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = selectedScale,
                            onValueChange = { nextScale ->
                                draft = draft.withButtonScale(selectedKey, nextScale, editing2P)
                            },
                            valueRange = CustomUiConfig.MIN_PER_BUTTON_SCALE..CustomUiConfig.MAX_PER_BUTTON_SCALE,
                            colors = SliderDefaults.colors(thumbColor = GoldCoin, activeTrackColor = EzaPurpleBright),
                            modifier = Modifier.height(26.dp).testTag("slider_ui_scale")
                        )
                    }
                }
            }
        }
    }
}

private fun editorAccentColor(key: String, heroId: CharacterId): Color = when {
    key.endsWith("punch") -> Color(0xFFFF6E40)
    key.endsWith("kick") -> GoldCoin
    key.endsWith("block") -> SintaCyan
    key.endsWith("jump") -> Color(0xFF2DD4BF)
    key == "skill1" -> skillIconColor(heroId, 1)
    key == "skill2" -> skillIconColor(heroId, 2)
    key == "skill3" -> skillIconColor(heroId, 3)
    key.endsWith("ult") -> Color(0xFFE879F9)
    key.startsWith("p2_") -> Color(0xFFFF7B29)
    else -> EzaPurpleBright
}

@Composable
private fun EditorButtonVisual(key: String, heroId: CharacterId) {
    when {
        key.endsWith("left") -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Kiri", tint = TextWhite, modifier = Modifier.size(22.dp))
        key.endsWith("right") -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Kanan", tint = TextWhite, modifier = Modifier.size(22.dp))
        key == "skill1" -> SkillIconCanvas(heroId, 1, false, Modifier.fillMaxSize().padding(11.dp))
        key == "skill2" -> SkillIconCanvas(heroId, 2, false, Modifier.fillMaxSize().padding(11.dp))
        key == "skill3" -> SkillIconCanvas(heroId, 3, false, Modifier.fillMaxSize().padding(11.dp))
        key == "ult" -> SkillIconCanvas(heroId, 4, false, Modifier.fillMaxSize().padding(11.dp))
        else -> Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.24f
            when {
                key.endsWith("punch") -> drawFistIcon(c, r, TextWhite)
                key.endsWith("kick") -> drawKickFootIcon(c, r, TextWhite)
                key.endsWith("block") -> drawRuneShieldIcon(c, r, TextWhite, SintaCyan)
                key.endsWith("jump") -> drawUpArrowIcon(c, r, TextWhite)
                key.endsWith("ult") -> {
                    drawCircle(Color(0xFFE879F9), radius = r * 0.72f, center = c, style = Stroke(width = 3f))
                    drawCircle(GoldCoin, radius = r * 0.3f, center = c)
                }
            }
        }
    }
}
