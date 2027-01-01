package com.example

import android.content.Context
import com.example.game.ArenaId
import com.example.game.BattleEngine
import com.example.game.BattleInput
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.GameStorage
import com.example.game.MatchResult
import com.example.game.MonsterCatalog
import com.example.game.NewEightHeroesKit
import com.example.game.TrainingBehavior
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BalanceAndTournamentTest {

    @Test
    fun allPlayableHeroesHave5000HpAndNoCollabHeroesExist() {
        val removed = setOf("NARUTO", "SASUKE", "SAKURA", "OBITO", "MADARA", "KAKASHI", "HASHIRAMA")
        val allNames = CharacterId.entries.map { it.name }.toSet()
        for (name in removed) {
            assertFalse("Collab hero $name should be deleted", name in allNames)
        }
        assertTrue(CharacterId.JUSIN in CharacterId.entries)
        assertTrue(CharacterId.MORVA in CharacterId.entries)
        assertTrue(CharacterId.SERA in CharacterId.entries)
        assertTrue(CharacterId.DAMAR in CharacterId.entries)
        assertTrue(CharacterId.BAYANGAN_EZA in CharacterId.entries)
        assertTrue(CharacterId.KEPALA_SEKOLAH_IBLIS in CharacterId.entries)
        assertTrue(MonsterCatalog.allMonsters.size >= 50)

        for (hero in GameData.playableCharacters) {
            assertEquals("Hero ${hero.id} maxHp must be 5000", 5000, hero.maxHp)
        }
    }

    @Test
    fun oldSaveWithRemovedCollabHeroFallsBackSafely() {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = ctx.getSharedPreferences("stickman_roh_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .clear()
            .putString("selected_character", "NARUTO")
            .putStringSet("secret_chars", setOf("MADARA", "BAYANGAN_EZA"))
            .commit()

        val profile = GameStorage(ctx).loadProfile()
        assertEquals(CharacterId.EZA, profile.selectedCharacter)
        assertTrue(CharacterId.BAYANGAN_EZA in profile.unlockedSecretChars)
    }

    @Test
    fun multiHitUltiCapsDefenderEnergyAt15Percent() {
        val engine = BattleEngine(
            mode = GameMode.TRAINING,
            arenaId = ArenaId.SEKOLAH,
            difficulty = BotDifficulty.EASY,
            p1CharId = CharacterId.KIAN,
            p1SkinId = GameData.getDefaultSkin(CharacterId.KIAN).id,
            p2CharId = CharacterId.BIMO,
            p2SkinId = GameData.getDefaultSkin(CharacterId.BIMO).id,
            initialTrainingBehavior = TrainingBehavior.DIAM
        )

        // Move P1 close to P2 so all 20 hits of Kian's Ulti connect
        repeat(80) {
            engine.step(0.03f, BattleInput(moveX = 1f), null)
            val s = engine.getSnapshot()
            if (kotlin.math.abs(s.p2.x - s.p1.x) < 120f) return@repeat
        }
        engine.trainingFillUlt()
        val startHp = engine.getSnapshot().p2.hp
        val startEnergy = engine.getSnapshot().p2.energy

        // Trigger Ulti
        engine.step(0.02f, BattleInput(ultimatePressed = true), null)
        var maxDefenderEnergy = startEnergy
        repeat(150) {
            val s = engine.step(0.02f, BattleInput(), null)
            if (s.p2.energy > maxDefenderEnergy) maxDefenderEnergy = s.p2.energy
        }

        val endSnap = engine.getSnapshot()
        assertTrue("Expected P2 to take damage from Kian Ulti", endSnap.p2.hp < startHp)
        assertTrue(
            "Defender energy gained from single multi-hit Ulti must be <= 15%, got ${maxDefenderEnergy - startEnergy}",
            (maxDefenderEnergy - startEnergy) <= 15.01f
        )
    }

    @Test
    fun basicHitTriggersFlashFloatingTextAndScreenShake() {
        val engine = BattleEngine(
            mode = GameMode.TRAINING,
            arenaId = ArenaId.SEKOLAH,
            difficulty = BotDifficulty.EASY,
            p1CharId = CharacterId.EZA,
            p1SkinId = GameData.getDefaultSkin(CharacterId.EZA).id,
            p2CharId = CharacterId.RAKA,
            p2SkinId = GameData.getDefaultSkin(CharacterId.RAKA).id,
            initialTrainingBehavior = TrainingBehavior.DIAM
        )

        repeat(100) {
            val s = engine.step(0.03f, BattleInput(moveX = 1f), null)
            if (kotlin.math.abs(s.p2.x - s.p1.x) < 100f) return@repeat
        }
        val startHp = engine.getSnapshot().p2.hp
        engine.step(0.02f, BattleInput(punchPressed = true), null)
        var sawFlash = false
        var sawText = false
        var sawShake = false
        repeat(15) {
            val s = engine.step(0.02f, BattleInput(), null)
            if (s.p2.hitFlashTimer > 0f) sawFlash = true
            if (s.floatingTexts.isNotEmpty()) sawText = true
            if (s.screenShake > 0f) sawShake = true
        }
        assertTrue("Basic punch should damage target", engine.getSnapshot().p2.hp < startHp)
        assertTrue("Basic punch should trigger hit flash", sawFlash)
        assertTrue("Basic punch should spawn floating damage text", sawText)
        assertTrue("Basic punch should trigger light screen shake", sawShake)
    }

    @Test
    fun morvaPercentSkillsAreTunedFor5000Hp() {
        var id = 1
        val nextId = { id++ }
        val texts = mutableListOf<com.example.game.FloatingText>()
        val particles = mutableListOf<com.example.game.Particle>()
        val beams = mutableListOf<com.example.game.BeamEffect>()
        val clones = mutableListOf<com.example.game.CloneEntity>()
        val projectiles = mutableListOf<com.example.game.ArenaProjectile>()

        val morva = FighterState(
            slot = 0, team = 0, characterId = CharacterId.MORVA, skinId = "",
            auraColor = androidx.compose.ui.graphics.Color.Red,
            scarfColor = androidx.compose.ui.graphics.Color.DarkGray,
            eyeColor = androidx.compose.ui.graphics.Color.White,
            x = 200f, y = 0f, facing = 1, hp = 5000f, maxHp = 5000f
        )
        val enemy = FighterState(
            slot = 1, team = 1, characterId = CharacterId.RAKA, skinId = "",
            auraColor = androidx.compose.ui.graphics.Color.Red,
            scarfColor = androidx.compose.ui.graphics.Color.DarkGray,
            eyeColor = androidx.compose.ui.graphics.Color.White,
            x = 280f, y = 0f, facing = -1, hp = 5000f, maxHp = 5000f
        )
        val fighters = arrayOf<FighterState?>(morva, enemy, null, null)

        // Skill 1 Tangan Kubur = 4% of 5000 = 200
        NewEightHeroesKit.handleNewHeroSkill(
            slot = 0, skillSlot = 1, fighters = fighters, clones = clones,
            projectiles = projectiles, beams = beams, particles = particles,
            texts = texts, nextId = nextId
        )
        assertEquals(4800f, fighters[1]!!.hp, 1f)

        // Ult Vonis Kematian = 20% of 5000 = 1000 (no execute at 4800 HP)
        NewEightHeroesKit.handleNewHeroUltimate(
            slot = 0, fighters = fighters, clones = clones,
            projectiles = projectiles, beams = beams, particles = particles,
            texts = texts, nextId = nextId
        )
        assertEquals(3800f, fighters[1]!!.hp, 1f)

        // Execute threshold is 15% (750 HP) — at 1200 HP (24%) should NOT execute
        fighters[1] = fighters[1]!!.copy(hp = 1200f, isDead = false)
        NewEightHeroesKit.handleNewHeroUltimate(
            slot = 0, fighters = fighters, clones = clones,
            projectiles = projectiles, beams = beams, particles = particles,
            texts = texts, nextId = nextId
        )
        assertFalse(fighters[1]!!.isDead)
        assertEquals(200f, fighters[1]!!.hp, 1f)

        // At 750 HP (15%) SHOULD execute
        fighters[1] = fighters[1]!!.copy(hp = 750f, isDead = false)
        NewEightHeroesKit.handleNewHeroUltimate(
            slot = 0, fighters = fighters, clones = clones,
            projectiles = projectiles, beams = beams, particles = particles,
            texts = texts, nextId = nextId
        )
        assertTrue(fighters[1]!!.isDead)
    }

    @Test
    fun tournamentMatchResultFlagsCoverWinLoseAndFinalWin() {
        val qfWin = MatchResult(
            playerWon = true, winnerLabel = "MENANG!", mode = GameMode.TOURNAMENT,
            storyStageNumber = 0, hasNextStoryStage = false,
            p1Character = CharacterId.SINTA, p2Character = CharacterId.JUSIN,
            maxCombo = 5, totalDamage = 1000, elapsedSeconds = 20,
            coinsEarned = 0, xpEarned = 75, leveledUp = false, newLevel = 1,
            tournamentRound = 0, tournamentCanAdvance = true, tournamentFinalWin = false
        )
        assertTrue(qfWin.tournamentCanAdvance)
        assertFalse(qfWin.tournamentFinalWin)

        val lose = qfWin.copy(
            playerWon = false, winnerLabel = "KALAH",
            tournamentCanAdvance = false, tournamentFinalWin = false
        )
        assertFalse(lose.playerWon)
        assertFalse(lose.tournamentCanAdvance)

        val finalWin = qfWin.copy(
            winnerLabel = "JUARA TURNAMEN!", coinsEarned = 15000,
            tournamentRound = 2, tournamentCanAdvance = false, tournamentFinalWin = true
        )
        assertTrue(finalWin.tournamentFinalWin)
        assertFalse(finalWin.tournamentCanAdvance)
    }
}
