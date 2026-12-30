package com.example.media

import com.example.data.model.SfxPreset
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure Kotlin procedural WAV synthesizer for authentic Bangladeshi ambient soundscapes
 * and dramatic SFX across nature, homes, roads/city, and school/college categories.
 */
internal object BangladeshiSfxSynth {

    fun durationSecFor(preset: SfxPreset): Double = when (preset) {
        SfxPreset.VILLAGE_MORNING_BIRDS,
        SfxPreset.CRICKETS,
        SfxPreset.RIVER_WAVES,
        SfxPreset.TIN_ROOF_RAIN,
        SfxPreset.FAN_CLOCK,
        SfxPreset.KITCHEN_AMBIENCE,
        SfxPreset.DHAKA_TRAFFIC,
        SfxPreset.HAT_BAZAR,
        SfxPreset.CAMPUS_AMBIENCE -> 4.0
        SfxPreset.TRAIN_WHISTLE -> 3.0
        SfxPreset.SCHOOL_BELL -> 2.8
        SfxPreset.DOOR_KNOCK -> 1.8
        SfxPreset.TEA_CUP -> 1.6
        SfxPreset.RICKSHAW_BELL -> 1.4
        SfxPreset.CAR_HORN -> 1.5
        else -> 2.6
    }

    fun synthesize(preset: SfxPreset, sampleRate: Int): ShortArray? {
        if (preset !in setOf(
                SfxPreset.VILLAGE_MORNING_BIRDS,
                SfxPreset.CRICKETS,
                SfxPreset.RIVER_WAVES,
                SfxPreset.TIN_ROOF_RAIN,
                SfxPreset.FAN_CLOCK,
                SfxPreset.KITCHEN_AMBIENCE,
                SfxPreset.TEA_CUP,
                SfxPreset.DOOR_KNOCK,
                SfxPreset.DHAKA_TRAFFIC,
                SfxPreset.HAT_BAZAR,
                SfxPreset.RICKSHAW_BELL,
                SfxPreset.CAR_HORN,
                SfxPreset.TRAIN_WHISTLE,
                SfxPreset.CAMPUS_AMBIENCE,
                SfxPreset.SCHOOL_BELL
            )
        ) {
            return null
        }

        val dur = durationSecFor(preset)
        val total = (sampleRate * dur).toInt()
        val pcm = ShortArray(total)
        var seed = (preset.id.hashCode().toLong() and 0x7fffffffL) + 9173L
        fun nextNoise(): Double {
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            return (seed.toDouble() / 0x3fffffffL) - 1.0
        }

        var lp1 = 0.0
        var lp2 = 0.0

        for (i in 0 until total) {
            val t = i.toDouble() / sampleRate
            val pos = i.toDouble() / total
            val n = nextNoise()
            val sample = when (preset) {
                SfxPreset.VILLAGE_MORNING_BIRDS -> {
                    lp1 = lp1 * 0.94 + n * 0.06
                    val breeze = lp1 * 0.25 * (0.6 + 0.4 * sin(2.0 * PI * 0.25 * t))
                    val c1 = birdChirp(t - 0.35, 2250.0, 3150.0, 0.16)
                    val c2 = birdChirp(t - 0.62, 2400.0, 3400.0, 0.14)
                    val c3 = birdChirp(t - 1.85, 1950.0, 2750.0, 0.22)
                    val c4 = birdChirp(t - 2.95, 2500.0, 3600.0, 0.15)
                    val c5 = birdChirp(t - 3.22, 2150.0, 3100.0, 0.18)
                    val koel = if (t in 1.1..1.65) {
                        val lt = t - 1.1
                        sin(2.0 * PI * (680.0 + lt * 420.0) * lt) * sin(PI * (lt / 0.55)) * 0.18
                    } else 0.0
                    breeze + (c1 + c2 + c3 + c4 + c5) * 0.34 + koel
                }

                SfxPreset.CRICKETS -> {
                    val pulse1 = if (((t * 14.0) % 1.0) < 0.5) 1.0 else 0.1
                    val gate1 = if (((t * 1.4) % 1.0) < 0.62) 1.0 else 0.05
                    val gate2 = if ((((t + 0.32) * 1.1) % 1.0) < 0.58) 1.0 else 0.05
                    val tr1 = sin(2.0 * PI * 4120.0 * t) * pulse1 * gate1 * 0.22
                    val tr2 = sin(2.0 * PI * 4680.0 * t) * (0.5 + 0.5 * sin(2.0 * PI * 22.0 * t)) * gate2 * 0.18
                    lp1 = lp1 * 0.96 + n * 0.04
                    tr1 + tr2 + lp1 * 0.12
                }

                SfxPreset.RIVER_WAVES -> {
                    lp1 = lp1 * 0.91 + n * 0.09
                    lp2 = lp2 * 0.96 + lp1 * 0.04
                    val wave1 = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.30 * t))
                    val wave2 = 0.25 + 0.75 * (0.5 + 0.5 * sin(2.0 * PI * 0.52 * t + 1.4))
                    (lp2 * wave1 * 1.45 + (lp1 - lp2) * wave2 * 0.55) * 0.65
                }

                SfxPreset.TIN_ROOF_RAIN -> {
                    lp1 = lp1 * 0.68 + n * 0.32
                    val tinPing = if (i % 1350 < 120) {
                        val lt = (i % 1350).toDouble() / sampleRate
                        (sin(2.0 * PI * 1450.0 * lt) + 0.5 * sin(2.0 * PI * 2890.0 * lt)) * exp(-lt * 42.0) * 0.22
                    } else 0.0
                    val tinPing2 = if ((i + 620) % 1890 < 110) {
                        val lt = ((i + 620) % 1890).toDouble() / sampleRate
                        sin(2.0 * PI * 1980.0 * lt) * exp(-lt * 48.0) * 0.16
                    } else 0.0
                    lp1 * 0.45 + tinPing + tinPing2
                }

                SfxPreset.FAN_CLOCK -> {
                    val blade = 0.72 + 0.28 * sin(2.0 * PI * 5.2 * t)
                    lp1 = lp1 * 0.92 + n * 0.08
                    val fanHum = (sin(2.0 * PI * 58.0 * t) * 0.14 + lp1 * 0.28) * blade
                    val tickPhase = t % 1.0
                    val isTick = (t.toInt() % 2 == 0)
                    val tick = if (tickPhase < 0.03) {
                        val f = if (isTick) 2100.0 else 1680.0
                        (sin(2.0 * PI * f * tickPhase) + n * 0.3) * exp(-tickPhase * 150.0) * 0.42
                    } else 0.0
                    fanHum + tick
                }

                SfxPreset.KITCHEN_AMBIENCE -> {
                    val sizzle = n * (0.20 + 0.10 * sin(2.0 * PI * 3.1 * t)) * 0.45
                    lp1 = lp1 * 0.72 + sizzle * 0.28
                    val clinkPhase = (t + 0.4) % 1.8
                    val clink = if (clinkPhase < 0.18) {
                        (sin(2.0 * PI * 2420.0 * clinkPhase) * 0.45 + sin(2.0 * PI * 3840.0 * clinkPhase) * 0.22) *
                            exp(-clinkPhase * 22.0) * 0.32
                    } else 0.0
                    lp1 + clink
                }

                SfxPreset.TEA_CUP -> {
                    val clink1 = bellTone(t - 0.15, 2950.0, 4420.0, 14.0, 0.48)
                    val clink2 = bellTone(t - 0.42, 3120.0, 4680.0, 16.0, 0.34)
                    val pour = if (t in 0.55..1.35) {
                        val lt = (t - 0.55) / 0.80
                        val env = sin(PI * lt).coerceAtLeast(0.0)
                        lp1 = lp1 * 0.70 + n * 0.30
                        (lp1 * 0.4 + sin(2.0 * PI * (480.0 + lt * 340.0) * t) * 0.12) * env
                    } else 0.0
                    clink1 + clink2 + pour
                }

                SfxPreset.DOOR_KNOCK -> {
                    val k1 = woodKnock(t - 0.15, n)
                    val k2 = woodKnock(t - 0.50, n)
                    val k3 = woodKnock(t - 0.85, n)
                    k1 + k2 + k3
                }

                SfxPreset.DHAKA_TRAFFIC -> {
                    lp1 = lp1 * 0.94 + n * 0.06
                    val engine = lp1 * (0.55 + 0.35 * sin(2.0 * PI * 0.42 * t)) * 0.95 +
                        sin(2.0 * PI * (64.0 + 14.0 * sin(2.0 * PI * 0.35 * t)) * t) * 0.14
                    val distantHorn = if (t in 1.45..1.90) {
                        val lt = t - 1.45
                        (sin(2.0 * PI * 410.0 * lt) + sin(2.0 * PI * 515.0 * lt)) * 0.08 * sin(PI * (lt / 0.45))
                    } else 0.0
                    val rickshaw = rickshawChime(t - 2.65) * 0.45
                    engine + distantHorn + rickshaw
                }

                SfxPreset.HAT_BAZAR -> {
                    lp1 = lp1 * 0.88 + n * 0.12
                    val murmur1 = lp1 * (0.45 + 0.35 * sin(2.0 * PI * 1.9 * t))
                    val murmur2 = (sin(2.0 * PI * (240.0 + 60.0 * sin(2.0 * PI * 2.8 * t)) * t) * 0.06 +
                        sin(2.0 * PI * (380.0 + 85.0 * sin(2.0 * PI * 1.7 * t)) * t) * 0.05)
                    val bell = rickshawChime(t - 1.9) * 0.25
                    (murmur1 + murmur2) * 0.8 + bell
                }

                SfxPreset.RICKSHAW_BELL -> {
                    rickshawChime(t - 0.12) + rickshawChime(t - 0.56)
                }

                SfxPreset.CAR_HORN -> {
                    val h1 = carHonk(t - 0.14, 0.32)
                    val h2 = carHonk(t - 0.62, 0.52)
                    h1 + h2
                }

                SfxPreset.TRAIN_WHISTLE -> {
                    val env = when {
                        t < 0.25 -> t / 0.25
                        t < 2.1 -> 1.0 - 0.12 * sin(2.0 * PI * 0.7 * t)
                        else -> ((dur - t) / 0.9).coerceIn(0.0, 1.0)
                    }
                    val tone = sin(2.0 * PI * 370.0 * t) * 0.32 +
                        sin(2.0 * PI * 466.0 * t) * 0.28 +
                        sin(2.0 * PI * 554.0 * t) * 0.22 +
                        n * 0.04
                    tone * env * 0.75
                }

                SfxPreset.CAMPUS_AMBIENCE -> {
                    lp1 = lp1 * 0.90 + n * 0.10
                    val air = lp1 * 0.32 * (0.6 + 0.4 * sin(2.0 * PI * 0.3 * t))
                    val murmur = sin(2.0 * PI * (260.0 + 40.0 * sin(2.0 * PI * 1.4 * t)) * t) * 0.05 *
                        (0.4 + 0.6 * sin(2.0 * PI * 0.8 * t))
                    val chirp = (birdChirp(t - 0.7, 2350.0, 3250.0, 0.16) +
                        birdChirp(t - 2.4, 2150.0, 2950.0, 0.18)) * 0.24
                    air + murmur + chirp
                }

                SfxPreset.SCHOOL_BELL -> {
                    bellTone(t - 0.12, 880.0, 1760.0, 2.8, 0.55) +
                        bellTone(t - 0.95, 880.0, 1760.0, 2.8, 0.50) +
                        bellTone(t - 1.78, 880.0, 1760.0, 2.2, 0.48)
                }

                else -> 0.0
            }

