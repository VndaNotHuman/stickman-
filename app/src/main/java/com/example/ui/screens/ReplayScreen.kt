package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.BattleSnapshot
import com.example.game.GameData
import com.example.game.ReplayExportManager
import com.example.game.ReplayExportUiState
import com.example.game.ReplayMemoryCache
import com.example.game.ReplayRecord
import com.example.game.ReplaySizeFormat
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
import kotlinx.coroutines.delay

/**
 * Full-fidelity Replay System (last 5 replays rendered using the REAL ArenaCanvas!).
 * Preserves keepScreenOn and the latest GitHub dark palette, while supporting
 * background MP4 export (H.264 1280x720 30 FPS + synced AAC 44.1 kHz stereo SFX).
 */
@Composable
fun ReplayScreen(
    replays: List<ReplayRecord>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(context) {
        ReplayExportManager.ensureLoaded(context)
    }

    val exportState by ReplayExportManager.state.collectAsStateWithLifecycle()
    val downloads by ReplayExportManager.downloads.collectAsStateWithLifecycle()
    val showExportDialog by ReplayExportManager.showDialog.collectAsStateWithLifecycle()
    var activeReplay by remember { mutableStateOf<ReplayRecord?>(null) }
    var pendingPermissionReplay by remember { mutableStateOf<ReplayRecord?>(null) }
    var localPlayerError by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Export proceeds regardless of whether notification permission was granted or denied!
        val rep = pendingPermissionReplay
        pendingPermissionReplay = null
        if (rep != null) {
            ReplayExportManager.requestExport(context, rep)
        }
    }

    fun triggerDownload(rep: ReplayRecord) {
        val current = exportState
        if (current is ReplayExportUiState.Exporting) {
            if (current.replayId == rep.id) {
                ReplayExportManager.openDialog()
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingPermissionReplay = rep
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        ReplayExportManager.requestExport(context, rep)
    }

    if (activeReplay != null) {
        ReplayPlayerView(activeReplay!!) { activeReplay = null }
        return
    }

    val activeExport = exportState as? ReplayExportUiState.Exporting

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
                Spacer(Modifier.weight(1f))
                if (activeExport != null && !showExportDialog) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SintaCyan.copy(alpha = 0.16f))
                            .border(1.dp, SintaCyan, RoundedCornerShape(10.dp))
                            .clickable { ReplayExportManager.openDialog() }
                            .padding(horizontal = 12.dp)
                            .testTag("chip_active_export"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Export ${activeExport.percent}% • ${ReplaySizeFormat.formatMb(activeExport.currentBytes)}",
                            color = SintaCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (replays.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada replay tersimpan. Mainkan pertarungan dulu!", color = TextMuted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(replays, key = { it.id }) { rep ->
                        val hasFullCache = ReplayMemoryCache.get(rep.id) != null
                        val downloaded = downloads[rep.id]
                        val isThisExporting = activeExport?.replayId == rep.id
                        val isOtherExporting = activeExport != null && !isThisExporting
                        val buttonText = when {
                            isThisExporting -> "Mengexport ${activeExport?.percent ?: 0}%"
                            isOtherExporting -> "Sedang mengexport video lain"
                            else -> "Download MP4"
                        }
                        val buttonColor = when {
                            isOtherExporting -> TextMuted
                            isThisExporting -> GoldCoin
                            else -> SintaCyan
                        }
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
                                val sizePart = if (downloaded != null && downloaded.sizeBytes > 0L) {
                                    " • MP4: ${ReplaySizeFormat.formatMb(downloaded.sizeBytes)}"
                                } else ""
                                Text(
                                    "Pemenang: ${rep.winnerName} • ${rep.durationSec}dtk • ${rep.date}" +
                                        (if (rep.is2v2) " • 2v2" else "") +
                                        (if (hasFullCache) " • FULL FX" else "") +
                                        sizePart,
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isOtherExporting) Color.White.copy(alpha = 0.06f) else buttonColor.copy(alpha = 0.16f))
                                    .border(1.2.dp, buttonColor, RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isOtherExporting) { triggerDownload(rep) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("btn_download_mp4_${rep.id}")
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = buttonText,
                                    tint = buttonColor
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    buttonText,
                                    color = buttonColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1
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

        // Export progress / result dialog (stays synced with background ReplayExportManager)
        val curState = exportState
        val missingPlayerMsg = localPlayerError
        if (showExportDialog && curState !is ReplayExportUiState.Idle) {
            Dialog(
                onDismissRequest = {
                    if (curState is ReplayExportUiState.Exporting) {
                        ReplayExportManager.hideDialog()
                    } else {
                        ReplayExportManager.dismissState()
                    }
                },
                properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ShadowSurface)
                        .border(2.dp, when (curState) {
                            is ReplayExportUiState.Success -> Color(0xFF4ADE80)
                            is ReplayExportUiState.Error -> BossCrimson
                            is ReplayExportUiState.Cancelled -> GoldCoin
                            else -> SintaCyan
                        }, RoundedCornerShape(18.dp))
                        .padding(20.dp)
                ) {
                    when (curState) {
                        is ReplayExportUiState.Exporting -> {
                            val curMb = ReplaySizeFormat.formatMb(curState.currentBytes)
                            val estMb = ReplaySizeFormat.formatMb(curState.estimatedTotalBytes)
                            Text(
                                "Mengexport video... ${curState.percent}% - $curMb",
                                color = SintaCyan,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                modifier = Modifier.testTag("export_progress_text")
                            )
                            Text(curState.fileName, color = TextMuted, fontSize = 12.sp)
                            LinearProgressIndicator(
                                progress = { (curState.percent / 100f).coerceIn(0f, 1f) },
                                color = GoldCoin,
                                trackColor = Color.Black.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            )
                            Text(
                                "$curMb dari sekitar $estMb  •  1280×720 30 FPS (H.264 + AAC)",
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.testTag("export_size_text")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { ReplayExportManager.hideDialog() },
                                    colors = ButtonDefaults.buttonColors(containerColor = EzaPurple),
                                    modifier = Modifier.height(48.dp).testTag("btn_hide_export_dialog")
                                ) {
                                    Text("Latar Belakang", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { ReplayExportManager.cancelExport(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BossCrimson),
                                    modifier = Modifier.height(48.dp).testTag("btn_cancel_export")
                                ) {
                                    Text("Batal", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        is ReplayExportUiState.Success -> {
                            val sizeMb = ReplaySizeFormat.formatMb(curState.sizeBytes)
                            Text(
                                "Video berhasil didownload ($sizeMb)",
                                color = Color(0xFF4ADE80),
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                modifier = Modifier.testTag("export_success_text")
                            )
                            val audioNote = if (curState.hasAudio) " • Dengan audio SFX" else " • Tanpa suara (fallback)"
                            Text(
                                "Tersimpan di ${curState.locationLabel} (${curState.durationSec} dtk)$audioNote",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val opened = ReplayVideoExporter.openExportedVideo(context, curState.uri)
                                        if (!opened) {
                                            localPlayerError = "Aplikasi pemutar video tidak ditemukan. Video tetap tersimpan aman di ${curState.locationLabel}."
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = ShadowDeep),
                                    modifier = Modifier.height(48.dp).testTag("btn_open_video")
                                ) {
                                    Text("Buka Video", fontWeight = FontWeight.Black)
                                }
                                Button(
                                    onClick = { ReplayExportManager.dismissState() },
                                    colors = ButtonDefaults.buttonColors(containerColor = EzaPurple),
                                    modifier = Modifier.height(48.dp).testTag("btn_close_export_dialog")
                                ) {
                                    Text("Tutup", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        is ReplayExportUiState.Cancelled -> {
                            Text("Download Dibatalkan", color = GoldCoin, fontWeight = FontWeight.Black, fontSize = 17.sp)
                            Text(
                                "Export dibatalkan dan file sementara yang belum selesai sudah dihapus.",
                                color = TextWhite,
                                fontSize = 12.sp
                            )
                            Button(
                                onClick = { ReplayExportManager.dismissState() },
                                colors = ButtonDefaults.buttonColors(containerColor = EzaPurple),
                                modifier = Modifier.height(48.dp).testTag("btn_close_export_dialog")
                            ) {
                                Text("Tutup", fontWeight = FontWeight.Bold)
                            }
                        }
                        is ReplayExportUiState.Error -> {
                            Text("Gagal Download MP4", color = BossCrimson, fontWeight = FontWeight.Black, fontSize = 17.sp)
                            Text(
                                "${curState.message} File sementara sudah dihapus.",
                                color = TextWhite,
                                fontSize = 12.sp
                            )
                            Button(
                                onClick = { ReplayExportManager.dismissState() },
                                colors = ButtonDefaults.buttonColors(containerColor = EzaPurple),
                                modifier = Modifier.height(48.dp).testTag("btn_close_export_dialog")
                            ) {
                                Text("Tutup", fontWeight = FontWeight.Bold)
                            }
                        }
                        ReplayExportUiState.Idle -> Unit
                    }
                }
            }
        }

        if (missingPlayerMsg != null) {
            Dialog(onDismissRequest = { localPlayerError = null }) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ShadowSurface)
                        .border(2.dp, GoldCoin, RoundedCornerShape(18.dp))
                        .padding(20.dp)
                ) {
                    Text("Aplikasi Pemutar Tidak Ditemukan", color = GoldCoin, fontWeight = FontWeight.Black, fontSize = 17.sp)
                    Text(missingPlayerMsg, color = TextWhite, fontSize = 12.sp)
                    Button(
                        onClick = { localPlayerError = null },
                        colors = ButtonDefaults.buttonColors(containerColor = EzaPurple),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Tutup", fontWeight = FontWeight.Bold)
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
        if (currentSnapshot != null) {
            ArenaCanvas(
                snapshot = currentSnapshot,
                animTime = animTime,
                modifier = Modifier.fillMaxSize()
            )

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
