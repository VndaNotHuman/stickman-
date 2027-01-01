package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class BgmTrack { NONE, MENU, BATTLE, BOSS }

class SoundEffectsManager(context: Context) {

    @Volatile var soundEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.55f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var isMuted: Boolean = false

    private val released = AtomicBoolean(false)
    private val executor = ThreadPoolExecutor(
        2, 3, 30L, TimeUnit.SECONDS,
        ArrayBlockingQueue(32),
        { runnable -> Thread(runnable, "game-sfx").apply { isDaemon = true } },
        ThreadPoolExecutor.DiscardOldestPolicy()
    )
    private val sampleRate = 22050

    @Volatile private var currentBgm: BgmTrack = BgmTrack.NONE
    @Volatile private var bgmRunning = false
    private var bgmThread: Thread? = null

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val punchPcm = buildNoiseThud(0.11f, 190f, 65f, 0.55f)
    private val kickPcm = buildNoiseThud(0.18f, 145f, 45f, 0.78f)
    private val skillHitPcm = buildNoiseThud(0.16f, 240f, 55f, 0.65f)
    private val ultHitPcm = buildKoBoom(0.32f)
    private val missPcm = buildWhoosh(0.10f)
    private val blockPcm = buildMetallicClang(0.13f, 540f)
    private val dashPcm = buildWhoosh(0.14f)
    private val itemPcm = buildChime(0.24f, floatArrayOf(523f, 659f, 784f))
    private val koPcm = buildKoBoom(0.55f)
    private val roundStartPcm = buildChime(0.26f, floatArrayOf(440f, 554f, 659f))
    private val gachaWinPcm = buildChime(0.45f, floatArrayOf(523f, 659f, 784f, 1046f))
    private val winFanfarePcm = buildChime(0.75f, floatArrayOf(523f, 659f, 784f, 1046f, 1318f))
    private val loseThemePcm = buildChime(0.65f, floatArrayOf(392f, 349f, 311f, 261f))
    private val uiClickPcm = buildChime(0.06f, floatArrayOf(640f))

    private val ultDefaultPcm = buildUltimateRoar(0.75f, 110f, 240f, false)
    private val ultEzaPcm = buildUltimateRoar(0.95f, 68f, 145f, true)
    private val ultLightningPcm = buildNoiseThud(0.55f, 920f, 120f, 0.75f)
    private val ultIcePcm = buildChime(0.55f, floatArrayOf(1174f, 1568f, 1318f, 1760f))
    private val ultFirePcm = buildUltimateRoar(0.72f, 140f, 320f, false)
    private val ultWaterPcm = buildWhoosh(0.65f)
    private val freezeSfx = buildMetallicClang(0.22f, 1280f)
    private val rootSfx = buildNoiseThud(0.22f, 130f, 55f, 0.65f)
    private val burnSfx = buildWhoosh(0.18f)
    private val critSfx = buildChime(0.18f, floatArrayOf(880f, 1318f))
    private val regenSfx = buildChime(0.28f, floatArrayOf(587f, 784f, 987f))

    private val menuLoop by lazy {
        buildMusicLoop(floatArrayOf(220f, 261.6f, 329.6f, 293.6f, 220f, 246.9f, 293.6f, 261.6f), 0.30f, 110f, false)
    }
    private val battleLoop by lazy {
        buildMusicLoop(floatArrayOf(293.6f, 329.6f, 349.2f, 440f, 329.6f, 293.6f, 261.6f, 293.6f), 0.22f, 146.8f, true)
    }
    private val bossLoop by lazy {
        buildMusicLoop(floatArrayOf(207.6f, 220f, 246.9f, 220f, 196f, 207.6f, 261.6f, 246.9f), 0.19f, 103.8f, true)
    }

    @Synchronized
    fun setBgm(track: BgmTrack) {
        if (released.get()) return
        if (currentBgm == track && bgmRunning) return
        currentBgm = track
        if (track == BgmTrack.NONE) {
            bgmRunning = false
            bgmThread?.interrupt()
            bgmThread = null
            return
        }
        if (bgmThread?.isAlive != true) {
            bgmRunning = true
            bgmThread = Thread({ runBgmLoop() }, "game-bgm").apply {
                isDaemon = true
                start()
            }
        } else {
            bgmRunning = true
        }
    }

