package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppLanguage
import com.example.core.ModelConfig
import com.example.core.localizedLabel
import com.example.core.text
import com.example.core.tr
import com.example.data.model.AspectRatioOption
import com.example.data.model.BackgroundTheme
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.EmotionType
import com.example.data.model.SceneSpec
import com.example.data.model.StudioProject
import com.example.data.model.VisualMode
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

private fun loadSafeStageBitmap(context: android.content.Context, pathOrUri: String?): Bitmap? {
    if (pathOrUri.isNullOrBlank()) return null
    return runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val openStream: () -> java.io.InputStream? = {
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(pathOrUri))
            } else {
                java.io.File(pathOrUri).takeIf { it.exists() }?.inputStream()
            }
        }
        openStream()?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sample = 1
        while (maxDim / sample > 1280) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        openStream()?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }.getOrNull()
}

@Composable
fun LiveStudioStagePreview(
    scene: SceneSpec,
    visualMode: VisualMode,
    aspectRatio: AspectRatioOption,
    isPlaying: Boolean,
    isStreaming: Boolean,
    backgroundPathOverride: String? = null,
    allowDragCharacters: Boolean = false,
    streamBadgeText: String?,
    onTogglePlay: () -> Unit,
    onSelectVisualMode: (VisualMode) -> Unit,
    onMoveCharacter: (String, Float, Float) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val lang = LocalAppLanguage.current
    var timeSec by remember { mutableFloatStateOf(0f) }
    var draggingCharId by remember { mutableStateOf<String?>(null) }

    val activeBackdropSource = backgroundPathOverride?.takeIf { it.isNotBlank() } ?: scene.imageUri
    val backdropBitmap = remember(activeBackdropSource) {
        loadSafeStageBitmap(context, activeBackdropSource)
    }

    LaunchedEffect(context) {
        SceneRenderer2D.ensureFontLoaded(context)
    }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastMs = System.currentTimeMillis()
        while (true) {
            delay(33L)
            val now = System.currentTimeMillis()
            val dt = ((now - lastMs) / 1000f).coerceIn(0f, 0.1f)
            lastMs = now
            timeSec += dt
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "studio_live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val stageAspect = when (aspectRatio) {
        AspectRatioOption.PORTRAIT -> 16f / 11f
        AspectRatioOption.SQUARE -> 4f / 3f
        AspectRatioOption.LANDSCAPE -> 16f / 9f
    }

    val borderBrush = if (isStreaming || draggingCharId != null) {
        Brush.linearGradient(
            listOf(
                StudioCyan.copy(alpha = pulseAlpha),
                StudioViolet.copy(alpha = pulseAlpha),
                StudioAmber.copy(alpha = 0.85f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(StudioCyan.copy(alpha = 0.42f), MaterialTheme.colorScheme.outlineVariant)
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (isStreaming || draggingCharId != null) 2.dp else 1.2.dp, borderBrush),
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(stageAspect)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Color(0xFF07090F))
                    .testTag("studio_stage_canvas")
                    .pointerInput(allowDragCharacters, isStreaming, scene.characters) {
                        if (!allowDragCharacters || isStreaming || scene.characters.isEmpty()) return@pointerInput
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                if (size.width <= 0 || size.height <= 0) return@detectDragGestures
                                val nx = startOffset.x / size.width.toFloat()
                                val ny = startOffset.y / size.height.toFloat()
                                val nearest = scene.characters.minByOrNull { ch ->
                                    hypot(ch.x - nx, ch.y - ny)
                                }
                                if (nearest != null && hypot(nearest.x - nx, nearest.y - ny) <= 0.34f) {
                                    draggingCharId = nearest.id
                                }
                            },
                            onDragEnd = { draggingCharId = null },
                            onDragCancel = { draggingCharId = null },
                            onDrag = { change, dragAmount ->
                                val activeId = draggingCharId ?: return@detectDragGestures
                                if (size.width <= 0 || size.height <= 0) return@detectDragGestures
                                val ch = scene.characters.firstOrNull { it.id == activeId } ?: return@detectDragGestures
                                change.consume()
                                val nextX = (ch.x + dragAmount.x / size.width.toFloat()).coerceIn(0.14f, 0.86f)
                                val nextY = (ch.y + dragAmount.y / size.height.toFloat()).coerceIn(0.54f, 0.80f)
                                onMoveCharacter(activeId, nextX, nextY)
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val safeDur = scene.durationSec.toFloat().coerceAtLeast(3f)
                    val progress = ((timeSec % safeDur) / safeDur).coerceIn(0f, 1f)
                    val liveVoiceAmp = if (isPlaying && scene.characters.any { it.action == CharacterAction.TALK }) {
                        0.32f + 0.48f * abs(sin(timeSec * 8f))
                    } else -1f

                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas
                        if (visualMode == VisualMode.MODE_3D) {
                            SceneRenderer3D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = scene,
                                progress = progress,
                                timeSec = timeSec,
                                uploadedBitmap = backdropBitmap,
                                showSubtitle = scene.showSubtitle,
                                subtitleSizeSp = 13f,
                                density = density * 0.72f,
                                voiceAmplitude = liveVoiceAmp
                            )
                        } else {
                            SceneRenderer2D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = scene,
                                progress = progress,
                                timeSec = timeSec,
                                uploadedBitmap = backdropBitmap,
                                showSubtitle = scene.showSubtitle,
                                subtitleSizeSp = 13f,
                                density = density * 0.72f,
                                voiceAmplitude = liveVoiceAmp
                            )
                        }
                    }

                    // Active drag reticle feedback
                    val dragged = draggingCharId?.let { id -> scene.characters.firstOrNull { it.id == id } }
                    if (dragged != null) {
                        val cx = dragged.x * size.width
                        val cy = dragged.y * size.height
                        drawCircle(
                            color = StudioCyan.copy(alpha = 0.2f),
                            radius = size.minDimension * 0.12f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = StudioCyan,
                            radius = size.minDimension * 0.12f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3f)
                        )
                    }
                }

                // Top Cinema HUD gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(Color(0xBB07090F), Color.Transparent)))
                )

                // Top HUD badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xCC0B0D14))
                            .border(
                                1.dp,
                                if (isStreaming) StudioCyan else Color.White.copy(alpha = 0.22f),
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(if (isStreaming || isPlaying) pulseAlpha else 0.7f)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isStreaming -> StudioAmber
                                        isPlaying -> StudioSuccess
                                        else -> StudioCyan
                                    }
                                )
                        )
                        Text(
                            text = streamBadgeText
                                ?: if (visualMode == VisualMode.MODE_3D) lang.text("3D লাইভ স্টেজ", "3D Live Stage")
                                else lang.text("2D লাইভ স্টেজ", "2D Live Stage"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (allowDragCharacters && !isStreaming && scene.characters.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xCC0B0D14))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenWith,
                                    contentDescription = null,
                                    tint = if (draggingCharId != null) StudioAmber else Color(0xFFD1D9EB),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (draggingCharId != null) {
                                        val ch = scene.characters.firstOrNull { it.id == draggingCharId }
                                        "${((ch?.x ?: 0.5f) * 100).toInt()}%, ${((ch?.y ?: 0.68f) * 100).toInt()}%"
                                    } else {
                                        lang.text("ড্র্যাগ", "Drag")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (draggingCharId != null) StudioAmber else Color(0xFFD1D9EB)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xCC0B0D14))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${aspectRatio.localizedLabel(lang).substringBefore(" ")} • ${scene.cameraAngle.shortCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan
                            )
                        }
                    }
                }

                if (isStreaming) {
                    LinearProgressIndicator(
                        color = StudioCyan,
                        trackColor = Color(0x660B0D14),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter)
                    )
                }
            }

            // Stage control strip: Play/Pause + scene label + instant 2D/3D switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("studio_play_toggle")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) tr("প্রিভিউ থামান", "Pause preview") else tr("প্রিভিউ চালান", "Play preview"),
                        tint = StudioCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scene.title.ifBlank { tr("লাইভ অ্যানিমেশন স্টেজ", "Live Animation Stage") },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${scene.backgroundTheme.localizedLabel(lang)} • ${scene.characters.size} ${lang.text("টি চরিত্র", "cast")} • ${scene.emotion.localizedLabel(lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VisualMode.entries.forEach { mode ->
                        val active = visualMode == mode
                        Surface(
                            onClick = { onSelectVisualMode(mode) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) StudioCyan.copy(alpha = 0.22f) else Color.Transparent,
                            border = if (active) BorderStroke(1.dp, StudioCyan.copy(alpha = 0.7f)) else null,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(if (mode == VisualMode.MODE_2D) "studio_mode_2d" else "studio_mode_3d")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (mode == VisualMode.MODE_3D) Icons.Rounded.ViewInAr else Icons.Rounded.ViewQuilt,
                                    contentDescription = mode.localizedLabel(lang),
                                    tint = if (active) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = mode.localizedLabel(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterCastCard(
    character: CharacterBibleEntry,
    selected: Boolean,
    visualMode: VisualMode,
    backgroundTheme: BackgroundTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = runCatching { Color(android.graphics.Color.parseColor(character.primaryColorHex)) }
        .getOrDefault(StudioCyan)
    val previewScene = remember(character, backgroundTheme) {
        SceneSpec(
            order = 1,
            title = character.name,
            narration = "",
            emotion = character.defaultExpression,
            durationSec = 4.0,
            backgroundTheme = backgroundTheme,
            accentColorHex = character.primaryColorHex,
            cameraMove = CameraMove.STATIC,
            cameraAngle = CameraAngle.MEDIUM_SHOT,
            showSubtitle = false,
            characters = listOf(
                character.toSceneCharacter(
                    action = if (selected) CharacterAction.WAVE else CharacterAction.IDLE
                ).copy(x = 0.5f, y = 0.72f, scale = 1.05f)
            )
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .width(106.dp)
            .testTag("character_chip_${character.id}")
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0D16))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas
                        if (visualMode == VisualMode.MODE_3D) {
                            SceneRenderer3D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = previewScene,
                                progress = 0.25f,
                                timeSec = if (selected) 1.2f else 0.3f,
                                showSubtitle = false
                            )
                        } else {
                            SceneRenderer2D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = previewScene,
                                progress = 0.25f,
                                timeSec = if (selected) 1.2f else 0.3f,
                                showSubtitle = false
                            )
                        }
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = tr("নির্বাচিত", "Selected"),
                        tint = accent,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .background(Color(0xCC0B0D14), CircleShape)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = character.role,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LiveGenerationStatusPanel(
    isStreaming: Boolean,
    statusText: String,
    modelId: String,
    streamTitle: String,
    streamSummary: String,
    streamedScenes: List<SceneSpec>,
    targetSceneCount: Int,
    charsReceived: Int,
    autoProduceStage: String = "",
    voicesGeneratedCount: Int = 0,
    selectedPreviewIndex: Int,
    visualMode: VisualMode,
    completedProject: StudioProject?,
    errorText: String?,
    onSelectScenePreview: (Int) -> Unit,
    onPreviewSceneVoice: (SceneSpec) -> Unit = {},
    onCancel: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenStoryboard: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val visible = isStreaming || streamedScenes.isNotEmpty() || completedProject != null || !errorText.isNullOrBlank()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                when {
                    !errorText.isNullOrBlank() -> StudioError.copy(alpha = 0.6f)
                    isStreaming -> StudioCyan.copy(alpha = 0.55f)
                    completedProject != null -> StudioSuccess.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!errorText.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = tr("ত্রুটি", "Error"), tint = StudioError, modifier = Modifier.size(20.dp))
                        Text(text = errorText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismissError) {
                            Icon(Icons.Rounded.Close, contentDescription = tr("বন্ধ করুন", "Dismiss"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (isStreaming) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isStreaming) StudioCyan else StudioSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        isStreaming -> tr("লাইভ AI প্রিভিউ চলছে...", "Live AI generation...")
                                        completedProject != null -> "${tr("সম্পন্ন", "Ready")}: ${completedProject.title}"
                                        else -> streamTitle.ifBlank { tr("লাইভ প্রিভিউ", "Live Preview") }
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = buildString {
                                    if (isStreaming) {
                                        append(statusText.ifBlank { lang.text("Firebase AI থেকে দৃশ্য আসছে...", "Streaming scenes from Firebase AI...") })
                                        if (charsReceived > 0 && autoProduceStage == "storyboard") append(" • $charsReceived")
                                    } else {
                                        if (modelId.isNotBlank()) append("${ModelConfig.displayNameForModel(modelId)}")
                                        if (voicesGeneratedCount > 0) append(" • $voicesGeneratedCount ${lang.text("টি ভয়েস", "voices")}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isStreaming) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isStreaming) {
                            OutlinedButton(
                                onClick = onCancel,
                                border = BorderStroke(1.dp, StudioError.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_live_gen_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = tr("বাতিল", "Cancel"), tint = StudioError, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("বাতিল", "Cancel"), color = StudioError, style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            StudioPillBadge(
                                text = "${streamedScenes.size} ${lang.text("টি দৃশ্য", "scenes")}",
                                color = StudioSuccess
                            )
                        }
                    }

                    // Auto-Produce pipeline stage chips
                    if (autoProduceStage.isNotBlank()) {
                        val stages = listOf(
                            "storyboard" to tr("স্টোরিবোর্ড", "Storyboard"),
                            "direct" to tr("অটো-ডিরেক্ট", "Auto-Direct"),
                            "voice" to tr("AI ভয়েস", "AI Voice"),
                            "done" to tr("প্রস্তুত", "Ready")
                        )
                        val activeRank = stages.indexOfFirst { it.first == autoProduceStage }.coerceAtLeast(0)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            stages.forEachIndexed { idx, (_, label) ->
                                val completed = idx < activeRank || autoProduceStage == "done"
                                val active = idx == activeRank && autoProduceStage != "done"
                                StudioPillBadge(
                                    text = label,
                                    color = when {
                                        completed -> StudioSuccess
                                        active -> StudioCyan
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    if (isStreaming) {
                        val progress = when (autoProduceStage) {
                            "direct" -> 0.72f
                            "voice" -> 0.88f
                            else -> if (streamedScenes.isEmpty()) 0.12f else (streamedScenes.size.toFloat() / targetSceneCount.coerceAtLeast(1)).coerceIn(0.12f, 0.65f)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = StudioCyan,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    val summaryText = completedProject?.summary?.takeIf { it.isNotBlank() } ?: streamSummary
                    if (summaryText.isNotBlank()) {
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (streamedScenes.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            itemsIndexed(streamedScenes, key = { idx, s -> "${s.id}_$idx" }) { idx, scene ->
                                LiveStreamSceneThumbCard(
                                    scene = scene,
                                    visualMode = visualMode,
                                    selected = idx == selectedPreviewIndex,
                                    onClick = { onSelectScenePreview(idx) }
                                )
                            }
                        }
                    }

                    val activePreviewScene = streamedScenes.getOrNull(selectedPreviewIndex)
                    if (completedProject != null && !isStreaming) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenEditor,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF042029)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("open_generated_editor_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("এডিটরে খুলুন", "Open Editor"), maxLines = 1)
                            }
                            if (!activePreviewScene?.voiceAudioPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { activePreviewScene?.let(onPreviewSceneVoice) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("preview_scene_voice_button")
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = tr("ভয়েস শুনুন", "Play voice"), tint = StudioAmber, modifier = Modifier.size(18.dp))
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenStoryboard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .heightIn(min = 48.dp)
                                    .testTag("open_generated_storyboard_button")
                            ) {
                                Icon(Icons.Rounded.ViewQuilt, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("স্টোরিবোর্ড", "Board"), color = StudioViolet, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStreamSceneThumbCard(
    scene: SceneSpec,
    visualMode: VisualMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) StudioCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) StudioCyan else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.width(126.dp)
    ) {
        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF07090F))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas
                        if (visualMode == VisualMode.MODE_3D) {
                            SceneRenderer3D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = scene,
                                progress = 0.35f,
                                timeSec = scene.order * 0.7f,
                                showSubtitle = false
                            )
                        } else {
                            SceneRenderer2D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = scene,
                                progress = 0.35f,
                                timeSec = scene.order * 0.7f,
                                showSubtitle = false
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC0B0D14))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "#${scene.order} • ${scene.cameraAngle.shortCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioCyan
                    )
                }
                if (!scene.voiceAudioPath.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = StudioAmber,
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .background(Color(0xCC0B0D14), CircleShape)
                    )
                }
            }
            Text(
                text = scene.title.ifBlank { "${lang.text("দৃশ্য", "Scene")} ${scene.order}" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${scene.durationSec.toInt()}s • ${scene.emotion.localizedLabel(lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = scene.emotion.color,
                maxLines = 1
            )
        }
    }
}

/**
 * Builds a live preview SceneSpec reflecting the user's current studio choices
 * (selected characters, custom drag-and-drop offsets, background theme, mood/style, and sample line).
 */
fun buildStudioPreviewScene(
    promptText: String,
    selectedCharacters: List<CharacterBibleEntry>,
    customOffsets: Map<String, Pair<Float, Float>> = emptyMap(),
    backgroundTheme: BackgroundTheme,
    style: String,
    cameraAngle: CameraAngle,
    emotion: EmotionType
): SceneSpec {
    val activeCast = selectedCharacters.take(3).mapIndexed { index, entry ->
        val defaultX = when (selectedCharacters.size.coerceAtMost(3)) {
            1 -> 0.50f
            2 -> if (index == 0) 0.34f else 0.66f
            else -> when (index) {
                0 -> 0.26f
                1 -> 0.50f
                else -> 0.74f
            }
        }
        val customPos = customOffsets[entry.id]
        entry.toSceneCharacter(
            action = when (index) {
                0 -> CharacterAction.TALK
                1 -> CharacterAction.WAVE
                else -> CharacterAction.IDLE
            },
            emotionOverride = emotion
        ).copy(
            x = (customPos?.first ?: defaultX).coerceIn(0.14f, 0.86f),
            y = (customPos?.second ?: 0.69f).coerceIn(0.54f, 0.80f)
        )
    }
    val accentHex = when (style) {
        "সাইবারপাঙ্ক" -> "#A855F7"
        "রূপকথা" -> "#FBBF24"
        "নাটকীয়" -> "#F43F5E"
        "শিক্ষা" -> "#10B981"
        else -> "#22D3EE"
    }
    val previewCaption = promptText.trim().take(80).ifBlank {
        if (activeCast.isNotEmpty()) {
            "${activeCast.joinToString(" ও ") { it.name }} প্রস্তুত — গল্প লিখুন ও তৈরি করুন!"
        } else {
            "একটি প্রম্পট লিখুন এবং আপনার চরিত্র বেছে নিন"
        }
    }
    return SceneSpec(
        order = 1,
        title = style,
        narration = previewCaption,
        emotion = emotion,
        durationSec = 6.0,
        backgroundTheme = backgroundTheme,
        accentColorHex = accentHex,
        cameraMove = CameraMove.ZOOM_IN,
        cameraAngle = cameraAngle,
        showSubtitle = true,
        characters = activeCast
    )
}
