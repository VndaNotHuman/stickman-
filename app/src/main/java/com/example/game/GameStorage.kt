package com.example.game

import android.content.Context
import android.content.SharedPreferences

class GameStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("stickman_roh_prefs", Context.MODE_PRIVATE)

    fun loadProfile(): PlayerProfile {
        val defaultUnlocked = GameData.skins.filter { it.isDefault }.map { it.id }.toSet()
        val storedUnlocked = prefs.getStringSet(KEY_UNLOCKED_SKINS, emptySet()) ?: emptySet()
        val mergedUnlocked = defaultUnlocked + storedUnlocked
        val redeemed = prefs.getStringSet(KEY_REDEEMED_CODES, emptySet()) ?: emptySet()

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
        val selectedChar = runCatching { CharacterId.valueOf(charName ?: "") }.getOrDefault(CharacterId.EZA)
            .let { if (GameData.getCharacter(it).isPlayable) it else CharacterId.EZA }

        val level = prefs.getInt(KEY_LEVEL, 1).coerceAtLeast(1)
        val arenaName = prefs.getString(KEY_SELECTED_ARENA, ArenaId.SEKOLAH.name)
        val parsedArena = runCatching { ArenaId.valueOf(arenaName ?: "") }.getOrDefault(ArenaId.SEKOLAH)
        val selectedArena = if (parsedArena.unlockLevel <= level) parsedArena else ArenaId.SEKOLAH

        val diffName = prefs.getString(KEY_DIFFICULTY, BotDifficulty.MEDIUM.name)
        val difficulty = runCatching { BotDifficulty.valueOf(diffName ?: "") }.getOrDefault(BotDifficulty.MEDIUM)

        return PlayerProfile(
            coins = prefs.getInt(KEY_COINS, 600),
            trophies = prefs.getInt(KEY_TROPHIES, 0),
            level = level,
            xp = prefs.getInt(KEY_XP, 0),
            totalWins = prefs.getInt(KEY_WINS, 0),
            bestCombo = prefs.getInt(KEY_BEST_COMBO, 0),
            highestStoryStage = prefs.getInt(KEY_STORY_STAGE, 1).coerceIn(1, GameData.storyStages.size),
            redeemedCodes = redeemed.toSet(),
            unlockedSkinIds = mergedUnlocked,
            selectedSkins = selectedSkins,
            upgrades = upgrades,
            selectedCharacter = selectedChar,
            selectedArena = selectedArena,
            difficulty = difficulty,
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true)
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
        editor.putStringSet(KEY_UNLOCKED_SKINS, profile.unlockedSkinIds)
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
        editor.apply()
    }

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
        private const val KEY_REDEEMED_CODES = "redeemed_codes"
        private const val KEY_UNLOCKED_SKINS = "unlocked_skins"
        private const val KEY_SELECTED_SKIN_PREFIX = "selected_skin_"
        private const val KEY_UPG_PREFIX = "upg_"
        private const val KEY_SELECTED_CHAR = "selected_character"
        private const val KEY_SELECTED_ARENA = "selected_arena"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_VIBRATION = "vibration_enabled"
    }
}
