package com.example.game

import android.content.Context
import android.media.SoundPool
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val ids = ConcurrentHashMap<ShortArray, Int>()
    private val ready = ConcurrentHashMap.newKeySet<Int>()
    private val sampleRate = SfxSynth.SAMPLE_RATE

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    // Tiap pukulan punya 3 variasi supaya tidak terdengar berulang
    private val punchPcms = List(3) { buildImpact(0.12f, 230f - it * 18f, 70f, 0.55f, 0.55f) }
    private val kickPcms = List(3) { buildImpact(0.20f, 170f - it * 12f, 45f, 0.35f, 0.65f) }
    private val skillHitPcms = List(3) { buildImpact(0.24f, 320f - it * 30f, 50f, 0.75f, 0.60f) }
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
    private val elements = listOf("LIGHTNING", "FIRE", "WATER", "ICE", "WIND", "EARTH", "NATURE", "POISON", "LIGHT", "SHADOW")
    private val skillPcms = elements.associateWith { buildElement(it, 0.55f) }
    private val ultPcms = elements.associateWith { buildElement(it, 1.2f) }
    private val freezeSfx = buildMetallicClang(0.22f, 1280f)
    private val rootSfx = buildNoiseThud(0.22f, 130f, 55f, 0.65f)
    private val burnSfx = buildWhoosh(0.18f)
    private val critSfx = buildChime(0.18f, floatArrayOf(880f, 1318f))
    private val regenSfx = buildChime(0.28f, floatArrayOf(587f, 784f, 987f))

    // Semua suara ditulis jadi WAV lalu dimuat sekali ke SoundPool.
    init {
        soundPool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) ready.add(id) else Log.w("StickmanSfx", "gagal memuat $id")
        }
        val all = punchPcms + kickPcms + skillHitPcms + skillPcms.values + ultPcms.values + listOf(
            ultHitPcm, missPcm, blockPcm, dashPcm, itemPcm, koPcm, roundStartPcm, gachaWinPcm, winFanfarePcm,
            loseThemePcm, uiClickPcm, ultDefaultPcm, ultEzaPcm, freezeSfx, rootSfx, burnSfx, critSfx, regenSfx
        )
        Thread {
            runCatching {
                val dir = File(context.cacheDir, "sfx").apply { mkdirs() }
                for ((i, pcm) in all.withIndex()) {
                    if (released.get()) break
                    val file = File(dir, "$i.wav")
                    writeWav(file, pcm)
                    ids[pcm] = soundPool.load(file.path, 1)
                }
            }.onFailure { Log.w("StickmanSfx", "gagal menyiapkan suara", it) }
        }.start()
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val data = pcm.size * 2
        val buf = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray()).putInt(36 + data).put("WAVEfmt ".toByteArray())
        buf.putInt(16).putShort(1).putShort(1).putInt(sampleRate).putInt(sampleRate * 2)
        buf.putShort(2).putShort(16).put("data".toByteArray()).putInt(data)
        pcm.forEach { buf.putShort(it) }
        file.writeBytes(buf.array())
    }

    // Musik menu dan pertarungan dimatikan, hanya SFX
    @Suppress("UNUSED_PARAMETER")
    fun setBgm(track: BgmTrack) = Unit

    fun playPunch() { playPcm(punchPcms.random(), 0.90f); vibrate(24L, 90) }
    fun playKick() { playPcm(kickPcms.random(), 1.0f); vibrate(42L, 145) }
    fun playSkillHit() { playPcm(skillHitPcms.random(), 0.95f); vibrate(36L, 130) }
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

    fun playElementSkill(element: String) =
        playPcm(skillPcms[element] ?: skillPcms.getValue("SHADOW"), 0.85f)

    fun playElementUlt(element: String) {
        playPcm(ultPcms[element] ?: ultPcms.getValue("SHADOW"), 1.0f)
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
        val id = ids[pcm] ?: return
        if (id !in ready) return
        val vol = (baseVol * sfxVolume).coerceIn(0f, 1f)
        val rate = 0.95f + Random.nextFloat() * 0.1f
        if (soundPool.play(id, vol, vol, 1, 0, rate) == 0) Log.w("StickmanSfx", "gagal memutar $id")
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        soundPool.release()
    }

    private fun buildNoiseThud(duration: Float, startHz: Float, endHz: Float, noiseMix: Float): ShortArray =
        SfxSynth.buildNoiseThud(duration, startHz, endHz, noiseMix)

    private fun buildImpact(duration: Float, startHz: Float, endHz: Float, snap: Float, body: Float): ShortArray =
        SfxSynth.buildImpact(duration, startHz, endHz, snap, body)

    private fun buildElement(element: String, duration: Float): ShortArray =
        SfxSynth.buildElement(element, duration)

    private fun buildMetallicClang(duration: Float, baseHz: Float): ShortArray =
        SfxSynth.buildMetallicClang(duration, baseHz)

    private fun buildWhoosh(duration: Float): ShortArray =
        SfxSynth.buildWhoosh(duration)

    private fun buildChime(duration: Float, freqs: FloatArray): ShortArray =
        SfxSynth.buildChime(duration, freqs)

    private fun buildKoBoom(duration: Float): ShortArray =
        SfxSynth.buildKoBoom(duration)

    private fun buildUltimateRoar(duration: Float, lowHz: Float, highHz: Float, isEza: Boolean): ShortArray =
        SfxSynth.buildUltimateRoar(duration, lowHz, highHz, isEza)
}

