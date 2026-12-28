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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameData
import com.example.game.PlayerProfile
import com.example.game.StoryStageDef
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun StoryStageSelectScreen(
    profile: PlayerProfile,
    onSelectStage: (StoryStageDef) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0518), Color(0xFF1F0936), ShadowDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_story_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Text("MODE MONSTER & BOSS", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
                }
                Text("Progress: Level ${profile.highestStoryStage} / 6", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(GameData.storyStages) { stage ->
                    val unlocked = stage.stageNumber <= profile.highestStoryStage
                    val enemy = GameData.getCharacter(stage.enemyId)
                    val borderCol = when {
                        stage.isBoss && unlocked -> BossCrimson
                        unlocked -> enemy.glowColor
                        else -> Color.Gray.copy(alpha = 0.4f)
                    }

                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .width(196.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (stage.isBoss) Brush.verticalGradient(listOf(Color(0xFF3A0716), ShadowSurface))
                                else Brush.verticalGradient(listOf(enemy.primaryColor.copy(alpha = 0.25f), ShadowSurface))
                            )
                            .border(if (stage.isBoss) 3.dp else 2.dp, borderCol, RoundedCornerShape(16.dp))
                            .clickable(enabled = unlocked) { onSelectStage(stage) }
                            .alpha(if (unlocked) 1f else 0.55f)
                            .padding(14.dp)
                            .testTag("stage_${stage.stageNumber}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stage.title,
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp),
                                color = if (stage.isBoss) BossCrimson else EzaPurpleBright
                            )
                            if (!unlocked) {
                                Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = GoldCoin, modifier = Modifier.size(18.dp))
                            } else if (stage.isBoss) {
                                Icon(Icons.Default.Whatshot, contentDescription = "Boss", tint = BossCrimson, modifier = Modifier.size(22.dp))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(enemy.name, style = MaterialTheme.typography.titleLarge, color = TextWhite)
                            Text(enemy.roleSummary, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            Text("HP: ${enemy.maxHp}", style = MaterialTheme.typography.labelLarge, color = enemy.glowColor)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.5f))
                                .border(1.dp, if (stage.isBoss) GoldCoin else EzaPurple.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+${stage.coinReward}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                            }
                            if (stage.isBoss) {
                                Text("+SKIN", style = MaterialTheme.typography.labelSmall, color = EzaPurpleBright, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
