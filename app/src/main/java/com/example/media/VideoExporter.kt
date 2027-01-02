package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.data.model.AspectRatioOption
import com.example.data.model.ExportQuality
import com.example.data.model.StudioProject
import com.example.data.model.VisualMode
import com.example.data.model.applyTimelineAnimations
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

private const val TAG = "VideoExporter"

/**
 * Real on-device MP4 video exporter using MediaCodec (H.264) + MediaMuxer
 * rendering the exact same SceneRenderer2D / SceneRenderer3D frames shown in preview.
 */
object VideoExporter {

    data class ExportConfig(
        val quality: ExportQuality = ExportQuality.HD_720P,
        val showWatermark: Boolean = true,
        val includeIntroOutro: Boolean = true,
        val creatorCredit: String = "",
        val channelName: String = "",
        val channelTagline: String = "সাবস্ক্রাইব করে পাশে থাকুন!",
        val brandingTemplateId: String = "classic_cinema",
        val showSubscribeCta: Boolean = true,
        val logoPath: String? = null,
        val logoScale: Float = 1.0f,
        val logoOpacity: Float = 0.88f,
        val episodeBadge: String = "",
        val watermarkCorner: String = "top_right",
        val showProgressBar: Boolean = false,
        val progressBarAtTop: Boolean = true,
        val bitrateMultiplier: Float = 1.0f,
        val fps: Int = 24,
        val outroQuoteText: String = ""
    )

    suspend fun exportProjectToMp4(
        context: Context,
        project: StudioProject,
        config: ExportConfig = ExportConfig(),
        onProgress: (Float, String) -> Unit
    ): Result<File> = withContext(Dispatchers.Default) {
        SceneRenderer2D.ensureFontLoaded(context)
        if (project.scenes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("এক্সপোর্ট করার জন্য অন্তত ১টি দৃশ্য প্রয়োজন।"))
        }

        val (rawW, rawH) = when (project.aspectRatio) {
            AspectRatioOption.PORTRAIT -> config.quality.shortSidePx to config.quality.longSidePx
            AspectRatioOption.LANDSCAPE -> config.quality.longSidePx to config.quality.shortSidePx
            AspectRatioOption.SQUARE -> config.quality.shortSidePx to config.quality.shortSidePx
        }
        // MediaCodec requires dimensions divisible by 16
        val width = (rawW / 16) * 16
        val height = (rawH / 16) * 16

        val exportsDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val outputFile = File(exportsDir, "studio_${System.currentTimeMillis()}.mp4")

        val introSec = if (config.includeIntroOutro) 2.0 else 0.0
        val outroSec = if (config.includeIntroOutro) 2.5 else 0.0
        val scenesTotalSec = project.scenes.sumOf { it.durationSec }.coerceAtLeast(1.0)
        val totalSec = introSec + scenesTotalSec + outroSec
        val totalFrames = (totalSec * config.fps).toInt().coerceAtLeast(1)

        // Preload any uploaded scene bitmaps safely
        val bitmaps = mutableMapOf<String, Bitmap>()
        val logoBitmap: Bitmap? = config.logoPath?.takeIf { File(it).exists() }?.let {
            runCatching { BitmapFactory.decodeFile(it) }.getOrNull()
        }
        val voicePeaksByScene = mutableMapOf<String, List<Float>>()
        project.scenes.forEach { scene ->
            val uriStr = scene.imageUri
            if (!uriStr.isNullOrBlank()) {
                runCatching {
                    val decoded = if (uriStr.startsWith("/") || uriStr.startsWith("file://")) {
                        val filePath = uriStr.removePrefix("file://")
                        BitmapFactory.decodeFile(filePath)
                    } else {
                        context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }
                    decoded?.let { bitmaps[scene.id] = it }
                }
            }
            val voicePath = scene.voiceAudioPath
            if (!voicePath.isNullOrBlank()) {
                val peaks = extractWavPeaks(voicePath, buckets = 80)
                if (peaks.isNotEmpty()) voicePeaksByScene[scene.id] = peaks
            }
        }

        // Pre-mix real project audio (dialogue + auto-ducked BGM + SFX) if any audio exists
        val hasAudio = AudioMixer.hasAnyAudio(project)
        val mixedPcm: ShortArray? = if (hasAudio) {
            onProgress(0.02f, "ডায়ালগ, মিউজিক ও SFX মিক্স হচ্ছে...")
            runCatching {
                AudioMixer.buildMixedPcm(context, project, totalSec, introOffsetSec = introSec)
            }.onFailure {
                Log.w(TAG, "Audio mix failed; falling back to video-only: ${it.message}")
            }.getOrNull()?.takeIf { it.isNotEmpty() }
        } else null

        var videoCodec: MediaCodec? = null
        var audioCodec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var prevBitmap: Bitmap? = null
        var currBitmap: Bitmap? = null

