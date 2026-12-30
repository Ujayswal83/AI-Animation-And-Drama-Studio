package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.LocalAppLanguage
import com.example.core.localizedLabel
import com.example.core.tr
import com.example.data.model.BackgroundCategory
import com.example.data.model.BackgroundTheme
import com.example.data.model.BgMusicPreset
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CinemaFilter
import com.example.data.model.DramaSeries
import com.example.data.model.EmotionType
import com.example.data.model.PropType
import com.example.data.model.SceneSpec
import com.example.data.model.SfxPreset
import com.example.data.model.StudioProject
import com.example.data.model.SubtitleStyle
import com.example.data.model.TransitionType
import com.example.data.model.VisualMode
import com.example.data.model.VoicePreset
import com.example.data.model.WeatherEffect
import com.example.data.model.applyTimelineAnimations
import com.example.media.AudioController
import com.example.ui.components.BangladeshiSfxPanel
import com.example.ui.components.GramBanglaBackgroundPanel
import com.example.ui.components.MiniMultitrackStrip
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioTopBar
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    project: StudioProject,
    selectedSceneIndex: Int,
    audioController: AudioController,
    isRecording: Boolean,
    recordingElapsedSec: Int,
    isLowResPreview: Boolean,
    onToggleLowRes: () -> Unit,
    onBack: () -> Unit,
    onSelectScene: (Int) -> Unit,
    onUpdateProject: ((StudioProject) -> StudioProject) -> Unit,
    onUpdateScene: (String, (SceneSpec) -> SceneSpec) -> Unit,
    onGenerateVoice: () -> Unit,
    onGenerateAllVoices: () -> Unit = {},
    onApplySubtitleStyleAll: (SubtitleStyle) -> Unit = {},
    onStartRecordVoice: () -> Unit,
    onStopRecordVoice: () -> Unit,
    onAttachVoiceUri: (String, String) -> Unit,
    onSetBgMusic: (BgMusicPreset, String?) -> Unit,
    onOpenMultitrackTimeline: () -> Unit,
    onOpenAiBackgroundSheet: () -> Unit = {},
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onPolishDialogue: () -> Unit = {},
    onAiAutoDirect: () -> Unit = {},
    onSplitScene: (String) -> Unit = {},
    seriesList: List<DramaSeries> = emptyList(),
    onGoToExport: () -> Unit
) {
    BackHandler {
        audioController.stopVoice()
        audioController.stopBackgroundMusic()
        audioController.stopSfx()
        onBack()
    }

    val context = LocalContext.current
    val density = LocalDensity.current.density
    var isPlaying by remember { mutableStateOf(false) }
    var globalTimeSec by remember { mutableFloatStateOf(0f) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=দৃশ্য, 1=ভয়েস, 2=সাবটাইটেল, 3=অডিও
    var lastPlayedSceneId by remember { mutableStateOf<String?>(null) }
    var showFullscreenPreview by remember { mutableStateOf(false) }
    var showSafeZoneOverlay by remember { mutableStateOf(false) }
    var showCastPicker by remember { mutableStateOf(false) }

    val totalDuration = remember(project.scenes) {
        project.scenes.sumOf { it.durationSec }.toFloat().coerceAtLeast(1f)
    }

    val sceneStarts = remember(project.scenes) {
        var acc = 0f
        project.scenes.map { s ->
            val st = acc
            acc += s.durationSec.toFloat()
            st
        }
    }

    // Active scene from playhead or selection
    val playheadSceneIdx = remember(globalTimeSec, project.scenes) {
        var idx = project.scenes.lastIndex.coerceAtLeast(0)
        for (i in project.scenes.indices) {
            val end = sceneStarts[i] + project.scenes[i].durationSec.toFloat()
            if (globalTimeSec < end) {
                idx = i
                break
            }
        }
        idx
    }
    val shownIdx = if (isPlaying) playheadSceneIdx else selectedSceneIndex.coerceIn(0, project.scenes.lastIndex.coerceAtLeast(0))
    val currentScene = project.scenes.getOrNull(shownIdx)
    val prevScene = if (shownIdx > 0) project.scenes.getOrNull(shownIdx - 1) else null
    var selectedCharId by remember(currentScene?.id) {
        mutableStateOf(currentScene?.characters?.firstOrNull()?.id)
    }
    val resolvedTimeline = remember(project.timeline, project.scenes, project.bgMusicPreset) {
        project.resolvedTimeline()
    }
    val previewScene = remember(currentScene, globalTimeSec, resolvedTimeline, isPlaying) {
        currentScene?.let {
            if (isPlaying) applyTimelineAnimations(it, globalTimeSec, resolvedTimeline) else it
        }
    }

    // Preload uploaded photo bitmap for active scene & previous scene (for cross-transitions)
    val sceneImageBitmap: Bitmap? = remember(currentScene?.imageUri) {
        val uriStr = currentScene?.imageUri ?: return@remember null
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriStr))?.use {
                BitmapFactory.decodeStream(it)
            }
        }.getOrNull()
    }
    val prevSceneImageBitmap: Bitmap? = remember(prevScene?.imageUri) {
        val uriStr = prevScene?.imageUri ?: return@remember null
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriStr))?.use {
                BitmapFactory.decodeStream(it)
            }
        }.getOrNull()
    }

    // Cache WAV peaks for audio-synced lip-sync animation
    val voicePeaks: List<Float> = remember(currentScene?.voiceAudioPath) {
        val path = currentScene?.voiceAudioPath
        if (!path.isNullOrBlank()) audioController.extractWaveformPeaks(path, 60) else emptyList()
    }

    // Playback loop
    LaunchedEffect(isPlaying, totalDuration, project.bgMusicPreset, project.bgMusicCustomUri) {
        if (isPlaying) {
            audioController.playBackgroundMusic(project.bgMusicPreset, project.bgMusicCustomUri, project.bgMusicVolume)
            var lastTick = System.currentTimeMillis()
            val frameDelay = if (isLowResPreview) 66L else 33L
            while (isPlaying) {
                delay(frameDelay)
                val now = System.currentTimeMillis()
                val dt = (now - lastTick) / 1000f
                lastTick = now
                globalTimeSec += dt
                if (globalTimeSec >= totalDuration) {
                    globalTimeSec = 0f
                    isPlaying = false
                }
            }
        } else {
            audioController.stopVoice()
            audioController.stopBackgroundMusic()
            audioController.stopSfx()
            lastPlayedSceneId = null
        }
    }

    // Trigger scene voiceover, auto-ducked BGM, and SFX automatically during playback
    LaunchedEffect(isPlaying, currentScene?.id) {
        if (isPlaying && currentScene != null && currentScene.id != lastPlayedSceneId) {
            lastPlayedSceneId = currentScene.id
            val voice = currentScene.voiceAudioPath
            val hasDialogueVoice = !voice.isNullOrBlank()
            if (hasDialogueVoice) {
                audioController.playVoice(voice!!, project.voiceVolume)
                // Smooth live BGM auto-ducking while dialogue voiceover plays
                audioController.updateBgmVolume((project.bgMusicVolume * 0.28f).coerceIn(0f, 1f))
            } else {
                audioController.updateBgmVolume(project.bgMusicVolume)
            }
            if (currentScene.sfxPreset != SfxPreset.NONE) {
                // Auto-duck looping ambient sound during dialogue identically to MP4 export
                val liveSfxVol = if (hasDialogueVoice && currentScene.sfxPreset.isLoopingAmbience) {
                    (currentScene.sfxVolume * 0.28f).coerceIn(0f, 1f)
                } else {
                    currentScene.sfxVolume
                }
                audioController.playSfx(currentScene.sfxPreset, liveSfxVol)
            } else {
                audioController.stopSfx()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioController.stopVoice()
            audioController.stopBackgroundMusic()
            audioController.stopSfx()
        }
    }

    // Photo Picker (Play-policy compliant zero-permission picker)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && currentScene != null) {
            onUpdateScene(currentScene.id) { it.copy(imageUri = uri.toString()) }
        }
    }

    val voiceFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onAttachVoiceUri(uri.toString(), "আপলোড ভয়েস")
    }

    val musicFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onSetBgMusic(BgMusicPreset.CUSTOM, uri.toString())
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecordVoice()
    }

    val editorLang = LocalAppLanguage.current
    Column(modifier = Modifier.fillMaxSize()) {
        StudioTopBar(
            title = tr("ভিডিও এডিটর", "Video Editor"),
            subtitle = "${project.visualMode.localizedLabel(editorLang)} • ${project.aspectRatio.localizedLabel(editorLang)} • ${tr("${project.scenes.size}টি দৃশ্য", "${project.scenes.size} Scenes")}",
            onBack = {
                isPlaying = false
                onBack()
            },
            actions = {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.testTag("editor_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = tr("আগের অবস্থায় ফিরুন", "Undo"),
                        tint = if (canUndo) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier.testTag("editor_redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = tr("পুনরায় করুন", "Redo"),
                        tint = if (canRedo) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = {
                        onUpdateProject {
                            it.copy(
                                visualMode = if (it.visualMode == VisualMode.MODE_2D) VisualMode.MODE_3D else VisualMode.MODE_2D
                            )
                        }
                    },
                    modifier = Modifier.testTag("toggle_2d_3d_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = tr("2D / 3D বদলান", "Toggle 2D / 3D"),
                        tint = if (project.visualMode == VisualMode.MODE_3D) StudioAmber else StudioCyan
                    )
                }
                Button(
                    onClick = {
                        isPlaying = false
                        onGoToExport()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .padding(end = 6.dp)
                        .testTag("go_export_button")
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr("এক্সপোর্ট", "Export"))
                }
            }
        )

        // 1. TOP: Live Canvas Preview Player
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
                .background(Color(0xFF06070B))
                .padding(vertical = 8.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (currentScene != null) {
                val elapsedInScene = (globalTimeSec - sceneStarts.getOrElse(shownIdx) { 0f }).coerceAtLeast(0f)
                val sceneProgress = if (isPlaying) {
                    (elapsedInScene / currentScene.durationSec.toFloat().coerceAtLeast(0.5f))
                        .coerceIn(0f, 1f)
                } else 0.4f
                val liveVoiceAmp = if (isPlaying && voicePeaks.isNotEmpty()) {
                    val idx = (sceneProgress * voicePeaks.lastIndex).toInt().coerceIn(0, voicePeaks.lastIndex)
                    voicePeaks[idx]
                } else {
                    -1f
                }
                val crossDurationSec = 0.45f

                Canvas(
                    modifier = Modifier
                        .aspectRatio(project.aspectRatio.ratio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .pointerInput(currentScene.id, currentScene.characters.size, isPlaying) {
                            if (isPlaying || currentScene.characters.isEmpty()) return@pointerInput
                            detectTapGestures { offset ->
                                if (size.width <= 0 || size.height <= 0) return@detectTapGestures
                                val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                val nearest = currentScene.characters.minByOrNull { ch ->
                                    val dx = ch.x - nx
                                    val dy = ch.y - ny
                                    dx * dx + dy * dy
                                }
                                if (nearest != null) selectedCharId = nearest.id
                            }
                        }
                        .pointerInput(currentScene.id, selectedCharId, isPlaying) {
                            if (isPlaying || currentScene.characters.isEmpty()) return@pointerInput
                            detectDragGestures(
                                onDragStart = { start ->
                                    if (size.width <= 0 || size.height <= 0) return@detectDragGestures
                                    val nx = (start.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val ny = (start.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    val nearest = currentScene.characters.minByOrNull { ch ->
                                        val dx = ch.x - nx
                                        val dy = ch.y - ny
                                        dx * dx + dy * dy
                                    }
                                    if (nearest != null) selectedCharId = nearest.id
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (size.width <= 0 || size.height <= 0) return@detectDragGestures
                                    val targetId = selectedCharId ?: currentScene.characters.firstOrNull()?.id ?: return@detectDragGestures
                                    val dx = dragAmount.x / size.width.toFloat()
                                    val dy = dragAmount.y / size.height.toFloat()
                                    onUpdateScene(currentScene.id) { sc ->
                                        sc.copy(
                                            characters = sc.characters.map { ch ->
                                                if (ch.id == targetId) {
                                                    ch.copy(
                                                        x = (ch.x + dx).coerceIn(0.12f, 0.88f),
                                                        y = (ch.y + dy).coerceIn(0.35f, 0.86f)
                                                    )
                                                } else ch
                                            }
                                        )
                                    }
                                }
                            )
                        }
                        .testTag("editor_live_canvas")
                ) {
                    val wInt = size.width.toInt().coerceAtLeast(16)
                    val hInt = size.height.toInt().coerceAtLeast(16)
                    drawIntoCanvas { c ->
                        val nc: AndroidCanvas = c.nativeCanvas
                        val safeScene = previewScene ?: currentScene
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
                                        SceneRenderer3D.drawScene(pC, size.width, size.height, prevScene, 1f, globalTimeSec, prevSceneImageBitmap, prevScene.showSubtitle, project.subtitleSizeSp, density * 0.72f, -1f)
                                        SceneRenderer3D.drawScene(cC, size.width, size.height, safeScene, sceneProgress, globalTimeSec, sceneImageBitmap, currentScene.showSubtitle, project.subtitleSizeSp, density * 0.72f, liveVoiceAmp)
                                    } else {
                                        SceneRenderer2D.drawScene(pC, size.width, size.height, prevScene, 1f, globalTimeSec, prevSceneImageBitmap, prevScene.showSubtitle, project.subtitleSizeSp, density * 0.72f, -1f)
                                        SceneRenderer2D.drawScene(cC, size.width, size.height, safeScene, sceneProgress, globalTimeSec, sceneImageBitmap, currentScene.showSubtitle, project.subtitleSizeSp, density * 0.72f, liveVoiceAmp)
                                    }
                                    SceneRenderer2D.drawCrossTransition(nc, size.width, size.height, prevBmp, currBmp, safeScene.transition, t)
                                } catch (_: OutOfMemoryError) {
                                    SceneRenderer2D.drawScene(nc, size.width, size.height, safeScene, sceneProgress, globalTimeSec, sceneImageBitmap, currentScene.showSubtitle, project.subtitleSizeSp, density * 0.72f, liveVoiceAmp)
                                } finally {
                                    prevBmp?.recycle()
                                    currBmp?.recycle()
                                }
                            } else if (project.visualMode == VisualMode.MODE_3D) {
                                SceneRenderer3D.drawScene(
                                    canvas = nc,
                                    width = size.width,
                                    height = size.height,
                                    scene = safeScene,
                                    progress = sceneProgress,
                                    timeSec = globalTimeSec,
                                    uploadedBitmap = sceneImageBitmap,
                                    showSubtitle = currentScene.showSubtitle,
                                    subtitleSizeSp = project.subtitleSizeSp,
                                    density = density * 0.72f,
                                    voiceAmplitude = liveVoiceAmp
                                )
                            } else {
                                SceneRenderer2D.drawScene(
                                    canvas = nc,
                                    width = size.width,
                                    height = size.height,
                                    scene = safeScene,
                                    progress = sceneProgress,
                                    timeSec = globalTimeSec,
                                    uploadedBitmap = sceneImageBitmap,
                                    showSubtitle = currentScene.showSubtitle,
                                    subtitleSizeSp = project.subtitleSizeSp,
                                    density = density * 0.72f,
                                    voiceAmplitude = liveVoiceAmp
                                )
                            }
                        }
                        if (showSafeZoneOverlay) {
                            drawFramingGuides(nc, size.width, size.height, showReelsSafeZone = true, showRuleOfThirds = true)
                        }
                    }
                }

                // Quick overlay controls: Reels safe-zone toggle + Fullscreen preview
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { showSafeZoneOverlay = !showSafeZoneOverlay },
                        modifier = Modifier.testTag("toggle_safe_zone_btn")
                    ) {
                        Icon(
                            Icons.Rounded.CropFree,
                            contentDescription = "সেফ জোন গাইড",
                            tint = if (showSafeZoneOverlay) StudioAmber else Color.White.copy(alpha = 0.78f)
                        )
                    }
                    IconButton(
                        onClick = { showFullscreenPreview = true },
                        modifier = Modifier.testTag("open_fullscreen_preview_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Fullscreen,
                            contentDescription = "ফুলস্ক্রিন প্রিভিউ",
                            tint = StudioCyan
                        )
                    }
                }

                if (showFullscreenPreview) {
                    FullscreenCinemaPreviewDialog(
                        project = project,
                        currentScene = currentScene,
                        previewScene = previewScene,
                        prevScene = prevScene,
                        shownIdx = shownIdx,
                        sceneProgress = sceneProgress,
                        elapsedInScene = elapsedInScene,
                        globalTimeSec = globalTimeSec,
                        totalDuration = totalDuration,
                        isPlaying = isPlaying,
                        sceneImageBitmap = sceneImageBitmap,
                        prevSceneImageBitmap = prevSceneImageBitmap,
                        liveVoiceAmp = liveVoiceAmp,
                        density = density * 0.92f,
                        onTogglePlay = { isPlaying = !isPlaying },
                        onSeek = { isPlaying = false; globalTimeSec = it },
                        onJumpScene = { idx ->
                            isPlaying = false
                            onSelectScene(idx)
                            globalTimeSec = sceneStarts.getOrElse(idx) { 0f }
                        },
                        onDismiss = { showFullscreenPreview = false }
                    )
                }
            }
        }

        // Transport controls bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier.testTag("preview_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "বিরতি" else "চালান",
                        tint = StudioCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "${"%.1f".format(globalTimeSec)}s / ${"%.1f".format(totalDuration)}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = globalTimeSec.coerceIn(0f, totalDuration),
                    onValueChange = {
                        isPlaying = false
                        globalTimeSec = it
                    },
                    valueRange = 0f..totalDuration,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onToggleLowRes,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isLowResPreview) "দ্রুত" else "HD", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 2. MIDDLE: Interactive Multi-Track Timeline
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    project.scenes.forEachIndexed { idx, s ->
                        val isSelected = idx == shownIdx
                        val blockWidth = (s.durationSec * 22.0).coerceIn(72.0, 160.0).dp
                        Surface(
                            onClick = {
                                isPlaying = false
                                onSelectScene(idx)
                                globalTimeSec = sceneStarts.getOrElse(idx) { 0f }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = s.emotion.color.copy(alpha = if (isSelected) 0.34f else 0.16f),
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) StudioCyan else s.emotion.color.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .width(blockWidth)
                                .heightIn(min = 48.dp)
                                .testTag("timeline_scene_${idx + 1}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text(
                                    text = "দৃশ্য ${s.order} (${"%.0f".format(s.durationSec)}s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (!s.voiceAudioPath.isNullOrBlank()) "ভয়েস ✓" else "ভয়েস নেই",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!s.voiceAudioPath.isNullOrBlank()) StudioSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                MiniMultitrackStrip(
                    scenes = project.scenes,
                    timeline = resolvedTimeline,
                    totalDurationSec = project.totalTimelineDurationSec(),
                    playheadSec = globalTimeSec,
                    onOpenFullEditor = {
                        isPlaying = false
                        onOpenMultitrackTimeline()
                    }
                )
            }
        }

        // 3. BOTTOM: Inspector Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                tr("দৃশ্য", "Scene"),
                tr("ভয়েস", "Voice"),
                tr("সাবটাইটেল", "Captions"),
                tr("অডিও", "Audio")
            ).forEachIndexed { idx, label ->
                StudioChipOption(
                    label = label,
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_tab_$idx")
                )
            }
        }

        // Inspector Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentScene != null) {
                    when (activeTab) {
                        0 -> {
                            // One-tap AI Auto-Director & Scene Split quick bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onAiAutoDirect,
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.25f).heightIn(min = 48.dp).testTag("editor_ai_auto_direct_btn")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("AI অটো-ডিরেক্ট", "AI Auto-Direct"), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onSplitScene(currentScene.id) },
                                    border = BorderStroke(1.dp, StudioAmber),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor_split_scene_btn")
                                ) {
                                    Icon(Icons.Rounded.CallSplit, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("দৃশ্য ভাগ", color = StudioAmber, maxLines = 1)
                                }
                            }

                            // Scene Inspector + fine duration trim steppers
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("দৃশ্য ${currentScene.order} দৈর্ঘ্য", style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val next = (currentScene.durationSec - 0.5).coerceIn(2.0, 15.0)
                                            onUpdateScene(currentScene.id) { it.copy(durationSec = next) }
                                        },
                                        modifier = Modifier.testTag("scene_duration_minus_btn")
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "সময় কমান", tint = StudioCyan)
                                    }
                                    StudioPillBadge(text = "${"%.1f".format(currentScene.durationSec)}s", color = StudioCyan)
                                    IconButton(
                                        onClick = {
                                            val next = (currentScene.durationSec + 0.5).coerceIn(2.0, 15.0)
                                            onUpdateScene(currentScene.id) { it.copy(durationSec = next) }
                                        },
                                        modifier = Modifier.testTag("scene_duration_plus_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "সময় বাড়ান", tint = StudioCyan)
                                    }
                                }
                            }
                            Slider(
                                value = currentScene.durationSec.toFloat().let { if (it.isFinite()) it else 5f }.coerceIn(2f, 15f),
                                onValueChange = { v ->
                                    onUpdateScene(currentScene.id) { it.copy(durationSec = v.toDouble()) }
                                },
                                valueRange = 2f..15f
                            )

                            // Cinema Color Grading Filter & 2.39:1 Letterbox
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.MovieFilter, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                                Text("সিনেমা কালার ফিল্টার (প্রজেক্টজুড়ে)", style = MaterialTheme.typography.titleSmall)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CinemaFilter.entries.forEach { cf ->
                                    StudioChipOption(
                                        label = cf.labelBn,
                                        selected = project.cinemaFilter == cf,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateProject { it.copy(cinemaFilter = cf) } },
                                        modifier = Modifier.testTag("cinema_filter_${cf.id}")
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("সিনেমা লেটারবক্স (২.৩৯:১)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "উপরে ও নিচে ওয়াইডস্ক্রিন মুভি বার",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = project.cinemaLetterbox,
                                        onCheckedChange = { onUpdateProject { p -> p.copy(cinemaLetterbox = it) } },
                                        modifier = Modifier.testTag("cinema_letterbox_switch")
                                    )
                                }
                            }

                            var bgCategory by remember { mutableStateOf(BackgroundCategory.ALL) }
                            GramBanglaBackgroundPanel(
                                selectedTheme = currentScene.backgroundTheme,
                                selectedCategory = bgCategory,
                                onSelectCategory = { bgCategory = it },
                                onSelectTheme = { bg ->
                                    onUpdateScene(currentScene.id) { it.copy(backgroundTheme = bg) }
                                }
                            )

                            Text("ক্যামেরা অ্যাঙ্গেল / শট ফ্রেমিং", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CameraAngle.entries.forEach { ca ->
                                    StudioChipOption(
                                        label = "${ca.shortCode} • ${ca.labelBn}",
                                        selected = currentScene.cameraAngle == ca,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(cameraAngle = ca) } }
                                    )
                                }
                            }

                            Text("ক্যামেরা গতি", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CameraMove.entries.forEach { cm ->
                                    StudioChipOption(
                                        label = cm.labelBn,
                                        selected = currentScene.cameraMove == cm,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(cameraMove = cm) } }
                                    )
                                }
                            }

                            Text("দৃশ্যের প্রপস (উপকরণ)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PropType.entries.forEach { p ->
                                    StudioChipOption(
                                        label = p.labelBn,
                                        selected = currentScene.prop == p,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(prop = p) } }
                                    )
                                }
                            }

                            Text("দৃশ্যের আবেগ / মুড", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                EmotionType.entries.forEach { em ->
                                    StudioChipOption(
                                        label = em.labelBn,
                                        selected = currentScene.emotion == em,
                                        accentColor = em.color,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(emotion = em) } }
                                    )
                                }
                            }

                            // Multi-Character Cast Manager
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("দৃশ্যের চরিত্র ও ডিরেকটিং (${currentScene.characters.size})", style = MaterialTheme.typography.titleSmall)
                                OutlinedButton(
                                    onClick = { showCastPicker = true },
                                    border = BorderStroke(1.dp, StudioCyan),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("editor_add_character_btn")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("চরিত্র যোগ", color = StudioCyan, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                currentScene.characters.forEach { ch ->
                                    val isSel = ch.id == selectedCharId || (selectedCharId == null && ch == currentScene.characters.firstOrNull())
                                    StudioChipOption(
                                        label = if (currentScene.speakerName.equals(ch.name, ignoreCase = true)) "★ ${ch.name}" else ch.name,
                                        selected = isSel,
                                        accentColor = StudioCyan,
                                        onClick = { selectedCharId = ch.id }
                                    )
                                }
                            }
                            val activeChar = currentScene.characters.firstOrNull { it.id == selectedCharId }
                                ?: currentScene.characters.firstOrNull()
                            if (activeChar != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateScene(currentScene.id) { it.copy(speakerName = activeChar.name) }
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (currentScene.speakerName.equals(activeChar.name, ignoreCase = true)) StudioAmber else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            if (currentScene.speakerName.equals(activeChar.name, ignoreCase = true)) "স্পিকার ✓" else "স্পিকার বানান",
                                            color = if (currentScene.speakerName.equals(activeChar.name, ignoreCase = true)) StudioAmber else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                    if (currentScene.characters.size >= 2) {
                                        IconButton(
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    if (sc.characters.size >= 2) {
                                                        val c0 = sc.characters[0]
                                                        val c1 = sc.characters[1]
                                                        sc.copy(
                                                            characters = sc.characters.mapIndexed { idx, ch ->
                                                                when (idx) {
                                                                    0 -> c0.copy(x = c1.x)
                                                                    1 -> c1.copy(x = c0.x)
                                                                    else -> ch
                                                                }
                                                            }
                                                        )
                                                    } else sc
                                                }
                                            },
                                            modifier = Modifier.testTag("swap_characters_btn")
                                        ) {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "স্থান অদলবদল", tint = StudioCyan)
                                        }
                                        IconButton(
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    val remaining = sc.characters.filterNot { it.id == activeChar.id }
                                                    selectedCharId = remaining.firstOrNull()?.id
                                                    sc.copy(characters = remaining)
                                                }
                                            },
                                            modifier = Modifier.testTag("remove_character_btn")
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "চরিত্র সরান", tint = StudioError)
                                        }
                                    }
                                }
                                Text("${activeChar.name}-এর অ্যাকশন ও আবেগ (ক্যানভাসে টেনে সরান)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CharacterAction.entries.forEach { act ->
                                        StudioChipOption(
                                            label = act.labelBn,
                                            selected = activeChar.action == act,
                                            accentColor = StudioViolet,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(
                                                        characters = sc.characters.map { ch ->
                                                            if (ch.id == activeChar.id) ch.copy(action = act) else ch
                                                        }
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EmotionType.entries.forEach { em ->
                                        StudioChipOption(
                                            label = em.labelBn,
                                            selected = activeChar.emotion == em,
                                            accentColor = em.color,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(
                                                        characters = sc.characters.map { ch ->
                                                            if (ch.id == activeChar.id) ch.copy(emotion = em) else ch
                                                        }
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                                Slider(
                                    value = activeChar.scale.coerceIn(0.6f, 1.6f),
                                    onValueChange = { v ->
                                        onUpdateScene(currentScene.id) { sc ->
                                            sc.copy(
                                                characters = sc.characters.map { ch ->
                                                    if (ch.id == activeChar.id) ch.copy(scale = v) else ch
                                                }
                                            )
                                        }
                                    },
                                    valueRange = 0.6f..1.6f
                                )
                            }

                            Text("আবহাওয়া / ইফেক্ট", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                WeatherEffect.entries.forEach { fx ->
                                    StudioChipOption(
                                        label = fx.labelBn,
                                        selected = currentScene.weatherEffect == fx,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(weatherEffect = fx) } }
                                    )
                                }
                            }

                            Text("ট্রানজিশন", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TransitionType.entries.forEach { tr ->
                                    StudioChipOption(
                                        label = tr.labelBn,
                                        selected = currentScene.transition == tr,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(transition = tr) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (project.scenes.size > 1) {
                                Text("সব দৃশ্যে এক সাথে প্রয়োগ করুন", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioChipOption(
                                        label = "মুড → সব (${currentScene.emotion.labelBn})",
                                        selected = false,
                                        accentColor = currentScene.emotion.color,
                                        onClick = {
                                            val mood = currentScene.emotion
                                            onUpdateProject { p ->
                                                p.copy(scenes = p.scenes.map { it.copy(emotion = mood) })
                                            }
                                        },
                                        modifier = Modifier.testTag("batch_apply_mood_all")
                                    )
                                    StudioChipOption(
                                        label = "আবহাওয়া → সব (${currentScene.weatherEffect.labelBn})",
                                        selected = false,
                                        accentColor = StudioViolet,
                                        onClick = {
                                            val fx = currentScene.weatherEffect
                                            onUpdateProject { p ->
                                                p.copy(scenes = p.scenes.map { it.copy(weatherEffect = fx) })
                                            }
                                        },
                                        modifier = Modifier.testTag("batch_apply_weather_all")
                                    )
                                    StudioChipOption(
                                        label = "ক্যামেরা → সব (${currentScene.cameraAngle.shortCode})",
                                        selected = false,
                                        accentColor = StudioAmber,
                                        onClick = {
                                            val cam = currentScene.cameraAngle
                                            onUpdateProject { p ->
                                                p.copy(scenes = p.scenes.map { it.copy(cameraAngle = cam) })
                                            }
                                        },
                                        modifier = Modifier.testTag("batch_apply_camera_all")
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = onOpenAiBackgroundSheet,
                                    border = BorderStroke(1.dp, StudioCyan),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor_open_ai_bg_btn")
                                ) {
                                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI ব্যাকগ্রাউন্ড", color = StudioCyan, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (currentScene.imageUri != null) "বদলান" else "গ্যালারি", maxLines = 1)
                                }
                            }
                            if (currentScene.imageUri != null) {
                                OutlinedButton(
                                    onClick = { onUpdateScene(currentScene.id) { it.copy(imageUri = null) } },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("ব্যাকগ্রাউন্ড ছবি সরিয়ে ফেলুন", color = StudioError)
                                }
                            }
                        }

                        1 -> {
                            // Voiceover / TTS Inspector
                            Text("দৃশ্য ${currentScene.order}-এর ভয়েসওভার", style = MaterialTheme.typography.titleMedium)
                            if (!currentScene.voiceAudioPath.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StudioSuccess.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = StudioSuccess)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "যুক্ত আছে (${currentScene.voiceSource.ifBlank { "ভয়েস" }})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = {
                                            audioController.playVoice(currentScene.voiceAudioPath, project.voiceVolume)
                                        }) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "শুনুন", tint = StudioSuccess)
                                        }
                                    }
                                }
                            }

                            Text("ভয়েস স্টাইল (আবেগ ও পিচ)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VoicePreset.entries.forEach { vp ->
                                    StudioChipOption(
                                        label = vp.labelBn,
                                        selected = currentScene.voicePreset == vp,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(voicePreset = vp) } }
                                    )
                                }
                            }

                            Button(
                                onClick = onGenerateVoice,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_tts_button")
                            ) {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("বাংলা AI/TTS ভয়েস বানান (ক্যাশসহ)")
                            }

                            OutlinedButton(
                                onClick = onGenerateAllVoices,
                                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("batch_tts_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("সব দৃশ্যের ভয়েস বানান", color = StudioViolet)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (isRecording) onStopRecordVoice()
                                        else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) onStartRecordVoice()
                                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecording) StudioError else StudioAmber,
                                        contentColor = Color.Black
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isRecording) "থামান (${recordingElapsedSec}s)" else "রেকর্ড")
                                }
                                OutlinedButton(
                                    onClick = { voiceFilePicker.launch("audio/*") },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ফাইল নিন")
                                }
                            }
                        }

                        2 -> {
                            // Subtitle Inspector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = StudioCyan)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("সাবটাইটেল দেখান", style = MaterialTheme.typography.titleSmall)
                                }
                                Switch(
                                    checked = currentScene.showSubtitle,
                                    onCheckedChange = { on ->
                                        onUpdateScene(currentScene.id) { it.copy(showSubtitle = on) }
                                    }
                                )
                            }
                            OutlinedTextField(
                                value = currentScene.narration,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(narration = txt) } },
                                label = { Text("ন্যারেশন / সাবটাইটেল") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = currentScene.dialogue,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(dialogue = txt) } },
                                label = { Text("সংলাপ (ঐচ্ছিক)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = onPolishDialogue,
                                border = BorderStroke(1.dp, StudioViolet),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("editor_ai_polish_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI দিয়ে সংলাপ, আবেগ ও ক্যামেরা পলিশ করুন", color = StudioViolet, maxLines = 1)
                            }
                            Text("ফন্ট সাইজ: ${project.subtitleSizeSp.toInt()}sp", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = project.subtitleSizeSp.let { if (it.isFinite()) it else 18f }.coerceIn(14f, 26f),
                                onValueChange = { sz -> onUpdateProject { it.copy(subtitleSizeSp = sz) } },
                                valueRange = 14f..26f
                            )
                            Text("অ্যানিমেটেড স্টাইল", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SubtitleStyle.entries.forEach { st ->
                                    StudioChipOption(
                                        label = st.labelBn,
                                        selected = currentScene.subtitleStyle == st,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(subtitleStyle = st) } }
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onApplySubtitleStyleAll(currentScene.subtitleStyle) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_subtitle_style_all_button")
                            ) {
                                Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = StudioAmber)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("সব দৃশ্যে প্রয়োগ", color = StudioAmber)
                            }
                        }

                        3 -> {
                            // Background Music & Mixer
                            Text("ব্যাকগ্রাউন্ড সুর (ফ্রি ও কপিরাইটমুক্ত)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BgMusicPreset.entries.forEach { preset ->
                                    StudioChipOption(
                                        label = preset.labelBn,
                                        selected = project.bgMusicPreset == preset,
                                        accentColor = StudioAmber,
                                        onClick = {
                                            if (preset == BgMusicPreset.CUSTOM) {
                                                musicFilePicker.launch("audio/*")
                                            } else {
                                                onSetBgMusic(preset, null)
                                            }
                                        }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = StudioCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ভয়েস ভলিউম: ${(project.voiceVolume * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                            }
                            Slider(
                                value = project.voiceVolume.let { if (it.isFinite()) it else 1f }.coerceIn(0f, 1f),
                                onValueChange = { v -> onUpdateProject { it.copy(voiceVolume = v) } },
                                valueRange = 0f..1f
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = StudioAmber)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("মিউজিক ভলিউম: ${(project.bgMusicVolume * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                            }
                            Slider(
                                value = project.bgMusicVolume.let { if (it.isFinite()) it else 0.25f }.coerceIn(0f, 1f),
                                onValueChange = { v ->
                                    onUpdateProject { it.copy(bgMusicVolume = v) }
                                    audioController.updateBgmVolume(v)
                                },
                                valueRange = 0f..1f
                            )
                            var previewingSfx by remember { mutableStateOf<SfxPreset?>(null) }
                            BangladeshiSfxPanel(
                                selectedPreset = currentScene.sfxPreset,
                                volume = currentScene.sfxVolume,
                                playingPreset = previewingSfx,
                                onSelectPreset = { sfx ->
                                    onUpdateScene(currentScene.id) { it.copy(sfxPreset = sfx) }
                                },
                                onPreviewPlay = { sfx, vol ->
                                    previewingSfx = sfx
                                    audioController.playSfx(sfx, vol)
                                },
                                onPreviewStop = {
                                    previewingSfx = null
                                    audioController.stopSfx()
                                },
                                onVolumeChange = { v ->
                                    onUpdateScene(currentScene.id) { it.copy(sfxVolume = v) }
                                    audioController.updateSfxVolume(v)
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (showCastPicker && currentScene != null) {
            CharacterCastPickerSheet(
                seriesList = seriesList,
                existingCount = currentScene.characters.size,
                onAddCharacter = { spawned ->
                    onUpdateScene(currentScene.id) { sc ->
                        sc.copy(characters = sc.characters + spawned)
                    }
                    selectedCharId = spawned.id
                },
                onDismiss = { showCastPicker = false }
            )
        }
    }
}
