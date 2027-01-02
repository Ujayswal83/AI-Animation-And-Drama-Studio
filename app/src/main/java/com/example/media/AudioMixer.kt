package com.example.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import com.example.data.model.BgMusicPreset
import com.example.data.model.SfxPreset
import com.example.data.model.StudioProject
import com.example.data.model.VoiceEffect
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private const val MIX_TAG = "AudioMixer"

/**
 * Real on-device PCM audio mixer & AAC encoder for MP4 video export.
 * Combines dialogue voices (scene-level or multitrack timeline clips),
 * background music (preset melody or custom audio with automatic ducking under speech),
 * and scene sound effects into a 44.1kHz mono AAC track.
 */
object AudioMixer {

    const val SAMPLE_RATE = 44100
    const val CHANNEL_COUNT = 1
    const val AAC_BITRATE = 96_000

    /**
     * Mixes project dialogue, BGM (auto-ducked under speech), and SFX into a normalized
     * 16-bit mono PCM buffer at [SAMPLE_RATE].
     */
    fun buildMixedPcm(
        context: Context,
        project: StudioProject,
        totalDurationSec: Double,
        introOffsetSec: Double = 0.0
    ): ShortArray {
        val totalSamples = (totalDurationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(SAMPLE_RATE)
        val dialogueMix = FloatArray(totalSamples)
        val musicAndSfxMix = FloatArray(totalSamples)
        val duckEnvelope = FloatArray(totalSamples) { 1f } // 1f = full BGM, 0.28f = ducked under speech

        val audioHelper = AudioController(context)
        val decodedCache = mutableMapOf<String, FloatArray>()

        fun loadResampled(pathOrUri: String): FloatArray {
            decodedCache[pathOrUri]?.let { return it }
            val decoded = decodeToMonoFloat(context, pathOrUri)
            decodedCache[pathOrUri] = decoded
            return decoded
        }

        // Cumulative scene starts (shifted by intro card duration when enabled)
        val sceneStarts = DoubleArray(project.scenes.size)
        var acc = introOffsetSec.coerceAtLeast(0.0)
        project.scenes.forEachIndexed { idx, s ->
            sceneStarts[idx] = acc
            acc += s.durationSec
        }

        // 1. DIALOGUE LAYER
        val timeline = project.resolvedTimeline()
        val hasTimelineDialogue = timeline.dialogueClips.isNotEmpty()
        var anyDialogueSamples = false

        if (!timeline.dialogueTrackMuted) {
            if (hasTimelineDialogue) {
                timeline.dialogueClips.forEach { clip ->
                    if (clip.audioPath.isBlank()) return@forEach
                    val samples = runCatching { loadResampled(clip.audioPath) }.getOrNull() ?: return@forEach
                    if (samples.isEmpty()) return@forEach
                    val srcOffset = (clip.trimStartSec.coerceAtLeast(0f) * SAMPLE_RATE).toInt().coerceIn(0, samples.lastIndex)
                    val maxLen = if (clip.durationSec > 0.05f) (clip.durationSec * SAMPLE_RATE).toInt() else (samples.size - srcOffset)
                    val copyLen = min(maxLen, samples.size - srcOffset)
                    val destStart = ((clip.startSec.coerceAtLeast(0f) + introOffsetSec) * SAMPLE_RATE).toInt()
                    val gain = (clip.volume * project.voiceVolume).coerceIn(0f, 1.8f)
                    if (copyLen > 0 && destStart < totalSamples && gain > 0.001f) {
                        val scene = project.scenes.firstOrNull { it.id == clip.sceneId }
                        val sceneEffect = scene?.voiceEffect ?: VoiceEffect.NONE
                        val cleanup = scene?.voiceCleanupEnabled ?: false
                        val sliced = samples.copyOfRange(srcOffset, (srcOffset + copyLen).coerceAtMost(samples.size))
                        val cleaned = if (cleanup) VoiceCleanupProcessor.process(sliced, SAMPLE_RATE) else sliced
                        val pitched = VoicePitchSpeedProcessor.process(
                            cleaned, SAMPLE_RATE,
                            pitch = scene?.voicePitchOverride ?: 1.0f,
                            speed = scene?.voiceSpeedOverride ?: 1.0f
                        )
                        val processed = if (sceneEffect != VoiceEffect.NONE) {
                            VoiceEffectProcessor.process(pitched, SAMPLE_RATE, sceneEffect)
                        } else pitched
                        applyFadeInOut(processed, SAMPLE_RATE, scene?.voiceFadeInSec ?: 0f, scene?.voiceFadeOutSec ?: 0f)
                        mixInto(dialogueMix, processed, 0, destStart, processed.size, gain)
                        markSpeechRegion(
                            duckEnvelope,
                            destStart,
                            min(totalSamples, destStart + processed.size),
                            duckLevel = (scene?.bgmDuckingLevel ?: 0.28f).coerceIn(0.10f, 1.0f)
                        )
                        anyDialogueSamples = true
                    }
                }
            } else {
                project.scenes.forEachIndexed { idx, scene ->
                    val path = scene.voiceAudioPath ?: return@forEachIndexed
                    val rawSamples = runCatching { loadResampled(path) }.getOrNull() ?: return@forEachIndexed
                    if (rawSamples.isEmpty()) return@forEachIndexed
                    val startSample = (scene.voiceTrimStartSec.coerceAtLeast(0f) * SAMPLE_RATE).toInt().coerceIn(0, rawSamples.lastIndex)
                    val endSample = if (scene.voiceTrimEndSec > scene.voiceTrimStartSec + 0.1f) {
                        (scene.voiceTrimEndSec * SAMPLE_RATE).toInt().coerceIn(startSample + 1, rawSamples.size)
                    } else rawSamples.size
                    val trimmed = rawSamples.copyOfRange(startSample, endSample)
                    val cleaned = if (scene.voiceCleanupEnabled) VoiceCleanupProcessor.process(trimmed, SAMPLE_RATE) else trimmed
                    val pitched = VoicePitchSpeedProcessor.process(
                        cleaned, SAMPLE_RATE,
                        pitch = scene.voicePitchOverride,
                        speed = scene.voiceSpeedOverride
                    )
                    val effected = if (scene.voiceEffect != VoiceEffect.NONE) {
                        VoiceEffectProcessor.process(pitched, SAMPLE_RATE, scene.voiceEffect)
                    } else pitched
                    val samples = applyVoiceSpace(effected, scene.voiceSpace)
                    applyFadeInOut(samples, SAMPLE_RATE, scene.voiceFadeInSec, scene.voiceFadeOutSec)
                    val pauseBeforeSamples = (scene.pauseBeforeSec.coerceIn(0f, 2f) * SAMPLE_RATE).toInt()
                    val pauseAfterSamples = (scene.pauseAfterSec.coerceIn(0f, 2f) * SAMPLE_RATE).toInt()
                    val destStart = (sceneStarts[idx] * SAMPLE_RATE).toInt() + pauseBeforeSamples
                    val maxSceneLen = ((scene.durationSec * SAMPLE_RATE).toInt() - pauseBeforeSamples - pauseAfterSamples).coerceAtLeast(0)
                    val copyLen = min(samples.size, maxSceneLen)
                    val gain = project.voiceVolume.coerceIn(0f, 1.8f)
                    if (copyLen > 0 && destStart < totalSamples && gain > 0.001f) {
                        mixInto(dialogueMix, samples, 0, destStart, copyLen, gain)
                        markSpeechRegion(
                            duckEnvelope,
                            destStart,
                            min(totalSamples, destStart + copyLen),
                            duckLevel = scene.bgmDuckingLevel.coerceIn(0.10f, 1.0f)
                        )
                        anyDialogueSamples = true
                    }
                }
            }
        }

        // Smooth ducking envelope (attack ~80ms, release ~280ms)
        if (anyDialogueSamples) {
            smoothDuckEnvelope(duckEnvelope)
        }

        // 2. BACKGROUND MUSIC LAYER
        if (!timeline.musicTrackMuted && project.bgMusicVolume > 0.001f) {
            val useTimelineMusic = timeline.musicClips.isNotEmpty()
            if (useTimelineMusic) {
                timeline.musicClips.forEach { clip ->
                    val path = when {
                        !clip.customUri.isNullOrBlank() -> clip.customUri
                        clip.preset != BgMusicPreset.NONE && clip.preset != BgMusicPreset.CUSTOM -> {
                            runCatching { audioHelper.getOrCreateMelodyWav(clip.preset).absolutePath }.getOrNull()
                        }
                        else -> null
                    } ?: return@forEach
                    val samples = runCatching { loadResampled(path) }.getOrNull() ?: return@forEach
                    if (samples.isEmpty()) return@forEach

                    val destStart = ((clip.startSec.coerceAtLeast(0f) + introOffsetSec) * SAMPLE_RATE).toInt().coerceIn(0, totalSamples)
                    val clipLen = (clip.durationSec.coerceAtLeast(0.1f) * SAMPLE_RATE).toInt()
                    val destEnd = min(totalSamples, destStart + clipLen)
                    val fadeInSamples = (clip.fadeInSec.coerceAtLeast(0f) * SAMPLE_RATE).toInt()
                    val fadeOutSamples = (clip.fadeOutSec.coerceAtLeast(0f) * SAMPLE_RATE).toInt()
                    val baseGain = (clip.volume * project.bgMusicVolume).coerceIn(0f, 1.0f)

                    var srcIdx = 0
                    for (i in destStart until destEnd) {
                        val rel = i - destStart
                        var fade = 1f
                        if (fadeInSamples > 0 && rel < fadeInSamples) {
                            fade *= rel.toFloat() / fadeInSamples.toFloat()
                        }
                        val rem = destEnd - i
                        if (fadeOutSamples > 0 && rem < fadeOutSamples) {
                            fade *= rem.toFloat() / fadeOutSamples.toFloat()
                        }
                        musicAndSfxMix[i] += samples[srcIdx] * baseGain * fade * duckEnvelope[i]
                        srcIdx++
                        if (srcIdx >= samples.size) srcIdx = 0
                    }
                }
            } else if (project.bgMusicPreset != BgMusicPreset.NONE) {
                val musicPath = if (project.bgMusicPreset == BgMusicPreset.CUSTOM) {
                    project.bgMusicCustomUri
                } else {
                    runCatching { audioHelper.getOrCreateMelodyWav(project.bgMusicPreset).absolutePath }.getOrNull()
                }
                if (!musicPath.isNullOrBlank()) {
                    val samples = runCatching { loadResampled(musicPath) }.getOrNull()
                    if (samples != null && samples.isNotEmpty()) {
                        val fadeIn = (0.6f * SAMPLE_RATE).toInt()
                        val fadeOut = (1.0f * SAMPLE_RATE).toInt()
                        val baseGain = project.bgMusicVolume.coerceIn(0f, 1.0f)
                        var srcIdx = 0
                        for (i in 0 until totalSamples) {
                            var fade = 1f
                            if (i < fadeIn) fade *= i.toFloat() / fadeIn.toFloat()
                            val rem = totalSamples - i
                            if (rem < fadeOut) fade *= rem.toFloat() / fadeOut.toFloat()
                            musicAndSfxMix[i] += samples[srcIdx] * baseGain * fade * duckEnvelope[i]
                            srcIdx++
                            if (srcIdx >= samples.size) srcIdx = 0
                        }
                    }
                }
            }
        }

        // 3. SFX & AMBIENCE LAYER (built-in presets + imported custom MP3/WAV/M4A with auto-ducking)
        project.scenes.forEachIndexed { idx, scene ->
            val customPath = scene.customSfxPath?.takeIf { it.isNotBlank() && File(it).exists() }
            val sfxPath = customPath ?: if (scene.sfxPreset != SfxPreset.NONE) {
                runCatching { audioHelper.getOrCreateSfxWav(scene.sfxPreset).absolutePath }.getOrNull()
            } else null
            if (sfxPath != null) {
                val samples = runCatching { loadResampled(sfxPath) }.getOrNull()
                val sfxGain = (scene.sfxVolume.coerceIn(0f, 1f) * 0.72f).coerceIn(0f, 1f)
                if (samples != null && samples.isNotEmpty() && sfxGain > 0.001f) {
                    val destStart = (sceneStarts[idx] * SAMPLE_RATE).toInt().coerceIn(0, totalSamples)
                    val sceneLen = (scene.durationSec.coerceAtLeast(0.5) * SAMPLE_RATE).toInt()
                    val shouldLoop = customPath != null || scene.sfxPreset.isLoopingAmbience
                    if (shouldLoop) {
                        val destEnd = (destStart + sceneLen).coerceAtMost(totalSamples)
                        val fadeLen = (0.35f * SAMPLE_RATE).toInt().coerceAtLeast(1)
                        var srcIdx = 0
                        for (i in destStart until destEnd) {
                            val local = i - destStart
                            val rem = destEnd - i
                            var fade = 1f
                            if (local < fadeLen) fade *= local.toFloat() / fadeLen.toFloat()
                            if (rem < fadeLen) fade *= rem.toFloat() / fadeLen.toFloat()
                            musicAndSfxMix[i] += samples[srcIdx] * sfxGain * fade * duckEnvelope[i]
                            srcIdx++
                            if (srcIdx >= samples.size) srcIdx = 0
                        }
                    } else {
                        val offsetStart = ((sceneStarts[idx] + 0.08) * SAMPLE_RATE).toInt().coerceIn(0, totalSamples)
                        val copyLen = min(samples.size, totalSamples - offsetStart)
                        for (k in 0 until copyLen) {
                            val i = offsetStart + k
                            musicAndSfxMix[i] += samples[k] * sfxGain * (0.65f + 0.35f * duckEnvelope[i])
                        }
                    }
                }
            }
            // 3b. Timed SFX Cues at exact second offsets inside the scene (runs even if sfxPreset is NONE)
            scene.timedSfxCues.forEach { cue ->
                if (cue.sfxPreset == SfxPreset.NONE) return@forEach
                val cuePath = runCatching { audioHelper.getOrCreateSfxWav(cue.sfxPreset).absolutePath }.getOrNull() ?: return@forEach
                val cueSamples = runCatching { loadResampled(cuePath) }.getOrNull() ?: return@forEach
                if (cueSamples.isEmpty()) return@forEach
                val cueStart = ((sceneStarts[idx] + cue.atSec.toDouble().coerceAtLeast(0.0)) * SAMPLE_RATE).toInt().coerceIn(0, totalSamples)
                val maxCueLen = min(cueSamples.size, (3.2 * SAMPLE_RATE).toInt())
                val copyLen = min(maxCueLen, totalSamples - cueStart)
                val cueGain = cue.volume.coerceIn(0f, 1f) * 0.85f
                for (k in 0 until copyLen) {
                    val i = cueStart + k
                    musicAndSfxMix[i] += cueSamples[k] * cueGain * (0.7f + 0.3f * duckEnvelope[i])
                }
            }
        }

        audioHelper.release()

        val masterCfg = com.example.data.local.AudioMasterStore.load(context)
        val masterGain = if (masterCfg.boostEnabled) 1.28 else 1.0
        val endFadeSamples = (masterCfg.endFadeOutSec * SAMPLE_RATE).roundToInt().coerceIn(0, totalSamples / 2)

        // Final soft-limited master mix with optional boost & smooth end fade-out
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            var mixed = (dialogueMix[i] + musicAndSfxMix[i]).toDouble() * masterGain
            if (endFadeSamples > 0) {
                val rem = totalSamples - 1 - i
                if (rem < endFadeSamples) {
                    mixed *= rem.toDouble() / endFadeSamples.toDouble()
                }
            }
            val limited = if (mixed > 0.9 || mixed < -0.9) tanh(mixed) else mixed
            out[i] = (limited.coerceIn(-1.0, 1.0) * 32767.0).roundToInt().toShort()
        }
        return out
    }

