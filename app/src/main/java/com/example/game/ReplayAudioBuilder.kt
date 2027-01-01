package com.example.game

import kotlin.math.abs

/**
 * Sound event kinds mapped directly to the existing SoundEffectsManager waveforms.
 * No new sounds are invented; every sound is synthesized by SfxSynth (exact game math).
 */
enum class ReplaySfxKind {
    PUNCH_HIT,
    KICK_HIT,
    SKILL_HIT,
    ULT_HIT,
    BLOCK,
    WHOOSH,
    DASH,
    SKILL_CAST,
    ULT_CAST,
    KO,
    ROUND_START
}

data class ReplaySoundEvent(
    val sampleOffset: Long,
    val kind: ReplaySfxKind,
    val element: String = "SHADOW",
    val isEza: Boolean = false,
    val volume: Float = 1f,
    val pan: Float = 0f, // -1f = left, +1f = right
    val variant: Int = 0
)

/**
 * Detects frame-synchronized sound events from BattleSnapshot transitions and mixes
 * them directly into 44.1 kHz stereo 16-bit PCM in small chunks (low memory footprint).
 *
 * Note: The game currently has no background music (SoundEffectsManager.setBgm is disabled),
 * so this track mixes existing SFX only, while still tracking Ulti ducking windows if BGM
 * is ever added in the future.
 */
object ReplayAudioBuilder {
    const val OUTPUT_SAMPLE_RATE = 44100
    const val OUTPUT_CHANNELS = 2
    const val AUDIO_BIT_RATE = 128_000

    private val elements = listOf(
        "LIGHTNING", "FIRE", "WATER", "ICE", "WIND", "EARTH", "NATURE", "POISON", "LIGHT", "SHADOW"
    )

    /** Holds pre-synthesized mono 22050 Hz PCM waveforms (copied directly from SfxSynth). */
    class SfxBank {
        val punchPcms = List(3) { SfxSynth.buildImpact(0.12f, 230f - it * 18f, 70f, 0.55f, 0.55f) }
        val kickPcms = List(3) { SfxSynth.buildImpact(0.20f, 170f - it * 12f, 45f, 0.35f, 0.65f) }
        val skillHitPcms = List(3) { SfxSynth.buildImpact(0.24f, 320f - it * 30f, 50f, 0.75f, 0.60f) }
        val ultHitPcm = SfxSynth.buildKoBoom(0.32f)
        val missPcm = SfxSynth.buildWhoosh(0.10f)
        val blockPcm = SfxSynth.buildMetallicClang(0.13f, 540f)
        val dashPcm = SfxSynth.buildWhoosh(0.14f)
        val koPcm = SfxSynth.buildKoBoom(0.55f)
        val roundStartPcm = SfxSynth.buildChime(0.26f, floatArrayOf(440f, 554f, 659f))
        val ultDefaultPcm = SfxSynth.buildUltimateRoar(0.75f, 110f, 240f, false)
        val ultEzaPcm = SfxSynth.buildUltimateRoar(0.95f, 68f, 145f, true)
        val skillPcms = elements.associateWith { SfxSynth.buildElement(it, 0.55f) }
        val ultPcms = elements.associateWith { SfxSynth.buildElement(it, 1.2f) }

        fun pcmFor(event: ReplaySoundEvent): ShortArray = when (event.kind) {
            ReplaySfxKind.PUNCH_HIT -> punchPcms[event.variant.mod(punchPcms.size)]
            ReplaySfxKind.KICK_HIT -> kickPcms[event.variant.mod(kickPcms.size)]
            ReplaySfxKind.SKILL_HIT -> skillHitPcms[event.variant.mod(skillHitPcms.size)]
            ReplaySfxKind.ULT_HIT -> ultHitPcm
            ReplaySfxKind.BLOCK -> blockPcm
            ReplaySfxKind.WHOOSH -> missPcm
            ReplaySfxKind.DASH -> dashPcm
            ReplaySfxKind.SKILL_CAST -> skillPcms[event.element] ?: skillPcms.getValue("SHADOW")
            ReplaySfxKind.ULT_CAST -> if (event.isEza && event.element == "SHADOW") ultEzaPcm else (ultPcms[event.element] ?: ultDefaultPcm)
            ReplaySfxKind.KO -> koPcm
            ReplaySfxKind.ROUND_START -> roundStartPcm
        }
    }

    /** Tracks consecutive snapshots along the exact video frame loop to emit synced SFX events. */
    class EventRecorder {
        private var prevSnap: BattleSnapshot? = null
        private val lastHitSampleBySlot = HashMap<Int, Long>()
        private val lastActionSampleBySlot = HashMap<Int, Long>()
        private var lastUltSample = -100_000L
        private var lastKoSample = -100_000L
        private var variantCounter = 0

        val events: MutableList<ReplaySoundEvent> = mutableListOf()
        val ultWindows: MutableList<Pair<Long, Long>> = mutableListOf()

        private var activeUltStart: Long? = null

