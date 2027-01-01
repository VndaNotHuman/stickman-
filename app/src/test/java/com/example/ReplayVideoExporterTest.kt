package com.example

import com.example.game.ArenaId
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.ReplayFighterFrame
import com.example.game.ReplayFrame
import com.example.game.ReplayRecord
import com.example.game.ReplayVideoExporter
import com.example.game.buildReplaySnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReplayVideoExporterTest {

    private fun sampleReplay(
        hero: CharacterId = CharacterId.KIAN,
        date: String = "2027-01-01"
    ) = ReplayRecord(
        id = "rep_test_1",
        title = "${hero.displayName} vs Raka",
        date = date,
        arenaId = ArenaId.SEKOLAH,
        p1Char = hero,
        p2Char = CharacterId.RAKA,
        winnerName = hero.displayName,
        durationSec = 10,
        frames = listOf(
            ReplayFrame(
                t = 0f,
                p1 = ReplayFighterFrame(280f, 0f, 5000f, 5000f, 0f, 1, FighterAction.IDLE, charId = hero),
                p2 = ReplayFighterFrame(700f, 0f, 5000f, 5000f, 0f, -1, FighterAction.IDLE, charId = CharacterId.RAKA)
            ),
            ReplayFrame(
                t = 5f,
                p1 = ReplayFighterFrame(420f, 0f, 4500f, 5000f, 50f, 1, FighterAction.PUNCH, charId = hero),
                p2 = ReplayFighterFrame(560f, 0f, 4200f, 5000f, 40f, -1, FighterAction.HIT, charId = CharacterId.RAKA),
                banner = "K.O."
            )
        )
    )

    @Test
    fun buildFileNameMatchesHeroAndDateSpec() {
        assertEquals("replay_kian_2027-01-01.mp4", ReplayVideoExporter.buildFileName(sampleReplay()))
        assertEquals(
            "replay_bayangan_eza_2027-01-01.mp4",
            ReplayVideoExporter.buildFileName(sampleReplay(CharacterId.BAYANGAN_EZA, "2027-01-01"))
        )
        // Invalid date string safely falls back to YYYY-MM-DD
        val fallback = ReplayVideoExporter.buildFileName(sampleReplay(CharacterId.EZA, "invalid/date"))
        assertTrue("Expected safe YYYY-MM-DD filename, got $fallback", Regex("^replay_eza_\\d{4}-\\d{2}-\\d{2}\\.mp4$").matches(fallback))
    }

    @Test
    fun resolutionFpsAndFrameCountMatchSpec() {
        assertEquals(1280, ReplayVideoExporter.VIDEO_WIDTH)
        assertEquals(720, ReplayVideoExporter.VIDEO_HEIGHT)
        assertEquals(30, ReplayVideoExporter.VIDEO_FPS)
        assertEquals(300, ReplayVideoExporter.computeFrameCount(10f))
        assertEquals(15, ReplayVideoExporter.computeFrameCount(0.2f)) // clamped >= 0.5s
    }

    @Test
    fun rgbToYuvStaysInRangeForExtremes() {
        val (yBlack, uBlack, vBlack) = ReplayVideoExporter.rgbToYuv(0, 0, 0)
        assertEquals(16, yBlack)
        assertEquals(128, uBlack)
        assertEquals(128, vBlack)

        val (yWhite, uWhite, vWhite) = ReplayVideoExporter.rgbToYuv(255, 255, 255)
        assertEquals(235, yWhite)
        assertEquals(128, uWhite)
        assertEquals(128, vWhite)

        val (yRed, uRed, vRed) = ReplayVideoExporter.rgbToYuv(255, 0, 0)
        assertTrue(yRed in 0..255 && uRed in 0..255 && vRed in 0..255)
        assertTrue("Red must produce high V chroma", vRed > 200)
    }

    @Test
    fun buildReplaySnapshotReconstructsPersistedReplayFrames() {
        val rep = sampleReplay()
        val s0 = buildReplaySnapshot(rep, null, 0f, 0f)
        assertNotNull(s0)
        assertEquals(CharacterId.KIAN, s0!!.p1.characterId)
        assertEquals(5000f, s0.p1.hp, 0.1f)

        val s5 = buildReplaySnapshot(rep, null, 5.2f, 5.2f)
        assertNotNull(s5)
        assertEquals(420f, s5!!.p1.x, 0.1f)
        assertEquals("K.O.", s5.bannerText)
    }
}
