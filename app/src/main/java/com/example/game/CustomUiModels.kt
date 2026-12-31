package com.example.game

import org.json.JSONObject

/**
 * Exactly 3 built-in presets for Custom UI (per user spec):
 * - STANDAR: default balanced positions
 * - JEMPOL_KANAN: attack/skills clustered right-bottom, movement left-bottom (two-thumb layout)
 * - MINIMALIS: smaller & more translucent controls for an uncluttered arena
 */
enum class CustomUiPreset(val label: String, val desc: String) {
    STANDAR("Standar", "Posisi tombol bawaan game"),
    JEMPOL_KANAN("Jempol Kanan", "Serangan kumpul kanan bawah, gerak kiri bawah"),
    MINIMALIS("Minimalis", "Lebih kecil & transparan agar layar lega")
}

/** Normalized center position within the battle controls container (0f..1f). */
data class UiPos(val nx: Float, val ny: Float) {
    fun clamped(): UiPos = UiPos(nx.coerceIn(0.05f, 0.95f), ny.coerceIn(0.14f, 0.93f))
}

data class CustomUiConfig(
    val preset: CustomUiPreset = CustomUiPreset.STANDAR,
    val alpha: Float = DEFAULT_ALPHA,
    val scale: Float = DEFAULT_SCALE,
    val positions1P: Map<String, UiPos> = defaultPositions1P(CustomUiPreset.STANDAR),
    val positions2P: Map<String, UiPos> = defaultPositions2P(CustomUiPreset.STANDAR),
    val scales1P: Map<String, Float> = emptyMap(),
    val scales2P: Map<String, Float> = emptyMap()
) {
    fun clamped(): CustomUiConfig = copy(
        alpha = alpha.coerceIn(MIN_ALPHA, MAX_ALPHA),
        scale = scale.coerceIn(MIN_SCALE, MAX_SCALE),
        positions1P = defaultPositions1P(CustomUiPreset.STANDAR).mapValues { (k, def) ->
            (positions1P[k] ?: def).clamped()
        },
        positions2P = defaultPositions2P(CustomUiPreset.STANDAR).mapValues { (k, def) ->
            (positions2P[k] ?: def).clamped()
        },
        scales1P = scales1P
            .filterKeys { it in KEYS_1P }
            .mapValues { (_, v) -> v.coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE) },
        scales2P = scales2P
            .filterKeys { it in KEYS_2P }
            .mapValues { (_, v) -> v.coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE) }
    )

    fun pos1P(key: String): UiPos = (positions1P[key] ?: defaultPositions1P(CustomUiPreset.STANDAR)[key] ?: UiPos(0.5f, 0.5f)).clamped()
    fun pos2P(key: String): UiPos = (positions2P[key] ?: defaultPositions2P(CustomUiPreset.STANDAR)[key] ?: UiPos(0.5f, 0.5f)).clamped()

    fun scale1P(key: String): Float = (scales1P[key] ?: scale).coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE)
    fun scale2P(key: String): Float = (scales2P[key] ?: scale).coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE)

    fun withButtonScale(key: String, value: Float, is2P: Boolean): CustomUiConfig {
        val clampedVal = value.coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE)
        return if (is2P) {
            copy(scales2P = scales2P + (key to clampedVal))
        } else {
            copy(scales1P = scales1P + (key to clampedVal))
        }
    }

    fun toJsonString(): String = runCatching {
        val root = JSONObject()
        root.put("preset", preset.name)
        root.put("alpha", alpha.coerceIn(MIN_ALPHA, MAX_ALPHA).toDouble())
        root.put("scale", scale.coerceIn(MIN_SCALE, MAX_SCALE).toDouble())

        val p1Obj = JSONObject()
        positions1P.forEach { (k, v) ->
            p1Obj.put(k, JSONObject().put("x", v.nx.toDouble()).put("y", v.ny.toDouble()))
        }
        root.put("p1", p1Obj)

        val p2Obj = JSONObject()
        positions2P.forEach { (k, v) ->
            p2Obj.put(k, JSONObject().put("x", v.nx.toDouble()).put("y", v.ny.toDouble()))
        }
        root.put("p2", p2Obj)

        val s1Obj = JSONObject()
        scales1P.forEach { (k, v) ->
            s1Obj.put(k, v.coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE).toDouble())
        }
        root.put("s1", s1Obj)

        val s2Obj = JSONObject()
        scales2P.forEach { (k, v) ->
            s2Obj.put(k, v.coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE).toDouble())
        }
        root.put("s2", s2Obj)
        root.toString()
    }.getOrDefault("")

    companion object {
        const val MIN_ALPHA = 0.25f
        const val MAX_ALPHA = 1.0f
        const val DEFAULT_ALPHA = 0.92f

        const val MIN_SCALE = 0.70f
        const val MAX_SCALE = 1.35f
        const val MIN_PER_BUTTON_SCALE = 0.70f
        const val MAX_PER_BUTTON_SCALE = 1.45f
        const val DEFAULT_SCALE = 1.0f

        val KEYS_1P = listOf(
            "left", "right", "jump", "block",
            "punch", "kick", "skill1", "skill2", "skill3", "ult"
        )

        val KEYS_2P = listOf(
            "p1_left", "p1_right", "p1_jump", "p1_block", "p1_punch", "p1_kick", "p1_ult",
            "p2_left", "p2_right", "p2_jump", "p2_block", "p2_punch", "p2_kick", "p2_ult"
        )

        fun labelForKey(key: String): String = when (key) {
            "left" -> "Kiri"
            "right" -> "Kanan"
            "jump" -> "Lompat"
            "block" -> "Blok"
            "punch" -> "Pukul"
            "kick" -> "Tendang"
            "skill1" -> "S1"
            "skill2" -> "S2"
            "skill3" -> "S3"
            "ult" -> "ULTI"
            "p1_left" -> "P1 ◀"
            "p1_right" -> "P1 ▶"
            "p1_jump" -> "P1 ▲"
            "p1_block" -> "P1 Blok"
            "p1_punch" -> "P1 Pkl"
            "p1_kick" -> "P1 Tdg"
            "p1_ult" -> "P1 ULT"
            "p2_left" -> "P2 ◀"
            "p2_right" -> "P2 ▶"
            "p2_jump" -> "P2 ▲"
            "p2_block" -> "P2 Blok"
            "p2_punch" -> "P2 Pkl"
            "p2_kick" -> "P2 Tdg"
            "p2_ult" -> "P2 ULT"
            else -> key
        }

        fun defaultPositions1P(preset: CustomUiPreset): Map<String, UiPos> = when (preset) {
            CustomUiPreset.STANDAR -> mapOf(
                "left" to UiPos(0.085f, 0.84f),
                "right" to UiPos(0.185f, 0.84f),
                "jump" to UiPos(0.605f, 0.84f),
                "block" to UiPos(0.795f, 0.67f),
                "skill1" to UiPos(0.695f, 0.84f),
                "skill2" to UiPos(0.705f, 0.66f),
                "skill3" to UiPos(0.610f, 0.66f),
                "punch" to UiPos(0.810f, 0.84f),
                "kick" to UiPos(0.910f, 0.84f),
                "ult" to UiPos(0.900f, 0.66f)
            )
            CustomUiPreset.JEMPOL_KANAN -> mapOf(
                "left" to UiPos(0.085f, 0.86f),
                "right" to UiPos(0.190f, 0.86f),
                "jump" to UiPos(0.138f, 0.67f),
                "block" to UiPos(0.640f, 0.87f),
                "skill1" to UiPos(0.720f, 0.72f),
                "skill2" to UiPos(0.785f, 0.57f),
                "skill3" to UiPos(0.660f, 0.59f),
                "punch" to UiPos(0.820f, 0.86f),
                "kick" to UiPos(0.918f, 0.84f),
                "ult" to UiPos(0.905f, 0.62f)
            )
            CustomUiPreset.MINIMALIS -> mapOf(
                "left" to UiPos(0.070f, 0.87f),
                "right" to UiPos(0.155f, 0.87f),
                "jump" to UiPos(0.660f, 0.87f),
                "block" to UiPos(0.835f, 0.73f),
                "skill1" to UiPos(0.742f, 0.87f),
                "skill2" to UiPos(0.750f, 0.72f),
                "skill3" to UiPos(0.668f, 0.72f),
                "punch" to UiPos(0.840f, 0.87f),
                "kick" to UiPos(0.926f, 0.87f),
                "ult" to UiPos(0.920f, 0.72f)
            )
        }

        fun defaultPositions2P(preset: CustomUiPreset): Map<String, UiPos> = when (preset) {
            CustomUiPreset.STANDAR -> mapOf(
                "p1_left" to UiPos(0.065f, 0.87f),
                "p1_jump" to UiPos(0.135f, 0.87f),
                "p1_right" to UiPos(0.205f, 0.87f),
                "p1_punch" to UiPos(0.065f, 0.70f),
                "p1_kick" to UiPos(0.135f, 0.70f),
                "p1_block" to UiPos(0.205f, 0.70f),
                "p1_ult" to UiPos(0.275f, 0.70f),
                "p2_left" to UiPos(0.795f, 0.87f),
                "p2_jump" to UiPos(0.865f, 0.87f),
                "p2_right" to UiPos(0.935f, 0.87f),
                "p2_ult" to UiPos(0.725f, 0.70f),
                "p2_block" to UiPos(0.795f, 0.70f),
                "p2_kick" to UiPos(0.865f, 0.70f),
                "p2_punch" to UiPos(0.935f, 0.70f)
            )
            CustomUiPreset.JEMPOL_KANAN -> mapOf(
                "p1_left" to UiPos(0.070f, 0.88f),
                "p1_jump" to UiPos(0.140f, 0.71f),
                "p1_right" to UiPos(0.180f, 0.88f),
                "p1_punch" to UiPos(0.295f, 0.88f),
                "p1_kick" to UiPos(0.375f, 0.84f),
                "p1_block" to UiPos(0.295f, 0.70f),
                "p1_ult" to UiPos(0.375f, 0.66f),
                "p2_left" to UiPos(0.610f, 0.88f),
                "p2_jump" to UiPos(0.680f, 0.71f),
                "p2_right" to UiPos(0.720f, 0.88f),
                "p2_punch" to UiPos(0.835f, 0.88f),
                "p2_kick" to UiPos(0.920f, 0.84f),
                "p2_block" to UiPos(0.835f, 0.70f),
                "p2_ult" to UiPos(0.920f, 0.66f)
            )
            CustomUiPreset.MINIMALIS -> mapOf(
                "p1_left" to UiPos(0.060f, 0.89f),
                "p1_jump" to UiPos(0.125f, 0.89f),
                "p1_right" to UiPos(0.190f, 0.89f),
                "p1_punch" to UiPos(0.060f, 0.74f),
                "p1_kick" to UiPos(0.125f, 0.74f),
                "p1_block" to UiPos(0.190f, 0.74f),
                "p1_ult" to UiPos(0.255f, 0.74f),
                "p2_left" to UiPos(0.810f, 0.89f),
                "p2_jump" to UiPos(0.875f, 0.89f),
                "p2_right" to UiPos(0.940f, 0.89f),
                "p2_ult" to UiPos(0.745f, 0.74f),
                "p2_block" to UiPos(0.810f, 0.74f),
                "p2_kick" to UiPos(0.875f, 0.74f),
                "p2_punch" to UiPos(0.940f, 0.74f)
            )
        }

        fun fromPreset(preset: CustomUiPreset): CustomUiConfig = when (preset) {
            CustomUiPreset.STANDAR -> CustomUiConfig(
                preset = preset,
                alpha = 0.92f,
                scale = 1.0f,
                positions1P = defaultPositions1P(preset),
                positions2P = defaultPositions2P(preset)
            )
            CustomUiPreset.JEMPOL_KANAN -> CustomUiConfig(
                preset = preset,
                alpha = 0.94f,
                scale = 1.05f,
                positions1P = defaultPositions1P(preset),
                positions2P = defaultPositions2P(preset)
            )
            CustomUiPreset.MINIMALIS -> CustomUiConfig(
                preset = preset,
                alpha = 0.56f,
                scale = 0.82f,
                positions1P = defaultPositions1P(preset),
                positions2P = defaultPositions2P(preset)
            )
        }

        fun fromJsonString(raw: String?): CustomUiConfig {
            if (raw.isNullOrBlank()) return fromPreset(CustomUiPreset.STANDAR)
            return runCatching {
                val root = JSONObject(raw)
                val preset = runCatching {
                    CustomUiPreset.valueOf(root.optString("preset", CustomUiPreset.STANDAR.name))
                }.getOrDefault(CustomUiPreset.STANDAR)
                val alpha = root.optDouble("alpha", DEFAULT_ALPHA.toDouble()).toFloat().coerceIn(MIN_ALPHA, MAX_ALPHA)
                val scale = root.optDouble("scale", DEFAULT_SCALE.toDouble()).toFloat().coerceIn(MIN_SCALE, MAX_SCALE)

                val p1Map = defaultPositions1P(CustomUiPreset.STANDAR).toMutableMap()
                root.optJSONObject("p1")?.let { p1Obj ->
                    p1Map.keys.toList().forEach { key ->
                        p1Obj.optJSONObject(key)?.let { pt ->
                            p1Map[key] = UiPos(
                                pt.optDouble("x", p1Map[key]!!.nx.toDouble()).toFloat(),
                                pt.optDouble("y", p1Map[key]!!.ny.toDouble()).toFloat()
                            ).clamped()
                        }
                    }
                }

                val p2Map = defaultPositions2P(CustomUiPreset.STANDAR).toMutableMap()
                root.optJSONObject("p2")?.let { p2Obj ->
                    p2Map.keys.toList().forEach { key ->
                        p2Obj.optJSONObject(key)?.let { pt ->
                            p2Map[key] = UiPos(
                                pt.optDouble("x", p2Map[key]!!.nx.toDouble()).toFloat(),
                                pt.optDouble("y", p2Map[key]!!.ny.toDouble()).toFloat()
                            ).clamped()
                        }
                    }
                }

                val s1Map = mutableMapOf<String, Float>()
                root.optJSONObject("s1")?.let { s1Obj ->
                    KEYS_1P.forEach { key ->
                        if (s1Obj.has(key)) {
                            s1Map[key] = s1Obj.optDouble(key, scale.toDouble()).toFloat()
                                .coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE)
                        }
                    }
                }

                val s2Map = mutableMapOf<String, Float>()
                root.optJSONObject("s2")?.let { s2Obj ->
                    KEYS_2P.forEach { key ->
                        if (s2Obj.has(key)) {
                            s2Map[key] = s2Obj.optDouble(key, scale.toDouble()).toFloat()
                                .coerceIn(MIN_PER_BUTTON_SCALE, MAX_PER_BUTTON_SCALE)
                        }
                    }
                }

                CustomUiConfig(
                    preset = preset,
                    alpha = alpha,
                    scale = scale,
                    positions1P = p1Map,
                    positions2P = p2Map,
                    scales1P = s1Map,
                    scales2P = s2Map
                ).clamped()
            }.getOrDefault(fromPreset(CustomUiPreset.STANDAR))
        }
    }
}
