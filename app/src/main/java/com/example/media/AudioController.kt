package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.core.BanglaPronunciationHelper
import com.example.core.VoiceAgeProfile
import com.example.data.model.BgMusicPreset
import com.example.data.model.SfxPreset
import com.example.data.model.VoiceEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "AudioController"

class AudioController(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var currentRecordFile: File? = null
    private var voicePlayer: MediaPlayer? = null
    private var bgmPlayer: MediaPlayer? = null
    private var sfxPlayer: MediaPlayer? = null
    private var dspTrack: AudioTrack? = null
    private var dspJob: Job? = null
    private val dspScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    val mediaDir: File
        get() = File(context.filesDir, "media").apply { if (!exists()) mkdirs() }

    fun ensureTtsInitialized(onReady: (Boolean) -> Unit = {}) {
        if (ttsReady && tts != null) {
            onReady(true)
            return
        }
        val created = runCatching {
            TextToSpeech(context.applicationContext) { status ->
                val ok = if (status == TextToSpeech.SUCCESS) {
                    runCatching {
                        val bnBd = Locale("bn", "BD")
                        val bnIn = Locale("bn", "IN")
                        val res = tts?.setLanguage(bnBd)
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            val resIn = tts?.setLanguage(bnIn)
                            if (resIn == TextToSpeech.LANG_MISSING_DATA || resIn == TextToSpeech.LANG_NOT_SUPPORTED) {
                                tts?.setLanguage(Locale.getDefault())
                            }
                        }
                        tts?.setSpeechRate(0.95f)
                        true
                    }.onFailure { err ->
                        Log.w(TAG, "TTS language setup failed: ${err.message}")
                    }.getOrDefault(false)
                } else {
                    Log.w(TAG, "TTS init failed: $status")
                    false
                }
                ttsReady = ok
                onReady(ok)
            }
        }.onFailure { err ->
            Log.w(TAG, "TTS engine unavailable: ${err.message}")
        }.getOrNull()
        tts = created
        if (created == null) {
            ttsReady = false
            onReady(false)
        }
    }

    suspend fun synthesizeToWav(
        text: String,
        languageLabel: String = "বাংলা",
        pitch: Float = 1.0f,
        speechRate: Float = 0.95f
    ): Result<File> = withContext(Dispatchers.Main) {
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("কথা বা সংলাপ খালি"))
        }
        val initialized = if (ttsReady && tts != null) true else {
            suspendCancellableCoroutine { cont ->
                ensureTtsInitialized { ready ->
                    if (cont.isActive) cont.resume(ready)
                }
            }
        }
        val engine = tts
        if (!initialized || engine == null) {
            return@withContext Result.failure(
                IllegalStateException("এই ডিভাইসে ভয়েস ইঞ্জিন পাওয়া যায়নি। নিজস্ব ভয়েস রেকর্ড করুন।")
            )
        }

        val targetLocale = when {
            languageLabel.contains("English", ignoreCase = true) -> Locale.US
            else -> Locale("bn", "BD")
        }
        val langRes = engine.setLanguage(targetLocale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackRes = engine.setLanguage(Locale("bn", "IN"))
            if (fallbackRes == TextToSpeech.LANG_MISSING_DATA || fallbackRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.getDefault())
            }
        }
        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
        engine.setSpeechRate(speechRate.coerceIn(0.75f, 1.3f))

        val outFile = File(mediaDir, "tts_${UUID.randomUUID().toString().take(8)}.wav")
        val utteranceId = UUID.randomUUID().toString()

        suspendCancellableCoroutine { cont ->
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) {
                        if (outFile.exists() && outFile.length() > 44) {
                            cont.resume(Result.success(outFile))
                        } else {
                            cont.resume(Result.failure(IllegalStateException("ভয়েস ফাইল তৈরি হয়নি।")))
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) {
                        cont.resume(Result.failure(IllegalStateException("ভয়েস তৈরিতে ত্রুটি হয়েছে।")))
                    }
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && cont.isActive) {
                        cont.resume(Result.failure(IllegalStateException("ভয়েস তৈরিতে ত্রুটি (কোড: $errorCode)")))
                    }
                }
            })

            val spokenText = if (targetLocale.language == "bn") {
                BanglaPronunciationHelper.normalizeForTts(text.take(450), context)
            } else text.take(450)
            val params = Bundle()
            val queued = engine.synthesizeToFile(spokenText, params, outFile, utteranceId)
            if (queued != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(Result.failure(IllegalStateException("TTS কিউ ব্যর্থ হয়েছে।")))
            }

            cont.invokeOnCancellation {
                runCatching { engine.stop() }
                if (outFile.exists()) outFile.delete()
            }
        }
    }

    private fun resolveLocaleForLabel(languageLabel: String): Locale {
        val l = languageLabel.lowercase(Locale.ROOT)
        return when {
            "english" in l || "ইংরেজি" in l -> Locale.US
            "hindi" in l || "হিন্দি" in l -> Locale("hi", "IN")
            "arabic" in l || "আরবি" in l -> Locale("ar")
            "spanish" in l || "স্প্যানিশ" in l -> Locale("es", "ES")
            "japanese" in l || "জাপানি" in l -> Locale.JAPAN
            "french" in l || "ফ্রেঞ্চ" in l -> Locale.FRANCE
            else -> Locale("bn", "BD")
        }
    }

    fun speakText(
        text: String,
        languageLabel: String = "বাংলা",
        onComplete: () -> Unit = {}
    ) {
        speakTextWithTuning(
            text = text,
            languageLabel = languageLabel,
            ageProfile = VoiceAgeProfile.ADULT,
            pitch = 1.0f,
            speechRate = 0.95f,
            applyBanglaPack = true,
            onComplete = onComplete
        )
    }

    fun speakTextWithTuning(
        text: String,
        languageLabel: String = "বাংলা",
        ageProfile: VoiceAgeProfile = VoiceAgeProfile.ADULT,
        pitch: Float = ageProfile.defaultPitch,
        speechRate: Float = ageProfile.defaultRate,
        applyBanglaPack: Boolean = true,
        onComplete: () -> Unit = {}
    ) {
        val rawClean = text.trim().take(600)
        if (rawClean.isBlank()) {
            onComplete()
            return
        }
        val desired = resolveLocaleForLabel(languageLabel)
        val spoken = if (applyBanglaPack && desired.language == "bn") {
            BanglaPronunciationHelper.normalizeForTts(rawClean, context)
        } else {
            rawClean
        }
        ensureTtsInitialized { ready ->
            val engine = tts
            if (!ready || engine == null) {
                onComplete()
                return@ensureTtsInitialized
            }
            val res = engine.setLanguage(desired)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                if (desired.language == "bn") {
                    val alt = engine.setLanguage(Locale("bn", "IN"))
                    if (alt == TextToSpeech.LANG_MISSING_DATA || alt == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }
                } else {
                    engine.setLanguage(Locale.getDefault())
                }
            }
            runCatching {
                engine.setPitch(pitch.coerceIn(0.60f, 1.60f))
                engine.setSpeechRate(speechRate.coerceIn(0.60f, 1.50f))
            }
            val utteranceId = UUID.randomUUID().toString()
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId) onComplete()
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId) onComplete()
                }
                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId) onComplete()
                }
            })
            engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    fun startRecording(): File? {
        stopRecording()
        return try {
            val file = File(mediaDir, "rec_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setMaxDuration(60_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = r
            currentRecordFile = file
            file
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            recorder = null
            currentRecordFile = null
            null
        }
    }

    fun getMaxAmplitudeNormalized(): Float {
        return try {
            val amp = recorder?.maxAmplitude ?: 0
            (amp / 22000f).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }

    fun stopRecording(): File? {
        val file = currentRecordFile
        try {
            recorder?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Stop recording warning", e)
        } finally {
            runCatching { recorder?.release() }
            recorder = null
            currentRecordFile = null
        }
        return file?.takeIf { it.exists() && it.length() > 0 }
    }

    fun getAudioDurationSec(uriOrPath: String): Double {
        val retriever = MediaMetadataRetriever()
        return try {
            if (uriOrPath.startsWith("content://") || uriOrPath.startsWith("file://")) {
                retriever.setDataSource(context, Uri.parse(uriOrPath))
            } else {
                retriever.setDataSource(uriOrPath)
            }
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            (ms / 1000.0).coerceAtLeast(0.0)
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading duration for $uriOrPath", e)
            0.0
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun readAudioBytesAndMime(uriOrPath: String): Pair<ByteArray, String>? {
        return try {
            val maxBytes = com.example.core.ModelConfig.MAX_INLINE_AUDIO_BYTES
            val inputStream = if (uriOrPath.startsWith("content://") || uriOrPath.startsWith("file://")) {
                val uri = Uri.parse(uriOrPath)
                context.contentResolver.openInputStream(uri)
            } else {
                val f = File(uriOrPath)
                if (f.exists()) f.inputStream() else null
            } ?: return null

            val bytes = inputStream.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IllegalArgumentException("অডিও ফাইল খুব বড়। অনুগ্রহ করে ১৮ MB-এর নিচে অডিও দিন।")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            if (bytes.isEmpty()) return null

            val rawMime = if (uriOrPath.startsWith("content://")) {
                context.contentResolver.getType(Uri.parse(uriOrPath))
            } else null
            val mime = normalizeAudioMimeType(rawMime, uriOrPath)
            bytes to mime
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed reading audio bytes", e)
            null
        }
    }

    fun playVoice(
        pathOrUri: String,
        volume: Float = 1.0f,
        startOffsetMs: Int = 0,
        onComplete: () -> Unit = {}
    ) {
        stopVoice()
        try {
            val mp = MediaPlayer().apply {
                if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                    setDataSource(context, Uri.parse(pathOrUri))
                } else {
                    setDataSource(pathOrUri)
                }
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setOnCompletionListener {
                    onComplete()
                }
                prepare()
                if (startOffsetMs > 0) {
                    val safeMs = startOffsetMs.coerceAtMost((duration - 100).coerceAtLeast(0))
                    seekTo(safeMs)
                }
                start()
            }
            voicePlayer = mp
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play voice $pathOrUri", e)
        }
    }

    fun updateVoiceVolume(volume: Float) {
        runCatching {
            voicePlayer?.setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
        }
    }

    /**
     * Live DSP voice effect preview: decodes voice audio, runs VoiceEffectProcessor,
     * and plays the processed PCM immediately via AudioTrack before MP4 export.
     */
    fun playVoiceWithEffect(
        pathOrUri: String,
        effect: VoiceEffect,
        volume: Float = 1.0f,
        cleanup: Boolean = false,
        trimStartSec: Float = 0f,
        trimEndSec: Float = 0f,
        fadeInSec: Float = 0f,
        fadeOutSec: Float = 0f,
        pitchOverride: Float = 1.0f,
        speedOverride: Float = 1.0f,
        onComplete: () -> Unit = {}
    ) {
        val hasPitchSpeed = kotlin.math.abs(pitchOverride - 1.0f) > 0.02f || kotlin.math.abs(speedOverride - 1.0f) > 0.02f
        val needsDsp = effect != VoiceEffect.NONE || cleanup || hasPitchSpeed || trimStartSec > 0.05f || trimEndSec > 0.1f || fadeInSec > 0.05f || fadeOutSec > 0.05f
        if (!needsDsp) {
            playVoice(pathOrUri, volume, 0, onComplete)
            return
        }
        stopVoice()
        dspJob = dspScope.launch {
            val played = runCatching {
                val raw = AudioMixer.decodeToMonoFloat(context, pathOrUri)
                if (raw.isEmpty()) return@runCatching false
                val startIdx = (trimStartSec.coerceAtLeast(0f) * AudioMixer.SAMPLE_RATE).toInt().coerceIn(0, raw.lastIndex)
                val endIdx = if (trimEndSec > trimStartSec + 0.1f) {
                    (trimEndSec * AudioMixer.SAMPLE_RATE).toInt().coerceIn(startIdx + 1, raw.size)
                } else raw.size
                val trimmed = raw.copyOfRange(startIdx, endIdx)
                val cleaned = if (cleanup) VoiceCleanupProcessor.process(trimmed, AudioMixer.SAMPLE_RATE) else trimmed
                val pitched = VoicePitchSpeedProcessor.process(cleaned, AudioMixer.SAMPLE_RATE, pitchOverride, speedOverride)
                val processed = if (effect != VoiceEffect.NONE) VoiceEffectProcessor.process(pitched, AudioMixer.SAMPLE_RATE, effect) else pitched
                AudioMixer.applyFadeInOut(processed, AudioMixer.SAMPLE_RATE, fadeInSec, fadeOutSec)
                val vol = volume.coerceIn(0f, 1f)
                val pcm = ShortArray(processed.size) { i ->
                    (processed[i] * vol * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    AudioMixer.SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(AudioMixer.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                dspTrack = track
                track.play()
                var offset = 0
                val chunk = 2048
                while (offset < pcm.size && isActive) {
                    val count = minOf(chunk, pcm.size - offset)
                    track.write(pcm, offset, count)
                    offset += count
                }
                runCatching {
                    track.stop()
                    track.release()
                }
                if (dspTrack === track) dspTrack = null
                true
            }.onFailure { err ->
                Log.w(TAG, "Live DSP preview failed: ${err.message}")
            }.getOrDefault(false)

            if (!played && isActive) {
                withContext(Dispatchers.Main) {
                    playVoice(pathOrUri, volume, 0, onComplete)
                }
            } else if (isActive) {
                withContext(Dispatchers.Main) { onComplete() }
            }
        }
    }

    fun stopVoice() {
        dspJob?.cancel()
        dspJob = null
        runCatching {
            dspTrack?.stop()
            dspTrack?.release()
        }
        dspTrack = null
        runCatching {
            voicePlayer?.stop()
            voicePlayer?.release()
        }
        voicePlayer = null
    }

    fun playBackgroundMusic(
        preset: BgMusicPreset,
        customUri: String?,
        volume: Float,
        loop: Boolean = true
    ) {
        stopBackgroundMusic()
        if (preset == BgMusicPreset.NONE || volume <= 0.005f) return
        try {
            val mp = MediaPlayer().apply {
                if (preset == BgMusicPreset.CUSTOM && !customUri.isNullOrBlank()) {
                    setDataSource(context, Uri.parse(customUri))
                } else {
                    val wavFile = getOrCreateMelodyWav(preset)
                    setDataSource(wavFile.absolutePath)
                }
                isLooping = loop
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                prepare()
                start()
            }
            bgmPlayer = mp
        } catch (e: Exception) {
            Log.w(TAG, "Failed playing bg music", e)
        }
    }

    fun updateBgmVolume(volume: Float) {
        runCatching {
            bgmPlayer?.setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
        }
    }

    fun stopBackgroundMusic() {
        runCatching {
            bgmPlayer?.stop()
            bgmPlayer?.release()
        }
        bgmPlayer = null
    }

    fun playSfx(preset: SfxPreset, volume: Float = 0.55f) {
        stopSfx()
        if (preset == SfxPreset.NONE || volume <= 0.01f) return
        try {
            val file = getOrCreateSfxWav(preset)
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                isLooping = preset.isLoopingAmbience
                prepare()
                start()
            }
            sfxPlayer = mp
        } catch (e: Exception) {
            Log.w(TAG, "Failed playing SFX ${preset.id}", e)
        }
    }

    fun playCustomAudioPath(filePath: String, volume: Float = 0.65f, loop: Boolean = true) {
        stopSfx()
        val file = File(filePath)
        if (!file.exists() || volume <= 0.01f) return
        try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                isLooping = loop
                prepare()
                start()
            }
            sfxPlayer = mp
        } catch (e: Exception) {
            Log.w(TAG, "Failed playing custom SFX $filePath", e)
        }
    }

    fun updateSfxVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        runCatching { sfxPlayer?.setVolume(v, v) }
    }

    fun stopSfx() {
        runCatching {
            sfxPlayer?.stop()
            sfxPlayer?.release()
        }
        sfxPlayer = null
    }

    fun getOrCreateSfxWav(preset: SfxPreset): File {
        val file = File(mediaDir, "sfx_${preset.id}.wav")
        if (file.exists() && file.length() > 1000) return file

        val sampleRate = 22050
        val synthPcm = BangladeshiSfxSynth.synthesize(preset, sampleRate)
        if (synthPcm != null) {
            writePcmWav(file, synthPcm, sampleRate)
            return file
        }
        val durationSec = when (preset) {
            SfxPreset.RAIN_AMBIENCE, SfxPreset.WIND -> 4.0
            SfxPreset.SUSPENSE_BOOM -> 2.2
            else -> 2.6
        }
        val totalSamples = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(totalSamples)
        var noiseSeed = 1337L
        fun nextNoise(): Double {
            noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
            return (noiseSeed.toDouble() / 0x3fffffffL) - 1.0
        }
        var lastLow = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val pos = i.toDouble() / totalSamples
            val sample = when (preset) {
                SfxPreset.RAIN_AMBIENCE -> {
                    val n = nextNoise()
                    lastLow = lastLow * 0.72 + n * 0.28
                    val drop = if (i % 1900 < 60) sin(2.0 * PI * 900.0 * t) * 0.25 else 0.0
                    (lastLow * 0.6 + drop) * 0.55
                }
                SfxPreset.WIND -> {
                    val n = nextNoise()
                    lastLow = lastLow * 0.92 + n * 0.08
                    val lfo = 0.45 + 0.55 * sin(2.0 * PI * 0.35 * t)
                    lastLow * lfo * 1.4
                }
                SfxPreset.FOOTSTEPS -> {
                    val stepPhase = (t * 2.2) % 1.0
                    val hit = if (stepPhase < 0.14) exp(-stepPhase * 32.0) * sin(2.0 * PI * 95.0 * stepPhase) else 0.0
                    val grit = if (stepPhase < 0.08) nextNoise() * exp(-stepPhase * 40.0) * 0.35 else 0.0
                    (hit + grit) * 0.85
                }
                SfxPreset.APPLAUSE -> {
                    val burst = (0.55 + 0.45 * sin(2.0 * PI * 7.5 * t)) * (1.0 - pos * 0.45)
                    val env = sin(PI * pos).coerceAtLeast(0.0)
                    nextNoise() * burst * env * 0.48
                }
                SfxPreset.SUSPENSE_BOOM -> {
                    val freq = 110.0 * exp(-t * 1.15) + 38.0
                    val env = exp(-t * 1.3)
                    (sin(2.0 * PI * freq * t) * 0.75 + sin(2.0 * PI * freq * 0.5 * t) * 0.35) * env
                }
                SfxPreset.SPARKLE -> {
                    val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.50)
                    val noteIdx = (pos * freqs.size).toInt().coerceAtMost(freqs.lastIndex)
                    val local = (pos * freqs.size) - noteIdx
                    val f = freqs[noteIdx]
                    val env = exp(-local * 3.8)
                    (sin(2.0 * PI * f * t) * 0.65 + sin(2.0 * PI * f * 2.0 * t) * 0.22) * env
                }
                SfxPreset.NONE -> 0.0
                else -> 0.0
            }
            pcm[i] = (sample * 16000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        writePcmWav(file, pcm, sampleRate)
        return file
    }

    /**
     * Reads normalized amplitude peaks (0.1..1.0) from 16-bit PCM WAV files for real timeline waveforms.
     * Falls back to an empty list for compressed formats (M4A/MP3/content URIs).
     */
    fun extractWaveformPeaks(pathOrUri: String, buckets: Int = 36): List<Float> {
        if (buckets <= 0) return emptyList()
        return runCatching {
            val file = when {
                pathOrUri.startsWith("file://") -> File(Uri.parse(pathOrUri).path ?: return@runCatching emptyList())
                !pathOrUri.startsWith("content://") -> File(pathOrUri)
                else -> return@runCatching emptyList()
            }
            if (!file.exists() || !file.name.endsWith(".wav", ignoreCase = true) || file.length() <= 44L) {
                return@runCatching emptyList()
            }
            val bytes = file.readBytes()
            val sampleCount = (bytes.size - 44) / 2
            if (sampleCount < buckets) return@runCatching emptyList()
            val bb = ByteBuffer.wrap(bytes, 44, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
            val perBucket = (sampleCount / buckets).coerceAtLeast(1)
            val rawPeaks = FloatArray(buckets)
            var maxPeak = 1f
            for (b in 0 until buckets) {
                var peak = 0f
                val step = (perBucket / 24).coerceAtLeast(1)
                val start = b * perBucket
                val end = ((b + 1) * perBucket).coerceAtMost(sampleCount)
                var i = start
                while (i < end) {
                    val sample = kotlin.math.abs(bb.getShort(i * 2).toInt()).toFloat()
                    if (sample > peak) peak = sample
                    i += step
                }
                rawPeaks[b] = peak
                if (peak > maxPeak) maxPeak = peak
            }
            rawPeaks.map { (it / maxPeak).coerceIn(0.14f, 1f) }
        }.getOrDefault(emptyList())
    }

    fun getOrCreateMelodyWav(preset: BgMusicPreset): File {
        val file = File(mediaDir, "bgm_${preset.id}.wav")
        if (file.exists() && file.length() > 1000) return file

        val sampleRate = 22050
        val folkPcm = TraditionalBgmSynth.synthesize(preset, sampleRate)
        if (folkPcm != null) {
            writePcmWav(file, folkPcm, sampleRate)
            return file
        }
        val durationSec = 8.0
        val totalSamples = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(totalSamples)

        // Simple copyright-free procedural harmonic melodies
        val freqs = when (preset) {
            BgMusicPreset.CALM -> doubleArrayOf(261.63, 329.63, 392.00, 329.63, 293.66, 349.23, 440.00, 392.00)
            BgMusicPreset.UPBEAT -> doubleArrayOf(392.00, 440.00, 493.88, 523.25, 493.88, 440.00, 392.00, 329.63)
            BgMusicPreset.DRAMATIC -> doubleArrayOf(220.00, 261.63, 246.94, 196.00, 220.00, 293.66, 261.63, 220.00)
            BgMusicPreset.MYSTERY -> doubleArrayOf(246.94, 293.66, 311.13, 233.08, 246.94, 329.63, 277.18, 220.00)
            else -> doubleArrayOf(261.63, 329.63, 392.00, 329.63)
        }
        val noteSamples = totalSamples / freqs.size

        for (i in 0 until totalSamples) {
            val noteIndex = (i / noteSamples).coerceAtMost(freqs.lastIndex)
            val localPos = (i % noteSamples).toDouble() / noteSamples.toDouble()
            val t = i.toDouble() / sampleRate
            val f = freqs[noteIndex]
            val env = sin(PI * localPos).coerceAtLeast(0.0) * exp(-localPos * 1.1)
            val wave = 0.6 * sin(2.0 * PI * f * t) +
                0.28 * sin(2.0 * PI * (f * 0.5) * t) +
                0.12 * sin(2.0 * PI * (f * 1.5) * t)
            pcm[i] = (wave * env * 12000.0).toInt().coerceIn(-32767, 32767).toShort()
        }

        writePcmWav(file, pcm, sampleRate)
        return file
    }

    private fun writePcmWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            val buf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            pcm.forEach { buf.putShort(it) }
            out.write(buf.array())
        }
    }

    fun release() {
        stopRecording()
        stopVoice()
        stopBackgroundMusic()
        stopSfx()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }

    companion object {
        fun normalizeAudioMimeType(rawMime: String?, uriOrPath: String): String {
            val cleaned = rawMime?.trim()?.lowercase()?.substringBefore(';').orEmpty()
            val byRaw = when (cleaned) {
                "audio/mp3", "audio/mpeg", "audio/mpg", "audio/x-mpeg" -> "audio/mpeg"
                "audio/mp4", "audio/m4a", "audio/x-m4a", "audio/mp4a-latm", "audio/aac", "audio/x-aac" ->
                    if (cleaned.contains("aac")) "audio/aac" else "audio/mp4"
                "audio/wav", "audio/x-wav", "audio/wave" -> "audio/wav"
                "audio/ogg", "audio/opus", "application/ogg" -> "audio/ogg"
                "audio/flac", "audio/x-flac" -> "audio/flac"
                "audio/webm" -> "audio/webm"
                "audio/3gpp", "audio/3gpp2", "audio/amr" -> cleaned
                else -> if (cleaned.startsWith("audio/")) cleaned else ""
            }
            if (byRaw.isNotEmpty()) return byRaw

            val lower = uriOrPath.lowercase().substringBefore('?')
            return when {
                lower.endsWith(".mp3") || lower.endsWith(".mpeg") -> "audio/mpeg"
                lower.endsWith(".wav") -> "audio/wav"
                lower.endsWith(".ogg") || lower.endsWith(".opus") -> "audio/ogg"
                lower.endsWith(".flac") -> "audio/flac"
                lower.endsWith(".aac") -> "audio/aac"
                lower.endsWith(".webm") -> "audio/webm"
                lower.endsWith(".3gp") || lower.endsWith(".3gpp") -> "audio/3gpp"
                lower.endsWith(".amr") -> "audio/amr"
                else -> "audio/mp4"
            }
        }
    }
}
