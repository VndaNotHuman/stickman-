package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.CharacterId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Canvas skill icons strictly following icon.txt for all 32 playable heroes (4 unique icons each = 128 icons).
 * slot: 1 = Skill 1, 2 = Skill 2, 3 = Skill 3, 4 = Ulti.
 * Zero emojis, zero external images, zero "S1/S2/S3" text.
 */
fun skillIconColor(charId: CharacterId, slot: Int): Color = when (charId) {
    CharacterId.EZA -> when (slot) { 1 -> Color(0xFFB366FF); 2 -> Color(0xFF00C8FF); 3 -> Color(0xFF6D28D9); else -> Color(0xFFE9D5FF) }
    CharacterId.RAKA -> when (slot) { 1 -> Color(0xFFFF8C00); 2 -> Color(0xFFEF4444); 3 -> Color(0xFFCC4400); else -> Color(0xFFFFD60A) }
    CharacterId.SINTA -> when (slot) { 1 -> Color(0xFF7DD3FC); 2 -> Color(0xFF0284C7); 3 -> Color(0xFF14B8A6); else -> Color(0xFF2563EB) }
    CharacterId.BIMO -> when (slot) { 1 -> Color(0xFF92400E); 2 -> Color(0xFF5C2D0C); 3 -> Color(0xFF78716C); else -> Color(0xFFD97706) }
    CharacterId.DEWI -> when (slot) { 1 -> Color(0xFF86EFAC); 2 -> Color(0xFFF472B6); 3 -> Color(0xFF15803D); else -> Color(0xFFA3E635) }
    CharacterId.TANIA -> when (slot) { 1 -> Color(0xFFDBEAFE); 2 -> Color(0xFF7DD3FC); 3 -> Color(0xFFBFDBFE); else -> Color(0xFFBAE6FD) }
    CharacterId.GILANG -> when (slot) { 1 -> Color(0xFF6EE7B7); 2 -> Color(0xFFDCFCE7); 3 -> Color(0xFF6B8E78); else -> Color(0xFF22C55E) }
    CharacterId.NADIA -> when (slot) { 1 -> Color(0xFFFACC15); 2 -> Color(0xFFE2E8F0); 3 -> Color(0xFFC084FC); else -> Color(0xFFFB923C) }
    CharacterId.FAJAR -> when (slot) { 1 -> Color(0xFFFDBA74); 2 -> Color(0xFFFEF08A); 3 -> Color(0xFFF9A8D4); else -> Color(0xFFFFFBEB) }
    CharacterId.KIAN -> when (slot) { 1 -> Color(0xFF6B7280); 2 -> Color(0xFF3B0764); 3 -> Color(0xFF991B1B); else -> Color(0xFF7E22CE) }
    CharacterId.NARUTO -> when (slot) { 1 -> Color(0xFF3B82F6); 2 -> Color(0xFFF97316); 3 -> Color(0xFFC2410C); else -> Color(0xFF60A5FA) }
    CharacterId.SASUKE -> when (slot) { 1 -> Color(0xFFEA580C); 2 -> Color(0xFF93C5FD); 3 -> Color(0xFFDC2626); else -> Color(0xFF581C87) }
    CharacterId.SAKURA -> when (slot) { 1 -> Color(0xFFBE185D); 2 -> Color(0xFFF9A8D4); 3 -> Color(0xFFC084FC); else -> Color(0xFFE0F2FE) }
    CharacterId.LUNA -> when (slot) { 1 -> Color(0xFFE2E8F0); 2 -> Color(0xFFA78BFA); 3 -> Color(0xFF1D4ED8); else -> Color(0xFFCBD5E1) }
    CharacterId.TIKO -> when (slot) { 1 -> Color(0xFF94A3B8); 2 -> Color(0xFFF97316); 3 -> Color(0xFFEAB308); else -> Color(0xFFDC2626) }
    CharacterId.MELODI -> when (slot) { 1 -> Color(0xFFFF66B2); 2 -> Color(0xFFC084FC); 3 -> Color(0xFFFBBF24); else -> Color(0xFFF9A8D4) }
    CharacterId.KIRA -> when (slot) { 1 -> Color(0xFFA855F7); 2 -> Color(0xFF6366F1); 3 -> Color(0xFFE0E7FF); else -> Color(0xFF8B5CF6) }
    CharacterId.INKA -> when (slot) { 1 -> Color(0xFF1F2937); 2 -> Color(0xFF78350F); 3 -> Color(0xFFD6C7A9); else -> Color(0xFF1E3A8A) }
    CharacterId.BESI -> when (slot) { 1 -> Color(0xFFCBD5E1); 2 -> Color(0xFF475569); 3 -> Color(0xFF78350F); else -> Color(0xFFF1F5F9) }
    CharacterId.PASIR -> when (slot) { 1 -> Color(0xFFEAB308); 2 -> Color(0xFFD4A373); 3 -> Color(0xFFEA580C); else -> Color(0xFFCA8A04) }
    CharacterId.DALANG -> when (slot) { 1 -> Color(0xFFB45309); 2 -> Color(0xFFF8FAFC); 3 -> Color(0xFF15803D); else -> Color(0xFFDC2626) }
    CharacterId.CACA -> when (slot) { 1 -> Color(0xFFF472B6); 2 -> Color(0xFF7DD3FC); 3 -> Color(0xFFEC4899); else -> Color(0xFFFACC15) }
    CharacterId.MORVA -> when (slot) { 1 -> Color(0xFF7E22CE); 2 -> Color(0xFF22C55E); 3 -> Color(0xFFDCFCE7); else -> Color(0xFF6B21A8) }
    CharacterId.JUSIN -> when (slot) { 1 -> Color(0xFF1E3A8A); 2 -> Color(0xFFD97706); 3 -> Color(0xFF991B1B); else -> Color(0xFFFEF08A) }
    CharacterId.SERA -> when (slot) { 1 -> Color(0xFFF8FAFC); 2 -> Color(0xFFFDE68A); 3 -> Color(0xFFFEF3C7); else -> Color(0xFFFFFFFF) }
    CharacterId.DAMAR -> when (slot) { 1 -> Color(0xFFFB923C); 2 -> Color(0xFFEF4444); 3 -> Color(0xFFA3E635); else -> Color(0xFFFF6D00) }
    CharacterId.OBITO -> when (slot) { 1 -> Color(0xFFEA580C); 2 -> Color(0xFFF97316); 3 -> Color(0xFFDC2626); else -> Color(0xFF64748B) }
    CharacterId.MADARA -> when (slot) { 1 -> Color(0xFF9A3412); 2 -> Color(0xFF991B1B); 3 -> Color(0xFF9333EA); else -> Color(0xFFB45309) }
    CharacterId.KAKASHI -> when (slot) { 1 -> Color(0xFFD4A373); 2 -> Color(0xFFBAE6FD); 3 -> Color(0xFFDC2626); else -> Color(0xFF38BDF8) }
    CharacterId.HASHIRAMA -> when (slot) { 1 -> Color(0xFF22C55E); 2 -> Color(0xFF92400E); 3 -> Color(0xFFF472B6); else -> Color(0xFFD97706) }
    CharacterId.BAYANGAN_EZA -> when (slot) { 1 -> Color(0xFF6B21A8); 2 -> Color(0xFF64748B); 3 -> Color(0xFFE2E8F0); else -> Color(0xFFEF4444) }
    CharacterId.KEPALA_SEKOLAH_IBLIS -> when (slot) { 1 -> Color(0xFFDC2626); 2 -> Color(0xFF7E22CE); 3 -> Color(0xFFFACC15); else -> Color(0xFFEF4444) }
    else -> when (slot) { 1 -> Color(0xFFA78BFA); 2 -> Color(0xFF38BDF8); 3 -> Color(0xFFF59E0B); else -> Color(0xFFFF4D6D) }
}

private fun Color.dimIf(dim: Boolean): Color {
    if (!dim) return this
    val luma = 0.299f * red + 0.587f * green + 0.114f * blue
    val g = (luma * 0.72f + 0.12f).coerceIn(0f, 1f)
    return Color(g, g, g, alpha * 0.78f)
}

@Composable
fun SkillIconCanvas(
    characterId: CharacterId,
    slot: Int,
    onCooldown: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = s * 0.42f
        val d: (Color) -> Color = { col -> col.dimIf(onCooldown) }
        drawHeroSkillSymbol(characterId, slot, c, r, d)
    }
}

