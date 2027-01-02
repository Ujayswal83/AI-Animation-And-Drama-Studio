package com.example.media

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Real PCM DSP voice cleanup processor:
 * 1. RMS Noise Gate — gently attenuates background hiss/hum during pauses.
 * 2. Auto-Loudness Boost — brings quiet phone recordings up to clear broadcast levels
 *    with soft peak limiting so speech never clips.
 */
object VoiceCleanupProcessor {

    fun process(input: FloatArray, sampleRate: Int): FloatArray {
        if (input.isEmpty()) return input
        val out = FloatArray(input.size)

        // 1. Estimate quiet floor using frame RMS
        val frameSize = (sampleRate / 50).coerceAtLeast(128) // ~20ms
        var maxRms = 0f
        var pos = 0
        while (pos < input.size) {
            val end = minOf(pos + frameSize, input.size)
            var sumSq = 0.0
            for (i in pos until end) {
                val s = input[i].toDouble()
                sumSq += s * s
            }
            val rms = sqrt(sumSq / (end - pos).coerceAtLeast(1)).toFloat()
            if (rms > maxRms) maxRms = rms
            pos = end
        }
        val gateThreshold = (maxRms * 0.09f).coerceIn(0.008f, 0.045f)

        // 2. Apply smooth noise gate (soft attenuation instead of harsh cut)
        var env = 0f
        val attack = 0.25f
        val release = 0.025f
        pos = 0
        while (pos < input.size) {
            val end = minOf(pos + frameSize, input.size)
            var sumSq = 0.0
            for (i in pos until end) {
                val s = input[i].toDouble()
                sumSq += s * s
            }
            val rms = sqrt(sumSq / (end - pos).coerceAtLeast(1)).toFloat()
            val targetGain = if (rms >= gateThreshold) 1.0f else (rms / gateThreshold).coerceIn(0.14f, 1.0f)
            for (i in pos until end) {
                val coeff = if (targetGain > env) attack else release
                env += (targetGain - env) * coeff
                out[i] = input[i] * env
            }
            pos = end
        }

        // 3. Auto-loudness normalization (gentle boost toward -6 dBFS RMS, peak clamped)
        var peak = 0f
        var sqTotal = 0.0
        for (i in out.indices) {
            val a = abs(out[i])
            if (a > peak) peak = a
            sqTotal += out[i] * out[i]
        }
        val globalRms = sqrt(sqTotal / out.size.coerceAtLeast(1)).toFloat()
        val desiredGain = if (globalRms > 0.005f) {
            (0.18f / globalRms).coerceIn(0.85f, 3.2f)
        } else 1.0f
        val safePeakLimit = if (peak > 0.001f) 0.94f / peak else 1.0f
        val gain = max(0.8f, minOf(desiredGain, safePeakLimit))
        for (i in out.indices) {
            out[i] = (out[i] * gain).coerceIn(-0.98f, 0.98f)
        }
        return out
    }
}
