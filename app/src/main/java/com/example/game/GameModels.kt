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
    GACHA,
    ARCADE_SETUP,
    ARCADE_COMPLETE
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
    TRAINING,
    CHAOS,
    ARCADE
}

/** 7 random chaos effects for Mode Chaos (15s interval, 10s duration, no consecutive repeats). */
enum class ChaosEffect(
    val title: String,
    val shortLabel: String,
    val colorHex: Long
) {
    DAMAGE_X2("DAMAGE x2!", "DMG x2", 0xFFFF4D4D),
    INSTANT_CD("COOLDOWN & ULTI INSTAN!", "NO CD + ULTI", 0xFFE879F9),
    SUPER_JUMP("LOMPAT SUPER TINGGI!", "LOMPAT SUPER", 0xFF2DD4BF),
    TURBO_SPEED("GERAK SUPER CEPAT!", "TURBO SPEED", 0xFFFACC15),
    HP_DRAIN("DARAH BERKURANG!", "HP TURUN", 0xFFF43F5E),
    SLIPPERY_FLOOR("LANTAI LICIN!", "LANTAI LICIN", 0xFF38BDF8),
    FULL_ULT("ULTI LANGSUNG PENUH!", "ULTI PENUH", 0xFFC084FC)
}

/** Persistent Mode Arcade run state saved in GameStorage. */
data class ArcadeProgress(
    val heroId: CharacterId,
    val opponents: List<CharacterId>, // 8 unique heroes != heroId
    val currentStage: Int = 0, // 0..7 (Stage 1/8 .. Stage 8/8)
    val currentHp: Float = 5000f,
    val elapsedSeconds: Int = 0,
    val retries: Int = 0,
    val completed: Boolean = false
) {
    val stageNumber: Int get() = (currentStage + 1).coerceIn(1, 8)
    val totalStages: Int get() = opponents.size.coerceAtLeast(8)
    val currentOpponent: CharacterId get() = opponents.getOrElse(currentStage) { CharacterId.RAKA }
    val isBossStage: Boolean get() = currentStage == opponents.lastIndex && opponents.isNotEmpty()

    fun toJsonString(): String {
        val obj = org.json.JSONObject()
        obj.put("hero", heroId.name)
        val arr = org.json.JSONArray()
        opponents.forEach { arr.put(it.name) }
        obj.put("opps", arr)
        obj.put("stage", currentStage)
        obj.put("hp", currentHp.toDouble())
        obj.put("elapsed", elapsedSeconds)
        obj.put("retries", retries)
        obj.put("completed", completed)
        return obj.toString()
    }

    companion object {
        fun fromJsonString(raw: String?): ArcadeProgress? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = org.json.JSONObject(raw)
                val hero = CharacterId.valueOf(obj.getString("hero"))
                val arr = obj.getJSONArray("opps")
                val opps = buildList {
                    for (i in 0 until arr.length()) {
                        runCatching { CharacterId.valueOf(arr.getString(i)) }.getOrNull()?.let { add(it) }
                    }
                }
                if (opps.size < 8) return null
                ArcadeProgress(
                    heroId = hero,
                    opponents = opps.take(8),
                    currentStage = obj.optInt("stage", 0).coerceIn(0, 7),
                    currentHp = obj.optDouble("hp", 5000.0).toFloat().coerceAtLeast(1f),
                    elapsedSeconds = obj.optInt("elapsed", 0).coerceAtLeast(0),
                    retries = obj.optInt("retries", 0).coerceAtLeast(0),
                    completed = obj.optBoolean("completed", false)
                )
            }.getOrNull()
        }

        fun createNew(heroId: CharacterId, rng: kotlin.random.Random = kotlin.random.Random.Default): ArcadeProgress {
            val pool = GameData.playableCharacters
                .filter { it.id != heroId && !it.id.isMonster }
                .map { it.id }
                .shuffled(rng)
                .distinct()
                .take(8)
            val heroMaxHp = GameData.getCharacter(heroId).maxHp.toFloat()
            return ArcadeProgress(
                heroId = heroId,
                opponents = pool,
                currentStage = 0,
                currentHp = heroMaxHp,
                elapsedSeconds = 0,
                retries = 0,
                completed = false
            )
        }
    }
}

