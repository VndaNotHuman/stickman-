package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.FighterState
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private const val CELL = 96
private const val FRAMES = 8

/** Karakter yang memakai sprite, beserta warnanya. */
private val SPRITE_TINTS = mapOf(
    CharacterId.EZA to Color(0xFFB388FF),
    CharacterId.RAKA to Color(0xFFFF6E40),
    CharacterId.SINTA to Color(0xFFFF80AB),
    CharacterId.BIMO to Color(0xFFBCAAA4),
    CharacterId.DEWI to Color(0xFFFFE57F),
    CharacterId.TANIA to Color(0xFF42C94E),
    CharacterId.GILANG to Color(0xFF1DE9B6),
    CharacterId.NADIA to Color(0xFF38BDF8),
    CharacterId.FAJAR to Color(0xFFF59E0B),
    CharacterId.KIAN to Color(0xFFEA580C),
    CharacterId.LUNA to Color(0xFF9575CD),
    CharacterId.TIKO to Color(0xFFFFCA28),
    CharacterId.MELODI to Color(0xFFF06292),
    CharacterId.KIRA to Color(0xFFCFD8DC),
    CharacterId.INKA to Color(0xFF4DD0E1),
    CharacterId.BESI to Color(0xFF90A4AE),
    CharacterId.PASIR to Color(0xFFD7B377),
    CharacterId.DALANG to Color(0xFFAB47BC),
    CharacterId.CACA to Color(0xFFFF8A65),
    CharacterId.MORVA to Color(0xFF78909C),
    CharacterId.JUSIN to Color(0xFF80DEEA),
    CharacterId.SERA to Color(0xFFFFF59D),
    CharacterId.DAMAR to Color(0xFF81C784),
    CharacterId.BAYANGAN_EZA to Color(0xFF5E35B1),
)

// Batas akhir tiap frame (0..1 dari durasi aksi). Ubah angka ini untuk mengatur tempo.
private val PUNCH_TIMING = floatArrayOf(0.08f, 0.18f, 0.34f, 0.42f, 0.52f, 0.72f, 0.86f, 1f)
private val KICK_TIMING = floatArrayOf(0.08f, 0.22f, 0.30f, 0.48f, 0.62f, 0.76f, 0.88f, 1f)

private fun timedFrame(t: Float, ends: FloatArray, step: Int): Int {
    val i = ends.indexOfFirst { t <= it }.let { if (it < 0) FRAMES - 1 else it }
    val start = if (i == 0) 0f else ends[i - 1]
    val secondHalf = step == 2 && t > (start + ends[i]) / 2f
    return i * step + if (secondHalf) 1 else 0
}

private object SpriteSheets {
    private val cache = HashMap<String, ImageBitmap?>()

    fun get(name: String): ImageBitmap? = cache.getOrPut(name) {
        SpriteSheets::class.java.classLoader?.getResourceAsStream("sprites/$name.png")
            ?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }
}

/** Menggambar petarung dari sprite sheet. Mengembalikan false kalau karakternya tidak pakai sprite atau gambarnya gagal dimuat. */
fun DrawScope.drawFighterSprite(cx: Float, feetY: Float, u: Float, f: FighterState, animTime: Float): Boolean {
    val color = SPRITE_TINTS[f.characterId] ?: return false
    val name = when (f.action) {
        FighterAction.WALK, FighterAction.DASH -> "run"
        FighterAction.JUMP -> "jump"
        FighterAction.CROUCH, FighterAction.BLOCK -> "crouch"
        FighterAction.PUNCH, FighterAction.SKILL, FighterAction.ULTIMATE -> "jab_combo"
        FighterAction.KICK -> "ftilt"
        FighterAction.HIT, FighterAction.STUN, FighterAction.FALL -> "hitstun"
        FighterAction.IDLE -> if (f.isCrouching || f.isKneeling) "crouch" else "idle"
    }
    val sheet = SpriteSheets.get(name) ?: return false

    val attacking = f.action == FighterAction.PUNCH || f.action == FighterAction.KICK ||
        f.action == FighterAction.SKILL || f.action == FighterAction.ULTIMATE
    val t = if (f.actionDuration > 0f) (f.actionTimer / f.actionDuration).coerceIn(0f, 1f) else -1f

    // Serangan: ancang-ancang singkat, pukulan cepat, tahan sebentar, lalu balik pelan.
    // run, jab_combo, ftilt punya 16 frame; sheet lain tetap 8.
    val count = sheet.width / CELL
    val step = count / FRAMES
    val frame = when {
        t >= 0f && name == "jab_combo" -> timedFrame(t, PUNCH_TIMING, step)
        t >= 0f && name == "ftilt" -> timedFrame(t, KICK_TIMING, step)
        t >= 0f -> (t * count).toInt().coerceAtMost(count - 1)
        // Langkah kaki ikut walkPhase supaya tidak terlihat meluncur.
        f.action == FighterAction.WALK -> (f.walkPhase / (2f * PI.toFloat()) * count).toInt().mod(count)
        f.action == FighterAction.DASH -> (animTime * 16f * step).toInt() % count
        f.action == FighterAction.IDLE -> (animTime * 6f).toInt() % count
        else -> (animTime * 10f * step).toInt() % count
    }

    // Badan maju lalu mundur dan sedikit memanjang saat menyerang.
    val swing = if (attacking && t >= 0f) sin(t * PI.toFloat()) else 0f
    val x = cx + f.facing * 7f * u * swing
    val breathe = if (f.action == FighterAction.IDLE) sin(animTime * 3.5f + f.slot) * 0.015f else 0f

    // Tinggi berdiri sprite 50 px, disamakan dengan tinggi karakter lama (sekitar 97u).
    val px = 1.95f * u
    val size = (CELL * px).roundToInt()
    val tint = if (f.hitFlashTimer > 0f) Color.White else color

    scale(
        scaleX = f.facing * (1f + 0.07f * swing + f.landTimer),
        scaleY = 1f - 0.04f * swing + breathe - f.landTimer,
        pivot = Offset(x, feetY),
    ) {
        // Bayangan gerak tipis di momen pukulan/tendangan.
        if (attacking && t in 0.15f..0.55f && frame > 0) {
            drawImage(
                image = sheet,
                srcOffset = IntOffset((frame - 1) * CELL, 0),
                srcSize = IntSize(CELL, CELL),
                dstOffset = IntOffset((x - 55 * px).roundToInt(), (feetY - 84 * px).roundToInt()),
                dstSize = IntSize(size, size),
                alpha = 0.3f,
                colorFilter = ColorFilter.tint(tint, BlendMode.Modulate),
                filterQuality = FilterQuality.None,
            )
        }
        drawImage(
            image = sheet,
            srcOffset = IntOffset(frame * CELL, 0),
            srcSize = IntSize(CELL, CELL),
            dstOffset = IntOffset((x - 48 * px).roundToInt(), (feetY - 84 * px).roundToInt()),
            dstSize = IntSize(size, size),
            colorFilter = ColorFilter.tint(tint, BlendMode.Modulate),
            filterQuality = FilterQuality.None,
        )
        drawSpriteAccessories(
            f.characterId, name, frame,
            x - 48 * px, feetY - 84 * px, px, animTime, attacking, step,
        )
    }
    return true
}
