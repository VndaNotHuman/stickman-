package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.PlayerProfile
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

/**
 * BAGIAN 12 & 15: Audio sliders (Musik / Suara / Bisu), Vibration toggle, and Cheat Codes section with Reset Cheat confirmation.
 */
@Composable
fun SettingsDialog(
    profile: PlayerProfile,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleScreenShake: (Boolean) -> Unit = {},
    onMusicVolumeChange: (Float) -> Unit = {},
    onSfxVolumeChange: (Float) -> Unit = {},
    onToggleMute: (Boolean) -> Unit = {},
    onApplyCheat: (String) -> Pair<Boolean, String> = { false to "Kode tidak dikenal" },
    onResetCheats: () -> Unit = {},
    onOpenCustomUi: () -> Unit = {},
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    var confirmCheatReset by remember { mutableStateOf(false) }
    var cheatInput by remember { mutableStateOf("") }
    var cheatFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ShadowSurface)
                .border(1.dp, EzaPurpleBright.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
        ) {
            Text("PENGATURAN", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp), color = EzaPurpleBright)

            // Music & SFX Sliders
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Bisu Semua Suara", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = profile.isMuted,
                    onCheckedChange = onToggleMute,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextWhite, checkedTrackColor = HpRed),
                    modifier = Modifier.testTag("switch_mute")
                )
            }
            Column {
                Text("Volume Musik: ${(profile.musicVolume * 100).toInt()}%", color = TextMuted, fontSize = 12.sp)
                Slider(
                    value = profile.musicVolume,
                    onValueChange = onMusicVolumeChange,
                    colors = SliderDefaults.colors(thumbColor = GoldCoin, activeTrackColor = EzaPurple)
                )
            }
            Column {
                Text("Volume Suara (SFX): ${(profile.sfxVolume * 100).toInt()}%", color = TextMuted, fontSize = 12.sp)
                Slider(
                    value = profile.sfxVolume,
                    onValueChange = onSfxVolumeChange,
                    colors = SliderDefaults.colors(thumbColor = GoldCoin, activeTrackColor = EzaPurple)
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Getar Saat Pukul", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = profile.vibrationEnabled,
                    onCheckedChange = onToggleVibration,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextWhite, checkedTrackColor = EzaPurple),
                    modifier = Modifier.testTag("switch_vibration")
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Getar Layar", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = profile.screenShakeEnabled,
                    onCheckedChange = onToggleScreenShake,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextWhite, checkedTrackColor = EzaPurple),
                    modifier = Modifier.testTag("switch_screen_shake")
                )
            }

            // Custom UI Editor button (Req 1)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E7490).copy(alpha = 0.28f))
                    .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenCustomUi)
                    .testTag("btn_open_custom_ui")
            ) {
                Text(
                    text = "Custom UI / Atur Tombol (${profile.customUi.preset.label})",
                    color = Color(0xFF7DD3FC),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // BAGIAN 15: Cheat Codes
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.14f)))
            Text("KODE CHEAT", color = GoldCoin, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = cheatInput,
                    onValueChange = { cheatInput = it },
                    placeholder = { Text("Masukkan Kode", fontSize = 12.sp, color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_cheat_code")
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        cheatFeedback = onApplyCheat(cheatInput.trim())
                        if (cheatFeedback?.first == true) cheatInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EzaPurple),
                    modifier = Modifier.height(50.dp).testTag("btn_apply_cheat")
                ) {
                    Text("Pakai", fontWeight = FontWeight.Bold)
                }
            }
            cheatFeedback?.let { (ok, msg) ->
                Text(msg, color = if (ok) Color(0xFF4ADE80) else HpRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            if (!confirmCheatReset) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(10.dp))
                        .background(GoldCoin.copy(alpha = 0.14f)).border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable { confirmCheatReset = true }.testTag("btn_reset_cheat_prompt")
                ) { Text("Reset Cheat", color = GoldCoin, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(10.dp)).background(GoldCoin)
                            .clickable { onResetCheats(); confirmCheatReset = false; cheatFeedback = true to "Cheat direset!" }
                    ) { Text("Yakin Reset Cheat", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.45f))
                            .clickable { confirmCheatReset = false }
                    ) { Text("Batal", color = TextMuted, fontSize = 11.sp) }
                }
            }

            // Full Progress Reset
            if (!confirmReset) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp))
                        .background(HpRed.copy(alpha = 0.2f)).border(1.dp, HpRed, RoundedCornerShape(10.dp))
                        .clickable { confirmReset = true }.testTag("btn_reset_prompt")
                ) { Text("Reset Progres", style = MaterialTheme.typography.labelLarge, color = HpRed) }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(10.dp)).background(HpRed)
                            .clickable { onResetProgress(); confirmReset = false; onDismiss() }.testTag("btn_reset_confirm")
                    ) { Text("Yakin Reset", style = MaterialTheme.typography.labelLarge, color = TextWhite) }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.45f))
                            .clickable { confirmReset = false }
                    ) { Text("Batal", style = MaterialTheme.typography.labelLarge, color = TextMuted) }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(10.dp)).background(EzaPurple)
                    .clickable(onClick = onDismiss).testTag("btn_close_settings")
            ) { Text("TUTUP", style = MaterialTheme.typography.labelLarge, color = TextWhite) }
        }
    }
}
