package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.BgMusicPreset
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterAnimClip
import com.example.data.model.DialogueAudioClip
import com.example.data.model.EmotionType
import com.example.data.model.MusicClip
import com.example.data.model.StudioProject
import com.example.data.model.TimelineState
import com.example.data.model.TimelineTrackType
import com.example.data.model.VisualMode
import com.example.data.model.applyTimelineAnimations
import com.example.data.model.computeMusicClipVolume
import com.example.media.AudioController
import com.example.ui.components.MultitrackTimelineView
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioTopBar
import com.example.ui.components.TimelineClipSelection
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimelineEditorScreen(
    project: StudioProject,
    audioController: AudioController,
    isRecording: Boolean,
    recordingElapsedSec: Int,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleVisualMode: () -> Unit,
    onUpdateTimeline: (TimelineState, Boolean) -> Unit,
    onGenerateVoiceForScene: (String, Float) -> Unit,
    onStartRecordDialogue: () -> Unit,
    onStopRecordDialogue: (Float) -> Unit,
    onAddDialogueFromUri: (String, Float) -> Unit
) {
    BackHandler {
        audioController.stopVoice()
        audioController.stopBackgroundMusic()
        onBack()
    }

    val context = LocalContext.current
    val density = LocalDensity.current.density
    val timeline = remember(project.timeline, project.scenes, project.bgMusicPreset) {
        project.resolvedTimeline()
    }

    var isPlaying by remember { mutableStateOf(false) }
    var playheadSec by remember { mutableFloatStateOf(0f) }
    var dpPerSec by remember { mutableFloatStateOf(46f) }
    var selection by remember { mutableStateOf<TimelineClipSelection>(TimelineClipSelection.None) }
    var showAddSheet by remember { mutableStateOf(false) }
    var addSheetInitialTrack by remember { mutableStateOf(TimelineTrackType.CHARACTER_ANIM) }
    var activeVoiceClipId by remember { mutableStateOf<String?>(null) }
    var activeMusicClipId by remember { mutableStateOf<String?>(null) }

    val waveformCache = remember { mutableStateMapOf<String, List<Float>>() }

    val totalDuration = remember(project.scenes, timeline) {
        project.totalTimelineDurationSec()
    }
    val sceneStarts = remember(project.scenes) {
        var acc = 0f
        project.scenes.map { s ->
            val st = acc
            acc += s.durationSec.toFloat()
            st
        }
    }
    val activeSceneIdx = remember(playheadSec, project.scenes) {
        var idx = project.scenes.lastIndex.coerceAtLeast(0)
        for (i in project.scenes.indices) {
            if (playheadSec < sceneStarts[i] + project.scenes[i].durationSec.toFloat()) {
                idx = i
                break
            }
        }
        idx
    }
    val baseScene = project.scenes.getOrNull(activeSceneIdx)
    val animatedScene = remember(baseScene, playheadSec, timeline) {
        baseScene?.let { applyTimelineAnimations(it, playheadSec, timeline) }
    }

    // Collect unique characters available across all scenes
    val availableCharacters = remember(project.scenes) {
        project.scenes.flatMap { it.characters }
            .distinctBy { it.name.trim().lowercase() }
    }

    // Extract real PCM waveform peaks for WAV clips (TTS + built-in music presets)
    LaunchedEffect(timeline.dialogueClips, timeline.musicClips) {
        withContext(Dispatchers.IO) {
            timeline.dialogueClips.forEach { clip ->
                if (!waveformCache.containsKey(clip.audioPath)) {
                    val peaks = audioController.extractWaveformPeaks(clip.audioPath, 36)
                    if (peaks.isNotEmpty()) waveformCache[clip.audioPath] = peaks
                }
            }
            timeline.musicClips.forEach { clip ->
                if (clip.preset != BgMusicPreset.CUSTOM && clip.preset != BgMusicPreset.NONE) {
                    val key = "bgm:${clip.preset.id}"
                    if (!waveformCache.containsKey(key)) {
                        val file = runCatching { audioController.getOrCreateMelodyWav(clip.preset) }.getOrNull()
                        if (file != null) {
                            val peaks = audioController.extractWaveformPeaks(file.absolutePath, 48)
                            if (peaks.isNotEmpty()) waveformCache[key] = peaks
                        }
                    }
                }
            }
        }
    }

    val sceneImageBitmap: Bitmap? = remember(baseScene?.imageUri) {
        val uriStr = baseScene?.imageUri ?: return@remember null
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriStr))?.use {
                BitmapFactory.decodeStream(it)
            }
        }.getOrNull()
    }

    // Multitrack playback clock
    LaunchedEffect(isPlaying, totalDuration) {
        if (isPlaying) {
            var lastTick = System.currentTimeMillis()
            while (isPlaying) {
                delay(33L)
                val now = System.currentTimeMillis()
                val dt = (now - lastTick) / 1000f
                lastTick = now
                playheadSec += dt
                if (playheadSec >= totalDuration) {
                    playheadSec = 0f
                    isPlaying = false
                }
            }
        } else {
            audioController.stopVoice()
            audioController.stopBackgroundMusic()
            activeVoiceClipId = null
            activeMusicClipId = null
        }
    }

    // Sync Dialogue Audio clips with playhead
    LaunchedEffect(isPlaying, playheadSec, timeline.dialogueClips, timeline.dialogueTrackMuted) {
        if (!isPlaying || timeline.dialogueTrackMuted) {
            if (activeVoiceClipId != null) {
                audioController.stopVoice()
                activeVoiceClipId = null
            }
            return@LaunchedEffect
        }
        val activeClip = timeline.dialogueClips.firstOrNull {
            !it.muted && playheadSec >= it.startSec && playheadSec < it.endSec
        }
        if (activeClip != null && activeClip.id != activeVoiceClipId) {
            activeVoiceClipId = activeClip.id
            val offsetMs = (((playheadSec - activeClip.startSec) + activeClip.trimStartSec) * 1000f).toInt().coerceAtLeast(0)
            audioController.playVoice(
                pathOrUri = activeClip.audioPath,
                volume = (activeClip.volume * project.voiceVolume).coerceIn(0f, 1f),
                startOffsetMs = offsetMs
            )
        } else if (activeClip == null && activeVoiceClipId != null) {
            audioController.stopVoice()
            activeVoiceClipId = null
        } else if (activeClip != null) {
            audioController.updateVoiceVolume((activeClip.volume * project.voiceVolume).coerceIn(0f, 1f))
        }
    }

    // Sync Background Music clips + fade-in/fade-out envelopes with playhead
    LaunchedEffect(isPlaying, playheadSec, timeline.musicClips, timeline.musicTrackMuted, project.bgMusicVolume) {
        if (!isPlaying || timeline.musicTrackMuted) {
            if (activeMusicClipId != null) {
                audioController.stopBackgroundMusic()
                activeMusicClipId = null
            }
            return@LaunchedEffect
        }
        val activeClip = timeline.musicClips.firstOrNull {
            !it.muted && it.preset != BgMusicPreset.NONE && playheadSec >= it.startSec && playheadSec < it.endSec
        }
        if (activeClip != null) {
            val vol = computeMusicClipVolume(activeClip, playheadSec, project.bgMusicVolume.coerceAtLeast(0.5f))
            if (activeClip.id != activeMusicClipId) {
                activeMusicClipId = activeClip.id
                audioController.playBackgroundMusic(
                    preset = activeClip.preset,
                    customUri = activeClip.customUri,
                    volume = vol.coerceAtLeast(0.01f),
                    loop = activeClip.loop
                )
            } else {
                audioController.updateBgmVolume(vol)
            }
        } else if (activeMusicClipId != null) {
            audioController.stopBackgroundMusic()
            activeMusicClipId = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioController.stopVoice()
            audioController.stopBackgroundMusic()
        }
    }

    val dialogueFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onAddDialogueFromUri(uri.toString(), playheadSec)
            showAddSheet = false
        }
    }

    val musicFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val newClip = MusicClip(
                label = "নিজস্ব মিউজিক",
                preset = BgMusicPreset.CUSTOM,
                customUri = uri.toString(),
                startSec = playheadSec,
                durationSec = 8f,
                volume = 0.35f,
                fadeInSec = 0.5f,
                fadeOutSec = 0.8f,
                loop = true
            )
            onUpdateTimeline(timeline.copy(musicClips = timeline.musicClips + newClip), true)
            selection = TimelineClipSelection.Music(newClip.id)
            showAddSheet = false
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecordDialogue()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioTopBar(
            title = "মাল্টিট্র্যাক টাইমলাইন",
            subtitle = "${"%.1f".format(totalDuration)}s • ${timeline.totalClipsCount}টি ক্লিপ",
            onBack = {
                isPlaying = false
                onBack()
            },
            actions = {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.testTag("timeline_undo_btn")
                ) {
                    Icon(
                        Icons.Rounded.Undo,
                        contentDescription = "পূর্বাবস্থায় ফিরুন",
                        tint = if (canUndo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier.testTag("timeline_redo_btn")
                ) {
                    Icon(
                        Icons.Rounded.Redo,
                        contentDescription = "পুনরায় করুন",
                        tint = if (canRedo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
                IconButton(
                    onClick = { onUpdateTimeline(timeline.copy(snapToGrid = !timeline.snapToGrid), false) },
                    modifier = Modifier.testTag("timeline_snap_btn")
                ) {
                    Icon(
                        if (timeline.snapToGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                        contentDescription = "গ্রিড স্ন্যাপ",
                        tint = if (timeline.snapToGrid) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleVisualMode,
                    modifier = Modifier.testTag("timeline_toggle_3d_btn")
                ) {
                    Icon(
                        Icons.Rounded.ViewInAr,
                        contentDescription = "2D / 3D বদলান",
                        tint = if (project.visualMode == VisualMode.MODE_3D) StudioAmber else StudioCyan
                    )
                }
            }
        )

        // 1. Live Canvas Preview Player driven by timeline animation clips
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
                .background(Color(0xFF06070B))
                .padding(vertical = 6.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (animatedScene != null) {
                val sceneProgress = ((playheadSec - sceneStarts.getOrElse(activeSceneIdx) { 0f }) /
                    animatedScene.durationSec.toFloat().coerceAtLeast(0.5f)).coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .aspectRatio(project.aspectRatio.ratio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                ) {
                    drawIntoCanvas { c ->
                        val nc: AndroidCanvas = c.nativeCanvas
                        if (project.visualMode == VisualMode.MODE_3D) {
                            SceneRenderer3D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = animatedScene,
                                progress = sceneProgress,
                                timeSec = playheadSec,
                                uploadedBitmap = sceneImageBitmap,
                                showSubtitle = animatedScene.showSubtitle,
                                subtitleSizeSp = project.subtitleSizeSp,
                                density = density * 0.65f
                            )
                        } else {
                            SceneRenderer2D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = animatedScene,
                                progress = sceneProgress,
                                timeSec = playheadSec,
                                uploadedBitmap = sceneImageBitmap,
                                showSubtitle = animatedScene.showSubtitle,
                                subtitleSizeSp = project.subtitleSizeSp,
                                density = density * 0.65f
                            )
                        }
                    }
                }
            }
            StudioPillBadge(
                text = "${"%.1f".format(playheadSec)}s / ${"%.1f".format(totalDuration)}s",
                color = StudioCyan,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
            )
            if (isRecording) {
                StudioPillBadge(
                    text = "রেকর্ডিং ${recordingElapsedSec}s",
                    color = StudioError,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                )
            }
        }

        // 2. Transport & Edit Toolbar
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        isPlaying = false
                        playheadSec = 0f
                    }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "শুরুতে যান", tint = Color.White)
                    }
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.testTag("timeline_play_pause")
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "বিরতি" else "চালান",
                            tint = StudioCyan,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val updated = splitSelectedClip(timeline, selection, playheadSec)
                            if (updated != null) {
                                onUpdateTimeline(updated, true)
                            }
                        },
                        enabled = selection !is TimelineClipSelection.None,
                        modifier = Modifier.testTag("timeline_split_btn")
                    ) {
                        Icon(
                            Icons.Rounded.ContentCut,
                            contentDescription = "প্লেহেডে ভাগ করুন",
                            tint = if (selection !is TimelineClipSelection.None) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = {
                            val dupRes = duplicateSelectedClip(timeline, selection)
                            if (dupRes != null) {
                                onUpdateTimeline(dupRes.first, true)
                                selection = dupRes.second
                            }
                        },
                        enabled = selection !is TimelineClipSelection.None,
                        modifier = Modifier.testTag("timeline_duplicate_btn")
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "কপি করুন",
                            tint = if (selection !is TimelineClipSelection.None) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = {
                            val updated = deleteSelectedClip(timeline, selection)
                            if (updated != null) {
                                onUpdateTimeline(updated, true)
                                selection = TimelineClipSelection.None
                            }
                        },
                        enabled = selection !is TimelineClipSelection.None,
                        modifier = Modifier.testTag("timeline_delete_btn")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "মুছুন",
                            tint = if (selection !is TimelineClipSelection.None) StudioError else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { dpPerSec = (dpPerSec - 12f).coerceAtLeast(22f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "জুম আউট", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { dpPerSec = (dpPerSec + 12f).coerceAtMost(96f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "জুম ইন", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(
                        onClick = { showAddSheet = true },
                        modifier = Modifier.testTag("timeline_add_clip_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "ক্লিপ যোগ করুন", tint = StudioCyan)
                    }
                }
            }
        }

        // 3. Interactive 4-Track Timeline Canvas
        MultitrackTimelineView(
            scenes = project.scenes,
            timeline = timeline,
            totalDurationSec = totalDuration,
            playheadSec = playheadSec,
            dpPerSec = dpPerSec,
            selection = selection,
            waveformCache = waveformCache,
            onSeek = {
                isPlaying = false
                playheadSec = it
            },
            onSelectScene = {},
            onSelectClip = { selection = it },
            onUpdateCharacterClip = { updatedClip, recordHistory ->
                val list = timeline.characterClips.map { if (it.id == updatedClip.id) updatedClip else it }
                onUpdateTimeline(timeline.copy(characterClips = list), recordHistory)
            },
            onUpdateDialogueClip = { updatedClip, recordHistory ->
                val list = timeline.dialogueClips.map { if (it.id == updatedClip.id) updatedClip else it }
                onUpdateTimeline(timeline.copy(dialogueClips = list), recordHistory)
            },
            onUpdateMusicClip = { updatedClip, recordHistory ->
                val list = timeline.musicClips.map { if (it.id == updatedClip.id) updatedClip else it }
                onUpdateTimeline(timeline.copy(musicClips = list), recordHistory)
            },
            onToggleTrackMuteOrHide = { type ->
                val next = when (type) {
                    TimelineTrackType.CHARACTER_ANIM -> timeline.copy(charTrackHidden = !timeline.charTrackHidden)
                    TimelineTrackType.DIALOGUE_AUDIO -> timeline.copy(dialogueTrackMuted = !timeline.dialogueTrackMuted)
                    TimelineTrackType.MUSIC -> timeline.copy(musicTrackMuted = !timeline.musicTrackMuted)
                }
                onUpdateTimeline(next, true)
            },
            onToggleTrackLock = { type ->
                val next = when (type) {
                    TimelineTrackType.CHARACTER_ANIM -> timeline.copy(charTrackLocked = !timeline.charTrackLocked)
                    TimelineTrackType.DIALOGUE_AUDIO -> timeline.copy(dialogueTrackLocked = !timeline.dialogueTrackLocked)
                    TimelineTrackType.MUSIC -> timeline.copy(musicTrackLocked = !timeline.musicTrackLocked)
                }
                onUpdateTimeline(next, false)
            },
            onQuickAddTrack = { trackType ->
                addSheetInitialTrack = trackType
                showAddSheet = true
            }
        )

        // 4. Contextual Bottom Clip Inspector
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (val sel = selection) {
                    TimelineClipSelection.None -> {
                        Text(
                            "ক্লিপ নির্বাচন করে সাজান বা নতুন ক্লিপ যোগ করুন",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            "যেকোনো ক্লিপে ট্যাপ করুন, ড্র্যাগ করে সরান এবং দুই প্রান্তের হ্যান্ডেল দিয়ে দৈর্ঘ্য ছোট-বড় করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    addSheetInitialTrack = TimelineTrackType.CHARACTER_ANIM
                                    showAddSheet = true
                                },
                                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.5f)),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("quick_add_char_clip")
                            ) {
                                Icon(Icons.Rounded.DirectionsRun, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("+ অ্যানিমেশন", color = StudioViolet)
                            }
                            OutlinedButton(
                                onClick = {
                                    addSheetInitialTrack = TimelineTrackType.DIALOGUE_AUDIO
                                    showAddSheet = true
                                },
                                border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.5f)),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("quick_add_dlg_clip")
                            ) {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("+ সংলাপ / ভয়েস", color = StudioSuccess)
                            }
                            OutlinedButton(
                                onClick = {
                                    addSheetInitialTrack = TimelineTrackType.MUSIC
                                    showAddSheet = true
                                },
                                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.5f)),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("quick_add_music_clip")
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("+ মিউজিক", color = StudioAmber)
                            }
                        }
                    }

                    is TimelineClipSelection.Character -> {
                        val clip = timeline.characterClips.firstOrNull { it.id == sel.clipId }
                        if (clip != null) {
                            CharacterClipInspector(
                                clip = clip,
                                availableCharacters = availableCharacters.map { it.id to it.name },
                                maxStartSec = (totalDuration + 6f).coerceAtLeast(15f),
                                onUpdate = { updated ->
                                    onUpdateTimeline(
                                        timeline.copy(
                                            characterClips = timeline.characterClips.map { if (it.id == updated.id) updated else it }
                                        ),
                                        true
                                    )
                                }
                            )
                        }
                    }

                    is TimelineClipSelection.Dialogue -> {
                        val clip = timeline.dialogueClips.firstOrNull { it.id == sel.clipId }
                        if (clip != null) {
                            DialogueClipInspector(
                                clip = clip,
                                maxStartSec = (totalDuration + 6f).coerceAtLeast(15f),
                                onPreview = {
                                    isPlaying = false
                                    audioController.playVoice(
                                        clip.audioPath,
                                        (clip.volume * project.voiceVolume).coerceIn(0f, 1f),
                                        (clip.trimStartSec * 1000f).toInt()
                                    )
                                },
                                onUpdate = { updated ->
                                    onUpdateTimeline(
                                        timeline.copy(
                                            dialogueClips = timeline.dialogueClips.map { if (it.id == updated.id) updated else it }
                                        ),
                                        true
                                    )
                                }
                            )
                        }
                    }

                    is TimelineClipSelection.Music -> {
                        val clip = timeline.musicClips.firstOrNull { it.id == sel.clipId }
                        if (clip != null) {
                            MusicClipInspector(
                                clip = clip,
                                maxStartSec = (totalDuration + 6f).coerceAtLeast(15f),
                                onPickCustomAudio = { musicFilePicker.launch("audio/*") },
                                onPreview = {
                                    isPlaying = false
                                    audioController.playBackgroundMusic(clip.preset, clip.customUri, clip.volume, clip.loop)
                                },
                                onStopPreview = { audioController.stopBackgroundMusic() },
                                onUpdate = { updated ->
                                    onUpdateTimeline(
                                        timeline.copy(
                                            musicClips = timeline.musicClips.map { if (it.id == updated.id) updated else it }
                                        ),
                                        true
                                    )
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "নতুন ক্লিপ যোগ করুন (${"%.1f".format(playheadSec)}s)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )

                // Track type selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimelineTrackType.entries.forEach { t ->
                        StudioChipOption(
                            label = t.labelBn,
                            selected = addSheetInitialTrack == t,
                            accentColor = when (t) {
                                TimelineTrackType.CHARACTER_ANIM -> StudioViolet
                                TimelineTrackType.DIALOGUE_AUDIO -> StudioSuccess
                                TimelineTrackType.MUSIC -> StudioAmber
                            },
                            onClick = { addSheetInitialTrack = t },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                when (addSheetInitialTrack) {
                    TimelineTrackType.CHARACTER_ANIM -> {
                        val firstChar = availableCharacters.firstOrNull()
                        Text("যেকোনো চরিত্রের অ্যাকশন বেছে নিন:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CharacterAction.entries.forEach { act ->
                                Button(
                                    onClick = {
                                        val newClip = CharacterAnimClip(
                                            characterId = firstChar?.id ?: UUID.randomUUID().toString(),
                                            characterName = firstChar?.name ?: "প্রধান চরিত্র",
                                            sceneId = baseScene?.id ?: "",
                                            startSec = playheadSec,
                                            durationSec = 3.5f,
                                            action = act,
                                            emotion = baseScene?.emotion ?: EmotionType.CALM,
                                            colorHex = firstChar?.colorHex ?: "#A855F7"
                                        )
                                        onUpdateTimeline(timeline.copy(characterClips = timeline.characterClips + newClip), true)
                                        selection = TimelineClipSelection.Character(newClip.id)
                                        showAddSheet = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet.copy(alpha = 0.22f), contentColor = Color.White),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(act.labelBn)
                                }
                            }
                        }
                    }

                    TimelineTrackType.DIALOGUE_AUDIO -> {
                        Button(
                            onClick = {
                                baseScene?.let { onGenerateVoiceForScene(it.id, playheadSec) }
                                showAddSheet = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSuccess, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("দৃশ্য ${baseScene?.order ?: 1}-এর বাংলা TTS সংলাপ তৈরি")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (isRecording) {
                                        onStopRecordDialogue(playheadSec)
                                        showAddSheet = false
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onStartRecordDialogue()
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
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRecording) "থামান (${recordingElapsedSec}s)" else "রেকর্ড")
                            }
                            OutlinedButton(
                                onClick = { dialogueFilePicker.launch("audio/*") },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("অডিও ফাইল")
                            }
                        }
                    }

                    TimelineTrackType.MUSIC -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BgMusicPreset.entries.filter { it != BgMusicPreset.NONE }.forEach { preset ->
                                StudioChipOption(
                                    label = preset.labelBn,
                                    selected = false,
                                    accentColor = StudioAmber,
                                    onClick = {
                                        if (preset == BgMusicPreset.CUSTOM) {
                                            musicFilePicker.launch("audio/*")
                                        } else {
                                            val newClip = MusicClip(
                                                label = preset.labelBn,
                                                preset = preset,
                                                startSec = playheadSec,
                                                durationSec = (totalDuration - playheadSec).coerceIn(4f, 15f),
                                                volume = 0.3f,
                                                fadeInSec = 0.5f,
                                                fadeOutSec = 0.8f,
                                                loop = true
                                            )
                                            onUpdateTimeline(timeline.copy(musicClips = timeline.musicClips + newClip), true)
                                            selection = TimelineClipSelection.Music(newClip.id)
                                            showAddSheet = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharacterClipInspector(
    clip: CharacterAnimClip,
    availableCharacters: List<Pair<String, String>>,
    maxStartSec: Float,
    onUpdate: (CharacterAnimClip) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("চরিত্র অ্যানিমেশন: ${clip.characterName}", style = MaterialTheme.typography.titleSmall, color = Color.White)
        StudioPillBadge(text = "${"%.1f".format(clip.startSec)}s → ${"%.1f".format(clip.endSec)}s", color = StudioViolet)
    }

    if (availableCharacters.size > 1) {
        Text("চরিত্র বদলান", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            availableCharacters.forEach { (id, name) ->
                StudioChipOption(
                    label = name,
                    selected = clip.characterName.equals(name, ignoreCase = true),
                    accentColor = StudioViolet,
                    onClick = { onUpdate(clip.copy(characterId = id, characterName = name)) }
                )
            }
        }
    }

    Text("অ্যানিমেশন অ্যাকশন", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CharacterAction.entries.forEach { act ->
            StudioChipOption(
                label = act.labelBn,
                selected = clip.action == act,
                accentColor = StudioViolet,
                onClick = { onUpdate(clip.copy(action = act)) }
            )
        }
    }

    Text("মুখের ভাব (আবেগ)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EmotionType.entries.forEach { em ->
            StudioChipOption(
                label = em.labelBn,
                selected = clip.emotion == em,
                accentColor = em.color,
                onClick = { onUpdate(clip.copy(emotion = em)) }
            )
        }
    }

    Text("শুরু: ${"%.1f".format(clip.startSec)}s  •  দৈর্ঘ্য: ${"%.1f".format(clip.durationSec)}s", style = MaterialTheme.typography.labelMedium)
    Slider(
        value = clip.startSec.coerceIn(0f, maxStartSec),
        onValueChange = { onUpdate(clip.copy(startSec = (it * 2f).roundToInt() / 2f)) },
        valueRange = 0f..maxStartSec
    )
    Slider(
        value = clip.durationSec.coerceIn(0.5f, 20f),
        onValueChange = { onUpdate(clip.copy(durationSec = (it * 2f).roundToInt() / 2f)) },
        valueRange = 0.5f..20f
    )
}

@Composable
private fun DialogueClipInspector(
    clip: DialogueAudioClip,
    maxStartSec: Float,
    onPreview: () -> Unit,
    onUpdate: (DialogueAudioClip) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("সংলাপ অডিও ক্লিপ", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreview) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "শুনুন", tint = StudioSuccess)
            }
            IconButton(onClick = { onUpdate(clip.copy(muted = !clip.muted)) }) {
                Icon(
                    if (clip.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = "মিউট",
                    tint = if (clip.muted) StudioError else StudioSuccess
                )
            }
        }
    }

    OutlinedTextField(
        value = clip.label,
        onValueChange = { onUpdate(clip.copy(label = it)) },
        label = { Text("ক্লিপের নাম / বক্তা") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Text("ভলিউম: ${(clip.volume * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
    Slider(
        value = clip.volume.let { if (it.isFinite()) it else 1f }.coerceIn(0f, 1f),
        onValueChange = { onUpdate(clip.copy(volume = it)) },
        valueRange = 0f..1f
    )

    Text("শুরু: ${"%.1f".format(clip.startSec)}s  •  দৈর্ঘ্য: ${"%.1f".format(clip.durationSec)}s  •  ট্রিম: ${"%.1f".format(clip.trimStartSec)}s", style = MaterialTheme.typography.labelMedium)
    Slider(
        value = clip.startSec.coerceIn(0f, maxStartSec),
        onValueChange = { onUpdate(clip.copy(startSec = (it * 2f).roundToInt() / 2f)) },
        valueRange = 0f..maxStartSec
    )
    Slider(
        value = clip.durationSec.coerceIn(0.5f, 20f),
        onValueChange = { onUpdate(clip.copy(durationSec = (it * 2f).roundToInt() / 2f)) },
        valueRange = 0.5f..20f
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusicClipInspector(
    clip: MusicClip,
    maxStartSec: Float,
    onPickCustomAudio: () -> Unit,
    onPreview: () -> Unit,
    onStopPreview: () -> Unit,
    onUpdate: (MusicClip) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("ব্যাকগ্রাউন্ড মিউজিক ক্লিপ", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreview) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "সুর শুনুন", tint = StudioAmber)
            }
            IconButton(onClick = onStopPreview) {
                Icon(Icons.Rounded.Stop, contentDescription = "থামান", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onUpdate(clip.copy(muted = !clip.muted)) }) {
                Icon(
                    if (clip.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = "মিউট",
                    tint = if (clip.muted) StudioError else StudioAmber
                )
            }
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BgMusicPreset.entries.filter { it != BgMusicPreset.NONE }.forEach { preset ->
            StudioChipOption(
                label = preset.labelBn,
                selected = clip.preset == preset,
                accentColor = StudioAmber,
                onClick = {
                    if (preset == BgMusicPreset.CUSTOM) onPickCustomAudio()
                    else onUpdate(clip.copy(preset = preset, label = preset.labelBn))
                }
            )
        }
    }

    Text("ভলিউম: ${(clip.volume * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
    Slider(
        value = clip.volume.let { if (it.isFinite()) it else 0.28f }.coerceIn(0f, 1f),
        onValueChange = { onUpdate(clip.copy(volume = it)) },
        valueRange = 0f..1f
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text("ফেড ইন: ${"%.1f".format(clip.fadeInSec)}s", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = clip.fadeInSec.let { if (it.isFinite()) it else 0.5f }.coerceIn(0f, 3f),
                onValueChange = { onUpdate(clip.copy(fadeInSec = it)) },
                valueRange = 0f..3f
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("ফেড আউট: ${"%.1f".format(clip.fadeOutSec)}s", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = clip.fadeOutSec.let { if (it.isFinite()) it else 0.8f }.coerceIn(0f, 3f),
                onValueChange = { onUpdate(clip.copy(fadeOutSec = it)) },
                valueRange = 0f..3f
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("লুপ (বারবার বাজবে)", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = clip.loop, onCheckedChange = { onUpdate(clip.copy(loop = it)) })
    }

    Text("শুরু: ${"%.1f".format(clip.startSec)}s  •  দৈর্ঘ্য: ${"%.1f".format(clip.durationSec)}s", style = MaterialTheme.typography.labelMedium)
    Slider(
        value = clip.startSec.coerceIn(0f, maxStartSec),
        onValueChange = { onUpdate(clip.copy(startSec = (it * 2f).roundToInt() / 2f)) },
        valueRange = 0f..maxStartSec
    )
    Slider(
        value = clip.durationSec.coerceIn(0.5f, 60f),
        onValueChange = { onUpdate(clip.copy(durationSec = (it * 2f).roundToInt() / 2f)) },
        valueRange = 0.5f..60f
    )
}

private fun splitSelectedClip(
    timeline: TimelineState,
    selection: TimelineClipSelection,
    playheadSec: Float
): TimelineState? {
    return when (selection) {
        TimelineClipSelection.None -> null
        is TimelineClipSelection.Character -> {
            val clip = timeline.characterClips.firstOrNull { it.id == selection.clipId } ?: return null
            if (playheadSec <= clip.startSec + 0.3f || playheadSec >= clip.endSec - 0.3f) return null
            val first = clip.copy(durationSec = playheadSec - clip.startSec)
            val second = clip.copy(
                id = UUID.randomUUID().toString(),
                startSec = playheadSec,
                durationSec = clip.endSec - playheadSec
            )
            timeline.copy(characterClips = timeline.characterClips.flatMap { if (it.id == clip.id) listOf(first, second) else listOf(it) })
        }
        is TimelineClipSelection.Dialogue -> {
            val clip = timeline.dialogueClips.firstOrNull { it.id == selection.clipId } ?: return null
            if (playheadSec <= clip.startSec + 0.3f || playheadSec >= clip.endSec - 0.3f) return null
            val splitOffset = playheadSec - clip.startSec
            val first = clip.copy(durationSec = splitOffset)
            val second = clip.copy(
                id = UUID.randomUUID().toString(),
                startSec = playheadSec,
                durationSec = clip.endSec - playheadSec,
                trimStartSec = clip.trimStartSec + splitOffset
            )
            timeline.copy(dialogueClips = timeline.dialogueClips.flatMap { if (it.id == clip.id) listOf(first, second) else listOf(it) })
        }
        is TimelineClipSelection.Music -> {
            val clip = timeline.musicClips.firstOrNull { it.id == selection.clipId } ?: return null
            if (playheadSec <= clip.startSec + 0.3f || playheadSec >= clip.endSec - 0.3f) return null
            val first = clip.copy(durationSec = playheadSec - clip.startSec, fadeOutSec = 0.2f)
            val second = clip.copy(
                id = UUID.randomUUID().toString(),
                startSec = playheadSec,
                durationSec = clip.endSec - playheadSec,
                fadeInSec = 0.2f
            )
            timeline.copy(musicClips = timeline.musicClips.flatMap { if (it.id == clip.id) listOf(first, second) else listOf(it) })
        }
    }
}

private fun duplicateSelectedClip(
    timeline: TimelineState,
    selection: TimelineClipSelection
): Pair<TimelineState, TimelineClipSelection>? {
    return when (selection) {
        TimelineClipSelection.None -> null
        is TimelineClipSelection.Character -> {
            val clip = timeline.characterClips.firstOrNull { it.id == selection.clipId } ?: return null
            val copy = clip.copy(id = UUID.randomUUID().toString(), startSec = clip.endSec)
            timeline.copy(characterClips = timeline.characterClips + copy) to TimelineClipSelection.Character(copy.id)
        }
        is TimelineClipSelection.Dialogue -> {
            val clip = timeline.dialogueClips.firstOrNull { it.id == selection.clipId } ?: return null
            val copy = clip.copy(id = UUID.randomUUID().toString(), startSec = clip.endSec)
            timeline.copy(dialogueClips = timeline.dialogueClips + copy) to TimelineClipSelection.Dialogue(copy.id)
        }
        is TimelineClipSelection.Music -> {
            val clip = timeline.musicClips.firstOrNull { it.id == selection.clipId } ?: return null
            val copy = clip.copy(id = UUID.randomUUID().toString(), startSec = clip.endSec)
            timeline.copy(musicClips = timeline.musicClips + copy) to TimelineClipSelection.Music(copy.id)
        }
    }
}

private fun deleteSelectedClip(
    timeline: TimelineState,
    selection: TimelineClipSelection
): TimelineState? {
    return when (selection) {
        TimelineClipSelection.None -> null
        is TimelineClipSelection.Character ->
            timeline.copy(characterClips = timeline.characterClips.filterNot { it.id == selection.clipId })
        is TimelineClipSelection.Dialogue ->
            timeline.copy(dialogueClips = timeline.dialogueClips.filterNot { it.id == selection.clipId })
        is TimelineClipSelection.Music ->
            timeline.copy(musicClips = timeline.musicClips.filterNot { it.id == selection.clipId })
    }
}
