package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.ArenaId
import com.example.game.BattleEngine
import com.example.game.BattleInput
import com.example.game.BotBrain
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.CustomUiConfig
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.GameStorage
import com.example.game.RoundPhase
import com.example.game.TrainingBehavior
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashAirAndCustomScaleTest {

    private fun newEngine(
        mode: GameMode = GameMode.TRAINING,
        diff: BotDifficulty = BotDifficulty.MAX,
        p1: CharacterId = CharacterId.RAKA,
        p2: CharacterId = CharacterId.BIMO
    ): BattleEngine {
        val engine = BattleEngine(
            mode = mode,
            arenaId = ArenaId.KANTIN,
            difficulty = diff,
            p1CharId = p1,
            p1SkinId = GameData.getDefaultSkin(p1).id,
            p2CharId = p2,
            p2SkinId = GameData.getDefaultSkin(p2).id
        )
        // Advance past intro countdown into FIGHT phase
        repeat(150) {
            if (engine.getSnapshot().roundPhase == RoundPhase.FIGHT) return@repeat
            engine.step(1f / 60f, BattleInput(), null)
        }
        return engine
    }

    @Test
    fun dashLeftRightAndCooldownEnforced() {
        val engine = newEngine()
        engine.setTrainingBehavior(TrainingBehavior.DIAM)
        val startX = engine.getSnapshot().p1.x

        // Dash right
        var snap = engine.step(1f / 60f, BattleInput(dashDir = 1), null)
        assertTrue("Dash right should set cooldown ~1.8s, got ${snap.p1.dashCooldown}", snap.p1.dashCooldown in 1.70f..1.81f)
        repeat(14) { snap = engine.step(1f / 60f, BattleInput(), null) }
        val deltaRight = snap.p1.x - startX
        assertTrue("Dash right should cover ~120..180 units, got $deltaRight", deltaRight in 115f..185f)

        // Try dashing again while on cooldown (still > 1.0s left)
        val beforeBlockedDashX = snap.p1.x
        snap = engine.step(1f / 60f, BattleInput(dashDir = -1), null)
        assertEquals("Second dash must NOT fire during cooldown", 0f, snap.p1.dashTimer, 0.001f)
        assertTrue("Position should stay put without dash", abs(snap.p1.x - beforeBlockedDashX) < 1f)

        // Wait until cooldown finishes (~1.8s total)
        repeat(115) { snap = engine.step(1f / 60f, BattleInput(), null) }
        assertTrue("Cooldown should now be ready", snap.p1.dashCooldown <= 0.01f)

        // Dash left now works
        snap = engine.step(1f / 60f, BattleInput(dashDir = -1), null)
        assertTrue("Dash left should trigger after cooldown", snap.p1.dashTimer > 0f)
        val startLeftX = snap.p1.x
        repeat(14) { snap = engine.step(1f / 60f, BattleInput(), null) }
        assertTrue("Dash left should move leftward, delta=${snap.p1.x - startLeftX}", snap.p1.x < startLeftX - 100f)
    }

    @Test
    fun dashBlocksMidDashAttackButChainsRightAfter() {
        val engine = newEngine()
        engine.setTrainingBehavior(TrainingBehavior.DIAM)

        var snap = engine.step(1f / 60f, BattleInput(dashDir = 1), null)
        assertTrue(snap.p1.dashTimer > 0f)

        // Attempt punch and skill mid-dash: MUST stay in DASH
        snap = engine.step(1f / 60f, BattleInput(punchPressed = true, skill1Pressed = true), null)
        assertEquals(FighterAction.DASH, snap.p1.action)

        // Finish dash
        repeat(14) { snap = engine.step(1f / 60f, BattleInput(), null) }
        assertEquals(0f, snap.p1.dashTimer, 0.001f)

        // Immediately after dash ends, punch must fire!
        snap = engine.step(1f / 60f, BattleInput(punchPressed = true), null)
        assertEquals(FighterAction.PUNCH, snap.p1.action)
    }

    @Test
    fun dashStopsAtWallAndEnemyAndIsVulnerable() {
        // Wall stop
        val wallEngine = newEngine()
        wallEngine.setTrainingBehavior(TrainingBehavior.DIAM)
        repeat(90) { wallEngine.step(1f / 60f, BattleInput(moveX = -1f), null) }
        var snap = wallEngine.step(1f / 60f, BattleInput(dashDir = -1), null)
        repeat(15) { snap = wallEngine.step(1f / 60f, BattleInput(), null) }
        assertTrue("Fighter must stay inside arena wall (>= 76), got ${snap.p1.x}", snap.p1.x >= 75.5f)

        // Enemy stop + vulnerability check (2P mode)
        val pvp = newEngine(mode = GameMode.TWO_PLAYER)
        // Walk close first
        repeat(55) { pvp.step(1f / 60f, BattleInput(moveX = 1f), BattleInput(moveX = -1f)) }
        val preP2X = pvp.getSnapshot().p2.x
        val preP1Hp = pvp.getSnapshot().p1.hp
        // P1 dashes into P2 while P2 punches P1 during dash!
        snap = pvp.step(1f / 60f, BattleInput(dashDir = 1), BattleInput(punchPressed = true))
        repeat(10) { snap = pvp.step(1f / 60f, BattleInput(), BattleInput()) }
        assertTrue("P1 must NOT pass through P2 on dash (p1=${snap.p1.x}, p2=${snap.p2.x})", snap.p1.x <= snap.p2.x - 40f)
        assertTrue("P2 should stay on right side", snap.p2.x >= preP2X - 30f)
        assertTrue("Dashing fighter must NOT be invincible (hp was $preP1Hp, now ${snap.p1.hp})", snap.p1.hp < preP1Hp)
    }

    @Test
    fun airPunchAndAirKickRulesWorkAndAreBlockable() {
        // Test Air Punch vs grounded enemy & max 1 per jump & landing lag
        val engine = newEngine(mode = GameMode.TWO_PLAYER)
        repeat(60) { engine.step(1f / 60f, BattleInput(moveX = 1f), BattleInput(moveX = -1f)) }

        var snap = engine.step(1f / 60f, BattleInput(jumpPressed = true), BattleInput())
        repeat(8) { snap = engine.step(1f / 60f, BattleInput(), BattleInput()) }
        assertTrue("P1 should be airborne", snap.p1.y > 40f)

        val p2HpBefore = snap.p2.hp
        snap = engine.step(1f / 60f, BattleInput(punchPressed = true), BattleInput())
        assertTrue("First air attack should mark isAirAttack", snap.p1.isAirAttack)
        assertTrue("First air attack should mark airAttackUsed", snap.p1.airAttackUsed)

        // Second attack while still in same jump must be blocked
        repeat(15) { snap = engine.step(1f / 60f, BattleInput(), BattleInput()) }
        if (snap.p1.y > 10f) {
            val second = engine.step(1f / 60f, BattleInput(kickPressed = true), BattleInput())
            assertFalse("Second air attack in same jump must NOT trigger", second.p1.isAirAttack)
            snap = second
        }
        assertTrue("Air punch should damage grounded enemy", snap.p2.hp < p2HpBefore)
        val airPunchDmg = p2HpBefore - snap.p2.hp
        assertTrue("Air punch dmg should be reasonable (<= 22), got $airPunchDmg", airPunchDmg in 8f..22f)

        // Wait until landing & verify landing lag triggers then clears
        var sawLandingLag = false
        repeat(45) {
            snap = engine.step(1f / 60f, BattleInput(), BattleInput())
            if (snap.p1.landingLagTimer > 0f) sawLandingLag = true
        }
        assertTrue("Landing after air attack should apply brief landingLagTimer", sawLandingLag)
        assertFalse("airAttackUsed resets on landing", snap.p1.airAttackUsed)

        // Test Air Kick can be blocked
        val blockEngine = newEngine(mode = GameMode.TWO_PLAYER)
        repeat(58) { blockEngine.step(1f / 60f, BattleInput(moveX = 1f), BattleInput(moveX = -1f)) }
        blockEngine.step(1f / 60f, BattleInput(jumpPressed = true), BattleInput(blockHeld = true))
        repeat(8) { blockEngine.step(1f / 60f, BattleInput(), BattleInput(blockHeld = true)) }
        val hpBeforeBlocked = blockEngine.getSnapshot().p2.hp
        blockEngine.step(1f / 60f, BattleInput(kickPressed = true), BattleInput(blockHeld = true))
        repeat(20) { blockEngine.step(1f / 60f, BattleInput(), BattleInput(blockHeld = true)) }
        val blockedDmg = hpBeforeBlocked - blockEngine.getSnapshot().p2.hp
        assertTrue("Blocked air kick must deal heavily reduced chip damage (< 10), got $blockedDmg", blockedDmg < 10f)
    }

    @Test
    fun airAttackHitsAirborneOpponent() {
        val engine = newEngine(mode = GameMode.TWO_PLAYER)
        repeat(60) { engine.step(1f / 60f, BattleInput(moveX = 1f), BattleInput(moveX = -1f)) }
        // Both jump
        engine.step(1f / 60f, BattleInput(jumpPressed = true), BattleInput(jumpPressed = true))
        repeat(8) { engine.step(1f / 60f, BattleInput(), BattleInput()) }
        val hpBefore = engine.getSnapshot().p2.hp
        engine.step(1f / 60f, BattleInput(kickPressed = true), BattleInput())
        repeat(20) { engine.step(1f / 60f, BattleInput(), BattleInput()) }
        assertTrue("Air kick should hit airborne opponent", engine.getSnapshot().p2.hp < hpBefore)
    }

    @Test
    fun extremeBotDashesAwayFromPlayerUltiWithSameCooldown() {
        val brain = BotBrain()
        val bot = FighterState(
            slot = 1, characterId = CharacterId.RAKA, skinId = "default",
            auraColor = Color.Red, scarfColor = Color.Red, eyeColor = Color.White,
            x = 600f, y = 0f, hp = 5000f, maxHp = 5000f, dashCooldown = 0f
        )
        val player = FighterState(
            slot = 0, characterId = CharacterId.EZA, skinId = "default",
            auraColor = Color.Magenta, scarfColor = Color.Magenta, eyeColor = Color.White,
            x = 420f, y = 0f, hp = 5000f, maxHp = 5000f, action = FighterAction.ULTIMATE
        )
        var dashedAway = false
        repeat(20) {
            val inp = brain.update(
                slot = 1, dt = 1f / 60f, bot = bot, target = player,
                projectiles = emptyList(), items = emptyList(),
                diff = BotDifficulty.MAX, allyCmd = com.example.game.AllyCommand.BEBAS,
                playerSkillSpamCount = 0, enemyUltActive = true
            )
            if (inp.dashDir == 1) dashedAway = true
        }
        assertTrue("Extreme bot should dash away from active player Ulti", dashedAway)

        // With cooldown active (same 1.8s rule), bot MUST NOT dash again
        val coolingBot = bot.copy(dashCooldown = 1.2f)
        repeat(20) {
            val inp = brain.update(
                slot = 1, dt = 1f / 60f, bot = coolingBot, target = player,
                projectiles = emptyList(), items = emptyList(),
                diff = BotDifficulty.MAX, allyCmd = com.example.game.AllyCommand.BEBAS,
                playerSkillSpamCount = 0, enemyUltActive = true
            )
            assertEquals("Bot must respect identical dash cooldown", 0, inp.dashDir)
        }
    }

    @Test
    fun customUiPerButtonScaleSavesAndReloadsIndependently() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val storage = GameStorage(ctx)
        val orig = storage.loadProfile()

        val updatedCfg = CustomUiConfig.fromPreset(com.example.game.CustomUiPreset.STANDAR)
            .withButtonScale("ult", 1.38f, is2P = false)
        storage.saveProfile(orig.copy(customUi = updatedCfg))

        val reloaded = GameStorage(ctx).loadProfile().customUi
        assertEquals("Only ult button should be enlarged", 1.38f, reloaded.scale1P("ult"), 0.005f)
        CustomUiConfig.KEYS_1P.filter { it != "ult" }.forEach { otherKey ->
            assertEquals("Button '$otherKey' must remain untouched at 1.0f", 1.0f, reloaded.scale1P(otherKey), 0.005f)
        }
    }
}