        fun recordFrame(frameIdx: Int, fps: Int, snapshot: BattleSnapshot) {
            val sampleOffset = (frameIdx.toLong() * OUTPUT_SAMPLE_RATE) / fps.coerceAtLeast(1)
            val prev = prevSnap
            val fighters = listOfNotNull(snapshot.p1, snapshot.p2, snapshot.p3, snapshot.p4)

            if (prev == null) {
                if (snapshot.bannerText.contains("RONDE", ignoreCase = true) ||
                    snapshot.bannerText.contains("MULAI", ignoreCase = true)
                ) {
                    events.add(ReplaySoundEvent(sampleOffset, ReplaySfxKind.ROUND_START, volume = 0.72f))
                }
                prevSnap = snapshot
                return
            }

            // Round start banner transition
            if (snapshot.bannerText != prev.bannerText &&
                (snapshot.bannerText.contains("MULAI", ignoreCase = true) ||
                    snapshot.bannerText.contains("RONDE", ignoreCase = true))
            ) {
                events.add(ReplaySoundEvent(sampleOffset, ReplaySfxKind.ROUND_START, volume = 0.72f))
            }

            // Ultimate overlay transitions + ducking window tracking
            val prevUltOn = prev.ultimateOverlayTimer > 0f
            val curUltOn = snapshot.ultimateOverlayTimer > 0f
            if (!prevUltOn && curUltOn) {
                if (sampleOffset - lastUltSample > OUTPUT_SAMPLE_RATE / 2) {
                    lastUltSample = sampleOffset
                    val caster = fighters.firstOrNull { it.slot == snapshot.ultimateCasterSlot }
                    val charId = caster?.characterId ?: snapshot.ultimateCasterChar
                    val elem = GameData.getCharacter(charId).element
                    val isEza = charId == CharacterId.EZA || charId == CharacterId.BAYANGAN_EZA
                    events.add(
                        ReplaySoundEvent(
                            sampleOffset = sampleOffset,
                            kind = ReplaySfxKind.ULT_CAST,
                            element = elem,
                            isEza = isEza,
                            volume = 1.0f,
                            pan = panForX(caster?.x ?: 500f)
                        )
                    )
                }
                activeUltStart = sampleOffset
            } else if (prevUltOn && !curUltOn) {
                activeUltStart?.let { start ->
                    ultWindows.add(start to sampleOffset)
                }
                activeUltStart = null
            }

            val prevFighters = listOfNotNull(prev.p1, prev.p2, prev.p3, prev.p4).associateBy { it.slot }

            for (cur in fighters) {
                val old = prevFighters[cur.slot] ?: continue
                val pan = panForX(cur.x)

                // KO transition
                if (!old.isDead && cur.isDead || (old.hp > 0f && cur.hp <= 0f)) {
                    if (sampleOffset - lastKoSample > OUTPUT_SAMPLE_RATE / 2) {
                        lastKoSample = sampleOffset
                        events.add(ReplaySoundEvent(sampleOffset, ReplaySfxKind.KO, volume = 1.0f, pan = pan))
                    }
                    continue
                }

                // Action entry sounds (Dash, Skill cast, swing whoosh)
                if (cur.action != old.action) {
                    val lastAct = lastActionSampleBySlot[cur.slot] ?: -100_000L
                    if (sampleOffset - lastAct > (OUTPUT_SAMPLE_RATE * 0.09f).toLong()) {
                        when (cur.action) {
                            FighterAction.DASH -> {
                                lastActionSampleBySlot[cur.slot] = sampleOffset
                                events.add(ReplaySoundEvent(sampleOffset, ReplaySfxKind.DASH, volume = 0.50f, pan = pan))
                            }
                            FighterAction.SKILL -> {
                                lastActionSampleBySlot[cur.slot] = sampleOffset
                                val elem = GameData.getCharacter(cur.characterId).element
                                events.add(
                                    ReplaySoundEvent(
                                        sampleOffset = sampleOffset,
                                        kind = ReplaySfxKind.SKILL_CAST,
                                        element = elem,
                                        volume = 0.85f,
                                        pan = pan
                                    )
                                )
                            }
                            FighterAction.PUNCH, FighterAction.KICK -> {
                                // Subtle swing only if no opponent is visibly struck on the same frame
                                val anyEnemyHitNow = fighters.any { other ->
                                    if (other.team == cur.team) return@any false
                                    val prevOther = prevFighters[other.slot] ?: return@any false
                                    other.hp < prevOther.hp - 0.5f || (other.hitFlashTimer > 0f && prevOther.hitFlashTimer <= 0f)
                                }
                                if (!anyEnemyHitNow) {
                                    lastActionSampleBySlot[cur.slot] = sampleOffset
                                    events.add(ReplaySoundEvent(sampleOffset, ReplaySfxKind.WHOOSH, volume = 0.35f, pan = pan))
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                // Frame-accurate impact sound (Block / Punch hit / Kick hit / Skill hit / Ult hit)
                val hpDropped = cur.hp < old.hp - 0.5f
                val flashStarted = cur.hitFlashTimer > 0f && old.hitFlashTimer <= 0f
                if (hpDropped || flashStarted) {
                    val lastHit = lastHitSampleBySlot[cur.slot] ?: -100_000L
                    if (sampleOffset - lastHit > (OUTPUT_SAMPLE_RATE * 0.06f).toLong()) {
                        lastHitSampleBySlot[cur.slot] = sampleOffset
                        val attacker = fighters.firstOrNull {
                            it.team != cur.team && !it.isDead &&
                                (it.action == FighterAction.ULTIMATE ||
                                    it.action == FighterAction.SKILL ||
                                    it.action == FighterAction.KICK ||
                                    it.action == FighterAction.PUNCH)
                        } ?: fighters.firstOrNull { it.team != cur.team && !it.isDead }

                        val kind = when {
                            cur.isBlocking -> ReplaySfxKind.BLOCK
                            curUltOn || attacker?.action == FighterAction.ULTIMATE -> ReplaySfxKind.ULT_HIT
                            attacker?.action == FighterAction.SKILL -> ReplaySfxKind.SKILL_HIT
                            attacker?.action == FighterAction.KICK -> ReplaySfxKind.KICK_HIT
                            else -> ReplaySfxKind.PUNCH_HIT
                        }
                        val vol = when (kind) {
                            ReplaySfxKind.BLOCK -> 0.72f
                            ReplaySfxKind.ULT_HIT -> 1.0f
                            ReplaySfxKind.SKILL_HIT -> 0.95f
                            ReplaySfxKind.KICK_HIT -> 1.0f
                            else -> 0.90f
                        }
                        events.add(
                            ReplaySoundEvent(
                                sampleOffset = sampleOffset,
                                kind = kind,
                                volume = vol,
                                pan = pan,
                                variant = variantCounter++
                            )
                        )
                    }
                }
            }

            prevSnap = snapshot
        }

        fun finish(totalSamples: Long) {
            activeUltStart?.let { start ->
                ultWindows.add(start to totalSamples)
            }
            activeUltStart = null
        }
    }

    /** Returns true if [sampleIndex] falls inside any Ulti ducking window (music would duck here). */
    fun isInsideUltWindow(sampleIndex: Long, ultWindows: List<Pair<Long, Long>>): Boolean =
        ultWindows.any { (start, end) -> sampleIndex in start..end }

    /** Maps world X (0..1000) to subtle stereo panning (-0.35..+0.35). */
    fun panForX(x: Float): Float = ((x / 500f) - 1f).coerceIn(-1f, 1f) * 0.35f

    /**
     * Mixes a chunk of stereo 16-bit PCM frames starting at [chunkStartSample].
     * Uses linear interpolation from 22050 Hz mono source SFX to 44100 Hz stereo output
     * with soft limiting so overlapping hits never clip.
     */
    fun mixStereoChunk(
        events: List<ReplaySoundEvent>,
        bank: SfxBank,
        chunkStartSample: Long,
        chunkFrameCount: Int,
        outInterleaved: ShortArray,
        sfxMasterGain: Float = 0.85f
    ) {
        val ratio = SfxSynth.SAMPLE_RATE.toDouble() / OUTPUT_SAMPLE_RATE.toDouble()
        val chunkEndSample = chunkStartSample + chunkFrameCount
        val mixL = FloatArray(chunkFrameCount)
        val mixR = FloatArray(chunkFrameCount)

        for (ev in events) {
            if (ev.sampleOffset >= chunkEndSample) continue
            val src = bank.pcmFor(ev)
            if (src.isEmpty()) continue
            val dstLen = ((src.size / ratio).toLong()).coerceAtLeast(1L)
            val evEnd = ev.sampleOffset + dstLen
            if (evEnd <= chunkStartSample) continue

            val startFrame = maxOf(chunkStartSample, ev.sampleOffset)
            val endFrame = minOf(chunkEndSample, evEnd)
            val gain = ev.volume * sfxMasterGain
            val gainL = gain * (1f - maxOf(0f, ev.pan)).coerceIn(0.45f, 1f)
            val gainR = gain * (1f + minOf(0f, ev.pan)).coerceIn(0.45f, 1f)

            var dst = startFrame
            while (dst < endFrame) {
                val localOut = (dst - chunkStartSample).toInt()
                val srcPos = (dst - ev.sampleOffset) * ratio
                val i0 = srcPos.toInt().coerceIn(0, src.lastIndex)
                val i1 = (i0 + 1).coerceAtMost(src.lastIndex)
                val frac = (srcPos - i0).toFloat()
                val s = (src[i0] + (src[i1] - src[i0]) * frac) / Short.MAX_VALUE.toFloat()
                mixL[localOut] += s * gainL
                mixR[localOut] += s * gainR
                dst++
            }
        }

        for (i in 0 until chunkFrameCount) {
            val l = softLimit(mixL[i])
            val r = softLimit(mixR[i])
            outInterleaved[i * 2] = (l * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            outInterleaved[i * 2 + 1] = (r * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        return if (ax <= 0.85f) x else (x / (1f + (ax - 0.85f))).coerceIn(-1f, 1f)
    }

    /** Convenience helper for checking if a mixed event list contains a specific sound kind. */
    fun summarizeKinds(events: List<ReplaySoundEvent>): Set<ReplaySfxKind> =
        events.mapTo(linkedSetOf()) { it.kind }
}
