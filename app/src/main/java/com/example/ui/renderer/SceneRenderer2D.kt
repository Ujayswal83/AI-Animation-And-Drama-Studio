package com.example.ui.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.graphics.RadialGradient
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AccessoryStyle
import com.example.data.model.BackgroundTheme
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterShape
import com.example.data.model.CinemaFilter
import com.example.data.model.ClothingStyle
import com.example.data.model.CustomCostumeConfig
import com.example.data.model.EmotionType
import com.example.data.model.HairStyle
import com.example.data.model.PropType
import com.example.data.model.RigJoint
import com.example.data.model.SceneCharacter
import com.example.data.model.SceneSpec
import com.example.data.model.SubtitleStyle
import com.example.data.model.TransitionType
import com.example.data.model.WeatherEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Canvas 2D renderer shared identically between live Compose Preview and
 * MediaCodec MP4 Video Export. AI never generates executable drawing code;
 * this engine safely renders validated SceneSpec JSON only.
 */
object SceneRenderer2D {

    @Volatile
    private var cachedBoldTypeface: Typeface? = null

    @Volatile
    private var cachedRegularTypeface: Typeface? = null

    fun ensureFontLoaded(context: Context) {
        if (cachedBoldTypeface != null) return
        val base = runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        cachedRegularTypeface = base ?: Typeface.DEFAULT
        cachedBoldTypeface = runCatching {
            if (base != null) Typeface.create(base, Typeface.BOLD) else Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }.getOrElse { Typeface.DEFAULT_BOLD }
    }

    fun studioTypeface(bold: Boolean = true): Typeface =
        if (bold) {
            cachedBoldTypeface ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        } else {
            cachedRegularTypeface ?: Typeface.DEFAULT
        }

