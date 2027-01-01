package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.game.BattleInput

class TutorialStep(val text: String, val done: (BattleInput) -> Boolean)

val tutorialSteps = listOf(
    TutorialStep("Gerak ke kiri atau kanan") { it.moveX != 0f },
    TutorialStep("Lompat") { it.jumpPressed },
    TutorialStep("Dash: geser/ketuk arah dua kali cepat") { it.dashDir != 0 },
    TutorialStep("Pukul") { it.punchPressed },
    TutorialStep("Tendang") { it.kickPressed },
    TutorialStep("Tahan tombol block buat nangkis") { it.blockHeld },
    TutorialStep("Pakai salah satu skill") { it.skill1Pressed || it.skill2Pressed || it.skill3Pressed },
    TutorialStep("Energi penuh! Keluarkan ulti") { it.ultimatePressed }
)

@Composable
fun TutorialOverlay(step: Int, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .widthIn(max = 320.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.75f))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text("TUTORIAL ${step + 1}/${tutorialSteps.size}", color = Color(0xFFFFC93C), style = MaterialTheme.typography.labelSmall)
        Text(tutorialSteps[step].text, color = Color.White, style = MaterialTheme.typography.bodyMedium)
        Text("Lewati", color = Color.LightGray, modifier = Modifier.clickable(onClick = onSkip).padding(6.dp))
    }
}
