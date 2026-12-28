package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

enum class ScreenRoute {
    MAIN_MENU,
    CHAR_SELECT,
    ARENA_SELECT,
    STORY_SELECT,
    BATTLE,
    GACHA
}

enum class GameMode {
    VS_BOT,
    STORY,
    TWO_PLAYER
}

enum class BotDifficulty(val label: String, val thinkInterval: Float, val blockChance: Float) {
    EASY("Gampang", 0.72f, 0.14f),
    MEDIUM("Sedang", 0.50f, 0.26f),
    HARD("Susah", 0.28f, 0.42f)
}

enum class CharacterId(val displayName: String, val isMonster: Boolean = false) {
    EZA("Eza"),
    RAKA("Raka"),
    SINTA("Sinta"),
    BIMO("Bimo"),
    DEWI("Dewi"),
    // Monster & Boss Mode Cerita
    KECOA_RAKSASA("Kecoa Raksasa", true),
    TIKUS_GOT("Tikus Got", true),
    GOLEM_BATU("Golem Batu", true),
    KUNTILANAK_SEKOLAH("Kuntilanak Sekolah", true),
    POCONG_KANTIN("Pocong Kantin", true),
    KEPALA_SEKOLAH_IBLIS("Kepala Sekolah Iblis", true)
}

enum class ArenaId(val displayName: String, val unlockLevel: Int) {
    SEKOLAH("Arena Sekolah", 1),
    KANTIN("Arena Kantin", 1),
    ATAP("Arena Atap", 2),
    GOR("Arena GOR", 3),
    KOTA("Arena Kota", 4)
}

enum class FighterAction {
    IDLE,
    WALK,
    JUMP,
    CROUCH,
    PUNCH,
    KICK,
    BLOCK,
    HIT,
    STUN,
    FALL,
    DASH,
    ULTIMATE
}

enum class ItemType(val label: String, val colorHex: Long) {
    NASI_KANTIN("Nasi Kantin", 0xFFFFF1D0),
    BOLA_TES_ROH("Bola Tes Roh", 0xFF18C8FF),
    SEPATU_LARI("Sepatu Lari", 0xFFFFD028),
    BUKU_TEBAL("Buku Tebal", 0xFFFF6D3A)
}

enum class SkinRarity(val label: String, val badgeColor: Long, val duplicateRefund: Int) {
    COMMON("Biasa", 0xFF9C88C2, 30),
    RARE("Langka", 0xFF1CA8FF, 80),
    ULTRA_RARE("Legenda", 0xFFD04BFF, 500)
}

data class CharacterDef(
    val id: CharacterId,
    val name: String,
    val spiritName: String,
    val roleSummary: String,
    val ultimateName: String,
    val ultimateDesc: String,
    val maxHp: Int,
    val damageMultiplier: Float,
    val speedMultiplier: Float,
    val jumpMultiplier: Float,
    val blockDamageFactor: Float,
    val healPerSec: Float,
    val isPlayable: Boolean,
    val primaryColor: Color,
    val glowColor: Color,
    @DrawableRes val portraitRes: Int,
    @DrawableRes val spiritRes: Int? = null
)

data class StoryStageDef(
    val stageNumber: Int,
    val title: String,
    val subtitle: String,
    val enemyId: CharacterId,
    val arenaId: ArenaId,
    val coinReward: Int,
    val isBoss: Boolean = false
)

data class SkinDef(
    val id: String,
    val characterId: CharacterId,
    val name: String,
    val rarity: SkinRarity,
    val auraColor: Color,
    val scarfColor: Color,
    val eyeColor: Color,
    val isDefault: Boolean = false
)

data class ArenaDef(
    val id: ArenaId,
    val name: String,
    val subtitle: String,
    val unlockLevel: Int,
    val hasDestructibleDesks: Boolean,
    @DrawableRes val backdropRes: Int
)

data class FighterState(
    val slot: Int, // 0 = P1, 1 = P2 / Bot / Boss
    val characterId: CharacterId,
    val skinId: String,
    val auraColor: Color,
    val scarfColor: Color,
    val eyeColor: Color,
    val x: Float, // normalized world 0..1000
    val y: Float, // 0 = ground, positive = up
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Int = 1, // 1 = right, -1 = left
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val energy: Float = 0f, // 0..100
    val action: FighterAction = FighterAction.IDLE,
    val actionTimer: Float = 0f,
    val actionDuration: Float = 0f,
    val attackHitApplied: Boolean = false,
    val attackCooldown: Float = 0f,
    val dashCooldown: Float = 0f,
    val dashTimer: Float = 0f,
    val hitstunTimer: Float = 0f,
    val stunTimer: Float = 0f, // Eza BERLUTUT 2s stun
    val burnTimer: Float = 0f, // Raka NAGA MEMBARA 3s burn DOT
    val burnTickAcc: Float = 0f,
    val rootTimer: Float = 0f, // Bimo HUTAN HIDUP 2.5s root (can't walk)
    val ezaBuffTimer: Float = 0f, // Eza 2x damage while target stunned by BERLUTUT
    val speedBoostTimer: Float = 0f,
    val hitFlashTimer: Float = 0f,
    val comboCount: Int = 0,
    val maxCombo: Int = 0,
    val totalDamageDealt: Int = 0,
    val roundWins: Int = 0,
    val isBlocking: Boolean = false,
    val isCrouching: Boolean = false,
    val healAccumulator: Float = 0f,
    val walkPhase: Float = 0f,
    val ultCutsceneTimer: Float = 0f,
    val isKneeling: Boolean = false,
    val bossPhase: Int = 1, // 1..3 for Kepala Sekolah Iblis
    val bossSummonedPhase2: Boolean = false,
    val ghostPositions: List<Pair<Float, Float>> = emptyList()
)