    private fun parseHex(hex: String, fallback: Int): Int =
        try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }

    fun drawScene(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: SceneSpec,
        progress: Float, // 0f..1f inside current scene
        timeSec: Float,
        uploadedBitmap: Bitmap? = null,
        showSubtitle: Boolean = true,
        subtitleSizeSp: Float = 18f,
        density: Float = 2.5f,
        voiceAmplitude: Float = -1f
    ) {
        if (width <= 1f || height <= 1f) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val clampedProgress = progress.coerceIn(0f, 1f)

        // Camera transformation (CameraAngle framing + CameraMove motion)
        val angle = scene.cameraAngle
        val angleScale = angle.baseScale.coerceIn(0.88f, 1.6f)
        val extraTiltScale = if (angle.tiltDeg != 0f) 1.12f else 1.0f
        val moveScale = when (scene.cameraMove) {
            CameraMove.ZOOM_IN -> 1.0f + 0.14f * clampedProgress
            CameraMove.ZOOM_OUT -> 1.14f - 0.14f * clampedProgress
            CameraMove.PAN_LEFT, CameraMove.PAN_RIGHT, CameraMove.TILT_UP -> 1.10f
            CameraMove.STATIC -> 1.0f
        }
        // Auto camera focus on active speaker in multi-character dialogue scenes
        val activeSpeakerName = scene.speakerName.trim()
        val speakerChar = if (activeSpeakerName.isNotBlank() && scene.characters.size >= 2) {
            scene.characters.firstOrNull { it.name.trim().equals(activeSpeakerName, ignoreCase = true) }
        } else null
        val focusEase = if (speakerChar != null) {
            val ramp = (clampedProgress / 0.25f).coerceIn(0f, 1f)
            sin(ramp * (PI / 2.0)).toFloat()
        } else 0f
        val liveVoiceBoost = if (voiceAmplitude > 0.08f) (voiceAmplitude * 0.035f).coerceAtMost(0.035f) else 0f
        val speakerZoom = if (speakerChar != null) 1.0f + 0.09f * focusEase + liveVoiceBoost else 1.0f

        val camScale = (angleScale * extraTiltScale * moveScale * speakerZoom).coerceAtLeast(1.0f)
        val angleTx = width * angle.offsetXFraction
        val angleTy = height * angle.offsetYFraction
        val maxPanX = width * ((camScale - 1f) * 0.42f).coerceAtLeast(0f)
        val speakerPanX = if (speakerChar != null) {
            ((0.5f - speakerChar.x) * width * 0.52f * focusEase).coerceIn(-maxPanX, maxPanX)
        } else 0f
        val camTx = angleTx + speakerPanX + when (scene.cameraMove) {
            CameraMove.PAN_LEFT -> width * (0.04f - 0.08f * clampedProgress)
            CameraMove.PAN_RIGHT -> width * (-0.04f + 0.08f * clampedProgress)
            else -> 0f
        }
        val camTy = angleTy + when (scene.cameraMove) {
            CameraMove.TILT_UP -> height * (0.03f - 0.06f * clampedProgress)
            else -> 0f
        }

        // Transition transform (entry)
        val entryT = (clampedProgress / 0.14f).coerceIn(0f, 1f)
        val entryAlpha = when (scene.transition) {
            TransitionType.FADE -> entryT
            else -> 1f
        }
        val slideOffset = if (scene.transition == TransitionType.SLIDE_LEFT) (1f - entryT) * width * 0.25f else 0f
        val zoomEntry = if (scene.transition == TransitionType.ZOOM) 0.92f + 0.08f * entryT else 1f

        canvas.save()
        canvas.clipRect(0f, 0f, width, height)

        if (scene.transition == TransitionType.WIPE && entryT < 1f) {
            canvas.clipRect(0f, 0f, width * entryT, height)
        }

        // Clear background
        canvas.drawColor(Color.parseColor("#0B0D14"))

        // Apply camera + transition
        canvas.save()
        canvas.translate(width / 2f + camTx + slideOffset, height / 2f + camTy)
        if (angle.tiltDeg != 0f) {
            canvas.rotate(angle.tiltDeg)
        }
        canvas.scale(camScale * zoomEntry, camScale * zoomEntry)
        canvas.translate(-width / 2f, -height / 2f)

        // 1. Background (uploaded photo or procedural theme)
        if (uploadedBitmap != null && !uploadedBitmap.isRecycled) {
            drawCoverBitmap(canvas, uploadedBitmap, width, height, paint)
            // Subtle dark vignette for foreground readability
            paint.shader = LinearGradient(
                0f, 0f, 0f, height,
                intArrayOf(0x44000000, 0x11000000, 0xAA000000.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height, paint)
            paint.shader = null
        } else {
            drawThemedBackground(canvas, width, height, scene.backgroundTheme, scene.accentColorHex, timeSec, paint)
        }

        // 2. Ambient particles driven by emotion
        drawAmbientParticles(canvas, width, height, scene.emotion, timeSec, paint)

        // 2.5 Scene Props (umbrella, lantern, lamp post, chair, tea cup, book, tree, microphone)
        if (scene.prop != PropType.NONE) {
            drawSceneProp2D(canvas, width, height, scene.prop, timeSec, paint)
        }

        // 3. Cartoon Characters with speaker spotlight ring & audio-synced lip-sync
        val activeSpeaker = scene.speakerName.trim()
        scene.characters.forEachIndexed { idx, character ->
            val isSpeaker = activeSpeaker.isBlank() ||
                character.name.trim().equals(activeSpeaker, ignoreCase = true) ||
                scene.characters.size == 1
            if (isSpeaker && activeSpeaker.isNotBlank() && scene.characters.size >= 2) {
                val safeScale = if (character.scale.isFinite()) character.scale.coerceIn(0.2f, 2.5f) else 1.0f
                val pulse = 0.72f + 0.28f * sin(timeSec * 5.2f)
                val ringCx = character.x * width
                val ringCy = character.y * height + height * 0.145f * safeScale
                val ringRx = (width * 0.085f * safeScale * (0.95f + 0.08f * pulse)).coerceAtLeast(1f)
                val ringRy = (ringRx * 0.26f).coerceAtLeast(1f)
                paint.style = Paint.Style.FILL
                paint.shader = RadialGradient(
                    ringCx, ringCy, ringRx,
                    intArrayOf(
                        Color.argb((72 * pulse).toInt(), 34, 211, 238),
                        Color.argb(0, 34, 211, 238)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawOval(ringCx - ringRx, ringCy - ringRy, ringCx + ringRx, ringCy + ringRy, paint)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.argb((175 * pulse).toInt(), 34, 211, 238)
                canvas.drawOval(ringCx - ringRx * 0.78f, ringCy - ringRy * 0.78f, ringCx + ringRx * 0.78f, ringCy + ringRy * 0.78f, paint)
                paint.style = Paint.Style.FILL
            }
            val charAmp = if (isSpeaker) voiceAmplitude else -1f
            drawCharacter2D(
                canvas = canvas,
                w = width,
                h = height,
                c = character,
                index = idx,
                timeSec = timeSec,
                paint = paint,
                voiceAmplitude = charAmp
            )
        }

        // 3.5 Weather particles & cinematic mood lighting vignette
        drawWeatherAndLighting(
            canvas = canvas,
            w = width,
            h = height,
            weather = scene.weatherEffect,
            emotion = scene.emotion,
            timeSec = timeSec,
            paint = paint
        )

        canvas.restore()

        // 4. Fade overlay
        if (entryAlpha < 1f) {
            paint.color = Color.argb(((1f - entryAlpha) * 255).toInt(), 11, 13, 20)
            canvas.drawRect(0f, 0f, width, height, paint)
        }

        // 5. Scene title badge (top-left, subtle cinema HUD)
        drawSceneBadge(canvas, width, scene.order, scene.title, scene.emotion, paint)

        // 6. Animated Bengali Subtitles
        if (showSubtitle && scene.showSubtitle) {
            val subtitleText = buildString {
                if (scene.dialogue.isNotBlank()) {
                    if (scene.speakerName.isNotBlank()) append("${scene.speakerName}: ")
                    append(scene.dialogue)
                } else {
                    append(scene.narration)
                }
            }.trim()
            if (subtitleText.isNotEmpty()) {
                drawSubtitleBox(
                    canvas = canvas,
                    w = width,
                    h = height,
                    text = subtitleText,
                    subtitleSizeSp = subtitleSizeSp,
                    density = density,
                    paint = paint,
                    style = scene.subtitleStyle,
                    progress = clampedProgress,
                    speakerName = scene.speakerName
                )
            }
        }

        canvas.restore()
    }

    /**
     * Composites a true cross-scene transition between [prevFrame] and [currFrame].
     * Used by VideoExporter (and EditorScreen preview) during the opening 0.45s of each new scene.
     */
    fun drawCrossTransition(
        canvas: Canvas,
        width: Float,
        height: Float,
        prevFrame: Bitmap,
        currFrame: Bitmap,
        transition: TransitionType,
        t: Float,
        paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    ) {
        val eased = (1f - (1f - t.coerceIn(0f, 1f)) * (1f - t.coerceIn(0f, 1f)))
        val dst = RectF(0f, 0f, width, height)
        when (transition) {
            TransitionType.FADE -> {
                paint.alpha = 255
                canvas.drawBitmap(prevFrame, null, dst, paint)
                paint.alpha = (eased * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(currFrame, null, dst, paint)
                paint.alpha = 255
            }
            TransitionType.SLIDE_LEFT -> {
                paint.alpha = 255
                val prevShift = -width * eased
                val currShift = width * (1f - eased)
                canvas.save()
                canvas.translate(prevShift, 0f)
                canvas.drawBitmap(prevFrame, null, dst, paint)
                canvas.restore()
                canvas.save()
                canvas.translate(currShift, 0f)
                canvas.drawBitmap(currFrame, null, dst, paint)
                canvas.restore()
            }
            TransitionType.WIPE -> {
                paint.alpha = 255
                canvas.drawBitmap(prevFrame, null, dst, paint)
                canvas.save()
                canvas.clipRect(0f, 0f, width * eased, height)
                canvas.drawBitmap(currFrame, null, dst, paint)
                canvas.restore()
                // Crisp glowing wipe edge
                paint.color = Color.argb(((1f - eased) * 200).toInt(), 34, 211, 238)
                canvas.drawRect(width * eased - 4f, 0f, width * eased + 4f, height, paint)
            }
            TransitionType.ZOOM -> {
                paint.alpha = 255
                canvas.save()
                val ps = 1f + 0.18f * eased
                canvas.translate(width / 2f, height / 2f)
                canvas.scale(ps, ps)
                canvas.translate(-width / 2f, -height / 2f)
                canvas.drawBitmap(prevFrame, null, dst, paint)
                canvas.restore()

                paint.alpha = (eased * 255f).toInt().coerceIn(0, 255)
                val cs = 0.88f + 0.12f * eased
                canvas.save()
                canvas.translate(width / 2f, height / 2f)
                canvas.scale(cs, cs)
                canvas.translate(-width / 2f, -height / 2f)
                canvas.drawBitmap(currFrame, null, dst, paint)
                canvas.restore()
                paint.alpha = 255
            }
        }
    }

    /**
     * Draws a crisp director's viewfinder HUD over storyboard panel thumbnails:
     * rule-of-thirds grid, corner framing brackets, lens/angle slate tag, and camera move arrow.
     */
    fun drawStoryboardHudOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: SceneSpec,
        showRuleOfThirds: Boolean = true
    ) {
        if (width <= 20f || height <= 20f) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val accent = Color.parseColor("#22D3EE")

        // Subtle rule-of-thirds grid
        if (showRuleOfThirds) {
            paint.color = Color.argb(65, 255, 255, 255)
            paint.strokeWidth = (width * 0.0025f).coerceAtLeast(1f)
            val x1 = width / 3f
            val x2 = width * 2f / 3f
            val y1 = height / 3f
            val y2 = height * 2f / 3f
            canvas.drawLine(x1, 0f, x1, height, paint)
            canvas.drawLine(x2, 0f, x2, height, paint)
            canvas.drawLine(0f, y1, width, y1, paint)
            canvas.drawLine(0f, y2, width, y2, paint)

            // Center crosshair dot
            paint.color = Color.argb(110, 34, 211, 238)
            val cx = width / 2f
            val cy = height / 2f
            val ch = (minOf(width, height) * 0.032f).coerceAtLeast(5f)
            canvas.drawLine(cx - ch, cy, cx + ch, cy, paint)
            canvas.drawLine(cx, cy - ch, cx, cy + ch, paint)
        }

        // Corner framing brackets
        val pad = (minOf(width, height) * 0.045f).coerceAtLeast(6f)
        val arm = (minOf(width, height) * 0.09f).coerceAtLeast(10f)
        paint.color = Color.argb(215, 245, 158, 11)
        paint.strokeWidth = (minOf(width, height) * 0.009f).coerceAtLeast(2f)
        paint.strokeCap = Paint.Cap.ROUND
        // Top-left
        canvas.drawLine(pad, pad, pad + arm, pad, paint)
        canvas.drawLine(pad, pad, pad, pad + arm, paint)
        // Top-right
        canvas.drawLine(width - pad, pad, width - pad - arm, pad, paint)
        canvas.drawLine(width - pad, pad, width - pad, pad + arm, paint)
        // Bottom-left
        canvas.drawLine(pad, height - pad, pad + arm, height - pad, paint)
        canvas.drawLine(pad, height - pad, pad, height - pad - arm, paint)
        // Bottom-right
        canvas.drawLine(width - pad, height - pad, width - pad - arm, height - pad, paint)
        canvas.drawLine(width - pad, height - pad, width - pad, height - pad - arm, paint)

        // Camera move direction arrow (bottom-right inside brackets)
        val move = scene.cameraMove
        if (move != CameraMove.STATIC) {
            val ax = width - pad - arm * 1.1f
            val ay = height - pad - arm * 0.5f
            val len = (minOf(width, height) * 0.095f).coerceAtLeast(10f)
            paint.color = accent
            paint.strokeWidth = (minOf(width, height) * 0.011f).coerceAtLeast(2.2f)
            when (move) {
                CameraMove.PAN_LEFT -> {
                    canvas.drawLine(ax + len * 0.5f, ay, ax - len * 0.5f, ay, paint)
                    canvas.drawLine(ax - len * 0.5f, ay, ax - len * 0.2f, ay - len * 0.28f, paint)
                    canvas.drawLine(ax - len * 0.5f, ay, ax - len * 0.2f, ay + len * 0.28f, paint)
                }
                CameraMove.PAN_RIGHT -> {
                    canvas.drawLine(ax - len * 0.5f, ay, ax + len * 0.5f, ay, paint)
                    canvas.drawLine(ax + len * 0.5f, ay, ax + len * 0.2f, ay - len * 0.28f, paint)
                    canvas.drawLine(ax + len * 0.5f, ay, ax + len * 0.2f, ay + len * 0.28f, paint)
                }
                CameraMove.TILT_UP -> {
                    canvas.drawLine(ax, ay + len * 0.45f, ax, ay - len * 0.45f, paint)
                    canvas.drawLine(ax, ay - len * 0.45f, ax - len * 0.28f, ay - len * 0.15f, paint)
                    canvas.drawLine(ax, ay - len * 0.45f, ax + len * 0.28f, ay - len * 0.15f, paint)
                }
                CameraMove.ZOOM_IN -> {
                    val r = len * 0.36f
                    paint.style = Paint.Style.STROKE
                    canvas.drawRect(ax - r, ay - r, ax + r, ay + r, paint)
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(ax, ay, r * 0.28f, paint)
                }
                CameraMove.ZOOM_OUT -> {
                    val r = len * 0.44f
                    paint.style = Paint.Style.STROKE
                    canvas.drawRect(ax - r, ay - r, ax + r, ay + r, paint)
                    val ri = r * 0.45f
                    canvas.drawRect(ax - ri, ay - ri, ax + ri, ay + ri, paint)
                    paint.style = Paint.Style.FILL
                }
                CameraMove.STATIC -> Unit
            }
        }

        // Top-right short shot code pill (WS / MS / CU / OTS / 2S / LA / HA / DA)
        val badgeText = scene.cameraAngle.shortCode
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0D14")
            textSize = (minOf(width, height) * 0.068f).coerceIn(11f, 22f)
            typeface = studioTypeface(true)
        }
        val tw = textPaint.measureText(badgeText)
        val bh = textPaint.textSize * 1.45f
        val bw = tw + bh * 0.72f
        val bRight = width - pad - 4f
        val bTop = pad + 4f
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(235, 245, 158, 11)
        canvas.drawRoundRect(
            RectF(bRight - bw, bTop, bRight, bTop + bh),
            bh * 0.35f, bh * 0.35f, paint
        )
        canvas.drawText(
            badgeText,
            bRight - bw + (bw - tw) / 2f,
            bTop + bh * 0.72f,
            textPaint
        )
    }

    /**
     * Draws a stylized Bengali drama scene prop in 2D space.
     */
    fun drawSceneProp2D(
        canvas: Canvas,
        w: Float,
        h: Float,
        prop: PropType,
        timeSec: Float,
        paint: Paint
    ) {
        val baseX = w * 0.80f
        val groundY = h * 0.78f
        val u = minOf(w, h) * 0.01f
        if (u <= 0.05f) return
        val sway = sin(timeSec * 1.8f) * u * 0.6f
        paint.style = Paint.Style.FILL
        when (prop) {
            PropType.NONE -> Unit
            PropType.LAMP_POST -> {
                paint.color = Color.parseColor("#1E293B")
                canvas.drawRect(baseX - u * 1.0f, groundY - u * 34f, baseX + u * 1.0f, groundY, paint)
                canvas.drawRoundRect(RectF(baseX - u * 4.5f, groundY - u * 1.8f, baseX + u * 4.5f, groundY + u * 0.6f), u, u, paint)
                paint.color = Color.parseColor("#334155")
                canvas.drawRoundRect(RectF(baseX - u * 5.0f, groundY - u * 38f, baseX + u * 5.0f, groundY - u * 33f), u * 1.5f, u * 1.5f, paint)
                paint.shader = RadialGradient(
                    baseX, groundY - u * 32f, u * 18f,
                    intArrayOf(0x99FDE68A.toInt(), 0x22F59E0B, 0x00000000),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(baseX, groundY - u * 32f, u * 18f, paint)
                paint.shader = null
                paint.color = Color.parseColor("#FEF3C7")
                canvas.drawCircle(baseX, groundY - u * 33f, u * 2.5f, paint)
            }
            PropType.LANTERN -> {
                val lx = baseX - u * 3f + sway * 0.8f
                val ly = groundY - u * 22f
                paint.color = Color.parseColor("#475569")
                paint.strokeWidth = u * 0.6f
                canvas.drawLine(baseX - u * 3f, ly - u * 10f, lx, ly - u * 3f, paint)
                paint.shader = RadialGradient(
                    lx, ly, u * 13f,
                    intArrayOf(0xCCF59E0B.toInt(), 0x33F59E0B, 0x00000000),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(lx, ly, u * 13f, paint)
                paint.shader = null
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawRoundRect(RectF(lx - u * 2.8f, ly - u * 4f, lx + u * 2.8f, ly + u * 3.5f), u * 1.2f, u * 1.2f, paint)
                paint.color = Color.parseColor("#FEF3C7")
                canvas.drawCircle(lx, ly, u * 1.5f, paint)
            }
            PropType.UMBRELLA -> {
                val ux = baseX - u * 6f
                val uy = groundY - u * 16f
                paint.color = Color.parseColor("#94A3B8")
                paint.strokeWidth = u * 0.8f
                canvas.drawLine(ux, uy, ux, groundY, paint)
                val dome = Path().apply {
                    moveTo(ux - u * 10f, uy + u * 2f)
                    quadTo(ux, uy - u * 10f, ux + u * 10f, uy + u * 2f)
                    close()
                }
                paint.color = Color.parseColor("#EC4899")
                canvas.drawPath(dome, paint)
                paint.color = Color.parseColor("#22D3EE")
                canvas.drawArc(RectF(ux - u * 10f, uy - u * 4f, ux + u * 10f, uy + u * 6f), 180f, 180f, true, paint)
            }
            PropType.CHAIR -> {
                val cx = baseX - u * 4f
                paint.color = Color.parseColor("#78350F")
                canvas.drawRoundRect(RectF(cx - u * 5.5f, groundY - u * 10f, cx + u * 5.5f, groundY - u * 8.2f), u * 0.6f, u * 0.6f, paint)
                canvas.drawRoundRect(RectF(cx + u * 3.6f, groundY - u * 21f, cx + u * 5.6f, groundY - u * 9f), u * 0.6f, u * 0.6f, paint)
                canvas.drawRect(cx - u * 4.8f, groundY - u * 8.2f, cx - u * 3.2f, groundY, paint)
                canvas.drawRect(cx + u * 3.2f, groundY - u * 8.2f, cx + u * 4.8f, groundY, paint)
            }
            PropType.TEA_CUP -> {
                val tx = baseX - u * 5f
                val tableY = groundY - u * 9f
                paint.color = Color.parseColor("#451A03")
                canvas.drawRoundRect(RectF(tx - u * 8f, tableY, tx + u * 8f, tableY + u * 2f), u * 0.6f, u * 0.6f, paint)
                canvas.drawRect(tx - u * 1.2f, tableY + u * 2f, tx + u * 1.2f, groundY, paint)
                paint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(RectF(tx - u * 2.4f, tableY - u * 4.6f, tx + u * 2.4f, tableY), u * 0.8f, u * 0.8f, paint)
                // Steam curls
                paint.color = Color.argb(140, 255, 255, 255)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = u * 0.55f
                canvas.drawLine(tx - u, tableY - u * 5.5f, tx - u + sway * 0.7f, tableY - u * 9.5f, paint)
                canvas.drawLine(tx + u, tableY - u * 5.5f, tx + u - sway * 0.7f, tableY - u * 10.5f, paint)
                paint.style = Paint.Style.FILL
            }
            PropType.BOOK -> {
                val bx = baseX - u * 4f
                val by = groundY - u * 11f + sin(timeSec * 2f) * u * 0.8f
                paint.color = Color.parseColor("#A855F7")
                canvas.drawRoundRect(RectF(bx - u * 5f, by - u * 3f, bx + u * 5f, by + u * 3f), u * 0.8f, u * 0.8f, paint)
                paint.color = Color.parseColor("#FEF3C7")
                canvas.drawRect(bx - u * 4.2f, by - u * 2.1f, bx + u * 4.2f, by + u * 2.1f, paint)
                paint.color = Color.parseColor("#7C3AED")
                canvas.drawRect(bx - u * 0.5f, by - u * 2.8f, bx + u * 0.5f, by + u * 2.8f, paint)
            }
            PropType.TREE -> {
                val tx = baseX + u * 2f
                paint.color = Color.parseColor("#5C3A21")
                canvas.drawRect(tx - u * 2.4f, groundY - u * 22f, tx + u * 2.4f, groundY, paint)
                paint.color = Color.parseColor("#166534")
                canvas.drawCircle(tx + sway * 0.35f, groundY - u * 27f, u * 9.5f, paint)
                paint.color = Color.parseColor("#22C55E")
                canvas.drawCircle(tx - u * 5f + sway * 0.4f, groundY - u * 22f, u * 6.5f, paint)
                canvas.drawCircle(tx + u * 5.5f + sway * 0.4f, groundY - u * 21f, u * 6.0f, paint)
            }
            PropType.MICROPHONE -> {
                val mx = baseX - u * 5f
                paint.color = Color.parseColor("#334155")
                canvas.drawRect(mx - u * 0.8f, groundY - u * 22f, mx + u * 0.8f, groundY, paint)
                canvas.drawRoundRect(RectF(mx - u * 4.5f, groundY - u * 1.4f, mx + u * 4.5f, groundY + u * 0.6f), u, u, paint)
                paint.color = Color.parseColor("#22D3EE")
                canvas.drawOval(RectF(mx - u * 2.2f, groundY - u * 26.5f, mx + u * 2.2f, groundY - u * 21f), paint)
            }
        }
    }

    /**
     * Wraps a scene draw block in an offscreen ColorMatrix layer when a cinema color grade
     * filter is active, plus optional atmospheric tint/vignette and 2.39:1 letterbox bars.
     */
    fun drawWithCinemaPostProcess(
        canvas: Canvas,
        width: Float,
        height: Float,
        filter: CinemaFilter,
        letterbox: Boolean,
        drawContent: () -> Unit
    ) {
        if (width <= 1f || height <= 1f) {
            drawContent()
            return
        }
        val cm = buildCinemaColorMatrix(filter)
        val savedLayer = if (cm != null) {
            val layerPaint = Paint().apply {
                colorFilter = ColorMatrixColorFilter(cm)
            }
            canvas.saveLayer(0f, 0f, width, height, layerPaint)
        } else {
            -1
        }
        try {
            drawContent()
        } finally {
            if (savedLayer != -1) {
                canvas.restoreToCount(savedLayer)
            }
        }
        if (filter != CinemaFilter.NORMAL) {
            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            when (filter) {
                CinemaFilter.WARM_DRAMA -> {
                    tintPaint.color = Color.argb(26, 245, 130, 50)
                    canvas.drawRect(0f, 0f, width, height, tintPaint)
                }
                CinemaFilter.GOLDEN_HOUR -> {
                    tintPaint.shader = LinearGradient(
                        0f, 0f, width, height,
                        Color.argb(46, 255, 190, 70),
                        Color.argb(22, 168, 70, 30),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width, height, tintPaint)
                    tintPaint.shader = null
                }
                CinemaFilter.CYBER_NEON -> {
                    tintPaint.shader = LinearGradient(
                        0f, 0f, width, height,
                        Color.argb(38, 34, 211, 238),
                        Color.argb(44, 168, 85, 247),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width, height, tintPaint)
                    tintPaint.shader = null
                }
                CinemaFilter.NOIR_BW -> {
                    tintPaint.shader = RadialGradient(
                        width / 2f, height / 2f, (maxOf(width, height) * 0.65f).coerceAtLeast(1f),
                        intArrayOf(Color.TRANSPARENT, Color.argb(118, 0, 0, 0)),
                        floatArrayOf(0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width, height, tintPaint)
                    tintPaint.shader = null
                }
                CinemaFilter.VINTAGE_SEPIA -> {
                    tintPaint.shader = RadialGradient(
                        width / 2f, height / 2f, (maxOf(width, height) * 0.68f).coerceAtLeast(1f),
                        intArrayOf(Color.argb(18, 224, 178, 110), Color.argb(95, 52, 32, 14)),
                        floatArrayOf(0.42f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width, height, tintPaint)
                    tintPaint.shader = null
                }
                CinemaFilter.NORMAL -> Unit
            }
        }
        if (letterbox) {
            val barH = if (width >= height) {
                (height * 0.115f).coerceAtLeast(10f)
            } else {
                (height * 0.068f).coerceAtLeast(14f)
            }.coerceAtMost(height * 0.25f)
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#040509") }
            canvas.drawRect(0f, 0f, width, barH, barPaint)
            canvas.drawRect(0f, height - barH, width, height, barPaint)
        }
    }

    private fun buildCinemaColorMatrix(filter: CinemaFilter): ColorMatrix? {
        return when (filter) {
            CinemaFilter.NORMAL -> null
            CinemaFilter.NOIR_BW -> {
                val cm = ColorMatrix()
                cm.setSaturation(0f)
                val contrast = ColorMatrix(
                    floatArrayOf(
                        1.22f, 0f, 0f, 0f, -22f,
                        0f, 1.22f, 0f, 0f, -22f,
                        0f, 0f, 1.22f, 0f, -22f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                cm.postConcat(contrast)
                cm
            }
            CinemaFilter.VINTAGE_SEPIA -> ColorMatrix(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 10f,
                    0.349f, 0.686f, 0.168f, 0f, 4f,
                    0.272f, 0.534f, 0.131f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            CinemaFilter.WARM_DRAMA -> ColorMatrix(
                floatArrayOf(
                    1.12f, 0.04f, 0f, 0f, 8f,
                    0f, 1.01f, 0f, 0f, 0f,
                    0f, 0f, 0.88f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            CinemaFilter.GOLDEN_HOUR -> ColorMatrix(
                floatArrayOf(
                    1.16f, 0.06f, 0f, 0f, 12f,
                    0f, 1.05f, 0.02f, 0f, 4f,
                    0f, 0f, 0.78f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            CinemaFilter.CYBER_NEON -> ColorMatrix(
                floatArrayOf(
                    0.96f, 0f, 0.08f, 0f, -4f,
                    0f, 1.06f, 0.06f, 0f, 2f,
                    0.06f, 0.04f, 1.24f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
    }

    /**
     * Draws a subtle corner studio watermark badge during MP4 video export.
     */
    fun drawWatermarkBadge(canvas: Canvas, width: Float, height: Float, label: String = "AI অ্যানিমেশন স্টুডিও") {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 255, 255, 255)
            textSize = (minOf(width, height) * 0.028f).coerceIn(13f, 26f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.RIGHT
        }
        val pad = (minOf(width, height) * 0.03f).coerceAtLeast(12f)
        val tw = textPaint.measureText(label)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(105, 11, 13, 20)
        }
        val th = textPaint.textSize * 1.55f
        canvas.drawRoundRect(
            RectF(width - pad - tw - 18f, pad, width - pad, pad + th),
            th * 0.45f, th * 0.45f, bgPaint
        )
        canvas.drawText(label, width - pad - 9f, pad + th * 0.72f, textPaint)
    }

    /**
     * Renders an animated 2.0s Bengali cinema Title Intro Card for exported MP4 videos.
     */
    fun drawTitleIntroCard(
        canvas: Canvas,
        width: Float,
        height: Float,
        title: String,
        subtitle: String,
        progress: Float
    ) {
        if (width <= 1f || height <= 1f) return
        val p = progress.coerceIn(0f, 1f)
        val fadeIn = (p / 0.28f).coerceIn(0f, 1f)
        val fadeOut = ((1f - p) / 0.22f).coerceIn(0f, 1f)
        val alpha = (minOf(fadeIn, fadeOut)).coerceIn(0f, 1f)
        val minDim = minOf(width, height)
        val cx = width / 2f
        val cy = height / 2f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Deep cinema radial backdrop
        paint.shader = RadialGradient(
            cx, cy, (maxOf(width, height) * 0.75f).coerceAtLeast(1f),
            intArrayOf(Color.parseColor("#1D243C"), Color.parseColor("#0D111C"), Color.parseColor("#07090F")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        // Subtle sweeping spotlight glow
        val glowX = cx + (p - 0.5f) * width * 0.35f
        paint.shader = RadialGradient(
            glowX, cy * 0.85f, (minDim * 0.6f).coerceAtLeast(1f),
            intArrayOf(Color.argb((75 * alpha).toInt(), 34, 211, 238), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        // Floating ambient golden/cyan dust particles
        for (i in 0 until 18) {
            val seed = (i * 1.618f)
            val px = ((seed * 197.3f + p * 40f * (if (i % 2 == 0) 1f else -1f)) % width + width) % width
            val py = ((seed * 113.7f - p * 30f) % height + height) % height
            val r = (minDim * (0.003f + (i % 3) * 0.002f))
            paint.color = if (i % 3 == 0) {
                Color.argb((120 * alpha).toInt(), 245, 158, 11)
            } else {
                Color.argb((95 * alpha).toInt(), 34, 211, 238)
            }
            canvas.drawCircle(px, py, r, paint)
        }

        // Animated decorative top & bottom bars
        val lineHalf = (width * 0.24f) * fadeIn
        val barOffset = minDim * 0.14f
        paint.color = Color.argb((220 * alpha).toInt(), 245, 158, 11)
        paint.strokeWidth = (minDim * 0.005f).coerceAtLeast(2.5f)
        canvas.drawLine(cx - lineHalf, cy - barOffset, cx + lineHalf, cy - barOffset, paint)
        paint.color = Color.argb((190 * alpha).toInt(), 34, 211, 238)
        canvas.drawLine(cx - lineHalf * 0.72f, cy + barOffset, cx + lineHalf * 0.72f, cy + barOffset, paint)

        // Subtle scale punch on the title
        val titleScale = 0.94f + 0.06f * fadeIn
        val slideY = (1f - fadeIn) * minDim * 0.04f
        canvas.save()
        canvas.translate(cx, cy + slideY)
        canvas.scale(titleScale, titleScale)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((255 * alpha).toInt(), 255, 255, 255)
            textSize = (minDim * 0.095f).coerceIn(24f, 82f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
            setShadowLayer(18f, 0f, 4f, Color.argb((170 * alpha).toInt(), 34, 211, 238))
        }
        val safeTitle = title.ifBlank { "বাংলা অ্যানিমেশন ড্রামা" }
        val maxW = width * 0.84f
        while (titlePaint.measureText(safeTitle) > maxW && titlePaint.textSize > 20f) {
            titlePaint.textSize -= 2f
        }
        canvas.drawText(safeTitle, 0f, titlePaint.textSize * 0.25f, titlePaint)

        if (subtitle.isNotBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((225 * alpha).toInt(), 245, 198, 92)
                textSize = (minDim * 0.036f).coerceIn(14f, 32f)
                typeface = studioTypeface(false)
                textAlign = Paint.Align.CENTER
            }
            val cleanSub = subtitle.take(48)
            canvas.drawText(cleanSub, 0f, titlePaint.textSize * 0.95f, subPaint)
        }
        canvas.restore()

        // Top tiny studio badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((200 * alpha).toInt(), 168, 85, 247)
            textSize = (minDim * 0.028f).coerceIn(12f, 24f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("AI অ্যানিমেশন ও ড্রামা স্টুডিও", cx, cy - barOffset - badgePaint.textSize * 0.85f, badgePaint)

        // Pure black fade mask at very start & end
        if (alpha < 1f) {
            paint.color = Color.argb(((1f - alpha) * 235).toInt(), 7, 9, 15)
            canvas.drawRect(0f, 0f, width, height, paint)
        }
    }

    /**
     * Renders an animated 2.5s Bengali cinema Outro Credits Card for exported MP4 videos.
     */
    fun drawOutroCreditsCard(
        canvas: Canvas,
        width: Float,
        height: Float,
        projectTitle: String,
        creatorCredit: String,
        progress: Float
    ) {
        if (width <= 1f || height <= 1f) return
        val p = progress.coerceIn(0f, 1f)
        val fadeIn = (p / 0.22f).coerceIn(0f, 1f)
        val fadeOut = ((1f - p) / 0.26f).coerceIn(0f, 1f)
        val alpha = minOf(fadeIn, fadeOut).coerceIn(0f, 1f)
        val minDim = minOf(width, height)
        val cx = width / 2f
        val cy = height / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(
            0f, 0f, width, height,
            intArrayOf(Color.parseColor("#0A0D18"), Color.parseColor("#18132B"), Color.parseColor("#0A0D18")),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        val glowAlpha = (65 * alpha).toInt()
        paint.shader = RadialGradient(
            cx, cy, (minDim * 0.55f).coerceAtLeast(1f),
            intArrayOf(Color.argb(glowAlpha, 168, 85, 247), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        val driftY = (0.5f - p) * minDim * 0.045f

        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((255 * alpha).toInt(), 245, 198, 92)
            textSize = (minDim * 0.072f).coerceIn(22f, 64f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("সমাপ্ত • ধন্যবাদ", cx, cy - minDim * 0.06f + driftY, headingPaint)

        // Divider
        val divHalf = width * 0.18f * fadeIn
        paint.color = Color.argb((210 * alpha).toInt(), 34, 211, 238)
        paint.strokeWidth = (minDim * 0.0045f).coerceAtLeast(2f)
        canvas.drawLine(cx - divHalf, cy + driftY, cx + divHalf, cy + driftY, paint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((235 * alpha).toInt(), 255, 255, 255)
            textSize = (minDim * 0.042f).coerceIn(16f, 36f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        val cleanTitle = projectTitle.take(40)
        canvas.drawText(cleanTitle, cx, cy + minDim * 0.07f + driftY, titlePaint)

        val creditLine = if (creatorCredit.isNotBlank()) {
            "পরিচালনা ও প্রযোজনা: $creatorCredit"
        } else {
            "নির্মিত: AI অ্যানিমেশন ও ড্রামা স্টুডিও"
        }
        val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((220 * alpha).toInt(), 34, 211, 238)
            textSize = (minDim * 0.032f).coerceIn(13f, 28f)
            typeface = studioTypeface(false)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(creditLine, cx, cy + minDim * 0.135f + driftY, creditPaint)

        if (alpha < 1f) {
            paint.color = Color.argb(((1f - alpha) * 245).toInt(), 7, 9, 15)
            canvas.drawRect(0f, 0f, width, height, paint)
        }
    }

    private fun drawCoverBitmap(canvas: Canvas, bmp: Bitmap, width: Float, height: Float, paint: Paint) {
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        if (bw <= 0f || bh <= 0f) return
        val scale = maxOf(width / bw, height / bh)
        val sw = bw * scale
        val sh = bh * scale
        val left = (width - sw) / 2f
        val top = (height - sh) / 2f
        val dest = RectF(left, top, left + sw, top + sh)
        canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), dest, paint)
    }

    private fun drawThemedBackground(
        canvas: Canvas,
        w: Float,
        h: Float,
        theme: BackgroundTheme,
        accentHex: String,
        timeSec: Float,
        paint: Paint
    ) {
        val accent = parseHex(accentHex, Color.parseColor("#22D3EE"))
        // Sky gradient
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.78f,
            theme.skyTop.toInt(),
            theme.skyBottom.toInt(),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val groundY = h * 0.73f

        // Theme-specific Bangladeshi scenes
        if (BangladeshiBackgroundPainter.drawIfSupported(canvas, w, h, theme, groundY, accent, timeSec, paint)) {
            return
        }

        // Theme-specific props
        when (theme) {
            BackgroundTheme.NIGHT_CITY -> {
                // Moon glow
                paint.color = Color.argb(45, 255, 240, 190)
                canvas.drawCircle(w * 0.78f, h * 0.19f, w * 0.13f, paint)
                paint.color = Color.parseColor("#FEF3C7")
                canvas.drawCircle(w * 0.78f, h * 0.19f, w * 0.06f, paint)

                // City buildings
                val heights = floatArrayOf(0.32f, 0.45f, 0.28f, 0.52f, 0.36f, 0.48f, 0.30f)
                val bw = w / heights.size
                heights.forEachIndexed { i, hf ->
                    val bh = h * hf * 0.6f
                    paint.color = if (i % 2 == 0) Color.parseColor("#111932") else Color.parseColor("#162040")
                    canvas.drawRect(i * bw + 2f, groundY - bh, (i + 1) * bw - 2f, groundY, paint)
                    // Glowing windows
                    paint.color = if (i % 2 == 0) accent else Color.parseColor("#F59E0B")
                    paint.alpha = 140
                    val rows = 4
                    for (r in 0 until rows) {
                        for (c in 0..1) {
                            if ((r + c + i + (timeSec * 0.6f).toInt()) % 3 != 0) {
                                val wx = i * bw + bw * (0.22f + c * 0.36f)
                                val wy = groundY - bh + 18f + r * (bh / 5f)
                                canvas.drawRect(wx, wy, wx + bw * 0.18f, wy + 8f, paint)
                            }
                        }
                    }
                    paint.alpha = 255
                }
            }
            BackgroundTheme.SUNRISE_VILLAGE, BackgroundTheme.DESERT_DUSK -> {
                // Rising sun
                val sunY = h * (0.48f - 0.03f * sin(timeSec * 0.5f))
                paint.color = Color.argb(65, 251, 191, 36)
                canvas.drawCircle(w * 0.5f, sunY, w * 0.24f, paint)
                paint.color = Color.parseColor("#FCD34D")
                canvas.drawCircle(w * 0.5f, sunY, w * 0.13f, paint)
                // Distant hills
                val path = Path().apply {
                    moveTo(0f, groundY)
                    quadTo(w * 0.25f, h * 0.52f, w * 0.55f, groundY - h * 0.06f)
                    quadTo(w * 0.8f, h * 0.54f, w, groundY)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                paint.color = if (theme == BackgroundTheme.SUNRISE_VILLAGE) Color.parseColor("#1B3B31") else Color.parseColor("#47211A")
                canvas.drawPath(path, paint)
            }
            BackgroundTheme.FOREST_MIST -> {
                for (i in 0..5) {
                    val tx = w * (0.08f + i * 0.17f)
                    val th = h * (0.28f + (i % 2) * 0.08f)
                    paint.color = Color.parseColor("#16382E")
                    canvas.drawRect(tx - w * 0.02f, groundY - th * 0.35f, tx + w * 0.02f, groundY, paint)
                    paint.color = if (i % 2 == 0) Color.parseColor("#1A5243") else Color.parseColor("#236854")
                    val tree = Path().apply {
                        moveTo(tx, groundY - th)
                        lineTo(tx - w * 0.09f, groundY - th * 0.25f)
                        lineTo(tx + w * 0.09f, groundY - th * 0.25f)
                        close()
                    }
                    canvas.drawPath(tree, paint)
                }
            }
            BackgroundTheme.NEON_STUDIO -> {
                // Perspective neon bars
                paint.color = accent
                paint.alpha = 70
                paint.strokeWidth = 3f
                for (i in 0..5) {
                    val y = h * (0.14f + i * 0.085f)
                    canvas.drawLine(0f, y, w, y, paint)
                }
                paint.color = Color.parseColor("#A855F7")
                paint.alpha = 110
                val pulse = 1f + 0.06f * sin(timeSec * 3f)
                canvas.drawCircle(w * 0.5f, h * 0.42f, w * 0.22f * pulse, paint)
                paint.alpha = 255
            }
            BackgroundTheme.OCEAN_CALM -> {
                paint.color = Color.argb(60, 125, 211, 252)
                canvas.drawCircle(w * 0.3f, h * 0.22f, w * 0.14f, paint)
                paint.color = Color.parseColor("#E0F2FE")
                canvas.drawCircle(w * 0.3f, h * 0.22f, w * 0.06f, paint)
                // Animated waves
                for (layer in 0..2) {
                    val wy = groundY - 24f + layer * 24f
                    val path = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, wy)
                        var x = 0f
                        while (x <= w + 40f) {
                            val dy = sin(x * 0.025f + timeSec * (1.8f + layer * 0.4f) + layer) * 10f
                            lineTo(x, wy + dy)
                            x += 40f
                        }
                        lineTo(w, h)
                        close()
                    }
                    paint.color = when (layer) {
                        0 -> Color.parseColor("#0C4A6E")
                        1 -> Color.parseColor("#075985")
                        else -> Color.parseColor("#082F49")
                    }
                    canvas.drawPath(path, paint)
                }
            }
            BackgroundTheme.CLASSROOM, BackgroundTheme.COZY_ROOM -> {
                // Wall frame / board
                paint.color = if (theme == BackgroundTheme.CLASSROOM) Color.parseColor("#14532D") else Color.parseColor("#3B2838")
                canvas.drawRoundRect(w * 0.12f, h * 0.18f, w * 0.88f, h * 0.50f, 16f, 16f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 6f
                paint.color = Color.parseColor("#78350F")
                canvas.drawRoundRect(w * 0.12f, h * 0.18f, w * 0.88f, h * 0.50f, 16f, 16f, paint)
                paint.style = Paint.Style.FILL
            }
            else -> {}
        }

        // Ground plane
        if (theme != BackgroundTheme.OCEAN_CALM) {
            paint.color = theme.ground.toInt()
            canvas.drawRect(0f, groundY, w, h, paint)
            paint.color = accent
            paint.alpha = 55
            paint.strokeWidth = 3f
            canvas.drawLine(0f, groundY, w, groundY, paint)
            paint.alpha = 255
        }
    }

    private fun drawAmbientParticles(
        canvas: Canvas,
        w: Float,
        h: Float,
        emotion: EmotionType,
        timeSec: Float,
        paint: Paint
    ) {
        val colorInt = when (emotion) {
            EmotionType.JOY -> Color.parseColor("#FBBF24")
            EmotionType.EXCITED -> Color.parseColor("#FB923C")
            EmotionType.TENSE -> Color.parseColor("#EF4444")
            EmotionType.SAD -> Color.parseColor("#60A5FA")
            EmotionType.ANGRY -> Color.parseColor("#F43F5E")
            EmotionType.MYSTERY -> Color.parseColor("#A78BFA")
            EmotionType.CALM -> Color.parseColor("#2DD4BF")
        }
        paint.color = colorInt
        for (i in 0 until 14) {
            val seed = i * 1.37f
            val px = ((sin(seed * 4.2f + timeSec * 0.35f) * 0.48f) + 0.5f) * w
            val py = (((i * 0.073f - timeSec * 0.04f) % 0.72f + 0.72f) % 0.72f) * h
            val r = 2.5f + (i % 3) * 1.8f
            paint.alpha = (75 + 65 * sin(timeSec * 2.2f + seed)).toInt().coerceIn(30, 150)
            canvas.drawCircle(px, py, r, paint)
        }
        paint.alpha = 255
    }

    internal fun drawWeatherAndLighting(
        canvas: Canvas,
        w: Float,
        h: Float,
        weather: WeatherEffect,
        emotion: EmotionType,
        timeSec: Float,
        paint: Paint
    ) {
        when (weather) {
            WeatherEffect.RAIN -> {
                paint.color = Color.argb(125, 186, 230, 253)
                paint.strokeWidth = (w * 0.003f).coerceIn(1.5f, 3.2f)
                paint.strokeCap = Paint.Cap.ROUND
                for (i in 0 until 42) {
                    val speed = 1.65f + (i % 4) * 0.28f
                    val seedX = ((i * 0.173f) % 1f)
                    val prog = ((i * 0.29f + timeSec * speed) % 1.25f)
                    val rx = ((seedX - prog * 0.12f) % 1f + 1f) % 1f * w
                    val ry = (prog - 0.1f) * h
                    val len = (h * 0.055f) + (i % 3) * 8f
                    canvas.drawLine(rx, ry, rx - len * 0.20f, ry + len, paint)
                }
                // Ground rain ripples
                paint.style = Paint.Style.STROKE
                paint.color = Color.argb(85, 224, 242, 254)
                val gy = h * 0.78f
                for (r in 0 until 6) {
                    val rp = (timeSec * 1.4f + r * 0.37f) % 1f
                    val cx = ((r * 0.19f + 0.08f) % 0.92f) * w
                    val rw = w * 0.03f * (0.4f + rp)
                    paint.alpha = ((1f - rp) * 110).toInt().coerceIn(0, 120)
                    canvas.drawOval(cx - rw, gy + (r % 3) * 16f - rw * 0.28f, cx + rw, gy + (r % 3) * 16f + rw * 0.28f, paint)
                }
                paint.style = Paint.Style.FILL
                paint.alpha = 255
            }
            WeatherEffect.FIREFLIES -> {
                for (i in 0 until 20) {
                    val s = i * 1.73f
                    val fx = (((i * 0.137f) + sin(timeSec * 0.55f + s) * 0.08f) % 1f + 1f) % 1f * w
                    val fy = (((0.18f + (i % 7) * 0.095f) + cos(timeSec * 0.7f + s) * 0.05f)) * h
                    val glow = (0.5f + 0.5f * sin(timeSec * 3.1f + s * 2f)).coerceIn(0.15f, 1f)
                    val rr = (w * 0.012f + (i % 3) * 4f) * (0.7f + 0.5f * glow)
                    paint.color = Color.argb((glow * 90).toInt(), 253, 224, 71)
                    canvas.drawCircle(fx, fy, rr * 2.2f, paint)
                    paint.color = Color.argb((glow * 235).toInt(), 254, 249, 195)
                    canvas.drawCircle(fx, fy, rr * 0.65f, paint)
                }
            }
            WeatherEffect.SNOW -> {
                paint.color = Color.argb(200, 241, 245, 249)
                for (i in 0 until 34) {
                    val s = i * 1.19f
                    val sx = (((i * 0.091f) + sin(timeSec * 0.9f + s) * 0.03f) % 1f + 1f) % 1f * w
                    val sy = ((i * 0.14f + timeSec * (0.18f + (i % 3) * 0.05f)) % 1.05f) * h
                    val sr = (w * 0.0045f + (i % 3) * 2.2f).coerceIn(2f, 7f)
                    canvas.drawCircle(sx, sy, sr, paint)
                }
            }
            WeatherEffect.MIST -> {
                for (band in 0 until 3) {
                    val my = h * (0.52f + band * 0.12f)
                    val drift = sin(timeSec * (0.35f + band * 0.12f) + band * 2f) * w * 0.08f
                    paint.shader = LinearGradient(
                        drift, my, w + drift, my + h * 0.14f,
                        intArrayOf(Color.argb(0, 226, 232, 240), Color.argb(48, 226, 232, 240), Color.argb(0, 226, 232, 240)),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, my, w, my + h * 0.18f, paint)
                }
                paint.shader = null
            }
            WeatherEffect.CONFETTI -> {
                val palette = intArrayOf(
                    Color.parseColor("#22D3EE"),
                    Color.parseColor("#F59E0B"),
                    Color.parseColor("#A855F7"),
                    Color.parseColor("#EC4899"),
                    Color.parseColor("#10B981")
                )
                for (i in 0 until 26) {
                    val s = i * 2.13f
                    val cx = (((i * 0.11f) + sin(timeSec * 1.4f + s) * 0.04f) % 1f + 1f) % 1f * w
                    val cy = ((i * 0.17f + timeSec * (0.28f + (i % 3) * 0.08f)) % 1.05f) * h
                    paint.color = palette[i % palette.size]
                    paint.alpha = 210
                    canvas.save()
                    canvas.translate(cx, cy)
                    canvas.rotate(timeSec * 140f + i * 28f)
                    canvas.drawRect(-5f, -3f, 5f, 3f, paint)
                    canvas.restore()
                }
                paint.alpha = 255
            }
            WeatherEffect.NONE -> {}
        }

        // Cinematic volumetric light shafts drifting subtly across frame
        val shaftColor = when (emotion) {
            EmotionType.JOY, EmotionType.EXCITED -> Color.argb(30, 253, 224, 71)
            EmotionType.MYSTERY -> Color.argb(28, 167, 139, 250)
            EmotionType.CALM -> Color.argb(24, 34, 211, 238)
            EmotionType.SAD -> Color.argb(22, 147, 197, 253)
            EmotionType.ANGRY, EmotionType.TENSE -> Color.argb(24, 248, 113, 113)
        }
        val shaftShift = sin(timeSec * 0.45f) * w * 0.05f
        for (i in 0 until 2) {
            val sx = w * (0.22f + i * 0.42f) + shaftShift * (if (i == 0) 1f else -0.6f)
            val beamW = w * (0.14f + i * 0.06f)
            val path = Path().apply {
                moveTo(sx, 0f)
                lineTo(sx + beamW, 0f)
                lineTo(sx + beamW + w * 0.16f, h)
                lineTo(sx + w * 0.12f, h)
                close()
            }
            paint.shader = LinearGradient(
                sx, 0f, sx + w * 0.14f, h,
                intArrayOf(shaftColor, Color.TRANSPARENT),
                floatArrayOf(0f, 0.92f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, paint)
        }
        paint.shader = null

        // Subtle cinematic mood vignette
        val rimColor = when (emotion) {
            EmotionType.JOY, EmotionType.EXCITED -> Color.argb(42, 251, 191, 36)
            EmotionType.TENSE, EmotionType.ANGRY -> Color.argb(58, 220, 38, 38)
            EmotionType.SAD -> Color.argb(52, 59, 130, 246)
            EmotionType.MYSTERY -> Color.argb(62, 124, 58, 237)
            EmotionType.CALM -> Color.argb(38, 15, 23, 42)
        }
        paint.shader = RadialGradient(
            w / 2f, h * 0.48f, (maxOf(w, h) * 0.72f).coerceAtLeast(1f),
            intArrayOf(Color.TRANSPARENT, rimColor),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    /**
     * Reusable studio character preview for the Character Designer stage and Character Bible avatars.
     */
    fun drawCharacterPreview(
        canvas: Canvas,
        width: Float,
        height: Float,
        character: SceneCharacter,
        timeSec: Float,
        showNamePill: Boolean = true,
        showSpotlight: Boolean = true,
        showBoneOverlay: Boolean = false,
        activeJoint: RigJoint? = null
    ) {
        if (width <= 1f || height <= 1f) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (showSpotlight) {
            val accent = parseHex(character.colorHex, Color.parseColor("#22D3EE"))
            paint.shader = LinearGradient(
                0f, 0f, 0f, height,
                intArrayOf(Color.parseColor("#111626"), Color.parseColor("#0B0D14")),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height, paint)
            paint.shader = null
            // Subtle pedestal spotlight glow
            paint.color = Color.argb(42, Color.red(accent), Color.green(accent), Color.blue(accent))
            canvas.drawCircle(width / 2f, height * 0.48f, minOf(width, height) * 0.42f, paint)
            paint.color = Color.argb(75, 255, 255, 255)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            canvas.drawOval(
                width * 0.25f, height * 0.77f,
                width * 0.75f, height * 0.87f,
                paint
            )
            paint.style = Paint.Style.FILL
        }

        val previewScale = minOf(width, height) * 0.34f * character.scale.coerceIn(0.75f, 1.35f)
        drawCharacter2D(
            canvas = canvas,
            w = width,
            h = height,
            c = character,
            index = 0,
            timeSec = timeSec,
            paint = paint,
            explicitBaseSize = previewScale,
            explicitCenterX = width / 2f,
            explicitCenterY = height * 0.56f,
            showNamePill = showNamePill,
            showBoneOverlay = showBoneOverlay,
            activeJoint = activeJoint
        )
    }

    private fun drawCharacter2D(
        canvas: Canvas,
        w: Float,
        h: Float,
        c: SceneCharacter,
        index: Int,
        timeSec: Float,
        paint: Paint,
        explicitBaseSize: Float? = null,
        explicitCenterX: Float? = null,
        explicitCenterY: Float? = null,
        showNamePill: Boolean = true,
        voiceAmplitude: Float = -1f,
        showBoneOverlay: Boolean = false,
        activeJoint: RigJoint? = null
    ) {
        val baseSize = explicitBaseSize ?: (minOf(w, h) * 0.16f * c.scale)
        val phase = timeSec * 3.8f + index * 1.7f
        val walkDx = if (explicitCenterX == null && c.action == CharacterAction.WALK) {
            sin(timeSec * 1.4f + index) * w * 0.07f
        } else 0f
        val bobY = when (c.action) {
            CharacterAction.JUMP -> -abs(sin(phase * 1.3f)) * baseSize * 0.38f
            CharacterAction.WALK -> -abs(sin(phase * 1.5f)) * baseSize * 0.12f
            CharacterAction.TALK -> sin(phase * 2.1f) * baseSize * 0.04f
            else -> sin(phase * 0.8f) * baseSize * 0.04f
        }

        val baseY = explicitCenterY ?: (h * c.y)
        val cx = (explicitCenterX ?: (w * c.x)) + walkDx
        val cy = baseY + bobY
        val primary = parseHex(c.colorHex, Color.parseColor("#22D3EE"))
        val secondary = parseHex(c.secondaryColorHex, Color.parseColor("#F59E0B"))
        val skinColor = parseHex(c.skinToneHex, Color.parseColor("#FDE68A"))
        val hairColor = parseHex(c.hairColorHex, Color.parseColor("#1E1B4B"))

        // Ground shadow
        paint.color = Color.argb(95, 0, 0, 0)
        canvas.drawOval(
            cx - baseSize * 0.55f,
            baseY + baseSize * 0.62f,
            cx + baseSize * 0.55f,
            baseY + baseSize * 0.78f,
            paint
        )

        canvas.save()
        canvas.translate(cx, cy)

        if (c.action == CharacterAction.WAVE) {
            canvas.rotate(sin(phase * 1.6f) * 4f)
        } else if (c.action == CharacterAction.WALK) {
            canvas.rotate(sin(phase * 2.2f) * 2.5f)
        }

        // Expressive comic emotion FX floating near character head
        if (explicitCenterX == null) {
            drawEmotionFxBubble(canvas, baseSize, c.emotion, c.action == CharacterAction.TALK || voiceAmplitude > 0.12f, timeSec, index, paint)
        }

        when (c.shape) {
            CharacterShape.HUMAN -> {
                val rig = c.rig
                val costume = c.costume
                val sw = rig.shoulderWidth.coerceIn(0.8f, 1.35f)
                val ll = rig.limbLength.coerceIn(0.8f, 1.3f)
                val hs = rig.headScale.coerceIn(0.8f, 1.3f)
                val deg = (PI / 180.0).toFloat()

                val hipY = baseSize * 0.44f
                val legUpper = baseSize * 0.21f * ll
                val legLower = baseSize * 0.21f * ll
                val legSpread = baseSize * 0.17f * sw
                val walkSwing = if (c.action == CharacterAction.WALK) sin(phase * 2.2f) * 24f else 0f

                // FK leg joint coordinates (relative to character origin)
                val lHipAng = (rig.leftHip + walkSwing) * deg
                val lKneeAng = lHipAng + rig.leftKnee * deg
                val lHipX = -legSpread
                val lKneeX = lHipX + sin(lHipAng) * legUpper
                val lKneeY = hipY + cos(lHipAng) * legUpper
                val lFootX = lKneeX + sin(lKneeAng) * legLower
                val lFootY = lKneeY + cos(lKneeAng) * legLower

                val rHipAng = (rig.rightHip - walkSwing) * deg
                val rKneeAng = rHipAng + rig.rightKnee * deg
                val rHipX = legSpread
                val rKneeX = rHipX + sin(rHipAng) * legUpper
                val rKneeY = hipY + cos(rHipAng) * legUpper
                val rFootX = rKneeX + sin(rKneeAng) * legLower
                val rFootY = rKneeY + cos(rKneeAng) * legLower

                // Flowing cape behind torso (when enabled)
                if (costume.capeEnabled) {
                    val capeColor = parseHex(costume.capeColorHex, Color.parseColor("#A855F7"))
                    val sway = sin(phase * 1.15f) * baseSize * 0.08f
                    val capePath = Path().apply {
                        moveTo(-baseSize * 0.34f * sw, -baseSize * 0.04f)
                        lineTo(baseSize * 0.34f * sw, -baseSize * 0.04f)
                        lineTo(baseSize * 0.56f * sw + sway, baseSize * 0.72f)
                        quadTo(sway * 0.6f, baseSize * 0.80f, -baseSize * 0.54f * sw + sway, baseSize * 0.70f)
                        close()
                    }
                    paint.color = capeColor
                    canvas.drawPath(capePath, paint)
                    paint.color = Color.argb(60, 0, 0, 0)
                    canvas.drawPath(capePath, paint)
                }

                // Articulated Legs
                paint.strokeWidth = baseSize * 0.135f
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = if (c.clothingStyle == ClothingStyle.PANJABI) Color.parseColor("#E2E8F0") else Color.parseColor("#1E293B")
                canvas.drawLine(lHipX, hipY, lKneeX, lKneeY, paint)
                canvas.drawLine(lKneeX, lKneeY, lFootX, lFootY, paint)
                canvas.drawLine(rHipX, hipY, rKneeX, rKneeY, paint)
                canvas.drawLine(rKneeX, rKneeY, rFootX, rFootY, paint)
                // Shoes
                paint.color = secondary
                canvas.drawCircle(lFootX, lFootY, baseSize * 0.068f, paint)
                canvas.drawCircle(rFootX, rFootY, baseSize * 0.068f, paint)

                // Upper body pivot at hip center so torso leans cleanly
                canvas.save()
                canvas.translate(0f, hipY)
                canvas.rotate(rig.torsoLean)
                canvas.translate(0f, -hipY)

                // Back long hair layer (rotated with head)
                if (c.hairStyle == HairStyle.LONG) {
                    canvas.save()
                    canvas.translate(0f, -baseSize * 0.10f)
                    canvas.rotate(rig.headTilt)
                    canvas.translate(0f, baseSize * 0.10f)
                    paint.color = hairColor
                    canvas.drawRoundRect(
                        -baseSize * 0.36f * hs, -baseSize * 0.42f * hs,
                        baseSize * 0.36f * hs, baseSize * 0.18f,
                        baseSize * 0.18f, baseSize * 0.18f, paint
                    )
                    canvas.restore()
                }

                // Outfit body (with AI fabric shader, patterns, trims, belt & emblem)
                drawHumanOutfit(canvas, baseSize, c.clothingStyle, primary, secondary, paint, sw, costume)

                // Articulated FK Arms
                val waveLiftDeg = if (c.action == CharacterAction.WAVE) -95f + sin(phase * 2.8f) * 26f else 0f
                val armColor = if (c.clothingStyle == ClothingStyle.SAREE) skinColor else primary
                val armUpper = baseSize * 0.23f * ll
                val armLower = baseSize * 0.22f * ll
                val lShX = -baseSize * 0.35f * sw
                val rShX = baseSize * 0.35f * sw
                val shY = baseSize * 0.02f

                val lShAng = rig.leftShoulder * deg
                val lElAng = lShAng + rig.leftElbow * deg
                val lElX = lShX - sin(lShAng) * armUpper
                val lElY = shY + cos(lShAng) * armUpper
                val lHdX = lElX - sin(lElAng) * armLower
                val lHdY = lElY + cos(lElAng) * armLower

                val rShAng = (rig.rightShoulder + waveLiftDeg) * deg
                val rElAng = rShAng + rig.rightElbow * deg
                val rElX = rShX - sin(rShAng) * armUpper
                val rElY = shY + cos(rShAng) * armUpper
                val rHdX = rElX - sin(rElAng) * armLower
                val rHdY = rElY + cos(rElAng) * armLower

                val textureShader = CostumeTextureHelper.createTiledShader(costume, baseSize)
                if (textureShader != null && c.clothingStyle != ClothingStyle.SAREE) {
                    paint.shader = textureShader
                } else {
                    paint.color = armColor
                }
                paint.strokeWidth = baseSize * 0.13f
                paint.strokeCap = Paint.Cap.ROUND
                canvas.drawLine(lShX, shY, lElX, lElY, paint)
                canvas.drawLine(lElX, lElY, lHdX, lHdY, paint)
                canvas.drawLine(rShX, shY, rElX, rElY, paint)
                canvas.drawLine(rElX, rElY, rHdX, rHdY, paint)
                paint.shader = null
                // Hands
                paint.color = skinColor
                canvas.drawCircle(lHdX, lHdY, baseSize * 0.072f, paint)
                canvas.drawCircle(rHdX, rHdY, baseSize * 0.072f, paint)

                // Scarf accessory around neck
                if (c.accessory == AccessoryStyle.SCARF) {
                    paint.color = secondary
                    canvas.drawRoundRect(-baseSize * 0.30f * sw, -baseSize * 0.12f, baseSize * 0.30f * sw, baseSize * 0.04f, 12f, 12f, paint)
                    canvas.drawRoundRect(baseSize * 0.08f * sw, -baseSize * 0.04f, baseSize * 0.24f * sw, baseSize * 0.36f, 10f, 10f, paint)
                }

                // Articulated Head (tilts around neck pivot & scales with headScale)
                val neckY = -baseSize * 0.08f
                val headCenterY = neckY - baseSize * 0.28f * hs + (rig.headNod * 0.004f * baseSize)
                canvas.save()
                canvas.translate(0f, neckY)
                canvas.rotate(rig.headTilt)
                canvas.translate(0f, -neckY)
                canvas.translate(0f, headCenterY)
                canvas.scale(hs, hs)
                canvas.translate(0f, baseSize * 0.36f)

                paint.color = skinColor
                canvas.drawCircle(0f, -baseSize * 0.36f, baseSize * 0.31f, paint)
                drawHairStyle(canvas, baseSize, c.hairStyle, hairColor, secondary, paint)
                drawFace(canvas, 0f, -baseSize * 0.34f, baseSize * 0.25f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, voiceAmplitude = voiceAmplitude)
                drawHeadAccessory(canvas, 0f, -baseSize * 0.36f, baseSize * 0.31f, c.accessory, secondary, paint)
                canvas.restore()

                // Interactive bone skeleton overlay inside torso transform
                if (showBoneOverlay) {
                    CostumeTextureHelper.drawBoneSegment(canvas, 0f, hipY, 0f, neckY, activeJoint == RigJoint.TORSO, paint)
                    CostumeTextureHelper.drawBoneSegment(canvas, 0f, neckY, 0f, headCenterY, activeJoint == RigJoint.HEAD, paint)
                    CostumeTextureHelper.drawBoneSegment(canvas, lShX, shY, lElX, lElY, activeJoint == RigJoint.LEFT_ARM, paint)
                    CostumeTextureHelper.drawBoneSegment(canvas, lElX, lElY, lHdX, lHdY, activeJoint == RigJoint.LEFT_ARM, paint)
                    CostumeTextureHelper.drawBoneSegment(canvas, rShX, shY, rElX, rElY, activeJoint == RigJoint.RIGHT_ARM, paint)
                    CostumeTextureHelper.drawBoneSegment(canvas, rElX, rElY, rHdX, rHdY, activeJoint == RigJoint.RIGHT_ARM, paint)
                }

                canvas.restore() // end torso lean transform

                // Leg bone overlay (outside torso transform)
                if (showBoneOverlay) {
                    CostumeTextureHelper.drawBoneSegment(canvas, lHipX, hipY, lKneeX, lKneeY, activeJoint == RigJoint.LEFT_LEG, paint)
                    CostumeTextureHelper.drawBoneSegment(canvas, lKneeX, lKneeY, lFootX, lFootY, activeJoint == RigJoint.LEFT_LEG, paint)
                    CostumeTextureHelper.drawBoneSegment(canvas, rHipX, hipY, rKneeX, rKneeY, activeJoint == RigJoint.RIGHT_LEG, paint)
                    CostumeTextureHelper.drawBoneSegment(canvas, rKneeX, rKneeY, rFootX, rFootY, activeJoint == RigJoint.RIGHT_LEG, paint)
                }
            }
            CharacterShape.ROBOT -> {
                paint.color = secondary
                paint.strokeWidth = baseSize * 0.06f
                canvas.drawLine(0f, -baseSize * 0.65f, 0f, -baseSize * 0.85f, paint)
                canvas.drawCircle(0f, -baseSize * 0.88f, baseSize * 0.08f, paint)
                paint.color = primary
                canvas.drawRoundRect(-baseSize * 0.4f, -baseSize * 0.05f, baseSize * 0.4f, baseSize * 0.58f, 18f, 18f, paint)
                paint.color = secondary
                canvas.drawCircle(0f, baseSize * 0.24f, baseSize * 0.14f, paint)
                paint.color = Color.parseColor("#0F172A")
                canvas.drawRoundRect(-baseSize * 0.38f, -baseSize * 0.66f, baseSize * 0.38f, -baseSize * 0.08f, 16f, 16f, paint)
                drawFace(canvas, 0f, -baseSize * 0.37f, baseSize * 0.24f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, glowingEyes = true, voiceAmplitude = voiceAmplitude)
                drawHeadAccessory(canvas, 0f, -baseSize * 0.37f, baseSize * 0.34f, c.accessory, secondary, paint)
            }
            CharacterShape.CAT -> {
                paint.color = primary
                val leftEar = Path().apply {
                    moveTo(-baseSize * 0.3f, -baseSize * 0.38f)
                    lineTo(-baseSize * 0.36f, -baseSize * 0.72f)
                    lineTo(-baseSize * 0.08f, -baseSize * 0.54f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(baseSize * 0.3f, -baseSize * 0.38f)
                    lineTo(baseSize * 0.36f, -baseSize * 0.72f)
                    lineTo(baseSize * 0.08f, -baseSize * 0.54f)
                    close()
                }
                canvas.drawPath(leftEar, paint)
                canvas.drawPath(rightEar, paint)
                canvas.drawOval(-baseSize * 0.38f, -baseSize * 0.02f, baseSize * 0.38f, baseSize * 0.62f, paint)
                canvas.drawCircle(0f, -baseSize * 0.32f, baseSize * 0.33f, paint)
                drawFace(canvas, 0f, -baseSize * 0.32f, baseSize * 0.24f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, voiceAmplitude = voiceAmplitude)
                drawHeadAccessory(canvas, 0f, -baseSize * 0.32f, baseSize * 0.32f, c.accessory, secondary, paint)
            }
            CharacterShape.BIRD -> {
                val wingFlap = sin(phase * 3.0f) * baseSize * 0.2f
                paint.color = secondary
                val leftWing = Path().apply {
                    moveTo(-baseSize * 0.2f, 0f)
                    lineTo(-baseSize * 0.68f, -baseSize * 0.2f + wingFlap)
                    lineTo(-baseSize * 0.35f, baseSize * 0.2f)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(baseSize * 0.2f, 0f)
                    lineTo(baseSize * 0.68f, -baseSize * 0.2f + wingFlap)
                    lineTo(baseSize * 0.35f, baseSize * 0.2f)
                    close()
                }
                canvas.drawPath(leftWing, paint)
                canvas.drawPath(rightWing, paint)
                paint.color = primary
                canvas.drawCircle(0f, -baseSize * 0.08f, baseSize * 0.36f, paint)
                drawFace(canvas, 0f, -baseSize * 0.14f, baseSize * 0.22f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, voiceAmplitude = voiceAmplitude)
                drawHeadAccessory(canvas, 0f, -baseSize * 0.14f, baseSize * 0.30f, c.accessory, secondary, paint)
            }
            CharacterShape.STAR -> {
                paint.color = secondary
                val star = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) baseSize * 0.52f else baseSize * 0.24f
                    val a = -PI / 2 + i * PI / 5
                    val sx = (cos(a) * r).toFloat()
                    val sy = (sin(a) * r).toFloat() - baseSize * 0.08f
                    if (i == 0) star.moveTo(sx, sy) else star.lineTo(sx, sy)
                }
                star.close()
                canvas.drawPath(star, paint)
                drawFace(canvas, 0f, -baseSize * 0.08f, baseSize * 0.18f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, voiceAmplitude = voiceAmplitude)
            }
            CharacterShape.ORB -> {
                paint.color = Color.argb(65, Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawCircle(0f, -baseSize * 0.1f, baseSize * 0.58f, paint)
                paint.color = primary
                canvas.drawCircle(0f, -baseSize * 0.1f, baseSize * 0.38f, paint)
                drawFace(canvas, 0f, -baseSize * 0.1f, baseSize * 0.24f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, glowingEyes = true, voiceAmplitude = voiceAmplitude)
            }
        }

        if (showNamePill && c.name.isNotBlank()) {
            paint.color = Color.argb(175, 11, 13, 20)
            paint.textSize = (baseSize * 0.24f).coerceIn(16f, 28f)
            paint.typeface = studioTypeface(true)
            paint.textAlign = Paint.Align.CENTER
            val tw = paint.measureText(c.name)
            val pillY = baseSize * 0.90f
            canvas.drawRoundRect(-tw / 2f - 14f, pillY - 22f, tw / 2f + 14f, pillY + 10f, 12f, 12f, paint)
            paint.color = Color.WHITE
            canvas.drawText(c.name, 0f, pillY, paint)
        }

        canvas.restore()
    }

    private fun drawHumanOutfit(
        canvas: Canvas,
        s: Float,
        style: ClothingStyle,
        primary: Int,
        secondary: Int,
        paint: Paint,
        shoulderWidth: Float = 1.0f,
        costume: CustomCostumeConfig = CustomCostumeConfig()
    ) {
        val sw = shoulderWidth.coerceIn(0.8f, 1.35f)
        val halfW = s * 0.37f * sw
        val topY = -s * 0.08f
        val botY = when (style) {
            ClothingStyle.PANJABI -> s * 0.64f
            ClothingStyle.SAREE -> s * 0.68f
            else -> s * 0.56f
        }
        val bodyBounds = RectF(-halfW, topY, halfW, botY)
        val textureShader = CostumeTextureHelper.createTiledShader(costume, s)

        canvas.save()
        canvas.scale(sw, 1f)
        when (style) {
            ClothingStyle.PANJABI -> {
                if (textureShader != null) paint.shader = textureShader else paint.color = primary
                canvas.drawRoundRect(-s * 0.38f, -s * 0.08f, s * 0.38f, s * 0.64f, s * 0.12f, s * 0.12f, paint)
                paint.shader = null
                paint.color = secondary
                canvas.drawRoundRect(-s * 0.12f, -s * 0.10f, s * 0.12f, s * 0.30f, s * 0.04f, s * 0.04f, paint)
                paint.color = Color.WHITE
                for (i in 0..2) {
                    canvas.drawCircle(0f, s * (0.0f + i * 0.10f), s * 0.025f, paint)
                }
                paint.color = secondary
                canvas.drawRect(-s * 0.37f, s * 0.56f, s * 0.37f, s * 0.62f, paint)
            }
            ClothingStyle.SAREE -> {
                val skirt = Path().apply {
                    moveTo(-s * 0.32f, -s * 0.06f)
                    lineTo(s * 0.32f, -s * 0.06f)
                    lineTo(s * 0.44f, s * 0.68f)
                    lineTo(-s * 0.44f, s * 0.68f)
                    close()
                }
                if (textureShader != null) paint.shader = textureShader else paint.color = primary
                canvas.drawPath(skirt, paint)
                paint.shader = null
                val pallu = Path().apply {
                    moveTo(-s * 0.32f, -s * 0.08f)
                    lineTo(-s * 0.06f, -s * 0.08f)
                    lineTo(s * 0.42f, s * 0.68f)
                    lineTo(s * 0.12f, s * 0.68f)
                    close()
                }
                paint.color = secondary
                canvas.drawPath(pallu, paint)
                canvas.drawRect(-s * 0.42f, s * 0.60f, s * 0.42f, s * 0.66f, paint)
            }
            ClothingStyle.FORMAL -> {
                if (textureShader != null) paint.shader = textureShader else paint.color = primary
                canvas.drawRoundRect(-s * 0.37f, -s * 0.08f, s * 0.37f, s * 0.56f, s * 0.14f, s * 0.14f, paint)
                paint.shader = null
                val shirt = Path().apply {
                    moveTo(-s * 0.16f, -s * 0.08f)
                    lineTo(s * 0.16f, -s * 0.08f)
                    lineTo(0f, s * 0.28f)
                    close()
                }
                paint.color = Color.WHITE
                canvas.drawPath(shirt, paint)
                val tie = Path().apply {
                    moveTo(-s * 0.045f, -s * 0.04f)
                    lineTo(s * 0.045f, -s * 0.04f)
                    lineTo(s * 0.06f, s * 0.30f)
                    lineTo(0f, s * 0.40f)
                    lineTo(-s * 0.06f, s * 0.30f)
                    close()
                }
                paint.color = secondary
                canvas.drawPath(tie, paint)
            }
            ClothingStyle.HOODIE -> {
                if (textureShader != null) paint.shader = textureShader else paint.color = primary
                canvas.drawRoundRect(-s * 0.40f, -s * 0.10f, s * 0.40f, s * 0.58f, s * 0.22f, s * 0.22f, paint)
                paint.shader = null
                paint.color = secondary
                canvas.drawRoundRect(-s * 0.28f, -s * 0.13f, s * 0.28f, s * 0.02f, s * 0.07f, s * 0.07f, paint)
                paint.strokeWidth = s * 0.03f
                canvas.drawLine(-s * 0.09f, s * 0.02f, -s * 0.09f, s * 0.22f, paint)
                canvas.drawLine(s * 0.09f, s * 0.02f, s * 0.09f, s * 0.22f, paint)
                paint.color = Color.argb(65, 0, 0, 0)
                canvas.drawRoundRect(-s * 0.24f, s * 0.32f, s * 0.24f, s * 0.50f, s * 0.06f, s * 0.06f, paint)
            }
            ClothingStyle.SCHOOL -> {
                if (textureShader != null) paint.shader = textureShader else paint.color = Color.WHITE
                canvas.drawRoundRect(-s * 0.36f, -s * 0.08f, s * 0.36f, s * 0.56f, s * 0.14f, s * 0.14f, paint)
                paint.shader = null
                paint.color = primary
                canvas.drawRect(-s * 0.36f, s * 0.36f, s * 0.36f, s * 0.56f, paint)
                val tie = Path().apply {
                    moveTo(-s * 0.05f, -s * 0.08f)
                    lineTo(s * 0.05f, -s * 0.08f)
                    lineTo(s * 0.07f, s * 0.28f)
                    lineTo(0f, s * 0.36f)
                    lineTo(-s * 0.07f, s * 0.28f)
                    close()
                }
                paint.color = secondary
                canvas.drawPath(tie, paint)
            }
            ClothingStyle.ARMOR -> {
                if (textureShader != null) paint.shader = textureShader else paint.color = primary
                canvas.drawRoundRect(-s * 0.40f, -s * 0.08f, s * 0.40f, s * 0.58f, s * 0.10f, s * 0.10f, paint)
                paint.shader = null
                paint.color = secondary
                canvas.drawCircle(-s * 0.36f, s * 0.02f, s * 0.13f, paint)
                canvas.drawCircle(s * 0.36f, s * 0.02f, s * 0.13f, paint)
                canvas.drawRoundRect(-s * 0.20f, s * 0.10f, s * 0.20f, s * 0.30f, s * 0.05f, s * 0.05f, paint)
            }
            ClothingStyle.CASUAL -> {
                if (textureShader != null) paint.shader = textureShader else paint.color = primary
                canvas.drawRoundRect(-s * 0.36f, -s * 0.08f, s * 0.36f, s * 0.58f, s * 0.18f, s * 0.18f, paint)
                paint.shader = null
                paint.color = secondary
                canvas.drawRoundRect(-s * 0.32f, -s * 0.08f, s * 0.32f, s * 0.06f, s * 0.05f, s * 0.05f, paint)
            }
        }
        canvas.restore()

        // Overlay vector fabric pattern, trim border, waist belt, and chest emblem
        CostumeTextureHelper.drawPatternOverlay(canvas, bodyBounds, costume.pattern, costume.patternOpacity, secondary, paint)
        CostumeTextureHelper.drawTrimOverlay(canvas, bodyBounds, costume.trimStyle, secondary, paint)
        if (costume.beltEnabled) {
            paint.color = Color.parseColor("#1E293B")
            canvas.drawRect(-halfW * 1.02f, s * 0.36f, halfW * 1.02f, s * 0.45f, paint)
            paint.color = Color.parseColor("#FBBF24")
            canvas.drawRoundRect(-s * 0.09f, s * 0.35f, s * 0.09f, s * 0.46f, 4f, 4f, paint)
        }
        val emblemColor = parseHex(costume.emblemColorHex, secondary)
        CostumeTextureHelper.drawEmblem(canvas, 0f, s * 0.18f, s * 0.12f, costume.emblemStyle, emblemColor, paint)
    }

    private fun drawHairStyle(
        canvas: Canvas,
        s: Float,
        style: HairStyle,
        hairColor: Int,
        accentColor: Int,
        paint: Paint
    ) {
        paint.color = hairColor
        when (style) {
            HairStyle.SHORT -> {
                canvas.drawArc(-s * 0.32f, -s * 0.68f, s * 0.32f, -s * 0.04f, 180f, 180f, true, paint)
            }
            HairStyle.CURLY -> {
                canvas.drawArc(-s * 0.32f, -s * 0.68f, s * 0.32f, -s * 0.06f, 180f, 180f, true, paint)
                val puffs = floatArrayOf(-0.24f, -0.10f, 0.05f, 0.20f)
                puffs.forEach { px ->
                    canvas.drawCircle(s * px, -s * 0.56f, s * 0.14f, paint)
                }
            }
            HairStyle.LONG -> {
                canvas.drawArc(-s * 0.33f, -s * 0.69f, s * 0.33f, -s * 0.08f, 180f, 180f, true, paint)
            }
            HairStyle.SPIKY -> {
                canvas.drawArc(-s * 0.32f, -s * 0.66f, s * 0.32f, -s * 0.06f, 180f, 180f, true, paint)
                val spikes = Path().apply {
                    moveTo(-s * 0.30f, -s * 0.48f)
                    lineTo(-s * 0.18f, -s * 0.78f)
                    lineTo(-s * 0.04f, -s * 0.56f)
                    lineTo(s * 0.04f, -s * 0.84f)
                    lineTo(s * 0.18f, -s * 0.56f)
                    lineTo(s * 0.30f, -s * 0.74f)
                    lineTo(s * 0.30f, -s * 0.44f)
                    close()
                }
                canvas.drawPath(spikes, paint)
            }
            HairStyle.BUN -> {
                canvas.drawArc(-s * 0.32f, -s * 0.68f, s * 0.32f, -s * 0.06f, 180f, 180f, true, paint)
                canvas.drawCircle(0f, -s * 0.72f, s * 0.16f, paint)
                paint.color = accentColor
                canvas.drawRoundRect(-s * 0.14f, -s * 0.64f, s * 0.14f, -s * 0.58f, 8f, 8f, paint)
            }
            HairStyle.CAP -> {
                paint.color = accentColor
                canvas.drawArc(-s * 0.34f, -s * 0.70f, s * 0.34f, -s * 0.14f, 180f, 180f, true, paint)
                canvas.drawRoundRect(-s * 0.40f, -s * 0.46f, s * 0.46f, -s * 0.38f, 12f, 12f, paint)
            }
        }
    }

    private fun drawHeadAccessory(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        accessory: AccessoryStyle,
        accentColor: Int,
        paint: Paint
    ) {
        when (accessory) {
            AccessoryStyle.GLASSES -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = r * 0.09f
                paint.color = Color.parseColor("#E2E8F0")
                canvas.drawCircle(cx - r * 0.34f, cy - r * 0.06f, r * 0.24f, paint)
                canvas.drawCircle(cx + r * 0.34f, cy - r * 0.06f, r * 0.24f, paint)
                canvas.drawLine(cx - r * 0.10f, cy - r * 0.06f, cx + r * 0.10f, cy - r * 0.06f, paint)
                paint.style = Paint.Style.FILL
            }
            AccessoryStyle.CROWN -> {
                paint.color = Color.parseColor("#FBBF24")
                val crown = Path().apply {
                    moveTo(cx - r * 0.62f, cy - r * 0.85f)
                    lineTo(cx - r * 0.62f, cy - r * 1.38f)
                    lineTo(cx - r * 0.24f, cy - r * 1.05f)
                    lineTo(cx, cy - r * 1.52f)
                    lineTo(cx + r * 0.24f, cy - r * 1.05f)
                    lineTo(cx + r * 0.62f, cy - r * 1.38f)
                    lineTo(cx + r * 0.62f, cy - r * 0.85f)
                    close()
                }
                canvas.drawPath(crown, paint)
            }
            AccessoryStyle.HEADPHONES -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = r * 0.14f
                paint.color = accentColor
                canvas.drawArc(cx - r * 1.08f, cy - r * 1.15f, cx + r * 1.08f, cy + r * 0.55f, 185f, 170f, false, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#0F172A")
                canvas.drawRoundRect(cx - r * 1.22f, cy - r * 0.28f, cx - r * 0.86f, cy + r * 0.28f, 14f, 14f, paint)
                canvas.drawRoundRect(cx + r * 0.86f, cy - r * 0.28f, cx + r * 1.22f, cy + r * 0.28f, 14f, 14f, paint)
            }
            AccessoryStyle.BINDHI -> {
                paint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(cx, cy - r * 0.36f, r * 0.10f, paint)
            }
            AccessoryStyle.SCARF, AccessoryStyle.NONE -> {}
        }
    }

    private fun drawFace(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        emotion: EmotionType,
        isTalking: Boolean,
        timeSec: Float,
        paint: Paint,
        glowingEyes: Boolean = false,
        voiceAmplitude: Float = -1f
    ) {
        val eyeColor = if (glowingEyes) Color.parseColor("#22D3EE") else Color.parseColor("#0F172A")
        val blink = ((timeSec % 3.6f) > 3.45f)
        paint.color = eyeColor

        // Expressive eyebrows
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.10f
        paint.strokeCap = Paint.Cap.ROUND
        when (emotion) {
            EmotionType.ANGRY -> {
                canvas.drawLine(cx - r * 0.52f, cy - r * 0.44f, cx - r * 0.18f, cy - r * 0.30f, paint)
                canvas.drawLine(cx + r * 0.52f, cy - r * 0.44f, cx + r * 0.18f, cy - r * 0.30f, paint)
            }
            EmotionType.SAD -> {
                canvas.drawLine(cx - r * 0.52f, cy - r * 0.30f, cx - r * 0.18f, cy - r * 0.44f, paint)
                canvas.drawLine(cx + r * 0.52f, cy - r * 0.30f, cx + r * 0.18f, cy - r * 0.44f, paint)
            }
            EmotionType.EXCITED, EmotionType.TENSE -> {
                canvas.drawLine(cx - r * 0.50f, cy - r * 0.48f, cx - r * 0.18f, cy - r * 0.48f, paint)
                canvas.drawLine(cx + r * 0.18f, cy - r * 0.48f, cx + r * 0.50f, cy - r * 0.48f, paint)
            }
            EmotionType.MYSTERY -> {
                canvas.drawLine(cx - r * 0.50f, cy - r * 0.36f, cx - r * 0.18f, cy - r * 0.36f, paint)
                canvas.drawLine(cx + r * 0.18f, cy - r * 0.50f, cx + r * 0.50f, cy - r * 0.38f, paint)
            }
            EmotionType.JOY -> {
                canvas.drawArc(RectF(cx - r * 0.52f, cy - r * 0.54f, cx - r * 0.18f, cy - r * 0.30f), 200f, 140f, false, paint)
                canvas.drawArc(RectF(cx + r * 0.18f, cy - r * 0.54f, cx + r * 0.52f, cy - r * 0.30f), 200f, 140f, false, paint)
            }
            EmotionType.CALM -> {
                canvas.drawLine(cx - r * 0.46f, cy - r * 0.38f, cx - r * 0.20f, cy - r * 0.38f, paint)
                canvas.drawLine(cx + r * 0.20f, cy - r * 0.38f, cx + r * 0.46f, cy - r * 0.38f, paint)
            }
        }
        paint.style = Paint.Style.FILL

        if (blink) {
            paint.strokeWidth = r * 0.14f
            canvas.drawLine(cx - r * 0.5f, cy - r * 0.15f, cx - r * 0.2f, cy - r * 0.15f, paint)
            canvas.drawLine(cx + r * 0.2f, cy - r * 0.15f, cx + r * 0.5f, cy - r * 0.15f, paint)
        } else {
            val eyeR = if (emotion == EmotionType.EXCITED) r * 0.17f else r * 0.14f
            canvas.drawCircle(cx - r * 0.34f, cy - r * 0.15f, eyeR, paint)
            canvas.drawCircle(cx + r * 0.34f, cy - r * 0.15f, eyeR, paint)
            if (!glowingEyes) {
                paint.color = Color.WHITE
                canvas.drawCircle(cx - r * 0.38f, cy - r * 0.19f, eyeR * 0.32f, paint)
                canvas.drawCircle(cx + r * 0.30f, cy - r * 0.19f, eyeR * 0.32f, paint)
                paint.color = eyeColor
            }
        }

        // Subtle rosy cheeks on Joy / Excited
        if (!glowingEyes && (emotion == EmotionType.JOY || emotion == EmotionType.EXCITED)) {
            paint.color = Color.argb(65, 244, 63, 94)
            canvas.drawCircle(cx - r * 0.56f, cy + r * 0.10f, r * 0.14f, paint)
            canvas.drawCircle(cx + r * 0.56f, cy + r * 0.10f, r * 0.14f, paint)
            paint.color = eyeColor
        }

        // Audio-synced lip-sync mouth
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.13f
        paint.strokeCap = Paint.Cap.ROUND
        val mouthOpen = when {
            voiceAmplitude >= 0f -> voiceAmplitude.coerceIn(0f, 1f) * r * 0.34f
            isTalking -> (abs(sin(timeSec * 14f)) * 0.65f + abs(sin(timeSec * 23f)) * 0.35f) * r * 0.28f
            else -> 0f
        }
        if (mouthOpen > r * 0.08f) {
            paint.style = Paint.Style.FILL
            paint.color = if (glowingEyes) Color.parseColor("#22D3EE") else Color.parseColor("#7F1D1D")
            canvas.drawOval(cx - r * 0.22f, cy + r * 0.18f, cx + r * 0.22f, cy + r * 0.18f + mouthOpen, paint)
            // Subtle tongue/tooth highlight inside open mouth
            if (mouthOpen > r * 0.16f && !glowingEyes) {
                paint.color = Color.parseColor("#FCA5A5")
                canvas.drawOval(
                    cx - r * 0.12f,
                    cy + r * 0.18f + mouthOpen * 0.55f,
                    cx + r * 0.12f,
                    cy + r * 0.18f + mouthOpen * 0.92f,
                    paint
                )
            }
            paint.color = eyeColor
        } else {
            val rect = RectF(cx - r * 0.28f, cy + r * 0.06f, cx + r * 0.28f, cy + r * 0.44f)
            when (emotion) {
                EmotionType.JOY -> canvas.drawArc(rect, 15f, 150f, false, paint)
                EmotionType.EXCITED -> {
                    paint.style = Paint.Style.FILL
                    canvas.drawArc(rect, 0f, 180f, true, paint)
                }
                EmotionType.SAD, EmotionType.ANGRY -> canvas.drawArc(
                    RectF(cx - r * 0.28f, cy + r * 0.28f, cx + r * 0.28f, cy + r * 0.62f),
                    195f, 150f, false, paint
                )
                EmotionType.TENSE -> {
                    paint.style = Paint.Style.FILL
                    canvas.drawOval(cx - r * 0.16f, cy + r * 0.18f, cx + r * 0.16f, cy + r * 0.36f, paint)
                }
                EmotionType.MYSTERY -> {
                    canvas.drawLine(cx - r * 0.20f, cy + r * 0.28f, cx + r * 0.20f, cy + r * 0.18f, paint)
                }
                EmotionType.CALM -> canvas.drawLine(cx - r * 0.22f, cy + r * 0.26f, cx + r * 0.22f, cy + r * 0.26f, paint)
            }
        }
        paint.style = Paint.Style.FILL
    }

    internal fun drawEmotionFxBubble(
        canvas: Canvas,
        baseSize: Float,
        emotion: EmotionType,
        isSpeaking: Boolean,
        timeSec: Float,
        index: Int,
        paint: Paint
    ) {
        val bob = sin(timeSec * 4.2f + index * 1.3f) * baseSize * 0.06f
        val fxX = baseSize * 0.56f
        val fxY = -baseSize * 0.92f + bob
        when (emotion) {
            EmotionType.ANGRY -> {
                // Classic anime anger vein mark
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (baseSize * 0.045f).coerceAtLeast(3f)
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.parseColor("#EF4444")
                val r = baseSize * 0.14f
                canvas.drawArc(fxX - r, fxY - r, fxX, fxY, 0f, 90f, false, paint)
                canvas.drawArc(fxX, fxY - r, fxX + r, fxY, 90f, 90f, false, paint)
                canvas.drawArc(fxX - r, fxY, fxX, fxY + r, 270f, 90f, false, paint)
                canvas.drawArc(fxX, fxY, fxX + r, fxY + r, 180f, 90f, false, paint)
                paint.style = Paint.Style.FILL
            }
            EmotionType.TENSE -> {
                // Animated sweat drop
                val dropY = fxY + ((timeSec * 0.8f + index * 0.3f) % 1f) * baseSize * 0.22f
                paint.color = Color.parseColor("#38BDF8")
                val r = baseSize * 0.09f
                val path = Path().apply {
                    moveTo(fxX, dropY - r * 1.4f)
                    quadTo(fxX + r, dropY, fxX, dropY + r)
                    quadTo(fxX - r, dropY, fxX, dropY - r * 1.4f)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            EmotionType.EXCITED, EmotionType.JOY -> {
                // Twin sparkling stars
                paint.color = Color.parseColor("#FDE047")
                val pulse = 0.7f + 0.3f * abs(sin(timeSec * 5f + index))
                val r = baseSize * 0.14f * pulse
                val star = Path().apply {
                    moveTo(fxX, fxY - r)
                    quadTo(fxX, fxY, fxX + r, fxY)
                    quadTo(fxX, fxY, fxX, fxY + r)
                    quadTo(fxX, fxY, fxX - r, fxY)
                    quadTo(fxX, fxY, fxX, fxY - r)
                    close()
                }
                canvas.drawPath(star, paint)
            }
            EmotionType.SAD -> {
                // Falling translucent teardrop
                val dy = ((timeSec * 0.65f + index * 0.2f) % 1f) * baseSize * 0.26f
                paint.color = Color.argb(200, 96, 165, 250)
                canvas.drawCircle(baseSize * 0.22f, -baseSize * 0.56f + dy, baseSize * 0.045f, paint)
            }
            EmotionType.MYSTERY -> {
                paint.color = Color.argb(185, 192, 132, 252)
                canvas.drawCircle(fxX, fxY, baseSize * 0.07f, paint)
                paint.color = Color.argb(140, 34, 211, 238)
                canvas.drawCircle(-fxX * 0.9f, fxY + baseSize * 0.14f - bob * 1.2f, baseSize * 0.05f, paint)
            }
            EmotionType.CALM -> {}
        }

        // Subtle comic speech-bubble indicator dot pulse when character is actively speaking
        if (isSpeaking) {
            val bx = -baseSize * 0.60f
            val by = -baseSize * 0.90f
            paint.color = Color.argb(225, 248, 250, 252)
            canvas.drawRoundRect(
                RectF(bx - baseSize * 0.24f, by - baseSize * 0.14f, bx + baseSize * 0.24f, by + baseSize * 0.14f),
                baseSize * 0.10f, baseSize * 0.10f, paint
            )
            val tail = Path().apply {
                moveTo(bx + baseSize * 0.08f, by + baseSize * 0.12f)
                lineTo(bx + baseSize * 0.22f, by + baseSize * 0.28f)
                lineTo(bx + baseSize * 0.18f, by + baseSize * 0.12f)
                close()
            }
            canvas.drawPath(tail, paint)
            paint.color = Color.parseColor("#0F172A")
            val dotPhase = (timeSec * 5f).toInt() % 3
            for (d in 0 until 3) {
                val r = if (d == dotPhase) baseSize * 0.042f else baseSize * 0.028f
                canvas.drawCircle(bx + (d - 1) * baseSize * 0.11f, by, r, paint)
            }
        }
    }

    private fun drawSceneBadge(
        canvas: Canvas,
        w: Float,
        order: Int,
        title: String,
        emotion: EmotionType,
        paint: Paint
    ) {
        val label = "দৃশ্য $order • ${emotion.labelBn}"
        paint.textSize = (w * 0.028f).coerceIn(18f, 28f)
        paint.typeface = studioTypeface(true)
        paint.textAlign = Paint.Align.LEFT
        val tw = paint.measureText(label)
        val padX = 20f
        val left = 20f
        val top = 20f
        paint.color = Color.argb(170, 11, 13, 20)
        canvas.drawRoundRect(left, top, left + tw + padX * 2f, top + 46f, 22f, 22f, paint)
        paint.color = Color.WHITE
        canvas.drawText(label, left + padX, top + 31f, paint)
    }

    internal fun drawSubtitleBox(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        subtitleSizeSp: Float,
        density: Float,
        paint: Paint,
        style: SubtitleStyle = SubtitleStyle.CLASSIC_PILL,
        progress: Float = 0.5f,
        speakerName: String = ""
    ) {
        if (w <= 4f || h <= 4f || text.isBlank()) return
        val maxTextW = (w * 0.86f).toInt().coerceAtLeast(1)
        val maxFontPx = (w * 0.048f).coerceAtLeast(6f)
        val minFontPx = minOf(18f, maxFontPx)
        val safeSubSp = if (subtitleSizeSp.isFinite()) subtitleSizeSp else 18f
        val safeDensity = if (density.isFinite() && density > 0f) density else 2.5f
        val textSizePx = (safeSubSp * safeDensity * 0.48f).coerceIn(minFontPx, maxFontPx)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = textSizePx
            typeface = studioTypeface(true)
            setShadowLayer(
                if (style == SubtitleStyle.CINEMA_GLOW) 10f else 4f,
                0f,
                if (style == SubtitleStyle.CINEMA_GLOW) 0f else 2f,
                if (style == SubtitleStyle.CINEMA_GLOW) Color.parseColor("#22D3EE") else Color.BLACK
            )
        }

        val styledText: CharSequence = if (style == SubtitleStyle.KARAOKE_POP) {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isNotEmpty()) {
                val safeProgress = progress.coerceIn(0f, 1f)
                val activeCount = ((safeProgress * (words.size + 0.35f)).toInt()).coerceIn(1, words.size)
                val joined = words.joinToString(" ")
                val span = SpannableString(joined)
                var cursor = 0
                words.forEachIndexed { idx, word ->
                    val end = (cursor + word.length).coerceAtMost(joined.length)
                    val color = when {
                        idx < activeCount - 1 -> Color.parseColor("#FDE047")
                        idx == activeCount - 1 -> Color.parseColor("#22D3EE")
                        else -> Color.argb(175, 255, 255, 255)
                    }
                    if (end > cursor) {
                        span.setSpan(ForegroundColorSpan(color), cursor, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        if (idx == activeCount - 1) {
                            span.setSpan(RelativeSizeSpan(1.13f), cursor, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    }
                    cursor = (end + 1).coerceAtMost(joined.length)
                }
                span
            } else text
        } else text

        val layout = runCatching {
            StaticLayout.Builder.obtain(styledText, 0, styledText.length, textPaint, maxTextW)
                .setAlignment(
                    if (style == SubtitleStyle.DRAMA_CARD) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER
                )
                .setMaxLines(3)
                .build()
        }.getOrElse {
            StaticLayout.Builder.obtain(text, 0, text.length, textPaint, maxTextW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(3)
                .build()
        }

        val boxW = maxTextW + 38f
        val hasDramaBadge = style == SubtitleStyle.DRAMA_CARD && speakerName.isNotBlank()
        val extraTop = if (hasDramaBadge) 8f else 0f
        val extraBottom = if (style == SubtitleStyle.KARAOKE_POP) 8f else 0f
        val boxH = layout.height + 28f + extraTop + extraBottom
        val left = (w - boxW) / 2f
        val top = h - boxH - h * 0.06f

        when (style) {
            SubtitleStyle.CLASSIC_PILL -> {
                paint.color = Color.argb(190, 8, 10, 18)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 18f, 18f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = Color.argb(95, 34, 211, 238)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 18f, 18f, paint)
                paint.style = Paint.Style.FILL
            }
            SubtitleStyle.CINEMA_GLOW -> {
                paint.shader = LinearGradient(
                    0f, top - 24f, 0f, h,
                    intArrayOf(Color.TRANSPARENT, Color.argb(195, 6, 8, 14), Color.argb(230, 6, 8, 14)),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, top - 24f, w, h, paint)
                paint.shader = null
            }
            SubtitleStyle.KARAOKE_POP -> {
                paint.color = Color.argb(220, 10, 14, 28)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 22f, 22f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = Color.argb(175, 245, 158, 11)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 22f, 22f, paint)
                paint.style = Paint.Style.FILL
                // Animated karaoke progress ribbon
                val barLeft = left + 18f
                val barRight = left + boxW - 18f
                val barY = top + boxH - 9f
                paint.color = Color.argb(70, 255, 255, 255)
                canvas.drawRoundRect(barLeft, barY, barRight, barY + 4f, 2f, 2f, paint)
                val fillW = ((barRight - barLeft) * progress.coerceIn(0.02f, 1f)).coerceAtLeast(6f)
                paint.shader = LinearGradient(
                    barLeft, barY, barLeft + fillW, barY,
                    intArrayOf(Color.parseColor("#F59E0B"), Color.parseColor("#22D3EE")),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(barLeft, barY, barLeft + fillW, barY + 4f, 2f, 2f, paint)
                paint.shader = null
            }
            SubtitleStyle.DRAMA_CARD -> {
                paint.color = Color.argb(228, 15, 18, 30)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 14f, 14f, paint)
                // Bold vertical accent stripe
                paint.color = Color.parseColor("#A855F7")
                canvas.drawRoundRect(left, top + 6f, left + 8f, top + boxH - 6f, 4f, 4f, paint)
                // Floating speaker badge pill
                if (hasDramaBadge) {
                    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = (textSizePx * 0.72f).coerceIn(13f, 26f)
                        typeface = studioTypeface(true)
                    }
                    val badgeText = speakerName.trim().take(18)
                    val bw = badgePaint.measureText(badgeText) + 24f
                    val bh = badgePaint.textSize + 12f
                    val bLeft = left + 16f
                    val bTop = top - bh * 0.58f
                    paint.color = Color.parseColor("#A855F7")
                    canvas.drawRoundRect(bLeft, bTop, bLeft + bw, bTop + bh, bh / 2f, bh / 2f, paint)
                    canvas.drawText(badgeText, bLeft + 12f, bTop + bh * 0.72f, badgePaint)
                }
            }
        }

        canvas.save()
        try {
            canvas.translate((w - maxTextW) / 2f + if (style == SubtitleStyle.DRAMA_CARD) 8f else 0f, top + 14f + extraTop / 2f)
            layout.draw(canvas)
        } finally {
            canvas.restore()
        }
    }
}
