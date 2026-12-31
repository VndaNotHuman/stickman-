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
import kotlin.math.sin

private const val CELL = 64

/** cell = urutan di atlas roh; -1 berarti roh punya file sendiri dengan 2 frame. tint null = warna asli. */
private class PixelLook(val aura: String, val spirit: String, val cell: Int = -1, val tint: Color? = null)

private val PIXEL_STYLE: Map<CharacterId, PixelLook> = mapOf(
    CharacterId.EZA to PixelLook("aura_bayangan", "spirit_serigala_px"),
    CharacterId.RAKA to PixelLook("aura_api", "spirit_naga_px"),
    CharacterId.SINTA to PixelLook("aura_putih", "roh_semua", 0, Color(0xFFFF80AB)),
    CharacterId.BIMO to PixelLook("aura_putih", "roh_semua", 1, Color(0xFFBCAAA4)),
    CharacterId.DEWI to PixelLook("aura_putih", "roh_semua", 2, Color(0xFFFFE57F)),
    CharacterId.TANIA to PixelLook("aura_putih", "roh_semua", 3, Color(0xFF42C94E)),
    CharacterId.GILANG to PixelLook("aura_putih", "roh_semua", 4, Color(0xFF1DE9B6)),
    CharacterId.NADIA to PixelLook("aura_putih", "roh_semua", 5, Color(0xFF38BDF8)),
    CharacterId.FAJAR to PixelLook("aura_putih", "roh_semua", 6, Color(0xFFF59E0B)),
    CharacterId.KIAN to PixelLook("aura_putih", "roh_semua", 7, Color(0xFFEA580C)),
    CharacterId.LUNA to PixelLook("aura_putih", "roh_semua", 8, Color(0xFF9575CD)),
    CharacterId.TIKO to PixelLook("aura_putih", "roh_semua", 9, Color(0xFFFFCA28)),
    CharacterId.MELODI to PixelLook("aura_putih", "roh_semua", 10, Color(0xFFF06292)),
    CharacterId.KIRA to PixelLook("aura_putih", "roh_semua", 11, Color(0xFFCFD8DC)),
    CharacterId.INKA to PixelLook("aura_putih", "roh_semua", 12, Color(0xFF4DD0E1)),
    CharacterId.BESI to PixelLook("aura_putih", "roh_semua", 13, Color(0xFF90A4AE)),
    CharacterId.PASIR to PixelLook("aura_putih", "roh_semua", 14, Color(0xFFD7B377)),
    CharacterId.DALANG to PixelLook("aura_putih", "roh_semua", 15, Color(0xFFAB47BC)),
    CharacterId.CACA to PixelLook("aura_putih", "roh_semua", 16, Color(0xFFFF8A65)),
    CharacterId.MORVA to PixelLook("aura_putih", "roh_semua", 17, Color(0xFF78909C)),
    CharacterId.JUSIN to PixelLook("aura_putih", "roh_semua", 18, Color(0xFF80DEEA)),
    CharacterId.SERA to PixelLook("aura_putih", "roh_semua", 19, Color(0xFFFFF59D)),
    CharacterId.DAMAR to PixelLook("aura_putih", "roh_semua", 20, Color(0xFF81C784)),
    CharacterId.BAYANGAN_EZA to PixelLook("aura_putih", "roh_semua", 21, Color(0xFF5E35B1)),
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
    width: Float, height: Float, alpha: Float, tint: Color?,
) {
    drawImage(
        image = image,
        srcOffset = IntOffset(frame * CELL, 0),
        srcSize = IntSize(CELL, CELL),
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        alpha = alpha,
        colorFilter = tint?.let { ColorFilter.tint(it, BlendMode.Modulate) },
        filterQuality = FilterQuality.None,
    )
}

/** Api di sekitar kaki. Diam = kecil, menyerang = sedang, ultimate atau energi penuh = berkobar. */
fun DrawScope.drawPixelAura(f: FighterState, cx: Float, feetY: Float, u: Float, animTime: Float) {
    val look = PIXEL_STYLE[f.characterId] ?: return
    val image = PixelImages.get(look.aura) ?: return
    val level = when {
        f.action == FighterAction.ULTIMATE || f.energy >= 100f -> 1f
        f.action == FighterAction.PUNCH || f.action == FighterAction.KICK ||
            f.action == FighterAction.SKILL -> 0.78f
        else -> 0.52f
    }
    val width = 170f * u
    val height = width * level
    val frame = (animTime * 10f).toInt() % 8
    drawCell(image, frame, cx - width / 2, feetY - height * 56f / CELL, width, height, 0.6f + level * 0.4f, look.tint)
}

/** Roh melayang di belakang petarung dan maju saat menyerang. */
fun DrawScope.drawPixelSpirit(f: FighterState, cx: Float, feetY: Float, u: Float, animTime: Float) {
    val look = PIXEL_STYLE[f.characterId] ?: return
    val image = PixelImages.get(look.spirit) ?: return
    val dir = f.facing.toFloat()
    val lunge = f.spiritLunge.coerceIn(0f, 1.2f)
    val size = 96f * u * (1f + lunge * 0.35f + if (f.energy >= 100f) 0.15f else 0f)
    val sx = cx - dir * 62f * u + dir * lunge * 112f * u
    val sy = feetY - 108f * u + sin(animTime * 3.8f + f.slot) * 7f * u
    val frame = if (lunge > 0.1f || f.action == FighterAction.SKILL || f.action == FighterAction.ULTIMATE) 1 else 0
    scale(scaleX = dir, scaleY = 1f, pivot = Offset(sx, sy)) {
        val cell = if (look.cell >= 0) look.cell else frame
        drawCell(image, cell, sx - size / 2, sy - size / 2, size, size, 0.92f, look.tint)
    }
}
