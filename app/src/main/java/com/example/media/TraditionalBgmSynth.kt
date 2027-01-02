package com.example.media

import com.example.data.model.BgMusicPreset
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Copyright-free procedural WAV synthesizer for traditional Bangladeshi folk instruments:
 * Bansuri (বাঁশি), Dotara (দোতারা), Ektara (একতারা), and Tabla/Folk groove (তবলা ও লোকসুর).
 */
internal object TraditionalBgmSynth {

    fun synthesize(preset: BgMusicPreset, sampleRate: Int = 22050): ShortArray? = when (preset) {
        BgMusicPreset.FLUTE_BANSURI -> renderBansuri(sampleRate)
        BgMusicPreset.DOTARA -> renderDotara(sampleRate)
        BgMusicPreset.EKTARA -> renderEktara(sampleRate)
        BgMusicPreset.TABLA_FOLK -> renderTablaFolk(sampleRate)
        else -> null
    }

    private fun renderBansuri(sampleRate: Int): ShortArray {
        val dur = 9.0
        val total = (sampleRate * dur).toInt()
        val pcm = ShortArray(total)
        // Bhatiyali-inspired pentatonic scale (Sa Re Ga Pa Dha Sa)
        val notes = doubleArrayOf(293.66, 329.63, 369.99, 440.00, 493.88, 440.00, 369.99, 329.63, 293.66, 246.94, 293.66, 329.63)
        val noteLen = total / notes.size
        var seed = 41L
        fun breath(): Double {
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            return (seed.toDouble() / 0x3fffffffL) - 1.0
        }
        for (i in 0 until total) {
            val idx = (i / noteLen).coerceAtMost(notes.lastIndex)
            val local = (i % noteLen).toDouble() / noteLen
            val t = i.toDouble() / sampleRate
            val freq = notes[idx] * (1.0 + 0.007 * sin(2.0 * PI * 5.2 * t))
            val env = sin(PI * local).coerceAtLeast(0.0) * (0.85 + 0.15 * sin(2.0 * PI * 2.1 * t))
            val tone = 0.72 * sin(2.0 * PI * freq * t) +
                0.18 * sin(2.0 * PI * freq * 2.0 * t) +
                0.06 * sin(2.0 * PI * freq * 3.0 * t) +
                0.03 * breath()
            pcm[i] = (tone * env * 12500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return pcm
    }

    private fun renderDotara(sampleRate: Int): ShortArray {
        val dur = 8.0
        val total = (sampleRate * dur).toInt()
        val pcm = ShortArray(total)
        val notes = doubleArrayOf(220.0, 220.0, 293.66, 329.63, 293.66, 220.0, 261.63, 293.66, 329.63, 392.0, 329.63, 293.66, 261.63, 220.0, 196.0, 220.0)
        val step = total / notes.size
        for (i in 0 until total) {
            val idx = (i / step).coerceAtMost(notes.lastIndex)
            val localSec = (i % step).toDouble() / sampleRate
            val t = i.toDouble() / sampleRate
            val f = notes[idx]
            val env = exp(-localSec * 5.2) * (1.0 - exp(-localSec * 120.0))
            val pluck = 0.55 * sin(2.0 * PI * f * t) +
                0.30 * sin(2.0 * PI * f * 2.0 * t) +
                0.15 * sin(2.0 * PI * f * 3.0 * t)
            // Soft drone root string
            val drone = 0.14 * sin(2.0 * PI * 110.0 * t) * (0.65 + 0.35 * sin(2.0 * PI * 1.5 * t))
            pcm[i] = ((pluck * env * 0.9 + drone) * 14000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return pcm
    }

    private fun renderEktara(sampleRate: Int): ShortArray {
        val dur = 8.0
        val total = (sampleRate * dur).toInt()
        val pcm = ShortArray(total)
        val beats = 16
        val beatLen = total / beats
        for (i in 0 until total) {
            val b = (i / beatLen).coerceAtMost(beats - 1)
            val localSec = (i % beatLen).toDouble() / sampleRate
            val t = i.toDouble() / sampleRate
            // Characteristic pitch bend pluck of Baul ektara
            val accent = if (b % 4 == 0) 1.0 else if (b % 2 == 0) 0.78 else 0.55
            val bend = 1.0 + 0.12 * exp(-localSec * 14.0) * (if (b % 4 == 0) 1.0 else -0.6)
            val f = 196.0 * bend
            val env = exp(-localSec * 4.4) * (1.0 - exp(-localSec * 150.0))
            val s = 0.60 * sin(2.0 * PI * f * t) +
                0.28 * sin(2.0 * PI * f * 2.0 * t) +
                0.12 * sin(2.0 * PI * f * 4.0 * t)
            pcm[i] = (s * env * accent * 14500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return pcm
    }

    private fun renderTablaFolk(sampleRate: Int): ShortArray {
        val dur = 8.0
        val total = (sampleRate * dur).toInt()
        val pcm = ShortArray(total)
        // Kaharwa 8-beat folk tala: Dha Ge Na Ti | Na Ka Dhi Na
        val beats = 16
        val beatLen = total / beats
        var seed = 99L
        fun noise(): Double {
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            return (seed.toDouble() / 0x3fffffffL) - 1.0
        }
        for (i in 0 until total) {
            val b = (i / beatLen) % 8
            val localSec = (i % beatLen).toDouble() / sampleRate
            val t = i.toDouble() / sampleRate
            val sample = when (b) {
                0, 6 -> { // Dha / Dhi (resonant bass bayan + treble dayan)
                    val bayF = 88.0 + 48.0 * exp(-localSec * 18.0)
                    val bayan = sin(2.0 * PI * bayF * localSec) * exp(-localSec * 7.5) * 0.85
                    val dayan = sin(2.0 * PI * 320.0 * localSec) * exp(-localSec * 16.0) * 0.45
                    bayan + dayan
                }
                1 -> { // Ge
                    val bayF = 78.0 + 28.0 * exp(-localSec * 14.0)
                    sin(2.0 * PI * bayF * localSec) * exp(-localSec * 6.5) * 0.72
                }
                2, 4, 7 -> { // Na
                    (sin(2.0 * PI * 340.0 * localSec) * 0.65 + noise() * 0.25) * exp(-localSec * 22.0)
                }
                3 -> { // Ti
                    (sin(2.0 * PI * 420.0 * localSec) * 0.48 + noise() * 0.35) * exp(-localSec * 30.0)
                }
                else -> { // Ka
                    noise() * exp(-localSec * 38.0) * 0.48
                }
            }
            val tanpura = 0.08 * sin(2.0 * PI * 146.83 * t)
            pcm[i] = ((sample * 0.82 + tanpura) * 15500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return pcm
    }
}
