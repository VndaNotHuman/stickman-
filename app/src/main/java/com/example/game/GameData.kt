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

    fun upgradeCost(currentLevel: Int): Int = currentLevel * 200 // Lv 1->2 = 200, Lv 2->3 = 400, ...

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
            skills = listOf(
                SkillDef(1, "Cakar Bayangan", 3f, "Serigala nyakar 3x (6 DMG/cakar)"),
                SkillDef(2, "Langkah Bayangan", 6f, "Teleport ke belakang musuh"),
                SkillDef(3, "Bola Roh", 10f, "3 bola ungu mengorbit & menembak (5 DMG)")
            ),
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
            skills = listOf(
                SkillDef(1, "Semburan Api", 3f, "Semburan api pendek (10 DMG)"),
                SkillDef(2, "Tinju Membara", 6f, "Lompat & pukul tanah (12 DMG)"),
                SkillDef(3, "Perisai Api", 10f, "Perisai api 3 dtk (3 DMG/dtk)")
            ),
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
            skills = listOf(
                SkillDef(1, "Panah Air", 3f, "3 panah air lurus (5 DMG/panah)"),
                SkillDef(2, "Pusaran Air", 6f, "Pusaran menarik musuh (10 DMG)"),
                SkillDef(3, "Hujan Penyembuh", 10f, "Pulihkan +15 HP dengan hujan biru")
            ),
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
            skills = listOf(
                SkillDef(1, "Tanduk Seruduk", 3f, "Rusa menyeruduk musuh (12 DMG)"),
                SkillDef(2, "Akar Pengikat", 6f, "Ikat kaki musuh 1,5 dtk (6 DMG)"),
                SkillDef(3, "Daun Tajam", 10f, "5 daun berputar & menyerang (4 DMG)")
            ),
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
            skills = listOf(
                SkillDef(1, "Petir Lurus", 3f, "Laser petir sepanjang layar (14 DMG)"),
                SkillDef(2, "Sayap Kilat", 6f, "Terbang menembus musuh (10 DMG)"),
                SkillDef(3, "Bola Petir", 10f, "Bola petir besar meledak (16 DMG)")
            ),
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
            CharacterId.KECOA_RAKSASA, "Kecoa Raksasa", "Monster Selokan", "Kecil, cepat, suka melompat",
            "SERBUAN SAYAP", "Menerjang sambil terbang rendah!", emptyList(),
            50, 0.75f, 1.32f, 1.25f, 0.6f, 0f, false, Color(0xFF7F5539), Color(0xFFB08968), R.drawable.char_raka
        ),
        CharacterDef(
            CharacterId.TIKUS_GOT, "Tikus Got", "Monster Bawah Tanah", "Serangan beruntun, kabur saat sekarat",
            "GIGITAN BERUNTUN", "Menyerang liar tanpa henti!", emptyList(),
            75, 0.85f, 1.22f, 1.1f, 0.55f, 0f, false, Color(0xFF6B705C), Color(0xFFA5A58D), R.drawable.char_bimo
        ),
        CharacterDef(
            CharacterId.GOLEM_BATU, "Golem Batu", "Monster Penjaga", "Lambat, HP tebal, pukulan sakit!",
            "HANTAMAN BUMI", "Menghantam lantai dengan tinju batu!", emptyList(),
            165, 1.55f, 0.66f, 0.7f, 0.35f, 0f, false, Color(0xFF7C8594), Color(0xFFB8C0CC), R.drawable.char_sinta
        ),
        CharacterDef(
            CharacterId.KUNTILANAK_SEKOLAH, "Kuntilanak Sekolah", "Roh Koridor Malam", "Teleport ke belakang & ketawa dulu!",
            "HIHIHI... TERKAM!", "Menghilang dan muncul di belakangmu!", emptyList(),
            100, 1.1f, 1.1f, 1.15f, 0.5f, 0f, false, Color(0xFFE0FBFC), Color(0xFF98F5E1), R.drawable.char_sinta
        ),
        CharacterDef(
            CharacterId.POCONG_KANTIN, "Pocong Kantin", "Roh Lapar", "Lompat-lompat & nabrak pakai badan!",
            "TUBRUKAN KAFAN", "Melompat tinggi lalu menabrak keras!", emptyList(),
            115, 1.15f, 0.92f, 1.38f, 0.5f, 0f, false, Color(0xFFD8D0C5), Color(0xFFFFD166), R.drawable.char_dewi
        ),
        CharacterDef(
            CharacterId.KEPALA_SEKOLAH_IBLIS, "Kepala Sekolah Iblis", "BOSS Juara Bertahan", "HP 300 • Fase 2 Kecoa • Fase 3 Api!",
            "SKORSING NERAKA!", "Meledakkan arena dengan api iblis raksasa!", emptyList(),
            300, 1.25f, 0.95f, 1.05f, 0.45f, 0f, false, BossCrimson, EzaMagentaRift, R.drawable.char_eza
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

    // 5 default skins + 15 GACHA SKINS (3 per character: 1 Langka, 1 Epik, 1 Elite!)
    val skins: List<SkinDef> = listOf(
        // Defaults (free)
        SkinDef("eza_default", CharacterId.EZA, "Eza Asli", SkinRarity.COMMON, EzaPurple, Color(0xFF9D4EDD), Color(0xFFE599FF), isDefault = true),
        SkinDef("raka_default", CharacterId.RAKA, "Raka Asli", SkinRarity.COMMON, RakaRed, Color(0xFFD62828), Color(0xFFFFB4A2), isDefault = true),
        SkinDef("sinta_default", CharacterId.SINTA, "Sinta Asli", SkinRarity.COMMON, SintaBlue, Color(0xFF0096C7), Color(0xFFBDF2FF), isDefault = true),
        SkinDef("bimo_default", CharacterId.BIMO, "Bimo Asli", SkinRarity.COMMON, BimoGreen, Color(0xFF2DC653), Color(0xFFCCFFDC), isDefault = true),
        SkinDef("dewi_default", CharacterId.DEWI, "Dewi Asli", SkinRarity.COMMON, DewiYellow, Color(0xFFF4A261), Color(0xFFFFF5B8), isDefault = true),

        // Monster defaults
        SkinDef("kecoa_default", CharacterId.KECOA_RAKSASA, "Kecoa", SkinRarity.COMMON, Color(0xFF9C6644), Color(0xFF582F0E), Color(0xFFFFB703), isDefault = true),
        SkinDef("tikus_default", CharacterId.TIKUS_GOT, "Tikus", SkinRarity.COMMON, Color(0xFF8D99AE), Color(0xFF2B2D42), Color(0xFFFF4D6D), isDefault = true),
        SkinDef("golem_default", CharacterId.GOLEM_BATU, "Golem", SkinRarity.COMMON, Color(0xFF94A3B8), Color(0xFF475569), Color(0xFFC77DFF), isDefault = true),
        SkinDef("kunti_default", CharacterId.KUNTILANAK_SEKOLAH, "Kuntilanak", SkinRarity.COMMON, Color(0xFFA8DADC), Color(0xFFE0FBFC), Color(0xFFFF2E63), isDefault = true),
        SkinDef("pocong_default", CharacterId.POCONG_KANTIN, "Pocong", SkinRarity.COMMON, Color(0xFFDEDBD2), Color(0xFFB0A899), Color(0xFFFFD166), isDefault = true),
        SkinDef("boss_default", CharacterId.KEPALA_SEKOLAH_IBLIS, "Kepsek Iblis", SkinRarity.ELITE, BossCrimson, Color(0xFF7A0026), Color(0xFFFFC300), isDefault = true),

        // === EZA (3 skins) ===
        SkinDef("eza_langka", CharacterId.EZA, "Eza Kabut Perak", SkinRarity.RARE, Color(0xFF836FFF), Color(0xFFB8C0FF), Color(0xFFE0E7FF), Color(0xFFB8C0FF)),
        SkinDef("eza_epik", CharacterId.EZA, "Eza Gerhana Pink", SkinRarity.EPIC, Color(0xFFFF2E93), Color(0xFF9D4EDD), Color(0xFFFFD6EC), Color(0xFFFF85C0)),
        SkinDef("eza_elite", CharacterId.EZA, "Eza Kaisar Bayangan", SkinRarity.ELITE, Color(0xFFC724FF), Color(0xFF480CA8), Color(0xFFFFE5FF), Color(0xFFFFC93C)),

        // === RAKA (3 skins) ===
        SkinDef("raka_langka", CharacterId.RAKA, "Raka Bara Senja", SkinRarity.RARE, Color(0xFFFF6B35), Color(0xFFC84B1C), Color(0xFFFFE5B4), Color(0xFFFFB703)),
        SkinDef("raka_epik", CharacterId.RAKA, "Raka Api Biru", SkinRarity.EPIC, Color(0xFF00BBF9), Color(0xFF0077B6), Color(0xFFE0FBFC), Color(0xFF90E0EF)),
        SkinDef("raka_elite", CharacterId.RAKA, "Raka Kaisar Naga", SkinRarity.ELITE, Color(0xFFFF1E56), Color(0xFFFFAC41), Color(0xFFFFF3B0), Color(0xFFFFC93C)),

        // === SINTA (3 skins) ===
        SkinDef("sinta_langka", CharacterId.SINTA, "Sinta Embun Tosca", SkinRarity.RARE, Color(0xFF2EC4B6), Color(0xFF0F8B8D), Color(0xFFCBF3F0), Color(0xFF72EFDD)),
        SkinDef("sinta_epik", CharacterId.SINTA, "Sinta Es Abadi", SkinRarity.EPIC, Color(0xFF90E0EF), Color(0xFF48CAE4), Color(0xFFFFFFFF), Color(0xFFCAF0F8)),
        SkinDef("sinta_elite", CharacterId.SINTA, "Sinta Ratu Samudra", SkinRarity.ELITE, Color(0xFF3A86FF), Color(0xFF00F5D4), Color(0xFFFFFFFF), Color(0xFFFFC93C)),

        // === BIMO (3 skins) ===
        SkinDef("bimo_langka", CharacterId.BIMO, "Bimo Daun Emas", SkinRarity.RARE, Color(0xFF70E000), Color(0xFF38B000), Color(0xFFE9FF70), Color(0xFFCCFF33)),
        SkinDef("bimo_epik", CharacterId.BIMO, "Bimo Badai Zamrud", SkinRarity.EPIC, Color(0xFF00F5D4), Color(0xFF00BBF9), Color(0xFFD0FFF7), Color(0xFF80FFDB)),
        SkinDef("bimo_elite", CharacterId.BIMO, "Bimo Raja Rimba", SkinRarity.ELITE, Color(0xFF10B981), Color(0xFFFFD166), Color(0xFFFEFAE0), Color(0xFFFFC93C)),

        // === DEWI (3 skins) ===
        SkinDef("dewi_langka", CharacterId.DEWI, "Dewi Kilat Jingga", SkinRarity.RARE, Color(0xFFFFA62B), Color(0xFFC97A00), Color(0xFFFFF3B0), Color(0xFFFFE169)),
        SkinDef("dewi_epik", CharacterId.DEWI, "Dewi Petir Putih", SkinRarity.EPIC, Color(0xFFE0FAFF), Color(0xFF90E0EF), Color(0xFFFFFFFF), Color(0xFFBDE0FE)),
        SkinDef("dewi_elite", CharacterId.DEWI, "Dewi Dewi Halintar", SkinRarity.ELITE, Color(0xFFFFE600), Color(0xFFFF006E), Color(0xFFFFFFFF), Color(0xFFFFC93C))
    )

    val gachaPool: List<SkinDef>
        get() = skins.filter { !it.isDefault && !it.characterId.isMonster }

    fun getDefaultSkin(characterId: CharacterId): SkinDef =
        skins.first { it.characterId == characterId && it.isDefault }

    fun getSkin(skinId: String?, characterId: CharacterId): SkinDef =
        skins.firstOrNull { it.id == skinId && it.characterId == characterId } ?: getDefaultSkin(characterId)

    fun getSkinsForCharacter(characterId: CharacterId): List<SkinDef> =
        skins.filter { it.characterId == characterId }

    // Exact requested probabilities: Langka 60%, Epik 30%, Elite 10% (no rate below 10%!)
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
        val others = listOf(
            CharacterId.RAKA, CharacterId.SINTA, CharacterId.BIMO, CharacterId.DEWI, CharacterId.EZA
        ).filter { it != playerChar }.shuffled()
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
