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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BotDifficulty
import com.example.game.CharacterId
import com.example.game.GameData
import com.example.game.MonsterCatalog
import com.example.game.PlayerProfile
import com.example.game.TrainingBehavior
import com.example.ui.components.CharacterPortraitBadge
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.ShadowDeep
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.SintaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
private fun ExtraHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("btn_extra_back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp),
            color = GoldCoin
        )
    }
}

@Composable
private fun FighterChip(
    id: CharacterId,
    selected: Boolean,
    onClick: () -> Unit
) {
    val def = GameData.getCharacter(id)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) def.primaryColor.copy(alpha = 0.35f) else ShadowSurface)
            .border(1.dp, if (selected) GoldCoin else Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(5.dp)
    ) {
        CharacterPortraitBadge(id, def.glowColor, def.primaryColor, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(2.dp))
        Text(def.name, color = TextWhite, fontSize = 10.sp, maxLines = 1, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DifficultyRow(selected: BotDifficulty, onSelect: (BotDifficulty) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        BotDifficulty.entries.forEach { d ->
            val act = d == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(44.dp)
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (act) EzaPurple else ShadowSurface)
                    .border(1.dp, if (act) GoldCoin else Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                    .clickable { onSelect(d) }
            ) {
                Text(d.label, color = if (act) GoldCoin else TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

// === AI VS AI SETUP (Sticky bottom MULAI button + scrollable content!) ===
@Composable
fun AiVsAiSetupScreen(
    profile: PlayerProfile,
    onStartAiVsAi: (is2v2: Boolean, p1: CharacterId, p1M: String?, p2: CharacterId, p2M: String?, diff: BotDifficulty) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val availableChars = remember(profile.unlockedSecretChars) {
        GameData.playableCharacters.filter { !it.isSecret || profile.unlockedSecretChars.contains(it.id) }.map { it.id }
    }
    var is2v2 by remember { mutableStateOf(false) }
    var diff by remember { mutableStateOf(BotDifficulty.HARD) }
    var p1Char by remember { mutableStateOf(availableChars.first()) }
    var p2Char by remember { mutableStateOf(availableChars.getOrElse(1) { availableChars.first() }) }
    var p1Monster by remember { mutableStateOf<String?>(null) }
    var p2Monster by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171B26), ShadowDeep)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Fixed Top Header
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.weight(1f)) { ExtraHeader("AI VS AI", onBack) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "1 vs 1", true to "2 vs 2").forEach { (duo, label) ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (is2v2 == duo) EzaMagentaRift else ShadowSurface)
                                .border(1.dp, if (is2v2 == duo) GoldCoin else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                .clickable { is2v2 = duo }.padding(horizontal = 12.dp)
                        ) { Text(label, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    }
                    IconButton(
                        onClick = {
                            p1Char = availableChars.random(); p1Monster = null
                            if (kotlin.random.Random.nextBoolean()) p2Monster = MonsterCatalog.allMonsters.random().id
                            else { p2Char = availableChars.random(); p2Monster = null }
                        },
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(ShadowSurface).border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    ) { Icon(Icons.Default.Casino, contentDescription = "Acak", tint = GoldCoin) }
                }
            }

            // Scrollable Fighter Area
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Petarung 1 (Kiri): ${p1Monster?.let { MonsterCatalog.getById(it)?.name } ?: p1Char.displayName}", color = SintaCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableChars) { id -> FighterChip(id, p1Monster == null && p1Char == id) { p1Char = id; p1Monster = null } }
                }

                Text("Petarung 2 (Kanan): ${p2Monster?.let { MonsterCatalog.getById(it)?.name } ?: p2Char.displayName}", color = BossCrimson, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableChars) { id -> FighterChip(id, p2Monster == null && p2Char == id) { p2Char = id; p2Monster = null } }
                    items(MonsterCatalog.allMonsters.takeLast(10)) { m ->
                        val sel = p2Monster == m.id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.height(62.dp).width(90.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (sel) m.glowColor.copy(alpha = 0.35f) else ShadowSurface)
                                .border(1.dp, if (sel) GoldCoin else Color(m.tier.colorHex), RoundedCornerShape(14.dp))
                                .clickable { p2Monster = m.id; p2Char = m.mappedCharacterId }.padding(6.dp)
                        ) { Text(m.name, color = TextWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 2) }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // Sticky Bottom Bar — ALWAYS visible!
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                DifficultyRow(diff) { diff = it }
                Button(
                    onClick = { onStartAiVsAi(is2v2, p1Char, p1Monster, p2Char, p2Monster, diff) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = Color(0xFF0E1118)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_start_ai_vs_ai")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("MULAI TONTON (Tanpa Hadiah)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// === SURVIVAL / BOSS RUSH SETUP (Sticky bottom MULAI button!) ===
@Composable
fun SurvivalBossRushSetupScreen(
    isBossRush: Boolean,
    profile: PlayerProfile,
    onStart: (CharacterId) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val availableChars = remember(profile.unlockedSecretChars) {
        GameData.playableCharacters.filter { !it.isSecret || profile.unlockedSecretChars.contains(it.id) }.map { it.id }
    }
    var selected by remember { mutableStateOf(profile.selectedCharacter) }
    val accent = if (isBossRush) BossCrimson else Color(0xFF4ADE80)

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171B26), ShadowDeep)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            ExtraHeader(if (isBossRush) "BOSS RUSH (8 BOS)" else "MODE SURVIVAL", onBack)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ShadowSurface).border(1.dp, accent, RoundedCornerShape(14.dp)).padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (isBossRush) "8 Bos Beruntun • Pulih 30% HP tiap menang" else "Gelombang Monster Tanpa Henti • Pulih 15% HP tiap menang",
                            color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                        Text(
                            if (isBossRush) "Wakil Kepsek → Naga Arsip → Raja Tengkorak → Iblis Api Biru → Ratu Es → Raksasa Gerbang → Bayangan Eza → Kepsek Iblis!"
                            else "Tiap gelombang ke-10 muncul Elite! Energi & cooldown TIDAK reset antar gelombang. Rekor: Gelombang ${profile.leaderboard.highestSurvivalWave}.",
                            color = TextMuted, fontSize = 12.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pilih Karaktermu (${selected.displayName}):", color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableChars) { id -> FighterChip(id, selected == id) { selected = id } }
                    }
                }
            }

            Button(
                onClick = { onStart(selected) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = Color(0xFF0E1118)),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp).testTag("btn_start_challenge")
            ) {
                Text(if (isBossRush) "MULAI BOSS RUSH!" else "MULAI SURVIVAL!", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

// === 2 LAWAN 2 DUO SETUP (FIX 1: Sticky bottom bar, scrollable middle so MULAI is NEVER clipped!) ===
@Composable
fun DuoSetupScreen(
    profile: PlayerProfile,
    onStartDuo: (p1: CharacterId, ally: CharacterId, enemy1: CharacterId, enemy2: CharacterId, diff: BotDifficulty) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val chars = remember(profile.unlockedSecretChars) {
        GameData.playableCharacters.filter { !it.isSecret || profile.unlockedSecretChars.contains(it.id) }.map { it.id }
    }
    var p1 by remember { mutableStateOf(profile.selectedCharacter) }
    var ally by remember { mutableStateOf(CharacterId.SINTA) }
    var diff by remember { mutableStateOf(BotDifficulty.MEDIUM) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171B26), ShadowDeep)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            ExtraHeader("2 LAWAN 2 (DUO AI + FUSION)", onBack)

            // Scrollable character choices
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Rekan AI otomatis bertarung, pakai skill, ulti & Fusion saat kedua energi penuh!",
                    color = TextMuted,
                    fontSize = 12.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Karakter Kamu (Biru 1): ${p1.displayName}", color = SintaCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chars) { id -> FighterChip(id, p1 == id) { p1 = id } }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Rekan AI (Biru 2): ${ally.displayName}", color = Color(0xFF60A5FA), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chars) { id -> FighterChip(id, ally == id) { ally = id } }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // Sticky bottom bar — difficulty + MULAI ALWAYS fully visible & clickable!
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                DifficultyRow(diff) { diff = it }
                Button(
                    onClick = {
                        val enemies = chars.filter { it != p1 }.shuffled()
                        onStartDuo(p1, ally, enemies.getOrElse(0) { CharacterId.RAKA }, enemies.getOrElse(1) { CharacterId.NADIA }, diff)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = Color(0xFF0E1118)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_start_duo")
                ) {
                    Text("MULAI 2 LAWAN 2!", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

// === TRAINING SETUP (Sticky bottom MULAI button!) ===
@Composable
fun TrainingSetupScreen(
    profile: PlayerProfile,
    onStartTraining: (player: CharacterId, dummy: CharacterId, behavior: TrainingBehavior) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val chars = remember(profile.unlockedSecretChars) {
        GameData.playableCharacters.filter { !it.isSecret || profile.unlockedSecretChars.contains(it.id) }.map { it.id }
    }
    var p1 by remember { mutableStateOf(profile.selectedCharacter) }
    var dummy by remember { mutableStateOf(CharacterId.KIAN) }
    var behavior by remember { mutableStateOf(TrainingBehavior.DIAM) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171B26), ShadowDeep)))) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            ExtraHeader("MODE LATIHAN", onBack)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Karakter Kamu: ${p1.displayName}", color = EzaPurpleBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chars) { id -> FighterChip(id, p1 == id) { p1 = id } }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Lawan Latihan: ${dummy.displayName}", color = GoldCoin, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chars) { id -> FighterChip(id, dummy == id) { dummy = id } }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TrainingBehavior.entries.forEach { b ->
                        val act = b == behavior
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.height(44.dp).weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(if (act) EzaPurple else ShadowSurface)
                                .border(1.dp, if (act) GoldCoin else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                .clickable { behavior = b }
                        ) { Text(b.label, color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Button(
                    onClick = { onStartTraining(p1, dummy, behavior) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = Color(0xFF0E1118)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_start_training")
                ) {
                    Text("MASUK LATIHAN (HP Tak Terbatas)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
