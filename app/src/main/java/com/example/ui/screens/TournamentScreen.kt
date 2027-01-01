package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.PlayerProfile
import com.example.game.TournamentSlot
import com.example.game.TournamentState
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun TournamentScreen(
    profile: PlayerProfile,
    state: TournamentState,
    onStartNextMatch: () -> Unit,
    onRestartTournament: () -> Unit,
    onRandomHero: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val roundLabel = when {
        state.finished && !state.playerEliminated -> "JUARA TURNAMEN!"
        state.finished && state.playerEliminated -> "GUGUR"
        state.round == 0 -> "PEREMPAT FINAL"
        state.round == 1 -> "SEMIFINAL"
        else -> "FINAL VS KEPSEK IBLIS"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF07090F), Color(0xFF171B26), ShadowDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_tournament_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Text("TURNAMEN GUGUR", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ShadowSurface)
                        .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = "Piala", tint = GoldCoin, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Piala: ${profile.trophies}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                }
            }

            // Prize legend bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, GoldCoin.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Hadiah Juara: 15.000 Koin + 1 Piala", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                Text("Finalis: 5.000  •  Semi: 2.000  •  Perempat: 500", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }

            // 8-participant Knockout Bracket
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column 1: Perempat Final (4 matches)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("PEREMPAT FINAL", style = MaterialTheme.typography.labelSmall, color = EzaPurpleBright)
                    for (i in 0 until 4) {
                        val a = state.qfParticipants.getOrNull(i * 2)
                        val b = state.qfParticipants.getOrNull(i * 2 + 1)
                        BracketMatchCard(a, b, isActive = state.round == 0 && i == 0 && !state.finished)
                    }
                }

                // Column 2: Semifinal (2 matches)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("SEMIFINAL", style = MaterialTheme.typography.labelSmall, color = EzaPurpleBright)
                    BracketMatchCard(
                        state.sfParticipants.getOrNull(0),
                        state.sfParticipants.getOrNull(1),
                        isActive = state.round == 1 && !state.finished
                    )
                    BracketMatchCard(
                        state.sfParticipants.getOrNull(2),
                        state.sfParticipants.getOrNull(3),
                        isActive = false
                    )
                }

                // Column 3: Final (1 match)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("FINAL", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                    BracketMatchCard(
                        state.finalParticipants.getOrNull(0),
                        state.finalParticipants.getOrNull(1),
                        isActive = state.round == 2 && !state.finished,
                        isFinal = true
                    )
                    // Champion Banner
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(GoldCoin.copy(alpha = 0.14f))
                            .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(8.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "Juara", tint = GoldCoin, modifier = Modifier.size(26.dp))
                        Text(
                            text = state.championName ?: "???",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldCoin,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(roundLabel, style = MaterialTheme.typography.headlineMedium, color = if (state.playerEliminated) HpRed else GoldCoin)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0E7490).copy(alpha = 0.28f))
                            .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(14.dp))
                            .clickable(onClick = onRandomHero)
                            .padding(horizontal = 14.dp)
                            .testTag("btn_tournament_random")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shuffle, contentDescription = "Random Hero", tint = Color(0xFF7DD3FC), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("RANDOM", style = MaterialTheme.typography.labelLarge, color = Color(0xFF7DD3FC))
                        }
                    }
                    if (state.finished) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                                .border(1.dp, Color.White, RoundedCornerShape(14.dp))
                                .clickable(onClick = onRestartTournament)
                                .padding(horizontal = 20.dp)
                                .testTag("btn_tournament_restart")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = TextWhite, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("IKUT TURNAMEN BARU", style = MaterialTheme.typography.labelLarge, color = TextWhite)
                            }
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                                .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .clickable(onClick = onStartNextMatch)
                                .padding(horizontal = 22.dp)
                                .testTag("btn_tournament_fight")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextWhite, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("MULAI PERTANDINGAN", style = MaterialTheme.typography.labelLarge, color = TextWhite)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketMatchCard(
    a: TournamentSlot?,
    b: TournamentSlot?,
    isActive: Boolean,
    isFinal: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ShadowSurface.copy(alpha = if (isActive) 0.96f else 0.78f))
            .border(
                width = if (isActive || isFinal) 2.dp else 1.dp,
                color = when {
                    isActive -> GoldCoin
                    isFinal -> BossCrimson
                    else -> Color.White.copy(alpha = 0.22f)
                },
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        BracketSlotLine(a)
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.14f)))
        BracketSlotLine(b)
    }
}

@Composable
private fun BracketSlotLine(slot: TournamentSlot?) {
    val label = slot?.name ?: "Menunggu..."
    val isElim = slot?.eliminated == true
    val isPlayer = slot?.isPlayer == true
    val textColor = when {
        slot == null -> TextMuted.copy(alpha = 0.5f)
        isElim -> Color.Gray
        isPlayer -> GoldCoin
        else -> TextWhite
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = if (isPlayer) FontWeight.Bold else FontWeight.Medium,
            textDecoration = if (isElim) TextDecoration.LineThrough else TextDecoration.None
        ),
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
