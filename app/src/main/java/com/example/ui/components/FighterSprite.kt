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
import kotlin.math.roundToInt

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
)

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

    val frame = if (f.actionDuration > 0f) {
        (f.actionTimer / f.actionDuration * FRAMES).toInt().coerceIn(0, FRAMES - 1)
    } else {
        (animTime * 10f).toInt() % FRAMES
    }

    // Tinggi berdiri sprite 50 px, disamakan dengan tinggi karakter lama (sekitar 97u).
    val px = 1.95f * u
    val size = (CELL * px).roundToInt()
    val tint = if (f.hitFlashTimer > 0f) Color.White else color

    scale(scaleX = f.facing.toFloat(), scaleY = 1f, pivot = Offset(cx, feetY)) {
        drawImage(
            image = sheet,
            srcOffset = IntOffset(frame * CELL, 0),
            srcSize = IntSize(CELL, CELL),
            dstOffset = IntOffset((cx - 48 * px).roundToInt(), (feetY - 84 * px).roundToInt()),
            dstSize = IntSize(size, size),
            colorFilter = ColorFilter.tint(tint, BlendMode.Modulate),
            filterQuality = FilterQuality.None,
        )
    }
    return true
}