private fun DrawScope.drawHeroSkillSymbol(
    id: CharacterId,
    slot: Int,
    c: Offset,
    r: Float,
    d: (Color) -> Color
) {
    when (id) {
        // 1. Eza
        CharacterId.EZA -> when (slot) {
            1 -> drawLightning(c, r, d(Color(0xFFC084FC)), d(Color(0xFFF5D0FE)))
            2 -> drawTiltedSword(c, r, d(Color(0xFF00C8FF)), d(Color(0xFFE0F7FF)))
            3 -> drawBrokenRuneCircle(c, r, d(Color(0xFF6D28D9)), d(Color(0xFFA78BFA)))
            else -> drawCoiledDragon(c, r, d(Color(0xFFE9D5FF)), d(Color(0xFFC084FC)))
        }
        // 2. Raka
        CharacterId.RAKA -> when (slot) {
            1 -> drawFireball(c, r * 0.85f, d(Color(0xFFFF8C00)), d(Color(0xFFFFEA00)))
            2 -> drawFirePillar(c, r, d(Color(0xFFEF4444)), d(Color(0xFFFDE047)))
            3 -> drawThreeClaws(c, r, d(Color(0xFFCC4400)), d(Color(0xFFFB923C)))
            else -> drawPhoenix(c, r, d(Color(0xFFFFD60A)), d(Color(0xFFFF6D00)))
        }
        // 3. Sinta
        CharacterId.SINTA -> when (slot) {
            1 -> drawDrop(c, r * 0.9f, d(Color(0xFF7DD3FC)), d(Color(0xFFE0F2FE)))
            2 -> drawWave(c, r, d(Color(0xFF0284C7)), d(Color(0xFFBAE6FD)))
            3 -> drawSpiral(c, r, d(Color(0xFF14B8A6)), d(Color(0xFF99F6E4)))
            else -> drawCoiledDragon(c, r, d(Color(0xFF2563EB)), d(Color(0xFF93C5FD)))
        }
        // 4. Bimo
        CharacterId.BIMO -> when (slot) {
            1 -> drawFist(c, r, d(Color(0xFF92400E)), d(Color(0xFFD97706)))
            2 -> drawCrackedWall(c, r, d(Color(0xFF5C2D0C)), d(Color(0xFFA16207)))
            3 -> drawMountain(c, r, d(Color(0xFF78716C)), d(Color(0xFFA8A29E)))
            else -> drawGolemHead(c, r, d(Color(0xFFD97706)), d(Color(0xFF78350F)))
        }
        // 5. Dewi
        CharacterId.DEWI -> when (slot) {
            1 -> drawLeaf(c, r, d(Color(0xFF86EFAC)), d(Color(0xFF16A34A)))
            2 -> drawFlower(c, r, 6, d(Color(0xFFF472B6)), d(Color(0xFFFEF08A)))
            3 -> drawRoots(c, r, d(Color(0xFF15803D)), d(Color(0xFF4ADE80)))
            else -> drawSpiritTree(c, r, d(Color(0xFF22C55E)), d(Color(0xFFFACC15)))
        }
        // 6. Tania (strictly icon.txt!)
        CharacterId.TANIA -> when (slot) {
            1 -> drawSnowflake(c, r, d(Color(0xFFDBEAFE)))
            2 -> drawThreeNeedles(c, r, d(Color(0xFF7DD3FC)), d(Color(0xFFE0F2FE)))
            3 -> drawCrown(c, r, d(Color(0xFFCBD5E1)), d(Color(0xFF60A5FA)))
            else -> drawWolfHead(c, r, d(Color(0xFFBAE6FD)), d(Color(0xFFFFFFFF)))
        }
        // 7. Gilang
        CharacterId.GILANG -> when (slot) {
            1 -> drawSpiral(c, r, d(Color(0xFF6EE7B7)), d(Color(0xFFD1FAE5)))
            2 -> drawTwinWings(c, r, d(Color(0xFFDCFCE7)), d(Color(0xFF6EE7B7)))
            3 -> drawTornado(c, r, d(Color(0xFF6B8E78)), d(Color(0xFFBBF7D0)))
            else -> drawEagle(c, r, d(Color(0xFF22C55E)), d(Color(0xFFBBF7D0)))
        }
        // 8. Nadia (strictly icon.txt!)
        CharacterId.NADIA -> when (slot) {
            1 -> drawStar(c, r * 0.85f, d(Color(0xFFFACC15)))
            2 -> drawCrescent(c, r, d(Color(0xFFE2E8F0)))
            3 -> drawConstellation(c, r, d(Color(0xFFC084FC)))
            else -> drawMeteor(c, r, d(Color(0xFFFB923C)), d(Color(0xFFA855F7)))
        }
        // 9. Fajar
        CharacterId.FAJAR -> when (slot) {
            1 -> drawHalfSun(c, r, d(Color(0xFFFDBA74)), d(Color(0xFFFED7AA)))
            2 -> drawLightBeam(c, r, d(Color(0xFFFEF08A)), d(Color(0xFFFFFFFF)))
            3 -> drawRuneRing(c, r, d(Color(0xFFF9A8D4)), d(Color(0xFFFDE047)))
            else -> drawFullSun(c, r, d(Color(0xFFFFFFFF)), d(Color(0xFFFACC15)))
        }
        // 10. Kian
        CharacterId.KIAN -> when (slot) {
            1 -> drawDagger(c, r, d(Color(0xFF6B7280)), d(Color(0xFFD1D5DB)))
            2 -> drawSwirlSmoke(c, r, d(Color(0xFF1E1B4B)), d(Color(0xFF7E22CE)))
            3 -> drawSingleEye(c, r, d(Color(0xFF991B1B)), d(Color(0xFFFF4D6D)), vertical = false)
            else -> drawTwinWings(c, r, d(Color(0xFF111827)), d(Color(0xFFA855F7)))
        }
        // 11. Naruto
        CharacterId.NARUTO -> when (slot) {
            1 -> drawSpiral(c, r, d(Color(0xFF3B82F6)), d(Color(0xFFBAE6FD)))
            2 -> drawThreeStickmen(c, r, d(Color(0xFFF97316)))
            3 -> drawToadHead(c, r, d(Color(0xFFC2410C)), d(Color(0xFFFDE68A)))
            else -> drawShuriken(c, r, d(Color(0xFF38BDF8)), d(Color(0xFFFFFFFF)))
        }
        // 12. Sasuke
        CharacterId.SASUKE -> when (slot) {
            1 -> drawFireball(c, r, d(Color(0xFFEA580C)), d(Color(0xFFEF4444)))
            2 -> drawHandLightning(c, r, d(Color(0xFF93C5FD)), d(Color(0xFFFFFFFF)))
            3 -> drawSharingan(c, r, d(Color(0xFFDC2626)), d(Color(0xFF111827)))
            else -> drawSusanooBow(c, r, d(Color(0xFF6B21A8)), d(Color(0xFFC084FC)))
        }
        // 13. Sakura
        CharacterId.SAKURA -> when (slot) {
            1 -> drawCrackedFist(c, r, d(Color(0xFFBE185D)), d(Color(0xFFF9A8D4)))
            2 -> drawFlower(c, r, 5, d(Color(0xFFF9A8D4)), d(Color(0xFFFCE7F3)))
            3 -> drawDiamond(c, r * 0.8f, d(Color(0xFFC084FC)), d(Color(0xFFF472B6)))
            else -> drawSlug(c, r, d(Color(0xFFE0F2FE)), d(Color(0xFF38BDF8)))
        }
        // 14. Luna
        CharacterId.LUNA -> when (slot) {
            1 -> drawFullMoon(c, r, d(Color(0xFFE2E8F0)), d(Color(0xFF94A3B8)))
            2 -> drawTwinCrescents(c, r, d(Color(0xFFA78BFA)), d(Color(0xFFE2E8F0)))
            3 -> drawButterfly(c, r, d(Color(0xFF1D4ED8)), d(Color(0xFF93C5FD)))
            else -> drawEclipse(c, r, d(Color(0xFF09090B)), d(Color(0xFFE2E8F0)))
        }
        // 15. Tiko
        CharacterId.TIKO -> when (slot) {
            1 -> drawGear(c, r, d(Color(0xFF94A3B8)), d(Color(0xFF334155)))
            2 -> drawBomb(c, r, d(Color(0xFF111827)), d(Color(0xFFF97316)))
            3 -> drawWrench(c, r, d(Color(0xFFEAB308)))
            else -> drawCrystalCannon(c, r, d(Color(0xFFDC2626)), d(Color(0xFFFCA5A5)))
        }
        // 16. Melodi
        CharacterId.MELODI -> when (slot) {
            1 -> drawMusicNote(c, r, d(Color(0xFFFF66B2)))
            2 -> drawSoundWaves(c, r, d(Color(0xFFC084FC)))
            3 -> drawHarp(c, r, d(Color(0xFFFBBF24)), d(Color(0xFFFEF08A)))
            else -> drawRainbowNotesRing(c, r, d)
        }
        // 17. Kira
        CharacterId.KIRA -> when (slot) {
            1 -> drawCrystal(c, r, d(Color(0xFFA855F7)), d(Color(0xFFE9D5FF)))
            2 -> drawThreeShards(c, r, d(Color(0xFF6366F1)), d(Color(0xFFC7D2FE)))
            3 -> drawPrism(c, r, d(Color(0xFFFFFFFF)), d(Color(0xFF7DD3FC)))
            else -> drawCrown(c, r, d(Color(0xFF8B5CF6)), d(Color(0xFFDDD6FE)))
        }
        // 18. Inka
        CharacterId.INKA -> when (slot) {
            1 -> drawDrop(c, r * 0.9f, d(Color(0xFF0F172A)), d(Color(0xFF64748B)))
            2 -> drawBrush(c, r, d(Color(0xFF78350F)), d(Color(0xFF0F172A)))
            3 -> drawScroll(c, r, d(Color(0xFFD6C7A9)), d(Color(0xFF78350F)))
            else -> drawCoiledDragon(c, r, d(Color(0xFF1E3A8A)), d(Color(0xFF09090B)))
        }
        // 19. Besi
        CharacterId.BESI -> when (slot) {
            1 -> drawShield(c, r, d(Color(0xFFCBD5E1)), d(Color(0xFF475569)))
            2 -> drawChainLoop(c, r, d(Color(0xFF64748B)), d(Color(0xFFCBD5E1)))
            3 -> drawHammer(c, r, d(Color(0xFF78350F)), d(Color(0xFF94A3B8)))
            else -> drawArmorBust(c, r, d(Color(0xFFE2E8F0)), d(Color(0xFF64748B)))
        }
        // 20. Pasir
        CharacterId.PASIR -> when (slot) {
            1 -> drawHourglass(c, r, d(Color(0xFFEAB308)), d(Color(0xFFFEF08A)))
            2 -> drawSpiral(c, r, d(Color(0xFFD4A373)), d(Color(0xFFFDE68A)))
            3 -> drawOpenHand(c, r, d(Color(0xFFEA580C)), d(Color(0xFFFDBA74)))
            else -> drawTornado(c, r, d(Color(0xFFCA8A04)), d(Color(0xFFFDE047)))
        }
        // 21. Dalang
        CharacterId.DALANG -> when (slot) {
            1 -> drawWayang(c, r, d(Color(0xFFB45309)), d(Color(0xFFFACC15)))
            2 -> drawPuppetStrings(c, r, d(Color(0xFFF8FAFC)))
            3 -> drawGunungan(c, r, d(Color(0xFF15803D)), d(Color(0xFFFACC15)))
            else -> drawTwinWayang(c, r, d(Color(0xFFDC2626)), d(Color(0xFFFACC15)))
        }
        // 22. Caca
        CharacterId.CACA -> when (slot) {
            1 -> drawCandySwirl(c, r, d(Color(0xFFF472B6)), d(Color(0xFFFFFFFF)))
            2 -> drawThreeBubbles(c, r, d(Color(0xFF7DD3FC)), d(Color(0xFFFDA4AF)))
            3 -> drawLayerCake(c, r, d(Color(0xFF78350F)), d(Color(0xFFF9A8D4)))
            else -> drawCandyRain(c, r, d)
        }
        // 23. Morva (strictly icon.txt!)
        CharacterId.MORVA -> when (slot) {
            1 -> drawMushroom(c, r, d(Color(0xFF7E22CE)), d(Color(0xFF4ADE80)))
            2 -> drawSwirlSmoke(c, r, d(Color(0xFF16A34A)), d(Color(0xFF86EFAC)))
            3 -> drawSkull(c, r, d(Color(0xFFDCFCE7)), d(Color(0xFF14532D)))
            else -> drawFlower(c, r, 5, d(Color(0xFF6B21A8)), d(Color(0xFF4ADE80)))
        }
        // 24. Jusin
        CharacterId.JUSIN -> when (slot) {
            1 -> drawSquareRune(c, r, d(Color(0xFF1E3A8A)), d(Color(0xFF60A5FA)))
            2 -> drawChainLoop(c, r, d(Color(0xFFD97706)), d(Color(0xFFFEF08A)))
            3 -> drawSealGate(c, r, d(Color(0xFF991B1B)), d(Color(0xFFFCA5A5)))
            else -> drawLayeredSealCircle(c, r, d(Color(0xFFFFFFFF)), d(Color(0xFFFACC15)))
        }
        // 25. Sera
        CharacterId.SERA -> when (slot) {
            1 -> drawFeather(c, r, d(Color(0xFFF8FAFC)), d(Color(0xFFCBD5E1)))
            2 -> drawHalo(c, r, d(Color(0xFFFDE68A)))
            3 -> drawTwinWings(c, r, d(Color(0xFFFFFFFF)), d(Color(0xFFFDE68A)))
            else -> drawWingedSword(c, r, d(Color(0xFFFFFFFF)), d(Color(0xFFFEF08A)))
        }
        // 26. Damar
        CharacterId.DAMAR -> when (slot) {
            1 -> drawLantern(c, r, d(Color(0xFFFB923C)), d(Color(0xFFFDE047)))
            2 -> drawTorch(c, r, d(Color(0xFFEF4444)), d(Color(0xFFFDE047)))
            3 -> drawThreeFireflies(c, r, d(Color(0xFFFACC15)), d(Color(0xFF4ADE80)))
            else -> drawEyedFireball(c, r, d(Color(0xFFFF6D00)), d(Color(0xFFFDE047)))
        }
        // 27. Obito
        CharacterId.OBITO -> when (slot) {
            1 -> drawSpiral(c, r, d(Color(0xFFEA580C)), d(Color(0xFF111827)))
            2 -> drawSpiralMask(c, r, d(Color(0xFFF97316)), d(Color(0xFF111827)))
            3 -> drawMangekyou(c, r, d(Color(0xFFDC2626)), d(Color(0xFF7E22CE)))
            else -> drawShuriken(c, r, d(Color(0xFF64748B)), d(Color(0xFF111827)))
        }
        // 28. Madara
        CharacterId.MADARA -> when (slot) {
            1 -> drawGunbaiFan(c, r, d(Color(0xFF9A3412)), d(Color(0xFFEF4444)))
            2 -> drawFirePillar(c, r, d(Color(0xFF991B1B)), d(Color(0xFFEF4444)))
            3 -> drawRinnegan(c, r, d(Color(0xFF9333EA)), d(Color(0xFF64748B)))
            else -> drawMeteor(c, r, d(Color(0xFFB45309)), d(Color(0xFFFF6D00)))
        }
        // 29. Kakashi
        CharacterId.KAKASHI -> when (slot) {
            1 -> drawWolfHead(c, r, d(Color(0xFFD4A373)), d(Color(0xFF78350F)))
            2 -> drawHandLightning(c, r, d(Color(0xFFBAE6FD)), d(Color(0xFFE2E8F0)))
            3 -> drawClosedSharingan(c, r, d(Color(0xFFDC2626)), d(Color(0xFF94A3B8)))
            else -> drawSusanooShuriken(c, r, d(Color(0xFF38BDF8)), d(Color(0xFFE0F2FE)))
        }
        // 30. Hashirama
        CharacterId.HASHIRAMA -> when (slot) {
            1 -> drawSprout(c, r, d(Color(0xFF22C55E)), d(Color(0xFF92400E)))
            2 -> drawOpenHand(c, r, d(Color(0xFF92400E)), d(Color(0xFFB45309)))
            3 -> drawFlower(c, r, 6, d(Color(0xFFF472B6)), d(Color(0xFF4ADE80)))
            else -> drawBuddhaSilhouette(c, r, d(Color(0xFFD97706)), d(Color(0xFFFDE047)))
        }
        // 31. Secret: Bayangan Eza
        CharacterId.BAYANGAN_EZA -> when (slot) {
            1 -> drawLightning(c, r, d(Color(0xFF1E1B4B)), d(Color(0xFFA855F7)))
            2 -> drawTiltedSword(c, r, d(Color(0xFF64748B)), d(Color(0xFFA855F7)), cracked = true)
            3 -> drawSmilingMask(c, r, d(Color(0xFFFFFFFF)), d(Color(0xFF0F172A)))
            else -> drawCoiledDragon(c, r, d(Color(0xFF111827)), d(Color(0xFFEF4444)))
        }
        // 32. Secret: Kepala Sekolah Iblis
        CharacterId.KEPALA_SEKOLAH_IBLIS -> when (slot) {
            1 -> drawDemonHorns(c, r, d(Color(0xFFDC2626)), d(Color(0xFF111827)))
            2 -> drawOpenBook(c, r, d(Color(0xFF6B21A8)), d(Color(0xFFFACC15)))
            3 -> drawSingleEye(c, r, d(Color(0xFFFACC15)), d(Color(0xFFDC2626)), vertical = true)
            else -> drawSealGate(c, r, d(Color(0xFFEF4444)), d(Color(0xFF111827)))
        }
        else -> drawRuneRing(c, r, d(Color(0xFFA78BFA)), d(Color(0xFFE9D5FF)))
    }
}

