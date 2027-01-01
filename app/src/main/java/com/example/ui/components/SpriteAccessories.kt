package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.game.CharacterId
import kotlin.math.roundToInt
import kotlin.math.sin

/** Puncak kepala (x, y) tiap frame, dalam piksel sprite. */
private val HEADS = mapOf(
    "idle" to intArrayOf(49, 36, 49, 35, 49, 35, 49, 35, 49, 35, 49, 36, 49, 37, 49, 36),
    "run" to intArrayOf(59, 40, 59, 44, 61, 40, 60, 36, 59, 40, 59, 44, 61, 40, 60, 36),
    "jump" to intArrayOf(47, 25, 54, 27, 62, 39, 51, 56, 34, 47, 42, 30, 46, 25, 48, 24),
    "crouch" to intArrayOf(49, 36, 51, 41, 53, 45, 54, 46, 55, 46, 54, 46, 54, 46, 52, 43),
    "jab_combo" to intArrayOf(49, 36, 53, 36, 54, 36, 49, 37, 60, 38, 61, 38, 52, 37, 49, 36),
    "ftilt" to intArrayOf(49, 36, 42, 36, 38, 37, 37, 37, 37, 37, 42, 36, 47, 36, 49, 36),
    "hitstun" to intArrayOf(38, 37, 30, 40, 28, 41, 33, 39, 29, 40, 37, 38, 46, 36, 49, 36),
)

/** Posisi tangan (atau kaki saat menendang) tiap frame. */
private val HANDS = mapOf(
    "idle" to intArrayOf(62, 48, 63, 49, 63, 47, 63, 47, 63, 48, 62, 48, 62, 50, 62, 49),
    "run" to intArrayOf(68, 50, 65, 61, 66, 51, 70, 48, 68, 50, 64, 52, 66, 51, 70, 48),
    "jump" to intArrayOf(58, 52, 58, 35, 66, 47, 55, 64, 51, 55, 60, 51, 59, 37, 62, 38),
    "crouch" to intArrayOf(62, 48, 61, 52, 61, 55, 61, 54, 68, 58, 61, 55, 61, 55, 62, 54),
    "jab_combo" to intArrayOf(62, 48, 69, 48, 70, 48, 58, 50, 72, 49, 74, 50, 61, 50, 62, 48),
    "ftilt" to intArrayOf(62, 48, 57, 49, 70, 59, 71, 58, 71, 59, 59, 49, 62, 49, 62, 48),
    "hitstun" to intArrayOf(60, 47, 43, 52, 41, 53, 46, 51, 42, 52, 59, 49, 62, 49, 62, 48),
)

private object AccessoryImages {
    private val cache = HashMap<String, ImageBitmap?>()

    fun get(name: String): ImageBitmap? = cache.getOrPut(name) {
        AccessoryImages::class.java.classLoader?.getResourceAsStream("sprites/$name.png")
            ?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }
}

/** left/top = pojok sel sprite di layar, px = ukuran satu piksel sprite. */
fun DrawScope.drawSpriteAccessories(
    id: CharacterId, sheet: String, frame: Int,
    left: Float, top: Float, px: Float, animTime: Float, attacking: Boolean, step: Int = 1,
) {
    val heads = HEADS[sheet] ?: return
    val hands = HANDS[sheet] ?: return
    // Frame sisipan memakai titik tengah antara dua frame asli.
    val a = frame / step
    val b = when {
        frame % step == 0 -> a
        sheet == "run" -> (a + 1) % 8
        else -> minOf(a + 1, 7)
    }
    val hx = (heads[a * 2] + heads[b * 2]) / 2
    val hy = (heads[a * 2 + 1] + heads[b * 2 + 1]) / 2
    val gx = (hands[a * 2] + hands[b * 2]) / 2
    val gy = (hands[a * 2 + 1] + hands[b * 2 + 1]) / 2

    fun at(x: Float, y: Float) = Offset(left + x * px, top + y * px)
    fun shape(color: Color, vararg points: Pair<Int, Int>) {
        val path = Path()
        points.forEachIndexed { i, (dx, dy) ->
            val p = at((hx + dx).toFloat(), (hy + dy).toFloat())
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        path.close()
        drawPath(path, color)
    }

    when (id) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA -> {
            fun image(name: String, x: Float, y: Float, width: Float) {
                val bitmap = AccessoryImages.get(name) ?: return
                val height = width * bitmap.height / bitmap.width
                val corner = at(x, y)
                drawImage(
                    image = bitmap,
                    dstOffset = IntOffset(corner.x.roundToInt(), corner.y.roundToInt()),
                    dstSize = IntSize((width * px).roundToInt(), (height * px).roundToInt()),
                    filterQuality = FilterQuality.None,
                )
            }
            val hair = AccessoryImages.get("eza_hair")
            if (hair != null) {
                val height = 15f * hair.height / hair.width
                image("eza_hair", hx - 7f, hy + 5f - height * 0.72f, 15f)
            }
            val claw = AccessoryImages.get("eza_claw")
            if (claw != null) {
                val height = 16f * claw.height / claw.width
                image("eza_claw", gx - 2f - 16f * 0.33f, gy + 1f - height * 0.75f, 16f)
            }
        }

        CharacterId.RAKA -> {
            // Ikat kepala merah dengan ekor berkibar
            val red = Color(0xFFE53935)
            drawRect(red, at((hx - 6).toFloat(), (hy + 3).toFloat()), Size(13 * px, 3 * px))
            val wave = (sin(animTime * 9f) * 3f).toInt()
            shape(red, -6 to 3, -17 to 2 + wave, -15 to 5 + wave, -6 to 6)
            shape(red, -6 to 5, -14 to 10 - wave, -11 to 12 - wave, -5 to 6)
            // Api di tangan
            val r = (if (attacking) 7f else 4f) + sin(animTime * 14f)
            val center = at(gx.toFloat(), gy.toFloat())
            drawCircle(Color(0xAAFF5722), r * px, center)
            drawCircle(Color(0xFFFFCA28), r * 0.5f * px, center)
        }

        else -> drawSpriteGear(id, left, top, px, hx, hy, gx, gy)
    }
}
