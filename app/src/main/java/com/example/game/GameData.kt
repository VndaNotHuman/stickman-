package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.BimoGreen
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.DewiYellow
import com.example.ui.theme.EzaMagentaRift
import com.example.ui.theme.EzaPurple
import com.example.ui.theme.EzaPurpleBright
import com.example.ui.theme.RakaFlame
import com.example.ui.theme.RakaRed
import com.example.ui.theme.SintaBlue
import com.example.ui.theme.SintaCyan
import kotlin.random.Random

object GameData {

    const val GACHA_COST = 100
    const val XP_PER_LEVEL = 100

    val characters: List<CharacterDef> = listOf(
        CharacterDef(
            id = CharacterId.EZA,
            name = "Eza",
            spiritName = "Roh Bayangan Ungu",
            roleSummary = "Seimbang • Ultimate Stun 2 dtk",
            ultimateName = "BERLUTUT!",
            ultimateDesc = "Langit terbelah ungu-pink. Roh raksasa membuat musuh berlutut & stun 2 detik.",
            maxHp = 100,
            damageMultiplier = 1.0f,
            speedMultiplier = 1.0f,
            jumpMultiplier = 1.0f,
            blockDamageFactor = 0.5f,
            healPerSec = 0f,
            isPlayable = true,
            primaryColor = EzaPurple,
            glowColor = EzaPurpleBright,
            portraitRes = R.drawable.char_eza
        ),
        CharacterDef(
            id = CharacterId.RAKA,
            name = "Raka",
            spiritName = "Roh Merah Api",
            roleSummary = "Damage x1.3 • HP 80",
            ultimateName = "NAGA BARA!",
            ultimateDesc = "Naga api menghantam musuh dengan damage 25 tanpa stun.",
            maxHp = 80,
            damageMultiplier = 1.3f,
            speedMultiplier = 1.05f,
            jumpMultiplier = 1.0f,
            blockDamageFactor = 0.5f,
            healPerSec = 0f,
            isPlayable = true,
            primaryColor = RakaRed,
            glowColor = RakaFlame,
            portraitRes = R.drawable.char_raka,
            spiritRes = R.drawable.spirit_raka
        ),
        CharacterDef(
            id = CharacterId.SINTA,
            name = "Sinta",
            spiritName = "Roh Biru Air",
            roleSummary = "Perisai Blok 1/4 Damage",
            ultimateName = "TSUNAMI ROH!",
            ultimateDesc = "Naga air menyapu arena, memberikan damage 25.",
            maxHp = 100,
            damageMultiplier = 1.0f,
            speedMultiplier = 1.0f,
            jumpMultiplier = 1.0f,
            blockDamageFactor = 0.25f,
            healPerSec = 0f,
            isPlayable = true,
            primaryColor = SintaBlue,
            glowColor = SintaCyan,
            portraitRes = R.drawable.char_sinta,
            spiritRes = R.drawable.spirit_sinta
        ),
        CharacterDef(
            id = CharacterId.BIMO,
            name = "Bimo",
            spiritName = "Roh Hijau Alam",
            roleSummary = "Regen +1 HP / detik",
            ultimateName = "AMUKAN RIMBA!",
            ultimateDesc = "Naga hijau menerjang musuh, memberikan damage 25.",
            maxHp = 100,
            damageMultiplier = 1.0f,
            speedMultiplier = 1.0f,
            jumpMultiplier = 1.0f,
            blockDamageFactor = 0.5f,
            healPerSec = 1.0f,
            isPlayable = true,
            primaryColor = BimoGreen,
            glowColor = Color(0xFF7BFF9F),
            portraitRes = R.drawable.char_bimo,
            spiritRes = R.drawable.spirit_bimo
        ),
        CharacterDef(
            id = CharacterId.DEWI,
            name = "Dewi",
            spiritName = "Roh Kuning Petir",
            roleSummary = "Kecepatan x1.4 • Lompat Tinggi",
            ultimateName = "PHOENIX KILAT!",
            ultimateDesc = "Phoenix petir menyambar musuh, memberikan damage 25.",
            maxHp = 100,
            damageMultiplier = 1.0f,
            speedMultiplier = 1.4f,
            jumpMultiplier = 1.28f,
            blockDamageFactor = 0.5f,
            healPerSec = 0f,
            isPlayable = true,
            primaryColor = DewiYellow,
            glowColor = Color(0xFFFFF08A),
            portraitRes = R.drawable.char_dewi,
            spiritRes = R.drawable.spirit_dewi
        ),
        CharacterDef(
            id = CharacterId.MONSTER_BENCANA,
            name = "Monster Bencana",
            spiritName = "Roh Kutukan Merah-Ungu",
            roleSummary = "Bos Mode Cerita • HP 140",
            ultimateName = "BENCANA!",
            ultimateDesc = "Ledakan bayangan malapetaka yang menghancurkan arena.",
            maxHp = 140,
            damageMultiplier = 1.15f,
            speedMultiplier = 0.96f,
            jumpMultiplier = 1.0f,
            blockDamageFactor = 0.45f,
            healPerSec = 0f,
            isPlayable = false,
            primaryColor = BossCrimson,
            glowColor = EzaMagentaRift,
            portraitRes = R.drawable.char_eza
        )
    )

