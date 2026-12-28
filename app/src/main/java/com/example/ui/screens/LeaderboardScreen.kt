package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.PlayerProfile
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * BAGIAN 13: Personal Leaderboard & Records with dates.
 */
@Composable
fun LeaderboardScreen(
    profile: PlayerProfile,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lb = profile.leaderboard
    val records = listOf(
        Triple("Kepsek Iblis Tercepat", if (lb.fastestBossSec > 0) "${lb.fastestBossSec} dtk" else "-", lb.fastestBossDate to BossCrimson),
        Triple("Gelombang Survival Tertinggi", if (lb.highestSurvivalWave > 0) "Gelombang ${lb.highestSurvivalWave}" else "-", lb.highestSurvivalDate to Color(0xFF4ADE80)),
        Triple("Boss Rush Tercepat", if (lb.fastestBossRushSec > 0) "${lb.fastestBossRushSec} dtk" else "-", lb.fastestBossRushDate to GoldCoin),
        Triple("Total Kemenangan", "${profile.totalWins} Menang", "-" to SintaCyan),
        Triple("Total Monster Dikalahkan", "${profile.totalMonstersDefeated} Monster", "-" to EzaPurpleBright),
        Triple("Kombo Tertinggi", "${profile.bestCombo}x", lb.bestComboDate to Color(0xFFFF9F1C))
    )

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A0419), ShadowDeep)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("btn_leaderboard_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                }
                Text("PAPAN PERINGKAT", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(records) { (title, value, dateColor) ->
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(ShadowSurface)
                            .border(2.dp, dateColor.second.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(title, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(value, color = dateColor.second, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        Text(if (dateColor.first == "-") "Akumulasi total" else "Tanggal: ${dateColor.first}", color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
