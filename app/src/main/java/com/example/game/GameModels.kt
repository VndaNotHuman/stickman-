package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

enum class ScreenRoute {
    MAIN_MENU,
    CHAR_SELECT,
    ARENA_SELECT,
    STORY_SELECT,
    UPGRADE,
    SKIN_COLLECTION,
    TOURNAMENT,
    AI_VS_AI_SETUP,
    SURVIVAL_SETUP,
    BOSS_RUSH_SETUP,
    DUO_SETUP,
    TRAINING_SETUP,
    MONSTERPEDIA,
    REPLAY_LIST,
    LEADERBOARD,
    DAILY_MISSIONS,
    BATTLE,
    GACHA
}

enum class GameMode {
    VS_BOT,
    STORY,
    TOURNAMENT,
    TWO_PLAYER,
    AI_VS_AI,
    SURVIVAL,
    BOSS_RUSH,
    DUO_2V2,
    DUO_AI_VS_AI,
    TRAINING
}

enum class BotDifficulty(val label: String, val thinkInterval: Float, val blockChance: Float, val skillChance: Float) {
    EASY("Mudah", 0.78f, 0.16f, 0.35f),
    MEDIUM("Normal", 0.52f, 0.28f, 0.55f),
    HARD("Sulit", 0.36f, 0.42f, 0.75f),
    MAX("MAX", 0.30f, 0.56f, 0.92f)
}

enum class AllyCommand(val label: String) {
    SERANG("SERANG"),
    BERTAHAN("BERTAHAN"),
    BEBAS("BEBAS")
}

enum class TrainingBehavior(val label: String) {
    DIAM("Diam"),
    BERGERAK("Bergerak"),
    MENYERANG("Menyerang"),
    AI_SULIT("AI Sulit")
}

enum class MonsterTier(val label: String, val colorHex: Long) {
    LEMAH("Lemah", 0xFF7DD3FC),
    SEDANG("Sedang", 0xFF4ADE80),
    KUAT("Kuat", 0xFFF59E0B),
    ELITE("Elite", 0xFFC084FC),
    BOS("Bos", 0xFFFF2E63)
}

data class MonsterDef(
    val number: Int, // 1..50
    val id: String,
    val name: String,
    val tier: MonsterTier,
    val maxHp: Int,
    val damage: Int,
    val speedMult: Float,
    val primaryColor: Color,
    val glowColor: Color,
    val shape: String, // Visual silhouette archetype for MonsterRenderer
    val skills: List<String>,
    val bigMove: String? = null,
    val coinReward: Int,
    val xpReward: Int,
    val mappedCharacterId: CharacterId = CharacterId.KECOA_RAKSASA
)

enum class CharacterId(val displayName: String, val isMonster: Boolean = false, val isSecretPlayable: Boolean = false) {
    EZA("Eza"),
    RAKA("Raka"),
    SINTA("Sinta"),
    BIMO("Bimo"),
    DEWI("Dewi"),
    TANIA("Tania"),
    GILANG("Gilang"),
    NADIA("Nadia"),
    FAJAR("Fajar"),
    KIAN("Kian"),
    // 3 Collab Characters
    NARUTO("Naruto"),
    SASUKE("Sasuke"),
    SAKURA("Sakura"),
    // Secret Playable Characters (unlocked via defeating them or cheat!)
    BAYANGAN_EZA("Bayangan Eza", isMonster = false, isSecretPlayable = true),
    // Monsters & Boss
    KECOA_RAKSASA("Kecoa Raksasa", true),
    TIKUS_GOT("Tikus Got", true),
    GOLEM_BATU("Golem Batu", true),
    KUNTILANAK_SEKOLAH("Kuntilanak Sekolah", true),
    POCONG_KANTIN("Pocong Kantin", true),
    KEPALA_SEKOLAH_IBLIS("Kepala Sekolah Iblis", isMonster = true, isSecretPlayable = true)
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
    SKILL,
    BLOCK,
    HIT,
    STUN,
    FALL,
    DASH,
    ULTIMATE
}

enum class SkillPhase {
    NONE,
    WINDUP,
    ACTIVE,
    RECOVERY
}

enum class ItemType(val label: String, val colorHex: Long) {
    NASI_KANTIN("Nasi Kantin", 0xFFFFF1D0),
    BOLA_TES_ROH("Bola Tes Roh", 0xFF18C8FF),
    SEPATU_LARI("Sepatu Lari", 0xFFFFD028),
    BUKU_TEBAL("Buku Tebal", 0xFFFF6D3A)
}

