package com.example.game

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class GameStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("stickman_roh_prefs", Context.MODE_PRIVATE)

    fun loadProfile(): PlayerProfile {
        val defaultUnlocked = GameData.skins.filter { it.isDefault }.map { it.id }.toSet()
        val storedUnlocked = prefs.getStringSet(KEY_UNLOCKED_SKINS, emptySet()) ?: emptySet()
        val mergedUnlocked = defaultUnlocked + storedUnlocked
        val redeemed = prefs.getStringSet(KEY_REDEEMED_CODES, emptySet()) ?: emptySet()
        val usedCheats = prefs.getStringSet(KEY_USED_CHEATS, emptySet()) ?: emptySet()
        val discoveredMonsters = prefs.getStringSet(KEY_DISCOVERED_MONSTERS, emptySet()) ?: emptySet()
        val unlockedSecrets = (prefs.getStringSet(KEY_SECRET_CHARS, emptySet()) ?: emptySet())
            .mapNotNull { runCatching { CharacterId.valueOf(it) }.getOrNull() }
            .toSet()

        val selectedSkins = mutableMapOf<CharacterId, String>()
        val upgrades = mutableMapOf<CharacterId, StatUpgrade>()
        for (char in GameData.playableCharacters) {
            val saved = prefs.getString("${KEY_SELECTED_SKIN_PREFIX}${char.id.name}", null)
            val valid = if (saved != null && mergedUnlocked.contains(saved)) saved else GameData.getDefaultSkin(char.id).id
            selectedSkins[char.id] = valid

            upgrades[char.id] = StatUpgrade(
                damageLv = prefs.getInt("${KEY_UPG_PREFIX}${char.id.name}_dmg", 1).coerceIn(1, GameData.MAX_STAT_LEVEL),
                hpLv = prefs.getInt("${KEY_UPG_PREFIX}${char.id.name}_hp", 1).coerceIn(1, GameData.MAX_STAT_LEVEL),
                speedLv = prefs.getInt("${KEY_UPG_PREFIX}${char.id.name}_spd", 1).coerceIn(1, GameData.MAX_STAT_LEVEL),
                energyLv = prefs.getInt("${KEY_UPG_PREFIX}${char.id.name}_eng", 1).coerceIn(1, GameData.MAX_STAT_LEVEL)
            )
        }

        val charName = prefs.getString(KEY_SELECTED_CHAR, CharacterId.EZA.name)
        val parsedChar = runCatching { CharacterId.valueOf(charName ?: "") }.getOrDefault(CharacterId.EZA)
        val selectedChar = if (GameData.getCharacter(parsedChar).isPlayable &&
            (!GameData.getCharacter(parsedChar).isSecret || unlockedSecrets.contains(parsedChar))
        ) parsedChar else CharacterId.EZA

        val level = prefs.getInt(KEY_LEVEL, 1).coerceAtLeast(1)
        val arenaName = prefs.getString(KEY_SELECTED_ARENA, ArenaId.SEKOLAH.name)
        val parsedArena = runCatching { ArenaId.valueOf(arenaName ?: "") }.getOrDefault(ArenaId.SEKOLAH)
        val selectedArena = if (parsedArena.unlockLevel <= level) parsedArena else ArenaId.SEKOLAH

        val diffName = prefs.getString(KEY_DIFFICULTY, BotDifficulty.MEDIUM.name)
        val difficulty = runCatching { BotDifficulty.valueOf(diffName ?: "") }.getOrDefault(BotDifficulty.MEDIUM)

        // Story stars
        val stars = mutableMapOf<Int, Int>()
        for (i in 1..GameData.storyStages.size) {
            val s = prefs.getInt("${KEY_STORY_STARS_PREFIX}$i", 0)
            if (s > 0) stars[i] = s
        }

        // Daily missions (auto reset at midnight!)
        val today = GameData.todayKey()
        val storedDate = prefs.getString(KEY_DAILY_DATE, "") ?: ""
        val dailyTypes: List<MissionType>
        val dailyProg = mutableMapOf<MissionType, Int>()
        val dailyClaimed = mutableSetOf<MissionType>()
        if (storedDate == today) {
            dailyTypes = (prefs.getString(KEY_DAILY_TYPES, "") ?: "")
                .split(",").filter { it.isNotBlank() }
                .mapNotNull { runCatching { MissionType.valueOf(it) }.getOrNull() }
                .ifEmpty { GameData.pickDailyMissions(today) }
            dailyTypes.forEach { m ->
                dailyProg[m] = prefs.getInt("${KEY_DAILY_PROG_PREFIX}${m.name}", 0)
                if (prefs.getBoolean("${KEY_DAILY_CLAIM_PREFIX}${m.name}", false)) dailyClaimed.add(m)
            }
        } else {
            dailyTypes = GameData.pickDailyMissions(today)
        }

        // Weekly mission
        val wk = GameData.weekKey()
        val storedWk = prefs.getString(KEY_WEEKLY_KEY, "") ?: ""
        val wkProg = if (storedWk == wk) prefs.getInt(KEY_WEEKLY_PROG, 0) else 0
        val wkClaimed = if (storedWk == wk) prefs.getBoolean(KEY_WEEKLY_CLAIM, false) else false

        val lb = LeaderboardStats(
            fastestBossSec = prefs.getInt(KEY_LB_BOSS_SEC, 0),
            fastestBossDate = prefs.getString(KEY_LB_BOSS_DATE, "-") ?: "-",
            highestSurvivalWave = prefs.getInt(KEY_LB_SURV_WAVE, 0),
            highestSurvivalDate = prefs.getString(KEY_LB_SURV_DATE, "-") ?: "-",
            fastestBossRushSec = prefs.getInt(KEY_LB_BR_SEC, 0),
            fastestBossRushDate = prefs.getString(KEY_LB_BR_DATE, "-") ?: "-",
            totalWins = prefs.getInt(KEY_WINS, 0),
            totalMonstersDefeated = prefs.getInt(KEY_MONSTERS_KILLED, 0),
            bestCombo = prefs.getInt(KEY_BEST_COMBO, 0),
            bestComboDate = prefs.getString(KEY_LB_COMBO_DATE, "-") ?: "-"
        )

        return PlayerProfile(
            coins = prefs.getInt(KEY_COINS, 600),
            trophies = prefs.getInt(KEY_TROPHIES, 0),
            level = level,
            xp = prefs.getInt(KEY_XP, 0),
            totalWins = prefs.getInt(KEY_WINS, 0),
            bestCombo = prefs.getInt(KEY_BEST_COMBO, 0),
            highestStoryStage = prefs.getInt(KEY_STORY_STAGE, 1).coerceIn(1, GameData.storyStages.size),
            storyStars = stars,
            redeemedCodes = redeemed.toSet(),
            usedCheatCodes = usedCheats.toSet(),
            unlockedSkinIds = mergedUnlocked,
            unlockedSecretChars = unlockedSecrets,
            discoveredMonsterIds = discoveredMonsters.toSet(),
            selectedSkins = selectedSkins,
            upgrades = upgrades,
            selectedCharacter = selectedChar,
            selectedArena = selectedArena,
            difficulty = difficulty,
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            screenShakeEnabled = prefs.getBoolean(KEY_SCREEN_SHAKE, true),
            musicVolume = prefs.getFloat(KEY_MUSIC_VOL, 0.55f).coerceIn(0f, 1f),
            sfxVolume = prefs.getFloat(KEY_SFX_VOL, 0.85f).coerceIn(0f, 1f),
            isMuted = prefs.getBoolean(KEY_MUTED, false),
            dailyDateKey = today,
            dailyMissionTypes = dailyTypes,
            dailyProgress = dailyProg,
            dailyClaimed = dailyClaimed,
            weeklyKey = wk,
            weeklyProgress = wkProg,
            weeklyClaimed = wkClaimed,
            leaderboard = lb,
            totalMonstersDefeated = prefs.getInt(KEY_MONSTERS_KILLED, 0),
            favoriteChars = (prefs.getStringSet(KEY_FAVORITE_CHARS, emptySet()) ?: emptySet())
                .mapNotNull { runCatching { CharacterId.valueOf(it) }.getOrNull() }
                .filter { GameData.getCharacter(it).isPlayable }
                .toSet(),
            customUi = CustomUiConfig.fromJsonString(prefs.getString(KEY_CUSTOM_UI_JSON, null)),
            arcadeProgress = ArcadeProgress.fromJsonString(prefs.getString(KEY_ARCADE_PROGRESS_JSON, null))
        )
    }

    fun saveProfile(profile: PlayerProfile) {
        val editor = prefs.edit()
        editor.putInt(KEY_COINS, profile.coins)
        editor.putInt(KEY_TROPHIES, profile.trophies)
        editor.putInt(KEY_LEVEL, profile.level)
        editor.putInt(KEY_XP, profile.xp)
        editor.putInt(KEY_WINS, profile.totalWins)
        editor.putInt(KEY_BEST_COMBO, profile.bestCombo)
        editor.putInt(KEY_STORY_STAGE, profile.highestStoryStage)
        editor.putStringSet(KEY_REDEEMED_CODES, profile.redeemedCodes)
        editor.putStringSet(KEY_USED_CHEATS, profile.usedCheatCodes)
        editor.putStringSet(KEY_UNLOCKED_SKINS, profile.unlockedSkinIds)
        editor.putStringSet(KEY_SECRET_CHARS, profile.unlockedSecretChars.map { it.name }.toSet())
        editor.putStringSet(KEY_DISCOVERED_MONSTERS, profile.discoveredMonsterIds)
        profile.storyStars.forEach { (stage, stars) ->
            editor.putInt("${KEY_STORY_STARS_PREFIX}$stage", stars)
        }
        profile.selectedSkins.forEach { (charId, skinId) ->
            editor.putString("${KEY_SELECTED_SKIN_PREFIX}${charId.name}", skinId)
        }
        profile.upgrades.forEach { (charId, upg) ->
            editor.putInt("${KEY_UPG_PREFIX}${charId.name}_dmg", upg.damageLv)
            editor.putInt("${KEY_UPG_PREFIX}${charId.name}_hp", upg.hpLv)
            editor.putInt("${KEY_UPG_PREFIX}${charId.name}_spd", upg.speedLv)
            editor.putInt("${KEY_UPG_PREFIX}${charId.name}_eng", upg.energyLv)
        }
        editor.putString(KEY_SELECTED_CHAR, profile.selectedCharacter.name)
        editor.putString(KEY_SELECTED_ARENA, profile.selectedArena.name)
        editor.putString(KEY_DIFFICULTY, profile.difficulty.name)
        editor.putBoolean(KEY_SOUND, profile.soundEnabled)
        editor.putBoolean(KEY_VIBRATION, profile.vibrationEnabled)
        editor.putBoolean(KEY_SCREEN_SHAKE, profile.screenShakeEnabled)
        editor.putFloat(KEY_MUSIC_VOL, profile.musicVolume)
        editor.putFloat(KEY_SFX_VOL, profile.sfxVolume)
        editor.putBoolean(KEY_MUTED, profile.isMuted)

        editor.putString(KEY_DAILY_DATE, profile.dailyDateKey)
        editor.putString(KEY_DAILY_TYPES, profile.dailyMissionTypes.joinToString(",") { it.name })
        profile.dailyMissionTypes.forEach { m ->
            editor.putInt("${KEY_DAILY_PROG_PREFIX}${m.name}", profile.dailyProgress[m] ?: 0)
            editor.putBoolean("${KEY_DAILY_CLAIM_PREFIX}${m.name}", profile.dailyClaimed.contains(m))
        }
        editor.putString(KEY_WEEKLY_KEY, profile.weeklyKey)
        editor.putInt(KEY_WEEKLY_PROG, profile.weeklyProgress)
        editor.putBoolean(KEY_WEEKLY_CLAIM, profile.weeklyClaimed)

        editor.putInt(KEY_LB_BOSS_SEC, profile.leaderboard.fastestBossSec)
        editor.putString(KEY_LB_BOSS_DATE, profile.leaderboard.fastestBossDate)
        editor.putInt(KEY_LB_SURV_WAVE, profile.leaderboard.highestSurvivalWave)
        editor.putString(KEY_LB_SURV_DATE, profile.leaderboard.highestSurvivalDate)
        editor.putInt(KEY_LB_BR_SEC, profile.leaderboard.fastestBossRushSec)
        editor.putString(KEY_LB_BR_DATE, profile.leaderboard.fastestBossRushDate)
        editor.putString(KEY_LB_COMBO_DATE, profile.leaderboard.bestComboDate)
        editor.putInt(KEY_MONSTERS_KILLED, profile.totalMonstersDefeated)
        editor.putStringSet(KEY_FAVORITE_CHARS, profile.favoriteChars.map { it.name }.toSet())
        editor.putString(KEY_CUSTOM_UI_JSON, profile.customUi.toJsonString())
        if (profile.arcadeProgress != null) {
            editor.putString(KEY_ARCADE_PROGRESS_JSON, profile.arcadeProgress.toJsonString())
        } else {
            editor.remove(KEY_ARCADE_PROGRESS_JSON)
        }
        editor.apply()
    }

    fun loadReplays(): List<ReplayRecord> {
        val raw = prefs.getString(KEY_REPLAYS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val framesArr = o.getJSONArray("frames")
                    val frames = buildList {
                        for (j in 0 until framesArr.length()) {
                            val f = framesArr.getJSONObject(j)
                            add(
                                ReplayFrame(
                                    t = f.getDouble("t").toFloat(),
                                    p1 = decodeFighterFrame(f.getJSONObject("p1")),
                                    p2 = decodeFighterFrame(f.getJSONObject("p2")),
                                    p3 = f.optJSONObject("p3")?.let { decodeFighterFrame(it) },
                                    p4 = f.optJSONObject("p4")?.let { decodeFighterFrame(it) },
                                    isUltMoment = f.optBoolean("ult", false),
                                    banner = f.optString("b", ""),
                                    ultCasterSlot = f.optInt("uc", -1),
                                    ultCasterChar = runCatching { CharacterId.valueOf(f.optString("ucc", "EZA")) }.getOrDefault(CharacterId.EZA),
                                    ultTitle = f.optString("ut", "")
                                )
                            )
                        }
                    }
                    add(
                        ReplayRecord(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            date = o.getString("date"),
                            arenaId = runCatching { ArenaId.valueOf(o.getString("arena")) }.getOrDefault(ArenaId.SEKOLAH),
                            p1Char = runCatching { CharacterId.valueOf(o.getString("p1Char")) }.getOrDefault(CharacterId.EZA),
                            p2Char = runCatching { CharacterId.valueOf(o.getString("p2Char")) }.getOrDefault(CharacterId.RAKA),
                            p3Char = o.optString("p3Char").takeIf { it.isNotBlank() }?.let { runCatching { CharacterId.valueOf(it) }.getOrNull() },
                            p4Char = o.optString("p4Char").takeIf { it.isNotBlank() }?.let { runCatching { CharacterId.valueOf(it) }.getOrNull() },
                            p1MonsterId = o.optString("p1M").ifBlank { null },
                            p2MonsterId = o.optString("p2M").ifBlank { null },
                            is2v2 = o.optBoolean("is2v2", false),
                            winnerName = o.getString("winner"),
                            durationSec = o.getInt("dur"),
                            frames = frames
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveReplays(replays: List<ReplayRecord>) {
        runCatching {
            val capped = replays.take(5)
            val arr = JSONArray()
            capped.forEach { r ->
                val o = JSONObject()
                o.put("id", r.id)
                o.put("title", r.title)
                o.put("date", r.date)
                o.put("arena", r.arenaId.name)
                o.put("p1Char", r.p1Char.name)
                o.put("p2Char", r.p2Char.name)
                if (r.p3Char != null) o.put("p3Char", r.p3Char.name)
                if (r.p4Char != null) o.put("p4Char", r.p4Char.name)
                o.put("p1M", r.p1MonsterId ?: "")
                o.put("p2M", r.p2MonsterId ?: "")
                if (r.is2v2) o.put("is2v2", true)
                o.put("winner", r.winnerName)
                o.put("dur", r.durationSec)
                val framesArr = JSONArray()
                r.frames.forEach { f ->
                    val fo = JSONObject()
                    fo.put("t", f.t.toDouble())
                    fo.put("p1", encodeFighterFrame(f.p1))
                    fo.put("p2", encodeFighterFrame(f.p2))
                    if (f.p3 != null) fo.put("p3", encodeFighterFrame(f.p3))
                    if (f.p4 != null) fo.put("p4", encodeFighterFrame(f.p4))
                    if (f.isUltMoment) fo.put("ult", true)
                    if (f.banner.isNotEmpty()) fo.put("b", f.banner)
                    if (f.ultCasterSlot >= 0) {
                        fo.put("uc", f.ultCasterSlot)
                        fo.put("ucc", f.ultCasterChar.name)
                        fo.put("ut", f.ultTitle)
                    }
                    framesArr.put(fo)
                }
                o.put("frames", framesArr)
                arr.put(o)
            }
            prefs.edit().putString(KEY_REPLAYS_JSON, arr.toString()).apply()
        }
    }

    private fun encodeFighterFrame(ff: ReplayFighterFrame): JSONObject = JSONObject().apply {
        put("x", ff.x.toDouble())
        put("y", ff.y.toDouble())
        put("hp", ff.hp.toDouble())
        put("mhp", ff.maxHp.toDouble())
        put("en", ff.energy.toDouble())
        put("fc", ff.facing)
        put("ac", ff.action.name)
        put("cid", ff.charId.name)
        if (!ff.monsterId.isNullOrBlank()) put("mid", ff.monsterId)
        if (ff.skinId.isNotBlank()) put("sk", ff.skinId)
        if (ff.skillSlotActive != 0) put("ss", ff.skillSlotActive)
        if (ff.skillPhase != SkillPhase.NONE) put("sp", ff.skillPhase.name)
        if (ff.isBlocking) put("bl", true)
        if (ff.isKneeling) put("kn", true)
        if (ff.isDead) put("dd", true)
        if (ff.hitFlash) put("hf", true)
        put("au", ff.auraHex)
        put("sc", ff.scarfHex)
        put("ey", ff.eyeHex)
        if (ff.displayName.isNotBlank()) put("dn", ff.displayName)
        if (ff.isFusion) put("fu", true)
        if (ff.fusionPartner != null) put("fp", ff.fusionPartner.name)
        if (ff.kuramaActive) put("ku", true)
        if (ff.susanooActive) put("su", true)
    }

    private fun decodeFighterFrame(o: JSONObject): ReplayFighterFrame = ReplayFighterFrame(
        x = o.getDouble("x").toFloat(),
        y = o.getDouble("y").toFloat(),
        hp = o.getDouble("hp").toFloat(),
        maxHp = o.getDouble("mhp").toFloat(),
        energy = o.getDouble("en").toFloat(),
        facing = o.getInt("fc"),
        action = runCatching { FighterAction.valueOf(o.getString("ac")) }.getOrDefault(FighterAction.IDLE),
        charId = runCatching { CharacterId.valueOf(o.optString("cid", "EZA")) }.getOrDefault(CharacterId.EZA),
        monsterId = o.optString("mid").ifBlank { null },
        skinId = o.optString("sk", ""),
        skillSlotActive = o.optInt("ss", 0),
        skillPhase = runCatching { SkillPhase.valueOf(o.optString("sp", "NONE")) }.getOrDefault(SkillPhase.NONE),
        isBlocking = o.optBoolean("bl", false),
        isKneeling = o.optBoolean("kn", false),
        isDead = o.optBoolean("dd", false),
        hitFlash = o.optBoolean("hf", false),
        auraHex = o.optLong("au", 0xFF9333EA),
        scarfHex = o.optLong("sc", 0xFF7B3FE4),
        eyeHex = o.optLong("ey", 0xFFFFFFFF),
        displayName = o.optString("dn", ""),
        isFusion = o.optBoolean("fu", false),
        fusionPartner = o.optString("fp").takeIf { it.isNotBlank() }?.let { runCatching { CharacterId.valueOf(it) }.getOrNull() },
        kuramaActive = o.optBoolean("ku", false),
        susanooActive = o.optBoolean("su", false)
    )

    fun resetProgress(): PlayerProfile {
        prefs.edit().clear().apply()
        return loadProfile()
    }

    companion object {
        private const val KEY_COINS = "coins"
        private const val KEY_TROPHIES = "trophies"
        private const val KEY_LEVEL = "level"
        private const val KEY_XP = "xp"
        private const val KEY_WINS = "total_wins"
        private const val KEY_BEST_COMBO = "best_combo"
        private const val KEY_STORY_STAGE = "story_stage"
        private const val KEY_STORY_STARS_PREFIX = "story_star_"
        private const val KEY_REDEEMED_CODES = "redeemed_codes"
        private const val KEY_USED_CHEATS = "used_cheats"
        private const val KEY_UNLOCKED_SKINS = "unlocked_skins"
        private const val KEY_SECRET_CHARS = "secret_chars"
        private const val KEY_DISCOVERED_MONSTERS = "discovered_monsters"
        private const val KEY_SELECTED_SKIN_PREFIX = "selected_skin_"
        private const val KEY_UPG_PREFIX = "upg_"
        private const val KEY_SELECTED_CHAR = "selected_character"
        private const val KEY_SELECTED_ARENA = "selected_arena"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_SCREEN_SHAKE = "screen_shake_enabled"
        private const val KEY_MUSIC_VOL = "music_volume"
        private const val KEY_SFX_VOL = "sfx_volume"
        private const val KEY_MUTED = "is_muted"
        private const val KEY_DAILY_DATE = "daily_date"
        private const val KEY_DAILY_TYPES = "daily_types"
        private const val KEY_DAILY_PROG_PREFIX = "daily_prog_"
        private const val KEY_DAILY_CLAIM_PREFIX = "daily_claim_"
        private const val KEY_WEEKLY_KEY = "weekly_key"
        private const val KEY_WEEKLY_PROG = "weekly_prog"
        private const val KEY_WEEKLY_CLAIM = "weekly_claim"
        private const val KEY_LB_BOSS_SEC = "lb_boss_sec"
        private const val KEY_LB_BOSS_DATE = "lb_boss_date"
        private const val KEY_LB_SURV_WAVE = "lb_surv_wave"
        private const val KEY_LB_SURV_DATE = "lb_surv_date"
        private const val KEY_LB_BR_SEC = "lb_br_sec"
        private const val KEY_LB_BR_DATE = "lb_br_date"
        private const val KEY_LB_COMBO_DATE = "lb_combo_date"
        private const val KEY_MONSTERS_KILLED = "monsters_killed"
        private const val KEY_REPLAYS_JSON = "replays_json"
        private const val KEY_FAVORITE_CHARS = "favorite_chars"
        private const val KEY_CUSTOM_UI_JSON = "custom_ui_json"
        private const val KEY_ARCADE_PROGRESS_JSON = "arcade_progress_json"
    }
}