enum class BotDifficulty(
    val label: String,
    val thinkInterval: Float,
    val blockChance: Float,
    val skillChance: Float,
    val comboMaxLen: Int,
    val punishChance: Float,
    val baitChance: Float,
    val ultSmartness: Float,
    val retreatHpRatio: Float
) {
    EASY("Gampang", 0.65f, 0.14f, 0.35f, 2, 0.12f, 0.00f, 0.18f, 0.18f),
    MEDIUM("Normal", 0.42f, 0.30f, 0.58f, 3, 0.35f, 0.10f, 0.55f, 0.28f),
    HARD("Susah", 0.24f, 0.52f, 0.80f, 4, 0.68f, 0.35f, 0.85f, 0.35f),
    MAX("Extreme", 0.12f, 0.78f, 0.96f, 5, 0.92f, 0.62f, 0.97f, 0.42f)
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
    // Original Heroes (23 regular + 2 secret playables!)
    LUNA("Luna"),
    TIKO("Tiko"),
    MELODI("Melodi"),
    KIRA("Kira"),
    INKA("Inka"),
    BESI("Besi"),
    PASIR("Pasir"),
    DALANG("Dalang"),
    CACA("Caca"),
    MORVA("Morva"),
    JUSIN("Jusin"),
    SERA("Sera"),
    DAMAR("Damar"),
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
    val bonusHp: Float get() = (hpLv - 1) * (5000f * 0.20f / 19f) // display estimate for 5000 base HP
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
    val isSecret: Boolean = false,
    val element: String = "SHADOW",
    val passiveName: String = "",
    val passiveDesc: String = ""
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
    TSUNAMI_WAVE,
    SHARP_LEAF,
    LIGHTNING_ORB,
    WIND_CLAW,
    ICE_WAVE,
    LIGHT_SLASH,
    RASENGAN,
    GIANT_SHURIKEN,
    RASENSHURIKEN,
    SHURIKEN,
    BIJUU_RASENGAN,
    SOUND_WAVE,
    IRON_SHARD,
    SAND_BLAST,
    INK_SLASH,
    THREAD_SHOT,
    CAPSULE,
    // 8 New Characters Projectiles
    MIRROR_SHARD,
    BAKUFU_FIRE,
    GUDODAMA_ORB,
    KAMUI_SHURIKEN,
    WOOD_DRAGON_HEAD,
    SEAL_CHAIN_PROJ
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
    val applySlow: Boolean = false,
    val hitSlots: Set<Int> = emptySet()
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
    val isKurama: Boolean = false,
    val isSusanoo: Boolean = false,
    val isPassive: Boolean = false,
    val kind: String = "SHADOW", // "KIRA_MIRROR", "INK_WOLF", "BIMO_PLANT", "CACA_SUMMON", "SHADOW"
    val hp: Float = 200f,
    val maxHp: Float = 200f,
    val shieldHp: Float = 0f,
    val attackCooldown: Float = 0.8f,
    val skillCooldown: Float = 2.5f,
    val damageDealtTotal: Float = 0f,
    val controlledBySlot: Int = -1,
    val controlledTimer: Float = 0f,
    val hitApplied: Boolean = false,
    val hitFlashTimer: Float = 0f,
    val damage: Float = 15f,
    val summonCharId: CharacterId? = null,
    val summonMonsterId: String? = null,
    val displayName: String = "",
    val miniSusanooTimer: Float = 0f,
    val ultUsed: Boolean = false
)

data class InkWallEffect(
    val id: Int,
    val x: Float,
    val ownerSlot: Int,
    val ownerTeam: Int = ownerSlot % 2,
    val hp: Float = 250f,
    val maxHp: Float = 250f,
    val life: Float = 4f,
    val maxLife: Float = 4f
)

