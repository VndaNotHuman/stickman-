package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEffectsManager(context: Context) {

    @Volatile var soundEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true

    private val executor = Executors.newCachedThreadPool()
    private val sampleRate = 22050

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val punchPcm = buildNoiseThud(0.11f, 190f, 65f, 0.55f)
    private val kickPcm = buildNoiseThud(0.18f, 145f, 45f, 0.78f)
    private val blockPcm = buildMetallicClang(0.13f, 540f)
    private val dashPcm = buildWhoosh(0.14f)
    private val itemPcm = buildChime(0.24f, floatArrayOf(523f, 659f, 784f))
    private val koPcm = buildKoBoom(0.55f)
    private val ultimatePcm = buildUltimateRoar(0.75f, false)
    private val berlututPcm = buildUltimateRoar(0.95f, true)
    private val roundStartPcm = buildChime(0.26f, floatArrayOf(440f, 554f, 659f))
    private val gachaWinPcm = buildChime(0.45f, floatArrayOf(523f, 659f, 784f, 1046f))
    private val uiClickPcm = buildChime(0.06f, floatArrayOf(640f))

    fun playPunch() {
        playPcm(punchPcm, 0.85f)
        vibrate(25L, 90)
    }

    fun playKick() {
        playPcm(kickPcm, 0.95f)
        vibrate(45L, 150)
    }

    fun playBlock() {
        playPcm(blockPcm, 0.75f)
        vibrate(18L, 70)
    }

    fun playDash() = playPcm(dashPcm, 0.55f)

    fun playItem() {
        playPcm(itemPcm, 0.7f)
        vibrate(20L, 60)
    }

    fun playRoundStart() = playPcm(roundStartPcm, 0.75f)

    fun playKo() {
        playPcm(koPcm, 1.0f)
        vibrate(160L, 255)
    }

    fun playUltimate(isEza: Boolean) {
        playPcm(if (isEza) berlututPcm else ultimatePcm, 1.0f)
        vibrate(if (isEza) 240L else 120L, 255)
    }

    fun playGachaWin() {
        playPcm(gachaWinPcm, 0.85f)
        vibrate(60L, 140)
    }

    fun playUiClick() = playPcm(uiClickPcm, 0.35f)

    private fun vibrate(ms: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!vibrationEnabled || !v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        }
    }

    private fun playPcm(pcm: ShortArray, volume: Float) {
        if (!soundEnabled) return
        executor.execute {
            runCatching {
                val track = AudioTrack.Builder()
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
                track.write(pcm, 0, pcm.size)
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
                track.release()
            }
        }
    }

    fun release() {
        executor.shutdownNow()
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
            val env = exp(-t * 10.0).toFloat()
            val wave = 0.5f * sin(2.0 * PI * baseHz * sec).toFloat() +
                0.3f * sin(2.0 * PI * (baseHz * 1.49f) * sec).toFloat() +
                0.2f * sin(2.0 * PI * (baseHz * 2.13f) * sec).toFloat()
            out[i] = (wave * env * 0.75f * Short.MAX_VALUE).toInt().toShort()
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
            val env = exp(-localT * 4.2).toFloat()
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

    private fun buildUltimateRoar(duration: Float, isEza: Boolean): ShortArray {
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        var phaseA = 0.0
        var phaseB = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val baseFreq = if (isEza) 72f + (1f - t) * 58f else 110f + (1f - t) * 140f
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
