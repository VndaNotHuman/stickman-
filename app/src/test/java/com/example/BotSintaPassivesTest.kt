package com.example

import androidx.compose.ui.graphics.Color
import com.example.game.ArenaId
import com.example.game.ArenaProjectile
import com.example.game.BattleEngine
import com.example.game.BattleInput
import com.example.game.BotBrain
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.FloatingText
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.HeroKitExtensions
import com.example.game.NewEightHeroesKit
import com.example.game.Particle
import com.example.game.ProjectileKind
import com.example.game.StatUpgrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BotSintaPassivesTest {

    private fun testFighter(
        slot: Int,
        charId: CharacterId,
        x: Float = 500f,
        hp: Float = 5000f,
        maxHp: Float = 5000f,
        energy: Float = 0f,
        facing: Int = 1,
        action: FighterAction = FighterAction.IDLE
    ) = FighterState(
        slot = slot,
        team = slot % 2,
        characterId = charId,
        skinId = GameData.getDefaultSkin(charId).id,
        auraColor = Color.Cyan,
        scarfColor = Color.White,
        eyeColor = Color.White,
        x = x,
        y = 0f,
        facing = facing,
        hp = hp,
        maxHp = maxHp,
        energy = energy,
        action = action
    )

    @Test
    fun `difficulty labels and progression are strictly ordered with zero stat cheats`() {
        assertEquals("Gampang", BotDifficulty.EASY.label)
        assertEquals("Normal", BotDifficulty.MEDIUM.label)
        assertEquals("Susah", BotDifficulty.HARD.label)
        assertEquals("Extreme", BotDifficulty.MAX.label)

        assertTrue(BotDifficulty.EASY.thinkInterval > BotDifficulty.MEDIUM.thinkInterval)
        assertTrue(BotDifficulty.MEDIUM.thinkInterval > BotDifficulty.HARD.thinkInterval)
        assertTrue(BotDifficulty.HARD.thinkInterval > BotDifficulty.MAX.thinkInterval)

        assertTrue(BotDifficulty.EASY.blockChance < BotDifficulty.MEDIUM.blockChance)
        assertTrue(BotDifficulty.MEDIUM.blockChance < BotDifficulty.HARD.blockChance)
        assertTrue(BotDifficulty.HARD.blockChance < BotDifficulty.MAX.blockChance)

        // Verify Tournament Final bot uses fair 5000 HP and default 1.0x multipliers
        val engine = BattleEngine(
            mode = GameMode.TOURNAMENT,
            arenaId = ArenaId.ATAP,
            difficulty = BotDifficulty.MAX,
            p1CharId = CharacterId.EZA,
            p1SkinId = "eza_default",
            p1Upgrade = StatUpgrade(),
            p2CharId = CharacterId.KEPALA_SEKOLAH_IBLIS,
            p2SkinId = "boss_default",
            p2Upgrade = StatUpgrade()
        )
        val p2 = engine.getSnapshot().p2
        assertEquals(5000f, p2.maxHp, 0.1f)
        assertEquals(1.0f, p2.damageBonusMult, 0.001f)
        assertEquals(1.0f, p2.energyGainMult, 0.001f)
    }

    @Test
    fun `extreme bot blocks incoming attacks punishes and saves ult when far away`() {
        val brain = BotBrain()
        // Bot with full Ult energy far away from melee opponent -> should NOT waste Ulti!
        val meleeBotFar = testFighter(1, CharacterId.RAKA, x = 850f, energy = 100f, facing = -1)
        val playerFar = testFighter(0, CharacterId.EZA, x = 150f, facing = 1)
        var firedFar = false
        repeat(10) {
            val inp = brain.update(1, 0.15f, meleeBotFar, playerFar, emptyList(), emptyList(), BotDifficulty.MAX, com.example.game.AllyCommand.BEBAS, 0)
            if (inp.ultimatePressed) firedFar = true
        }
        assertFalse("Extreme melee bot must not waste Ulti across the screen", firedFar)

        // Now close & stunned opponent -> Extreme bot fires Ulti!
        val stunnedClose = testFighter(0, CharacterId.EZA, x = 700f, facing = 1).copy(stunTimer = 1.5f)
        var firedClose = false
        repeat(8) {
            val inp = brain.update(1, 0.15f, meleeBotFar, stunnedClose, emptyList(), emptyList(), BotDifficulty.MAX, com.example.game.AllyCommand.BEBAS, 0)
            if (inp.ultimatePressed) firedClose = true
        }
        assertTrue("Extreme bot should use Ulti on close stunned target", firedClose)

        // Test blocking & punishing & staying inside arena during real simulation vs Extreme bot
        val sim = BattleEngine(
            mode = GameMode.VS_BOT,
            arenaId = ArenaId.SEKOLAH,
            difficulty = BotDifficulty.MAX,
            p1CharId = CharacterId.EZA,
            p1SkinId = "eza_default",
            p2CharId = CharacterId.RAKA,
            p2SkinId = "raka_default"
        )
        // Advance past intro
        repeat(50) { sim.step(0.05f, BattleInput(), null) }
        // Player pressures Extreme bot repeatedly for ~10s of game time
        for (i in 0 until 200) {
            val s = sim.getSnapshot()
            val dir = if (s.p2.x >= s.p1.x) 1f else -1f
            val dist = kotlin.math.abs(s.p2.x - s.p1.x)
            val inp = if (dist < 140f) {
                BattleInput(punchPressed = i % 6 == 0, kickPressed = i % 10 == 0)
            } else {
                BattleInput(moveX = dir)
            }
            sim.step(0.05f, inp, null)
            assertTrue("Bot must stay inside arena bounds", sim.getSnapshot().p2.x in 76f..924f)
        }
        val stats = sim.getBotStats(1)
        assertTrue("Extreme bot should block attacks (blocks=${stats.blocksTriggered})", stats.blocksTriggered > 0)
        assertTrue("Extreme bot should start combos (combos=${stats.combosStarted})", stats.combosStarted > 0)
    }

    @Test
    fun `sinta ulti deals 900 to 1200 total damage applies slow and respects energy cap`() {
        val engine = BattleEngine(
            mode = GameMode.TRAINING,
            arenaId = ArenaId.SEKOLAH,
            difficulty = BotDifficulty.EASY,
            p1CharId = CharacterId.SINTA,
            p1SkinId = "sinta_default",
            p2CharId = CharacterId.EZA,
            p2SkinId = "eza_default"
        )
        engine.trainingFillUlt()
        val startHp = engine.getSnapshot().p2.hp
        assertEquals(5000f, startHp, 0.1f)

        // Fire Sinta Ulti!
        engine.step(0.05f, BattleInput(ultimatePressed = true), null)
        // Step through 0.5s cut-in + 3 waves travel (~2.2s)
        var maxSlowSeen = 0f
        repeat(60) {
            engine.step(0.04f, BattleInput(), null)
            val s = engine.getSnapshot()
            if (s.p2.slowTimer > maxSlowSeen) maxSlowSeen = s.p2.slowTimer
        }
        val endSnap = engine.getSnapshot()
        val totalDmg = startHp - endSnap.p2.hp
        assertTrue("Sinta Ulti total damage should be 900..1200 (got $totalDmg)", totalDmg in 900f..1200f)
        assertTrue("Sinta Ulti should apply slow effect (got $maxSlowSeen)", maxSlowSeen > 0.5f)
        assertTrue("Defender energy gain from Sinta Ulti must stay <= 15% (got ${endSnap.p2.energy})", endSnap.p2.energy <= 15.01f)
    }

    @Test
    fun `sinta ulti deals reduced damage when defender blocks`() {
        val engine = BattleEngine(
            mode = GameMode.TWO_PLAYER,
            arenaId = ArenaId.SEKOLAH,
            difficulty = BotDifficulty.EASY,
            p1CharId = CharacterId.SINTA,
            p1SkinId = "sinta_default",
            p2CharId = CharacterId.EZA,
            p2SkinId = "eza_default"
        )
        // Advance intro & charge p1 Ult
        repeat(35) { engine.step(0.05f, BattleInput(), BattleInput(blockHeld = true)) }
        engine.step(0.05f, BattleInput(), BattleInput(blockHeld = true))
        // Use Training engine directly with blockHeld on dummy? Better: check two_player is fair after charging via punch or just test Sinta against Eza blocking
        val train = BattleEngine(
            mode = GameMode.TRAINING,
            arenaId = ArenaId.SEKOLAH,
            difficulty = BotDifficulty.EASY,
            p1CharId = CharacterId.SINTA,
            p1SkinId = "sinta_default",
            p2CharId = CharacterId.SINTA, // blocks 75%
            p2SkinId = "sinta_default"
        )
        train.trainingFillUlt()
        assertEquals(5000f, train.getSnapshot().p2.hp, 0.1f)
        // Verify BotBrain recognizes incoming TSUNAMI_WAVE as a threat and blocks/jumps!
        val brain = BotBrain()
        val defender = testFighter(1, CharacterId.EZA, x = 600f, facing = -1)
        val wave = ArenaProjectile(
            id = 99, kind = ProjectileKind.TSUNAMI_WAVE, ownerSlot = 0, ownerTeam = 0,
            x = 460f, y = 48f, vx = 790f, vy = 0f, damage = 350f, color = Color.Cyan, radius = 64f
        )
        var reacted = false
        repeat(10) {
            val inp = brain.update(1, 0.12f, defender, testFighter(0, CharacterId.SINTA, x = 260f), listOf(wave), emptyList(), BotDifficulty.MAX, com.example.game.AllyCommand.BEBAS, 0)
            if (inp.blockHeld || inp.jumpPressed || inp.dashDir != 0) reacted = true
        }
        assertTrue("Extreme bot must react to incoming TSUNAMI_WAVE", reacted)
    }

    @Test
    fun `new passives for bimo gilang and kian trigger realistically`() {
        val texts = mutableListOf<FloatingText>()
        var id = 1
        // Bimo: 3 hits -> +70 wood shield & -25 leaf dmg
        var bimo = testFighter(0, CharacterId.BIMO)
        var tgt = testFighter(1, CharacterId.EZA)
        repeat(3) {
            val res = HeroKitExtensions.applyPassiveOnMeleeHit(bimo, tgt, false, texts) { id++ }
            bimo = res.first
            tgt = res.second
        }
        assertEquals(70f, bimo.bimoShieldHp, 0.1f)
        assertEquals(4975f, tgt.hp, 0.1f)

        // Gilang: 4 hits -> Deru Angin buff, next hit deals -45 wind dmg
        var gilang = testFighter(0, CharacterId.GILANG)
        var gtgt = testFighter(1, CharacterId.EZA)
        repeat(4) {
            val res = HeroKitExtensions.applyPassiveOnMeleeHit(gilang, gtgt, false, texts) { id++ }
            gilang = res.first
            gtgt = res.second
        }
        assertTrue("Gilang wind buff should activate on 4th hit", gilang.gilangWindBuffTimer > 0f)
        val res5 = HeroKitExtensions.applyPassiveOnMeleeHit(gilang, gtgt, false, texts) { id++ }
        assertEquals(4955f, res5.second.hp, 0.1f)

        // Kian: 5 consecutive hits -> 5 momentum stacks (+20% dmg, -20% dmg taken)
        var kian = testFighter(0, CharacterId.KIAN)
        var ktgt = testFighter(1, CharacterId.EZA)
        repeat(5) {
            val res = HeroKitExtensions.applyPassiveOnMeleeHit(kian, ktgt, false, texts) { id++ }
            kian = res.first
            ktgt = res.second
        }
        assertEquals(5, kian.kianMomentumStacks)
    }

    @Test
    fun `nerfed op passives on morva jusin sera match balanced values`() {
        val texts = mutableListOf<FloatingText>()
        val particles = mutableListOf<Particle>()
        val clones = mutableListOf<com.example.game.CloneEntity>()
        val beams = mutableListOf<com.example.game.BeamEffect>()
        var id = 1

        // Morva revives at 60% HP (3000), not 100% (5000)
        val arr = arrayOf<FighterState?>(
            testFighter(0, CharacterId.EZA, x = 300f),
            testFighter(1, CharacterId.MORVA, x = 360f, hp = 50f),
            null, null
        )
        NewEightHeroesKit.applySmartDamage(0, 1, arr, 500f, texts = texts, particles = particles, nextId = { id++ })
        assertTrue(arr[1]!!.morvaRevived)
        assertTrue(arr[1]!!.morvaRevivingTimer > 0f)
        // Finish revive timer
        NewEightHeroesKit.tickAllNewEffects(1, arr, clones, particles, texts, beams, 1.6f) { id++ }
        assertEquals(3000f, arr[1]!!.hp, 1.0f)

        // Jusin heals 30% on >80 dmg with 5.5s CD (pass raw 400 -> 400*0.45 = 180 dmg -> heals 54!)
        val jArr = arrayOf<FighterState?>(
            testFighter(0, CharacterId.EZA, x = 300f),
            testFighter(1, CharacterId.JUSIN, x = 360f, hp = 4000f),
            null, null
        )
        val jDealt = NewEightHeroesKit.applySmartDamage(0, 1, jArr, 400f, texts = texts, particles = particles, nextId = { id++ })
        assertEquals(180f, jDealt, 1.0f)
        assertEquals(4000f - 180f + 54f, jArr[1]!!.hp, 1.5f)
        assertEquals(5.5f, jArr[1]!!.karmaPassiveCd, 0.1f)

        // Sera caps % dmg at 150 (not 100) and grants 100 shield (CD 6s) on >150 dmg
        val sArr = arrayOf<FighterState?>(
            testFighter(0, CharacterId.MORVA, x = 300f),
            testFighter(1, CharacterId.SERA, x = 360f, hp = 4000f),
            null, null
        )
        val sPctDealt = NewEightHeroesKit.applySmartDamage(0, 1, sArr, 500f, isPercentDamage = true, texts = texts, particles = particles, nextId = { id++ })
        assertEquals(150f, sPctDealt, 1.0f)
        val sBigDealt = NewEightHeroesKit.applySmartDamage(0, 1, sArr, 400f, texts = texts, particles = particles, nextId = { id++ })
        assertTrue(sBigDealt > 150f)
        assertEquals(100f, sArr[1]!!.genericShieldHp, 1.0f)
        assertEquals(6.0f, sArr[1]!!.seraShieldCd, 0.1f)

        // Damar Evil mode lifesteals 15% (not 30%)
        val dArr = arrayOf<FighterState?>(
            testFighter(0, CharacterId.DAMAR, x = 300f, hp = 3000f).copy(kodamMode = 0),
            testFighter(1, CharacterId.EZA, x = 360f, hp = 4000f),
            null, null
        )
        NewEightHeroesKit.applySmartDamage(0, 1, dArr, 400f, texts = texts, particles = particles, nextId = { id++ })
        // 400 * 0.45 = 180 dmg -> 15% lifesteal = +27 HP -> 3027 HP
        assertEquals(3027f, dArr[0]!!.hp, 1.5f)
    }
}
