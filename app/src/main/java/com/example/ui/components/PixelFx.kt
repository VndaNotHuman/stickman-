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
import kotlin.math.roundToInt

private const val CELL = 64

/** Baris di efek.png. */
const val FX_HIT = 0
const val FX_SLASH = 1
const val FX_ORB = 2
const val FX_WAVE = 3
const val FX_ARROW = 4

private object FxSheet {
    val image: ImageBitmap? by lazy {
        FxSheet::class.java.classLoader?.getResourceAsStream("sprites/efek.png")
            ?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }
}

/** Gambar satu efek di titik (x, y). Mengembalikan false kalau gambarnya gagal dimuat. */
fun DrawScope.drawPixelFx(
    row: Int, frame: Int, x: Float, y: Float, size: Float,
    color: Color, facing: Float = 1f, alpha: Float = 1f,
): Boolean {
    val image = FxSheet.image ?: return false
    val side = size.roundToInt()
    scale(scaleX = facing, scaleY = 1f, pivot = Offset(x, y)) {
        drawImage(
            image = image,
            srcOffset = IntOffset(frame.coerceIn(0, 3) * CELL, row * CELL),
            srcSize = IntSize(CELL, CELL),
            dstOffset = IntOffset((x - size / 2).roundToInt(), (y - size / 2).roundToInt()),
            dstSize = IntSize(side, side),
            alpha = alpha,
            colorFilter = ColorFilter.tint(color, BlendMode.Modulate),
            filterQuality = FilterQuality.None,
        )
    }
    return true
}
