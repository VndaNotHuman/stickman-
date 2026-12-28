package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ReplayRecord
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.delay

/**
 * BAGIAN 11: Replay list (last 5) + interactive playback viewer (0.5x / 1x / 2x / 4x + ult slow-mo!).
 */
@Composable
fun ReplayScreen(
    replays: List<ReplayRecord>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var activeReplay by remember { mutableStateOf<ReplayRecord?>(null) }

    if (activeReplay != null) {
        ReplayPlayerView(activeReplay!!) { activeReplay = null }
        return
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A0419), ShadowDeep)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("btn_replay_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                }
                Text("REPLAY PERTARUNGAN (5 TERAKHIR)", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp), color = TextWhite)
            }

            if (replays.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada replay tersimpan. Mainkan pertarungan dulu!", color = TextMuted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(replays, key = { it.id }) { rep ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ShadowSurface)
                                .border(1.5.dp, EzaPurple, RoundedCornerShape(14.dp))
                                .clickable { activeReplay = rep }
                                .padding(14.dp)
                        ) {
                            Column {
                                Text(rep.title, color = TextWhite, fontWeight = FontWeight.Black, fontSize = 15.sp)
                                Text("Pemenang: ${rep.winnerName} • ${rep.durationSec}dtk • ${rep.date}", color = TextMuted, fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PlayCircle, contentDescription = "Putar", tint = GoldCoin)
                                Spacer(Modifier.width(4.dp))
                                Text("TONTON", color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayPlayerView(replay: ReplayRecord, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    var speed by remember { mutableFloatStateOf(1f) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    val maxT = replay.frames.lastOrNull()?.t ?: 1f

    val currentFrame = remember(elapsed, replay) {
        replay.frames.lastOrNull { it.t <= elapsed } ?: replay.frames.firstOrNull()
    }

    LaunchedEffect(speed, replay) {
        while (elapsed < maxT) {
            delay(33L)
            // Slow motion automatically during ultimate moments!
            val ultSlow = if (currentFrame?.isUltMoment == true) 0.4f else 1f
            elapsed = (elapsed + 0.033f * speed * ultSlow).coerceAtMost(maxT)
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF06030D))) {
        if (currentFrame != null) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height; val groundY = h * 0.80f
                val sx = w / 1000f; val sy = h / 460f
                // Arena tint
                drawRect(if (currentFrame.isUltMoment) Color(0xFF1F0733) else Color(0xFF0D0820))
                drawRect(Color(0xFF05020C), Offset(0f, groundY), Size(w, h - groundY))
                drawLine(EzaPurple, Offset(0f, groundY), Offset(w, groundY), strokeWidth = 3f)

                // Draw p1 & p2 stylized sticks synced to recorded actions
                listOf(currentFrame.p1 to SintaCyan, currentFrame.p2 to BossCrimson).forEach { (f, col) ->
                    val fx = f.x * sx
                    val fy = groundY - f.y * sy
                    drawCircle(col, 16f * sy, Offset(fx, fy - 84f * sy))
                    drawRect(col.copy(alpha = 0.85f), Offset(fx - 14f * sx, fy - 66f * sy), Size(28f * sx, 66f * sy))
                }
            }

            // Replay HUD bars
            Row(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp).align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${replay.p1Char.displayName} ${currentFrame.p1.hp.toInt()}/${currentFrame.p1.maxHp.toInt()}", color = SintaCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Box(Modifier.fillMaxWidth().height(10.dp).background(Color.DarkGray, RoundedCornerShape(5.dp))) {
                        Box(Modifier.fillMaxWidth((currentFrame.p1.hp / currentFrame.p1.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)).height(10.dp).background(SintaCyan, RoundedCornerShape(5.dp)))
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("${replay.p2Char.displayName} ${currentFrame.p2.hp.toInt()}/${currentFrame.p2.maxHp.toInt()}", color = BossCrimson, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Box(Modifier.fillMaxWidth().height(10.dp).background(Color.DarkGray, RoundedCornerShape(5.dp))) {
                        Box(Modifier.fillMaxWidth((currentFrame.p2.hp / currentFrame.p2.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)).height(10.dp).background(BossCrimson, RoundedCornerShape(5.dp)))
                    }
                }
            }

            if (currentFrame.banner.isNotEmpty()) {
                Text(currentFrame.banner, color = GoldCoin, fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.Center))
            }
        }

        // Bottom controls
        Row(
            Modifier.fillMaxWidth().align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 1f, 2f, 4f).forEach { sp ->
                    val act = speed == sp
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (act) EzaPurple else ShadowSurface)
                            .border(1.5.dp, if (act) GoldCoin else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .clickable { speed = sp }.padding(horizontal = 12.dp)
                    ) { Text("${sp}x", color = TextWhite, fontWeight = FontWeight.Bold) }
                }
            }
            Text("${elapsed.toInt()}s / ${maxT.toInt()}s", color = GoldCoin, fontWeight = FontWeight.Bold)
            Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = BossCrimson), modifier = Modifier.height(48.dp)) {
                Text("TUTUP", fontWeight = FontWeight.Bold)
            }
        }
    }
}
