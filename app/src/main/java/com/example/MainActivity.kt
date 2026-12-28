package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import com.example.game.ScreenRoute
import com.example.game.SoundEffectsManager
import com.example.ui.screens.ArenaSelectScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.GachaScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.theme.StickmanRohTheme
import kotlin.math.max

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Hide system bars cleanly for full-screen fighting arcade feel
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
                var p2Char by remember { mutableStateOf(CharacterId.RAKA) }
                var activeArena by remember { mutableStateOf(profile.selectedArena) }
                var showSettings by remember { mutableStateOf(false) }
                var lastGachaResult by remember { mutableStateOf<GachaResult?>(null) }

                // Sync sound/vibration preferences with audio manager
                sfx.soundEnabled = profile.soundEnabled
                sfx.vibrationEnabled = profile.vibrationEnabled

                DisposableEffect(Unit) {
                    onDispose { sfx.release() }
                }

                fun updateProfile(newProfile: com.example.game.PlayerProfile) {
                    profile = newProfile
                    storage.saveProfile(newProfile)
                }

                fun computeMatchResult(snap: BattleSnapshot): MatchResult {
                    val p1Won = snap.p1.roundWins >= 2
                    val coinsEarned = when {
                        currentMode == GameMode.TWO_PLAYER -> 40
                        p1Won && currentMode == GameMode.STORY -> 150
                        p1Won -> when (snap.difficulty) {
                            com.example.game.BotDifficulty.EASY -> 70
                            com.example.game.BotDifficulty.MEDIUM -> 100
                            com.example.game.BotDifficulty.HARD -> 140
                        }
                        else -> 25
                    }
                    val xpEarned = if (p1Won) 65 else 25
                    val oldLevel = profile.level
                    var newXp = profile.xp + xpEarned
                    var newLevel = oldLevel
                    while (newXp >= GameData.XP_PER_LEVEL) {
                        newXp -= GameData.XP_PER_LEVEL
                        newLevel++
                    }
                    val newlyUnlockedArena = GameData.arenas.firstOrNull { it.unlockLevel in (oldLevel + 1)..newLevel }

                    updateProfile(
                        profile.copy(
                            coins = profile.coins + coinsEarned,
                            level = newLevel,
                            xp = newXp,
                            totalWins = if (p1Won && currentMode != GameMode.TWO_PLAYER) profile.totalWins + 1 else profile.totalWins,
                            bestCombo = max(profile.bestCombo, snap.p1.maxCombo)
                        )
                    )

                    val winnerLabel = when {
                        currentMode == GameMode.TWO_PLAYER && p1Won -> "P1 MENANG!"
                        currentMode == GameMode.TWO_PLAYER -> "P2 MENANG!"
                        p1Won -> "MENANG!"
                        else -> "KALAH"
                    }

                    return MatchResult(
                        playerWon = p1Won,
                        winnerLabel = winnerLabel,
                        mode = currentMode,
                        p1Character = snap.p1.characterId,
                        p2Character = snap.p2.characterId,
                        maxCombo = snap.p1.maxCombo,
                        totalDamage = snap.p1.totalDamageDealt,
                        elapsedSeconds = snap.elapsedMatchTime.toInt(),
                        coinsEarned = coinsEarned,
                        xpEarned = xpEarned,
                        leveledUp = newLevel > oldLevel,
                        newLevel = newLevel,
                        newlyUnlockedArena = newlyUnlockedArena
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
                            onOpenGacha = {
                                sfx.playUiClick()
                                screen = ScreenRoute.GACHA
                            },
                            onOpenSettings = {
                                sfx.playUiClick()
                                showSettings = true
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
                                if (currentMode == GameMode.STORY) {
                                    // Story mode boss battle at Arena Atap against Monster Bencana!
                                    p2Char = CharacterId.MONSTER_BENCANA
                                    activeArena = ArenaId.ATAP
                                    screen = ScreenRoute.BATTLE
                                } else {
                                    screen = ScreenRoute.ARENA_SELECT
                                }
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
                                if (currentMode == GameMode.VS_BOT) {
                                    // Pick a different rival fighter for Bot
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
                        val p2Skin = GameData.getDefaultSkin(p2Char).id
                        BattleScreen(
                            mode = currentMode,
                            arenaId = activeArena,
                            difficulty = profile.difficulty,
                            p1CharId = profile.selectedCharacter,
                            p1SkinId = p1Skin,
                            p2CharId = p2Char,
                            p2SkinId = p2Skin,
                            sfx = sfx,
                            onMatchFinished = { snap -> computeMatchResult(snap) },
                            onExitToMenu = {
                                sfx.playUiClick()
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
                            onBack = {
                                sfx.playUiClick()
                                screen = ScreenRoute.MAIN_MENU
                            }
                        )
                    }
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