    val playableCharacters: List<CharacterDef>
        get() = characters.filter { it.isPlayable }

    fun getCharacter(id: CharacterId): CharacterDef =
        characters.first { it.id == id }

    val arenas: List<ArenaDef> = listOf(
        ArenaDef(
            id = ArenaId.SEKOLAH,
            name = "Arena Sekolah",
            subtitle = "Halaman utama dengan tiang bendera",
            unlockLevel = 1,
            hasDestructibleDesks = false,
            backdropRes = R.drawable.arena_sekolah
        ),
        ArenaDef(
            id = ArenaId.KANTIN,
            name = "Arena Kantin",
            subtitle = "Meja & kursi bisa hancur saat tarung!",
            unlockLevel = 1,
            hasDestructibleDesks = true,
            backdropRes = R.drawable.arena_kantin
        ),
        ArenaDef(
            id = ArenaId.ATAP,
            name = "Arena Atap",
            subtitle = "Langit sore dramatis, arena final cerita",
            unlockLevel = 2,
            hasDestructibleDesks = false,
            backdropRes = R.drawable.arena_atap
        ),
        ArenaDef(
            id = ArenaId.GOR,
            name = "Arena GOR",
            subtitle = "Gelanggang olahraga & lantai kayu",
            unlockLevel = 3,
            hasDestructibleDesks = false,
            backdropRes = R.drawable.arena_gor
        ),
        ArenaDef(
            id = ArenaId.KOTA,
            name = "Arena Kota",
            subtitle = "Atap pencakar langit malam neon",
            unlockLevel = 4,
            hasDestructibleDesks = false,
            backdropRes = R.drawable.arena_kota
        )
    )

    fun getArena(id: ArenaId): ArenaDef = arenas.first { it.id == id }