data class BlackHoleEffect(
    val id: Int,
    val x: Float,
    val y: Float,
    val ownerSlot: Int,
    val ownerTeam: Int = ownerSlot % 2,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val tickAcc: Float = 0f
)

data class SandHandEffect(
    val id: Int,
    val x: Float,
    val ownerSlot: Int,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class DalangPuppetVisual(
    val ownerSlot: Int,
    val index: Int, // 0 or 1
    val x: Float,
    val y: Float,
    val facing: Int,
    val attacking: Boolean = false,
    val giant: Boolean = false,
    val color: Color = Color(0xFFA855F7)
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
    val airAttackUsed: Boolean = false,
    val isAirAttack: Boolean = false,
    val landingLagTimer: Float = 0f,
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
    val landTimer: Float = 0f,
    val ultCutsceneTimer: Float = 0f,
    val isKneeling: Boolean = false,
    val bossPhase: Int = 1,
    val bossSummonedPhase2: Boolean = false,
    val bossBoostedPhase2: Boolean = false,
    val bossBoostedPhase3: Boolean = false,
    val usedUltimateThisMatch: Boolean = false,
    val isDead: Boolean = false,
    val ghostPositions: List<Pair<Float, Float>> = emptyList(),
    // === Passive & Status Immunity Fields (2s CC, 8s Mind-Control) ===
    val slowImmuneTimer: Float = 0f,
    val freezeImmuneTimer: Float = 0f,
    val rootImmuneTimer: Float = 0f,
    val blindTimer: Float = 0f,
    val blindImmuneTimer: Float = 0f,
    val reverseTimer: Float = 0f,
    val reverseImmuneTimer: Float = 0f,
    val controlImmuneTimer: Float = 0f,
    val ezaSpeedStacks: Int = 0,
    val ezaSpeedTimer: Float = 0f,
    val sintaWetSlowTimer: Float = 0f,
    val bimoNoHitTimer: Float = 0f,
    val bimoHitCount: Int = 0,
    val passiveCooldownTimer: Float = 0f,
    val gilangStoneShield: Float = 0f,
    val gilangNoHitTimer: Float = 0f,
    val gilangActionCount: Int = 0,
    val gilangWindBuffTimer: Float = 0f,
    val dewiHitCount: Int = 0,
    val nadiaHitStack: Int = 0,
    val nadiaStackTimer: Float = 0f,
    val nadiaSlowTriggerCount: Int = 0,
    val kianIdleTimer: Float = 0f,
    val kianInvisible: Boolean = false,
    val kianMomentumStacks: Int = 0,
    val kianMomentumTimer: Float = 0f,
    // === Buff & Mark Timers ===
    val kuramaModeTimer: Float = 0f,
    val sharinganMarkTimer: Float = 0f,
    val susanooTimer: Float = 0f,
    val susanooHitsLeft: Int = 0,
    val byakugouHits: Int = 0,
    // === 9 New Characters Fields ===
    val heavyGravityTimer: Float = 0f,
    val tikoPassiveTimer: Float = 0f,
    val hpHistory: List<Pair<Float, Float>> = emptyList(), // (timestamp, hp)
    val timeFrozenTimer: Float = 0f,
    val tikoFreezeLockTimer: Float = 0f,
    val melodyHits: Int = 0,
    val melodyBuffTimer: Float = 0f,
    val inkMarkTimer: Float = 0f,
    val drawingTimer: Float = 0f,
    val drawingSkillSlot: Int = 0,
    val ironAttractTimer: Float = 0f,
    val magnetAttachTimer: Float = 0f,
    val sandBodyTimer: Float = 0f,
    val threadMarkTimer: Float = 0f,
    val mindControlledTimer: Float = 0f,
    val mindControlledBySlot: Int = -1,
    val dalangControllingTimer: Float = 0f,
    val dalangControlTargetSlot: Int = -1,
    val dalangControlDmgTaken: Float = 0f,
    val isCacaSummon: Boolean = false,
    val pendingFusionRequest: Boolean = false,
    // === Fusion Duo Fields ===
    val isFusion: Boolean = false,
    val fusionPartnerChar: CharacterId? = null,
    val fusionPartnerSkinId: String = "",
    val fusionTimer: Float = 0f,
    val fusionName: String = "",
    val fusionSpecialTag: String = "", // "RAKA_SINTA", "NADIA_EZA", "DALANG_CACA", "KIRA_INKA", "AUTO"
    // === Original 4 New Characters Fields (Morva, Jusin, Sera, Damar) ===
    // Shared shields & status
    val genericShieldHp: Float = 0f,
    val genericShieldMaxHp: Float = 0f,
    val genericShieldTimer: Float = 0f,
    val fearTimer: Float = 0f,
    val sleepTimer: Float = 0f,
    val banishTimer: Float = 0f, // Kakashi Kamui banish
    val kamuiHideTimer: Float = 0f, // Obito passive Kamui vanish
    val kamuiNextDmgBoost: Boolean = false,
    // Morva
    val morvaRevived: Boolean = false,
    val morvaRevivingTimer: Float = 0f,
    val morvaAngelCdPending: Boolean = false,
    val morvaAngelDmgDealtPct: Float = 0f,
    // Jusin
    val karmaPassiveCd: Float = 0f,
    val karmaMarkTimer: Float = 0f,
    val karmaUltTimer: Float = 0f,
    val karmaHealAcc: Float = 0f,
    // Sera
    val seraSealTimer: Float = 0f,
    val graveLockTimer: Float = 0f,
    val graveLockBySlot: Int = -1,
    val seraChainTimer: Float = 0f,
    val seraChainTickAcc: Float = 0f,
    val seraChainBySlot: Int = -1,
    val summonLockTimer: Float = 0f,
    val seraShieldCd: Float = 0f,
    // Damar
    val kodamMode: Int = 0, // 0 = Rangga (Evil/Red), 1 = Sinta (Good/White)
    val kodamEmpowered: Boolean = false,
    val kodamSavedModeBeforeUlt: Int = 0,
    val damarUltTimer: Float = 0f,
    val damarUltStrikeAcc: Float = 0f,
    // Obito
    val obitoKamuiCharges: Int = 3,
    val obitoLowHpKamuiUsed: Boolean = false,
    val obitoZetsuCdPending: Boolean = false,
    val shinjuUltTimer: Float = 0f,
    val shinjuTickAcc: Float = 0f,
    val shinjuHealedTotal: Float = 0f,
    // Madara
    val blueSusanooTimer: Float = 0f,
    val juubiModeTimer: Float = 0f,
    val juubiGudodamaAcc: Float = 0f,
    val mugenMoonTimer: Float = 0f,
    // Kakashi
    val copiedSkillCharId: CharacterId? = null,
    val copiedSkillSlot: Int = 0,
    val copiedSkillName: String = "",
    val kakashiUpgradeTimer: Float = 0f,
    // Hashirama
    val sageModeTimer: Float = 0f,
    val buddhaHitsLeft: Int = 0,
    val buddhaHitAcc: Float = 0f,
    val passiveEnergyAcc: Float = 0f,
    val passiveHealAcc: Float = 0f,
    val isArcadeBoss: Boolean = false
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

// BAGIAN 11: Full-Fidelity Replay System (last 5 replays using REAL ArenaCanvas!)
data class ReplayFighterFrame(
    val x: Float,
    val y: Float,
    val hp: Float,
    val maxHp: Float,
    val energy: Float,
    val facing: Int,
    val action: FighterAction,
    val charId: CharacterId = CharacterId.EZA,
    val monsterId: String? = null,
    val skinId: String = "",
    val skillSlotActive: Int = 0,
    val skillPhase: SkillPhase = SkillPhase.NONE,
    val isBlocking: Boolean = false,
    val isKneeling: Boolean = false,
    val isDead: Boolean = false,
    val hitFlash: Boolean = false,
    val auraHex: Long = 0xFF9333EA,
    val scarfHex: Long = 0xFF7B3FE4,
    val eyeHex: Long = 0xFFFFFFFF,
    val displayName: String = "",
    val isFusion: Boolean = false,
    val fusionPartner: CharacterId? = null,
    val kuramaActive: Boolean = false,
    val susanooActive: Boolean = false
)

data class ReplayFrame(
    val t: Float,
    val p1: ReplayFighterFrame,
    val p2: ReplayFighterFrame,
    val p3: ReplayFighterFrame? = null,
    val p4: ReplayFighterFrame? = null,
    val isUltMoment: Boolean = false,
    val banner: String = "",
    val ultCasterSlot: Int = -1,
    val ultCasterChar: CharacterId = CharacterId.EZA,
    val ultTitle: String = ""
)

data class ReplayRecord(
    val id: String,
    val title: String,
    val date: String,
    val arenaId: ArenaId,
    val p1Char: CharacterId,
    val p2Char: CharacterId,
    val p3Char: CharacterId? = null,
    val p4Char: CharacterId? = null,
    val p1MonsterId: String? = null,
    val p2MonsterId: String? = null,
    val is2v2: Boolean = false,
    val winnerName: String,
    val durationSec: Int,
    val frames: List<ReplayFrame>
)

/**
 * In-memory cache storing EXACT full BattleSnapshot frames (sprites, projectiles, clones,
 * summons, slashes, particles, puppets, fusion, cracks, beams, ultimates) for the latest 5 replays
 * so Replay playback matches the real fight frame-for-frame!
 */
object ReplayMemoryCache {
    private val map = LinkedHashMap<String, List<BattleSnapshot>>()

    fun put(id: String, snapshots: List<BattleSnapshot>) {
        if (snapshots.isEmpty()) return
        map[id] = snapshots
        while (map.size > 5) {
            val oldest = map.keys.firstOrNull() ?: break
            map.remove(oldest)
        }
    }

    fun get(id: String): List<BattleSnapshot>? = map[id]

    fun clear() = map.clear()
}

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
    val screenShakeEnabled: Boolean = true,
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
    val totalMonstersDefeated: Int = 0,
    val favoriteChars: Set<CharacterId> = emptySet(),
    val customUi: CustomUiConfig = CustomUiConfig.fromPreset(CustomUiPreset.STANDAR),
    val arcadeProgress: ArcadeProgress? = null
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
    val replayAvailable: Boolean = false,
    val tournamentRound: Int = -1,
    val tournamentCanAdvance: Boolean = false,
    val tournamentFinalWin: Boolean = false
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
    val ultimateCutInTimer: Float = 0f,
    val ultimateCutInDuration: Float = 0.5f,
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
    val inkWalls: List<InkWallEffect> = emptyList(),
    val blackHoles: List<BlackHoleEffect> = emptyList(),
    val sandHands: List<SandHandEffect> = emptyList(),
    val dalangPuppets: List<DalangPuppetVisual> = emptyList(),
    val canFuseTeam0: Boolean = false,
    val canFuseTeam1: Boolean = false,
    val fusionUsedTeam0: Boolean = false,
    val fusionUsedTeam1: Boolean = false,
    val mugenMoonGlobalTimer: Float = 0f,
    val shinjuBgGlobalTimer: Float = 0f,
    val buddhaBgGlobalTimer: Float = 0f,
    val chaosEffect: ChaosEffect? = null,
    val chaosEffectTimer: Float = 0f,
    val chaosNextTimer: Float = 15f,
    val chaosAnnounceTimer: Float = 0f,
    val arcadeStage: Int = 0, // 1..8
    val arcadeTotalStages: Int = 8,
    val isPaused: Boolean = false,
    val matchResult: MatchResult? = null
)
