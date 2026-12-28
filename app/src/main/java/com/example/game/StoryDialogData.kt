package com.example.game

/**
 * BAGIAN 7: 10-Chapter Story Mode with assigned hero per chapter and 4-8 line casual Bahasa Indonesia dialogs.
 * Personalities:
 * - Eza: santai
 * - Sakura: lembut
 * - Kian: keras
 * - Nadia: dingin
 * - Bimo: kalem
 * - Raka: panas
 */
object StoryDialogData {

    val chapters: List<StoryStageDef> = listOf(
        StoryStageDef(
            stageNumber = 1, title = "Bab 1", subtitle = "Tinta di Perpustakaan",
            assignedHero = CharacterId.EZA, enemyId = CharacterId.KECOA_RAKSASA, monsterId = "slime_tinta",
            arenaId = ArenaId.SEKOLAH, coinReward = 350, replayReward = 90,
            preDialog = listOf(
                StoryDialogLine("Eza", CharacterId.EZA, "Pagi-pagi gini sekolah udah bau tinta aja sih."),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Tenang, Za. Katanya gudang buku ada sesuatu yang gerak sendiri."),
                StoryDialogLine("Eza", CharacterId.EZA, "Santai aja, kita cek sebentar sebelum bel masuk."),
                StoryDialogLine("Slime Tinta", CharacterId.KECOA_RAKSASA, "Blub... blub... semua buku milikku!", isEnemy = true),
                StoryDialogLine("Eza", CharacterId.EZA, "Oh oke, berarti hari ini olahraga pagi dulu.")
            ),
            postDialog = listOf(
                StoryDialogLine("Eza", CharacterId.EZA, "Beres. Ternyata cuma lendir tinta yang kelewat aktif."),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Bagus, Za. Tapi aura ungu di koridor makin terasa."),
                StoryDialogLine("Eza", CharacterId.EZA, "Iya, nih. Kayak ada yang manggil dari arah kantin."),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Hati-hati ya, Za. Kalau luka, nanti aku bantu obati.")
            )
        ),
        StoryStageDef(
            stageNumber = 2, title = "Bab 2", subtitle = "Bau Aneh di Kantin",
            assignedHero = CharacterId.SAKURA, enemyId = CharacterId.TIKUS_GOT, monsterId = "tikus_got_sekolah",
            arenaId = ArenaId.KANTIN, coinReward = 450, replayReward = 110,
            preDialog = listOf(
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Kantinnya berantakan sekali... kasihan Ibu Kantin."),
                StoryDialogLine("Raka", CharacterId.RAKA, "Gue hajar semua monster selokan yang berani ngacak-ngacak!"),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Pelan-pelan, Raka. Jangan sampai mejanya ikut hancur."),
                StoryDialogLine("Tikus Got", CharacterId.TIKUS_GOT, "Ciiit! Nasi kantin ini milik kami!", isEnemy = true),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Maaf ya, tapi aku nggak bisa biarin kamu ganggu teman-temanku.")
            ),
            postDialog = listOf(
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Syukurlah, selesai juga. Kamu nggak apa-apa, Raka?"),
                StoryDialogLine("Raka", CharacterId.RAKA, "Aman! Cuma pemanasan doang!"),
                StoryDialogLine("Eza", CharacterId.EZA, "Mantap, Sakura. Tinju lembutmu ternyata bikin lantai retak juga."),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Ehh... maaf ya, nggak sengaja kebawa emosi.")
            )
        ),
        StoryStageDef(
            stageNumber = 3, title = "Bab 3", subtitle = "Es di Lapangan Belakang",
            assignedHero = CharacterId.NADIA, enemyId = CharacterId.TIKUS_GOT, monsterId = "serigala_lapangan",
            arenaId = ArenaId.SEKOLAH, coinReward = 550, replayReward = 130,
            preDialog = listOf(
                StoryDialogLine("Nadia", CharacterId.NADIA, "Suhu udara turun drastis. Ini bukan angin biasa."),
                StoryDialogLine("Eza", CharacterId.EZA, "Brrr... Nadia, kamu nggak bawa aura es ke sini kan?"),
                StoryDialogLine("Nadia", CharacterId.NADIA, "Diam. Ada sesuatu yang mengintai di balik gawang."),
                StoryDialogLine("Serigala Lapangan", CharacterId.TIKUS_GOT, "Grrr... tak ada yang boleh lewat!", isEnemy = true),
                StoryDialogLine("Nadia", CharacterId.NADIA, "Mengganggu. Akan kubekukan dalam sekejap.")
            ),
            postDialog = listOf(
                StoryDialogLine("Nadia", CharacterId.NADIA, "Sudah kuduga. Terlalu lambat."),
                StoryDialogLine("Eza", CharacterId.EZA, "Ngeri banget... untung kamu di tim kita."),
                StoryDialogLine("Nadia", CharacterId.NADIA, "Fokus. Monster berikutnya lebih besar."),
                StoryDialogLine("Kian", CharacterId.KIAN, "Heh! Giliran gue yang maju abis ini!")
            )
        ),
        StoryStageDef(
            stageNumber = 4, title = "Bab 4", subtitle = "Runtuhnya Kursi GOR",
            assignedHero = CharacterId.KIAN, enemyId = CharacterId.GOLEM_BATU, monsterId = "golem_kursi",
            arenaId = ArenaId.GOR, coinReward = 650, replayReward = 150,
            preDialog = listOf(
                StoryDialogLine("Kian", CharacterId.KIAN, "WOI! Siapa yang numpuk kursi sampai jadi monster?!"),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Sabar, Kian. Energi gelap menyatukan kayu-kayu itu."),
                StoryDialogLine("Kian", CharacterId.KIAN, "Gue nggak peduli! Sekali tinju juga kelar!"),
                StoryDialogLine("Golem Kursi", CharacterId.GOLEM_BATU, "KREEEEK! HANCURKAN PENGGANGGU!", isEnemy = true),
                StoryDialogLine("Kian", CharacterId.KIAN, "Ayo sini, adu keras sama tinju batu gue!")
            ),
            postDialog = listOf(
                StoryDialogLine("Kian", CharacterId.KIAN, "HA! Liat tuh, hancur berkeping-keping!"),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Bagus, Kian. Kita jadi punya jalan ke lorong bawah."),
                StoryDialogLine("Nadia", CharacterId.NADIA, "Suara langkah kaki... bukan cuma satu monster."),
                StoryDialogLine("Kian", CharacterId.KIAN, "Biarin aja! Datang semua juga gue sikat!")
            )
        ),
        StoryStageDef(
            stageNumber = 5, title = "Bab 5", subtitle = "Api di Koridor Gelap",
            assignedHero = CharacterId.RAKA, enemyId = CharacterId.KECOA_RAKSASA, monsterId = "harimau_api",
            arenaId = ArenaId.KANTIN, coinReward = 750, replayReward = 170,
            preDialog = listOf(
                StoryDialogLine("Raka", CharacterId.RAKA, "Panas banget di sini! Ini baru arena yang cocok buat gue!"),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Jangan ceroboh ya, Raka. Apinya kelihatan berbahaya."),
                StoryDialogLine("Raka", CharacterId.RAKA, "Tenang aja! Api gue jauh lebih panas dari dia!"),
                StoryDialogLine("Harimau Api", CharacterId.KECOA_RAKSASA, "RAWRRR! Terbakarlah kalian!", isEnemy = true),
                StoryDialogLine("Raka", CharacterId.RAKA, "Oke! Siap-siap jadi abu!")
            ),
            postDialog = listOf(
                StoryDialogLine("Raka", CharacterId.RAKA, "HAHAHA! Keren kan jurus gue tadi?!"),
                StoryDialogLine("Eza", CharacterId.EZA, "Iya iya, jago. Tapi kayaknya lantai sekolah makin retak."),
                StoryDialogLine("Raka", CharacterId.RAKA, "Biarin! Yang penting menang!"),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Di atas sana... aura roh jahat semakin pekat.")
            )
        ),
        StoryStageDef(
            stageNumber = 6, title = "Bab 6", subtitle = "Akar Pelindung Sekolah",
            assignedHero = CharacterId.BIMO, enemyId = CharacterId.GOLEM_BATU, monsterId = "pohon_hidup_marah",
            arenaId = ArenaId.SEKOLAH, coinReward = 900, replayReward = 200,
            preDialog = listOf(
                StoryDialogLine("Bimo", CharacterId.BIMO, "Pohon tua halaman belakang ikut marah karena energi gelap."),
                StoryDialogLine("Eza", CharacterId.EZA, "Bisa kamu tenangin nggak, Bim?"),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Aku coba bicara dulu... tapi kalau menyerang, aku harus tahan."),
                StoryDialogLine("Pohon Hidup Marah", CharacterId.GOLEM_BATU, "PERGI DARI TANAHKU!", isEnemy = true),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Maaf ya. Aku akan mengikatmu sebentar sampai tenang.")
            ),
            postDialog = listOf(
                StoryDialogLine("Bimo", CharacterId.BIMO, "Sudah tenang. Akarnya kembali tidur."),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Kamu selalu sabar ya, Bimo."),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Kekerasan nggak menyelesaikan semuanya... kecuali ke bos terakhir."),
                StoryDialogLine("Eza", CharacterId.EZA, "Nah, setuju banget.")
            )
        ),
        StoryStageDef(
            stageNumber = 7, title = "Bab 7", subtitle = "Guru dari Dunia Lain",
            assignedHero = CharacterId.EZA, enemyId = CharacterId.KUNTILANAK_SEKOLAH, monsterId = "hantu_guru_galak",
            arenaId = ArenaId.GOR, coinReward = 1100, replayReward = 230,
            preDialog = listOf(
                StoryDialogLine("Eza", CharacterId.EZA, "Waduh, aura ruangan ini kayak lupa ngerjain PR."),
                StoryDialogLine("Raka", CharacterId.RAKA, "Gue paling males ketemu guru galak!"),
                StoryDialogLine("Hantu Guru Galak", CharacterId.KUNTILANAK_SEKOLAH, "SIAPA YANG BELUM KUMPUL TUGAS?!", isEnemy = true),
                StoryDialogLine("Eza", CharacterId.EZA, "Santai Bu, ini bukan jam pelajaran kok."),
                StoryDialogLine("Hantu Guru Galak", CharacterId.KUNTILANAK_SEKOLAH, "ALASAN! TERIMA PENGARIS BESI!", isEnemy = true)
            ),
            postDialog = listOf(
                StoryDialogLine("Eza", CharacterId.EZA, "Huft... nilainya pasti pas-pasan nih."),
                StoryDialogLine("Nadia", CharacterId.NADIA, "Lihat ke pintu tangga atap. Ada celah ungu."),
                StoryDialogLine("Kian", CharacterId.KIAN, "Akhirnya! Kita langsung sikat biang keroknya!")
            )
        ),
        StoryStageDef(
            stageNumber = 8, title = "Bab 8", subtitle = "Wakil Kepala Sekolah",
            assignedHero = CharacterId.FAJAR, enemyId = CharacterId.KEPALA_SEKOLAH_IBLIS, monsterId = "wakil_kepsek_iblis",
            arenaId = ArenaId.ATAP, coinReward = 1400, replayReward = 280,
            preDialog = listOf(
                StoryDialogLine("Fajar", CharacterId.FAJAR, "Cahaya atap tertutupi kabut merah. Kita sudah dekat."),
                StoryDialogLine("Wakil Kepsek Iblis", CharacterId.KEPALA_SEKOLAH_IBLIS, "Berani sekali siswa rendahan naik ke sini!", isEnemy = true),
                StoryDialogLine("Eza", CharacterId.EZA, "Kita cuma mau sekolah balik normal kok, Pak."),
                StoryDialogLine("Wakil Kepsek Iblis", CharacterId.KEPALA_SEKOLAH_IBLIS, "Diam! Rasakan stempel neraka!", isEnemy = true),
                StoryDialogLine("Fajar", CharacterId.FAJAR, "Biar aku tahan di depan. Pedangku takkan kalah oleh gelap!")
            ),
            postDialog = listOf(
                StoryDialogLine("Fajar", CharacterId.FAJAR, "Dia mundur... tapi hawa gelap di belakangnya jauh lebih mengerikan."),
                StoryDialogLine("Nadia", CharacterId.NADIA, "Seseorang berdiri di sana. Siluetnya... mirip Eza."),
                StoryDialogLine("Eza", CharacterId.EZA, "Hah? Jangan bilang ada kembaranku versi gelap.")
            )
        ),
        StoryStageDef(
            stageNumber = 9, title = "Bab 9", subtitle = "Cermin Gelap: Bayangan Eza",
            assignedHero = CharacterId.EZA, enemyId = CharacterId.BAYANGAN_EZA, monsterId = "bayangan_eza",
            arenaId = ArenaId.KOTA, coinReward = 1800, replayReward = 350, isShadowEza = true,
            preDialog = listOf(
                StoryDialogLine("Bayangan Eza", CharacterId.BAYANGAN_EZA, "Aku adalah sisi terkuatmu yang kau sembunyikan.", isEnemy = true),
                StoryDialogLine("Eza", CharacterId.EZA, "Gaya banget sih ngomongnya. Santai dikit kenapa?"),
                StoryDialogLine("Bayangan Eza", CharacterId.BAYANGAN_EZA, "Aku akan memaksamu berlutut di depan dirimu sendiri!", isEnemy = true),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Kamu pasti bisa, Eza! Percaya pada dirimu sendiri!"),
                StoryDialogLine("Eza", CharacterId.EZA, "Oke deh. Kalau emang aku kuat, berarti versi aslinya harus menang.")
            ),
            postDialog = listOf(
                StoryDialogLine("Eza", CharacterId.EZA, "Keren juga jurusnya... untung cuma bayangan."),
                StoryDialogLine("Bayangan Eza", CharacterId.BAYANGAN_EZA, "Hmph... kau layak memakai kekuatanku.", isEnemy = true),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Sekarang pintu terakhir terbuka. Kepala Sekolah Iblis menunggu."),
                StoryDialogLine("Eza", CharacterId.EZA, "Ayo semuanya. Kita selesaikan hari ini.")
            )
        ),
        StoryStageDef(
            stageNumber = 10, title = "Bab 10", subtitle = "Puncak Atap: Kepsek Iblis",
            assignedHero = CharacterId.EZA, enemyId = CharacterId.KEPALA_SEKOLAH_IBLIS, monsterId = "kepsek_iblis_boss",
            arenaId = ArenaId.ATAP, coinReward = 3000, replayReward = 500, isBoss = true,
            preDialog = listOf(
                StoryDialogLine("Kepala Sekolah Iblis", CharacterId.KEPALA_SEKOLAH_IBLIS, "KALIAN SEMUA! TERLAMBAT MASUK UPACARA!", isEnemy = true),
                StoryDialogLine("Eza", CharacterId.EZA, "Yaampun, udah jadi iblis masih bahas upacara."),
                StoryDialogLine("Raka", CharacterId.RAKA, "Gak usah banyak bacot! Bakar habis!"),
                StoryDialogLine("Kian", CharacterId.KIAN, "Hajar bareng-bareng sampai tumbang!"),
                StoryDialogLine("Nadia", CharacterId.NADIA, "Siap. Jangan beri dia celah."),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Aku akan jaga kalian semua!"),
                StoryDialogLine("Kepala Sekolah Iblis", CharacterId.KEPALA_SEKOLAH_IBLIS, "BERLUTUT DI DEPAN SKORSING NERAKA!", isEnemy = true)
            ),
            postDialog = listOf(
                StoryDialogLine("Eza", CharacterId.EZA, "Akhirnya... beres juga. Bisa pulang tidur siang."),
                StoryDialogLine("Sakura", CharacterId.SAKURA, "Sekolah kita kembali cerah! Makasih semuanya!"),
                StoryDialogLine("Raka", CharacterId.RAKA, "Makan bakso kantin yuk, gue traktir... pake koin menang!"),
                StoryDialogLine("Bimo", CharacterId.BIMO, "Damai kembali. Tapi petualangan kita baru dimulai."),
                StoryDialogLine("Kian", CharacterId.KIAN, "Kalau ada bos baru lagi, panggil gue duluan!")
            )
        )
    )
}
