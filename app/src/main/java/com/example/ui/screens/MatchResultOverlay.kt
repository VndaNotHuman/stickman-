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
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * Clean MENANG / KALAH result panel WITHOUT any baked-in text images.
 * Uses clean Eza character art on a dark purple neon card.
 * Title appears EXACTLY ONCE, stats are cleanly aligned in two columns (no Top Speed).
 */
@Composable
fun MatchResultOverlay(
    result: MatchResult,
    onPlayAgain: () -> Unit,
    onNextStage: (() -> Unit)? = null,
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
            .background(Color.Black.copy(alpha = 0.80f))
    ) {
        Row(
            modifier = Modifier
                .width(520.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF14092C), Color(0xFF0B051A))
                    )
                )
                .border(2.5.dp, accent, RoundedCornerShape(20.dp))
        ) {
            // Left clean visual side: Eza character portrait ONLY (no text baked into image!)
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(286.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                (if (result.playerWon) EzaPurple else HpRed).copy(alpha = 0.35f),
                                ShadowDeep
                            )
                        )
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.char_eza),
                    contentDescription = "Karakter Eza",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color(0xFF14092C))
                            )
                        )
                )
            }

            // Right clean info column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Single big title at the top
                Text(
                    text = result.winnerLabel,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                    color = if (result.playerWon) GoldCoin else HpRed,
                    maxLines = 1
                )

                // Neat two-column stats table (NO Top Speed!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ShadowSurface.copy(alpha = 0.85f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TwoColStat("Waktu", timeText, TextWhite)
                    TwoColStat("Combo Tertinggi", "${result.maxCombo}x", EzaPurpleBright)
                    TwoColStat("Total Damage", "${result.totalDamage}", Color(0xFFFF8C66))
                    TwoColStat("Reward Koin", "+${result.coinsEarned}", GoldCoin)
                }

                // Level-up notice only shown when actually leveled up
                if (result.leveledUp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF133A22))
                            .border(1.dp, Color(0xFF4EFF8A), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "NAIK LEVEL ${result.newLevel}!",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF5EFF8A),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                result.newlyUnlockedArena?.let { unlocked ->
                    Text(
                        text = "Arena Terbuka: ${unlocked.name}!",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldCoin
                    )
                }

                result.bonusSkinUnlocked?.let { skin ->
                    Text(
                        text = "Bonus Boss! Skin Terbuka: ${skin.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EzaMagentaRift,
                        fontWeight = FontWeight.Bold
                    )
                }

                result.tournamentNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldCoin,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(2.dp))

                // Single-layer clean action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (result.hasNextStoryStage && onNextStage != null) {
                        ResultBtn(
                            label = "LANJUT",
                            bg = Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)),
                            borderColor = Color.White,
                            tag = "btn_next_stage",
                            modifier = Modifier.weight(1f),
                            onClick = onNextStage
                        )
                    } else {
                        ResultBtn(
                            label = "MAIN LAGI",
                            bg = Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)),
                            borderColor = Color.White,
                            tag = "btn_play_again",
                            modifier = Modifier.weight(1f),
                            onClick = onPlayAgain
                        )
                    }
                    ResultBtn(
                        label = "MENU UTAMA",
                        bg = Brush.horizontalGradient(listOf(ShadowSurface, ShadowSurface)),
                        borderColor = accent,
                        tag = "btn_result_menu",
                        modifier = Modifier.weight(1f),
                        onClick = onBackToMenu
                    )
                }
            }
        }
    }
}

@Composable
private fun TwoColStat(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ResultBtn(
    label: String,
    bg: Brush,
    borderColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = TextWhite,
            maxLines = 1
        )
    }
}