        try {
            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                val targetBitrate = (config.quality.bitrateBps * config.bitrateMultiplier.coerceIn(0.4f, 1.2f)).toInt()
                setInteger(MediaFormat.KEY_BIT_RATE, targetBitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, config.fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            }

            videoCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            videoCodec.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = videoCodec.createInputSurface()
            videoCodec.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoTrackIndex = -1
            var audioTrackIndex = -1

            if (mixedPcm != null) {
                runCatching {
                    audioCodec = AudioMixer.createAacEncoder()
                }.onFailure {
                    Log.w(TAG, "AAC encoder init failed; continuing video-only: ${it.message}")
                    audioCodec = null
                }
            }

            val bufferInfo = MediaCodec.BufferInfo()

            fun drainVideoEncoder(endOfStream: Boolean) {
                if (endOfStream) videoCodec.signalEndOfInputStream()
                while (true) {
                    val outputIndex = videoCodec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) throw RuntimeException("Output format changed twice")
                            videoTrackIndex = muxer.addTrack(videoCodec.outputFormat)
                            if (audioCodec != null) {
                                audioTrackIndex = muxer.addTrack(AudioMixer.createAacMuxerFormat())
                            }
                            muxer.start()
                            muxerStarted = true
                        }
                        outputIndex >= 0 -> {
                            val encodedData = videoCodec.getOutputBuffer(outputIndex)
                                ?: throw RuntimeException("Encoder output buffer was null")
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size != 0 && muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                            }
                            videoCodec.releaseOutputBuffer(outputIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            // Build cumulative timing lookup shifted by intro duration
            val sceneStarts = mutableListOf<Double>()
            var acc = introSec
            project.scenes.forEach { s ->
                sceneStarts.add(acc)
                acc += s.durationSec
            }
            val outroStartSec = introSec + scenesTotalSec

            // Reusable offscreen bitmaps for real cross-scene transitions
            prevBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            currBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val prevCanvas = Canvas(prevBitmap)
            val currCanvas = Canvas(currBitmap)
            val transitionPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            fun renderSceneFrame(
                targetCanvas: Canvas,
                sceneIdx: Int,
                timeSec: Float,
                sceneProgress: Float
            ) {
                val sc = applyTimelineAnimations(
                    scene = project.scenes[sceneIdx],
                    globalTimeSec = timeSec,
                    timeline = project.timeline
                )
                val peaks = voicePeaksByScene[sc.id]
                val voiceAmp = if (!peaks.isNullOrEmpty()) {
                    val idx = (sceneProgress * peaks.lastIndex).toInt().coerceIn(0, peaks.lastIndex)
                    peaks[idx]
                } else -1f

                if (project.visualMode == VisualMode.MODE_3D) {
                    SceneRenderer3D.drawScene(
                        canvas = targetCanvas,
                        width = width.toFloat(),
                        height = height.toFloat(),
                        scene = sc,
                        progress = sceneProgress,
                        timeSec = timeSec,
                        uploadedBitmap = bitmaps[sc.id],
                        showSubtitle = true,
                        subtitleSizeSp = project.subtitleSizeSp,
                        density = 2.6f,
                        voiceAmplitude = voiceAmp,
                        sceneIndex = sceneIdx,
                        totalScenes = project.scenes.size
                    )
                } else {
                    SceneRenderer2D.drawScene(
                        canvas = targetCanvas,
                        width = width.toFloat(),
                        height = height.toFloat(),
                        scene = sc,
                        progress = sceneProgress,
                        timeSec = timeSec,
                        uploadedBitmap = bitmaps[sc.id],
                        showSubtitle = true,
                        subtitleSizeSp = project.subtitleSizeSp,
                        density = 2.6f,
                        voiceAmplitude = voiceAmp,
                        sceneIndex = sceneIdx,
                        totalScenes = project.scenes.size
                    )
                }
            }

            val videoWeight = if (audioCodec != null && mixedPcm != null) 0.86f else 0.98f
            val crossDurationSec = 0.45

            for (frame in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val timeSec = frame.toDouble() / config.fps.toDouble()

                val canvas = inputSurface.lockCanvas(null)
                try {
                    when {
                        config.includeIntroOutro && timeSec < introSec -> {
                            val introT = (timeSec / introSec).toFloat().coerceIn(0f, 1f)
                            SceneRenderer2D.drawTitleIntroCard(
                                canvas = canvas,
                                width = width.toFloat(),
                                height = height.toFloat(),
                                title = project.title,
                                subtitle = "${project.scenes.size}টি দৃশ্য • ${project.visualMode.labelBn}",
                                progress = introT,
                                channelName = config.channelName,
                                templateId = config.brandingTemplateId,
                                episodeBadge = config.episodeBadge,
                                logoBitmap = logoBitmap
                            )
                        }
                        config.includeIntroOutro && timeSec >= outroStartSec -> {
                            val outroT = ((timeSec - outroStartSec) / outroSec).toFloat().coerceIn(0f, 1f)
                            SceneRenderer2D.drawOutroCreditsCard(
                                canvas = canvas,
                                width = width.toFloat(),
                                height = height.toFloat(),
                                projectTitle = project.title,
                                creatorCredit = config.creatorCredit,
                                progress = outroT,
                                channelName = config.channelName,
                                channelTagline = config.channelTagline,
                                templateId = config.brandingTemplateId,
                                showSubscribeCta = config.showSubscribeCta,
                                outroQuoteText = config.outroQuoteText
                            )
                        }
                        else -> {
                            // Find active scene
                            var activeIdx = project.scenes.lastIndex
                            for (i in project.scenes.indices) {
                                val start = sceneStarts[i]
                                val end = start + project.scenes[i].durationSec
                                if (timeSec < end) {
                                    activeIdx = i
                                    break
                                }
                            }
                            val activeScene = project.scenes[activeIdx]
                            val elapsedInScene = (timeSec - sceneStarts[activeIdx]).coerceAtLeast(0.0)
                            val sceneProgress = (elapsedInScene / activeScene.durationSec.coerceAtLeast(0.5))
                                .toFloat().coerceIn(0f, 1f)

                            SceneRenderer2D.drawWithCinemaPostProcess(
                                canvas = canvas,
                                width = width.toFloat(),
                                height = height.toFloat(),
                                filter = project.cinemaFilter,
                                letterbox = project.cinemaLetterbox
                            ) {
                                if (activeIdx > 0 && elapsedInScene < crossDurationSec) {
                                    val trT = (elapsedInScene / crossDurationSec).toFloat().coerceIn(0f, 1f)
                                    renderSceneFrame(prevCanvas, activeIdx - 1, (timeSec - introSec).toFloat().coerceAtLeast(0f), 1f)
                                    renderSceneFrame(currCanvas, activeIdx, (timeSec - introSec).toFloat().coerceAtLeast(0f), sceneProgress)
                                    SceneRenderer2D.drawCrossTransition(
                                        canvas = canvas,
                                        width = width.toFloat(),
                                        height = height.toFloat(),
                                        prevFrame = prevBitmap,
                                        currFrame = currBitmap,
                                        transition = activeScene.transition,
                                        t = trT,
                                        paint = transitionPaint
                                    )
                                } else {
                                    renderSceneFrame(canvas, activeIdx, (timeSec - introSec).toFloat().coerceAtLeast(0f), sceneProgress)
                                }
                            }
                            if (config.showWatermark || logoBitmap != null) {
                                SceneRenderer2D.drawWatermarkBadge(
                                    canvas = canvas,
                                    width = width.toFloat(),
                                    height = height.toFloat(),
                                    label = config.channelName.ifBlank { "AI অ্যানিমেশন স্টুডিও" },
                                    logoBitmap = logoBitmap,
                                    logoScale = config.logoScale,
                                    logoOpacity = config.logoOpacity,
                                    cornerId = config.watermarkCorner
                                )
                            }
                            if (config.showProgressBar) {
                                val overallP = (frame.toDouble() / totalFrames.coerceAtLeast(1).toDouble()).toFloat().coerceIn(0f, 1f)
                                SceneRenderer2D.drawVideoProgressBar(
                                    canvas = canvas,
                                    width = width.toFloat(),
                                    height = height.toFloat(),
                                    progress = overallP,
                                    atTop = config.progressBarAtTop
                                )
                            }
                        }
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainVideoEncoder(endOfStream = false)

                if (frame % 4 == 0 || frame == totalFrames - 1) {
                    val p = 0.04f + ((frame + 1).toFloat() / totalFrames.toFloat()) * videoWeight
                    onProgress(p, "ফ্রেম ${frame + 1} / $totalFrames রেন্ডার হচ্ছে...")
                }
            }

            drainVideoEncoder(endOfStream = true)

            // Mux AAC audio track synchronized to the full video timeline
            val ac = audioCodec
            if (ac != null && mixedPcm != null && muxerStarted && audioTrackIndex >= 0) {
                onProgress(0.91f, "অডিও ট্র্যাক (ডায়ালগ + মিউজিক + SFX) যুক্ত হচ্ছে...")
                AudioMixer.encodeAndWriteAac(
                    pcmSamples = mixedPcm,
                    codec = ac,
                    muxer = muxer,
                    audioTrackIndex = audioTrackIndex,
                    onProgress = { ap ->
                        onProgress(0.91f + ap * 0.08f, "অডিও এনকোড হচ্ছে ${(ap * 100).toInt()}%...")
                    }
                )
            }

            onProgress(1f, if (audioTrackIndex >= 0) "অডিওসহ MP4 ভিডিও প্রস্তুত!" else "MP4 ভিডিও প্রস্তুত!")
            Result.success(outputFile)
        } catch (e: CancellationException) {
            if (outputFile.exists()) outputFile.delete()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Export failed", e)
            if (outputFile.exists()) outputFile.delete()
            Result.failure(e)
        } finally {
            bitmaps.values.forEach { runCatching { it.recycle() } }
            runCatching { prevBitmap?.recycle() }
            runCatching { currBitmap?.recycle() }
            runCatching { videoCodec?.stop() }
            runCatching { videoCodec?.release() }
            runCatching { audioCodec?.stop() }
            runCatching { audioCodec?.release() }
            runCatching {
                if (muxerStarted) muxer?.stop()
                muxer?.release()
            }
        }
    }

    suspend fun saveVideoToGallery(context: Context, sourceFile: File, title: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val safeName = title.replace(Regex("[^a-zA-Z0-9\u0980-\u09FF_-]"), "_").take(40)
                val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/AnimeStudio")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("গ্যালারিতে সেভ করা যায়নি"))

                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                Result.success(uri)
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving to gallery", e)
                Result.failure(e)
            }
        }

    private fun extractWavPeaks(pathOrUri: String, buckets: Int = 80): List<Float> {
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
                    val sample = abs(bb.getShort(i * 2).toInt()).toFloat()
                    if (sample > peak) peak = sample
                    i += step
                }
                rawPeaks[b] = peak
                if (peak > maxPeak) maxPeak = peak
            }
            rawPeaks.map { (it / maxPeak).coerceIn(0.14f, 1f) }
        }.getOrDefault(emptyList())
    }

    /**
     * Generates a valid UTF-8 timestamped Bengali SRT subtitle file from project scenes.
     */
    suspend fun exportSrtSubtitles(context: Context, project: StudioProject): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                if (project.scenes.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("সাবটাইটেলের জন্য কোনো দৃশ্য নেই।"))
                }
                fun fmt(sec: Double): String {
                    val totalMs = (sec * 1000.0).toLong().coerceAtLeast(0L)
                    val h = totalMs / 3_600_000
                    val m = (totalMs % 3_600_000) / 60_000
                    val s = (totalMs % 60_000) / 1000
                    val ms = totalMs % 1000
                    return "%02d:%02d:%02d,%03d".format(h, m, s, ms)
                }
                val sb = StringBuilder()
                var cursor = 0.0
                var idx = 1
                project.scenes.forEach { scene ->
                    val dur = scene.durationSec.coerceAtLeast(1.0)
                    val line = buildString {
                        if (scene.dialogue.isNotBlank()) {
                            if (scene.speakerName.isNotBlank()) append("${scene.speakerName}: ")
                            append(scene.dialogue.trim())
                        } else {
                            append(scene.narration.trim())
                        }
                    }.trim()
                    if (line.isNotBlank()) {
                        sb.append(idx).append("\n")
                        sb.append(fmt(cursor)).append(" --> ").append(fmt(cursor + dur)).append("\n")
                        sb.append(line).append("\n\n")
                        idx++
                    }
                    cursor += dur
                }
                val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
                val file = File(dir, "subtitles_${System.currentTimeMillis()}.srt")
                file.writeText(sb.toString(), Charsets.UTF_8)
                Result.success(file)
            } catch (e: Exception) {
                Log.e(TAG, "SRT export failed", e)
                Result.failure(e)
            }
        }

    /**
     * Renders a crisp multi-panel Storyboard Contact-Sheet PNG with viewfinder codes,
     * camera angles, panel titles, and Bengali dialogue lines ready for sharing.
     */
    suspend fun exportStoryboardContactSheet(context: Context, project: StudioProject): Result<File> =
        withContext(Dispatchers.Default) {
            try {
                if (project.scenes.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("কন্টাক্ট-শিটের জন্য কোনো দৃশ্য নেই।"))
                }
                val cols = 2
                val rows = (project.scenes.size + cols - 1) / cols
                val pad = 36
                val headerH = 128
                val cardW = 540
                val thumbH = 304
                val cardMetaH = 110
                val cardH = thumbH + cardMetaH
                val totalW = pad + cols * (cardW + pad)
                val totalH = headerH + rows * (cardH + pad) + pad

                val bitmap = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.parseColor("#0B0D14"))

                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                SceneRenderer2D.ensureFontLoaded(context)
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 36f
                    typeface = SceneRenderer2D.studioTypeface(true)
                }
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#22D3EE")
                    textSize = 22f
                    typeface = SceneRenderer2D.studioTypeface(false)
                }
                val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F59E0B")
                    textSize = 20f
                    typeface = SceneRenderer2D.studioTypeface(true)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#CBD5E1")
                    textSize = 18f
                }

                canvas.drawText(project.title.take(42), pad.toFloat(), 62f, titlePaint)
                val totalSec = project.scenes.sumOf { it.durationSec }
                canvas.drawText(
                    "স্টোরিবোর্ড কন্টাক্ট-শিট • ${project.scenes.size}টি প্যানেল • ${"%.1f".format(totalSec)} সেকেন্ড • ${project.visualMode.labelBn}",
                    pad.toFloat(), 98f, subPaint
                )

                project.scenes.forEachIndexed { idx, scene ->
                    val r = idx / cols
                    val c = idx % cols
                    val left = (pad + c * (cardW + pad)).toFloat()
                    val top = (headerH + r * (cardH + pad)).toFloat()

                    paint.color = Color.parseColor("#131620")
                    canvas.drawRoundRect(RectF(left, top, left + cardW, top + cardH), 18f, 18f, paint)

                    // Render panel thumbnail
                    canvas.save()
                    canvas.clipRect(left + 10f, top + 10f, left + cardW - 10f, top + 10f + thumbH)
                    canvas.translate(left + 10f, top + 10f)
                    if (project.visualMode == VisualMode.MODE_3D) {
                        SceneRenderer3D.drawScene(canvas, (cardW - 20).toFloat(), thumbH.toFloat(), scene, 0.35f, idx * 1.1f, showSubtitle = false)
                    } else {
                        SceneRenderer2D.drawScene(canvas, (cardW - 20).toFloat(), thumbH.toFloat(), scene, 0.35f, idx * 1.1f, showSubtitle = false)
                    }
                    SceneRenderer2D.drawStoryboardHudOverlay(canvas, (cardW - 20).toFloat(), thumbH.toFloat(), scene, showRuleOfThirds = true)
                    canvas.restore()

                    canvas.drawText(
                        "প্যা. ${scene.order} • ${scene.cameraAngle.shortCode} • ${scene.cameraAngle.labelBn} • ${"%.1f".format(scene.durationSec)}s",
                        left + 14f, top + thumbH + 40f, metaPaint
                    )
                    val titleLine = scene.title.take(36)
                    canvas.drawText(titleLine, left + 14f, top + thumbH + 68f, subPaint)
                    val dlgLine = scene.dialogue.ifBlank { scene.narration }.replace("\n", " ").take(44)
                    canvas.drawText(dlgLine, left + 14f, top + thumbH + 96f, bodyPaint)
                }

                val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
                val file = File(dir, "storyboard_sheet_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                bitmap.recycle()
                Result.success(file)
            } catch (e: Exception) {
                Log.e(TAG, "Contact sheet export failed", e)
                Result.failure(e)
            }
        }

    /**
     * Renders a dramatic thumbnail poster PNG for YouTube Shorts / Reels / Facebook covers
     * using the project's hero scene, Bengali title overlay, and studio branding.
     */
    suspend fun exportThumbnailPoster(context: Context, project: StudioProject): Result<File> =
        withContext(Dispatchers.Default) {
            val heroScene = project.scenes.firstOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("পোস্টারের জন্য অন্তত ১টি দৃশ্য প্রয়োজন।"))
            try {
                val (w, h) = when (project.aspectRatio) {
                    AspectRatioOption.PORTRAIT -> 720 to 1280
                    AspectRatioOption.LANDSCAPE -> 1280 to 720
                    AspectRatioOption.SQUARE -> 1080 to 1080
                }
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)

                val uploaded = heroScene.imageUri?.takeIf { it.isNotBlank() }?.let { uriStr ->
                    runCatching {
                        context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }

                if (project.visualMode == VisualMode.MODE_3D) {
                    SceneRenderer3D.drawScene(
                        canvas, w.toFloat(), h.toFloat(), heroScene, 0.45f, 1.4f,
                        uploadedBitmap = uploaded, showSubtitle = false
                    )
                } else {
                    SceneRenderer2D.drawScene(
                        canvas, w.toFloat(), h.toFloat(), heroScene, 0.45f, 1.4f,
                        uploadedBitmap = uploaded, showSubtitle = false
                    )
                }
                uploaded?.recycle()

                // Dramatic bottom poster gradient & accent frame
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                p.shader = android.graphics.LinearGradient(
                    0f, h * 0.48f, 0f, h.toFloat(),
                    intArrayOf(Color.TRANSPARENT, Color.argb(215, 6, 8, 16), Color.argb(248, 6, 8, 16)),
                    floatArrayOf(0f, 0.52f, 1f),
                    android.graphics.Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, h * 0.48f, w.toFloat(), h.toFloat(), p)
                p.shader = null

                // Top studio badge
                val badgeText = "বাংলা AI অ্যানিমেশন ড্রামা • ${project.scenes.size}টি দৃশ্য"
                SceneRenderer2D.ensureFontLoaded(context)
                p.textSize = (w * 0.028f).coerceIn(22f, 30f)
                p.typeface = SceneRenderer2D.studioTypeface(true)
                val bw = p.measureText(badgeText) + 44f
                val bh = 50f
                val bLeft = 36f
                val bTop = 36f
                p.color = Color.argb(210, 11, 13, 20)
                canvas.drawRoundRect(RectF(bLeft, bTop, bLeft + bw, bTop + bh), 25f, 25f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.5f
                p.color = Color.parseColor("#22D3EE")
                canvas.drawRoundRect(RectF(bLeft, bTop, bLeft + bw, bTop + bh), 25f, 25f, p)
                p.style = Paint.Style.FILL
                p.color = Color.parseColor("#22D3EE")
                canvas.drawText(badgeText, bLeft + 22f, bTop + 34f, p)

                // Big Bengali poster title at bottom
                val titlePaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = (w * 0.072f).coerceIn(46f, 82f)
                    typeface = SceneRenderer2D.studioTypeface(true)
                    setShadowLayer(12f, 0f, 4f, Color.BLACK)
                }
                val maxTitleW = (w - 84).coerceAtLeast(200)
                val titleLayout = android.text.StaticLayout.Builder
                    .obtain(project.title, 0, project.title.length, titlePaint, maxTitleW)
                    .setMaxLines(2)
                    .build()

                val subLine = project.summary.ifBlank { heroScene.dialogue.ifBlank { heroScene.narration } }.take(90)
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F59E0B")
                    textSize = (w * 0.032f).coerceIn(24f, 34f)
                    typeface = SceneRenderer2D.studioTypeface(true)
                }
                val bottomPad = 48f
                val titleTop = h - bottomPad - 52f - titleLayout.height
                canvas.save()
                canvas.translate(42f, titleTop)
                titleLayout.draw(canvas)
                canvas.restore()

                // Accent bar above title
                p.color = Color.parseColor("#F59E0B")
                canvas.drawRoundRect(RectF(42f, titleTop - 18f, 152f, titleTop - 10f), 4f, 4f, p)
                if (subLine.isNotBlank()) {
                    canvas.drawText(subLine.take(48), 42f, h - bottomPad - 8f, subPaint)
                }

                val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
                val file = File(dir, "poster_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                bitmap.recycle()
                Result.success(file)
            } catch (e: Exception) {
                Log.e(TAG, "Poster export failed", e)
                Result.failure(e)
            }
        }

    data class ThumbnailConfig(
        val title: String,
        val subtitle: String = "",
        val badgeText: String = "নতুন পর্ব",
        val accentHex: String = "#F59E0B",
        val strokeOutline: Boolean = true,
        val sceneIndex: Int = 0
    )

    /**
     * Pro Bangla Thumbnail Maker: exports high-contrast YouTube/Facebook thumbnail PNG
     * with bold outlined Bengali title, top callout badge, and chosen hero scene.
     */
    suspend fun exportProThumbnail(
        context: Context,
        project: StudioProject,
        config: ThumbnailConfig
    ): Result<File> = withContext(Dispatchers.Default) {
        if (project.scenes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("থাম্বনেইলের জন্য অন্তত ১টি দৃশ্য প্রয়োজন।"))
        }
        val heroScene = project.scenes[config.sceneIndex.coerceIn(0, project.scenes.lastIndex)]
        try {
            val (w, h) = when (project.aspectRatio) {
                AspectRatioOption.PORTRAIT -> 720 to 1280
                AspectRatioOption.LANDSCAPE -> 1280 to 720
                AspectRatioOption.SQUARE -> 1080 to 1080
            }
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            SceneRenderer2D.ensureFontLoaded(context)

            val uploaded = heroScene.imageUri?.takeIf { it.isNotBlank() }?.let { uriStr ->
                runCatching {
                    val uri = Uri.parse(uriStr)
                    if (uri.scheme == "content" || uri.scheme == "file") {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    } else {
                        BitmapFactory.decodeFile(uriStr)
                    }
                }.getOrNull()
            }
            if (project.visualMode == VisualMode.MODE_3D) {
                SceneRenderer3D.drawScene(
                    canvas, w.toFloat(), h.toFloat(), heroScene, 0.45f, 1.4f,
                    uploadedBitmap = uploaded, showSubtitle = false
                )
            } else {
                SceneRenderer2D.drawScene(
                    canvas, w.toFloat(), h.toFloat(), heroScene, 0.45f, 1.4f,
                    uploadedBitmap = uploaded, showSubtitle = false
                )
            }
            uploaded?.recycle()

            val accent = runCatching { Color.parseColor(config.accentHex) }.getOrDefault(Color.parseColor("#F59E0B"))
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            // Dramatic high-contrast vignette + colored bottom gradient for viral readability
            p.shader = android.graphics.LinearGradient(
                0f, h * 0.42f, 0f, h.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.argb(205, 8, 10, 18), Color.argb(248, 8, 10, 18)),
                floatArrayOf(0f, 0.50f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, h * 0.42f, w.toFloat(), h.toFloat(), p)
            p.shader = null

            // Outer glowing border
            p.style = Paint.Style.STROKE
            p.strokeWidth = (minOf(w, h) * 0.014f).coerceAtLeast(8f)
            p.color = accent
            canvas.drawRect(p.strokeWidth / 2f, p.strokeWidth / 2f, w - p.strokeWidth / 2f, h - p.strokeWidth / 2f, p)
            p.style = Paint.Style.FILL

            // Top pill callout badge
            if (config.badgeText.isNotBlank()) {
                val badge = config.badgeText.take(22)
                p.textSize = (minOf(w, h) * 0.042f).coerceIn(26f, 44f)
                p.typeface = SceneRenderer2D.studioTypeface(true)
                val bw = p.measureText(badge) + 52f
                val bh = p.textSize * 1.75f
                val bL = 38f
                val bT = 38f
                p.color = accent
                canvas.drawRoundRect(RectF(bL, bT, bL + bw, bT + bh), bh * 0.45f, bh * 0.45f, p)
                p.color = Color.parseColor("#0B0D14")
                canvas.drawText(badge, bL + 26f, bT + bh * 0.70f, p)
            }

            // Bold outlined Bengali headline
            val cleanTitle = config.title.ifBlank { project.title }.take(56)
            val titleSize = (minOf(w, h) * 0.105f).coerceIn(54f, 104f)
            val maxW = (w - 84).coerceAtLeast(220)
            val fillPaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = titleSize
                typeface = SceneRenderer2D.studioTypeface(true)
                setShadowLayer(16f, 0f, 6f, Color.BLACK)
            }
            val titleLayout = android.text.StaticLayout.Builder
                .obtain(cleanTitle, 0, cleanTitle.length, fillPaint, maxW)
                .setMaxLines(2)
                .build()
            val bottomPad = 56f
            val subH = if (config.subtitle.isNotBlank()) 56f else 0f
            val titleTop = h - bottomPad - subH - titleLayout.height

            if (config.strokeOutline) {
                val strokePaint = android.text.TextPaint(fillPaint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (titleSize * 0.18f).coerceAtLeast(8f)
                    strokeJoin = Paint.Join.ROUND
                    color = Color.BLACK
                }
                val strokeLayout = android.text.StaticLayout.Builder
                    .obtain(cleanTitle, 0, cleanTitle.length, strokePaint, maxW)
                    .setMaxLines(2)
                    .build()
                canvas.save()
                canvas.translate(42f, titleTop)
                strokeLayout.draw(canvas)
                canvas.restore()
            }
            canvas.save()
            canvas.translate(42f, titleTop)
            titleLayout.draw(canvas)
            canvas.restore()

            p.color = accent
            canvas.drawRoundRect(RectF(42f, titleTop - 22f, 196f, titleTop - 10f), 6f, 6f, p)

            if (config.subtitle.isNotBlank()) {
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    textSize = (minOf(w, h) * 0.044f).coerceIn(28f, 44f)
                    typeface = SceneRenderer2D.studioTypeface(true)
                    setShadowLayer(8f, 0f, 3f, Color.BLACK)
                }
                canvas.drawText(config.subtitle.take(42), 42f, h - bottomPad - 4f, subPaint)
            }

            val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
            val file = File(dir, "thumb_pro_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 96, out) }
            bitmap.recycle()
            Result.success(file)
        } catch (e: Exception) {
            Log.e(TAG, "Pro thumbnail export failed", e)
            Result.failure(e)
        }
    }

    /**
     * Generates a clean, printable Bengali production script (.txt) for voice actors and editors.
     */
    suspend fun exportBengaliScriptTxt(context: Context, project: StudioProject): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val totalDur = project.scenes.sumOf { it.durationSec }
                val castNames = project.scenes.flatMap { it.characters }.map { it.name.trim() }.filter { it.isNotEmpty() }.distinct()
                val text = buildString {
                    appendLine("============================================")
                    appendLine("  ${project.title}")
                    appendLine("  AI অ্যানিমেশন ও ড্রামা স্টুডিও — স্ক্রিপ্ট শিট")
                    appendLine("============================================")
                    appendLine("ফরম্যাট: ${project.visualMode.labelBn} | অনুপাত: ${project.aspectRatio.labelBn}")
                    appendLine("মোট দৃশ্য: ${project.scenes.size} টি | মোট দৈর্ঘ্য: ${"%.1f".format(totalDur)} সেকেন্ড")
                    appendLine("সিনেমা ফিল্টার: ${project.cinemaFilter.labelBn}${if (project.cinemaLetterbox) " (লেটারবক্স ২.৩৯:১)" else ""}")
                    appendLine("ব্যাকগ্রাউন্ড মিউজিক: ${project.bgMusicPreset.labelBn}")
                    if (castNames.isNotEmpty()) {
                        appendLine("চরিত্র তালিকা: ${castNames.joinToString(", ")}")
                    }
                    if (project.summary.isNotBlank()) {
                        appendLine("\nসারসংক্ষেপ:\n${project.summary}")
                    }
                    appendLine("\n--------------------------------------------")
                    var runningSec = 0.0
                    project.scenes.forEach { sc ->
                        val startStr = "${"%.1f".format(runningSec)}s"
                        runningSec += sc.durationSec
                        val endStr = "${"%.1f".format(runningSec)}s"
                        appendLine("\n[দৃশ্য ${sc.order}] ${sc.title}  ($startStr – $endStr | ${"%.1f".format(sc.durationSec)}s)")
                        appendLine("  পরিবেশ: ${sc.backgroundTheme.labelBn} | ক্যামেরা: ${sc.cameraAngle.labelBn} (${sc.cameraAngle.shortCode}) • ${sc.cameraMove.labelBn}")
                        appendLine("  আবেগ: ${sc.emotion.labelBn} | আবহাওয়া: ${sc.weatherEffect.labelBn} | SFX: ${sc.sfxPreset.labelBn} | ট্রানজিশন: ${sc.transition.labelBn}")
                        if (sc.shotNotes.isNotBlank()) appendLine("  ফ্রেমিং নোট: ${sc.shotNotes}")
                        if (sc.narration.isNotBlank()) appendLine("  বর্ণনা: ${sc.narration}")
                        if (sc.dialogue.isNotBlank()) {
                            val speaker = sc.speakerName.ifBlank { sc.characters.firstOrNull()?.name ?: "চরিত্র" }
                            appendLine("  সংলাপ ($speaker): \"${sc.dialogue}\"")
                        }
                    }
                    appendLine("\n============================================")
                    appendLine("  সমাপ্ত")
                }
                val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
                val file = File(dir, "script_${System.currentTimeMillis()}.txt")
                file.writeText(text, Charsets.UTF_8)
                Result.success(file)
            } catch (e: Exception) {
                Log.e(TAG, "Script TXT export failed", e)
                Result.failure(e)
            }
        }

    /**
     * Exports a complete, shareable JSON backup of the project including scenes, timeline,
     * cinema color grade, and letterbox settings.
     */
    suspend fun exportProjectJsonBackup(context: Context, project: StudioProject): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val root = org.json.JSONObject().apply {
                    put("schemaVersion", 1)
                    put("title", project.title)
                    put("mode", project.mode.name)
                    put("visualMode", project.visualMode.name)
                    put("style", project.style)
                    put("language", project.language)
                    put("aspectRatio", project.aspectRatio.id)
                    put("totalDurationSec", project.totalDurationSec)
                    put("prompt", project.prompt)
                    put("bgMusicPreset", project.bgMusicPreset.id)
                    put("bgMusicVolume", project.bgMusicVolume.toDouble())
                    put("voiceVolume", project.voiceVolume.toDouble())
                    put("subtitleSizeSp", project.subtitleSizeSp.toDouble())
                    put("cinemaFilter", project.cinemaFilter.id)
                    put("cinemaLetterbox", project.cinemaLetterbox)
                    put("summary", project.summary)
                    put("scenesJson", com.example.data.model.StudioJsonCodec.scenesToJson(project.scenes))
                    if (project.timeline != null) {
                        put("timelineJson", com.example.data.model.StudioJsonCodec.timelineToJson(project.timeline))
                    }
                }
                val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
                val file = File(dir, "backup_${System.currentTimeMillis()}.json")
                file.writeText(root.toString(2), Charsets.UTF_8)
                Result.success(file)
            } catch (e: Exception) {
                Log.e(TAG, "JSON backup export failed", e)
                Result.failure(e)
            }
        }

    /**
     * Parses a project JSON backup string into a fresh StudioProject with new IDs so importing
     * never overwrites existing studio projects.
     */
    fun parseProjectJsonBackup(jsonText: String): Result<StudioProject> = runCatching {
        val obj = org.json.JSONObject(jsonText)
        val rawScenesJson = obj.optString("scenesJson", "")
        val parsedScenes = com.example.data.model.StudioJsonCodec.scenesFromJson(rawScenesJson)
            .mapIndexed { idx, sc ->
                sc.copy(
                    id = java.util.UUID.randomUUID().toString(),
                    order = idx + 1,
                    voiceAudioPath = null, // local audio file paths are device-specific
                    characters = sc.characters.map { ch -> ch.copy(id = java.util.UUID.randomUUID().toString()) }
                )
            }
        require(parsedScenes.isNotEmpty()) { "ব্যাকআপ ফাইলে কোনো বৈধ দৃশ্য পাওয়া যায়নি।" }
        val mode = runCatching { com.example.data.model.CreationMode.valueOf(obj.optString("mode", "PROMPT")) }
            .getOrDefault(com.example.data.model.CreationMode.PROMPT)
        val visualMode = runCatching { com.example.data.model.VisualMode.valueOf(obj.optString("visualMode", "MODE_2D")) }
            .getOrDefault(com.example.data.model.VisualMode.MODE_2D)
        val now = System.currentTimeMillis()
        StudioProject(
            id = java.util.UUID.randomUUID().toString(),
            title = obj.optString("title", "ইমপোর্ট করা প্রজেক্ট").ifBlank { "ইমপোর্ট করা প্রজেক্ট" }.take(60),
            mode = mode,
            visualMode = visualMode,
            style = obj.optString("style", "কার্টুন"),
            language = obj.optString("language", "বাংলা"),
            aspectRatio = AspectRatioOption.fromId(obj.optString("aspectRatio", "16:9")),
            totalDurationSec = obj.optInt("totalDurationSec", parsedScenes.sumOf { it.durationSec }.toInt().coerceAtLeast(10)),
            prompt = obj.optString("prompt", ""),
            bgMusicPreset = com.example.data.model.BgMusicPreset.fromId(obj.optString("bgMusicPreset", "calm")),
            bgMusicVolume = obj.optDouble("bgMusicVolume", 0.25).toFloat().coerceIn(0f, 1f),
            voiceVolume = obj.optDouble("voiceVolume", 1.0).toFloat().coerceIn(0f, 1f),
            subtitleSizeSp = obj.optDouble("subtitleSizeSp", 18.0).toFloat().coerceIn(12f, 32f),
            cinemaFilter = com.example.data.model.CinemaFilter.fromId(obj.optString("cinemaFilter", "normal")),
            cinemaLetterbox = obj.optBoolean("cinemaLetterbox", false),
            summary = obj.optString("summary", ""),
            scenes = parsedScenes,
            timeline = null,
            createdAt = now,
            updatedAt = now
        )
    }
}
