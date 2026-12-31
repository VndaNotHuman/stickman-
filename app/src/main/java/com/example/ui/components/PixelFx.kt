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

const val FX2_CRACK = 0
const val FX2_POOL = 1
const val FX2_WHIRL = 2
const val FX2_SPIKE = 3
const val FX2_ICEWALL = 4
const val FX2_INKWALL = 5
const val FX2_HOLE = 6
const val FX2_HAND = 7
const val FX2_CHAIN = 8
const val FX2_TORNADO = 9
const val FX2_BOLT = 10
const val FX2_BEAM = 11
const val FX2_DISC = 12
const val FX2_PAPER = 13
const val FX2_PUPPET = 14

private object Fx2Sheet {
    val image: ImageBitmap? by lazy {
        Fx2Sheet::class.java.classLoader?.getResourceAsStream("sprites/efek2.png")
            ?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }
}

/** Efek dari efek2.png, direntangkan ke kotak (left, top, width, height). */
fun DrawScope.drawPixelBox(
    row: Int, frame: Int, left: Float, top: Float, width: Float, height: Float,
    color: Color, alpha: Float = 1f,
) {
    val image = Fx2Sheet.image ?: return
    drawImage(
        image = image,
        srcOffset = IntOffset((frame.coerceAtLeast(0) % 4) * CELL, row * CELL),
        srcSize = IntSize(CELL, CELL),
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1)),
        alpha = alpha.coerceIn(0f, 1f),
        colorFilter = ColorFilter.tint(color, BlendMode.Modulate),
        filterQuality = FilterQuality.None,
    )
}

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