            val edgeFade = if (preset.isLoopingAmbience) {
                val fIn = (pos / 0.03).coerceIn(0.0, 1.0)
                val fOut = ((1.0 - pos) / 0.03).coerceIn(0.0, 1.0)
                minOf(fIn, fOut)
            } else 1.0

            pcm[i] = (sample * edgeFade * 16500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return pcm
    }

    private fun birdChirp(dt: Double, fStart: Double, fEnd: Double, len: Double): Double {
        if (dt < 0.0 || dt > len) return 0.0
        val u = dt / len
        val freq = fStart + (fEnd - fStart) * sin(PI * u)
        return sin(2.0 * PI * freq * dt) * sin(PI * u)
    }

    private fun bellTone(dt: Double, f1: Double, f2: Double, decay: Double, amp: Double): Double {
        if (dt < 0.0) return 0.0
        val env = exp(-dt * decay)
        return (sin(2.0 * PI * f1 * dt) * 0.65 + sin(2.0 * PI * f2 * dt) * 0.35 + sin(2.0 * PI * f1 * 2.75 * dt) * 0.12) * env * amp
    }

    private fun woodKnock(dt: Double, n: Double): Double {
        if (dt < 0.0 || dt > 0.20) return 0.0
        val tone = sin(2.0 * PI * (185.0 - dt * 180.0) * dt) * exp(-dt * 28.0)
        val snap = n * exp(-dt * 65.0) * 0.45
        return (tone * 0.85 + snap) * 0.90
    }

    private fun rickshawChime(dt: Double): Double {
        if (dt < 0.0 || dt > 0.45) return 0.0
        val hit1 = bellTone(dt, 2450.0, 3675.0, 9.5, 0.45)
        val hit2 = bellTone(dt - 0.11, 2600.0, 3900.0, 10.5, 0.42)
        return hit1 + hit2
    }

    private fun carHonk(dt: Double, len: Double): Double {
        if (dt < 0.0 || dt > len) return 0.0
        val u = dt / len
        val env = when {
            u < 0.08 -> u / 0.08
            u > 0.85 -> (1.0 - u) / 0.15
            else -> 1.0
        }.coerceIn(0.0, 1.0)
        return (sin(2.0 * PI * 392.0 * dt) * 0.45 +
            sin(2.0 * PI * 494.0 * dt) * 0.40 +
            sin(2.0 * PI * 784.0 * dt) * 0.15) * env * 0.55
    }
}
