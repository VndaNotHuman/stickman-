package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

private const val CELL = 64

/** Baris di efek3.png. */
const val ST_DOME = 0
const val ST_HEXA = 1
const val ST_RING = 2
const val ST_FLAME = 3
const val ST_BUBBLE = 4
const val ST_STAR = 5
const val ST_BLOCK = 6

private object StatusSheet {
    val image: ImageBitmap? by lazy {
        StatusSheet::class.java.classLoader?.getResourceAsStream("sprites/efek3.png")
            ?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }
}

/** Perisai atau status berpusat di (x, y). */
fun DrawScope.drawStatus(
    row: Int, animTime: Float, x: Float, y: Float, width: Float, height: Float,
    color: Color, facing: Float = 1f,
) {
    val image = StatusSheet.image ?: return
    val frame = (animTime * 9f).toInt() % 4
    // Lebar negatif tidak didukung drawImage, jadi arah dibalik lewat skala
    drawContext.canvas.save()
    drawContext.transform.scale(facing, 1f, androidx.compose.ui.geometry.Offset(x, y))
    drawImage(
        image = image,
        srcOffset = IntOffset(frame * CELL, row * CELL),
        srcSize = IntSize(CELL, CELL),
        dstOffset = IntOffset((x - width / 2).roundToInt(), (y - height / 2).roundToInt()),
        dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1)),
        colorFilter = ColorFilter.tint(color, BlendMode.Modulate),
        filterQuality = FilterQuality.None,
    )
    drawContext.canvas.restore()
}
