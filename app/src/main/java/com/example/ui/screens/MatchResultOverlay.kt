package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameMode
import com.example.game.MatchResult
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.HpRedDark
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun MatchResultOverlay(
    result: MatchResult,
    onPlayAgain: () -> Unit,
    onNextStage: (() -> Unit)? = null,
    onChangeChars: (() -> Unit)? = null,
    onWatchReplay: (() -> Unit)? = null,
    onBackToMenu: () -> Unit,
    arcadeStage: Int = 0,
    onArcadeRetry: (() -> Unit)? = null,
    onArcadeNextStage: (() -> Unit)? = null
) {
    val isAiVsAi = result.mode == GameMode.AI_VS_AI || result.mode == GameMode.DUO_AI_VS_AI
    val accent = if (isAiVsAi) SintaCyan else if (result.playerWon) EzaPurpleBright else HpRed
    val mins = result.elapsedSeconds / 60
    val secs = result.elapsedSeconds % 60
    val timeText = "%02d:%02d".format(mins, secs)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.80f))
    ) {
        Row(
            modifier = Modifier
                .width(560.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0E1118), Color(0xFF07090F))))
                .border(1.dp, accent, RoundedCornerShape(18.dp))
        ) {
            Box(
                modifier = Modifier
                    .width(146.dp)
                    .height(312.dp)
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), ShadowDeep)))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.char_eza),
                    contentDescription = "Karakter Eza",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF0E1118)))))
            }

            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = result.winnerLabel,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp),
                        color = if (isAiVsAi) SintaCyan else if (result.playerWon) GoldCoin else HpRed,
                        maxLines = 1
                    )
                    if (result.starsEarned > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { i ->
                                Icon(Icons.Default.Star, contentDescription = null, tint = if (i < result.starsEarned) GoldCoin else Color.White.copy(alpha = 0.2f), modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                // Special banners: REKOR BARU! & KARAKTER BARU!
                if (result.isNewRecord) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF3A2A00)).border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("REKOR BARU! ${result.recordNote ?: ""}", color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                result.secretCharUnlocked?.let { secret ->
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF212736)).border(1.dp, EzaMagentaRift, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("KARAKTER BARU! ${secret.displayName} terbuka!", color = EzaMagentaRift, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ShadowSurface.copy(alpha = 0.85f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TwoColStat("Waktu", timeText, TextWhite)
                    if (result.remainingHpText.isNotEmpty()) TwoColStat("Sisa HP", result.remainingHpText, Color(0xFF4ADE80))
                    if (result.mode == GameMode.SURVIVAL) {
                        TwoColStat("Gelombang", "${result.survivalWave}", Color(0xFF4ADE80))
                        TwoColStat("Monster KO", "${result.survivalKills}", GoldCoin)
                    } else {
                        TwoColStat("Combo Tertinggi", "${result.maxCombo}x", EzaPurpleBright)
                    }
                    TwoColStat("Total Damage", "${result.totalDamage}", Color(0xFFFF8C66))
                    if (!isAiVsAi) TwoColStat("Reward Koin", "+${result.coinsEarned}", GoldCoin)
                }

                if (result.leveledUp && !isAiVsAi) {
                    Text("NAIK LEVEL ${result.newLevel}!", color = Color(0xFF5EFF8A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                result.bonusSkinUnlocked?.let { skin ->
                    Text("Bonus Skin: ${skin.name}", color = EzaMagentaRift, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                if (result.mode == GameMode.ARCADE) {
                    if (result.playerWon && arcadeStage in 1..7) {
                        Text("Bonus Menang Stage $arcadeStage: +30% HP dipulihkan!", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    } else if (result.playerWon && arcadeStage >= 8) {
                        Text("BOS AKHIR 8000 HP KALAH! Tamat Arcade!", color = GoldCoin, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                }
                result.tournamentNote?.let { note ->
                    Text(note, color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isAiVsAi) {
                        ResultBtn("TANDING ULANG", Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)), Color.White, "btn_play_again", Modifier.weight(1f), onPlayAgain)
                        if (onChangeChars != null) {
                            ResultBtn("GANTI", Brush.horizontalGradient(listOf(ShadowSurface, ShadowSurface)), SintaCyan, "btn_change_chars", Modifier.weight(0.8f), onChangeChars)
                        }
                    } else if (result.mode == GameMode.ARCADE && result.playerWon && onArcadeNextStage != null) {
                        if (arcadeStage >= 8) {
                            ResultBtn("TAMAT ARCADE", Brush.horizontalGradient(listOf(GoldCoin, Color(0xFFF59E0B))), Color.White, "btn_arcade_finish", Modifier.weight(1f), onArcadeNextStage)
                        } else {
                            ResultBtn("STAGE BERIKUTNYA", Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)), Color.White, "btn_arcade_next_stage", Modifier.weight(1f), onArcadeNextStage)
                        }
                    } else if (result.mode == GameMode.ARCADE && !result.playerWon && onArcadeRetry != null) {
                        ResultBtn("ULANGI STAGE INI", Brush.horizontalGradient(listOf(HpRedDark, HpRed)), Color.White, "btn_arcade_retry_stage", Modifier.weight(1f), onArcadeRetry)
                    } else if (result.mode == GameMode.TOURNAMENT && result.tournamentFinalWin && onNextStage != null) {
                        ResultBtn("SELESAI", Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)), Color.White, "btn_tournament_finish", Modifier.weight(1f), onNextStage)
                    } else if (result.mode == GameMode.TOURNAMENT && result.tournamentCanAdvance && onNextStage != null) {
                        ResultBtn("LANJUT", Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)), Color.White, "btn_next_stage", Modifier.weight(1f), onNextStage)
                    } else if (result.mode == GameMode.TOURNAMENT && !result.playerWon) {
                        ResultBtn("COBA LAGI", Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)), Color.White, "btn_play_again", Modifier.weight(1f), onPlayAgain)
                    } else if (result.hasNextStoryStage && onNextStage != null) {
                        ResultBtn("LANJUT", Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)), Color.White, "btn_next_stage", Modifier.weight(1f), onNextStage)
                    } else {
                        ResultBtn("MAIN LAGI", Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)), Color.White, "btn_play_again", Modifier.weight(1f), onPlayAgain)
                    }
                    if (result.replayAvailable && onWatchReplay != null && result.mode != GameMode.ARCADE) {
                        ResultBtn("REPLAY", Brush.horizontalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0284C7))), SintaCyan, "btn_watch_replay", Modifier.weight(0.75f), onWatchReplay)
                    }
                    ResultBtn(
                        if (result.mode == GameMode.ARCADE) "KELUAR" else "MENU",
                        Brush.horizontalGradient(listOf(ShadowSurface, ShadowSurface)),
                        accent,
                        "btn_result_menu",
                        Modifier.weight(0.75f),
                        onBackToMenu
                    )
                }
            }
        }
    }
}

@Composable
private fun TwoColStat(label: String, value: String, valueColor: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp), color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ResultBtn(
    label: String, bg: Brush, borderColor: Color, tag: String,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp)).clickable(onClick = onClick).testTag(tag)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = TextWhite, maxLines = 1)
    }
}
