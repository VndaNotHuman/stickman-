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
import androidx.compose.material.icons.filled.Star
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
import com.example.game.MonsterCatalog
import com.example.game.PlayerProfile
import com.example.game.StoryStageDef
import com.example.ui.components.CharacterPortraitBadge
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
            .background(Brush.verticalGradient(listOf(Color(0xFF07090F), Color(0xFF171B26), ShadowDeep)))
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
                    Text("MODE CERITA (10 BAB)", style = MaterialTheme.typography.headlineLarge, color = TextWhite)
                }
                val totalStars = profile.storyStars.values.sum()
                Text("Bab ${profile.highestStoryStage}/10  •  ★ $totalStars/30", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(GameData.storyStages, key = { it.stageNumber }) { stage ->
                    val unlocked = stage.stageNumber <= profile.highestStoryStage
                    val cleared = stage.stageNumber < profile.highestStoryStage || (profile.storyStars[stage.stageNumber] ?: 0) > 0
                    val stars = profile.storyStars[stage.stageNumber] ?: 0
                    val hero = GameData.getCharacter(stage.assignedHero)
                    val monster = MonsterCatalog.getById(stage.monsterId)
                    val enemyName = monster?.name ?: GameData.getCharacter(stage.enemyId).name
                    val borderCol = when {
                        stage.isBoss && unlocked -> BossCrimson
                        stage.isShadowEza && unlocked -> Color(0xFFC084FC)
                        unlocked -> hero.glowColor
                        else -> Color.Gray.copy(alpha = 0.4f)
                    }

                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .width(214.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    stage.isBoss -> Brush.verticalGradient(listOf(Color(0xFF3A0716), ShadowSurface))
                                    stage.isShadowEza -> Brush.verticalGradient(listOf(Color(0xFF171B26), ShadowSurface))
                                    else -> Brush.verticalGradient(listOf(hero.primaryColor.copy(alpha = 0.25f), ShadowSurface))
                                }
                            )
                            .border(if (stage.isBoss || stage.isShadowEza) 3.dp else 2.dp, borderCol, RoundedCornerShape(14.dp))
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
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp),
                                color = if (stage.isBoss) BossCrimson else EzaPurpleBright
                            )
                            if (!unlocked) {
                                Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = GoldCoin, modifier = Modifier.size(18.dp))
                            } else if (stage.isBoss) {
                                Icon(Icons.Default.Whatshot, contentDescription = "Boss", tint = BossCrimson, modifier = Modifier.size(22.dp))
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(3) { idx ->
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = if (idx < stars) GoldCoin else Color.White.copy(alpha = 0.22f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CharacterPortraitBadge(
                                characterId = hero.id,
                                borderColor = hero.glowColor,
                                auraColor = hero.primaryColor,
                                modifier = Modifier.size(44.dp)
                            )
                            Column {
                                Text("Hero: ${hero.name}", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = hero.glowColor)
                                Text(stage.subtitle, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp), color = TextWhite, maxLines = 2)
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Lawan: $enemyName", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = TextMuted, maxLines = 1)
                            Text(
                                text = if (stage.isBoss) "HP 3000 • Fase 1–3" else "HP ${monster?.maxHp ?: GameData.getCharacter(stage.enemyId).maxHp}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (stage.isBoss) BossCrimson else Color(0xFF93C5FD)
                            )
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
                                Text("+${if (cleared) stage.replayReward else stage.coinReward}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                            }
                            Text(
                                text = if (cleared) "ULANG" else if (stage.isBoss) "BOS FINAL" else "BARU",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (stage.isBoss) BossCrimson else if (cleared) Color(0xFF4ADE80) else EzaPurpleBright
                            )
                        }
                    }
                }
            }
        }
    }
}