enum class SkinRarity(val label: String, val badgeColor: Long, val duplicateRefund: Int) {
    COMMON("Biasa", 0xFF9C88C2, 150),
    RARE("Langka", 0xFF1CA8FF, 150),
    EPIC("Epik", 0xFFC74BFF, 150),
    ELITE("Elite", 0xFFFFC93C, 150)
}

/**
 * BAGIAN 1: Strict rebalanced upgrade curve!
 * - damageLv 20 => ~1.475x (capped <= 1.5x)
 * - hpLv 20 => +20% max HP
 * - speedLv 20 => +19% speed
 * - energyLv 20 => +38% energy gain
 */
data class StatUpgrade(
    val damageLv: Int = 1,
    val hpLv: Int = 1,
    val speedLv: Int = 1,
    val energyLv: Int = 1
) {
    val totalLevelsAboveBase: Int
        get() = (damageLv - 1) + (hpLv - 1) + (speedLv - 1) + (energyLv - 1)

    val auraTier: Int
        get() = (totalLevelsAboveBase / 5).coerceAtMost(8)

    val damageMult: Float get() = (1f + (damageLv - 1) * 0.025f).coerceAtMost(1.5f)
    val hpBonusRatio: Float get() = ((hpLv - 1) * (0.20f / 19f)).coerceAtMost(0.20f)
    val bonusHp: Float get() = (hpLv - 1) * 11f // display estimate for 1050-1100 base HP
    val speedMult: Float get() = 1f + (speedLv - 1) * 0.01f
    val energyGainMult: Float get() = 1f + (energyLv - 1) * 0.02f

    companion object {
        val MAX = StatUpgrade(20, 20, 20, 20)
    }
}

data class SkillDef(
    val slot: Int, // 1, 2, 3
    val name: String,
    val cooldown: Float,
    val shortDesc: String
)

data class CharacterDef(
    val id: CharacterId,
    val name: String,
    val spiritName: String,
    val weaponName: String,
    val roleSummary: String,
    val ultimateName: String,
    val ultimateDesc: String,
    val skills: List<SkillDef>,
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
    @DrawableRes val spiritRes: Int? = null,
    val isCollab: Boolean = false,
    val isSecret: Boolean = false,
    val element: String = "SHADOW" // "SHADOW", "FIRE", "WATER", "ICE", "LIGHTNING", "NATURE", "WIND", "LIGHT", "EARTH", "POISON", "SAKURA"
)

data class StoryDialogLine(
    val speakerName: String,
    val speakerChar: CharacterId,
    val text: String,
    val isEnemy: Boolean = false
)

data class StoryStageDef(
    val stageNumber: Int,
    val title: String,
    val subtitle: String,
    val assignedHero: CharacterId,
    val enemyId: CharacterId,
    val monsterId: String? = null,
    val arenaId: ArenaId,
    val coinReward: Int,
    val replayReward: Int,
    val isBoss: Boolean = false,
    val isShadowEza: Boolean = false,
    val preDialog: List<StoryDialogLine> = emptyList(),
    val postDialog: List<StoryDialogLine> = emptyList()
)

data class SkinDef(
    val id: String,
    val characterId: CharacterId,
    val name: String,
    val rarity: SkinRarity,
    val auraColor: Color,
    val scarfColor: Color,
    val eyeColor: Color,
    val accentColor: Color = auraColor,
    val isDefault: Boolean = false,
    val unlockPriceCoins: Int = 0, // >0 means purchasable permanently with coins!
    val achievementLabel: String? = null
)

data class ArenaDef(
    val id: ArenaId,
    val name: String,
    val subtitle: String,
    val unlockLevel: Int,
    val hasDestructibleDesks: Boolean,
    @DrawableRes val backdropRes: Int
)

enum class ProjectileKind {
    BOOK,
    SPIRIT_ORB,
    WATER_ARROW,
    SHARP_LEAF,
    LIGHTNING_ORB,
    WIND_CLAW,
    ICE_WAVE,
    LIGHT_SLASH,
    RASENGAN,
    GIANT_SHURIKEN,
    RASENSHURIKEN,
    SHURIKEN
}

data class ArenaProjectile(
    val id: Int,
    val kind: ProjectileKind,
    val ownerSlot: Int,
    val ownerTeam: Int = ownerSlot % 2,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float = 0f,
    val damage: Float,
    val color: Color,
    val radius: Float = 16f,
    val life: Float = 3.5f,
    val orbitTimer: Float = 0f,
    val orbitAngle: Float = 0f,
    val phase: Float = 0f,
    val pierce: Boolean = false,
    val knockHeavy: Boolean = false,
    val applySlow: Boolean = false
)

