package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HpRed
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlin.math.cos
import kotlin.math.sin

sealed class RedeemOutcome {
    data class Success(val amount: Int) : RedeemOutcome()
    data class Error(val message: String) : RedeemOutcome()
}

@Composable
fun RedeemCodeDialog(
    onSubmitCode: (String) -> RedeemOutcome,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var outcome by remember { mutableStateOf<RedeemOutcome?>(null) }
    val coinAnim = remember { Animatable(0f) }

    LaunchedEffect(outcome) {
        if (outcome is RedeemOutcome.Success) {
            coinAnim.snapTo(0f)
            coinAnim.animateTo(1f, tween(950))
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ShadowSurface)
                .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Text("KODE REDEEM", style = MaterialTheme.typography.headlineLarge, color = GoldCoin)
                Text(
                    text = "Masukkan kode hadiah untuk mendapatkan koin bonus!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.uppercase() },
                    singleLine = true,
                    placeholder = { Text("Contoh: BERLUTUT", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldCoin,
                        unfocusedBorderColor = EzaPurpleBright.copy(alpha = 0.6f),
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        cursorColor = GoldCoin
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("redeem_input")
                )

                outcome?.let { res ->
                    val (msg, col) = when (res) {
                        is RedeemOutcome.Success -> "Berhasil! +${res.amount} Koin diterima!" to Color(0xFF5EFF8A)
                        is RedeemOutcome.Error -> res.message to HpRed
                    }
                    Text(msg, style = MaterialTheme.typography.labelLarge, color = col, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.horizontalGradient(listOf(EzaPurple, EzaMagentaRift)))
                            .border(1.dp, Color.White, RoundedCornerShape(14.dp))
                            .clickable {
                                outcome = onSubmitCode(input.trim())
                                if (outcome is RedeemOutcome.Success) input = ""
                            }
                            .testTag("btn_redeem_submit")
                    ) {
                        Text("TUKAR", style = MaterialTheme.typography.labelLarge, color = TextWhite)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, TextMuted, RoundedCornerShape(14.dp))
                            .clickable(onClick = onDismiss)
                            .testTag("btn_redeem_close")
                    ) {
                        Text("TUTUP", style = MaterialTheme.typography.labelLarge, color = TextWhite)
                    }
                }
            }

            // Flying gold coins burst animation on successful redeem!
            if (outcome is RedeemOutcome.Success && coinAnim.value < 0.99f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val t = coinAnim.value
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    for (i in 0..17) {
                        val angle = (i / 18f) * 6.28318f
                        val dist = t * (size.width * 0.48f)
                        val px = cx + cos(angle) * dist
                        val py = cy + sin(angle) * dist - t * 60f
                        drawCircle(GoldCoin.copy(alpha = 1f - t), radius = 10f * (1f - t * 0.4f), center = Offset(px, py))
                        drawCircle(Color.White.copy(alpha = 1f - t), radius = 4f, center = Offset(px - 2f, py - 2f))
                    }
                }
            }
        }
    }
}