    /**
     * Checks if the project actually has any non-silent audio source to mux.
     */
    fun hasAnyAudio(project: StudioProject): Boolean {
        val tl = project.resolvedTimeline()
        val hasDialogue = !tl.dialogueTrackMuted && (
            tl.dialogueClips.any { it.audioPath.isNotBlank() } ||
                project.scenes.any { !it.voiceAudioPath.isNullOrBlank() }
            )
        val hasMusic = !tl.musicTrackMuted && project.bgMusicVolume > 0.001f && (
            tl.musicClips.any { it.preset != BgMusicPreset.NONE || !it.customUri.isNullOrBlank() } ||
                (project.bgMusicPreset != BgMusicPreset.NONE &&
                    (project.bgMusicPreset != BgMusicPreset.CUSTOM || !project.bgMusicCustomUri.isNullOrBlank()))
            )
        val hasSfx = project.scenes.any {
            it.sfxPreset != SfxPreset.NONE || !it.customSfxPath.isNullOrBlank() || it.timedSfxCues.isNotEmpty()
        }
        return hasDialogue || hasMusic || hasSfx
    }

    internal fun applyFadeInOut(samples: FloatArray, sampleRate: Int, fadeInSec: Float, fadeOutSec: Float) {
        if (samples.isEmpty()) return
        val fadeInN = (fadeInSec.coerceAtLeast(0f) * sampleRate).toInt().coerceAtMost(samples.size / 2)
        val fadeOutN = (fadeOutSec.coerceAtLeast(0f) * sampleRate).toInt().coerceAtMost(samples.size / 2)
        if (fadeInN > 1) {
            for (i in 0 until fadeInN) {
                samples[i] *= i.toFloat() / fadeInN.toFloat()
            }
        }
        if (fadeOutN > 1) {
            for (i in 0 until fadeOutN) {
                val idx = samples.size - 1 - i
                samples[idx] *= i.toFloat() / fadeOutN.toFloat()
            }
        }
    }