data class BeamEffect(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val color: Color,
    val width: Float,
    val life: Float,
    val maxLife: Float,
    val isWhip: Boolean = false
)

data class WhirlpoolEffect(
    val x: Float,
    val color: Color,
    val ownerSlot: Int,
    val ownerTeam: Int = ownerSlot % 2,
    val life: Float,
    val maxLife: Float,
    val tickAcc: Float = 0f
)

data class PoisonPool(
    val id: Int,
    val x: Float,
    val ownerSlot: Int,
    val ownerTeam: Int = ownerSlot % 2,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val tickAcc: Float = 0f
)

data class TornadoEffect(
    val id: Int,
    val x: Float,
    val vx: Float,
    val ownerSlot: Int,
    val ownerTeam: Int = ownerSlot % 2,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val tickAcc: Float = 0f
)

data class IceWallEffect(
    val id: Int,
    val x: Float,
    val ownerSlot: Int,
    val ownerTeam: Int = ownerSlot % 2,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class CloneEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val facing: Int,
    val ownerSlot: Int,
    val ownerTeam: Int = ownerSlot % 2,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val isNaruto: Boolean = false,
    val hitApplied: Boolean = false,
    val damage: Float = 45f
)

data class ChainBindEffect(
    val x: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class GroundSpikeEffect(
    val id: Int,
    val x: Float,
    val color: Color,
    val kind: String, // "ROCK", "ICE", "SWORD", "ROOT"
    val life: Float,
    val maxLife: Float
)

data class FighterState(
    val slot: Int,
    val team: Int = slot % 2, // 0 = blue/player team, 1 = red/enemy team
    val characterId: CharacterId,
    val monsterId: String? = null,
    val displayNameOverride: String? = null,
    val skinId: String,
    val skinRarity: SkinRarity = SkinRarity.COMMON,
    val auraTier: Int = 0,
    val auraColor: Color,
    val scarfColor: Color,
    val eyeColor: Color,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Int = 1,
    val hp: Float = 1100f,
    val maxHp: Float = 1100f,
    val energy: Float = 0f,
    val energyGainMult: Float = 1f,
    val damageBonusMult: Float = 1f,
    val speedBonusMult: Float = 1f,
    val action: FighterAction = FighterAction.IDLE,
    val actionTimer: Float = 0f,
    val actionDuration: Float = 0f,
    val skillPhase: SkillPhase = SkillPhase.NONE,
    val skillSlotActive: Int = 0,
    val skillAnimTimer: Float = 0f,
    val skillAnimDuration: Float = 0f,
    val torsoLeanDeg: Float = 0f,
    val spiritLunge: Float = 0f,
    val spiritActionTag: String = "",
    val attackHitApplied: Boolean = false,
    val attackCooldown: Float = 0f,
    val skill1Cooldown: Float = 0f,
    val skill2Cooldown: Float = 0f,
    val skill3Cooldown: Float = 0f,
    val dashCooldown: Float = 0f,
    val dashTimer: Float = 0f,
    val hitstunTimer: Float = 0f,
    val hitWobbleTimer: Float = 0f,
    val stunTimer: Float = 0f,
    val freezeTimer: Float = 0f, // Nadia Beku Total (can't move or use skills!)
    val burnTimer: Float = 0f,
    val burnTickAcc: Float = 0f,
    val amaterasuBurn: Boolean = false,
    val poisonTimer: Float = 0f,
    val poisonTickAcc: Float = 0f,
    val slowTimer: Float = 0f, // Nadia / Ice 50% slow
    val rootTimer: Float = 0f, // Bimo 1.5s root (can't move, CAN use skills)
    val armorTimer: Float = 0f, // Kian super armor: uninterruptible & -50% dmg taken
    val bimoShieldHp: Float = 0f, // Bimo 200 HP brown shield bar
    val bimoShieldMaxHp: Float = 200f,
    val bimoShieldTimer: Float = 0f,
    val regenTimer: Float = 0f, // Sakura 20 HP/s x 10s ONLY regen!
    val regenTickAcc: Float = 0f,
    val fireShieldTimer: Float = 0f,
    val fireShieldTickAcc: Float = 0f,
    val lightShieldTimer: Float = 0f,
    val rainHealTimer: Float = 0f,
    val sealTimer: Float = 0f,
    val ezaBuffTimer: Float = 0f,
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
    val bossPhase: Int = 1,
    val bossSummonedPhase2: Boolean = false,
    val bossBoostedPhase2: Boolean = false,
    val bossBoostedPhase3: Boolean = false,
    val usedUltimateThisMatch: Boolean = false,
    val isDead: Boolean = false,
    val ghostPositions: List<Pair<Float, Float>> = emptyList()
)

data class MinionEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val hp: Float = 260f,
    val maxHp: Float = 260f,
    val facing: Int = -1,
    val attackCooldown: Float = 0.9f,
    val jumpCooldown: Float = 1.4f,
    val hitFlashTimer: Float = 0f,
    val animPhase: Float = 0f
)