/**
 * Pure PCM waveform generators shared verbatim between live SoundEffectsManager
 * and offline ReplayAudioBuilder (zero change to gameplay audio, no new sounds).
 */
internal object SfxSynth {
    const val SAMPLE_RATE = 22050

    fun buildNoiseThud(duration: Float, startHz: Float, endHz: Float, noiseMix: Float): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * 8.0).toFloat()
            val tone = sin(phase).toFloat()
            val noise = Random.nextFloat() * 2f - 1f
            val sample = ((tone * (1f - noiseMix) + noise * noiseMix) * env * 0.9f).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    // Pukulan = "klik" awal + hantaman kulit + bass yang turun nada
    fun buildImpact(duration: Float, startHz: Float, endHz: Float, snap: Float, body: Float): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var low = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val sec = i.toFloat() / SAMPLE_RATE
            val noise = Random.nextFloat() * 2f - 1f
            low += (noise - low) * 0.25f
            val freq = endHz + (startHz - endHz) * exp(-sec * 35f)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val click = noise * exp(-sec * 600f) * snap
            val smack = low * exp(-sec * 55f) * 1.6f * snap
            val bass = sin(phase).toFloat() * exp(-t * 5f) * body * 1.4f
            val fade = ((1f - t) * 10f).coerceAtMost(1f)
            val mix = (click + smack + bass) * 1.5f
            val sample = mix / (1f + kotlin.math.abs(mix)) * 1.25f * fade
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun buildElement(element: String, duration: Float): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
        val buf = FloatArray(count)
        var low = 0f
        var spark = 0f
        var phase = 0.0
        val tau = (2.0 * PI).toFloat()
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val sec = i.toFloat() / SAMPLE_RATE
            val z = Random.nextFloat() * 2f - 1f
            low += (z - low) * 0.08f
            val hi = z - low
            spark *= 0.985f
            if (Random.nextFloat() < 0.004f) spark = 1f
            val swell = sin(t * tau / 2f)
            val freq = when (element) {
                "WATER" -> 420f + 260f * sin(tau * 13f * sec)
                "POISON" -> 160f + 520f * (sec * 11f % 1f)
                "EARTH" -> 48f + 40f * (1f - t)
                "NATURE" -> 300f + 500f * t
                "LIGHT" -> 880f + 440f * t
                "LIGHTNING" -> 95f
                else -> 68f
            }
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val tone = sin(phase).toFloat()
            buf[i] = when (element) {
                "LIGHTNING" -> hi * (1.4f * exp(-sec * 25f) + spark * (1f - t)) +
                    (if (tone > 0f) 0.22f else -0.22f) * (1f - t) + low * 3f * exp(-sec * 3f)
                "FIRE" -> low * 3.5f * swell + hi * spark * 0.6f
                "WATER" -> tone * 0.4f * swell + low * 2f * swell
                "ICE" -> (sin(tau * 1760f * sec) + sin(tau * 2637f * sec) + sin(tau * 3520f * sec)) *
                    0.22f * exp(-t * 4f) + hi * spark * 0.5f
                "WIND" -> (low * 2.5f + hi * 0.25f * swell) * swell * (1f + 0.4f * sin(tau * 5f * sec))
                "EARTH" -> (tone * 0.8f + low * 3f) * exp(-t * 3f) + hi * spark * 0.3f
                "NATURE" -> hi * 0.5f * kotlin.math.abs(sin(tau * 9f * sec)) * swell + tone * 0.3f * swell
                "POISON" -> tone * 0.6f * (1f - sec * 11f % 1f) + low * 0.8f
                "LIGHT" -> (tone + sin(tau * 1318f * sec) + sin(tau * 1760f * sec)) * 0.22f * swell
                else -> (tone + sin(tau * 73f * sec)) * 0.4f * swell + low * 2f * t
            }
        }
        var peak = 0.01f
        for (v in buf) peak = maxOf(peak, kotlin.math.abs(v))
        return ShortArray(count) { i ->
            val fade = minOf(1f, i / 100f, (count - i) / (count * 0.15f))
            (buf[i] / peak * 0.9f * fade * Short.MAX_VALUE).toInt().toShort()
        }
    }

    fun buildMetallicClang(duration: Float, baseHz: Float): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val sec = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 9.5).toFloat()
            val wave = 0.5f * sin(2.0 * PI * baseHz * sec).toFloat() +
                0.3f * sin(2.0 * PI * (baseHz * 1.49f) * sec).toFloat() +
                0.2f * sin(2.0 * PI * (baseHz * 2.13f) * sec).toFloat()
            out[i] = (wave * env * 0.72f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun buildWhoosh(duration: Float): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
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

    fun buildChime(duration: Float, freqs: FloatArray): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        val noteLen = count / freqs.size.coerceAtLeast(1)
        for (i in 0 until count) {
            val idx = (i / noteLen).coerceAtMost(freqs.lastIndex)
            val localT = (i % noteLen).toFloat() / noteLen
            val sec = i.toFloat() / SAMPLE_RATE
            val env = exp(-localT * 4.0).toFloat()
            val wave = sin(2.0 * PI * freqs[idx] * sec).toFloat()
            out[i] = (wave * env * 0.55f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun buildKoBoom(duration: Float): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = 140f * exp(-t * 3.0).toFloat() + 34f
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * 3.4).toFloat()
            val noise = (Random.nextFloat() * 2f - 1f) * 0.38f * exp(-t * 5.0).toFloat()
            val sample = (sin(phase).toFloat() * 0.75f + noise) * env
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun buildUltimateRoar(duration: Float, lowHz: Float, highHz: Float, isEza: Boolean): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        var phaseA = 0.0
        var phaseB = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val baseFreq = lowHz + (1f - t) * (highHz - lowHz)
            val harmFreq = if (isEza) baseFreq * 1.5f + sin(t * 24f) * 12f else baseFreq * 2.01f
            phaseA += 2.0 * PI * baseFreq / SAMPLE_RATE
            phaseB += 2.0 * PI * harmFreq / SAMPLE_RATE
            val attack = (t * 8f).coerceAtMost(1f)
            val decay = (1f - t * 0.85f).coerceAtLeast(0f)
            val env = attack * decay
            val shimmer = if (isEza && t > 0.25f) 0.22f * sin(2.0 * PI * 880.0 * (i.toFloat() / SAMPLE_RATE)).toFloat() * (1f - t) else 0f
            val noise = (Random.nextFloat() * 2f - 1f) * 0.25f * (1f - t)
            val sample = (sin(phaseA).toFloat() * 0.55f + sin(phaseB).toFloat() * 0.30f + noise + shimmer) * env
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