data class MinionEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val hp: Float = 26f,
    val maxHp: Float = 26f,
    val facing: Int = -1,
    val attackCooldown: Float = 0.9f,
    val jumpCooldown: Float = 1.4f,
    val hitFlashTimer: Float = 0f,
    val animPhase: Float = 0f
)

data class GroundCrack(
    val x: Float,
    val life: Float,
    val maxLife: Float,
    val color: Color
)

data class LightningBolt(
    val x: Float,
    val life: Float,
    val maxLife: Float,
    val seed: Int
)

data class ArenaItem(
    val id: Int,
    val type: ItemType,
    val x: Float,
    val y: Float,
    val bobPhase: Float = 0f,
    val isProjectile: Boolean = false,
    val vx: Float = 0f,
    val ownerSlot: Int = -1
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    val life: Float,
    val maxLife: Float,
    val isDebris: Boolean = false
)

data class SlashEffect(
    val x: Float,
    val y: Float,
    val facing: Int,
    val color: Color,
    val isKick: Boolean,
    val isUltimate: Boolean,
    val life: Float,
    val maxLife: Float
)

data class FloatingText(
    val id: Int,
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val scale: Float = 1f,
    val life: Float = 0.8f,
    val maxLife: Float = 0.8f
)

data class CanteenDesk(
    val id: Int,
    val x: Float,
    val hp: Int = 2,
    val broken: Boolean = false
)

data class PlayerProfile(
    val coins: Int = 200,
    val level: Int = 1,
    val xp: Int = 0,
    val totalWins: Int = 0,
    val bestCombo: Int = 0,
    val highestStoryStage: Int = 1, // 1..6 unlocked
    val redeemedCodes: Set<String> = emptySet(),
    val unlockedSkinIds: Set<String> = emptySet(),
    val selectedSkins: Map<CharacterId, String> = emptyMap(),
    val selectedCharacter: CharacterId = CharacterId.EZA,
    val selectedArena: ArenaId = ArenaId.SEKOLAH,
    val difficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
)

data class GachaResult(
    val skin: SkinDef,
    val isDuplicate: Boolean,
    val refundCoins: Int,
    val timestamp: Long = System.currentTimeMillis()
)

data class MatchResult(
    val playerWon: Boolean,
    val winnerLabel: String,
    val mode: GameMode,
    val storyStageNumber: Int = 0,
    val hasNextStoryStage: Boolean = false,
    val p1Character: CharacterId,
    val p2Character: CharacterId,
    val maxCombo: Int,
    val totalDamage: Int,
    val elapsedSeconds: Int,
    val coinsEarned: Int,
    val xpEarned: Int,
    val leveledUp: Boolean,
    val newLevel: Int,
    val newlyUnlockedArena: ArenaDef? = null,
    val bonusSkinUnlocked: SkinDef? = null
)

enum class RoundPhase {
    INTRO,
    FIGHT,
    ROUND_END,
    MATCH_END
}

data class BattleInput(
    val moveX: Float = 0f, // -1..1
    val jumpPressed: Boolean = false,
    val crouchHeld: Boolean = false,
    val dashDir: Int = 0, // -1, 0, 1
    val punchPressed: Boolean = false,
    val kickPressed: Boolean = false,
    val blockHeld: Boolean = false,
    val ultimatePressed: Boolean = false
)

data class BattleSnapshot(
    val mode: GameMode,
    val storyStageNumber: Int = 0,
    val arenaId: ArenaId,
    val difficulty: BotDifficulty,
    val p1: FighterState,
    val p2: FighterState,
    val roundNumber: Int = 1,
    val roundTimer: Float = 60f,
    val roundPhase: RoundPhase = RoundPhase.INTRO,
    val phaseTimer: Float = 1.4f,
    val bannerText: String = "RONDE 1",
    // Unique ultimate cinematic tracking
    val ultimateOverlayTimer: Float = 0f,
    val ultimateOverlayDuration: Float = 1.2f,
    val ultimateCasterSlot: Int = -1,
    val ultimateCasterChar: CharacterId = CharacterId.EZA,
    val ultimateTitle: String = "",
    val ultimateWaveProgress: Float = 0f, // 0..1 animation progress for hand/dragon/wave/roots/lightning
    val cameraZoom: Float = 1.0f,
    val cameraFocusX: Float = 500f,
    val screenShake: Float = 0f,
    val elapsedMatchTime: Float = 0f,
    val items: List<ArenaItem> = emptyList(),
    val minions: List<MinionEntity> = emptyList(),
    val cracks: List<GroundCrack> = emptyList(),
    val bolts: List<LightningBolt> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val slashes: List<SlashEffect> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val desks: List<CanteenDesk> = emptyList(),
    val isPaused: Boolean = false,
    val matchResult: MatchResult? = null
)
