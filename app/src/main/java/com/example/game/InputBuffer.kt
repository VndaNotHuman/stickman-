package com.example.game

/** Menyimpan tombol serang yang ditekan kecepetan, lalu mengirimnya begitu karakter siap. */
class InputBuffer(private val window: Float = 0.15f) {
    private val timers = FloatArray(6)

    fun apply(raw: BattleInput, f: FighterState, frozen: Boolean, dt: Float): BattleInput {
        val pressed = booleanArrayOf(
            raw.punchPressed, raw.kickPressed,
            raw.skill1Pressed, raw.skill2Pressed, raw.skill3Pressed, raw.ultimatePressed
        )
        val free = !f.isDead && f.stunTimer <= 0f && f.hitstunTimer <= 0f && f.freezeTimer <= 0f
        val canSkill = free && f.dashTimer <= 0f && f.landingLagTimer <= 0f && f.action != FighterAction.FALL
        val canAttack = free && f.attackCooldown <= 0f && f.action != FighterAction.PUNCH &&
            f.action != FighterAction.KICK && f.action != FighterAction.SKILL && f.action != FighterAction.ULTIMATE
        val ready = booleanArrayOf(
            canAttack, canAttack,
            canSkill && f.skill1Cooldown <= 0f, canSkill && f.skill2Cooldown <= 0f,
            canSkill && f.skill3Cooldown <= 0f, canSkill && f.energy >= 100f
        )
        val out = BooleanArray(6)
        for (i in 0 until 6) {
            if (pressed[i]) timers[i] = window
            if (frozen || timers[i] <= 0f) continue
            if (ready[i]) {
                out[i] = true
                timers[i] = 0f
            } else {
                timers[i] -= dt
            }
        }
        return raw.copy(
            punchPressed = out[0], kickPressed = out[1],
            skill1Pressed = out[2], skill2Pressed = out[3], skill3Pressed = out[4], ultimatePressed = out[5]
        )
    }
}
