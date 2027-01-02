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
import com.example.data.model.ActionOverlayEffect
import com.example.data.model.BackgroundLifeEffect
import com.example.data.model.BackgroundTheme
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterAuraEffect
import com.example.data.model.CharacterEntryStyle
import com.example.data.model.CharacterShape
import com.example.data.model.CinemaFilter
import com.example.data.model.ClothingStyle
import com.example.data.model.CustomCostumeConfig
import com.example.data.model.EmojiRainEffect
import com.example.data.model.EmotionType
import com.example.data.model.EyeGazeDirection
import com.example.data.model.FacialHairStyle
import com.example.data.model.FestiveDecorEffect
import com.example.data.model.FootwearStyle
import com.example.data.model.FrameOverlay
import com.example.data.model.HairStyle
import com.example.data.model.HeldProp
import com.example.data.model.ImpactEffect
import com.example.data.model.LightRayEffect
import com.example.data.model.PropType
import com.example.data.model.SpeechBubbleStyle
import com.example.data.model.ReactionSticker
import com.example.data.model.RigJoint
import com.example.data.model.SceneCharacter
import com.example.data.model.SceneSpec
import com.example.data.model.SubtitlePosition
import com.example.data.model.SubtitleStyle
import com.example.data.model.TimeOfDay
import com.example.data.model.TraditionalDetail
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
        voiceAmplitude: Float = -1f,
        sceneIndex: Int = 0,
        totalScenes: Int = 0
    ) {
        if (width <= 1f || height <= 1f) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val clampedProgress = progress.coerceIn(0f, 1f)
        val effTime = timeSec * scene.playbackSpeed.coerceIn(0.55f, 1.6f)

        // Camera transformation (CameraAngle framing + optional auto multi-shot rhythm + CameraMove motion)
        val angle = if (scene.autoShotRhythm) {
            when {
                clampedProgress < 0.34f -> CameraAngle.WIDE_ESTABLISHING
                clampedProgress < 0.68f -> CameraAngle.MEDIUM_SHOT
                else -> CameraAngle.CLOSE_UP
            }
        } else scene.cameraAngle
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
        val speakerZoom = if (speakerChar != null) {
            val baseBoost = if (scene.autoSpeakerFocus) 0.22f else 0.09f
            1.0f + baseBoost * focusEase + liveVoiceBoost
        } else 1.0f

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

        val impactZoom = if (scene.impactEffect == ImpactEffect.DRAMATIC_ZOOM) {
            1.0f + sin(clampedProgress * PI).toFloat() * 0.16f
        } else 1.0f
        val shakeX = if (scene.impactEffect == ImpactEffect.CAMERA_SHAKE) {
            sin(timeSec * 46f) * width * 0.012f
        } else 0f
        val shakeY = if (scene.impactEffect == ImpactEffect.CAMERA_SHAKE) {
            cos(timeSec * 52f) * height * 0.010f
        } else 0f

        // Apply camera + transition + impact FX
        canvas.save()
        canvas.translate(width / 2f + camTx + slideOffset + shakeX, height / 2f + camTy + shakeY)
        if (angle.tiltDeg != 0f) {
            canvas.rotate(angle.tiltDeg)
        }
        canvas.scale(camScale * zoomEntry * impactZoom, camScale * zoomEntry * impactZoom)
        canvas.translate(-width / 2f, -height / 2f)

        // 1. Background (uploaded photo or procedural theme) with optional Depth-of-Field blur
        val blur = scene.bgBlurLevel.coerceIn(0f, 1f)
        if (blur > 0.05f && width > 16f && height > 16f) {
            val factor = (2.0f + blur * 8.0f).coerceIn(2f, 10f)
            val bw = (width / factor).toInt().coerceAtLeast(16)
            val bh = (height / factor).toInt().coerceAtLeast(16)
            val tiny = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            val tc = Canvas(tiny)
            if (uploadedBitmap != null && !uploadedBitmap.isRecycled) {
                drawCoverBitmap(tc, uploadedBitmap, bw.toFloat(), bh.toFloat(), paint)
            } else {
                drawThemedBackground(tc, bw.toFloat(), bh.toFloat(), scene.backgroundTheme, scene.accentColorHex, timeSec, paint)
            }
            val filterPrev = paint.isFilterBitmap
            paint.isFilterBitmap = true
            canvas.drawBitmap(tiny, null, RectF(0f, 0f, width, height), paint)
            paint.isFilterBitmap = filterPrev
            tiny.recycle()
            if (uploadedBitmap != null && !uploadedBitmap.isRecycled) {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, height,
                    intArrayOf(0x33000000, 0x11000000, 0x99000000.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, paint)
                paint.shader = null
            }
        } else if (uploadedBitmap != null && !uploadedBitmap.isRecycled) {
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

        // 2.5 Scene Props (movable & scalable Bangladeshi/classic props)
        if (scene.prop != PropType.NONE) {
            drawSceneProp2D(
                canvas = canvas,
                w = width,
                h = height,
                prop = scene.prop,
                timeSec = timeSec,
                paint = paint,
                propX = scene.propX,
                propY = scene.propY,
                propScale = scene.propScale
            )
        }

        // 2.8 Living Background Animation (Birds, Rickshaw, Boat, Swaying Trees)
        if (scene.backgroundLife != BackgroundLifeEffect.NONE) {
            drawBackgroundLife(canvas, width, height, scene.backgroundLife, timeSec, paint)
        }

        // 2.85 Bangladeshi Festive & Seasonal Decor Overlay
        if (scene.festiveDecor != FestiveDecorEffect.NONE) {
            drawFestiveDecor(canvas, width, height, scene.festiveDecor, timeSec, paint)
        }

        // 2.9 Dual Face-Off VS Frame Divider
        if (scene.dualFaceOffMode) {
            drawDualFaceOffFrame(canvas, width, height, paint)
        }

        // 3. Cartoon Characters sorted by zOrder, with flip, speaker spotlight ring & audio-synced lip-sync
        val activeSpeaker = scene.speakerName.trim()
        val orderedChars = scene.characters.withIndex().sortedBy { it.value.zOrder }
        val activeSpeakerChar = if (activeSpeaker.isNotBlank() && scene.characters.size >= 2) {
            scene.characters.firstOrNull { it.name.trim().equals(activeSpeaker, ignoreCase = true) }
        } else null
        val activeSpeakerX = activeSpeakerChar?.let { ch ->
            if (ch.endX != null) ch.x + (ch.endX - ch.x) * clampedProgress else ch.x
        }
        var stickerAnchorX = width * 0.58f
        var stickerAnchorY = height * 0.36f
        orderedChars.forEach { (idx, character) ->
            val isSpeaker = activeSpeaker.isBlank() ||
                character.name.trim().equals(activeSpeaker, ignoreCase = true) ||
                scene.characters.size == 1
            val movedChar = if (character.endX != null || character.endY != null) {
                val tx = character.endX?.let { character.x + (it - character.x) * clampedProgress } ?: character.x
                val ty = character.endY?.let { character.y + (it - character.y) * clampedProgress } ?: character.y
                character.copy(x = tx, y = ty)
            } else character
            if (isSpeaker) {
                val safeScale = if (movedChar.scale.isFinite()) movedChar.scale.coerceIn(0.2f, 2.5f) else 1.0f
                stickerAnchorX = (movedChar.x * width + width * 0.085f * safeScale).coerceIn(width * 0.1f, width * 0.9f)
                stickerAnchorY = (movedChar.y * height - height * 0.18f * safeScale).coerceIn(height * 0.12f, height * 0.72f)
            }
            if (isSpeaker && activeSpeaker.isNotBlank() && scene.characters.size >= 2) {
                val safeScale = if (movedChar.scale.isFinite()) movedChar.scale.coerceIn(0.2f, 2.5f) else 1.0f
                val pulse = 0.72f + 0.28f * sin(timeSec * 5.2f)
                val ringCx = movedChar.x * width
                val ringCy = movedChar.y * height + height * 0.145f * safeScale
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
            // Rim-Light Halo & Soft Floor Reflection
            if (scene.characterRimLight) {
                val safeSc = if (movedChar.scale.isFinite()) movedChar.scale.coerceIn(0.2f, 2.5f) else 1.0f
                val hCx = movedChar.x * width
                val hCy = movedChar.y * height - height * 0.04f * safeSc
                val hR = (minOf(width, height) * 0.19f * safeSc).coerceAtLeast(10f)
                paint.style = Paint.Style.FILL
                paint.shader = RadialGradient(
                    hCx, hCy, hR,
                    intArrayOf(Color.argb(95, 254, 240, 138), Color.argb(40, 34, 211, 238), Color.argb(0, 34, 211, 238)),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawCircle(hCx, hCy, hR, paint)
                paint.shader = null
                val reflY = movedChar.y * height + height * 0.16f * safeSc
                paint.color = Color.argb(52, 226, 232, 240)
                canvas.drawOval(hCx - hR * 0.42f, reflY - hR * 0.10f, hCx + hR * 0.42f, reflY + hR * 0.10f, paint)
            }
            // Entry / Exit Motion Animation
            val entryT = (clampedProgress / 0.28f).coerceIn(0f, 1f)
            val entryEase = 1f - (1f - entryT) * (1f - entryT)
            val exitT = ((clampedProgress - 0.72f) / 0.28f).coerceIn(0f, 1f)
            val entryDx = when (movedChar.entryStyle) {
                CharacterEntryStyle.SLIDE_LEFT -> -(1f - entryEase) * width * 0.55f
                CharacterEntryStyle.SLIDE_RIGHT -> (1f - entryEase) * width * 0.55f
                CharacterEntryStyle.WALK_OUT_RIGHT -> exitT * exitT * width * 0.60f
                else -> 0f
            }
            val entryScale = if (movedChar.entryStyle == CharacterEntryStyle.ZOOM_POP) {
                (0.2f + 0.8f * entryEase).coerceIn(0.2f, 1.0f)
            } else 1f
            canvas.save()
            if (entryDx != 0f) canvas.translate(entryDx, 0f)
            if (entryScale != 1f) canvas.scale(entryScale, entryScale, movedChar.x * width, movedChar.y * height)
            if (movedChar.facingLeft) {
                val flipCx = movedChar.x * width
                canvas.scale(-1f, 1f, flipCx, movedChar.y * height)
            }
            drawCharacter2D(
                canvas = canvas,
                w = width,
                h = height,
                c = movedChar,
                index = idx,
                timeSec = effTime,
                paint = paint,
                voiceAmplitude = charAmp,
                autoMicroMotion = scene.autoMicroMotion,
                footstepDustEnabled = scene.footstepDustEnabled,
                autoLookAtSpeaker = scene.autoLookAtSpeaker,
                listenerNodEnabled = scene.listenerNodEnabled,
                breezeMotionEnabled = scene.breezeMotionEnabled,
                speakerX = activeSpeakerX,
                isActiveSpeaker = isSpeaker,
                timeOfDay = scene.timeOfDay
            )
            canvas.restore()
        }

        // 3.2 Animated Reaction Sticker near speaker's head
        if (scene.reactionSticker != ReactionSticker.NONE) {
            val popT = (clampedProgress / 0.14f).coerceIn(0f, 1f)
            val popScale = (0.4f + 0.6f * sin(popT * PI * 0.65).toFloat() * 1.15f).coerceIn(0.4f, 1.25f)
            val bobY = sin(timeSec * 4.5f) * height * 0.012f
            val r = (minOf(width, height) * 0.056f).coerceIn(18f, 52f)
            canvas.save()
            canvas.translate(stickerAnchorX, stickerAnchorY + bobY)
            canvas.scale(popScale, popScale)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(228, 255, 255, 255)
            canvas.drawCircle(0f, 0f, r, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            paint.color = Color.parseColor("#F59E0B")
            canvas.drawCircle(0f, 0f, r, paint)
            paint.style = Paint.Style.FILL
            val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = r * 1.15f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(scene.reactionSticker.emoji, 0f, r * 0.42f, emojiPaint)
            canvas.restore()
        }

        // 3.5 Weather particles & cinematic mood lighting vignette
        drawWeatherAndLighting(
            canvas = canvas,
            w = width,
            h = height,
            weather = scene.weatherEffect,
            emotion = scene.emotion,
            timeSec = timeSec,
            paint = paint,
            intensity = scene.weatherIntensity
        )

        // 3.55 Cinematic Light Rays & Lens Flare
        if (scene.lightRayEffect != LightRayEffect.NONE) {
            drawLightRays(canvas, width, height, scene.lightRayEffect, timeSec, paint)
        }

        // 3.6 Time-of-Day Lighting Preset Overlay
        drawTimeOfDayLighting(canvas, width, height, scene.timeOfDay, paint)

        canvas.restore()

        // 3.7 Dramatic Impact FX Overlays (Lightning Flash & Anime Speed Lines)
        if (scene.impactEffect == ImpactEffect.LIGHTNING_FLASH) {
            val flashPulse = sin(timeSec * 15f)
            if (flashPulse > 0.82f) {
                val flashAlpha = ((flashPulse - 0.82f) / 0.18f * 185f).toInt().coerceIn(0, 195)
                paint.color = Color.argb(flashAlpha, 240, 249, 255)
                canvas.drawRect(0f, 0f, width, height, paint)
            }
        } else if (scene.impactEffect == ImpactEffect.SPEED_LINES) {
            val cx = width / 2f
            val cy = height / 2f
            val maxR = maxOf(width, height) * 0.78f
            paint.color = Color.argb(125, 255, 255, 255)
            paint.strokeWidth = (minOf(width, height) * 0.0045f).coerceIn(2f, 5f)
            for (i in 0 until 24) {
                val ang = (i * 15f + timeSec * 110f) * (PI / 180.0)
                val rIn = maxR * (0.48f + (i % 3) * 0.06f)
                canvas.drawLine(
                    cx + cos(ang).toFloat() * rIn,
                    cy + sin(ang).toFloat() * rIn,
                    cx + cos(ang).toFloat() * maxR,
                    cy + sin(ang).toFloat() * maxR,
                    paint
                )
            }
        }

        // 4. Fade overlay
        if (entryAlpha < 1f) {
            paint.color = Color.argb(((1f - entryAlpha) * 255).toInt(), 11, 13, 20)
            canvas.drawRect(0f, 0f, width, height, paint)
        }

        // 4.2 Split-Screen Phone Call Drama Frame
        if (scene.splitScreenPhoneMode) {
            drawSplitScreenPhoneFrame(canvas, width, height, timeSec, paint)
        }

        // 4.4 Cinematic Frame Overlays (Vignette, Vintage Flashback, Film Grain, Soft Gold Border)
        if (scene.frameOverlay != FrameOverlay.NONE) {
            drawFrameOverlay(canvas, width, height, scene.frameOverlay, timeSec, paint)
        }

        // 5. Scene title badge (top-left, subtle cinema HUD)
        drawSceneBadge(canvas, width, scene.order, scene.title, scene.emotion, paint)

        // 5.2 Animated Lower-Third / Location Banner
        if (scene.locationBanner.isNotBlank()) {
            drawLocationBanner(canvas, width, height, scene.locationBanner, clampedProgress, paint)
        }

        // 5.5 Comic Speech Bubble above active speaker when toggled on
        val bubbleText = scene.dialogue.ifBlank { scene.narration }.trim()
        if (scene.showSpeechBubble && bubbleText.isNotEmpty() && scene.characters.isNotEmpty()) {
            val sp = scene.characters.firstOrNull {
                scene.speakerName.isNotBlank() && it.name.trim().equals(scene.speakerName.trim(), ignoreCase = true)
            } ?: scene.characters.first()
            drawComicSpeechBubble2D(
                canvas = canvas,
                w = width,
                h = height,
                anchorX = sp.x * width,
                anchorY = (sp.y * height - minOf(width, height) * 0.14f * sp.scale).coerceAtLeast(height * 0.16f),
                text = bubbleText.take(86),
                paint = paint,
                bubbleStyle = scene.speechBubbleStyle
            )
        }

        // 6. Animated Bengali Subtitles
        if (showSubtitle && scene.showSubtitle && !scene.showSpeechBubble) {
            val subtitleText = buildString {
                if (scene.dialogue.isNotBlank()) {
                    if (scene.speakerName.isNotBlank()) append("${scene.speakerName}: ")
                    append(scene.dialogue)
                } else {
                    append(scene.narration)
                }
            }.trim().let { base ->
                if (scene.autoEmojiSubtitle && base.isNotEmpty()) "$base ${emotionEmoji(scene.emotion)}" else base
            }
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
                    speakerName = scene.speakerName,
                    textColorHex = scene.subtitleColorHex,
                    position = scene.subtitlePosition,
                    bgOpacity = scene.subtitleBgOpacity,
                    outlineEnabled = scene.subtitleOutlineEnabled
                )
            }
        }

        // 6.5 Scrolling Breaking News Ticker
        if (scene.breakingTickerText.isNotBlank()) {
            drawBreakingNewsTicker(canvas, width, height, scene.breakingTickerText, timeSec, paint)
        }

        // 6.8 Floating Twist / Callout Pop-up Title
        if (scene.floatingCalloutText.isNotBlank()) {
            drawFloatingCalloutTitle(canvas, width, height, scene.floatingCalloutText, clampedProgress, paint)
        }

        // 6.85 Action Speed Lines / Screen Flash / Shock Burst
        if (scene.actionOverlay != ActionOverlayEffect.NONE) {
            drawActionOverlay(canvas, width, height, scene.actionOverlay, timeSec, paint)
        }

        // 6.88 Thought Bubble Flashback
        if (scene.thoughtBubbleText.isNotBlank()) {
            drawThoughtBubble(canvas, width, height, scene.thoughtBubbleText, stickerAnchorX, stickerAnchorY, clampedProgress, timeSec, paint)
        }

        // 6.9 Hook Badge & 3-2-1 Opening Countdown
        if (scene.hookBadgeText.isNotBlank() || scene.hookCountdownEnabled) {
            drawHookAndCountdown(canvas, width, height, scene.hookBadgeText, scene.hookCountdownEnabled, clampedProgress, paint)
        }

        // 7. Animated Time-Jump / Chapter Divider Card (opening 0.0 -> 0.42 of scene)
        if (scene.timeJumpCardText.isNotBlank() && clampedProgress < 0.44f) {
            drawTimeJumpCard(canvas, width, height, scene.timeJumpCardText, clampedProgress / 0.44f, paint)
        }

        // 7.5 Custom Rubber Stamp / Badge Overlay (top-right)
        if (scene.stampBadgeText.isNotBlank()) {
            drawStampBadge(canvas, width, height, scene.stampBadgeText, clampedProgress, paint)
        }

        // 7.6 Emoji / Rose Petal Rain Particles
        if (scene.emojiRain != EmojiRainEffect.NONE) {
            drawEmojiRain(canvas, width, height, scene.emojiRain, effTime, paint)
        }

        // 7.7 Animated Character Name-Plate Lower-Third
        if (scene.namePlateText.isNotBlank() && clampedProgress < 0.72f) {
            drawNamePlate(canvas, width, height, scene.namePlateText, (clampedProgress / 0.72f).coerceIn(0f, 1f), paint)
        }

        // 7.8 Scene-Level Color Warmth & Vignette Sliders
        if (abs(scene.colorWarmth) > 0.02f || scene.vignetteStrength > 0.02f) {
            drawWarmthAndVignette(canvas, width, height, scene.colorWarmth, scene.vignetteStrength, paint)
        }

        // 8. Cinema Letterbox (21:9 bars) & Scene Counter Slate
        if (scene.cinemaLetterbox || scene.showSceneCounter) {
            drawCinemaLetterboxAndCounter(canvas, width, height, scene.cinemaLetterbox, scene.showSceneCounter, sceneIndex, totalScenes, scene.order, paint)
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
            TransitionType.SLIDE_UP -> {
                paint.alpha = 255
                val prevShift = -height * eased
                val currShift = height * (1f - eased)
                canvas.save()
                canvas.translate(0f, prevShift)
                canvas.drawBitmap(prevFrame, null, dst, paint)
                canvas.restore()
                canvas.save()
                canvas.translate(0f, currShift)
                canvas.drawBitmap(currFrame, null, dst, paint)
                canvas.restore()
            }
            TransitionType.ZOOM_FADE -> {
                val ps = 1f + 0.28f * eased
                paint.alpha = ((1f - eased) * 255f).toInt().coerceIn(0, 255)
                canvas.save()
                canvas.scale(ps, ps, width / 2f, height / 2f)
                canvas.drawBitmap(prevFrame, null, dst, paint)
                canvas.restore()
                val cs = 1.15f - 0.15f * eased
                paint.alpha = (eased * 255f).toInt().coerceIn(0, 255)
                canvas.save()
                canvas.scale(cs, cs, width / 2f, height / 2f)
                canvas.drawBitmap(currFrame, null, dst, paint)
                canvas.restore()
                paint.alpha = 255
            }
            TransitionType.FADE_BLACK -> {
                paint.alpha = 255
                if (eased < 0.5f) {
                    canvas.drawBitmap(prevFrame, null, dst, paint)
                    val dark = (eased * 2f * 255f).toInt().coerceIn(0, 255)
                    paint.color = Color.argb(dark, 0, 0, 0)
                    canvas.drawRect(dst, paint)
                } else {
                    canvas.drawBitmap(currFrame, null, dst, paint)
                    val dark = ((1f - (eased - 0.5f) * 2f) * 255f).toInt().coerceIn(0, 255)
                    paint.color = Color.argb(dark, 0, 0, 0)
                    canvas.drawRect(dst, paint)
                }
            }
        }
    }

    private fun drawTimeOfDayLighting(
        canvas: Canvas,
        w: Float,
        h: Float,
        timeOfDay: TimeOfDay,
        paint: Paint
    ) {
        if (timeOfDay == TimeOfDay.AUTO) return
        val prevShader = paint.shader
        val prevColor = paint.color
        when (timeOfDay) {
            TimeOfDay.DAWN -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(Color.argb(72, 251, 146, 60), Color.argb(38, 254, 215, 170), Color.argb(46, 56, 189, 248)),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            TimeOfDay.NOON -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(Color.argb(42, 255, 251, 235), Color.argb(18, 255, 255, 255)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            TimeOfDay.GOLDEN_HOUR -> {
                paint.shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(Color.argb(85, 245, 158, 11), Color.argb(42, 234, 88, 12), Color.argb(26, 88, 28, 135)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            TimeOfDay.EVENING -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(Color.argb(105, 88, 28, 135), Color.argb(70, 234, 88, 12), Color.argb(95, 15, 23, 42)),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            TimeOfDay.MIDNIGHT -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(Color.argb(135, 9, 13, 38), Color.argb(105, 15, 23, 42)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            TimeOfDay.AUTO -> Unit
        }
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = prevShader
        paint.color = prevColor
    }

    private fun drawLocationBanner(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        progress: Float,
        paint: Paint
    ) {
        val clean = text.trim().take(34)
        if (clean.isEmpty()) return
        // Slide in during first 15%, stay visible through 70%, slide out before 85%
        val p = progress.coerceIn(0f, 1f)
        val alphaFactor = when {
            p < 0.12f -> p / 0.12f
            p < 0.68f -> 1f
            p < 0.84f -> 1f - (p - 0.68f) / 0.16f
            else -> 0f
        }.coerceIn(0f, 1f)
        if (alphaFactor <= 0.02f) return

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((255 * alphaFactor).toInt(), 255, 255, 255)
            textSize = (minOf(w, h) * 0.036f).coerceIn(14f, 30f)
            typeface = studioTypeface(true)
        }
        val tw = textPaint.measureText(clean)
        val padH = 18f
        val barH = textPaint.textSize * 1.9f
        val boxW = (tw + padH * 2f + 10f).coerceAtMost(w * 0.72f)
        val slideOffset = -(1f - alphaFactor) * (boxW * 0.45f)
        val left = 20f + slideOffset
        val top = (h * 0.14f).coerceAtLeast(62f)
        paint.color = Color.argb((215 * alphaFactor).toInt(), 11, 16, 32)
        canvas.drawRoundRect(left, top, left + boxW, top + barH, 12f, 12f, paint)
        paint.color = Color.argb((240 * alphaFactor).toInt(), 245, 158, 11)
        canvas.drawRoundRect(left, top + 6f, left + 7f, top + barH - 6f, 4f, 4f, paint)
        canvas.drawText(clean, left + padH + 4f, top + barH * 0.66f, textPaint)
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
        paint: Paint,
        propX: Float = 0.78f,
        propY: Float = 0.74f,
        propScale: Float = 1.0f
    ) {
        val baseX = w * propX.coerceIn(0.08f, 0.92f)
        val groundY = h * propY.coerceIn(0.16f, 0.88f)
        val u = minOf(w, h) * 0.01f * propScale.coerceIn(0.5f, 1.8f)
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
            PropType.RICKSHAW -> {
                val rx = baseX
                paint.color = Color.parseColor("#E11D48")
                val hood = Path().apply {
                    moveTo(rx - u * 9f, groundY - u * 16f)
                    quadTo(rx, groundY - u * 24f, rx + u * 9f, groundY - u * 14f)
                    lineTo(rx + u * 7f, groundY - u * 6f)
                    lineTo(rx - u * 9f, groundY - u * 6f)
                    close()
                }
                canvas.drawPath(hood, paint)
                paint.color = Color.parseColor("#FACC15")
                canvas.drawRoundRect(RectF(rx - u * 8f, groundY - u * 7f, rx + u * 8f, groundY - u * 4f), u, u, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = u * 1.1f
                paint.color = Color.parseColor("#0EA5E9")
                canvas.drawCircle(rx - u * 6f, groundY - u * 3f, u * 4.5f, paint)
                canvas.drawCircle(rx + u * 10f, groundY - u * 3f, u * 4.5f, paint)
                paint.style = Paint.Style.FILL
            }
            PropType.BOAT -> {
                val by = groundY - u * 2f + sin(timeSec * 2.4f) * u * 0.9f
                val hull = Path().apply {
                    moveTo(baseX - u * 14f, by - u * 2f)
                    quadTo(baseX, by + u * 6f, baseX + u * 14f, by - u * 2f)
                    quadTo(baseX, by + u * 2f, baseX - u * 14f, by - u * 2f)
                    close()
                }
                paint.color = Color.parseColor("#5C3A21")
                canvas.drawPath(hull, paint)
                val sail = Path().apply {
                    moveTo(baseX, by - u * 16f)
                    quadTo(baseX + u * 8f, by - u * 9f, baseX + u * 2f, by - u * 1f)
                    lineTo(baseX - u * 2f, by - u * 1f)
                    close()
                }
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawPath(sail, paint)
            }
            PropType.WALL_CLOCK -> {
                val cy = groundY - u * 16f
                paint.color = Color.parseColor("#78350F")
                canvas.drawCircle(baseX, cy, u * 8f, paint)
                paint.color = Color.parseColor("#FEFCE8")
                canvas.drawCircle(baseX, cy, u * 6.5f, paint)
                paint.color = Color.parseColor("#0F172A")
                paint.strokeWidth = u * 0.8f
                val ang = timeSec * 1.2f
                canvas.drawLine(baseX, cy, baseX + kotlin.math.cos(ang.toDouble()).toFloat() * u * 4.8f, cy + kotlin.math.sin(ang.toDouble()).toFloat() * u * 4.8f, paint)
                canvas.drawLine(baseX, cy, baseX, cy - u * 3.4f, paint)
            }
        }
    }

    private fun drawComicSpeechBubble2D(
        canvas: Canvas,
        w: Float,
        h: Float,
        anchorX: Float,
        anchorY: Float,
        text: String,
        paint: Paint,
        bubbleStyle: SpeechBubbleStyle = SpeechBubbleStyle.CLASSIC
    ) {
        val textSize = (minOf(w, h) * 0.036f).coerceIn(14f, 34f)
        val isNeon = bubbleStyle == SpeechBubbleStyle.NEON_TECH
        val isShout = bubbleStyle == SpeechBubbleStyle.SHOUT_SPIKY
        val tp = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                isNeon -> Color.parseColor("#67E8F9")
                isShout -> Color.parseColor("#7F1D1D")
                else -> Color.parseColor("#0F172A")
            }
            this.textSize = textSize
            typeface = studioTypeface(true)
        }
        val maxBubbleW = (w * 0.62f).toInt().coerceAtLeast(160)
        val layout = android.text.StaticLayout.Builder
            .obtain(text, 0, text.length, tp, maxBubbleW - 36)
            .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .build()
        val bw = (layout.width + 36f).coerceAtLeast(96f)
        val bh = (layout.height + 24f).coerceAtLeast(44f)
        val bx = (anchorX - bw / 2f).coerceIn(16f, w - bw - 16f)
        val by = (anchorY - bh - 22f).coerceIn(h * 0.10f, h - bh - 36f)
        val prevEffect = paint.pathEffect

        when (bubbleStyle) {
            SpeechBubbleStyle.SHOUT_SPIKY -> {
                val cx = bx + bw / 2f
                val cy = by + bh / 2f
                val spike = Path()
                val pts = 18
                for (i in 0 until pts) {
                    val a = i * (2.0 * PI / pts)
                    val mult = if (i % 2 == 0) 1.24f else 0.96f
                    val px = cx + cos(a).toFloat() * (bw * 0.56f * mult)
                    val py = cy + sin(a).toFloat() * (bh * 0.58f * mult)
                    if (i == 0) spike.moveTo(px, py) else spike.lineTo(px, py)
                }
                spike.close()
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#FEF08A")
                canvas.drawPath(spike, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3.6f
                paint.color = Color.parseColor("#DC2626")
                canvas.drawPath(spike, paint)
            }
            SpeechBubbleStyle.WHISPER_DASHED -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(235, 241, 245, 249)
                canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 24f, 24f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.8f
                paint.color = Color.parseColor("#64748B")
                paint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f, 8f), 0f)
                canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 24f, 24f, paint)
                paint.pathEffect = prevEffect
            }
            SpeechBubbleStyle.NEON_TECH -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(230, 11, 18, 36)
                canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 14f, 14f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3.2f
                paint.color = Color.parseColor("#22D3EE")
                canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 14f, 14f, paint)
            }
            SpeechBubbleStyle.CLASSIC -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 22f, 22f, paint)
                val tail = Path().apply {
                    val tx = anchorX.coerceIn(bx + 24f, bx + bw - 24f)
                    moveTo(tx - 10f, by + bh - 2f)
                    lineTo(tx, by + bh + 18f)
                    lineTo(tx + 10f, by + bh - 2f)
                    close()
                }
                canvas.drawPath(tail, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.parseColor("#0F172A")
                canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 22f, 22f, paint)
            }
        }
        paint.style = Paint.Style.FILL
        canvas.save()
        canvas.translate(bx + 18f, by + 12f)
        layout.draw(canvas)
        canvas.restore()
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
                CinemaFilter.GOLDEN_AFTERNOON -> {
                    tintPaint.shader = LinearGradient(
                        0f, 0f, width, height,
                        Color.argb(58, 251, 146, 60),
                        Color.argb(32, 234, 88, 12),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width, height, tintPaint)
                    tintPaint.shader = null
                }
                CinemaFilter.COOL_MOONLIGHT -> {
                    tintPaint.shader = LinearGradient(
                        0f, 0f, width, height,
                        Color.argb(48, 56, 189, 248),
                        Color.argb(62, 15, 23, 42),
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
            CinemaFilter.GOLDEN_AFTERNOON -> ColorMatrix(
                floatArrayOf(
                    1.20f, 0.08f, 0f, 0f, 14f,
                    0.04f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 0.72f, 0f, -14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            CinemaFilter.COOL_MOONLIGHT -> ColorMatrix(
                floatArrayOf(
                    0.82f, 0.04f, 0.08f, 0f, -8f,
                    0.04f, 0.96f, 0.10f, 0f, 2f,
                    0.08f, 0.12f, 1.22f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
    }

    /**
     * Draws a subtle corner studio watermark badge during MP4 video export.
     */
    fun drawWatermarkBadge(
        canvas: Canvas,
        width: Float,
        height: Float,
        label: String = "AI অ্যানিমেশন স্টুডিও",
        logoBitmap: Bitmap? = null,
        logoScale: Float = 1.0f,
        logoOpacity: Float = 0.88f,
        cornerId: String = "top_right"
    ) {
        val pad = (minOf(width, height) * 0.03f).coerceAtLeast(12f)
        val isLeft = cornerId.endsWith("left", ignoreCase = true)
        val isBottom = cornerId.startsWith("bottom", ignoreCase = true)
        if (logoBitmap != null && !logoBitmap.isRecycled) {
            val targetH = (minOf(width, height) * 0.11f * logoScale.coerceIn(0.6f, 1.8f)).coerceIn(32f, 140f)
            val aspect = (logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1)).coerceIn(0.4f, 3.0f)
            val targetW = targetH * aspect
            val left = if (isLeft) pad else width - pad - targetW
            val top = if (isBottom) height - pad - targetH else pad
            val dest = RectF(left, top, left + targetW, top + targetH)
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (logoOpacity.coerceIn(0.25f, 1.0f) * 255).toInt()
                isFilterBitmap = true
            }
            canvas.drawBitmap(logoBitmap, null, dest, logoPaint)
            return
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 255, 255, 255)
            textSize = (minOf(width, height) * 0.028f).coerceIn(13f, 26f)
            typeface = studioTypeface(true)
            textAlign = if (isLeft) Paint.Align.LEFT else Paint.Align.RIGHT
        }
        val tw = textPaint.measureText(label)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(105, 11, 13, 20)
        }
        val th = textPaint.textSize * 1.55f
        val rectW = tw + 18f
        val rectLeft = if (isLeft) pad else width - pad - rectW
        val rectTop = if (isBottom) height - pad - th else pad
        canvas.drawRoundRect(
            RectF(rectLeft, rectTop, rectLeft + rectW, rectTop + th),
            th * 0.45f, th * 0.45f, bgPaint
        )
        val textX = if (isLeft) rectLeft + 9f else rectLeft + rectW - 9f
        canvas.drawText(label, textX, rectTop + th * 0.72f, textPaint)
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
        progress: Float,
        channelName: String = "",
        templateId: String = "classic_cinema",
        episodeBadge: String = "",
        logoBitmap: Bitmap? = null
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
        val (bgA, bgB, bgC) = when (templateId) {
            "youtube_sub" -> Triple("#2E0E14", "#180A12", "#0B070B")
            "village_story" -> Triple("#113123", "#0D2419", "#07140E")
            "festive_gold" -> Triple("#3B2507", "#1F1406", "#0D0904")
            else -> Triple("#1D243C", "#0D111C", "#07090F")
        }
        val accentRgb = when (templateId) {
            "youtube_sub" -> Triple(239, 68, 68)
            "village_story" -> Triple(52, 211, 153)
            "festive_gold" -> Triple(251, 191, 36)
            else -> Triple(34, 211, 238)
        }

        // Deep cinema radial backdrop
        paint.shader = RadialGradient(
            cx, cy, (maxOf(width, height) * 0.75f).coerceAtLeast(1f),
            intArrayOf(Color.parseColor(bgA), Color.parseColor(bgB), Color.parseColor(bgC)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        // Decorative border for Festive Gold & Village Story
        if (templateId == "festive_gold" || templateId == "village_story") {
            val pad = minDim * 0.045f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (minDim * 0.006f).coerceAtLeast(3f)
            paint.color = Color.argb((190 * alpha).toInt(), accentRgb.first, accentRgb.second, accentRgb.third)
            canvas.drawRoundRect(RectF(pad, pad, width - pad, height - pad), pad * 0.5f, pad * 0.5f, paint)
            paint.style = Paint.Style.FILL
        }

        // Subtle sweeping spotlight glow
        val glowX = cx + (p - 0.5f) * width * 0.35f
        paint.shader = RadialGradient(
            glowX, cy * 0.85f, (minDim * 0.6f).coerceAtLeast(1f),
            intArrayOf(Color.argb((80 * alpha).toInt(), accentRgb.first, accentRgb.second, accentRgb.third), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        // Floating ambient golden/accent dust particles
        for (i in 0 until 18) {
            val seed = (i * 1.618f)
            val px = ((seed * 197.3f + p * 40f * (if (i % 2 == 0) 1f else -1f)) % width + width) % width
            val py = ((seed * 113.7f - p * 30f) % height + height) % height
            val r = (minDim * (0.003f + (i % 3) * 0.002f))
            paint.color = if (i % 3 == 0) {
                Color.argb((125 * alpha).toInt(), 245, 158, 11)
            } else {
                Color.argb((100 * alpha).toInt(), accentRgb.first, accentRgb.second, accentRgb.third)
            }
            canvas.drawCircle(px, py, r, paint)
        }

        // Animated decorative top & bottom bars
        val lineHalf = (width * 0.24f) * fadeIn
        val barOffset = minDim * 0.14f
        paint.color = Color.argb((220 * alpha).toInt(), 245, 158, 11)
        paint.strokeWidth = (minDim * 0.005f).coerceAtLeast(2.5f)
        canvas.drawLine(cx - lineHalf, cy - barOffset, cx + lineHalf, cy - barOffset, paint)
        paint.color = Color.argb((200 * alpha).toInt(), accentRgb.first, accentRgb.second, accentRgb.third)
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
            setShadowLayer(18f, 0f, 4f, Color.argb((170 * alpha).toInt(), accentRgb.first, accentRgb.second, accentRgb.third))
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

        // Top channel branding pill + optional custom logo & episode counter badge
        if (logoBitmap != null && !logoBitmap.isRecycled) {
            val lSize = (minDim * 0.12f).coerceIn(36f, 110f)
            val lDest = RectF(cx - lSize / 2f, cy - barOffset - lSize * 1.55f, cx + lSize / 2f, cy - barOffset - lSize * 0.55f)
            val logoAlpha = (255 * alpha).toInt()
            val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.alpha = logoAlpha
                isFilterBitmap = true
            }
            canvas.drawBitmap(logoBitmap, null, lDest, lp)
        }
        val topLabel = buildString {
            append(if (channelName.isNotBlank()) channelName.take(30) else "AI অ্যানিমেশন ও ড্রামা স্টুডিও")
            if (episodeBadge.isNotBlank()) append("  •  $episodeBadge")
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((235 * alpha).toInt(), 255, 255, 255)
            textSize = (minDim * 0.030f).coerceIn(12f, 26f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        val btw = badgePaint.measureText(topLabel) + minDim * 0.06f
        val bth = badgePaint.textSize * 1.7f
        val bCy = cy - barOffset - bth * 0.95f
        paint.color = Color.argb((205 * alpha).toInt(), accentRgb.first, accentRgb.second, accentRgb.third)
        canvas.drawRoundRect(RectF(cx - btw / 2f, bCy - bth / 2f, cx + btw / 2f, bCy + bth / 2f), bth / 2f, bth / 2f, paint)
        canvas.drawText(topLabel, cx, bCy + badgePaint.textSize * 0.34f, badgePaint)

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
        progress: Float,
        channelName: String = "",
        channelTagline: String = "সাবস্ক্রাইব করে পাশে থাকুন!",
        templateId: String = "classic_cinema",
        showSubscribeCta: Boolean = true,
        outroQuoteText: String = ""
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

        val midHex = when (templateId) {
            "youtube_sub" -> "#2A0D16"
            "village_story" -> "#102C20"
            "festive_gold" -> "#332106"
            else -> "#18132B"
        }
        paint.shader = LinearGradient(
            0f, 0f, width, height,
            intArrayOf(Color.parseColor("#0A0D18"), Color.parseColor(midHex), Color.parseColor("#0A0D18")),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        val glowAlpha = (65 * alpha).toInt()
        paint.shader = RadialGradient(
            cx, cy, (minDim * 0.55f).coerceAtLeast(1f),
            intArrayOf(Color.argb(glowAlpha, 245, 158, 11), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        val driftY = (0.5f - p) * minDim * 0.04f

        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((255 * alpha).toInt(), 245, 198, 92)
            textSize = (minDim * 0.072f).coerceIn(22f, 64f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("সমাপ্ত • ধন্যবাদ", cx, cy - minDim * 0.10f + driftY, headingPaint)

        // Divider
        val divHalf = width * 0.18f * fadeIn
        paint.color = Color.argb((210 * alpha).toInt(), 34, 211, 238)
        paint.strokeWidth = (minDim * 0.0045f).coerceAtLeast(2f)
        canvas.drawLine(cx - divHalf, cy - minDim * 0.04f + driftY, cx + divHalf, cy - minDim * 0.04f + driftY, paint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((235 * alpha).toInt(), 255, 255, 255)
            textSize = (minDim * 0.042f).coerceIn(16f, 36f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(projectTitle.take(40), cx, cy + minDim * 0.025f + driftY, titlePaint)

        val creditLine = when {
            channelName.isNotBlank() && creatorCredit.isNotBlank() -> "$channelName • পরিচালনা: $creatorCredit"
            channelName.isNotBlank() -> channelName
            creatorCredit.isNotBlank() -> "পরিচালনা ও প্রযোজনা: $creatorCredit"
            else -> "নির্মিত: AI অ্যানিমেশন ও ড্রামা স্টুডিও"
        }
        val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((220 * alpha).toInt(), 34, 211, 238)
            textSize = (minDim * 0.032f).coerceIn(13f, 28f)
            typeface = studioTypeface(false)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(creditLine, cx, cy + minDim * 0.085f + driftY, creditPaint)

        // Animated Subscribe / Like Call-to-Action pill button
        if (showSubscribeCta || templateId == "youtube_sub") {
            val pulse = 0.96f + 0.06f * sin(p * 14f)
            val ctaText = channelTagline.ifBlank { "লাইক ও সাবস্ক্রাইব করুন!" }.take(38)
            val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((255 * alpha).toInt(), 255, 255, 255)
                textSize = (minDim * 0.033f).coerceIn(13f, 28f)
                typeface = studioTypeface(true)
                textAlign = Paint.Align.CENTER
            }
            val cw = (ctaPaint.measureText(ctaText) + minDim * 0.08f) * pulse
            val ch = ctaPaint.textSize * 1.95f * pulse
            val ctaCy = cy + minDim * 0.175f + driftY
            paint.color = Color.argb((235 * alpha).toInt(), 220, 38, 38)
            canvas.drawRoundRect(RectF(cx - cw / 2f, ctaCy - ch / 2f, cx + cw / 2f, ctaCy + ch / 2f), ch / 2f, ch / 2f, paint)
            canvas.drawText(ctaText, cx, ctaCy + ctaPaint.textSize * 0.34f, ctaPaint)
        }

        // Optional Moral / Ending Quote Box
        val quoteClean = outroQuoteText.trim().take(90)
        if (quoteClean.isNotEmpty()) {
            val qp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((240 * alpha).toInt(), 254, 240, 138)
                textSize = (minDim * 0.030f).coerceIn(12f, 24f)
                typeface = studioTypeface(false)
            }
            val ql = StaticLayout.Builder.obtain("“$quoteClean”", 0, quoteClean.length + 2, qp, (width * 0.78f).toInt().coerceAtLeast(160))
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()
            val qTop = cy - minDim * 0.25f + driftY - ql.height * 0.5f
            paint.color = Color.argb((140 * alpha).toInt(), 15, 23, 42)
            canvas.drawRoundRect(cx - width * 0.42f, qTop - 10f, cx + width * 0.42f, qTop + ql.height + 10f, 14f, 14f, paint)
            canvas.save()
            canvas.translate(cx - width * 0.39f, qTop)
            ql.draw(canvas)
            canvas.restore()
        }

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
        paint: Paint,
        intensity: Float = 1.0f
    ) {
        val scale = intensity.coerceIn(0.25f, 1.8f)
        when (weather) {
            WeatherEffect.RAIN -> {
                val dropCount = (42 * scale).toInt().coerceIn(10, 90)
                val rippleCount = (6 * scale).toInt().coerceIn(2, 12)
                paint.color = Color.argb((125 * scale.coerceAtMost(1.35f)).toInt().coerceIn(60, 190), 186, 230, 253)
                paint.strokeWidth = (w * 0.003f).coerceIn(1.5f, 3.2f)
                paint.strokeCap = Paint.Cap.ROUND
                for (i in 0 until dropCount) {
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
                for (r in 0 until rippleCount) {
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
                val count = (20 * scale).toInt().coerceIn(5, 42)
                for (i in 0 until count) {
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
            WeatherEffect.FLYING_LEAVES -> {
                val leafPalette = intArrayOf(
                    Color.parseColor("#84CC16"),
                    Color.parseColor("#F59E0B"),
                    Color.parseColor("#EA580C"),
                    Color.parseColor("#65A30D")
                )
                val count = (18 * scale).toInt().coerceIn(5, 36)
                for (i in 0 until count) {
                    val s = i * 1.91f
                    val lx = (((i * 0.13f + timeSec * (0.06f + (i % 3) * 0.02f)) % 1.15f) - 0.05f) * w
                    val ly = (((i * 0.16f + timeSec * (0.14f + (i % 4) * 0.03f)) % 1.10f) - 0.05f) * h + sin(timeSec * 2.2f + s) * 14f
                    val r = (w * 0.011f + (i % 3) * 3f).coerceIn(5f, 16f)
                    paint.color = leafPalette[i % leafPalette.size]
                    paint.alpha = 215
                    canvas.save()
                    canvas.translate(lx, ly)
                    canvas.rotate(sin(timeSec * 2.6f + s) * 42f + i * 23f)
                    canvas.drawOval(-r, -r * 0.45f, r, r * 0.45f, paint)
                    canvas.restore()
                }
                paint.alpha = 255
            }
            WeatherEffect.BUTTERFLIES -> {
                val wingPalette = intArrayOf(
                    Color.parseColor("#FBBF24"),
                    Color.parseColor("#F472B6"),
                    Color.parseColor("#38BDF8"),
                    Color.parseColor("#A78BFA")
                )
                val count = (9 * scale).toInt().coerceIn(3, 18)
                for (i in 0 until count) {
                    val s = i * 2.31f
                    val bx = (((i * 0.19f + sin(timeSec * 0.65f + s) * 0.14f) % 1f) + 1f) % 1f * w
                    val by = (0.20f + (i % 5) * 0.13f + cos(timeSec * 1.1f + s) * 0.07f) * h
                    val flap = (0.35f + 0.65f * abs(sin(timeSec * 11f + s)))
                    val sz = (w * 0.012f + (i % 3) * 2.5f).coerceIn(6f, 16f)
                    paint.color = wingPalette[i % wingPalette.size]
                    paint.alpha = 230
                    canvas.save()
                    canvas.translate(bx, by)
                    canvas.rotate(sin(timeSec * 1.8f + s) * 18f)
                    canvas.drawOval(-sz * flap, -sz * 0.65f, 0f, sz * 0.35f, paint)
                    canvas.drawOval(0f, -sz * 0.65f, sz * flap, sz * 0.35f, paint)
                    paint.color = Color.parseColor("#1E293B")
                    canvas.drawLine(0f, -sz * 0.5f, 0f, sz * 0.5f, paint)
                    canvas.restore()
                }
                paint.alpha = 255
            }
            WeatherEffect.SNOW -> {
                val count = (34 * scale).toInt().coerceIn(8, 70)
                paint.color = Color.argb((200 * scale.coerceAtMost(1.2f)).toInt().coerceIn(110, 240), 241, 245, 249)
                for (i in 0 until count) {
                    val s = i * 1.19f
                    val sx = (((i * 0.091f) + sin(timeSec * 0.9f + s) * 0.03f) % 1f + 1f) % 1f * w
                    val sy = ((i * 0.14f + timeSec * (0.18f + (i % 3) * 0.05f)) % 1.05f) * h
                    val sr = (w * 0.0045f + (i % 3) * 2.2f).coerceIn(2f, 7f)
                    canvas.drawCircle(sx, sy, sr, paint)
                }
            }
            WeatherEffect.MIST -> {
                val mistAlpha = (48 * scale).toInt().coerceIn(18, 92)
                val bands = (3 * scale.coerceIn(0.6f, 1.6f)).toInt().coerceIn(2, 5)
                for (band in 0 until bands) {
                    val my = h * (0.48f + band * 0.11f)
                    val drift = sin(timeSec * (0.35f + band * 0.12f) + band * 2f) * w * 0.08f
                    paint.shader = LinearGradient(
                        drift, my, w + drift, my + h * 0.14f,
                        intArrayOf(Color.argb(0, 226, 232, 240), Color.argb(mistAlpha, 226, 232, 240), Color.argb(0, 226, 232, 240)),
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
                val count = (26 * scale).toInt().coerceIn(8, 52)
                for (i in 0 until count) {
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
        activeJoint: RigJoint? = null,
        autoMicroMotion: Boolean = true,
        footstepDustEnabled: Boolean = true,
        autoLookAtSpeaker: Boolean = true,
        listenerNodEnabled: Boolean = true,
        breezeMotionEnabled: Boolean = true,
        speakerX: Float? = null,
        isActiveSpeaker: Boolean = true,
        timeOfDay: TimeOfDay = TimeOfDay.AUTO
    ) {
        val baseSize = (explicitBaseSize ?: (minOf(w, h) * 0.16f * c.scale)) * c.heightScale.coerceIn(0.78f, 1.22f)
        val phase = timeSec * 3.8f + index * 1.7f
        val walkDx = if (explicitCenterX == null) {
            when (c.action) {
                CharacterAction.WALK -> sin(timeSec * 1.4f + index) * w * 0.07f
                CharacterAction.RUN -> sin(timeSec * 3.0f + index) * w * 0.11f
                else -> 0f
            }
        } else 0f
        val idleBreath = if (autoMicroMotion) sin(phase * 0.85f) * baseSize * 0.036f else 0f
        val bobY = when (c.action) {
            CharacterAction.JUMP -> -abs(sin(phase * 1.3f)) * baseSize * 0.38f
            CharacterAction.RUN -> -abs(sin(phase * 2.7f)) * baseSize * 0.22f
            CharacterAction.WALK -> -abs(sin(phase * 1.5f)) * baseSize * 0.12f
            CharacterAction.SIT_TALK, CharacterAction.WRAP_SHAWL_SIT -> baseSize * 0.19f + if (autoMicroMotion) sin(phase * 1.6f) * baseSize * 0.025f else 0f
            CharacterAction.TOUCH_FEET_SALAM -> baseSize * 0.22f
            CharacterAction.SURPRISED -> -abs(sin(phase * 2.2f)) * baseSize * 0.18f
            CharacterAction.CRY -> baseSize * 0.06f + sin(phase * 3.8f) * baseSize * 0.025f
            CharacterAction.ANGRY_GESTURE -> -abs(sin(phase * 3.4f)) * baseSize * 0.07f
            CharacterAction.TALK -> if (autoMicroMotion) sin(phase * 2.1f) * baseSize * 0.042f else 0f
            else -> idleBreath
        }

        val shiverDx = if (c.action == CharacterAction.SHIVER) sin(timeSec * 42f) * baseSize * 0.014f else 0f
        val voiceNodY = if (autoMicroMotion && voiceAmplitude > 0.08f) -sin(timeSec * 16f) * baseSize * 0.038f * voiceAmplitude.coerceIn(0f, 1f) else 0f
        val baseY = explicitCenterY ?: (h * c.y)
        val cx = (explicitCenterX ?: (w * c.x)) + walkDx + shiverDx
        val cy = baseY + bobY + voiceNodY
        val primary = parseHex(c.colorHex, Color.parseColor("#22D3EE"))
        val secondary = parseHex(c.secondaryColorHex, Color.parseColor("#F59E0B"))
        val skinColor = parseHex(c.skinToneHex, Color.parseColor("#FDE68A"))
        val hairColor = parseHex(c.hairColorHex, Color.parseColor("#1E1B4B"))

        // Layered soft contact shadow under feet
        if (c.contactShadowEnabled) {
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(46, 0, 0, 0)
            canvas.drawOval(
                cx - baseSize * 0.68f,
                baseY + baseSize * 0.59f,
                cx + baseSize * 0.68f,
                baseY + baseSize * 0.81f,
                paint
            )
            paint.color = Color.argb(95, 0, 0, 0)
            canvas.drawOval(
                cx - baseSize * 0.48f,
                baseY + baseSize * 0.63f,
                cx + baseSize * 0.48f,
                baseY + baseSize * 0.76f,
                paint
            )
        }

        canvas.save()
        canvas.translate(cx, cy)

        when (c.action) {
            CharacterAction.WAVE -> canvas.rotate(sin(phase * 1.6f) * 4f)
            CharacterAction.WALK -> canvas.rotate(sin(phase * 2.2f) * 2.5f)
            CharacterAction.RUN -> canvas.rotate(9f + sin(phase * 3.6f) * 4f)
            CharacterAction.ANGRY_GESTURE -> canvas.rotate(sin(phase * 7.5f) * 3.5f)
            CharacterAction.CRY -> canvas.rotate(sin(phase * 2.6f) * 2.2f)
            CharacterAction.TALK -> if (autoMicroMotion) canvas.rotate(sin(phase * 1.25f) * 1.6f)
            else -> if (autoMicroMotion) canvas.rotate(sin(phase * 0.55f) * 0.9f)
        }

        // Expressive comic emotion FX floating near character head
        if (explicitCenterX == null) {
            drawEmotionFxBubble(canvas, baseSize, c.emotion, c.action == CharacterAction.TALK || voiceAmplitude > 0.12f, timeSec, index, paint)
        }

        // Character Anime Aura behind body
        if (c.auraEffect != CharacterAuraEffect.NONE) {
            drawCharacterAura(canvas, baseSize, c.auraEffect, timeSec, paint)
        }

        // Footstep Dust puffs during walk/run
        if (footstepDustEnabled && (c.action == CharacterAction.WALK || c.action == CharacterAction.RUN)) {
            drawFootstepDust(canvas, baseSize, timeSec, paint)
        }

        when (c.shape) {
            CharacterShape.HUMAN -> {
                val rig = c.rig
                val costume = c.costume
                val sw = (rig.shoulderWidth.coerceIn(0.8f, 1.35f) * c.bodyBuild.widthScale).coerceIn(0.75f, 1.50f)
                val ll = rig.limbLength.coerceIn(0.8f, 1.3f)
                val hs = rig.headScale.coerceIn(0.8f, 1.3f)
                val deg = (PI / 180.0).toFloat()

                val hipY = baseSize * 0.44f
                val legUpper = baseSize * 0.21f * ll
                val legLower = baseSize * 0.21f * ll
                val legSpread = baseSize * 0.17f * sw
                val walkSwing = when (c.action) {
                    CharacterAction.WALK -> sin(phase * 2.2f) * 24f
                    CharacterAction.RUN -> sin(phase * 4.1f) * 44f
                    CharacterAction.SIT_TALK -> 48f
                    else -> 0f
                }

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

                // Articulated Cartoon Legs (cel-outline + trousers/pajama + real shoes)
                val outlineCol = Color.parseColor("#231815")
                val legW = baseSize * 0.145f
                val outlineW = legW + (baseSize * 0.042f).coerceAtLeast(3.5f)
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = outlineCol
                paint.strokeWidth = outlineW
                canvas.drawLine(lHipX, hipY, lKneeX, lKneeY, paint)
                canvas.drawLine(lKneeX, lKneeY, lFootX, lFootY, paint)
                canvas.drawLine(rHipX, hipY, rKneeX, rKneeY, paint)
                canvas.drawLine(rKneeX, rKneeY, rFootX, rFootY, paint)
                paint.strokeWidth = legW
                paint.color = when (c.clothingStyle) {
                    ClothingStyle.PANJABI, ClothingStyle.JUBBA_IMAM, ClothingStyle.DOCTOR_APRON -> Color.parseColor("#E2E8F0")
                    ClothingStyle.LUNGI_FOTUA -> Color.parseColor("#0F766E")
                    ClothingStyle.POLICE_UNIFORM -> Color.parseColor("#1E3A5F")
                    ClothingStyle.SALWAR_KAMEEZ -> secondary
                    else -> Color.parseColor("#243447")
                }
                canvas.drawLine(lHipX, hipY, lKneeX, lKneeY, paint)
                canvas.drawLine(lKneeX, lKneeY, lFootX, lFootY, paint)
                canvas.drawLine(rHipX, hipY, rKneeX, rKneeY, paint)
                canvas.drawLine(rKneeX, rKneeY, rFootX, rFootY, paint)
                paint.style = Paint.Style.FILL
                // Traditional & Modern Footwear (barefoot, sandals, school shoes, nagra, sneakers)
                listOf(lFootX to lFootY, rFootX to rFootY).forEach { (fx, fy) ->
                    val shW = baseSize * 0.115f
                    val shH = baseSize * 0.068f
                    when (c.footwear) {
                        FootwearStyle.BAREFOOT -> {
                            paint.color = outlineCol
                            canvas.drawOval(fx - shW * 0.92f - 1.5f, fy - shH * 0.45f - 1.5f, fx + shW * 1.02f + 1.5f, fy + shH * 0.65f + 1.5f, paint)
                            paint.color = skinColor
                            canvas.drawOval(fx - shW * 0.92f, fy - shH * 0.45f, fx + shW * 1.02f, fy + shH * 0.65f, paint)
                        }
                        FootwearStyle.SANDALS -> {
                            paint.color = outlineCol
                            canvas.drawOval(fx - shW * 0.95f - 1.5f, fy - shH * 0.42f - 1.5f, fx + shW * 1.05f + 1.5f, fy + shH * 0.65f + 1.5f, paint)
                            paint.color = skinColor
                            canvas.drawOval(fx - shW * 0.90f, fy - shH * 0.40f, fx + shW * 1.00f, fy + shH * 0.55f, paint)
                            paint.color = Color.parseColor("#78350F")
                            canvas.drawRoundRect(fx - shW, fy + shH * 0.35f, fx + shW * 1.08f, fy + shH * 0.85f, 3f, 3f, paint)
                            paint.style = Paint.Style.STROKE
                            paint.strokeWidth = 3f
                            canvas.drawLine(fx - shW * 0.35f, fy - shH * 0.15f, fx + shW * 0.45f, fy + shH * 0.38f, paint)
                            paint.style = Paint.Style.FILL
                        }
                        FootwearStyle.SCHOOL_SHOES -> {
                            paint.color = Color.parseColor("#F8FAFC")
                            canvas.drawRect(fx - shW * 0.58f, fy - shH * 1.15f, fx + shW * 0.58f, fy - shH * 0.25f, paint)
                            paint.color = outlineCol
                            canvas.drawOval(fx - shW, fy - shH * 0.55f, fx + shW * 1.12f, fy + shH * 0.95f, paint)
                        }
                        FootwearStyle.NAGRA -> {
                            paint.color = Color.parseColor("#B45309")
                            val nagra = Path().apply {
                                moveTo(fx - shW, fy + shH * 0.8f)
                                lineTo(fx - shW * 0.7f, fy - shH * 0.5f)
                                lineTo(fx + shW * 0.7f, fy - shH * 0.2f)
                                quadTo(fx + shW * 1.38f, fy - shH * 0.95f, fx + shW * 1.45f, fy - shH * 0.25f)
                                lineTo(fx + shW * 1.1f, fy + shH * 0.85f)
                                close()
                            }
                            canvas.drawPath(nagra, paint)
                            paint.style = Paint.Style.STROKE
                            paint.strokeWidth = 2f
                            paint.color = Color.parseColor("#FDE047")
                            canvas.drawPath(nagra, paint)
                            paint.style = Paint.Style.FILL
                        }
                        FootwearStyle.SNEAKERS -> {
                            paint.color = outlineCol
                            canvas.drawOval(fx - shW - 2f, fy - shH * 0.6f - 2f, fx + shW * 1.15f + 2f, fy + shH + 2f, paint)
                            paint.color = secondary
                            canvas.drawOval(fx - shW, fy - shH * 0.6f, fx + shW * 1.15f, fy + shH, paint)
                            paint.color = Color.parseColor("#F8FAFC")
                            canvas.drawRoundRect(fx - shW * 0.92f, fy + shH * 0.45f, fx + shW * 1.05f, fy + shH * 0.92f, 4f, 4f, paint)
                        }
                    }
                    // Mud specks on lower ankles/feet for farmer/monsoon realism
                    if (c.mudFeetEnabled) {
                        paint.color = Color.argb(195, 101, 67, 33)
                        canvas.drawOval(fx - shW * 0.85f, fy - shH * 0.55f, fx + shW * 0.85f, fy + shH * 0.25f, paint)
                        canvas.drawCircle(fx - shW * 0.35f, fy - shH * 0.95f, (baseSize * 0.022f).coerceAtLeast(1.8f), paint)
                        canvas.drawCircle(fx + shW * 0.32f, fy - shH * 0.72f, (baseSize * 0.018f).coerceAtLeast(1.5f), paint)
                    }
                }

                // Upper body pivot at hip center so torso leans cleanly (with optional elder stoop or bow)
                val stoopExtra = (if (c.elderStoopEnabled) 10f else 0f) +
                    if (c.action == CharacterAction.TOUCH_FEET_SALAM) 32f else 0f
                canvas.save()
                canvas.translate(0f, hipY)
                canvas.rotate(rig.torsoLean + stoopExtra)
                canvas.translate(0f, -hipY)

                val listenerNodDeg = if (listenerNodEnabled && !isActiveSpeaker && speakerX != null) {
                    sin(timeSec * 2.2f + index) * 4.0f
                } else 0f
                val breezeSway = if (breezeMotionEnabled) sin(timeSec * 1.9f + index * 0.9f) * baseSize * 0.045f else 0f
                // Back long/braided/hijab/long_curly hair layer (rotated with head)
                if (c.hairStyle == HairStyle.LONG || c.hairStyle == HairStyle.BRAIDED || c.hairStyle == HairStyle.HIJAB || c.hairStyle == HairStyle.LONG_CURLY) {
                    canvas.save()
                    canvas.translate(0f, -baseSize * 0.10f)
                    canvas.rotate(rig.headTilt + listenerNodDeg + if (c.shoulderBreathEnabled && autoMicroMotion) sin(timeSec * 0.7f + index) * 2.4f else 0f)
                    canvas.translate(0f, baseSize * 0.10f)
                    paint.color = if (c.hairStyle == HairStyle.HIJAB) secondary else hairColor
                    if (c.hairStyle == HairStyle.BRAIDED) {
                        canvas.drawRoundRect(
                            -baseSize * 0.12f * hs + breezeSway * 0.4f, -baseSize * 0.25f * hs,
                            baseSize * 0.12f * hs + breezeSway, baseSize * 0.28f,
                            baseSize * 0.08f, baseSize * 0.08f, paint
                        )
                        // Braid ribbon tie
                        paint.color = Color.parseColor("#EF4444")
                        canvas.drawRoundRect(-baseSize * 0.14f + breezeSway * 0.7f, baseSize * 0.18f, baseSize * 0.14f + breezeSway * 0.7f, baseSize * 0.24f, 6f, 6f, paint)
                    } else if (c.hairStyle == HairStyle.LONG_CURLY) {
                        for (k in 0..3) {
                            val kSway = breezeSway * (k / 3f)
                            canvas.drawCircle(-baseSize * 0.28f * hs + kSway, -baseSize * 0.20f + k * baseSize * 0.11f, baseSize * 0.12f * hs, paint)
                            canvas.drawCircle(baseSize * 0.28f * hs + kSway, -baseSize * 0.20f + k * baseSize * 0.11f, baseSize * 0.12f * hs, paint)
                        }
                    } else {
                        canvas.drawRoundRect(
                            -baseSize * 0.38f * hs + breezeSway * 0.35f, -baseSize * 0.44f * hs,
                            baseSize * 0.38f * hs + breezeSway * 0.9f, baseSize * (if (c.hairStyle == HairStyle.HIJAB) 0.12f else 0.18f),
                            baseSize * 0.18f, baseSize * 0.18f, paint
                        )
                    }
                    canvas.restore()
                }

                // Outfit body (with AI fabric shader, patterns, trims, belt & emblem)
                drawHumanOutfit(canvas, baseSize, c.clothingStyle, primary, secondary, paint, sw, costume)

                // Neck & Chest Accessories (Tie, ID Card, Stethoscope, Necklace)
                if (c.tieEnabled) {
                    paint.color = Color.parseColor("#B91C1C")
                    val tiePath = Path().apply {
                        moveTo(-baseSize * 0.045f, -baseSize * 0.04f)
                        lineTo(baseSize * 0.045f, -baseSize * 0.04f)
                        lineTo(baseSize * 0.06f, baseSize * 0.28f)
                        lineTo(0f, baseSize * 0.35f)
                        lineTo(-baseSize * 0.06f, baseSize * 0.28f)
                        close()
                    }
                    canvas.drawPath(tiePath, paint)
                }
                if (c.necklaceEnabled) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (baseSize * 0.025f).coerceAtLeast(2.2f)
                    paint.color = Color.parseColor("#FBBF24")
                    canvas.drawArc(-baseSize * 0.18f, -baseSize * 0.08f, baseSize * 0.18f, baseSize * 0.14f, 10f, 160f, false, paint)
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(0f, baseSize * 0.14f, baseSize * 0.042f, paint)
                    paint.color = Color.parseColor("#DC2626")
                    canvas.drawCircle(0f, baseSize * 0.14f, baseSize * 0.020f, paint)
                }
                if (c.idCardEnabled) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (baseSize * 0.018f).coerceAtLeast(1.8f)
                    paint.color = Color.parseColor("#0EA5E9")
                    canvas.drawLine(-baseSize * 0.10f, -baseSize * 0.05f, 0f, baseSize * 0.18f, paint)
                    canvas.drawLine(baseSize * 0.10f, -baseSize * 0.05f, 0f, baseSize * 0.18f, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = Color.WHITE
                    canvas.drawRoundRect(-baseSize * 0.075f, baseSize * 0.17f, baseSize * 0.075f, baseSize * 0.29f, 4f, 4f, paint)
                    paint.color = Color.parseColor("#0284C7")
                    canvas.drawRect(-baseSize * 0.075f, baseSize * 0.17f, baseSize * 0.075f, baseSize * 0.205f, paint)
                }
                if (c.stethoscopeEnabled) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (baseSize * 0.028f).coerceAtLeast(2.4f)
                    paint.color = Color.parseColor("#334155")
                    canvas.drawArc(-baseSize * 0.19f, -baseSize * 0.07f, baseSize * 0.19f, baseSize * 0.20f, 0f, 180f, false, paint)
                    canvas.drawLine(0f, baseSize * 0.20f, baseSize * 0.08f, baseSize * 0.30f, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = Color.parseColor("#94A3B8")
                    canvas.drawCircle(baseSize * 0.08f, baseSize * 0.31f, baseSize * 0.044f, paint)
                }

                // Articulated FK Arms with shoulder breathing & authentic Desi gestures
                val shoulderLift = if (c.shoulderBreathEnabled && autoMicroMotion) sin(phase * 0.85f) * baseSize * 0.018f else 0f
                val waveLiftDeg = when (c.action) {
                    CharacterAction.WAVE -> -95f + sin(phase * 2.8f) * 26f
                    CharacterAction.SURPRISED -> -118f + sin(phase * 4f) * 10f
                    CharacterAction.ANGRY_GESTURE -> -72f + sin(phase * 8f) * 22f
                    CharacterAction.CRY -> -108f + sin(phase * 2.2f) * 6f
                    CharacterAction.RUN -> -42f + sin(phase * 4.1f) * 38f
                    CharacterAction.HEAD_HOLD_STRESS -> -138f + sin(phase * 2.0f) * 5f
                    CharacterAction.POINT_WARNING -> -84f + sin(phase * 6.5f) * 10f
                    CharacterAction.SALAM_SALUTE -> -128f
                    CharacterAction.PLEAD_HANDS -> 100f - sin(phase * 2.4f) * 6f
                    CharacterAction.HANDS_ON_HIPS -> -34f
                    CharacterAction.SCRATCH_HEAD -> -148f + sin(phase * 7.0f) * 7f
                    CharacterAction.PHONE_CALL -> 134f
                    CharacterAction.WAVE_NO -> -90f + sin(phase * 7.2f) * 18f
                    CharacterAction.BEATING_CHEST_CRY -> 82f - abs(sin(phase * 6.2f)) * 18f
                    CharacterAction.CALL_RICKSHAW -> -138f + sin(phase * 3.0f) * 12f
                    CharacterAction.PRAY_DUA -> 112f - sin(phase * 1.4f) * 4f
                    CharacterAction.SIP_TEA -> 128f - sin(phase * 1.8f) * 10f
                    CharacterAction.CLAP -> 88f - abs(sin(phase * 7.5f)) * 16f
                    CharacterAction.SHY_LAUGH -> 124f - sin(phase * 5.0f) * 4f
                    CharacterAction.STRETCH_YAWN -> -152f + sin(phase * 1.5f) * 6f
                    CharacterAction.SHIVER -> 22f + sin(phase * 16.0f) * 6f
                    CharacterAction.PASS_ITEM -> -86f + sin(phase * 1.8f) * 6f
                    CharacterAction.TOUCH_FEET_SALAM -> 48f
                    CharacterAction.COOKING_STIR -> 74f + sin(phase * 4.5f) * 20f
                    CharacterAction.READ_HOLD -> 96f
                    CharacterAction.CARRY_HIP_POT -> -34f + sin(phase * 1.5f) * 5f
                    CharacterAction.WRAP_SHAWL_SIT -> 64f
                    CharacterAction.HOLD_BABY -> 78f + sin(phase * 1.4f) * 5f
                    else -> 0f
                }
                val armColor = when (c.clothingStyle) {
                    ClothingStyle.SAREE, ClothingStyle.BRIDAL_LEHENGA, ClothingStyle.JAMDANI_SAREE, ClothingStyle.BRIDAL_BENARASI -> skinColor
                    ClothingStyle.RICKSHAW_MAJHI -> skinColor
                    ClothingStyle.DOCTOR_APRON, ClothingStyle.NURSE_UNIFORM -> Color.parseColor("#F8FAFC")
                    ClothingStyle.POLICE_UNIFORM -> Color.parseColor("#3B82F6")
                    ClothingStyle.TRAFFIC_POLICE -> Color.parseColor("#60A5FA")
                    ClothingStyle.ANSAR_CHOWKIDAR -> Color.parseColor("#4D7C0F")
                    ClothingStyle.CONSTRUCTION_WORKER -> Color.parseColor("#1D4ED8")
                    ClothingStyle.FIRE_FIGHTER -> Color.parseColor("#DC2626")
                    ClothingStyle.LAWYER_COAT -> Color.parseColor("#111827")
                    ClothingStyle.SCHOOL, ClothingStyle.COLLEGE_STUDENT -> Color.WHITE
                    else -> primary
                }
                val armUpper = baseSize * 0.23f * ll
                val armLower = baseSize * 0.22f * ll
                val lShX = -baseSize * 0.35f * sw
                val rShX = baseSize * 0.35f * sw
                val shY = baseSize * 0.02f + shoulderLift

                val lLiftDeg = when (c.action) {
                    CharacterAction.PLEAD_HANDS -> -100f + sin(phase * 2.4f) * 6f
                    CharacterAction.HEAD_HOLD_STRESS -> 132f
                    CharacterAction.HANDS_ON_HIPS -> 34f
                    CharacterAction.BEATING_CHEST_CRY -> -82f + abs(sin(phase * 6.2f)) * 18f
                    CharacterAction.PRAY_DUA -> -112f + sin(phase * 1.4f) * 4f
                    CharacterAction.CLAP -> -88f + abs(sin(phase * 7.5f)) * 16f
                    CharacterAction.SHY_LAUGH -> -124f + sin(phase * 5.0f) * 4f
                    CharacterAction.STRETCH_YAWN -> 152f - sin(phase * 1.5f) * 6f
                    CharacterAction.SHIVER -> -22f - sin(phase * 16.0f) * 6f
                    CharacterAction.READ_HOLD -> -96f
                    CharacterAction.CARRY_HIP_POT -> -52f
                    CharacterAction.WRAP_SHAWL_SIT -> -64f
                    CharacterAction.HOLD_BABY -> -78f - sin(phase * 1.4f) * 5f
                    else -> 0f
                }
                val lShAng = (rig.leftShoulder + lLiftDeg) * deg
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

                val armOutlineCol = Color.parseColor("#231815")
                val armW = baseSize * 0.132f
                val armOutW = armW + (baseSize * 0.038f).coerceAtLeast(3.2f)
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                // Dark cartoon outline pass
                paint.shader = null
                paint.color = armOutlineCol
                paint.strokeWidth = armOutW
                canvas.drawLine(lShX, shY, lElX, lElY, paint)
                canvas.drawLine(lElX, lElY, lHdX, lHdY, paint)
                canvas.drawLine(rShX, shY, rElX, rElY, paint)
                canvas.drawLine(rElX, rElY, rHdX, rHdY, paint)
                // Sleeve upper arm
                val textureShader = CostumeTextureHelper.createTiledShader(costume, baseSize)
                if (textureShader != null && c.clothingStyle != ClothingStyle.SAREE) {
                    paint.shader = textureShader
                } else {
                    paint.color = armColor
                }
                paint.strokeWidth = armW
                canvas.drawLine(lShX, shY, lElX, lElY, paint)
                canvas.drawLine(rShX, shY, rElX, rElY, paint)
                // Forearm (skin-toned for short-sleeve looks, outfit color for long-sleeve looks)
                paint.shader = null
                val shortSleeve = c.clothingStyle == ClothingStyle.SAREE || c.clothingStyle == ClothingStyle.CASUAL || c.clothingStyle == ClothingStyle.SCHOOL
                paint.color = if (shortSleeve) skinColor else armColor
                canvas.drawLine(lElX, lElY, lHdX, lHdY, paint)
                canvas.drawLine(rElX, rElY, rHdX, rHdY, paint)
                paint.style = Paint.Style.FILL
                // Cartoon Hands (outlined palm + subtle thumb)
                val handR = baseSize * 0.078f
                listOf(lHdX to lHdY to 1f, rHdX to rHdY to -1f).forEach { (pt, thumbDir) ->
                    val (hx, hy) = pt
                    paint.color = armOutlineCol
                    canvas.drawCircle(hx, hy, handR + 2f, paint)
                    canvas.drawCircle(hx + thumbDir * handR * 0.65f, hy - handR * 0.15f, handR * 0.48f + 1.5f, paint)
                    paint.color = skinColor
                    canvas.drawCircle(hx, hy, handR, paint)
                    canvas.drawCircle(hx + thumbDir * handR * 0.65f, hy - handR * 0.15f, handR * 0.48f, paint)
                    if (c.mehndiHandsEnabled) {
                        paint.color = Color.parseColor("#9A3412")
                        canvas.drawCircle(hx, hy, handR * 0.44f, paint)
                        canvas.drawCircle(hx - handR * 0.42f, hy - handR * 0.36f, handR * 0.18f, paint)
                        canvas.drawCircle(hx + handR * 0.42f, hy - handR * 0.36f, handR * 0.18f, paint)
                        canvas.drawCircle(hx, hy + handR * 0.48f, handR * 0.18f, paint)
                    }
                }

                // Wrist Bangles (চুড়ি) & Watch (হাতঘড়ি)
                if (c.banglesEnabled) {
                    val bCols = intArrayOf(Color.parseColor("#EF4444"), Color.parseColor("#FBBF24"), Color.parseColor("#16A34A"))
                    listOf(lHdX to lHdY, rHdX to rHdY).forEach { (hx, hy) ->
                        bCols.forEachIndexed { bi, bc ->
                            paint.color = bc
                            canvas.drawCircle(hx, hy - baseSize * (0.045f + bi * 0.022f), baseSize * 0.056f, paint)
                        }
                    }
                }
                if (c.watchEnabled) {
                    paint.color = Color.parseColor("#1E293B")
                    canvas.drawRoundRect(lHdX - baseSize * 0.068f, lHdY - baseSize * 0.09f, lHdX + baseSize * 0.068f, lHdY - baseSize * 0.03f, 4f, 4f, paint)
                    paint.color = Color.parseColor("#FBBF24")
                    canvas.drawCircle(lHdX, lHdY - baseSize * 0.06f, baseSize * 0.030f, paint)
                }

                // Action-bound props (Phone, Tea, Reading, Hip Pot, Baby Bundle, Cooking Spoon)
                when (c.action) {
                    CharacterAction.PHONE_CALL -> drawHeldProp2D(canvas, rHdX, rHdY, baseSize, HeldProp.MOBILE_PHONE, paint)
                    CharacterAction.SIP_TEA -> drawHeldProp2D(canvas, rHdX, rHdY, baseSize, HeldProp.TEA_CUP, paint)
                    CharacterAction.READ_HOLD -> drawHeldProp2D(canvas, (lHdX + rHdX) * 0.5f, (lHdY + rHdY) * 0.5f, baseSize * 1.05f, HeldProp.BOOK, paint)
                    CharacterAction.CARRY_HIP_POT -> drawHeldProp2D(canvas, -baseSize * 0.42f * sw, baseSize * 0.34f, baseSize * 1.15f, HeldProp.CLAY_POT, paint)
                    CharacterAction.COOKING_STIR -> {
                        val spoonX = rHdX + sin(phase * 4.5f) * baseSize * 0.06f
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = (baseSize * 0.026f).coerceAtLeast(2.2f)
                        paint.color = Color.parseColor("#92400E")
                        canvas.drawLine(rHdX, rHdY, spoonX, rHdY + baseSize * 0.24f, paint)
                        paint.style = Paint.Style.FILL
                        canvas.drawOval(spoonX - baseSize * 0.055f, rHdY + baseSize * 0.21f, spoonX + baseSize * 0.055f, rHdY + baseSize * 0.28f, paint)
                        // Subtle cooking steam puff
                        for (si in 0..1) {
                            val st = (timeSec * 0.8f + si * 0.5f) % 1f
                            paint.color = Color.argb(((1f - st) * 115).toInt().coerceIn(0, 255), 248, 250, 252)
                            canvas.drawCircle(spoonX, rHdY + baseSize * (0.14f - st * 0.26f), baseSize * (0.03f + st * 0.04f), paint)
                        }
                    }
                    CharacterAction.HOLD_BABY -> {
                        val bx = (lHdX + rHdX) * 0.5f
                        val by = (lHdY + rHdY) * 0.5f - baseSize * 0.04f
                        paint.style = Paint.Style.FILL
                        paint.color = Color.parseColor("#FDE68A")
                        canvas.drawRoundRect(bx - baseSize * 0.24f, by - baseSize * 0.11f, bx + baseSize * 0.24f, by + baseSize * 0.12f, baseSize * 0.11f, baseSize * 0.11f, paint)
                        paint.color = Color.parseColor("#FCA5A5")
                        canvas.drawOval(bx - baseSize * 0.14f, by - baseSize * 0.10f, bx + baseSize * 0.14f, by + baseSize * 0.11f, paint)
                        paint.color = skinColor
                        canvas.drawCircle(bx - baseSize * 0.14f, by - baseSize * 0.02f, baseSize * 0.095f, paint)
                        paint.color = Color.parseColor("#1E1B4B")
                        canvas.drawCircle(bx - baseSize * 0.17f, by - baseSize * 0.03f, baseSize * 0.015f, paint)
                    }
                    else -> if (c.heldProp != HeldProp.NONE && c.heldProp != HeldProp.HEAD_BASKET) {
                        drawHeldProp2D(canvas, rHdX, rHdY, baseSize, c.heldProp, paint)
                    }
                }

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
                canvas.rotate(rig.headTilt + listenerNodDeg + if (c.shoulderBreathEnabled && autoMicroMotion) sin(timeSec * 0.7f + index) * 2.4f else 0f)
                canvas.translate(0f, -neckY)
                canvas.translate(0f, headCenterY)
                canvas.scale(hs, hs)
                canvas.translate(0f, baseSize * 0.36f)

                val faceOutline = Color.parseColor("#231815")
                val headCy = -baseSize * 0.36f
                val headRx = baseSize * 0.305f * c.faceShape.widthScale
                val headRy = baseSize * 0.335f * c.faceShape.heightScale
                // Human-like Neck with subtle chin shadow
                paint.color = faceOutline
                canvas.drawRoundRect(-baseSize * 0.115f, -baseSize * 0.16f, baseSize * 0.115f, baseSize * 0.04f, 8f, 8f, paint)
                paint.color = skinColor
                canvas.drawRoundRect(-baseSize * 0.095f, -baseSize * 0.15f, baseSize * 0.095f, baseSize * 0.03f, 8f, 8f, paint)
                paint.color = Color.argb(42, 92, 42, 22)
                canvas.drawOval(-baseSize * 0.10f, -baseSize * 0.11f, baseSize * 0.10f, -baseSize * 0.02f, paint)
                // Left & Right Cartoon Ears with inner shadow
                val earR = baseSize * 0.078f
                listOf(-headRx * 0.96f, headRx * 0.96f).forEach { ex ->
                    paint.color = faceOutline
                    canvas.drawOval(ex - earR - 2.2f, headCy - earR * 0.95f - 2.2f, ex + earR + 2.2f, headCy + earR * 1.15f + 2.2f, paint)
                    paint.color = skinColor
                    canvas.drawOval(ex - earR, headCy - earR * 0.95f, ex + earR, headCy + earR * 1.15f, paint)
                    paint.color = Color.argb(55, 160, 82, 45)
                    canvas.drawOval(ex - earR * 0.45f, headCy - earR * 0.45f, ex + earR * 0.45f, headCy + earR * 0.55f, paint)
                }
                // Traditional Golden Earrings (ঝুমকা / দুল)
                if (c.earringsEnabled) {
                    listOf(-headRx * 0.98f, headRx * 0.98f).forEach { ex ->
                        paint.color = Color.parseColor("#FBBF24")
                        canvas.drawCircle(ex, headCy + earR * 1.15f, earR * 0.56f, paint)
                        paint.color = Color.parseColor("#DC2626")
                        canvas.drawCircle(ex, headCy + earR * 1.55f, earR * 0.36f, paint)
                    }
                }
                // Sculpted Head scaled by FaceShape (Round / Oval / Square)
                if (c.faceShape == com.example.data.model.FaceShape.SQUARE) {
                    paint.color = faceOutline
                    canvas.drawRoundRect(-headRx - 2.6f, headCy - headRy - 2.6f, headRx + 2.6f, headCy + headRy + 2.6f, baseSize * 0.16f, baseSize * 0.16f, paint)
                    paint.color = skinColor
                    canvas.drawRoundRect(-headRx, headCy - headRy, headRx, headCy + headRy, baseSize * 0.15f, baseSize * 0.15f, paint)
                } else {
                    paint.color = faceOutline
                    canvas.drawOval(-headRx - 2.6f, headCy - headRy - 2.6f, headRx + 2.6f, headCy + headRy + 2.6f, paint)
                    paint.color = skinColor
                    canvas.drawOval(-headRx, headCy - headRy, headRx, headCy + headRy, paint)
                }
                paint.color = Color.argb(38, 255, 255, 255)
                canvas.drawOval(-headRx * 0.55f, headCy - headRy * 0.65f, headRx * 0.15f, headCy - headRy * 0.15f, paint)
                if (c.softCelShading) {
                    paint.color = Color.argb(38, 67, 20, 7)
                    canvas.drawArc(-headRx, headCy - headRy, headRx, headCy + headRy, -15f, 130f, false, paint)
                }
                // Subtle time-of-day lighting tint on face & skin
                if (c.timeOfDayTintEnabled && timeOfDay != TimeOfDay.AUTO) {
                    val tintCol = timeOfDayCharacterTint(timeOfDay)
                    if (Color.alpha(tintCol) > 0) {
                        paint.color = tintCol
                        canvas.drawOval(-headRx, headCy - headRy, headRx, headCy + headRy, paint)
                    }
                }
                drawHairStyle(canvas, baseSize, c.hairStyle, hairColor, secondary, paint)
                // Salt-and-pepper temple gray streaks
                if (c.saltPepperHairEnabled && c.hairStyle != HairStyle.BALD) {
                    paint.color = Color.argb(200, 226, 232, 240)
                    canvas.drawOval(-headRx * 0.98f, headCy - headRy * 0.25f, -headRx * 0.68f, headCy + headRy * 0.14f, paint)
                    canvas.drawOval(headRx * 0.68f, headCy - headRy * 0.25f, headRx * 0.98f, headCy + headRy * 0.14f, paint)
                }
                // Traditional Beli / Gajra flower garland tucked in hair/bun
                if (c.hairFlowerEnabled) {
                    val fy = headCy - headRy * 0.62f
                    listOf(-0.20f, -0.06f, 0.08f, 0.22f).forEachIndexed { fi, fxFrac ->
                        paint.color = if (fi % 2 == 0) Color.WHITE else Color.parseColor("#FEF3C7")
                        canvas.drawCircle(headRx * fxFrac + headRx * 0.42f, fy + fi * baseSize * 0.022f, (baseSize * 0.044f).coerceAtLeast(3.5f), paint)
                    }
                }
                // Wet look rain sheen & dripping beads on forehead/hair
                if (c.wetLookEnabled) {
                    paint.color = Color.argb(95, 186, 230, 253)
                    canvas.drawOval(-headRx * 0.58f, headCy - headRy * 0.85f, headRx * 0.45f, headCy - headRy * 0.50f, paint)
                    for (wi in 0..2) {
                        val wt = (timeSec * 1.6f + wi * 0.34f) % 1f
                        val wx = headRx * (-0.52f + wi * 0.50f)
                        val wy = headCy - headRy * 0.45f + wt * headRy * 0.82f
                        paint.color = Color.argb(((1f - wt) * 210).toInt().coerceIn(0, 255), 125, 211, 252)
                        canvas.drawOval(wx - baseSize * 0.016f, wy - baseSize * 0.03f, wx + baseSize * 0.016f, wy + baseSize * 0.03f, paint)
                    }
                }
                // Yellow safety hard hat for construction workers
                if (c.clothingStyle == ClothingStyle.CONSTRUCTION_WORKER) {
                    paint.color = Color.parseColor("#FACC15")
                    canvas.drawArc(-headRx * 1.08f, headCy - headRy * 1.18f, headRx * 1.08f, headCy - headRy * 0.05f, 180f, 180f, true, paint)
                    paint.color = Color.parseColor("#EAB308")
                    canvas.drawRoundRect(-headRx * 1.20f, headCy - headRy * 0.52f, headRx * 1.20f, headCy - headRy * 0.36f, 6f, 6f, paint)
                }
                // Head Gamcha (মাথায় বাঁধা লাল-সাদা গামছা)
                if (c.headGamchaEnabled) {
                    paint.color = Color.parseColor("#DC2626")
                    canvas.drawRoundRect(-headRx * 1.04f, headCy - headRy * 0.58f, headRx * 1.04f, headCy - headRy * 0.34f, 6f, 6f, paint)
                    paint.color = Color.WHITE
                    for (gx in -3..3) {
                        val xOff = gx * headRx * 0.27f
                        canvas.drawRect(xOff - headRx * 0.05f, headCy - headRy * 0.58f, xOff + headRx * 0.05f, headCy - headRy * 0.34f, paint)
                    }
                    // Tied knot tails on side
                    paint.color = Color.parseColor("#B91C1C")
                    canvas.drawOval(headRx * 0.88f, headCy - headRy * 0.54f, headRx * 1.28f, headCy - headRy * 0.32f, paint)
                    canvas.drawRoundRect(headRx * 1.02f, headCy - headRy * 0.38f, headRx * 1.24f, headCy - headRy * 0.05f, 5f, 5f, paint)
                }
                // Basket carried on top of head
                if (c.heldProp == HeldProp.HEAD_BASKET) {
                    drawHeldProp2D(canvas, 0f, headCy - headRy * 1.02f, baseSize, HeldProp.HEAD_BASKET, paint)
                }
                // Dark circles under eyes (রাত জাগা / টেনশন)
                if (c.darkCirclesEnabled) {
                    paint.color = Color.argb(72, 71, 85, 105)
                    canvas.drawOval(-baseSize * 0.14f, -baseSize * 0.33f, -baseSize * 0.03f, -baseSize * 0.28f, paint)
                    canvas.drawOval(baseSize * 0.03f, -baseSize * 0.33f, baseSize * 0.14f, -baseSize * 0.28f, paint)
                }
                val effectiveGaze = if (autoLookAtSpeaker && !isActiveSpeaker && speakerX != null) {
                    val wantLeft = speakerX < c.x
                    val adjustedLeft = if (c.facingLeft) !wantLeft else wantLeft
                    if (adjustedLeft) EyeGazeDirection.LEFT else EyeGazeDirection.RIGHT
                } else c.eyeGaze
                drawFace(
                    canvas, 0f, -baseSize * 0.34f, baseSize * 0.255f, c.emotion,
                    c.action == CharacterAction.TALK || c.action == CharacterAction.SIT_TALK || c.action == CharacterAction.PHONE_CALL,
                    timeSec, paint, voiceAmplitude = voiceAmplitude,
                    autoMicroMotion = autoMicroMotion, blinkOffset = index * 1.17f,
                    eyeGaze = effectiveGaze, thickBrows = c.thickBrows,
                    sleepyEyes = c.sleepyEyesEnabled, skinTone = skinColor,
                    eyeCatchlightEnabled = c.eyeCatchlightEnabled
                )
                // Star / Heart eyes micro-FX
                if (c.starHeartEyesFx) {
                    val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = (baseSize * 0.13f).coerceAtLeast(10f)
                        textAlign = Paint.Align.CENTER
                    }
                    val sym = if (c.emotion == EmotionType.JOY) "❤️" else "⭐"
                    canvas.drawText(sym, -baseSize * 0.088f, -baseSize * 0.34f, fxPaint)
                    canvas.drawText(sym, baseSize * 0.088f, -baseSize * 0.34f, fxPaint)
                }
                // Blush cheeks (লজ্জা/রাগে লাল গাল)
                if (c.blushEnabled) {
                    paint.color = Color.argb(105, 244, 63, 94)
                    canvas.drawOval(-headRx * 0.68f, headCy + baseSize * 0.05f, -headRx * 0.32f, headCy + baseSize * 0.15f, paint)
                    canvas.drawOval(headRx * 0.32f, headCy + baseSize * 0.05f, headRx * 0.68f, headCy + baseSize * 0.15f, paint)
                }
                // Paan-stained red lips (পান খাওয়া লাল ঠোঁট)
                if (c.paanLipsEnabled) {
                    paint.color = Color.parseColor("#B91C1C")
                    canvas.drawOval(-baseSize * 0.068f, -baseSize * 0.23f, baseSize * 0.068f, -baseSize * 0.19f, paint)
                }
                // Goofy tooth smile (মজার/ভাঙা দাঁত)
                if (c.goofyToothEnabled) {
                    paint.color = Color.WHITE
                    canvas.drawRect(-baseSize * 0.025f, -baseSize * 0.228f, baseSize * 0.022f, -baseSize * 0.194f, paint)
                }
                // Sunglasses (কালো সানগ্লাস)
                if (c.sunglassesEnabled) {
                    paint.color = Color.parseColor("#0F172A")
                    canvas.drawRoundRect(-baseSize * 0.175f, -baseSize * 0.425f, -baseSize * 0.018f, -baseSize * 0.325f, 6f, 6f, paint)
                    canvas.drawRoundRect(baseSize * 0.018f, -baseSize * 0.425f, baseSize * 0.175f, -baseSize * 0.325f, 6f, 6f, paint)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (baseSize * 0.022f).coerceAtLeast(2f)
                    canvas.drawLine(-baseSize * 0.02f, -baseSize * 0.385f, baseSize * 0.02f, -baseSize * 0.385f, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = Color.argb(85, 255, 255, 255)
                    canvas.drawLine(-baseSize * 0.15f, -baseSize * 0.41f, -baseSize * 0.11f, -baseSize * 0.34f, paint)
                    canvas.drawLine(baseSize * 0.04f, -baseSize * 0.41f, baseSize * 0.08f, -baseSize * 0.34f, paint)
                }
                // Sindoor (সিঁদুর)
                if (c.sindoorEnabled) {
                    paint.color = Color.parseColor("#DC2626")
                    canvas.drawRoundRect(-baseSize * 0.016f, -headRy - baseSize * 0.32f, baseSize * 0.016f, -headRy - baseSize * 0.21f, 3f, 3f, paint)
                }
                // Angry vein & steam puff micro-FX
                if (c.angryVeinFx) {
                    val pulse = 0.85f + 0.25f * sin(timeSec * 12f)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (baseSize * 0.022f).coerceAtLeast(2f)
                    paint.color = Color.parseColor("#EF4444")
                    val vx = headRx * 0.58f
                    val vy = headCy - headRy * 0.52f
                    val vr = baseSize * 0.048f * pulse
                    canvas.drawArc(vx - vr * 2f, vy - vr * 2f, vx, vy, 0f, 90f, false, paint)
                    canvas.drawArc(vx, vy - vr * 2f, vx + vr * 2f, vy, 90f, 90f, false, paint)
                    canvas.drawArc(vx - vr * 2f, vy, vx, vy + vr * 2f, 270f, 90f, false, paint)
                    canvas.drawArc(vx, vy, vx + vr * 2f, vy + vr * 2f, 180f, 90f, false, paint)
                    paint.style = Paint.Style.FILL
                }
                drawFacialDetails2D(
                    canvas, 0f, -baseSize * 0.34f, baseSize * 0.255f,
                    c.facialHair, c.noseRingEnabled, c.ageWrinkles, paint,
                    facialHairColorHex = c.facialHairColorHex
                )
                // Red Nose (শীত/সর্দি/কান্নায় লাল নাক)
                if (c.redNoseEnabled) {
                    paint.color = Color.argb(145, 239, 68, 68)
                    canvas.drawCircle(0f, -baseSize * 0.315f, (baseSize * 0.038f).coerceAtLeast(3.2f), paint)
                }
                // Bandage plaster on forehead / cheek
                if (c.bandageEnabled) {
                    paint.color = Color.parseColor("#FEF3C7")
                    canvas.drawRoundRect(-baseSize * 0.19f, -baseSize * 0.49f, -baseSize * 0.07f, -baseSize * 0.44f, 4f, 4f, paint)
                    paint.color = Color.parseColor("#D97706")
                    canvas.drawCircle(-baseSize * 0.13f, -baseSize * 0.465f, (baseSize * 0.011f).coerceAtLeast(1.2f), paint)
                    paint.color = Color.parseColor("#FEF3C7")
                    canvas.drawRoundRect(headRx * 0.26f, headCy + baseSize * 0.04f, headRx * 0.62f, headCy + baseSize * 0.105f, 4f, 4f, paint)
                }
                // Cold breath vapor puffs from mouth
                if (c.coldBreathFx) {
                    for (bi in 0..2) {
                        val bt = ((timeSec * 0.9f + bi * 0.33f) % 1f)
                        val bx = baseSize * (0.08f + bt * 0.28f)
                        val by = -baseSize * 0.20f - bt * baseSize * 0.10f
                        val br = baseSize * (0.032f + bt * 0.048f)
                        paint.color = Color.argb(((1f - bt) * 140).toInt().coerceIn(0, 255), 241, 245, 249)
                        canvas.drawCircle(bx, by, br, paint)
                    }
                }
                // Mole on cheek (তিল)
                if (c.moleEnabled) {
                    paint.color = Color.parseColor("#3E2723")
                    canvas.drawCircle(-baseSize * 0.12f, -baseSize * 0.26f, (baseSize * 0.022f).coerceAtLeast(2.2f), paint)
                }
                // Sweat Drop on forehead (ঘামের ফোঁটা)
                if (c.sweatDropEnabled || c.action == CharacterAction.HEAD_HOLD_STRESS) {
                    val dropY = -baseSize * 0.50f + ((timeSec * 1.5f) % 1f) * baseSize * 0.08f
                    paint.color = Color.argb(230, 56, 189, 248)
                    val drop = Path().apply {
                        moveTo(baseSize * 0.20f, dropY - baseSize * 0.06f)
                        quadTo(baseSize * 0.26f, dropY + baseSize * 0.03f, baseSize * 0.20f, dropY + baseSize * 0.06f)
                        quadTo(baseSize * 0.14f, dropY + baseSize * 0.03f, baseSize * 0.20f, dropY - baseSize * 0.06f)
                        close()
                    }
                    canvas.drawPath(drop, paint)
                }
                if (c.action == CharacterAction.CRY || c.tearsEnabled) {
                    val tearOff = ((timeSec * 3.2f) % 1f) * baseSize * 0.22f
                    paint.color = Color.argb(225, 96, 165, 250)
                    canvas.drawCircle(-baseSize * 0.11f, -baseSize * 0.30f + tearOff, baseSize * 0.032f, paint)
                    canvas.drawCircle(baseSize * 0.11f, -baseSize * 0.30f + tearOff * 0.85f, baseSize * 0.032f, paint)
                } else if (c.action == CharacterAction.SURPRISED) {
                    val popPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#F59E0B")
                        textSize = baseSize * 0.32f
                        typeface = studioTypeface(true)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText("!", baseSize * 0.38f, -baseSize * 0.56f, popPaint)
                } else if (c.action == CharacterAction.POINT_WARNING) {
                    paint.color = Color.parseColor("#DC2626")
                    val warn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#EF4444")
                        textSize = baseSize * 0.26f
                        typeface = studioTypeface(true)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText("!", -baseSize * 0.36f, -baseSize * 0.58f, warn)
                }
                drawHeadAccessory(canvas, 0f, -baseSize * 0.36f, baseSize * 0.31f, c.accessory, secondary, paint)
                drawTraditionalDetail2D(
                    canvas = canvas,
                    headCy = headCy,
                    headR = headRx,
                    torsoW = baseSize * 0.44f,
                    detail = c.traditionalDetail,
                    bindiEnabled = c.bindiEnabled,
                    accentColor = secondary,
                    paint = paint
                )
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
                drawFace(canvas, 0f, -baseSize * 0.37f, baseSize * 0.24f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, glowingEyes = true, voiceAmplitude = voiceAmplitude, autoMicroMotion = autoMicroMotion, blinkOffset = index * 1.17f)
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
                drawFace(canvas, 0f, -baseSize * 0.32f, baseSize * 0.24f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, voiceAmplitude = voiceAmplitude, autoMicroMotion = autoMicroMotion, blinkOffset = index * 1.17f)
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
                drawFace(canvas, 0f, -baseSize * 0.14f, baseSize * 0.22f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, voiceAmplitude = voiceAmplitude, autoMicroMotion = autoMicroMotion, blinkOffset = index * 1.17f)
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
                drawFace(canvas, 0f, -baseSize * 0.08f, baseSize * 0.18f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, voiceAmplitude = voiceAmplitude, autoMicroMotion = autoMicroMotion, blinkOffset = index * 1.17f)
            }
            CharacterShape.ORB -> {
                paint.color = Color.argb(65, Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawCircle(0f, -baseSize * 0.1f, baseSize * 0.58f, paint)
                paint.color = primary
                canvas.drawCircle(0f, -baseSize * 0.1f, baseSize * 0.38f, paint)
                drawFace(canvas, 0f, -baseSize * 0.1f, baseSize * 0.24f, c.emotion, c.action == CharacterAction.TALK, timeSec, paint, glowingEyes = true, voiceAmplitude = voiceAmplitude, autoMicroMotion = autoMicroMotion, blinkOffset = index * 1.17f)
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
            ClothingStyle.LUNGI_FOTUA -> {
                // Upper Fotua shirt
                paint.color = primary
                canvas.drawRoundRect(-s * 0.36f, -s * 0.08f, s * 0.36f, s * 0.32f, s * 0.12f, s * 0.12f, paint)
                // Classic Bengali checkered Lungi wrap
                paint.color = secondary
                canvas.drawRect(-s * 0.37f, s * 0.30f, s * 0.37f, s * 0.68f, paint)
                paint.color = Color.argb(120, 255, 255, 255)
                paint.strokeWidth = (s * 0.018f).coerceAtLeast(1.5f)
                for (row in 0..2) {
                    val yy = s * (0.37f + row * 0.11f)
                    canvas.drawLine(-s * 0.37f, yy, s * 0.37f, yy, paint)
                }
                for (col in -2..2) {
                    val xx = s * (col * 0.14f)
                    canvas.drawLine(xx, s * 0.30f, xx, s * 0.68f, paint)
                }
            }
            ClothingStyle.SALWAR_KAMEEZ -> {
                paint.color = primary
                val kameez = Path().apply {
                    moveTo(-s * 0.33f, -s * 0.08f)
                    lineTo(s * 0.33f, -s * 0.08f)
                    lineTo(s * 0.42f, s * 0.62f)
                    lineTo(-s * 0.42f, s * 0.62f)
                    close()
                }
                canvas.drawPath(kameez, paint)
                paint.color = secondary
                canvas.drawRect(-s * 0.39f, s * 0.54f, s * 0.39f, s * 0.61f, paint)
                canvas.drawRoundRect(-s * 0.34f, -s * 0.04f, -s * 0.12f, s * 0.46f, 8f, 8f, paint)
            }
            ClothingStyle.POLICE_UNIFORM -> {
                paint.color = Color.parseColor("#3B82F6")
                canvas.drawRoundRect(-s * 0.37f, -s * 0.08f, s * 0.37f, s * 0.56f, s * 0.12f, s * 0.12f, paint)
                paint.color = Color.parseColor("#1E3A8A")
                canvas.drawRect(-s * 0.37f, s * 0.38f, s * 0.37f, s * 0.48f, paint)
                // Shoulder epaulets & brass badge
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawRect(-s * 0.37f, -s * 0.08f, -s * 0.18f, -s * 0.01f, paint)
                canvas.drawRect(s * 0.18f, -s * 0.08f, s * 0.37f, -s * 0.01f, paint)
                canvas.drawCircle(s * 0.16f, s * 0.14f, s * 0.06f, paint)
            }
            ClothingStyle.DOCTOR_APRON -> {
                paint.color = primary
                canvas.drawRoundRect(-s * 0.35f, -s * 0.08f, s * 0.35f, s * 0.58f, s * 0.12f, s * 0.12f, paint)
                // Crisp white lab coat panels
                paint.color = Color.parseColor("#F8FAFC")
                canvas.drawRect(-s * 0.38f, -s * 0.08f, -s * 0.08f, s * 0.62f, paint)
                canvas.drawRect(s * 0.08f, -s * 0.08f, s * 0.38f, s * 0.62f, paint)
                // Stethoscope loop around neck
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.035f).coerceAtLeast(2.5f)
                paint.color = Color.parseColor("#1E293B")
                canvas.drawArc(-s * 0.22f, -s * 0.10f, s * 0.22f, s * 0.28f, 0f, 180f, false, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#94A3B8")
                canvas.drawCircle(0f, s * 0.28f, s * 0.05f, paint)
            }
            ClothingStyle.JUBBA_IMAM -> {
                paint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(-s * 0.38f, -s * 0.08f, s * 0.38f, s * 0.70f, s * 0.14f, s * 0.14f, paint)
                paint.color = Color.parseColor("#CBD5E1")
                canvas.drawRect(-s * 0.04f, -s * 0.08f, s * 0.04f, s * 0.28f, paint)
                paint.color = Color.parseColor("#0F766E")
                canvas.drawRect(-s * 0.36f, s * 0.62f, s * 0.36f, s * 0.67f, paint)
            }
            ClothingStyle.FESTIVE_BOISHAKH -> {
                // Iconic red & white Pohela Boishakh outfit
                paint.color = Color.parseColor("#FFFDF7")
                canvas.drawRoundRect(-s * 0.37f, -s * 0.08f, s * 0.37f, s * 0.64f, s * 0.12f, s * 0.12f, paint)
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRect(-s * 0.37f, s * 0.54f, s * 0.37f, s * 0.63f, paint)
                canvas.drawRoundRect(-s * 0.12f, -s * 0.08f, s * 0.12f, s * 0.30f, 4f, 4f, paint)
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawCircle(0f, s * 0.06f, s * 0.045f, paint)
                canvas.drawCircle(0f, s * 0.18f, s * 0.045f, paint)
            }
            ClothingStyle.COLLEGE_STUDENT -> {
                paint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(-s * 0.36f, -s * 0.08f, s * 0.36f, s * 0.50f, s * 0.10f, s * 0.10f, paint)
                paint.color = secondary
                canvas.drawRect(-s * 0.36f, s * 0.42f, s * 0.36f, s * 0.54f, paint)
                paint.color = Color.parseColor("#1D4ED8")
                canvas.drawRect(-s * 0.045f, -s * 0.04f, s * 0.045f, s * 0.30f, paint)
            }
            ClothingStyle.LAWYER_COAT -> {
                paint.color = Color.parseColor("#0F172A")
                canvas.drawRoundRect(-s * 0.39f, -s * 0.08f, s * 0.39f, s * 0.66f, s * 0.12f, s * 0.12f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(-s * 0.07f, -s * 0.08f, -s * 0.01f, s * 0.16f, paint)
                canvas.drawRect(s * 0.01f, -s * 0.08f, s * 0.07f, s * 0.16f, paint)
            }
            ClothingStyle.NURSE_UNIFORM -> {
                paint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(-s * 0.37f, -s * 0.08f, s * 0.37f, s * 0.66f, s * 0.14f, s * 0.14f, paint)
                paint.color = Color.parseColor("#0EA5E9")
                canvas.drawRect(-s * 0.37f, s * 0.56f, s * 0.37f, s * 0.63f, paint)
                paint.color = Color.parseColor("#EF4444")
                canvas.drawRect(-s * 0.025f, s * 0.10f, s * 0.025f, s * 0.24f, paint)
                canvas.drawRect(-s * 0.07f, s * 0.145f, s * 0.07f, s * 0.195f, paint)
            }
            ClothingStyle.FIRE_FIGHTER -> {
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRoundRect(-s * 0.39f, -s * 0.08f, s * 0.39f, s * 0.60f, s * 0.12f, s * 0.12f, paint)
                paint.color = Color.parseColor("#FACC15")
                canvas.drawRect(-s * 0.39f, s * 0.24f, s * 0.39f, s * 0.31f, paint)
                canvas.drawRect(-s * 0.39f, s * 0.44f, s * 0.39f, s * 0.50f, paint)
            }
            ClothingStyle.GARMENT_WORKER -> {
                paint.color = primary
                canvas.drawRoundRect(-s * 0.37f, -s * 0.08f, s * 0.37f, s * 0.62f, s * 0.12f, s * 0.12f, paint)
                paint.color = Color.WHITE
                canvas.drawRoundRect(-s * 0.26f, s * 0.16f, s * 0.26f, s * 0.52f, 8f, 8f, paint)
                paint.color = Color.parseColor("#0EA5E9")
                canvas.drawRect(-s * 0.16f, s * 0.22f, s * 0.16f, s * 0.28f, paint)
            }
            ClothingStyle.SPORTS_JERSEY -> {
                paint.color = Color.parseColor("#15803D")
                canvas.drawRoundRect(-s * 0.38f, -s * 0.08f, s * 0.38f, s * 0.58f, s * 0.12f, s * 0.12f, paint)
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRect(-s * 0.38f, s * 0.08f, s * 0.38f, s * 0.20f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(0f, s * 0.32f, s * 0.09f, paint)
            }
            ClothingStyle.WINTER_SHAWL -> {
                paint.color = primary
                canvas.drawRoundRect(-s * 0.40f, -s * 0.08f, s * 0.40f, s * 0.66f, s * 0.16f, s * 0.16f, paint)
                paint.color = secondary
                canvas.drawRoundRect(-s * 0.42f, -s * 0.09f, s * 0.42f, s * 0.26f, s * 0.18f, s * 0.18f, paint)
                canvas.drawRect(-s * 0.40f, s * 0.20f, s * 0.40f, s * 0.25f, paint)
            }
            ClothingStyle.BRIDAL_LEHENGA -> {
                paint.color = Color.parseColor("#B91C1C")
                canvas.drawRoundRect(-s * 0.40f, -s * 0.08f, s * 0.40f, s * 0.72f, s * 0.16f, s * 0.16f, paint)
                paint.color = Color.parseColor("#FBBF24")
                canvas.drawRect(-s * 0.40f, s * 0.56f, s * 0.40f, s * 0.67f, paint)
                canvas.drawLine(-s * 0.32f, -s * 0.06f, s * 0.32f, s * 0.52f, paint.apply { strokeWidth = 5f })
            }
            ClothingStyle.TRAFFIC_POLICE -> {
                paint.color = Color.parseColor("#60A5FA")
                canvas.drawRoundRect(-s * 0.36f, -s * 0.06f, s * 0.36f, s * 0.48f, s * 0.14f, s * 0.14f, paint)
                paint.color = Color.parseColor("#FACC15")
                canvas.drawRect(-s * 0.36f, s * 0.12f, s * 0.36f, s * 0.18f, paint)
                canvas.drawLine(-s * 0.30f, -s * 0.04f, s * 0.30f, s * 0.42f, paint.apply { strokeWidth = 6f })
                paint.color = Color.parseColor("#1E3A8A")
                canvas.drawRect(-s * 0.36f, s * 0.38f, s * 0.36f, s * 0.48f, paint)
            }
            ClothingStyle.ANSAR_CHOWKIDAR -> {
                paint.color = Color.parseColor("#4D7C0F")
                canvas.drawRoundRect(-s * 0.36f, -s * 0.06f, s * 0.36f, s * 0.48f, s * 0.14f, s * 0.14f, paint)
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRect(-s * 0.36f, s * 0.36f, s * 0.36f, s * 0.45f, paint)
                canvas.drawCircle(-s * 0.16f, s * 0.10f, s * 0.055f, paint)
            }
            ClothingStyle.RICKSHAW_MAJHI -> {
                paint.color = Color.parseColor("#F1F5F9")
                canvas.drawRoundRect(-s * 0.30f, -s * 0.04f, s * 0.30f, s * 0.42f, s * 0.10f, s * 0.10f, paint)
                // Waist-tied red-check gamcha
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRoundRect(-s * 0.34f, s * 0.34f, s * 0.34f, s * 0.56f, 6f, 6f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(-s * 0.18f, s * 0.34f, -s * 0.12f, s * 0.56f, paint)
                canvas.drawRect(s * 0.12f, s * 0.34f, s * 0.18f, s * 0.56f, paint)
            }
            ClothingStyle.FARMER_FOLDED_LUNGI -> {
                paint.color = Color.parseColor("#E2E8F0")
                canvas.drawRoundRect(-s * 0.34f, -s * 0.06f, s * 0.34f, s * 0.30f, s * 0.12f, s * 0.12f, paint)
                // Knee-folded checkered lungi
                paint.color = secondary
                canvas.drawRoundRect(-s * 0.36f, s * 0.24f, s * 0.36f, s * 0.48f, 8f, 8f, paint)
                paint.color = Color.argb(95, 255, 255, 255)
                canvas.drawRect(-s * 0.36f, s * 0.42f, s * 0.36f, s * 0.47f, paint)
            }
            ClothingStyle.CONSTRUCTION_WORKER -> {
                paint.color = Color.parseColor("#1D4ED8")
                canvas.drawRoundRect(-s * 0.36f, -s * 0.06f, s * 0.36f, s * 0.48f, s * 0.14f, s * 0.14f, paint)
                // Hi-vis safety vest
                paint.color = Color.parseColor("#F97316")
                canvas.drawRect(-s * 0.32f, 0f, s * 0.32f, s * 0.44f, paint)
                paint.color = Color.parseColor("#EAB308")
                canvas.drawRect(-s * 0.32f, s * 0.18f, s * 0.32f, s * 0.24f, paint)
                canvas.drawRect(-s * 0.32f, s * 0.32f, s * 0.32f, s * 0.38f, paint)
            }
            ClothingStyle.JAMDANI_SAREE -> {
                paint.color = primary
                canvas.drawRoundRect(-s * 0.38f, -s * 0.06f, s * 0.38f, s * 0.68f, s * 0.14f, s * 0.14f, paint)
                paint.color = Color.parseColor("#FBBF24")
                canvas.drawRect(-s * 0.38f, s * 0.56f, s * 0.38f, s * 0.64f, paint)
                // Geometric diamond motifs
                paint.color = Color.argb(215, 254, 243, 199)
                for (di in -1..1) {
                    val dx = di * s * 0.18f
                    canvas.drawCircle(dx, s * 0.20f, s * 0.042f, paint)
                    canvas.drawCircle(dx, s * 0.40f, s * 0.042f, paint)
                }
            }
            ClothingStyle.BRIDAL_BENARASI -> {
                paint.color = Color.parseColor("#991B1B")
                canvas.drawRoundRect(-s * 0.40f, -s * 0.08f, s * 0.40f, s * 0.72f, s * 0.16f, s * 0.16f, paint)
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawRect(-s * 0.40f, s * 0.54f, s * 0.40f, s * 0.68f, paint)
                canvas.drawRect(-s * 0.34f, -s * 0.06f, -s * 0.12f, s * 0.62f, paint.apply { color = Color.argb(120, 251, 191, 36) })
                paint.color = Color.parseColor("#FEF08A")
                canvas.drawCircle(0f, s * 0.22f, s * 0.045f, paint)
                canvas.drawCircle(s * 0.16f, s * 0.38f, s * 0.038f, paint)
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
        val outlineCol = Color.parseColor("#231815")
        paint.style = Paint.Style.FILL
        paint.color = hairColor
        when (style) {
            HairStyle.SHORT -> {
                canvas.drawArc(-s * 0.33f, -s * 0.72f, s * 0.33f, -s * 0.08f, 178f, 184f, true, paint)
                // Soft sidebang tuft framing forehead
                val bangs = Path().apply {
                    moveTo(-s * 0.28f, -s * 0.44f)
                    quadTo(-s * 0.08f, -s * 0.36f, s * 0.14f, -s * 0.50f)
                    quadTo(s * 0.24f, -s * 0.48f, s * 0.30f, -s * 0.40f)
                    lineTo(s * 0.32f, -s * 0.54f)
                    lineTo(-s * 0.32f, -s * 0.54f)
                    close()
                }
                canvas.drawPath(bangs, paint)
            }
            HairStyle.CURLY -> {
                canvas.drawArc(-s * 0.33f, -s * 0.72f, s * 0.33f, -s * 0.08f, 180f, 180f, true, paint)
                val puffs = floatArrayOf(-0.24f, -0.10f, 0.05f, 0.20f)
                puffs.forEach { px ->
                    paint.color = outlineCol
                    canvas.drawCircle(s * px, -s * 0.58f, s * 0.148f, paint)
                    paint.color = hairColor
                    canvas.drawCircle(s * px, -s * 0.58f, s * 0.132f, paint)
                }
            }
            HairStyle.LONG -> {
                canvas.drawArc(-s * 0.34f, -s * 0.73f, s * 0.34f, -s * 0.10f, 180f, 180f, true, paint)
                val sideL = Path().apply {
                    moveTo(-s * 0.33f, -s * 0.46f)
                    quadTo(-s * 0.38f, -s * 0.16f, -s * 0.24f, s * 0.02f)
                    lineTo(-s * 0.22f, -s * 0.26f)
                    close()
                }
                val sideR = Path().apply {
                    moveTo(s * 0.33f, -s * 0.46f)
                    quadTo(s * 0.38f, -s * 0.16f, s * 0.24f, s * 0.02f)
                    lineTo(s * 0.22f, -s * 0.26f)
                    close()
                }
                canvas.drawPath(sideL, paint)
                canvas.drawPath(sideR, paint)
            }
            HairStyle.SPIKY -> {
                canvas.drawArc(-s * 0.33f, -s * 0.70f, s * 0.33f, -s * 0.08f, 180f, 180f, true, paint)
                val spikes = Path().apply {
                    moveTo(-s * 0.30f, -s * 0.48f)
                    lineTo(-s * 0.18f, -s * 0.80f)
                    lineTo(-s * 0.04f, -s * 0.58f)
                    lineTo(s * 0.04f, -s * 0.86f)
                    lineTo(s * 0.18f, -s * 0.58f)
                    lineTo(s * 0.30f, -s * 0.76f)
                    lineTo(s * 0.31f, -s * 0.44f)
                    close()
                }
                canvas.drawPath(spikes, paint)
            }
            HairStyle.BUN -> {
                paint.color = outlineCol
                canvas.drawCircle(0f, -s * 0.74f, s * 0.172f, paint)
                paint.color = hairColor
                canvas.drawCircle(0f, -s * 0.74f, s * 0.156f, paint)
                canvas.drawArc(-s * 0.33f, -s * 0.72f, s * 0.33f, -s * 0.08f, 180f, 180f, true, paint)
                paint.color = accentColor
                canvas.drawRoundRect(-s * 0.14f, -s * 0.65f, s * 0.14f, -s * 0.58f, 8f, 8f, paint)
            }
            HairStyle.CAP -> {
                paint.color = outlineCol
                canvas.drawArc(-s * 0.35f, -s * 0.72f, s * 0.35f, -s * 0.14f, 180f, 180f, true, paint)
                paint.color = accentColor
                canvas.drawArc(-s * 0.335f, -s * 0.705f, s * 0.335f, -s * 0.15f, 180f, 180f, true, paint)
                paint.color = outlineCol
                canvas.drawRoundRect(-s * 0.41f, -s * 0.48f, s * 0.47f, -s * 0.38f, 12f, 12f, paint)
                paint.color = accentColor
                canvas.drawRoundRect(-s * 0.39f, -s * 0.465f, s * 0.45f, -s * 0.395f, 10f, 10f, paint)
            }
            HairStyle.BRAIDED -> {
                canvas.drawArc(-s * 0.33f, -s * 0.72f, s * 0.33f, -s * 0.08f, 180f, 180f, true, paint)
                // Side braided strand over shoulder
                paint.color = hairColor
                for (b in 0..3) {
                    canvas.drawCircle(s * 0.28f, -s * 0.20f + b * s * 0.12f, s * 0.065f, paint)
                }
                paint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(s * 0.28f, s * 0.24f, s * 0.05f, paint)
            }
            HairStyle.HIJAB -> {
                paint.color = outlineCol
                canvas.drawArc(-s * 0.38f, -s * 0.76f, s * 0.38f, -s * 0.04f, 165f, 210f, true, paint)
                paint.color = accentColor
                canvas.drawArc(-s * 0.36f, -s * 0.74f, s * 0.36f, -s * 0.06f, 165f, 210f, true, paint)
                // Wrapped chin scarf edge
                canvas.drawRoundRect(-s * 0.34f, -s * 0.12f, s * 0.34f, s * 0.04f, 12f, 12f, paint)
            }
            HairStyle.BALD -> {
                // Only side tufts of hair for classic Desi comedy uncle look
                canvas.drawOval(-s * 0.33f, -s * 0.46f, -s * 0.24f, -s * 0.26f, paint)
                canvas.drawOval(s * 0.24f, -s * 0.46f, s * 0.33f, -s * 0.26f, paint)
            }
            HairStyle.SIDE_PART -> {
                canvas.drawArc(-s * 0.33f, -s * 0.72f, s * 0.33f, -s * 0.08f, 180f, 180f, true, paint)
                paint.color = Color.argb(120, 241, 245, 249)
                canvas.drawLine(-s * 0.06f, -s * 0.68f, -s * 0.06f, -s * 0.44f, paint.apply { strokeWidth = 3f })
            }
            HairStyle.LONG_CURLY -> {
                canvas.drawArc(-s * 0.34f, -s * 0.73f, s * 0.34f, -s * 0.08f, 180f, 180f, true, paint)
                for (px in floatArrayOf(-0.26f, -0.10f, 0.08f, 0.25f)) {
                    canvas.drawCircle(s * px, -s * 0.56f, s * 0.12f, paint)
                }
            }
        }
        // Glossy cartoon hair highlight sheen
        paint.color = Color.argb(58, 255, 255, 255)
        canvas.drawOval(-s * 0.20f, -s * 0.65f, s * 0.08f, -s * 0.56f, paint)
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
        voiceAmplitude: Float = -1f,
        autoMicroMotion: Boolean = true,
        blinkOffset: Float = 0f,
        eyeGaze: EyeGazeDirection = EyeGazeDirection.CENTER,
        thickBrows: Boolean = false,
        sleepyEyes: Boolean = false,
        skinTone: Int = Color.parseColor("#FDE68A"),
        eyeCatchlightEnabled: Boolean = true
    ) {
        val eyeColor = if (glowingEyes) Color.parseColor("#22D3EE") else Color.parseColor("#0F172A")
        val blinkPhase = (timeSec + blinkOffset) % 3.4f
        val blink = autoMicroMotion && (blinkPhase > 3.24f)
        paint.color = eyeColor

        // Expressive eyebrows (normal or thick Desi brows)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * (if (thickBrows) 0.165f else 0.10f)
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
            canvas.drawLine(cx - r * 0.52f, cy - r * 0.14f, cx - r * 0.16f, cy - r * 0.14f, paint)
            canvas.drawLine(cx + r * 0.16f, cy - r * 0.14f, cx + r * 0.52f, cy - r * 0.14f, paint)
        } else if (glowingEyes) {
            val eyeR = if (emotion == EmotionType.EXCITED) r * 0.17f else r * 0.14f
            canvas.drawCircle(cx - r * 0.34f, cy - r * 0.15f, eyeR, paint)
            canvas.drawCircle(cx + r * 0.34f, cy - r * 0.15f, eyeR, paint)
        } else {
            // Expressive Human-Like Cartoon Eyes with directional gaze
            val sclRx = r * 0.21f
            val sclRy = if (emotion == EmotionType.EXCITED) r * 0.22f else r * 0.19f
            val pupilR = r * 0.115f
            val gazeDx = eyeGaze.offsetX * sclRx * 0.34f
            listOf(cx - r * 0.34f, cx + r * 0.34f).forEach { ex ->
                // Dark upper lash outline & sclera oval
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                canvas.drawOval(ex - sclRx, cy - r * 0.15f - sclRy, ex + sclRx, cy - r * 0.15f + sclRy, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (r * 0.055f).coerceAtLeast(1.8f)
                paint.color = Color.parseColor("#231815")
                canvas.drawOval(ex - sclRx, cy - r * 0.15f - sclRy, ex + sclRx, cy - r * 0.15f + sclRy, paint)
                // Iris + Pupil shifted by gaze direction
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#3B2418")
                canvas.drawCircle(ex + gazeDx, cy - r * 0.13f, pupilR * 1.15f, paint)
                paint.color = Color.parseColor("#0F172A")
                canvas.drawCircle(ex + gazeDx, cy - r * 0.13f, pupilR * 0.72f, paint)
                // Crisp dual catchlight sparkles
                if (eyeCatchlightEnabled) {
                    paint.color = Color.WHITE
                    canvas.drawCircle(ex + gazeDx - pupilR * 0.42f, cy - r * 0.19f, pupilR * 0.36f, paint)
                    canvas.drawCircle(ex + gazeDx + pupilR * 0.32f, cy - r * 0.09f, pupilR * 0.18f, paint)
                }
                // Half-closed sleepy eyelid overlay
                if (sleepyEyes) {
                    paint.style = Paint.Style.FILL
                    paint.color = skinTone
                    canvas.drawRect(ex - sclRx - 1f, cy - r * 0.15f - sclRy - 1f, ex + sclRx + 1f, cy - r * 0.13f, paint)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (r * 0.07f).coerceAtLeast(2f)
                    paint.color = Color.parseColor("#231815")
                    canvas.drawLine(ex - sclRx, cy - r * 0.13f, ex + sclRx, cy - r * 0.13f, paint)
                }
            }
            paint.color = eyeColor
        }

        // Subtle sculpted human cartoon nose
        if (!glowingEyes) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (r * 0.068f).coerceAtLeast(1.8f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.argb(120, 120, 53, 15)
            canvas.drawArc(
                RectF(cx - r * 0.09f, cy - r * 0.02f, cx + r * 0.09f, cy + r * 0.14f),
                15f, 150f, false, paint
            )
            paint.style = Paint.Style.FILL
            paint.color = eyeColor
        }

        // Soft warm rosy cheeks on Joy / Excited / Calm
        if (!glowingEyes && (emotion == EmotionType.JOY || emotion == EmotionType.EXCITED || emotion == EmotionType.CALM)) {
            val cheekAlpha = if (emotion == EmotionType.CALM) 38 else 72
            paint.color = Color.argb(cheekAlpha, 244, 63, 94)
            canvas.drawOval(cx - r * 0.70f, cy + r * 0.02f, cx - r * 0.42f, cy + r * 0.22f, paint)
            canvas.drawOval(cx + r * 0.42f, cy + r * 0.02f, cx + r * 0.70f, cy + r * 0.22f, paint)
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
        speakerName: String = "",
        textColorHex: String = "#FFFFFF",
        position: SubtitlePosition = SubtitlePosition.BOTTOM,
        bgOpacity: Float = 0.80f,
        outlineEnabled: Boolean = true
    ) {
        if (w <= 4f || h <= 4f || text.isBlank()) return
        val maxTextW = (w * 0.86f).toInt().coerceAtLeast(1)
        val maxFontPx = (w * 0.048f).coerceAtLeast(6f)
        val minFontPx = minOf(18f, maxFontPx)
        val safeSubSp = if (subtitleSizeSp.isFinite()) subtitleSizeSp else 18f
        val safeDensity = if (density.isFinite() && density > 0f) density else 2.5f
        val textSizePx = (safeSubSp * safeDensity * 0.48f).coerceIn(minFontPx, maxFontPx)
        val customColor = parseHex(textColorHex, Color.WHITE)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = customColor
            textSize = textSizePx
            typeface = studioTypeface(true)
            setShadowLayer(
                if (style == SubtitleStyle.CINEMA_GLOW) 10f else 4f,
                0f,
                if (style == SubtitleStyle.CINEMA_GLOW) 0f else 2f,
                if (style == SubtitleStyle.CINEMA_GLOW) Color.parseColor("#22D3EE") else Color.BLACK
            )
        }

        val styledText: CharSequence = when (style) {
            SubtitleStyle.KARAOKE_POP -> {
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
            }
            SubtitleStyle.TYPEWRITER -> {
                val revealCount = (text.length * (progress.coerceIn(0.05f, 1f) * 1.15f)).toInt().coerceIn(1, text.length)
                text.take(revealCount)
            }
            else -> text
        }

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
        val top = when (position) {
            SubtitlePosition.TOP -> h * 0.08f
            SubtitlePosition.MIDDLE -> (h - boxH) / 2f
            SubtitlePosition.BOTTOM -> h - boxH - h * 0.06f
        }
        val bgAlphaScale = bgOpacity.coerceIn(0f, 1f)
        fun scaledAlpha(base: Int): Int = (base * bgAlphaScale).toInt().coerceIn(0, 255)

        when (style) {
            SubtitleStyle.CLASSIC_PILL -> {
                paint.color = Color.argb(scaledAlpha(220), 8, 10, 18)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 18f, 18f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = Color.argb(scaledAlpha(120), 34, 211, 238)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 18f, 18f, paint)
                paint.style = Paint.Style.FILL
            }
            SubtitleStyle.CINEMA_GLOW -> {
                paint.shader = LinearGradient(
                    0f, top - 24f, 0f, top + boxH + 24f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(scaledAlpha(210), 6, 8, 14), Color.argb(scaledAlpha(235), 6, 8, 14)),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, top - 24f, w, top + boxH + 24f, paint)
                paint.shader = null
            }
            SubtitleStyle.KARAOKE_POP -> {
                paint.color = Color.argb(scaledAlpha(230), 10, 14, 28)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 22f, 22f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = Color.argb(scaledAlpha(190), 245, 158, 11)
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
                paint.color = Color.argb(scaledAlpha(238), 15, 18, 30)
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
            SubtitleStyle.TYPEWRITER -> {
                paint.color = Color.argb(scaledAlpha(235), 9, 13, 22)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 10f, 10f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = Color.argb(scaledAlpha(185), 52, 211, 153)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 10f, 10f, paint)
                paint.style = Paint.Style.FILL
            }
            SubtitleStyle.BOUNCE_POP -> {
                paint.color = Color.argb(scaledAlpha(228), 28, 12, 42)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 24f, 24f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.argb(scaledAlpha(220), 245, 158, 11)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 24f, 24f, paint)
                paint.style = Paint.Style.FILL
            }
            SubtitleStyle.BREAKING_NEWS -> {
                paint.color = Color.argb(scaledAlpha(245), 185, 28, 28)
                canvas.drawRoundRect(left, top, left + boxW, top + boxH, 8f, 8f, paint)
                paint.color = Color.parseColor("#FACC15")
                canvas.drawRect(left, top + boxH - 6f, left + boxW, top + boxH, paint)
                val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = (textSizePx * 0.65f).coerceIn(11f, 22f)
                    typeface = studioTypeface(true)
                }
                val tagTxt = "বিশেষ সংবাদ"
                val tw = tagPaint.measureText(tagTxt) + 20f
                val th = tagPaint.textSize + 10f
                canvas.drawRoundRect(left, top - th + 4f, left + tw, top + 4f, 6f, 6f, paint)
                canvas.drawText(tagTxt, left + 10f, top - 6f, tagPaint)
            }
        }

        val bounceScale = if (style == SubtitleStyle.BOUNCE_POP) {
            val t = (progress / 0.16f).coerceIn(0f, 1f)
            0.84f + 0.16f * sin(t * PI * 0.68).toFloat() * 1.12f
        } else 1.0f

        canvas.save()
        try {
            if (bounceScale != 1.0f) {
                canvas.scale(bounceScale, bounceScale, w / 2f, top + boxH / 2f)
            }
            canvas.translate((w - maxTextW) / 2f + if (style == SubtitleStyle.DRAMA_CARD) 8f else 0f, top + 14f + extraTop / 2f)
            if (outlineEnabled) {
                val strokePaint = TextPaint(textPaint).apply {
                    setStyle(Paint.Style.STROKE)
                    strokeWidth = (textSizePx * 0.14f).coerceIn(3f, 8f)
                    strokeJoin = Paint.Join.ROUND
                    color = Color.argb(235, 0, 0, 0)
                    clearShadowLayer()
                }
                val strokeLayout = StaticLayout.Builder.obtain(styledText.toString(), 0, styledText.length, strokePaint, maxTextW)
                    .setAlignment(if (style == SubtitleStyle.DRAMA_CARD) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER)
                    .setMaxLines(3)
                    .build()
                strokeLayout.draw(canvas)
            }
            layout.draw(canvas)
        } finally {
            canvas.restore()
        }
    }

    private fun drawSplitScreenPhoneFrame(
        canvas: Canvas,
        w: Float,
        h: Float,
        timeSec: Float,
        paint: Paint
    ) {
        val midX = w / 2f
        val barW = (w * 0.010f).coerceIn(4f, 10f)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(235, 245, 158, 11)
        canvas.drawRect(midX - barW / 2f, 0f, midX + barW / 2f, h, paint)
        // Soft center phone-call badge
        val pulse = 0.88f + 0.12f * sin(timeSec * 5f)
        val r = (minOf(w, h) * 0.055f * pulse).coerceIn(18f, 44f)
        paint.color = Color.argb(240, 15, 23, 42)
        canvas.drawCircle(midX, h * 0.42f, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.parseColor("#F59E0B")
        canvas.drawCircle(midX, h * 0.42f, r, paint)
        paint.style = Paint.Style.FILL
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = r * 1.05f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("📞", midX, h * 0.42f + r * 0.36f, tp)
    }

    private fun drawFrameOverlay(
        canvas: Canvas,
        w: Float,
        h: Float,
        overlay: FrameOverlay,
        timeSec: Float,
        paint: Paint
    ) {
        val prevShader = paint.shader
        val prevStyle = paint.style
        when (overlay) {
            FrameOverlay.VIGNETTE -> {
                paint.shader = RadialGradient(
                    w / 2f, h / 2f, maxOf(w, h) * 0.72f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(145, 0, 0, 0)),
                    floatArrayOf(0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            FrameOverlay.VINTAGE_FLASHBACK -> {
                paint.color = Color.argb(62, 180, 130, 70)
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = RadialGradient(
                    w / 2f, h / 2f, maxOf(w, h) * 0.68f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(165, 38, 24, 12)),
                    floatArrayOf(0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            FrameOverlay.FILM_GRAIN -> {
                val seed = (timeSec * 16f).toInt()
                paint.color = Color.argb(46, 255, 255, 255)
                for (i in 0 until 45) {
                    val px = (((i * 7919 + seed * 104729) and 0x7FFF) / 32767f) * w
                    val py = (((i * 6271 + seed * 13007) and 0x7FFF) / 32767f) * h
                    canvas.drawCircle(px, py, 1.8f, paint)
                }
                paint.color = Color.argb(36, 0, 0, 0)
                for (i in 0 until 2) {
                    val lx = (((i * 4219 + seed * 5381) and 0x7FFF) / 32767f) * w
                    canvas.drawRect(lx, 0f, lx + 1.5f, h, paint)
                }
            }
            FrameOverlay.SOFT_BORDER -> {
                val pad = (minOf(w, h) * 0.025f).coerceIn(8f, 24f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (minOf(w, h) * 0.008f).coerceIn(3f, 8f)
                paint.color = Color.argb(200, 245, 198, 92)
                canvas.drawRoundRect(pad, pad, w - pad, h - pad, 20f, 20f, paint)
            }
            FrameOverlay.NONE -> Unit
        }
        paint.shader = prevShader
        paint.style = prevStyle
    }

    internal fun drawTimeJumpCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        progress: Float,
        paint: Paint
    ) {
        val p = progress.coerceIn(0f, 1f)
        val fadeIn = (p / 0.22f).coerceIn(0f, 1f)
        val fadeOut = ((1f - p) / 0.25f).coerceIn(0f, 1f)
        val alphaFactor = minOf(fadeIn, fadeOut).coerceIn(0f, 1f)
        if (alphaFactor <= 0.02f) return
        val alpha = (alphaFactor * 255).toInt()
        val prevStyle = paint.style
        val prevAlpha = paint.alpha
        // Cinema backdrop
        paint.style = Paint.Style.FILL
        paint.color = Color.argb((alpha * 0.88f).toInt(), 9, 13, 22)
        canvas.drawRect(0f, 0f, w, h, paint)
        // Golden divider lines above & below text
        val lineW = (minOf(w, h) * 0.42f) * (0.4f + 0.6f * fadeIn)
        val cx = w / 2f
        val cy = h / 2f
        paint.color = Color.argb((alpha * 0.92f).toInt(), 245, 158, 11)
        paint.strokeWidth = (minOf(w, h) * 0.006f).coerceIn(2f, 5f)
        canvas.drawLine(cx - lineW, cy - minOf(w, h) * 0.085f, cx + lineW, cy - minOf(w, h) * 0.085f, paint)
        canvas.drawLine(cx - lineW, cy + minOf(w, h) * 0.085f, cx + lineW, cy + minOf(w, h) * 0.085f, paint)
        // Title text
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 255, 248, 220)
            textSize = (minOf(w, h) * 0.072f).coerceIn(22f, 64f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(text.take(36), cx, cy + tp.textSize * 0.34f, tp)
        paint.style = prevStyle
        paint.alpha = prevAlpha
    }

    internal fun drawBreakingNewsTicker(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        timeSec: Float,
        paint: Paint
    ) {
        val barH = (h * 0.068f).coerceIn(28f, 54f)
        val top = h - barH
        val badgeW = (w * 0.20f).coerceIn(72f, 150f)
        val prevStyle = paint.style
        // Dark translucent ticker strip
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(230, 15, 23, 42)
        canvas.drawRect(0f, top, w, h, paint)
        // Top amber accent hairline
        paint.color = Color.argb(245, 245, 158, 11)
        canvas.drawRect(0f, top, w, top + 3f, paint)
        // Scrolling text clipped right of badge
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            textSize = (barH * 0.50f).coerceIn(13f, 24f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.LEFT
        }
        val clean = text.trim()
        val msgW = tp.measureText(clean).coerceAtLeast(1f)
        val trackW = (w - badgeW) + msgW + 60f
        val scrollOffset = (timeSec * (w * 0.14f).coerceIn(65f, 150f)) % trackW
        val drawX = w - scrollOffset
        canvas.save()
        canvas.clipRect(badgeW, top, w, h)
        canvas.drawText(clean, drawX, top + barH * 0.68f, tp)
        canvas.restore()
        // Red "ব্রেকিং" badge on the left
        paint.color = Color.parseColor("#DC2626")
        canvas.drawRect(0f, top, badgeW, h, paint)
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (barH * 0.46f).coerceIn(12f, 22f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ব্রেকিং", badgeW / 2f, top + barH * 0.67f, bp)
        paint.style = prevStyle
    }

    internal fun drawFacialDetails2D(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        facialHair: FacialHairStyle,
        noseRing: Boolean,
        ageWrinkles: Boolean,
        paint: Paint,
        facialHairColorHex: String = ""
    ) {
        val prevStyle = paint.style
        // Age lines (forehead + subtle under-eye smile creases)
        if (ageWrinkles) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (r * 0.042f).coerceAtLeast(1.4f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.argb(115, 110, 62, 34)
            canvas.drawLine(cx - r * 0.34f, cy - r * 0.62f, cx + r * 0.34f, cy - r * 0.62f, paint)
            canvas.drawLine(cx - r * 0.22f, cy - r * 0.50f, cx + r * 0.22f, cy - r * 0.50f, paint)
            canvas.drawArc(cx - r * 0.50f, cy - r * 0.02f, cx - r * 0.20f, cy + r * 0.14f, 20f, 140f, false, paint)
            canvas.drawArc(cx + r * 0.20f, cy - r * 0.02f, cx + r * 0.50f, cy + r * 0.14f, 20f, 140f, false, paint)
        }
        // Traditional Bengali golden nose ring (নাকফুল)
        if (noseRing) {
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#FBBF24")
            canvas.drawCircle(cx + r * 0.13f, cy + r * 0.08f, (r * 0.068f).coerceAtLeast(2.2f), paint)
            paint.color = Color.parseColor("#EF4444")
            canvas.drawCircle(cx + r * 0.13f, cy + r * 0.08f, (r * 0.032f).coerceAtLeast(1.1f), paint)
        }
        // Beard & Mustache
        if (facialHair != FacialHairStyle.NONE) {
            val isWhite = facialHair == FacialHairStyle.WHITE_MUSTACHE || facialHair == FacialHairStyle.WHITE_BEARD
            val defaultHairCol = if (isWhite) Color.parseColor("#E2E8F0") else Color.parseColor("#1E1B4B")
            val hairCol = if (facialHairColorHex.isNotBlank()) parseHex(facialHairColorHex, defaultHairCol) else defaultHairCol
            val edgeCol = Color.parseColor("#231815")
            if (facialHair == FacialHairStyle.FULL_BEARD || facialHair == FacialHairStyle.WHITE_BEARD) {
                val beardPath = Path().apply {
                    moveTo(cx - r * 0.88f, cy + r * 0.04f)
                    quadTo(cx - r * 0.86f, cy + r * 0.96f, cx, cy + r * 1.10f)
                    quadTo(cx + r * 0.86f, cy + r * 0.96f, cx + r * 0.88f, cy + r * 0.04f)
                    lineTo(cx + r * 0.56f, cy + r * 0.18f)
                    quadTo(cx, cy + r * 0.62f, cx - r * 0.56f, cy + r * 0.18f)
                    close()
                }
                paint.style = Paint.Style.FILL
                paint.color = hairCol
                canvas.drawPath(beardPath, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = edgeCol
                canvas.drawPath(beardPath, paint)
            }
            // Curved mustache above lip
            val stPath = Path().apply {
                moveTo(cx, cy + r * 0.14f)
                quadTo(cx - r * 0.24f, cy + r * 0.04f, cx - r * 0.42f, cy + r * 0.24f)
                quadTo(cx - r * 0.18f, cy + r * 0.24f, cx, cy + r * 0.19f)
                quadTo(cx + r * 0.18f, cy + r * 0.24f, cx + r * 0.42f, cy + r * 0.24f)
                quadTo(cx + r * 0.24f, cy + r * 0.04f, cx, cy + r * 0.14f)
                close()
            }
            paint.style = Paint.Style.FILL
            paint.color = hairCol
            canvas.drawPath(stPath, paint)
        }
        paint.style = prevStyle
    }

    internal fun drawHeldProp2D(
        canvas: Canvas,
        hx: Float,
        hy: Float,
        s: Float,
        prop: HeldProp,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val outline = Color.parseColor("#231815")
        when (prop) {
            HeldProp.TEA_CUP -> {
                paint.style = Paint.Style.FILL
                paint.color = outline
                canvas.drawRoundRect(hx - s * 0.09f - 2f, hy - s * 0.15f - 2f, hx + s * 0.09f + 2f, hy + s * 0.02f + 2f, 6f, 6f, paint)
                paint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(hx - s * 0.09f, hy - s * 0.15f, hx + s * 0.09f, hy + s * 0.02f, 5f, 5f, paint)
                paint.color = Color.parseColor("#92400E")
                canvas.drawOval(hx - s * 0.075f, hy - s * 0.17f, hx + s * 0.075f, hy - s * 0.12f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = Color.argb(135, 255, 255, 255)
                canvas.drawLine(hx - s * 0.03f, hy - s * 0.19f, hx - s * 0.01f, hy - s * 0.28f, paint)
                canvas.drawLine(hx + s * 0.03f, hy - s * 0.19f, hx + s * 0.05f, hy - s * 0.29f, paint)
            }
            HeldProp.MOBILE_PHONE -> {
                paint.style = Paint.Style.FILL
                paint.color = outline
                canvas.drawRoundRect(hx - s * 0.058f, hy - s * 0.17f, hx + s * 0.068f, hy + s * 0.04f, 6f, 6f, paint)
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawRoundRect(hx - s * 0.042f, hy - s * 0.145f, hx + s * 0.052f, hy + s * 0.01f, 4f, 4f, paint)
            }
            HeldProp.BOOK -> {
                paint.style = Paint.Style.FILL
                paint.color = outline
                canvas.drawRoundRect(hx - s * 0.13f - 2f, hy - s * 0.15f - 2f, hx + s * 0.13f + 2f, hy + s * 0.08f + 2f, 5f, 5f, paint)
                paint.color = Color.parseColor("#2563EB")
                canvas.drawRoundRect(hx - s * 0.13f, hy - s * 0.15f, hx + s * 0.13f, hy + s * 0.08f, 4f, 4f, paint)
                paint.color = Color.parseColor("#FDE68A")
                canvas.drawRect(hx - s * 0.09f, hy - s * 0.09f, hx + s * 0.09f, hy - s * 0.03f, paint)
            }
            HeldProp.UMBRELLA -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.036f).coerceAtLeast(3f)
                paint.color = outline
                canvas.drawLine(hx, hy + s * 0.02f, hx, hy - s * 0.96f, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#EF4444")
                canvas.drawArc(hx - s * 0.56f, hy - s * 1.18f, hx + s * 0.56f, hy - s * 0.62f, 180f, 180f, true, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = outline
                canvas.drawArc(hx - s * 0.56f, hy - s * 1.18f, hx + s * 0.56f, hy - s * 0.62f, 180f, 180f, true, paint)
            }
            HeldProp.WALKING_STICK -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.044f).coerceAtLeast(4f)
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.parseColor("#78350F")
                canvas.drawLine(hx, hy - s * 0.06f, hx + s * 0.06f, hy + s * 0.56f, paint)
                canvas.drawArc(hx - s * 0.09f, hy - s * 0.14f, hx + s * 0.02f, hy - s * 0.02f, 180f, 180f, false, paint)
            }
            HeldProp.BAZAR_BAG -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.parseColor("#92400E")
                canvas.drawArc(hx - s * 0.10f, hy - s * 0.02f, hx + s * 0.10f, hy + s * 0.16f, 180f, 180f, false, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#D97706")
                canvas.drawRoundRect(hx - s * 0.15f, hy + s * 0.06f, hx + s * 0.15f, hy + s * 0.38f, 6f, 6f, paint)
                paint.color = Color.parseColor("#16A34A")
                canvas.drawCircle(hx - s * 0.06f, hy + s * 0.04f, s * 0.05f, paint)
                paint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(hx + s * 0.06f, hy + s * 0.04f, s * 0.045f, paint)
            }
            HeldProp.SCHOOL_BAG -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#1D4ED8")
                canvas.drawRoundRect(hx - s * 0.14f, hy + s * 0.02f, hx + s * 0.14f, hy + s * 0.36f, 8f, 8f, paint)
                paint.color = Color.parseColor("#60A5FA")
                canvas.drawRoundRect(hx - s * 0.10f, hy + s * 0.16f, hx + s * 0.10f, hy + s * 0.30f, 5f, 5f, paint)
            }
            HeldProp.TORCHLIGHT -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(72, 254, 240, 138)
                val beam = Path().apply {
                    moveTo(hx + s * 0.14f, hy - s * 0.04f)
                    lineTo(hx + s * 0.68f, hy - s * 0.28f)
                    lineTo(hx + s * 0.68f, hy + s * 0.22f)
                    close()
                }
                canvas.drawPath(beam, paint)
                paint.color = Color.parseColor("#334155")
                canvas.drawRoundRect(hx - s * 0.08f, hy - s * 0.05f, hx + s * 0.15f, hy + s * 0.05f, 4f, 4f, paint)
                paint.color = Color.parseColor("#FEF08A")
                canvas.drawCircle(hx + s * 0.15f, hy, s * 0.045f, paint)
            }
            HeldProp.FLUTE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#B45309")
                canvas.drawRoundRect(hx - s * 0.06f, hy - s * 0.04f, hx + s * 0.38f, hy + s * 0.03f, 4f, 4f, paint)
                paint.color = Color.parseColor("#1E293B")
                for (i in 0..3) {
                    canvas.drawCircle(hx + s * (0.06f + i * 0.075f), hy - s * 0.005f, s * 0.015f, paint)
                }
            }
            HeldProp.KETTLE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#64748B")
                canvas.drawCircle(hx, hy + s * 0.12f, s * 0.13f, paint)
                paint.color = Color.parseColor("#94A3B8")
                canvas.drawOval(hx - s * 0.09f, hy - s * 0.02f, hx + s * 0.09f, hy + s * 0.06f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.parseColor("#334155")
                canvas.drawLine(hx + s * 0.10f, hy + s * 0.12f, hx + s * 0.22f, hy + s * 0.02f, paint)
            }
            HeldProp.SICKLE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#78350F")
                canvas.drawRoundRect(hx - s * 0.03f, hy - s * 0.08f, hx + s * 0.03f, hy + s * 0.08f, 3f, 3f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.042f).coerceAtLeast(3.5f)
                paint.color = Color.parseColor("#CBD5E1")
                canvas.drawArc(hx - s * 0.10f, hy - s * 0.34f, hx + s * 0.26f, hy - s * 0.02f, 200f, 185f, false, paint)
            }
            HeldProp.HAND_FAN -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#D97706")
                canvas.drawOval(hx - s * 0.16f, hy - s * 0.30f, hx + s * 0.16f, hy - s * 0.04f, paint)
                paint.color = Color.parseColor("#FDE68A")
                canvas.drawOval(hx - s * 0.12f, hy - s * 0.26f, hx + s * 0.12f, hy - s * 0.08f, paint)
                paint.color = Color.parseColor("#78350F")
                canvas.drawRect(hx - s * 0.02f, hy - s * 0.06f, hx + s * 0.02f, hy + s * 0.12f, paint)
            }
            HeldProp.BROOM -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.032f).coerceAtLeast(2.8f)
                paint.color = Color.parseColor("#78350F")
                canvas.drawLine(hx, hy - s * 0.26f, hx, hy + s * 0.16f, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#D97706")
                val br = Path().apply {
                    moveTo(hx - s * 0.04f, hy + s * 0.12f)
                    lineTo(hx + s * 0.04f, hy + s * 0.12f)
                    lineTo(hx + s * 0.14f, hy + s * 0.36f)
                    lineTo(hx - s * 0.14f, hy + s * 0.36f)
                    close()
                }
                canvas.drawPath(br, paint)
            }
            HeldProp.NEWSPAPER -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#F1F5F9")
                canvas.drawRoundRect(hx - s * 0.18f, hy - s * 0.14f, hx + s * 0.18f, hy + s * 0.12f, 4f, 4f, paint)
                paint.color = Color.parseColor("#334155")
                canvas.drawRect(hx - s * 0.14f, hy - s * 0.09f, hx + s * 0.14f, hy - s * 0.05f, paint)
                canvas.drawRect(hx - s * 0.14f, hy - s * 0.02f, hx + s * 0.02f, hy + s * 0.01f, paint)
                canvas.drawRect(hx - s * 0.14f, hy + s * 0.04f, hx + s * 0.10f, hy + s * 0.07f, paint)
            }
            HeldProp.CRICKET_BAT -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#1E293B")
                canvas.drawRoundRect(hx - s * 0.025f, hy - s * 0.06f, hx + s * 0.025f, hy + s * 0.10f, 3f, 3f, paint)
                paint.color = Color.parseColor("#EAB308")
                canvas.drawRoundRect(hx - s * 0.07f, hy + s * 0.08f, hx + s * 0.07f, hy + s * 0.42f, 6f, 6f, paint)
            }
            HeldProp.CLAY_POT -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#B45309")
                canvas.drawCircle(hx, hy + s * 0.06f, s * 0.14f, paint)
                paint.color = Color.parseColor("#92400E")
                canvas.drawOval(hx - s * 0.07f, hy - s * 0.10f, hx + s * 0.07f, hy - s * 0.02f, paint)
            }
            HeldProp.TIFFIN_BOX -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#94A3B8")
                canvas.drawRoundRect(hx - s * 0.10f, hy + s * 0.04f, hx + s * 0.10f, hy + s * 0.24f, 6f, 6f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = Color.parseColor("#475569")
                canvas.drawLine(hx - s * 0.10f, hy + s * 0.11f, hx + s * 0.10f, hy + s * 0.11f, paint)
                canvas.drawLine(hx - s * 0.10f, hy + s * 0.17f, hx + s * 0.10f, hy + s * 0.17f, paint)
                paint.style = Paint.Style.FILL
            }
            HeldProp.MURI_CONE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#E5E7EB")
                val cone = Path().apply {
                    moveTo(hx - s * 0.10f, hy - s * 0.12f)
                    lineTo(hx + s * 0.10f, hy - s * 0.12f)
                    lineTo(hx, hy + s * 0.12f)
                    close()
                }
                canvas.drawPath(cone, paint)
                paint.color = Color.parseColor("#FDE68A")
                canvas.drawCircle(hx, hy - s * 0.12f, s * 0.075f, paint)
            }
            HeldProp.TEA_TRAY -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#64748B")
                canvas.drawRoundRect(hx - s * 0.22f, hy + s * 0.02f, hx + s * 0.22f, hy + s * 0.08f, 4f, 4f, paint)
                paint.color = Color.WHITE
                canvas.drawRoundRect(hx - s * 0.14f, hy - s * 0.10f, hx - s * 0.03f, hy + s * 0.02f, 3f, 3f, paint)
                canvas.drawRoundRect(hx + s * 0.03f, hy - s * 0.10f, hx + s * 0.14f, hy + s * 0.02f, 3f, 3f, paint)
            }
            HeldProp.SUITCASE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#334155")
                canvas.drawRoundRect(hx - s * 0.18f, hy + s * 0.06f, hx + s * 0.18f, hy + s * 0.30f, 8f, 8f, paint)
                paint.color = Color.parseColor("#FBBF24")
                canvas.drawRect(hx - s * 0.04f, hy + s * 0.08f, hx + s * 0.04f, hy + s * 0.12f, paint)
            }
            HeldProp.MICROPHONE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#1E293B")
                canvas.drawRoundRect(hx - s * 0.025f, hy - s * 0.14f, hx + s * 0.025f, hy + s * 0.08f, 4f, 4f, paint)
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRoundRect(hx - s * 0.055f, hy - s * 0.19f, hx + s * 0.055f, hy - s * 0.10f, 4f, 4f, paint)
                paint.color = Color.parseColor("#334155")
                canvas.drawCircle(hx, hy - s * 0.21f, s * 0.052f, paint)
            }
            HeldProp.OAR -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.036f).coerceAtLeast(3f)
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.parseColor("#78350F")
                canvas.drawLine(hx - s * 0.02f, hy - s * 0.44f, hx + s * 0.08f, hy + s * 0.40f, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#B45309")
                canvas.drawOval(hx + s * 0.01f, hy + s * 0.30f, hx + s * 0.17f, hy + s * 0.58f, paint)
            }
            HeldProp.LETTER -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#FEF9C3")
                canvas.drawRoundRect(hx - s * 0.12f, hy - s * 0.09f, hx + s * 0.12f, hy + s * 0.07f, 3f, 3f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = Color.parseColor("#B45309")
                canvas.drawLine(hx - s * 0.12f, hy - s * 0.09f, hx, hy + s * 0.01f, paint)
                canvas.drawLine(hx + s * 0.12f, hy - s * 0.09f, hx, hy + s * 0.01f, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#DC2626")
                canvas.drawCircle(hx, hy + s * 0.01f, s * 0.020f, paint)
            }
            HeldProp.WATER_BOTTLE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#BAE6FD")
                canvas.drawRoundRect(hx - s * 0.055f, hy - s * 0.14f, hx + s * 0.055f, hy + s * 0.08f, 6f, 6f, paint)
                paint.color = Color.parseColor("#0284C7")
                canvas.drawRect(hx - s * 0.055f, hy - s * 0.04f, hx + s * 0.055f, hy + s * 0.02f, paint)
                paint.color = Color.parseColor("#1D4ED8")
                canvas.drawRoundRect(hx - s * 0.03f, hy - s * 0.18f, hx + s * 0.03f, hy - s * 0.14f, 2f, 2f, paint)
            }
            HeldProp.CRUTCH -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.030f).coerceAtLeast(2.6f)
                paint.color = Color.parseColor("#64748B")
                canvas.drawLine(hx - s * 0.05f, hy - s * 0.18f, hx, hy + s * 0.56f, paint)
                canvas.drawLine(hx + s * 0.05f, hy - s * 0.18f, hx, hy + s * 0.56f, paint)
                paint.strokeWidth = (s * 0.044f).coerceAtLeast(4f)
                paint.color = Color.parseColor("#334155")
                canvas.drawLine(hx - s * 0.08f, hy - s * 0.18f, hx + s * 0.08f, hy - s * 0.18f, paint)
            }
            HeldProp.HEAD_BASKET -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#D97706")
                val bPath = Path().apply {
                    moveTo(hx - s * 0.24f, hy - s * 0.08f)
                    lineTo(hx + s * 0.24f, hy - s * 0.08f)
                    lineTo(hx + s * 0.17f, hy + s * 0.05f)
                    lineTo(hx - s * 0.17f, hy + s * 0.05f)
                    close()
                }
                canvas.drawPath(bPath, paint)
                paint.color = Color.parseColor("#16A34A")
                canvas.drawCircle(hx - s * 0.09f, hy - s * 0.10f, s * 0.065f, paint)
                paint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(hx + s * 0.02f, hy - s * 0.11f, s * 0.060f, paint)
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawCircle(hx + s * 0.11f, hy - s * 0.09f, s * 0.055f, paint)
            }
            HeldProp.HURRICANE_LAMP -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(110, 251, 191, 36)
                canvas.drawCircle(hx, hy + s * 0.10f, s * 0.20f, paint)
                paint.color = Color.parseColor("#78350F")
                canvas.drawRoundRect(hx - s * 0.09f, hy + s * 0.20f, hx + s * 0.09f, hy + s * 0.30f, 4f, 4f, paint)
                paint.color = Color.parseColor("#FEF08A")
                canvas.drawOval(hx - s * 0.08f, hy - s * 0.02f, hx + s * 0.08f, hy + s * 0.20f, paint)
                paint.color = Color.parseColor("#F97316")
                canvas.drawOval(hx - s * 0.03f, hy + s * 0.05f, hx + s * 0.03f, hy + s * 0.15f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.018f).coerceAtLeast(1.8f)
                paint.color = Color.parseColor("#92400E")
                canvas.drawArc(hx - s * 0.10f, hy - s * 0.16f, hx + s * 0.10f, hy + s * 0.02f, 180f, 180f, false, paint)
                paint.style = Paint.Style.FILL
            }
            HeldProp.EKTARA -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.028f).coerceAtLeast(2.4f)
                paint.color = Color.parseColor("#92400E")
                canvas.drawLine(hx - s * 0.05f, hy - s * 0.34f, hx - s * 0.02f, hy + s * 0.18f, paint)
                canvas.drawLine(hx + s * 0.05f, hy - s * 0.34f, hx + s * 0.02f, hy + s * 0.18f, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#D97706")
                canvas.drawCircle(hx, hy + s * 0.20f, s * 0.11f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.5f
                paint.color = Color.WHITE
                canvas.drawLine(hx, hy - s * 0.32f, hx, hy + s * 0.22f, paint)
                paint.style = Paint.Style.FILL
            }
            HeldProp.FISH_VEGGIES -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#D97706")
                canvas.drawRoundRect(hx - s * 0.18f, hy + s * 0.02f, hx + s * 0.18f, hy + s * 0.20f, 6f, 6f, paint)
                paint.color = Color.parseColor("#94A3B8")
                canvas.drawOval(hx - s * 0.14f, hy - s * 0.06f, hx + s * 0.10f, hy + s * 0.06f, paint)
                paint.color = Color.parseColor("#16A34A")
                canvas.drawOval(hx + s * 0.02f, hy - s * 0.10f, hx + s * 0.16f, hy + s * 0.05f, paint)
            }
            HeldProp.FOOD_PLATE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#E2E8F0")
                canvas.drawOval(hx - s * 0.20f, hy - s * 0.02f, hx + s * 0.20f, hy + s * 0.10f, paint)
                paint.color = Color.WHITE
                canvas.drawOval(hx - s * 0.13f, hy - s * 0.08f, hx + s * 0.05f, hy + s * 0.04f, paint)
                paint.color = Color.parseColor("#EA580C")
                canvas.drawCircle(hx + s * 0.09f, hy - s * 0.02f, s * 0.045f, paint)
            }
            HeldProp.CLAY_TEA_CUP -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#C2410C")
                canvas.drawRoundRect(hx - s * 0.07f, hy - s * 0.10f, hx + s * 0.07f, hy + s * 0.08f, 5f, 5f, paint)
                paint.color = Color.parseColor("#78350F")
                canvas.drawOval(hx - s * 0.06f, hy - s * 0.11f, hx + s * 0.06f, hy - s * 0.07f, paint)
            }
            HeldProp.BUCKET_MUG -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#0EA5E9")
                val bk = Path().apply {
                    moveTo(hx - s * 0.13f, hy + s * 0.04f)
                    lineTo(hx + s * 0.13f, hy + s * 0.04f)
                    lineTo(hx + s * 0.10f, hy + s * 0.30f)
                    lineTo(hx - s * 0.10f, hy + s * 0.30f)
                    close()
                }
                canvas.drawPath(bk, paint)
                paint.color = Color.parseColor("#EF4444")
                canvas.drawRoundRect(hx + s * 0.08f, hy + s * 0.02f, hx + s * 0.18f, hy + s * 0.14f, 4f, 4f, paint)
            }
            HeldProp.TEA_FLASK -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#0F766E")
                canvas.drawRoundRect(hx - s * 0.075f, hy - s * 0.24f, hx + s * 0.075f, hy + s * 0.14f, 6f, 6f, paint)
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawRoundRect(hx - s * 0.08f, hy - s * 0.29f, hx + s * 0.08f, hy - s * 0.22f, 4f, 4f, paint)
            }
            HeldProp.NOTEBOOK_PEN -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawRoundRect(hx - s * 0.12f, hy - s * 0.14f, hx + s * 0.10f, hy + s * 0.14f, 4f, 4f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(hx - s * 0.08f, hy - s * 0.10f, hx + s * 0.06f, hy + s * 0.10f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.022f).coerceAtLeast(2f)
                paint.color = Color.parseColor("#0F172A")
                canvas.drawLine(hx + s * 0.06f, hy - s * 0.12f, hx + s * 0.16f, hy + s * 0.08f, paint)
                paint.style = Paint.Style.FILL
            }
            HeldProp.OFFICE_FILE -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#1D4ED8")
                canvas.drawRoundRect(hx - s * 0.14f, hy - s * 0.16f, hx + s * 0.14f, hy + s * 0.16f, 5f, 5f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(hx - s * 0.08f, hy - s * 0.06f, hx + s * 0.08f, hy + s * 0.04f, paint)
            }
            HeldProp.NONE -> Unit
        }
        paint.style = prevStyle
    }

    internal fun timeOfDayCharacterTint(timeOfDay: TimeOfDay): Int = when (timeOfDay) {
        TimeOfDay.DAWN -> Color.argb(32, 251, 146, 60)
        TimeOfDay.NOON -> Color.argb(24, 254, 249, 195)
        TimeOfDay.GOLDEN_HOUR -> Color.argb(46, 245, 158, 11)
        TimeOfDay.EVENING -> Color.argb(42, 79, 70, 229)
        TimeOfDay.MIDNIGHT -> Color.argb(64, 15, 23, 42)
        TimeOfDay.AUTO -> Color.TRANSPARENT
    }

    internal fun drawFloatingCalloutTitle(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        progress: Float,
        paint: Paint
    ) {
        val p = progress.coerceIn(0f, 1f)
        if (p < 0.08f || p > 0.90f) return
        val fadeIn = ((p - 0.08f) / 0.12f).coerceIn(0f, 1f)
        val fadeOut = ((0.90f - p) / 0.14f).coerceIn(0f, 1f)
        val alphaFactor = minOf(fadeIn, fadeOut).coerceIn(0f, 1f)
        val popScale = (0.75f + 0.25f * sin(fadeIn * PI * 0.65).toFloat()).coerceIn(0.75f, 1.12f)
        val cx = w / 2f
        val cy = h * 0.24f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alphaFactor * 255).toInt(), 254, 240, 138)
            textSize = (minOf(w, h) * 0.066f).coerceIn(20f, 52f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        val tw = tp.measureText(text.take(36))
        val th = tp.textSize * 1.48f
        val prevStyle = paint.style
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(popScale, popScale)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb((alphaFactor * 215).toInt(), 15, 23, 42)
        canvas.drawRoundRect(-tw / 2f - 24f, -th * 0.62f, tw / 2f + 24f, th * 0.38f, th * 0.45f, th * 0.45f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.argb((alphaFactor * 240).toInt(), 245, 158, 11)
        canvas.drawRoundRect(-tw / 2f - 24f, -th * 0.62f, tw / 2f + 24f, th * 0.38f, th * 0.45f, th * 0.45f, paint)
        canvas.drawText(text.take(36), 0f, tp.textSize * 0.24f, tp)
        canvas.restore()
        paint.style = prevStyle
    }

    fun drawVideoProgressBar(
        canvas: Canvas,
        width: Float,
        height: Float,
        progress: Float,
        atTop: Boolean = true
    ) {
        val barH = (minOf(width, height) * 0.011f).coerceIn(4f, 10f)
        val top = if (atTop) 0f else height - barH
        val p = progress.coerceIn(0f, 1f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.argb(120, 15, 23, 42)
        canvas.drawRect(0f, top, width, top + barH, paint)
        paint.shader = LinearGradient(
            0f, top, width * p.coerceAtLeast(0.01f), top,
            intArrayOf(Color.parseColor("#22D3EE"), Color.parseColor("#F59E0B")),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, top, width * p, top + barH, paint)
    }

    internal fun drawTraditionalDetail2D(
        canvas: Canvas,
        headCy: Float,
        headR: Float,
        torsoW: Float,
        detail: TraditionalDetail,
        bindiEnabled: Boolean,
        accentColor: Int,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        // Traditional Bengali Tip / Bindi on forehead
        if (bindiEnabled) {
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#DC2626")
            canvas.drawCircle(0f, headCy - headR * 0.24f, (headR * 0.10f).coerceAtLeast(2.2f), paint)
            paint.color = Color.argb(120, 255, 255, 255)
            canvas.drawCircle(-headR * 0.03f, headCy - headR * 0.27f, (headR * 0.03f).coerceAtLeast(0.8f), paint)
        }
        val shoulderY = headCy + headR * 1.18f
        when (detail) {
            TraditionalDetail.NONE -> Unit
            TraditionalDetail.GHOMTA_DUPATTA -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(215, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                val veil = Path().apply {
                    moveTo(-headR * 1.18f, headCy - headR * 0.35f)
                    quadTo(0f, headCy - headR * 1.38f, headR * 1.18f, headCy - headR * 0.35f)
                    lineTo(torsoW * 0.78f, shoulderY + headR * 0.95f)
                    lineTo(-torsoW * 0.78f, shoulderY + headR * 0.95f)
                    close()
                }
                canvas.drawPath(veil, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (headR * 0.11f).coerceAtLeast(2f)
                paint.color = Color.parseColor("#FDE68A")
                val rim = Path().apply {
                    moveTo(-headR * 1.12f, headCy - headR * 0.34f)
                    quadTo(0f, headCy - headR * 1.30f, headR * 1.12f, headCy - headR * 0.34f)
                }
                canvas.drawPath(rim, paint)
            }
            TraditionalDetail.TOPI_CAP -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#F8FAFC")
                val topi = RectF(-headR * 0.92f, headCy - headR * 1.24f, headR * 0.92f, headCy - headR * 0.42f)
                canvas.drawArc(topi, 180f, 180f, true, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (headR * 0.08f).coerceAtLeast(1.8f)
                paint.color = Color.parseColor("#94A3B8")
                canvas.drawArc(topi, 180f, 180f, false, paint)
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawLine(-headR * 0.88f, headCy - headR * 0.83f, headR * 0.88f, headCy - headR * 0.83f, paint)
            }
            TraditionalDetail.GAMCHA_SCARF -> {
                // Classic red & cream checked Bengali gamcha / scarf draped on shoulders
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRoundRect(-torsoW * 0.56f, shoulderY - headR * 0.10f, torsoW * 0.56f, shoulderY + headR * 0.28f, 8f, 8f, paint)
                canvas.drawRoundRect(torsoW * 0.16f, shoulderY + headR * 0.12f, torsoW * 0.48f, shoulderY + headR * 1.05f, 6f, 6f, paint)
                paint.color = Color.parseColor("#FEF3C7")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (headR * 0.06f).coerceAtLeast(1.2f)
                for (k in 0..2) {
                    val yy = shoulderY + headR * (0.04f + k * 0.10f)
                    canvas.drawLine(-torsoW * 0.52f, yy, torsoW * 0.52f, yy, paint)
                }
                for (k in 0..3) {
                    val xx = torsoW * (0.20f + k * 0.08f)
                    canvas.drawLine(xx, shoulderY + headR * 0.20f, xx, shoulderY + headR * 1.00f, paint)
                }
            }
            TraditionalDetail.PANJABI_COLLAR -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#FEF3C7")
                canvas.drawRoundRect(-headR * 0.46f, shoulderY - headR * 0.10f, headR * 0.46f, shoulderY + headR * 0.16f, 5f, 5f, paint)
                canvas.drawRoundRect(-headR * 0.12f, shoulderY + headR * 0.12f, headR * 0.12f, shoulderY + headR * 1.05f, 4f, 4f, paint)
                paint.color = Color.parseColor("#B45309")
                for (b in 0..2) {
                    canvas.drawCircle(0f, shoulderY + headR * (0.34f + b * 0.26f), (headR * 0.055f).coerceAtLeast(1.5f), paint)
                }
            }
            TraditionalDetail.SAREE_BORDER -> {
                // Diagonal golden-red saree anchal border across chest
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (headR * 0.26f).coerceAtLeast(5f)
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawLine(-torsoW * 0.52f, shoulderY + headR * 0.08f, torsoW * 0.56f, shoulderY + headR * 1.48f, paint)
                paint.strokeWidth = (headR * 0.10f).coerceAtLeast(2f)
                paint.color = Color.parseColor("#DC2626")
                canvas.drawLine(-torsoW * 0.52f, shoulderY + headR * 0.08f, torsoW * 0.56f, shoulderY + headR * 1.48f, paint)
            }
            TraditionalDetail.MATHAL_HAT -> {
                // Iconic woven bamboo farmer hat (বাঁশের মাথাল)
                val hat = Path().apply {
                    moveTo(-headR * 1.65f, headCy - headR * 0.42f)
                    lineTo(0f, headCy - headR * 1.68f)
                    lineTo(headR * 1.65f, headCy - headR * 0.42f)
                    close()
                }
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#D97706")
                canvas.drawPath(hat, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (headR * 0.08f).coerceAtLeast(1.8f)
                paint.color = Color.parseColor("#78350F")
                canvas.drawPath(hat, paint)
                for (r in 1..2) {
                    val yLine = headCy - headR * (0.42f + r * 0.36f)
                    val hw = headR * (1.65f - r * 0.48f)
                    canvas.drawLine(-hw, yLine, hw, yLine, paint)
                }
            }
            TraditionalDetail.GROOM_PAGRI -> {
                // Festive Bangladeshi groom pagri / turban
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRoundRect(-headR * 1.10f, headCy - headR * 1.38f, headR * 1.10f, headCy - headR * 0.52f, headR * 0.42f, headR * 0.42f, paint)
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawRoundRect(-headR * 1.02f, headCy - headR * 1.02f, headR * 1.02f, headCy - headR * 0.80f, 8f, 8f, paint)
                // Jeweled brooch & kalgi feather
                paint.color = Color.parseColor("#FEF08A")
                canvas.drawCircle(0f, headCy - headR * 0.92f, headR * 0.20f, paint)
                paint.color = Color.WHITE
                canvas.drawOval(-headR * 0.14f, headCy - headR * 1.78f, headR * 0.14f, headCy - headR * 1.08f, paint)
            }
        }
        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    internal fun drawBackgroundLife(
        canvas: Canvas,
        w: Float,
        h: Float,
        effect: BackgroundLifeEffect,
        timeSec: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        when (effect) {
            BackgroundLifeEffect.NONE -> Unit
            BackgroundLifeEffect.FLYING_BIRDS -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (minOf(w, h) * 0.0055f).coerceIn(2f, 4f)
                paint.color = Color.argb(190, 15, 23, 42)
                for (i in 0 until 5) {
                    val speed = 0.06f + i * 0.015f
                    val bx = (((timeSec * speed + i * 0.23f) % 1.24f) - 0.12f) * w
                    val by = h * (0.14f + (i % 3) * 0.06f) + sin(timeSec * 3.5f + i) * h * 0.012f
                    val wing = sin(timeSec * 10f + i * 1.7f) * h * 0.016f
                    val span = (minOf(w, h) * (0.022f + (i % 2) * 0.008f))
                    val p = Path().apply {
                        moveTo(bx - span, by + wing)
                        quadTo(bx - span * 0.4f, by - span * 0.45f, bx, by)
                        quadTo(bx + span * 0.4f, by - span * 0.45f, bx + span, by + wing)
                    }
                    canvas.drawPath(p, paint)
                }
            }
            BackgroundLifeEffect.MOVING_RICKSHAW -> {
                val rx = (((timeSec * 0.085f) % 1.32f) - 0.16f) * w
                val ry = h * 0.67f
                val s = (minOf(w, h) * 0.095f).coerceIn(32f, 92f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (s * 0.05f).coerceAtLeast(2f)
                paint.color = Color.parseColor("#0F172A")
                canvas.drawCircle(rx - s * 0.42f, ry + s * 0.24f, s * 0.24f, paint)
                canvas.drawCircle(rx + s * 0.42f, ry + s * 0.24f, s * 0.24f, paint)
                // Colorful Bengali rickshaw hood
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#EF4444")
                val hood = RectF(rx - s * 0.72f, ry - s * 0.56f, rx - s * 0.02f, ry + s * 0.18f)
                canvas.drawArc(hood, 180f, 180f, true, paint)
                paint.color = Color.parseColor("#F59E0B")
                canvas.drawRoundRect(rx - s * 0.70f, ry - s * 0.16f, rx - s * 0.05f, ry + s * 0.14f, 6f, 6f, paint)
                // Seat/frame
                paint.style = Paint.Style.STROKE
                paint.color = Color.parseColor("#1E293B")
                canvas.drawLine(rx - s * 0.10f, ry + s * 0.10f, rx + s * 0.42f, ry + s * 0.24f, paint)
                canvas.drawLine(rx + s * 0.20f, ry - s * 0.26f, rx + s * 0.42f, ry + s * 0.24f, paint)
            }
            BackgroundLifeEffect.SAILING_BOAT -> {
                val bx = (((timeSec * 0.055f + 0.2f) % 1.32f) - 0.16f) * w
                val bob = sin(timeSec * 2.4f) * h * 0.008f
                val by = h * 0.59f + bob
                val s = (minOf(w, h) * 0.10f).coerceIn(34f, 96f)
                // Boat hull
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#78350F")
                val hull = Path().apply {
                    moveTo(bx - s * 0.85f, by - s * 0.06f)
                    quadTo(bx, by + s * 0.34f, bx + s * 0.85f, by - s * 0.06f)
                    lineTo(bx + s * 0.58f, by + s * 0.22f)
                    lineTo(bx - s * 0.58f, by + s * 0.22f)
                    close()
                }
                canvas.drawPath(hull, paint)
                // Bamboo sail
                paint.color = Color.parseColor("#FEF3C7")
                val sail = Path().apply {
                    moveTo(bx - s * 0.08f, by - s * 0.92f)
                    quadTo(bx + s * 0.52f, by - s * 0.52f, bx + s * 0.14f, by - s * 0.02f)
                    lineTo(bx - s * 0.14f, by - s * 0.02f)
                    close()
                }
                canvas.drawPath(sail, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.parseColor("#92400E")
                canvas.drawLine(bx - s * 0.10f, by - s * 0.95f, bx - s * 0.10f, by, paint)
                // Water ripples
                paint.color = Color.argb(110, 255, 255, 255)
                paint.strokeWidth = 2f
                canvas.drawLine(bx - s * 0.72f, by + s * 0.28f, bx + s * 0.72f, by + s * 0.28f, paint)
            }
            BackgroundLifeEffect.SWAYING_TREES -> {
                val sway = sin(timeSec * 1.9f) * w * 0.015f
                paint.style = Paint.Style.FILL
                listOf(0.08f, 0.92f).forEachIndexed { idx, fx ->
                    val tx = w * fx
                    val baseY = h * 0.72f
                    val topX = tx + sway * (if (idx == 0) 1f else 0.8f)
                    val topY = h * 0.30f
                    paint.color = Color.parseColor("#5C4033")
                    val trunk = Path().apply {
                        moveTo(tx - w * 0.014f, baseY)
                        quadTo(tx + sway * 0.3f, h * 0.50f, topX - w * 0.008f, topY)
                        lineTo(topX + w * 0.008f, topY)
                        quadTo(tx + w * 0.012f + sway * 0.3f, h * 0.50f, tx + w * 0.014f, baseY)
                        close()
                    }
                    canvas.drawPath(trunk, paint)
                    // Swaying green palm/coconut leaves
                    paint.color = Color.argb(215, 21, 128, 61)
                    for (a in -2..2) {
                        val leafLen = minOf(w, h) * 0.16f
                        val lx = topX + cos(a * 0.55 - PI / 2 + sway * 0.02).toFloat() * leafLen
                        val ly = topY + sin(a * 0.55 - PI / 2).toFloat() * leafLen * 0.55f + leafLen * 0.28f
                        val leaf = Path().apply {
                            moveTo(topX, topY)
                            quadTo((topX + lx) / 2f, topY - leafLen * 0.22f, lx, ly)
                            quadTo((topX + lx) / 2f, topY + leafLen * 0.05f, topX, topY)
                            close()
                        }
                        canvas.drawPath(leaf, paint)
                    }
                }
            }
        }
        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    internal fun drawThoughtBubble(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        anchorX: Float,
        anchorY: Float,
        progress: Float,
        timeSec: Float,
        paint: Paint
    ) {
        val clean = text.trim().take(54)
        if (clean.isEmpty()) return
        val fade = (progress / 0.12f).coerceIn(0f, 1f)
        val bob = sin(timeSec * 2.6f) * h * 0.008f
        val bx = anchorX.coerceIn(w * 0.26f, w * 0.74f)
        val by = (anchorY - h * 0.12f + bob).coerceIn(h * 0.14f, h * 0.42f)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((fade * 255).toInt(), 30, 41, 59)
            textSize = (minOf(w, h) * 0.036f).coerceIn(13f, 28f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        val tw = tp.measureText(clean).coerceIn(minOf(w, h) * 0.18f, w * 0.56f)
        val bw = tw + 46f
        val bh = tp.textSize * 2.25f
        val prevStyle = paint.style
        // Trailing dreamy thought dots
        listOf(0.55f to 7f, 0.34f to 11f, 0.15f to 15f).forEach { (f, r) ->
            val dx = anchorX + (bx - anchorX) * (1f - f)
            val dy = anchorY + (by + bh * 0.45f - anchorY) * (1f - f)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb((fade * 238).toInt(), 255, 251, 235)
            canvas.drawCircle(dx, dy, r * 0.85f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = Color.argb((fade * 210).toInt(), 99, 102, 241)
            canvas.drawCircle(dx, dy, r * 0.85f, paint)
        }
        // Main cloud thought pill
        paint.style = Paint.Style.FILL
        paint.color = Color.argb((fade * 242).toInt(), 255, 251, 235)
        canvas.drawRoundRect(bx - bw / 2f, by - bh / 2f, bx + bw / 2f, by + bh / 2f, bh * 0.48f, bh * 0.48f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.argb((fade * 235).toInt(), 99, 102, 241)
        canvas.drawRoundRect(bx - bw / 2f, by - bh / 2f, bx + bw / 2f, by + bh / 2f, bh * 0.48f, bh * 0.48f, paint)
        canvas.drawText(clean, bx, by + tp.textSize * 0.32f, tp)
        paint.style = prevStyle
    }

    internal fun drawActionOverlay(
        canvas: Canvas,
        w: Float,
        h: Float,
        effect: ActionOverlayEffect,
        timeSec: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        val cx = w / 2f
        val cy = h / 2f
        val maxR = kotlin.math.hypot(w, h) * 0.56f
        when (effect) {
            ActionOverlayEffect.NONE -> Unit
            ActionOverlayEffect.SPEED_LINES -> {
                paint.style = Paint.Style.STROKE
                val count = 28
                for (i in 0 until count) {
                    val ang = (i.toFloat() / count) * 2.0 * PI + sin(timeSec * 12f + i) * 0.03
                    val innerR = maxR * (0.48f + 0.16f * sin(timeSec * 18f + i * 2.1f))
                    paint.strokeWidth = if (i % 3 == 0) 4.5f else 2.4f
                    paint.color = Color.argb(if (i % 2 == 0) 170 else 95, 255, 255, 255)
                    canvas.drawLine(
                        cx + cos(ang).toFloat() * innerR,
                        cy + sin(ang).toFloat() * innerR,
                        cx + cos(ang).toFloat() * maxR,
                        cy + sin(ang).toFloat() * maxR,
                        paint
                    )
                }
            }
            ActionOverlayEffect.SCREEN_FLASH -> {
                val pulse = ((sin(timeSec * 9.5f) + 1f) * 0.5f).let { it * it * it }
                paint.style = Paint.Style.FILL
                paint.color = Color.argb((pulse * 125).toInt(), 255, 255, 255)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            ActionOverlayEffect.SHOCK_BURST -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = Color.argb(190, 245, 158, 11)
                val spikes = 16
                val burst = Path()
                for (i in 0 until spikes * 2) {
                    val ang = (i.toFloat() / (spikes * 2)) * 2.0 * PI
                    val r = if (i % 2 == 0) maxR * 0.88f else maxR * (0.58f + 0.06f * sin(timeSec * 14f + i))
                    val px = cx + cos(ang).toFloat() * r
                    val py = cy + sin(ang).toFloat() * r
                    if (i == 0) burst.moveTo(px, py) else burst.lineTo(px, py)
                }
                burst.close()
                canvas.drawPath(burst, paint)
            }
        }
        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    internal fun drawHookAndCountdown(
        canvas: Canvas,
        w: Float,
        h: Float,
        hookText: String,
        countdownEnabled: Boolean,
        progress: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        // Top Hook Badge Pill
        val clean = hookText.trim().take(36)
        if (clean.isNotEmpty() && progress < 0.72f) {
            val fade = ((0.72f - progress) / 0.14f).coerceIn(0f, 1f) * (progress / 0.08f).coerceIn(0f, 1f)
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((fade * 255).toInt(), 255, 255, 255)
                textSize = (minOf(w, h) * 0.039f).coerceIn(14f, 30f)
                typeface = studioTypeface(true)
                textAlign = Paint.Align.CENTER
            }
            val tw = tp.measureText(clean) + 34f
            val th = tp.textSize * 1.65f
            val cx = w / 2f
            val cy = h * 0.11f
            paint.style = Paint.Style.FILL
            paint.color = Color.argb((fade * 230).toInt(), 220, 38, 38)
            canvas.drawRoundRect(cx - tw / 2f, cy - th / 2f, cx + tw / 2f, cy + th / 2f, th * 0.5f, th * 0.5f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            paint.color = Color.argb((fade * 235).toInt(), 254, 240, 138)
            canvas.drawRoundRect(cx - tw / 2f, cy - th / 2f, cx + tw / 2f, cy + th / 2f, th * 0.5f, th * 0.5f, paint)
            canvas.drawText(clean, cx, cy + tp.textSize * 0.34f, tp)
        }
        // Opening 3-2-1 circular countdown ring (first 36% of scene)
        if (countdownEnabled && progress < 0.38f) {
            val phase = (progress / 0.38f).coerceIn(0f, 0.999f)
            val digitBn = when ((phase * 3).toInt()) {
                0 -> "৩"
                1 -> "২"
                else -> "১"
            }
            val r = (minOf(w, h) * 0.095f).coerceIn(28f, 72f)
            val cx = w * 0.5f
            val cy = h * 0.42f
            val localFrac = (phase * 3f) % 1f
            val pop = (1.15f - localFrac * 0.25f)
            canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(pop, pop)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(205, 15, 23, 42)
            canvas.drawCircle(0f, 0f, r, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 6f
            paint.color = Color.parseColor("#F59E0B")
            canvas.drawArc(-r, -r, r, r, -90f, (1f - localFrac) * 360f, false, paint)
            val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FEF08A")
                textSize = r * 1.15f
                typeface = studioTypeface(true)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(digitBn, 0f, numPaint.textSize * 0.34f, numPaint)
            canvas.restore()
        }
        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    internal fun emotionEmoji(emotion: EmotionType): String = when (emotion) {
        EmotionType.JOY -> "😄"
        EmotionType.CALM -> "✨"
        EmotionType.EXCITED -> "🔥"
        EmotionType.TENSE -> "😨"
        EmotionType.SAD -> "😢"
        EmotionType.ANGRY -> "😡"
        EmotionType.MYSTERY -> "🌙"
    }

    internal fun drawFestiveDecor(
        canvas: Canvas,
        w: Float,
        h: Float,
        effect: FestiveDecorEffect,
        timeSec: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        when (effect) {
            FestiveDecorEffect.NONE -> Unit
            FestiveDecorEffect.EID_MOON_STARS -> {
                val mx = w * 0.80f
                val my = h * 0.18f
                val r = (minOf(w, h) * 0.075f).coerceIn(22f, 64f)
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(60, 254, 240, 138)
                canvas.drawCircle(mx, my, r * 1.55f, paint)
                paint.color = Color.parseColor("#FEF08A")
                canvas.drawCircle(mx, my, r, paint)
                paint.color = Color.parseColor("#0F172A")
                canvas.drawCircle(mx + r * 0.34f, my - r * 0.16f, r * 0.84f, paint)
                // Twinkling stars
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = Paint.Align.CENTER
                    textSize = (minOf(w, h) * 0.04f).coerceIn(14f, 34f)
                }
                listOf(0.18f to 0.14f, 0.34f to 0.10f, 0.62f to 0.12f, 0.89f to 0.28f).forEachIndexed { idx, (fx, fy) ->
                    val tw = (0.45f + 0.55f * ((sin(timeSec * 4.5f + idx * 1.9f) + 1f) * 0.5f))
                    starPaint.color = Color.argb((tw * 255).toInt(), 254, 240, 138)
                    canvas.drawText("✦", w * fx, h * fy, starPaint)
                }
            }
            FestiveDecorEffect.WEDDING_LIGHTS -> {
                // Warm draped fairy light garlands along top arch
                val colors = listOf("#F59E0B", "#EF4444", "#22D3EE", "#10B981", "#F472B6")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = Color.argb(145, 254, 243, 199)
                val cord = Path().apply {
                    moveTo(0f, h * 0.06f)
                    quadTo(w * 0.25f, h * 0.17f, w * 0.5f, h * 0.07f)
                    quadTo(w * 0.75f, h * 0.17f, w, h * 0.06f)
                }
                canvas.drawPath(cord, paint)
                paint.style = Paint.Style.FILL
                for (i in 0..14) {
                    val t = i / 14f
                    val lx = w * t
                    val localT = if (t < 0.5f) t * 2f else (t - 0.5f) * 2f
                    val ly = h * 0.06f + sin(localT * PI).toFloat() * h * 0.065f
                    val c = Color.parseColor(colors[i % colors.size])
                    val tw = 0.65f + 0.35f * sin(timeSec * 5f + i * 1.2f)
                    paint.color = Color.argb((tw * 80).toInt(), Color.red(c), Color.green(c), Color.blue(c))
                    canvas.drawCircle(lx, ly, (minOf(w, h) * 0.028f).coerceIn(8f, 22f), paint)
                    paint.color = Color.argb((tw * 255).toInt(), Color.red(c), Color.green(c), Color.blue(c))
                    canvas.drawCircle(lx, ly, (minOf(w, h) * 0.011f).coerceIn(4f, 9f), paint)
                }
            }
            FestiveDecorEffect.BOISHAKH_LANTERNS -> {
                // Floating glowing Boishakh paper lanterns (Fanush)
                listOf(0.16f, 0.38f, 0.66f, 0.84f).forEachIndexed { idx, fx ->
                    val lx = w * fx + sin(timeSec * 1.1f + idx * 1.8f) * w * 0.018f
                    val ly = h * (0.28f - ((timeSec * 0.045f + idx * 0.27f) % 0.24f))
                    val r = (minOf(w, h) * (0.036f + (idx % 2) * 0.010f)).coerceIn(12f, 34f)
                    paint.style = Paint.Style.FILL
                    paint.color = Color.argb(65, 245, 158, 11)
                    canvas.drawCircle(lx, ly, r * 1.65f, paint)
                    paint.color = if (idx % 2 == 0) Color.parseColor("#EF4444") else Color.parseColor("#F59E0B")
                    canvas.drawRoundRect(lx - r * 0.72f, ly - r * 0.95f, lx + r * 0.72f, ly + r * 0.75f, r * 0.55f, r * 0.55f, paint)
                    paint.color = Color.parseColor("#FEF08A")
                    canvas.drawCircle(lx, ly + r * 0.68f, r * 0.26f, paint)
                }
            }
            FestiveDecorEffect.ALPANA_GLOW -> {
                // Subtle festive radial alpana motif framing bottom corners
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                listOf(0f to h, w to h).forEach { (cx, cy) ->
                    val baseR = minOf(w, h) * 0.24f
                    paint.color = Color.argb(115, 254, 243, 199)
                    canvas.drawCircle(cx, cy, baseR, paint)
                    paint.color = Color.argb(95, 239, 68, 68)
                    canvas.drawCircle(cx, cy, baseR * 0.78f, paint)
                    paint.color = Color.argb(120, 245, 158, 11)
                    for (k in 0 until 12) {
                        val a = k * (PI / 6.0) + timeSec * 0.12
                        val px = cx + cos(a).toFloat() * baseR * 0.90f
                        val py = cy + sin(a).toFloat() * baseR * 0.90f
                        canvas.drawCircle(px, py, baseR * 0.08f, paint)
                    }
                }
            }
        }
        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    internal fun drawDualFaceOffFrame(
        canvas: Canvas,
        w: Float,
        h: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        // Dramatic diagonal split line down the middle
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (minOf(w, h) * 0.016f).coerceIn(5f, 14f)
        paint.color = Color.parseColor("#0F172A")
        canvas.drawLine(w * 0.54f, 0f, w * 0.46f, h, paint)
        paint.strokeWidth = (minOf(w, h) * 0.007f).coerceIn(2.5f, 6f)
        paint.color = Color.parseColor("#F59E0B")
        canvas.drawLine(w * 0.54f, 0f, w * 0.46f, h, paint)
        // Center VS clash emblem
        val r = (minOf(w, h) * 0.072f).coerceIn(24f, 58f)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#DC2626")
        canvas.drawCircle(w * 0.5f, h * 0.46f, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = Color.parseColor("#FEF08A")
        canvas.drawCircle(w * 0.5f, h * 0.46f, r, paint)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = r * 0.92f
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("VS", w * 0.5f, h * 0.46f + tp.textSize * 0.34f, tp)
        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    internal fun drawCinemaLetterboxAndCounter(
        canvas: Canvas,
        w: Float,
        h: Float,
        letterbox: Boolean,
        showCounter: Boolean,
        sceneIndex: Int,
        totalScenes: Int,
        sceneOrder: Int,
        paint: Paint
    ) {
        val prevStyle = paint.style
        paint.style = Paint.Style.FILL
        if (letterbox) {
            val barH = h * 0.095f
            paint.color = Color.BLACK
            canvas.drawRect(0f, 0f, w, barH, paint)
            canvas.drawRect(0f, h - barH, w, h, paint)
        }
        if (showCounter) {
            val cur = if (sceneIndex >= 0 && totalScenes > 0) sceneIndex + 1 else sceneOrder
            val label = if (totalScenes > 0) "দৃশ্য $cur/$totalScenes" else "দৃশ্য $cur"
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FEF08A")
                textSize = (minOf(w, h) * 0.032f).coerceIn(12f, 24f)
                typeface = studioTypeface(true)
                textAlign = Paint.Align.LEFT
            }
            val padX = 18f
            val padY = 12f
            val tw = tp.measureText(label) + padX * 2f
            val th = tp.textSize + padY * 1.4f
            val left = 18f
            val top = if (letterbox) h * 0.095f + 12f else 18f
            paint.color = Color.argb(190, 15, 23, 42)
            canvas.drawRoundRect(left, top, left + tw, top + th, th * 0.45f, th * 0.45f, paint)
            canvas.drawText(label, left + padX, top + th * 0.68f, tp)
        }
        paint.style = prevStyle
    }

    internal fun drawLightRays(
        canvas: Canvas,
        w: Float,
        h: Float,
        effect: LightRayEffect,
        timeSec: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevShader = paint.shader
        paint.style = Paint.Style.FILL
        when (effect) {
            LightRayEffect.NONE -> Unit
            LightRayEffect.MORNING_RAYS -> {
                val sway = sin(timeSec * 0.4f) * w * 0.03f
                for (i in 0 until 4) {
                    val ox = w * (0.04f + i * 0.11f) + sway
                    val spreadTop = w * 0.045f
                    val spreadBot = w * (0.14f + (i % 2) * 0.05f)
                    val rayAlpha = (36 + (sin(timeSec * 0.9f + i * 1.3f) * 14).toInt()).coerceIn(18, 60)
                    val path = Path().apply {
                        moveTo(ox, 0f)
                        lineTo(ox + spreadTop, 0f)
                        lineTo(ox + w * 0.34f + spreadBot, h)
                        lineTo(ox + w * 0.24f, h)
                        close()
                    }
                    paint.shader = LinearGradient(
                        ox, 0f, ox + w * 0.30f, h,
                        intArrayOf(Color.argb(rayAlpha, 254, 249, 195), Color.argb(0, 254, 249, 195)),
                        floatArrayOf(0f, 0.92f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawPath(path, paint)
                }
            }
            LightRayEffect.GOLDEN_FLARE -> {
                val sunX = w * 0.82f
                val sunY = h * 0.18f
                val maxR = maxOf(w, h) * 0.42f
                val pulse = 0.88f + 0.12f * sin(timeSec * 1.1f)
                paint.shader = RadialGradient(
                    sunX, sunY, maxR * pulse,
                    intArrayOf(
                        Color.argb(145, 254, 240, 138),
                        Color.argb(65, 245, 158, 11),
                        Color.argb(0, 234, 88, 12)
                    ),
                    floatArrayOf(0f, 0.38f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(sunX, sunY, maxR * pulse, paint)
                paint.shader = null
                // Diagonal bokeh lens ghosts
                val ghosts = listOf(0.26f to 0.042f, 0.48f to 0.068f, 0.68f to 0.032f)
                ghosts.forEachIndexed { idx, (t, radF) ->
                    val gx = sunX + (w * 0.12f - sunX) * t
                    val gy = sunY + (h * 0.82f - sunY) * t
                    val r = minOf(w, h) * radF
                    paint.color = when (idx % 3) {
                        0 -> Color.argb(48, 253, 224, 71)
                        1 -> Color.argb(38, 251, 146, 60)
                        else -> Color.argb(36, 34, 211, 238)
                    }
                    canvas.drawCircle(gx, gy, r, paint)
                }
            }
            LightRayEffect.STREET_LAMP_BEAM -> {
                val lx = w * 0.78f
                val topY = h * 0.12f
                val flicker = 0.90f + 0.10f * sin(timeSec * 6.5f)
                val cone = Path().apply {
                    moveTo(lx - w * 0.025f, topY)
                    lineTo(lx + w * 0.025f, topY)
                    lineTo(lx + w * 0.24f, h * 0.92f)
                    lineTo(lx - w * 0.30f, h * 0.92f)
                    close()
                }
                paint.shader = LinearGradient(
                    lx, topY, lx, h * 0.92f,
                    intArrayOf(
                        Color.argb((115 * flicker).toInt(), 254, 240, 138),
                        Color.argb((42 * flicker).toInt(), 251, 191, 36),
                        Color.argb(0, 251, 191, 36)
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(cone, paint)
                paint.shader = null
                paint.color = Color.argb((180 * flicker).toInt(), 254, 249, 195)
                canvas.drawCircle(lx, topY, (minOf(w, h) * 0.028f).coerceIn(8f, 22f), paint)
            }
        }
        paint.shader = prevShader
        paint.style = prevStyle
    }

    internal fun drawStampBadge(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        progress: Float,
        paint: Paint
    ) {
        val clean = text.trim().take(18)
        if (clean.isEmpty()) return
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        val enter = (progress / 0.16f).coerceIn(0f, 1f)
        val bounce = if (enter < 1f) 1.55f - 0.55f * (1f - (1f - enter) * (1f - enter)) else 1.0f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DC2626")
            textSize = (minOf(w, h) * 0.044f).coerceIn(15f, 34f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.CENTER
        }
        val tw = tp.measureText(clean)
        val padX = (minOf(w, h) * 0.028f).coerceIn(12f, 26f)
        val padY = (minOf(w, h) * 0.015f).coerceIn(7f, 15f)
        val bw = tw + padX * 2f
        val bh = tp.textSize + padY * 2f
        val cx = w - bw * 0.56f - (w * 0.04f)
        val cy = h * 0.18f + bh * 0.25f

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(-12f)
        canvas.scale(bounce, bounce)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(215, 254, 242, 242)
        canvas.drawRoundRect(-bw / 2f, -bh / 2f, bw / 2f, bh / 2f, 12f, 12f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (minOf(w, h) * 0.006f).coerceIn(2.5f, 5f)
        paint.color = Color.parseColor("#DC2626")
        canvas.drawRoundRect(-bw / 2f, -bh / 2f, bw / 2f, bh / 2f, 12f, 12f, paint)
        paint.strokeWidth = (paint.strokeWidth * 0.45f).coerceAtLeast(1.2f)
        canvas.drawRoundRect(-bw / 2f + 6f, -bh / 2f + 6f, bw / 2f - 6f, bh / 2f - 6f, 8f, 8f, paint)
        canvas.drawText(clean, 0f, tp.textSize * 0.34f, tp)
        canvas.restore()

        paint.style = prevStyle
        paint.strokeWidth = prevStroke
    }

    internal fun drawEmojiRain(
        canvas: Canvas,
        w: Float,
        h: Float,
        effect: EmojiRainEffect,
        timeSec: Float,
        paint: Paint
    ) {
        if (effect == EmojiRainEffect.NONE || effect.symbol.isEmpty()) return
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
        for (i in 0 until 16) {
            val s = i * 1.73f
            val px = (((i * 0.137f) + sin(timeSec * 0.9f + s) * 0.05f) % 1f + 1f) % 1f * w
            val py = ((i * 0.19f + timeSec * (0.20f + (i % 3) * 0.05f)) % 1.12f - 0.06f) * h
            tp.textSize = (minOf(w, h) * (0.044f + (i % 3) * 0.014f)).coerceIn(16f, 40f)
            tp.alpha = 215
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(sin(timeSec * 1.8f + s) * 20f)
            canvas.drawText(effect.symbol, 0f, 0f, tp)
            canvas.restore()
        }
    }

    internal fun drawNamePlate(
        canvas: Canvas,
        w: Float,
        h: Float,
        text: String,
        progress: Float,
        paint: Paint
    ) {
        val clean = text.trim().take(42)
        if (clean.isEmpty()) return
        val enter = (progress / 0.16f).coerceIn(0f, 1f)
        val exit = ((1f - progress) / 0.16f).coerceIn(0f, 1f)
        val alpha = minOf(enter, exit).coerceIn(0f, 1f)
        val slideX = -(1f - enter) * w * 0.35f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 255).toInt(), 255, 255, 255)
            textSize = (minOf(w, h) * 0.036f).coerceIn(13f, 28f)
            typeface = studioTypeface(true)
            textAlign = Paint.Align.LEFT
        }
        val tw = tp.measureText(clean)
        val bh = tp.textSize * 1.85f
        val bw = (tw + 44f).coerceAtMost(w * 0.84f)
        val left = 22f + slideX
        val top = h * 0.72f
        val prevStyle = paint.style
        paint.style = Paint.Style.FILL
        paint.color = Color.argb((alpha * 220).toInt(), 15, 23, 42)
        canvas.drawRoundRect(left, top, left + bw, top + bh, 12f, 12f, paint)
        paint.color = Color.argb((alpha * 255).toInt(), 245, 158, 11)
        canvas.drawRoundRect(left, top, left + 8f, top + bh, 6f, 6f, paint)
        canvas.drawText(clean, left + 22f, top + bh * 0.64f, tp)
        paint.style = prevStyle
    }

    internal fun drawWarmthAndVignette(
        canvas: Canvas,
        w: Float,
        h: Float,
        warmth: Float,
        vignette: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevShader = paint.shader
        paint.style = Paint.Style.FILL
        if (abs(warmth) > 0.02f) {
            val a = (abs(warmth).coerceIn(0f, 1f) * 68f).toInt()
            paint.color = if (warmth > 0f) Color.argb(a, 245, 158, 11) else Color.argb(a, 56, 189, 248)
            canvas.drawRect(0f, 0f, w, h, paint)
        }
        if (vignette > 0.02f) {
            val vAlpha = (vignette.coerceIn(0f, 1f) * 190f).toInt()
            paint.shader = RadialGradient(
                w * 0.5f, h * 0.5f, maxOf(w, h) * 0.68f,
                intArrayOf(Color.TRANSPARENT, Color.argb(vAlpha, 0, 0, 0)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
        }
        paint.shader = prevShader
        paint.style = prevStyle
    }

    internal fun drawCharacterAura(
        canvas: Canvas,
        baseSize: Float,
        aura: CharacterAuraEffect,
        timeSec: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val pulse = 0.88f + 0.14f * sin(timeSec * 8f)
        when (aura) {
            CharacterAuraEffect.NONE -> Unit
            CharacterAuraEffect.FIRE_ANGER -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(95, 239, 68, 68)
                canvas.drawOval(-baseSize * 0.62f * pulse, -baseSize * 0.86f * pulse, baseSize * 0.62f * pulse, baseSize * 0.70f, paint)
                paint.color = Color.argb(75, 245, 158, 11)
                canvas.drawOval(-baseSize * 0.48f * pulse, -baseSize * 0.72f * pulse, baseSize * 0.48f * pulse, baseSize * 0.62f, paint)
            }
            CharacterAuraEffect.GOLDEN_HERO -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(95, 254, 240, 138)
                canvas.drawOval(-baseSize * 0.66f * pulse, -baseSize * 0.88f * pulse, baseSize * 0.66f * pulse, baseSize * 0.72f, paint)
            }
            CharacterAuraEffect.ELECTRIC_SHOCK -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3.5f
                paint.color = Color.argb(215, 56, 189, 248)
                for (i in 0..3) {
                    val ang = i * (PI / 2.0) + timeSec * 4.0
                    val r0 = baseSize * 0.44f
                    val r1 = baseSize * 0.78f * pulse
                    canvas.drawLine(
                        cos(ang).toFloat() * r0, sin(ang).toFloat() * r0,
                        cos(ang + 0.25).toFloat() * r1, sin(ang + 0.25).toFloat() * r1,
                        paint
                    )
                }
            }
            CharacterAuraEffect.SAD_BLUE_RAIN -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(190, 71, 85, 105)
                canvas.drawOval(-baseSize * 0.42f, -baseSize * 1.12f, baseSize * 0.42f, -baseSize * 0.86f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = Color.argb(180, 96, 165, 250)
                for (i in -2..2) {
                    val rx = i * baseSize * 0.14f
                    val ry = -baseSize * 0.86f + ((timeSec * 3f + i * 0.3f) % 1f) * baseSize * 0.32f
                    canvas.drawLine(rx, ry, rx, ry + baseSize * 0.10f, paint)
                }
            }
        }
        paint.style = prevStyle
    }

    internal fun drawFootstepDust(
        canvas: Canvas,
        baseSize: Float,
        timeSec: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        paint.style = Paint.Style.FILL
        for (i in 0..2) {
            val t = (timeSec * 2.2f + i * 0.33f) % 1f
            val dx = -baseSize * (0.20f + t * 0.45f)
            val dy = baseSize * (0.66f - t * 0.16f)
            val r = baseSize * (0.06f + t * 0.08f)
            paint.color = Color.argb(((1f - t) * 115).toInt(), 214, 211, 209)
            canvas.drawCircle(dx, dy, r, paint)
        }
        paint.style = prevStyle
    }
}
