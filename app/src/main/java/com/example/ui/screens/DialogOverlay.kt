package com.example.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.StoryDialogLine
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * BAGIAN 7: Tap-to-advance Story dialog overlay with character portrait, speaker badge, and Lewati button.
 */
@Composable
fun StoryDialogOverlay(
    chapterTitle: String,
    lines: List<StoryDialogLine>,
    onFinish: () -> Unit
) {
    if (lines.isEmpty()) {
        onFinish()
        return
    }
    var idx by remember(lines) { mutableIntStateOf(0) }
    val current = lines[idx.coerceIn(0, lines.lastIndex)]
    val accent = if (current.isEnemy) BossCrimson else EzaPurpleBright

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable {
                if (idx + 1 < lines.size) idx++ else onFinish()
            }
            .padding(16.dp)
            .testTag("story_dialog_overlay")
    ) {
        // Chapter title + Skip button top row
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ShadowSurface.copy(alpha = 0.9f))
                    .border(1.dp, EzaPurple.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(chapterTitle, style = MaterialTheme.typography.labelLarge, color = GoldCoin)
            }
            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(containerColor = ShadowSurface),
                modifier = Modifier.height(48.dp).testTag("btn_dialog_skip")
            ) {
                Text("Lewati", color = TextWhite)
            }
        }

        // Bottom RPG Dialog Box
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(14.dp))
                .background(ShadowSurface.copy(alpha = 0.95f))
                .border(1.dp, accent, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            CharacterPortraitBadge(
                characterId = current.speakerChar,
                borderColor = accent,
                auraColor = accent,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(current.speakerName, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                Text(current.text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextWhite)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${idx + 1}/${lines.size}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = if (idx + 1 < lines.size) "Ketuk untuk lanjut ▸" else "Ketuk untuk mulai! ▸",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldCoin
                    )
                }
            }
        }
    }
}
