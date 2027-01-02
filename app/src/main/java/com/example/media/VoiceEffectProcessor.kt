package com.example.media

import com.example.data.model.VoiceEffect
import kotlin.math.abs

/**
 * Lightweight on-device PCM DSP processor for voice dubbing effects:
 * room echo, open village field ambience, phone call band-limit, stage mic, and warm elder tone.
 */
internal object VoiceEffectProcessor {

    fun process(input: FloatArray, sampleRate: Int, effect: VoiceEffect): FloatArray {
        if (input.isEmpty() || effect == VoiceEffect.NONE) return input
        return when (effect) {
            VoiceEffect.NONE -> input
            VoiceEffect.CHILD -> {
                val raised = VoicePitchSpeedProcessor.process(input, sampleRate, pitch = 1.28f, speed = 1.04f)
                softNormalize(raised)
            }
            VoiceEffect.ELDER_GRANDPARENT -> {
                val lowered = VoicePitchSpeedProcessor.process(input, sampleRate, pitch = 0.84f, speed = 0.92f)
                applyWarmElder(lowered)
            }
            VoiceEffect.ROBOT -> applyRobotRingMod(input, sampleRate)
            VoiceEffect.GHOST_HORROR -> {
                val eerie = VoicePitchSpeedProcessor.process(input, sampleRate, pitch = 0.78f, speed = 0.90f)
                applyEcho(eerie, sampleRate, delayMs = 210, decay = 0.44f, taps = 4)
            }
            VoiceEffect.RADIO_HOST -> applyRadioHost(input)
            VoiceEffect.ROOM_ECHO -> applyEcho(input, sampleRate, delayMs = 115, decay = 0.34f, taps = 2)
            VoiceEffect.OPEN_FIELD -> applyEcho(input, sampleRate, delayMs = 240, decay = 0.30f, taps = 3)
            VoiceEffect.PHONE_CALL -> applyBandLimitPhone(input)
            VoiceEffect.STAGE_MIC -> applyStageMic(input, sampleRate)
            VoiceEffect.WARM_ELDER -> applyWarmElder(input)
        }
    }

    private fun applyRobotRingMod(input: FloatArray, sampleRate: Int): FloatArray {
        val out = FloatArray(input.size)
        val modFreq = 58.0
        for (i in input.indices) {
            val carrier = kotlin.math.sin(2.0 * Math.PI * modFreq * i / sampleRate).toFloat()
            val mixed = input[i] * 0.45f + (input[i] * carrier) * 0.85f
            out[i] = mixed.coerceIn(-0.98f, 0.98f)
        }
        return softNormalize(out)
    }

    private fun applyRadioHost(input: FloatArray): FloatArray {
        val out = FloatArray(input.size)
        var hp = 0f
        var prev = 0f
        for (i in input.indices) {
            hp = 0.92f * (hp + input[i] - prev)
            prev = input[i]
            val boosted = hp * 1.55f
            out[i] = kotlin.math.tanh(boosted.toDouble()).toFloat() * 0.92f
        }
        return softNormalize(out)
    }

    private fun applyEcho(
        input: FloatArray,
        sampleRate: Int,
        delayMs: Int,
        decay: Float,
        taps: Int
    ): FloatArray {
        val delaySamples = ((sampleRate * delayMs) / 1000).coerceAtLeast(1)
        val out = input.copyOf()
        for (tap in 1..taps) {
            val offset = delaySamples * tap
            var g = 1f
            repeat(tap) { g *= decay }
            for (i in offset until out.size) {
                out[i] += input[i - offset] * g
            }
        }
        return softNormalize(out)
    }

    private fun applyBandLimitPhone(input: FloatArray): FloatArray {
        val out = FloatArray(input.size)
        var lp = 0f
        var hp = 0f
        var prev = 0f
        for (i in input.indices) {
            // Simple 1-pole high-pass + low-pass for telephone mid-range character
            hp = 0.88f * (hp + input[i] - prev)
            prev = input[i]
            lp += 0.28f * (hp - lp)
            // Gentle saturation
            val s = lp * 1.45f
            out[i] = if (abs(s) > 0.75f) s / (1f + abs(s) - 0.75f) else s
        }
        return softNormalize(out)
    }

    private fun applyStageMic(input: FloatArray, sampleRate: Int): FloatArray {
        val echoed = applyEcho(input, sampleRate, delayMs = 155, decay = 0.26f, taps = 2)
        for (i in echoed.indices) {
            echoed[i] = (echoed[i] * 1.18f).coerceIn(-0.98f, 0.98f)
        }
        return echoed
    }

    private fun applyWarmElder(input: FloatArray): FloatArray {
        val out = FloatArray(input.size)
        var lp = 0f
        for (i in input.indices) {
            lp += 0.34f * (input[i] - lp)
            out[i] = (lp * 1.16f).coerceIn(-0.98f, 0.98f)
        }
        return out
    }

    private fun softNormalize(samples: FloatArray): FloatArray {
        var peak = 0.001f
        for (s in samples) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        if (peak <= 0.96f) return samples
        val scale = 0.94f / peak
        for (i in samples.indices) {
            samples[i] *= scale
        }
        return samples
    }
}