    private fun runBgmLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        try {
            if (track.state != AudioTrack.STATE_INITIALIZED) return
            track.play()
            while (bgmRunning && !released.get() && !Thread.currentThread().isInterrupted) {
                val active = currentBgm
                if (active == BgmTrack.NONE) break
                val vol = if (!soundEnabled || isMuted) 0f else musicVolume * 0.28f
                track.setVolume(vol.coerceIn(0f, 1f))
                val pcm = when (active) {
                    BgmTrack.MENU -> menuLoop
                    BgmTrack.BATTLE -> battleLoop
                    BgmTrack.BOSS -> bossLoop
                    BgmTrack.NONE -> break
                }
                if (track.write(pcm, 0, pcm.size) < 0) break
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (_: Exception) {
            // Audio can be interrupted by focus changes or device audio errors.
        } finally {
            runCatching { if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop() }
            runCatching { track.release() }
        }
    }

    fun playPunch() { playPcm(punchPcm, 0.85f); vibrate(24L, 90) }
    fun playKick() { playPcm(kickPcm, 0.95f); vibrate(42L, 145) }
    fun playSkillHit() { playPcm(skillHitPcm, 0.92f); vibrate(36L, 130) }
    fun playUltHit() { playPcm(ultHitPcm, 1.0f); vibrate(75L, 210) }
    fun playMiss() = playPcm(missPcm, 0.35f)
    fun playBlock() { playPcm(blockPcm, 0.72f); vibrate(18L, 70) }
    fun playDash() = playPcm(dashPcm, 0.50f)
    fun playItem() { playPcm(itemPcm, 0.68f); vibrate(20L, 60) }
    fun playRoundStart() = playPcm(roundStartPcm, 0.72f)
    fun playKo() { playPcm(koPcm, 1.0f); vibrate(160L, 255) }
    fun playFreeze() = playPcm(freezeSfx, 0.65f)
    fun playRoot() = playPcm(rootSfx, 0.65f)
    fun playBurn() = playPcm(burnSfx, 0.45f)
    fun playCrit() { playPcm(critSfx, 0.78f); vibrate(30L, 160) }
    fun playRegen() = playPcm(regenSfx, 0.55f)
    fun playWinFanfare() { playPcm(winFanfarePcm, 0.88f); vibrate(90L, 170) }
    fun playLoseTheme() = playPcm(loseThemePcm, 0.78f)
    fun playGachaWin() { playPcm(gachaWinPcm, 0.85f); vibrate(60L, 140) }
    fun playUiClick() = playPcm(uiClickPcm, 0.35f)

    fun playUltimate(isEza: Boolean) {
        playPcm(if (isEza) ultEzaPcm else ultDefaultPcm, 1.0f)
        vibrate(if (isEza) 230L else 120L, 255)
    }

    fun playElementUlt(element: String) {
        val pcm = when (element) {
            "SHADOW" -> ultEzaPcm
            "LIGHTNING" -> ultLightningPcm
            "ICE" -> ultIcePcm
            "FIRE" -> ultFirePcm
            "WATER" -> ultWaterPcm
            else -> ultDefaultPcm
        }
        playPcm(pcm, 1.0f)
        vibrate(if (element == "SHADOW") 220L else 130L, 240)
    }

    private fun vibrate(ms: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (released.get() || !vibrationEnabled || !v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        }
    }

    private fun playPcm(pcm: ShortArray, baseVol: Float) {
        if (released.get() || !soundEnabled || isMuted || sfxVolume <= 0.01f) return
        val finalVol = (baseVol * sfxVolume).coerceIn(0f, 1f)
        try {
            executor.execute {
                if (released.get() || !soundEnabled || isMuted) return@execute
                var track: AudioTrack? = null
                try {
                    val created = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(pcm.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track = created
                    if (created.state != AudioTrack.STATE_INITIALIZED) return@execute
                    val written = created.write(pcm, 0, pcm.size)
                    if (written < 0 || written != pcm.size) return@execute
                    created.setVolume(finalVol)
                    created.play()
                    Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                } catch (_: Exception) {
                    // Ignore transient AudioTrack failures; cleanup still runs below.
                } finally {
                    track?.let { audio ->
                        runCatching {
                            if (audio.playState == AudioTrack.PLAYSTATE_PLAYING) audio.stop()
                        }
                        runCatching { audio.release() }
                    }
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {
            // The bounded queue is full or the manager is shutting down; drop this SFX safely.
        }
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        bgmRunning = false
        bgmThread?.interrupt()
        bgmThread = null
        executor.shutdownNow()
    }

    private fun buildMusicLoop(freqs: FloatArray, noteSec: Float, bassHz: Float, aggressive: Boolean): ShortArray {
        val noteLen = (sampleRate * noteSec).toInt()
        val count = noteLen * freqs.size
        val out = ShortArray(count)
        for (i in 0 until count) {
            val noteIdx = (i / noteLen).coerceAtMost(freqs.lastIndex)
            val localT = (i % noteLen).toFloat() / noteLen
            val sec = i.toFloat() / sampleRate
            val env = exp(-localT * if (aggressive) 3.5 else 2.2).toFloat()
            val mel = sin(2.0 * PI * freqs[noteIdx] * sec).toFloat() * 0.42f * env
            val harm = sin(2.0 * PI * (freqs[noteIdx] * 1.5f) * sec).toFloat() * 0.14f * env
            val bass = sin(2.0 * PI * bassHz * sec).toFloat() * 0.32f * (if (aggressive && localT < 0.5f) 1f else 0.7f)
            val kick = if (aggressive && localT < 0.18f) {
                sin(2.0 * PI * (110f * (1f - localT * 3f).coerceAtLeast(0.35f)) * sec).toFloat() * exp(-localT * 18.0).toFloat() * 0.35f
            } else 0f
            out[i] = ((mel + harm + bass + kick).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildNoiseThud(duration: Float, startHz: Float, endHz: Float, noiseMix: Float): ShortArray {
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 8.0).toFloat()
            val tone = sin(phase).toFloat()
            val noise = Random.nextFloat() * 2f - 1f
            val sample = ((tone * (1f - noiseMix) + noise * noiseMix) * env * 0.9f).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildMetallicClang(duration: Float, baseHz: Float): ShortArray {
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val sec = i.toFloat() / sampleRate
            val env = exp(-t * 9.5).toFloat()
            val wave = 0.5f * sin(2.0 * PI * baseHz * sec).toFloat() +
                0.3f * sin(2.0 * PI * (baseHz * 1.49f) * sec).toFloat() +
                0.2f * sin(2.0 * PI * (baseHz * 2.13f) * sec).toFloat()
            out[i] = (wave * env * 0.72f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildWhoosh(duration: Float): ShortArray {
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        var prev = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin(t * PI).toFloat()
            val raw = Random.nextFloat() * 2f - 1f
            val filtered = prev * 0.7f + raw * 0.3f
            prev = filtered
            out[i] = (filtered * env * 0.7f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildChime(duration: Float, freqs: FloatArray): ShortArray {
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        val noteLen = count / freqs.size.coerceAtLeast(1)
        for (i in 0 until count) {
            val idx = (i / noteLen).coerceAtMost(freqs.lastIndex)
            val localT = (i % noteLen).toFloat() / noteLen
            val sec = i.toFloat() / sampleRate
            val env = exp(-localT * 4.0).toFloat()
            val wave = sin(2.0 * PI * freqs[idx] * sec).toFloat()
            out[i] = (wave * env * 0.55f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildKoBoom(duration: Float): ShortArray {
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = 140f * exp(-t * 3.0).toFloat() + 34f
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 3.4).toFloat()
            val noise = (Random.nextFloat() * 2f - 1f) * 0.38f * exp(-t * 5.0).toFloat()
            val sample = (sin(phase).toFloat() * 0.75f + noise) * env
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildUltimateRoar(duration: Float, lowHz: Float, highHz: Float, isEza: Boolean): ShortArray {
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        var phaseA = 0.0
        var phaseB = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val baseFreq = lowHz + (1f - t) * (highHz - lowHz)
            val harmFreq = if (isEza) baseFreq * 1.5f + sin(t * 24f) * 12f else baseFreq * 2.01f
            phaseA += 2.0 * PI * baseFreq / sampleRate
            phaseB += 2.0 * PI * harmFreq / sampleRate
            val attack = (t * 8f).coerceAtMost(1f)
            val decay = (1f - t * 0.85f).coerceAtLeast(0f)
            val env = attack * decay
            val shimmer = if (isEza && t > 0.25f) 0.22f * sin(2.0 * PI * 880.0 * (i.toFloat() / sampleRate)).toFloat() * (1f - t) else 0f
            val noise = (Random.nextFloat() * 2f - 1f) * 0.25f * (1f - t)
            val sample = (sin(phaseA).toFloat() * 0.55f + sin(phaseB).toFloat() * 0.30f + noise + shimmer) * env
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
