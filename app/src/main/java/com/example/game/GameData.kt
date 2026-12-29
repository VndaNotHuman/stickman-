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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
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

    val cheatCodes: Set<String> = setOf(
        "BUKASEMUA",
        "LEVELMAX",
        "EZAGAS",
        "SKINSEMUA",
        "RAHASIA"
    )

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun weekKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    fun pickDailyMissions(dateKey: String): List<MissionType> {
        val pool = MissionType.entries.filter { !it.isWeekly }
        val rng = Random(dateKey.hashCode())
        return pool.shuffled(rng).take(3)
    }

    val characters: List<CharacterDef> = listOf(
        // === 1. EZA (HP 1000) ===
        CharacterDef(
            id = CharacterId.EZA,
            name = "Eza",
            spiritName = "Roh Serigala Bayangan",
            weaponName = "Cakar Bayangan",
            roleSummary = "HP 10000 • Bonus Berlutut x1.3 • Rantai Bayangan",
            ultimateName = "BERLUTUT!",
            ultimateDesc = "Rantai ungu mengikat musuh berlutut, tangan raksasa menghantam & bonus damage x1.3!",
            skills = listOf(
                SkillDef(1, "Cakar Bayangan", 3.5f, "Roh serigala nyakar 3x ke depan"),
                SkillDef(2, "Langkah Bayangan", 5.5f, "Teleport + asap ungu & efek slow"),
                SkillDef(3, "Bola Roh", 7.0f, "3 bola ungu mengorbit & menembak")
            ),
            maxHp = 10000, damageMultiplier = 1.0f, speedMultiplier = 1.05f, jumpMultiplier = 1.02f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = EzaPurple, glowColor = EzaPurpleBright, portraitRes = R.drawable.char_eza,
            element = "SHADOW",
            passiveName = "Langkah Petir",
            passiveDesc = "Tiap skill kena musuh, kecepatan naik 10% selama 2 dtk (maks 2 tumpuk)."
        ),
        // === 2. RAKA (HP 1100) ===
        CharacterDef(
            id = CharacterId.RAKA,
            name = "Raka",
            spiritName = "Roh Naga Api",
            weaponName = "Tinju Api Naga",
            roleSummary = "HP 11000 • Bakar & Kritikal 25%",
            ultimateName = "AMUK NAGA",
            ultimateDesc = "Naga api melahap arena, efek bakar & peluang Kritikal 25%!",
            skills = listOf(
                SkillDef(1, "Semburan Api", 3.5f, "Semburan api + bakar musuh"),
                SkillDef(2, "Tinju Membara", 5.5f, "Lompat & pukul tanah meledak"),
                SkillDef(3, "Perisai Api", 7.0f, "Kubah api • peluang KRITIKAL x1.5")
            ),
            maxHp = 11000, damageMultiplier = 1.05f, speedMultiplier = 1.05f, jumpMultiplier = 1.0f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = RakaRed, glowColor = RakaFlame, portraitRes = R.drawable.char_raka, spiritRes = R.drawable.spirit_raka,
            element = "FIRE",
            passiveName = "Bara Api",
            passiveDesc = "Musuh kena skillnya terbakar 5 dmg/dtk selama 3 dtk (tidak menumpuk)."
        ),
        // === 3. SINTA (HP 1100) ===
        CharacterDef(
            id = CharacterId.SINTA,
            name = "Sinta",
            spiritName = "Roh Fenix Air",
            weaponName = "Tongkat Air",
            roleSummary = "HP 11000 • Blok 1/4 Damage • Tsunami Fenix",
            ultimateName = "GELOMBANG FENIX",
            ultimateDesc = "Fenix air raksasa membentang sayap memanggil tsunami besar!",
            skills = listOf(
                SkillDef(1, "Panah Air", 3.5f, "3 panah air (total terbatasi)"),
                SkillDef(2, "Pusaran Air", 5.5f, "Pusaran menarik musuh ke tengah"),
                SkillDef(3, "Gelombang Arus", 7.0f, "Semburan air deras + dorong jauh")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 1.0f, jumpMultiplier = 1.0f,
            blockDamageFactor = 0.25f, healPerSec = 0f, isPlayable = true,
            primaryColor = SintaBlue, glowColor = SintaCyan, portraitRes = R.drawable.char_sinta, spiritRes = R.drawable.spirit_sinta,
            element = "WATER",
            passiveName = "Arus Basah",
            passiveDesc = "Musuh basah lambat 10% selama 2 dtk; Sinta lebih cepat 10% di dekat air."
        ),
        // === 4. BIMO (HP 1300) ===
        CharacterDef(
            id = CharacterId.BIMO,
            name = "Bimo",
            spiritName = "Roh Rusa Hutan",
            weaponName = "Perisai Kayu",
            roleSummary = "HP 13000 • Akar 1.5dtk • Perisai Kayu",
            ultimateName = "AKAR RAKSASA",
            ultimateDesc = "Roh Rusa Agung mengikat kaki musuh 1.5dtk dengan akar raksasa!",
            skills = listOf(
                SkillDef(1, "Tanduk Seruduk", 3.5f, "Roh rusa menyeruduk + knockback"),
                SkillDef(2, "Akar Pengikat", 6.0f, "Ikat kaki musuh 1.5dtk (bisa skill)"),
                SkillDef(3, "Perisai Daun", 7.0f, "Perisai kayu 120 HP (5dtk) + daun")
            ),
            maxHp = 13000, damageMultiplier = 0.96f, speedMultiplier = 0.96f, jumpMultiplier = 0.98f,
            blockDamageFactor = 0.35f, healPerSec = 0f, isPlayable = true,
            primaryColor = BimoGreen, glowColor = Color(0xFF7BFF9F), portraitRes = R.drawable.char_bimo, spiritRes = R.drawable.spirit_bimo,
            element = "NATURE",
            passiveName = "Regenerasi Alam",
            passiveDesc = "Tiap 8 dtk pulih 15 darah jika tidak kena pukul; tanamannya ikut pulih."
        ),
        // === 5. DEWI (HP 1100) ===
        CharacterDef(
            id = CharacterId.DEWI,
            name = "Dewi",
            spiritName = "Roh Elang Emas",
            weaponName = "Busur Petir",
            roleSummary = "HP 11000 • Kecepatan Tinggi • Badai Petir",
            ultimateName = "BADAI PETIR",
            ultimateDesc = "Badai petir menyambar arena lalu elang emas menghantam dari langit!",
            skills = listOf(
                SkillDef(1, "Petir Lurus", 3.5f, "Laser panah petir lurus"),
                SkillDef(2, "Sayap Kilat", 5.5f, "Terbang menembus musuh + slow"),
                SkillDef(3, "Bola Petir", 7.0f, "Bola petir besar meledak area")
            ),
            maxHp = 11000, damageMultiplier = 0.98f, speedMultiplier = 1.25f, jumpMultiplier = 1.22f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = DewiYellow, glowColor = Color(0xFFFFF08A), portraitRes = R.drawable.char_dewi, spiritRes = R.drawable.spirit_dewi,
            element = "LIGHTNING",
            passiveName = "Cahaya Lembut",
            passiveDesc = "Tiap skill kena musuh, Dewi & teman setim terdekat pulih 10 darah (CD 5 dtk)."
        ),
        // === 6. TANIA (HP 1100) ===
        CharacterDef(
            id = CharacterId.TANIA,
            name = "Tania",
            spiritName = "Roh Ular Racun",
            weaponName = "Cambuk Racun",
            roleSummary = "HP 11000 • Cambuk Jauh • Racun & Genangan",
            ultimateName = "ULAR RAKSASA",
            ultimateDesc = "Ular racun raksasa melilit & menelan musuh dengan racun + stun!",
            skills = listOf(
                SkillDef(1, "Cambuk Racun", 3.5f, "Ayunan cambuk jauh + racun slow"),
                SkillDef(2, "Genangan Racun", 6.0f, "Area racun mendidih DoT di lantai"),
                SkillDef(3, "Gigitan Ular", 7.0f, "Roh ular melompat menggigit besar")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 1.12f, jumpMultiplier = 1.08f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF42C94E), glowColor = Color(0xFFAA4BFF), portraitRes = R.drawable.char_eza,
            element = "POISON",
            passiveName = "Bisa Ular",
            passiveDesc = "Musuh kena skillnya beracun 4 dmg/dtk selama 4 dtk & lambat 5%."
        ),
        // === 7. GILANG (HP 1000) ===
        CharacterDef(
            id = CharacterId.GILANG,
            name = "Gilang",
            spiritName = "Roh Harimau Angin",
            weaponName = "Cakar Angin",
            roleSummary = "HP 10000 • Kombo Cepat • 10 Tebasan",
            ultimateName = "SEPULUH TEBASAN",
            ultimateDesc = "Menebas musuh 10x super cepat (total terbatasi adil)!",
            skills = listOf(
                SkillDef(1, "Cakar Angin", 3.5f, "Proyektil tebasan angin cepat"),
                SkillDef(2, "Tornado", 5.5f, "Angin topan berjalan mengangkat musuh"),
                SkillDef(3, "Lompatan Harimau", 7.0f, "Lompat cakar harimau + knockback")
            ),
            maxHp = 10000, damageMultiplier = 1.0f, speedMultiplier = 1.22f, jumpMultiplier = 1.14f,
            blockDamageFactor = 0.5f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF10B981), glowColor = Color(0xFF7BFFDC), portraitRes = R.drawable.char_bimo,
            element = "WIND",
            passiveName = "Perisai Batu",
            passiveDesc = "Perisai batu 50 HP yang pulih otomatis setelah 10 dtk tidak kena pukul."
        ),
        // === 8. NADIA (HP 1100) ===
        CharacterDef(
            id = CharacterId.NADIA,
            name = "Nadia",
            spiritName = "Roh Rubah Es",
            weaponName = "Kipas Beku",
            roleSummary = "HP 11000 • Lambat 50% • Beku Total",
            ultimateName = "BADAI SALJU",
            ultimateDesc = "Badai salju besar melambatkan 50% & membekukan area!",
            skills = listOf(
                SkillDef(1, "Kipas Beku", 3.5f, "Gelombang es + lantai lambat 50%"),
                SkillDef(2, "Hujan Es", 5.8f, "Hujan kristal es + slow 50%"),
                SkillDef(3, "Beku Total", 7.0f, "Beku 1.2dtk (tidak bisa gerak/skill)")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 1.06f, jumpMultiplier = 1.10f,
            blockDamageFactor = 0.35f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF38BDF8), glowColor = Color(0xFFE0F7FF), portraitRes = R.drawable.char_sinta,
            element = "ICE",
            passiveName = "Embunan Beku",
            passiveDesc = "Musuh kena skill 3x dalam 6 dtk membeku 0.8 dtk (lalu kebal beku 6 dtk)."
        ),
        // === 9. FAJAR (HP 1100) ===
        CharacterDef(
            id = CharacterId.FAJAR,
            name = "Fajar",
            spiritName = "Roh Singa Cahaya",
            weaponName = "Pedang Cahaya",
            roleSummary = "HP 11000 • Pedang Emas • Perisai Cahaya",
            ultimateName = "PEDANG LANGIT",
            ultimateDesc = "Pedang raksasa jatuh dari langit menghantam area + stun!",
            skills = listOf(
                SkillDef(1, "Tebasan Cahaya", 3.5f, "Gelombang tebasan emas lebar"),
                SkillDef(2, "Perisai Cahaya", 5.8f, "Perisai heksagon emas pelindung"),
                SkillDef(3, "Lompatan Singa", 7.0f, "Lompat menerkam bersama Singa Cahaya")
            ),
            maxHp = 11000, damageMultiplier = 1.02f, speedMultiplier = 1.05f, jumpMultiplier = 1.05f,
            blockDamageFactor = 0.35f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFF59E0B), glowColor = Color(0xFFFFF3A0), portraitRes = R.drawable.char_raka,
            element = "LIGHT",
            passiveName = "Sinar Pagi",
            passiveDesc = "Damage naik 10% saat darah Fajar berada di atas 70%."
        ),
        // === 10. KIAN (HP 1300) ===
        CharacterDef(
            id = CharacterId.KIAN,
            name = "Kian",
            spiritName = "Roh Gorila Batu",
            weaponName = "Tinju Batu",
            roleSummary = "HP 13000 • Super Armor S3/Ulti • Bayangan",
            ultimateName = "SERIBU TINJU",
            ultimateDesc = "Armor baja -50% dmg & hujan tinju batu beruntun!",
            skills = listOf(
                SkillDef(1, "Tinju Beruntun", 3.8f, "6 pukulan batu (total terbatasi)"),
                SkillDef(2, "Pukulan Tanah", 5.8f, "Hantam lantai, batu meledak"),
                SkillDef(3, "Uppercut Roh", 7.0f, "Super armor -50% dmg + uppercut 180")
            ),
            maxHp = 13000, damageMultiplier = 1.05f, speedMultiplier = 0.92f, jumpMultiplier = 0.95f,
            blockDamageFactor = 0.32f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFEA580C), glowColor = Color(0xFFFFB26B), portraitRes = R.drawable.char_bimo,
            element = "EARTH",
            passiveName = "Serangan Bayangan",
            passiveDesc = "Pukulan dari belakang +15% dmg; diam 3 dtk jadi agak tembus pandang."
        ),
        // === 11. NARUTO MODE KURAMA PERANG SHINOBI (REWORKED!) ===
        CharacterDef(
            id = CharacterId.NARUTO,
            name = "Naruto",
            spiritName = "Mode Kurama Perang Shinobi",
            weaponName = "Bijuu Rasengan",
            roleSummary = "COLLAB • HP 11000 • Bunshin & Kurama Kuning",
            ultimateName = "KURAMA CENGKERAM",
            ultimateDesc = "Tangan Kurama mencengkeram musuh 2.5 dtk + bunshin memukuli total 340!",
            skills = listOf(
                SkillDef(1, "Rasengan", 4.0f, "90 dmg (+30/bunshin, maks 150) • Bijuu 130-190"),
                SkillDef(2, "Kage Bunshin", 7.0f, "Panggil 2 bunshin 250 HP (isi yg mati saja)"),
                SkillDef(3, "Mode Bijuu", 7.0f, "Chakra kuning 5 dtk: spd/dmg +20%, def +15%")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 1.18f, jumpMultiplier = 1.18f,
            blockDamageFactor = 0.45f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFFFB703), glowColor = Color(0xFFFFEA00), portraitRes = R.drawable.char_raka, isCollab = true,
            element = "WIND",
            passiveName = "Kage Otomatis",
            passiveDesc = "Tiap 12 dtk membuat 1 bunshin darah 100 (maks 1 dari pasif)."
        ),
        // === 12. SASUKE RINNEGAN PERANG SHINOBI (REWORKED!) ===
        CharacterDef(
            id = CharacterId.SASUKE,
            name = "Sasuke",
            spiritName = "Rinnegan Perang Shinobi",
            weaponName = "Jubah Susanoo & Kusanagi",
            roleSummary = "COLLAB • HP 11000 • Susanoo & Amaterasu",
            ultimateName = "SUSANOO SEMPURNA",
            ultimateDesc = "Susanoo raksasa menebas pedang lurus jauh total 340 (bisa dilompati)!",
            skills = listOf(
                SkillDef(1, "Jubah Susanoo", 6.0f, "Tulang ungu 3 hit/6 dtk: def +25%, atk +20%"),
                SkillDef(2, "Amaterasu", 6.0f, "Api hitam 20 dmg/dtk 4 dtk (total 80)"),
                SkillDef(3, "Tukar Amaterasu", 7.0f, "Tukar tempat + 70 dmg & bakar 10/dtk 3 dtk")
            ),
            maxHp = 11000, damageMultiplier = 1.02f, speedMultiplier = 1.22f, jumpMultiplier = 1.16f,
            blockDamageFactor = 0.45f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF4F46E5), glowColor = Color(0xFFC084FC), portraitRes = R.drawable.char_eza, isCollab = true,
            element = "LIGHTNING",
            passiveName = "Tanda Sharingan",
            passiveDesc = "Musuh kena skill ditandai; pukulan berikutnya +20 dmg (CD 6 dtk)."
        ),
        // === 13. SAKURA BYAKUGOU PERANG SHINOBI (REWORKED!) ===
        CharacterDef(
            id = CharacterId.SAKURA,
            name = "Sakura",
            spiritName = "Byakugou Perang Shinobi",
            weaponName = "Tinju Byakugou",
            roleSummary = "COLLAB • HP 11000 • Penyembuh & Dorong Jauh",
            ultimateName = "KATSUYU",
            ultimateDesc = "Siput raksasa sembur asam total 300 + sembuh Sakura & rekan 100!",
            skills = listOf(
                SkillDef(1, "Tanah Retak", 5.0f, "110 dmg terpental + lambat 30% 2 dtk"),
                SkillDef(2, "Sembuhin", 7.0f, "Pulih diri 100 + rekan 70 (sendiri 120)"),
                SkillDef(3, "Pukulan Sakura", 6.0f, "Maju pukul 160 terpental (+30 nabrak tembok)")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 1.08f, jumpMultiplier = 1.10f,
            blockDamageFactor = 0.4f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFEC4899), glowColor = Color(0xFFFF9BD2), portraitRes = R.drawable.char_sinta, isCollab = true,
            element = "SAKURA",
            passiveName = "Tanda Byakugou",
            passiveDesc = "Mukul kena 4x pulih 30 darah; pukulan jarak dekat mendorong lebih jauh."
        ),

        // === 9 NEW CHARACTERS (TOTAL 22 PLAYABLE WITH SECRETS!) ===
        // 14. LUNA GRAVITASI
        CharacterDef(
            id = CharacterId.LUNA,
            name = "Luna",
            spiritName = "Sihir Gravitasi Ungu",
            weaponName = "Payung Hitam",
            roleSummary = "HP 11000 • Kontrol Gravitasi & Lubang Hitam",
            ultimateName = "LUBANG HITAM KECIL",
            ultimateDesc = "Menarik musuh selama 3 dtk total 300 (musuh tetap bisa pakai skill kabur)!",
            skills = listOf(
                SkillDef(1, "Tarik Bumi", 5.0f, "Tarik musuh terdekat • 80 dmg"),
                SkillDef(2, "Tolak Bumi", 6.0f, "Lempar musuh sekitar jauh • 100 dmg"),
                SkillDef(3, "Berat Sekali", 7.0f, "Lambat 60% & lompat pendek 4 dtk • 120 dmg")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 1.06f, jumpMultiplier = 1.28f,
            blockDamageFactor = 0.45f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF7C3AED), glowColor = Color(0xFFD8B4FE), portraitRes = R.drawable.char_sinta,
            element = "SHADOW",
            passiveName = "Gravitasi Ringan",
            passiveDesc = "Lompat lebih tinggi & jatuh pelan; musuh kena skill lambat 10% 2 dtk."
        ),
        // 15. TIKO WAKTU
        CharacterDef(
            id = CharacterId.TIKO,
            name = "Tiko",
            spiritName = "Penjaga Jam Emas",
            weaponName = "Jam Saku Besar",
            roleSummary = "HP 10000 • Paling Lambat • Manipulasi Waktu",
            ultimateName = "PUTAR BALIK",
            ultimateDesc = "Reset semua cooldown + pulih 200 HP + damage area 250!",
            skills = listOf(
                SkillDef(1, "Ulangi", 7.0f, "Pulih ke HP 3 dtk lalu (maks 80 HP)"),
                SkillDef(2, "Lambatkan", 6.0f, "Musuh lambat 50% 3 dtk • 100 dmg"),
                SkillDef(3, "Bekukan Waktu", 7.0f, "Beku 1.5 dtk (Tiko tak bisa serang)")
            ),
            maxHp = 10000, damageMultiplier = 0.96f, speedMultiplier = 0.80f, jumpMultiplier = 0.88f,
            blockDamageFactor = 0.42f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFD97706), glowColor = Color(0xFFFDE047), portraitRes = R.drawable.char_bimo,
            element = "LIGHT",
            passiveName = "Jam Berdetak",
            passiveDesc = "Tiap 10 dtk semua cooldown skill Tiko berkurang 1 dtk."
        ),
        // 16. MELODI SUARA
        CharacterDef(
            id = CharacterId.MELODI,
            name = "Melodi",
            spiritName = "Bintang Gitar Pink",
            weaponName = "Gitar Listrik",
            roleSummary = "HP 10000 • Lemah Jarak Dekat • Buff & Suara",
            ultimateName = "KONSER MELEDAK",
            ultimateDesc = "Ledakan suara area 320 & membatalkan skill musuh!",
            skills = listOf(
                SkillDef(1, "Petik Keras", 4.0f, "Gelombang suara lurus dorong • 100 dmg"),
                SkillDef(2, "Nada Tinggi", 7.0f, "Balik arah gerak musuh 2 dtk • 120 dmg"),
                SkillDef(3, "Lagu Semangat", 7.0f, "Buff tim +20% dmg 8 dtk (batas x1.3)")
            ),
            maxHp = 10000, damageMultiplier = 0.94f, speedMultiplier = 1.12f, jumpMultiplier = 1.08f,
            blockDamageFactor = 0.52f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFF472B6), glowColor = Color(0xFFFFB4E6), portraitRes = R.drawable.char_dewi,
            element = "LIGHT",
            passiveName = "Irama",
            passiveDesc = "Pukulan ke-4 memicu gelombang suara +20 dmg & mendorong."
        ),
        // 17. KIRA CERMIN
        CharacterDef(
            id = CharacterId.KIRA,
            name = "Kira",
            spiritName = "Pantulan Cermin Perak",
            weaponName = "Cermin Kecil",
            roleSummary = "HP 10000 • Bayangan Cermin & Tukar Posisi",
            ultimateName = "SERIBU CERMIN",
            ultimateDesc = "3 bayangan 10 dtk (150 HP, total maks 350 dmg)!",
            skills = listOf(
                SkillDef(1, "Pantulan", 7.0f, "1 bayangan 200 HP (maks total 80 dmg)"),
                SkillDef(2, "Tukar Tempat", 5.0f, "Tukar posisi bayangan • 100 dmg tempat lama"),
                SkillDef(3, "Pecah Kaca", 6.0f, "Ledakkan bayangan area 160 dmg")
            ),
            maxHp = 10000, damageMultiplier = 0.98f, speedMultiplier = 1.14f, jumpMultiplier = 1.12f,
            blockDamageFactor = 0.45f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF94A3B8), glowColor = Color(0xFFE2E8F0), portraitRes = R.drawable.char_sinta,
            element = "ICE",
            passiveName = "Pecahan Kaca",
            passiveDesc = "Saat bayangannya mati, pecahan melukai musuh terdekat 30 dmg."
        ),
        // 18. INKA TINTA
        CharacterDef(
            id = CharacterId.INKA,
            name = "Inka",
            spiritName = "Pelukis Kuas Hidup",
            weaponName = "Kuas Raksasa",
            roleSummary = "HP 10500 • Tembok Tinta & Serigala Gambar",
            ultimateName = "GAMBAR NAGA",
            ultimateDesc = "Naga tinta raksasa menyembur total 330 damage!",
            skills = listOf(
                SkillDef(1, "Gambar Pedang", 4.0f, "Gambar 0.5 dtk (bisa batal) • tebas 110"),
                SkillDef(2, "Gambar Tembok", 7.0f, "Tembok tinta 250 HP selama 4 dtk"),
                SkillDef(3, "Gambar Serigala", 7.0f, "Serigala tinta 200 HP 5 dtk (total 160)")
            ),
            maxHp = 10500, damageMultiplier = 1.0f, speedMultiplier = 1.08f, jumpMultiplier = 1.08f,
            blockDamageFactor = 0.45f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF1E293B), glowColor = Color(0xFF38BDF8), portraitRes = R.drawable.char_eza,
            element = "SHADOW",
            passiveName = "Tinta Basah",
            passiveDesc = "Musuh kena skill bertinta 4 dtk; serigala +10% dmg ke musuh bertinta."
        ),
        // 19. BESI MAGNET
        CharacterDef(
            id = CharacterId.BESI,
            name = "Besi",
            spiritName = "Penguasa Magnet Bengkel",
            weaponName = "Magnet & Besi Terbang",
            roleSummary = "HP 12000 • Anti Proyektil • Lambat Kuat",
            ultimateName = "HUJAN BESI",
            ultimateDesc = "Hujan besi jatuh di area besar total 320 damage!",
            skills = listOf(
                SkillDef(1, "Tarik Besi", 6.0f, "Belokkan proyektil 3 dtk • 80 dmg"),
                SkillDef(2, "Lempar Besi", 5.0f, "Besi beterbangan total 130 dmg"),
                SkillDef(3, "Badan Magnet", 7.0f, "Tempel musuh dekat lambat 50% 4 dtk • 120")
            ),
            maxHp = 12000, damageMultiplier = 1.02f, speedMultiplier = 0.88f, jumpMultiplier = 0.90f,
            blockDamageFactor = 0.35f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF475569), glowColor = Color(0xFF60A5FA), portraitRes = R.drawable.char_raka,
            element = "EARTH",
            passiveName = "Badan Besi",
            passiveDesc = "Damage proyektil ke Besi -15%; damage jarak dekat ke Besi +10%."
        ),
        // 20. PASIR GURUN
        CharacterDef(
            id = CharacterId.PASIR,
            name = "Pasir",
            spiritName = "Roh Gurun Kuno",
            weaponName = "Botol & Tangan Pasir",
            roleSummary = "HP 11000 • Buta, Tangkap & Badan Pasir",
            ultimateName = "BADAI PASIR",
            ultimateDesc = "Lambat 50% + 25 dmg/dtk selama 6 dtk (maks 300)!",
            skills = listOf(
                SkillDef(1, "Pasir Mata", 6.0f, "Musuh buta 2 dtk (serangan meleset) • 80"),
                SkillDef(2, "Tangan Pasir", 6.0f, "Tangkap musuh 1.5 dtk • 130 dmg"),
                SkillDef(3, "Badan Pasir", 7.0f, "Serangan tembus 1.5 dtk (tak bisa serang)")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 0.98f, jumpMultiplier = 0.98f,
            blockDamageFactor = 0.40f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFD4A373), glowColor = Color(0xFFFDE68A), portraitRes = R.drawable.char_bimo,
            element = "EARTH",
            passiveName = "Kulit Pasir",
            passiveDesc = "Musuh yang memukul Pasir jarak dekat lambat 15% selama 1.5 dtk."
        ),
        // 21. DALANG PENGAWAL WAYANG
        CharacterDef(
            id = CharacterId.DALANG,
            name = "Dalang",
            spiritName = "Dua Wayang Bayangan",
            weaponName = "Benang Ungu & Wayang",
            roleSummary = "HP 10000 • OP 2v2 • Kendali Pikiran",
            ultimateName = "PANGGUNG WAYANG",
            ultimateDesc = "2+ target saling serang 2.5 dtk! 1 musuh: wayang raksasa 320 dmg!",
            skills = listOf(
                SkillDef(1, "Benang Wayang", 4.0f, "90 dmg + tanda benang 6 dtk"),
                SkillDef(2, "Kendalikan", 7.0f, "Kendali musuh/makhluk 3-5 dtk (batal jika -150)"),
                SkillDef(3, "Tukar Benang", 6.0f, "Tukar tempat dgn target bertanda • 130")
            ),
            maxHp = 10000, damageMultiplier = 0.96f, speedMultiplier = 1.04f, jumpMultiplier = 1.04f,
            blockDamageFactor = 0.45f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF6B21A8), glowColor = Color(0xFFE879F9), portraitRes = R.drawable.char_eza,
            element = "SHADOW",
            passiveName = "Dua Wayang",
            passiveDesc = "2 wayang melayang otomatis menyerang musuh (15 dmg), fokus target bertanda."
        ),
        // 22. CACA GACHA SUMMONER
        CharacterDef(
            id = CharacterId.CACA,
            name = "Caca",
            spiritName = "Mesin Kapsul Gacha",
            weaponName = "Mesin Gacha Punggung",
            roleSummary = "HP 10000 • Panggil Acak 50:50 (Maks 2)",
            ultimateName = "GACHA DOBEL",
            ultimateDesc = "Panggil sampai batas 2 sekaligus secara acak murni 50:50!",
            skills = listOf(
                SkillDef(1, "Gacha Panggil", 7.0f, "Acak 50:50 karakter/monster (40% HP, 60% dmg)"),
                SkillDef(2, "Kapsul Meledak", 5.0f, "120 dmg + perisai 100 utk semua panggilan"),
                SkillDef(3, "Ganti Gacha", 7.0f, "Ganti panggilan acak baru 50:50")
            ),
            maxHp = 10000, damageMultiplier = 0.95f, speedMultiplier = 1.12f, jumpMultiplier = 1.12f,
            blockDamageFactor = 0.48f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFFACC15), glowColor = Color(0xFFFF5CA8), portraitRes = R.drawable.char_dewi,
            element = "LIGHT",
            passiveName = "Hoki",
            passiveDesc = "Saat panggilannya mati, cooldown Skill 1 berkurang 3 dtk."
        ),

        // === 8 NEW CHARACTERS: MORVA, JUSIN, SERA, DAMAR, OBITO, MADARA, KAKASHI, HASHIRAMA ===
        CharacterDef(
            id = CharacterId.MORVA,
            name = "Morva",
            spiritName = "Malaikat Maut",
            weaponName = "Sabit Kecil",
            roleSummary = "HP 10000 • Damage % Max HP • Eksekusi & Bangkit",
            ultimateName = "VONIS KEMATIAN",
            ultimateDesc = "35% Max HP (tanpa batas). Musuh ≤35% HP langsung dieksekusi mati!",
            skills = listOf(
                SkillDef(1, "Tangan Kubur", 5.0f, "20% Max HP musuh (maks 350 dmg)"),
                SkillDef(2, "Malaikat Maut", 7.0f, "2 malaikat 180 HP, 2%/hit (maks 18%)"),
                SkillDef(3, "Sedot Nyawa", 6.0f, "220 dmg ke musuh, Morva sembuh 350 HP")
            ),
            maxHp = 10000, damageMultiplier = 1.0f, speedMultiplier = 1.02f, jumpMultiplier = 1.06f,
            blockDamageFactor = 0.48f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFF1F2937), glowColor = Color(0xFFEF4444), portraitRes = R.drawable.char_sinta,
            element = "SHADOW",
            passiveName = "Bangkit Dari Kubur",
            passiveDesc = "Mati 1x bangkit 100% HP (1.5 dtk), ledak 100 dmg & lambat 40%; lalu dmg +30%, kena +25%."
        ),
        CharacterDef(
            id = CharacterId.JUSIN,
            name = "Jusin",
            spiritName = "Cermin Retak",
            weaponName = "Pecahan Cermin",
            roleSummary = "HP 11500 • Counter & Pantul 100% Damage",
            ultimateName = "CERMIN KARMA",
            ultimateDesc = "10 dtk meditasi: pantul 100% semua dmg & efek! Sembuh 20 HP/dtk.",
            skills = listOf(
                SkillDef(1, "Pecahan Cermin", 4.0f, "170 dmg (220 + mark +3 dtk jika kena mark)"),
                SkillDef(2, "Tarikan Karma", 7.0f, "Tarik musuh, 80 dmg, mark 6 dtk (dmg bagi 50/50)"),
                SkillDef(3, "Langkah Cermin", 7.0f, "Teleport + bayangan 80 dmg + perisai 180 HP")
            ),
            maxHp = 11500, damageMultiplier = 1.0f, speedMultiplier = 1.0f, jumpMultiplier = 1.04f,
            blockDamageFactor = 0.42f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFCBD5E1), glowColor = Color(0xFF38BDF8), portraitRes = R.drawable.char_sinta,
            element = "LIGHT",
            passiveName = "Pemulihan Karma",
            passiveDesc = "Kena dmg >80 pulih 50% dari dmg itu (CD 4 dtk)."
        ),
        CharacterDef(
            id = CharacterId.SERA,
            name = "Sera",
            spiritName = "Gerbang Cahaya",
            weaponName = "Lentera & Rantai",
            roleSummary = "HP 11000 • Anti Eksekusi, Segel & Hapus Summon",
            ultimateName = "RANTAI GERBANG",
            ultimateDesc = "100 dmg + stun keras 2 dtk + racun 45/dtk (6 dtk), segel & kunci summon 10 dtk!",
            skills = listOf(
                SkillDef(1, "Rantai Segel", 6.0f, "160 dmg + segel anti-sembuh & anti-chakra 7 dtk"),
                SkillDef(2, "Lentera Jiwa", 9.0f, "170 dmg + slow 50% + hapus summon (+80 HP/summon)"),
                SkillDef(3, "Kunci Kubur", 10.0f, "Mark 10 dtk: +30% dmg, matikan bangkit & Kamui")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 1.04f, jumpMultiplier = 1.06f,
            blockDamageFactor = 0.44f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFFDE047), glowColor = Color(0xFFFFFFFF), portraitRes = R.drawable.char_dewi,
            element = "LIGHT",
            passiveName = "Anti Vonis",
            passiveDesc = "Dmg % maks 100, kebal eksekusi; kena >150 dmg dapat perisai 120 HP (CD 5 dtk)."
        ),
        CharacterDef(
            id = CharacterId.DAMAR,
            name = "Damar",
            spiritName = "Rangga & Sinta",
            weaponName = "Dua Kodam",
            roleSummary = "HP 11000 • Tukar Mode Jahat (DPS) & Baik (Heal)",
            ultimateName = "DUA IBLIS BERSATU",
            ultimateDesc = "10 dtk gabung dua kodam: bakar+sedot 30%+40 HP/dtk+perisai 250+kebal CC!",
            skills = listOf(
                SkillDef(1, "Kodam Serang", 5.0f, "Jahat: 210+bakar | Baik: 140+sembuh 150 HP"),
                SkillDef(2, "Amuk / Lindung", 8.0f, "Jahat: 180+takut 2 dtk | Baik: perisai 280 HP"),
                SkillDef(3, "Ganti Kodam", 2.0f, "Tukar kodam, skill berikut +50% & kebal stun 1 dtk")
            ),
            maxHp = 11000, damageMultiplier = 1.0f, speedMultiplier = 1.08f, jumpMultiplier = 1.08f,
            blockDamageFactor = 0.44f, healPerSec = 0f, isPlayable = true,
            primaryColor = Color(0xFFDC2626), glowColor = Color(0xFFF8FAFC), portraitRes = R.drawable.char_raka,
            element = "FIRE",
            passiveName = "Dua Suara",
            passiveDesc = "Kodam pasif bantu: bakar 10/dtk (Jahat) atau sembuh 15 HP/dtk (Baik)."
        ),
        CharacterDef(
            id = CharacterId.OBITO,
            name = "Obito",
            spiritName = "Pohon Shinju",
            weaponName = "Kamui & Zetsu",
            roleSummary = "HP 11500 • Kabur Kamui 3x, Sedot Chakra & Zetsu",
            ultimateName = "POHON SHINJU",
            ultimateDesc = "7 dtk akar 50 dmg/dtk + slow 40%, sedot habis chakra jadi sembuh (maks 400 HP)!",
            skills = listOf(
                SkillDef(1, "Kamui Sedot", 5.0f, "150 dmg + sedot 40% chakra (atau 150 HP)"),
                SkillDef(2, "Zetsu Putih", 6.0f, "80 self-dmg, panggil Zetsu 150 HP (tap lagi: serap)"),
                SkillDef(3, "Bakufu Ranbu", 5.0f, "Api pusaran 180 dmg + bakar 30/dtk (3 dtk)")
            ),
            maxHp = 11500, damageMultiplier = 1.02f, speedMultiplier = 1.08f, jumpMultiplier = 1.08f,
            blockDamageFactor = 0.44f, healPerSec = 0f, isPlayable = true, isCollab = true,
            primaryColor = Color(0xFFEA580C), glowColor = Color(0xFFFF2E63), portraitRes = R.drawable.char_eza,
            element = "FIRE",
            passiveName = "Kamui Kabur",
            passiveDesc = "3x/match: stun/mati/HP<50 kabur 1.5 dtk, bersih efek, perisai 100 & +30% dmg."
        ),
        CharacterDef(
            id = CharacterId.MADARA,
            name = "Madara",
            spiritName = "Susanoo Biru",
            weaponName = "Kipas Gunbai",
            roleSummary = "HP 12500 • Sel Hashirama, Susanoo & Juubi",
            ultimateName = "JINCHURIKI JUUBI",
            ultimateDesc = "Mugen Tsukuyomi tidur 3.5 dtk + kosong chakra! Mode Juubi 12 dtk (+40% dmg, 35 HP/dtk).",
            skills = listOf(
                SkillDef(1, "Akar / Gudodama", 5.0f, "180 dmg+ikat 1.5 dtk (Juubi: 220 tembus perisai)"),
                SkillDef(2, "Kloning Kayu", 6.0f, "Kloning 250 HP, 70/hit + Susanoo kecil -40% dmg"),
                SkillDef(3, "Susanoo Biru", 6.0f, "6 dtk: dmg masuk -40%, pukulan biasa +40%")
            ),
            maxHp = 12500, damageMultiplier = 1.04f, speedMultiplier = 1.0f, jumpMultiplier = 1.04f,
            blockDamageFactor = 0.38f, healPerSec = 0f, isPlayable = true, isCollab = true,
            primaryColor = Color(0xFFB91C1C), glowColor = Color(0xFF3B82F6), portraitRes = R.drawable.char_raka,
            element = "SHADOW",
            passiveName = "Sel Hashirama",
            passiveDesc = "Chakra +2%/dtk & sembuh 12 HP/dtk terus-menerus."
        ),
        CharacterDef(
            id = CharacterId.KAKASHI,
            name = "Kakashi",
            spiritName = "Susanoo Kamui",
            weaponName = "Raikiri & Sharingan",
            roleSummary = "HP 11500 • Copy Ninja, Kamui & Upgrade 12 dtk",
            ultimateName = "SUSANOO KAKASHI",
            ultimateDesc = "Kamui Shuriken 380 dmg + slow 70%, upgrade Skill 1-3 selama 12 dtk!",
            skills = listOf(
                SkillDef(1, "Raikiri", 4.0f, "200 dmg+stun 1 dtk (Upg: 260 tembus perisai)"),
                SkillDef(2, "Anjing Ninja", 7.0f, "120 dmg+ikat 2 dtk (Upg: 180 stun keras 3 dtk)"),
                SkillDef(3, "Kamui", 7.0f, "Sedot 2.5 dtk, 180 dmg (Upg: 3.5 dtk, 250 AoE)")
            ),
            maxHp = 11500, damageMultiplier = 1.02f, speedMultiplier = 1.12f, jumpMultiplier = 1.10f,
            blockDamageFactor = 0.44f, healPerSec = 0f, isPlayable = true, isCollab = true,
            primaryColor = Color(0xFF15803D), glowColor = Color(0xFF38BDF8), portraitRes = R.drawable.char_eza,
            element = "LIGHTNING",
            passiveName = "Copy Ninja",
            passiveDesc = "Salin skill S1-S3 musuh yang dipakai ke arah Kakashi (+20% dmg)!"
        ),
        CharacterDef(
            id = CharacterId.HASHIRAMA,
            name = "Hashirama",
            spiritName = "Seribu Tangan Buddha",
            weaponName = "Mokuton Sage",
            roleSummary = "HP 12000 • Kebal Genjutsu, Penekan Juubi & Buddha",
            ultimateName = "SERIBU TANGAN BUDDHA",
            ultimateDesc = "350 dmg bertubi-tubi tembus Susanoo/perisai + Sage Mode 10 dtk!",
            skills = listOf(
                SkillDef(1, "Hutan Kayu", 6.0f, "140 dmg+ikat 1.5 dtk (Sage: 180 dmg, 2 dtk)"),
                SkillDef(2, "Naga Kayu", 7.0f, "130 dmg+sedot 20% chakra+potong mode 3 dtk!"),
                SkillDef(3, "Golem Kayu", 9.0f, "Tameng 250 HP, 60/hit (Sage: 350 HP, 80/hit)")
            ),
            maxHp = 12000, damageMultiplier = 1.03f, speedMultiplier = 1.02f, jumpMultiplier = 1.05f,
            blockDamageFactor = 0.40f, healPerSec = 0f, isPlayable = true, isCollab = true,
            primaryColor = Color(0xFF991B1B), glowColor = Color(0xFFD97706), portraitRes = R.drawable.char_bimo,
            element = "NATURE",
            passiveName = "Sel Asli & Kebal Genjutsu",
            passiveDesc = "Sembuh 20 HP/dtk, chakra +1.5%/dtk, kebal Mugen Tsukuyomi & tidur."
        ),

        // === SECRET PLAYABLE: BAYANGAN EZA (HP 1200) ===
        CharacterDef(
            id = CharacterId.BAYANGAN_EZA,
            name = "Bayangan Eza",
            spiritName = "Serigala Hampa",
            weaponName = "Cakar Hampa",
            roleSummary = "RAHASIA • HP 12000 • Cerminan Gelap Eza",
            ultimateName = "BERLUTUT! (HITAM)",
            ultimateDesc = "Versi gelap BERLUTUT! mengikat musuh dengan rantai kehampaan!",
            skills = listOf(
                SkillDef(1, "Cakar Hampa", 3.5f, "3 tebasan bayangan hitam pekat"),
                SkillDef(2, "Langkah Hampa", 5.5f, "Teleport hitam + efek slow 50%"),
                SkillDef(3, "Bola Gelap", 7.0f, "3 bola roh gelap meledak")
            ),
            maxHp = 12000, damageMultiplier = 1.0f, speedMultiplier = 1.12f, jumpMultiplier = 1.06f,
            blockDamageFactor = 0.42f, healPerSec = 0f, isPlayable = true, isSecret = true,
            primaryColor = Color(0xFF1E1B4B), glowColor = Color(0xFFC084FC), portraitRes = R.drawable.char_eza,
            element = "SHADOW",
            passiveName = "Langkah Petir",
            passiveDesc = "Tiap skill kena musuh, kecepatan naik 10% selama 2 dtk (maks 2 tumpuk)."
        ),

        // === MONSTERS & SECRET PLAYABLE BOSS (HP 1200 when played, 3000 as Boss!) ===
        CharacterDef(
            CharacterId.KECOA_RAKSASA, "Kecoa Raksasa", "Monster Selokan", "Cakar", "Kecil, cepat, suka melompat",
            "SERBUAN SAYAP", "Menerjang sambil terbang rendah!", emptyList(),
            500, 0.72f, 1.25f, 1.20f, 0.6f, 0f, false, Color(0xFF7F5539), Color(0xFFB08968), R.drawable.char_raka,
            element = "NATURE"
        ),
        CharacterDef(
            CharacterId.TIKUS_GOT, "Tikus Got", "Monster Bawah Tanah", "Cakar", "Serangan beruntun cepat",
            "GIGITAN BERUNTUN", "Menyerang liar tanpa henti!", emptyList(),
            750, 0.80f, 1.18f, 1.1f, 0.55f, 0f, false, Color(0xFF6B705C), Color(0xFFA5A58D), R.drawable.char_bimo,
            element = "POISON"
        ),
        CharacterDef(
            CharacterId.GOLEM_BATU, "Golem Batu", "Monster Penjaga", "Tinju Batu", "Lambat, HP tebal, pukulan berat",
            "HANTAMAN BUMI", "Menghantam lantai dengan tinju batu!", emptyList(),
            1650, 1.10f, 0.68f, 0.7f, 0.38f, 0f, false, Color(0xFF7C8594), Color(0xFFB8C0CC), R.drawable.char_sinta,
            element = "EARTH"
        ),
        CharacterDef(
            CharacterId.KUNTILANAK_SEKOLAH, "Kuntilanak Sekolah", "Roh Koridor Malam", "Cakar", "Teleport ke belakang",
            "HIHIHI... TERKAM!", "Menghilang dan muncul di belakangmu!", emptyList(),
            1000, 0.95f, 1.08f, 1.12f, 0.5f, 0f, false, Color(0xFFE0FBFC), Color(0xFF98F5E1), R.drawable.char_sinta,
            element = "ICE"
        ),
        CharacterDef(
            CharacterId.POCONG_KANTIN, "Pocong Kantin", "Roh Lapar", "Kafan", "Lompat-lompat & nabrak",
            "TUBRUKAN KAFAN", "Melompat tinggi lalu menabrak keras!", emptyList(),
            1150, 0.98f, 0.92f, 1.32f, 0.5f, 0f, false, Color(0xFFD8D0C5), Color(0xFFFFD166), R.drawable.char_dewi,
            element = "SHADOW"
        ),
        CharacterDef(
            CharacterId.KEPALA_SEKOLAH_IBLIS, "Kepala Sekolah Iblis", "BOSS Juara Bertahan", "Tangan Iblis",
            "RAHASIA • HP 12000 (Bos: 3000 Fase 1-3)",
            "SKORSING NERAKA!", "Meledakkan arena dengan api iblis raksasa!",
            listOf(
                SkillDef(1, "Tangan Iblis", 3.8f, "Tebasan api merah jarak menengah"),
                SkillDef(2, "Api Skorsing", 5.8f, "Semburan api + bakar musuh"),
                SkillDef(3, "Aura Murka", 7.0f, "Ledakan gelombang merah besar")
            ),
            maxHp = 12000, damageMultiplier = 1.05f, speedMultiplier = 0.96f, jumpMultiplier = 1.05f,
            blockDamageFactor = 0.42f, healPerSec = 0f, isPlayable = true, isSecret = true,
            primaryColor = BossCrimson, glowColor = EzaMagentaRift, portraitRes = R.drawable.char_eza,
            element = "FIRE",
            passiveName = "Aura Penguasa",
            passiveDesc = "Musuh terkena skillnya terbakar ringan 5 dmg/dtk 2 dtk."
        )
    )

    // BAGIAN 7: 10-Chapter Story Mode
    val storyStages: List<StoryStageDef> get() = StoryDialogData.chapters

    val playableCharacters: List<CharacterDef> get() = characters.filter { it.isPlayable }

    val selectableRegularCharacters: List<CharacterDef> get() = characters.filter { it.isPlayable && !it.isSecret }

    fun getCharacter(id: CharacterId): CharacterDef = characters.first { it.id == id }

    val arenas: List<ArenaDef> = listOf(
        ArenaDef(ArenaId.SEKOLAH, "Arena Sekolah", "Halaman utama dengan tiang bendera", 1, false, R.drawable.arena_sekolah),
        ArenaDef(ArenaId.KANTIN, "Arena Kantin", "Meja & kursi bisa hancur saat tarung!", 1, true, R.drawable.arena_kantin),
        ArenaDef(ArenaId.ATAP, "Arena Atap", "Langit sore dramatis, arena final", 2, false, R.drawable.arena_atap),
        ArenaDef(ArenaId.GOR, "Arena GOR", "Gelanggang olahraga & lantai kayu", 3, false, R.drawable.arena_gor),
        ArenaDef(ArenaId.KOTA, "Arena Kota", "Atap pencakar langit malam neon", 4, false, R.drawable.arena_kota)
    )

    fun getArena(id: ArenaId): ArenaDef = arenas.first { it.id == id }

    // Default skins + Gacha skins + Permanent coin skins + Achievement skins (Bagian 8)
    val skins: List<SkinDef> = listOf(
        // Playable defaults (gratis)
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
        SkinDef("bayangan_eza_default", CharacterId.BAYANGAN_EZA, "Bayangan Asli", SkinRarity.ELITE, Color(0xFF1E1B4B), Color(0xFFC084FC), Color(0xFFFF2E93), isDefault = true),

        // Monster defaults
        SkinDef("kecoa_default", CharacterId.KECOA_RAKSASA, "Kecoa", SkinRarity.COMMON, Color(0xFF9C6644), Color(0xFF582F0E), Color(0xFFFFB703), isDefault = true),
        SkinDef("tikus_default", CharacterId.TIKUS_GOT, "Tikus", SkinRarity.COMMON, Color(0xFF8D99AE), Color(0xFF2B2D42), Color(0xFFFF4D6D), isDefault = true),
        SkinDef("golem_default", CharacterId.GOLEM_BATU, "Golem", SkinRarity.COMMON, Color(0xFF94A3B8), Color(0xFF475569), Color(0xFFC77DFF), isDefault = true),
        SkinDef("kunti_default", CharacterId.KUNTILANAK_SEKOLAH, "Kuntilanak", SkinRarity.COMMON, Color(0xFFA8DADC), Color(0xFFE0FBFC), Color(0xFFFF2E63), isDefault = true),
        SkinDef("pocong_default", CharacterId.POCONG_KANTIN, "Pocong", SkinRarity.COMMON, Color(0xFFDEDBD2), Color(0xFFB0A899), Color(0xFFFFD166), isDefault = true),
        SkinDef("boss_default", CharacterId.KEPALA_SEKOLAH_IBLIS, "Kepsek Iblis", SkinRarity.ELITE, BossCrimson, Color(0xFF7A0026), Color(0xFFFFC300), isDefault = true),

        // === EZA (includes Eza Bayangan!) ===
        SkinDef("eza_bayangan", CharacterId.EZA, "Eza Bayangan", SkinRarity.EPIC, Color(0xFF1E1B4B), Color(0xFFC084FC), Color(0xFFE9D5FF), Color(0xFF6B21A8), unlockPriceCoins = 1200, achievementLabel = "Beli 1200 Koin / Gacha"),
        SkinDef("eza_langka", CharacterId.EZA, "Eza Kabut Perak", SkinRarity.RARE, Color(0xFF836FFF), Color(0xFFB8C0FF), Color(0xFFE0E7FF), Color(0xFFB8C0FF), unlockPriceCoins = 800),
        SkinDef("eza_epik", CharacterId.EZA, "Eza Gerhana Pink", SkinRarity.EPIC, Color(0xFFFF2E93), Color(0xFF9D4EDD), Color(0xFFFFD6EC), Color(0xFFFF85C0)),
        SkinDef("eza_elite", CharacterId.EZA, "Eza Kaisar Bayangan", SkinRarity.ELITE, Color(0xFFC724FF), Color(0xFF480CA8), Color(0xFFFFE5FF), Color(0xFFFFC93C), achievementLabel = "Pencapaian / Gacha"),

        // === RAKA (includes Raka Es Biru!) ===
        SkinDef("raka_es_biru", CharacterId.RAKA, "Raka Es Biru", SkinRarity.EPIC, Color(0xFF00BBF9), Color(0xFF0077B6), Color(0xFFE0FBFC), Color(0xFF90E0EF), unlockPriceCoins = 1200),
        SkinDef("raka_langka", CharacterId.RAKA, "Raka Bara Senja", SkinRarity.RARE, Color(0xFFFF6B35), Color(0xFFC84B1C), Color(0xFFFFE5B4), Color(0xFFFFB703), unlockPriceCoins = 800),
        SkinDef("raka_elite", CharacterId.RAKA, "Raka Kaisar Naga", SkinRarity.ELITE, Color(0xFFFF1E56), Color(0xFFFFAC41), Color(0xFFFFF3B0), Color(0xFFFFC93C), achievementLabel = "Pencapaian / Gacha"),

        // === SINTA (includes Sinta Badai!) ===
        SkinDef("sinta_badai", CharacterId.SINTA, "Sinta Badai", SkinRarity.EPIC, Color(0xFF3A86FF), Color(0xFF00F5D4), Color(0xFFFFFFFF), Color(0xFF93C5FD), unlockPriceCoins = 1200),
        SkinDef("sinta_langka", CharacterId.SINTA, "Sinta Embun Tosca", SkinRarity.RARE, Color(0xFF2EC4B6), Color(0xFF0F8B8D), Color(0xFFCBF3F0), Color(0xFF72EFDD), unlockPriceCoins = 800),
        SkinDef("sinta_elite", CharacterId.SINTA, "Sinta Ratu Samudra", SkinRarity.ELITE, Color(0xFF0284C7), Color(0xFF67E8F9), Color(0xFFFFFFFF), Color(0xFFFFC93C), achievementLabel = "Pencapaian / Gacha"),

        // === BIMO (includes Bimo Musim Gugur!) ===
        SkinDef("bimo_musim_gugur", CharacterId.BIMO, "Bimo Musim Gugur", SkinRarity.EPIC, Color(0xFFEA580C), Color(0xFFFACC15), Color(0xFFFEF3C7), Color(0xFFFB923C), unlockPriceCoins = 1200),
        SkinDef("bimo_langka", CharacterId.BIMO, "Bimo Daun Emas", SkinRarity.RARE, Color(0xFF70E000), Color(0xFF38B000), Color(0xFFE9FF70), Color(0xFFCCFF33), unlockPriceCoins = 800),
        SkinDef("bimo_elite", CharacterId.BIMO, "Bimo Raja Rimba", SkinRarity.ELITE, Color(0xFF10B981), Color(0xFFFFD166), Color(0xFFFEFAE0), Color(0xFFFFC93C), achievementLabel = "Pencapaian / Gacha"),

        // === DEWI ===
        SkinDef("dewi_langka", CharacterId.DEWI, "Dewi Kilat Jingga", SkinRarity.RARE, Color(0xFFFFA62B), Color(0xFFC97A00), Color(0xFFFFF3B0), Color(0xFFFFE169), unlockPriceCoins = 800),
        SkinDef("dewi_epik", CharacterId.DEWI, "Dewi Petir Putih", SkinRarity.EPIC, Color(0xFFE0FAFF), Color(0xFF90E0EF), Color(0xFFFFFFFF), Color(0xFFBDE0FE), unlockPriceCoins = 1200),
        SkinDef("dewi_elite", CharacterId.DEWI, "Dewi Halintar", SkinRarity.ELITE, Color(0xFFFFE600), Color(0xFFFF006E), Color(0xFFFFFFFF), Color(0xFFFFC93C)),

        // === TANIA ===
        SkinDef("tania_langka", CharacterId.TANIA, "Tania Rawa Lumut", SkinRarity.RARE, Color(0xFF84CC16), Color(0xFF365314), Color(0xFFECFCCB), Color(0xFFA3E635), unlockPriceCoins = 800),
        SkinDef("tania_epik", CharacterId.TANIA, "Tania Kobra Neon", SkinRarity.EPIC, Color(0xFFC026D3), Color(0xFF4ADE80), Color(0xFFFAE8FF), Color(0xFF86EFAC), unlockPriceCoins = 1200),
        SkinDef("tania_elite", CharacterId.TANIA, "Tania Ratu Viper", SkinRarity.ELITE, Color(0xFF22C55E), Color(0xFFD946EF), Color(0xFFFFFFFF), Color(0xFFFFC93C)),

        // === GILANG (includes Gilang Ninja!) ===
        SkinDef("gilang_ninja", CharacterId.GILANG, "Gilang Ninja", SkinRarity.EPIC, Color(0xFF0F172A), Color(0xFF2DD4BF), Color(0xFFFFFFFF), Color(0xFF99F6E4), unlockPriceCoins = 1200),
        SkinDef("gilang_langka", CharacterId.GILANG, "Gilang Angin Utara", SkinRarity.RARE, Color(0xFF2DD4BF), Color(0xFF0F766E), Color(0xFFCCFBF1), Color(0xFF99F6E4), unlockPriceCoins = 800),
        SkinDef("gilang_elite", CharacterId.GILANG, "Gilang Harimau Dewa", SkinRarity.ELITE, Color(0xFF00F5D4), Color(0xFFFFC93C), Color(0xFFFFFFFF), Color(0xFFFFC93C)),

        // === NADIA (includes Nadia Api!) ===
        SkinDef("nadia_api", CharacterId.NADIA, "Nadia Api", SkinRarity.EPIC, Color(0xFFFF4D00), Color(0xFFFACC15), Color(0xFFFFF7ED), Color(0xFFFB923C), unlockPriceCoins = 1200),
        SkinDef("nadia_langka", CharacterId.NADIA, "Nadia Salju Muda", SkinRarity.RARE, Color(0xFF7DD3FC), Color(0xFF0284C7), Color(0xFFF0F9FF), Color(0xFFBAE6FD), unlockPriceCoins = 800),
        SkinDef("nadia_elite", CharacterId.NADIA, "Nadia Permaisuri Es", SkinRarity.ELITE, Color(0xFF38BDF8), Color(0xFFFFFFFF), Color(0xFFFFE5B4), Color(0xFFFFC93C)),

        // === FAJAR ===
        SkinDef("fajar_langka", CharacterId.FAJAR, "Fajar Mentari Pagi", SkinRarity.RARE, Color(0xFFFBBF24), Color(0xFFB45309), Color(0xFFFFFBEB), Color(0xFFFDE68A), unlockPriceCoins = 800),
        SkinDef("fajar_epik", CharacterId.FAJAR, "Fajar Cahaya Perak", SkinRarity.EPIC, Color(0xFFE2E8F0), Color(0xFFFACC15), Color(0xFFFFFFFF), Color(0xFFFEF08A), unlockPriceCoins = 1200),
        SkinDef("fajar_elite", CharacterId.FAJAR, "Fajar Ksatria Surga", SkinRarity.ELITE, Color(0xFFFFEA00), Color(0xFFFFFFFF), Color(0xFFFFF3B0), Color(0xFFFFC93C)),

        // === KIAN (includes Kian Emas!) ===
        SkinDef("kian_emas", CharacterId.KIAN, "Kian Emas", SkinRarity.ELITE, Color(0xFFFFC93C), Color(0xFFFF9F1C), Color(0xFFFFFFFF), Color(0xFFFEF08A), unlockPriceCoins = 1800, achievementLabel = "Beli 1800 Koin / Gacha"),
        SkinDef("kian_langka", CharacterId.KIAN, "Kian Granit Merah", SkinRarity.RARE, Color(0xFFDC2626), Color(0xFF7F1D1D), Color(0xFFFECACA), Color(0xFFF87171), unlockPriceCoins = 800),
        SkinDef("kian_epik", CharacterId.KIAN, "Kian Magma Hitam", SkinRarity.EPIC, Color(0xFFFF5A1F), Color(0xFF1F2937), Color(0xFFFDE047), Color(0xFFFB923C)),

        // === NARUTO ===
        SkinDef("naruto_langka", CharacterId.NARUTO, "Naruto Sage Mode", SkinRarity.RARE, Color(0xFFFF5500), Color(0xFFB91C1C), Color(0xFFFACC15), Color(0xFFFDE047), unlockPriceCoins = 800),
        SkinDef("naruto_epik", CharacterId.NARUTO, "Naruto Mode Kurama", SkinRarity.EPIC, Color(0xFFFFB703), Color(0xFFFF6D00), Color(0xFFFFFFFF), Color(0xFFFEF08A), unlockPriceCoins = 1200),
        SkinDef("naruto_elite", CharacterId.NARUTO, "Naruto Rikudou", SkinRarity.ELITE, Color(0xFFFFE600), Color(0xFF38BDF8), Color(0xFFFFFFFF), Color(0xFFFFC93C)),

        // === SASUKE ===
        SkinDef("sasuke_langka", CharacterId.SASUKE, "Sasuke Akatsuki", SkinRarity.RARE, Color(0xFFEF4444), Color(0xFF111827), Color(0xFFFF2E63), Color(0xFFFCA5A5), unlockPriceCoins = 800),
        SkinDef("sasuke_epik", CharacterId.SASUKE, "Sasuke Rinnegan", SkinRarity.EPIC, Color(0xFFC084FC), Color(0xFF3B82F6), Color(0xFFE9D5FF), Color(0xFF93C5FD), unlockPriceCoins = 1200),
        SkinDef("sasuke_elite", CharacterId.SASUKE, "Sasuke Dewa Susanoo", SkinRarity.ELITE, Color(0xFF7C3AED), Color(0xFF00F5D4), Color(0xFFFF2E63), Color(0xFFFFC93C)),

        // === SAKURA (includes Sakura Musim Dingin!) ===
        SkinDef("sakura_musim_dingin", CharacterId.SAKURA, "Sakura Musim Dingin", SkinRarity.EPIC, Color(0xFF7DD3FC), Color(0xFFF472B6), Color(0xFFFFFFFF), Color(0xFFBAE6FD), unlockPriceCoins = 1200),
        SkinDef("sakura_langka", CharacterId.SAKURA, "Sakura Kelopak Merah", SkinRarity.RARE, Color(0xFFF43F5E), Color(0xFFFFCBD6), Color(0xFF86EFAC), Color(0xFFFDA4AF), unlockPriceCoins = 800),
        SkinDef("sakura_elite", CharacterId.SAKURA, "Sakura Dewi Byakugo", SkinRarity.ELITE, Color(0xFFFF2E93), Color(0xFF00F5D4), Color(0xFFFFFFFF), Color(0xFFFFC93C)),

        // === 9 NEW CHARACTERS: Biasa + Coin Skin + Achievement Skin ===
        SkinDef("luna_default", CharacterId.LUNA, "Luna Asli", SkinRarity.COMMON, Color(0xFF7C3AED), Color(0xFF1E1B4B), Color(0xFFE9D5FF), isDefault = true),
        SkinDef("luna_bintang", CharacterId.LUNA, "Luna Malam Bintang", SkinRarity.RARE, Color(0xFF3B82F6), Color(0xFF0F172A), Color(0xFFFDE047), Color(0xFF93C5FD), unlockPriceCoins = 900),
        SkinDef("luna_gerhana", CharacterId.LUNA, "Luna Ratu Gerhana", SkinRarity.ELITE, Color(0xFFD946EF), Color(0xFF09090B), Color(0xFFFFFFFF), Color(0xFFFACC15), achievementLabel = "Menang 25x / Gacha"),

        SkinDef("tiko_default", CharacterId.TIKO, "Tiko Asli", SkinRarity.COMMON, Color(0xFFD97706), Color(0xFF78350F), Color(0xFFFEF08A), isDefault = true),
        SkinDef("tiko_perak", CharacterId.TIKO, "Tiko Jam Perak", SkinRarity.RARE, Color(0xFF94A3B8), Color(0xFF1E293B), Color(0xFFE0F2FE), Color(0xFFCBD5E1), unlockPriceCoins = 900),
        SkinDef("tiko_kronos", CharacterId.TIKO, "Tiko Raja Waktu", SkinRarity.ELITE, Color(0xFFFACC15), Color(0xFF4C1D95), Color(0xFFFFFFFF), Color(0xFFC084FC), achievementLabel = "Menang Boss Rush / Gacha"),

        SkinDef("melodi_default", CharacterId.MELODI, "Melodi Asli", SkinRarity.COMMON, Color(0xFFF472B6), Color(0xFFBE185D), Color(0xFFFFFFFF), isDefault = true),
        SkinDef("melodi_neon", CharacterId.MELODI, "Melodi Konser Neon", SkinRarity.RARE, Color(0xFF00F5D4), Color(0xFF9333EA), Color(0xFFFDE047), Color(0xFF38BDF8), unlockPriceCoins = 900),
        SkinDef("melodi_bintang", CharacterId.MELODI, "Melodi Diva Emas", SkinRarity.ELITE, Color(0xFFFFC93C), Color(0xFFEC4899), Color(0xFFFFFFFF), Color(0xFFFDE047), achievementLabel = "Combo 20x / Gacha"),

        SkinDef("kira_default", CharacterId.KIRA, "Kira Asli", SkinRarity.COMMON, Color(0xFF94A3B8), Color(0xFF334155), Color(0xFFE0F2FE), isDefault = true),
        SkinDef("kira_kristal", CharacterId.KIRA, "Kira Kristal Biru", SkinRarity.RARE, Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFFFFFFFF), Color(0xFFBAE6FD), unlockPriceCoins = 900),
        SkinDef("kira_prisma", CharacterId.KIRA, "Kira Prisma Agung", SkinRarity.ELITE, Color(0xFFC084FC), Color(0xFFE2E8F0), Color(0xFFFACC15), Color(0xFF67E8F9), achievementLabel = "Tamat Cerita Bab 10 / Gacha"),

        SkinDef("inka_default", CharacterId.INKA, "Inka Asli", SkinRarity.COMMON, Color(0xFF38BDF8), Color(0xFF0F172A), Color(0xFFFFFFFF), isDefault = true),
        SkinDef("inka_emas", CharacterId.INKA, "Inka Tinta Emas", SkinRarity.RARE, Color(0xFFFACC15), Color(0xFF1E1B4B), Color(0xFFFEF08A), Color(0xFFFB923C), unlockPriceCoins = 900),
        SkinDef("inka_merah", CharacterId.INKA, "Inka Kuas Naga", SkinRarity.ELITE, Color(0xFFFF3B4E), Color(0xFF09090B), Color(0xFFFACC15), Color(0xFFFB7185), achievementLabel = "50 Monster KO / Gacha"),

        SkinDef("besi_default", CharacterId.BESI, "Besi Asli", SkinRarity.COMMON, Color(0xFF60A5FA), Color(0xFF334155), Color(0xFFE2E8F0), isDefault = true),
        SkinDef("besi_tembaga", CharacterId.BESI, "Besi Tembaga", SkinRarity.RARE, Color(0xFFEA580C), Color(0xFF451A03), Color(0xFFFDE68A), Color(0xFFFB923C), unlockPriceCoins = 900),
        SkinDef("besi_titanium", CharacterId.BESI, "Besi Titanium", SkinRarity.ELITE, Color(0xFF00F5D4), Color(0xFF0F172A), Color(0xFFFFFFFF), Color(0xFF38BDF8), achievementLabel = "Juara Turnamen / Gacha"),

        SkinDef("pasir_default", CharacterId.PASIR, "Pasir Asli", SkinRarity.COMMON, Color(0xFFD4A373), Color(0xFF78350F), Color(0xFFFEF3C7), isDefault = true),
        SkinDef("pasir_hitam", CharacterId.PASIR, "Pasir Vulkanik", SkinRarity.RARE, Color(0xFF52525B), Color(0xFF09090B), Color(0xFFFF5A1F), Color(0xFFFB923C), unlockPriceCoins = 900),
        SkinDef("pasir_firaun", CharacterId.PASIR, "Pasir Firaun Emas", SkinRarity.ELITE, Color(0xFFFACC15), Color(0xFF1E3A8A), Color(0xFFFFFFFF), Color(0xFFFDE047), achievementLabel = "Survival Gelombang 10 / Gacha"),

        SkinDef("dalang_default", CharacterId.DALANG, "Dalang Asli", SkinRarity.COMMON, Color(0xFFA855F7), Color(0xFF2E1065), Color(0xFFF0ABFC), isDefault = true),
        SkinDef("dalang_jawa", CharacterId.DALANG, "Dalang Emas Hitam", SkinRarity.RARE, Color(0xFFFACC15), Color(0xFF111827), Color(0xFFFF2E63), Color(0xFFFDE047), unlockPriceCoins = 1000),
        SkinDef("dalang_sultan", CharacterId.DALANG, "Dalang Wayang Agung", SkinRarity.ELITE, Color(0xFFD946EF), Color(0xFF0F172A), Color(0xFFFACC15), Color(0xFF67E8F9), achievementLabel = "Menang 2v2 10x / Gacha"),

        SkinDef("caca_default", CharacterId.CACA, "Caca Asli", SkinRarity.COMMON, Color(0xFFFACC15), Color(0xFFFF5CA8), Color(0xFFFFFFFF), isDefault = true),
        SkinDef("caca_pelangi", CharacterId.CACA, "Caca Kapsul Pelangi", SkinRarity.RARE, Color(0xFF38BDF8), Color(0xFFEC4899), Color(0xFFFDE047), Color(0xFF4ADE80), unlockPriceCoins = 900),
        SkinDef("caca_jackpot", CharacterId.CACA, "Caca Jackpot Emas", SkinRarity.ELITE, Color(0xFFFFD600), Color(0xFF9333EA), Color(0xFFFFFFFF), Color(0xFFFF2E93), achievementLabel = "Gacha 10x / Pencapaian"),

        // === 8 NEW CHARACTERS SKINS: Biasa + Skin Koin + Skin Pencapaian ===
        SkinDef("morva_default", CharacterId.MORVA, "Morva Asli", SkinRarity.COMMON, Color(0xFF334155), Color(0xFFEF4444), Color(0xFFFCA5A5), isDefault = true),
        SkinDef("morva_darah", CharacterId.MORVA, "Morva Bulan Darah", SkinRarity.RARE, Color(0xFF991B1B), Color(0xFF09090B), Color(0xFFFF2E63), Color(0xFFF87171), unlockPriceCoins = 1000),
        SkinDef("morva_ratu", CharacterId.MORVA, "Morva Ratu Kubur", SkinRarity.ELITE, Color(0xFF9333EA), Color(0xFF00F5D4), Color(0xFFFFFFFF), Color(0xFFE879F9), achievementLabel = "Menang 20x / Gacha"),

        SkinDef("jusin_default", CharacterId.JUSIN, "Jusin Asli", SkinRarity.COMMON, Color(0xFFCBD5E1), Color(0xFF38BDF8), Color(0xFFFFFFFF), isDefault = true),
        SkinDef("jusin_emas", CharacterId.JUSIN, "Jusin Cermin Emas", SkinRarity.RARE, Color(0xFFFACC15), Color(0xFF1E293B), Color(0xFFFFFFFF), Color(0xFFFDE047), unlockPriceCoins = 1000),
        SkinDef("jusin_hampa", CharacterId.JUSIN, "Jusin Karma Agung", SkinRarity.ELITE, Color(0xFF00F5D4), Color(0xFF4C1D95), Color(0xFFFFFFFF), Color(0xFFC084FC), achievementLabel = "Combo 15x / Gacha"),

        SkinDef("sera_default", CharacterId.SERA, "Sera Asli", SkinRarity.COMMON, Color(0xFFFDE047), Color(0xFFFFFFFF), Color(0xFFFFFBEB), isDefault = true),
        SkinDef("sera_biru", CharacterId.SERA, "Sera Lentera Biru", SkinRarity.RARE, Color(0xFF38BDF8), Color(0xFF0F172A), Color(0xFFFFFFFF), Color(0xFF7DD3FC), unlockPriceCoins = 1000),
        SkinDef("sera_seraph", CharacterId.SERA, "Sera Malaikat Cahaya", SkinRarity.ELITE, Color(0xFFFFC93C), Color(0xFFFF2E93), Color(0xFFFFFFFF), Color(0xFFFEF08A), achievementLabel = "Juara Turnamen / Gacha"),

        SkinDef("damar_default", CharacterId.DAMAR, "Damar Asli", SkinRarity.COMMON, Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFFFACC15), isDefault = true),
        SkinDef("damar_ungu", CharacterId.DAMAR, "Damar Hoodie Neon", SkinRarity.RARE, Color(0xFFA855F7), Color(0xFF00F5D4), Color(0xFFFFFFFF), Color(0xFFE879F9), unlockPriceCoins = 1000),
        SkinDef("damar_raja", CharacterId.DAMAR, "Damar Raja Dua Jiwa", SkinRarity.ELITE, Color(0xFFFF3B4E), Color(0xFFFFEA00), Color(0xFFFFFFFF), Color(0xFF38BDF8), achievementLabel = "Survival Gelombang 8 / Gacha"),

        SkinDef("obito_default", CharacterId.OBITO, "Obito Asli", SkinRarity.COMMON, Color(0xFFEA580C), Color(0xFF111827), Color(0xFFFF2E63), isDefault = true),
        SkinDef("obito_putih", CharacterId.OBITO, "Obito Topeng Putih", SkinRarity.RARE, Color(0xFFE2E8F0), Color(0xFF7C3AED), Color(0xFFFF2E63), Color(0xFFC084FC), unlockPriceCoins = 1200),
        SkinDef("obito_juubi", CharacterId.OBITO, "Obito Rikudo", SkinRarity.ELITE, Color(0xFFF8FAFC), Color(0xFF09090B), Color(0xFFFACC15), Color(0xFF38BDF8), achievementLabel = "Tamat Cerita Bab 10 / Gacha"),

        SkinDef("madara_default", CharacterId.MADARA, "Madara Asli", SkinRarity.COMMON, Color(0xFFB91C1C), Color(0xFF3B82F6), Color(0xFFC084FC), isDefault = true),
        SkinDef("madara_edo", CharacterId.MADARA, "Madara Edo Tensei", SkinRarity.RARE, Color(0xFF475569), Color(0xFF9333EA), Color(0xFFC084FC), Color(0xFF60A5FA), unlockPriceCoins = 1200),
        SkinDef("madara_rikudo", CharacterId.MADARA, "Madara Dewa Bulan", SkinRarity.ELITE, Color(0xFFFFFFFF), Color(0xFFFF2E63), Color(0xFFFACC15), Color(0xFF38BDF8), achievementLabel = "Menang Boss Rush / Gacha"),

        SkinDef("kakashi_default", CharacterId.KAKASHI, "Kakashi Asli", SkinRarity.COMMON, Color(0xFF15803D), Color(0xFF38BDF8), Color(0xFFFF2E63), isDefault = true),
        SkinDef("kakashi_anbu", CharacterId.KAKASHI, "Kakashi ANBU", SkinRarity.RARE, Color(0xFFE2E8F0), Color(0xFFEF4444), Color(0xFFFF2E63), Color(0xFF94A3B8), unlockPriceCoins = 1200),
        SkinDef("kakashi_hokage", CharacterId.KAKASHI, "Kakashi Hokage VI", SkinRarity.ELITE, Color(0xFF00F5D4), Color(0xFFFFFFFF), Color(0xFFFF2E63), Color(0xFFFACC15), achievementLabel = "Menang 25x / Gacha"),

        SkinDef("hashirama_default", CharacterId.HASHIRAMA, "Hashirama Asli", SkinRarity.COMMON, Color(0xFF991B1B), Color(0xFF16A34A), Color(0xFFFACC15), isDefault = true),
        SkinDef("hashirama_emas", CharacterId.HASHIRAMA, "Hashirama Sage Emas", SkinRarity.RARE, Color(0xFFD97706), Color(0xFF15803D), Color(0xFFFDE047), Color(0xFF4ADE80), unlockPriceCoins = 1200),
        SkinDef("hashirama_dewa", CharacterId.HASHIRAMA, "Hashirama Dewa Shinobi", SkinRarity.ELITE, Color(0xFF10B981), Color(0xFFFFC93C), Color(0xFFFFFFFF), Color(0xFF86EFAC), achievementLabel = "Juara Turnamen 3x / Gacha"),

        // === SECRET CHAR SKINS ===
        SkinDef("bayangan_eza_ungu", CharacterId.BAYANGAN_EZA, "Bayangan Ungu Gelap", SkinRarity.ELITE, Color(0xFF7C3AED), Color(0xFF09090B), Color(0xFFFF2E93), Color(0xFFA855F7), unlockPriceCoins = 1500),
        SkinDef("boss_emas", CharacterId.KEPALA_SEKOLAH_IBLIS, "Kepsek Neraka Emas", SkinRarity.ELITE, Color(0xFFFF9F1C), Color(0xFF7A0026), Color(0xFFFFFFFF), Color(0xFFFFEA00), unlockPriceCoins = 1500)
    )

    data class FusionInfo(
        val name: String,
        val tag: String,
        val skill3Name: String,
        val color1: Color,
        val color2: Color
    )

    fun buildFusionInfo(c1: CharacterId, c2: CharacterId): FusionInfo {
        val pair = setOf(c1, c2)
        val def1 = getCharacter(c1)
        val def2 = getCharacter(c2)
        return when {
            pair == setOf(CharacterId.NARUTO, CharacterId.SASUKE) ->
                FusionInfo("NARUKE (KURAMA SUSANOO)", "NARUTO_SASUKE", "Rasengan Amaterasu", Color(0xFFFFB703), Color(0xFF9333EA))
            pair == setOf(CharacterId.RAKA, CharacterId.SINTA) ->
                FusionInfo("RASINTA (UAP PANAS)", "RAKA_SINTA", "Ledakan Uap Panas", Color(0xFFFF3B4E), Color(0xFF38BDF8))
            pair == setOf(CharacterId.NADIA, CharacterId.EZA) ->
                FusionInfo("NAEZA (PETIR ES)", "NADIA_EZA", "Badai Petir Es", Color(0xFF38BDF8), Color(0xFF9333EA))
            pair == setOf(CharacterId.DALANG, CharacterId.CACA) ->
                FusionInfo("DALCA (WAYANG GACHA)", "DALANG_CACA", "Gacha Wayang 50:50", Color(0xFFA855F7), Color(0xFFFACC15))
            pair == setOf(CharacterId.KIRA, CharacterId.INKA) ->
                FusionInfo("KIRINKA (CERMIN TINTA)", "KIRA_INKA", "Bayangan Cermin Tinta", Color(0xFF94A3B8), Color(0xFF38BDF8))
            pair == setOf(CharacterId.MADARA, CharacterId.HASHIRAMA) ->
                FusionInfo("MADARAMA (BUDDHA JUUBI)", "MADARA_HASHIRAMA", "Susanoo Buddha", Color(0xFF3B82F6), Color(0xFF16A34A))
            pair == setOf(CharacterId.OBITO, CharacterId.KAKASHI) ->
                FusionInfo("OBIKASHI (DUAL KAMUI)", "OBITO_KAKASHI", "Raikiri Kamui Ganda", Color(0xFFEA580C), Color(0xFF38BDF8))
            pair == setOf(CharacterId.MORVA, CharacterId.SERA) ->
                FusionInfo("MOSERA (VONIS CAHAYA)", "MORVA_SERA", "Rantai Malaikat Maut", Color(0xFFEF4444), Color(0xFFFDE047))
            else -> {
                val n1 = def1.name.take(3).uppercase()
                val n2 = def2.name.takeLast(3).uppercase()
                FusionInfo("$n1$n2 FUSION", "AUTO", "Gabungan ${def1.element}", def1.primaryColor, def2.primaryColor)
            }
        }
    }

    val gachaPool: List<SkinDef>
        get() = skins.filter { !it.isDefault && !it.characterId.isMonster && !it.characterId.isSecretPlayable }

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
        val others = selectableRegularCharacters.map { it.id }.filter { it != playerChar }.shuffled()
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
            TournamentSlot(others[2].displayName, others[2]),
            TournamentSlot(monsters[2].displayName, monsters[2]),
            TournamentSlot("Kepala Sekolah Iblis", CharacterId.KEPALA_SEKOLAH_IBLIS)
        )
        return TournamentState(round = 0, qfParticipants = qf)
    }
}