    val skins: List<SkinDef> = listOf(
        // Default unlocked skins
        SkinDef("eza_default", CharacterId.EZA, "Eza Asli", SkinRarity.COMMON, EzaPurple, Color(0xFF7B2CBF), Color(0xFFE599FF), isDefault = true),
        SkinDef("raka_default", CharacterId.RAKA, "Raka Asli", SkinRarity.COMMON, RakaRed, Color(0xFFB5172E), Color(0xFFFFB4A2), isDefault = true),
        SkinDef("sinta_default", CharacterId.SINTA, "Sinta Asli", SkinRarity.COMMON, SintaBlue, Color(0xFF0077B6), Color(0xFFBDF2FF), isDefault = true),
        SkinDef("bimo_default", CharacterId.BIMO, "Bimo Asli", SkinRarity.COMMON, BimoGreen, Color(0xFF159947), Color(0xFFCCFFDC), isDefault = true),
        SkinDef("dewi_default", CharacterId.DEWI, "Dewi Asli", SkinRarity.COMMON, DewiYellow, Color(0xFFD99100), Color(0xFFFFF5B8), isDefault = true),
        SkinDef("boss_default", CharacterId.MONSTER_BENCANA, "Bencana", SkinRarity.ULTRA_RARE, BossCrimson, Color(0xFF6B0F46), Color(0xFFFF5E89), isDefault = true),

        // Gacha Common Skins
        SkinDef("eza_violet", CharacterId.EZA, "Eza Kabut Malam", SkinRarity.COMMON, Color(0xFF7F5AF0), Color(0xFF5A3FC0), Color(0xFFDDD6FE)),
        SkinDef("raka_ember", CharacterId.RAKA, "Raka Bara Senja", SkinRarity.COMMON, Color(0xFFFF6B35), Color(0xFFC84B1C), Color(0xFFFFE5B4)),
        SkinDef("sinta_mist", CharacterId.SINTA, "Sinta Embun Pagi", SkinRarity.COMMON, Color(0xFF2EC4B6), Color(0xFF0F8B8D), Color(0xFFCBF3F0)),
        SkinDef("bimo_moss", CharacterId.BIMO, "Bimo Daun Tua", SkinRarity.COMMON, Color(0xFF70E000), Color(0xFF38B000), Color(0xFFE9FF70)),
        SkinDef("dewi_spark", CharacterId.DEWI, "Dewi Kilat Jingga", SkinRarity.COMMON, Color(0xFFFFA62B), Color(0xFFC97A00), Color(0xFFFFF3B0)),

        // Gacha Rare Skins (5%)
        SkinDef("raka_bluefire", CharacterId.RAKA, "Raka Api Biru", SkinRarity.RARE, Color(0xFF00BBF9), Color(0xFF0077B6), Color(0xFFE0FBFC)),
        SkinDef("sinta_ice", CharacterId.SINTA, "Sinta Es Abadi", SkinRarity.RARE, Color(0xFF90E0EF), Color(0xFF48CAE4), Color(0xFFFFFFFF)),
        SkinDef("bimo_storm", CharacterId.BIMO, "Bimo Badai Zamrud", SkinRarity.RARE, Color(0xFF00F5D4), Color(0xFF00BBF9), Color(0xFFD0FFF7)),
        SkinDef("dewi_whitebolt", CharacterId.DEWI, "Dewi Petir Putih", SkinRarity.RARE, Color(0xFFE0FAFF), Color(0xFF90E0EF), Color(0xFFFFFFFF)),

        // Gacha Ultra-Rare Skin (0.1%)
        SkinDef("eza_kaisar_ungu", CharacterId.EZA, "Eza Ungu Kaisar", SkinRarity.ULTRA_RARE, Color(0xFFFF00C8), Color(0xFF9D00FF), Color(0xFFFFD6FF))
    )

    val gachaPool: List<SkinDef>
        get() = skins.filter { !it.isDefault && it.characterId != CharacterId.MONSTER_BENCANA }

    fun getDefaultSkin(characterId: CharacterId): SkinDef =
        skins.first { it.characterId == characterId && it.isDefault }

    fun getSkin(skinId: String?, characterId: CharacterId): SkinDef =
        skins.firstOrNull { it.id == skinId && it.characterId == characterId } ?: getDefaultSkin(characterId)

    fun getSkinsForCharacter(characterId: CharacterId): List<SkinDef> =
        skins.filter { it.characterId == characterId }

    fun rollGacha(unlockedIds: Set<String>, random: Random = Random.Default): GachaResult {
        val roll = random.nextDouble(0.0, 100.0)
        val pickedRarity = when {
            roll < 0.1 -> SkinRarity.ULTRA_RARE // 0.1% Eza Ungu Kaisar!
            roll < 5.1 -> SkinRarity.RARE       // 5% Roh Langka!
            else -> SkinRarity.COMMON
        }
        val candidates = gachaPool.filter { it.rarity == pickedRarity }
        val skin = candidates.random(random)
        val isDuplicate = unlockedIds.contains(skin.id)
        val refund = if (isDuplicate) skin.rarity.duplicateRefund else 0
        return GachaResult(skin = skin, isDuplicate = isDuplicate, refundCoins = refund)
    }
}
