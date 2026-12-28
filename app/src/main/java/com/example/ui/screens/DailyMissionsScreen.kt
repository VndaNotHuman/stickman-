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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.game.MissionType
import com.example.game.PlayerProfile
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * BAGIAN 9: Daily (3 random/day) & Weekly (1 big/week) Missions screen.
 */
@Composable
fun DailyMissionsScreen(
    profile: PlayerProfile,
    onClaimDaily: (MissionType) -> Unit,
    onClaimWeekly: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A0419), ShadowDeep)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_missions_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Text("MISI HARIAN & MINGGUAN", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp), color = TextWhite)
                }
                Text("Koin: ${profile.coins}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(profile.dailyMissionTypes) { m ->
                    val prog = (profile.dailyProgress[m] ?: 0).coerceAtMost(m.target)
                    val claimed = profile.dailyClaimed.contains(m)
                    val done = prog >= m.target
                    MissionRowCard(
                        title = m.title,
                        progressText = "$prog / ${m.target}",
                        ratio = prog.toFloat() / m.target,
                        reward = m.coinReward,
                        claimed = claimed,
                        ready = done && !claimed,
                        accent = EzaPurple,
                        onClaim = { onClaimDaily(m) }
                    )
                }
                item {
                    val wk = MissionType.WEEKLY_GRIND
                    val prog = profile.weeklyProgress.coerceAtMost(wk.target)
                    MissionRowCard(
                        title = wk.title,
                        progressText = "$prog / ${wk.target}",
                        ratio = prog.toFloat() / wk.target,
                        reward = wk.coinReward,
                        claimed = profile.weeklyClaimed,
                        ready = prog >= wk.target && !profile.weeklyClaimed,
                        accent = EzaMagentaRift,
                        onClaim = onClaimWeekly
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionRowCard(
    title: String,
    progressText: String,
    ratio: Float,
    reward: Int,
    claimed: Boolean,
    ready: Boolean,
    accent: Color,
    onClaim: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ShadowSurface)
            .border(1.5.dp, if (ready) GoldCoin else accent, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = TextWhite, fontWeight = FontWeight.Black, fontSize = 14.sp)
            Box(Modifier.fillMaxWidth().height(8.dp).background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(4.dp))) {
                Box(Modifier.fillMaxWidth(ratio.coerceIn(0f, 1f)).height(8.dp).background(if (ready) GoldCoin else accent, RoundedCornerShape(4.dp)))
            }
            Text("$progressText • Hadiah +$reward Koin", color = TextMuted, fontSize = 11.sp)
        }
        Button(
            onClick = onClaim,
            enabled = ready,
            colors = ButtonDefaults.buttonColors(containerColor = if (ready) GoldCoin else Color(0xFF2D2540)),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = when { claimed -> "DIAMBIL"; ready -> "Ambil Hadiah"; else -> "BELUM" },
                color = if (ready) Color.Black else TextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}
