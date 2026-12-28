package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.PlayerProfile
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun SettingsDialog(
    profile: PlayerProfile,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ShadowSurface)
                .border(2.dp, EzaPurpleBright, RoundedCornerShape(18.dp))
                .padding(20.dp)
        ) {
            Text("PENGATURAN", style = MaterialTheme.typography.headlineLarge, color = EzaPurpleBright)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Suara Efek (SFX)", style = MaterialTheme.typography.titleMedium, color = TextWhite)
                Switch(
                    checked = profile.soundEnabled,
                    onCheckedChange = onToggleSound,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextWhite, checkedTrackColor = EzaPurple),
                    modifier = Modifier.testTag("switch_sound")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Getar Saat Pukul", style = MaterialTheme.typography.titleMedium, color = TextWhite)
                Switch(
                    checked = profile.vibrationEnabled,
                    onCheckedChange = onToggleVibration,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextWhite, checkedTrackColor = EzaPurple),
                    modifier = Modifier.testTag("switch_vibration")
                )
            }

            if (!confirmReset) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HpRed.copy(alpha = 0.2f))
                        .border(1.dp, HpRed, RoundedCornerShape(10.dp))
                        .clickable { confirmReset = true }
                        .testTag("btn_reset_prompt")
                ) {
                    Text("Reset Progres", style = MaterialTheme.typography.labelLarge, color = HpRed)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(HpRed)
                            .clickable {
                                onResetProgress()
                                confirmReset = false
                                onDismiss()
                            }
                            .testTag("btn_reset_confirm")
                    ) {
                        Text("Yakin Reset", style = MaterialTheme.typography.labelLarge, color = TextWhite)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable { confirmReset = false }
                    ) {
                        Text("Batal", style = MaterialTheme.typography.labelLarge, color = TextMuted)
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EzaPurple)
                    .clickable(onClick = onDismiss)
                    .testTag("btn_close_settings")
            ) {
                Text("TUTUP", style = MaterialTheme.typography.labelLarge, color = TextWhite)
            }
        }
    }
}
