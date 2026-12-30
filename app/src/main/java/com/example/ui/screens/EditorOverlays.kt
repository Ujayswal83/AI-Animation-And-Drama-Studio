package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterShape
import com.example.data.model.ClothingStyle
import com.example.data.model.DramaSeries
import com.example.data.model.EmotionType
import com.example.data.model.HairStyle
import com.example.data.model.SceneCharacter
import com.example.data.model.SceneSpec
import com.example.data.model.StudioProject
import com.example.data.model.VisualMode
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioViolet
import java.util.UUID

/**
 * Draws Reels/Shorts safe-zone framing lines and/or rule-of-thirds composition grid.
 */
fun drawFramingGuides(
    canvas: AndroidCanvas,
    width: Float,
    height: Float,
    showReelsSafeZone: Boolean,
    showRuleOfThirds: Boolean
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (showRuleOfThirds) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.6f
        paint.color = android.graphics.Color.argb(110, 34, 211, 238)
        canvas.drawLine(width / 3f, 0f, width / 3f, height, paint)
        canvas.drawLine(width * 2f / 3f, 0f, width * 2f / 3f, height, paint)
        canvas.drawLine(0f, height / 3f, width, height / 3f, paint)
        canvas.drawLine(0f, height * 2f / 3f, width, height * 2f / 3f, paint)
    }
    if (showReelsSafeZone) {
        val topSafe = height * 0.12f
        val bottomSafe = height * 0.78f
        val rightSafe = width * 0.84f
        // Lightly shade UI-occluded zones (top header, bottom caption, right action rail)
        paint.style = Paint.Style.FILL
        paint.color = android.graphics.Color.argb(46, 245, 158, 11)
        canvas.drawRect(0f, 0f, width, topSafe, paint)
        canvas.drawRect(0f, bottomSafe, width, height, paint)
        canvas.drawRect(rightSafe, topSafe, width, bottomSafe, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f
        paint.pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
        paint.color = android.graphics.Color.argb(215, 245, 158, 11)
        canvas.drawRect(8f, topSafe, rightSafe, bottomSafe, paint)
        paint.pathEffect = null

        paint.style = Paint.Style.FILL
        paint.textSize = (width * 0.028f).coerceIn(14f, 22f)
        paint.color = android.graphics.Color.argb(235, 253, 224, 71)
        canvas.drawText("Reels/Shorts নিরাপদ ফ্রেম", 16f, topSafe + 24f, paint)
    }
}

/**
 * Full-screen immersive cinema preview modal with play/pause, scrubber, scene jump chips,
 * real cross-scene transitions, Reels safe-zone guide, and rule-of-thirds overlay.
 */
