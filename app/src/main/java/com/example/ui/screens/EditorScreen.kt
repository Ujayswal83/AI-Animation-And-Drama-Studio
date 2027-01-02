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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.data.local.StudioFavoritesStore
import com.example.data.model.ActionOverlayEffect
import com.example.data.model.AgeLookPreset
import com.example.data.model.BackgroundLifeEffect
import com.example.data.model.BodyBuild
import com.example.data.model.CharacterAuraEffect
import com.example.data.model.CharacterEntryStyle
import com.example.data.model.ClothingStyle
import com.example.data.model.EmojiRainEffect
import com.example.data.model.EmotionType
import com.example.data.model.EyeGazeDirection
import com.example.data.model.FaceShape
import com.example.data.model.FacialHairStyle
import com.example.data.model.FestiveDecorEffect
import com.example.data.model.FootwearStyle
import com.example.data.model.FrameOverlay
import com.example.data.model.HairStyle
import com.example.data.model.HeldProp
import com.example.data.model.ImpactEffect
import com.example.data.model.LightRayEffect
import com.example.data.model.MoodPreset
import com.example.data.model.PropType
import com.example.data.model.ReactionSticker
import com.example.data.model.TraditionalDetail
import com.example.data.model.VoiceSpacePreset
import com.example.data.model.SceneSpec
import com.example.data.model.SfxPreset
import com.example.data.model.SpeechBubbleStyle
import com.example.data.model.StudioProject
import com.example.data.model.SubtitlePosition
import com.example.data.model.SubtitleStyle
import com.example.data.model.TimeOfDay
import com.example.data.model.TimedSfxCue
import com.example.data.model.TransitionType
import com.example.data.model.VisualMode
import com.example.data.model.VoiceEffect
import com.example.data.model.VoicePreset
import com.example.data.model.WeatherEffect
import com.example.data.model.applyTimelineAnimations
import com.example.media.AudioController
import com.example.media.AudioWaveformData
import com.example.media.VoiceWaveformExtractor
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
import java.io.File
import java.util.UUID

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
    var favorites by remember { mutableStateOf(StudioFavoritesStore.load(context)) }
    var showQuickScriptDialog by remember { mutableStateOf(false) }
    var scriptSearchQuery by remember { mutableStateOf("") }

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

    // Preload uploaded/saved photo bitmap for active scene & previous scene (for cross-transitions)
    val sceneImageBitmap: Bitmap? = remember(currentScene?.imageUri) {
        val uriStr = currentScene?.imageUri ?: return@remember null
        runCatching {
            if (uriStr.startsWith("/") || uriStr.startsWith("file://")) {
                BitmapFactory.decodeFile(uriStr.removePrefix("file://"))
            } else {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use {
                    BitmapFactory.decodeStream(it)
                }
            }
        }.getOrNull()
    }
    val prevSceneImageBitmap: Bitmap? = remember(prevScene?.imageUri) {
        val uriStr = prevScene?.imageUri ?: return@remember null
        runCatching {
            if (uriStr.startsWith("/") || uriStr.startsWith("file://")) {
                BitmapFactory.decodeFile(uriStr.removePrefix("file://"))
            } else {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use {
                    BitmapFactory.decodeStream(it)
                }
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
                audioController.playVoice(voice, project.voiceVolume)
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

    // Photo Picker (Play-policy compliant zero-permission picker; copies photo locally for permanent reuse)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && currentScene != null) {
            val savedPath = runCatching {
                val dir = File(context.filesDir, "custom_bg").apply { mkdirs() }
                val dest = File(dir, "bg_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                dest.absolutePath.takeIf { dest.exists() && dest.length() > 64L }
            }.getOrNull() ?: uri.toString()
            onUpdateScene(currentScene.id) { it.copy(imageUri = savedPath) }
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
                                    voiceAmplitude = liveVoiceAmp,
                                    sceneIndex = shownIdx,
                                    totalScenes = project.scenes.size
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
                                    voiceAmplitude = liveVoiceAmp,
                                    sceneIndex = shownIdx,
                                    totalScenes = project.scenes.size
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

                            // Reorder Left / Right & 1-Tap Duplicate Scene
                            val curSceneIdx = project.scenes.indexOfFirst { it.id == currentScene.id }.coerceAtLeast(0)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    enabled = curSceneIdx > 0,
                                    onClick = {
                                        val list = project.scenes.toMutableList()
                                        if (curSceneIdx > 0) {
                                            val item = list.removeAt(curSceneIdx)
                                            list.add(curSceneIdx - 1, item)
                                            val reordered = list.mapIndexed { idx, s -> s.copy(order = idx + 1) }
                                            onUpdateProject { it.copy(scenes = reordered) }
                                            onSelectScene(curSceneIdx - 1)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scene_move_left_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "আগে নিন", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("আগে", maxLines = 1)
                                }
                                OutlinedButton(
                                    enabled = curSceneIdx < project.scenes.lastIndex,
                                    onClick = {
                                        val list = project.scenes.toMutableList()
                                        if (curSceneIdx < list.lastIndex) {
                                            val item = list.removeAt(curSceneIdx)
                                            list.add(curSceneIdx + 1, item)
                                            val reordered = list.mapIndexed { idx, s -> s.copy(order = idx + 1) }
                                            onUpdateProject { it.copy(scenes = reordered) }
                                            onSelectScene(curSceneIdx + 1)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scene_move_right_btn")
                                ) {
                                    Text("পরে", maxLines = 1)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "পরে নিন", modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val list = project.scenes.toMutableList()
                                        val clone = currentScene.copy(id = UUID.randomUUID().toString())
                                        list.add(curSceneIdx + 1, clone)
                                        val reordered = list.mapIndexed { idx, s -> s.copy(order = idx + 1) }
                                        onUpdateProject { it.copy(scenes = reordered) }
                                        onSelectScene(curSceneIdx + 1)
                                    },
                                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scene_duplicate_btn")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি", tint = StudioCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("কপি", color = StudioCyan, maxLines = 1)
                                }
                            }

                            // Quick Script View & Search + 1-Tap Apply All Scene Look
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showQuickScriptDialog = true },
                                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor_quick_script_btn")
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("স্ক্রিপ্ট খুঁজুন", color = StudioViolet, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdateProject { p ->
                                            p.copy(
                                                scenes = p.scenes.map { sc ->
                                                    sc.copy(
                                                        timeOfDay = currentScene.timeOfDay,
                                                        frameOverlay = currentScene.frameOverlay,
                                                        bgBlurLevel = currentScene.bgBlurLevel,
                                                        subtitleOutlineEnabled = currentScene.subtitleOutlineEnabled,
                                                        subtitleBgOpacity = currentScene.subtitleBgOpacity,
                                                        subtitlePosition = currentScene.subtitlePosition,
                                                        bgmDuckingLevel = currentScene.bgmDuckingLevel,
                                                        autoMicroMotion = currentScene.autoMicroMotion
                                                    )
                                                }
                                            )
                                        }
                                    },
                                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor_apply_all_look_btn")
                                ) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("সব দৃশ্যে প্রয়োগ", color = StudioSuccess, maxLines = 1)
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

                            // Split-Screen Phone Call Frame Toggle
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, if (currentScene.splitScreenPhoneMode) StudioAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("স্প্লিট-স্ক্রিন ফোন কল ফ্রেম", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "টিভি নাটকের মতো বিভাজক লাইন ও কল ব্যাজ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = currentScene.splitScreenPhoneMode,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(splitScreenPhoneMode = on) } },
                                        modifier = Modifier.testTag("split_screen_phone_switch")
                                    )
                                }
                            }

                            // Frame Overlay (Vignette, Vintage Flashback, Film Grain, Soft Border)
                            Text("ফ্রেম ওভারলে ও ফ্ল্যাশব্যাক লুক", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FrameOverlay.entries.forEach { fo ->
                                    StudioChipOption(
                                        label = fo.localizedLabel(LocalAppLanguage.current),
                                        selected = currentScene.frameOverlay == fo,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(frameOverlay = fo) } },
                                        modifier = Modifier.testTag("frame_overlay_${fo.id}")
                                    )
                                }
                            }

                            // 1-Tap Mood Presets (auto-sets lighting, overlay, filter, camera & blur)
                            Text("১-ট্যাপ মুড প্রিসেট (স্বয়ংক্রিয় আবহ)", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MoodPreset.entries.forEach { mood ->
                                    StudioChipOption(
                                        label = mood.localizedLabel(LocalAppLanguage.current),
                                        selected = false,
                                        accentColor = when (mood) {
                                            MoodPreset.COMEDY -> StudioSuccess
                                            MoodPreset.SAD_DRAMA -> StudioCyan
                                            MoodPreset.HORROR_NIGHT -> StudioViolet
                                            MoodPreset.THRILLER -> StudioAmber
                                        },
                                        onClick = {
                                            when (mood) {
                                                MoodPreset.COMEDY -> {
                                                    onUpdateProject { it.copy(cinemaFilter = CinemaFilter.GOLDEN_HOUR) }
                                                    onUpdateScene(currentScene.id) {
                                                        it.copy(
                                                            timeOfDay = TimeOfDay.NOON,
                                                            frameOverlay = FrameOverlay.NONE,
                                                            cameraMove = CameraMove.ZOOM_IN,
                                                            impactEffect = ImpactEffect.NONE,
                                                            bgBlurLevel = 0.08f
                                                        )
                                                    }
                                                }
                                                MoodPreset.SAD_DRAMA -> {
                                                    onUpdateProject { it.copy(cinemaFilter = CinemaFilter.VINTAGE_SEPIA) }
                                                    onUpdateScene(currentScene.id) {
                                                        it.copy(
                                                            timeOfDay = TimeOfDay.GOLDEN_HOUR,
                                                            frameOverlay = FrameOverlay.VIGNETTE,
                                                            cameraMove = CameraMove.ZOOM_OUT,
                                                            impactEffect = ImpactEffect.NONE,
                                                            bgBlurLevel = 0.35f
                                                        )
                                                    }
                                                }
                                                MoodPreset.HORROR_NIGHT -> {
                                                    onUpdateProject { it.copy(cinemaFilter = CinemaFilter.COOL_MOONLIGHT) }
                                                    onUpdateScene(currentScene.id) {
                                                        it.copy(
                                                            timeOfDay = TimeOfDay.MIDNIGHT,
                                                            frameOverlay = FrameOverlay.FILM_GRAIN,
                                                            cameraMove = CameraMove.ZOOM_IN,
                                                            impactEffect = ImpactEffect.CAMERA_SHAKE,
                                                            bgBlurLevel = 0.25f
                                                        )
                                                    }
                                                }
                                                MoodPreset.THRILLER -> {
                                                    onUpdateProject { it.copy(cinemaFilter = CinemaFilter.NOIR_BW) }
                                                    onUpdateScene(currentScene.id) {
                                                        it.copy(
                                                            timeOfDay = TimeOfDay.EVENING,
                                                            frameOverlay = FrameOverlay.VINTAGE_FLASHBACK,
                                                            cameraMove = CameraMove.PAN_RIGHT,
                                                            impactEffect = ImpactEffect.DRAMATIC_ZOOM,
                                                            bgBlurLevel = 0.20f
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("mood_preset_${mood.id}")
                                    )
                                }
                            }

                            // Background Favorites (★) Bar
                            val curBgStarred = favorites.backgroundIds.contains(currentScene.backgroundTheme.id)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("প্রিয় ব্যাকগ্রাউন্ড (★)", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                                OutlinedButton(
                                    onClick = {
                                        favorites = StudioFavoritesStore.toggleBackground(context, currentScene.backgroundTheme.id)
                                    },
                                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_fav_bg_btn")
                                ) {
                                    Icon(
                                        if (curBgStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "ফেভারিট টগল",
                                        tint = StudioAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (curBgStarred) "স্টার করা" else "স্টার করুন", color = StudioAmber, maxLines = 1)
                                }
                            }
                            val favBgs = favorites.backgroundIds.mapNotNull { id ->
                                BackgroundTheme.entries.firstOrNull { it.id == id }
                            }
                            if (favBgs.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    favBgs.forEach { bg ->
                                        StudioChipOption(
                                            label = "★ ${bg.labelBn}",
                                            selected = currentScene.backgroundTheme == bg,
                                            accentColor = StudioAmber,
                                            onClick = { onUpdateScene(currentScene.id) { it.copy(backgroundTheme = bg) } },
                                            modifier = Modifier.testTag("fav_bg_${bg.id}")
                                        )
                                    }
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

                            // Ken Burns Photo Zoom Presets
                            Text("কেন বার্নস ফটো জুম প্রিসেট", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioChipOption(
                                    label = "ডকুমেন্টারি জুম-ইন",
                                    selected = currentScene.cameraMove == CameraMove.ZOOM_IN,
                                    accentColor = StudioCyan,
                                    onClick = { onUpdateScene(currentScene.id) { it.copy(cameraMove = CameraMove.ZOOM_IN) } },
                                    modifier = Modifier.testTag("ken_burns_zoom_in")
                                )
                                StudioChipOption(
                                    label = "ধীর প্যান",
                                    selected = currentScene.cameraMove == CameraMove.PAN_RIGHT,
                                    accentColor = StudioCyan,
                                    onClick = { onUpdateScene(currentScene.id) { it.copy(cameraMove = CameraMove.PAN_RIGHT) } },
                                    modifier = Modifier.testTag("ken_burns_slow_pan")
                                )
                                StudioChipOption(
                                    label = "ওয়াইড পুল-আউট",
                                    selected = currentScene.cameraMove == CameraMove.ZOOM_OUT,
                                    accentColor = StudioCyan,
                                    onClick = { onUpdateScene(currentScene.id) { it.copy(cameraMove = CameraMove.ZOOM_OUT) } },
                                    modifier = Modifier.testTag("ken_burns_wide_pullout")
                                )
                            }

                            Text("ড্রামাটিক ইমপ্যাক্ট FX", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ImpactEffect.entries.forEach { fx ->
                                    StudioChipOption(
                                        label = fx.localizedLabel(LocalAppLanguage.current),
                                        selected = currentScene.impactEffect == fx,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(impactEffect = fx) } },
                                        modifier = Modifier.testTag("impact_fx_${fx.id}")
                                    )
                                }
                            }

                            Text("দিন-রাতের আলো (Time-of-Day)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TimeOfDay.entries.forEach { tod ->
                                    StudioChipOption(
                                        label = tod.localizedLabel(LocalAppLanguage.current),
                                        selected = currentScene.timeOfDay == tod,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(timeOfDay = tod) } },
                                        modifier = Modifier.testTag("time_of_day_${tod.id}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = currentScene.locationBanner,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(locationBanner = txt.take(34)) } },
                                label = { Text("লোকেশন / পরিচয় ব্যানার (যেমন: ঢাকার সকাল)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("location_banner_input")
                            )

                            // Animated Time-Jump / Chapter Divider Card
                            OutlinedTextField(
                                value = currentScene.timeJumpCardText,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(timeJumpCardText = txt.take(36)) } },
                                label = { Text("টাইম-জাম্প কার্ড (যেমন: ২ ঘণ্টা পর...)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("time_jump_card_input")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("২ ঘণ্টা পর...", "পরদিন সকালে...", "৫ বছর পর...", "অন্যদিকে...").forEach { preset ->
                                    StudioChipOption(
                                        label = preset,
                                        selected = currentScene.timeJumpCardText == preset,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(timeJumpCardText = preset) } }
                                    )
                                }
                                if (currentScene.timeJumpCardText.isNotBlank()) {
                                    StudioChipOption(
                                        label = "মুছুন",
                                        selected = false,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(timeJumpCardText = "") } }
                                    )
                                }
                            }

                            // Scrolling Breaking News Ticker Bar
                            OutlinedTextField(
                                value = currentScene.breakingTickerText,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(breakingTickerText = txt.take(90)) } },
                                label = { Text("চলমান নিউজ টিকার (ব্রেকিং স্ক্রল বার)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("breaking_ticker_input")
                            )

                            // Floating Twist / Callout Pop-up Title
                            OutlinedTextField(
                                value = currentScene.floatingCalloutText,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(floatingCalloutText = txt.take(36)) } },
                                label = { Text("ভাসমান টুইস্ট / কলআউট শিরোনাম (যেমন: টুইস্ট!)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("floating_callout_input")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("আসলে কী হয়েছিল?", "টুইস্ট!", "অবশেষে...", "বড় চমক!").forEach { preset ->
                                    StudioChipOption(
                                        label = preset,
                                        selected = currentScene.floatingCalloutText == preset,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(floatingCalloutText = preset) } }
                                    )
                                }
                                if (currentScene.floatingCalloutText.isNotBlank()) {
                                    StudioChipOption(
                                        label = "মুছুন",
                                        selected = false,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(floatingCalloutText = "") } }
                                    )
                                }
                            }

                            // 1-Tap Smart Reading Duration Sync (All Scenes)
                            OutlinedButton(
                                onClick = {
                                    onUpdateProject { proj ->
                                        proj.copy(scenes = proj.scenes.map { sc ->
                                            val txt = sc.dialogue.ifBlank { sc.narration }.trim()
                                            val raw = if (txt.isEmpty()) 4.5 else (3.0 + txt.length / 13.0)
                                            val rounded = (kotlin.math.round(raw * 2.0) / 2.0).coerceIn(3.0, 12.0)
                                            sc.copy(durationSec = rounded)
                                        })
                                    }
                                },
                                border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auto_sync_durations_btn")
                            ) {
                                Text("১-ট্যাপ অটো দৃশ্য সময় (সংলাপ অনুযায়ী সব দৃশ্য)", color = StudioCyan, maxLines = 1)
                            }

                            // Living Background Animation (Birds, Rickshaw, Boat, Swaying Trees)
                            Text("জীবন্ত ব্যাকগ্রাউন্ড (চলমান পরিবেশ)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BackgroundLifeEffect.entries.forEach { life ->
                                    StudioChipOption(
                                        label = life.localizedLabel(editorLang),
                                        selected = currentScene.backgroundLife == life,
                                        accentColor = StudioSuccess,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(backgroundLife = life) } },
                                        modifier = Modifier.testTag("bg_life_${life.id}")
                                    )
                                }
                            }

                            // Anime Action Overlays (Speed Lines, Screen Flash, Shock Burst)
                            Text("অ্যাকশন ওভারলে ও স্পিড লাইন", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActionOverlayEffect.entries.forEach { ov ->
                                    StudioChipOption(
                                        label = ov.localizedLabel(editorLang),
                                        selected = currentScene.actionOverlay == ov,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(actionOverlay = ov) } },
                                        modifier = Modifier.testTag("action_overlay_${ov.id}")
                                    )
                                }
                            }

                            // Thought Bubble Flashback
                            OutlinedTextField(
                                value = currentScene.thoughtBubbleText,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(thoughtBubbleText = txt.take(54)) } },
                                label = { Text("ভাবনার বুদবুদ / স্মৃতি (Thought Bubble)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("thought_bubble_input")
                            )

                            // Opening Hook Badge & 3-2-1 Countdown
                            OutlinedTextField(
                                value = currentScene.hookBadgeText,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(hookBadgeText = txt.take(36)) } },
                                label = { Text("শুরুর হুক ব্যাজ (যেমন: মাত্র ৩ সেকেন্ডে টুইস্ট!)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("hook_badge_input")
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, StudioAmber.copy(alpha = if (currentScene.hookCountdownEnabled) 0.45f else 0.16f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("৩..২..১.. কাউন্টডাউন (শুরুর হুক)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "দৃশ্যের শুরুতে দর্শকের মনোযোগ টানতে গোল কাউন্টডাউন",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = currentScene.hookCountdownEnabled,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(hookCountdownEnabled = on) } },
                                        modifier = Modifier.testTag("hook_countdown_switch")
                                    )
                                }
                            }

                            // 1-Tap Smart Mood & Pose Sync (based on scene emotion)
                            OutlinedButton(
                                onClick = {
                                    onUpdateScene(currentScene.id) { sc ->
                                        val em = sc.emotion
                                        val autoAction = when (em) {
                                            EmotionType.JOY -> CharacterAction.WAVE
                                            EmotionType.EXCITED -> CharacterAction.JUMP
                                            EmotionType.SAD -> CharacterAction.CRY
                                            EmotionType.ANGRY -> CharacterAction.ANGRY_GESTURE
                                            EmotionType.TENSE, EmotionType.MYSTERY -> CharacterAction.SURPRISED
                                            EmotionType.CALM -> CharacterAction.TALK
                                        }
                                        val autoAngle = when (em) {
                                            EmotionType.SAD, EmotionType.TENSE -> CameraAngle.CLOSE_UP
                                            EmotionType.ANGRY -> CameraAngle.LOW_ANGLE
                                            EmotionType.MYSTERY -> CameraAngle.DUTCH_ANGLE
                                            else -> CameraAngle.MEDIUM_SHOT
                                        }
                                        sc.copy(
                                            cameraAngle = autoAngle,
                                            characters = sc.characters.map { ch ->
                                                ch.copy(emotion = em, action = autoAction)
                                            }
                                        )
                                    }
                                },
                                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.75f)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auto_mood_pose_sync_btn")
                            ) {
                                Text("আবেগ অনুযায়ী অটো ভঙ্গি ও ক্যামেরা (Smart Sync)", color = StudioViolet, maxLines = 1)
                            }

                            // 1-Tap Smart Scene Matcher (reads dialogue + narration + title)
                            var lastSmartMatchLabel by remember(currentScene.id) { mutableStateOf<String?>(null) }
                            OutlinedButton(
                                onClick = {
                                    val txt = "${currentScene.title} ${currentScene.dialogue} ${currentScene.narration}".lowercase()
                                    val match = when {
                                        txt.contains("বৃষ্টি") || txt.contains("বর্ষা") ->
                                            Triple(BackgroundTheme.MONSOON_RAIN, WeatherEffect.RAIN, "বর্ষাকাল + বৃষ্টি")
                                        txt.contains("নদী") || txt.contains("নৌকা") || txt.contains("ঘাট") ->
                                            Triple(BackgroundTheme.RIVER_GHAT, WeatherEffect.NONE, "নদীর ঘাট + নৌকা")
                                        txt.contains("স্কুল") || txt.contains("ছাত্র") ->
                                            Triple(BackgroundTheme.BANGLADESH_SCHOOL, WeatherEffect.NONE, "স্কুল প্রাঙ্গণ")
                                        txt.contains("কলেজ") || txt.contains("ক্যাম্পাস") ->
                                            Triple(BackgroundTheme.COLLEGE_CAMPUS, WeatherEffect.NONE, "কলেজ ক্যাম্পাস")
                                        txt.contains("ঈদ") || txt.contains("চাঁদ") ->
                                            Triple(BackgroundTheme.EID_FESTIVAL, WeatherEffect.CONFETTI, "ঈদ উৎসব + চাঁদ-তারা")
                                        txt.contains("বৈশাখ") || txt.contains("মেলা") ->
                                            Triple(BackgroundTheme.POHELA_BOISHAKH, WeatherEffect.CONFETTI, "পহেলা বৈশাখ + ফানুস")
                                        txt.contains("চা") || txt.contains("দোকান") || txt.contains("টং") ->
                                            Triple(BackgroundTheme.TEA_STALL, WeatherEffect.NONE, "চায়ের দোকান")
                                        txt.contains("ঢাকা") || txt.contains("শহর") || txt.contains("ট্রাফিক") ->
                                            Triple(BackgroundTheme.DHAKA_STREET, WeatherEffect.NONE, "শহরের রাস্তা + রিকশা")
                                        txt.contains("রাত") || txt.contains("অন্ধকার") || txt.contains("ভূত") ->
                                            Triple(BackgroundTheme.NIGHT_CITY, WeatherEffect.FIREFLIES, "রাতের শহর + জোনাকি")
                                        txt.contains("শীত") || txt.contains("কুয়াশা") || txt.contains("কুয়াশা") ->
                                            Triple(BackgroundTheme.WINTER_MORNING, WeatherEffect.MIST, "শীতের সকাল + কুয়াশা")
                                        txt.contains("গ্রাম") || txt.contains("মাঠ") || txt.contains("ধান") ->
                                            Triple(BackgroundTheme.PADDY_FIELD, WeatherEffect.BUTTERFLIES, "ধানের ক্ষেত + প্রজাপতি")
                                        else ->
                                            Triple(BackgroundTheme.GREEN_FIELD, WeatherEffect.NONE, "সবুজ মাঠ + পাখি")
                                    }
                                    val matchedLife = when (match.first) {
                                        BackgroundTheme.RIVER_GHAT -> BackgroundLifeEffect.SAILING_BOAT
                                        BackgroundTheme.DHAKA_STREET, BackgroundTheme.TEA_STALL -> BackgroundLifeEffect.MOVING_RICKSHAW
                                        BackgroundTheme.PADDY_FIELD, BackgroundTheme.GREEN_FIELD -> BackgroundLifeEffect.FLYING_BIRDS
                                        else -> currentScene.backgroundLife
                                    }
                                    val matchedFestive = when (match.first) {
                                        BackgroundTheme.EID_FESTIVAL -> FestiveDecorEffect.EID_MOON_STARS
                                        BackgroundTheme.POHELA_BOISHAKH -> FestiveDecorEffect.BOISHAKH_LANTERNS
                                        else -> FestiveDecorEffect.NONE
                                    }
                                    val matchedTime = when (match.first) {
                                        BackgroundTheme.NIGHT_CITY, BackgroundTheme.EID_FESTIVAL -> TimeOfDay.MIDNIGHT
                                        BackgroundTheme.WINTER_MORNING -> TimeOfDay.DAWN
                                        BackgroundTheme.RIVER_GHAT -> TimeOfDay.GOLDEN_HOUR
                                        BackgroundTheme.TEA_STALL -> TimeOfDay.EVENING
                                        else -> TimeOfDay.AUTO
                                    }
                                    onUpdateScene(currentScene.id) { sc ->
                                        sc.copy(
                                            backgroundTheme = match.first,
                                            weatherEffect = match.second,
                                            backgroundLife = matchedLife,
                                            festiveDecor = matchedFestive,
                                            timeOfDay = matchedTime
                                        )
                                    }
                                    lastSmartMatchLabel = "ম্যাচ হয়েছে: ${match.third}"
                                },
                                border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.8f)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("smart_scene_match_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("সংলাপ থেকে অটো ব্যাকগ্রাউন্ড ম্যাচ", color = StudioCyan, maxLines = 1)
                            }
                            if (lastSmartMatchLabel != null) {
                                Text(
                                    lastSmartMatchLabel.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioSuccess
                                )
                            }

                            // Cinematic Light Rays & Lens Flare
                            Text("সিনেম্যাটিক আলোর রশ্মি (Light Rays)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LightRayEffect.entries.forEach { lr ->
                                    StudioChipOption(
                                        label = lr.localizedLabel(editorLang),
                                        selected = currentScene.lightRayEffect == lr,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(lightRayEffect = lr) } },
                                        modifier = Modifier.testTag("light_ray_${lr.id}")
                                    )
                                }
                            }

                            // Custom Rubber Stamp / Badge Overlay
                            OutlinedTextField(
                                value = currentScene.stampBadgeText,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(stampBadgeText = txt.take(18)) } },
                                label = { Text("স্ট্যাম্প / ব্যাজ ওভারলে (উপরে ডানে)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("stamp_badge_input")
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("সাবধান!", "সুপারহিট!", "আসল সত্য!", "কমেডি!", "🔥 ভাইরাল").forEach { preset ->
                                    StudioChipOption(
                                        label = preset,
                                        selected = currentScene.stampBadgeText == preset,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(stampBadgeText = preset) } }
                                    )
                                }
                                if (currentScene.stampBadgeText.isNotBlank()) {
                                    StudioChipOption(
                                        label = "মুছুন",
                                        selected = false,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(stampBadgeText = "") } }
                                    )
                                }
                            }

                            // Emoji & Petal Rain
                            Text("ইমোজি ও ফুলের পাপড়ি বৃষ্টি", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                EmojiRainEffect.entries.forEach { er ->
                                    StudioChipOption(
                                        label = er.localizedLabel(editorLang),
                                        selected = currentScene.emojiRain == er,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(emojiRain = er) } },
                                        modifier = Modifier.testTag("emoji_rain_${er.id}")
                                    )
                                }
                            }

                            // Speech Bubble Styles
                            Text("স্পিচ বাবল স্টাইল", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SpeechBubbleStyle.entries.forEach { bs ->
                                    StudioChipOption(
                                        label = bs.localizedLabel(editorLang),
                                        selected = currentScene.speechBubbleStyle == bs,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(speechBubbleStyle = bs) } },
                                        modifier = Modifier.testTag("bubble_style_${bs.id}")
                                    )
                                }
                            }

                            // Animated Character Name-Plate
                            OutlinedTextField(
                                value = currentScene.namePlateText,
                                onValueChange = { txt -> onUpdateScene(currentScene.id) { it.copy(namePlateText = txt.take(40)) } },
                                label = { Text("চরিত্র পরিচিতি নেম-প্লেট (যেমন: রহিম • চায়ের দোকানদার)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("name_plate_input")
                            )

                            // Scene Speed Control
                            Text(
                                "দৃশ্যের গতি (Speed): ${"%.2f".format(currentScene.playbackSpeed)}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioCyan
                            )
                            Slider(
                                value = currentScene.playbackSpeed.coerceIn(0.55f, 1.6f),
                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(playbackSpeed = v) } },
                                valueRange = 0.55f..1.6f,
                                modifier = Modifier.testTag("scene_speed_slider")
                            )

                            // Auto Multi-Shot Camera Rhythm & Footstep Dust
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("অটো মাল্টি-শট ক্যামেরা (Wide→Medium→Close)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = currentScene.autoShotRhythm,
                                    onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(autoShotRhythm = on) } },
                                    modifier = Modifier.testTag("auto_shot_rhythm_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("হাঁটা/দৌড়ে পায়ের ধুলা (Footstep Dust)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = currentScene.footstepDustEnabled,
                                    onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(footstepDustEnabled = on) } },
                                    modifier = Modifier.testTag("footstep_dust_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("বক্তার দিকে অটো তাকানো (Auto Look-At)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = currentScene.autoLookAtSpeaker,
                                    onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(autoLookAtSpeaker = on) } },
                                    modifier = Modifier.testTag("auto_look_at_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("শ্রোতার মাথা নাড়া (Listener Nod)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = currentScene.listenerNodEnabled,
                                    onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(listenerNodEnabled = on) } },
                                    modifier = Modifier.testTag("listener_nod_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("বাতাসে চুল/ওড়না দোলা (Breeze Sway)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = currentScene.breezeMotionEnabled,
                                    onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(breezeMotionEnabled = on) } },
                                    modifier = Modifier.testTag("breeze_motion_switch")
                                )
                            }

                            // Scene Warmth & Vignette Sliders
                            Text(
                                "রঙের উষ্ণতা (Warmth): ${(currentScene.colorWarmth * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioAmber
                            )
                            Slider(
                                value = currentScene.colorWarmth.coerceIn(-1f, 1f),
                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(colorWarmth = v) } },
                                valueRange = -1f..1f,
                                modifier = Modifier.testTag("scene_warmth_slider")
                            )
                            Text(
                                "ভিনেট ডার্কনেস (Vignette): ${(currentScene.vignetteStrength * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioViolet
                            )
                            Slider(
                                value = currentScene.vignetteStrength.coerceIn(0f, 1f),
                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(vignetteStrength = v) } },
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("scene_vignette_slider")
                            )

                            // Bangladeshi Festive & Seasonal Decor
                            Text("বাংলাদেশী উৎসব ও মৌসুমি ডেকোরেশন", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FestiveDecorEffect.entries.forEach { fd ->
                                    StudioChipOption(
                                        label = fd.localizedLabel(editorLang),
                                        selected = currentScene.festiveDecor == fd,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(festiveDecor = fd) } },
                                        modifier = Modifier.testTag("festive_decor_${fd.id}")
                                    )
                                }
                            }

                            // Cinema Letterbox, Scene Counter, Rim-Light & Dual VS Frame Toggles
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("সিনেমা লেটারবক্স (২১:৯ কালো বর্ডার)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = currentScene.cinemaLetterbox,
                                            onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(cinemaLetterbox = on) } },
                                            modifier = Modifier.testTag("scene_cinema_letterbox_switch")
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("কোণে দৃশ্য কাউন্টার ব্যাজ (দৃশ্য ১/৫)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = currentScene.showSceneCounter,
                                            onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(showSceneCounter = on) } },
                                            modifier = Modifier.testTag("scene_counter_switch")
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("চরিত্রের রিম-লাইট ও পায়ের প্রতিফলন", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = currentScene.characterRimLight,
                                            onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(characterRimLight = on) } },
                                            modifier = Modifier.testTag("rim_light_switch")
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("মুখোমুখি ডুয়েল ফ্রেম (VS লড়াই লুক)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = currentScene.dualFaceOffMode,
                                            onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(dualFaceOffMode = on) } },
                                            modifier = Modifier.testTag("dual_face_off_switch")
                                        )
                                    }
                                }
                            }

                            // Auto Eye-Blink & Micro-Motion Toggle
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
                                        Text("অটো আই-ব্লিঙ্ক ও স্বাভাবিক নড়াচড়া", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "চোখ পিটপিট করা, শ্বাস ও কথা বলার সময় মাথা নাড়ানো",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = currentScene.autoMicroMotion,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(autoMicroMotion = on) } },
                                        modifier = Modifier.testTag("auto_micro_motion_switch")
                                    )
                                }
                            }

                            Text("ব্যাকগ্রাউন্ড ব্লার (Depth-of-Field): ${(currentScene.bgBlurLevel * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = currentScene.bgBlurLevel.coerceIn(0f, 1f),
                                onValueChange = { b -> onUpdateScene(currentScene.id) { it.copy(bgBlurLevel = b) } },
                                valueRange = 0f..1f
                            )

                            Text("অ্যানিমেটেড রিঅ্যাকশন স্টিকার", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReactionSticker.entries.forEach { st ->
                                    StudioChipOption(
                                        label = if (st.emoji.isNotEmpty()) "${st.emoji} ${st.labelBn}" else st.labelBn,
                                        selected = currentScene.reactionSticker == st,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(reactionSticker = st) } },
                                        modifier = Modifier.testTag("sticker_${st.id}")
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
                            if (currentScene.prop != PropType.NONE) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StudioCyan.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "প্রপসের অবস্থান ও আকার",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StudioCyan
                                        )
                                        Text("বাম ↔ ডান: ${(currentScene.propX * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                        Slider(
                                            value = currentScene.propX.coerceIn(0.08f, 0.92f),
                                            onValueChange = { x -> onUpdateScene(currentScene.id) { it.copy(propX = x) } },
                                            valueRange = 0.08f..0.92f
                                        )
                                        Text("উপরে ↔ নিচে: ${(currentScene.propY * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                        Slider(
                                            value = currentScene.propY.coerceIn(0.20f, 0.88f),
                                            onValueChange = { y -> onUpdateScene(currentScene.id) { it.copy(propY = y) } },
                                            valueRange = 0.20f..0.88f
                                        )
                                        Text("আকার (Scale): ${"%.1f".format(currentScene.propScale)}x", style = MaterialTheme.typography.labelSmall)
                                        Slider(
                                            value = currentScene.propScale.coerceIn(0.5f, 1.8f),
                                            onValueChange = { sc -> onUpdateScene(currentScene.id) { it.copy(propScale = sc) } },
                                            valueRange = 0.5f..1.8f
                                        )
                                    }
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("অটো স্পিকার ক্যামেরা ফোকাস", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = currentScene.autoSpeakerFocus,
                                    onCheckedChange = { on ->
                                        onUpdateScene(currentScene.id) { it.copy(autoSpeakerFocus = on) }
                                    },
                                    modifier = Modifier.testTag("auto_speaker_focus_toggle")
                                )
                            }
                            if (currentScene.characters.size < 3) {
                                OutlinedButton(
                                    onClick = {
                                        val bdCast = com.example.data.model.StudioStarterCast.bangladeshiFamily
                                        val existingNames = currentScene.characters.map { it.name }.toSet()
                                        val extras = bdCast.filter { it.name !in existingNames }.take(3 - currentScene.characters.size)
                                        val merged = currentScene.characters + extras.map {
                                            it.toSceneCharacter(CharacterAction.IDLE, currentScene.emotion)
                                        }
                                        val laidOut = merged.mapIndexed { i, ch ->
                                            val xPos = when (merged.size) {
                                                1 -> 0.5f
                                                2 -> if (i == 0) 0.34f else 0.66f
                                                3 -> listOf(0.24f, 0.50f, 0.76f)[i]
                                                else -> (0.20f + i * (0.60f / (merged.size - 1).coerceAtLeast(1)))
                                            }
                                            ch.copy(x = xPos, y = 0.68f)
                                        }
                                        onUpdateScene(currentScene.id) {
                                            it.copy(
                                                characters = laidOut,
                                                speakerName = it.speakerName.ifBlank { laidOut.firstOrNull()?.name.orEmpty() },
                                                autoSpeakerFocus = true
                                            )
                                        }
                                    },
                                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("quick_family_group_btn")
                                ) {
                                    Text("পারিবারিক দল যোগ (২–৩ জন এক দৃশ্যে)", color = StudioAmber, maxLines = 1)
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
                                Text(
                                    "${activeChar.name}-এর চলাচলের পথ (Motion Path)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioCyan
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    fun setPath(startX: Float? = null, endX: Float?, endY: Float? = null) {
                                        onUpdateScene(currentScene.id) { sc ->
                                            sc.copy(
                                                characters = sc.characters.map { ch ->
                                                    if (ch.id == activeChar.id) {
                                                        ch.copy(
                                                            x = startX ?: ch.x,
                                                            endX = endX,
                                                            endY = endY
                                                        )
                                                    } else ch
                                                }
                                            )
                                        }
                                    }
                                    StudioChipOption(
                                        label = "স্থির",
                                        selected = activeChar.endX == null,
                                        accentColor = StudioCyan,
                                        onClick = { setPath(endX = null, endY = null) },
                                        modifier = Modifier.testTag("motion_path_static")
                                    )
                                    StudioChipOption(
                                        label = "বাম → ডান",
                                        selected = activeChar.endX != null && activeChar.endX > activeChar.x + 0.1f,
                                        accentColor = StudioCyan,
                                        onClick = { setPath(startX = 0.22f, endX = 0.78f, endY = activeChar.y) },
                                        modifier = Modifier.testTag("motion_path_ltr")
                                    )
                                    StudioChipOption(
                                        label = "ডান → বাম",
                                        selected = activeChar.endX != null && activeChar.endX < activeChar.x - 0.1f,
                                        accentColor = StudioCyan,
                                        onClick = { setPath(startX = 0.78f, endX = 0.22f, endY = activeChar.y) },
                                        modifier = Modifier.testTag("motion_path_rtl")
                                    )
                                    StudioChipOption(
                                        label = "দূর → কাছে",
                                        selected = activeChar.endY != null && (activeChar.endY > activeChar.y + 0.04f),
                                        accentColor = StudioAmber,
                                        onClick = { setPath(endX = activeChar.x, endY = (activeChar.y + 0.09f).coerceAtMost(0.82f)) },
                                        modifier = Modifier.testTag("motion_path_approach")
                                    )
                                }
                                // Quick Outfit, Skin Tone & Hair Style Customizer
                                Text(
                                    "${activeChar.name}-এর পোশাক, ত্বক ও চুল",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioViolet
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "#EF4444" to "লাল",
                                        "#22D3EE" to "সায়ান",
                                        "#10B981" to "সবুজ",
                                        "#F59E0B" to "হলুদ",
                                        "#8B5CF6" to "বেগুনি",
                                        "#EC4899" to "গোলাপি"
                                    ).forEach { (hex, label) ->
                                        StudioChipOption(
                                            label = label,
                                            selected = activeChar.colorHex.equals(hex, ignoreCase = true),
                                            accentColor = Color(android.graphics.Color.parseColor(hex)),
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(colorHex = hex) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("outfit_color_${hex.removePrefix("#")}")
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "#FDE68A" to "ফর্সা",
                                        "#E5B887" to "উজ্জ্বল",
                                        "#C68B59" to "শ্যামলা",
                                        "#8D5524" to "গাঢ়"
                                    ).forEach { (hex, label) ->
                                        StudioChipOption(
                                            label = label,
                                            selected = activeChar.skinToneHex.equals(hex, ignoreCase = true),
                                            accentColor = Color(android.graphics.Color.parseColor(hex)),
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(skinToneHex = hex) else ch
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HairStyle.entries.forEach { hs ->
                                        StudioChipOption(
                                            label = hs.labelBn,
                                            selected = activeChar.hairStyle == hs,
                                            accentColor = StudioAmber,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(hairStyle = hs) else ch
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    StudioChipOption(
                                        label = if (activeChar.facingLeft) "মুখ: বাম ↔" else "মুখ: ডান ↔",
                                        selected = activeChar.facingLeft,
                                        accentColor = StudioCyan,
                                        onClick = {
                                            onUpdateScene(currentScene.id) { sc ->
                                                sc.copy(characters = sc.characters.map { ch ->
                                                    if (ch.id == activeChar.id) ch.copy(facingLeft = !ch.facingLeft) else ch
                                                })
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("char_flip_btn")
                                    )
                                    StudioChipOption(
                                        label = "পেছনে নিন",
                                        selected = false,
                                        accentColor = StudioAmber,
                                        onClick = {
                                            onUpdateScene(currentScene.id) { sc ->
                                                val minZ = (sc.characters.minOfOrNull { it.zOrder } ?: 0)
                                                sc.copy(characters = sc.characters.map { ch ->
                                                    if (ch.id == activeChar.id) ch.copy(zOrder = minZ - 1) else ch
                                                })
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StudioChipOption(
                                        label = "সামনে আনুন",
                                        selected = false,
                                        accentColor = StudioSuccess,
                                        onClick = {
                                            onUpdateScene(currentScene.id) { sc ->
                                                val maxZ = (sc.characters.maxOfOrNull { it.zOrder } ?: 0)
                                                sc.copy(characters = sc.characters.map { ch ->
                                                    if (ch.id == activeChar.id) ch.copy(zOrder = maxZ + 1) else ch
                                                })
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // 1-Tap Age Look Presets
                                Text("১-ট্যাপ বয়স লুক প্রিসেট", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AgeLookPreset.entries.forEach { preset ->
                                        StudioChipOption(
                                            label = preset.localizedLabel(editorLang),
                                            selected = false,
                                            accentColor = StudioViolet,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id != activeChar.id) ch else when (preset) {
                                                            AgeLookPreset.CHILD -> ch.copy(
                                                                scale = 0.78f,
                                                                hairColorHex = "#1E1B4B",
                                                                facialHair = FacialHairStyle.NONE,
                                                                ageWrinkles = false,
                                                                rig = ch.rig.copy(headScale = 1.18f, torsoLean = 0f)
                                                            )
                                                            AgeLookPreset.YOUNG -> ch.copy(
                                                                scale = 1.0f,
                                                                hairColorHex = "#1E1B4B",
                                                                facialHair = FacialHairStyle.NONE,
                                                                ageWrinkles = false,
                                                                rig = ch.rig.copy(headScale = 1.0f, torsoLean = 0f)
                                                            )
                                                            AgeLookPreset.MIDDLE_AGED -> ch.copy(
                                                                scale = 1.04f,
                                                                hairColorHex = "#334155",
                                                                facialHair = FacialHairStyle.MUSTACHE,
                                                                ageWrinkles = false,
                                                                rig = ch.rig.copy(headScale = 0.98f, torsoLean = 2f)
                                                            )
                                                            AgeLookPreset.ELDER -> ch.copy(
                                                                scale = 0.94f,
                                                                hairColorHex = "#CBD5E1",
                                                                facialHair = FacialHairStyle.WHITE_BEARD,
                                                                ageWrinkles = true,
                                                                rig = ch.rig.copy(headScale = 1.02f, torsoLean = 8f)
                                                            )
                                                        }
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("age_preset_${preset.id}")
                                        )
                                    }
                                }

                                // Facial Hair (Beard / Mustache)
                                Text("দাড়ি ও গোঁফ", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FacialHairStyle.entries.forEach { fh ->
                                        StudioChipOption(
                                            label = fh.localizedLabel(editorLang),
                                            selected = activeChar.facialHair == fh,
                                            accentColor = StudioAmber,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(facialHair = fh) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("facial_hair_${fh.id}")
                                        )
                                    }
                                }

                                // Nose Ring & Age Wrinkles toggles
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("নাকফুল (Nose Ring)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = activeChar.noseRingEnabled,
                                        onCheckedChange = { on ->
                                            onUpdateScene(currentScene.id) { sc ->
                                                sc.copy(characters = sc.characters.map { ch ->
                                                    if (ch.id == activeChar.id) ch.copy(noseRingEnabled = on) else ch
                                                })
                                            }
                                        },
                                        modifier = Modifier.testTag("nose_ring_switch")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("বয়সের রেখা (Age Lines)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = activeChar.ageWrinkles,
                                        onCheckedChange = { on ->
                                            onUpdateScene(currentScene.id) { sc ->
                                                sc.copy(characters = sc.characters.map { ch ->
                                                    if (ch.id == activeChar.id) ch.copy(ageWrinkles = on) else ch
                                                })
                                            }
                                        },
                                        modifier = Modifier.testTag("age_wrinkles_switch")
                                    )
                                }

                                // Held Character Props
                                Text("হাতে ধরা বস্তু (Held Prop)", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HeldProp.entries.forEach { prop ->
                                        StudioChipOption(
                                            label = prop.localizedLabel(editorLang),
                                            selected = activeChar.heldProp == prop,
                                            accentColor = StudioCyan,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(heldProp = prop) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("held_prop_${prop.id}")
                                        )
                                    }
                                }

                                // Entry / Exit Motion
                                Text("প্রবেশ ও প্রস্থান অ্যানিমেশন", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CharacterEntryStyle.entries.forEach { es ->
                                        StudioChipOption(
                                            label = es.localizedLabel(editorLang),
                                            selected = activeChar.entryStyle == es,
                                            accentColor = StudioSuccess,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(entryStyle = es) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("entry_style_${es.id}")
                                        )
                                    }
                                }

                                // Traditional Bangladeshi Clothing Details & Bindi
                                Text("বাংলাদেশী পোশাক ও সাজসজ্জা", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TraditionalDetail.entries.forEach { td ->
                                        StudioChipOption(
                                            label = td.localizedLabel(editorLang),
                                            selected = activeChar.traditionalDetail == td,
                                            accentColor = StudioAmber,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(traditionalDetail = td) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("traditional_detail_${td.id}")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("কপালে লাল টিপ (Bindi)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = activeChar.bindiEnabled,
                                        onCheckedChange = { on ->
                                            onUpdateScene(currentScene.id) { sc ->
                                                sc.copy(characters = sc.characters.map { ch ->
                                                    if (ch.id == activeChar.id) ch.copy(bindiEnabled = on) else ch
                                                })
                                            }
                                        },
                                        modifier = Modifier.testTag("bindi_switch")
                                    )
                                }

                                // 1-Tap Bangladeshi Character Archetypes
                                Text("১-ট্যাপ বাংলাদেশী চরিত্র প্রিসেট", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "চায়ের দোকানদার মামা",
                                        "রিকশাচালক",
                                        "ডাক্তার আপা",
                                        "পুলিশ ভাই",
                                        "গ্রামের কৃষক",
                                        "স্কুল শিক্ষক",
                                        "ইমাম/হুজুর",
                                        "পাড়ার বড় ভাই"
                                    ).forEach { role ->
                                        StudioChipOption(
                                            label = role,
                                            selected = false,
                                            accentColor = StudioSuccess,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id != activeChar.id) ch else when (role) {
                                                            "চায়ের দোকানদার মামা" -> ch.copy(
                                                                clothingStyle = ClothingStyle.LUNGI_FOTUA,
                                                                hairStyle = HairStyle.SHORT,
                                                                traditionalDetail = TraditionalDetail.GAMCHA_SCARF,
                                                                heldProp = HeldProp.KETTLE,
                                                                facialHair = FacialHairStyle.MUSTACHE,
                                                                footwear = FootwearStyle.SANDALS,
                                                                skinToneHex = "#C68642",
                                                                bodyBuild = BodyBuild.CHUBBY,
                                                                colorHex = "#E2E8F0",
                                                                secondaryColorHex = "#16A34A"
                                                            )
                                                            "রিকশাচালক" -> ch.copy(
                                                                clothingStyle = ClothingStyle.LUNGI_FOTUA,
                                                                hairStyle = HairStyle.SHORT,
                                                                traditionalDetail = TraditionalDetail.GAMCHA_SCARF,
                                                                heldProp = HeldProp.NONE,
                                                                facialHair = FacialHairStyle.FULL_BEARD,
                                                                footwear = FootwearStyle.SANDALS,
                                                                skinToneHex = "#A06438",
                                                                bodyBuild = BodyBuild.SLIM,
                                                                colorHex = "#0EA5E9",
                                                                secondaryColorHex = "#B91C1C"
                                                            )
                                                            "ডাক্তার আপা" -> ch.copy(
                                                                clothingStyle = ClothingStyle.DOCTOR_APRON,
                                                                hairStyle = HairStyle.HIJAB,
                                                                traditionalDetail = TraditionalDetail.NONE,
                                                                heldProp = HeldProp.BOOK,
                                                                facialHair = FacialHairStyle.NONE,
                                                                footwear = FootwearStyle.SANDALS,
                                                                skinToneHex = "#F1C27D",
                                                                bodyBuild = BodyBuild.NORMAL,
                                                                colorHex = "#0D9488",
                                                                secondaryColorHex = "#F8FAFC",
                                                                earringsEnabled = true
                                                            )
                                                            "পুলিশ ভাই" -> ch.copy(
                                                                clothingStyle = ClothingStyle.POLICE_UNIFORM,
                                                                hairStyle = HairStyle.CAP,
                                                                traditionalDetail = TraditionalDetail.NONE,
                                                                heldProp = HeldProp.TORCHLIGHT,
                                                                facialHair = FacialHairStyle.MUSTACHE,
                                                                footwear = FootwearStyle.SCHOOL_SHOES,
                                                                skinToneHex = "#C68642",
                                                                bodyBuild = BodyBuild.CHUBBY,
                                                                thickBrows = true,
                                                                colorHex = "#1D4E89",
                                                                secondaryColorHex = "#0F172A"
                                                            )
                                                            "গ্রামের কৃষক" -> ch.copy(
                                                                clothingStyle = ClothingStyle.LUNGI_FOTUA,
                                                                hairStyle = HairStyle.SHORT,
                                                                traditionalDetail = TraditionalDetail.MATHAL_HAT,
                                                                heldProp = HeldProp.SICKLE,
                                                                facialHair = FacialHairStyle.FULL_BEARD,
                                                                footwear = FootwearStyle.BAREFOOT,
                                                                skinToneHex = "#A06438",
                                                                bodyBuild = BodyBuild.SLIM,
                                                                colorHex = "#FEF3C7",
                                                                secondaryColorHex = "#15803D"
                                                            )
                                                            "স্কুল শিক্ষক" -> ch.copy(
                                                                clothingStyle = ClothingStyle.PANJABI,
                                                                hairStyle = HairStyle.SHORT,
                                                                traditionalDetail = TraditionalDetail.NONE,
                                                                heldProp = HeldProp.BOOK,
                                                                facialHair = FacialHairStyle.MUSTACHE,
                                                                footwear = FootwearStyle.SANDALS,
                                                                skinToneHex = "#E0AC69",
                                                                bodyBuild = BodyBuild.NORMAL,
                                                                colorHex = "#E2E8F0",
                                                                secondaryColorHex = "#334155"
                                                            )
                                                            "ইমাম/হুজুর" -> ch.copy(
                                                                clothingStyle = ClothingStyle.JUBBA_IMAM,
                                                                hairStyle = HairStyle.SHORT,
                                                                traditionalDetail = TraditionalDetail.TOPI_CAP,
                                                                heldProp = HeldProp.BOOK,
                                                                facialHair = FacialHairStyle.WHITE_BEARD,
                                                                footwear = FootwearStyle.NAGRA,
                                                                skinToneHex = "#E0AC69",
                                                                bodyBuild = BodyBuild.NORMAL,
                                                                colorHex = "#F8FAFC",
                                                                secondaryColorHex = "#CBD5E1"
                                                            )
                                                            else -> ch.copy(
                                                                clothingStyle = ClothingStyle.FESTIVE_BOISHAKH,
                                                                hairStyle = HairStyle.SPIKY,
                                                                traditionalDetail = TraditionalDetail.GAMCHA_SCARF,
                                                                heldProp = HeldProp.MOBILE_PHONE,
                                                                facialHair = FacialHairStyle.FULL_BEARD,
                                                                footwear = FootwearStyle.SNEAKERS,
                                                                skinToneHex = "#C68642",
                                                                bodyBuild = BodyBuild.CHUBBY,
                                                                thickBrows = true,
                                                                colorHex = "#FEF2F2",
                                                                secondaryColorHex = "#DC2626"
                                                            )
                                                        }
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }

                                // Desi Skin Tone Palette Chips
                                Text("দেশি গায়ের রঙ", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "উজ্জ্বল ফর্সা" to "#F5CBA7",
                                        "হালকা শ্যামলা" to "#E0AC69",
                                        "শ্যামলা" to "#C68642",
                                        "তামাটে" to "#A06438"
                                    ).forEach { (label, hex) ->
                                        StudioChipOption(
                                            label = label,
                                            selected = activeChar.skinToneHex.equals(hex, ignoreCase = true),
                                            accentColor = StudioAmber,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(skinToneHex = hex) else ch
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }

                                // BD Clothing Style Chips
                                Text("পোশাকের ধরন", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ClothingStyle.entries.forEach { cs ->
                                        StudioChipOption(
                                            label = cs.labelBn,
                                            selected = activeChar.clothingStyle == cs,
                                            accentColor = StudioCyan,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(clothingStyle = cs) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("clothing_style_${cs.name.lowercase()}")
                                        )
                                    }
                                }

                                // Body Build
                                Text("শারীরিক গঠন", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BodyBuild.entries.forEach { bb ->
                                        StudioChipOption(
                                            label = bb.localizedLabel(editorLang),
                                            selected = activeChar.bodyBuild == bb,
                                            accentColor = StudioViolet,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(bodyBuild = bb) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("body_build_${bb.id}")
                                        )
                                    }
                                }

                                // Footwear Style
                                Text("পায়ের জুতা / স্যান্ডেল", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FootwearStyle.entries.forEach { fw ->
                                        StudioChipOption(
                                            label = fw.localizedLabel(editorLang),
                                            selected = activeChar.footwear == fw,
                                            accentColor = StudioAmber,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(footwear = fw) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("footwear_${fw.id}")
                                        )
                                    }
                                }

                                // Eye Gaze Direction
                                Text("চোখের দৃষ্টি", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EyeGazeDirection.entries.forEach { eg ->
                                        StudioChipOption(
                                            label = eg.localizedLabel(editorLang),
                                            selected = activeChar.eyeGaze == eg,
                                            accentColor = StudioCyan,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(eyeGaze = eg) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("eye_gaze_${eg.id}")
                                        )
                                    }
                                }

                                // Character Aura Effect
                                Text("চরিত্রের অরা ইফেক্ট", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CharacterAuraEffect.entries.forEach { ca ->
                                        StudioChipOption(
                                            label = ca.localizedLabel(editorLang),
                                            selected = activeChar.auraEffect == ca,
                                            accentColor = StudioViolet,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(auraEffect = ca) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("char_aura_${ca.id}")
                                        )
                                    }
                                }

                                // BD Character Facial & Jewelry Toggles
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("কানের দুল (Earrings)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = activeChar.earringsEnabled,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(earringsEnabled = on) else ch }) } },
                                        modifier = Modifier.testTag("earrings_switch")
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("ভয়ের ঘামের ফোঁটা (Sweat Drop)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = activeChar.sweatDropEnabled,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(sweatDropEnabled = on) else ch }) } },
                                        modifier = Modifier.testTag("sweat_drop_switch")
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("চোখের জল (Tears)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = activeChar.tearsEnabled,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(tearsEnabled = on) else ch }) } },
                                        modifier = Modifier.testTag("tears_switch")
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("মুখের তিল (Mole)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = activeChar.moleEnabled,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(moleEnabled = on) else ch }) } },
                                        modifier = Modifier.testTag("mole_switch")
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("ঘন ভ্রু (Thick Brows)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = activeChar.thickBrows,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(thickBrows = on) else ch }) } },
                                        modifier = Modifier.testTag("thick_brows_switch")
                                    )
                                }

                                // Face Shape & Height Scale
                                Text("মুখের আকার (Face Shape)", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FaceShape.entries.forEach { fs ->
                                        StudioChipOption(
                                            label = fs.localizedLabel(editorLang),
                                            selected = activeChar.faceShape == fs,
                                            accentColor = StudioCyan,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(faceShape = fs) else ch
                                                    })
                                                }
                                            },
                                            modifier = Modifier.testTag("face_shape_${fs.id}")
                                        )
                                    }
                                }
                                Text(
                                    "চরিত্রের উচ্চতা: ${(activeChar.heightScale * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioAmber
                                )
                                Slider(
                                    value = activeChar.heightScale.coerceIn(0.78f, 1.22f),
                                    onValueChange = { v ->
                                        onUpdateScene(currentScene.id) { sc ->
                                            sc.copy(characters = sc.characters.map { ch ->
                                                if (ch.id == activeChar.id) ch.copy(heightScale = v) else ch
                                            })
                                        }
                                    },
                                    valueRange = 0.78f..1.22f,
                                    modifier = Modifier.testTag("char_height_slider")
                                )

                                // Desi Jewelry, Accessories & Micro-FX Toggles (chip grid for compact touch ergonomics)
                                Text("দেশি গয়না, অ্যাক্সেসরি ও মাইক্রো-FX", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioChipOption(
                                        label = "চুড়ি",
                                        selected = activeChar.banglesEnabled,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(banglesEnabled = !ch.banglesEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_bangles")
                                    )
                                    StudioChipOption(
                                        label = "হাতঘড়ি",
                                        selected = activeChar.watchEnabled,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(watchEnabled = !ch.watchEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_watch")
                                    )
                                    StudioChipOption(
                                        label = "সানগ্লাস",
                                        selected = activeChar.sunglassesEnabled,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(sunglassesEnabled = !ch.sunglassesEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_sunglasses")
                                    )
                                    StudioChipOption(
                                        label = "সিঁদুর",
                                        selected = activeChar.sindoorEnabled,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(sindoorEnabled = !ch.sindoorEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_sindoor")
                                    )
                                    StudioChipOption(
                                        label = "গলার মালা",
                                        selected = activeChar.necklaceEnabled,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(necklaceEnabled = !ch.necklaceEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_necklace")
                                    )
                                    StudioChipOption(
                                        label = "আইডি কার্ড",
                                        selected = activeChar.idCardEnabled,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(idCardEnabled = !ch.idCardEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_id_card")
                                    )
                                    StudioChipOption(
                                        label = "স্টেথোস্কোপ",
                                        selected = activeChar.stethoscopeEnabled,
                                        accentColor = StudioSuccess,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(stethoscopeEnabled = !ch.stethoscopeEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_stethoscope")
                                    )
                                    StudioChipOption(
                                        label = "অফিস টাই",
                                        selected = activeChar.tieEnabled,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(tieEnabled = !ch.tieEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_tie")
                                    )
                                    StudioChipOption(
                                        label = "পান খাওয়া ঠোঁট",
                                        selected = activeChar.paanLipsEnabled,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(paanLipsEnabled = !ch.paanLipsEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_paan_lips")
                                    )
                                    StudioChipOption(
                                        label = "ডার্ক সার্কেল",
                                        selected = activeChar.darkCirclesEnabled,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(darkCirclesEnabled = !ch.darkCirclesEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_dark_circles")
                                    )
                                    StudioChipOption(
                                        label = "মজার দাঁত",
                                        selected = activeChar.goofyToothEnabled,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(goofyToothEnabled = !ch.goofyToothEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_goofy_tooth")
                                    )
                                    StudioChipOption(
                                        label = "লাল গাল/লজ্জা",
                                        selected = activeChar.blushEnabled,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(blushEnabled = !ch.blushEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_blush")
                                    )
                                    StudioChipOption(
                                        label = "রাগের শিরা",
                                        selected = activeChar.angryVeinFx,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(angryVeinFx = !ch.angryVeinFx) else ch }) } },
                                        modifier = Modifier.testTag("toggle_angry_vein")
                                    )
                                    StudioChipOption(
                                        label = "তারা/হার্ট চোখ",
                                        selected = activeChar.starHeartEyesFx,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(starHeartEyesFx = !ch.starHeartEyesFx) else ch }) } },
                                        modifier = Modifier.testTag("toggle_star_eyes")
                                    )
                                    StudioChipOption(
                                        label = "শ্বাস/কাঁধ নড়া",
                                        selected = activeChar.shoulderBreathEnabled,
                                        accentColor = StudioSuccess,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(shoulderBreathEnabled = !ch.shoulderBreathEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_shoulder_breath")
                                    )
                                }

                                // Lifelike Face & Hand Realism Toggles
                                Text("জীবন্ত মুখ, হাত ও আবহাওয়া ডিটেইল", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioChipOption(
                                        label = "ঘুমঘুম চোখ",
                                        selected = activeChar.sleepyEyesEnabled,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(sleepyEyesEnabled = !ch.sleepyEyesEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_sleepy_eyes")
                                    )
                                    StudioChipOption(
                                        label = "শীতের বাষ্প",
                                        selected = activeChar.coldBreathFx,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(coldBreathFx = !ch.coldBreathFx) else ch }) } },
                                        modifier = Modifier.testTag("toggle_cold_breath")
                                    )
                                    StudioChipOption(
                                        label = "মাথায় গামছা",
                                        selected = activeChar.headGamchaEnabled,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(headGamchaEnabled = !ch.headGamchaEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_head_gamcha")
                                    )
                                    StudioChipOption(
                                        label = "হাতে মেহেদি",
                                        selected = activeChar.mehndiHandsEnabled,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(mehndiHandsEnabled = !ch.mehndiHandsEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_mehndi_hands")
                                    )
                                    StudioChipOption(
                                        label = "ব্যান্ডেজ",
                                        selected = activeChar.bandageEnabled,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(bandageEnabled = !ch.bandageEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_bandage")
                                    )
                                    StudioChipOption(
                                        label = "লাল নাক",
                                        selected = activeChar.redNoseEnabled,
                                        accentColor = StudioError,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(redNoseEnabled = !ch.redNoseEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_red_nose")
                                    )
                                    StudioChipOption(
                                        label = "সফট ছায়া",
                                        selected = activeChar.softCelShading,
                                        accentColor = StudioSuccess,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(softCelShading = !ch.softCelShading) else ch }) } },
                                        modifier = Modifier.testTag("toggle_soft_cel_shading")
                                    )
                                    StudioChipOption(
                                        label = "বৃষ্টির ভেজা ভাব",
                                        selected = activeChar.wetLookEnabled,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(wetLookEnabled = !ch.wetLookEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_wet_look")
                                    )
                                    StudioChipOption(
                                        label = "মিশ্র পাকা চুল",
                                        selected = activeChar.saltPepperHairEnabled,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(saltPepperHairEnabled = !ch.saltPepperHairEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_salt_pepper_hair")
                                    )
                                    StudioChipOption(
                                        label = "খোঁপায় বেলি ফুল",
                                        selected = activeChar.hairFlowerEnabled,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(hairFlowerEnabled = !ch.hairFlowerEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_hair_flower")
                                    )
                                    StudioChipOption(
                                        label = "চোখে আলোর ঝলক",
                                        selected = activeChar.eyeCatchlightEnabled,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(eyeCatchlightEnabled = !ch.eyeCatchlightEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_eye_catchlight")
                                    )
                                    StudioChipOption(
                                        label = "কাদা লাগানো পা",
                                        selected = activeChar.mudFeetEnabled,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(mudFeetEnabled = !ch.mudFeetEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_mud_feet")
                                    )
                                    StudioChipOption(
                                        label = "প্রবীণ ঝুঁকে হাঁটা",
                                        selected = activeChar.elderStoopEnabled,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(elderStoopEnabled = !ch.elderStoopEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_elder_stoop")
                                    )
                                    StudioChipOption(
                                        label = "পায়ের নরম ছায়া",
                                        selected = activeChar.contactShadowEnabled,
                                        accentColor = StudioSuccess,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(contactShadowEnabled = !ch.contactShadowEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_contact_shadow")
                                    )
                                    StudioChipOption(
                                        label = "সময়ের আলোর ছোঁয়া",
                                        selected = activeChar.timeOfDayTintEnabled,
                                        accentColor = StudioAmber,
                                        onClick = { onUpdateScene(currentScene.id) { sc -> sc.copy(characters = sc.characters.map { ch -> if (ch.id == activeChar.id) ch.copy(timeOfDayTintEnabled = !ch.timeOfDayTintEnabled) else ch }) } },
                                        modifier = Modifier.testTag("toggle_time_of_day_tint")
                                    )
                                }

                                // Separate Beard/Mustache Color Chips
                                Text("দাড়ি/গোঁফের আলাদা রঙ", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "" to "চুলের মতো",
                                        "#1E1B4B" to "কালো",
                                        "#E2E8F0" to "পাকা সাদা",
                                        "#B45309" to "মেহেদি লাল",
                                        "#5D4037" to "বাদামী"
                                    ).forEach { (hex, label) ->
                                        StudioChipOption(
                                            label = label,
                                            selected = activeChar.facialHairColorHex.equals(hex, ignoreCase = true),
                                            accentColor = StudioAmber,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id == activeChar.id) ch.copy(facialHairColorHex = hex) else ch
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }

                                // Extra 8 Ready-Made BD Character Archetypes
                                Text("আরও ৮টি জনপ্রিয় দেশি চরিত্র প্রিসেট", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "কমেডি মামা",
                                        "গ্রামের দাদি",
                                        "অফিস বস",
                                        "ক্রিকেট ভক্ত",
                                        "উকিল সাহেব",
                                        "মাদ্রাসার ছাত্র",
                                        "ফেরিওয়ালা",
                                        "বর/কনে"
                                    ).forEach { role ->
                                        StudioChipOption(
                                            label = role,
                                            selected = false,
                                            accentColor = StudioCyan,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id != activeChar.id) ch else when (role) {
                                                            "কমেডি মামা" -> ch.copy(
                                                                clothingStyle = ClothingStyle.PANJABI,
                                                                hairStyle = HairStyle.BALD,
                                                                facialHair = FacialHairStyle.MUSTACHE,
                                                                heldProp = HeldProp.HAND_FAN,
                                                                bodyBuild = BodyBuild.CHUBBY,
                                                                faceShape = FaceShape.ROUND,
                                                                goofyToothEnabled = true,
                                                                watchEnabled = true,
                                                                colorHex = "#F59E0B",
                                                                secondaryColorHex = "#78350F"
                                                            )
                                                            "গ্রামের দাদি" -> ch.copy(
                                                                clothingStyle = ClothingStyle.SAREE,
                                                                hairStyle = HairStyle.BUN,
                                                                hairColorHex = "#E2E8F0",
                                                                ageWrinkles = true,
                                                                paanLipsEnabled = true,
                                                                traditionalDetail = TraditionalDetail.GHOMTA_DUPATTA,
                                                                heldProp = HeldProp.WALKING_STICK,
                                                                banglesEnabled = true,
                                                                colorHex = "#F8FAFC",
                                                                secondaryColorHex = "#64748B"
                                                            )
                                                            "অফিস বস" -> ch.copy(
                                                                clothingStyle = ClothingStyle.FORMAL,
                                                                hairStyle = HairStyle.SIDE_PART,
                                                                tieEnabled = true,
                                                                idCardEnabled = true,
                                                                watchEnabled = true,
                                                                sunglassesEnabled = true,
                                                                heldProp = HeldProp.SUITCASE,
                                                                faceShape = FaceShape.SQUARE,
                                                                colorHex = "#1E293B",
                                                                secondaryColorHex = "#DC2626"
                                                            )
                                                            "ক্রিকেট ভক্ত" -> ch.copy(
                                                                clothingStyle = ClothingStyle.SPORTS_JERSEY,
                                                                hairStyle = HairStyle.SPIKY,
                                                                heldProp = HeldProp.CRICKET_BAT,
                                                                footwear = FootwearStyle.SNEAKERS,
                                                                starHeartEyesFx = true,
                                                                colorHex = "#15803D",
                                                                secondaryColorHex = "#DC2626"
                                                            )
                                                            "উকিল সাহেব" -> ch.copy(
                                                                clothingStyle = ClothingStyle.LAWYER_COAT,
                                                                hairStyle = HairStyle.SIDE_PART,
                                                                heldProp = HeldProp.BOOK,
                                                                watchEnabled = true,
                                                                thickBrows = true,
                                                                colorHex = "#0F172A",
                                                                secondaryColorHex = "#F8FAFC"
                                                            )
                                                            "মাদ্রাসার ছাত্র" -> ch.copy(
                                                                clothingStyle = ClothingStyle.JUBBA_IMAM,
                                                                hairStyle = HairStyle.SHORT,
                                                                traditionalDetail = TraditionalDetail.TOPI_CAP,
                                                                heldProp = HeldProp.BOOK,
                                                                heightScale = 0.84f,
                                                                colorHex = "#F8FAFC",
                                                                secondaryColorHex = "#0284C7"
                                                            )
                                                            "ফেরিওয়ালা" -> ch.copy(
                                                                clothingStyle = ClothingStyle.LUNGI_FOTUA,
                                                                hairStyle = HairStyle.SHORT,
                                                                traditionalDetail = TraditionalDetail.GAMCHA_SCARF,
                                                                heldProp = HeldProp.MURI_CONE,
                                                                footwear = FootwearStyle.SANDALS,
                                                                sweatDropEnabled = true,
                                                                colorHex = "#0EA5E9",
                                                                secondaryColorHex = "#B45309"
                                                            )
                                                            else -> ch.copy(
                                                                clothingStyle = ClothingStyle.BRIDAL_LEHENGA,
                                                                hairStyle = HairStyle.BUN,
                                                                traditionalDetail = TraditionalDetail.GROOM_PAGRI,
                                                                banglesEnabled = true,
                                                                necklaceEnabled = true,
                                                                earringsEnabled = true,
                                                                blushEnabled = true,
                                                                colorHex = "#B91C1C",
                                                                secondaryColorHex = "#FBBF24"
                                                            )
                                                        }
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }

                                // 8 New 1-Tap Realistic BD Archetypes (Batch 14)
                                Text("৮টি জীবন্ত বাংলাদেশী চরিত্র প্রিসেট", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "টিভি রিপোর্টার",
                                        "নদীর মাঝি",
                                        "নার্স আপা",
                                        "ফায়ার ফাইটার",
                                        "গার্মেন্টস কর্মী",
                                        "অসুস্থ রোগী",
                                        "কলেজ শিক্ষার্থী",
                                        "দোয়া-রত মুরুব্বি"
                                    ).forEach { role ->
                                        StudioChipOption(
                                            label = role,
                                            selected = false,
                                            accentColor = StudioError,
                                            onClick = {
                                                onUpdateScene(currentScene.id) { sc ->
                                                    sc.copy(characters = sc.characters.map { ch ->
                                                        if (ch.id != activeChar.id) ch else when (role) {
                                                            "টিভি রিপোর্টার" -> ch.copy(
                                                                clothingStyle = ClothingStyle.FORMAL,
                                                                hairStyle = HairStyle.SIDE_PART,
                                                                tieEnabled = true,
                                                                idCardEnabled = true,
                                                                watchEnabled = true,
                                                                heldProp = HeldProp.MICROPHONE,
                                                                action = CharacterAction.TALK,
                                                                faceShape = FaceShape.OVAL,
                                                                softCelShading = true,
                                                                colorHex = "#1E3A8A",
                                                                secondaryColorHex = "#DC2626"
                                                            )
                                                            "নদীর মাঝি" -> ch.copy(
                                                                clothingStyle = ClothingStyle.LUNGI_FOTUA,
                                                                hairStyle = HairStyle.SHORT,
                                                                headGamchaEnabled = true,
                                                                facialHair = FacialHairStyle.MUSTACHE,
                                                                heldProp = HeldProp.OAR,
                                                                footwear = FootwearStyle.BAREFOOT,
                                                                sweatDropEnabled = true,
                                                                softCelShading = true,
                                                                colorHex = "#0F766E",
                                                                secondaryColorHex = "#B45309"
                                                            )
                                                            "নার্স আপা" -> ch.copy(
                                                                clothingStyle = ClothingStyle.NURSE_UNIFORM,
                                                                hairStyle = HairStyle.BUN,
                                                                stethoscopeEnabled = true,
                                                                idCardEnabled = true,
                                                                watchEnabled = true,
                                                                heldProp = HeldProp.WATER_BOTTLE,
                                                                softCelShading = true,
                                                                colorHex = "#F8FAFC",
                                                                secondaryColorHex = "#0EA5E9"
                                                            )
                                                            "ফায়ার ফাইটার" -> ch.copy(
                                                                clothingStyle = ClothingStyle.FIRE_FIGHTER,
                                                                hairStyle = HairStyle.SHORT,
                                                                bodyBuild = BodyBuild.CHUBBY,
                                                                faceShape = FaceShape.SQUARE,
                                                                thickBrows = true,
                                                                sweatDropEnabled = true,
                                                                heldProp = HeldProp.TORCHLIGHT,
                                                                footwear = FootwearStyle.SNEAKERS,
                                                                colorHex = "#DC2626",
                                                                secondaryColorHex = "#FBBF24"
                                                            )
                                                            "গার্মেন্টস কর্মী" -> ch.copy(
                                                                clothingStyle = ClothingStyle.GARMENT_WORKER,
                                                                hairStyle = HairStyle.BRAIDED,
                                                                idCardEnabled = true,
                                                                banglesEnabled = true,
                                                                mehndiHandsEnabled = true,
                                                                heldProp = HeldProp.TIFFIN_BOX,
                                                                softCelShading = true,
                                                                colorHex = "#0284C7",
                                                                secondaryColorHex = "#F59E0B"
                                                            )
                                                            "অসুস্থ রোগী" -> ch.copy(
                                                                clothingStyle = ClothingStyle.WINTER_SHAWL,
                                                                hairStyle = HairStyle.SHORT,
                                                                sleepyEyesEnabled = true,
                                                                bandageEnabled = true,
                                                                redNoseEnabled = true,
                                                                coldBreathFx = true,
                                                                action = CharacterAction.SHIVER,
                                                                heldProp = HeldProp.CRUTCH,
                                                                darkCirclesEnabled = true,
                                                                colorHex = "#64748B",
                                                                secondaryColorHex = "#94A3B8"
                                                            )
                                                            "কলেজ শিক্ষার্থী" -> ch.copy(
                                                                clothingStyle = ClothingStyle.COLLEGE_STUDENT,
                                                                hairStyle = HairStyle.LONG_CURLY,
                                                                idCardEnabled = true,
                                                                heldProp = HeldProp.BOOK,
                                                                footwear = FootwearStyle.SCHOOL_SHOES,
                                                                blushEnabled = true,
                                                                softCelShading = true,
                                                                colorHex = "#FFFFFF",
                                                                secondaryColorHex = "#1D4ED8"
                                                            )
                                                            else -> ch.copy(
                                                                clothingStyle = ClothingStyle.JUBBA_IMAM,
                                                                hairStyle = HairStyle.SHORT,
                                                                traditionalDetail = TraditionalDetail.TOPI_CAP,
                                                                facialHair = FacialHairStyle.WHITE_BEARD,
                                                                facialHairColorHex = "#E2E8F0",
                                                                ageWrinkles = true,
                                                                action = CharacterAction.PRAY_DUA,
                                                                softCelShading = true,
                                                                colorHex = "#F8FAFC",
                                                                secondaryColorHex = "#15803D"
                                                            )
                                                        }
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }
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
                            Text(
                                "আবহাওয়ার তীব্রতা: ${(currentScene.weatherIntensity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (currentScene.weatherEffect != WeatherEffect.NONE) StudioViolet else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = currentScene.weatherIntensity.coerceIn(0.25f, 1.8f),
                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(weatherIntensity = v) } },
                                valueRange = 0.25f..1.8f,
                                enabled = currentScene.weatherEffect != WeatherEffect.NONE,
                                modifier = Modifier.testTag("weather_intensity_slider")
                            )

                            Text("ট্রানজিশন", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TransitionType.entries.forEach { tr ->
                                    StudioChipOption(
                                        label = tr.labelBn,
                                        selected = currentScene.transition == tr,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(transition = tr) } },
                                        modifier = Modifier.testTag("transition_${tr.id}")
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

                            // 1-Tap Voice Character Pitch/Speed Presets
                            Text("১-ট্যাপ চরিত্রের কণ্ঠ প্রিসেট", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                            val charVoicePresets = remember {
                                listOf(
                                    Triple("শিশু", Triple(1.32f, 1.08f, VoiceEffect.CHILD), StudioAmber),
                                    Triple("বৃদ্ধা", Triple(0.78f, 0.85f, VoiceEffect.ELDER_GRANDPARENT), StudioViolet),
                                    Triple("খলনায়ক", Triple(0.70f, 0.90f, VoiceEffect.GHOST_HORROR), StudioError),
                                    Triple("সংবাদ পাঠক", Triple(1.0f, 1.10f, VoiceEffect.RADIO_HOST), StudioCyan),
                                    Triple("রোবট", Triple(0.95f, 1.00f, VoiceEffect.ROBOT), StudioSuccess),
                                    Triple("স্বাভাবিক", Triple(1.0f, 1.0f, VoiceEffect.NONE), StudioCyan)
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                charVoicePresets.forEach { (label, cfg, tint) ->
                                    val (pVal, sVal, fxVal) = cfg
                                    val isSelected = currentScene.voiceEffect == fxVal &&
                                        kotlin.math.abs(currentScene.voicePitchOverride - pVal) < 0.06f &&
                                        kotlin.math.abs(currentScene.voiceSpeedOverride - sVal) < 0.06f
                                    StudioChipOption(
                                        label = label,
                                        selected = isSelected,
                                        accentColor = tint,
                                        onClick = {
                                            onUpdateScene(currentScene.id) {
                                                it.copy(
                                                    voicePitchOverride = pVal,
                                                    voiceSpeedOverride = sVal,
                                                    voiceEffect = fxVal
                                                )
                                            }
                                        }
                                    )
                                }
                            }

                            // Live Word Count & Reading Speed Coach
                            val coachText = currentScene.dialogue.ifBlank { currentScene.narration }.trim()
                            val wordCount = if (coachText.isEmpty()) 0 else coachText.split(Regex("\\s+")).count { it.isNotBlank() }
                            val durSecSafe = currentScene.durationSec.toFloat().coerceAtLeast(1.0f)
                            val wordsPerSec = wordCount / durSecSafe
                            val (speedLabel, speedColor, isTooFast) = when {
                                wordCount == 0 -> Triple("সংলাপ লিখুন", MaterialTheme.colorScheme.onSurfaceVariant, false)
                                wordsPerSec > 2.8f -> Triple("⚠ খুব দ্রুত — সময় বাড়ান", StudioError, true)
                                wordsPerSec < 1.1f -> Triple("ধীর ও নাটকীয়", StudioAmber, false)
                                else -> Triple("✓ সঠিক গতি", StudioSuccess, false)
                            }
                            val recommendedDur = ((wordCount / 2.2) + 0.8).coerceIn(2.0, 20.0)
                            val roundedRecDur = (kotlin.math.round(recommendedDur * 2.0) / 2.0)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = speedColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, speedColor.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth().testTag("reading_speed_coach_card")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "শব্দ: $wordCount • ${"%.1f".format(wordsPerSec)} শব্দ/সেকেন্ড",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Text(
                                            speedLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = speedColor
                                        )
                                    }
                                    if (isTooFast && roundedRecDur > currentScene.durationSec + 0.25) {
                                        OutlinedButton(
                                            onClick = { onUpdateScene(currentScene.id) { it.copy(durationSec = roundedRecDur) } },
                                            border = BorderStroke(1.dp, StudioError.copy(alpha = 0.7f)),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("extend_duration_reading_coach_btn")
                                        ) {
                                            Text(
                                                "নিরাপদ সময় করুন (${"%.1f".format(roundedRecDur)}s)",
                                                color = StudioError,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // 1-Tap Dramatic Sting Trigger (appends TimedSfxCue + plays preview)
                            Text("১-ট্যাপ ড্রামাটিক স্টিং / সাউন্ড হিট", style = MaterialTheme.typography.titleSmall, color = StudioViolet)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    SfxPreset.SUSPENSE_BOOM to "⚡ সাসপেন্স বুম",
                                    SfxPreset.SCHOOL_BELL to "🔔 স্কুল ঘণ্টা",
                                    SfxPreset.APPLAUSE to "👏 হাততালি",
                                    SfxPreset.SPARKLE to "✨ জাদুর সুর"
                                ).forEach { (preset, label) ->
                                    StudioChipOption(
                                        label = label,
                                        selected = false,
                                        accentColor = StudioViolet,
                                        onClick = {
                                            audioController.playSfx(preset, 0.8f)
                                            val insertAt = (currentScene.durationSec.toFloat() * 0.15f).coerceIn(0.2f, 2.0f)
                                            val newCue = TimedSfxCue(
                                                atSec = insertAt,
                                                sfxPreset = preset,
                                                volume = 0.85f
                                            )
                                            onUpdateScene(currentScene.id) {
                                                it.copy(timedSfxCues = (it.timedSfxCues + newCue).sortedBy { c -> c.atSec })
                                            }
                                        },
                                        modifier = Modifier.testTag("sting_trigger_${preset.id}")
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

                            var recCountdown by remember { mutableIntStateOf(0) }
                            var liveMicAmp by remember { mutableFloatStateOf(0f) }
                            LaunchedEffect(recCountdown) {
                                if (recCountdown > 0) {
                                    delay(900L)
                                    if (recCountdown == 1) {
                                        recCountdown = 0
                                        onStartRecordVoice()
                                    } else {
                                        recCountdown -= 1
                                    }
                                }
                            }
                            LaunchedEffect(isRecording) {
                                while (isRecording) {
                                    liveMicAmp = audioController.getMaxAmplitudeNormalized()
                                    delay(85L)
                                }
                                liveMicAmp = 0f
                            }
                            if (recCountdown > 0) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StudioAmber.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, StudioAmber),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "রেকর্ডিং শুরু হচ্ছে: $recCountdown...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StudioAmber,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            if (isRecording) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("মাইক সাউন্ড লেভেল", style = MaterialTheme.typography.labelSmall, color = StudioError)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF1F2937))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(liveMicAmp.coerceIn(0.04f, 1f))
                                                .height(10.dp)
                                                .background(if (liveMicAmp > 0.72f) StudioError else StudioSuccess)
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (isRecording) {
                                            recCountdown = 0
                                            onStopRecordVoice()
                                        } else if (recCountdown > 0) {
                                            recCountdown = 0
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) recCountdown = 3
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
                                    Text(
                                        when {
                                            isRecording -> "থামান (${recordingElapsedSec}s)"
                                            recCountdown > 0 -> "বাতিল ($recCountdown)"
                                            else -> "রেকর্ড (3s)"
                                        }
                                    )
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
                            if (!currentScene.voiceAudioPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val rawDur = audioController.getAudioDurationSec(currentScene.voiceAudioPath).toFloat()
                                        val effectiveDur = (rawDur / currentScene.voiceSpeedOverride.coerceIn(0.65f, 1.45f) + 0.4f)
                                            .toDouble().coerceIn(2.0, 20.0)
                                        onUpdateScene(currentScene.id) { it.copy(durationSec = effectiveDur) }
                                    },
                                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("autofit_scene_duration_btn")
                                ) {
                                    Text("ভয়েস অনুযায়ী দৃশ্যের সময় অটো-সিঙ্ক করুন", color = StudioSuccess, maxLines = 1)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("ভয়েস ইফেক্ট (DSP)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VoiceEffect.entries.forEach { fx ->
                                    StudioChipOption(
                                        label = fx.localizedLabel(LocalAppLanguage.current),
                                        selected = currentScene.voiceEffect == fx,
                                        accentColor = StudioViolet,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(voiceEffect = fx) } }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioCyan.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.28f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("ভয়েস ক্লিনআপ ও অটো লাউডনেস", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                                            Text("নয়েজ গেট ও সমান সাউন্ড লেভেল", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = currentScene.voiceCleanupEnabled,
                                            onCheckedChange = { on ->
                                                onUpdateScene(currentScene.id) { it.copy(voiceCleanupEnabled = on) }
                                            },
                                            modifier = Modifier.testTag("voice_cleanup_switch")
                                        )
                                    }
                                    val maxTrim = currentScene.durationSec.toFloat().coerceAtLeast(3f)
                                    if (!currentScene.voiceAudioPath.isNullOrBlank()) {
                                        var waveform by remember(currentScene.voiceAudioPath) { mutableStateOf<AudioWaveformData?>(null) }
                                        LaunchedEffect(currentScene.voiceAudioPath) {
                                            waveform = VoiceWaveformExtractor.extract(context, currentScene.voiceAudioPath, 48)
                                        }
                                        val wf = waveform
                                        if (wf != null && wf.peaks.isNotEmpty()) {
                                            val wfDuration = wf.durationSec.coerceAtLeast(0.5f)
                                            val trimStartFrac = (currentScene.voiceTrimStartSec / wfDuration).coerceIn(0f, 1f)
                                            val trimEndFrac = if (currentScene.voiceTrimEndSec > currentScene.voiceTrimStartSec + 0.1f) {
                                                (currentScene.voiceTrimEndSec / wfDuration).coerceIn(0f, 1f)
                                            } else 1f
                                            Text(
                                                "অডিও ওয়েভফর্ম (${"%.1f".format(wfDuration)}s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StudioCyan
                                            )
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF0C1220))
                                            ) {
                                                val barCount = wf.peaks.size
                                                val slotW = size.width / barCount.toFloat()
                                                val barW = (slotW * 0.62f).coerceAtLeast(2f)
                                                wf.peaks.forEachIndexed { i, amp ->
                                                    val frac = i.toFloat() / barCount.toFloat()
                                                    val active = frac in trimStartFrac..trimEndFrac
                                                    val h = (amp * size.height * 0.84f).coerceAtLeast(4f)
                                                    drawRoundRect(
                                                        color = if (active) StudioCyan else Color.White.copy(alpha = 0.18f),
                                                        topLeft = Offset(i * slotW + (slotW - barW) / 2f, (size.height - h) / 2f),
                                                        size = Size(barW, h),
                                                        cornerRadius = CornerRadius(3f, 3f)
                                                    )
                                                }
                                                // Trim start/end vertical markers
                                                drawLine(
                                                    color = StudioAmber,
                                                    start = Offset(trimStartFrac * size.width, 0f),
                                                    end = Offset(trimStartFrac * size.width, size.height),
                                                    strokeWidth = 3f
                                                )
                                                drawLine(
                                                    color = StudioAmber,
                                                    start = Offset(trimEndFrac * size.width, 0f),
                                                    end = Offset(trimEndFrac * size.width, size.height),
                                                    strokeWidth = 3f
                                                )
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("পিচ: ${"%.2f".format(currentScene.voicePitchOverride)}x", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = currentScene.voicePitchOverride.coerceIn(0.65f, 1.45f),
                                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(voicePitchOverride = v) } },
                                                valueRange = 0.65f..1.45f
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("গতি: ${"%.2f".format(currentScene.voiceSpeedOverride)}x", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = currentScene.voiceSpeedOverride.coerceIn(0.65f, 1.45f),
                                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(voiceSpeedOverride = v) } },
                                                valueRange = 0.65f..1.45f
                                            )
                                        }
                                    }
                                    Text("ট্রিম শুরু: ${"%.1f".format(currentScene.voiceTrimStartSec)}s", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = currentScene.voiceTrimStartSec.coerceIn(0f, maxTrim * 0.6f),
                                        onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(voiceTrimStartSec = v) } },
                                        valueRange = 0f..(maxTrim * 0.6f)
                                    )
                                    Text(
                                        "ট্রিম শেষ: ${if (currentScene.voiceTrimEndSec <= 0.1f) "পূর্ণ" else "${"%.1f".format(currentScene.voiceTrimEndSec)}s"}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Slider(
                                        value = currentScene.voiceTrimEndSec.coerceIn(0f, maxTrim),
                                        onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(voiceTrimEndSec = v) } },
                                        valueRange = 0f..maxTrim
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("ফেড ইন: ${"%.1f".format(currentScene.voiceFadeInSec)}s", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = currentScene.voiceFadeInSec.coerceIn(0f, 2f),
                                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(voiceFadeInSec = v) } },
                                                valueRange = 0f..2f
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("ফেড আউট: ${"%.1f".format(currentScene.voiceFadeOutSec)}s", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = currentScene.voiceFadeOutSec.coerceIn(0f, 2f),
                                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(voiceFadeOutSec = v) } },
                                                valueRange = 0f..2f
                                            )
                                        }
                                    }
                                }
                            }
                            // Dramatic Pause Before / After Dialogue (available for all scenes)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().testTag("dramatic_pause_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "সংলাপের আগে-পরে নাটকীয় বিরতি (Dramatic Pause)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StudioAmber
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("শুরুর বিরতি: ${"%.1f".format(currentScene.pauseBeforeSec)}s", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = currentScene.pauseBeforeSec.coerceIn(0f, 2f),
                                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(pauseBeforeSec = v) } },
                                                valueRange = 0f..2f,
                                                modifier = Modifier.testTag("pause_before_slider")
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("শেষের বিরতি: ${"%.1f".format(currentScene.pauseAfterSec)}s", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = currentScene.pauseAfterSec.coerceIn(0f, 2f),
                                                onValueChange = { v -> onUpdateScene(currentScene.id) { it.copy(pauseAfterSec = v) } },
                                                valueRange = 0f..2f,
                                                modifier = Modifier.testTag("pause_after_slider")
                                            )
                                        }
                                    }
                                }
                            }
                            // Voice Environment Space Presets (Real DSP in AudioMixer)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().testTag("voice_space_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "কণ্ঠের পরিবেশ ইফেক্ট (Voice Space)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StudioViolet
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        VoiceSpacePreset.entries.forEach { sp ->
                                            StudioChipOption(
                                                label = sp.localizedLabel(editorLang),
                                                selected = currentScene.voiceSpace == sp,
                                                accentColor = StudioViolet,
                                                onClick = { onUpdateScene(currentScene.id) { it.copy(voiceSpace = sp) } },
                                                modifier = Modifier.testTag("voice_space_${sp.id}")
                                            )
                                        }
                                    }
                                }
                            }
                            if (!currentScene.voiceAudioPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        audioController.playVoiceWithEffect(
                                            pathOrUri = currentScene.voiceAudioPath,
                                            effect = currentScene.voiceEffect,
                                            volume = project.voiceVolume,
                                            cleanup = currentScene.voiceCleanupEnabled,
                                            trimStartSec = currentScene.voiceTrimStartSec,
                                            trimEndSec = currentScene.voiceTrimEndSec,
                                            fadeInSec = currentScene.voiceFadeInSec,
                                            fadeOutSec = currentScene.voiceFadeOutSec,
                                            pitchOverride = currentScene.voicePitchOverride,
                                            speedOverride = currentScene.voiceSpeedOverride
                                        )
                                    },
                                    border = BorderStroke(1.dp, StudioViolet),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("live_preview_voice_effect_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ইফেক্ট, পিচ/গতি ও ট্রিমসহ লাইভ শুনুন", color = StudioViolet, maxLines = 1)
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("কমিক স্পিচ বাবল দেখান", style = MaterialTheme.typography.titleSmall)
                                }
                                Switch(
                                    checked = currentScene.showSpeechBubble,
                                    onCheckedChange = { on ->
                                        onUpdateScene(currentScene.id) { it.copy(showSpeechBubble = on) }
                                    },
                                    modifier = Modifier.testTag("speech_bubble_toggle")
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
                            Text("সাবটাইটেল রঙ", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "#FFFFFF" to "সাদা",
                                    "#FDE047" to "হলুদ",
                                    "#22D3EE" to "সায়ান",
                                    "#86EFAC" to "সবুজ",
                                    "#F9A8D4" to "গোলাপি"
                                ).forEach { (hex, label) ->
                                    StudioChipOption(
                                        label = label,
                                        selected = currentScene.subtitleColorHex.equals(hex, ignoreCase = true),
                                        accentColor = Color(android.graphics.Color.parseColor(hex)),
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(subtitleColorHex = hex) } },
                                        modifier = Modifier.testTag("subtitle_color_${hex.removePrefix("#")}")
                                    )
                                }
                            }
                            Text("সাবটাইটেল অবস্থান", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SubtitlePosition.entries.forEach { pos ->
                                    StudioChipOption(
                                        label = pos.localizedLabel(LocalAppLanguage.current),
                                        selected = currentScene.subtitlePosition == pos,
                                        accentColor = StudioCyan,
                                        onClick = { onUpdateScene(currentScene.id) { it.copy(subtitlePosition = pos) } },
                                        modifier = Modifier.weight(1f).testTag("subtitle_pos_${pos.id}")
                                    )
                                }
                            }
                            Text("সাবটাইটেল বক্স স্বচ্ছতা: ${(currentScene.subtitleBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = currentScene.subtitleBgOpacity.coerceIn(0f, 1f),
                                onValueChange = { op -> onUpdateScene(currentScene.id) { it.copy(subtitleBgOpacity = op) } },
                                valueRange = 0f..1f
                            )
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
                                        Text("বোল্ড আউটলাইন স্ট্রোক (স্পষ্ট পড়া)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "উজ্জ্বল ব্যাকগ্রাউন্ডে বাংলা লেখা স্পষ্ট রাখে",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = currentScene.subtitleOutlineEnabled,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(subtitleOutlineEnabled = on) } },
                                        modifier = Modifier.testTag("subtitle_outline_switch")
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, StudioAmber.copy(alpha = if (currentScene.autoEmojiSubtitle) 0.45f else 0.16f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("সাবটাইটেলে অটো ইমোজি", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "আবেগ অনুযায়ী লেখার শেষে ইমোজি (😄 😢 😡 🔥)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = currentScene.autoEmojiSubtitle,
                                        onCheckedChange = { on -> onUpdateScene(currentScene.id) { it.copy(autoEmojiSubtitle = on) } },
                                        modifier = Modifier.testTag("auto_emoji_subtitle_switch")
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
                            Text(
                                "সংলাপের সময় BGM ডাকিং: ${(currentScene.bgmDuckingLevel * 100).toInt()}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioCyan
                            )
                            Slider(
                                value = currentScene.bgmDuckingLevel.coerceIn(0.10f, 1.0f),
                                onValueChange = { d ->
                                    onUpdateScene(currentScene.id) { it.copy(bgmDuckingLevel = d) }
                                },
                                valueRange = 0.10f..1.0f
                            )
                            // SFX Favorites (★) Bar
                            val curSfxStarred = favorites.sfxIds.contains(currentScene.sfxPreset.id)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("প্রিয় SFX (★)", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                                OutlinedButton(
                                    enabled = currentScene.sfxPreset != SfxPreset.NONE,
                                    onClick = {
                                        favorites = StudioFavoritesStore.toggleSfx(context, currentScene.sfxPreset.id)
                                    },
                                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_fav_sfx_btn")
                                ) {
                                    Icon(
                                        if (curSfxStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "SFX ফেভারিট টগল",
                                        tint = StudioAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (curSfxStarred) "স্টার করা" else "স্টার করুন", color = StudioAmber, maxLines = 1)
                                }
                            }
                            val favSfxs = favorites.sfxIds.mapNotNull { id ->
                                SfxPreset.entries.firstOrNull { it.id == id }
                            }
                            if (favSfxs.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    favSfxs.forEach { sfx ->
                                        StudioChipOption(
                                            label = "★ ${sfx.labelBn}",
                                            selected = currentScene.sfxPreset == sfx,
                                            accentColor = StudioAmber,
                                            onClick = { onUpdateScene(currentScene.id) { it.copy(sfxPreset = sfx) } },
                                            modifier = Modifier.testTag("fav_sfx_${sfx.id}")
                                        )
                                    }
                                }
                            }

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
                            // Timed SFX Cues inside this scene
                            Spacer(modifier = Modifier.height(6.dp))
                            var cueAtSec by remember(currentScene.id) { mutableFloatStateOf(1.5f) }
                            var cueSfx by remember(currentScene.id) { mutableStateOf(SfxPreset.DOOR_KNOCK) }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StudioAmber.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.30f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "টাইমড SFX কিউ (${currentScene.timedSfxCues.size}টি)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StudioAmber
                                    )
                                    Text("দৃশ্যের ${"%.1f".format(cueAtSec)} সেকেন্ডে বাজবে", style = MaterialTheme.typography.labelSmall)
                                    val maxCueSec = currentScene.durationSec.toFloat().coerceAtLeast(2f)
                                    Slider(
                                        value = cueAtSec.coerceIn(0f, maxCueSec),
                                        onValueChange = { cueAtSec = it },
                                        valueRange = 0f..maxCueSec
                                    )
                                    val quickCuePresets = remember {
                                        listOf(
                                            SfxPreset.DOOR_KNOCK,
                                            SfxPreset.RICKSHAW_BELL,
                                            SfxPreset.CAR_HORN,
                                            SfxPreset.SCHOOL_BELL,
                                            SfxPreset.APPLAUSE,
                                            SfxPreset.TEA_CUP,
                                            SfxPreset.TRAIN_WHISTLE,
                                            SfxPreset.SUSPENSE_BOOM
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        quickCuePresets.forEach { preset ->
                                            StudioChipOption(
                                                label = preset.labelBn,
                                                selected = cueSfx == preset,
                                                accentColor = StudioAmber,
                                                onClick = { cueSfx = preset }
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val newCue = TimedSfxCue(
                                                atSec = cueAtSec.coerceIn(0f, maxCueSec),
                                                sfxPreset = cueSfx,
                                                volume = 0.8f
                                            )
                                            onUpdateScene(currentScene.id) {
                                                it.copy(timedSfxCues = (it.timedSfxCues + newCue).sortedBy { c -> c.atSec })
                                            }
                                        },
                                        border = BorderStroke(1.dp, StudioAmber),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_timed_sfx_cue_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("${"%.1f".format(cueAtSec)}s এ '${cueSfx.labelBn}' যোগ করুন", color = StudioAmber, maxLines = 1)
                                    }
                                    if (currentScene.timedSfxCues.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            currentScene.timedSfxCues.forEach { cue ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = StudioAmber.copy(alpha = 0.16f),
                                                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.4f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            "${"%.1f".format(cue.atSec)}s • ${cue.sfxPreset.labelBn}",
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                        IconButton(
                                                            onClick = {
                                                                onUpdateScene(currentScene.id) {
                                                                    it.copy(timedSfxCues = it.timedSfxCues.filterNot { c -> c.id == cue.id })
                                                                }
                                                            }
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.DeleteOutline,
                                                                contentDescription = "SFX কিউ মুছুন",
                                                                tint = StudioError,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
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

        if (showQuickScriptDialog) {
            AlertDialog(
                onDismissRequest = { showQuickScriptDialog = false },
                title = { Text("স্ক্রিপ্ট ভিউ ও সার্চ (${project.scenes.size}টি দৃশ্য)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = scriptSearchQuery,
                            onValueChange = { scriptSearchQuery = it },
                            label = { Text("সংলাপ বা দৃশ্যের নাম খুঁজুন...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("quick_script_search_input")
                        )
                        val q = scriptSearchQuery.trim().lowercase()
                        val filtered = project.scenes.mapIndexed { idx, s -> idx to s }.filter { (_, s) ->
                            q.isEmpty() ||
                                s.title.lowercase().contains(q) ||
                                s.dialogue.lowercase().contains(q) ||
                                s.speakerName.lowercase().contains(q) ||
                                s.narration.lowercase().contains(q)
                        }
                        Column(
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (filtered.isEmpty()) {
                                Text("কোনো মিল পাওয়া যায়নি।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                filtered.forEach { (idx, s) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, if (idx == selectedSceneIndex) StudioCyan else MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectScene(idx)
                                                showQuickScriptDialog = false
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "দৃশ্য ${s.order}: ${s.title.ifBlank { s.speakerName.ifBlank { "সংলাপ" } }}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = StudioCyan
                                            )
                                            OutlinedTextField(
                                                value = s.dialogue,
                                                onValueChange = { txt ->
                                                    onUpdateScene(s.id) { it.copy(dialogue = txt) }
                                                },
                                                label = { Text(if (s.speakerName.isNotBlank()) s.speakerName else "সংলাপ") },
                                                maxLines = 2,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showQuickScriptDialog = false }) {
                        Text("বন্ধ করুন")
                    }
                }
            )
        }
    }
}
