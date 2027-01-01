package com.example.game

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import com.example.ui.components.drawArenaScene
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Result returned when exporting a replay to MP4 finishes. */
sealed class ReplayExportResult {
    data class Success(
        val uri: Uri,
        val fileName: String,
        val locationLabel: String,
        val durationSec: Int,
        val sizeBytes: Long,
        val hasAudio: Boolean
    ) : ReplayExportResult()

    data object Cancelled : ReplayExportResult()

    data class Error(val message: String) : ReplayExportResult()
}

/**
 * Reconstructs a FighterState from persisted JSON ReplayFighterFrame metadata.
 * Shared identically by ReplayPlayerView and ReplayVideoExporter.
 */
internal fun reconstructReplayFighter(
    slot: Int,
    team: Int,
    ff: ReplayFighterFrame,
    fallbackChar: CharacterId,
    fallbackMonster: String?,
    animTime: Float
): FighterState {
    val cid = ff.charId
    return FighterState(
        slot = slot,
        team = team,
        characterId = if (ff.displayName.isNotEmpty() || ff.skinId.isNotEmpty()) cid else fallbackChar,
        monsterId = ff.monsterId ?: fallbackMonster,
        displayNameOverride = ff.displayName.ifBlank { null },
        skinId = ff.skinId.ifBlank { GameData.getDefaultSkin(cid).id },
        auraColor = Color(ff.auraHex.toULong() shl 32),
        scarfColor = Color(ff.scarfHex.toULong() shl 32),
        eyeColor = Color(ff.eyeHex.toULong() shl 32),
        x = ff.x,
        y = ff.y,
        facing = ff.facing,
        hp = ff.hp,
        maxHp = ff.maxHp.coerceAtLeast(1f),
        energy = ff.energy,
        action = ff.action,
        skillSlotActive = ff.skillSlotActive,
        skillPhase = ff.skillPhase,
        isBlocking = ff.isBlocking,
        isKneeling = ff.isKneeling,
        isDead = ff.isDead,
        hitFlashTimer = if (ff.hitFlash) 0.12f else 0f,
        walkPhase = animTime * 10f,
        isFusion = ff.isFusion,
        fusionPartnerChar = ff.fusionPartner,
        kuramaModeTimer = if (ff.kuramaActive) 2f else 0f,
        susanooTimer = if (ff.susanooActive) 2f else 0f
    )
}

/**
 * Reconstructs the BattleSnapshot at timestamp [elapsed] using the existing replay cache
 * or persisted JSON frames. Shared by live replay playback and MP4 export.
 */
internal fun buildReplaySnapshot(
    replay: ReplayRecord,
    cachedSnapshots: List<BattleSnapshot>?,
    elapsed: Float,
    animTime: Float
): BattleSnapshot? {
    if (!cachedSnapshots.isNullOrEmpty()) {
        return cachedSnapshots.lastOrNull { it.elapsedMatchTime <= elapsed } ?: cachedSnapshots.first()
    }
    val f = replay.frames.lastOrNull { it.t <= elapsed } ?: replay.frames.firstOrNull() ?: return null
    val p1 = reconstructReplayFighter(0, 0, f.p1, replay.p1Char, replay.p1MonsterId, animTime)
    val p2 = reconstructReplayFighter(1, 1, f.p2, replay.p2Char, replay.p2MonsterId, animTime)
    val p3 = f.p3?.let { reconstructReplayFighter(2, 0, it, replay.p3Char ?: replay.p1Char, null, animTime) }
    val p4 = f.p4?.let { reconstructReplayFighter(3, 1, it, replay.p4Char ?: replay.p2Char, null, animTime) }
    return BattleSnapshot(
        mode = if (replay.is2v2) GameMode.DUO_2V2 else GameMode.VS_BOT,
        arenaId = replay.arenaId,
        difficulty = BotDifficulty.MEDIUM,
        p1 = p1,
        p2 = p2,
        p3 = p3,
        p4 = p4,
        roundPhase = RoundPhase.FIGHT,
        bannerText = f.banner,
        ultimateOverlayTimer = if (f.isUltMoment) 0.8f else 0f,
        ultimateOverlayDuration = 1.2f,
        ultimateCasterSlot = f.ultCasterSlot,
        ultimateCasterChar = f.ultCasterChar,
        ultimateTitle = f.ultTitle,
        elapsedMatchTime = f.t
    )
}