data class GroundCrack(val x: Float, val life: Float, val maxLife: Float, val color: Color)

data class LightningBolt(val x: Float, val life: Float, val maxLife: Float, val seed: Int, val color: Color = Color(0xFFFFD028))

data class ArenaItem(
    val id: Int,
    val type: ItemType,
    val x: Float,
    val y: Float,
    val bobPhase: Float = 0f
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
    val isDebris: Boolean = false,
    val isLeaf: Boolean = false,
    val isSnow: Boolean = false
)

data class SlashEffect(
    val x: Float,
    val y: Float,
    val facing: Int,
    val color: Color,
    val isKick: Boolean,
    val isUltimate: Boolean,
    val life: Float,
    val maxLife: Float,
    val style: String = "ARC",
    val scale: Float = 1f
)

data class FloatingText(
    val id: Int,
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val scale: Float = 1f,
    val life: Float = 0.85f,
    val maxLife: Float = 0.85f
)

data class CanteenDesk(val id: Int, val x: Float, val hp: Int = 2, val broken: Boolean = false)

data class TournamentSlot(
    val name: String,
    val characterId: CharacterId,
    val isPlayer: Boolean = false,
    val eliminated: Boolean = false
)

data class TournamentState(
    val round: Int = 0,
    val qfParticipants: List<TournamentSlot> = emptyList(),
    val sfParticipants: List<TournamentSlot> = emptyList(),
    val finalParticipants: List<TournamentSlot> = emptyList(),
    val championName: String? = null,
    val playerEliminated: Boolean = false,
    val finished: Boolean = false
)

// BAGIAN 9: Daily & Weekly Missions
enum class MissionType(val title: String, val target: Int, val coinReward: Int, val isWeekly: Boolean = false) {
    WIN_3("Menang 3 Pertandingan", 3, 600),
    ULT_5("Gunakan Ulti 5x", 5, 500),
    DEFEAT_10_MONSTERS("Kalahkan 10 Monster", 10, 700),
    WIN_NO_ULT("Menang Tanpa Ulti", 1, 650),
    SURVIVAL_WAVE_5("Survival Gelombang 5", 5, 800),
    WATCH_AI_VS_AI("Tonton AI VS AI", 1, 400),
    DUO_COMMAND_3("Perintah Duo 3x", 3, 450),
    WEEKLY_GRIND("Mingguan: Menang 15x", 15, 5000, isWeekly = true)
}

// BAGIAN 13: Leaderboard Records
data class LeaderboardStats(
    val fastestBossSec: Int = 0,
    val fastestBossDate: String = "-",
    val highestSurvivalWave: Int = 0,
    val highestSurvivalDate: String = "-",
    val fastestBossRushSec: Int = 0,
    val fastestBossRushDate: String = "-",
    val totalWins: Int = 0,
    val totalMonstersDefeated: Int = 0,
    val bestCombo: Int = 0,
    val bestComboDate: String = "-"
)

// BAGIAN 11: Replay System (last 5 replays!)
data class ReplayFighterFrame(
    val x: Float,
    val y: Float,
    val hp: Float,
    val maxHp: Float,
    val energy: Float,
    val facing: Int,
    val action: FighterAction
)

data class ReplayFrame(
    val t: Float,
    val p1: ReplayFighterFrame,
    val p2: ReplayFighterFrame,
    val isUltMoment: Boolean = false,
    val banner: String = ""
)

data class ReplayRecord(
    val id: String,
    val title: String,
    val date: String,
    val arenaId: ArenaId,
    val p1Char: CharacterId,
    val p2Char: CharacterId,
    val p1MonsterId: String? = null,
    val p2MonsterId: String? = null,
    val winnerName: String,
    val durationSec: Int,
    val frames: List<ReplayFrame>
)

