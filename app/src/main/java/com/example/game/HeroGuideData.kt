package com.example.game

import kotlin.math.roundToInt
import kotlin.random.Random

/** Filter chips shown on Hero Select and Upgrade screens. */
enum class HeroFilter(val label: String) {
    SEMUA("Semua"),
    JARAK_DEKAT("Jarak Dekat"),
    JARAK_JAUH("Jarak Jauh"),
    PEMULA("Gampang Buat Pemula")
}

enum class HeroBadge(val label: String) {
    BARU("BARU"),
    DIUBAH("DIUBAH")
}

data class SkillInfoEntry(
    val slot: Int, // 1..3
    val name: String,
    val cooldownSec: Float,
    val damageText: String,
    val effects: String,
    val description: String
)

data class HeroStatsSnapshot(
    val hp: Int,
    val punchDamage: Int,
    val kickDamage: Int,
    val speedPct: Int,
    val defensePct: Int, // % damage reduced while blocking = (1 - blockDamageFactor) * 100
    val hpRatio: Float,
    val punchRatio: Float,
    val kickRatio: Float,
    val speedRatio: Float,
    val defenseRatio: Float
)

data class HeroInfoData(
    val id: CharacterId,
    val name: String,
    val rangeLabel: String, // "Jarak Dekat" / "Jarak Jauh" / "Seimbang"
    val difficultyLabel: String, // "Gampang" / "Sedang" / "Susah"
    val isBeginnerFriendly: Boolean,
    val badge: HeroBadge?,
    val stats: HeroStatsSnapshot,
    val skills: List<SkillInfoEntry>,
    val ultName: String,
    val ultDamageText: String,
    val ultEffects: String,
    val ultDesc: String,
    val passiveName: String,
    val passiveTrigger: String,
    val passiveEffect: String,
    val combos: List<String>,
    val strongAgainst: String,
    val weakAgainst: String
)

/**
 * Single source of truth for Hero Info, Filter, Favorite sorting, Random picker, and Badges.
 * ALL base stats & damages are computed directly from live GameData + BattleEngine constants
 * (base punch 34f, base kick 48f, roster damage scale 0.45f, ult scale 0.70f, Sinta Tsunami 3x350=1050).
 */
object HeroGuideData {
    private const val BASE_PUNCH = 67f
    private const val BASE_KICK = 93f
    private const val ROSTER_DMG_SCALE = 0.45f
    private const val ULT_SCALE = 1.0f

    private fun scaledDmg(raw: Float, def: CharacterDef): Int =
        (raw * def.damageMultiplier * ROSTER_DMG_SCALE).roundToInt().coerceAtLeast(1)

    private fun ultDmg(raw: Float, def: CharacterDef): Int =
        (raw * ULT_SCALE).coerceAtMost(1200f).roundToInt().coerceAtLeast(50)

    private val botBrain = BotBrain()

    fun rangeLabelOf(id: CharacterId): String = when (botBrain.rangeArchetype(id)) {
        BotBrain.HeroRange.MELEE -> "Jarak Dekat"
        BotBrain.HeroRange.RANGED -> "Jarak Jauh"
        BotBrain.HeroRange.MID -> "Seimbang"
    }

    fun badgeOf(id: CharacterId): HeroBadge? = when (id) {
        // 4 newer original heroes marked BARU
        CharacterId.MORVA, CharacterId.JUSIN, CharacterId.SERA, CharacterId.DAMAR -> HeroBadge.BARU
        // Rebalanced / buffed / updated passives marked DIUBAH
        CharacterId.SINTA, CharacterId.BIMO, CharacterId.GILANG, CharacterId.KIAN,
        CharacterId.DEWI, CharacterId.TANIA, CharacterId.NADIA, CharacterId.FAJAR,
        CharacterId.TIKO, CharacterId.KIRA, CharacterId.BESI, CharacterId.CACA -> HeroBadge.DIUBAH
        else -> null
    }

    fun isBeginnerFriendly(id: CharacterId): Boolean = id in setOf(
        CharacterId.EZA, CharacterId.RAKA, CharacterId.SINTA, CharacterId.BIMO,
        CharacterId.DEWI, CharacterId.FAJAR, CharacterId.KIAN, CharacterId.LUNA
    )