@Composable
fun FullscreenCinemaPreviewDialog(
    project: StudioProject,
    currentScene: SceneSpec?,
    previewScene: SceneSpec?,
    prevScene: SceneSpec?,
    shownIdx: Int,
    sceneProgress: Float,
    elapsedInScene: Float,
    globalTimeSec: Float,
    totalDuration: Float,
    isPlaying: Boolean,
    sceneImageBitmap: Bitmap?,
    prevSceneImageBitmap: Bitmap?,
    liveVoiceAmp: Float,
    density: Float,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onJumpScene: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var showSafeZone by remember { mutableStateOf(true) }
    var showGrid by remember { mutableStateOf(false) }
    val crossDurationSec = 0.45f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF04050A))
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Cinema Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "দৃশ্য ${shownIdx + 1}/${project.scenes.size} • ${project.visualMode.labelBn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioCyan
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { showGrid = !showGrid }) {
                            Icon(
                                Icons.Rounded.GridOn,
                                contentDescription = "গ্রিড",
                                tint = if (showGrid) StudioCyan else Color.White.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(onClick = { showSafeZone = !showSafeZone }) {
                            Icon(
                                Icons.Rounded.CropFree,
                                contentDescription = "সেফ জোন",
                                tint = if (showSafeZone) StudioAmber else Color.White.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_fullscreen_preview_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                        }
                    }
                }

                // Expanded Live Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentScene != null) {
                        val safeScene = previewScene ?: currentScene
                        Canvas(
                            modifier = Modifier
                                .aspectRatio(project.aspectRatio.ratio, matchHeightConstraintsFirst = true)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, StudioCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        ) {
                            val wInt = size.width.toInt().coerceAtLeast(16)
                            val hInt = size.height.toInt().coerceAtLeast(16)
                            drawIntoCanvas { c ->
                                val nc: AndroidCanvas = c.nativeCanvas
                                SceneRenderer2D.drawWithCinemaPostProcess(
                                    canvas = nc,
                                    width = size.width,
                                    height = size.height,
                                    filter = project.cinemaFilter,
                                    letterbox = project.cinemaLetterbox
                                ) {
                                    if (isPlaying && prevScene != null && elapsedInScene < crossDurationSec) {
                                        val t = (elapsedInScene / crossDurationSec).coerceIn(0f, 1f)
                                        var prevBmp: Bitmap? = null
                                        var currBmp: Bitmap? = null
                                        try {
                                            prevBmp = Bitmap.createBitmap(wInt, hInt, Bitmap.Config.ARGB_8888)
                                            currBmp = Bitmap.createBitmap(wInt, hInt, Bitmap.Config.ARGB_8888)
                                            val pC = AndroidCanvas(prevBmp)
                                            val cC = AndroidCanvas(currBmp)
                                            if (project.visualMode == VisualMode.MODE_3D) {
                                                SceneRenderer3D.drawScene(pC, size.width, size.height, prevScene, 1f, globalTimeSec, prevSceneImageBitmap, prevScene.showSubtitle, project.subtitleSizeSp, density, -1f)
                                                SceneRenderer3D.drawScene(cC, size.width, size.height, safeScene, sceneProgress, globalTimeSec, sceneImageBitmap, safeScene.showSubtitle, project.subtitleSizeSp, density, liveVoiceAmp)
                                            } else {
                                                SceneRenderer2D.drawScene(pC, size.width, size.height, prevScene, 1f, globalTimeSec, prevSceneImageBitmap, prevScene.showSubtitle, project.subtitleSizeSp, density, -1f)
                                                SceneRenderer2D.drawScene(cC, size.width, size.height, safeScene, sceneProgress, globalTimeSec, sceneImageBitmap, safeScene.showSubtitle, project.subtitleSizeSp, density, liveVoiceAmp)
                                            }
                                            SceneRenderer2D.drawCrossTransition(nc, size.width, size.height, prevBmp, currBmp, safeScene.transition, t)
                                        } catch (_: OutOfMemoryError) {
                                            SceneRenderer2D.drawScene(nc, size.width, size.height, safeScene, sceneProgress, globalTimeSec, sceneImageBitmap, safeScene.showSubtitle, project.subtitleSizeSp, density, liveVoiceAmp)
                                        } finally {
                                            prevBmp?.recycle()
                                            currBmp?.recycle()
                                        }
                                    } else {
                                        if (project.visualMode == VisualMode.MODE_3D) {
                                            SceneRenderer3D.drawScene(nc, size.width, size.height, safeScene, sceneProgress, globalTimeSec, sceneImageBitmap, safeScene.showSubtitle, project.subtitleSizeSp, density, liveVoiceAmp)
                                        } else {
                                            SceneRenderer2D.drawScene(nc, size.width, size.height, safeScene, sceneProgress, globalTimeSec, sceneImageBitmap, safeScene.showSubtitle, project.subtitleSizeSp, density, liveVoiceAmp)
                                        }
                                    }
                                }
                                if (showSafeZone || showGrid) {
                                    drawFramingGuides(nc, size.width, size.height, showSafeZone, showGrid)
                                }
                            }
                        }
                    }
                }

                // Bottom Playback Controls + Scene Jump Strip
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        project.scenes.forEachIndexed { idx, s ->
                            StudioChipOption(
                                label = "দৃশ্য ${s.order}",
                                selected = idx == shownIdx,
                                accentColor = StudioAmber,
                                onClick = { onJumpScene(idx) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onTogglePlay) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "বিরতি" else "চালান",
                                tint = StudioCyan,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = "${"%.1f".format(globalTimeSec)}s / ${"%.1f".format(totalDuration)}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = globalTimeSec.coerceIn(0f, totalDuration),
                            onValueChange = onSeek,
                            valueRange = 0f..totalDuration,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bottom sheet to cast additional characters into the active Editor scene — featuring
 * the full Bangladeshi urban & rural family cast (মা, বাবা, ভাই, বোন, দাদা, দাদি, শিশুপুত্র,
 * কন্যাশিশু), adventure mascots, and any saved Series / Rigging Library entry.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterCastPickerSheet(
    seriesList: List<DramaSeries>,
    existingCount: Int,
    onAddCharacter: (SceneCharacter) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var castCategory by remember { mutableStateOf(com.example.data.model.CastCategory.BD_FAMILY) }
    val savedChars = remember(seriesList) {
        seriesList.flatMap { s ->
            s.characters.map { ch -> s.title to ch }
        }
    }
    val starterFiltered = remember(castCategory) {
        com.example.data.model.StudioStarterCast.all.filter {
            com.example.data.model.StudioStarterCast.matchesCategory(it, castCategory)
        }
    }
    // Spread newly added characters cleanly across the stage
    val nextX = remember(existingCount) {
        when (existingCount % 4) {
            0 -> 0.50f
            1 -> 0.70f
            2 -> 0.30f
            else -> 0.60f
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = StudioCyan)
                Text("দৃশ্যে নতুন চরিত্র যোগ করুন", style = MaterialTheme.typography.titleLarge)
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.example.data.model.CastCategory.entries.forEach { cat ->
                    com.example.ui.components.StudioChipOption(
                        label = cat.labelBn,
                        selected = castCategory == cat,
                        accentColor = StudioAmber,
                        onClick = { castCategory = cat }
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                item {
                    Text(
                        "বাংলাদেশী পরিবার ও স্টার্টার চরিত্র (${starterFiltered.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioAmber
                    )
                }
                items(starterFiltered, key = { it.id }) { entry ->
                    val swatch = runCatching { Color(android.graphics.Color.parseColor(entry.primaryColorHex)) }.getOrDefault(StudioCyan)
                    Surface(
                        onClick = {
                            onAddCharacter(
                                entry.toSceneCharacter(action = CharacterAction.TALK).copy(
                                    id = UUID.randomUUID().toString(),
                                    x = nextX,
                                    y = 0.58f
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, swatch.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${entry.clothingStyle.labelBn} • ${entry.voicePreset.labelBn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StudioPillBadge(text = entry.role, color = swatch)
                        }
                    }
                }

                if (savedChars.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("আপনার সিরিজ ও রিগিং লাইব্রেরি (${savedChars.size})", style = MaterialTheme.typography.titleSmall, color = StudioViolet)
                    }
                    items(savedChars, key = { "${it.first}_${it.second.id}" }) { (seriesTitle, entry: CharacterBibleEntry) ->
                        val swatch = runCatching { Color(android.graphics.Color.parseColor(entry.primaryColorHex)) }.getOrDefault(StudioViolet)
                        Surface(
                            onClick = {
                                val spawned = entry.toSceneCharacter(action = CharacterAction.TALK).copy(
                                    id = UUID.randomUUID().toString(),
                                    x = nextX,
                                    y = 0.58f
                                )
                                onAddCharacter(spawned)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(seriesTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                StudioPillBadge(text = entry.voicePreset.labelBn, color = StudioViolet)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
