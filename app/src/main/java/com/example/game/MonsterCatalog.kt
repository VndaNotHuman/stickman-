package com.example.game

import androidx.compose.ui.graphics.Color

/**
 * BAGIAN 2: Complete catalog of 50 unique Monsters (15 Lemah, 15 Sedang, 12 Kuat, 7 Elite, 1 Bos).
 * Every monster has its own name, HP, damage, speed, silhouette archetype, skills, and rewards.
 */
object MonsterCatalog {

    val allMonsters: List<MonsterDef> = listOf(
        // === LEMAH (1..15): HP 400-600, DMG 20-35 ===
        MonsterDef(1, "slime_tinta", "Slime Tinta", MonsterTier.LEMAH, 400, 20, 0.85f, Color(0xFF1E293B), Color(0xFF38BDF8), "SLIME", listOf("Percikan Tinta", "Loncat Lendir"), coinReward = 120, xpReward = 30),
        MonsterDef(2, "kelelawar_perpus", "Kelelawar Perpustakaan", MonsterTier.LEMAH, 420, 22, 1.25f, Color(0xFF4C1D95), Color(0xFFA78BFA), "BAT", listOf("Gigit Sayap", "Jerit Ultrasonik"), coinReward = 125, xpReward = 32),
        MonsterDef(3, "tikus_got_sekolah", "Tikus Got Sekolah", MonsterTier.LEMAH, 440, 23, 1.22f, Color(0xFF6B705C), Color(0xFFA5A58D), "RAT", listOf("Cakar Got", "Gigitan Beruntun"), coinReward = 130, xpReward = 34, mappedCharacterId = CharacterId.TIKUS_GOT),
        MonsterDef(4, "laba_gudang", "Laba-laba Gudang", MonsterTier.LEMAH, 450, 25, 1.05f, Color(0xFF27272A), Color(0xFFEF4444), "SPIDER", listOf("Jaring Lengket", "Tusuk Taring"), coinReward = 135, xpReward = 35),
        MonsterDef(5, "boneka_kayu", "Boneka Kayu", MonsterTier.LEMAH, 480, 24, 0.90f, Color(0xFF92400E), Color(0xFFF59E0B), "PUPPET", listOf("Ayunan Kayu", "Putar Kepala"), coinReward = 140, xpReward = 36),
        MonsterDef(6, "hantu_papan_tulis", "Hantu Papan Tulis", MonsterTier.LEMAH, 460, 26, 1.08f, Color(0xFF064E3B), Color(0xFF6EE7B7), "GHOST", listOf("Hapus Kapur", "Tawa Dingin"), coinReward = 145, xpReward = 38),
        MonsterDef(7, "kucing_hitam_liar", "Kucing Hitam Liar", MonsterTier.LEMAH, 470, 27, 1.32f, Color(0xFF18181B), Color(0xFFFACC15), "CAT", listOf("Cakar Malam", "Terjang Cepat"), coinReward = 150, xpReward = 38),
        MonsterDef(8, "ular_selang", "Ular Selang", MonsterTier.LEMAH, 490, 28, 1.12f, Color(0xFF15803D), Color(0xFF86EFAC), "SNAKE", listOf("Lilitan Karet", "Semprot Air"), coinReward = 155, xpReward = 40),
        MonsterDef(9, "gagak_atap", "Burung Gagak Atap", MonsterTier.LEMAH, 460, 28, 1.30f, Color(0xFF0F172A), Color(0xFF94A3B8), "BAT", listOf("Tukik Paruh", "Bulu Tajam"), coinReward = 155, xpReward = 40),
        MonsterDef(10, "jamur_beracun_kantin", "Jamur Beracun Kantin", MonsterTier.LEMAH, 520, 29, 0.80f, Color(0xFF7E22CE), Color(0xFF4ADE80), "SLIME", listOf("Spora Racun", "Tumbuk Payung"), coinReward = 160, xpReward = 42),
        MonsterDef(11, "siput_besi", "Siput Besi", MonsterTier.LEMAH, 580, 26, 0.65f, Color(0xFF64748B), Color(0xFFCBD5E1), "SHELL", listOf("Tabrak Cangkang", "Bola Baja"), coinReward = 165, xpReward = 42),
        MonsterDef(12, "kodok_kolam", "Kodok Kolam Belakang", MonsterTier.LEMAH, 510, 30, 1.15f, Color(0xFF16A34A), Color(0xFFBEF264), "FROG", listOf("Lidah Cambuk", "Lompat Berat"), coinReward = 170, xpReward = 44),
        MonsterDef(13, "serangga_lampu", "Serangga Lampu", MonsterTier.LEMAH, 480, 31, 1.28f, Color(0xFFCA8A04), Color(0xFFFEF08A), "BUG", listOf("Sengat Silau", "Tabrak Neon"), coinReward = 175, xpReward = 44),
        MonsterDef(14, "patung_taman_retak", "Patung Taman Retak", MonsterTier.LEMAH, 600, 33, 0.72f, Color(0xFF78716C), Color(0xFFD6D3D1), "GOLEM", listOf("Pukulan Batu", "Retak Lantai"), coinReward = 180, xpReward = 46),
        MonsterDef(15, "bayangan_koridor", "Bayangan Koridor", MonsterTier.LEMAH, 550, 35, 1.18f, Color(0xFF1E1B4B), Color(0xFFA855F7), "SHADOW", listOf("Tarik Gelap", "Tebas Kabut"), coinReward = 190, xpReward = 48),

        // === SEDANG (16..30): HP 700-1000, DMG 40-60 ===
        MonsterDef(16, "serigala_lapangan", "Serigala Lapangan", MonsterTier.SEDANG, 700, 40, 1.24f, Color(0xFF475569), Color(0xFF93C5FD), "WOLF", listOf("Taring Cepat", "Lolongan Malam"), coinReward = 220, xpReward = 60),
        MonsterDef(17, "golem_kursi", "Golem Kursi", MonsterTier.SEDANG, 820, 42, 0.76f, Color(0xFF92400E), Color(0xFFFBBF24), "GOLEM", listOf("Lempar Meja", "Hantam Kayu"), coinReward = 230, xpReward = 62),
        MonsterDef(18, "penyihir_sapu", "Penyihir Sapu Terbang", MonsterTier.SEDANG, 740, 44, 1.16f, Color(0xFF581C87), Color(0xFFE879F9), "WITCH", listOf("Sapu Topan", "Bola Sihir"), coinReward = 240, xpReward = 64),
        MonsterDef(19, "ksatria_karat", "Ksatria Karat", MonsterTier.SEDANG, 860, 46, 0.88f, Color(0xFF7C2D12), Color(0xFFFB923C), "KNIGHT", listOf("Tebas Karat", "Tangkis Besi"), coinReward = 250, xpReward = 65),
        MonsterDef(20, "ular_kepala_dua", "Ular Kepala Dua", MonsterTier.SEDANG, 780, 48, 1.10f, Color(0xFF14532D), Color(0xFF4ADE80), "SNAKE", listOf("Gigit Ganda", "Sembur Bisa"), coinReward = 255, xpReward = 68),
        MonsterDef(21, "kalajengking_pasir", "Kalajengking Pasir", MonsterTier.SEDANG, 830, 50, 1.05f, Color(0xFFB45309), Color(0xFFFDE047), "BUG", listOf("Capit Keras", "Sengat Ekor"), coinReward = 265, xpReward = 70),
        MonsterDef(22, "hantu_toilet", "Hantu Toilet", MonsterTier.SEDANG, 760, 48, 1.14f, Color(0xFF0E7490), Color(0xFF67E8F9), "GHOST", listOf("Banjir Dingin", "Muncul Tiba"), coinReward = 270, xpReward = 72),
        MonsterDef(23, "manusia_kertas", "Manusia Kertas", MonsterTier.SEDANG, 720, 52, 1.26f, Color(0xFFE2E8F0), Color(0xFF38BDF8), "PUPPET", listOf("Iris Tajam", "Pesawat Kertas"), coinReward = 275, xpReward = 72),
        MonsterDef(24, "beruang_sampah", "Beruang Sampah", MonsterTier.SEDANG, 950, 54, 0.82f, Color(0xFF44403C), Color(0xFFA3E635), "BEAR", listOf("Peluk Bau", "Tampar Kaleng"), coinReward = 285, xpReward = 75),
        MonsterDef(25, "gurita_pipa", "Gurita Pipa Air", MonsterTier.SEDANG, 880, 52, 0.96f, Color(0xFF0369A1), Color(0xFF7DD3FC), "OCTOPUS", listOf("Cambuk Tentakel", "Semprot Tekan"), coinReward = 290, xpReward = 76),
        MonsterDef(26, "kelelawar_raksasa", "Kelelawar Raksasa", MonsterTier.SEDANG, 850, 55, 1.22f, Color(0xFF3B0764), Color(0xFFC084FC), "BAT", listOf("Teriak Gelombang", "Tukik Gelap"), coinReward = 300, xpReward = 78),
        MonsterDef(27, "prajurit_tengkorak", "Prajurit Tengkorak", MonsterTier.SEDANG, 840, 56, 1.02f, Color(0xFFD6D3D1), Color(0xFFFCA5A5), "SKULL", listOf("Pedang Tulang", "Lempar Tengkorak"), coinReward = 310, xpReward = 80),
        MonsterDef(28, "serigala_bayangan", "Serigala Bayangan", MonsterTier.SEDANG, 900, 58, 1.28f, Color(0xFF2E1065), Color(0xFFC77DFF), "WOLF", listOf("Cakar Bayang", "Langkah Malam"), coinReward = 320, xpReward = 82),
        MonsterDef(29, "laba_ratu_kecil", "Laba-laba Ratu Kecil", MonsterTier.SEDANG, 920, 58, 1.08f, Color(0xFF4A044E), Color(0xFFF472B6), "SPIDER", listOf("Jaring Ikat", "Bisa Ungu"), coinReward = 330, xpReward = 84),
        MonsterDef(30, "buaya_selokan", "Buaya Selokan", MonsterTier.SEDANG, 1000, 60, 0.94f, Color(0xFF166534), Color(0xFF84CC16), "CROC", listOf("Rahang Besi", "Putar Ekor"), coinReward = 350, xpReward = 88),

        // === KUAT (31..42): HP 1100-1600, DMG 65-90 ===
        MonsterDef(31, "ogre_kantin", "Ogre Kantin", MonsterTier.KUAT, 1250, 66, 0.80f, Color(0xFF3F6212), Color(0xFFBEF264), "BEAR", listOf("Gada Panci", "Injak Lantai"), coinReward = 400, xpReward = 100),
        MonsterDef(32, "ksatria_hitam", "Ksatria Hitam", MonsterTier.KUAT, 1300, 72, 1.02f, Color(0xFF09090B), Color(0xFFEF4444), "KNIGHT", listOf("Tebas Kegelapan", "Benteng Baja"), coinReward = 420, xpReward = 105),
        MonsterDef(33, "naga_kecil_atap", "Naga Kecil Atap", MonsterTier.KUAT, 1180, 75, 1.18f, Color(0xFF991B1B), Color(0xFFFB923C), "DRAGON", listOf("Sembur Api", "Terbang Rendah"), coinReward = 440, xpReward = 110),
        MonsterDef(34, "golem_batu_gerbang", "Golem Batu Gerbang", MonsterTier.KUAT, 1550, 78, 0.70f, Color(0xFF57534E), Color(0xFFD6D3D1), "GOLEM", listOf("Tinju Gempa", "Hantaman Bumi"), coinReward = 460, xpReward = 115, mappedCharacterId = CharacterId.GOLEM_BATU),
        MonsterDef(35, "penyihir_buku_terlarang", "Penyihir Buku Terlarang", MonsterTier.KUAT, 1220, 80, 1.06f, Color(0xFF312E81), Color(0xFFA855F7), "WITCH", listOf("Rune Ledak", "Badai Halaman"), coinReward = 480, xpReward = 120),
        MonsterDef(36, "harimau_api", "Harimau Api", MonsterTier.KUAT, 1280, 82, 1.24f, Color(0xFFC2410C), Color(0xFFFDE047), "TIGER", listOf("Cakar Bara", "Terjang Api"), coinReward = 500, xpReward = 125),
        MonsterDef(37, "raksasa_satu_mata", "Raksasa Satu Mata", MonsterTier.KUAT, 1580, 84, 0.78f, Color(0xFF701A75), Color(0xFFFB7185), "CYCLOPS", listOf("Laser Mata", "Hantam Palu"), coinReward = 520, xpReward = 130),
        MonsterDef(38, "ratu_laba_laba", "Ratu Laba-laba", MonsterTier.KUAT, 1420, 85, 1.06f, Color(0xFF581C87), Color(0xFF4ADE80), "SPIDER", listOf("Hujan Jaring", "Gigitan Bisa"), coinReward = 540, xpReward = 135),
        MonsterDef(39, "ksatria_es", "Ksatria Es", MonsterTier.KUAT, 1460, 86, 0.98f, Color(0xFF0C4A6E), Color(0xFF7DD3FC), "KNIGHT", listOf("Tombak Beku", "Perisai Salju"), coinReward = 560, xpReward = 140),
        MonsterDef(40, "iblis_petir_kecil", "Iblis Petir Kecil", MonsterTier.KUAT, 1240, 88, 1.30f, Color(0xFF854D0E), Color(0xFFFFEA00), "DEMON", listOf("Kilat Zigzag", "Sambar Cepat"), coinReward = 580, xpReward = 145),
        MonsterDef(41, "pohon_hidup_marah", "Pohon Hidup Marah", MonsterTier.KUAT, 1600, 82, 0.74f, Color(0xFF14532D), Color(0xFF86EFAC), "TREE", listOf("Akar Raksasa", "Lempar Dahan"), coinReward = 600, xpReward = 148),
        MonsterDef(42, "hantu_guru_galak", "Hantu Guru Galak", MonsterTier.KUAT, 1380, 90, 1.08f, Color(0xFF7F1D1D), Color(0xFFE0FBFC), "GHOST", listOf("Penggaris Besi", "Ujian Dadakan"), coinReward = 650, xpReward = 155),

        // === ELITE (43..49): HP 1800-2500, DMG 95-130 + Big Move <30% HP ===
        MonsterDef(43, "wakil_kepsek_iblis", "Wakil Kepala Sekolah Iblis", MonsterTier.ELITE, 1850, 98, 1.00f, Color(0xFF9F1239), Color(0xFFFF9F1C), "DEMON", listOf("Stempel Neraka", "Cambuk Tata Tertib", "Aura Murka"), bigMove = "SKORSING GANDA!", coinReward = 850, xpReward = 200),
        MonsterDef(44, "naga_perpustakaan", "Naga Perpustakaan", MonsterTier.ELITE, 2000, 105, 1.05f, Color(0xFF1D4ED8), Color(0xFF93C5FD), "DRAGON", listOf("Napas Arsip", "Cakar Kertas", "Sayap Badai"), bigMove = "BADAI BUKU KUNO!", coinReward = 950, xpReward = 220),
        MonsterDef(45, "raja_tengkorak", "Raja Tengkorak", MonsterTier.ELITE, 2150, 110, 0.96f, Color(0xFF44403C), Color(0xFFFDE047), "SKULL", listOf("Pedang Arwah", "Panggil Tulang", "Kutukan Raja"), bigMove = "TAHTA TULANG!", coinReward = 1050, xpReward = 240),
        MonsterDef(46, "iblis_api_biru", "Iblis Api Biru", MonsterTier.ELITE, 2250, 118, 1.15f, Color(0xFF0284C7), Color(0xFF38BDF8), "DEMON", listOf("Bola Api Biru", "Terjang Kobaran", "Dinding Panas"), bigMove = "NERAKA BIRU!", coinReward = 1150, xpReward = 260),
        MonsterDef(47, "ratu_es_kuno", "Ratu Es Kuno", MonsterTier.ELITE, 2300, 116, 1.08f, Color(0xFF0369A1), Color(0xFFE0F7FF), "WITCH", listOf("Hujan Kristal", "Tombak Es", "Lantai Beku"), bigMove = "ZAMAN ES ABADI!", coinReward = 1250, xpReward = 280),
        MonsterDef(48, "raksasa_gerbang", "Raksasa Gerbang Sekolah", MonsterTier.ELITE, 2500, 122, 0.80f, Color(0xFF334155), Color(0xFFF59E0B), "GOLEM", listOf("Palang Gerbang", "Gempa Beton", "Tinju Raksasa"), bigMove = "GERBANG KIAMAT!", coinReward = 1350, xpReward = 300),
        MonsterDef(49, "bayangan_eza", "Bayangan Eza", MonsterTier.ELITE, 2400, 130, 1.18f, Color(0xFF09090B), Color(0xFFA855F7), "SHADOW_EZA", listOf("Cakar Bayangan Hitam", "Langkah Bayangan", "Bola Roh Gelap"), bigMove = "BERLUTUT! (HITAM)", coinReward = 1500, xpReward = 350, mappedCharacterId = CharacterId.BAYANGAN_EZA),

        // === BOS (50): Kepala Sekolah Iblis 3000 HP (Fase 1-3) ===
        MonsterDef(50, "kepsek_iblis_boss", "Kepala Sekolah Iblis", MonsterTier.BOS, 3000, 135, 0.96f, Color(0xFFB5173E), Color(0xFFFF4D6D), "BOSS", listOf("Tangan Iblis", "Api Skorsing", "Panggil Kecoa"), bigMove = "SKORSING NERAKA!", coinReward = 2500, xpReward = 500, mappedCharacterId = CharacterId.KEPALA_SEKOLAH_IBLIS)
    )

    val bossRushIds: List<String> = listOf(
        "wakil_kepsek_iblis",
        "naga_perpustakaan",
        "raja_tengkorak",
        "iblis_api_biru",
        "ratu_es_kuno",
        "raksasa_gerbang",
        "bayangan_eza",
        "kepsek_iblis_boss"
    )

    fun getById(id: String?): MonsterDef? = if (id == null) null else allMonsters.firstOrNull { it.id == id }

    fun getBossRushLineup(): List<MonsterDef> = bossRushIds.mapNotNull { getById(it) }

    fun pickForSurvivalWave(wave: Int): MonsterDef {
        return when {
            wave % 10 == 0 -> allMonsters.filter { it.tier == MonsterTier.ELITE }.random()
            wave <= 4 -> allMonsters.filter { it.tier == MonsterTier.LEMAH }.random()
            wave <= 9 -> allMonsters.filter { it.tier == MonsterTier.SEDANG }.random()
            wave <= 16 -> allMonsters.filter { it.tier == MonsterTier.KUAT }.random()
            else -> allMonsters.filter { it.tier == MonsterTier.KUAT || it.tier == MonsterTier.ELITE }.random()
        }
    }
}
