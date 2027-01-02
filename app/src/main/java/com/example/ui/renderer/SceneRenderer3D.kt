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
import com.example.data.model.ClothingStyle
import com.example.data.model.EmotionType
import com.example.data.model.HairStyle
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
        voiceAmplitude: Float = -1f
    ) {
        if (width <= 1f || height <= 1f) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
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
        if (hasBackdrop && uploadedBitmap != null) {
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

        val angle = scene.cameraAngle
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
            else -> sin(timeSec * 0.45f) * 0.18f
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
            SceneRenderer2D.drawBackgroundLife(canvas, width, height, scene.backgroundLife, timeSec, paint)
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
                canvas, width, height, scene.prop, timeSec, paint,
                propX = scene.propX, propY = scene.propY, propScale = scene.propScale
            )
        }

        // 3. 3D Cartoon Characters with speaker spotlight & audio-synced lip-sync
        val activeSpeaker = scene.speakerName.trim()
        scene.characters.forEachIndexed { idx, character ->
            val isSpeaker = activeSpeaker.isBlank() ||
                character.name.trim().equals(activeSpeaker, ignoreCase = true) ||
                scene.characters.size == 1
            drawCharacter3D(
                canvas = canvas,
                c = character,
                idx = idx,
                timeSec = timeSec,
                paint = paint,
                project = ::project,
                voiceAmplitude = if (isSpeaker) voiceAmplitude else -1f,
                isActiveSpeaker = isSpeaker && activeSpeaker.isNotBlank() && scene.characters.size >= 2
            )
        }

        // 3.5 Weather particles & cinematic mood vignette
        SceneRenderer2D.drawWeatherAndLighting(
            canvas = canvas,
            w = width,
            h = height,
            weather = scene.weatherEffect,
            emotion = scene.emotion,
            timeSec = timeSec,
            paint = paint
        )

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
            val subtitleText = if (scene.dialogue.isNotBlank()) {
                if (scene.speakerName.isNotBlank()) "${scene.speakerName}: ${scene.dialogue}" else scene.dialogue
            } else {
                scene.narration
            }.trim()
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
            SceneRenderer2D.drawBreakingNewsTicker(canvas, width, height, scene.breakingTickerText, timeSec, paint)
        }
        val clampedP = progress.coerceIn(0f, 1f)
        if (scene.floatingCalloutText.isNotBlank()) {
            SceneRenderer2D.drawFloatingCalloutTitle(canvas, width, height, scene.floatingCalloutText, clampedP, paint)
        }
        if (scene.actionOverlay != com.example.data.model.ActionOverlayEffect.NONE) {
            SceneRenderer2D.drawActionOverlay(canvas, width, height, scene.actionOverlay, timeSec, paint)
        }
        if (scene.thoughtBubbleText.isNotBlank()) {
            SceneRenderer2D.drawThoughtBubble(canvas, width, height, scene.thoughtBubbleText, width * 0.56f, height * 0.34f, clampedP, timeSec, paint)
        }
        if (scene.hookBadgeText.isNotBlank() || scene.hookCountdownEnabled) {
            SceneRenderer2D.drawHookAndCountdown(canvas, width, height, scene.hookBadgeText, scene.hookCountdownEnabled, clampedP, paint)
        }
        if (scene.timeJumpCardText.isNotBlank() && clampedP < 0.44f) {
            SceneRenderer2D.drawTimeJumpCard(canvas, width, height, scene.timeJumpCardText, clampedP / 0.44f, paint)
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
        isActiveSpeaker: Boolean = false
    ) {
        val worldX = (c.x - 0.5f) * 4.4f
        val worldZ = (c.y - 0.65f) * 3.5f
        val phase = timeSec * 4f + idx * 1.5f
        val bob = when (c.action) {
            CharacterAction.JUMP -> abs(sin(phase)) * 0.85f
            CharacterAction.RUN -> abs(sin(phase * 2.4f)) * 0.32f
            CharacterAction.WALK -> abs(sin(phase * 1.4f)) * 0.14f
            CharacterAction.SIT_TALK -> -0.28f + sin(phase * 1.2f) * 0.03f
            CharacterAction.SURPRISED -> abs(sin(phase * 2.0f)) * 0.35f
            CharacterAction.ANGRY_GESTURE -> abs(sin(phase * 3.0f)) * 0.14f
            else -> sin(phase * 0.7f) * 0.06f
        }
        val primary = parseHex(c.colorHex, Color.parseColor("#22D3EE"))
        val secondary = parseHex(c.secondaryColorHex, Color.parseColor("#F59E0B"))
        val skinColor = parseHex(c.skinToneHex, Color.parseColor("#FDE68A"))
        val hairColor = parseHex(c.hairColorHex, Color.parseColor("#1E1B4B"))
        val s = c.scale.coerceIn(0.75f, 1.35f)
        val rig = c.rig
        val costume = c.costume
        val sw = rig.shoulderWidth.coerceIn(0.8f, 1.35f)
        val ll = rig.limbLength.coerceIn(0.8f, 1.3f)
        val hs = rig.headScale.coerceIn(0.8f, 1.3f)
        val deg = (PI / 180.0).toFloat()
        val leanDx = sin(rig.torsoLean * deg) * 0.28f * s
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
            paint.color = Color.argb((42 * airFactor).toInt(), Color.red(primary), Color.green(primary), Color.blue(primary))
            canvas.drawOval(sp.x - rx * 1.25f, sp.y - ry * 1.25f, sp.x + rx * 1.25f, sp.y + ry * 1.25f, paint)
            paint.color = Color.argb((135 * airFactor).toInt(), 0, 0, 0)
            canvas.drawOval(sp.x - rx, sp.y - ry, sp.x + rx, sp.y + ry, paint)
        }

        // Flowing 3D cape behind torso
        if (costume.capeEnabled) {
            val capeColor = parseHex(costume.capeColorHex, Color.parseColor("#A855F7"))
            val sway = sin(phase * 1.1f) * 0.10f * s
            drawBox3D(canvas, Vec3(worldX + leanDx * 0.4f, 0.96f * s + bob, worldZ + 0.34f * s + sway), 1.05f * s * sw, 1.35f * s, 0.08f * s, capeColor, paint, project)
        }

        // Articulated 3D Legs
        val legSwing = if (c.action == CharacterAction.WALK) sin(phase * 1.8f) * 0.16f else 0f
        val legColor = if (c.clothingStyle == ClothingStyle.PANJABI) Color.parseColor("#E2E8F0") else Color.parseColor("#1E293B")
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
        // 3D Cartoon Shoes with light sole trim
        drawBox3D(canvas, Vec3(lFootPos.x, lFootPos.y + 0.04f * s, lFootPos.z - 0.08f * s), 0.26f * s, 0.14f * s, 0.36f * s, secondary, paint, project)
        drawBox3D(canvas, Vec3(rFootPos.x, rFootPos.y + 0.04f * s, rFootPos.z - 0.08f * s), 0.26f * s, 0.14f * s, 0.36f * s, secondary, paint, project)
        drawBox3D(canvas, Vec3(lFootPos.x, lFootPos.y - 0.02f * s, lFootPos.z - 0.08f * s), 0.27f * s, 0.05f * s, 0.37f * s, Color.parseColor("#F8FAFC"), paint, project)
        drawBox3D(canvas, Vec3(rFootPos.x, rFootPos.y - 0.02f * s, rFootPos.z - 0.08f * s), 0.27f * s, 0.05f * s, 0.37f * s, Color.parseColor("#F8FAFC"), paint, project)

        // Clothing body
        val torsoCenterX = worldX + leanDx * 0.6f
        val torsoBaseColor = if (c.clothingStyle == ClothingStyle.SCHOOL) Color.WHITE else primary
        val torsoH = if (c.clothingStyle == ClothingStyle.PANJABI || c.clothingStyle == ClothingStyle.SAREE) 1.15f else 0.95f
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
            ClothingStyle.PANJABI -> {
                drawBox3D(canvas, Vec3(torsoCenterX, 1.28f * s + bob, worldZ - 0.27f * s), 0.22f * s, 0.55f * s, 0.06f * s, secondary, paint, project)
                drawBox3D(canvas, Vec3(torsoCenterX, 0.62f * s + bob, worldZ - 0.27f * s), torsoW * 0.98f, 0.12f * s, 0.06f * s, secondary, paint, project)
            }
            ClothingStyle.SAREE -> {
                drawBox3D(canvas, Vec3(torsoCenterX + 0.12f * s * sw, 1.12f * s + bob, worldZ - 0.27f * s), 0.32f * s, 1.08f * s, 0.07f * s, secondary, paint, project)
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
            ClothingStyle.CASUAL -> {}
        }

        // Scarf neck wrap
        if (c.accessory == AccessoryStyle.SCARF) {
            drawBox3D(canvas, Vec3(torsoCenterX, 1.62f * s + bob, worldZ), 0.72f * s * sw, 0.18f * s, 0.58f * s, secondary, paint, project)
        }

        // Articulated 3D Arms using FK shoulder/elbow angles
        val waveLift = if (c.action == CharacterAction.WAVE) -95f + sin(phase * 2.2f) * 24f else 0f
        val armColor = if (c.clothingStyle == ClothingStyle.SAREE) skinColor else primary
        val armLen = 0.72f * s * ll
        val lShPos = Vec3(torsoCenterX - 0.56f * s * sw, 1.48f * s + bob, worldZ)
        val lElAng = (rig.leftShoulder + rig.leftElbow * 0.5f) * deg
        val lHdPos = Vec3(
            lShPos.x - sin(rig.leftShoulder * deg) * armLen * 0.6f,
            lShPos.y - cos(rig.leftShoulder * deg) * armLen * 0.6f,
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
        if (c.heldProp != com.example.data.model.HeldProp.NONE) {
            project(rHdPos)?.let { rhp ->
                SceneRenderer2D.drawHeldProp2D(canvas, rhp.x, rhp.y, rhp.scale * 0.95f * s, c.heldProp, paint)
            }
        }

        // Head position influenced by torsoLean, headTilt & headNod
        val headX = worldX + leanDx + sin(rig.headTilt * deg) * 0.16f * s
        val headY = (2.05f - abs(rig.headNod) * 0.003f) * s + bob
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
                drawBox3D(canvas, Vec3(headX, headY - 0.15f * s, headZ + 0.26f * s), 0.74f * s * hs, 0.78f * s, 0.26f * s, hairColor, paint, project)
            }
            HairStyle.CURLY, HairStyle.SHORT -> {}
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
            }
            // Soft oval human head with crisp outline
            paint.color = faceOut
            canvas.drawOval(hp.x - hr * 0.98f - 2.4f, hp.y - hr * 1.04f - 2.4f, hp.x + hr * 0.98f + 2.4f, hp.y + hr * 1.02f + 2.4f, paint)
            paint.color = skinColor
            canvas.drawOval(hp.x - hr * 0.98f, hp.y - hr * 1.04f, hp.x + hr * 0.98f, hp.y + hr * 1.02f, paint)
            paint.color = if (c.hairStyle == HairStyle.CAP) secondary else hairColor
            canvas.drawArc(hp.x - hr * 1.02f, hp.y - hr * 1.06f, hp.x + hr * 1.02f, hp.y + hr * 0.16f, 180f, 180f, true, paint)
            paint.color = Color.argb(66, 255, 255, 255)
            canvas.drawOval(hp.x - hr * 0.52f, hp.y - hr * 0.78f, hp.x + hr * 0.08f, hp.y - hr * 0.54f, paint)
            val blink = ((timeSec + idx * 0.92f) % 3.8f) > 3.63f
            paint.color = Color.parseColor("#231815")
            // Expressive emotion eyebrows
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = hr * 0.08f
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
                else -> {}
            }
            if (blink) {
                paint.strokeWidth = hr * 0.10f
                canvas.drawLine(hp.x - hr * 0.44f, hp.y - hr * 0.04f, hp.x - hr * 0.16f, hp.y - hr * 0.04f, paint)
                canvas.drawLine(hp.x + hr * 0.16f, hp.y - hr * 0.04f, hp.x + hr * 0.44f, hp.y - hr * 0.04f, paint)
                paint.style = Paint.Style.FILL
            } else {
                // Human-like cartoon sclera + dark iris + sparkle catchlights
                val sclRx = hr * 0.18f
                val sclRy = if (c.emotion == EmotionType.EXCITED) hr * 0.20f else hr * 0.17f
                val pR = hr * 0.098f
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
                    canvas.drawCircle(ex, hp.y - hr * 0.03f, pR * 1.15f, paint)
                    paint.color = Color.parseColor("#0F172A")
                    canvas.drawCircle(ex, hp.y - hr * 0.03f, pR * 0.7f, paint)
                    paint.color = Color.WHITE
                    canvas.drawCircle(ex - pR * 0.42f, hp.y - hr * 0.08f, pR * 0.34f, paint)
                }
            }
            // Cute sculpted nose
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (hr * 0.055f).coerceAtLeast(1.5f)
            paint.color = Color.argb(115, 120, 53, 15)
            canvas.drawArc(hp.x - hr * 0.08f, hp.y + hr * 0.06f, hp.x + hr * 0.08f, hp.y + hr * 0.20f, 15f, 150f, false, paint)
            paint.style = Paint.Style.FILL
            SceneRenderer2D.drawFacialDetails2D(canvas, hp.x, hp.y + hr * 0.04f, hr * 0.85f, c.facialHair, c.noseRingEnabled, c.ageWrinkles, paint)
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
