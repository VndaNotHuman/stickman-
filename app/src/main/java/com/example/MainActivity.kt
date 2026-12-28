package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.game.ArenaId
import com.example.game.BattleSnapshot
import com.example.game.CharacterId
import com.example.game.GachaResult
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.GameStorage
import com.example.game.MatchResult
import com.example.game.PlayerProfile
import com.example.game.ScreenRoute
import com.example.game.SkinDef
import com.example.game.SoundEffectsManager
import com.example.game.StatUpgrade
import com.example.game.TournamentSlot
import com.example.game.TournamentState
import com.example.ui.screens.ArenaSelectScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.GachaScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.RedeemCodeDialog
import com.example.ui.screens.RedeemOutcome
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.SkinCollectionScreen
import com.example.ui.screens.StoryStageSelectScreen
import com.example.ui.screens.TournamentScreen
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

        val storage = GameStorage(this)
        val sfx = SoundEffectsManager(this)

        setContent {
            StickmanRohTheme {
                var profile by remember { mutableStateOf(storage.loadProfile()) }
                var screen by remember { mutableStateOf(ScreenRoute.MAIN_MENU) }
                var currentMode by remember { mutableStateOf(GameMode.VS_BOT) }
                var activeStoryStage by remember { mutableIntStateOf(1) }
                var p2Char by remember { mutableStateOf(CharacterId.RAKA) }
                var activeArena by remember { mutableStateOf(profile.selectedArena) }
                var showSettings by remember { mutableStateOf(false) }
                var showRedeem by remember { mutableStateOf(false) }
                var lastGachaResult by remember { mutableStateOf<GachaResult?>(null) }
                var tournamentState by remember { mutableStateOf(GameData.buildNewTournament(profile.selectedCharacter)) }

                sfx.soundEnabled = profile.soundEnabled
                sfx.vibrationEnabled = profile.vibrationEnabled

                DisposableEffect(Unit) {
                    onDispose { sfx.release() }
                }

                fun updateProfile(newProfile: PlayerProfile) {
                    profile = newProfile
                    storage.saveProfile(newProfile)
                }

                fun startStoryStage(stageNum: Int) {
                    val stage = GameData.storyStages.firstOrNull { it.stageNumber == stageNum } ?: return
                    activeStoryStage = stage.stageNumber
                    p2Char = stage.enemyId
                    activeArena = stage.arenaId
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
                    p2Char = opponentSlot.characterId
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
                        0 -> { // Perempat Final
                            val qf = t.qfParticipants.toMutableList()
                            if (playerWon) {
                                qf[1] = qf[1].copy(eliminated = true)
                                // Simulate other 3 QF matches (slot 7 Boss always advances to Final!)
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
                        1 -> { // Semifinal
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
                        else -> { // Final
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

                fun computeMatchResult(snap: BattleSnapshot): MatchResult {
                    val needed = if (currentMode == GameMode.STORY || currentMode == GameMode.TOURNAMENT) 1 else 2
                    val p1Won = snap.p1.roundWins >= needed
                    val storyDef = if (currentMode == GameMode.STORY) {
                        GameData.storyStages.firstOrNull { it.stageNumber == snap.storyStageNumber }
                    } else null

                    var tournamentNote: String? = null
                    var bonusTrophy = 0
                    val coinsEarned = when {
                        currentMode == GameMode.TOURNAMENT -> {
                            val (prize, note) = advanceTournamentBracket(p1Won)
                            tournamentNote = note
                            if (prize == 15000) bonusTrophy = 1
                            prize
                        }
                        storyDef != null && p1Won -> storyDef.coinReward
                        currentMode == GameMode.TWO_PLAYER -> 40
                        p1Won -> when (snap.difficulty) {
                            com.example.game.BotDifficulty.EASY -> 70
                            com.example.game.BotDifficulty.MEDIUM -> 100
                            com.example.game.BotDifficulty.HARD -> 140
                        }
                        else -> 25
                    }
                    val xpEarned = if (p1Won) (if (storyDef?.isBoss == true || bonusTrophy > 0) 150 else 70) else 25
                    val oldLevel = profile.level
                    var newXp = profile.xp + xpEarned
                    var newLevel = oldLevel
                    while (newXp >= GameData.XP_PER_LEVEL) {
                        newXp -= GameData.XP_PER_LEVEL
                        newLevel++
                    }
                    val newlyUnlockedArena = GameData.arenas.firstOrNull { it.unlockLevel in (oldLevel + 1)..newLevel }

                    // Defeating Boss Kepala Sekolah Iblis rewards random skin!
                    var bonusSkin: SkinDef? = null
                    var nextUnlockedSkins = profile.unlockedSkinIds
                    val nextSelectedSkins = profile.selectedSkins.toMutableMap()
                    if (p1Won && storyDef?.isBoss == true) {
                        val reward = GameData.pickBossBonusSkin(profile.unlockedSkinIds)
                        bonusSkin = reward
                        nextUnlockedSkins = nextUnlockedSkins + reward.id
                        nextSelectedSkins[reward.characterId] = reward.id
                    }

                    val nextHighestStory = if (p1Won && storyDef != null) {
                        max(profile.highestStoryStage, (storyDef.stageNumber + 1).coerceAtMost(GameData.storyStages.size))
                    } else profile.highestStoryStage

                    updateProfile(
                        profile.copy(
                            coins = profile.coins + coinsEarned,
                            trophies = profile.trophies + bonusTrophy,
                            level = newLevel,
                            xp = newXp,
                            highestStoryStage = nextHighestStory,
                            totalWins = if (p1Won && currentMode != GameMode.TWO_PLAYER) profile.totalWins + 1 else profile.totalWins,
                            bestCombo = max(profile.bestCombo, snap.p1.maxCombo),
                            unlockedSkinIds = nextUnlockedSkins,
                            selectedSkins = nextSelectedSkins
                        )
                    )

                    val winnerLabel = when {
                        bonusTrophy > 0 -> "JUARA TURNAMEN!"
                        currentMode == GameMode.TWO_PLAYER && p1Won -> "P1 MENANG!"
                        currentMode == GameMode.TWO_PLAYER -> "P2 MENANG!"
                        p1Won -> "MENANG!"
                        else -> "KALAH"
                    }

                    val hasNextStage = p1Won && storyDef != null && storyDef.stageNumber < GameData.storyStages.size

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
                        elapsedSeconds = snap.elapsedMatchTime.toInt(),
                        coinsEarned = coinsEarned,
                        xpEarned = xpEarned,
                        leveledUp = newLevel > oldLevel,
                        newLevel = newLevel,
                        newlyUnlockedArena = newlyUnlockedArena,
                        bonusSkinUnlocked = bonusSkin,
                        tournamentNote = tournamentNote
                    )
                }

                when (screen) {
                    ScreenRoute.MAIN_MENU -> {
                        MainMenuScreen(
                            profile = profile,
                            onStartFlow = { mode ->
                                sfx.playUiClick()
                                currentMode = mode
                                screen = ScreenRoute.CHAR_SELECT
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
                                updateProfile(profile.copy(difficulty = diff))
                            },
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
                                screen = ScreenRoute.CHAR_SELECT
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
                                if (currentMode == GameMode.VS_BOT) {
                                    val rivals = GameData.playableCharacters.map { it.id }.filter { it != profile.selectedCharacter }
                                    p2Char = rivals.random()
                                }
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
                        val p1Skin = profile.selectedSkins[profile.selectedCharacter]
                            ?: GameData.getDefaultSkin(profile.selectedCharacter).id
                        val p1Upg = profile.upgrades[profile.selectedCharacter] ?: StatUpgrade()
                        val isPlayableAi = !p2Char.isMonster && (currentMode == GameMode.VS_BOT || currentMode == GameMode.TOURNAMENT)
                        val p2Skin = remember(p2Char, currentMode, activeStoryStage, tournamentState.round) {
                            if (isPlayableAi) GameData.randomSkinFor(p2Char).id
                            else GameData.getDefaultSkin(p2Char).id
                        }
                        val p2Upg = when {
                            isPlayableAi -> StatUpgrade.MAX
                            currentMode == GameMode.TWO_PLAYER -> profile.upgrades[p2Char] ?: StatUpgrade()
                            else -> StatUpgrade()
                        }
                        BattleScreen(
                            mode = currentMode,
                            storyStageNumber = if (currentMode == GameMode.STORY) activeStoryStage else 0,
                            arenaId = activeArena,
                            difficulty = profile.difficulty,
                            p1CharId = profile.selectedCharacter,
                            p1SkinId = p1Skin,
                            p1Upgrade = p1Upg,
                            p2CharId = p2Char,
                            p2SkinId = p2Skin,
                            p2Upgrade = p2Upg,
                            sfx = sfx,
                            onMatchFinished = { snap -> computeMatchResult(snap) },
                            onNextStoryStage = if (currentMode == GameMode.TOURNAMENT) {
                                { screen = ScreenRoute.TOURNAMENT }
                            } else {
                                { startStoryStage(activeStoryStage + 1) }
                            },
                            onExitToMenu = {
                                sfx.playUiClick()
                                screen = if (currentMode == GameMode.TOURNAMENT) ScreenRoute.TOURNAMENT else ScreenRoute.MAIN_MENU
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
                        onResetProgress = {
                            lastGachaResult = null
                            profile = storage.resetProgress()
                        },
                        onDismiss = { showSettings = false }
                    )
                }
            }
        }
    }
}
