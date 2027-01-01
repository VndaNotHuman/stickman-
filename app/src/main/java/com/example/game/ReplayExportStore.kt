package com.example.game

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale

/** Metadata persisted per replay after a successful MP4 export. */
data class DownloadedReplayInfo(
    val replayId: String,
    val fileName: String,
    val uriString: String,
    val locationLabel: String,
    val sizeBytes: Long,
    val durationSec: Int,
    val hasAudio: Boolean
)

/** Live UI state for background replay MP4 exports. */
sealed interface ReplayExportUiState {
    data object Idle : ReplayExportUiState

    data class Exporting(
        val replayId: String,
        val title: String,
        val fileName: String,
        val percent: Int,
        val currentBytes: Long,
        val estimatedTotalBytes: Long
    ) : ReplayExportUiState

    data class Success(
        val replayId: String,
        val uri: Uri,
        val fileName: String,
        val locationLabel: String,
        val sizeBytes: Long,
        val durationSec: Int,
        val hasAudio: Boolean
    ) : ReplayExportUiState

    data class Cancelled(val replayId: String) : ReplayExportUiState

    data class Error(val replayId: String, val message: String) : ReplayExportUiState
}

/** Progress snapshot emitted while exporting video + audio frames. */
data class ReplayExportProgress(
    val percent: Int,
    val currentBytes: Long,
    val estimatedTotalBytes: Long
)

/** Human-readable Indonesian file size formatter (e.g., "3,2 MB", "8,4 MB"). */
object ReplaySizeFormat {
    fun formatMb(bytes: Long): String {
        val mb = (bytes.coerceAtLeast(0L).toDouble()) / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb).replace('.', ',')
    }
}

/**
 * Lightweight SharedPreferences store for downloaded MP4 sizes & URIs per replay id.
 * Keeps ReplayRecord / GameStorage completely untouched.
 */
object ReplayDownloadStore {
    private const val PREFS_NAME = "replay_mp4_downloads"
    private const val KEY_MAP = "downloads_json"

