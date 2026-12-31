package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.sin

private const val CELL = 64

/** Karakter yang aura dan rohnya sudah memakai sprite: nama file aura dan roh. */
private val PIXEL_STYLE = mapOf(
    CharacterId.EZA to ("aura_bayangan" to "spirit_serigala_px"),
    CharacterId.RAKA to ("aura_api" to "spirit_naga_px"),
)

fun hasPixelStyle(id: CharacterId): Boolean = id in PIXEL_STYLE

private object PixelImages {
    private val cache = HashMap<String, ImageBitmap?>()

    fun get(name: String): ImageBitmap? = cache.getOrPut(name) {
        PixelImages::class.java.classLoader?.getResourceAsStream("sprites/$name.png")
            ?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }
}

private fun DrawScope.drawCell(
    image: ImageBitmap, frame: Int, left: Float, top: Float,
    width: Float, height: Float, alpha: Float,
) {
    drawImage(
        image = image,
        srcOffset = IntOffset(frame * CELL, 0),
        srcSize = IntSize(CELL, CELL),
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.None,
    )
}

/** Api di sekitar kaki. Diam = kecil, menyerang = sedang, ultimate atau energi penuh = berkobar. */
fun DrawScope.drawPixelAura(f: FighterState, cx: Float, feetY: Float, u: Float, animTime: Float) {
    val image = PIXEL_STYLE[f.characterId]?.let { PixelImages.get(it.first) } ?: return
    val level = when {
        f.action == FighterAction.ULTIMATE || f.energy >= 100f -> 1f
        f.action == FighterAction.PUNCH || f.action == FighterAction.KICK ||
            f.action == FighterAction.SKILL -> 0.78f
        else -> 0.52f
    }
    val width = 170f * u
    val height = width * level
    val frame = (animTime * 10f).toInt() % 8
    drawCell(image, frame, cx - width / 2, feetY - height * 56f / CELL, width, height, 0.6f + level * 0.4f)
}

/** Roh melayang di belakang petarung dan maju saat menyerang. */
fun DrawScope.drawPixelSpirit(f: FighterState, cx: Float, feetY: Float, u: Float, animTime: Float) {
    val image = PIXEL_STYLE[f.characterId]?.let { PixelImages.get(it.second) } ?: return
    val dir = f.facing.toFloat()
    val lunge = f.spiritLunge.coerceIn(0f, 1.2f)
    val size = 96f * u * (1f + lunge * 0.35f + if (f.energy >= 100f) 0.15f else 0f)
    val sx = cx - dir * 62f * u + dir * lunge * 112f * u
    val sy = feetY - 108f * u + sin(animTime * 3.8f + f.slot) * 7f * u
    val frame = if (lunge > 0.1f || f.action == FighterAction.SKILL || f.action == FighterAction.ULTIMATE) 1 else 0
    scale(scaleX = dir, scaleY = 1f, pivot = Offset(sx, sy)) {
        drawCell(image, frame, sx - size / 2, sy - size / 2, size, size, 0.92f)
    }
}
