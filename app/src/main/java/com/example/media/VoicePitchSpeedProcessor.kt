package com.example.media

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

/**
 * Lightweight on-device PCM speed & pitch processor used in both live preview and MP4 export.
 * Speed changes duration via linear interpolation; pitch shifts frequency using windowed grain
 * resampling so voices can sound deeper/younger cleanly without robotic clicking.
 */
internal object VoicePitchSpeedProcessor {

    fun process(
        input: FloatArray,
        sampleRate: Int,
        pitch: Float = 1.0f,
        speed: Float = 1.0f
    ): FloatArray {
        if (input.size < 64) return input
        val safePitch = pitch.coerceIn(0.65f, 1.45f)
        val safeSpeed = speed.coerceIn(0.65f, 1.45f)
        val pitchChanged = abs(safePitch - 1.0f) > 0.02f
        val speedChanged = abs(safeSpeed - 1.0f) > 0.02f
        if (!pitchChanged && !speedChanged) return input

        // Combine resampling ratio for speed + pitch first, then adjust duration via OLA if needed.
        // Effective single-pass resample produces pitch = ratio, duration = 1/ratio.
        val speedOnly = if (speedChanged) resampleLinear(input, safeSpeed) else input
        if (!pitchChanged) return speedOnly

        // WSOLA-style simple grain time-stretch by (safePitch) followed by resample by (safePitch)
        // preserves duration while shifting pitch by safePitch.
        val stretched = timeStretchSimple(speedOnly, sampleRate, stretchFactor = safePitch)
        return resampleLinear(stretched, safePitch)
    }

    private fun resampleLinear(input: FloatArray, rate: Float): FloatArray {
        val safeRate = rate.coerceIn(0.5f, 2.0f)
        val outLen = max(1, (input.size / safeRate).toInt())
        val out = FloatArray(outLen)
        val last = input.lastIndex
        for (i in 0 until outLen) {
            val pos = i * safeRate
            val idx = floor(pos).toInt()
            if (idx >= last) {
                out[i] = input[last]
            } else {
                val frac = pos - idx
                out[i] = input[idx] + (input[idx + 1] - input[idx]) * frac
            }
        }
        return out
    }

    private fun timeStretchSimple(input: FloatArray, sampleRate: Int, stretchFactor: Float): FloatArray {
        val safeFactor = stretchFactor.coerceIn(0.65f, 1.5f)
        val winSize = (sampleRate * 0.032f).toInt().coerceIn(256, 2048)
        val hopOut = winSize / 2
        val hopIn = max(1, (hopOut / safeFactor).toInt())
        val outLen = max(winSize, (input.size * safeFactor).toInt())
        val out = FloatArray(outLen)
        val norm = FloatArray(outLen)

        val window = FloatArray(winSize) { i ->
            val x = i.toFloat() / (winSize - 1).coerceAtLeast(1)
            0.5f - 0.5f * kotlin.math.cos(2.0 * Math.PI * x).toFloat()
        }

        var inPos = 0
        var outPos = 0
        while (outPos + winSize <= outLen && inPos < input.size) {
            val maxCopy = minOf(winSize, input.size - inPos)
            for (i in 0 until maxCopy) {
                val w = window[i]
                out[outPos + i] += input[inPos + i] * w
                norm[outPos + i] += w
            }
            inPos += hopIn
            outPos += hopOut
        }
        for (i in out.indices) {
            if (norm[i] > 0.001f) out[i] /= norm[i]
        }
        return out
    }
}