    fun loadAll(context: Context): Map<String, DownloadedReplayInfo> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_MAP, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val o = obj.getJSONObject(id)
                    put(
                        id,
                        DownloadedReplayInfo(
                            replayId = id,
                            fileName = o.optString("fileName", ""),
                            uriString = o.optString("uri", ""),
                            locationLabel = o.optString("loc", ""),
                            sizeBytes = o.optLong("size", 0L),
                            durationSec = o.optInt("dur", 0),
                            hasAudio = o.optBoolean("audio", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun save(context: Context, info: DownloadedReplayInfo) {
        val current = loadAll(context).toMutableMap()
        current[info.replayId] = info
        val root = JSONObject()
        current.forEach { (id, d) ->
            root.put(
                id,
                JSONObject().apply {
                    put("fileName", d.fileName)
                    put("uri", d.uriString)
                    put("loc", d.locationLabel)
                    put("size", d.sizeBytes)
                    put("dur", d.durationSec)
                    put("audio", d.hasAudio)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MAP, root.toString())
            .apply()
    }
}

/**
 * Process-scoped coordinator allowing MP4 exports to survive screen navigation,
 * returning to menu, or starting a battle. Only one export runs at a time.
 */
object ReplayExportManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow<ReplayExportUiState>(ReplayExportUiState.Idle)
    val state: StateFlow<ReplayExportUiState> = _state.asStateFlow()

    private val _downloads = MutableStateFlow<Map<String, DownloadedReplayInfo>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadedReplayInfo>> = _downloads.asStateFlow()

    @Volatile
    private var activeReplay: ReplayRecord? = null
    @Volatile
    private var activeJob: Job? = null
    @Volatile
    private var dialogOpen = false

    private val _showDialog = MutableStateFlow(false)
    val showDialog: StateFlow<Boolean> = _showDialog.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (_downloads.value.isEmpty()) {
            _downloads.value = ReplayDownloadStore.loadAll(context.applicationContext)
        }
    }

    fun isExporting(): Boolean = _state.value is ReplayExportUiState.Exporting

    fun activeReplayId(): String? = (_state.value as? ReplayExportUiState.Exporting)?.replayId

    fun peekPendingReplay(): ReplayRecord? = activeReplay

    fun openDialog() {
        dialogOpen = true
        _showDialog.value = true
    }

    fun hideDialog() {
        dialogOpen = false
        _showDialog.value = false
    }

    fun dismissState() {
        if (_state.value !is ReplayExportUiState.Exporting) {
            _state.value = ReplayExportUiState.Idle
            hideDialog()
        }
    }

    /** Starts an export via ReplayExportService (foreground), with direct coroutine fallback. */
    fun requestExport(context: Context, replay: ReplayRecord) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        if (isExporting()) {
            if (activeReplayId() == replay.id) openDialog()
            return
        }
        activeReplay = replay
        val fileName = ReplayVideoExporter.buildFileName(replay)
        val estBytes = ReplayVideoExporter.estimateInitialBytes(replay)
        _state.value = ReplayExportUiState.Exporting(
            replayId = replay.id,
            title = replay.title,
            fileName = fileName,
            percent = 0,
            currentBytes = 0L,
            estimatedTotalBytes = estBytes
        )
        openDialog()

        val startedService = runCatching {
            ReplayExportService.start(appCtx)
            true
        }.getOrDefault(false)

        if (!startedService) {
            // Fallback so denied notification/FGS restriction never blocks export
            runExportJob(appCtx, replay, onNotifyProgress = null, onNotifyDone = null)
        }
    }

    /** Runs the actual export coroutine (called either from ReplayExportService or fallback). */
    internal fun runExportJob(
        appContext: Context,
        replay: ReplayRecord,
        onNotifyProgress: ((ReplayExportUiState.Exporting) -> Unit)?,
        onNotifyDone: ((ReplayExportUiState) -> Unit)?
    ): Job {
        activeJob?.cancel()
        val fileName = ReplayVideoExporter.buildFileName(replay)
        val job = scope.launch {
            val result = ReplayVideoExporter.exportToMp4(appContext, replay) { prog ->
                val exporting = ReplayExportUiState.Exporting(
                    replayId = replay.id,
                    title = replay.title,
                    fileName = fileName,
                    percent = prog.percent,
                    currentBytes = prog.currentBytes,
                    estimatedTotalBytes = prog.estimatedTotalBytes
                )
                _state.value = exporting
                onNotifyProgress?.invoke(exporting)
            }
            val finalState: ReplayExportUiState = when (result) {
                is ReplayExportResult.Success -> {
                    val info = DownloadedReplayInfo(
                        replayId = replay.id,
                        fileName = result.fileName,
                        uriString = result.uri.toString(),
                        locationLabel = result.locationLabel,
                        sizeBytes = result.sizeBytes,
                        durationSec = result.durationSec,
                        hasAudio = result.hasAudio
                    )
                    ReplayDownloadStore.save(appContext, info)
                    _downloads.value = _downloads.value + (replay.id to info)
                    ReplayExportUiState.Success(
                        replayId = replay.id,
                        uri = result.uri,
                        fileName = result.fileName,
                        locationLabel = result.locationLabel,
                        sizeBytes = result.sizeBytes,
                        durationSec = result.durationSec,
                        hasAudio = result.hasAudio
                    )
                }
                ReplayExportResult.Cancelled -> ReplayExportUiState.Cancelled(replay.id)
                is ReplayExportResult.Error -> ReplayExportUiState.Error(replay.id, result.message)
            }
            activeReplay = null
            activeJob = null
            _state.value = finalState
            onNotifyDone?.invoke(finalState)
        }
        activeJob = job
        return job
    }

    fun cancelExport(context: Context, fromService: Boolean = false) {
        val currentId = activeReplayId().orEmpty()
        activeJob?.cancel()
        activeJob = null
        activeReplay = null
        if (!fromService) {
            runCatching { ReplayExportService.cancel(context.applicationContext) }
        }
        if (_state.value is ReplayExportUiState.Exporting) {
            _state.value = ReplayExportUiState.Cancelled(currentId)
        }
    }
}