/**
 * Exports an existing ReplayRecord into a real 1280x720 30 FPS H.264 MP4 video
 * with synchronized AAC 44.1 kHz stereo SFX audio using MediaCodec + MediaMuxer.
 *
 * - Zero MediaProjection / screen recording / storage permissions required.
 * - Reuses ONE single Bitmap and pixel buffer for low RAM usage.
 * - Records video-only first, encodes synchronized SFX audio separately, then muxes
 *   losslessly together. If audio encoding/muxing fails, falls back cleanly to video-only MP4.
 * - Publishes atomically to Movies/StickmanRoh on Android 10+ (MediaStore) or app Movies folder (API 24-28).
 */
object ReplayVideoExporter {
    const val VIDEO_WIDTH = 1280
    const val VIDEO_HEIGHT = 720
    const val VIDEO_FPS = 30
    private const val VIDEO_BIT_RATE = 4_000_000
    private const val I_FRAME_INTERVAL_SEC = 1
    private const val TIMEOUT_US = 10_000L
    private const val RELATIVE_FOLDER = "StickmanRoh"
    private const val AUDIO_CHUNK_FRAMES = 1024

    /** Generates safe filename such as `replay_kian_2027-01-01.mp4`. */
    fun buildFileName(replay: ReplayRecord): String {
        val rawHero = replay.p1Char.displayName.lowercase(Locale.US)
        val safeHero = rawHero
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "hero" }
        val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        val safeDate = replay.date.trim().takeIf { dateRegex.matches(it) }
            ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "replay_${safeHero}_${safeDate}.mp4"
    }

    /** Computes total frame count for a replay duration at [VIDEO_FPS]. */
    fun computeFrameCount(durationSec: Float): Int {
        val safeSec = durationSec.coerceAtLeast(0.5f)
        return ceil(safeSec * VIDEO_FPS).toInt().coerceAtLeast(1)
    }

    /** Estimates starting total MP4 size in bytes before encoding begins. */
    fun estimateInitialBytes(replay: ReplayRecord): Long {
        val sec = replay.durationSec.coerceAtLeast(1).toLong()
        return estimateTotalBytes(sec.toFloat(), observedBytes = 0L, completedUnits = 0, totalUnits = 1)
    }

    /** Dynamically refines estimated total MP4 size from actual written bytes. */
    fun estimateTotalBytes(
        durationSec: Float,
        observedBytes: Long,
        completedUnits: Int,
        totalUnits: Int
    ): Long {
        val baseline = ((VIDEO_BIT_RATE + ReplayAudioBuilder.AUDIO_BIT_RATE).toDouble() / 8.0 * durationSec.coerceAtLeast(1f)).toLong()
        if (totalUnits <= 0 || completedUnits <= 0) return baseline.coerceAtLeast(100_000L)
        val progress = completedUnits.toDouble() / totalUnits.toDouble()
        if (progress < 0.12 || observedBytes < 96_000L) {
            return maxOf(baseline, observedBytes)
        }
        val extrapolated = (observedBytes.toDouble() / progress).toLong()
        // Smooth blend early on, then follow actual observed rate closely
        val weightActual = ((progress - 0.12) / 0.50).coerceIn(0.25, 1.0)
        val blended = (baseline * (1.0 - weightActual) + extrapolated * weightActual).toLong()
        return maxOf(blended, observedBytes)
    }

    /**
     * BT.601 RGB -> YUV420 converter (video range, clamped 0..255).
     */
    internal fun rgbToYuv(r: Int, g: Int, b: Int): Triple<Int, Int, Int> {
        val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
        val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
        val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
        return Triple(y, u, v)
    }

    suspend fun exportToMp4(
        context: Context,
        replay: ReplayRecord,
        onProgress: (ReplayExportProgress) -> Unit
    ): ReplayExportResult = withContext(Dispatchers.Default) {
        val cachedSnapshots = ReplayMemoryCache.get(replay.id)
        val maxT = cachedSnapshots?.lastOrNull()?.elapsedMatchTime
            ?: replay.frames.lastOrNull()?.t
            ?: replay.durationSec.toFloat().coerceAtLeast(1f)
        if (maxT <= 0f || (cachedSnapshots.isNullOrEmpty() && replay.frames.isEmpty())) {
            return@withContext ReplayExportResult.Error("Data replay kosong, tidak bisa direkam.")
        }

        val totalFrames = computeFrameCount(maxT)
        val fileName = buildFileName(replay)
        val tempDir = File(context.cacheDir, "replay_exports").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        val tempVideoFile = File(tempDir, "tmp_v_${stamp}_$fileName")
        val tempAudioFile = File(tempDir, "tmp_a_${stamp}_$fileName.m4a")
        val tempMuxedFile = File(tempDir, "tmp_m_${stamp}_$fileName")

        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var bitmap: Bitmap? = null
        var pendingMediaUri: Uri? = null
        var fallbackDestFile: File? = null

        val audioRecorder = ReplayAudioBuilder.EventRecorder()

        suspend fun reportProgress(pct: Int, curBytes: Long, estBytes: Long) {
            withContext(Dispatchers.Main.immediate) {
                onProgress(
                    ReplayExportProgress(
                        percent = pct.coerceIn(0, 100),
                        currentBytes = curBytes.coerceAtLeast(0L),
                        estimatedTotalBytes = maxOf(estBytes, curBytes, 1L)
                    )
                )
            }
        }

        try {
            val initEst = estimateTotalBytes(maxT, 0L, 0, totalFrames)
            reportProgress(0, 0L, initEst)

            // === STEP 1: Encode 1280x720 30 FPS H.264 video while collecting synced SFX events ===
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, VIDEO_WIDTH, VIDEO_HEIGHT).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BIT_RATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL_SEC)
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec = encoder
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            val mp4Muxer = MediaMuxer(tempVideoFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = mp4Muxer
            val bufferInfo = MediaCodec.BufferInfo()

            val frameBitmap = Bitmap.createBitmap(VIDEO_WIDTH, VIDEO_HEIGHT, Bitmap.Config.ARGB_8888)
            bitmap = frameBitmap
            val androidCanvas = android.graphics.Canvas(frameBitmap)
            val composeCanvas = Canvas(androidCanvas)
            val drawScope = CanvasDrawScope()
            val argbPixels = IntArray(VIDEO_WIDTH * VIDEO_HEIGHT)
            val density = Density(1f, 1f)
            val frameSize = Size(VIDEO_WIDTH.toFloat(), VIDEO_HEIGHT.toFloat())
            val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG)

            val frameDurationUs = 1_000_000L / VIDEO_FPS
            val dt = 1f / VIDEO_FPS
            var elapsed = 0f
            var animTime = 0f
            var lastReportedPercent = -1
            var lastReportedBytes = -1L

            for (frameIdx in 0 until totalFrames) {
                currentCoroutineContext().ensureActive()

                val snap = buildReplaySnapshot(replay, cachedSnapshots, elapsed, animTime)
                    ?: continue

                // Record synced SFX events along the exact same frame clock
                audioRecorder.recordFrame(frameIdx, VIDEO_FPS, snap)

                drawReplayFrame(
                    androidCanvas = androidCanvas,
                    composeCanvas = composeCanvas,
                    drawScope = drawScope,
                    density = density,
                    frameSize = frameSize,
                    hudPaint = hudPaint,
                    snapshot = snap,
                    animTime = animTime
                )

                frameBitmap.getPixels(argbPixels, 0, VIDEO_WIDTH, 0, 0, VIDEO_WIDTH, VIDEO_HEIGHT)

                val ptsUs = frameIdx * frameDurationUs
                var queued = false
                var retryCount = 0
                while (!queued && retryCount < 60) {
                    currentCoroutineContext().ensureActive()
                    val inIdx = encoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val image = runCatching { encoder.getInputImage(inIdx) }.getOrNull()
                        if (image != null) {
                            try {
                                fillYuvImage(image, argbPixels, VIDEO_WIDTH, VIDEO_HEIGHT)
                            } finally {
                                image.close()
                            }
                            encoder.queueInputBuffer(
                                inIdx,
                                0,
                                VIDEO_WIDTH * VIDEO_HEIGHT * 3 / 2,
                                ptsUs,
                                0
                            )
                        } else {
                            val inBuf = encoder.getInputBuffer(inIdx)
                                ?: throw IllegalStateException("Buffer input MediaCodec tidak tersedia")
                            val colorFmt = runCatching {
                                encoder.inputFormat.getInteger(MediaFormat.KEY_COLOR_FORMAT)
                            }.getOrDefault(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar)
                            val written = fillYuvByteBuffer(inBuf, colorFmt, argbPixels, VIDEO_WIDTH, VIDEO_HEIGHT)
                            encoder.queueInputBuffer(inIdx, 0, written, ptsUs, 0)
                        }
                        queued = true
                    } else {
                        drainEncoder(encoder, mp4Muxer, bufferInfo, endOfStream = false, trackState = { newTrack ->
                            trackIndex = newTrack
                            muxerStarted = true
                        }, getTrackIndex = { trackIndex }, isMuxerStarted = { muxerStarted })
                        retryCount++
                    }
                }
                if (!queued) {
                    throw IllegalStateException("Encoder video tidak merespons.")
                }

                drainEncoder(encoder, mp4Muxer, bufferInfo, endOfStream = false, trackState = { newTrack ->
                    trackIndex = newTrack
                    muxerStarted = true
                }, getTrackIndex = { trackIndex }, isMuxerStarted = { muxerStarted })

                val ultSlow = if (snap.ultimateOverlayTimer > 0f) 0.45f else 1f
                elapsed = (elapsed + dt * ultSlow).coerceAtMost(maxT)
                animTime += dt

                val pct = (((frameIdx + 1) * 86f) / totalFrames).roundToInt().coerceIn(1, 86)
                val curBytes = tempVideoFile.length()
                if (pct != lastReportedPercent || curBytes - lastReportedBytes >= 65_536L) {
                    lastReportedPercent = pct
                    lastReportedBytes = curBytes
                    val est = estimateTotalBytes(maxT, curBytes, frameIdx + 1, totalFrames)
                    reportProgress(pct, curBytes, est)
                }
            }

            // Finish video EOS
            var eosQueued = false
            var eosRetries = 0
            while (!eosQueued && eosRetries < 60) {
                currentCoroutineContext().ensureActive()
                val inIdx = encoder.dequeueInputBuffer(TIMEOUT_US)
                if (inIdx >= 0) {
                    encoder.queueInputBuffer(
                        inIdx,
                        0,
                        0,
                        totalFrames * frameDurationUs,
                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                    )
                    eosQueued = true
                } else {
                    drainEncoder(encoder, mp4Muxer, bufferInfo, endOfStream = false, trackState = { newTrack ->
                        trackIndex = newTrack
                        muxerStarted = true
                    }, getTrackIndex = { trackIndex }, isMuxerStarted = { muxerStarted })
                    eosRetries++
                }
            }
            drainEncoder(encoder, mp4Muxer, bufferInfo, endOfStream = true, trackState = { newTrack ->
                trackIndex = newTrack
                muxerStarted = true
            }, getTrackIndex = { trackIndex }, isMuxerStarted = { muxerStarted })

            if (muxerStarted) {
                mp4Muxer.stop()
                muxerStarted = false
            }
            mp4Muxer.release()
            muxer = null
            encoder.stop()
            encoder.release()
            codec = null
            runCatching { bitmap?.recycle() }
            bitmap = null

            if (!tempVideoFile.exists() || tempVideoFile.length() == 0L) {
                throw IllegalStateException("File video MP4 kosong.")
            }

            // === STEP 2: Encode synchronized AAC 44.1 kHz stereo SFX audio & mux ===
            // If audio fails for ANY reason, gracefully keep video-only MP4!
            val totalSamples = (totalFrames.toLong() * ReplayAudioBuilder.OUTPUT_SAMPLE_RATE) / VIDEO_FPS
            audioRecorder.finish(totalSamples)

            var finalFile = tempVideoFile
            var hasAudio = false
            currentCoroutineContext().ensureActive()
            val vBytes = tempVideoFile.length()
            reportProgress(88, vBytes, (vBytes * 1.04).toLong())

            val audioOk = runCatching {
                encodeAudioTrack(
                    events = audioRecorder.events,
                    totalSamples = totalSamples,
                    outFile = tempAudioFile,
                    onChunkProgress = { aRatio ->
                        val pct = 88 + (aRatio * 6f).roundToInt().coerceIn(0, 6)
                        val cur = vBytes + tempAudioFile.length()
                        reportProgress(pct, cur, maxOf(cur, (vBytes * 1.04).toLong()))
                    }
                )
            }.getOrDefault(false)

            currentCoroutineContext().ensureActive()
            if (audioOk && tempAudioFile.exists() && tempAudioFile.length() > 0L) {
                val muxOk = runCatching {
                    muxVideoAndAudio(tempVideoFile, tempAudioFile, tempMuxedFile)
                }.getOrDefault(false)
                if (muxOk && tempMuxedFile.exists() && tempMuxedFile.length() > 0L) {
                    finalFile = tempMuxedFile
                    hasAudio = true
                }
            }

            currentCoroutineContext().ensureActive()
            val finalSizeBytes = finalFile.length()
            reportProgress(97, finalSizeBytes, finalSizeBytes)

            // === STEP 3: Publish atomically to Movies/StickmanRoh ===
            val (publishedUri, locationLabel) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$RELATIVE_FOLDER")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Gagal membuat file di folder Movies.")
                pendingMediaUri = uri
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(finalFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IllegalStateException("Gagal menulis data video MP4.")
                val doneValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                pendingMediaUri = null
                uri to "Movies/$RELATIVE_FOLDER/$fileName"
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?: File(context.filesDir, "Movies")
                val folder = File(baseDir, RELATIVE_FOLDER).apply { mkdirs() }
                val dest = File(folder, fileName)
                fallbackDestFile = dest
                FileInputStream(finalFile).use { input ->
                    FileOutputStream(dest).use { out ->
                        input.copyTo(out)
                    }
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
                fallbackDestFile = null
                uri to "Movies/$RELATIVE_FOLDER/$fileName"
            }

            reportProgress(100, finalSizeBytes, finalSizeBytes)
            ReplayExportResult.Success(
                uri = publishedUri,
                fileName = fileName,
                locationLabel = locationLabel,
                durationSec = maxT.roundToInt().coerceAtLeast(1),
                sizeBytes = finalSizeBytes,
                hasAudio = hasAudio
            )
        } catch (ce: CancellationException) {
            pendingMediaUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
            fallbackDestFile?.let { runCatching { if (it.exists()) it.delete() } }
            ReplayExportResult.Cancelled
        } catch (t: Throwable) {
            pendingMediaUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
            fallbackDestFile?.let { runCatching { if (it.exists()) it.delete() } }
            ReplayExportResult.Error(t.message ?: "Terjadi kesalahan saat export video MP4.")
        } finally {
            runCatching { bitmap?.recycle() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { if (tempVideoFile.exists()) tempVideoFile.delete() }
            runCatching { if (tempAudioFile.exists()) tempAudioFile.delete() }
            runCatching { if (tempMuxedFile.exists()) tempMuxedFile.delete() }
        }
    }

    /** Encodes mixed game SFX events into a standalone AAC 44.1 kHz stereo .m4a file. */
    private suspend fun encodeAudioTrack(
        events: List<ReplaySoundEvent>,
        totalSamples: Long,
        outFile: File,
        onChunkProgress: suspend (Float) -> Unit
    ): Boolean {
        if (totalSamples <= 0L) return false
        var audioCodec: MediaCodec? = null
        var audioMuxer: MediaMuxer? = null
        var started = false
        var trackIdx = -1

        try {
            val bank = ReplayAudioBuilder.SfxBank()
            val aFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                ReplayAudioBuilder.OUTPUT_SAMPLE_RATE,
                ReplayAudioBuilder.OUTPUT_CHANNELS
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, ReplayAudioBuilder.AUDIO_BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, AUDIO_CHUNK_FRAMES * ReplayAudioBuilder.OUTPUT_CHANNELS * 4)
            }

            val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            audioCodec = enc
            enc.configure(aFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            enc.start()

            val mux = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            audioMuxer = mux
            val bufInfo = MediaCodec.BufferInfo()
            val interleaved = ShortArray(AUDIO_CHUNK_FRAMES * ReplayAudioBuilder.OUTPUT_CHANNELS)
            val pcmBytes = ByteArray(AUDIO_CHUNK_FRAMES * ReplayAudioBuilder.OUTPUT_CHANNELS * 2)
            val byteWrap = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)

            var sampleCursor = 0L
            var lastReported = -1
            while (sampleCursor < totalSamples) {
                currentCoroutineContext().ensureActive()
                val framesThisChunk = minOf(AUDIO_CHUNK_FRAMES.toLong(), totalSamples - sampleCursor).toInt()
                ReplayAudioBuilder.mixStereoChunk(
                    events = events,
                    bank = bank,
                    chunkStartSample = sampleCursor,
                    chunkFrameCount = framesThisChunk,
                    outInterleaved = interleaved
                )
                byteWrap.clear()
                val shortCount = framesThisChunk * ReplayAudioBuilder.OUTPUT_CHANNELS
                for (i in 0 until shortCount) {
                    byteWrap.putShort(interleaved[i])
                }
                val bytesLen = shortCount * 2
                val ptsUs = (sampleCursor * 1_000_000L) / ReplayAudioBuilder.OUTPUT_SAMPLE_RATE

                var queued = false
                var retries = 0
                while (!queued && retries < 60) {
                    currentCoroutineContext().ensureActive()
                    val inIdx = enc.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = enc.getInputBuffer(inIdx) ?: break
                        inBuf.clear()
                        inBuf.put(pcmBytes, 0, bytesLen)
                        enc.queueInputBuffer(inIdx, 0, bytesLen, ptsUs, 0)
                        queued = true
                    } else {
                        drainEncoder(enc, mux, bufInfo, endOfStream = false, trackState = { t ->
                            trackIdx = t
                            started = true
                        }, getTrackIndex = { trackIdx }, isMuxerStarted = { started })
                        retries++
                    }
                }
                drainEncoder(enc, mux, bufInfo, endOfStream = false, trackState = { t ->
                    trackIdx = t
                    started = true
                }, getTrackIndex = { trackIdx }, isMuxerStarted = { started })

                sampleCursor += framesThisChunk
                val stepPct = ((sampleCursor * 100L) / totalSamples).toInt()
                if (stepPct - lastReported >= 15 || sampleCursor >= totalSamples) {
                    lastReported = stepPct
                    onChunkProgress(sampleCursor.toFloat() / totalSamples.toFloat())
                }
            }

            // Signal audio EOS
            var eosSent = false
            var eosTries = 0
            while (!eosSent && eosTries < 60) {
                currentCoroutineContext().ensureActive()
                val inIdx = enc.dequeueInputBuffer(TIMEOUT_US)
                if (inIdx >= 0) {
                    enc.queueInputBuffer(
                        inIdx,
                        0,
                        0,
                        (totalSamples * 1_000_000L) / ReplayAudioBuilder.OUTPUT_SAMPLE_RATE,
                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                    )
                    eosSent = true
                } else {
                    drainEncoder(enc, mux, bufInfo, endOfStream = false, trackState = { t ->
                        trackIdx = t
                        started = true
                    }, getTrackIndex = { trackIdx }, isMuxerStarted = { started })
                    eosTries++
                }
            }
            drainEncoder(enc, mux, bufInfo, endOfStream = true, trackState = { t ->
                trackIdx = t
                started = true
            }, getTrackIndex = { trackIdx }, isMuxerStarted = { started })

            return started && outFile.exists() && outFile.length() > 0L
        } finally {
            runCatching { if (started) audioMuxer?.stop() }
            runCatching { audioMuxer?.release() }
            runCatching { audioCodec?.stop() }
            runCatching { audioCodec?.release() }
        }
    }

    /** Losslessly combines an encoded H.264 video MP4 and AAC audio M4A into one MP4. */
    private fun muxVideoAndAudio(videoFile: File, audioFile: File, outFile: File): Boolean {
        val vExt = MediaExtractor()
        val aExt = MediaExtractor()
        var outMuxer: MediaMuxer? = null
        var started = false
        try {
            vExt.setDataSource(videoFile.absolutePath)
            aExt.setDataSource(audioFile.absolutePath)

            val vTrackSrc = findTrackIndex(vExt, "video/") ?: return false
            val aTrackSrc = findTrackIndex(aExt, "audio/") ?: return false
            vExt.selectTrack(vTrackSrc)
            aExt.selectTrack(aTrackSrc)

            val mux = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            outMuxer = mux
            val vTrackDst = mux.addTrack(vExt.getTrackFormat(vTrackSrc))
            val aTrackDst = mux.addTrack(aExt.getTrackFormat(aTrackSrc))
            mux.start()
            started = true

            val copyBuf = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()
            copyExtractorTrack(vExt, mux, vTrackDst, copyBuf, info)
            copyExtractorTrack(aExt, mux, aTrackDst, copyBuf, info)
            return true
        } finally {
            runCatching { if (started) outMuxer?.stop() }
            runCatching { outMuxer?.release() }
            runCatching { vExt.release() }
            runCatching { aExt.release() }
        }
    }

    private fun findTrackIndex(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private fun copyExtractorTrack(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        dstTrack: Int,
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo
    ) {
        while (true) {
            buffer.clear()
            val sampleSize = extractor.readSampleData(buffer, 0)
            if (sampleSize < 0) break
            info.offset = 0
            info.size = sampleSize
            info.presentationTimeUs = extractor.sampleTime
            info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                MediaCodec.BUFFER_FLAG_KEY_FRAME
            } else 0
            muxer.writeSampleData(dstTrack, buffer, info)
            extractor.advance()
        }
    }

    /** Opens an exported MP4 URI safely using an external video player intent. */
    fun openExportedVideo(context: Context, uri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/mp4")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    private fun drawReplayFrame(
        androidCanvas: android.graphics.Canvas,
        composeCanvas: Canvas,
        drawScope: CanvasDrawScope,
        density: Density,
        frameSize: Size,
        hudPaint: Paint,
        snapshot: BattleSnapshot,
        animTime: Float
    ) {
        androidCanvas.save()
        androidCanvas.drawColor(AndroidColor.rgb(10, 15, 41))
        val zoom = snapshot.cameraZoom
        if (zoom != 1f) {
            val focusShift = (500f - snapshot.cameraFocusX) * (zoom - 1f) * 0.45f
            androidCanvas.translate(VIDEO_WIDTH * 0.5f + focusShift, VIDEO_HEIGHT * 0.5f)
            androidCanvas.scale(zoom, zoom)
            androidCanvas.translate(-VIDEO_WIDTH * 0.5f, -VIDEO_HEIGHT * 0.5f)
        }
        drawScope.draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = composeCanvas,
            size = frameSize
        ) {
            drawArenaScene(
                snapshot = snapshot,
                animTime = animTime,
                screenShakeEnabled = true
            )
        }
        androidCanvas.restore()

        drawReplayHudOverlay(androidCanvas, hudPaint, snapshot)
    }

    private fun drawReplayHudOverlay(
        canvas: android.graphics.Canvas,
        paint: Paint,
        snapshot: BattleSnapshot
    ) {
        val barTop = 26f
        val barH = 16f
        val barW = 460f
        val margin = 40f

        val p1Label = snapshot.p1.displayNameOverride ?: GameData.getCharacter(snapshot.p1.characterId).name
        drawSingleHpBar(
            canvas, paint, margin, barTop, barW, barH,
            label = "$p1Label ${snapshot.p1.hp.toInt()}/${snapshot.p1.maxHp.toInt()}",
            ratio = (snapshot.p1.hp / snapshot.p1.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f),
            fillColor = AndroidColor.rgb(108, 229, 255),
            alignRight = false
        )
        snapshot.p3?.takeIf { !it.isDead }?.let { p3 ->
            val p3Label = p3.displayNameOverride ?: GameData.getCharacter(p3.characterId).name
            drawSingleHpBar(
                canvas, paint, margin, barTop + 48f, barW * 0.85f, barH * 0.85f,
                label = "$p3Label ${p3.hp.toInt()}/${p3.maxHp.toInt()}",
                ratio = (p3.hp / p3.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f),
                fillColor = AndroidColor.rgb(96, 165, 250),
                alignRight = false
            )
        }

        val p2Label = snapshot.p2.displayNameOverride ?: GameData.getCharacter(snapshot.p2.characterId).name
        drawSingleHpBar(
            canvas, paint, VIDEO_WIDTH - margin - barW, barTop, barW, barH,
            label = "$p2Label ${snapshot.p2.hp.toInt()}/${snapshot.p2.maxHp.toInt()}",
            ratio = (snapshot.p2.hp / snapshot.p2.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f),
            fillColor = AndroidColor.rgb(255, 23, 68),
            alignRight = true
        )
        snapshot.p4?.takeIf { !it.isDead }?.let { p4 ->
            val p4Label = p4.displayNameOverride ?: GameData.getCharacter(p4.characterId).name
            drawSingleHpBar(
                canvas, paint, VIDEO_WIDTH - margin - barW * 0.85f, barTop + 48f, barW * 0.85f, barH * 0.85f,
                label = "$p4Label ${p4.hp.toInt()}/${p4.maxHp.toInt()}",
                ratio = (p4.hp / p4.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f),
                fillColor = AndroidColor.rgb(251, 113, 133),
                alignRight = true
            )
        }

        val pillRect = RectF(VIDEO_WIDTH * 0.5f - 58f, 22f, VIDEO_WIDTH * 0.5f + 58f, 54f)
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.argb(175, 0, 0, 0)
        canvas.drawRoundRect(pillRect, 10f, 10f, paint)
        paint.color = AndroidColor.rgb(250, 204, 21)
        paint.textSize = 18f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("REPLAY", VIDEO_WIDTH * 0.5f, 44f, paint)

        if (snapshot.bannerText.isNotEmpty()) {
            paint.textSize = 52f
            paint.textAlign = Paint.Align.CENTER
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 8f
            paint.color = AndroidColor.argb(230, 10, 4, 24)
            canvas.drawText(snapshot.bannerText, VIDEO_WIDTH * 0.5f, VIDEO_HEIGHT * 0.5f, paint)
            paint.style = Paint.Style.FILL
            paint.color = AndroidColor.rgb(250, 204, 21)
            canvas.drawText(snapshot.bannerText, VIDEO_WIDTH * 0.5f, VIDEO_HEIGHT * 0.5f, paint)
        }
    }

    private fun drawSingleHpBar(
        canvas: android.graphics.Canvas,
        paint: Paint,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        label: String,
        ratio: Float,
        fillColor: Int,
        alignRight: Boolean
    ) {
        paint.style = Paint.Style.FILL
        paint.isFakeBoldText = true
        paint.textSize = 18f
        paint.textAlign = if (alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
        paint.color = AndroidColor.WHITE
        val textX = if (alignRight) left + width else left
        canvas.drawText(label, textX, top + 14f, paint)

        val barRect = RectF(left, top + 20f, left + width, top + 20f + height)
        paint.color = AndroidColor.argb(170, 0, 0, 0)
        canvas.drawRoundRect(barRect, 6f, 6f, paint)

        val fillW = width * ratio
        val fillRect = if (alignRight) {
            RectF(left + width - fillW, top + 20f, left + width, top + 20f + height)
        } else {
            RectF(left, top + 20f, left + fillW, top + 20f + height)
        }
        paint.color = fillColor
        canvas.drawRoundRect(fillRect, 6f, 6f, paint)
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        trackState: (Int) -> Unit,
        getTrackIndex: () -> Int,
        isMuxerStarted: () -> Boolean
    ) {
        var safety = 0
        while (safety < 240) {
            safety++
            val outIdx = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!isMuxerStarted()) {
                        val newTrack = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        trackState(newTrack)
                    }
                }
                outIdx >= 0 -> {
                    val encoded = encoder.getOutputBuffer(outIdx)
                    if (encoded != null) {
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size > 0 && isMuxerStarted()) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(getTrackIndex(), encoded, bufferInfo)
                        }
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    private fun fillYuvImage(image: Image, argb: IntArray, width: Int, height: Int) {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer.apply { clear() }
        val uBuf = uPlane.buffer.apply { clear() }
        val vBuf = vPlane.buffer.apply { clear() }

        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixelStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixelStride = vPlane.pixelStride

        var i = 0
        for (row in 0 until height) {
            val yRowOffset = row * yRowStride
            val uvRow = row shr 1
            val uRowOffset = uvRow * uRowStride
            val vRowOffset = uvRow * vRowStride
            val evenRow = (row and 1) == 0
            for (col in 0 until width) {
                val px = argb[i++]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                yBuf.put(yRowOffset + col * yPixelStride, y.toByte())
                if (evenRow && (col and 1) == 0) {
                    val uvCol = col shr 1
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val uIdx = uRowOffset + uvCol * uPixelStride
                    val vIdx = vRowOffset + uvCol * vPixelStride
                    if (uIdx < uBuf.capacity()) uBuf.put(uIdx, u.toByte())
                    if (vIdx < vBuf.capacity()) vBuf.put(vIdx, v.toByte())
                }
            }
        }
    }

    private fun fillYuvByteBuffer(
        buffer: ByteBuffer,
        colorFormat: Int,
        argb: IntArray,
        width: Int,
        height: Int
    ): Int {
        buffer.clear()
        val frameSize = width * height
        val semiPlanar = colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar ||
            colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420PackedSemiPlanar
        var yIndex = 0
        var uIndex = frameSize
        var vIndex = frameSize + frameSize / 4
        var uvIndex = frameSize
        var i = 0
        for (row in 0 until height) {
            val evenRow = (row and 1) == 0
            for (col in 0 until width) {
                val px = argb[i++]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                buffer.put(yIndex++, y.toByte())
                if (evenRow && (col and 1) == 0) {
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    if (semiPlanar) {
                        buffer.put(uvIndex++, u.toByte())
                        buffer.put(uvIndex++, v.toByte())
                    } else {
                        buffer.put(uIndex++, u.toByte())
                        buffer.put(vIndex++, v.toByte())
                    }
                }
            }
        }
        return frameSize * 3 / 2
    }
}
