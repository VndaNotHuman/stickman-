package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.HeroBadge
import com.example.game.HeroGuideData
import com.example.game.SkillPhase
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.components.drawSegmentedFighter
import com.example.ui.theme.EnergyCyanBright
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full scrollable Hero Info / Detail modal accessible from Character Select and Upgrade screens.
 * Includes a live animated Skill Preview rendered with the real drawSegmentedFighter rig!
 */
@Composable
fun HeroInfoDialog(
    characterId: CharacterId,
    isFavorite: Boolean,
    skinId: String?,
    onToggleFavorite: (CharacterId) -> Unit,
    onTryInTraining: (CharacterId) -> Unit,
    onDismiss: () -> Unit
) {
    val def = remember(characterId) { GameData.getCharacter(characterId) }
    val info = remember(characterId) { HeroGuideData.getInfo(characterId) }
    val skin = remember(characterId, skinId) { GameData.getSkin(skinId, characterId) }

    // Local preview animation state (0 = IDLE, 1..3 = Skill 1..3, 4 = Ulti)
    var previewSlot by remember(characterId) { mutableIntStateOf(0) }
    var previewElapsed by remember(characterId) { mutableFloatStateOf(0f) }
    var idleTime by remember(characterId) { mutableFloatStateOf(0f) }
    val previewDuration = if (previewSlot == 4) 1.35f else 1.05f

    LaunchedEffect(characterId, previewSlot) {
        var last = 0L
        while (true) {
            withFrameNanos { ns ->
                if (last != 0L) {
                    val dt = ((ns - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    idleTime += dt
                    if (previewSlot != 0) {
                        previewElapsed += dt
                        if (previewElapsed >= previewDuration) {
                            previewSlot = 0
                            previewElapsed = 0f
                        }
                    }
                }
                last = ns
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF140829), ShadowSurface, ShadowDeep))
                )
                .border(2.dp, def.glowColor, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    CharacterPortraitBadge(
                        characterId = characterId,
                        borderColor = def.glowColor,
                        auraColor = skin.auraColor,
                        modifier = Modifier.size(48.dp)
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = info.name.uppercase(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Black),
                                color = def.glowColor
                            )
                            info.badge?.let { badge ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (badge == HeroBadge.BARU) Color(0xFF16A34A) else Color(0xFFF59E0B))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(badge.label, fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            InfoPill(info.rangeLabel, SintaCyan)
                            InfoPill(
                                "Tingkat: ${info.difficultyLabel}",
                                when (info.difficultyLabel) {
                                    "Gampang" -> Color(0xFF4ADE80)
                                    "Susah" -> HpRed
                                    else -> GoldCoin
                                }
                            )
                            InfoPill(def.weaponName, EzaPurpleBright)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Favorite star button
                    IconButton(
                        onClick = { onToggleFavorite(characterId) },
                        modifier = Modifier.size(48.dp).testTag("btn_hero_info_favorite")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = if (isFavorite) "Hapus Favorit" else "Tambah Favorit",
                            tint = if (isFavorite) GoldCoin else TextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    // Coba Hero Ini -> Training Mode
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                            .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
                            .clickable { onTryInTraining(characterId) }
                            .padding(horizontal = 12.dp)
                            .testTag("btn_try_hero_training")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextWhite, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Coba Hero Ini", fontSize = 12.sp, fontWeight = FontWeight.Black, color = TextWhite)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("btn_close_hero_info")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = TextWhite)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Scrollable Body: Split Row (Preview + Stats on left, Skills/Passive/Combos/Matchups on right)
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left column: Live Skill Preview + Proportional Stat Bars
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Live Animated Stickman Preview Box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0518))
                            .border(1.5.dp, def.primaryColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val previewTitle = when (previewSlot) {
                            1 -> "Preview: ${def.skills.getOrNull(0)?.name ?: "Skill 1"}"
                            2 -> "Preview: ${def.skills.getOrNull(1)?.name ?: "Skill 2"}"
                            3 -> "Preview: ${def.skills.getOrNull(2)?.name ?: "Skill 3"}"
                            4 -> "Preview Ulti: ${def.ultimateName}"
                            else -> "Preview Gerakan (ketuk tombol di bawah)"
                        }
                        Text(
                            text = previewTitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (previewSlot == 4) GoldCoin else SintaCyan
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(138.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF1A0D38), Color(0xFF0F0820), Color(0xFF22143A))
                                    )
                                )
                                .testTag("hero_skill_preview_canvas")
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val groundY = size.height * 0.84f
                                // Subtle rune circle floor
                                drawOval(
                                    color = def.glowColor.copy(alpha = 0.22f),
                                    topLeft = Offset(size.width * 0.14f, groundY - 12f),
                                    size = Size(size.width * 0.72f, 24f)
                                )
                                drawLine(
                                    color = def.primaryColor.copy(alpha = 0.55f),
                                    start = Offset(12f, groundY),
                                    end = Offset(size.width - 12f, groundY),
                                    strokeWidth = 2f
                                )

                                val progress = if (previewSlot != 0) (previewElapsed / previewDuration).coerceIn(0f, 1f) else 0f
                                val action = when (previewSlot) {
                                    4 -> FighterAction.ULTIMATE
                                    1, 2, 3 -> FighterAction.SKILL
                                    else -> FighterAction.IDLE
                                }
                                val phase = when {
                                    previewSlot == 0 -> SkillPhase.NONE
                                    progress < 0.22f -> SkillPhase.WINDUP
                                    progress < 0.74f -> SkillPhase.ACTIVE
                                    else -> SkillPhase.RECOVERY
                                }
                                val fighter = FighterState(
                                    slot = 0,
                                    characterId = characterId,
                                    skinId = skin.id,
                                    skinRarity = skin.rarity,
                                    auraColor = skin.auraColor,
                                    scarfColor = skin.scarfColor,
                                    eyeColor = skin.eyeColor,
                                    x = 120f,
                                    y = if (previewSlot == 2 && progress in 0.2f..0.7f) 26f * sin(progress * PI.toFloat()) else 0f,
                                    facing = 1,
                                    hp = def.maxHp.toFloat(),
                                    maxHp = def.maxHp.toFloat(),
                                    action = action,
                                    actionTimer = previewElapsed,
                                    actionDuration = previewDuration,
                                    skillPhase = phase,
                                    skillSlotActive = if (previewSlot in 1..3) previewSlot else 0,
                                    skillAnimTimer = previewElapsed,
                                    skillAnimDuration = previewDuration,
                                    torsoLeanDeg = if (phase == SkillPhase.ACTIVE) 16f else if (phase == SkillPhase.WINDUP) -10f else 0f,
                                    spiritLunge = if (phase == SkillPhase.ACTIVE) 1f else 0f
                                )
                                val scale = (size.height / 185f).coerceIn(0.65f, 1.05f)
                                drawSegmentedFighter(
                                    f = fighter,
                                    scaleX = size.width / 320f,
                                    groundY = groundY,
                                    scaleY = scale,
                                    animTime = idleTime,
                                    ox = 0f,
                                    oy = 0f,
                                    forcedKneelByEza = false
                                )

                                // Dynamic skill effect bursts in preview!
                                if (previewSlot != 0 && progress > 0.16f) {
                                    val effP = ((progress - 0.16f) / 0.84f).coerceIn(0f, 1f)
                                    val fxOriginX = size.width * 0.43f
                                    val fxY = groundY - 46f * scale
                                    val col = if (previewSlot == 4) GoldCoin else def.glowColor
                                    when (previewSlot) {
                                        1 -> {
                                            // Fast forward slash / projectile streak
                                            val px = fxOriginX + effP * (size.width * 0.46f)
                                            drawLine(col, Offset(px - 36f, fxY), Offset(px + 20f, fxY), strokeWidth = 10f * (1f - effP * 0.4f), cap = StrokeCap.Round)
                                            drawCircle(Color.White.copy(alpha = 0.85f * (1f - effP * 0.6f)), radius = 14f * (1f - effP * 0.35f), center = Offset(px + 12f, fxY))
                                        }
                                        2 -> {
                                            // Expanding ring / area vortex
                                            val rad = 18f + effP * 64f
                                            drawCircle(col.copy(alpha = (1f - effP) * 0.78f), radius = rad, center = Offset(fxOriginX + 38f, fxY + 12f), style = Stroke(width = 6f))
                                            drawCircle(Color.White.copy(alpha = (1f - effP) * 0.45f), radius = rad * 0.65f, center = Offset(fxOriginX + 38f, fxY + 12f), style = Stroke(width = 2.5f))
                                        }
                                        3 -> {
                                            // Orbiting energy orbs + ground pulse
                                            for (i in 0..2) {
                                                val ang = effP * PI.toFloat() * 4f + i * 2.09f
                                                val ox = fxOriginX + 26f + cos(ang) * (26f + effP * 42f)
                                                val oy = fxY + sin(ang) * 18f
                                                drawCircle(col.copy(alpha = (1f - effP * 0.6f)), radius = 9f, center = Offset(ox, oy))
                                            }
                                            drawLine(col.copy(alpha = 0.7f * (1f - effP)), Offset(fxOriginX - 10f, groundY - 4f), Offset(fxOriginX + 120f * effP, groundY - 4f), strokeWidth = 8f)
                                        }
                                        4 -> {
                                            // Grand Ultimate wave / ray + starburst
                                            val waveX = fxOriginX + effP * (size.width * 0.50f)
                                            val wave = Path().apply {
                                                moveTo(waveX - 42f, groundY)
                                                quadraticTo(waveX + 12f, fxY - 46f, waveX + 30f, groundY)
                                                close()
                                            }
                                            drawPath(wave, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f * (1f - effP * 0.5f)), def.glowColor.copy(alpha = 0.7f * (1f - effP * 0.5f)))))
                                            drawCircle(GoldCoin.copy(alpha = (1f - effP) * 0.55f), radius = 24f + effP * 58f, center = Offset(fxOriginX, fxY), style = Stroke(width = 5f))
                                        }
                                    }
                                }
                            }
                        }

                        // Preview Trigger Buttons (S1 / S2 / S3 / Ulti)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf(1 to "S1", 2 to "S2", 3 to "S3", 4 to "ULTI").forEach { (slot, label) ->
                                val active = previewSlot == slot
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                active && slot == 4 -> GoldCoin.copy(alpha = 0.35f)
                                                active -> def.glowColor.copy(alpha = 0.32f)
                                                else -> ShadowSurface
                                            }
                                        )
                                        .border(
                                            1.5.dp,
                                            if (slot == 4) GoldCoin else if (active) def.glowColor else Color.White.copy(alpha = 0.2f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            previewSlot = slot
                                            previewElapsed = 0f
                                        }
                                        .testTag("btn_preview_skill_$slot")
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (slot == 4) GoldCoin else TextWhite
                                    )
                                }
                            }
                        }
                    }

                    // Base Stats with proportional color bars (live values from GameData!)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.4f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("STAT DASAR", fontSize = 11.sp, fontWeight = FontWeight.Black, color = GoldCoin)
                        StatBarRow("HP Maksimal", "${info.stats.hp}", info.stats.hpRatio, Color(0xFF4ADE80))
                        StatBarRow("Damage Pukul", "${info.stats.punchDamage}", info.stats.punchRatio, Color(0xFFFF6E40))
                        StatBarRow("Damage Tendang", "${info.stats.kickDamage}", info.stats.kickRatio, GoldCoin)
                        StatBarRow("Kecepatan Gerak", "${info.stats.speedPct}%", info.stats.speedRatio, EnergyCyanBright)
                        StatBarRow("Pertahanan Blok", "${info.stats.defensePct}%", info.stats.defenseRatio, EzaPurpleBright)
                    }
                }

                // Right column: Skills, Ulti, Passive, Combos, Matchups
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Passive card
                    InfoSectionCard(title = "PASIF — ${info.passiveName}", accent = GoldCoin) {
                        Text("Syarat: ${info.passiveTrigger}", fontSize = 11.sp, color = GoldCoin, fontWeight = FontWeight.Bold)
                        Text(info.passiveEffect, fontSize = 12.sp, color = TextWhite)
                    }

                    // Skills 1..3
                    info.skills.forEach { sk ->
                        InfoSectionCard(title = "SKILL ${sk.slot} — ${sk.name}", accent = SintaCyan) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InfoPill("Dmg: ${sk.damageText}", Color(0xFFFF6E40))
                                InfoPill("CD: ${sk.cooldownSec} dtk", EnergyCyanBright)
                            }
                            Text(sk.description, fontSize = 12.sp, color = TextWhite)
                            Text("Efek: ${sk.effects}", fontSize = 11.sp, color = TextMuted)
                        }
                    }

                    // Ultimate card
                    InfoSectionCard(title = "ULTI — ${info.ultName}", accent = EzaMagentaRift) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            InfoPill("Dmg: ${info.ultDamageText}", GoldCoin)
                            InfoPill("Energi: 100%", EzaPurpleBright)
                        }
                        Text(info.ultDesc, fontSize = 12.sp, color = TextWhite)
                        Text("Efek: ${info.ultEffects}", fontSize = 11.sp, color = TextMuted)
                    }

                    // Combo Rekomendasi (2-3 real working combos)
                    InfoSectionCard(title = "COMBO REKOMENDASI", accent = Color(0xFF4ADE80)) {
                        info.combos.forEachIndexed { idx, combo ->
                            Text("${idx + 1}. $combo", fontSize = 12.sp, color = TextWhite, fontWeight = FontWeight.Medium)
                        }
                    }

                    // Basic mechanics guide: Dash & Serangan Udara
                    InfoSectionCard(title = "DASH & SERANGAN UDARA", accent = SintaCyan) {
                        Text(
                            "• Dash: Pencet Kiri/Kanan 2x cepat (CD 1.8 detik, jarak pendek ~164 unit). Tidak kebal & tidak bisa serang di tengah dash, tapi selesai dash langsung bisa combo.",
                            fontSize = 11.sp,
                            color = TextWhite
                        )
                        Text(
                            "• Serangan Udara: Saat lompat, pencet Pukul (cepat, jarak dekat) atau Tendang (maju di udara). Maksimal 1x per lompatan & bisa diblokir.",
                            fontSize = 11.sp,
                            color = TextWhite
                        )
                    }

                    // Matchups (Kuat / Lemah Lawan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0B2418))
                                .border(1.dp, Color(0xFF4ADE80).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("KUAT LAWAN", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF4ADE80))
                            Text(info.strongAgainst, fontSize = 11.sp, color = TextWhite)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF2B0E17))
                                .border(1.dp, HpRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("LEMAH LAWAN", fontSize = 11.sp, fontWeight = FontWeight.Black, color = HpRed)
                            Text(info.weakAgainst, fontSize = 11.sp, color = TextWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBarRow(label: String, valueText: String, ratio: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 11.sp, color = TextMuted)
            Text(valueText, fontSize = 11.sp, color = TextWhite, fontWeight = FontWeight.Black)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0.08f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun InfoSectionCard(title: String, accent: Color, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Black, color = accent)
        content()
    }
}

@Composable
private fun InfoPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