    fun difficultyLabelOf(id: CharacterId): String = when (id) {
        CharacterId.EZA, CharacterId.RAKA, CharacterId.SINTA, CharacterId.BIMO,
        CharacterId.DEWI, CharacterId.FAJAR, CharacterId.KIAN, CharacterId.LUNA -> "Gampang"
        CharacterId.MORVA, CharacterId.JUSIN, CharacterId.SERA, CharacterId.DAMAR,
        CharacterId.DALANG, CharacterId.KIRA, CharacterId.CACA, CharacterId.TIKO,
        CharacterId.BAYANGAN_EZA -> "Susah"
        else -> "Sedang"
    }

    fun matchesFilter(id: CharacterId, filter: HeroFilter): Boolean = when (filter) {
        HeroFilter.SEMUA -> true
        HeroFilter.JARAK_DEKAT -> botBrain.rangeArchetype(id) == BotBrain.HeroRange.MELEE
        HeroFilter.JARAK_JAUH -> botBrain.rangeArchetype(id) == BotBrain.HeroRange.RANGED
        HeroFilter.PEMULA -> isBeginnerFriendly(id)
    }

    fun filterAndSort(
        roster: List<CharacterDef>,
        filter: HeroFilter,
        favorites: Set<CharacterId>
    ): List<CharacterDef> {
        return roster
            .filter { matchesFilter(it.id, filter) }
            .sortedWith(compareByDescending<CharacterDef> { favorites.contains(it.id) })
    }

    fun pickRandomHero(
        availableIds: List<CharacterId>,
        currentId: CharacterId?,
        rng: Random = Random.Default
    ): CharacterId {
        if (availableIds.isEmpty()) return CharacterId.EZA
        if (availableIds.size == 1) return availableIds.first()
        val candidates = if (currentId != null) availableIds.filter { it != currentId } else availableIds
        return if (candidates.isNotEmpty()) candidates[rng.nextInt(candidates.size)] else availableIds.first()
    }

    fun getInfo(id: CharacterId): HeroInfoData {
        val def = GameData.getCharacter(id)
        val playable = GameData.playableCharacters
        val maxHp = playable.maxOf { it.maxHp }.coerceAtLeast(1)
        val maxPunch = playable.maxOf { scaledDmg(BASE_PUNCH, it) }.coerceAtLeast(1)
        val maxKick = playable.maxOf { scaledDmg(BASE_KICK, it) }.coerceAtLeast(1)
        val maxSpeed = playable.maxOf { it.speedMultiplier }.coerceAtLeast(0.1f)
        val maxDef = playable.maxOf { 1f - it.blockDamageFactor }.coerceAtLeast(0.1f)

        val punch = scaledDmg(BASE_PUNCH, def)
        val kick = scaledDmg(BASE_KICK, def)
        val defPct = ((1f - def.blockDamageFactor) * 100f).roundToInt()

        val stats = HeroStatsSnapshot(
            hp = def.maxHp,
            punchDamage = punch,
            kickDamage = kick,
            speedPct = (def.speedMultiplier * 100f).roundToInt(),
            defensePct = defPct,
            hpRatio = (def.maxHp.toFloat() / maxHp).coerceIn(0.1f, 1f),
            punchRatio = (punch.toFloat() / maxPunch).coerceIn(0.1f, 1f),
            kickRatio = (kick.toFloat() / maxKick).coerceIn(0.1f, 1f),
            speedRatio = (def.speedMultiplier / maxSpeed).coerceIn(0.1f, 1f),
            defenseRatio = ((1f - def.blockDamageFactor) / maxDef).coerceIn(0.1f, 1f)
        )

        val (skillNums, ultNum, ultFx) = exactCombatNumbers(id, def)
        val skills = def.skills.mapIndexed { idx, s ->
            val meta = skillNums.getOrNull(idx) ?: ("~${scaledDmg(100f, def)} dmg" to "-")
            SkillInfoEntry(
                slot = s.slot,
                name = s.name,
                cooldownSec = s.cooldown,
                damageText = meta.first,
                effects = meta.second,
                description = s.shortDesc
            )
        }

        val (pTrigger, pEffect) = passiveBreakdown(id, def)
        val (strong, weak) = matchups(id)

        return HeroInfoData(
            id = id,
            name = def.name,
            rangeLabel = rangeLabelOf(id),
            difficultyLabel = difficultyLabelOf(id),
            isBeginnerFriendly = isBeginnerFriendly(id),
            badge = badgeOf(id),
            stats = stats,
            skills = skills,
            ultName = def.ultimateName,
            ultDamageText = ultNum,
            ultEffects = ultFx,
            ultDesc = def.ultimateDesc,
            passiveName = def.passiveName.ifEmpty { "-" },
            passiveTrigger = pTrigger,
            passiveEffect = pEffect,
            combos = combosFor(id),
            strongAgainst = strong,
            weakAgainst = weak
        )
    }

