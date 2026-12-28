package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.game.CharacterId
import com.example.game.GameData
import com.example.ui.theme.GoldCoin

/**
 * Crisp anti-aliased portrait badge matching each of the 13 playable characters' exact silhouette,
 * hair, headband, weapon glint, and spirit aura color. Used across Select, Upgrade, Gacha, Collection & HUD.
 */
@Composable
fun CharacterPortraitBadge(
    characterId: CharacterId,
    borderColor: Color = GameData.getCharacter(characterId).glowColor,
    auraColor: Color = GameData.getCharacter(characterId).primaryColor,
    isSilhouette: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSilhouette) Brush.verticalGradient(listOf(Color(0xFF0A0614), Color(0xFF06030C)))
                else Brush.radialGradient(listOf(auraColor.copy(alpha = 0.55f), Color(0xFF0B051A)))
            )
            .border(2.dp, if (isSilhouette) Color.DarkGray else borderColor, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.56f
            val u = (w.coerceAtMost(h)) / 64f
            val bodyCol = if (isSilhouette) Color(0xFF080510) else Color(0xFF0E091A)
            val rimCol = if (isSilhouette) Color(0xFF201830) else borderColor

            // Background aura glow
            if (!isSilhouette) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(auraColor.copy(alpha = 0.55f), Color.Transparent), center = Offset(cx, cy), radius = w * 0.52f),
                    radius = w * 0.52f,
                    center = Offset(cx, cy)
                )
            }

            // Shoulders / scarf / collar
            val shoulderCol = when (characterId) {
                CharacterId.NARUTO -> if (isSilhouette) bodyCol else Color(0xFFFF6D00)
                CharacterId.SASUKE -> if (isSilhouette) bodyCol else Color(0xFF1E3A8A)
                CharacterId.SAKURA -> if (isSilhouette) bodyCol else Color(0xFFBE185D)
                else -> bodyCol
            }
            drawOval(shoulderCol, Offset(cx - 22f * u, cy + 8f * u), Size(44f * u, 28f * u))
            drawOval(rimCol, Offset(cx - 22f * u, cy + 8f * u), Size(44f * u, 28f * u), style = Stroke(width = 2f * u))

            // Back hair / scarf / ears for distinct silhouettes
            val headC = Offset(cx, cy - 4f * u)
            val headR = 14.5f * u

            if (characterId == CharacterId.SINTA || characterId == CharacterId.NADIA) {
                val p = Path().apply {
                    moveTo(cx - 14f * u, cy - 10f * u)
                    quadraticTo(cx - 24f * u, cy + 12f * u, cx - 18f * u, cy + 26f * u)
                    lineTo(cx + 18f * u, cy + 26f * u)
                    quadraticTo(cx + 24f * u, cy + 12f * u, cx + 14f * u, cy - 10f * u)
                    close()
                }
                drawPath(p, if (isSilhouette) bodyCol else if (characterId == CharacterId.NADIA) Color(0xFFCCF0FF) else bodyCol)
                drawPath(p, rimCol, style = Stroke(width = 1.8f * u))
            }

            // Head circle
            drawCircle(rimCol, radius = headR + 2.2f * u, center = headC)
            drawCircle(bodyCol, radius = headR, center = headC)

            // Distinct hair / headgear per character!
            if (!isSilhouette) {
                when (characterId) {
                    CharacterId.EZA, CharacterId.GILANG -> {
                        val sp = Path().apply {
                            moveTo(cx - 13f * u, headC.y - 6f * u)
                            lineTo(cx - 16f * u, headC.y - 23f * u)
                            lineTo(cx - 4f * u, headC.y - 13f * u)
                            lineTo(cx + 2f * u, headC.y - 26f * u)
                            lineTo(cx + 8f * u, headC.y - 13f * u)
                            lineTo(cx + 17f * u, headC.y - 21f * u)
                            lineTo(cx + 13f * u, headC.y - 5f * u)
                            close()
                        }
                        drawPath(sp, bodyCol)
                        drawPath(sp, rimCol, style = Stroke(width = 2f * u, join = StrokeJoin.Round))
                    }
                    CharacterId.RAKA -> {
                        val mk = Path().apply {
                            moveTo(cx - 5f * u, headC.y - headR)
                            lineTo(cx, headC.y - headR - 14f * u)
                            lineTo(cx + 9f * u, headC.y - headR - 10f * u)
                            lineTo(cx + 11f * u, headC.y - headR + 2f * u)
                            close()
                        }
                        drawPath(mk, Color(0xFFFF4500))
                        drawPath(mk, GoldCoin, style = Stroke(width = 1.4f * u))
                    }
                    CharacterId.BIMO -> {
                        drawArc(Color(0xFF2DC653), 180f, 180f, true, Offset(cx - headR * 1.05f, headC.y - headR * 1.15f), Size(headR * 2.1f, headR * 1.4f))
                        drawLine(rimCol, Offset(cx - 6f * u, headC.y - 5f * u), Offset(cx - 22f * u, headC.y - 3f * u), strokeWidth = 4f * u, cap = StrokeCap.Round)
                    }
                    CharacterId.DEWI -> {
                        drawArc(GoldCoin, 180f, 180f, false, Offset(cx - headR * 1.05f, headC.y - headR * 1.1f), Size(headR * 2.1f, headR * 1.6f), style = Stroke(width = 3.5f * u))
                        drawCircle(GoldCoin, radius = 5f * u, center = Offset(cx - 13f * u, headC.y + 1f * u))
                        drawCircle(GoldCoin, radius = 5f * u, center = Offset(cx + 13f * u, headC.y + 1f * u))
                    }
                    CharacterId.TANIA -> {
                        // Ninja scarf wrap & snake hood flare
                        drawRoundRect(Color(0xFF22C55E), Offset(cx - 16f * u, headC.y + 8f * u), Size(32f * u, 9f * u))
                        drawPath(Path().apply { moveTo(cx - 14f * u, headC.y - 8f * u); lineTo(cx, headC.y - 24f * u); lineTo(cx + 14f * u, headC.y - 8f * u); close() }, bodyCol)
                        drawPath(Path().apply { moveTo(cx - 14f * u, headC.y - 8f * u); lineTo(cx, headC.y - 24f * u); lineTo(cx + 14f * u, headC.y - 8f * u); close() }, Color(0xFFA855F7), style = Stroke(width = 2f * u))
                    }
                    CharacterId.FAJAR -> {
                        // Radiant golden headband + spiky crown hair
                        drawLine(GoldCoin, Offset(cx - 14f * u, headC.y - 6f * u), Offset(cx + 14f * u, headC.y - 6f * u), strokeWidth = 4f * u)
                        drawPath(Path().apply { moveTo(cx - 10f * u, headC.y - 10f * u); lineTo(cx, headC.y - 25f * u); lineTo(cx + 10f * u, headC.y - 10f * u); close() }, GoldCoin)
                    }
                    CharacterId.KIAN -> {
                        // Heavy boulder shoulder plates
                        drawCircle(Color(0xFF78350F), radius = 8f * u, center = Offset(cx - 19f * u, cy + 12f * u))
                        drawCircle(Color(0xFF78350F), radius = 8f * u, center = Offset(cx + 19f * u, cy + 12f * u))
                        drawCircle(auraColor, radius = 8f * u, center = Offset(cx - 19f * u, cy + 12f * u), style = Stroke(width = 1.6f * u))
                        drawCircle(auraColor, radius = 8f * u, center = Offset(cx + 19f * u, cy + 12f * u), style = Stroke(width = 1.6f * u))
                    }
                    CharacterId.NARUTO -> {
                        // Spiky yellow hair + metal ninja headband!
                        val yh = Path().apply {
                            moveTo(cx - 14f * u, headC.y - 6f * u)
                            lineTo(cx - 18f * u, headC.y - 20f * u)
                            lineTo(cx - 7f * u, headC.y - 14f * u)
                            lineTo(cx, headC.y - 26f * u)
                            lineTo(cx + 7f * u, headC.y - 14f * u)
                            lineTo(cx + 18f * u, headC.y - 20f * u)
                            lineTo(cx + 14f * u, headC.y - 6f * u)
                            close()
                        }
                        drawPath(yh, Color(0xFFFFD600))
                        drawPath(yh, Color(0xFFFF8C00), style = Stroke(width = 1.6f * u))
                        drawRect(Color(0xFF1E3A8A), Offset(cx - 14f * u, headC.y - 9f * u), Size(28f * u, 6f * u))
                        drawRect(Color(0xFFE2E8F0), Offset(cx - 8f * u, headC.y - 8.5f * u), Size(16f * u, 5f * u))
                        // Whisker lines
                        drawLine(Color(0xFF9A3412), Offset(cx - 10f * u, headC.y + 3f * u), Offset(cx - 4f * u, headC.y + 4f * u), strokeWidth = 1.3f * u)
                        drawLine(Color(0xFF9A3412), Offset(cx + 10f * u, headC.y + 3f * u), Offset(cx + 4f * u, headC.y + 4f * u), strokeWidth = 1.3f * u)
                    }
                    CharacterId.SASUKE -> {
                        // Spiky dark blue-black hair sweeping forward + katana glint!
                        val bh = Path().apply {
                            moveTo(cx - 16f * u, headC.y + 2f * u)
                            lineTo(cx - 21f * u, headC.y - 15f * u)
                            lineTo(cx - 8f * u, headC.y - 12f * u)
                            lineTo(cx, headC.y - 25f * u)
                            lineTo(cx + 10f * u, headC.y - 13f * u)
                            lineTo(cx + 21f * u, headC.y - 16f * u)
                            lineTo(cx + 15f * u, headC.y + 2f * u)
                            close()
                        }
                        drawPath(bh, Color(0xFF0F172A))
                        drawPath(bh, Color(0xFFA855F7), style = Stroke(width = 1.4f * u))
                        // Katana slash across corner
                        drawLine(Color(0xFFDDD6FE), Offset(cx + 12f * u, cy + 20f * u), Offset(cx + 26f * u, cy - 16f * u), strokeWidth = 3f * u, cap = StrokeCap.Round)
                    }
                    CharacterId.SAKURA -> {
                        // Pink hair + forehead diamond seal + red gloves!
                        val ph = Path().apply {
                            moveTo(cx - 16f * u, headC.y + 10f * u)
                            quadraticTo(cx - 18f * u, headC.y - 22f * u, cx, headC.y - 20f * u)
                            quadraticTo(cx + 18f * u, headC.y - 22f * u, cx + 16f * u, headC.y + 10f * u)
                            lineTo(cx + 11f * u, headC.y - 6f * u)
                            lineTo(cx - 11f * u, headC.y - 6f * u)
                            close()
                        }
                        drawPath(ph, Color(0xFFFF6BB5))
                        // Forehead diamond seal
                        val seal = Path().apply {
                            moveTo(cx, headC.y - 10f * u)
                            lineTo(cx + 3f * u, headC.y - 6f * u)
                            lineTo(cx, headC.y - 2f * u)
                            lineTo(cx - 3f * u, headC.y - 6f * u)
                            close()
                        }
                        drawPath(seal, Color(0xFF9333EA))
                        // Red glove peeking bottom right
                        drawCircle(Color(0xFFDC2626), radius = 6.5f * u, center = Offset(cx + 17f * u, cy + 16f * u))
                    }
                    CharacterId.BAYANGAN_EZA -> {
                        val sp = Path().apply {
                            moveTo(cx - 14f * u, headC.y - 6f * u)
                            lineTo(cx - 18f * u, headC.y - 25f * u)
                            lineTo(cx - 4f * u, headC.y - 14f * u)
                            lineTo(cx + 2f * u, headC.y - 27f * u)
                            lineTo(cx + 9f * u, headC.y - 14f * u)
                            lineTo(cx + 18f * u, headC.y - 22f * u)
                            lineTo(cx + 14f * u, headC.y - 5f * u)
                            close()
                        }
                        drawPath(sp, Color(0xFF05020A))
                        drawPath(sp, Color(0xFFC084FC), style = Stroke(width = 2f * u))
                    }
                    CharacterId.KEPALA_SEKOLAH_IBLIS -> {
                        drawLine(Color(0xFFFF4D6D), Offset(cx - 10f * u, headC.y - 10f * u), Offset(cx - 22f * u, headC.y - 26f * u), strokeWidth = 4f * u, cap = StrokeCap.Round)
                        drawLine(Color(0xFFFF4D6D), Offset(cx + 10f * u, headC.y - 10f * u), Offset(cx + 22f * u, headC.y - 26f * u), strokeWidth = 4f * u, cap = StrokeCap.Round)
                    }
                    else -> Unit
                }

                // Glowing eyes
                val eyeCol = when (characterId) {
                    CharacterId.SASUKE -> Color(0xFFFF2E63)
                    CharacterId.NARUTO -> Color(0xFF38BDF8)
                    CharacterId.SAKURA -> Color(0xFF4ADE80)
                    else -> borderColor
                }
                drawCircle(eyeCol, radius = 2.6f * u, center = Offset(cx - 5f * u, headC.y + 1f * u))
                drawCircle(eyeCol, radius = 2.6f * u, center = Offset(cx + 5f * u, headC.y + 1f * u))
            }
        }
    }
}
