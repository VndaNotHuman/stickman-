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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.game.MatchResult
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun MatchResultOverlay(
    result: MatchResult,
    onPlayAgain: () -> Unit,
    onBackToMenu: () -> Unit
) {
    val accent = if (result.playerWon) EzaPurpleBright else HpRed
    val mins = result.elapsedSeconds / 60
    val secs = result.elapsedSeconds % 60
    val timeText = "%02d:%02d".format(mins, secs)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
    ) {
        Box(
            modifier = Modifier
                .width(460.dp)
                .height(275.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ShadowSurface)
                .border(2.5.dp, accent, RoundedCornerShape(20.dp))
        ) {
            Image(
                painter = painterResource(id = if (result.playerWon) R.drawable.bg_menang else R.drawable.bg_kalah),
                contentDescription = result.winnerLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0A0418).copy(alpha = 0.45f), Color(0xFF0A0418).copy(alpha = 0.94f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = result.winnerLabel,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                        color = if (result.playerWon) GoldCoin else HpRed
                    )
                    Text(
                        text = if (result.playerWon) "Rohmu berjaya di arena!" else "Coba lagi, bangkitkan rohmu!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    StatLine("Waktu", timeText, TextWhite)
                    StatLine("Combo Tertinggi", "${result.maxCombo}x", EzaPurpleBright)
                    StatLine("Total Damage", "${result.totalDamage}", Color(0xFFFF8866))
                    StatLine("Reward Koin", "+${result.coinsEarned}", GoldCoin)
                    if (result.leveledUp) {
                        Text(
                            text = "NAIK LEVEL ${result.newLevel}!",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF5EFF8A),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    result.newlyUnlockedArena?.let { unlocked ->
                        Text(
                            text = "Arena Terbuka: ${unlocked.name}!",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCoin
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .width(136.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                            .border(1.5.dp, Color.White, RoundedCornerShape(12.dp))
                            .clickable(onClick = onPlayAgain)
                            .testTag("btn_play_again")
                    ) {
                        Text("MAIN LAGI", style = MaterialTheme.typography.labelLarge, color = TextWhite)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .width(136.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.5.dp, accent, RoundedCornerShape(12.dp))
                            .clickable(onClick = onBackToMenu)
                            .testTag("btn_result_menu")
                    ) {
                        Text("MENU UTAMA", style = MaterialTheme.typography.labelLarge, color = TextWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String, valueColor: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        Spacer(Modifier.width(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.Bold)
    }
}
