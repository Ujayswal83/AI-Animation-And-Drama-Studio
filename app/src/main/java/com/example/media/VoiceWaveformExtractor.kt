package com.example.media

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

data class AudioWaveformData(
    val peaks: List<Float>,
    val durationSec: Float
)

/**
 * Extracts real RMS peak bars from a voice clip so the editor displays an accurate
 * waveform with trim start/end markers before exporting.
 */
object VoiceWaveformExtractor {

    suspend fun extract(
        context: Context,
        pathOrUri: String,
        barCount: Int = 48
    ): AudioWaveformData = withContext(Dispatchers.IO) {
        val safeBars = barCount.coerceIn(16, 96)
        val samples = runCatching { AudioMixer.decodeToMonoFloat(context, pathOrUri) }
            .getOrDefault(FloatArray(0))
        if (samples.isEmpty()) {
            return@withContext AudioWaveformData(emptyList(), 0f)
        }
        val durationSec = samples.size.toFloat() / AudioMixer.SAMPLE_RATE.toFloat()
        val bucketSize = (samples.size / safeBars).coerceAtLeast(1)
        val raw = FloatArray(safeBars)
        var maxRms = 0.001f
        for (b in 0 until safeBars) {
            val start = b * bucketSize
            val end = ((b + 1) * bucketSize).coerceAtMost(samples.size)
            if (start >= end) {
                raw[b] = 0f
                continue
            }
            var sumSq = 0.0
            for (i in start until end) {
                val s = samples[i].toDouble()
                sumSq += s * s
            }
            val rms = sqrt(sumSq / (end - start)).toFloat()
            raw[b] = rms
            if (rms > maxRms) maxRms = rms
        }
        val normalized = raw.map { (it / maxRms).coerceIn(0.05f, 1.0f) }
        AudioWaveformData(peaks = normalized, durationSec = durationSec)
    }
}
