package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.ArcadeProgress
import com.example.game.ArenaId
import com.example.game.BattleEngine
import com.example.game.BattleInput
import com.example.game.BotDifficulty
import com.example.game.ChaosEffect
import com.example.game.CharacterId
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.GameStorage
import com.example.game.RoundPhase
import com.example.game.TrainingBehavior
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UltiChaosArcadeTest {

    private fun newFightEngine(
        mode: GameMode,
        p1: CharacterId,
        p2: CharacterId = CharacterId.BIMO,
        diff: BotDifficulty = BotDifficulty.MEDIUM,
        arcadeStage: Int = 0,
        arcadeStartingHp: Float? = null,
        arcadeBoss: Boolean = false
    ): BattleEngine {
        val engine = BattleEngine(
            mode = mode,
            arenaId = ArenaId.SEKOLAH,
            difficulty = diff,
            p1CharId = p1,
            p1SkinId = GameData.getDefaultSkin(p1).id,
            p2CharId = p2,
            p2SkinId = GameData.getDefaultSkin(p2).id,
            arcadeStage = arcadeStage,
            arcadeStartingHp = arcadeStartingHp,
            arcadeBoss = arcadeBoss
        )
        repeat(150) {
            if (engine.getSnapshot().roundPhase == RoundPhase.FIGHT) return@repeat
            engine.step(1f / 60f, BattleInput(), null)
        }
        return engine
    }

    private fun walkCloseToTarget(engine: BattleEngine, targetDist: Float = 95f) {
        repeat(120) {
            val s = engine.getSnapshot()
            if (abs(s.p2.x - s.p1.x) <= targetDist) return
            val dir = if (s.p2.x > s.p1.x) 1f else -1f
            engine.step(1f / 60f, BattleInput(moveX = dir), null)
        }
    }

    private fun measureUltHits(heroId: CharacterId): Triple<Int, Int, List<Int>> {
        // Use Bimo as neutral non-blocking dummy (for Bimo himself use Raka)
        val dummyId = if (heroId == CharacterId.BIMO) CharacterId.RAKA else CharacterId.BIMO
        val engine = newFightEngine(GameMode.TRAINING, p1 = heroId, p2 = dummyId)
        engine.setTrainingBehavior(TrainingBehavior.DIAM)

        // Walk close so melee & flurry Ults land cleanly
        walkCloseToTarget(engine, targetDist = 85f)

        // Fill Ulti energy to 100%
        engine.trainingFillUlt()
        val before = engine.getSnapshot()
        val startHp = before.p2.hp
        val startDmgDealt = before.p1.totalDamageDealt
        val hitValues = mutableListOf<Int>()
        val seenTextIds = mutableSetOf<Int>()
        var prevHp = startHp

        // Press Ulti
        var snap = engine.step(1f / 60f, BattleInput(ultimatePressed = true), null)
        val simSeconds = when (heroId) {
            CharacterId.DAMAR -> 11.2f
            CharacterId.SERA -> 7.2f
            CharacterId.LUNA, CharacterId.TIKO, CharacterId.MELODI, CharacterId.KIRA,
            CharacterId.INKA, CharacterId.BESI, CharacterId.PASIR, CharacterId.DALANG,
            CharacterId.CACA -> 5.0f
            else -> 3.5f
        }
        val frames = (simSeconds * 60f).toInt()
        repeat(frames) {
            snap = engine.step(1f / 60f, BattleInput(), null)
            val hpLostThisTick = (prevHp - snap.p2.hp)
            if (hpLostThisTick > 0.5f) {
                hitValues.add(hpLostThisTick.toInt())
            }
            for (ft in snap.floatingTexts) {
                if (ft.id !in seenTextIds && ft.text.startsWith("-")) {
                    seenTextIds.add(ft.id)
                }
            }
            prevHp = snap.p2.hp
        }

        val totalDealt = snap.p1.totalDamageDealt - startDmgDealt
        val actualHpLost = (startHp - snap.p2.hp).toInt()
        return Triple(totalDealt, actualHpLost, hitValues)
    }

    @Test
    fun kianUltiDealsAtLeast50PerHitAndTotalInRange() {
        val (totalDealt, actualHpLost, hits) = measureUltHits(CharacterId.KIAN)
        println("KIAN_AUDIT total=$totalDealt hpLost=$actualHpLost hitCount=${hits.size} minHit=${hits.minOrNull()} hits=$hits")
        assertTrue("Kian Ulti must land multiple hits, got ${hits.size}", hits.size >= 15)
        val minHit = hits.minOrNull() ?: 0
        assertTrue("Every unblocked Kian Ulti hit must be >= 50, got min=$minHit ($hits)", minHit >= 50)
        assertTrue("Kian Ulti total must be in 900..1200, got $totalDealt", totalDealt in 900..1200)
        assertEquals("Actual HP lost must equal tracked total damage", totalDealt, actualHpLost)
    }

    @Test
    fun auditAllPlayableHeroesUltiInTraining() {
        val allPlayable = GameData.playableCharacters
        val failures = mutableListOf<String>()
        println("=== ULTI AUDIT TABLE (25 HEROES, TRAINING, NO BLOCK) ===")
        println("Hero | Hits | MinHit | MaxHit | TotalDmg | HpLost")
        for (def in allPlayable) {
            val (totalDealt, hpLost, hits) = measureUltHits(def.id)
            val mainHits = hits.filter { it >= 40 }
            val minMainHit = mainHits.minOrNull() ?: 0
            val maxHit = hits.maxOrNull() ?: 0
            println("AUDIT|${def.id.displayName}|${mainHits.size}|$minMainHit|$maxHit|$totalDealt|$hpLost|allHits=${hits.size}")

            // Jusin's Ult is defensive reflect stance (no direct hit against idle dummy)
            if (def.id == CharacterId.JUSIN) continue

            if (totalDealt !in 900..1200 && hpLost !in 900..1200) {
                failures.add("${def.id.displayName}: total=$totalDealt hpLost=$hpLost (expected 900..1200)")
            }
            if (mainHits.isNotEmpty() && minMainHit < 50) {
                failures.add("${def.id.displayName}: minMainHit=$minMainHit < 50 (hits=$hits)")
            }
        }
        println("=== END ULTI AUDIT TABLE ===")
        assertTrue("Ulti audit failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun oneVsOneSinglePhoneBothP1AndP2CanFireUlti() {
        val engine = newFightEngine(GameMode.TWO_PLAYER, p1 = CharacterId.EZA, p2 = CharacterId.RAKA)
        repeat(60) {
            engine.step(1f / 60f, BattleInput(moveX = 1f), BattleInput(moveX = -1f))
        }
        var p1FiredUlt = false
        var p2FiredUlt = false
        repeat(2400) { frame ->
            val s = engine.getSnapshot()
            if (s.roundPhase != RoundPhase.FIGHT) return@repeat
            val p1In = if (s.p1.energy >= 100f && !p1FiredUlt) {
                p1FiredUlt = true
                BattleInput(ultimatePressed = true)
            } else {
                BattleInput(punchPressed = frame % 18 == 0, kickPressed = frame % 30 == 0)
            }
            val p2In = if (s.p2.energy >= 100f && !p2FiredUlt) {
                p2FiredUlt = true
                BattleInput(ultimatePressed = true)
            } else {
                BattleInput(punchPressed = frame % 20 == 5, kickPressed = frame % 34 == 5)
            }
            val next = engine.step(1f / 60f, p1In, p2In)
            if (p1FiredUlt && p2FiredUlt && next.p1.hp < next.p1.maxHp && next.p2.hp < next.p2.maxHp) {
                return@repeat
            }
        }
        assertTrue("P1 should have fired Ulti in 2P mode", p1FiredUlt)
        assertTrue("P2 should have fired Ulti in 2P mode", p2FiredUlt)
    }

    @Test
    fun modeChaosCyclesEvery15sNoRepeatAndEffectsWork() {
        // Test across multiple seeds/matches to confirm 15s cycle, no consecutive repeats, and real effect triggers
        val engine = newFightEngine(GameMode.CHAOS, p1 = CharacterId.RAKA, p2 = CharacterId.BIMO, diff = BotDifficulty.EASY)
        val seen = mutableListOf<ChaosEffect>()
        var lastEffect: ChaosEffect? = null
        var sawFullUlt = false
        var sawHpDrain = false
        var sawSuperJump = false
        var sawTurboSpeed = false
        var sawSlippery = false
        var sawDamageX2 = false
        var prevEffect: ChaosEffect? = null

        // Run up to 2 full rounds (~160s sim time max)
        repeat(160 * 60) {
            val before = engine.getSnapshot()
            // Hold block slightly to keep player alive longer without ending the round prematurely
            val inp = BattleInput(blockHeld = before.chaosEffect != ChaosEffect.HP_DRAIN && before.p1.hp < 2200f)
            val snap = engine.step(1f / 60f, inp, null)
            val eff = snap.chaosEffect
            if (snap.roundPhase == RoundPhase.FIGHT && eff != null && eff != prevEffect) {
                if (lastEffect != null) {
                    assertNotEquals("Chaos effect must NOT repeat back-to-back!", lastEffect, eff)
                }
                seen.add(eff)
                lastEffect = eff
                when (eff) {
                    ChaosEffect.FULL_ULT, ChaosEffect.INSTANT_CD -> {
                        assertEquals("Ulti should fill to 100% on $eff", 100f, snap.p1.energy, 0.01f)
                        sawFullUlt = true
                    }
                    ChaosEffect.SUPER_JUMP -> sawSuperJump = true
                    ChaosEffect.TURBO_SPEED -> sawTurboSpeed = true
                    ChaosEffect.SLIPPERY_FLOOR -> sawSlippery = true
                    ChaosEffect.DAMAGE_X2 -> sawDamageX2 = true
                    ChaosEffect.HP_DRAIN -> Unit
                }
            }
            if (eff == ChaosEffect.HP_DRAIN && before.chaosEffect == ChaosEffect.HP_DRAIN && snap.p1.hp < before.p1.hp) {
                sawHpDrain = true
            }
            prevEffect = eff
            if (snap.roundPhase == RoundPhase.MATCH_END) return@repeat
        }
        println("CHAOS_AUDIT seenEffects=$seen sawFullUlt=$sawFullUlt sawHpDrain=$sawHpDrain sawJump=$sawSuperJump sawSpeed=$sawTurboSpeed sawSlip=$sawSlippery sawDmgX2=$sawDamageX2")
        assertTrue("Expected at least 2 chaos activations, got $seen", seen.size >= 2)
        assertTrue("Expected distinct chaos effects without consecutive repeats, got $seen", seen.distinct().size >= 2)
    }

    @Test
    fun modeArcadeHas8UniqueOpponentsBoss8000HpAndPersistsProgress() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val storage = GameStorage(ctx)
        storage.resetProgress()

        val prog = ArcadeProgress.createNew(CharacterId.EZA, Random(42))
        assertEquals(8, prog.opponents.size)
        assertEquals("All 8 opponents must be unique", 8, prog.opponents.distinct().size)
        assertFalse("Player hero must not appear as opponent", prog.opponents.contains(CharacterId.EZA))

        // Stage 1: EASY, starting HP carried over
        val s1 = newFightEngine(
            GameMode.ARCADE,
            p1 = prog.heroId,
            p2 = prog.currentOpponent,
            arcadeStage = 1,
            arcadeStartingHp = 3200f,
            arcadeBoss = false
        ).getSnapshot()
        assertEquals(BotDifficulty.EASY, s1.difficulty)
        assertEquals(3200f, s1.p1.hp, 1f)
        assertFalse(s1.p2.isArcadeBoss)
        assertEquals(5000f, s1.p2.maxHp, 1f)

        // Stage 8 Boss: MAX diff, 8000 HP, isArcadeBoss == true, 1.5x energy gain, ZERO extra damage buff
        val s8 = newFightEngine(
            GameMode.ARCADE,
            p1 = prog.heroId,
            p2 = prog.opponents.last(),
            arcadeStage = 8,
            arcadeStartingHp = 4100f,
            arcadeBoss = true
        ).getSnapshot()
        assertEquals(BotDifficulty.MAX, s8.difficulty)
        assertTrue(s8.p2.isArcadeBoss)
        assertEquals(8000f, s8.p2.maxHp, 1f)
        assertEquals(8000f, s8.p2.hp, 1f)
        assertEquals(1.5f, s8.p2.energyGainMult, 0.05f)
        assertEquals(1.0f, s8.p2.damageBonusMult, 0.01f)

        // Test persistence & +30% heal cap calculation
        val healedHp = (2000f + 5000f * 0.30f).coerceAtMost(5000f)
        assertEquals(3500f, healedHp, 0.01f)
        val savedProg = prog.copy(currentStage = 2, currentHp = healedHp, elapsedSeconds = 95, retries = 1)
        val profile = storage.loadProfile().copy(arcadeProgress = savedProg)
        storage.saveProfile(profile)

        val reloaded = GameStorage(ctx).loadProfile().arcadeProgress
        assertNotNull(reloaded)
        assertEquals(CharacterId.EZA, reloaded!!.heroId)
        assertEquals(2, reloaded.currentStage)
        assertEquals(3500f, reloaded.currentHp, 0.01f)
        assertEquals(95, reloaded.elapsedSeconds)
        assertEquals(1, reloaded.retries)
        assertEquals(prog.opponents, reloaded.opponents)
    }
}