// === Reusable Crisp Primitive Symbols ===

private fun DrawScope.drawLightning(c: Offset, r: Float, outer: Color, core: Color) {
    val p = Path().apply {
        moveTo(c.x + r * 0.25f, c.y - r)
        lineTo(c.x - r * 0.45f, c.y + r * 0.05f)
        lineTo(c.x + r * 0.08f, c.y + r * 0.05f)
        lineTo(c.x - r * 0.28f, c.y + r)
        lineTo(c.x + r * 0.48f, c.y - r * 0.08f)
        lineTo(c.x - r * 0.04f, c.y - r * 0.08f)
        close()
    }
    drawPath(p, outer)
    drawPath(p, core, style = Stroke(width = r * 0.14f, join = StrokeJoin.Round))
}

private fun DrawScope.drawTiltedSword(c: Offset, r: Float, blade: Color, edge: Color, cracked: Boolean = false) {
    rotate(40f, pivot = c) {
        val b = Path().apply {
            moveTo(c.x, c.y - r * 1.05f)
            lineTo(c.x + r * 0.18f, c.y + r * 0.28f)
            lineTo(c.x - r * 0.18f, c.y + r * 0.28f)
            close()
        }
        drawPath(b, blade)
        drawLine(edge, Offset(c.x, c.y - r * 0.9f), Offset(c.x, c.y + r * 0.25f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
        drawLine(edge, Offset(c.x - r * 0.42f, c.y + r * 0.30f), Offset(c.x + r * 0.42f, c.y + r * 0.30f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
        drawLine(blade, Offset(c.x, c.y + r * 0.32f), Offset(c.x, c.y + r * 0.85f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
        if (cracked) {
            drawLine(Color.Black, Offset(c.x - r * 0.14f, c.y - r * 0.3f), Offset(c.x + r * 0.14f, c.y - r * 0.08f), strokeWidth = 2.2f)
        }
    }
}

private fun DrawScope.drawBrokenRuneCircle(c: Offset, r: Float, main: Color, glow: Color) {
    drawArc(main, 12f, 92f, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), style = Stroke(width = r * 0.22f, cap = StrokeCap.Round))
    drawArc(glow, 130f, 88f, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), style = Stroke(width = r * 0.18f, cap = StrokeCap.Round))
    drawArc(main, 245f, 95f, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), style = Stroke(width = r * 0.22f, cap = StrokeCap.Round))
    drawLine(glow, Offset(c.x - r * 0.4f, c.y - r * 0.4f), Offset(c.x + r * 0.4f, c.y + r * 0.4f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawLine(glow, Offset(c.x + r * 0.4f, c.y - r * 0.4f), Offset(c.x - r * 0.4f, c.y + r * 0.4f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
}

private fun DrawScope.drawCoiledDragon(c: Offset, r: Float, body: Color, eye: Color) {
    drawArc(body, 110f, 255f, false, Offset(c.x - r * 0.85f, c.y - r * 0.85f), Size(r * 1.7f, r * 1.7f), style = Stroke(width = r * 0.34f, cap = StrokeCap.Round))
    val head = Offset(c.x + r * 0.46f, c.y - r * 0.46f)
    drawCircle(body, r * 0.34f, head)
    drawLine(body, head, Offset(head.x - r * 0.25f, head.y - r * 0.48f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawLine(body, head, Offset(head.x + r * 0.38f, head.y - r * 0.30f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawCircle(eye, r * 0.11f, Offset(head.x + r * 0.1f, head.y - r * 0.04f))
}

private fun DrawScope.drawFireball(c: Offset, r: Float, outer: Color, inner: Color) {
    val flame = Path().apply {
        moveTo(c.x, c.y - r * 1.05f)
        quadraticTo(c.x + r * 0.85f, c.y - r * 0.1f, c.x + r * 0.65f, c.y + r * 0.45f)
        quadraticTo(c.x, c.y + r * 1.0f, c.x - r * 0.65f, c.y + r * 0.45f)
        quadraticTo(c.x - r * 0.85f, c.y - r * 0.1f, c.x, c.y - r * 1.05f)
        close()
    }
    drawPath(flame, outer)
    drawCircle(inner, r * 0.42f, Offset(c.x, c.y + r * 0.26f))
}

private fun DrawScope.drawFirePillar(c: Offset, r: Float, outer: Color, core: Color) {
    val p = Path().apply {
        moveTo(c.x - r * 0.46f, c.y + r * 0.9f)
        lineTo(c.x - r * 0.36f, c.y - r * 0.55f)
        lineTo(c.x - r * 0.1f, c.y - r * 1.0f)
        lineTo(c.x + r * 0.15f, c.y - r * 0.65f)
        lineTo(c.x + r * 0.38f, c.y - r * 0.85f)
        lineTo(c.x + r * 0.48f, c.y + r * 0.9f)
        close()
    }
    drawPath(p, outer)
    drawRoundRect(core, Offset(c.x - r * 0.2f, c.y - r * 0.4f), Size(r * 0.4f, r * 1.25f), CornerRadius(r * 0.2f))
}

private fun DrawScope.drawThreeClaws(c: Offset, r: Float, c1: Color, c2: Color) {
    for (i in -1..1) {
        val ox = i * r * 0.44f
        drawArc(if (i == 0) c2 else c1, -45f, 95f, false, Offset(c.x - r * 0.9f + ox, c.y - r * 0.9f), Size(r * 1.6f, r * 1.8f), style = Stroke(width = r * 0.22f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawPhoenix(c: Offset, r: Float, main: Color, accent: Color) {
    val lw = Path().apply {
        moveTo(c.x, c.y + r * 0.1f)
        quadraticTo(c.x - r * 0.8f, c.y - r * 0.9f, c.x - r * 1.05f, c.y - r * 0.2f)
        quadraticTo(c.x - r * 0.55f, c.y + r * 0.35f, c.x, c.y + r * 0.35f)
        close()
    }
    val rw = Path().apply {
        moveTo(c.x, c.y + r * 0.1f)
        quadraticTo(c.x + r * 0.8f, c.y - r * 0.9f, c.x + r * 1.05f, c.y - r * 0.2f)
        quadraticTo(c.x + r * 0.55f, c.y + r * 0.35f, c.x, c.y + r * 0.35f)
        close()
    }
    drawPath(lw, main)
    drawPath(rw, main)
    drawCircle(accent, r * 0.28f, Offset(c.x, c.y - r * 0.1f))
    drawLine(accent, Offset(c.x, c.y + r * 0.2f), Offset(c.x, c.y + r * 0.9f), strokeWidth = r * 0.22f, cap = StrokeCap.Round)
}

private fun DrawScope.drawDrop(c: Offset, r: Float, fill: Color, highlight: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r * 0.98f)
        cubicTo(c.x + r * 0.8f, c.y + r * 0.08f, c.x + r * 0.72f, c.y + r * 0.95f, c.x, c.y + r * 0.95f)
        cubicTo(c.x - r * 0.72f, c.y + r * 0.95f, c.x - r * 0.8f, c.y + r * 0.08f, c.x, c.y - r * 0.98f)
        close()
    }
    drawPath(p, fill)
    drawCircle(highlight, r * 0.18f, Offset(c.x - r * 0.18f, c.y + r * 0.22f))
}

private fun DrawScope.drawWave(c: Offset, r: Float, body: Color, foam: Color) {
    val p = Path().apply {
        moveTo(c.x - r, c.y + r * 0.55f)
        quadraticTo(c.x - r * 0.4f, c.y - r * 0.95f, c.x + r * 0.45f, c.y - r * 0.55f)
        quadraticTo(c.x + r * 0.05f, c.y - r * 0.1f, c.x + r * 0.95f, c.y + r * 0.2f)
        lineTo(c.x + r, c.y + r * 0.7f)
        lineTo(c.x - r, c.y + r * 0.7f)
        close()
    }
    drawPath(p, body)
    drawLine(foam, Offset(c.x - r * 0.8f, c.y + r * 0.52f), Offset(c.x + r * 0.8f, c.y + r * 0.52f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSpiral(c: Offset, r: Float, main: Color, glow: Color) {
    val path = Path()
    for (i in 0..42) {
        val t = i / 42f
        val ang = t * 4.5f * PI.toFloat()
        val rr = r * 0.95f * t
        val px = c.x + cos(ang) * rr
        val py = c.y + sin(ang) * rr
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(path, main, style = Stroke(width = r * 0.22f, cap = StrokeCap.Round))
    drawCircle(glow, r * 0.18f, c)
}

private fun DrawScope.drawFist(c: Offset, r: Float, base: Color, hi: Color) {
    drawRoundRect(base, Offset(c.x - r * 0.7f, c.y - r * 0.48f), Size(r * 1.4f, r * 1.05f), CornerRadius(r * 0.28f))
    for (i in 0..3) {
        val fx = c.x - r * 0.52f + i * r * 0.34f
        drawLine(hi, Offset(fx, c.y - r * 0.46f), Offset(fx, c.y + r * 0.08f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    }
    drawRoundRect(hi, Offset(c.x - r * 0.7f, c.y + r * 0.12f), Size(r * 0.9f, r * 0.34f), CornerRadius(r * 0.14f))
}

private fun DrawScope.drawCrackedWall(c: Offset, r: Float, base: Color, line: Color) {
    drawRoundRect(base, Offset(c.x - r * 0.85f, c.y - r * 0.65f), Size(r * 1.7f, r * 1.3f), CornerRadius(r * 0.12f))
    drawLine(line, Offset(c.x - r * 0.2f, c.y - r * 0.6f), Offset(c.x + r * 0.15f, c.y), strokeWidth = r * 0.14f)
    drawLine(line, Offset(c.x + r * 0.15f, c.y), Offset(c.x - r * 0.18f, c.y + r * 0.6f), strokeWidth = r * 0.14f)
    drawLine(line, Offset(c.x + r * 0.15f, c.y), Offset(c.x + r * 0.55f, c.y + r * 0.22f), strokeWidth = r * 0.1f)
}

private fun DrawScope.drawMountain(c: Offset, r: Float, base: Color, peak: Color) {
    val m = Path().apply { moveTo(c.x - r, c.y + r * 0.75f); lineTo(c.x - r * 0.15f, c.y - r * 0.8f); lineTo(c.x + r * 0.35f, c.y - r * 0.1f); lineTo(c.x + r * 0.55f, c.y - r * 0.45f); lineTo(c.x + r, c.y + r * 0.75f); close() }
    drawPath(m, base)
    val cap = Path().apply { moveTo(c.x - r * 0.15f, c.y - r * 0.8f); lineTo(c.x - r * 0.45f, c.y - r * 0.2f); lineTo(c.x + r * 0.18f, c.y - r * 0.2f); close() }
    drawPath(cap, peak)
}

private fun DrawScope.drawGolemHead(c: Offset, r: Float, gold: Color, dark: Color) {
    val p = Path().apply {
        moveTo(c.x - r * 0.6f, c.y - r * 0.7f); lineTo(c.x + r * 0.6f, c.y - r * 0.7f)
        lineTo(c.x + r * 0.78f, c.y + r * 0.1f); lineTo(c.x + r * 0.45f, c.y + r * 0.75f)
        lineTo(c.x - r * 0.45f, c.y + r * 0.75f); lineTo(c.x - r * 0.78f, c.y + r * 0.1f); close()
    }
    drawPath(p, dark)
    drawPath(p, gold, style = Stroke(width = r * 0.18f, join = StrokeJoin.Round))
    drawRect(gold, Offset(c.x - r * 0.42f, c.y - r * 0.16f), Size(r * 0.28f, r * 0.18f))
    drawRect(gold, Offset(c.x + r * 0.14f, c.y - r * 0.16f), Size(r * 0.28f, r * 0.18f))
}

private fun DrawScope.drawLeaf(c: Offset, r: Float, fill: Color, vein: Color) {
    rotate(-30f, pivot = c) {
        val p = Path().apply {
            moveTo(c.x, c.y - r * 0.9f)
            quadraticTo(c.x + r * 0.85f, c.y - r * 0.1f, c.x, c.y + r * 0.85f)
            quadraticTo(c.x - r * 0.85f, c.y - r * 0.1f, c.x, c.y - r * 0.9f)
            close()
        }
        drawPath(p, fill)
        drawLine(vein, Offset(c.x, c.y - r * 0.7f), Offset(c.x, c.y + r * 0.75f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawFlower(c: Offset, r: Float, petals: Int, petalCol: Color, centerCol: Color) {
    for (i in 0 until petals) {
        val ang = i * (2f * PI.toFloat() / petals) - PI.toFloat() / 2f
        drawCircle(petalCol, r * 0.36f, Offset(c.x + cos(ang) * r * 0.52f, c.y + sin(ang) * r * 0.52f))
    }
    drawCircle(centerCol, r * 0.28f, c)
}

private fun DrawScope.drawRoots(c: Offset, r: Float, dark: Color, hi: Color) {
    drawLine(dark, Offset(c.x, c.y - r * 0.85f), Offset(c.x, c.y + r * 0.2f), strokeWidth = r * 0.28f, cap = StrokeCap.Round)
    drawLine(hi, Offset(c.x, c.y - r * 0.1f), Offset(c.x - r * 0.8f, c.y + r * 0.75f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
    drawLine(hi, Offset(c.x, c.y - r * 0.1f), Offset(c.x + r * 0.8f, c.y + r * 0.75f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
    drawLine(dark, Offset(c.x, c.y + r * 0.2f), Offset(c.x - r * 0.28f, c.y + r * 0.9f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSpiritTree(c: Offset, r: Float, canopy: Color, trunk: Color) {
    drawRect(trunk, Offset(c.x - r * 0.16f, c.y + r * 0.05f), Size(r * 0.32f, r * 0.85f))
    drawCircle(canopy, r * 0.48f, Offset(c.x, c.y - r * 0.28f))
    drawCircle(canopy, r * 0.36f, Offset(c.x - r * 0.42f, c.y - r * 0.02f))
    drawCircle(canopy, r * 0.36f, Offset(c.x + r * 0.42f, c.y - r * 0.02f))
}

private fun DrawScope.drawSnowflake(c: Offset, r: Float, col: Color) {
    for (i in 0..2) {
        val ang = i * (PI.toFloat() / 3f)
        drawLine(col, Offset(c.x - cos(ang) * r, c.y - sin(ang) * r), Offset(c.x + cos(ang) * r, c.y + sin(ang) * r), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
    }
    drawCircle(Color.White, r * 0.18f, c)
}

private fun DrawScope.drawThreeNeedles(c: Offset, r: Float, main: Color, edge: Color) {
    for (i in -1..1) {
        val ox = i * r * 0.42f
        val topY = c.y - r * (if (i == 0) 0.95f else 0.72f)
        val p = Path().apply { moveTo(c.x + ox, topY); lineTo(c.x + ox + r * 0.16f, c.y + r * 0.82f); lineTo(c.x + ox - r * 0.16f, c.y + r * 0.82f); close() }
        drawPath(p, if (i == 0) edge else main)
    }
}

private fun DrawScope.drawCrown(c: Offset, r: Float, fill: Color, rim: Color) {
    val p = Path().apply {
        moveTo(c.x - r * 0.85f, c.y + r * 0.5f)
        lineTo(c.x - r * 0.9f, c.y - r * 0.45f)
        lineTo(c.x - r * 0.35f, c.y)
        lineTo(c.x, c.y - r * 0.78f)
        lineTo(c.x + r * 0.35f, c.y)
        lineTo(c.x + r * 0.9f, c.y - r * 0.45f)
        lineTo(c.x + r * 0.85f, c.y + r * 0.5f)
        close()
    }
    drawPath(p, fill)
    drawPath(p, rim, style = Stroke(width = r * 0.12f, join = StrokeJoin.Round))
}

private fun DrawScope.drawWolfHead(c: Offset, r: Float, main: Color, eye: Color) {
    val p = Path().apply {
        moveTo(c.x - r * 0.65f, c.y - r * 0.82f); lineTo(c.x - r * 0.2f, c.y - r * 0.35f)
        lineTo(c.x + r * 0.2f, c.y - r * 0.35f); lineTo(c.x + r * 0.65f, c.y - r * 0.82f)
        lineTo(c.x + r * 0.72f, c.y + r * 0.15f); lineTo(c.x, c.y + r * 0.78f)
        lineTo(c.x - r * 0.72f, c.y + r * 0.15f); close()
    }
    drawPath(p, main)
    drawCircle(eye, r * 0.12f, Offset(c.x - r * 0.26f, c.y + r * 0.02f))
    drawCircle(eye, r * 0.12f, Offset(c.x + r * 0.26f, c.y + r * 0.02f))
}

private fun DrawScope.drawTwinWings(c: Offset, r: Float, main: Color, trim: Color) {
    val lw = Path().apply {
        moveTo(c.x - r * 0.08f, c.y + r * 0.25f)
        quadraticTo(c.x - r * 0.85f, c.y - r * 0.9f, c.x - r * 0.98f, c.y - r * 0.15f)
        lineTo(c.x - r * 0.6f, c.y + r * 0.45f)
        close()
    }
    val rw = Path().apply {
        moveTo(c.x + r * 0.08f, c.y + r * 0.25f)
        quadraticTo(c.x + r * 0.85f, c.y - r * 0.9f, c.x + r * 0.98f, c.y - r * 0.15f)
        lineTo(c.x + r * 0.6f, c.y + r * 0.45f)
        close()
    }
    drawPath(lw, main); drawPath(rw, main)
    drawPath(lw, trim, style = Stroke(width = r * 0.1f))
    drawPath(rw, trim, style = Stroke(width = r * 0.1f))
}

private fun DrawScope.drawTornado(c: Offset, r: Float, main: Color, hi: Color) {
    for (i in 0..3) {
        val w = r * (1.8f - i * 0.36f)
        val y = c.y - r * 0.72f + i * r * 0.46f
        drawLine(if (i % 2 == 0) main else hi, Offset(c.x - w / 2f, y), Offset(c.x + w / 2f, y), strokeWidth = r * 0.24f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawEagle(c: Offset, r: Float, body: Color, accent: Color) {
    drawTwinWings(c, r, body, accent)
    drawCircle(accent, r * 0.24f, Offset(c.x, c.y - r * 0.18f))
    val beak = Path().apply { moveTo(c.x, c.y - r * 0.02f); lineTo(c.x + r * 0.18f, c.y + r * 0.16f); lineTo(c.x - r * 0.12f, c.y + r * 0.18f); close() }
    drawPath(beak, body)
}

private fun DrawScope.drawStar(c: Offset, r: Float, col: Color) {
    val p = Path()
    for (i in 0..9) {
        val ang = i * (PI.toFloat() / 5f) - PI.toFloat() / 2f
        val rr = if (i % 2 == 0) r else r * 0.42f
        val px = c.x + cos(ang) * rr; val py = c.y + sin(ang) * rr
        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    p.close()
    drawPath(p, col)
}

private fun DrawScope.drawCrescent(c: Offset, r: Float, col: Color) {
    val p = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(c.x - r * 0.85f, c.y - r * 0.85f, c.x + r * 0.85f, c.y + r * 0.85f))
    }
    val cut = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(c.x - r * 0.35f, c.y - r * 0.88f, c.x + r * 1.15f, c.y + r * 0.62f))
    }
    val out = Path().apply { op(p, cut, androidx.compose.ui.graphics.PathOperation.Difference) }
    drawPath(out, col)
}

private fun DrawScope.drawConstellation(c: Offset, r: Float, col: Color) {
    val p1 = Offset(c.x - r * 0.65f, c.y + r * 0.45f)
    val p2 = Offset(c.x, c.y - r * 0.55f)
    val p3 = Offset(c.x + r * 0.68f, c.y + r * 0.12f)
    drawLine(col.copy(alpha = 0.7f), p1, p2, strokeWidth = r * 0.1f)
    drawLine(col.copy(alpha = 0.7f), p2, p3, strokeWidth = r * 0.1f)
    drawCircle(col, r * 0.22f, p1); drawCircle(Color.White, r * 0.24f, p2); drawCircle(col, r * 0.22f, p3)
}

private fun DrawScope.drawMeteor(c: Offset, r: Float, core: Color, tail: Color) {
    drawLine(tail, Offset(c.x - r * 0.9f, c.y - r * 0.9f), Offset(c.x + r * 0.25f, c.y + r * 0.25f), strokeWidth = r * 0.5f, cap = StrokeCap.Round)
    drawCircle(core, r * 0.44f, Offset(c.x + r * 0.32f, c.y + r * 0.32f))
    drawCircle(Color.White.copy(alpha = 0.75f), r * 0.18f, Offset(c.x + r * 0.24f, c.y + r * 0.24f))
}

private fun DrawScope.drawHalfSun(c: Offset, r: Float, sun: Color, ray: Color) {
    drawArc(sun, 180f, 180f, true, Offset(c.x - r * 0.65f, c.y - r * 0.25f), Size(r * 1.3f, r * 1.3f))
    drawLine(ray, Offset(c.x - r * 0.9f, c.y + r * 0.42f), Offset(c.x + r * 0.9f, c.y + r * 0.42f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
    for (i in 0..4) {
        val ang = -PI.toFloat() * (0.15f + i * 0.175f)
        drawLine(ray, Offset(c.x + cos(ang) * r * 0.78f, c.y + r * 0.36f + sin(ang) * r * 0.78f), Offset(c.x + cos(ang) * r * 1.05f, c.y + r * 0.36f + sin(ang) * r * 1.05f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawLightBeam(c: Offset, r: Float, main: Color, core: Color) {
    drawLine(main, Offset(c.x - r * 0.85f, c.y + r * 0.85f), Offset(c.x + r * 0.85f, c.y - r * 0.85f), strokeWidth = r * 0.48f, cap = StrokeCap.Round)
    drawLine(core, Offset(c.x - r * 0.85f, c.y + r * 0.85f), Offset(c.x + r * 0.85f, c.y - r * 0.85f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
}

private fun DrawScope.drawRuneRing(c: Offset, r: Float, outer: Color, inner: Color) {
    drawCircle(outer, r * 0.86f, c, style = Stroke(width = r * 0.18f))
    drawCircle(inner, r * 0.48f, c, style = Stroke(width = r * 0.12f))
    for (i in 0..3) {
        val ang = i * (PI.toFloat() / 2f)
        drawCircle(inner, r * 0.12f, Offset(c.x + cos(ang) * r * 0.86f, c.y + sin(ang) * r * 0.86f))
    }
}

private fun DrawScope.drawFullSun(c: Offset, r: Float, core: Color, rays: Color) {
    for (i in 0..7) {
        val ang = i * (PI.toFloat() / 4f)
        drawLine(rays, Offset(c.x + cos(ang) * r * 0.56f, c.y + sin(ang) * r * 0.56f), Offset(c.x + cos(ang) * r * 0.98f, c.y + sin(ang) * r * 0.98f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
    }
    drawCircle(rays, r * 0.54f, c)
    drawCircle(core, r * 0.34f, c)
}

private fun DrawScope.drawDagger(c: Offset, r: Float, blade: Color, edge: Color) {
    rotate(-35f, pivot = c) {
        val p = Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r * 0.24f, c.y + r * 0.18f); lineTo(c.x - r * 0.24f, c.y + r * 0.18f); close() }
        drawPath(p, blade)
        drawPath(p, edge, style = Stroke(width = r * 0.08f))
        drawLine(edge, Offset(c.x - r * 0.36f, c.y + r * 0.22f), Offset(c.x + r * 0.36f, c.y + r * 0.22f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        drawLine(blade, Offset(c.x, c.y + r * 0.26f), Offset(c.x, c.y + r * 0.78f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawSwirlSmoke(c: Offset, r: Float, body: Color, rim: Color) {
    drawCircle(body, r * 0.52f, Offset(c.x - r * 0.22f, c.y + r * 0.08f))
    drawCircle(body, r * 0.44f, Offset(c.x + r * 0.28f, c.y - r * 0.18f))
    drawArc(rim, 30f, 240f, false, Offset(c.x - r * 0.85f, c.y - r * 0.85f), Size(r * 1.7f, r * 1.7f), style = Stroke(width = r * 0.16f, cap = StrokeCap.Round))
}

private fun DrawScope.drawSingleEye(c: Offset, r: Float, iris: Color, pupil: Color, vertical: Boolean) {
    val p = Path().apply {
        moveTo(c.x - r * 0.95f, c.y)
        quadraticTo(c.x, c.y - r * 0.72f, c.x + r * 0.95f, c.y)
        quadraticTo(c.x, c.y + r * 0.72f, c.x - r * 0.95f, c.y)
        close()
    }
    drawPath(p, iris)
    if (vertical) {
        drawOval(pupil, Offset(c.x - r * 0.12f, c.y - r * 0.38f), Size(r * 0.24f, r * 0.76f))
    } else {
        drawCircle(pupil, r * 0.26f, c)
    }
}

private fun DrawScope.drawThreeStickmen(c: Offset, r: Float, col: Color) {
    for (i in -1..1) {
        val x = c.x + i * r * 0.54f
        val y = c.y + (if (i == 0) -r * 0.12f else r * 0.08f)
        drawCircle(col, r * 0.2f, Offset(x, y - r * 0.42f))
        drawLine(col, Offset(x, y - r * 0.2f), Offset(x, y + r * 0.34f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        drawLine(col, Offset(x - r * 0.16f, y + r * 0.7f), Offset(x, y + r * 0.32f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
        drawLine(col, Offset(x + r * 0.16f, y + r * 0.7f), Offset(x, y + r * 0.32f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawToadHead(c: Offset, r: Float, body: Color, accent: Color) {
    drawOval(body, Offset(c.x - r * 0.85f, c.y - r * 0.35f), Size(r * 1.7f, r * 1.05f))
    drawCircle(body, r * 0.26f, Offset(c.x - r * 0.44f, c.y - r * 0.35f))
    drawCircle(body, r * 0.26f, Offset(c.x + r * 0.44f, c.y - r * 0.35f))
    drawCircle(accent, r * 0.14f, Offset(c.x - r * 0.44f, c.y - r * 0.35f))
    drawCircle(accent, r * 0.14f, Offset(c.x + r * 0.44f, c.y - r * 0.35f))
    drawLine(accent, Offset(c.x - r * 0.46f, c.y + r * 0.26f), Offset(c.x + r * 0.46f, c.y + r * 0.26f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
}

private fun DrawScope.drawShuriken(c: Offset, r: Float, main: Color, core: Color) {
    for (i in 0..3) {
        rotate(i * 90f + 22f, pivot = c) {
            val blade = Path().apply {
                moveTo(c.x, c.y - r)
                quadraticTo(c.x + r * 0.35f, c.y - r * 0.35f, c.x + r * 0.15f, c.y)
                lineTo(c.x - r * 0.15f, c.y)
                close()
            }
            drawPath(blade, main)
        }
    }
    drawCircle(core, r * 0.26f, c)
}

private fun DrawScope.drawHandLightning(c: Offset, r: Float, bolt: Color, glow: Color) {
    drawCircle(Brush.radialGradient(listOf(glow, bolt.copy(alpha = 0.6f), Color.Transparent), center = c, radius = r), r, c)
    drawLightning(c, r * 0.78f, bolt, glow)
}

private fun DrawScope.drawSharingan(c: Offset, r: Float, red: Color, dark: Color) {
    drawCircle(red, r * 0.88f, c)
    drawCircle(dark, r * 0.88f, c, style = Stroke(width = r * 0.12f))
    drawCircle(dark, r * 0.50f, c, style = Stroke(width = r * 0.1f))
    drawCircle(dark, r * 0.22f, c)
    for (i in 0..2) {
        val ang = i * (2f * PI.toFloat() / 3f) - PI.toFloat() / 2f
        drawCircle(dark, r * 0.13f, Offset(c.x + cos(ang) * r * 0.5f, c.y + sin(ang) * r * 0.5f))
    }
}

private fun DrawScope.drawSusanooBow(c: Offset, r: Float, main: Color, glow: Color) {
    drawArc(main, -70f, 140f, false, Offset(c.x - r * 0.8f, c.y - r * 0.85f), Size(r * 1.15f, r * 1.7f), style = Stroke(width = r * 0.26f, cap = StrokeCap.Round))
    drawLine(glow, Offset(c.x - r * 0.65f, c.y), Offset(c.x + r * 0.9f, c.y), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
    val tip = Path().apply { moveTo(c.x + r, c.y); lineTo(c.x + r * 0.5f, c.y - r * 0.28f); lineTo(c.x + r * 0.5f, c.y + r * 0.28f); close() }
    drawPath(tip, glow)
}

private fun DrawScope.drawCrackedFist(c: Offset, r: Float, base: Color, crack: Color) {
    drawFist(c, r * 0.86f, base, crack)
    drawLine(crack, Offset(c.x - r * 0.85f, c.y + r * 0.62f), Offset(c.x + r * 0.85f, c.y + r * 0.62f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawLine(crack, Offset(c.x - r * 0.35f, c.y + r * 0.62f), Offset(c.x - r * 0.62f, c.y + r * 0.92f), strokeWidth = r * 0.12f)
    drawLine(crack, Offset(c.x + r * 0.35f, c.y + r * 0.62f), Offset(c.x + r * 0.62f, c.y + r * 0.92f), strokeWidth = r * 0.12f)
}

private fun DrawScope.drawDiamond(c: Offset, r: Float, fill: Color, edge: Color) {
    val p = Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r * 0.72f, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r * 0.72f, c.y); close() }
    drawPath(p, fill)
    drawPath(p, edge, style = Stroke(width = r * 0.12f))
}

private fun DrawScope.drawSlug(c: Offset, r: Float, body: Color, spots: Color) {
    drawOval(body, Offset(c.x - r * 0.82f, c.y - r * 0.32f), Size(r * 1.64f, r * 0.9f))
    drawCircle(spots, r * 0.2f, Offset(c.x - r * 0.25f, c.y + r * 0.05f))
    drawCircle(spots, r * 0.16f, Offset(c.x + r * 0.18f, c.y - r * 0.02f))
    drawLine(spots, Offset(c.x + r * 0.56f, c.y - r * 0.24f), Offset(c.x + r * 0.82f, c.y - r * 0.74f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawLine(spots, Offset(c.x + r * 0.42f, c.y - r * 0.28f), Offset(c.x + r * 0.56f, c.y - r * 0.82f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
}

private fun DrawScope.drawFullMoon(c: Offset, r: Float, fill: Color, crater: Color) {
    drawCircle(fill, r * 0.84f, c)
    drawCircle(crater.copy(alpha = 0.45f), r * 0.18f, Offset(c.x - r * 0.24f, c.y - r * 0.22f))
    drawCircle(crater.copy(alpha = 0.35f), r * 0.12f, Offset(c.x + r * 0.28f, c.y + r * 0.16f))
}

private fun DrawScope.drawTwinCrescents(c: Offset, r: Float, c1: Color, c2: Color) {
    drawArc(c1, 120f, 190f, false, Offset(c.x - r * 0.88f, c.y - r * 0.82f), Size(r * 1.25f, r * 1.64f), style = Stroke(width = r * 0.24f, cap = StrokeCap.Round))
    drawArc(c2, -70f, 190f, false, Offset(c.x - r * 0.37f, c.y - r * 0.82f), Size(r * 1.25f, r * 1.64f), style = Stroke(width = r * 0.24f, cap = StrokeCap.Round))
}

private fun DrawScope.drawButterfly(c: Offset, r: Float, main: Color, glow: Color) {
    drawOval(main, Offset(c.x - r * 0.85f, c.y - r * 0.6f), Size(r * 0.78f, r * 0.62f))
    drawOval(main, Offset(c.x + r * 0.07f, c.y - r * 0.6f), Size(r * 0.78f, r * 0.62f))
    drawOval(glow, Offset(c.x - r * 0.68f, c.y + r * 0.02f), Size(r * 0.6f, r * 0.52f))
    drawOval(glow, Offset(c.x + r * 0.08f, c.y + r * 0.02f), Size(r * 0.6f, r * 0.52f))
    drawLine(Color.White, Offset(c.x, c.y - r * 0.55f), Offset(c.x, c.y + r * 0.55f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
}

private fun DrawScope.drawEclipse(c: Offset, r: Float, core: Color, ring: Color) {
    drawCircle(ring, r * 0.9f, c)
    drawCircle(core, r * 0.7f, c)
}

private fun DrawScope.drawGear(c: Offset, r: Float, main: Color, hole: Color) {
    for (i in 0..7) {
        val ang = i * (PI.toFloat() / 4f)
        drawLine(main, Offset(c.x + cos(ang) * r * 0.45f, c.y + sin(ang) * r * 0.45f), Offset(c.x + cos(ang) * r * 0.92f, c.y + sin(ang) * r * 0.92f), strokeWidth = r * 0.28f, cap = StrokeCap.Square)
    }
    drawCircle(main, r * 0.62f, c)
    drawCircle(hole, r * 0.26f, c)
}

private fun DrawScope.drawBomb(c: Offset, r: Float, body: Color, spark: Color) {
    drawCircle(body, r * 0.68f, Offset(c.x, c.y + r * 0.18f))
    drawLine(spark, Offset(c.x + r * 0.18f, c.y - r * 0.45f), Offset(c.x + r * 0.45f, c.y - r * 0.8f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
    drawStar(Offset(c.x + r * 0.52f, c.y - r * 0.82f), r * 0.34f, spark)
}

private fun DrawScope.drawWrench(c: Offset, r: Float, col: Color) {
    rotate(-40f, pivot = c) {
        drawLine(col, Offset(c.x, c.y - r * 0.42f), Offset(c.x, c.y + r * 0.86f), strokeWidth = r * 0.34f, cap = StrokeCap.Round)
        drawArc(col, -210f, 240f, false, Offset(c.x - r * 0.42f, c.y - r * 0.92f), Size(r * 0.84f, r * 0.72f), style = Stroke(width = r * 0.26f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawCrystalCannon(c: Offset, r: Float, barrel: Color, tip: Color) {
    rotate(-20f, pivot = c) {
        drawRoundRect(barrel, Offset(c.x - r * 0.78f, c.y - r * 0.32f), Size(r * 1.25f, r * 0.64f), CornerRadius(r * 0.15f))
        drawCircle(tip, r * 0.34f, Offset(c.x + r * 0.6f, c.y))
    }
}

private fun DrawScope.drawMusicNote(c: Offset, r: Float, col: Color) {
    drawOval(col, Offset(c.x - r * 0.58f, c.y + r * 0.22f), Size(r * 0.68f, r * 0.52f))
    drawLine(col, Offset(c.x + r * 0.04f, c.y + r * 0.42f), Offset(c.x + r * 0.04f, c.y - r * 0.78f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
    drawLine(col, Offset(c.x + r * 0.04f, c.y - r * 0.76f), Offset(c.x + r * 0.66f, c.y - r * 0.42f), strokeWidth = r * 0.24f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSoundWaves(c: Offset, r: Float, col: Color) {
    for (i in 0..2) {
        val rr = r * (0.35f + i * 0.28f)
        drawArc(col, -60f, 120f, false, Offset(c.x - rr, c.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(width = r * 0.16f, cap = StrokeCap.Round))
        drawArc(col, 120f, 120f, false, Offset(c.x - rr, c.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(width = r * 0.16f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawHarp(c: Offset, r: Float, gold: Color, strings: Color) {
    val frame = Path().apply {
        moveTo(c.x - r * 0.52f, c.y + r * 0.8f)
        lineTo(c.x - r * 0.52f, c.y - r * 0.8f)
        quadraticTo(c.x + r * 0.85f, c.y - r * 0.62f, c.x + r * 0.55f, c.y + r * 0.8f)
        close()
    }
    drawPath(frame, gold, style = Stroke(width = r * 0.2f, join = StrokeJoin.Round))
    for (i in 0..2) {
        val x = c.x - r * 0.2f + i * r * 0.24f
        drawLine(strings, Offset(x, c.y - r * 0.55f), Offset(x, c.y + r * 0.7f), strokeWidth = r * 0.08f)
    }
}

private fun DrawScope.drawRainbowNotesRing(c: Offset, r: Float, d: (Color) -> Color) {
    val cols = listOf(Color(0xFFF472B6), Color(0xFFFACC15), Color(0xFF4ADE80), Color(0xFF38BDF8), Color(0xFFC084FC))
    cols.forEachIndexed { i, col ->
        drawArc(d(col), i * 72f, 64f, false, Offset(c.x - r * 0.85f, c.y - r * 0.85f), Size(r * 1.7f, r * 1.7f), style = Stroke(width = r * 0.2f, cap = StrokeCap.Round))
    }
    drawMusicNote(c, r * 0.58f, d(Color.White))
}

private fun DrawScope.drawCrystal(c: Offset, r: Float, main: Color, hi: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r); lineTo(c.x + r * 0.52f, c.y - r * 0.2f)
        lineTo(c.x + r * 0.36f, c.y + r * 0.88f); lineTo(c.x - r * 0.36f, c.y + r * 0.88f)
        lineTo(c.x - r * 0.52f, c.y - r * 0.2f); close()
    }
    drawPath(p, main)
    drawLine(hi, Offset(c.x, c.y - r * 0.9f), Offset(c.x, c.y + r * 0.75f), strokeWidth = r * 0.14f)
}

private fun DrawScope.drawThreeShards(c: Offset, r: Float, c1: Color, c2: Color) {
    for (i in -1..1) {
        val ox = i * r * 0.48f
        val p = Path().apply { moveTo(c.x + ox, c.y - r * 0.72f); lineTo(c.x + ox + r * 0.24f, c.y + r * 0.6f); lineTo(c.x + ox - r * 0.24f, c.y + r * 0.6f); close() }
        drawPath(p, if (i == 0) c2 else c1)
    }
}

private fun DrawScope.drawPrism(c: Offset, r: Float, rim: Color, beam: Color) {
    val p = Path().apply { moveTo(c.x, c.y - r * 0.85f); lineTo(c.x + r * 0.88f, c.y + r * 0.72f); lineTo(c.x - r * 0.88f, c.y + r * 0.72f); close() }
    drawPath(p, beam.copy(alpha = 0.35f))
    drawPath(p, rim, style = Stroke(width = r * 0.18f, join = StrokeJoin.Round))
    drawLine(beam, Offset(c.x, c.y - r * 0.1f), Offset(c.x + r * 0.95f, c.y + r * 0.18f), strokeWidth = r * 0.16f)
}

private fun DrawScope.drawBrush(c: Offset, r: Float, handle: Color, tip: Color) {
    rotate(35f, pivot = c) {
        drawLine(handle, Offset(c.x, c.y - r * 0.88f), Offset(c.x, c.y + r * 0.18f), strokeWidth = r * 0.26f, cap = StrokeCap.Round)
        val p = Path().apply { moveTo(c.x - r * 0.28f, c.y + r * 0.18f); lineTo(c.x + r * 0.28f, c.y + r * 0.18f); lineTo(c.x, c.y + r * 0.95f); close() }
        drawPath(p, tip)
    }
}

private fun DrawScope.drawScroll(c: Offset, r: Float, paper: Color, wood: Color) {
    drawRoundRect(paper, Offset(c.x - r * 0.76f, c.y - r * 0.52f), Size(r * 1.52f, r * 1.04f), CornerRadius(r * 0.1f))
    drawRoundRect(wood, Offset(c.x - r * 0.9f, c.y - r * 0.62f), Size(r * 0.26f, r * 1.24f), CornerRadius(r * 0.12f))
    drawRoundRect(wood, Offset(c.x + r * 0.64f, c.y - r * 0.62f), Size(r * 0.26f, r * 1.24f), CornerRadius(r * 0.12f))
}

private fun DrawScope.drawShield(c: Offset, r: Float, fill: Color, rim: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r * 0.9f); lineTo(c.x + r * 0.76f, c.y - r * 0.45f)
        lineTo(c.x + r * 0.62f, c.y + r * 0.35f); lineTo(c.x, c.y + r * 0.92f)
        lineTo(c.x - r * 0.62f, c.y + r * 0.35f); lineTo(c.x - r * 0.76f, c.y - r * 0.45f); close()
    }
    drawPath(p, fill)
    drawPath(p, rim, style = Stroke(width = r * 0.14f, join = StrokeJoin.Round))
}

private fun DrawScope.drawChainLoop(c: Offset, r: Float, c1: Color, c2: Color) {
    rotate(-35f, pivot = c) {
        drawOval(c1, Offset(c.x - r * 0.85f, c.y - r * 0.38f), Size(r * 0.96f, r * 0.76f), style = Stroke(width = r * 0.22f))
        drawOval(c2, Offset(c.x - r * 0.11f, c.y - r * 0.38f), Size(r * 0.96f, r * 0.76f), style = Stroke(width = r * 0.22f))
    }
}

private fun DrawScope.drawHammer(c: Offset, r: Float, handle: Color, head: Color) {
    rotate(-30f, pivot = c) {
        drawLine(handle, Offset(c.x, c.y - r * 0.15f), Offset(c.x, c.y + r * 0.92f), strokeWidth = r * 0.26f, cap = StrokeCap.Round)
        drawRoundRect(head, Offset(c.x - r * 0.75f, c.y - r * 0.76f), Size(r * 1.5f, r * 0.72f), CornerRadius(r * 0.16f))
    }
}

private fun DrawScope.drawArmorBust(c: Offset, r: Float, main: Color, dark: Color) {
    drawShield(c, r * 0.92f, dark, main)
    drawLine(main, Offset(c.x - r * 0.6f, c.y - r * 0.2f), Offset(c.x + r * 0.6f, c.y - r * 0.2f), strokeWidth = r * 0.2f)
    drawLine(main, Offset(c.x, c.y - r * 0.7f), Offset(c.x, c.y + r * 0.7f), strokeWidth = r * 0.18f)
}

private fun DrawScope.drawHourglass(c: Offset, r: Float, frame: Color, sand: Color) {
    val top = Path().apply { moveTo(c.x - r * 0.68f, c.y - r * 0.8f); lineTo(c.x + r * 0.68f, c.y - r * 0.8f); lineTo(c.x, c.y); close() }
    val bot = Path().apply { moveTo(c.x, c.y); lineTo(c.x + r * 0.68f, c.y + r * 0.8f); lineTo(c.x - r * 0.68f, c.y + r * 0.8f); close() }
    drawPath(top, frame); drawPath(bot, sand)
    drawLine(frame, Offset(c.x - r * 0.78f, c.y - r * 0.82f), Offset(c.x + r * 0.78f, c.y - r * 0.82f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
    drawLine(frame, Offset(c.x - r * 0.78f, c.y + r * 0.82f), Offset(c.x + r * 0.78f, c.y + r * 0.82f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
}

private fun DrawScope.drawOpenHand(c: Offset, r: Float, main: Color, hi: Color) {
    drawRoundRect(main, Offset(c.x - r * 0.45f, c.y - r * 0.05f), Size(r * 0.9f, r * 0.82f), CornerRadius(r * 0.28f))
    for (i in 0..3) {
        val fx = c.x - r * 0.36f + i * r * 0.24f
        drawLine(hi, Offset(fx, c.y + r * 0.04f), Offset(fx, c.y - r * (0.68f + (if (i in 1..2) 0.16f else 0f))), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
    }
    drawLine(hi, Offset(c.x - r * 0.42f, c.y + r * 0.3f), Offset(c.x - r * 0.78f, c.y - r * 0.05f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
}

private fun DrawScope.drawWayang(c: Offset, r: Float, body: Color, gold: Color) {
    drawCircle(gold, r * 0.28f, Offset(c.x, c.y - r * 0.56f))
    val p = Path().apply { moveTo(c.x - r * 0.45f, c.y - r * 0.22f); lineTo(c.x + r * 0.45f, c.y - r * 0.22f); lineTo(c.x + r * 0.65f, c.y + r * 0.86f); lineTo(c.x - r * 0.65f, c.y + r * 0.86f); close() }
    drawPath(p, body)
}

private fun DrawScope.drawPuppetStrings(c: Offset, r: Float, col: Color) {
    drawLine(col, Offset(c.x - r * 0.75f, c.y - r * 0.7f), Offset(c.x + r * 0.75f, c.y - r * 0.7f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
    for (i in -1..1) {
        drawLine(col.copy(alpha = 0.85f), Offset(c.x + i * r * 0.48f, c.y - r * 0.66f), Offset(c.x + i * r * 0.36f, c.y + r * 0.66f), strokeWidth = r * 0.09f)
        drawCircle(col, r * 0.14f, Offset(c.x + i * r * 0.36f, c.y + r * 0.7f))
    }
}

private fun DrawScope.drawGunungan(c: Offset, r: Float, fill: Color, gold: Color) {
    val p = Path().apply { moveTo(c.x, c.y - r * 0.94f); quadraticTo(c.x + r * 0.88f, c.y + r * 0.1f, c.x + r * 0.68f, c.y + r * 0.8f); lineTo(c.x - r * 0.68f, c.y + r * 0.8f); quadraticTo(c.x - r * 0.88f, c.y + r * 0.1f, c.x, c.y - r * 0.94f); close() }
    drawPath(p, fill)
    drawPath(p, gold, style = Stroke(width = r * 0.14f))
}

private fun DrawScope.drawTwinWayang(c: Offset, r: Float, red: Color, gold: Color) {
    drawWayang(Offset(c.x - r * 0.44f, c.y), r * 0.66f, red, gold)
    drawWayang(Offset(c.x + r * 0.44f, c.y), r * 0.66f, gold, red)
}

private fun DrawScope.drawCandySwirl(c: Offset, r: Float, pink: Color, white: Color) {
    drawCircle(pink, r * 0.66f, Offset(c.x, c.y - r * 0.12f))
    drawSpiral(Offset(c.x, c.y - r * 0.12f), r * 0.5f, white, pink)
    drawLine(white, Offset(c.x, c.y + r * 0.5f), Offset(c.x, c.y + r * 0.94f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
}

private fun DrawScope.drawThreeBubbles(c: Offset, r: Float, c1: Color, c2: Color) {
    drawCircle(c1, r * 0.42f, Offset(c.x - r * 0.36f, c.y + r * 0.25f))
    drawCircle(c2, r * 0.34f, Offset(c.x + r * 0.38f, c.y - r * 0.35f))
    drawCircle(Color.White.copy(alpha = 0.8f), r * 0.28f, Offset(c.x + r * 0.28f, c.y + r * 0.42f))
}

private fun DrawScope.drawLayerCake(c: Offset, r: Float, choco: Color, pink: Color) {
    drawRoundRect(choco, Offset(c.x - r * 0.78f, c.y + r * 0.1f), Size(r * 1.56f, r * 0.58f), CornerRadius(r * 0.12f))
    drawRoundRect(pink, Offset(c.x - r * 0.62f, c.y - r * 0.44f), Size(r * 1.24f, r * 0.54f), CornerRadius(r * 0.12f))
    drawCircle(Color(0xFFEF4444), r * 0.18f, Offset(c.x, c.y - r * 0.62f))
}

private fun DrawScope.drawCandyRain(c: Offset, r: Float, d: (Color) -> Color) {
    val cols = listOf(Color(0xFFF472B6), Color(0xFFFACC15), Color(0xFF4ADE80), Color(0xFF38BDF8))
    cols.forEachIndexed { i, col ->
        val x = c.x - r * 0.65f + i * r * 0.44f
        val y = c.y - r * 0.45f + (i % 2) * r * 0.55f
        drawCircle(d(col), r * 0.22f, Offset(x, y))
        drawLine(d(Color.White), Offset(x, y - r * 0.42f), Offset(x, y - r * 0.16f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawMushroom(c: Offset, r: Float, cap: Color, spots: Color) {
    drawRoundRect(spots, Offset(c.x - r * 0.28f, c.y + r * 0.05f), Size(r * 0.56f, r * 0.78f), CornerRadius(r * 0.14f))
    drawArc(cap, 180f, 180f, true, Offset(c.x - r * 0.88f, c.y - r * 0.76f), Size(r * 1.76f, r * 1.56f))
    drawCircle(spots, r * 0.16f, Offset(c.x - r * 0.34f, c.y - r * 0.26f))
    drawCircle(spots, r * 0.14f, Offset(c.x + r * 0.26f, c.y - r * 0.36f))
}

private fun DrawScope.drawSkull(c: Offset, r: Float, bone: Color, eye: Color) {
    drawCircle(bone, r * 0.68f, Offset(c.x, c.y - r * 0.14f))
    drawRoundRect(bone, Offset(c.x - r * 0.42f, c.y + r * 0.25f), Size(r * 0.84f, r * 0.52f), CornerRadius(r * 0.14f))
    drawCircle(eye, r * 0.2f, Offset(c.x - r * 0.26f, c.y - r * 0.12f))
    drawCircle(eye, r * 0.2f, Offset(c.x + r * 0.26f, c.y - r * 0.12f))
}

private fun DrawScope.drawSquareRune(c: Offset, r: Float, outer: Color, inner: Color) {
    drawRoundRect(outer, Offset(c.x - r * 0.76f, c.y - r * 0.76f), Size(r * 1.52f, r * 1.52f), CornerRadius(r * 0.14f), style = Stroke(width = r * 0.2f))
    drawRoundRect(inner, Offset(c.x - r * 0.4f, c.y - r * 0.4f), Size(r * 0.8f, r * 0.8f), CornerRadius(r * 0.08f), style = Stroke(width = r * 0.14f))
    drawCircle(inner, r * 0.14f, c)
}

private fun DrawScope.drawSealGate(c: Offset, r: Float, main: Color, dark: Color) {
    drawLine(main, Offset(c.x - r * 0.9f, c.y - r * 0.68f), Offset(c.x + r * 0.9f, c.y - r * 0.68f), strokeWidth = r * 0.26f, cap = StrokeCap.Round)
    drawLine(main, Offset(c.x - r * 0.75f, c.y - r * 0.24f), Offset(c.x + r * 0.75f, c.y - r * 0.24f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
    drawLine(dark, Offset(c.x - r * 0.56f, c.y - r * 0.6f), Offset(c.x - r * 0.56f, c.y + r * 0.86f), strokeWidth = r * 0.22f, cap = StrokeCap.Round)
    drawLine(dark, Offset(c.x + r * 0.56f, c.y - r * 0.6f), Offset(c.x + r * 0.56f, c.y + r * 0.86f), strokeWidth = r * 0.22f, cap = StrokeCap.Round)
}

private fun DrawScope.drawLayeredSealCircle(c: Offset, r: Float, outer: Color, inner: Color) {
    drawCircle(outer, r * 0.9f, c, style = Stroke(width = r * 0.16f))
    drawCircle(inner, r * 0.58f, c, style = Stroke(width = r * 0.14f))
    drawSquareRune(c, r * 0.42f, outer, inner)
}

private fun DrawScope.drawFeather(c: Offset, r: Float, fill: Color, shaft: Color) {
    rotate(32f, pivot = c) {
        drawOval(fill, Offset(c.x - r * 0.34f, c.y - r * 0.9f), Size(r * 0.68f, r * 1.48f))
        drawLine(shaft, Offset(c.x, c.y - r * 0.76f), Offset(c.x, c.y + r * 0.92f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawHalo(c: Offset, r: Float, gold: Color) {
    drawOval(gold, Offset(c.x - r * 0.92f, c.y - r * 0.34f), Size(r * 1.84f, r * 0.68f), style = Stroke(width = r * 0.22f))
}

private fun DrawScope.drawWingedSword(c: Offset, r: Float, blade: Color, wings: Color) {
    drawTwinWings(Offset(c.x, c.y - r * 0.06f), r * 0.92f, wings, blade)
    drawTiltedSword(c, r * 0.84f, blade, wings)
}

private fun DrawScope.drawLantern(c: Offset, r: Float, body: Color, glow: Color) {
    drawRoundRect(body, Offset(c.x - r * 0.56f, c.y - r * 0.58f), Size(r * 1.12f, r * 1.24f), CornerRadius(r * 0.42f))
    drawCircle(glow, r * 0.32f, Offset(c.x, c.y + r * 0.04f))
    drawLine(Color.Black.copy(alpha = 0.65f), Offset(c.x - r * 0.44f, c.y - r * 0.62f), Offset(c.x + r * 0.44f, c.y - r * 0.62f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
}

private fun DrawScope.drawTorch(c: Offset, r: Float, flame: Color, core: Color) {
    drawLine(Color(0xFF78350F), Offset(c.x, c.y + r * 0.08f), Offset(c.x, c.y + r * 0.92f), strokeWidth = r * 0.28f, cap = StrokeCap.Round)
    drawFireball(Offset(c.x, c.y - r * 0.32f), r * 0.62f, flame, core)
}

private fun DrawScope.drawThreeFireflies(c: Offset, r: Float, yellow: Color, green: Color) {
    drawCircle(yellow, r * 0.28f, Offset(c.x, c.y - r * 0.52f))
    drawCircle(green, r * 0.24f, Offset(c.x - r * 0.52f, c.y + r * 0.32f))
    drawCircle(yellow, r * 0.24f, Offset(c.x + r * 0.52f, c.y + r * 0.28f))
}

private fun DrawScope.drawEyedFireball(c: Offset, r: Float, fire: Color, eye: Color) {
    drawFireball(c, r, fire, eye)
    drawCircle(Color.Black, r * 0.16f, Offset(c.x, c.y + r * 0.24f))
}

private fun DrawScope.drawSpiralMask(c: Offset, r: Float, mask: Color, hole: Color) {
    drawOval(mask, Offset(c.x - r * 0.78f, c.y - r * 0.92f), Size(r * 1.56f, r * 1.84f))
    drawSpiral(c, r * 0.62f, hole, hole)
    drawCircle(hole, r * 0.18f, Offset(c.x + r * 0.2f, c.y - r * 0.16f))
}

private fun DrawScope.drawMangekyou(c: Offset, r: Float, red: Color, purple: Color) {
    drawCircle(red, r * 0.88f, c)
    for (i in 0..2) {
        rotate(i * 120f, pivot = c) {
            drawOval(purple, Offset(c.x - r * 0.2f, c.y - r * 0.76f), Size(r * 0.4f, r * 0.76f))
        }
    }
    drawCircle(Color.Black, r * 0.16f, c)
}

private fun DrawScope.drawGunbaiFan(c: Offset, r: Float, wood: Color, trim: Color) {
    drawOval(wood, Offset(c.x - r * 0.68f, c.y - r * 0.92f), Size(r * 1.36f, r * 1.36f))
    drawOval(trim, Offset(c.x - r * 0.68f, c.y - r * 0.92f), Size(r * 1.36f, r * 1.36f), style = Stroke(width = r * 0.14f))
    drawLine(wood, Offset(c.x, c.y + r * 0.42f), Offset(c.x, c.y + r * 0.96f), strokeWidth = r * 0.24f, cap = StrokeCap.Round)
}

private fun DrawScope.drawRinnegan(c: Offset, r: Float, main: Color, dark: Color) {
    drawCircle(main, r * 0.88f, c)
    drawCircle(dark, r * 0.88f, c, style = Stroke(width = r * 0.12f))
    drawCircle(dark, r * 0.56f, c, style = Stroke(width = r * 0.1f))
    drawCircle(dark, r * 0.28f, c, style = Stroke(width = r * 0.1f))
    drawCircle(dark, r * 0.1f, c)
}

private fun DrawScope.drawClosedSharingan(c: Offset, r: Float, red: Color, scar: Color) {
    drawSharingan(c, r * 0.82f, red, Color.Black)
    drawLine(scar, Offset(c.x - r * 0.16f, c.y - r * 0.96f), Offset(c.x + r * 0.16f, c.y + r * 0.96f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSusanooShuriken(c: Offset, r: Float, main: Color, core: Color) {
    drawShuriken(c, r, main, core)
    drawCircle(main, r * 0.55f, c, style = Stroke(width = r * 0.1f))
}

private fun DrawScope.drawSprout(c: Offset, r: Float, leaf: Color, stem: Color) {
    drawLine(stem, Offset(c.x, c.y + r * 0.86f), Offset(c.x, c.y - r * 0.2f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
    drawOval(leaf, Offset(c.x - r * 0.78f, c.y - r * 0.62f), Size(r * 0.72f, r * 0.44f))
    drawOval(leaf, Offset(c.x + r * 0.06f, c.y - r * 0.62f), Size(r * 0.72f, r * 0.44f))
}

private fun DrawScope.drawBuddhaSilhouette(c: Offset, r: Float, wood: Color, gold: Color) {
    for (i in 0..8) {
        val ang = -PI.toFloat() * 0.92f + i * (PI.toFloat() * 0.84f / 8f)
        drawLine(gold, Offset(c.x, c.y + r * 0.12f), Offset(c.x + cos(ang) * r * 0.98f, c.y + r * 0.12f + sin(ang) * r * 0.98f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
    }
    drawCircle(wood, r * 0.34f, Offset(c.x, c.y - r * 0.14f))
    drawRoundRect(wood, Offset(c.x - r * 0.42f, c.y + r * 0.18f), Size(r * 0.84f, r * 0.62f), CornerRadius(r * 0.2f))
}

private fun DrawScope.drawSmilingMask(c: Offset, r: Float, white: Color, dark: Color) {
    drawCircle(white, r * 0.8f, c)
    drawCircle(dark, r * 0.14f, Offset(c.x - r * 0.28f, c.y - r * 0.2f))
    drawCircle(dark, r * 0.14f, Offset(c.x + r * 0.28f, c.y - r * 0.2f))
    drawArc(dark, 15f, 150f, false, Offset(c.x - r * 0.48f, c.y - r * 0.1f), Size(r * 0.96f, r * 0.64f), style = Stroke(width = r * 0.16f, cap = StrokeCap.Round))
}

private fun DrawScope.drawDemonHorns(c: Offset, r: Float, red: Color, dark: Color) {
    val lh = Path().apply { moveTo(c.x - r * 0.26f, c.y + r * 0.65f); quadraticTo(c.x - r * 0.95f, c.y + r * 0.15f, c.x - r * 0.56f, c.y - r * 0.88f); quadraticTo(c.x - r * 0.3f, c.y - r * 0.1f, c.x - r * 0.08f, c.y + r * 0.48f); close() }
    val rh = Path().apply { moveTo(c.x + r * 0.26f, c.y + r * 0.65f); quadraticTo(c.x + r * 0.95f, c.y + r * 0.15f, c.x + r * 0.56f, c.y - r * 0.88f); quadraticTo(c.x + r * 0.3f, c.y - r * 0.1f, c.x + r * 0.08f, c.y + r * 0.48f); close() }
    drawPath(lh, red); drawPath(rh, red)
    drawPath(lh, dark, style = Stroke(width = r * 0.08f)); drawPath(rh, dark, style = Stroke(width = r * 0.08f))
}

private fun DrawScope.drawOpenBook(c: Offset, r: Float, cover: Color, gold: Color) {
    drawRoundRect(cover, Offset(c.x - r * 0.92f, c.y - r * 0.6f), Size(r * 0.9f, r * 1.2f), CornerRadius(r * 0.1f))
    drawRoundRect(cover, Offset(c.x + r * 0.02f, c.y - r * 0.6f), Size(r * 0.9f, r * 1.2f), CornerRadius(r * 0.1f))
    drawLine(gold, Offset(c.x, c.y - r * 0.62f), Offset(c.x, c.y + r * 0.62f), strokeWidth = r * 0.16f)
    drawLine(gold, Offset(c.x - r * 0.68f, c.y - r * 0.2f), Offset(c.x - r * 0.22f, c.y - r * 0.2f), strokeWidth = r * 0.1f)
    drawLine(gold, Offset(c.x + r * 0.22f, c.y - r * 0.2f), Offset(c.x + r * 0.68f, c.y - r * 0.2f), strokeWidth = r * 0.1f)
}