    private fun exactCombatNumbers(
        id: CharacterId,
        def: CharacterDef
    ): Triple<List<Pair<String, String>>, String, String> = when (id) {
        CharacterId.EZA -> Triple(
            listOf(
                "3x ${scaledDmg(38f, def)} (${scaledDmg(114f, def)})" to "Tebasan cepat 3x",
                "0 dmg" to "Teleport belakang + slow 2.2 dtk",
                "3x ${scaledDmg(52f, def)} (${scaledDmg(156f, def)})" to "3 bola orbit lalu menembak"
            ),
            "${ultDmg(1080f, def)} dmg",
            "Stun berlutut 2 dtk + buff dmg x1.3 (2.6 dtk)"
        )
        CharacterId.BAYANGAN_EZA -> Triple(
            listOf(
                "3x ${scaledDmg(38f, def)} (${scaledDmg(114f, def)})" to "3 cakar bayangan cepat",
                "0 dmg" to "Teleport + slow 2.2 dtk",
                "3x ${scaledDmg(52f, def)} (${scaledDmg(156f, def)})" to "3 bola roh gelap"
            ),
            "${ultDmg(1080f, def)} dmg",
            "Rantai kehampaan 2 dtk + buff dmg x1.3"
        )
        CharacterId.RAKA -> Triple(
            listOf(
                "${scaledDmg(100f, def)} dmg" to "Bakar 5 dtk (10 dmg/dtk)",
                "${scaledDmg(128f, def)} dmg" to "Ledakan tanah + bakar 5 dtk",
                "${scaledDmg(130f, def)} dmg (krit x1.5)" to "Perisai api 4 dtk + bakar"
            ),
            "${ultDmg(1020f, def)} dmg (maks 1200)",
            "Bakar 5 dtk + peluang kritikal 25%"
        )
        CharacterId.SINTA -> Triple(
            listOf(
                "3x ${scaledDmg(36f, def)} (${scaledDmg(108f, def)})" to "Tembus + slow 2.5 dtk",
                "Area pusaran" to "Tarik musuh ke tengah 1.5 dtk",
                "${scaledDmg(148f, def)} dmg" to "Dorong jauh + slow 2 dtk"
            ),
            "3x 350 (1050 dmg)",
            "3 tsunami lebar sedikit mengarah ke musuh + slow 3 dtk (bisa diblok!)"
        )
        CharacterId.BIMO -> Triple(
            listOf(
                "${scaledDmg(104f, def)} dmg" to "Maju + dorong musuh",
                "${scaledDmg(110f, def)} dmg" to "Akar ikat kaki 1.5 dtk",
                "5x ${scaledDmg(28f, def)} (${scaledDmg(140f, def)})" to "Perisai kayu 200 HP (8 dtk)"
            ),
            "${ultDmg(1000f, def)} dmg",
            "Akar raksasa mengikat kaki 1.5 dtk"
        )
        CharacterId.DEWI -> Triple(
            listOf(
                "${scaledDmg(110f, def)} dmg" to "Laser petir lurus jarak jauh",
                "${scaledDmg(120f, def)} dmg" to "Terbang tembus + slow 1.6 dtk",
                "${scaledDmg(160f, def)} dmg" to "Bola petir besar + dorong keras"
            ),
            "5x 210 (1050 dmg)",
            "5 sambaran petir mengikuti posisi musuh"
        )
        CharacterId.TANIA -> Triple(
            listOf(
                "${scaledDmg(95f, def)} dmg" to "Racun 3.5 dtk + slow 2 dtk",
                "DoT area (14/dtk)" to "Genangan racun 3.6 dtk di lantai",
                "${scaledDmg(148f, def)} dmg" to "Gigitan ular + racun 4 dtk"
            ),
            "${ultDmg(980f, def)} dmg",
            "Stun 1.4 dtk + racun 4.5 dtk"
        )
        CharacterId.GILANG -> Triple(
            listOf(
                "${scaledDmg(96f, def)} dmg" to "Proyektil tembus super cepat",
                "Angin berjalan 2.8 dtk" to "Tornado mengangkat musuh",
                "${scaledDmg(152f, def)} dmg" to "Lompat menerkam + dorong keras"
            ),
            "10x 105 (1050 dmg)",
            "10 tebasan super cepat mengejar musuh"
        )
        CharacterId.NADIA -> Triple(
            listOf(
                "3x ${scaledDmg(36f, def)} (${scaledDmg(108f, def)})" to "Proyektil es + slow 2.5 dtk",
                "${scaledDmg(128f, def)} dmg" to "Hujan es + slow 3.5 dtk",
                "${scaledDmg(135f, def)} dmg" to "Beku total 2 dtk + tembok es"
            ),
            "${ultDmg(1050f, def)} dmg",
            "Beku 1.5 dtk + slow 5 dtk"
        )
        CharacterId.FAJAR -> Triple(
            listOf(
                "${scaledDmg(108f, def)} dmg" to "Tebasan cahaya tembus lebar",
                "0 dmg" to "Perisai cahaya 3.5 dtk (kurangi 50% + pantul)",
                "${scaledDmg(152f, def)} dmg" to "Lompatan singa + dorong keras"
            ),
            "${ultDmg(1000f, def)} dmg",
            "Pedang langit jatuh + stun 1.4 dtk"
        )
        CharacterId.KIAN -> Triple(
            listOf(
                "6x ${scaledDmg(18f, def)} (${scaledDmg(108f, def)})" to "6 tinju batu beruntun",
                "${scaledDmg(135f, def)} dmg" to "Batu meledak + lempar ke atas",
                "${scaledDmg(180f, def)} dmg" to "Super armor -50% dmg (2 dtk) + uppercut"
            ),
            "18x 60 (1080 dmg)",
            "Super armor -50% dmg (2.8 dtk) + 18 tinju batu"
        )
        CharacterId.LUNA -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "1000 dmg",
            def.ultimateDesc
        )
        CharacterId.TIKO -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "950 dmg",
            def.ultimateDesc
        )
        CharacterId.MELODI -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "1020 dmg",
            def.ultimateDesc
        )
        CharacterId.KIRA -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "1000 dmg",
            def.ultimateDesc
        )
        CharacterId.INKA -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "1050 dmg",
            def.ultimateDesc
        )
        CharacterId.BESI -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "1060 dmg",
            def.ultimateDesc
        )
        CharacterId.PASIR -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "1040 dmg",
            def.ultimateDesc
        )
        CharacterId.DALANG -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "1020 dmg",
            def.ultimateDesc
        )
        CharacterId.CACA -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "940 dmg + 2 Summon",
            def.ultimateDesc
        )
        CharacterId.KEPALA_SEKOLAH_IBLIS -> Triple(
            listOf(
                extractDmg(def.skills.getOrNull(0)?.shortDesc ?: "", def) to "Efek kontrol / utilitas",
                extractDmg(def.skills.getOrNull(1)?.shortDesc ?: "", def) to "Efek area / mobilitas",
                extractDmg(def.skills.getOrNull(2)?.shortDesc ?: "", def) to "Efek khas hero"
            ),
            "1100 dmg",
            def.ultimateDesc
        )
        CharacterId.MORVA -> Triple(
            listOf(
                "4% Max HP (~200 dmg, maks 220)" to "Damage persen HP musuh",
                "2 malaikat (1%/hit, maks 9%)" to "Summon malaikat maut 180 HP",
                "${(99f * ROSTER_DMG_SCALE).roundToInt()} dmg" to "Sembuh +160 HP Morva"
            ),
            "20% Max HP (1000 dmg)",
            "Eksekusi langsung jika HP musuh ≤15%"
        )
        CharacterId.JUSIN -> Triple(
            listOf(
                "${(76f * ROSTER_DMG_SCALE).roundToInt()}–${(99f * ROSTER_DMG_SCALE).roundToInt()} dmg" to "Bonus mark +3 dtk jika musuh bertanda",
                "${(36f * ROSTER_DMG_SCALE).roundToInt()} dmg" to "Tarik + Karma Mark 6 dtk (bagi dmg 50/50)",
                "${(36f * ROSTER_DMG_SCALE).roundToInt()} dmg" to "Teleport + bayangan + perisai 180 HP"
            ),
            "Pantul 100% dmg (bertahan)",
            "10 dtk meditasi: pantul semua dmg/efek + pulih 20 HP/dtk"
        )
        CharacterId.SERA -> Triple(
            listOf(
                "${(72f * ROSTER_DMG_SCALE).roundToInt()} dmg" to "Segel anti-sembuh & anti-energi 7 dtk",
                "${(76f * ROSTER_DMG_SCALE).roundToInt()} dmg" to "Slow 50% + hapus summon (+80 HP/summon)",
                "Debuff mark" to "Kunci Kubur 10 dtk: +30% dmg & matikan bangkit"
            ),
            "624 + 5x78 (1014 dmg)",
            "Stun 2 dtk + racun 78/dtk + kunci summon 10 dtk"
        )
        CharacterId.DAMAR -> Triple(
            listOf(
                "Jahat: ${(95f * ROSTER_DMG_SCALE).roundToInt()} | Baik: ${(63f * ROSTER_DMG_SCALE).roundToInt()}" to "Jahat bakar | Baik sembuh +150 HP",
                "Jahat: ${(81f * ROSTER_DMG_SCALE).roundToInt()} | Baik: 0" to "Jahat takut 2 dtk | Baik perisai 280 HP",
                "0 dmg" to "Tukar kodam, skill berikut +50% + kebal stun 1 dtk"
            ),
            "5x 200 (1000 dmg)",
            "Gabung 2 kodam 10 dtk: bakar + sedot darah + perisai 250 + 5 tembakan"
        )
        else -> {
            val s1 = (def.skills.getOrNull(0)?.shortDesc ?: "").let { extractDmg(it, def) }
            val s2 = (def.skills.getOrNull(1)?.shortDesc ?: "").let { extractDmg(it, def) }
            val s3 = (def.skills.getOrNull(2)?.shortDesc ?: "").let { extractDmg(it, def) }
            Triple(
                listOf(
                    s1 to "Efek kontrol / utilitas",
                    s2 to "Efek area / mobilitas",
                    s3 to "Efek khas hero"
                ),
                "950 dmg",
                def.ultimateDesc
            )
        }
    }

    private fun extractDmg(text: String, def: CharacterDef, isUlt: Boolean = false): String {
        val m = Regex("""(\d{2,3})\s*(dmg|damage)?""", RegexOption.IGNORE_CASE).find(text)
        val raw = m?.groupValues?.getOrNull(1)?.toFloatOrNull()
        return if (raw != null) {
            val scaled = if (isUlt) (raw * ROSTER_DMG_SCALE).roundToInt() else (raw * ROSTER_DMG_SCALE).roundToInt()
            "~$scaled dmg"
        } else {
            if (isUlt) "~${ultDmg(300f, def)} dmg" else "Efek taktis"
        }
    }

    private fun passiveBreakdown(id: CharacterId, def: CharacterDef): Pair<String, String> = when (id) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA ->
            "Saat serangan/skill kena musuh" to "Kecepatan naik +6% selama 3.5 dtk (maks 3 tumpuk = +18%)."
        CharacterId.RAKA ->
            "Saat tendangan atau skill kena musuh" to "Membakar musuh 8 dmg/dtk selama 3 dtk (CD 3.5 dtk)."
        CharacterId.SINTA ->
            "Saat serangan/skill kena musuh" to "Memberi efek basah (slow 1.8 dtk, CD 4.5 dtk)."
        CharacterId.BIMO ->
            "Setiap 3 pukulan/tendangan mendarat" to "Pulihkan +70 perisai kayu (maks 220) dan beri 25 dmg daun."
        CharacterId.DEWI ->
            "Setiap 3 serangan kena musuh" to "Dewi & rekan terdekat pulih +60 HP + cepat +10% selama 2 dtk (CD 5 dtk)."
        CharacterId.TANIA ->
            "Saat pukulan/tendangan kena musuh" to "Racun 10 dmg/dtk selama 3 dtk (CD 4 dtk)."
        CharacterId.GILANG ->
            "Setiap 4 serangan/skill" to "Angin Penebas 3 dtk: cepat +18% & +45 dmg angin bonus (CD 3.5 dtk)."
        CharacterId.NADIA ->
            "Setiap 3 hit kena dalam 4 dtk" to "Memberi slow 1.8 dtk (ada jeda kebal singkat sesudahnya)."
        CharacterId.FAJAR ->
            "Selama HP di atas 50%" to "Semua serangan Fajar mendapat bonus damage +10%."
        CharacterId.KIAN ->
            "Setiap hit beruntun (reset 3.5 dtk)" to "Tumpuk Momentum (maks 5): +4% dmg keluar & -4% dmg masuk per tumpuk."
        CharacterId.MORVA ->
            "Saat HP pertama kali habis" to "Bangkit 60% HP (1.5 dtk kebal), ledak 75 dmg & slow 1.5 dtk; lalu dmg +20% tapi kena +25%."
        CharacterId.JUSIN ->
            "Saat menerima dmg > 80 (luar Ulti)" to "Pulih 30% dari damage itu (CD 5.5 dtk)."
        CharacterId.SERA ->
            "Saat terkena dmg % atau > 150 dmg" to "Dmg % maks 150, kebal eksekusi; dapat perisai 100 HP (CD 6 dtk)."
        CharacterId.DAMAR ->
            "Aktif sesuai kodam yang dipilih" to "Jahat: sedot darah 15% & bakar 8/dtk. Baik: pulih 18 HP/dtk."
        else -> "Aktif otomatis saat bertarung" to def.passiveDesc
    }

    private fun combosFor(id: CharacterId): List<String> = when (id) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA -> listOf(
            "Pukul, Pukul, Tendang, Skill 1",
            "Skill 2 (teleport), Pukul, Tendang, Ulti",
            "Skill 3 (bola orbit), Tendang, Skill 1"
        )
        CharacterId.RAKA -> listOf(
            "Pukul, Pukul, Tendang, Skill 1",
            "Skill 2 (lompat ledak), Pukul, Skill 3",
            "Pukul, Tendang, Skill 1, Ulti"
        )
        CharacterId.SINTA -> listOf(
            "Skill 2 (pusaran), Skill 1 (panah), Skill 3",
            "Skill 2, Pukul, Tendang, Ulti",
            "Skill 1, Mundur, Skill 3"
        )
        CharacterId.BIMO -> listOf(
            "Pukul, Pukul, Tendang, Skill 1",
            "Skill 2 (akar), Pukul, Pukul, Skill 3",
            "Skill 2, Tendang, Ulti"
        )
        CharacterId.DEWI -> listOf(
            "Skill 1 (petir lurus), Skill 2 (kilat), Tendang",
            "Pukul, Pukul, Skill 3, Skill 1",
            "Skill 2, Pukul, Tendang, Ulti"
        )
        CharacterId.TANIA -> listOf(
            "Skill 1 (cambuk), Skill 2 (racun), Skill 3",
            "Pukul, Pukul, Tendang, Skill 1",
            "Skill 2, Skill 3 (gigit), Ulti"
        )
        CharacterId.GILANG -> listOf(
            "Pukul, Pukul, Tendang, Skill 3",
            "Skill 2 (tornado), Skill 1 (cakar angin)",
            "Pukul, Tendang, Skill 1, Ulti"
        )
        CharacterId.NADIA -> listOf(
            "Skill 1 (kipas es), Skill 2 (hujan es)",
            "Skill 3 (beku total), Pukul, Tendang, Skill 1",
            "Skill 3 (beku), Ulti"
        )
        CharacterId.FAJAR -> listOf(
            "Pukul, Pukul, Tendang, Skill 1",
            "Skill 2 (perisai), Skill 3 (singa), Pukul",
            "Pukul, Tendang, Ulti"
        )
        CharacterId.KIAN -> listOf(
            "Pukul, Pukul, Tendang, Skill 1",
            "Skill 2 (tanah), Pukul, Skill 3 (uppercut)",
            "Skill 3 (armor), Tendang, Ulti"
        )
        CharacterId.MORVA -> listOf(
            "Skill 2 (malaikat), Skill 1 (tangan kubur)",
            "Pukul, Pukul, Skill 3 (sedot), Skill 1",
            "Skill 1, Skill 3, Ulti (eksekusi ≤15% HP)"
        )
        CharacterId.JUSIN -> listOf(
            "Skill 2 (karma mark), Pukul, Skill 1",
            "Skill 3 (langkah cermin), Tendang, Skill 1",
            "Skill 2, Blok/Tahan lalu Ulti"
        )
        CharacterId.SERA -> listOf(
            "Skill 1 (segel), Skill 2 (lentera), Skill 3",
            "Skill 3 (kunci kubur), Pukul, Tendang, Skill 1",
            "Skill 1, Ulti (stun keras + racun)"
        )
        CharacterId.DAMAR -> listOf(
            "Skill 3 (ganti kodam), Skill 1 (bonus +50%), Pukul",
            "Jahat: Skill 2 (takut), Pukul, Tendang, Skill 1",
            "Baik: Skill 2 (perisai), Skill 1 (sembuh), Ulti"
        )
        else -> listOf(
            "Pukul, Pukul, Tendang, Skill 1",
            "Skill 2, Pukul, Tendang, Skill 3",
            "Pukul, Tendang, Ulti"
        )
    }

    private fun matchups(id: CharacterId): Pair<String, String> = when (id) {
        CharacterId.EZA, CharacterId.BAYANGAN_EZA ->
            "Hero lambat (Tiko, Besi) karena teleport Skill 2 gampang menembus belakang." to
                "Hero dengan armor/pantul (Kian, Jusin) yang menahan kombo cakar."
        CharacterId.RAKA ->
            "Hero rapuh jarak jauh (Melodi, Caca) saat Raka berhasil menempel & membakar." to
                "Sinta & Nadia karena elemen air/es gampang menahan dan melambatkan."
        CharacterId.SINTA ->
            "Hero jarak dekat (Raka, Kian) karena dorongan arus & tsunami lebar menjaga jarak." to
                "Hero super cepat/teleport (Dewi, Eza) yang bisa lompat di belakang gelombang."
        CharacterId.BIMO ->
            "Hero agresif jarak dekat karena perisai kayu + akar 1.5 dtk menghentikan serangan." to
                "Hero jarak jauh (Sinta, Dewi) yang mencicil dari luar jangkauan akar."
        CharacterId.DEWI ->
            "Hero lambat & berat (Besi, Tiko, Kian) karena laser & kecepatan tinggi sulit dikejar." to
                "Hero anti-proyektil/pantul (Besi, Jusin) saat Skill 1 mudah diblokir."
        CharacterId.TANIA ->
            "Hero yang suka diam di satu titik karena genangan racun terus menguras darah." to
                "Hero cepat/teleport (Eza, Dewi) yang gampang keluar dari area racun."
        CharacterId.GILANG ->
            "Hero jarak jauh yang lambat menembak karena tornado & lompatan terus menekan." to
                "Hero dengan stun/beku keras (Nadia, Sera) yang memutus kombo cepat."
        CharacterId.NADIA ->
            "Hero kombo cepat (Gilang, Eza) karena slow 50% & beku merusak ritme serang." to
                "Hero kebal CC/jarak jauh (Damar Ulti, Dewi) yang tidak mudah didekati."
        CharacterId.FAJAR ->
            "Hero tukang pukul biasa karena perisai cahaya mengurangi dmg & memantulkan." to
                "Hero dengan stun/tarikan (Luna, Sera) yang menembus posisi bertahan."
        CharacterId.KIAN ->
            "Hero jarak dekat tanpa CC karena super armor & Momentum bikin adu pukul menang." to
                "Hero jarak jauh pelambat (Sinta, Nadia) yang terus lari sambil menembak."
        CharacterId.MORVA ->
            "Hero tebal & bertarung lama karena damage persen HP selalu terasa sakit." to
                "Sera (Anti Vonis) karena damage % dibatasi, kebal eksekusi & matikan bangkit."
        CharacterId.JUSIN ->
            "Hero burst tinggi (Raka, Eza) karena Karma Mark & Ulti memantulkan serangan sendiri." to
                "Hero kontrol/segel (Sera, Nadia) yang menahan tanpa memberi hit besar."
        CharacterId.SERA ->
            "Morva, Damar, & summoner (Caca, Inka, Kira) karena segel sembuh & hapus summon." to
                "Hero petinju murni tanpa summon (Kian, Gilang) yang tetap sakit dari pukul."
        CharacterId.DAMAR ->
            "Pertarungan panjang karena bisa ganti mode Baik saat sekarat untuk sembuh." to
                "Sera karena segel anti-sembuh menghentikan pemulihan mode Baik."
        else ->
            "Lawan yang lambat atau tidak sabar menyerang tanpa blok." to
                "Lawan jarak jauh yang pandai menjaga jarak dan memblokir skill."
    }
}
