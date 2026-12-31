package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

private const val PIXEL = 4f
private const val POOL = 24

/** Tiap ukuran punya beberapa bitmap bergantian, supaya satu frame tidak saling menimpa. */
private object PixelBuffers {
    private val pools = HashMap<Long, Array<ImageBitmap?>>()
    private val next = HashMap<Long, Int>()
    val scope = CanvasDrawScope()

    fun take(width: Int, height: Int): ImageBitmap {
        val key = width.toLong() shl 32 or height.toLong()
        val pool = pools.getOrPut(key) { arrayOfNulls(POOL) }
        val index = next[key] ?: 0
        next[key] = (index + 1) % POOL
        return pool[index] ?: ImageBitmap(width, height).also { pool[index] = it }
    }
}

/**
 * Menggambar isi [block] dalam resolusi kecil lalu diperbesar, sehingga jadi bergaya pixel.
 * Hanya bagian di dalam kotak (centerX - width/2, bottom - height) yang tergambar.
 */
fun DrawScope.pixelated(
    centerX: Float, bottom: Float, width: Float, height: Float,
    block: DrawScope.() -> Unit,
) {
    val w = (width / PIXEL).roundToInt().coerceIn(1, 512)
    val h = (height / PIXEL).roundToInt().coerceIn(1, 512)
    val left = ((centerX - width / 2) / PIXEL).roundToInt() * PIXEL
    val top = ((bottom - height) / PIXEL).roundToInt() * PIXEL
    val bitmap = PixelBuffers.take(w, h)
    val fullSize = size
    PixelBuffers.scope.draw(this, layoutDirection, Canvas(bitmap), fullSize) {
        drawRect(Color.Transparent, size = Size(w.toFloat(), h.toFloat()), blendMode = BlendMode.Clear)
        withTransform({
            scale(1f / PIXEL, 1f / PIXEL, Offset.Zero)
            translate(-left, -top)
        }) {
            block()
        }
    }
    drawImage(
        image = bitmap,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize((w * PIXEL).roundToInt(), (h * PIXEL).roundToInt()),
        filterQuality = FilterQuality.None,
    )
}
