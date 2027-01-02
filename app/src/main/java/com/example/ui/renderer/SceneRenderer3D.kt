package com.example.ui.renderer

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.AccessoryStyle
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterAuraEffect
import com.example.data.model.ClothingStyle
import com.example.data.model.EmojiRainEffect
import com.example.data.model.EmotionType
import com.example.data.model.EyeGazeDirection
import com.example.data.model.FootwearStyle
import com.example.data.model.HairStyle
import com.example.data.model.LightRayEffect
import com.example.data.model.PropType
import com.example.data.model.RigJoint
import com.example.data.model.SceneCharacter
import com.example.data.model.SceneSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight 3D cartoon renderer using pure perspective projection on Canvas.
 * Uses the exact same SceneSpec JSON as SceneRenderer2D (per PRD Phase 6)
 * so previews and MP4 exports work smoothly on every Android device without WebView overhead.
 */
object SceneRenderer3D {

    private data class Vec3(val x: Float, val y: Float, val z: Float)
    private data class ProjPoint(val x: Float, val y: Float, val scale: Float, val depth: Float)

    private fun parseHex(hex: String, fallback: Int): Int =
        try { Color.parseColor(hex) } catch (_: Exception) { fallback }

    private fun shadeColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    fun drawScene(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: SceneSpec,
        progress: Float,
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
        val effTime = timeSec * scene.playbackSpeed.coerceIn(0.55f, 1.6f)
        val accent = parseHex(scene.accentColorHex, Color.parseColor("#22D3EE"))

        // Deep 3D studio sky gradient (or center-cropped AI-generated background image)
        paint.shader = LinearGradient(
            0f, 0f, 0f, height,
            scene.backgroundTheme.skyTop.toInt(),
            scene.backgroundTheme.ground.toInt(),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        val hasBackdrop = uploadedBitmap != null && !uploadedBitmap.isRecycled && uploadedBitmap.width > 0 && uploadedBitmap.height > 0
        if (hasBackdrop) {
            val bmpRatio = uploadedBitmap.width.toFloat() / uploadedBitmap.height.toFloat()
            val viewRatio = width / height
            val srcRect = if (bmpRatio > viewRatio) {
                val targetW = (uploadedBitmap.height * viewRatio).toInt().coerceIn(1, uploadedBitmap.width)
                val left = (uploadedBitmap.width - targetW) / 2
                Rect(left, 0, left + targetW, uploadedBitmap.height)
            } else {
                val targetH = (uploadedBitmap.width / viewRatio).toInt().coerceIn(1, uploadedBitmap.height)
                val top = (uploadedBitmap.height - targetH) / 2
                Rect(0, top, uploadedBitmap.width, top + targetH)
            }
            paint.alpha = 215
            canvas.drawBitmap(uploadedBitmap, srcRect, RectF(0f, 0f, width, height), paint)
            paint.alpha = 255
            // Soft cinematic tint scrim so 3D characters & grid pop cleanly against AI art
            paint.shader = LinearGradient(
                0f, 0f, 0f, height,
                Color.argb(65, 8, 12, 24),
                Color.argb(165, 8, 12, 24),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height, paint)
            paint.shader = null
        }

        // Subtle overhead volumetric studio glow & rim ambiance
        val glowRadius = (maxOf(width, height) * 0.62f).coerceAtLeast(1f)
        paint.shader = RadialGradient(
            width * 0.5f,
            height * 0.22f,
            glowRadius,
            intArrayOf(
                Color.argb(70, Color.red(accent), Color.green(accent), Color.blue(accent)),
                Color.argb(0, Color.red(accent), Color.green(accent), Color.blue(accent))
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        val angle = if (scene.autoShotRhythm) {
            val clamped = progress.coerceIn(0f, 1f)
            when {
                clamped < 0.34f -> CameraAngle.WIDE_ESTABLISHING
                clamped < 0.68f -> CameraAngle.MEDIUM_SHOT
                else -> CameraAngle.CLOSE_UP
            }
        } else scene.cameraAngle
        val yawBase = when (angle) {
            CameraAngle.OVER_SHOULDER -> 0.42f
            CameraAngle.LOW_ANGLE -> -0.10f
            CameraAngle.HIGH_ANGLE -> 0.14f
            CameraAngle.TWO_SHOT -> 0.0f
            else -> 0.0f
        }
        val activeSpeakerName = scene.speakerName.trim()
        val speakerChar = if (activeSpeakerName.isNotBlank() && scene.characters.size >= 2) {
            scene.characters.firstOrNull { it.name.trim().equals(activeSpeakerName, ignoreCase = true) }
        } else null
        val focusEase = if (speakerChar != null) {
            sin((progress.coerceIn(0f, 1f) / 0.25f).coerceIn(0f, 1f) * (PI / 2.0)).toFloat()
        } else 0f
        val speakerYawBias = if (speakerChar != null) ((speakerChar.x - 0.5f) * 0.48f * focusEase) else 0f
        val yaw = yawBase + speakerYawBias + when (scene.cameraMove) {
            CameraMove.PAN_LEFT -> -0.35f + 0.7f * progress
            CameraMove.PAN_RIGHT -> 0.35f - 0.7f * progress
            else -> sin(effTime * 0.45f) * 0.18f
        }
        val distBase = when (angle) {
            CameraAngle.WIDE_ESTABLISHING -> 8.2f
            CameraAngle.MEDIUM_SHOT -> 6.2f
            CameraAngle.CLOSE_UP -> 4.0f
            CameraAngle.OVER_SHOULDER -> 4.9f
            CameraAngle.TWO_SHOT -> 6.4f
            CameraAngle.LOW_ANGLE -> 5.5f
            CameraAngle.HIGH_ANGLE -> 6.6f
            CameraAngle.DUTCH_ANGLE -> 5.4f
        }
        val speakerZoomPull = if (speakerChar != null) -0.58f * focusEase else 0f
        val camDist = (distBase + speakerZoomPull + when (scene.cameraMove) {
            CameraMove.ZOOM_IN -> -1.1f * progress
            CameraMove.ZOOM_OUT -> 1.1f * progress
            else -> 0f
        }).coerceIn(3.2f, 10.0f)

        val camYBase = when (angle) {
            CameraAngle.LOW_ANGLE -> 0.78f
            CameraAngle.HIGH_ANGLE -> 3.05f
            CameraAngle.CLOSE_UP -> 1.98f
            CameraAngle.WIDE_ESTABLISHING -> 2.0f
            else -> 1.65f
        }
        val camY = camYBase + when (scene.cameraMove) {
            CameraMove.TILT_UP -> 0.75f * progress
            else -> 0f
        }

        val hasDutchTilt = angle.tiltDeg != 0f
        if (hasDutchTilt) {
            canvas.save()
            canvas.translate(width / 2f, height / 2f)
            canvas.rotate(angle.tiltDeg)
            canvas.scale(1.12f, 1.12f)
            canvas.translate(-width / 2f, -height / 2f)
        }

        val fov = minOf(width, height) * 0.92f
        val horizonY = when (angle) {
            CameraAngle.LOW_ANGLE -> height * 0.62f
            CameraAngle.HIGH_ANGLE -> height * 0.36f
            else -> height * 0.50f
        }

        fun project(p: Vec3): ProjPoint? {
            // Rotate around Y axis
            val rx = p.x * cos(yaw) - p.z * sin(yaw)
            val rz = p.x * sin(yaw) + p.z * cos(yaw) + camDist
            if (rz <= 0.4f) return null
            val ry = p.y - camY
            val scale = fov / rz
            return ProjPoint(
                x = width / 2f + rx * scale,
                y = horizonY - ry * scale,
                scale = scale,
                depth = rz
            )
        }

        // Living Background Animation (Birds, Rickshaw, Boat, Swaying Trees)
        if (scene.backgroundLife != com.example.data.model.BackgroundLifeEffect.NONE) {
            SceneRenderer2D.drawBackgroundLife(canvas, width, height, scene.backgroundLife, effTime, paint)
        }
        if (scene.festiveDecor != com.example.data.model.FestiveDecorEffect.NONE) {
            SceneRenderer2D.drawFestiveDecor(canvas, width, height, scene.festiveDecor, effTime, paint)
        }
        if (scene.dualFaceOffMode) {
            SceneRenderer2D.drawDualFaceOffFrame(canvas, width, height, paint)
        }

        // 1. 3D Floor Grid (subtle over AI backdrop, stronger in pure studio mode)
        paint.color = accent
        paint.strokeWidth = 2f
        val gridMaxAlpha = if (hasBackdrop) 62 else 110
        for (i in -6..6) {
            val alpha = (gridMaxAlpha - abs(i) * 9).coerceAtLeast(if (hasBackdrop) 12 else 25)
            paint.alpha = alpha
            val a = project(Vec3(i.toFloat(), 0f, -4f))
            val b = project(Vec3(i.toFloat(), 0f, 8f))
            if (a != null && b != null) canvas.drawLine(a.x, a.y, b.x, b.y, paint)

            val c = project(Vec3(-6f, 0f, (i + 2).toFloat()))
            val d = project(Vec3(6f, 0f, (i + 2).toFloat()))
            if (c != null && d != null) canvas.drawLine(c.x, c.y, d.x, d.y, paint)
        }
        paint.alpha = 255

        // 2. Background 3D low-poly environment props matched to scene category
        val cat = scene.backgroundTheme.category
        val props = listOf(
            Triple(-3.4f, if (cat == com.example.data.model.BackgroundCategory.NATURE_VILLAGE) 1.5f else 2.2f, 3.8f),
            Triple(-2.0f, 1.6f, 4.6f),
            Triple(2.2f, if (cat == com.example.data.model.BackgroundCategory.EDUCATION) 2.7f else 2.4f, 4.2f),
            Triple(3.5f, 1.8f, 3.5f),
            Triple(0.0f, 1.2f, 5.2f)
        )
        props.forEachIndexed { idx, (px, ph, pz) ->
            val col = when (cat) {
                com.example.data.model.BackgroundCategory.NATURE_VILLAGE ->
                    if (idx % 2 == 0) Color.parseColor("#1B5E3A") else Color.parseColor("#2E7D32")
                com.example.data.model.BackgroundCategory.EDUCATION ->
                    if (idx % 2 == 0) Color.parseColor("#D6C2B0") else Color.parseColor("#991B1B")
                com.example.data.model.BackgroundCategory.HOMES_LIVING ->
                    if (idx % 2 == 0) Color.parseColor("#6D4C41") else Color.parseColor("#B45309")
                com.example.data.model.BackgroundCategory.ROADS_CITY ->
                    if (idx % 2 == 0) Color.parseColor("#334155") else shadeColor(accent, 0.55f)
                else ->
                    if (idx % 2 == 0) Color.parseColor("#1E293B") else shadeColor(accent, 0.45f)
            }
            drawBox3D(canvas, Vec3(px, ph / 2f, pz), 0.7f, ph, 0.7f, col, paint, ::project)
        }

        // 2.5 Scene prop accent in 3D viewport
        if (scene.prop != PropType.NONE) {
            SceneRenderer2D.drawSceneProp2D(
                canvas, width, height, scene.prop, effTime, paint,
                propX = scene.propX, propY = scene.propY, propScale = scene.propScale
            )
        }

        // 3. 3D Cartoon Characters with speaker spotlight & audio-synced lip-sync
        val activeSpeaker = scene.speakerName.trim()
        val activeSpeakerChar = if (activeSpeaker.isNotBlank() && scene.characters.size >= 2) {
            scene.characters.firstOrNull { it.name.trim().equals(activeSpeaker, ignoreCase = true) }
        } else null
        val activeSpeakerX = activeSpeakerChar?.x
        scene.characters.forEachIndexed { idx, character ->
            val isSpeaker = activeSpeaker.isBlank() ||
                character.name.trim().equals(activeSpeaker, ignoreCase = true) ||
                scene.characters.size == 1
            drawCharacter3D(
                canvas = canvas,
                c = character,
                idx = idx,
                timeSec = effTime,
                paint = paint,
                project = ::project,
                voiceAmplitude = if (isSpeaker) voiceAmplitude else -1f,
                isActiveSpeaker = isSpeaker && activeSpeaker.isNotBlank() && scene.characters.size >= 2,
                footstepDustEnabled = scene.footstepDustEnabled,
                autoLookAtSpeaker = scene.autoLookAtSpeaker,
                listenerNodEnabled = scene.listenerNodEnabled,
                breezeMotionEnabled = scene.breezeMotionEnabled,
                speakerX = activeSpeakerX,
                timeOfDay = scene.timeOfDay
            )
        }

        // 3.5 Weather particles & cinematic mood vignette
        SceneRenderer2D.drawWeatherAndLighting(
            canvas = canvas,
            w = width,
            h = height,
            weather = scene.weatherEffect,
            emotion = scene.emotion,
            timeSec = effTime,
            paint = paint,
            intensity = scene.weatherIntensity
        )

        if (scene.lightRayEffect != LightRayEffect.NONE) {
            SceneRenderer2D.drawLightRays(canvas, width, height, scene.lightRayEffect, effTime, paint)
        }

        if (hasDutchTilt) {
            canvas.restore()
        }

        // 4. 3D Mode Badge + Subtitle
        paint.color = Color.argb(180, 11, 13, 20)
        canvas.drawRoundRect(20f, 20f, 220f, 66f, 22f, 22f, paint)
        paint.color = accent
        paint.textSize = (width * 0.028f).coerceIn(18f, 26f)
        paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("3D • দৃশ্য ${scene.order}", 40f, 51f, paint)

        if (showSubtitle && scene.showSubtitle) {
            val subtitleText = (if (scene.dialogue.isNotBlank()) {
                if (scene.speakerName.isNotBlank()) "${scene.speakerName}: ${scene.dialogue}" else scene.dialogue
            } else {
                scene.narration
            }).trim().let { base ->
                if (scene.autoEmojiSubtitle && base.isNotEmpty()) "$base ${SceneRenderer2D.emotionEmoji(scene.emotion)}" else base
            }
            if (subtitleText.isNotEmpty()) {
                SceneRenderer2D.drawSubtitleBox(
                    canvas = canvas,
                    w = width,
                    h = height,
                    text = subtitleText,
                    subtitleSizeSp = subtitleSizeSp,
                    density = density,
                    paint = paint,
                    style = scene.subtitleStyle,
                    progress = progress.coerceIn(0f, 1f),
                    speakerName = scene.speakerName,
                    textColorHex = scene.subtitleColorHex,
                    position = scene.subtitlePosition,
                    bgOpacity = scene.subtitleBgOpacity,
                    outlineEnabled = scene.subtitleOutlineEnabled
                )
            }
        }

        if (scene.breakingTickerText.isNotBlank()) {
            SceneRenderer2D.drawBreakingNewsTicker(canvas, width, height, scene.breakingTickerText, effTime, paint)
        }
        val clampedP = progress.coerceIn(0f, 1f)
        if (scene.floatingCalloutText.isNotBlank()) {
            SceneRenderer2D.drawFloatingCalloutTitle(canvas, width, height, scene.floatingCalloutText, clampedP, paint)
        }
        if (scene.actionOverlay != com.example.data.model.ActionOverlayEffect.NONE) {
            SceneRenderer2D.drawActionOverlay(canvas, width, height, scene.actionOverlay, effTime, paint)
        }
        if (scene.thoughtBubbleText.isNotBlank()) {
            SceneRenderer2D.drawThoughtBubble(canvas, width, height, scene.thoughtBubbleText, width * 0.56f, height * 0.34f, clampedP, effTime, paint)
        }
        if (scene.hookBadgeText.isNotBlank() || scene.hookCountdownEnabled) {
            SceneRenderer2D.drawHookAndCountdown(canvas, width, height, scene.hookBadgeText, scene.hookCountdownEnabled, clampedP, paint)
        }
        if (scene.timeJumpCardText.isNotBlank() && clampedP < 0.44f) {
            SceneRenderer2D.drawTimeJumpCard(canvas, width, height, scene.timeJumpCardText, clampedP / 0.44f, paint)
        }
        if (scene.stampBadgeText.isNotBlank()) {
            SceneRenderer2D.drawStampBadge(canvas, width, height, scene.stampBadgeText, clampedP, paint)
        }
        if (scene.emojiRain != EmojiRainEffect.NONE) {
            SceneRenderer2D.drawEmojiRain(canvas, width, height, scene.emojiRain, effTime, paint)
        }
        if (scene.namePlateText.isNotBlank()) {
            SceneRenderer2D.drawNamePlate(canvas, width, height, scene.namePlateText, (clampedP / 0.72f).coerceIn(0f, 1f), paint)
        }
        if (scene.colorWarmth != 0f || scene.vignetteStrength > 0.01f) {
            SceneRenderer2D.drawWarmthAndVignette(canvas, width, height, scene.colorWarmth, scene.vignetteStrength, paint)
        }
        if (scene.cinemaLetterbox || scene.showSceneCounter) {
            SceneRenderer2D.drawCinemaLetterboxAndCounter(canvas, width, height, scene.cinemaLetterbox, scene.showSceneCounter, sceneIndex, totalScenes, scene.order, paint)
        }
    }

    /**
     * Turntable 3D preview stage for the Character Designer screen.
     */
    fun drawCharacterPreview3D(
        canvas: Canvas,
        width: Float,
        height: Float,
        character: SceneCharacter,
        timeSec: Float,
        rotationOffsetRad: Float = 0f,
        showBoneOverlay: Boolean = false,
        activeJoint: RigJoint? = null
    ) {
        if (width <= 1f || height <= 1f) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val accent = parseHex(character.colorHex, Color.parseColor("#22D3EE"))

        paint.shader = LinearGradient(
            0f, 0f, 0f, height,
            intArrayOf(Color.parseColor("#111728"), Color.parseColor("#080A10")),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        val yaw = rotationOffsetRad + sin(timeSec * 0.5f) * 0.20f
        val camDist = 4.6f
        val camY = 1.35f
        val fov = minOf(width, height) * 1.15f
        val horizonY = height * 0.54f

        fun project(p: Vec3): ProjPoint? {
            val rx = p.x * cos(yaw) - p.z * sin(yaw)
            val rz = p.x * sin(yaw) + p.z * cos(yaw) + camDist
            if (rz <= 0.4f) return null
            val ry = p.y - camY
            val scale = fov / rz
            return ProjPoint(width / 2f + rx * scale, horizonY - ry * scale, scale, rz)
        }

        // Studio floor grid
        paint.color = accent
        paint.strokeWidth = 2f
        for (i in -3..3) {
            paint.alpha = (95 - abs(i) * 18).coerceAtLeast(25)
            val a = project(Vec3(i.toFloat(), 0f, -3f))
            val b = project(Vec3(i.toFloat(), 0f, 3f))
            if (a != null && b != null) canvas.drawLine(a.x, a.y, b.x, b.y, paint)
            val c = project(Vec3(-3f, 0f, i.toFloat()))
            val d = project(Vec3(3f, 0f, i.toFloat()))
            if (c != null && d != null) canvas.drawLine(c.x, c.y, d.x, d.y, paint)
        }
        paint.alpha = 255

        // Draw character centered on stage
        drawCharacter3D(
            canvas = canvas,
            c = character.copy(x = 0.5f, y = 0.65f),
            idx = 0,
            timeSec = timeSec,
            paint = paint,
            project = ::project,
            showBoneOverlay = showBoneOverlay,
            activeJoint = activeJoint
        )
    }

    private fun drawCharacter3D(
        canvas: Canvas,
        c: SceneCharacter,
        idx: Int,
        timeSec: Float,
        paint: Paint,
        project: (Vec3) -> ProjPoint?,
        voiceAmplitude: Float = -1f,
        showBoneOverlay: Boolean = false,
        activeJoint: RigJoint? = null,
        isActiveSpeaker: Boolean = false,
        footstepDustEnabled: Boolean = true,
        autoLookAtSpeaker: Boolean = true,
        listenerNodEnabled: Boolean = true,
        breezeMotionEnabled: Boolean = true,
        speakerX: Float? = null,
        timeOfDay: com.example.data.model.TimeOfDay = com.example.data.model.TimeOfDay.AUTO
    ) {
        val shiverOffset = if (c.action == CharacterAction.SHIVER) sin(timeSec * 42f) * 0.06f else 0f
        val worldX = (c.x - 0.5f) * 4.4f + shiverOffset
        val worldZ = (c.y - 0.65f) * 3.5f
        val phase = timeSec * 4f + idx * 1.5f
        val bob = when (c.action) {
            CharacterAction.JUMP -> abs(sin(phase)) * 0.85f
            CharacterAction.RUN -> abs(sin(phase * 2.4f)) * 0.32f
            CharacterAction.WALK -> abs(sin(phase * 1.4f)) * 0.14f
            CharacterAction.SIT_TALK, CharacterAction.WRAP_SHAWL_SIT -> -0.28f + sin(phase * 1.2f) * 0.03f
            CharacterAction.TOUCH_FEET_SALAM -> -0.34f
            CharacterAction.SURPRISED -> abs(sin(phase * 2.0f)) * 0.35f
            CharacterAction.ANGRY_GESTURE -> abs(sin(phase * 3.0f)) * 0.14f
            CharacterAction.HEAD_HOLD_STRESS -> sin(phase * 3.2f) * 0.04f
            CharacterAction.PLEAD_HANDS -> abs(sin(phase * 1.8f)) * 0.05f
            CharacterAction.BEATING_CHEST_CRY -> abs(sin(phase * 4.5f)) * 0.06f
            CharacterAction.HANDS_ON_HIPS -> sin(phase * 0.8f) * 0.03f
            else -> sin(phase * 0.7f) * 0.06f
        }
        val primary = parseHex(c.colorHex, Color.parseColor("#22D3EE"))
        val secondary = parseHex(c.secondaryColorHex, Color.parseColor("#F59E0B"))
        val skinColor = parseHex(c.skinToneHex, Color.parseColor("#FDE68A"))
        val hairColor = parseHex(c.hairColorHex, Color.parseColor("#1E1B4B"))
        val s = (c.scale * c.heightScale).coerceIn(0.70f, 1.48f)
        val rig = c.rig
        val costume = c.costume
        val sw = (rig.shoulderWidth.coerceIn(0.8f, 1.35f) * c.bodyBuild.widthScale).coerceIn(0.75f, 1.50f)
        val ll = rig.limbLength.coerceIn(0.8f, 1.3f)
        val hs = rig.headScale.coerceIn(0.8f, 1.3f)
        val deg = (PI / 180.0).toFloat()
        val extraStoop = (if (c.elderStoopEnabled) 10f else 0f) +
            if (c.action == CharacterAction.TOUCH_FEET_SALAM) 28f else 0f
        val leanDx = sin((rig.torsoLean + extraStoop) * deg) * 0.28f * s
        val textureShader = CostumeTextureHelper.createTiledShader(costume, 110f * s)

        // Soft layered contact shadow + subtle rim glow ring on ground (scales with jump height)
        project(Vec3(worldX, 0.02f, worldZ))?.let { sp ->
            val airFactor = (1f - bob * 0.42f).coerceIn(0.45f, 1.0f)
            val rx = sp.scale * 0.64f * s * sw * airFactor
            val ry = sp.scale * 0.19f * s * airFactor
            if (isActiveSpeaker) {
                val pulse = 0.72f + 0.28f * sin(timeSec * 5.2f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3.2f
                paint.color = Color.argb((195 * pulse).toInt(), 34, 211, 238)
                val ringScale = 1.38f + 0.10f * pulse
                canvas.drawOval(sp.x - rx * ringScale, sp.y - ry * ringScale, sp.x + rx * ringScale, sp.y + ry * ringScale, paint)
                paint.style = Paint.Style.FILL
            }
            if (c.contactShadowEnabled) {
                paint.color = Color.argb((42 * airFactor).toInt(), Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawOval(sp.x - rx * 1.25f, sp.y - ry * 1.25f, sp.x + rx * 1.25f, sp.y + ry * 1.25f, paint)
                paint.color = Color.argb((135 * airFactor).toInt(), 0, 0, 0)
                canvas.drawOval(sp.x - rx, sp.y - ry, sp.x + rx, sp.y + ry, paint)
            }
            if (c.auraEffect != CharacterAuraEffect.NONE) {
                canvas.save()
                canvas.translate(sp.x, sp.y - sp.scale * 1.05f * s)
                SceneRenderer2D.drawCharacterAura(canvas, sp.scale * 1.15f * s, c.auraEffect, timeSec, paint)
                canvas.restore()
            }
            if (footstepDustEnabled && (c.action == CharacterAction.WALK || c.action == CharacterAction.RUN)) {
                canvas.save()
                canvas.translate(sp.x, sp.y - sp.scale * 0.5f * s)
                SceneRenderer2D.drawFootstepDust(canvas, sp.scale * 0.72f * s, timeSec, paint)
                canvas.restore()
            }
        }

        // Flowing 3D cape behind torso
        if (costume.capeEnabled) {
            val capeColor = parseHex(costume.capeColorHex, Color.parseColor("#A855F7"))
            val sway = sin(phase * 1.1f) * 0.10f * s
            drawBox3D(canvas, Vec3(worldX + leanDx * 0.4f, 0.96f * s + bob, worldZ + 0.34f * s + sway), 1.05f * s * sw, 1.35f * s, 0.08f * s, capeColor, paint, project)
        }

        // Articulated 3D Legs
        val legSwing = if (c.action == CharacterAction.WALK || c.action == CharacterAction.RUN) sin(phase * 1.8f) * 0.16f else 0f
        val legColor = when (c.clothingStyle) {
            ClothingStyle.PANJABI, ClothingStyle.JUBBA_IMAM, ClothingStyle.DOCTOR_APRON, ClothingStyle.NURSE_UNIFORM -> Color.parseColor("#E2E8F0")
            ClothingStyle.LUNGI_FOTUA -> secondary
            ClothingStyle.POLICE_UNIFORM, ClothingStyle.COLLEGE_STUDENT -> Color.parseColor("#1E3A5F")
            ClothingStyle.SALWAR_KAMEEZ -> Color.parseColor("#FDE68A")
            ClothingStyle.FESTIVE_BOISHAKH -> Color.parseColor("#FEF2F2")
            ClothingStyle.LAWYER_COAT -> Color.parseColor("#0F172A")
            ClothingStyle.FIRE_FIGHTER -> Color.parseColor("#991B1B")
            ClothingStyle.BRIDAL_LEHENGA -> Color.parseColor("#B91C1C")
            else -> Color.parseColor("#1E293B")
        }
        val lHipPos = Vec3(worldX - 0.18f * s * sw, 0.72f * s + bob, worldZ)
        val lFootPos = Vec3(
            lHipPos.x - sin(rig.leftHip * deg) * 0.38f * s * ll,
            (0.06f + abs(sin(rig.leftKnee * deg)) * 0.10f) * s + bob,
            worldZ + legSwing + sin(rig.leftKnee * deg) * 0.22f * s
        )
        val rHipPos = Vec3(worldX + 0.18f * s * sw, 0.72f * s + bob, worldZ)
        val rFootPos = Vec3(
            rHipPos.x - sin(rig.rightHip * deg) * 0.38f * s * ll,
            (0.06f + abs(sin(rig.rightKnee * deg)) * 0.10f) * s + bob,
            worldZ - legSwing + sin(rig.rightKnee * deg) * 0.22f * s
        )
        drawBox3D(canvas, Vec3((lHipPos.x + lFootPos.x) * 0.5f, (lHipPos.y + lFootPos.y) * 0.5f, (lHipPos.z + lFootPos.z) * 0.5f), 0.22f * s, 0.70f * s * ll, 0.24f * s, legColor, paint, project)
        drawBox3D(canvas, Vec3((rHipPos.x + rFootPos.x) * 0.5f, (rHipPos.y + rFootPos.y) * 0.5f, (rHipPos.z + rFootPos.z) * 0.5f), 0.22f * s, 0.70f * s * ll, 0.24f * s, legColor, paint, project)
        // 3D Footwear styled by FootwearStyle
        if (c.footwear != FootwearStyle.BAREFOOT) {
            val shoeCol = when (c.footwear) {
                FootwearStyle.SANDALS -> Color.parseColor("#8B5A2B")
                FootwearStyle.SCHOOL_SHOES -> Color.parseColor("#111827")
                FootwearStyle.NAGRA -> Color.parseColor("#B45309")
                FootwearStyle.SNEAKERS -> secondary
                FootwearStyle.BAREFOOT -> skinColor
            }
            val soleCol = if (c.footwear == FootwearStyle.NAGRA) Color.parseColor("#FBBF24") else Color.parseColor("#F8FAFC")
            drawBox3D(canvas, Vec3(lFootPos.x, lFootPos.y + 0.04f * s, lFootPos.z - 0.08f * s), 0.26f * s, 0.14f * s, 0.36f * s, shoeCol, paint, project)
            drawBox3D(canvas, Vec3(rFootPos.x, rFootPos.y + 0.04f * s, rFootPos.z - 0.08f * s), 0.26f * s, 0.14f * s, 0.36f * s, shoeCol, paint, project)
            drawBox3D(canvas, Vec3(lFootPos.x, lFootPos.y - 0.02f * s, lFootPos.z - 0.08f * s), 0.27f * s, 0.05f * s, 0.37f * s, soleCol, paint, project)
            drawBox3D(canvas, Vec3(rFootPos.x, rFootPos.y - 0.02f * s, rFootPos.z - 0.08f * s), 0.27f * s, 0.05f * s, 0.37f * s, soleCol, paint, project)
        } else {
            drawBox3D(canvas, Vec3(lFootPos.x, lFootPos.y + 0.01f * s, lFootPos.z - 0.06f * s), 0.22f * s, 0.09f * s, 0.30f * s, skinColor, paint, project)
            drawBox3D(canvas, Vec3(rFootPos.x, rFootPos.y + 0.01f * s, rFootPos.z - 0.06f * s), 0.22f * s, 0.09f * s, 0.30f * s, skinColor, paint, project)
        }
        if (c.mudFeetEnabled) {
            val mudCol = Color.parseColor("#654321")
            drawBox3D(canvas, Vec3(lFootPos.x, lFootPos.y + 0.07f * s, lFootPos.z - 0.04f * s), 0.26f * s, 0.12f * s, 0.30f * s, mudCol, paint, project)
            drawBox3D(canvas, Vec3(rFootPos.x, rFootPos.y + 0.07f * s, rFootPos.z - 0.04f * s), 0.26f * s, 0.12f * s, 0.30f * s, mudCol, paint, project)
        }

        // Clothing body
        val torsoCenterX = worldX + leanDx * 0.6f
        val torsoBaseColor = when (c.clothingStyle) {
            ClothingStyle.SCHOOL, ClothingStyle.COLLEGE_STUDENT, ClothingStyle.DOCTOR_APRON, ClothingStyle.NURSE_UNIFORM -> Color.WHITE
            ClothingStyle.POLICE_UNIFORM -> Color.parseColor("#1D4E89")
            ClothingStyle.TRAFFIC_POLICE -> Color.parseColor("#60A5FA")
            ClothingStyle.ANSAR_CHOWKIDAR -> Color.parseColor("#4D7C0F")
            ClothingStyle.RICKSHAW_MAJHI -> Color.parseColor("#F1F5F9")
            ClothingStyle.FARMER_FOLDED_LUNGI -> Color.parseColor("#E2E8F0")
            ClothingStyle.CONSTRUCTION_WORKER -> Color.parseColor("#F97316")
            ClothingStyle.JAMDANI_SAREE -> primary
            ClothingStyle.BRIDAL_BENARASI -> Color.parseColor("#991B1B")
            ClothingStyle.LAWYER_COAT -> Color.parseColor("#0F172A")
            ClothingStyle.FIRE_FIGHTER -> Color.parseColor("#DC2626")
            ClothingStyle.SPORTS_JERSEY -> Color.parseColor("#15803D")
            ClothingStyle.BRIDAL_LEHENGA -> Color.parseColor("#B91C1C")
            ClothingStyle.FESTIVE_BOISHAKH -> Color.parseColor("#FEF2F2")
            ClothingStyle.JUBBA_IMAM -> Color.parseColor("#F8FAFC")
            else -> primary
        }
        val torsoH = when (c.clothingStyle) {
            ClothingStyle.PANJABI, ClothingStyle.SAREE, ClothingStyle.SALWAR_KAMEEZ, ClothingStyle.JUBBA_IMAM, ClothingStyle.DOCTOR_APRON, ClothingStyle.NURSE_UNIFORM, ClothingStyle.BRIDAL_LEHENGA, ClothingStyle.WINTER_SHAWL, ClothingStyle.JAMDANI_SAREE, ClothingStyle.BRIDAL_BENARASI -> 1.15f
            else -> 0.95f
        }
        val torsoW = 0.88f * s * sw
        val torsoCenter = Vec3(torsoCenterX, 1.12f * s + bob, worldZ)
        drawBox3D(canvas, torsoCenter, torsoW, torsoH * s, 0.52f * s, torsoBaseColor, paint, project, frontShader = textureShader)

        // Belt in 3D
        if (costume.beltEnabled) {
            drawBox3D(canvas, Vec3(torsoCenterX, 0.72f * s + bob, worldZ - 0.01f), torsoW * 1.04f, 0.14f * s, 0.56f * s, Color.parseColor("#1E293B"), paint, project)
            drawBox3D(canvas, Vec3(torsoCenterX, 0.72f * s + bob, worldZ - 0.30f * s), 0.22f * s, 0.16f * s, 0.06f * s, Color.parseColor("#FBBF24"), paint, project)
        }

        // Front torso overlay: vector pattern, trim border & chest emblem
        val frontTL = project(Vec3(torsoCenterX - torsoW * 0.5f, torsoCenter.y + torsoH * 0.5f * s, worldZ - 0.27f * s))
        val frontBR = project(Vec3(torsoCenterX + torsoW * 0.5f, torsoCenter.y - torsoH * 0.5f * s, worldZ - 0.27f * s))
        if (frontTL != null && frontBR != null) {
            val l = minOf(frontTL.x, frontBR.x)
            val r = maxOf(frontTL.x, frontBR.x)
            val t = minOf(frontTL.y, frontBR.y)
            val b = maxOf(frontTL.y, frontBR.y)
            val rect = RectF(l, t, r, b)
            CostumeTextureHelper.drawPatternOverlay(canvas, rect, costume.pattern, costume.patternOpacity, secondary, paint)
            CostumeTextureHelper.drawTrimOverlay(canvas, rect, costume.trimStyle, secondary, paint)
            val emblemColor = parseHex(costume.emblemColorHex, secondary)
            CostumeTextureHelper.drawEmblem(canvas, (l + r) * 0.5f, t + (b - t) * 0.36f, (r - l) * 0.18f, costume.emblemStyle, emblemColor, paint)
        }

        // Layered outfit trim in 3D
        when (c.clothingStyle) {
            ClothingStyle.PANJABI, ClothingStyle.JUBBA_IMAM -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.28f * s + bob, worldZ - 0.27f * s), 0.22f * s, 0.55f * s, 0.06f * s, secondary, paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 0.62f * s + bob, worldZ - 0.27f * s), torsoW * 0.98f, 0.12f * s, 0.06f * s, secondary, paint, project)
            }
            ClothingStyle.LUNGI_FOTUA -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 0.58f * s + bob, worldZ - 0.27f * s), torsoW * 1.02f, 0.38f * s, 0.08f * s, secondary, paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 0.58f * s + bob, worldZ - 0.31f * s), torsoW * 1.02f, 0.07f * s, 0.04f * s, Color.parseColor("#F8FAFC"), paint, project)
            }
            ClothingStyle.SAREE -> {
                drawBox3D(canvas, Vec3(torsoCenterX + 0.12f * s * sw, 1.12f * s + bob, worldZ - 0.27f * s), 0.32f * s, 1.08f * s, 0.07f * s, secondary, paint, project)
            }
            ClothingStyle.SALWAR_KAMEEZ -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.48f * s + bob, worldZ - 0.28f * s), torsoW * 0.96f, 0.18f * s, 0.07f * s, secondary, paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 0.62f * s + bob, worldZ - 0.27f * s), torsoW * 0.96f, 0.12f * s, 0.06f * s, secondary, paint, project)
            }
            ClothingStyle.POLICE_UNIFORM -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.38f * s + bob, worldZ - 0.28f * s), 0.12f * s, 0.42f * s, 0.05f * s, Color.parseColor("#F59E0B"), paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX - 0.26f * s, 1.35f * s + bob, worldZ - 0.28f * s), 0.18f * s, 0.18f * s, 0.05f * s, Color.parseColor("#FBBF24"), paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 0.72f * s + bob, worldZ - 0.01f), torsoW * 1.04f, 0.14f * s, 0.56f * s, Color.parseColor("#111827"), paint, project)
            }
            ClothingStyle.DOCTOR_APRON -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.24f * s + bob, worldZ - 0.27f * s), 0.28f * s, 0.62f * s, 0.05f * s, primary, paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 1.44f * s + bob, worldZ - 0.30f * s), 0.36f * s, 0.12f * s, 0.05f * s, Color.parseColor("#334155"), paint, project)
            }
            ClothingStyle.FESTIVE_BOISHAKH -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.24f * s + bob, worldZ - 0.27f * s), 0.24f * s, 0.60f * s, 0.06f * s, Color.parseColor("#DC2626"), paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 0.62f * s + bob, worldZ - 0.27f * s), torsoW * 1.02f, 0.16f * s, 0.06f * s, Color.parseColor("#DC2626"), paint, project)
            }
            ClothingStyle.FORMAL, ClothingStyle.SCHOOL -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.20f * s + bob, worldZ - 0.27f * s), 0.14f * s, 0.62f * s, 0.06f * s, secondary, paint, project)
            }
            ClothingStyle.HOODIE -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.56f * s + bob, worldZ), torsoW * 1.06f, 0.18f * s, 0.58f * s, secondary, paint, project)
            }
            ClothingStyle.ARMOR -> {
                drawBox3D(canvas, Vec3(torsoCenterX - 0.50f * s * sw, 1.48f * s + bob, worldZ), 0.32f * s, 0.28f * s, 0.52f * s, secondary, paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX + 0.50f * s * sw, 1.48f * s + bob, worldZ), 0.32f * s, 0.28f * s, 0.52f * s, secondary, paint, project)
            }
            ClothingStyle.COLLEGE_STUDENT -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.24f * s + bob, worldZ - 0.27f * s), 0.12f * s, 0.52f * s, 0.05f * s, Color.parseColor("#1D4ED8"), paint, project)
            }
            ClothingStyle.LAWYER_COAT -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.44f * s + bob, worldZ - 0.28f * s), 0.18f * s, 0.26f * s, 0.05f * s, Color.WHITE, paint, project)
            }
            ClothingStyle.NURSE_UNIFORM -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.24f * s + bob, worldZ - 0.28f * s), 0.10f * s, 0.26f * s, 0.05f * s, Color.parseColor("#EF4444"), paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 1.24f * s + bob, worldZ - 0.28f * s), 0.26f * s, 0.10f * s, 0.05f * s, Color.parseColor("#EF4444"), paint, project)
            }
            ClothingStyle.FIRE_FIGHTER -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.05f * s + bob, worldZ - 0.27f * s), torsoW * 1.02f, 0.14f * s, 0.06f * s, Color.parseColor("#FACC15"), paint, project)
            }
            ClothingStyle.GARMENT_WORKER -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.04f * s + bob, worldZ - 0.27f * s), torsoW * 0.72f, 0.48f * s, 0.05f * s, Color.WHITE, paint, project)
            }
            ClothingStyle.SPORTS_JERSEY -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.28f * s + bob, worldZ - 0.27f * s), torsoW * 1.02f, 0.18f * s, 0.06f * s, Color.parseColor("#DC2626"), paint, project)
            }
            ClothingStyle.WINTER_SHAWL -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.38f * s + bob, worldZ - 0.02f), torsoW * 1.12f, 0.46f * s, 0.58f * s, secondary, paint, project)
            }
            ClothingStyle.BRIDAL_LEHENGA -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 0.65f * s + bob, worldZ - 0.27f * s), torsoW * 1.04f, 0.22f * s, 0.07f * s, Color.parseColor("#FBBF24"), paint, project)
            }
            ClothingStyle.TRAFFIC_POLICE -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.12f * s + bob, worldZ - 0.28f * s), torsoW * 1.02f, 0.14f * s, 0.06f * s, Color.parseColor("#FACC15"), paint, project)
            }
            ClothingStyle.ANSAR_CHOWKIDAR -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 0.72f * s + bob, worldZ - 0.28f * s), torsoW * 1.02f, 0.14f * s, 0.06f * s, Color.parseColor("#DC2626"), paint, project)
            }
            ClothingStyle.RICKSHAW_MAJHI -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 0.72f * s + bob, worldZ - 0.26f * s), torsoW * 1.04f, 0.28f * s, 0.08f * s, Color.parseColor("#DC2626"), paint, project)
            }
            ClothingStyle.FARMER_FOLDED_LUNGI -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 0.68f * s + bob, worldZ - 0.26f * s), torsoW * 1.04f, 0.30f * s, 0.08f * s, secondary, paint, project)
            }
            ClothingStyle.CONSTRUCTION_WORKER -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.14f * s + bob, worldZ - 0.28f * s), torsoW * 1.02f, 0.10f * s, 0.06f * s, Color.parseColor("#EAB308"), paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 0.90f * s + bob, worldZ - 0.28f * s), torsoW * 1.02f, 0.10f * s, 0.06f * s, Color.parseColor("#EAB308"), paint, project)
            }
            ClothingStyle.JAMDANI_SAREE, ClothingStyle.BRIDAL_BENARASI -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 0.64f * s + bob, worldZ - 0.28f * s), torsoW * 1.04f, 0.18f * s, 0.07f * s, Color.parseColor("#FBBF24"), paint, project)
            }
            ClothingStyle.CASUAL -> {}
        }

        // Scarf / Tie / Necklace / Stethoscope / ID Card 3D accents
        if (c.accessory == AccessoryStyle.SCARF) {
            drawBox3D(canvas, Vec3(torsoCenterX, 1.62f * s + bob, worldZ), 0.72f * s * sw, 0.18f * s, 0.58f * s, secondary, paint, project)
        }
        if (c.tieEnabled) {
            drawBox3D(canvas, Vec3(torsoCenterX, 1.26f * s + bob, worldZ - 0.30f * s), 0.12f * s, 0.50f * s, 0.05f * s, Color.parseColor("#B91C1C"), paint, project)
        }
        if (c.necklaceEnabled) {
            drawBox3D(canvas, Vec3(torsoCenterX, 1.54f * s + bob, worldZ - 0.29f * s), 0.36f * s, 0.08f * s, 0.05f * s, Color.parseColor("#FBBF24"), paint, project)
        }
        if (c.idCardEnabled) {
            drawBox3D(canvas, Vec3(torsoCenterX, 1.18f * s + bob, worldZ - 0.30f * s), 0.20f * s, 0.26f * s, 0.05f * s, Color.WHITE, paint, project)
        }
        if (c.stethoscopeEnabled) {
            drawBox3D(canvas, Vec3(torsoCenterX, 1.46f * s + bob, worldZ - 0.30f * s), 0.42f * s, 0.10f * s, 0.05f * s, Color.parseColor("#334155"), paint, project)
        }

        // Articulated 3D Arms using FK shoulder/elbow angles
        val waveLift = when (c.action) {
            CharacterAction.WAVE -> -95f + sin(phase * 2.2f) * 24f
            CharacterAction.POINT_WARNING -> -82f + sin(phase * 3f) * 8f
            CharacterAction.SALAM_SALUTE -> -125f
            CharacterAction.HEAD_HOLD_STRESS -> -135f
            CharacterAction.PLEAD_HANDS -> 100f - sin(phase * 2.5f) * 6f
            CharacterAction.HANDS_ON_HIPS -> -34f
            CharacterAction.SCRATCH_HEAD -> -148f + sin(phase * 6f) * 8f
            CharacterAction.PHONE_CALL -> 134f
            CharacterAction.WAVE_NO -> -90f + sin(phase * 6.5f) * 18f
            CharacterAction.BEATING_CHEST_CRY -> 82f - abs(sin(phase * 5.5f)) * 18f
            CharacterAction.CALL_RICKSHAW -> -138f + sin(phase * 3f) * 12f
            CharacterAction.PRAY_DUA -> 112f - sin(phase * 1.4f) * 4f
            CharacterAction.SIP_TEA -> 128f - sin(phase * 1.8f) * 10f
            CharacterAction.CLAP -> 88f - abs(sin(phase * 7.5f)) * 16f
            CharacterAction.SHY_LAUGH -> 124f - sin(phase * 5f) * 4f
            CharacterAction.STRETCH_YAWN -> -152f + sin(phase * 1.5f) * 6f
            CharacterAction.SHIVER -> 22f + sin(phase * 16f) * 6f
            CharacterAction.PASS_ITEM -> -86f + sin(phase * 1.8f) * 6f
            CharacterAction.TOUCH_FEET_SALAM -> 48f
            CharacterAction.COOKING_STIR -> 74f + sin(phase * 4.5f) * 20f
            CharacterAction.READ_HOLD -> 96f
            CharacterAction.CARRY_HIP_POT -> -34f + sin(phase * 1.5f) * 5f
            CharacterAction.WRAP_SHAWL_SIT -> 64f
            CharacterAction.HOLD_BABY -> 78f + sin(phase * 1.4f) * 5f
            else -> 0f
        }
        val lExtraLift = when (c.action) {
            CharacterAction.HEAD_HOLD_STRESS -> 132f
            CharacterAction.PLEAD_HANDS -> -100f + sin(phase * 2.5f) * 6f
            CharacterAction.HANDS_ON_HIPS -> 34f
            CharacterAction.BEATING_CHEST_CRY -> -82f + abs(sin(phase * 5.5f)) * 18f
            CharacterAction.PRAY_DUA -> -112f + sin(phase * 1.4f) * 4f
            CharacterAction.CLAP -> -88f + abs(sin(phase * 7.5f)) * 16f
            CharacterAction.SHY_LAUGH -> -124f + sin(phase * 5f) * 4f
            CharacterAction.STRETCH_YAWN -> 152f - sin(phase * 1.5f) * 6f
            CharacterAction.SHIVER -> -22f - sin(phase * 16f) * 6f
            CharacterAction.READ_HOLD -> -96f
            CharacterAction.CARRY_HIP_POT -> -52f
            CharacterAction.WRAP_SHAWL_SIT -> -64f
            CharacterAction.HOLD_BABY -> -78f - sin(phase * 1.4f) * 5f
            else -> 0f
        }
        val armColor = when (c.clothingStyle) {
            ClothingStyle.SAREE, ClothingStyle.BRIDAL_LEHENGA, ClothingStyle.JAMDANI_SAREE, ClothingStyle.BRIDAL_BENARASI, ClothingStyle.RICKSHAW_MAJHI -> skinColor
            ClothingStyle.DOCTOR_APRON, ClothingStyle.NURSE_UNIFORM -> Color.WHITE
            ClothingStyle.POLICE_UNIFORM -> Color.parseColor("#1D4E89")
            ClothingStyle.TRAFFIC_POLICE -> Color.parseColor("#60A5FA")
            ClothingStyle.ANSAR_CHOWKIDAR -> Color.parseColor("#4D7C0F")
            ClothingStyle.CONSTRUCTION_WORKER -> Color.parseColor("#1D4ED8")
            ClothingStyle.LAWYER_COAT -> Color.parseColor("#0F172A")
            ClothingStyle.FIRE_FIGHTER -> Color.parseColor("#DC2626")
            ClothingStyle.SPORTS_JERSEY -> Color.parseColor("#15803D")
            ClothingStyle.FESTIVE_BOISHAKH -> Color.parseColor("#FEF2F2")
            ClothingStyle.JUBBA_IMAM -> Color.parseColor("#F8FAFC")
            else -> primary
        }
        val armLen = 0.72f * s * ll
        val lShPos = Vec3(torsoCenterX - 0.56f * s * sw, 1.48f * s + bob, worldZ)
        val lShAng = (rig.leftShoulder + lExtraLift) * deg
        val lElAng = (rig.leftShoulder + lExtraLift + rig.leftElbow * 0.5f) * deg
        val lHdPos = Vec3(
            lShPos.x - sin(lShAng) * armLen * 0.6f,
            lShPos.y - cos(lShAng) * armLen * 0.6f,
            worldZ - sin(lElAng) * 0.16f * s
        )
        val rShPos = Vec3(torsoCenterX + 0.56f * s * sw, 1.48f * s + bob, worldZ)
        val rShAng = (rig.rightShoulder + waveLift) * deg
        val rElAng = (rig.rightShoulder + waveLift + rig.rightElbow * 0.5f) * deg
        val rHdPos = Vec3(
            rShPos.x - sin(rShAng) * armLen * 0.6f,
            rShPos.y - cos(rShAng) * armLen * 0.6f,
            worldZ - sin(rElAng) * 0.16f * s
        )
        drawBox3D(canvas, Vec3((lShPos.x + lHdPos.x) * 0.5f, (lShPos.y + lHdPos.y) * 0.5f, (lShPos.z + lHdPos.z) * 0.5f), 0.24f * s, armLen * 0.9f, 0.24f * s, armColor, paint, project, frontShader = if (c.clothingStyle != ClothingStyle.SAREE) textureShader else null)
        drawBox3D(canvas, Vec3((rShPos.x + rHdPos.x) * 0.5f, (rShPos.y + rHdPos.y) * 0.5f, (rShPos.z + rHdPos.z) * 0.5f), 0.24f * s, armLen * 0.9f, 0.24f * s, armColor, paint, project, frontShader = if (c.clothingStyle != ClothingStyle.SAREE) textureShader else null)
        if (c.mehndiHandsEnabled) {
            listOf(lHdPos, rHdPos).forEach { hPos ->
                project(hPos)?.let { hp ->
                    paint.style = Paint.Style.FILL
                    paint.color = Color.parseColor("#9A3412")
                    canvas.drawCircle(hp.x, hp.y, (hp.scale * 0.08f * s).coerceAtLeast(3f), paint)
                }
            }
        }
        when (c.action) {
            CharacterAction.SIP_TEA -> project(rHdPos)?.let { rhp ->
                SceneRenderer2D.drawHeldProp2D(canvas, rhp.x, rhp.y, rhp.scale * 0.95f * s, com.example.data.model.HeldProp.TEA_CUP, paint)
            }
            CharacterAction.PHONE_CALL -> project(rHdPos)?.let { rhp ->
                SceneRenderer2D.drawHeldProp2D(canvas, rhp.x, rhp.y, rhp.scale * 0.95f * s, com.example.data.model.HeldProp.MOBILE_PHONE, paint)
            }
            CharacterAction.READ_HOLD -> project(Vec3((lHdPos.x + rHdPos.x) * 0.5f, (lHdPos.y + rHdPos.y) * 0.5f, (lHdPos.z + rHdPos.z) * 0.5f))?.let { mid ->
                SceneRenderer2D.drawHeldProp2D(canvas, mid.x, mid.y, mid.scale * 1.05f * s, com.example.data.model.HeldProp.BOOK, paint)
            }
            CharacterAction.CARRY_HIP_POT -> project(Vec3(worldX - 0.58f * s * sw, 0.96f * s + bob, worldZ))?.let { potP ->
                SceneRenderer2D.drawHeldProp2D(canvas, potP.x, potP.y, potP.scale * 1.1f * s, com.example.data.model.HeldProp.CLAY_POT, paint)
            }
            CharacterAction.HOLD_BABY -> project(Vec3((lHdPos.x + rHdPos.x) * 0.5f, (lHdPos.y + rHdPos.y) * 0.5f, (lHdPos.z + rHdPos.z) * 0.5f))?.let { mid ->
                val bs = mid.scale * 0.85f * s
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#FDE68A")
                canvas.drawRoundRect(mid.x - bs * 0.34f, mid.y - bs * 0.14f, mid.x + bs * 0.34f, mid.y + bs * 0.16f, bs * 0.14f, bs * 0.14f, paint)
                paint.color = Color.parseColor("#FCA5A5")
                canvas.drawOval(mid.x - bs * 0.20f, mid.y - bs * 0.12f, mid.x + bs * 0.20f, mid.y + bs * 0.14f, paint)
                paint.color = skinColor
                canvas.drawCircle(mid.x - bs * 0.18f, mid.y - bs * 0.02f, bs * 0.12f, paint)
            }
            else -> if (c.heldProp != com.example.data.model.HeldProp.NONE && c.heldProp != com.example.data.model.HeldProp.HEAD_BASKET) {
                project(rHdPos)?.let { rhp ->
                    SceneRenderer2D.drawHeldProp2D(canvas, rhp.x, rhp.y, rhp.scale * 0.95f * s, c.heldProp, paint)
                }
            }
        }

        // Head position influenced by torsoLean, headTilt, headNod & listener nod
        val listenerNodY = if (listenerNodEnabled && !isActiveSpeaker && speakerX != null) {
            sin(timeSec * 2.2f + idx) * 0.04f * s
        } else 0f
        val breezeSwayX = if (breezeMotionEnabled) sin(timeSec * 1.9f + idx * 0.9f) * 0.08f * s else 0f
        val headX = worldX + leanDx + sin(rig.headTilt * deg) * 0.16f * s
        val headY = (2.05f - abs(rig.headNod) * 0.003f) * s + bob + listenerNodY
        val headZ = worldZ + sin(rig.headNod * deg) * 0.10f * s

        // Hair 3D block layers
        when (c.hairStyle) {
            HairStyle.CAP -> {
                drawBox3D(canvas, Vec3(headX, headY + 0.33f * s * hs, headZ), 0.78f * s * hs, 0.24f * s * hs, 0.78f * s * hs, secondary, paint, project)
            }
            HairStyle.BUN -> {
                drawBox3D(canvas, Vec3(headX, headY + 0.47f * s * hs, headZ + 0.12f * s), 0.36f * s * hs, 0.30f * s * hs, 0.36f * s * hs, hairColor, paint, project)
            }
            HairStyle.SPIKY -> {
                drawBox3D(canvas, Vec3(headX, headY + 0.45f * s * hs, headZ), 0.46f * s * hs, 0.28f * s * hs, 0.46f * s * hs, hairColor, paint, project)
            }
            HairStyle.LONG -> {
                drawBox3D(canvas, Vec3(headX + breezeSwayX, headY - 0.15f * s, headZ + 0.26f * s), 0.74f * s * hs, 0.78f * s, 0.26f * s, hairColor, paint, project)
            }
            HairStyle.BRAIDED -> {
                drawBox3D(canvas, Vec3(headX + 0.38f * s * hs + breezeSwayX, headY - 0.24f * s, headZ + 0.20f * s), 0.20f * s, 0.85f * s, 0.20f * s, hairColor, paint, project)
            }
            HairStyle.HIJAB -> {
                drawBox3D(canvas, Vec3(headX + breezeSwayX * 0.6f, headY - 0.08f * s, headZ + 0.24f * s), 0.96f * s * hs, 1.05f * s * hs, 0.46f * s, secondary, paint, project)
            }
            HairStyle.LONG_CURLY -> {
                drawBox3D(canvas, Vec3(headX + breezeSwayX, headY - 0.15f * s, headZ + 0.26f * s), 0.86f * s * hs, 0.86f * s, 0.32f * s, hairColor, paint, project)
            }
            HairStyle.BALD, HairStyle.SIDE_PART, HairStyle.CURLY, HairStyle.SHORT -> {}
        }

        // Crown / Headphones 3D
        if (c.accessory == AccessoryStyle.CROWN) {
            drawBox3D(canvas, Vec3(headX, headY + 0.51f * s * hs, headZ), 0.54f * s * hs, 0.24f * s, 0.54f * s * hs, Color.parseColor("#FBBF24"), paint, project)
        } else if (c.accessory == AccessoryStyle.HEADPHONES) {
            drawBox3D(canvas, Vec3(headX - 0.48f * s * hs, headY, headZ), 0.18f * s, 0.34f * s, 0.30f * s, secondary, paint, project)
            drawBox3D(canvas, Vec3(headX + 0.48f * s * hs, headY, headZ), 0.18f * s, 0.34f * s, 0.30f * s, secondary, paint, project)
        }

        // 3D Human-like Neck connecting torso and head
        drawBox3D(canvas, Vec3(worldX + leanDx * 0.8f, 1.66f * s + bob, worldZ), 0.26f * s, 0.28f * s, 0.26f * s, skinColor, paint, project)

        // Head sphere with crisp cartoon outline, ears, hair cap & expressive face
        project(Vec3(headX, headY, headZ))?.let { hp ->
            val hr = hp.scale * 0.42f * s * hs
            val faceOut = Color.parseColor("#231815")
            // Rounded Cartoon Ears
            val earR = hr * 0.22f
            listOf(hp.x - hr * 0.94f, hp.x + hr * 0.94f).forEach { ex ->
                paint.color = faceOut
                canvas.drawOval(ex - earR - 2f, hp.y - earR * 0.95f - 2f, ex + earR + 2f, hp.y + earR * 1.15f + 2f, paint)
                paint.color = skinColor
                canvas.drawOval(ex - earR, hp.y - earR * 0.95f, ex + earR, hp.y + earR * 1.15f, paint)
                paint.color = Color.argb(55, 160, 82, 45)
                canvas.drawOval(ex - earR * 0.45f, hp.y - earR * 0.45f, ex + earR * 0.45f, hp.y + earR * 0.55f, paint)
                if (c.earringsEnabled) {
                    paint.color = Color.parseColor("#FBBF24")
                    canvas.drawCircle(ex, hp.y + earR * 1.45f, earR * 0.48f, paint)
                }
            }
            // Soft head scaled by FaceShape (Round / Oval / Square)
            val hRx = hr * 0.98f * c.faceShape.widthScale
            val hRy = hr * 1.03f * c.faceShape.heightScale
            if (c.faceShape == com.example.data.model.FaceShape.SQUARE) {
                paint.color = faceOut
                canvas.drawRoundRect(hp.x - hRx - 2.4f, hp.y - hRy - 2.4f, hp.x + hRx + 2.4f, hp.y + hRy + 2.4f, hr * 0.35f, hr * 0.35f, paint)
                paint.color = skinColor
                canvas.drawRoundRect(hp.x - hRx, hp.y - hRy, hp.x + hRx, hp.y + hRy, hr * 0.32f, hr * 0.32f, paint)
            } else {
                paint.color = faceOut
                canvas.drawOval(hp.x - hRx - 2.4f, hp.y - hRy - 2.4f, hp.x + hRx + 2.4f, hp.y + hRy + 2.4f, paint)
                paint.color = skinColor
                canvas.drawOval(hp.x - hRx, hp.y - hRy, hp.x + hRx, hp.y + hRy, paint)
            }
            if (c.softCelShading) {
                paint.color = Color.argb(38, 67, 20, 7)
                canvas.drawArc(hp.x - hRx, hp.y - hRy, hp.x + hRx, hp.y + hRy, -15f, 130f, false, paint)
            }
            if (c.timeOfDayTintEnabled && timeOfDay != com.example.data.model.TimeOfDay.AUTO) {
                val tintCol = SceneRenderer2D.timeOfDayCharacterTint(timeOfDay)
                if (Color.alpha(tintCol) > 0) {
                    paint.color = tintCol
                    canvas.drawOval(hp.x - hRx, hp.y - hRy, hp.x + hRx, hp.y + hRy, paint)
                }
            }
            if (c.hairStyle != HairStyle.BALD) {
                paint.color = if (c.hairStyle == HairStyle.CAP || c.hairStyle == HairStyle.HIJAB) secondary else hairColor
                canvas.drawArc(hp.x - hRx * 1.04f, hp.y - hRy * 1.04f, hp.x + hRx * 1.04f, hp.y + hr * 0.16f, 180f, 180f, true, paint)
                if (c.saltPepperHairEnabled) {
                    paint.color = Color.argb(200, 226, 232, 240)
                    canvas.drawOval(hp.x - hRx * 0.98f, hp.y - hRy * 0.25f, hp.x - hRx * 0.68f, hp.y + hRy * 0.14f, paint)
                    canvas.drawOval(hp.x + hRx * 0.68f, hp.y - hRy * 0.25f, hp.x + hRx * 0.98f, hp.y + hRy * 0.14f, paint)
                }
            }
            if (c.hairFlowerEnabled) {
                listOf(-0.20f, -0.06f, 0.08f, 0.22f).forEachIndexed { fi, fxFrac ->
                    paint.color = if (fi % 2 == 0) Color.WHITE else Color.parseColor("#FEF3C7")
                    canvas.drawCircle(hp.x + hRx * (fxFrac + 0.42f), hp.y - hRy * 0.62f + fi * hr * 0.06f, (hr * 0.13f).coerceAtLeast(3.2f), paint)
                }
            }
            if (c.wetLookEnabled) {
                paint.color = Color.argb(95, 186, 230, 253)
                canvas.drawOval(hp.x - hRx * 0.58f, hp.y - hRy * 0.85f, hp.x + hRx * 0.45f, hp.y - hRy * 0.50f, paint)
            }
            if (c.clothingStyle == ClothingStyle.CONSTRUCTION_WORKER) {
                paint.color = Color.parseColor("#FACC15")
                canvas.drawArc(hp.x - hRx * 1.08f, hp.y - hRy * 1.18f, hp.x + hRx * 1.08f, hp.y - hRy * 0.05f, 180f, 180f, true, paint)
                paint.color = Color.parseColor("#EAB308")
                canvas.drawRoundRect(hp.x - hRx * 1.20f, hp.y - hRy * 0.52f, hp.x + hRx * 1.20f, hp.y - hRy * 0.36f, 6f, 6f, paint)
            }
            if (c.headGamchaEnabled) {
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRoundRect(hp.x - hRx * 1.04f, hp.y - hRy * 0.56f, hp.x + hRx * 1.04f, hp.y - hRy * 0.34f, 6f, 6f, paint)
                paint.color = Color.WHITE
                for (gx in -3..3) {
                    val xOff = gx * hRx * 0.27f
                    canvas.drawRect(hp.x + xOff - hRx * 0.05f, hp.y - hRy * 0.56f, hp.x + xOff + hRx * 0.05f, hp.y - hRy * 0.34f, paint)
                }
            }
            if (c.heldProp == com.example.data.model.HeldProp.HEAD_BASKET) {
                SceneRenderer2D.drawHeldProp2D(canvas, hp.x, hp.y - hRy * 1.05f, hr * 2.8f, com.example.data.model.HeldProp.HEAD_BASKET, paint)
            }
            if (c.sindoorEnabled) {
                paint.color = Color.parseColor("#DC2626")
                canvas.drawRoundRect(hp.x - hr * 0.05f, hp.y - hRy, hp.x + hr * 0.05f, hp.y - hRy * 0.65f, 4f, 4f, paint)
            }
            if (c.darkCirclesEnabled) {
                paint.color = Color.argb(75, 71, 85, 105)
                canvas.drawOval(hp.x - hr * 0.44f, hp.y + hr * 0.06f, hp.x - hr * 0.14f, hp.y + hr * 0.20f, paint)
                canvas.drawOval(hp.x + hr * 0.14f, hp.y + hr * 0.06f, hp.x + hr * 0.44f, hp.y + hr * 0.20f, paint)
            }
            if (c.sunglassesEnabled) {
                paint.color = Color.parseColor("#0F172A")
                canvas.drawRoundRect(hp.x - hr * 0.56f, hp.y - hr * 0.22f, hp.x - hr * 0.06f, hp.y + hr * 0.12f, 8f, 8f, paint)
                canvas.drawRoundRect(hp.x + hr * 0.06f, hp.y - hr * 0.22f, hp.x + hr * 0.56f, hp.y + hr * 0.12f, 8f, 8f, paint)
            }
            if (c.blushEnabled) {
                paint.color = Color.argb(100, 244, 63, 94)
                canvas.drawOval(hp.x - hr * 0.66f, hp.y + hr * 0.10f, hp.x - hr * 0.36f, hp.y + hr * 0.26f, paint)
                canvas.drawOval(hp.x + hr * 0.36f, hp.y + hr * 0.10f, hp.x + hr * 0.66f, hp.y + hr * 0.26f, paint)
            }
            if (c.paanLipsEnabled) {
                paint.color = Color.parseColor("#B91C1C")
                canvas.drawOval(hp.x - hr * 0.22f, hp.y + hr * 0.22f, hp.x + hr * 0.22f, hp.y + hr * 0.36f, paint)
            }
            if (c.angryVeinFx) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(hp.x + hRx * 0.55f, hp.y - hRy * 0.55f, hr * 0.12f, paint)
                paint.style = Paint.Style.FILL
            }
            paint.color = Color.argb(66, 255, 255, 255)
            canvas.drawOval(hp.x - hr * 0.52f, hp.y - hr * 0.78f, hp.x + hr * 0.08f, hp.y - hr * 0.54f, paint)
            val blink = ((timeSec + idx * 0.92f) % 3.8f) > 3.63f
            paint.color = Color.parseColor("#231815")
            // Expressive emotion eyebrows
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = hr * (if (c.thickBrows) 0.135f else 0.08f)
            paint.strokeCap = Paint.Cap.ROUND
            when (c.emotion) {
                EmotionType.ANGRY -> {
                    canvas.drawLine(hp.x - hr * 0.48f, hp.y - hr * 0.34f, hp.x - hr * 0.14f, hp.y - hr * 0.22f, paint)
                    canvas.drawLine(hp.x + hr * 0.48f, hp.y - hr * 0.34f, hp.x + hr * 0.14f, hp.y - hr * 0.22f, paint)
                }
                EmotionType.SAD -> {
                    canvas.drawLine(hp.x - hr * 0.48f, hp.y - hr * 0.22f, hp.x - hr * 0.14f, hp.y - hr * 0.34f, paint)
                    canvas.drawLine(hp.x + hr * 0.48f, hp.y - hr * 0.22f, hp.x + hr * 0.14f, hp.y - hr * 0.34f, paint)
                }
                EmotionType.EXCITED, EmotionType.TENSE -> {
                    canvas.drawLine(hp.x - hr * 0.46f, hp.y - hr * 0.36f, hp.x - hr * 0.14f, hp.y - hr * 0.36f, paint)
                    canvas.drawLine(hp.x + hr * 0.14f, hp.y - hr * 0.36f, hp.x + hr * 0.46f, hp.y - hr * 0.36f, paint)
                }
                EmotionType.MYSTERY -> {
                    canvas.drawLine(hp.x - hr * 0.46f, hp.y - hr * 0.26f, hp.x - hr * 0.14f, hp.y - hr * 0.26f, paint)
                    canvas.drawLine(hp.x + hr * 0.14f, hp.y - hr * 0.38f, hp.x + hr * 0.46f, hp.y - hr * 0.28f, paint)
                }
                else -> if (c.thickBrows) {
                    canvas.drawLine(hp.x - hr * 0.46f, hp.y - hr * 0.27f, hp.x - hr * 0.14f, hp.y - hr * 0.29f, paint)
                    canvas.drawLine(hp.x + hr * 0.14f, hp.y - hr * 0.29f, hp.x + hr * 0.46f, hp.y - hr * 0.27f, paint)
                }
            }
            if (blink) {
                paint.strokeWidth = hr * 0.10f
                canvas.drawLine(hp.x - hr * 0.44f, hp.y - hr * 0.04f, hp.x - hr * 0.16f, hp.y - hr * 0.04f, paint)
                canvas.drawLine(hp.x + hr * 0.16f, hp.y - hr * 0.04f, hp.x + hr * 0.44f, hp.y - hr * 0.04f, paint)
                paint.style = Paint.Style.FILL
            } else {
                // Human-like cartoon sclera + dark iris + sparkle catchlights + eye gaze
                val sclRx = hr * 0.18f
                val sclRy = if (c.emotion == EmotionType.EXCITED) hr * 0.20f else hr * 0.17f
                val pR = hr * 0.098f
                val effectiveGaze = if (autoLookAtSpeaker && !isActiveSpeaker && speakerX != null) {
                    if (speakerX < c.x) EyeGazeDirection.LEFT else EyeGazeDirection.RIGHT
                } else c.eyeGaze
                val gazeDx = when (effectiveGaze) {
                    EyeGazeDirection.LEFT -> -sclRx * 0.34f
                    EyeGazeDirection.RIGHT -> sclRx * 0.34f
                    EyeGazeDirection.CENTER -> 0f
                }
                listOf(hp.x - hr * 0.30f, hp.x + hr * 0.30f).forEach { ex ->
                    paint.style = Paint.Style.FILL
                    paint.color = Color.WHITE
                    canvas.drawOval(ex - sclRx, hp.y - hr * 0.04f - sclRy, ex + sclRx, hp.y - hr * 0.04f + sclRy, paint)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (hr * 0.05f).coerceAtLeast(1.6f)
                    paint.color = faceOut
                    canvas.drawOval(ex - sclRx, hp.y - hr * 0.04f - sclRy, ex + sclRx, hp.y - hr * 0.04f + sclRy, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = Color.parseColor("#3B2418")
                    canvas.drawCircle(ex + gazeDx, hp.y - hr * 0.03f, pR * 1.15f, paint)
                    paint.color = Color.parseColor("#0F172A")
                    canvas.drawCircle(ex + gazeDx, hp.y - hr * 0.03f, pR * 0.7f, paint)
                    if (c.eyeCatchlightEnabled) {
                        paint.color = Color.WHITE
                        canvas.drawCircle(ex + gazeDx - pR * 0.42f, hp.y - hr * 0.08f, pR * 0.34f, paint)
                    }
                    if (c.sleepyEyesEnabled) {
                        paint.style = Paint.Style.FILL
                        paint.color = skinColor
                        canvas.drawRect(ex - sclRx - 1f, hp.y - hr * 0.04f - sclRy - 1f, ex + sclRx + 1f, hp.y - hr * 0.02f, paint)
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = (hr * 0.06f).coerceAtLeast(1.8f)
                        paint.color = faceOut
                        canvas.drawLine(ex - sclRx, hp.y - hr * 0.02f, ex + sclRx, hp.y - hr * 0.02f, paint)
                    }
                }
            }
            if (c.tearsEnabled) {
                val tearDropY = (timeSec * 1.8f) % 1f
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(220, 96, 165, 250)
                listOf(hp.x - hr * 0.30f, hp.x + hr * 0.30f).forEach { ex ->
                    canvas.drawOval(ex - hr * 0.06f, hp.y + hr * 0.14f + tearDropY * hr * 0.25f, ex + hr * 0.06f, hp.y + hr * 0.32f + tearDropY * hr * 0.25f, paint)
                }
            }
            if (c.sweatDropEnabled) {
                val swY = hp.y - hr * 0.44f + ((timeSec * 0.9f) % 1f) * hr * 0.16f
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(235, 125, 211, 252)
                canvas.drawOval(hp.x + hr * 0.56f, swY - hr * 0.14f, hp.x + hr * 0.74f, swY + hr * 0.14f, paint)
            }
            if (c.moleEnabled) {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#231815")
                canvas.drawCircle(hp.x + hr * 0.24f, hp.y + hr * 0.19f, (hr * 0.045f).coerceAtLeast(1.8f), paint)
            }
            // Cute sculpted nose
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (hr * 0.055f).coerceAtLeast(1.5f)
            paint.color = Color.argb(115, 120, 53, 15)
            canvas.drawArc(hp.x - hr * 0.08f, hp.y + hr * 0.06f, hp.x + hr * 0.08f, hp.y + hr * 0.20f, 15f, 150f, false, paint)
            paint.style = Paint.Style.FILL
            SceneRenderer2D.drawFacialDetails2D(
                canvas, hp.x, hp.y + hr * 0.04f, hr * 0.85f,
                c.facialHair, c.noseRingEnabled, c.ageWrinkles, paint,
                facialHairColorHex = c.facialHairColorHex
            )
            if (c.redNoseEnabled) {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(145, 239, 68, 68)
                canvas.drawCircle(hp.x, hp.y + hr * 0.12f, (hr * 0.11f).coerceAtLeast(3f), paint)
            }
            if (c.bandageEnabled) {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#FEF3C7")
                canvas.drawRoundRect(hp.x - hr * 0.56f, hp.y - hr * 0.48f, hp.x - hr * 0.22f, hp.y - hr * 0.34f, 4f, 4f, paint)
                paint.color = Color.parseColor("#D97706")
                canvas.drawCircle(hp.x - hr * 0.39f, hp.y - hr * 0.41f, (hr * 0.04f).coerceAtLeast(1.2f), paint)
            }
            if (c.coldBreathFx) {
                for (bi in 0..2) {
                    val bt = ((timeSec * 0.9f + bi * 0.33f) % 1f)
                    val bx = hp.x + hr * (0.24f + bt * 0.82f)
                    val by = hp.y + hr * (0.24f - bt * 0.26f)
                    val br = hr * (0.09f + bt * 0.14f)
                    paint.style = Paint.Style.FILL
                    paint.color = Color.argb(((1f - bt) * 140).toInt().coerceIn(0, 255), 241, 245, 249)
                    canvas.drawCircle(bx, by, br, paint)
                }
            }
            // Warm rosy cheeks on joyful / excited expressions
            if (c.emotion == EmotionType.JOY || c.emotion == EmotionType.EXCITED || c.emotion == EmotionType.CALM) {
                paint.color = Color.argb(if (c.emotion == EmotionType.CALM) 38 else 65, 244, 63, 94)
                canvas.drawOval(hp.x - hr * 0.62f, hp.y + hr * 0.08f, hp.x - hr * 0.38f, hp.y + hr * 0.24f, paint)
                canvas.drawOval(hp.x + hr * 0.38f, hp.y + hr * 0.08f, hp.x + hr * 0.62f, hp.y + hr * 0.24f, paint)
            }
            if (c.accessory == AccessoryStyle.BINDHI || c.bindiEnabled) {
                paint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(hp.x, hp.y - hr * 0.28f, hr * 0.08f, paint)
            }
            if (c.traditionalDetail != com.example.data.model.TraditionalDetail.NONE) {
                canvas.save()
                canvas.translate(hp.x, 0f)
                SceneRenderer2D.drawTraditionalDetail2D(
                    canvas = canvas,
                    headCy = hp.y,
                    headR = hr,
                    torsoW = hr * 1.4f,
                    detail = c.traditionalDetail,
                    bindiEnabled = false,
                    accentColor = secondary,
                    paint = paint
                )
                canvas.restore()
            }
            if (c.accessory == AccessoryStyle.GLASSES) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = hr * 0.08f
                paint.color = Color.parseColor("#E2E8F0")
                canvas.drawCircle(hp.x - hr * 0.30f, hp.y - hr * 0.04f, hr * 0.22f, paint)
                canvas.drawCircle(hp.x + hr * 0.30f, hp.y - hr * 0.04f, hr * 0.22f, paint)
                canvas.drawLine(hp.x - hr * 0.08f, hp.y - hr * 0.04f, hp.x + hr * 0.08f, hp.y - hr * 0.04f, paint)
                paint.style = Paint.Style.FILL
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = hr * 0.09f
            paint.color = Color.parseColor("#0F172A")
            val mouthOpen = when {
                voiceAmplitude >= 0f -> voiceAmplitude.coerceIn(0f, 1f) * hr * 0.32f
                c.action == CharacterAction.TALK -> (abs(sin(timeSec * 13.5f)) * 0.65f + abs(sin(timeSec * 22.5f)) * 0.35f) * hr * 0.27f
                else -> 0f
            }
            if (mouthOpen > hr * 0.07f) {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#7F1D1D")
                canvas.drawOval(hp.x - hr * 0.20f, hp.y + hr * 0.19f, hp.x + hr * 0.20f, hp.y + hr * 0.19f + mouthOpen, paint)
                if (mouthOpen > hr * 0.14f) {
                    paint.color = Color.parseColor("#FCA5A5")
                    canvas.drawOval(hp.x - hr * 0.11f, hp.y + hr * 0.19f + mouthOpen * 0.55f, hp.x + hr * 0.11f, hp.y + hr * 0.19f + mouthOpen * 0.94f, paint)
                }
            } else {
                when (c.emotion) {
                    EmotionType.JOY, EmotionType.EXCITED -> canvas.drawArc(
                        hp.x - hr * 0.24f, hp.y + hr * 0.10f, hp.x + hr * 0.24f, hp.y + hr * 0.44f,
                        15f, 150f, false, paint
                    )
                    EmotionType.SAD, EmotionType.ANGRY -> canvas.drawArc(
                        hp.x - hr * 0.24f, hp.y + hr * 0.26f, hp.x + hr * 0.24f, hp.y + hr * 0.56f,
                        195f, 150f, false, paint
                    )
                    else -> canvas.drawLine(hp.x - hr * 0.18f, hp.y + hr * 0.28f, hp.x + hr * 0.18f, hp.y + hr * 0.28f, paint)
                }
            }
            paint.style = Paint.Style.FILL
            if (!showBoneOverlay) {
                canvas.save()
                canvas.translate(hp.x, hp.y + hr * 1.45f)
                SceneRenderer2D.drawEmotionFxBubble(
                    canvas = canvas,
                    baseSize = (hr * 2.2f).coerceAtLeast(28f),
                    emotion = c.emotion,
                    isSpeaking = c.action == CharacterAction.TALK || voiceAmplitude > 0.12f,
                    timeSec = timeSec,
                    index = idx,
                    paint = paint
                )
                canvas.restore()
            }
        }

        // Optional 3D interactive bone skeleton overlay
        if (showBoneOverlay) {
            fun bone(a: Vec3, b: Vec3, joint: RigJoint) {
                val pa = project(a) ?: return
                val pb = project(b) ?: return
                CostumeTextureHelper.drawBoneSegment(canvas, pa.x, pa.y, pb.x, pb.y, activeJoint == joint, paint)
            }
            val pelvis = Vec3(worldX, 0.72f * s + bob, worldZ)
            val neck = Vec3(torsoCenterX, 1.62f * s + bob, worldZ)
            val headPt = Vec3(headX, headY, headZ)
            bone(pelvis, neck, RigJoint.TORSO)
            bone(neck, headPt, RigJoint.HEAD)
            bone(lShPos, lHdPos, RigJoint.LEFT_ARM)
            bone(rShPos, rHdPos, RigJoint.RIGHT_ARM)
            bone(lHipPos, lFootPos, RigJoint.LEFT_LEG)
            bone(rHipPos, rFootPos, RigJoint.RIGHT_LEG)
        }
    }

    private fun drawBox3D(
        canvas: Canvas,
        center: Vec3,
        w: Float,
        h: Float,
        d: Float,
        baseColor: Int,
        paint: Paint,
        project: (Vec3) -> ProjPoint?,
        frontShader: BitmapShader? = null
    ) {
        val hw = w / 2f; val hh = h / 2f; val hd = d / 2f
        val corners = arrayOf(
            Vec3(center.x - hw, center.y - hh, center.z - hd), // 0 front bottom left
            Vec3(center.x + hw, center.y - hh, center.z - hd), // 1 front bottom right
            Vec3(center.x + hw, center.y + hh, center.z - hd), // 2 front top right
            Vec3(center.x - hw, center.y + hh, center.z - hd), // 3 front top left
            Vec3(center.x - hw, center.y - hh, center.z + hd), // 4 back bottom left
            Vec3(center.x + hw, center.y - hh, center.z + hd), // 5 back bottom right
            Vec3(center.x + hw, center.y + hh, center.z + hd), // 6 back top right
            Vec3(center.x - hw, center.y + hh, center.z + hd)  // 7 back top left
        )
        val p = corners.map { project(it) ?: return }

        fun drawFace(indices: IntArray, shade: Float, useShader: Boolean = false) {
            val path = Path().apply {
                moveTo(p[indices[0]].x, p[indices[0]].y)
                for (i in 1 until indices.size) lineTo(p[indices[i]].x, p[indices[i]].y)
                close()
            }
            paint.style = Paint.Style.FILL
            if (useShader && frontShader != null) {
                paint.shader = frontShader
            } else {
                paint.shader = null
                paint.color = shadeColor(baseColor, shade)
            }
            canvas.drawPath(path, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            paint.color = Color.argb(60, 255, 255, 255)
            canvas.drawPath(path, paint)
            paint.style = Paint.Style.FILL
        }

        // Painter order: back sides, then top, then front
        drawFace(intArrayOf(0, 4, 7, 3), 0.72f) // left
        drawFace(intArrayOf(1, 5, 6, 2), 0.80f) // right
        drawFace(intArrayOf(3, 2, 6, 7), 1.18f) // top
        drawFace(intArrayOf(0, 1, 2, 3), 1.00f, useShader = true) // front
    }
}
