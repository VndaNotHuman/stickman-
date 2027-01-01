package com.example

import com.example.game.ArenaId
import com.example.game.BattleSnapshot
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.GameMode
import com.example.game.ReplayAudioBuilder
import com.example.game.ReplayFighterFrame
import com.example.game.ReplayFrame
import com.example.game.ReplayRecord
import com.example.game.ReplaySfxKind
import com.example.game.ReplaySizeFormat
import com.example.game.ReplayVideoExporter
import com.example.game.RoundPhase
import com.example.game.buildReplaySnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ReplayVideoExporterTest {

    private fun sampleFighter(
        x: Float = 300f,
        hp: Float = 5000f,
        action: FighterAction = FighterAction.IDLE,
        charId: CharacterId = CharacterId.KIAN
    ) = ReplayFighterFrame(
        x = x,
        y = 0f,
        hp = hp,
        maxHp = 5000f,
        energy = 50f,
        facing = 1,
        action = action,
        charId = charId
    )

    private fun sampleReplay(
        p1Char: CharacterId = CharacterId.KIAN,
        date: String = "2027-01-01",
        durationSec: Int = 12
    ) = ReplayRecord(
        id = "rep_test_1",
        title = "Kian vs Raka",
        date = date,
        arenaId = ArenaId.SEKOLAH,
        p1Char = p1Char,
        p2Char = CharacterId.RAKA,
        winnerName = "Kian",
        durationSec = durationSec,
        frames = listOf(
            ReplayFrame(t = 0f, p1 = sampleFighter(260f, 5000f), p2 = sampleFighter(740f, 5000f, charId = CharacterId.RAKA)),
            ReplayFrame(t = 1.5f, p1 = sampleFighter(500f, 4800f, FighterAction.PUNCH), p2 = sampleFighter(560f, 4200f, FighterAction.HIT, CharacterId.RAKA))
        )
    )

    @Test
    fun buildFileName_matchesExpectedHeroAndDateFormat() {
        assertEquals("replay_kian_2027-01-01.mp4", ReplayVideoExporter.buildFileName(sampleReplay(CharacterId.KIAN, "2027-01-01")))
        assertEquals("replay_bayangan_eza_2027-02-14.mp4", ReplayVideoExporter.buildFileName(sampleReplay(CharacterId.BAYANGAN_EZA, "2027-02-14")))
    }

    @Test
    fun buildFileName_invalidDateFallsBackToValidIsoDate() {
        val name = ReplayVideoExporter.buildFileName(sampleReplay(CharacterId.SINTA, "bad/date"))
        assertTrue("Unexpected filename: $name", name.matches(Regex("^replay_sinta_\\d{4}-\\d{2}-\\d{2}\\.mp4$")))
    }

    @Test
    fun videoSpecsAndFrameCount_areExact() {
        assertEquals(1280, ReplayVideoExporter.VIDEO_WIDTH)
        assertEquals(720, ReplayVideoExporter.VIDEO_HEIGHT)
        assertEquals(30, ReplayVideoExporter.VIDEO_FPS)
        assertEquals(300, ReplayVideoExporter.computeFrameCount(10f))
        assertEquals(15, ReplayVideoExporter.computeFrameCount(0f))
    }

    @Test
    fun sizeFormatter_usesIndonesianDecimalComma() {
        assertEquals("0,0 MB", ReplaySizeFormat.formatMb(0L))
        assertEquals("3,2 MB", ReplaySizeFormat.formatMb((3.2 * 1024 * 1024).toLong()))
        assertEquals("8,4 MB", ReplaySizeFormat.formatMb((8.4 * 1024 * 1024).toLong()))
    }

    @Test
    fun estimateTotalBytes_blendsObservedRateProperly() {
        val initial = ReplayVideoExporter.estimateTotalBytes(10f, 0L, 0, 300)
        assertTrue(initial > 1_000_000L)
        val mid = ReplayVideoExporter.estimateTotalBytes(10f, 4_000_000L, 150, 300)
        assertTrue("Expected extrapolated estimate >= 4 MB, got $mid", mid >= 4_000_000L)
    }

    @Test
    fun audioRecorder_detectsSyncedCombatEventsAndUltWindows() {
        val recorder = ReplayAudioBuilder.EventRecorder()
        val p1Base = FighterState(
            slot = 0, team = 0, characterId = CharacterId.KIAN, skinId = "default",
            auraColor = androidx.compose.ui.graphics.Color.Yellow,
            scarfColor = androidx.compose.ui.graphics.Color.Red,
            eyeColor = androidx.compose.ui.graphics.Color.White,
            x = 300f, y = 0f, facing = 1, hp = 5000f, maxHp = 5000f, energy = 50f
        )
        val p2Base = FighterState(
            slot = 1, team = 1, characterId = CharacterId.RAKA, skinId = "default",
            auraColor = androidx.compose.ui.graphics.Color.Cyan,
            scarfColor = androidx.compose.ui.graphics.Color.Blue,
            eyeColor = androidx.compose.ui.graphics.Color.White,
            x = 420f, y = 0f, facing = -1, hp = 5000f, maxHp = 5000f, energy = 50f
        )

        val snap0 = BattleSnapshot(mode = GameMode.VS_BOT, arenaId = ArenaId.SEKOLAH, difficulty = BotDifficulty.MEDIUM, p1 = p1Base, p2 = p2Base, roundPhase = RoundPhase.FIGHT, bannerText = "MULAI!")
        val snap1 = snap0.copy(bannerText = "", p1 = p1Base.copy(action = FighterAction.DASH))
        val snap2 = snap1.copy(p1 = p1Base.copy(action = FighterAction.PUNCH), p2 = p2Base.copy(hp = 4920f, hitFlashTimer = 0.1f))
        val snap3 = snap2.copy(p1 = p1Base.copy(action = FighterAction.KICK), p2 = p2Base.copy(hp = 4890f, isBlocking = true, hitFlashTimer = 0.1f))
        val snap4 = snap3.copy(p1 = p1Base.copy(action = FighterAction.SKILL), p2 = p2Base.copy(hp = 4890f, isBlocking = false, hitFlashTimer = 0f))
        val snap5 = snap4.copy(ultimateOverlayTimer = 1.0f, ultimateCasterSlot = 0, ultimateCasterChar = CharacterId.KIAN, p1 = p1Base.copy(action = FighterAction.ULTIMATE))
        val snap6 = snap5.copy(ultimateOverlayTimer = 0f, p2 = p2Base.copy(hp = 0f, isDead = true))

        listOf(snap0, snap1, snap2, snap3, snap4, snap5, snap6).forEachIndexed { i, snap ->
            // Space frames far enough apart so per-slot cooldown deduping keeps each distinct test event
            recorder.recordFrame(i * 15, 30, snap)
        }
        recorder.finish((7 * 15L * ReplayAudioBuilder.OUTPUT_SAMPLE_RATE) / 30)

        val kinds = ReplayAudioBuilder.summarizeKinds(recorder.events)
        assertTrue(kinds.contains(ReplaySfxKind.ROUND_START))
        assertTrue(kinds.contains(ReplaySfxKind.DASH))
        assertTrue(kinds.contains(ReplaySfxKind.PUNCH_HIT))
        assertTrue(kinds.contains(ReplaySfxKind.BLOCK))
        assertTrue(kinds.contains(ReplaySfxKind.SKILL_CAST))
        assertTrue(kinds.contains(ReplaySfxKind.ULT_CAST))
        assertTrue(kinds.contains(ReplaySfxKind.KO))
        assertTrue("Expected Ulti ducking window", recorder.ultWindows.isNotEmpty())

        // Mix into 44.1 kHz stereo PCM and confirm non-silent output with no clipping
        val bank = ReplayAudioBuilder.SfxBank()
        val buf = ShortArray(1024 * 2)
        ReplayAudioBuilder.mixStereoChunk(
            events = recorder.events,
            bank = bank,
            chunkStartSample = recorder.events.first { it.kind == ReplaySfxKind.PUNCH_HIT }.sampleOffset,
            chunkFrameCount = 1024,
            outInterleaved = buf
        )
        assertTrue("Mixed punch audio should not be silent", buf.any { abs(it.toInt()) > 50 })
    }

    @Test
    fun rgbToYuv_extremesStayInValidRange() {
        val (yBlack, uBlack, vBlack) = ReplayVideoExporter.rgbToYuv(0, 0, 0)
        assertEquals(16, yBlack)
        assertEquals(128, uBlack)
        assertEquals(128, vBlack)

        val (yWhite, uWhite, vWhite) = ReplayVideoExporter.rgbToYuv(255, 255, 255)
        assertEquals(235, yWhite)
        assertEquals(128, uWhite)
        assertEquals(128, vWhite)
    }

    @Test
    fun buildReplaySnapshot_reconstructsJsonFrames() {
        val replay = sampleReplay()
        val snap = buildReplaySnapshot(replay, cachedSnapshots = null, elapsed = 1.6f, animTime = 1.6f)
        assertTrue(snap != null)
        assertEquals(CharacterId.KIAN, snap!!.p1.characterId)
        assertEquals(CharacterId.RAKA, snap.p2.characterId)
        assertEquals(4200f, snap.p2.hp, 0.1f)
    }
}
