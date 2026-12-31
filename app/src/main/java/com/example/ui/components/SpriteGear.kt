package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.game.CharacterId

/** kind: 0 = poligon, 1 = garis, 2 = lingkaran. Koordinat dalam piksel sprite, relatif ke kepala atau tangan. */
private class Part(val kind: Int, val onHand: Boolean, val color: Long, val v: FloatArray)

private val GEAR: Map<CharacterId, List<Part>> = mapOf(
    CharacterId.SINTA to listOf(
        Part(0, false, 0xFF2196F3, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(1, true, 0xFF8D6E63, floatArrayOf(-2f, 12f, 5f, -16f, 2f)),
        Part(2, true, 0xFF40C4FF, floatArrayOf(5f, -18f, 4f)),
        Part(2, true, 0xFFE1F5FE, floatArrayOf(4f, -19f, 1.5f))
    ),
    CharacterId.BIMO to listOf(
        Part(0, false, 0xFF8D6E63, floatArrayOf(-8f, 8f, -7f, 0f, -2f, -3f, 3f, -3f, 7f, 0f, 8f, 4f, 0f, 3f, -5f, 4f, -5f, 8f)),
        Part(2, true, 0xFF5D4037, floatArrayOf(3f, 0f, 8f)),
        Part(2, true, 0xFFA1887F, floatArrayOf(3f, 0f, 5.5f)),
        Part(2, true, 0xFF66BB6A, floatArrayOf(3f, 0f, 2f))
    ),
    CharacterId.DEWI to listOf(
        Part(0, false, 0xFFFBC02D, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(1, true, 0xFFC98A2B, floatArrayOf(0f, -12f, 6f, -6f, 2f)),
        Part(1, true, 0xFFC98A2B, floatArrayOf(6f, -6f, 6f, 6f, 2f)),
        Part(1, true, 0xFFC98A2B, floatArrayOf(6f, 6f, 0f, 12f, 2f)),
        Part(1, true, 0xFFFFFFFF, floatArrayOf(0f, -12f, 0f, 12f, 0.7f)),
        Part(1, true, 0xFFFFF176, floatArrayOf(-4f, 0f, 11f, 0f, 1.2f)),
        Part(0, true, 0xFFFFF176, floatArrayOf(10f, -3f, 15f, 0f, 10f, 3f))
    ),
    CharacterId.TANIA to listOf(
        Part(0, false, 0xFF1B5E20, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(1, true, 0xFF76FF03, floatArrayOf(0f, 0f, 5f, 6f, 2f)),
        Part(1, true, 0xFF76FF03, floatArrayOf(5f, 6f, 10f, 2f, 1.8f)),
        Part(1, true, 0xFF76FF03, floatArrayOf(10f, 2f, 14f, 8f, 1.5f)),
        Part(1, true, 0xFF76FF03, floatArrayOf(14f, 8f, 19f, 4f, 1.2f)),
        Part(2, true, 0xFFB2FF59, floatArrayOf(19f, 4f, 1.8f))
    ),
    CharacterId.GILANG to listOf(
        Part(0, false, 0xFF00695C, floatArrayOf(-7f, 6f, -8f, 0f, -4f, 1f, -4f, -4f, 0f, -1f, 3f, -4f, 4f, 0f, 8f, 0f, 6f, 5f, 0f, 3f, -4f, 7f)),
        Part(1, true, 0xFFA7FFEB, floatArrayOf(0f, -3f, 9f, -5f, 1.4f)),
        Part(1, true, 0xFFA7FFEB, floatArrayOf(0f, 0f, 11f, 0f, 1.4f)),
        Part(1, true, 0xFFA7FFEB, floatArrayOf(0f, 3f, 9f, 5f, 1.4f))
    ),
    CharacterId.NADIA to listOf(
        Part(0, false, 0xFFE1F5FE, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(0, true, 0xFF4FC3F7, floatArrayOf(0f, 2f, -3f, -10f, 3f, -13f, 9f, -11f, 12f, -5f)),
        Part(1, true, 0xFFE1F5FE, floatArrayOf(0f, 2f, -3f, -10f, 0.8f)),
        Part(1, true, 0xFFE1F5FE, floatArrayOf(0f, 2f, 3f, -13f, 0.8f)),
        Part(1, true, 0xFFE1F5FE, floatArrayOf(0f, 2f, 9f, -11f, 0.8f)),
        Part(1, true, 0xFFE1F5FE, floatArrayOf(0f, 2f, 12f, -5f, 0.8f))
    ),
    CharacterId.FAJAR to listOf(
        Part(0, false, 0xFFFF8F00, floatArrayOf(-7f, 7f, -6f, 0f, 0f, -2f, 6f, 0f, 7f, 4f, 1f, 2f, -4f, 4f)),
        Part(0, true, 0xFFFFF59D, floatArrayOf(1f, -2f, 14f, -20f, 18f, -22f, 17f, -17f, 4f, 0f)),
        Part(1, true, 0xFFFFFFFF, floatArrayOf(3f, -2f, 16f, -20f, 0.8f)),
        Part(1, true, 0xFFFFA000, floatArrayOf(-2f, -4f, 7f, 3f, 2.5f))
    ),
    CharacterId.KIAN to listOf(
        Part(1, false, 0xFFFF7043, floatArrayOf(-6f, 4f, 7f, 4f, 3f)),
        Part(1, false, 0xFFFF7043, floatArrayOf(-6f, 4f, -12f, 7f, 2f)),
        Part(2, true, 0xFF616161, floatArrayOf(1f, 0f, 6f)),
        Part(2, true, 0xFF9E9E9E, floatArrayOf(0f, -1f, 4f)),
        Part(2, true, 0xFFBDBDBD, floatArrayOf(-1f, -2f, 1.5f))
    ),
    CharacterId.LUNA to listOf(
        Part(0, false, 0xFF4A148C, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(1, true, 0xFF9E9E9E, floatArrayOf(0f, 4f, 0f, -14f, 1.2f)),
        Part(0, true, 0xFF212121, floatArrayOf(-11f, -12f, -8f, -18f, 0f, -22f, 8f, -18f, 11f, -12f, 6f, -14f, 0f, -12f, -6f, -14f)),
        Part(1, true, 0xFFB388FF, floatArrayOf(-11f, -12f, 11f, -12f, 0.6f))
    ),
    CharacterId.TIKO to listOf(
        Part(0, false, 0xFF8D6E00, floatArrayOf(-7f, 4f, -5f, -1f, 2f, -2f, 6f, 1f, 7f, 4f)),
        Part(1, false, 0xFF8D6E00, floatArrayOf(5f, 4f, 11f, 4f, 2f)),
        Part(1, true, 0xFFFFD54F, floatArrayOf(-4f, 4f, 0f, -2f, 0.8f)),
        Part(2, true, 0xFFFFB300, floatArrayOf(3f, -3f, 6f)),
        Part(2, true, 0xFFFFF8E1, floatArrayOf(3f, -3f, 4f)),
        Part(1, true, 0xFF3E2723, floatArrayOf(3f, -3f, 3f, -6f, 0.9f)),
        Part(1, true, 0xFF3E2723, floatArrayOf(3f, -3f, 5f, -2f, 0.9f))
    ),
    CharacterId.MELODI to listOf(
        Part(0, false, 0xFFEC407A, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(2, true, 0xFFFF4081, floatArrayOf(-4f, 6f, 6f)),
        Part(2, true, 0xFFFF4081, floatArrayOf(1f, 3f, 4.5f)),
        Part(1, true, 0xFF5D4037, floatArrayOf(1f, 3f, 14f, -9f, 2.2f)),
        Part(1, true, 0xFF212121, floatArrayOf(14f, -9f, 17f, -11f, 3.5f)),
        Part(2, true, 0xFF212121, floatArrayOf(-3f, 5f, 1.8f))
    ),
    CharacterId.KIRA to listOf(
        Part(0, false, 0xFF90A4AE, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(1, true, 0xFF78909C, floatArrayOf(0f, 2f, 3f, -4f, 2f)),
        Part(2, true, 0xFFCFD8DC, floatArrayOf(5f, -9f, 6f)),
        Part(2, true, 0xFFE0F7FA, floatArrayOf(5f, -9f, 4f)),
        Part(1, true, 0xFFFFFFFF, floatArrayOf(3f, -9f, 6f, -12f, 1f))
    ),
    CharacterId.INKA to listOf(
        Part(0, false, 0xFF00838F, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(1, true, 0xFF8D6E63, floatArrayOf(-6f, 8f, 9f, -12f, 2.4f)),
        Part(1, true, 0xFFBDBDBD, floatArrayOf(8f, -11f, 11f, -15f, 3.5f)),
        Part(0, true, 0xFF26C6DA, floatArrayOf(9f, -16f, 13f, -13f, 19f, -23f, 16f, -22f))
    ),
    CharacterId.BESI to listOf(
        Part(0, false, 0xFF455A64, floatArrayOf(-7f, 4f, -5f, -1f, 2f, -2f, 6f, 1f, 7f, 4f)),
        Part(1, false, 0xFF455A64, floatArrayOf(5f, 4f, 11f, 4f, 2f)),
        Part(1, true, 0xFFE53935, floatArrayOf(1f, -6f, 1f, 2f, 3f)),
        Part(1, true, 0xFFE53935, floatArrayOf(1f, 2f, 9f, 2f, 3f)),
        Part(1, true, 0xFFE53935, floatArrayOf(9f, 2f, 9f, -6f, 3f)),
        Part(1, true, 0xFFECEFF1, floatArrayOf(1f, -9f, 1f, -6f, 3f)),
        Part(1, true, 0xFFECEFF1, floatArrayOf(9f, -9f, 9f, -6f, 3f))
    ),
    CharacterId.PASIR to listOf(
        Part(0, false, 0xFFB28B50, floatArrayOf(-9f, 13f, -9f, 3f, -4f, -3f, 3f, -3f, 8f, 2f, 8f, 5f, 2f, 1f, -4f, 3f, -4f, 12f)),
        Part(2, true, 0xFFD7B377, floatArrayOf(3f, 0f, 6f)),
        Part(2, true, 0xFFD7B377, floatArrayOf(8f, -4f, 2.5f)),
        Part(2, true, 0xFFD7B377, floatArrayOf(10f, 0f, 2.5f)),
        Part(2, true, 0xFFD7B377, floatArrayOf(8f, 4f, 2.5f)),
        Part(2, true, 0xFFFFE0B2, floatArrayOf(14f, -7f, 1f)),
        Part(2, true, 0xFFFFE0B2, floatArrayOf(16f, 3f, 1f))
    ),
    CharacterId.DALANG to listOf(
        Part(0, false, 0xFF311B92, floatArrayOf(-10f, 3f, 10f, 3f, 10f, 5f, -10f, 5f)),
        Part(0, false, 0xFF311B92, floatArrayOf(-5f, 3f, -3f, -4f, 3f, -4f, 5f, 3f)),
        Part(1, true, 0xFFCE93D8, floatArrayOf(0f, 0f, 12f, -14f, 0.6f)),
        Part(1, true, 0xFFCE93D8, floatArrayOf(0f, 0f, 16f, 6f, 0.6f)),
        Part(2, true, 0xFF6A1B9A, floatArrayOf(12f, -16f, 3f)),
        Part(0, true, 0xFF6A1B9A, floatArrayOf(12f, -13f, 16f, -6f, 8f, -6f)),
        Part(2, true, 0xFF6A1B9A, floatArrayOf(16f, 8f, 3f)),
        Part(0, true, 0xFF6A1B9A, floatArrayOf(16f, 11f, 20f, 18f, 12f, 18f))
    ),
    CharacterId.CACA to listOf(
        Part(0, false, 0xFFFF7043, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(0, false, 0xFFD32F2F, floatArrayOf(-16f, 15f, -8f, 15f, -8f, 27f, -16f, 27f)),
        Part(2, false, 0xFFB3E5FC, floatArrayOf(-12f, 12f, 5f)),
        Part(2, false, 0xFFFFEB3B, floatArrayOf(-13f, 11f, 1.4f)),
        Part(2, false, 0xFFE91E63, floatArrayOf(-10f, 13f, 1.4f)),
        Part(2, false, 0xFF212121, floatArrayOf(-12f, 22f, 2f))
    ),
    CharacterId.MORVA to listOf(
        Part(0, false, 0xFF263238, floatArrayOf(-9f, 13f, -9f, 3f, -4f, -3f, 3f, -3f, 8f, 2f, 8f, 5f, 2f, 1f, -4f, 3f, -4f, 12f)),
        Part(1, true, 0xFF6D4C41, floatArrayOf(-4f, 10f, 6f, -15f, 2f)),
        Part(0, true, 0xFFCFD8DC, floatArrayOf(5f, -17f, 14f, -18f, 20f, -10f, 13f, -13f, 6f, -12f))
    ),
    CharacterId.JUSIN to listOf(
        Part(0, false, 0xFF00ACC1, floatArrayOf(-7f, 6f, -8f, 0f, -4f, 1f, -4f, -4f, 0f, -1f, 3f, -4f, 4f, 0f, 8f, 0f, 6f, 5f, 0f, 3f, -4f, 7f)),
        Part(0, true, 0xFFB2EBF2, floatArrayOf(3f, -4f, 12f, -9f, 8f, -1f)),
        Part(0, true, 0xFFE0F7FA, floatArrayOf(4f, 2f, 15f, 3f, 7f, 7f)),
        Part(0, true, 0xFF80DEEA, floatArrayOf(-1f, -10f, 3f, -17f, 5f, -9f))
    ),
    CharacterId.SERA to listOf(
        Part(0, false, 0xFFFFF176, floatArrayOf(-7f, 11f, -8f, 4f, -5f, -1f, 1f, -3f, 6f, 0f, 8f, 5f, 4f, 3f, 0f, 4f, -2f, 5f, -2f, 11f)),
        Part(1, true, 0xFFB0BEC5, floatArrayOf(0f, 0f, 2f, 7f, 0.9f)),
        Part(0, false, 0xFF8D6E63, floatArrayOf(-6f, 11f, -8f, 18f, -7f, 19f, -5f, 12f)),
        Part(1, true, 0xFF795548, floatArrayOf(-1f, 6f, 5f, 6f, 1.4f)),
        Part(0, true, 0xFFFFCA28, floatArrayOf(-1f, 7f, 5f, 7f, 6f, 15f, -2f, 15f)),
        Part(2, true, 0xFFFFFDE7, floatArrayOf(2f, 11f, 2.2f))
    ),
    CharacterId.DAMAR to listOf(
        Part(0, false, 0xFF3E2723, floatArrayOf(-7f, 7f, -6f, 0f, 0f, -2f, 6f, 0f, 7f, 4f, 1f, 2f, -4f, 4f)),
        Part(2, false, 0xAAEF5350, floatArrayOf(-15f, -2f, 4f)),
        Part(2, false, 0xFFFFCDD2, floatArrayOf(-14f, -3f, 1.2f)),
        Part(2, false, 0xAA42A5F5, floatArrayOf(15f, -5f, 4f)),
        Part(2, false, 0xFFBBDEFB, floatArrayOf(16f, -6f, 1.2f))
    ),
)

fun DrawScope.drawSpriteGear(
    id: CharacterId, left: Float, top: Float, px: Float,
    headX: Int, headY: Int, handX: Int, handY: Int,
) {
    GEAR[id]?.forEach { part ->
        val x = if (part.onHand) handX else headX
        val y = if (part.onHand) handY else headY
        fun at(dx: Float, dy: Float) = Offset(left + (x + dx) * px, top + (y + dy) * px)
        val color = Color(part.color)
        val v = part.v
        when (part.kind) {
            0 -> {
                val path = Path()
                for (i in v.indices step 2) {
                    val p = at(v[i], v[i + 1])
                    if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                path.close()
                drawPath(path, color)
            }
            1 -> drawLine(color, at(v[0], v[1]), at(v[2], v[3]), strokeWidth = v[4] * px, cap = StrokeCap.Round)
            else -> drawCircle(color, v[2] * px, at(v[0], v[1]))
        }
    }
}
