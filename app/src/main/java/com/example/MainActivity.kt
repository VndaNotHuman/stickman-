package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.game.ArcadeProgress
import com.example.game.ArenaId
import com.example.game.BattleEngine
import com.example.game.BattleSnapshot
import com.example.game.BgmTrack
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.GachaResult
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.GameStorage
import com.example.game.HeroGuideData
import com.example.game.MatchResult
import com.example.game.MissionType
import com.example.game.PlayerProfile
import com.example.game.ReplayRecord
import com.example.game.ScreenRoute
import com.example.game.SkinDef
import com.example.game.SoundEffectsManager
import com.example.game.StatUpgrade
import com.example.game.TournamentSlot
import com.example.game.TrainingBehavior
import com.example.ui.screens.AiVsAiSetupScreen
import com.example.ui.screens.ArcadeCompleteScreen
import com.example.ui.screens.ArcadeSetupScreen
import com.example.ui.screens.ArenaSelectScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.CustomUiEditorScreen
import com.example.ui.screens.DailyMissionsScreen
import com.example.ui.screens.DuoSetupScreen
import com.example.ui.screens.GachaScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MonsterpediaScreen
import com.example.ui.screens.RedeemCodeDialog
import com.example.ui.screens.RedeemOutcome
import com.example.ui.screens.ReplayScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.SkinCollectionScreen
import com.example.ui.screens.StoryStageSelectScreen
import com.example.ui.screens.SurvivalBossRushSetupScreen
import com.example.ui.screens.TournamentScreen
import com.example.ui.screens.TrainingSetupScreen
import com.example.ui.screens.UpgradeScreen
import com.example.ui.screens.UpgradeStatType
import com.example.ui.theme.StickmanRohTheme
import kotlin.math.max

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        }

        // Tombol volume HP mengatur volume media (suara game).
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC

        val storage = GameStorage(this)
        val sfx = SoundEffectsManager(this)

        setContent {
            StickmanRohTheme {
                var profile by remember {
                    val loaded = storage.loadProfile()
                    val today = GameData.todayKey()
                    val week = GameData.weekKey()
                    var synced = loaded
                    if (synced.dailyDateKey != today || synced.dailyMissionTypes.size != 3) {
                        synced = synced.copy(
                            dailyDateKey = today,
                            dailyMissionTypes = GameData.pickDailyMissions(today),
                            dailyProgress = emptyMap(),
                            dailyClaimed = emptySet()
                        )
                    }
                    if (synced.weeklyKey != week) {
                        synced = synced.copy(
                            weeklyKey = week,
                            weeklyProgress = 0,
                            weeklyClaimed = false
                        )
                    }
                    if (synced != loaded) storage.saveProfile(synced)
                    mutableStateOf(synced)
                }

                var replays by remember { mutableStateOf(storage.loadReplays()) }
                var screen by remember { mutableStateOf(ScreenRoute.MAIN_MENU) }
                var currentMode by remember { mutableStateOf(GameMode.VS_BOT) }
                var activeStoryStage by remember { mutableIntStateOf(1) }

                // Fighter selections for standard + extra modes
                var p1CharOverride by remember { mutableStateOf<CharacterId?>(null) }
                var p1MonsterId by remember { mutableStateOf<String?>(null) }
                var p2Char by remember { mutableStateOf(CharacterId.RAKA) }
                var p2MonsterId by remember { mutableStateOf<String?>(null) }
                var p3Char by remember { mutableStateOf<CharacterId?>(null) }
                var p4Char by remember { mutableStateOf<CharacterId?>(null) }
                var activeDiff by remember { mutableStateOf(profile.difficulty) }
                var activeTrainingBehavior by remember { mutableStateOf(TrainingBehavior.DIAM) }
                var activeArena by remember { mutableStateOf(profile.selectedArena) }
                var activeArcadeStage by remember { mutableIntStateOf(0) }
                var activeArcadeStartHp by remember { mutableStateOf<Float?>(null) }
                var activeArcadeIsBoss by remember { mutableStateOf(false) }

                var showSettings by remember { mutableStateOf(false) }
                var showCustomUiEditor by remember { mutableStateOf(false) }
                var showRedeem by remember { mutableStateOf(false) }
                var lastGachaResult by remember { mutableStateOf<GachaResult?>(null) }
                var tournamentState by remember { mutableStateOf(GameData.buildNewTournament(profile.selectedCharacter)) }

                // Keep audio settings synchronized
                sfx.soundEnabled = profile.soundEnabled
                sfx.vibrationEnabled = profile.vibrationEnabled
                sfx.musicVolume = profile.musicVolume
                sfx.sfxVolume = profile.sfxVolume
                sfx.isMuted = profile.isMuted

                // Switch BGM automatically based on current screen / fight
                LaunchedEffect(screen, currentMode, p2Char, activeStoryStage, activeArcadeIsBoss) {
                    val track = when {
                        screen != ScreenRoute.BATTLE -> BgmTrack.MENU
                        currentMode == GameMode.BOSS_RUSH ||
                            (currentMode == GameMode.ARCADE && activeArcadeIsBoss) ||
                            p2Char == CharacterId.KEPALA_SEKOLAH_IBLIS ||
                            p2Char == CharacterId.BAYANGAN_EZA ||
                            (currentMode == GameMode.STORY && activeStoryStage >= 9) -> BgmTrack.BOSS
                        else -> BgmTrack.BATTLE
                    }
                    sfx.setBgm(track)
                }

                DisposableEffect(Unit) {
                    onDispose { sfx.release() }
                }

                fun updateProfile(newProfile: PlayerProfile) {
                    profile = newProfile
                    storage.saveProfile(newProfile)
                }

                fun toggleFavorite(charId: CharacterId) {
                    sfx.playUiClick()
                    val nextFavs = if (profile.favoriteChars.contains(charId)) {
                        profile.favoriteChars - charId
                    } else {
                        profile.favoriteChars + charId
                    }
                    updateProfile(profile.copy(favoriteChars = nextFavs))
                }

                fun tryHeroInTraining(charId: CharacterId) {
                    sfx.playUiClick()
                    currentMode = GameMode.TRAINING
                    p1CharOverride = charId
                    p1MonsterId = null
                    p2Char = if (charId == CharacterId.RAKA) CharacterId.SINTA else CharacterId.RAKA
                    p2MonsterId = null
                    p3Char = null
                    p4Char = null
                    activeTrainingBehavior = TrainingBehavior.DIAM
                    activeDiff = BotDifficulty.MEDIUM
                    activeArena = profile.selectedArena
                    screen = ScreenRoute.BATTLE
                }

                fun startStoryStage(stageNum: Int) {
                    val stage = GameData.storyStages.firstOrNull { it.stageNumber == stageNum } ?: return
                    currentMode = GameMode.STORY
                    activeStoryStage = stage.stageNumber
                    p1CharOverride = stage.assignedHero
                    p1MonsterId = null
                    p2Char = stage.enemyId
                    p2MonsterId = stage.monsterId
                    p3Char = null
                    p4Char = null
                    activeDiff = profile.difficulty
                    activeArena = stage.arenaId
                    screen = ScreenRoute.BATTLE
                }

                fun startArcadeStage(prog: ArcadeProgress) {
                    currentMode = GameMode.ARCADE
                    activeArcadeStage = prog.stageNumber
                    activeArcadeStartHp = prog.currentHp
                    activeArcadeIsBoss = prog.isBossStage
                    p1CharOverride = prog.heroId
                    p1MonsterId = null
                    p2Char = prog.currentOpponent
                    p2MonsterId = null
                    p3Char = null
                    p4Char = null
                    activeDiff = when (prog.stageNumber) {
                        1, 2 -> BotDifficulty.EASY
                        3, 4 -> BotDifficulty.MEDIUM
                        5, 6 -> BotDifficulty.HARD
                        else -> BotDifficulty.MAX
                    }
                    activeArena = ArenaId.entries[prog.currentStage % ArenaId.entries.size]
                    screen = ScreenRoute.BATTLE
                }

                fun startTournamentMatch() {
                    val t = tournamentState
                    val opponentSlot: TournamentSlot = when (t.round) {
                        0 -> t.qfParticipants.getOrNull(1) ?: return
                        1 -> t.sfParticipants.getOrNull(1) ?: return
                        2 -> t.finalParticipants.getOrNull(1) ?: return
                        else -> return
                    }
                    currentMode = GameMode.TOURNAMENT
                    p1CharOverride = null
                    p1MonsterId = null
                    p2Char = opponentSlot.characterId
                    p2MonsterId = null
                    p3Char = null
                    p4Char = null
                    activeDiff = when (t.round) {
                        0 -> BotDifficulty.EASY
                        1 -> BotDifficulty.HARD
                        else -> BotDifficulty.MAX
                    }
                    activeArena = when (t.round) {
                        0 -> ArenaId.SEKOLAH
                        1 -> ArenaId.GOR
                        else -> ArenaId.ATAP
                    }
                    screen = ScreenRoute.BATTLE
                }

                fun advanceTournamentBracket(playerWon: Boolean): Pair<Int, String> {
                    val t = tournamentState
                    return when (t.round) {
                        0 -> {
                            val qf = t.qfParticipants.toMutableList()
                            if (playerWon) {
                                qf[1] = qf[1].copy(eliminated = true)
                                qf[3] = qf[3].copy(eliminated = true)
                                qf[5] = qf[5].copy(eliminated = true)
                                qf[6] = qf[6].copy(eliminated = true)
                                val sf = listOf(qf[0], qf[2], qf[4], qf[7])
                                tournamentState = t.copy(round = 1, qfParticipants = qf, sfParticipants = sf)
                                0 to "Lolos ke Semifinal!"
                            } else {
                                qf[0] = qf[0].copy(eliminated = true)
                                tournamentState = t.copy(qfParticipants = qf, playerEliminated = true, finished = true, championName = "Kepala Sekolah Iblis")
                                500 to "Kalah Perempat Final: +500 Koin"
                            }
                        }
                        1 -> {
                            val sf = t.sfParticipants.toMutableList()
                            if (playerWon) {
                                sf[1] = sf[1].copy(eliminated = true)
                                sf[2] = sf[2].copy(eliminated = true)
                                val fin = listOf(sf[0], sf[3])
                                tournamentState = t.copy(round = 2, sfParticipants = sf, finalParticipants = fin)
                                0 to "Lolos ke FINAL vs Kepala Sekolah Iblis!"
                            } else {
                                sf[0] = sf[0].copy(eliminated = true)
                                tournamentState = t.copy(sfParticipants = sf, playerEliminated = true, finished = true, championName = "Kepala Sekolah Iblis")
                                2000 to "Kalah Semifinal: +2.000 Koin"
                            }
                        }
                        else -> {
                            val fin = t.finalParticipants.toMutableList()
                            if (playerWon) {
                                fin[1] = fin[1].copy(eliminated = true)
                                tournamentState = t.copy(round = 3, finalParticipants = fin, finished = true, championName = fin[0].name)
                                15000 to "JUARA TURNAMEN! +15.000 Koin & +1 Piala!"
                            } else {
                                fin[0] = fin[0].copy(eliminated = true)
                                tournamentState = t.copy(round = 3, finalParticipants = fin, playerEliminated = true, finished = true, championName = fin[1].name)
                                5000 to "Runner-Up Final: +5.000 Koin"
                            }
                        }
                    }
                }

                fun addMissionDelta(current: PlayerProfile, type: MissionType, delta: Int): PlayerProfile {
                    if (delta <= 0 || !current.dailyMissionTypes.contains(type)) return current
                    val nextMap = current.dailyProgress.toMutableMap()
                    val updated = ((nextMap[type] ?: 0) + delta).coerceAtMost(type.target)
                    nextMap[type] = updated
                    return current.copy(dailyProgress = nextMap)
                }

                fun computeMatchResult(snap: BattleSnapshot, engine: BattleEngine): MatchResult {
                    val isAiVsAi = currentMode == GameMode.AI_VS_AI || currentMode == GameMode.DUO_AI_VS_AI
                    val needed = when (currentMode) {
                        GameMode.STORY, GameMode.TOURNAMENT, GameMode.SURVIVAL, GameMode.BOSS_RUSH, GameMode.DUO_2V2, GameMode.DUO_AI_VS_AI, GameMode.ARCADE -> 1
                        else -> 2
                    }
                    val p1Won = if (currentMode == GameMode.DUO_2V2 || currentMode == GameMode.DUO_AI_VS_AI) {
                        snap.p1.roundWins >= needed || (snap.p3?.roundWins ?: 0) >= needed || (snap.p2.hp <= 0f && (snap.p4?.hp ?: 0f) <= 0f)
                    } else if (currentMode == GameMode.SURVIVAL) {
                        false
                    } else {
                        snap.p1.roundWins >= needed
                    }

                    val storyDef = if (currentMode == GameMode.STORY) {
                        GameData.storyStages.firstOrNull { it.stageNumber == snap.storyStageNumber }
                    } else null
                    val alreadyClearedStory = storyDef != null && (profile.storyStars[storyDef.stageNumber] ?: 0) > 0

                    // Play fanfare/defeat theme
                    if (!isAiVsAi) {
                        if (p1Won) sfx.playWinFanfare() else sfx.playLoseTheme()
                    }

                    // Save replay (last 5 replays!)
                    val winnerTextForReplay = when {
                        isAiVsAi -> if (p1Won) "TIM KIRI MENANG!" else "TIM KANAN MENANG!"
                        p1Won -> "MENANG!"
                        else -> "KALAH"
                    }
                    if (currentMode != GameMode.TRAINING) {
                        val rec: ReplayRecord = engine.getRecordedReplay(winnerTextForReplay)
                        if (rec.frames.size >= 4) {
                            val updatedReplays = (listOf(rec) + replays).take(5)
                            replays = updatedReplays
                            storage.saveReplays(updatedReplays)
                        }
                    }

                    val elapsedSec = snap.elapsedMatchTime.toInt().coerceAtLeast(1)
                    val today = GameData.todayKey()
                    val ultsUsed = engine.getPlayerUltimatesUsed()
                    val duoCmds = engine.getDuoCommandCount()
                    val monstersKilled = engine.getMonstersDefeatedCount()
                    val discoveredIds = profile.discoveredMonsterIds + engine.getEncounteredMonsterIds() +
                        listOfNotNull(snap.p1.monsterId, snap.p2.monsterId)

                    var tournamentNote: String? = null
                    var bonusTrophy = 0
                    val tournamentRoundNow = if (currentMode == GameMode.TOURNAMENT) tournamentState.round else 0
                    val tournamentCanAdvance = currentMode == GameMode.TOURNAMENT && p1Won && tournamentRoundNow < 2
                    val tournamentFinalWin = currentMode == GameMode.TOURNAMENT && p1Won && tournamentRoundNow >= 2
                    val hpRatio = (snap.p1.hp / snap.p1.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val starsEarned = if (p1Won && storyDef != null) {
                        when {
                            hpRatio >= 0.6f -> 3
                            hpRatio >= 0.25f -> 2
                            else -> 1
                        }
                    } else 0

                    val coinsEarned = when {
                        isAiVsAi || currentMode == GameMode.TRAINING -> 0
                        currentMode == GameMode.TOURNAMENT -> {
                            when {
                                tournamentFinalWin -> {
                                    bonusTrophy = 1
                                    tournamentNote = "JUARA TURNAMEN! +15.000 Koin & +1 Piala!"
                                    15000
                                }
                                p1Won && tournamentRoundNow == 0 -> {
                                    tournamentNote = "Lolos ke Semifinal!"
                                    0
                                }
                                p1Won && tournamentRoundNow == 1 -> {
                                    tournamentNote = "Lolos ke FINAL vs Kepala Sekolah Iblis!"
                                    0
                                }
                                else -> {
                                    tournamentNote = "Kalah ronde ini — tekan COBA LAGI untuk mengulang!"
                                    0
                                }
                            }
                        }
                        currentMode == GameMode.SURVIVAL -> snap.survivalKills * 45 + snap.survivalWave * 80
                        currentMode == GameMode.BOSS_RUSH -> {
                            val base = if (p1Won) 4500 else snap.bossRushIndex * 300
                            val bonus = if (p1Won && hpRatio > 0.5f) 1500 else 0
                            base + bonus
                        }
                        storyDef != null && p1Won -> if (alreadyClearedStory) storyDef.replayReward else storyDef.coinReward
                        currentMode == GameMode.TWO_PLAYER -> 40
                        currentMode == GameMode.DUO_2V2 -> if (p1Won) 180 else 45
                        p1Won -> when (snap.difficulty) {
                            BotDifficulty.EASY -> 70
                            BotDifficulty.MEDIUM -> 100
                            BotDifficulty.HARD -> 140
                            BotDifficulty.MAX -> 190
                        }
                        else -> 25
                    }

                    val xpEarned = when {
                        isAiVsAi || currentMode == GameMode.TRAINING -> 0
                        p1Won -> if (storyDef?.isBoss == true || bonusTrophy > 0 || currentMode == GameMode.BOSS_RUSH) 180 else 75
                        currentMode == GameMode.SURVIVAL -> snap.survivalKills * 12
                        else -> 25
                    }

                    val oldLevel = profile.level
                    var newXp = profile.xp + xpEarned
                    var newLevel = oldLevel
                    while (newXp >= GameData.XP_PER_LEVEL) {
                        newXp -= GameData.XP_PER_LEVEL
                        newLevel++
                    }
                    val newlyUnlockedArena = GameData.arenas.firstOrNull { it.unlockLevel in (oldLevel + 1)..newLevel }

                    // Bonus skin on Boss story win
                    var bonusSkin: SkinDef? = null
                    var nextUnlockedSkins = profile.unlockedSkinIds
                    val nextSelectedSkins = profile.selectedSkins.toMutableMap()
                    if (p1Won && storyDef?.isBoss == true) {
                        val reward = GameData.pickBossBonusSkin(profile.unlockedSkinIds)
                        bonusSkin = reward
                        nextUnlockedSkins = nextUnlockedSkins + reward.id
                        nextSelectedSkins[reward.characterId] = reward.id
                    }

                    // Secret character unlocks (Bagian 14)
                    val nextSecrets = profile.unlockedSecretChars.toMutableSet()
                    var secretUnlocked: CharacterId? = null
                    if (p1Won && storyDef?.isShadowEza == true && !nextSecrets.contains(CharacterId.BAYANGAN_EZA)) {
                        nextSecrets.add(CharacterId.BAYANGAN_EZA)
                        secretUnlocked = CharacterId.BAYANGAN_EZA
                    }
                    if (p1Won && (storyDef?.isBoss == true || currentMode == GameMode.BOSS_RUSH) && !nextSecrets.contains(CharacterId.KEPALA_SEKOLAH_IBLIS)) {
                        nextSecrets.add(CharacterId.KEPALA_SEKOLAH_IBLIS)
                        secretUnlocked = CharacterId.KEPALA_SEKOLAH_IBLIS
                    }

                    // Story stars update
                    val nextStoryStars = profile.storyStars.toMutableMap()
                    if (storyDef != null && p1Won) {
                        val prev = nextStoryStars[storyDef.stageNumber] ?: 0
                        nextStoryStars[storyDef.stageNumber] = max(prev, starsEarned)
                    }
                    val nextHighestStory = if (p1Won && storyDef != null) {
                        max(profile.highestStoryStage, (storyDef.stageNumber + 1).coerceAtMost(GameData.storyStages.size))
                    } else profile.highestStoryStage

                    // Leaderboard records (Bagian 13)
                    var lb = profile.leaderboard
                    var isNewRecord = false
                    var recordNote: String? = null
                    if (!isAiVsAi && currentMode != GameMode.TRAINING) {
                        val isBossFight = snap.p2.characterId == CharacterId.KEPALA_SEKOLAH_IBLIS
                        if (p1Won && isBossFight && (lb.fastestBossSec == 0 || elapsedSec < lb.fastestBossSec)) {
                            lb = lb.copy(fastestBossSec = elapsedSec, fastestBossDate = today)
                            isNewRecord = true
                            recordNote = "Rekor Boss ${elapsedSec}d!"
                        }
                        if (currentMode == GameMode.SURVIVAL && snap.survivalWave > lb.highestSurvivalWave) {
                            lb = lb.copy(highestSurvivalWave = snap.survivalWave, highestSurvivalDate = today)
                            isNewRecord = true
                            recordNote = "Survival Gelombang ${snap.survivalWave}!"
                        }
                        if (currentMode == GameMode.BOSS_RUSH && p1Won && (lb.fastestBossRushSec == 0 || elapsedSec < lb.fastestBossRushSec)) {
                            lb = lb.copy(fastestBossRushSec = elapsedSec, fastestBossRushDate = today)
                            isNewRecord = true
                            recordNote = "Boss Rush ${elapsedSec}d!"
                        }
                        if (snap.p1.maxCombo > lb.bestCombo) {
                            lb = lb.copy(bestCombo = snap.p1.maxCombo, bestComboDate = today)
                            if (!isNewRecord) {
                                isNewRecord = true
                                recordNote = "Combo ${snap.p1.maxCombo}x!"
                            }
                        }
                        val nextWins = if (p1Won && currentMode != GameMode.TWO_PLAYER) profile.totalWins + 1 else profile.totalWins
                        val nextTotalMonsters = profile.totalMonstersDefeated + monstersKilled
                        lb = lb.copy(totalWins = nextWins, totalMonstersDefeated = nextTotalMonsters)

                        var updated = profile.copy(
                            coins = profile.coins + coinsEarned,
                            trophies = profile.trophies + bonusTrophy,
                            level = newLevel,
                            xp = newXp,
                            highestStoryStage = nextHighestStory,
                            storyStars = nextStoryStars,
                            totalWins = nextWins,
                            totalMonstersDefeated = nextTotalMonsters,
                            bestCombo = max(profile.bestCombo, snap.p1.maxCombo),
                            unlockedSkinIds = nextUnlockedSkins,
                            selectedSkins = nextSelectedSkins,
                            unlockedSecretChars = nextSecrets,
                            discoveredMonsterIds = discoveredIds,
                            leaderboard = lb,
                            weeklyProgress = if (p1Won && currentMode != GameMode.TWO_PLAYER) (profile.weeklyProgress + 1).coerceAtMost(MissionType.WEEKLY_GRIND.target) else profile.weeklyProgress
                        )
                        // Update daily missions
                        if (p1Won && currentMode != GameMode.TWO_PLAYER) {
                            updated = addMissionDelta(updated, MissionType.WIN_3, 1)
                            if (ultsUsed == 0) updated = addMissionDelta(updated, MissionType.WIN_NO_ULT, 1)
                        }
                        if (ultsUsed > 0) updated = addMissionDelta(updated, MissionType.ULT_5, ultsUsed)
                        if (monstersKilled > 0) updated = addMissionDelta(updated, MissionType.DEFEAT_10_MONSTERS, monstersKilled)
                        if (currentMode == GameMode.SURVIVAL && snap.survivalWave >= 5) {
                            updated = addMissionDelta(updated, MissionType.SURVIVAL_WAVE_5, MissionType.SURVIVAL_WAVE_5.target)
                        }
                        if (currentMode == GameMode.ARCADE) {
                            profile.arcadeProgress?.let { curProg ->
                                val nextProg = if (p1Won) {
                                    if (curProg.isBossStage) {
                                        curProg.copy(
                                            currentHp = snap.p1.hp.coerceAtLeast(1f),
                                            elapsedSeconds = curProg.elapsedSeconds + elapsedSec,
                                            completed = true
                                        )
                                    } else {
                                        val healedHp = (snap.p1.hp + snap.p1.maxHp * 0.30f).coerceAtMost(snap.p1.maxHp)
                                        curProg.copy(
                                            currentStage = (curProg.currentStage + 1).coerceAtMost(7),
                                            currentHp = healedHp,
                                            elapsedSeconds = curProg.elapsedSeconds + elapsedSec
                                        )
                                    }
                                } else {
                                    curProg.copy(
                                        elapsedSeconds = curProg.elapsedSeconds + elapsedSec,
                                        retries = curProg.retries + 1
                                    )
                                }
                                updated = updated.copy(arcadeProgress = nextProg)
                            }
                        }
                        if (duoCmds > 0) updated = addMissionDelta(updated, MissionType.DUO_COMMAND_3, duoCmds)
                        updateProfile(updated)
                    } else if (isAiVsAi) {
                        var updated = profile.copy(discoveredMonsterIds = discoveredIds)
                        updated = addMissionDelta(updated, MissionType.WATCH_AI_VS_AI, 1)
                        updateProfile(updated)
                    }

                    val winnerLabel = when {
                        isAiVsAi && p1Won -> "TIM KIRI MENANG!"
                        isAiVsAi -> "TIM KANAN MENANG!"
                        currentMode == GameMode.SURVIVAL -> "SELESAI! G${snap.survivalWave}"
                        bonusTrophy > 0 -> "JUARA TURNAMEN!"
                        currentMode == GameMode.TWO_PLAYER && p1Won -> "P1 MENANG!"
                        currentMode == GameMode.TWO_PLAYER -> "P2 MENANG!"
                        p1Won -> "MENANG!"
                        else -> "KALAH"
                    }

                    val hasNextStage = p1Won && storyDef != null && storyDef.stageNumber < GameData.storyStages.size
                    val hpSummary = if (!isAiVsAi && currentMode != GameMode.SURVIVAL) {
                        "${snap.p1.hp.toInt().coerceAtLeast(0)}/${snap.p1.maxHp.toInt()}"
                    } else ""

                    return MatchResult(
                        playerWon = p1Won,
                        winnerLabel = winnerLabel,
                        mode = currentMode,
                        storyStageNumber = snap.storyStageNumber,
                        hasNextStoryStage = hasNextStage,
                        p1Character = snap.p1.characterId,
                        p2Character = snap.p2.characterId,
                        maxCombo = snap.p1.maxCombo,
                        totalDamage = snap.p1.totalDamageDealt,
                        elapsedSeconds = elapsedSec,
                        coinsEarned = coinsEarned,
                        xpEarned = xpEarned,
                        leveledUp = newLevel > oldLevel,
                        newLevel = newLevel,
                        newlyUnlockedArena = newlyUnlockedArena,
                        bonusSkinUnlocked = bonusSkin,
                        secretCharUnlocked = secretUnlocked,
                        tournamentNote = tournamentNote,
                        tournamentRound = tournamentRoundNow,
                        tournamentCanAdvance = tournamentCanAdvance,
                        tournamentFinalWin = tournamentFinalWin,
                        starsEarned = starsEarned,
                        survivalWave = snap.survivalWave,
                        survivalKills = snap.survivalKills,
                        isNewRecord = isNewRecord,
                        recordNote = recordNote,
                        remainingHpText = hpSummary,
                        replayAvailable = currentMode != GameMode.TRAINING && replays.isNotEmpty()
                    )
                }

                when (screen) {
                    ScreenRoute.MAIN_MENU -> {
                        MainMenuScreen(
                            profile = profile,
                            onStartFlow = { mode ->
                                sfx.playUiClick()
                                currentMode = mode
                                p1CharOverride = null
                                p1MonsterId = null
                                p2MonsterId = null
                                p3Char = null
                                p4Char = null
                                screen = ScreenRoute.CHAR_SELECT
                            },
                            onOpenStory = {
                                sfx.playUiClick()
                                currentMode = GameMode.STORY
                                screen = ScreenRoute.STORY_SELECT
                            },
                            onOpenUpgrade = {
                                sfx.playUiClick()
                                screen = ScreenRoute.UPGRADE
                            },
                            onOpenTournament = {
                                sfx.playUiClick()
                                if (tournamentState.qfParticipants.isEmpty() || tournamentState.finished) {
                                    tournamentState = GameData.buildNewTournament(profile.selectedCharacter)
                                }
                                screen = ScreenRoute.TOURNAMENT
                            },
                            onOpenCollection = {
                                sfx.playUiClick()
                                screen = ScreenRoute.SKIN_COLLECTION
                            },
                            onOpenGacha = {
                                sfx.playUiClick()
                                screen = ScreenRoute.GACHA
                            },
                            onOpenRedeem = {
                                sfx.playUiClick()
                                showRedeem = true
                            },
                            onOpenSettings = {
                                sfx.playUiClick()
                                showSettings = true
                            },
                            onOpenAiVsAi = {
                                sfx.playUiClick()
                                screen = ScreenRoute.AI_VS_AI_SETUP
                            },
                            onOpenSurvival = {
                                sfx.playUiClick()
                                screen = ScreenRoute.SURVIVAL_SETUP
                            },
                            onOpenBossRush = {
                                sfx.playUiClick()
                                screen = ScreenRoute.BOSS_RUSH_SETUP
                            },
                            onOpenDuo = {
                                sfx.playUiClick()
                                screen = ScreenRoute.DUO_SETUP
                            },
                            onOpenTraining = {
                                sfx.playUiClick()
                                screen = ScreenRoute.TRAINING_SETUP
                            },
                            onOpenMonsterpedia = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MONSTERPEDIA
                            },
                            onOpenReplays = {
                                sfx.playUiClick()
                                screen = ScreenRoute.REPLAY_LIST
                            },
                            onOpenLeaderboard = {
                                sfx.playUiClick()
                                screen = ScreenRoute.LEADERBOARD
                            },
                            onOpenDailyMissions = {
                                sfx.playUiClick()
                                screen = ScreenRoute.DAILY_MISSIONS
                            },
                            onOpenChaos = {
                                sfx.playUiClick()
                                currentMode = GameMode.CHAOS
                                p1CharOverride = null
                                p1MonsterId = null
                                p2MonsterId = null
                                p3Char = null
                                p4Char = null
                                screen = ScreenRoute.CHAR_SELECT
                            },
                            onOpenArcade = {
                                sfx.playUiClick()
                                screen = ScreenRoute.ARCADE_SETUP
                            }
                        )
                    }

                    ScreenRoute.UPGRADE -> {
                        UpgradeScreen(
                            profile = profile,
                            onUpgradeStat = { charId, statType ->
                                val cur = profile.upgrades[charId] ?: StatUpgrade()
                                val curLv = when (statType) {
                                    UpgradeStatType.DAMAGE -> cur.damageLv
                                    UpgradeStatType.HP -> cur.hpLv
                                    UpgradeStatType.SPEED -> cur.speedLv
                                    UpgradeStatType.ENERGY -> cur.energyLv
                                }
                                if (curLv >= GameData.MAX_STAT_LEVEL) return@UpgradeScreen false
                                val cost = GameData.upgradeCost(curLv)
                                if (profile.coins < cost) return@UpgradeScreen false
                                val next = when (statType) {
                                    UpgradeStatType.DAMAGE -> cur.copy(damageLv = cur.damageLv + 1)
                                    UpgradeStatType.HP -> cur.copy(hpLv = cur.hpLv + 1)
                                    UpgradeStatType.SPEED -> cur.copy(speedLv = cur.speedLv + 1)
                                    UpgradeStatType.ENERGY -> cur.copy(energyLv = cur.energyLv + 1)
                                }
                                val nextMap = profile.upgrades.toMutableMap().apply { put(charId, next) }
                                updateProfile(profile.copy(coins = profile.coins - cost, upgrades = nextMap))
                                sfx.playGachaWin()
                                true
                            },
                            onToggleFavorite = ::toggleFavorite,
                            onTryHeroInTraining = ::tryHeroInTraining,
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.SKIN_COLLECTION -> {
                        SkinCollectionScreen(
                            profile = profile,
                            onEquipSkin = { charId, skinId ->
                                sfx.playUiClick()
                                val nextSelected = profile.selectedSkins.toMutableMap().apply { put(charId, skinId) }
                                updateProfile(profile.copy(selectedSkins = nextSelected))
                            },
                            onBuySkin = { charId, skinId, price ->
                                if (profile.coins < price || profile.unlockedSkinIds.contains(skinId)) {
                                    false
                                } else {
                                    val nextUnlocked = profile.unlockedSkinIds + skinId
                                    val nextSelected = profile.selectedSkins.toMutableMap().apply { put(charId, skinId) }
                                    updateProfile(
                                        profile.copy(
                                            coins = profile.coins - price,
                                            unlockedSkinIds = nextUnlocked,
                                            selectedSkins = nextSelected
                                        )
                                    )
                                    sfx.playGachaWin()
                                    true
                                }
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.TOURNAMENT -> {
                        TournamentScreen(
                            profile = profile,
                            state = tournamentState,
                            onStartNextMatch = {
                                sfx.playUiClick()
                                startTournamentMatch()
                            },
                            onRestartTournament = {
                                sfx.playUiClick()
                                tournamentState = GameData.buildNewTournament(profile.selectedCharacter)
                            },
                            onRandomHero = {
                                sfx.playUiClick()
                                val unlocked = GameData.playableCharacters
                                    .filter { !it.isSecret || profile.unlockedSecretChars.contains(it.id) }
                                    .map { it.id }
                                val pick = HeroGuideData.pickRandomHero(unlocked, profile.selectedCharacter)
                                updateProfile(profile.copy(selectedCharacter = pick))
                                tournamentState = GameData.buildNewTournament(pick)
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.AI_VS_AI_SETUP -> {
                        AiVsAiSetupScreen(
                            profile = profile,
                            onStartAiVsAi = { is2v2, p1, p1M, p2, p2M, diff ->
                                sfx.playUiClick()
                                currentMode = if (is2v2) GameMode.DUO_AI_VS_AI else GameMode.AI_VS_AI
                                p1CharOverride = p1
                                p1MonsterId = p1M
                                p2Char = p2
                                p2MonsterId = p2M
                                if (is2v2) {
                                    val pool = GameData.selectableRegularCharacters.map { it.id }.shuffled()
                                    p3Char = pool.firstOrNull { it != p1 } ?: CharacterId.RAKA
                                    p4Char = pool.firstOrNull { it != p2 && it != p3Char } ?: CharacterId.SINTA
                                } else {
                                    p3Char = null
                                    p4Char = null
                                }
                                activeDiff = diff
                                activeArena = profile.selectedArena
                                screen = ScreenRoute.BATTLE
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.SURVIVAL_SETUP -> {
                        SurvivalBossRushSetupScreen(
                            isBossRush = false,
                            profile = profile,
                            onStart = { charId ->
                                sfx.playUiClick()
                                currentMode = GameMode.SURVIVAL
                                p1CharOverride = charId
                                p1MonsterId = null
                                p2Char = CharacterId.KECOA_RAKSASA
                                p2MonsterId = null
                                p3Char = null
                                p4Char = null
                                activeDiff = BotDifficulty.MEDIUM
                                activeArena = profile.selectedArena
                                screen = ScreenRoute.BATTLE
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.BOSS_RUSH_SETUP -> {
                        SurvivalBossRushSetupScreen(
                            isBossRush = true,
                            profile = profile,
                            onStart = { charId ->
                                sfx.playUiClick()
                                currentMode = GameMode.BOSS_RUSH
                                p1CharOverride = charId
                                p1MonsterId = null
                                p2Char = CharacterId.KEPALA_SEKOLAH_IBLIS
                                p2MonsterId = null
                                p3Char = null
                                p4Char = null
                                activeDiff = BotDifficulty.HARD
                                activeArena = ArenaId.ATAP
                                screen = ScreenRoute.BATTLE
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.DUO_SETUP -> {
                        DuoSetupScreen(
                            profile = profile,
                            onStartDuo = { p1, ally, enemy1, enemy2, diff ->
                                sfx.playUiClick()
                                currentMode = GameMode.DUO_2V2
                                p1CharOverride = p1
                                p1MonsterId = null
                                p2Char = enemy1
                                p2MonsterId = null
                                p3Char = ally
                                p4Char = enemy2
                                activeDiff = diff
                                activeArena = profile.selectedArena
                                screen = ScreenRoute.BATTLE
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.TRAINING_SETUP -> {
                        TrainingSetupScreen(
                            profile = profile,
                            onStartTraining = { player, dummy, behavior ->
                                sfx.playUiClick()
                                currentMode = GameMode.TRAINING
                                p1CharOverride = player
                                p1MonsterId = null
                                p2Char = dummy
                                p2MonsterId = null
                                p3Char = null
                                p4Char = null
                                activeTrainingBehavior = behavior
                                activeDiff = BotDifficulty.HARD
                                activeArena = profile.selectedArena
                                screen = ScreenRoute.BATTLE
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.MONSTERPEDIA -> {
                        MonsterpediaScreen(
                            profile = profile,
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.REPLAY_LIST -> {
                        ReplayScreen(
                            replays = replays,
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.LEADERBOARD -> {
                        LeaderboardScreen(
                            profile = profile,
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.DAILY_MISSIONS -> {
                        DailyMissionsScreen(
                            profile = profile,
                            onClaimDaily = { mission ->
                                val done = (profile.dailyProgress[mission] ?: 0) >= mission.target
                                if (done && !profile.dailyClaimed.contains(mission)) {
                                    updateProfile(
                                        profile.copy(
                                            coins = profile.coins + mission.coinReward,
                                            dailyClaimed = profile.dailyClaimed + mission
                                        )
                                    )
                                    sfx.playGachaWin()
                                }
                            },
                            onClaimWeekly = {
                                if (profile.weeklyProgress >= MissionType.WEEKLY_GRIND.target && !profile.weeklyClaimed) {
                                    updateProfile(
                                        profile.copy(
                                            coins = profile.coins + MissionType.WEEKLY_GRIND.coinReward,
                                            weeklyClaimed = true
                                        )
                                    )
                                    sfx.playGachaWin()
                                }
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.CHAR_SELECT -> {
                        CharacterSelectScreen(
                            profile = profile,
                            mode = currentMode,
                            p2SelectedChar = p2Char,
                            onSelectP1 = { id ->
                                sfx.playUiClick()
                                updateProfile(profile.copy(selectedCharacter = id))
                            },
                            onSelectP2 = { id ->
                                sfx.playUiClick()
                                p2Char = id
                            },
                            onSelectSkin = { charId, skinId ->
                                sfx.playUiClick()
                                val updatedSkins = profile.selectedSkins.toMutableMap().apply { put(charId, skinId) }
                                updateProfile(profile.copy(selectedSkins = updatedSkins))
                            },
                            onSelectDifficulty = { diff ->
                                sfx.playUiClick()
                                activeDiff = diff
                                updateProfile(profile.copy(difficulty = diff))
                            },
                            onToggleFavorite = ::toggleFavorite,
                            onTryHeroInTraining = ::tryHeroInTraining,
                            onNextToArena = {
                                sfx.playUiClick()
                                screen = if (currentMode == GameMode.STORY) ScreenRoute.STORY_SELECT else ScreenRoute.ARENA_SELECT
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.STORY_SELECT -> {
                        StoryStageSelectScreen(
                            profile = profile,
                            onSelectStage = { stage ->
                                sfx.playUiClick()
                                startStoryStage(stage.stageNumber)
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.ARENA_SELECT -> {
                        ArenaSelectScreen(
                            profile = profile,
                            onSelectArena = { arena ->
                                sfx.playUiClick()
                                activeArena = arena
                                updateProfile(profile.copy(selectedArena = arena))
                            },
                            onStartBattle = {
                                sfx.playUiClick()
                                if (currentMode == GameMode.VS_BOT || currentMode == GameMode.CHAOS) {
                                    val rivals = GameData.selectableRegularCharacters.map { it.id }.filter { it != profile.selectedCharacter }
                                    p2Char = rivals.random()
                                }
                                p1CharOverride = null
                                p1MonsterId = null
                                p2MonsterId = null
                                p3Char = null
                                p4Char = null
                                activeDiff = profile.difficulty
                                activeArena = profile.selectedArena
                                screen = ScreenRoute.BATTLE
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.CHAR_SELECT
                            }
                        )
                    }

                    ScreenRoute.BATTLE -> {
                        val resolvedP1Char = p1CharOverride ?: profile.selectedCharacter
                        val p1Skin = profile.selectedSkins[resolvedP1Char]
                            ?: GameData.getDefaultSkin(resolvedP1Char).id
                        val p1Upg = if (p1MonsterId != null) StatUpgrade() else (profile.upgrades[resolvedP1Char] ?: StatUpgrade())
                        val isPlayableAi = !p2Char.isMonster && p2MonsterId == null &&
                            (currentMode == GameMode.VS_BOT || currentMode == GameMode.TOURNAMENT || currentMode == GameMode.AI_VS_AI || currentMode == GameMode.DUO_AI_VS_AI)
                        val p2Skin = remember(p2Char, currentMode, activeStoryStage, tournamentState.round) {
                            if (isPlayableAi) GameData.randomSkinFor(p2Char).id
                            else GameData.getDefaultSkin(p2Char).id
                        }
                        val p2Upg = when {
                            isPlayableAi -> StatUpgrade()
                            currentMode == GameMode.TWO_PLAYER -> profile.upgrades[p2Char] ?: StatUpgrade()
                            else -> StatUpgrade()
                        }
                        val p3Skin = p3Char?.let { profile.selectedSkins[it] ?: GameData.getDefaultSkin(it).id } ?: ""
                        val p3Upg = p3Char?.let { profile.upgrades[it] ?: StatUpgrade() } ?: StatUpgrade()
                        val p4Skin = p4Char?.let { GameData.randomSkinFor(it).id } ?: ""
                        val p4Upg = StatUpgrade()

                        val storyStageObj = if (currentMode == GameMode.STORY) {
                            GameData.storyStages.firstOrNull { it.stageNumber == activeStoryStage }
                        } else null

                        BattleScreen(
                            mode = currentMode,
                            storyStageNumber = if (currentMode == GameMode.STORY) activeStoryStage else 0,
                            storyTitle = storyStageObj?.title ?: "",
                            storyPreDialog = storyStageObj?.preDialog ?: emptyList(),
                            storyPostDialog = storyStageObj?.postDialog ?: emptyList(),
                            arenaId = activeArena,
                            difficulty = activeDiff,
                            p1CharId = resolvedP1Char,
                            p1SkinId = p1Skin,
                            p1Upgrade = p1Upg,
                            p1MonsterId = p1MonsterId,
                            p2CharId = p2Char,
                            p2SkinId = p2Skin,
                            p2Upgrade = p2Upg,
                            p2MonsterId = p2MonsterId,
                            p3CharId = p3Char,
                            p3SkinId = p3Skin,
                            p3Upgrade = p3Upg,
                            p4CharId = p4Char,
                            p4SkinId = p4Skin,
                            p4Upgrade = p4Upg,
                            initialTrainingBehavior = activeTrainingBehavior,
                            sfx = sfx,
                            onMatchFinished = { snap, engine -> computeMatchResult(snap, engine) },
                            onNextStoryStage = if (currentMode == GameMode.TOURNAMENT) {
                                {
                                    advanceTournamentBracket(true)
                                    if (!tournamentState.finished) startTournamentMatch()
                                    else screen = ScreenRoute.TOURNAMENT
                                }
                            } else {
                                { startStoryStage(activeStoryStage + 1) }
                            },
                            onChangeChars = when (currentMode) {
                                GameMode.AI_VS_AI, GameMode.DUO_AI_VS_AI -> ({ screen = ScreenRoute.AI_VS_AI_SETUP })
                                GameMode.TRAINING -> ({ screen = ScreenRoute.TRAINING_SETUP })
                                else -> null
                            },
                            onWatchReplay = if (replays.isNotEmpty() && currentMode != GameMode.TRAINING) {
                                { screen = ScreenRoute.REPLAY_LIST }
                            } else null,
                            onExitToMenu = {
                                sfx.playUiClick()
                                screen = when (currentMode) {
                                    GameMode.TOURNAMENT -> ScreenRoute.TOURNAMENT
                                    GameMode.STORY -> ScreenRoute.STORY_SELECT
                                    GameMode.ARCADE -> ScreenRoute.ARCADE_SETUP
                                    else -> ScreenRoute.MAIN_MENU
                                }
                            },
                            screenShakeEnabled = profile.screenShakeEnabled,
                            customUi = profile.customUi,
                            arcadeStage = if (currentMode == GameMode.ARCADE) activeArcadeStage else 0,
                            arcadeStartingHp = if (currentMode == GameMode.ARCADE) activeArcadeStartHp else null,
                            arcadeBoss = currentMode == GameMode.ARCADE && activeArcadeIsBoss,
                            onArcadeRetry = if (currentMode == GameMode.ARCADE) {
                                {
                                    val prog = profile.arcadeProgress
                                    if (prog != null) startArcadeStage(prog)
                                    else screen = ScreenRoute.ARCADE_SETUP
                                }
                            } else null,
                            onArcadeNextStage = if (currentMode == GameMode.ARCADE) {
                                {
                                    val prog = profile.arcadeProgress
                                    if (prog == null) {
                                        screen = ScreenRoute.ARCADE_SETUP
                                    } else if (prog.completed) {
                                        screen = ScreenRoute.ARCADE_COMPLETE
                                    } else {
                                        startArcadeStage(prog)
                                    }
                                }
                            } else null
                        )
                    }

                    ScreenRoute.ARCADE_SETUP -> {
                        ArcadeSetupScreen(
                            profile = profile,
                            onContinueRun = { saved ->
                                sfx.playUiClick()
                                startArcadeStage(saved)
                            },
                            onStartNewRun = { heroId ->
                                sfx.playUiClick()
                                val fresh = ArcadeProgress.createNew(heroId)
                                updateProfile(profile.copy(arcadeProgress = fresh))
                                startArcadeStage(fresh)
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.ARCADE_COMPLETE -> {
                        val doneProg = profile.arcadeProgress ?: ArcadeProgress.createNew(profile.selectedCharacter).copy(completed = true)
                        ArcadeCompleteScreen(
                            progress = doneProg,
                            onPlayAgain = {
                                sfx.playUiClick()
                                updateProfile(profile.copy(arcadeProgress = null))
                                screen = ScreenRoute.ARCADE_SETUP
                            },
                            onBackToMenu = {
                                sfx.playUiClick()
                                updateProfile(profile.copy(arcadeProgress = null))
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }

                    ScreenRoute.GACHA -> {
                        GachaScreen(
                            profile = profile,
                            lastResult = lastGachaResult,
                            onRollGacha = {
                                if (profile.coins >= GameData.GACHA_COST) {
                                    val res = GameData.rollGacha(profile.unlockedSkinIds)
                                    val nextCoins = profile.coins - GameData.GACHA_COST + res.refundCoins
                                    val nextUnlocked = if (res.isDuplicate) profile.unlockedSkinIds else profile.unlockedSkinIds + res.skin.id
                                    val nextSelected = profile.selectedSkins.toMutableMap().apply {
                                        if (!res.isDuplicate) put(res.skin.characterId, res.skin.id)
                                    }
                                    updateProfile(
                                        profile.copy(
                                            coins = nextCoins,
                                            unlockedSkinIds = nextUnlocked,
                                            selectedSkins = nextSelected
                                        )
                                    )
                                    lastGachaResult = res
                                    sfx.playGachaWin()
                                }
                            },
                            onOpenCollection = {
                                sfx.playUiClick()
                                screen = ScreenRoute.SKIN_COLLECTION
                            },
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }
                }

                if (showRedeem) {
                    RedeemCodeDialog(
                        onSubmitCode = { raw ->
                            val code = raw.trim().uppercase()
                            val reward = GameData.redeemCodes[code]
                            when {
                                reward == null -> RedeemOutcome.Error("Kode tidak valid")
                                profile.redeemedCodes.contains(code) -> RedeemOutcome.Error("Kode sudah dipakai")
                                else -> {
                                    updateProfile(
                                        profile.copy(
                                            coins = profile.coins + reward,
                                            redeemedCodes = profile.redeemedCodes + code
                                        )
                                    )
                                    sfx.playGachaWin()
                                    RedeemOutcome.Success(reward)
                                }
                            }
                        },
                        onDismiss = { showRedeem = false }
                    )
                }

                if (showSettings) {
                    SettingsDialog(
                        profile = profile,
                        onToggleSound = { enabled ->
                            sfx.soundEnabled = enabled
                            updateProfile(profile.copy(soundEnabled = enabled))
                        },
                        onToggleVibration = { enabled ->
                            sfx.vibrationEnabled = enabled
                            updateProfile(profile.copy(vibrationEnabled = enabled))
                        },
                        onToggleScreenShake = { enabled ->
                            updateProfile(profile.copy(screenShakeEnabled = enabled))
                        },
                        onMusicVolumeChange = { vol ->
                            sfx.musicVolume = vol
                            updateProfile(profile.copy(musicVolume = vol))
                        },
                        onSfxVolumeChange = { vol ->
                            sfx.sfxVolume = vol
                            updateProfile(profile.copy(sfxVolume = vol))
                        },
                        onToggleMute = { muted ->
                            sfx.isMuted = muted
                            updateProfile(profile.copy(isMuted = muted))
                        },
                        onApplyCheat = { raw ->
                            val code = raw.trim().uppercase()
                            if (!GameData.cheatCodes.contains(code)) {
                                false to "Kode cheat tidak valid!"
                            } else {
                                when (code) {
                                    "BUKASEMUA" -> {
                                        val allSkins = GameData.skins.map { it.id }.toSet()
                                        val allSecrets = setOf(CharacterId.BAYANGAN_EZA, CharacterId.KEPALA_SEKOLAH_IBLIS)
                                        updateProfile(
                                            profile.copy(
                                                level = max(profile.level, 20),
                                                highestStoryStage = GameData.storyStages.size,
                                                unlockedSkinIds = allSkins,
                                                unlockedSecretChars = allSecrets,
                                                usedCheatCodes = profile.usedCheatCodes + code
                                            )
                                        )
                                        sfx.playGachaWin()
                                        true to "Semua ${GameData.playableCharacters.size} karakter (termasuk Morva, Jusin, Sera, Damar), skin & bab terbuka!"
                                    }
                                    "LEVELMAX" -> {
                                        val maxUpg = GameData.playableCharacters.associate { it.id to StatUpgrade.MAX }
                                        updateProfile(
                                            profile.copy(
                                                level = max(profile.level, 20),
                                                upgrades = maxUpg,
                                                usedCheatCodes = profile.usedCheatCodes + code
                                            )
                                        )
                                        sfx.playGachaWin()
                                        true to "Semua stat karakter naik ke Level 20!"
                                    }
                                    "EZAGAS" -> {
                                        val nextUpg = profile.upgrades.toMutableMap().apply {
                                            put(CharacterId.EZA, StatUpgrade.MAX)
                                        }
                                        val allSecrets = setOf(CharacterId.BAYANGAN_EZA, CharacterId.KEPALA_SEKOLAH_IBLIS)
                                        val newHeroSkins = GameData.skins.filter {
                                            it.characterId in listOf(
                                                CharacterId.MORVA, CharacterId.JUSIN, CharacterId.SERA, CharacterId.DAMAR
                                            )
                                        }.map { it.id }.toSet()
                                        updateProfile(
                                            profile.copy(
                                                selectedCharacter = CharacterId.EZA,
                                                coins = profile.coins + 50000,
                                                upgrades = nextUpg,
                                                unlockedSecretChars = profile.unlockedSecretChars + allSecrets,
                                                unlockedSkinIds = profile.unlockedSkinIds + newHeroSkins,
                                                usedCheatCodes = profile.usedCheatCodes + code
                                            )
                                        )
                                        sfx.playGachaWin()
                                        true to "Eza MAX + 50K Koin + Morva, Jusin, Sera, Damar & skinnya terbuka!"
                                    }
                                    "SKINSEMUA" -> {
                                        val allSkins = GameData.skins.map { it.id }.toSet()
                                        updateProfile(
                                            profile.copy(
                                                unlockedSkinIds = allSkins,
                                                usedCheatCodes = profile.usedCheatCodes + code
                                            )
                                        )
                                        sfx.playGachaWin()
                                        true to "Semua skin telah dibuka!"
                                    }
                                    "RAHASIA" -> {
                                        val allSecrets = setOf(CharacterId.BAYANGAN_EZA, CharacterId.KEPALA_SEKOLAH_IBLIS)
                                        updateProfile(
                                            profile.copy(
                                                unlockedSecretChars = allSecrets,
                                                usedCheatCodes = profile.usedCheatCodes + code
                                            )
                                        )
                                        sfx.playGachaWin()
                                        true to "Bayangan Eza & Kepala Sekolah Iblis terbuka!"
                                    }
                                    else -> false to "Kode tidak dikenal"
                                }
                            }
                        },
                        onResetCheats = {
                            updateProfile(
                                profile.copy(
                                    usedCheatCodes = emptySet(),
                                    unlockedSecretChars = emptySet(),
                                    upgrades = emptyMap(),
                                    unlockedSkinIds = GameData.skins.filter { it.isDefault }.map { it.id }.toSet(),
                                    selectedCharacter = CharacterId.EZA,
                                    highestStoryStage = 1
                                )
                            )
                            sfx.playUiClick()
                        },
                        onOpenCustomUi = {
                            sfx.playUiClick()
                            showSettings = false
                            showCustomUiEditor = true
                        },
                        onResetProgress = {
                            lastGachaResult = null
                            replays = emptyList()
                            storage.saveReplays(emptyList())
                            com.example.game.ReplayMemoryCache.clear()
                            profile = storage.resetProgress()
                        },
                        onDismiss = { showSettings = false }
                    )
                }

                if (showCustomUiEditor) {
                    CustomUiEditorScreen(
                        initialConfig = profile.customUi,
                        previewHeroId = profile.selectedCharacter,
                        arenaId = profile.selectedArena,
                        onSave = { saved ->
                            sfx.playGachaWin()
                            updateProfile(profile.copy(customUi = saved))
                            showCustomUiEditor = false
                        },
                        onCancel = {
                            sfx.playUiClick()
                            showCustomUiEditor = false
                        }
                    )
                }
            }
        }
    }
}
