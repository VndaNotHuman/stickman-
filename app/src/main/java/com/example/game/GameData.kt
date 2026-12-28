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

    const val GACHA_COST = 300
    const val DUPLICATE_REFUND = 150
    const val MAX_STAT_LEVEL = 20
    const val XP_PER_LEVEL = 100

    fun upgradeCost(currentLevel: Int): Int = currentLevel * 200

    val redeemCodes: Map<String, Int> = mapOf(
        "BERLUTUT" to 5000,
        "ROH777" to 10000,
        "EZAOP" to 25000
    )

    val characters: List<CharacterDef> = listOf(
        // === 1. EZA ===
        CharacterDef(
            id = CharacterId.EZA,
            name = "Eza",
            spiritName = "Roh Serigala Bayangan",
            weaponName = "Cakar Bayangan",
            roleSummary = "Cakar Ungu • Ultimate Rantai & Tangan Raksasa",
            ultimateName = "BERLUTUT!",
            ultimateDesc = "Rantai ungu keluar dari tanah mengikat musuh berlutut, tangan raksasa menghantam & tebasan pamungkas!",
            skills = listOf(
                SkillDef(1, "Cakar Bayangan", 3f, "Roh serigala nyakar 3x ke depan"),
                SkillDef(2, "Langkah Bayangan", 6f, "Teleport + asap ungu & efek slow"),
                SkillDef(3, "Bola Roh", 10f, "3 bola ungu mengorbit & menembak")
            ),
            maxHp = 1000, damageMultiplier = 1.0f, speedMultiplier = 1.0f, jumpMultiplier = 1.0f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = EzaPurple, glowColor = EzaPurpleBright, portraitRes = R.drawable.char_eza
        ),
        // === 2. RAKA ===
        CharacterDef(
            id = CharacterId.RAKA,
            name = "Raka",
            spiritName = "Roh Naga Api",
            weaponName = "Tinju Api Naga",
            roleSummary = "Damage x1.3 • HP 800 • Semburan Api",
            ultimateName = "AMUK NAGA",
            ultimateDesc = "Naga api raksasa melahap arena dengan ledakan dahsyat & efek bakar!",
            skills = listOf(
                SkillDef(1, "Semburan Api", 3f, "Roh naga menyembur api area"),
                SkillDef(2, "Tinju Membara", 6f, "Lompat & pukul tanah meledak"),
                SkillDef(3, "Perisai Api", 10f, "Kubah api membakar musuh dekat")
            ),
            maxHp = 800, damageMultiplier = 1.3f, speedMultiplier = 1.05f, jumpMultiplier = 1.0f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = RakaRed, glowColor = RakaFlame, portraitRes = R.drawable.char_raka, spiritRes = R.drawable.spirit_raka
        ),
        // === 3. SINTA ===
        CharacterDef(
            id = CharacterId.SINTA,
            name = "Sinta",
            spiritName = "Roh Fenix Air",
            weaponName = "Tongkat Air",
            roleSummary = "Blok cuma 1/4 Damage • Tsunami Fenix",
            ultimateName = "GELOMBANG FENIX",
            ultimateDesc = "Fenix air raksasa membentang sayap memanggil tsunami besar!",
            skills = listOf(
                SkillDef(1, "Panah Air", 3f, "3 panah air menembus & slow"),
                SkillDef(2, "Pusaran Air", 6f, "Pusaran menarik musuh ke tengah"),
                SkillDef(3, "Hujan Penyembuh", 10f, "Hujan biru memulihkan +160 HP")
            ),
            maxHp = 1000, damageMultiplier = 1.0f, speedMultiplier = 1.0f, jumpMultiplier = 1.0f,
            blockDamageFactor = 0.25f, healPerSec = 0f, isPlayable = true,
            primaryColor = SintaBlue, glowColor = SintaCyan, portraitRes = R.drawable.char_sinta, spiritRes = R.drawable.spirit_sinta
        ),
        // === 4. BIMO ===
        CharacterDef(
            id = CharacterId.BIMO,
            name = "Bimo",
            spiritName = "Roh Rusa Hutan",
            weaponName = "Perisai Kayu",
            roleSummary = "Regen +10 HP/dtk • Perisai & Akar",
            ultimateName = "AKAR RAKSASA",
            ultimateDesc = "Roh Rusa Agung memanggil akar raksasa mengikat & melempar musuh!",
            skills = listOf(
                SkillDef(1, "Tanduk Seruduk", 3f, "Roh rusa menyeruduk + knockback"),
                SkillDef(2, "Akar Pengikat", 6f, "Hantam perisai, akar mengikat kaki"),
                SkillDef(3, "Daun Tajam", 10f, "5 daun berputar melesat cepat")
            ),
            maxHp = 1000, damageMultiplier = 1.0f, speedMultiplier = 1.0f, jumpMultiplier = 1.0f,
            blockDamageFactor = 0.4f, healPerSec = 10.0f, isPlayable = true,
            primaryColor = BimoGreen, glowColor = Color(0xFF7BFF9F), portraitRes = R.drawable.char_bimo, spiritRes = R.drawable.spirit_bimo
        ),
        // === 5. DEWI ===
        CharacterDef(
            id = CharacterId.DEWI,
            name = "Dewi",
            spiritName = "Roh Elang Emas",
            weaponName = "Busur Petir",
            roleSummary = "Kecepatan x1.4 • Lompat Tinggi • Petir",
            ultimateName = "BADAI PETIR",
            ultimateDesc = "Badai petir menghujani arena 5x lalu elang emas menghantam dari langit!",
            skills = listOf(
                SkillDef(1, "Petir Lurus", 3f, "Laser panah petir sepanjang layar"),
                SkillDef(2, "Sayap Kilat", 6f, "Terbang menembus musuh + slow"),
                SkillDef(3, "Bola Petir", 10f, "Bola petir besar meledak area")
            ),
            maxHp = 1000, damageMultiplier = 1.0f, speedMultiplier = 1.4f, jumpMultiplier = 1.28f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = DewiYellow, glowColor = Color(0xFFFFF08A), portraitRes = R.drawable.char_dewi, spiritRes = R.drawable.spirit_dewi
        ),
        // === 6. TANIA ===
        CharacterDef(
            id = CharacterId.TANIA,
            name = "Tania",
            spiritName = "Roh Ular Racun",
            weaponName = "Cambuk Racun",
            roleSummary = "Cambuk Jauh • Racun & Genangan Asam",
            ultimateName = "ULAR RAKSASA",
            ultimateDesc = "Ular racun raksasa melilit & menelan musuh dengan ledakan racun + stun!",
            skills = listOf(
                SkillDef(1, "Cambuk Racun", 3f, "Ayunan cambuk jauh + racun slow"),
                SkillDef(2, "Genangan Racun", 6f, "Area racun mendidih DoT di lantai"),
                SkillDef(3, "Gigitan Ular", 10f, "Roh ular melompat menggigit besar")
            ),
            maxHp = 950, damageMultiplier = 1.05f, speedMultiplier = 1.15f, jumpMultiplier = 1.08f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF42C94E), glowColor = Color(0xFFAA4BFF), portraitRes = R.drawable.char_eza
        ),
        // === 7. GILANG ===
        CharacterDef(
            id = CharacterId.GILANG,
            name = "Gilang",
            spiritName = "Roh Harimau Angin",
            weaponName = "Cakar Angin",
            roleSummary = "Kombo Cepat • Tornado & 10 Tebasan",
            ultimateName = "SEPULUH TEBASAN",
            ultimateDesc = "Menebas musuh 10x super cepat dari segala arah bersama Harimau Angin!",
            skills = listOf(
                SkillDef(1, "Cakar Angin", 3f, "Proyektil tebasan angin cepat"),
                SkillDef(2, "Tornado", 6f, "Angin topan berjalan mengangkat musuh"),
                SkillDef(3, "Lompatan Harimau", 10f, "Lompat cakar harimau + knockback")
            ),
            maxHp = 950, damageMultiplier = 1.12f, speedMultiplier = 1.25f, jumpMultiplier = 1.15f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF10B981), glowColor = Color(0xFF7BFFDC), portraitRes = R.drawable.char_bimo
        ),
        // === 8. NADIA ===
        CharacterDef(
            id = CharacterId.NADIA,
            name = "Nadia",
            spiritName = "Roh Rubah Es",
            weaponName = "Kipas Beku",
            roleSummary = "Kontrol Es • Dinding & Hujan Es",
            ultimateName = "BADAI SALJU",
            ultimateDesc = "Badai salju ekstrem! Rubah Es raksasa menerkam & membekukan area!",
            skills = listOf(
                SkillDef(1, "Kipas Beku", 3f, "3 gelombang es area + slow"),
                SkillDef(2, "Hujan Es", 6f, "Hujan kristal es + freeze sesaat"),
                SkillDef(3, "Dinding Es", 10f, "Dinding es tebal penghadang & damage")
            ),
            maxHp = 950, damageMultiplier = 1.0f, speedMultiplier = 1.08f, jumpMultiplier = 1.12f,
            blockDamageFactor = 0.35f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF38BDF8), glowColor = Color(0xFFE0F7FF), portraitRes = R.drawable.char_sinta
        ),
        // === 9. FAJAR ===
        CharacterDef(
            id = CharacterId.FAJAR,
            name = "Fajar",
            spiritName = "Roh Singa Cahaya",
            weaponName = "Pedang Cahaya",
            roleSummary = "Pedang Emas • Perisai Gelembung Cahaya",
            ultimateName = "PEDANG LANGIT",
            ultimateDesc = "Memanggil pedang raksasa dari langit menghantam lingkaran sihir + stun!",
            skills = listOf(
                SkillDef(1, "Tebasan Cahaya", 3f, "Gelombang tebasan emas lebar"),
                SkillDef(2, "Perisai Cahaya", 6f, "Perisai heksagon emas pantul serangan"),
                SkillDef(3, "Lompatan Singa", 10f, "Lompat menerkam bersama Singa Cahaya")
            ),
            maxHp = 1050, damageMultiplier = 1.15f, speedMultiplier = 1.05f, jumpMultiplier = 1.05f,
            blockDamageFactor = 0.30f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFF59E0B), glowColor = Color(0xFFFFF3A0), portraitRes = R.drawable.char_raka
        ),
        // === 10. KIAN ===
        CharacterDef(
            id = CharacterId.KIAN,
            name = "Kian",
            spiritName = "Roh Gorila Batu",
            weaponName = "Tinju Batu",
            roleSummary = "HP 1150 • Tinju Berat & Uppercut Roh",
            ultimateName = "SERIBU TINJU",
            ultimateDesc = "Hujan 20 tinju batu beruntun tanpa henti bersama Gorila Batu!",
            skills = listOf(
                SkillDef(1, "Tinju Beruntun", 3f, "6 pukulan batu super cepat"),
                SkillDef(2, "Pukulan Tanah", 6f, "Hantam lantai, batu meledak ke atas"),
                SkillDef(3, "Uppercut Roh", 10f, "Uppercut raksasa melempar musuh")
            ),
            maxHp = 1150, damageMultiplier = 1.25f, speedMultiplier = 0.90f, jumpMultiplier = 0.95f,
            blockDamageFactor = 0.35f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFEA580C), glowColor = Color(0xFFFFB26B), portraitRes = R.drawable.char_bimo
        ),
        // === 11. NARUTO (COLLAB) ===
        CharacterDef(
            id = CharacterId.NARUTO,
            name = "Naruto",
            spiritName = "Rubah Ekor Sembilan",
            weaponName = "Rasengan & Shuriken",
            roleSummary = "COLLAB • Kage Bunshin & Rasenshuriken",
            ultimateName = "RASENSHURIKEN",
            ultimateDesc = "Bola chakra shuriken raksasa dilempar, meledak biru-oranye menghancurkan arena!",
            skills = listOf(
                SkillDef(1, "Rasengan", 3f, "Bola biru muter dorong musuh jauh"),
                SkillDef(2, "Kage Bunshin", 6f, "3 bayangan nyerang kiri kanan atas"),
                SkillDef(3, "Shuriken Raksasa", 10f, "Lempar shuriken chakra gede muter")
            ),
            maxHp = 1050, damageMultiplier = 1.15f, speedMultiplier = 1.22f, jumpMultiplier = 1.2f,
            blockDamageFactor = 0.45f, healPerSec = 5.0f, isPlayable = true,
            primaryColor = Color(0xFFFF6D00), glowColor = Color(0xFF38BDF8), portraitRes = R.drawable.char_raka, isCollab = true
        ),
        // === 12. SASUKE (COLLAB) ===
        CharacterDef(
            id = CharacterId.SASUKE,
            name = "Sasuke",
            spiritName = "Susanoo Ungu",
            weaponName = "Katana Kusanagi",
            roleSummary = "COLLAB • Katana, Chidori & Susanoo",
            ultimateName = "SUSANOO",
            ultimateDesc = "Roh Susanoo ungu raksasa muncul full & menebas pakai pedang raksasa!",
            skills = listOf(
                SkillDef(1, "Chidori", 3f, "Dash petir biru nusuk musuh"),
                SkillDef(2, "Amaterasu", 6f, "Api hitam membakar musuh terus"),
                SkillDef(3, "Tukar Tempat", 10f, "Hilang jadi asap, nebas di belakang")
            ),
            maxHp = 1000, damageMultiplier = 1.22f, speedMultiplier = 1.28f, jumpMultiplier = 1.18f,
            blockDamageFactor = 0.45f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF4F46E5), glowColor = Color(0xFFA855F7), portraitRes = R.drawable.char_eza, isCollab = true
        ),
        // === 13. SAKURA (COLLAB) ===
        CharacterDef(
            id = CharacterId.SAKURA,
            name = "Sakura",
            spiritName = "Siput Katsuyu",
            weaponName = "Sarung Tangan Merah",
            roleSummary = "COLLAB • Pukulan Retak Tanah & Sembuh",
            ultimateName = "SERATUS SEGEL",
            ultimateDesc = "Tanda hitam menyebar di wajah & badan, pukulan super gede mengguncang layar!",
            skills = listOf(
                SkillDef(1, "Tinju Penghancur", 3f, "Lompat pukul tanah, batu terbang"),
                SkillDef(2, "Shuriken Beruntun", 6f, "Lempar 5 shuriken beruntun cepat"),
                SkillDef(3, "Sembuh", 10f, "Cahaya hijau Katsuyu +220 HP")
            ),
            maxHp = 1050, damageMultiplier = 1.20f, speedMultiplier = 1.10f, jumpMultiplier = 1.12f,
            blockDamageFactor = 0.4f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFEC4899), glowColor = Color(0xFFFF9BD2), portraitRes = R.drawable.char_sinta, isCollab = true
        ),

        // === MONSTERS & BOSS (10x HP scale) ===
        CharacterDef(
            CharacterId.KECOA_RAKSASA, "Kecoa Raksasa", "Monster Selokan", "Cakar", "Kecil, cepat, suka melompat",
            "SERBUAN SAYAP", "Menerjang sambil terbang rendah!", emptyList(),
            500, 0.75f, 1.32f, 1.25f, 0.6f, 0f, false, Color(0xFF7F5539), Color(0xFFB08968), R.drawable.char_raka
        ),
        CharacterDef(
            CharacterId.TIKUS_GOT, "Tikus Got", "Monster Bawah Tanah", "Cakar", "Serangan beruntun, kabur saat sekarat",
            "GIGITAN BERUNTUN", "Menyerang liar tanpa henti!", emptyList(),
            750, 0.85f, 1.22f, 1.1f, 0.55f, 0f, false, Color(0xFF6B705C), Color(0xFFA5A58D), R.drawable.char_bimo
        ),
        CharacterDef(
            CharacterId.GOLEM_BATU, "Golem Batu", "Monster Penjaga", "Tinju Batu", "Lambat, HP tebal, pukulan sakit!",
            "HANTAMAN BUMI", "Menghantam lantai dengan tinju batu!", emptyList(),
            1650, 1.55f, 0.66f, 0.7f, 0.35f, 0f, false, Color(0xFF7C8594), Color(0xFFB8C0CC), R.drawable.char_sinta
        ),
        CharacterDef(
            CharacterId.KUNTILANAK_SEKOLAH, "Kuntilanak Sekolah", "Roh Koridor Malam", "Cakar", "Teleport ke belakang & ketawa dulu!",
            "HIHIHI... TERKAM!", "Menghilang dan muncul di belakangmu!", emptyList(),
            1000, 1.1f, 1.1f, 1.15f, 0.5f, 0f, false, Color(0xFFE0FBFC), Color(0xFF98F5E1), R.drawable.char_sinta
        ),
        CharacterDef(
            CharacterId.POCONG_KANTIN, "Pocong Kantin", "Roh Lapar", "Kafan", "Lompat-lompat & nabrak pakai badan!",
            "TUBRUKAN KAFAN", "Melompat tinggi lalu menabrak keras!", emptyList(),
            1150, 1.15f, 0.92f, 1.38f, 0.5f, 0f, false, Color(0xFFD8D0C5), Color(0xFFFFD166), R.drawable.char_dewi
        ),
        CharacterDef(
            CharacterId.KEPALA_SEKOLAH_IBLIS, "Kepala Sekolah Iblis", "BOSS Juara Bertahan", "Tangan Iblis", "HP 3000 • Fase 2 Kecoa • Fase 3 Api!",
            "SKORSING NERAKA!", "Meledakkan arena dengan api iblis raksasa!", emptyList(),
            3000, 1.25f, 0.95f, 1.05f, 0.45f, 0f, false, BossCrimson, EzaMagentaRift, R.drawable.char_eza
        )
    )

    val storyStages: List<StoryStageDef> = listOf(
        StoryStageDef(1, "Level 1", "Kecoa Raksasa di Halaman", CharacterId.KECOA_RAKSASA, ArenaId.SEKOLAH, 250),
        StoryStageDef(2, "Level 2", "Tikus Got di Kantin", CharacterId.TIKUS_GOT, ArenaId.KANTIN, 350),
        StoryStageDef(3, "Level 3", "Golem Batu di GOR", CharacterId.GOLEM_BATU, ArenaId.GOR, 450),
        StoryStageDef(4, "Level 4", "Kuntilanak Sekolah", CharacterId.KUNTILANAK_SEKOLAH, ArenaId.SEKOLAH, 600),
        StoryStageDef(5, "Level 5", "Pocong Kantin", CharacterId.POCONG_KANTIN, ArenaId.KANTIN, 750),
        StoryStageDef(6, "BOSS FINAL", "Kepala Sekolah Iblis", CharacterId.KEPALA_SEKOLAH_IBLIS, ArenaId.ATAP, 1500, isBoss = true)
    )

    val playableCharacters: List<CharacterDef> get() = characters.filter { it.isPlayable }

    fun getCharacter(id: CharacterId): CharacterDef = characters.first { it.id == id }

    val arenas: List<ArenaDef> = listOf(
        ArenaDef(ArenaId.SEKOLAH, "Arena Sekolah", "Halaman utama dengan tiang bendera", 1, false, R.drawable.arena_sekolah),
        ArenaDef(ArenaId.KANTIN, "Arena Kantin", "Meja & kursi bisa hancur saat tarung!", 1, true, R.drawable.arena_kantin),
        ArenaDef(ArenaId.ATAP, "Arena Atap", "Langit sore dramatis, arena final", 2, false, R.drawable.arena_atap),
        ArenaDef(ArenaId.GOR, "Arena GOR", "Gelanggang olahraga & lantai kayu", 3, false, R.drawable.arena_gor),
        ArenaDef(ArenaId.KOTA, "Arena Kota", "Atap pencakar langit malam neon", 4, false, R.drawable.arena_kota)
    )

    fun getArena(id: ArenaId): ArenaDef = arenas.first { it.id == id }

    // 13 Default skins + 39 GACHA SKINS (3 per playable char: Langka, Epik, Elite!)
    val skins: List<SkinDef> = listOf(
        // Playable defaults
        SkinDef("eza_default", CharacterId.EZA, "Eza Asli", SkinRarity.COMMON, EzaPurple, Color(0xFF9D4EDD), Color(0xFFE599FF), isDefault = true),
        SkinDef("raka_default", CharacterId.RAKA, "Raka Asli", SkinRarity.COMMON, RakaRed, Color(0xFFD62828), Color(0xFFFFB4A2), isDefault = true),
        SkinDef("sinta_default", CharacterId.SINTA, "Sinta Asli", SkinRarity.COMMON, SintaBlue, Color(0xFF0096C7), Color(0xFFBDF2FF), isDefault = true),
        SkinDef("bimo_default", CharacterId.BIMO, "Bimo Asli", SkinRarity.COMMON, BimoGreen, Color(0xFF2DC653), Color(0xFFCCFFDC), isDefault = true),
        SkinDef("dewi_default", CharacterId.DEWI, "Dewi Asli", SkinRarity.COMMON, DewiYellow, Color(0xFFF4A261), Color(0xFFFFF5B8), isDefault = true),
        SkinDef("tania_default", CharacterId.TANIA, "Tania Asli", SkinRarity.COMMON, Color(0xFF52E564), Color(0xFF9D4EDD), Color(0xFFC8FFCE), isDefault = true),
        SkinDef("gilang_default", CharacterId.GILANG, "Gilang Asli", SkinRarity.COMMON, Color(0xFF2BFFB4), Color(0xFFE0FFF4), Color(0xFFFFFFFF), isDefault = true),
        SkinDef("nadia_default", CharacterId.NADIA, "Nadia Asli", SkinRarity.COMMON, Color(0xFF6CD4FF), Color(0xFF1D4ED8), Color(0xFFFFFFFF), isDefault = true),
        SkinDef("fajar_default", CharacterId.FAJAR, "Fajar Asli", SkinRarity.COMMON, Color(0xFFFFD84A), Color(0xFFFFF7CC), Color(0xFFFFFFFF), isDefault = true),
        SkinDef("kian_default", CharacterId.KIAN, "Kian Asli", SkinRarity.COMMON, Color(0xFFFF8A2B), Color(0xFF78350F), Color(0xFFFFE5B4), isDefault = true),
        SkinDef("naruto_default", CharacterId.NARUTO, "Naruto Asli", SkinRarity.COMMON, Color(0xFFFF7A00), Color(0xFF38BDF8), Color(0xFF60A5FA), isDefault = true),
        SkinDef("sasuke_default", CharacterId.SASUKE, "Sasuke Asli", SkinRarity.COMMON, Color(0xFF9C42FF), Color(0xFF38BDF8), Color(0xFFFF2E63), isDefault = true),
        SkinDef("sakura_default", CharacterId.SAKURA, "Sakura Asli", SkinRarity.COMMON, Color(0xFFFF6BB5), Color(0xFFE11D48), Color(0xFF86EFAC), isDefault = true),

        // Monster defaults
        SkinDef("kecoa_default", CharacterId.KECOA_RAKSASA, "Kecoa", SkinRarity.COMMON, Color(0xFF9C6644), Color(0xFF582F0E), Color(0xFFFFB703), isDefault = true),
        SkinDef("tikus_default", CharacterId.TIKUS_GOT, "Tikus", SkinRarity.COMMON, Color(0xFF8D99AE), Color(0xFF2B2D42), Color(0xFFFF4D6D), isDefault = true),
        SkinDef("golem_default", CharacterId.GOLEM_BATU, "Golem", SkinRarity.COMMON, Color(0xFF94A3B8), Color(0xFF475569), Color(0xFFC77DFF), isDefault = true),
        SkinDef("kunti_default", CharacterId.KUNTILANAK_SEKOLAH, "Kuntilanak", SkinRarity.COMMON, Color(0xFFA8DADC), Color(0xFFE0FBFC), Color(0xFFFF2E63), isDefault = true),
        SkinDef("pocong_default", CharacterId.POCONG_KANTIN, "Pocong", SkinRarity.COMMON, Color(0xFFDEDBD2), Color(0xFFB0A899), Color(0xFFFFD166), isDefault = true),
        SkinDef("boss_default", CharacterId.KEPALA_SEKOLAH_IBLIS, "Kepsek Iblis", SkinRarity.ELITE, BossCrimson, Color(0xFF7A0026), Color(0xFFFFC300), isDefault = true),

        // === EZA ===
        SkinDef("eza_langka", CharacterId.EZA, "Eza Kabut Perak", SkinRarity.RARE, Color(0xFF836FFF), Color(0xFFB8C0FF), Color(0xFFE0E7FF), Color(0xFFB8C0FF)),
        SkinDef("eza_epik", CharacterId.EZA, "Eza Gerhana Pink", SkinRarity.EPIC, Color(0xFFFF2E93), Color(0xFF9D4EDD), Color(0xFFFFD6EC), Color(0xFFFF85C0)),
        SkinDef("eza_elite", CharacterId.EZA, "Eza Kaisar Bayangan", SkinRarity.ELITE, Color(0xFFC724FF), Color(0xFF480CA8), Color(0xFFFFE5FF), Color(0xFFFFC93C)),
        // === RAKA ===
        SkinDef("raka_langka", CharacterId.RAKA, "Raka Bara Senja", SkinRarity.RARE, Color(0xFFFF6B35), Color(0xFFC84B1C), Color(0xFFFFE5B4), Color(0xFFFFB703)),
        SkinDef("raka_epik", CharacterId.RAKA, "Raka Api Biru", SkinRarity.EPIC, Color(0xFF00BBF9), Color(0xFF0077B6), Color(0xFFE0FBFC), Color(0xFF90E0EF)),
        SkinDef("raka_elite", CharacterId.RAKA, "Raka Kaisar Naga", SkinRarity.ELITE, Color(0xFFFF1E56), Color(0xFFFFAC41), Color(0xFFFFF3B0), Color(0xFFFFC93C)),
        // === SINTA ===
        SkinDef("sinta_langka", CharacterId.SINTA, "Sinta Embun Tosca", SkinRarity.RARE, Color(0xFF2EC4B6), Color(0xFF0F8B8D), Color(0xFFCBF3F0), Color(0xFF72EFDD)),
        SkinDef("sinta_epik", CharacterId.SINTA, "Sinta Es Abadi", SkinRarity.EPIC, Color(0xFF90E0EF), Color(0xFF48CAE4), Color(0xFFFFFFFF), Color(0xFFCAF0F8)),
        SkinDef("sinta_elite", CharacterId.SINTA, "Sinta Ratu Samudra", SkinRarity.ELITE, Color(0xFF3A86FF), Color(0xFF00F5D4), Color(0xFFFFFFFF), Color(0xFFFFC93C)),
        // === BIMO ===
        SkinDef("bimo_langka", CharacterId.BIMO, "Bimo Daun Emas", SkinRarity.RARE, Color(0xFF70E000), Color(0xFF38B000), Color(0xFFE9FF70), Color(0xFFCCFF33)),
        SkinDef("bimo_epik", CharacterId.BIMO, "Bimo Badai Zamrud", SkinRarity.EPIC, Color(0xFF00F5D4), Color(0xFF00BBF9), Color(0xFFD0FFF7), Color(0xFF80FFDB)),
        SkinDef("bimo_elite", CharacterId.BIMO, "Bimo Raja Rimba", SkinRarity.ELITE, Color(0xFF10B981), Color(0xFFFFD166), Color(0xFFFEFAE0), Color(0xFFFFC93C)),
        // === DEWI ===
        SkinDef("dewi_langka", CharacterId.DEWI, "Dewi Kilat Jingga", SkinRarity.RARE, Color(0xFFFFA62B), Color(0xFFC97A00), Color(0xFFFFF3B0), Color(0xFFFFE169)),
        SkinDef("dewi_epik", CharacterId.DEWI, "Dewi Petir Putih", SkinRarity.EPIC, Color(0xFFE0FAFF), Color(0xFF90E0EF), Color(0xFFFFFFFF), Color(0xFFBDE0FE)),
        SkinDef("dewi_elite", CharacterId.DEWI, "Dewi Dewi Halintar", SkinRarity.ELITE, Color(0xFFFFE600), Color(0xFFFF006E), Color(0xFFFFFFFF), Color(0xFFFFC93C)),
        // === TANIA ===
        SkinDef("tania_langka", CharacterId.TANIA, "Tania Rawa Lumut", SkinRarity.RARE, Color(0xFF84CC16), Color(0xFF365314), Color(0xFFECFCCB), Color(0xFFA3E635)),
        SkinDef("tania_epik", CharacterId.TANIA, "Tania Kobra Neon", SkinRarity.EPIC, Color(0xFFC026D3), Color(0xFF4ADE80), Color(0xFFFAE8FF), Color(0xFF86EFAC)),
        SkinDef("tania_elite", CharacterId.TANIA, "Tania Ratu Viper", SkinRarity.ELITE, Color(0xFF22C55E), Color(0xFFD946EF), Color(0xFFFFFFFF), Color(0xFFFFC93C)),
        // === GILANG ===
        SkinDef("gilang_langka", CharacterId.GILANG, "Gilang Angin Utara", SkinRarity.RARE, Color(0xFF2DD4BF), Color(0xFF0F766E), Color(0xFFCCFBF1), Color(0xFF99F6E4)),
        SkinDef("gilang_epik", CharacterId.GILANG, "Gilang Topan Perak", SkinRarity.EPIC, Color(0xFF93C5FD), Color(0xFFE0F2FE), Color(0xFFFFFFFF), Color(0xFFBAE6FD)),
        SkinDef("gilang_elite", CharacterId.GILANG, "Gilang Harimau Dewa", SkinRarity.ELITE, Color(0xFF00F5D4), Color(0xFFFFC93C), Color(0xFFFFFFFF), Color(0xFFFFC93C)),
        // === NADIA ===
        SkinDef("nadia_langka", CharacterId.NADIA, "Nadia Salju Muda", SkinRarity.RARE, Color(0xFF7DD3FC), Color(0xFF0284C7), Color(0xFFF0F9FF), Color(0xFFBAE6FD)),
        SkinDef("nadia_epik", CharacterId.NADIA, "Nadia Kristal Ungu", SkinRarity.EPIC, Color(0xFFA78BFA), Color(0xFFE0F2FE), Color(0xFFFFFFFF), Color(0xFFC4B5FD)),
        SkinDef("nadia_elite", CharacterId.NADIA, "Nadia Permaisuri Es", SkinRarity.ELITE, Color(0xFF38BDF8), Color(0xFFFFFFFF), Color(0xFFFFE5B4), Color(0xFFFFC93C)),
        // === FAJAR ===
        SkinDef("fajar_langka", CharacterId.FAJAR, "Fajar Mentari Pagi", SkinRarity.RARE, Color(0xFFFBBF24), Color(0xFFB45309), Color(0xFFFFFBEB), Color(0xFFFDE68A)),
        SkinDef("fajar_epik", CharacterId.FAJAR, "Fajar Cahaya Perak", SkinRarity.EPIC, Color(0xFFE2E8F0), Color(0xFFFACC15), Color(0xFFFFFFFF), Color(0xFFFEF08A)),
        SkinDef("fajar_elite", CharacterId.FAJAR, "Fajar Ksatria Surga", SkinRarity.ELITE, Color(0xFFFFEA00), Color(0xFFFFFFFF), Color(0xFFFFF3B0), Color(0xFFFFC93C)),
        // === KIAN ===
        SkinDef("kian_langka", CharacterId.KIAN, "Kian Granit Merah", SkinRarity.RARE, Color(0xFFDC2626), Color(0xFF7F1D1D), Color(0xFFFECACA), Color(0xFFF87171)),
        SkinDef("kian_epik", CharacterId.KIAN, "Kian Magma Hitam", SkinRarity.EPIC, Color(0xFFFF5A1F), Color(0xFF1F2937), Color(0xFFFDE047), Color(0xFFFB923C)),
        SkinDef("kian_elite", CharacterId.KIAN, "Kian Titan Emas", SkinRarity.ELITE, Color(0xFFFF9F1C), Color(0xFFFFC93C), Color(0xFFFFFFFF), Color(0xFFFFC93C)),
        // === NARUTO ===
        SkinDef("naruto_langka", CharacterId.NARUTO, "Naruto Sage Mode", SkinRarity.RARE, Color(0xFFFF5500), Color(0xFFB91C1C), Color(0xFFFACC15), Color(0xFFFDE047)),
        SkinDef("naruto_epik", CharacterId.NARUTO, "Naruto Mode Kurama", SkinRarity.EPIC, Color(0xFFFFB703), Color(0xFFFF6D00), Color(0xFFFFFFFF), Color(0xFFFEF08A)),
        SkinDef("naruto_elite", CharacterId.NARUTO, "Naruto Rikudou", SkinRarity.ELITE, Color(0xFFFFE600), Color(0xFF38BDF8), Color(0xFFFFFFFF), Color(0xFFFFC93C)),
        // === SASUKE ===
        SkinDef("sasuke_langka", CharacterId.SASUKE, "Sasuke Akatsuki", SkinRarity.RARE, Color(0xFFEF4444), Color(0xFF111827), Color(0xFFFF2E63), Color(0xFFFCA5A5)),
        SkinDef("sasuke_epik", CharacterId.SASUKE, "Sasuke Rinnegan", SkinRarity.EPIC, Color(0xFFC084FC), Color(0xFF3B82F6), Color(0xFFE9D5FF), Color(0xFF93C5FD)),
        SkinDef("sasuke_elite", CharacterId.SASUKE, "Sasuke Dewa Susanoo", SkinRarity.ELITE, Color(0xFF7C3AED), Color(0xFF00F5D4), Color(0xFFFF2E63), Color(0xFFFFC93C)),
        // === SAKURA ===
        SkinDef("sakura_langka", CharacterId.SAKURA, "Sakura Kelopak Merah", SkinRarity.RARE, Color(0xFFF43F5E), Color(0xFFFFCBD6), Color(0xFF86EFAC), Color(0xFFFDA4AF)),
        SkinDef("sakura_epik", CharacterId.SAKURA, "Sakura Medis Suci", SkinRarity.EPIC, Color(0xFF34D399), Color(0xFFF472B6), Color(0xFFFFFFFF), Color(0xFFA7F3D0)),
        SkinDef("sakura_elite", CharacterId.SAKURA, "Sakura Dewi Byakugo", SkinRarity.ELITE, Color(0xFFFF2E93), Color(0xFF00F5D4), Color(0xFFFFFFFF), Color(0xFFFFC93C))
    )

    val gachaPool: List<SkinDef>
        get() = skins.filter { !it.isDefault && !it.characterId.isMonster }

    fun getDefaultSkin(characterId: CharacterId): SkinDef =
        skins.first { it.characterId == characterId && it.isDefault }

    fun getSkin(skinId: String?, characterId: CharacterId): SkinDef =
        skins.firstOrNull { it.id == skinId && it.characterId == characterId } ?: getDefaultSkin(characterId)

    fun getSkinsForCharacter(characterId: CharacterId): List<SkinDef> =
        skins.filter { it.characterId == characterId }

    fun randomSkinFor(characterId: CharacterId, random: Random = Random.Default): SkinDef =
        getSkinsForCharacter(characterId).random(random)

    fun rollGacha(unlockedIds: Set<String>, random: Random = Random.Default): GachaResult {
        val roll = random.nextDouble(0.0, 100.0)
        val pickedRarity = when {
            roll < 10.0 -> SkinRarity.ELITE
            roll < 40.0 -> SkinRarity.EPIC
            else -> SkinRarity.RARE
        }
        val candidates = gachaPool.filter { it.rarity == pickedRarity }
        val skin = candidates.random(random)
        val isDuplicate = unlockedIds.contains(skin.id)
        val refund = if (isDuplicate) DUPLICATE_REFUND else 0
        return GachaResult(skin = skin, isDuplicate = isDuplicate, refundCoins = refund)
    }

    fun pickBossBonusSkin(unlockedIds: Set<String>, random: Random = Random.Default): SkinDef {
        val locked = gachaPool.filter { !unlockedIds.contains(it.id) }
        return if (locked.isNotEmpty()) locked.random(random) else gachaPool.random(random)
    }

    fun buildNewTournament(playerChar: CharacterId): TournamentState {
        val others = playableCharacters.map { it.id }.filter { it != playerChar }.shuffled()
        val monsters = listOf(
            CharacterId.KECOA_RAKSASA,
            CharacterId.TIKUS_GOT,
            CharacterId.GOLEM_BATU,
            CharacterId.KUNTILANAK_SEKOLAH,
            CharacterId.POCONG_KANTIN
        ).shuffled()

        val qf = listOf(
            TournamentSlot("${playerChar.displayName} (Kamu)", playerChar, isPlayer = true),
            TournamentSlot(monsters[0].displayName, monsters[0]),
            TournamentSlot(others[0].displayName, others[0]),
            TournamentSlot(monsters[1].displayName, monsters[1]),
            TournamentSlot(others[1].displayName, others[1]),
            TournamentSlot(monsters[2].displayName, monsters[2]),
            TournamentSlot(others[2].displayName, others[2]),
            TournamentSlot("Kepala Sekolah Iblis", CharacterId.KEPALA_SEKOLAH_IBLIS)
        )
        return TournamentState(round = 0, qfParticipants = qf)
    }
}
