package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.BattleSnapshot
import com.example.game.GameData
import com.example.game.ReplayExportResult
import com.example.game.ReplayMemoryCache
import com.example.game.ReplayRecord
import com.example.game.ReplayVideoExporter
import com.example.game.buildReplaySnapshot
import com.example.ui.components.ArenaCanvas
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-fidelity Replay System (last 5 replays rendered using the REAL ArenaCanvas!).
 * Plays exact recorded BattleSnapshot frames when available in memory, and reconstructs
 * full-sprite arena snapshots from JSON metadata for persisted replays across restarts.
 */
private sealed interface ExportDialogState {
    data object Idle : ExportDialogState
    data class Exporting(val title: String, val fileName: String, val progress: Int) : ExportDialogState
    data class Success(val result: ReplayExportResult.Success) : ExportDialogState
    data class Message(val title: String, val body: String, val isError: Boolean) : ExportDialogState
}

@Composable
fun ReplayScreen(
    replays: List<ReplayRecord>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var activeReplay by remember { mutableStateOf<ReplayRecord?>(null) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var exportState by remember { mutableStateOf<ExportDialogState>(ExportDialogState.Idle) }
    var exportPercent by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            exportJob?.cancel()
            exportJob = null
        }
    }

    fun startExport(rep: ReplayRecord) {
        if (exportJob?.isActive == true) return
        val fileName = ReplayVideoExporter.buildFileName(rep)
        exportPercent = 0
        exportState = ExportDialogState.Exporting(rep.title, fileName, 0)
        exportJob = scope.launch {
            val result = ReplayVideoExporter.exportToMp4(context, rep) { pct ->
                exportPercent = pct
                exportState = ExportDialogState.Exporting(rep.title, fileName, pct)
            }
            exportJob = null
            exportState = when (result) {
                is ReplayExportResult.Success -> ExportDialogState.Success(result)
                ReplayExportResult.Cancelled -> ExportDialogState.Message(
                    title = "Download Dibatalkan",
                    body = "Export dibatalkan dan file sementara yang belum selesai sudah dihapus.",
                    isError = false
                )
                is ReplayExportResult.Error -> ExportDialogState.Message(
                    title = "Gagal Download MP4",
                    body = "${result.message} File sementara sudah dihapus.",
                    isError = true
                )
            }
        }
    }

    if (activeReplay != null) {
        ReplayPlayerView(activeReplay!!) { activeReplay = null }
        return
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF171B26), ShadowDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("btn_replay_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                }
                Text(
                    "REPLAY PERTARUNGAN (5 TERAKHIR)",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp),
                    color = GoldCoin
                )
            }

            if (replays.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada replay tersimpan. Mainkan pertarungan dulu!", color = TextMuted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(replays, key = { it.id }) { rep ->
                        val hasFullCache = ReplayMemoryCache.get(rep.id) != null
                        val isBusy = exportJob?.isActive == true
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ShadowSurface)
                                .border(1.dp, if (hasFullCache) GoldCoin else EzaPurple, RoundedCornerShape(14.dp))
                                .clickable { activeReplay = rep }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(rep.title, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "Pemenang: ${rep.winnerName} • ${rep.durationSec}dtk • ${rep.date}" +
                                        (if (rep.is2v2) " • 2v2" else "") +
                                        (if (hasFullCache) " • FULL FX" else ""),
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isBusy) Color.White.copy(alpha = 0.08f) else SintaCyan.copy(alpha = 0.16f))
                                    .border(1.2.dp, if (isBusy) TextMuted else SintaCyan, RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isBusy) { startExport(rep) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("btn_download_mp4_${rep.id}")
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = "Download MP4",
                                    tint = if (isBusy) TextMuted else SintaCyan
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Download MP4",
                                    color = if (isBusy) TextMuted else SintaCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 4.dp)
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = "Putar", tint = GoldCoin)
                                Spacer(Modifier.width(4.dp))
                                Text("TONTON", color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Export progress / result dialog
        val curState = exportState
        if (curState !is ExportDialogState.Idle) {
            Dialog(
                onDismissRequest = {
                    if (curState !is ExportDialogState.Exporting) {
                        exportState = ExportDialogState.Idle
                    }
                },
                properties = DialogProperties(dismissOnBackPress = curState !is ExportDialogState.Exporting, dismissOnClickOutside = false)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ShadowSurface)
                        .border(2.dp, when (curState) {
                            is ExportDialogState.Success -> Color(0xFF4ADE80)
                            is ExportDialogState.Message -> if (curState.isError) BossCrimson else GoldCoin
                            else -> SintaCyan
                        }, RoundedCornerShape(18.dp))
                        .padding(20.dp)
                ) {
                    when (curState) {
                        is ExportDialogState.Exporting -> {
                            Text("Merekam Video MP4...", color = SintaCyan, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Text(curState.fileName, color = TextMuted, fontSize = 12.sp)
                            LinearProgressIndicator(
                                progress = { (exportPercent / 100f).coerceIn(0f, 1f) },
                                color = GoldCoin,
                                trackColor = Color.Black.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            )
                            Text(
                                "${exportPercent}%  •  1280×720 30 FPS (H.264)",
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.testTag("export_progress_text")
                            )
                            Button(
                                onClick = {
                                    exportJob?.cancel()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BossCrimson),
                                modifier = Modifier.height(48.dp).testTag("btn_cancel_export")
                            ) {
                                Text("Batal", fontWeight = FontWeight.Bold)
                            }
                        }
                        is ExportDialogState.Success -> {
                            Text(
                                "Video berhasil didownload",
                                color = Color(0xFF4ADE80),
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                modifier = Modifier.testTag("export_success_text")
                            )
                            Text(
                                "Tersimpan di ${curState.result.locationLabel} (${curState.result.durationSec} dtk)",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val opened = ReplayVideoExporter.openExportedVideo(context, curState.result.uri)
                                        if (!opened) {
                                            exportState = ExportDialogState.Message(
                                                title = "Aplikasi Pemutar Tidak Ditemukan",
                                                body = "Video tetap tersimpan aman di ${curState.result.locationLabel}. Buka lewat Galeri atau File Manager HP.",
                                                isError = false
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = ShadowDeep),
                                    modifier = Modifier.height(48.dp).testTag("btn_open_video")
                                ) {
                                    Text("Buka Video", fontWeight = FontWeight.Black)
                                }
                                Button(
                                    onClick = { exportState = ExportDialogState.Idle },
                                    colors = ButtonDefaults.buttonColors(containerColor = EzaPurple),
                                    modifier = Modifier.height(48.dp).testTag("btn_close_export_dialog")
                                ) {
                                    Text("Tutup", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        is ExportDialogState.Message -> {
                            Text(
                                curState.title,
                                color = if (curState.isError) BossCrimson else GoldCoin,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp
                            )
                            Text(curState.body, color = TextWhite, fontSize = 12.sp)
                            Button(
                                onClick = { exportState = ExportDialogState.Idle },
                                colors = ButtonDefaults.buttonColors(containerColor = EzaPurple),
                                modifier = Modifier.height(48.dp).testTag("btn_close_export_dialog")
                            ) {
                                Text("Tutup", fontWeight = FontWeight.Bold)
                            }
                        }
                        ExportDialogState.Idle -> Unit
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
    var animTime by remember { mutableFloatStateOf(0f) }

    val cachedSnapshots = remember(replay.id) { ReplayMemoryCache.get(replay.id) }
    val maxT = remember(replay, cachedSnapshots) {
        cachedSnapshots?.lastOrNull()?.elapsedMatchTime
            ?: replay.frames.lastOrNull()?.t
            ?: 1f
    }

    val currentSnapshot: BattleSnapshot? = remember(elapsed, replay, cachedSnapshots, animTime) {
        buildReplaySnapshot(replay, cachedSnapshots, elapsed, animTime)
    }

    LaunchedEffect(speed, replay) {
        while (elapsed < maxT) {
            delay(33L)
            val ultSlow = if ((currentSnapshot?.ultimateOverlayTimer ?: 0f) > 0f) 0.45f else 1f
            elapsed = (elapsed + 0.033f * speed * ultSlow).coerceAtMost(maxT)
            animTime += 0.033f * speed
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0E1118))) {
        // REAL ArenaCanvas rendering real backdrop, sprites, effects, summons, puppets & fusion!
        if (currentSnapshot != null) {
            ArenaCanvas(
                snapshot = currentSnapshot,
                animTime = animTime,
                modifier = Modifier.fillMaxSize()
            )

            // Replay HUD bars (2 fighters or 4 fighters in 2v2!)
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ReplayHpBar(
                        label = currentSnapshot.p1.displayNameOverride ?: GameData.getCharacter(currentSnapshot.p1.characterId).name,
                        hp = currentSnapshot.p1.hp,
                        maxHp = currentSnapshot.p1.maxHp,
                        color = SintaCyan,
                        alignRight = false
                    )
                    currentSnapshot.p3?.let { p3 ->
                        if (!p3.isDead) {
                            ReplayHpBar(
                                label = p3.displayNameOverride ?: GameData.getCharacter(p3.characterId).name,
                                hp = p3.hp,
                                maxHp = p3.maxHp,
                                color = Color(0xFF60A5FA),
                                alignRight = false
                            )
                        }
                    }
                }
                Spacer(Modifier.width(18.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("REPLAY", color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                    ReplayHpBar(
                        label = currentSnapshot.p2.displayNameOverride ?: GameData.getCharacter(currentSnapshot.p2.characterId).name,
                        hp = currentSnapshot.p2.hp,
                        maxHp = currentSnapshot.p2.maxHp,
                        color = BossCrimson,
                        alignRight = true
                    )
                    currentSnapshot.p4?.let { p4 ->
                        if (!p4.isDead) {
                            ReplayHpBar(
                                label = p4.displayNameOverride ?: GameData.getCharacter(p4.characterId).name,
                                hp = p4.hp,
                                maxHp = p4.maxHp,
                                color = Color(0xFFFB7185),
                                alignRight = true
                            )
                        }
                    }
                }
            }

            if (currentSnapshot.bannerText.isNotEmpty()) {
                Text(
                    currentSnapshot.bannerText,
                    color = GoldCoin,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Bottom controls (0.5x / 1x / 2x / 4x + TUTUP)
        Row(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.55f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.5f, 1f, 2f, 4f).forEach { sp ->
                    val act = speed == sp
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (act) EzaPurple else ShadowSurface)
                            .border(1.dp, if (act) GoldCoin else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .clickable { speed = sp }
                            .padding(horizontal = 12.dp)
                    ) {
                        Text("${sp}x", color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text("${elapsed.toInt()}s / ${maxT.toInt()}s", color = GoldCoin, fontWeight = FontWeight.Bold)
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = BossCrimson),
                modifier = Modifier.height(48.dp).testTag("btn_close_replay")
            ) {
                Text("TUTUP", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReplayHpBar(
    label: String,
    hp: Float,
    maxHp: Float,
    color: Color,
    alignRight: Boolean
) {
    Column(horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start) {
        Text(
            "$label ${hp.toInt()}/${maxHp.toInt()}",
            color = TextWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.65f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth((hp / maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f))
                    .height(8.dp)
                    .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(color, RoundedCornerShape(4.dp))
            )
        }
    }
}
