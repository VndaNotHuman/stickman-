package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.CharacterId
import com.example.game.CustomUiConfig
import com.example.game.CustomUiPreset
import com.example.game.GameData
import com.example.game.GameStorage
import com.example.game.HeroBadge
import com.example.game.HeroFilter
import com.example.game.HeroGuideData
import com.example.game.UiPos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiFeaturesTest {

    @Test
    fun customUiPresetsAndPersistenceWorkCorrectly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val storage = GameStorage(ctx)
        storage.resetProgress()

        // Exactly 3 presets with required Indonesian names
        val presets = CustomUiPreset.entries
        assertEquals(3, presets.size)
        assertEquals(listOf("Standar", "Jempol Kanan", "Minimalis"), presets.map { it.label })

        // Alpha cannot be completely invisible (min 0.25f)
        val clamped = CustomUiConfig(alpha = 0.0f, scale = 0.1f).clamped()
        assertEquals(CustomUiConfig.MIN_ALPHA, clamped.alpha, 0.001f)
        assertEquals(CustomUiConfig.MIN_SCALE, clamped.scale, 0.001f)

        // Custom moved 1P & 2P positions + alpha + scale persist across save/load
        val custom = CustomUiConfig.fromPreset(CustomUiPreset.JEMPOL_KANAN).copy(
            alpha = 0.62f,
            scale = 1.18f,
            positions1P = CustomUiConfig.defaultPositions1P(CustomUiPreset.JEMPOL_KANAN) + ("punch" to UiPos(0.75f, 0.60f)),
            positions2P = CustomUiConfig.defaultPositions2P(CustomUiPreset.JEMPOL_KANAN) + ("p2_ult" to UiPos(0.88f, 0.50f))
        )
        val baseProfile = storage.loadProfile()
        storage.saveProfile(baseProfile.copy(customUi = custom))

        val reloaded = GameStorage(ctx).loadProfile().customUi
        assertEquals(CustomUiPreset.JEMPOL_KANAN, reloaded.preset)
        assertEquals(0.62f, reloaded.alpha, 0.001f)
        assertEquals(1.18f, reloaded.scale, 0.001f)
        assertEquals(0.75f, reloaded.pos1P("punch").nx, 0.001f)
        assertEquals(0.60f, reloaded.pos1P("punch").ny, 0.001f)
        assertEquals(0.88f, reloaded.pos2P("p2_ult").nx, 0.001f)
        assertEquals(0.50f, reloaded.pos2P("p2_ult").ny, 0.001f)

        // Minimalis preset is smaller and more transparent than Standar
        val std = CustomUiConfig.fromPreset(CustomUiPreset.STANDAR)
        val mini = CustomUiConfig.fromPreset(CustomUiPreset.MINIMALIS)
        assertTrue(mini.alpha < std.alpha)
        assertTrue(mini.scale < std.scale)
    }

    @Test
    fun randomHeroAvoidsImmediateRepeatAndProducesVariety() {
        val pool = GameData.playableCharacters.map { it.id }
        val rng = Random(42)
        var current = CharacterId.EZA
        val seen = mutableSetOf<CharacterId>()
        repeat(20) {
            val next = HeroGuideData.pickRandomHero(pool, current, rng)
            assertNotEquals("Random hero should not pick same hero twice in a row", current, next)
            seen.add(next)
            current = next
        }
        assertTrue("Expected variety of heroes from random picker, got ${seen.size}", seen.size >= 5)
    }

    @Test
    fun heroInfoReflectsLiveStatsPassivesCombosAndSintaUlt() {
        val sinta = HeroGuideData.getInfo(CharacterId.SINTA)
        assertEquals(5000, sinta.stats.hp)
        assertTrue("Sinta ult should show 1050 total damage", sinta.ultDamageText.contains("1050"))
        assertTrue(sinta.combos.size >= 2)
        assertTrue(sinta.strongAgainst.isNotBlank() && sinta.weakAgainst.isNotBlank())

        val bimo = HeroGuideData.getInfo(CharacterId.BIMO)
        assertEquals("Kulit Rimbun", bimo.passiveName)
        assertEquals(5000, bimo.stats.hp)
        assertTrue(bimo.stats.punchDamage in 10..30)
        assertTrue(bimo.combos.size >= 2)

        val gilang = HeroGuideData.getInfo(CharacterId.GILANG)
        assertEquals("Deru Angin", gilang.passiveName)
        assertEquals("Jarak Dekat", gilang.rangeLabel)

        val kian = HeroGuideData.getInfo(CharacterId.KIAN)
        assertEquals("Tinju Momentum", kian.passiveName)
        assertTrue(kian.stats.defensePct >= 60)

        // All playable heroes have valid non-empty info entries
        GameData.playableCharacters.forEach { def ->
            val info = HeroGuideData.getInfo(def.id)
            assertEquals(5000, info.stats.hp)
            assertTrue(info.combos.size in 2..3)
            assertTrue(info.strongAgainst.isNotBlank())
            assertTrue(info.weakAgainst.isNotBlank())
        }
    }

    @Test
    fun filtersFavoritesPersistenceAndBadgesWork() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val storage = GameStorage(ctx)
        storage.resetProgress()

        val favs = setOf(CharacterId.SINTA, CharacterId.MORVA)
        storage.saveProfile(storage.loadProfile().copy(favoriteChars = favs))
        val loadedFavs = GameStorage(ctx).loadProfile().favoriteChars
        assertEquals(favs, loadedFavs)

        val sortedAll = HeroGuideData.filterAndSort(GameData.playableCharacters, HeroFilter.SEMUA, loadedFavs)
        assertTrue("Favorites must sort first", loadedFavs.contains(sortedAll[0].id))
        assertTrue("Favorites must sort first", loadedFavs.contains(sortedAll[1].id))

        val melee = HeroGuideData.filterAndSort(GameData.playableCharacters, HeroFilter.JARAK_DEKAT, emptySet())
        assertTrue(melee.isNotEmpty())
        assertTrue(melee.any { it.id == CharacterId.BIMO })
        assertTrue(melee.none { it.id == CharacterId.SINTA })

        val ranged = HeroGuideData.filterAndSort(GameData.playableCharacters, HeroFilter.JARAK_JAUH, emptySet())
        assertTrue(ranged.isNotEmpty())
        assertTrue(ranged.any { it.id == CharacterId.SINTA })

        val beginner = HeroGuideData.filterAndSort(GameData.playableCharacters, HeroFilter.PEMULA, emptySet())
        assertTrue(beginner.isNotEmpty())

        // Badges present and accurate
        assertEquals(HeroBadge.BARU, HeroGuideData.badgeOf(CharacterId.MORVA))
        assertEquals(HeroBadge.BARU, HeroGuideData.badgeOf(CharacterId.JUSIN))
        assertEquals(HeroBadge.BARU, HeroGuideData.badgeOf(CharacterId.SERA))
        assertEquals(HeroBadge.BARU, HeroGuideData.badgeOf(CharacterId.DAMAR))
        assertEquals(HeroBadge.DIUBAH, HeroGuideData.badgeOf(CharacterId.SINTA))
        assertEquals(HeroBadge.DIUBAH, HeroGuideData.badgeOf(CharacterId.BIMO))
        assertEquals(HeroBadge.DIUBAH, HeroGuideData.badgeOf(CharacterId.GILANG))
        assertEquals(HeroBadge.DIUBAH, HeroGuideData.badgeOf(CharacterId.KIAN))
    }
}
