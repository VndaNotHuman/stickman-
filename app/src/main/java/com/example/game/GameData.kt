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

    val redeemCodes: Map<String, Int> = mapOf(
        "BERLUTUT" to 5000,
        "ROH777" to 10000,
        "EZAOP" to 25000
    )

    val characters: List<CharacterDef> = listOf(
        CharacterDef(
            id = CharacterId.EZA,
            name = "Eza",
            spiritName = "Roh Serigala Bayangan",
            roleSummary = "Kurus tinggi • Ultimate 35 DMG + Stun 2 dtk",
            ultimateName = "BERLUTUT!",
            ultimateDesc = "Serigala melolong, tangan raksasa menekan musuh sampai berlutut. Damage 35, stun 2 detik, pukulan Eza 2x lipat!",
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
            spiritName = "Roh Naga Api",
            roleSummary = "Kekar • Damage x1.3 • HP 80",
            ultimateName = "NAGA MEMBARA",
            ultimateDesc = "Naga api terbang muter lalu menyembur api lurus. Damage 25 + bakar 3 detik!",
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
            spiritName = "Roh Phoenix Air",
            roleSummary = "Ramping • Blok cuma 1/4 Damage",
            ultimateName = "OMBAK PHOENIX",
            ultimateDesc = "Phoenix mengepak sayap, ombak air gede menyapu musuh ke ujung arena. Damage 25!",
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
            spiritName = "Roh Rusa Hijau",
            roleSummary = "Gemuk pendek • Regen +1 HP/dtk",
            ultimateName = "HUTAN HIDUP",
            ultimateDesc = "Akar pohon mengikat kaki musuh 2,5 detik, rusa menabrak dengan tanduknya. Damage 25!",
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
            spiritName = "Roh Elang Petir",
            roleSummary = "Lincah • Kecepatan x1.4 • Lompat tinggi",
            ultimateName = "HUJAN PETIR",
            ultimateDesc = "Elang terbang tinggi, petir menyambar posisi musuh 5 kali berturut-turut. Damage 25!",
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
        // Monsters & Boss
        CharacterDef(
            id = CharacterId.KECOA_RAKSASA,
            name = "Kecoa Raksasa",
            spiritName = "Monster Selokan",
            roleSummary = "Kecil, cepat, suka melompat",
            ultimateName = "SERBUAN SAYAP",
            ultimateDesc = "Menerjang sambil terbang rendah!",
            maxHp = 50,
            damageMultiplier = 0.75f,
            speedMultiplier = 1.32f,
            jumpMultiplier = 1.25f,
            blockDamageFactor = 0.6f,
            healPerSec = 0f,
            isPlayable = false,
            primaryColor = Color(0xFF7F5539),
            glowColor = Color(0xFFB08968),
            portraitRes = R.drawable.char_raka
        ),
        CharacterDef(
            id = CharacterId.TIKUS_GOT,
            name = "Tikus Got",
            spiritName = "Monster Bawah Tanah",
            roleSummary = "Serangan beruntun, kabur saat sekarat",
            ultimateName = "GIGITAN BERUNTUN",
            ultimateDesc = "Menyerang liar tanpa henti!",
            maxHp = 75,
            damageMultiplier = 0.85f,
            speedMultiplier = 1.22f,
            jumpMultiplier = 1.1f,
            blockDamageFactor = 0.55f,
            healPerSec = 0f,
            isPlayable = false,
            primaryColor = Color(0xFF6B705C),
            glowColor = Color(0xFFA5A58D),
            portraitRes = R.drawable.char_bimo
        ),
        CharacterDef(
            id = CharacterId.GOLEM_BATU,
            name = "Golem Batu",
            spiritName = "Monster Penjaga",
            roleSummary = "Lambat, HP tebal, pukulan sakit!",
            ultimateName = "HANTAMAN BUMI",
            ultimateDesc = "Menghantam lantai dengan tinju batu raksasa!",
            maxHp = 165,
            damageMultiplier = 1.55f,
            speedMultiplier = 0.66f,
            jumpMultiplier = 0.7f,
            blockDamageFactor = 0.35f,
            healPerSec = 0f,
            isPlayable = false,
            primaryColor = Color(0xFF7C8594),
            glowColor = Color(0xFFB8C0CC),
            portraitRes = R.drawable.char_sinta
        ),
        CharacterDef(
            id = CharacterId.KUNTILANAK_SEKOLAH,
            name = "Kuntilanak Sekolah",
            spiritName = "Roh Koridor Malam",
            roleSummary = "Teleport ke belakang & ketawa dulu!",
            ultimateName = "HIHIHI... TERKAM!",
            ultimateDesc = "Menghilang dan muncul di belakangmu!",
            maxHp = 100,
            damageMultiplier = 1.1f,
            speedMultiplier = 1.1f,
            jumpMultiplier = 1.15f,
            blockDamageFactor = 0.5f,
            healPerSec = 0f,
            isPlayable = false,
            primaryColor = Color(0xFFE0FBFC),
            glowColor = Color(0xFF98F5E1),
            portraitRes = R.drawable.char_sinta
        ),
        CharacterDef(
            id = CharacterId.POCONG_KANTIN,
            name = "Pocong Kantin",
            spiritName = "Roh Lapar",
            roleSummary = "Lompat-lompat & nabrak pakai badan!",
            ultimateName = "TUBRUKAN KAFAN",
            ultimateDesc = "Melompat tinggi lalu menabrak keras!",
            maxHp = 115,
            damageMultiplier = 1.15f,
            speedMultiplier = 0.92f,
            jumpMultiplier = 1.38f,
            blockDamageFactor = 0.5f,
            healPerSec = 0f,
            isPlayable = false,
            primaryColor = Color(0xFFD8D0C5),
            glowColor = Color(0xFFFFD166),
            portraitRes = R.drawable.char_dewi
        ),
        CharacterDef(
            id = CharacterId.KEPALA_SEKOLAH_IBLIS,
            name = "Kepala Sekolah Iblis",
            spiritName = "BOSS 3 Fase",
            roleSummary = "HP 300 • Fase 2 panggil Kecoa • Fase 3 Api!",
            ultimateName = "SKORSING NERAKA!",
            ultimateDesc = "Meledakkan arena dengan api iblis raksasa!",
            maxHp = 300,
            damageMultiplier = 1.25f,
            speedMultiplier = 0.95f,
            jumpMultiplier = 1.05f,
            blockDamageFactor = 0.45f,
            healPerSec = 0f,
            isPlayable = false,
            primaryColor = BossCrimson,
            glowColor = EzaMagentaRift,
            portraitRes = R.drawable.char_eza
        )
    )

    val storyStages: List<StoryStageDef> = listOf(
        StoryStageDef(1, "Level 1", "Kecoa Raksasa di Halaman", CharacterId.KECOA_RAKSASA, ArenaId.SEKOLAH, 90),
        StoryStageDef(2, "Level 2", "Tikus Got di Kantin", CharacterId.TIKUS_GOT, ArenaId.KANTIN, 120),
        StoryStageDef(3, "Level 3", "Golem Batu di GOR", CharacterId.GOLEM_BATU, ArenaId.GOR, 160),
        StoryStageDef(4, "Level 4", "Kuntilanak Sekolah", CharacterId.KUNTILANAK_SEKOLAH, ArenaId.SEKOLAH, 200),
        StoryStageDef(5, "Level 5", "Pocong Kantin", CharacterId.POCONG_KANTIN, ArenaId.KANTIN, 250),
        StoryStageDef(6, "BOSS FINAL", "Kepala Sekolah Iblis", CharacterId.KEPALA_SEKOLAH_IBLIS, ArenaId.ATAP, 500, isBoss = true)
    )

    val playableCharacters: List<CharacterDef>
        get() = characters.filter { it.isPlayable }

    fun getCharacter(id: CharacterId): CharacterDef =
        characters.first { it.id == id }

    val arenas: List<ArenaDef> = listOf(
        ArenaDef(ArenaId.SEKOLAH, "Arena Sekolah", "Halaman utama dengan tiang bendera", 1, false, R.drawable.arena_sekolah),
        ArenaDef(ArenaId.KANTIN, "Arena Kantin", "Meja & kursi bisa hancur saat tarung!", 1, true, R.drawable.arena_kantin),
        ArenaDef(ArenaId.ATAP, "Arena Atap", "Langit sore dramatis, arena final boss", 2, false, R.drawable.arena_atap),
        ArenaDef(ArenaId.GOR, "Arena GOR", "Gelanggang olahraga & lantai kayu", 3, false, R.drawable.arena_gor),
        ArenaDef(ArenaId.KOTA, "Arena Kota", "Atap pencakar langit malam neon", 4, false, R.drawable.arena_kota)
    )

    fun getArena(id: ArenaId): ArenaDef = arenas.first { it.id == id }

    val skins: List<SkinDef> = listOf(
        SkinDef("eza_default", CharacterId.EZA, "Eza Asli", SkinRarity.COMMON, EzaPurple, Color(0xFF9D4EDD), Color(0xFFE599FF), isDefault = true),
        SkinDef("raka_default", CharacterId.RAKA, "Raka Asli", SkinRarity.COMMON, RakaRed, Color(0xFFD62828), Color(0xFFFFB4A2), isDefault = true),
        SkinDef("sinta_default", CharacterId.SINTA, "Sinta Asli", SkinRarity.COMMON, SintaBlue, Color(0xFF0096C7), Color(0xFFBDF2FF), isDefault = true),
        SkinDef("bimo_default", CharacterId.BIMO, "Bimo Asli", SkinRarity.COMMON, BimoGreen, Color(0xFF2DC653), Color(0xFFCCFFDC), isDefault = true),
        SkinDef("dewi_default", CharacterId.DEWI, "Dewi Asli", SkinRarity.COMMON, DewiYellow, Color(0xFFF4A261), Color(0xFFFFF5B8), isDefault = true),
        // Monster skins
        SkinDef("kecoa_default", CharacterId.KECOA_RAKSASA, "Kecoa", SkinRarity.COMMON, Color(0xFF9C6644), Color(0xFF582F0E), Color(0xFFFFB703), isDefault = true),
        SkinDef("tikus_default", CharacterId.TIKUS_GOT, "Tikus", SkinRarity.COMMON, Color(0xFF8D99AE), Color(0xFF2B2D42), Color(0xFFFF4D6D), isDefault = true),
        SkinDef("golem_default", CharacterId.GOLEM_BATU, "Golem", SkinRarity.COMMON, Color(0xFF94A3B8), Color(0xFF475569), Color(0xFFC77DFF), isDefault = true),
        SkinDef("kunti_default", CharacterId.KUNTILANAK_SEKOLAH, "Kuntilanak", SkinRarity.COMMON, Color(0xFFA8DADC), Color(0xFFE0FBFC), Color(0xFFFF2E63), isDefault = true),
        SkinDef("pocong_default", CharacterId.POCONG_KANTIN, "Pocong", SkinRarity.COMMON, Color(0xFFDEDBD2), Color(0xFFB0A899), Color(0xFFFFD166), isDefault = true),
        SkinDef("boss_default", CharacterId.KEPALA_SEKOLAH_IBLIS, "Kepsek Iblis", SkinRarity.ULTRA_RARE, BossCrimson, Color(0xFF7A0026), Color(0xFFFFC300), isDefault = true),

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
        get() = skins.filter { !it.isDefault && !it.characterId.isMonster }

    fun getDefaultSkin(characterId: CharacterId): SkinDef =
        skins.first { it.characterId == characterId && it.isDefault }

    fun getSkin(skinId: String?, characterId: CharacterId): SkinDef =
        skins.firstOrNull { it.id == skinId && it.characterId == characterId } ?: getDefaultSkin(characterId)

    fun getSkinsForCharacter(characterId: CharacterId): List<SkinDef> =
        skins.filter { it.characterId == characterId }

    fun rollGacha(unlockedIds: Set<String>, random: Random = Random.Default): GachaResult {
        val roll = random.nextDouble(0.0, 100.0)
        val pickedRarity = when {
            roll < 0.1 -> SkinRarity.ULTRA_RARE
            roll < 5.1 -> SkinRarity.RARE
            else -> SkinRarity.COMMON
        }
        val candidates = gachaPool.filter { it.rarity == pickedRarity }
        val skin = candidates.random(random)
        val isDuplicate = unlockedIds.contains(skin.id)
        val refund = if (isDuplicate) skin.rarity.duplicateRefund else 0
        return GachaResult(skin = skin, isDuplicate = isDuplicate, refundCoins = refund)
    }

    fun pickBossBonusSkin(unlockedIds: Set<String>, random: Random = Random.Default): SkinDef {
        val locked = gachaPool.filter { !unlockedIds.contains(it.id) }
        return if (locked.isNotEmpty()) locked.random(random) else gachaPool.random(random)
    }
}