data class PlayerProfile(
    val coins: Int = 600,
    val trophies: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val totalWins: Int = 0,
    val bestCombo: Int = 0,
    val highestStoryStage: Int = 1,
    val storyStars: Map<Int, Int> = emptyMap(), // stageNum -> 1..3 stars
    val redeemedCodes: Set<String> = emptySet(),
    val usedCheatCodes: Set<String> = emptySet(),
    val unlockedSkinIds: Set<String> = emptySet(),
    val unlockedSecretChars: Set<CharacterId> = emptySet(),
    val discoveredMonsterIds: Set<String> = emptySet(),
    val selectedSkins: Map<CharacterId, String> = emptyMap(),
    val upgrades: Map<CharacterId, StatUpgrade> = emptyMap(),
    val selectedCharacter: CharacterId = CharacterId.EZA,
    val selectedArena: ArenaId = ArenaId.SEKOLAH,
    val difficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.85f,
    val isMuted: Boolean = false,
    val dailyDateKey: String = "",
    val dailyMissionTypes: List<MissionType> = emptyList(),
    val dailyProgress: Map<MissionType, Int> = emptyMap(),
    val dailyClaimed: Set<MissionType> = emptySet(),
    val weeklyKey: String = "",
    val weeklyProgress: Int = 0,
    val weeklyClaimed: Boolean = false,
    val leaderboard: LeaderboardStats = LeaderboardStats(),
    val totalMonstersDefeated: Int = 0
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
    val bonusSkinUnlocked: SkinDef? = null,
    val secretCharUnlocked: CharacterId? = null,
    val tournamentNote: String? = null,
    val starsEarned: Int = 0,
    val survivalWave: Int = 0,
    val survivalKills: Int = 0,
    val isNewRecord: Boolean = false,
    val recordNote: String? = null,
    val remainingHpText: String = "",
    val replayAvailable: Boolean = false
)

enum class RoundPhase { INTRO, FIGHT, ROUND_END, MATCH_END }

data class BattleInput(
    val moveX: Float = 0f,
    val jumpPressed: Boolean = false,
    val crouchHeld: Boolean = false,
    val dashDir: Int = 0,
    val punchPressed: Boolean = false,
    val kickPressed: Boolean = false,
    val blockHeld: Boolean = false,
    val skill1Pressed: Boolean = false,
    val skill2Pressed: Boolean = false,
    val skill3Pressed: Boolean = false,
    val ultimatePressed: Boolean = false
)

data class BattleSnapshot(
    val mode: GameMode,
    val storyStageNumber: Int = 0,
    val arenaId: ArenaId,
    val difficulty: BotDifficulty,
    val p1: FighterState,
    val p2: FighterState,
    val p3: FighterState? = null, // Ally in 2v2 Duo!
    val p4: FighterState? = null, // Enemy 2 in 2v2 Duo!
    val allyCommand: AllyCommand = AllyCommand.BEBAS,
    val speedMultiplier: Float = 1f,
    val isSpectating: Boolean = false,
    val survivalWave: Int = 1,
    val survivalKills: Int = 0,
    val bossRushIndex: Int = 0,
    val bossRushTotal: Int = 8,
    val trainingBehavior: TrainingBehavior = TrainingBehavior.DIAM,
    val trainingLastHitDmg: Int = 0,
    val trainingDps: Int = 0,
    val roundNumber: Int = 1,
    val roundTimer: Float = 90f,
    val roundPhase: RoundPhase = RoundPhase.INTRO,
    val phaseTimer: Float = 1.4f,
    val bannerText: String = "RONDE 1",
    val ultimateOverlayTimer: Float = 0f,
    val ultimateOverlayDuration: Float = 1.2f,
    val ultimateCasterSlot: Int = -1,
    val ultimateCasterChar: CharacterId = CharacterId.EZA,
    val ultimateCasterSkinRarity: SkinRarity = SkinRarity.COMMON,
    val ultimateCasterColor: Color = Color(0xFFA83BFF),
    val ultimateTitle: String = "",
    val ultimateWaveProgress: Float = 0f,
    val eliteFlashTimer: Float = 0f,
    val cameraZoom: Float = 1.0f,
    val cameraFocusX: Float = 500f,
    val screenShake: Float = 0f,
    val elapsedMatchTime: Float = 0f,
    val items: List<ArenaItem> = emptyList(),
    val projectiles: List<ArenaProjectile> = emptyList(),
    val beams: List<BeamEffect> = emptyList(),
    val whirlpools: List<WhirlpoolEffect> = emptyList(),
    val poisonPools: List<PoisonPool> = emptyList(),
    val tornadoes: List<TornadoEffect> = emptyList(),
    val iceWalls: List<IceWallEffect> = emptyList(),
    val clones: List<CloneEntity> = emptyList(),
    val chains: List<ChainBindEffect> = emptyList(),
    val spikes: List<GroundSpikeEffect> = emptyList(),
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
