package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameData
import com.example.game.GameMode
import com.example.game.PlayerProfile
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun MainMenuScreen(
    profile: PlayerProfile,
    onStartFlow: (GameMode) -> Unit,
    onOpenGacha: () -> Unit,
    onOpenRedeem: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pulse by rememberInfiniteTransition(label = "menu_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF06020F), Color(0xFF14082E), Color(0xFF080316))
                )
            )
    ) {
        // Full-bleed epic spirit beasts art background on the right side
        Image(
            painter = painterResource(id = R.drawable.hero_spirits_banner),
            contentDescription = "Roh Pelindung",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.72f)
                .align(Alignment.CenterEnd)
        )
        // Left-to-right readability gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ShadowDeep.copy(alpha = 0.96f),
                            ShadowDeep.copy(alpha = 0.84f),
                            ShadowDeep.copy(alpha = 0.25f),
                            ShadowDeep.copy(alpha = 0.45f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar: Level & Coins + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Level badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ShadowSurface.copy(alpha = 0.9f))
                            .border(1.5.dp, EzaPurpleBright, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "LV. ${profile.level}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EzaPurpleBright
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.6f))
                        ) {
                            val ratio = (profile.xp.toFloat() / GameData.XP_PER_LEVEL).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(ratio)
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                            )
                        }
                    }

                    // Coins badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ShadowSurface.copy(alpha = 0.9f))
                            .border(1.5.dp, GoldCoin, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = "Koin",
                            tint = GoldCoin,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${profile.coins}",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldCoin
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ShadowSurface.copy(alpha = 0.85f))
                        .border(1.5.dp, EzaPurple.copy(alpha = 0.7f), CircleShape)
                        .testTag("btn_settings")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Pengaturan",
                        tint = TextWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Main Split Content
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Left: Title Logo + Primary CTA
                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_stickman_roh),
                        contentDescription = "Stickman Roh: Berlutut!",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(145.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Primary Play vs Bot button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .scale(pulse)
                                .height(54.dp)
                                .width(196.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(EzaPurple, EzaMagentaRift)
                                    )
                                )
                                .border(2.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                                .clickable { onStartFlow(GameMode.VS_BOT) }
                                .testTag("btn_play_bot")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextWhite, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "MAIN",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                                    color = TextWhite
                                )
                            }
                        }

                        // Secondary Gacha button
                        MenuTileButton(
                            label = "GACHA",
                            sub = "100 Koin",
                            icon = Icons.Default.AutoAwesome,
                            accent = GoldCoin,
                            tag = "btn_gacha",
                            modifier = Modifier.width(136.dp).height(54.dp),
                            onClick = onOpenGacha
                        )
                    }
                }

                Spacer(Modifier.width(16.dp))

                // Right: Mode buttons
                Column(
                    modifier = Modifier.width(214.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MenuTileButton(
                        label = "MODE CERITA",
                        sub = "6 Level Monster & Boss",
                        icon = Icons.Default.MenuBook,
                        accent = Color(0xFFFF3B6B),
                        tag = "btn_story_mode",
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        onClick = { onStartFlow(GameMode.STORY) }
                    )
                    MenuTileButton(
                        label = "2 PEMAIN",
                        sub = "1 HP Berdua",
                        icon = Icons.Default.Groups,
                        accent = Color(0xFF1CA8FF),
                        tag = "btn_two_player",
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        onClick = { onStartFlow(GameMode.TWO_PLAYER) }
                    )
                    MenuTileButton(
                        label = "KODE REDEEM",
                        sub = "Bonus Koin Gratis",
                        icon = Icons.Default.MonetizationOn,
                        accent = GoldCoin,
                        tag = "btn_open_redeem",
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        onClick = onOpenRedeem
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .border(1.dp, EzaPurple.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Menang: ${profile.totalWins}", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        Text("Combo: ${profile.bestCombo}x", style = MaterialTheme.typography.bodyMedium, color = EzaPurpleBright, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    label: String,
    sub: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ShadowSurface.copy(alpha = 0.9f))
            .border(1.5.dp, accent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = TextWhite,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextMuted,
                maxLines = 1
            )
        }
    }
}