    /**
     * Encodes [pcmSamples] into AAC and writes them into an already-configured [muxer]
     * using [audioTrackIndex]. Call after muxer.start().
     */
    fun encodeAndWriteAac(
        pcmSamples: ShortArray,
        codec: MediaCodec,
        muxer: MediaMuxer,
        audioTrackIndex: Int,
        onProgress: ((Float) -> Unit)? = null
    ) {
        val info = MediaCodec.BufferInfo()
        val total = pcmSamples.size
        var offset = 0
        var eosQueued = false
        var eosReceived = false
        var ptsUs: Long = 0L

        while (!eosReceived) {
            if (!eosQueued) {
                val inIdx = codec.dequeueInputBuffer(10_000L)
                if (inIdx >= 0) {
                    val inBuf = codec.getInputBuffer(inIdx)
                    if (inBuf != null) {
                        inBuf.clear()
                        val maxShorts = inBuf.remaining() / 2
                        val toWrite = min(maxShorts, total - offset)
                        if (toWrite <= 0) {
                            codec.queueInputBuffer(
                                inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            eosQueued = true
                        } else {
                            inBuf.order(ByteOrder.LITTLE_ENDIAN)
                            val shortView = inBuf.asShortBuffer()
                            shortView.put(pcmSamples, offset, toWrite)
                            inBuf.limit(toWrite * 2)
                            codec.queueInputBuffer(inIdx, 0, toWrite * 2, ptsUs, 0)
                            offset += toWrite
                            ptsUs = (offset.toLong() * 1_000_000L) / SAMPLE_RATE.toLong()
                            onProgress?.invoke(offset.toFloat() / total.coerceAtLeast(1).toFloat())
                        }
                    }
                }
            }

            while (true) {
                val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        // Format handled by pre-configured muxer track
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            info.size = 0
                        }
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(audioTrackIndex, outBuf, info)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            eosReceived = true
                            break
                        }
                    }
                }
            }
        }
    }

    /**
     * Creates and starts an AAC encoder ready to return its output [MediaFormat] via
     * priming (some Android encoders require checking the output format after start or
     * constructing the CSD-0 config buffer).
     */
    fun createAacEncoder(): MediaCodec {
        val format = MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, CHANNEL_COUNT
        ).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, AAC_BITRATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        return codec
    }

    /**
     * Builds the MPEG-4 AAC AudioSpecificConfig (2 bytes) for AAC-LC 44.1kHz mono,
     * allowing MediaMuxer.addTrack before the video loop begins cleanly on every API level.
     */
    fun createAacMuxerFormat(): MediaFormat {
        // freqIdx for 44100 Hz = 4, audioObjectType AAC-LC = 2, channels = 1
        val freqIdx = 4
        val aot = 2
        val b0 = ((aot shl 3) or (freqIdx shr 1)).toByte()
        val b1 = (((freqIdx and 1) shl 7) or (CHANNEL_COUNT shl 3)).toByte()
        val csd0 = ByteBuffer.wrap(byteArrayOf(b0, b1))
        return MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, CHANNEL_COUNT
        ).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, AAC_BITRATE)
            setByteBuffer("csd-0", csd0)
        }
    }

    private fun mixInto(
        dest: FloatArray,
        src: FloatArray,
        srcOffset: Int,
        destStart: Int,
        length: Int,
        gain: Float
    ) {
        val safeLen = min(min(length, src.size - srcOffset), dest.size - destStart)
        for (i in 0 until safeLen) {
            dest[destStart + i] += src[srcOffset + i] * gain
        }
    }

    private fun markSpeechRegion(duck: FloatArray, start: Int, end: Int, duckLevel: Float = 0.28f) {
        val s = start.coerceIn(0, duck.size)
        val e = end.coerceIn(s, duck.size)
        for (i in s until e) {
            if (duckLevel < duck[i]) duck[i] = duckLevel
        }
    }

    private fun smoothDuckEnvelope(env: FloatArray) {
        // Exponential attack/release smoothing
        val attackCoeff = 0.0005f
        val releaseCoeff = 0.00012f
        var current = 1f
        for (i in env.indices) {
            val target = env[i]
            val coeff = if (target < current) attackCoeff else releaseCoeff
            current += (target - current) * coeff
            env[i] = current
        }
    }

    internal fun decodeToMonoFloat(context: Context, pathOrUri: String): FloatArray {
        // Fast path for plain PCM WAV files
        val wavAttempt = runCatching { decodeWavFast(context, pathOrUri) }.getOrNull()
        if (wavAttempt != null && wavAttempt.isNotEmpty()) return wavAttempt

        // Fallback to MediaExtractor + MediaCodec for MP3 / M4A / AAC / OGG
        return runCatching { decodeViaMediaCodec(context, pathOrUri) }
            .onFailure { Log.w(MIX_TAG, "Decode failed for $pathOrUri: ${it.message}") }
            .getOrDefault(FloatArray(0))
    }

    private fun decodeWavFast(context: Context, pathOrUri: String): FloatArray? {
        val bytes = if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
            val uri = Uri.parse(pathOrUri)
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } else {
            val f = File(pathOrUri)
            if (f.exists()) FileInputStream(f).use { it.readBytes() } else null
        } ?: return null

        if (bytes.size < 44) return null
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null

        var pos = 12
        var channels = 1
        var srcRate = 22050
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = ByteBuffer.wrap(bytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (chunkId == "fmt " && chunkSize >= 16 && pos + 8 + 16 <= bytes.size) {
                val fmt = ByteBuffer.wrap(bytes, pos + 8, chunkSize).order(ByteOrder.LITTLE_ENDIAN)
                val audioFmt = fmt.short.toInt()
                if (audioFmt != 1) return null // non-PCM WAV, let MediaCodec handle it
                channels = fmt.short.toInt().coerceAtLeast(1)
                srcRate = fmt.int.coerceAtLeast(8000)
                fmt.int // byteRate
                fmt.short // blockAlign
                bitsPerSample = fmt.short.toInt()
            } else if (chunkId == "data") {
                dataOffset = pos + 8
                dataSize = min(chunkSize, bytes.size - dataOffset).coerceAtLeast(0)
                break
            }
            pos += 8 + chunkSize.coerceAtLeast(0)
            if (pos % 2 == 1) pos++
        }

        if (dataOffset < 0 || dataSize <= 0 || bitsPerSample != 16) return null
        val totalFrames = dataSize / (2 * channels)
        if (totalFrames <= 0) return null
        val mono = FloatArray(totalFrames)
        val bb = ByteBuffer.wrap(bytes, dataOffset, dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until totalFrames) {
            var sum = 0f
            for (c in 0 until channels) {
                sum += bb.short.toFloat() / 32768f
            }
            mono[i] = sum / channels.toFloat()
        }
        return resampleLinear(mono, srcRate, SAMPLE_RATE)
    }

    private fun decodeViaMediaCodec(context: Context, pathOrUri: String): FloatArray {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                extractor.setDataSource(context, Uri.parse(pathOrUri), null)
            } else {
                extractor.setDataSource(pathOrUri)
            }
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return FloatArray(0)
            extractor.selectTrack(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return FloatArray(0)
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1
            var srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else SAMPLE_RATE

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            val outChunks = mutableListOf<ShortArray>()
            var totalShorts = 0
            var inputDone = false
            var outputDone = false
            val maxShortsCap = SAMPLE_RATE * 120 * 2 // cap 120s stereo safety limit

            while (!outputDone && totalShorts < maxShortsCap) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val read = extractor.readSampleData(inBuf, 0)
                            if (read < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val nf = codec.outputFormat
                        if (nf.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = nf.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        if (nf.containsKey(MediaFormat.KEY_SAMPLE_RATE)) srcRate = nf.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            val count = info.size / 2
                            val chunk = ShortArray(count)
                            outBuf.asShortBuffer().get(chunk)
                            outChunks.add(chunk)
                            totalShorts += count
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            if (totalShorts == 0) return FloatArray(0)
            val totalFrames = totalShorts / max(1, channels)
            val mono = FloatArray(totalFrames)
            var frameIdx = 0
            var chAccum = 0f
            var chCount = 0
            for (chunk in outChunks) {
                for (s in chunk) {
                    chAccum += s.toFloat() / 32768f
                    chCount++
                    if (chCount >= channels) {
                        if (frameIdx < mono.size) mono[frameIdx++] = chAccum / channels.toFloat()
                        chAccum = 0f
                        chCount = 0
                    }
                }
            }
            return resampleLinear(mono, srcRate, SAMPLE_RATE)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun resampleLinear(input: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        if (input.isEmpty() || srcRate == dstRate) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (input.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        val last = input.lastIndex
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx = pos.toInt().coerceIn(0, last)
            val next = (idx + 1).coerceAtMost(last)
            val frac = (pos - idx).toFloat()
            out[i] = input[idx] * (1f - frac) + input[next] * frac
        }
        return out
    }

    private fun applyVoiceSpace(input: FloatArray, space: com.example.data.model.VoiceSpacePreset): FloatArray {
        if (input.isEmpty() || space == com.example.data.model.VoiceSpacePreset.NONE) return input
        val out = input.copyOf()
        when (space) {
            com.example.data.model.VoiceSpacePreset.NONE -> Unit
            com.example.data.model.VoiceSpacePreset.ROOM -> {
                val delay = (SAMPLE_RATE * 0.065).toInt()
                val decay = 0.26f
                for (i in delay until out.size) {
                    out[i] = (out[i] + out[i - delay] * decay).coerceIn(-1f, 1f)
                }
            }
            com.example.data.model.VoiceSpacePreset.HALL_ECHO -> {
                val delay = (SAMPLE_RATE * 0.19).toInt()
                val decay = 0.42f
                for (i in delay until out.size) {
                    out[i] = (out[i] + out[i - delay] * decay).coerceIn(-1f, 1f)
                }
            }
            com.example.data.model.VoiceSpacePreset.OLD_RADIO -> {
                // High-pass + warm midrange saturation for vintage radio timbre
                var prev = 0f
                var lp = 0f
                for (i in out.indices) {
                    val hp = out[i] - prev * 0.88f
                    prev = out[i]
                    lp += (hp - lp) * 0.24f
                    out[i] = kotlin.math.tanh((lp * 1.9f).toDouble()).toFloat().coerceIn(-1f, 1f)
                }
            }
            com.example.data.model.VoiceSpacePreset.PHONE_CALL -> {
                // Tight narrow band-pass filter simulating handset speaker
                var prev = 0f
                var lp = 0f
                for (i in out.indices) {
                    val hp = out[i] - prev * 0.92f
                    prev = out[i]
                    lp += (hp - lp) * 0.30f
                    out[i] = (lp * 1.45f).coerceIn(-1f, 1f)
                }
            }
        }
        return out
    }
}
