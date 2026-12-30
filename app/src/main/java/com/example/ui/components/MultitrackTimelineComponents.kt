package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CharacterAnimClip
import com.example.data.model.DialogueAudioClip
import com.example.data.model.MusicClip
import com.example.data.model.SceneSpec
import com.example.data.model.StudioJsonCodec
import com.example.data.model.TimelineState
import com.example.data.model.TimelineTrackType
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sin

sealed interface TimelineClipSelection {
    data object None : TimelineClipSelection
    data class Character(val clipId: String) : TimelineClipSelection
    data class Dialogue(val clipId: String) : TimelineClipSelection
    data class Music(val clipId: String) : TimelineClipSelection
}

private val HEADER_WIDTH = 74.dp
private val RULER_HEIGHT = 28.dp
private val SCENE_ROW_HEIGHT = 44.dp
private val TRACK_ROW_HEIGHT = 56.dp
private val ROW_GAP = 6.dp
private val MIN_CLIP_SEC = 0.5f

private fun snapTime(sec: Float, enabled: Boolean): Float =
    if (enabled) ((sec * 2f).roundToInt() / 2f).coerceAtLeast(0f) else sec.coerceAtLeast(0f)

private fun fallbackWavePeaks(seed: String, count: Int): List<Float> {
    val hash = abs(seed.hashCode())
    return List(count) { i ->
        val a = sin((i + hash % 17) * 0.72f) * 0.5f + 0.5f
        val b = sin((i * 1.9f + hash % 11) * 0.45f) * 0.5f + 0.5f
        (0.22f + (a * 0.48f + b * 0.30f)).coerceIn(0.18f, 0.96f)
    }
}

@Composable
fun MultitrackTimelineView(
    scenes: List<SceneSpec>,
    timeline: TimelineState,
    totalDurationSec: Float,
    playheadSec: Float,
    dpPerSec: Float,
    selection: TimelineClipSelection,
    waveformCache: Map<String, List<Float>>,
    onSeek: (Float) -> Unit,
    onSelectScene: (Int) -> Unit,
    onSelectClip: (TimelineClipSelection) -> Unit,
    onUpdateCharacterClip: (CharacterAnimClip, Boolean) -> Unit,
    onUpdateDialogueClip: (DialogueAudioClip, Boolean) -> Unit,
    onUpdateMusicClip: (MusicClip, Boolean) -> Unit,
    onToggleTrackMuteOrHide: (TimelineTrackType) -> Unit,
    onToggleTrackLock: (TimelineTrackType) -> Unit,
    onQuickAddTrack: (TimelineTrackType) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val hScroll = rememberScrollState()
    val displayDuration = remember(totalDurationSec) {
        (ceil(totalDurationSec.toDouble()).toFloat() + 4f).coerceAtLeast(12f)
    }
    val pxPerSec = with(density) { dpPerSec.dp.toPx() }
    val trackWidthDp: Dp = (displayDuration * dpPerSec).dp
    val sceneStarts = remember(scenes) {
        var acc = 0f
        scenes.map { s ->
            val st = acc
            acc += s.durationSec.toFloat()
            st
        }
    }
    val currentPlayhead by rememberUpdatedState(playheadSec)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val snapEnabled by rememberUpdatedState(timeline.snapToGrid)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Left fixed track header column
            Column(
                modifier = Modifier
                    .width(HEADER_WIDTH)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(bottom = 8.dp)
            ) {
                // Ruler corner badge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(RULER_HEIGHT)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = if (timeline.snapToGrid) "স্ন্যাপ 0.5s" else "ফ্রি মুভ",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (timeline.snapToGrid) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                // Scene header
                TrackHeaderRow(
                    title = "দৃশ্য",
                    icon = Icons.Rounded.Movie,
                    accent = StudioCyan,
                    height = SCENE_ROW_HEIGHT,
                    muted = false,
                    locked = false,
                    showControls = false,
                    onToggleMute = {},
                    onToggleLock = {}
                )
                Spacer(Modifier.height(ROW_GAP))

                // Character animation track header
                TrackHeaderRow(
                    title = "চরিত্র",
                    icon = Icons.Rounded.DirectionsRun,
                    accent = StudioViolet,
                    height = TRACK_ROW_HEIGHT,
                    muted = timeline.charTrackHidden,
                    locked = timeline.charTrackLocked,
                    isVisibilityToggle = true,
                    onToggleMute = { onToggleTrackMuteOrHide(TimelineTrackType.CHARACTER_ANIM) },
                    onToggleLock = { onToggleTrackLock(TimelineTrackType.CHARACTER_ANIM) }
                )
                Spacer(Modifier.height(ROW_GAP))

                // Dialogue audio track header
                TrackHeaderRow(
                    title = "সংলাপ",
                    icon = Icons.Rounded.RecordVoiceOver,
                    accent = StudioSuccess,
                    height = TRACK_ROW_HEIGHT,
                    muted = timeline.dialogueTrackMuted,
                    locked = timeline.dialogueTrackLocked,
                    onToggleMute = { onToggleTrackMuteOrHide(TimelineTrackType.DIALOGUE_AUDIO) },
                    onToggleLock = { onToggleTrackLock(TimelineTrackType.DIALOGUE_AUDIO) }
                )
                Spacer(Modifier.height(ROW_GAP))

                // Music track header
                TrackHeaderRow(
                    title = "মিউজিক",
                    icon = Icons.Rounded.MusicNote,
                    accent = StudioAmber,
                    height = TRACK_ROW_HEIGHT,
                    muted = timeline.musicTrackMuted,
                    locked = timeline.musicTrackLocked,
                    onToggleMute = { onToggleTrackMuteOrHide(TimelineTrackType.MUSIC) },
                    onToggleLock = { onToggleTrackLock(TimelineTrackType.MUSIC) }
                )
            }

            // Right horizontally scrollable timeline grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(hScroll)
            ) {
                Box(
                    modifier = Modifier
                        .width(trackWidthDp)
                        .padding(bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 0. Interactive Time Ruler
                        TimeRulerBar(
                            durationSec = displayDuration,
                            dpPerSec = dpPerSec,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(RULER_HEIGHT)
                                .pointerInput(pxPerSec, displayDuration) {
                                    detectTapGestures { offset ->
                                        val sec = (offset.x / pxPerSec).coerceIn(0f, totalDurationSec)
                                        currentOnSeek(sec)
                                    }
                                }
                                .pointerInput(pxPerSec, displayDuration) {
                                    detectHorizontalDragGestures { change, dragAmount ->
                                        change.consume()
                                        val deltaSec = dragAmount / pxPerSec
                                        val next = (currentPlayhead + deltaSec).coerceIn(0f, totalDurationSec)
                                        currentOnSeek(next)
                                    }
                                }
                                .testTag("timeline_ruler")
                        )

                        // 1. Scene Reference Track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(SCENE_ROW_HEIGHT)
                                .background(Color(0xFF0E111A))
                        ) {
                            scenes.forEachIndexed { idx, scene ->
                                val startDp = (sceneStarts[idx] * dpPerSec).dp
                                val widthDp = (scene.durationSec.toFloat() * dpPerSec).dp.coerceAtLeast(36.dp)
                                val isAtPlayhead = playheadSec >= sceneStarts[idx] &&
                                    playheadSec < sceneStarts[idx] + scene.durationSec.toFloat()
                                Box(
                                    modifier = Modifier
                                        .offset(x = startDp)
                                        .width(widthDp)
                                        .fillMaxHeight()
                                        .padding(horizontal = 1.5.dp, vertical = 3.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(scene.emotion.color.copy(alpha = if (isAtPlayhead) 0.34f else 0.16f))
                                        .border(
                                            width = if (isAtPlayhead) 1.5.dp else 1.dp,
                                            color = if (isAtPlayhead) StudioCyan else scene.emotion.color.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(7.dp)
                                        )
                                        .clickable {
                                            onSelectScene(idx)
                                            onSeek(sceneStarts[idx])
                                            onSelectClip(TimelineClipSelection.None)
                                        }
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "${scene.order}. ${scene.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(ROW_GAP))

                        // 2. Character Animation Track
                        TrackLaneBackground(
                            height = TRACK_ROW_HEIGHT,
                            displayDuration = displayDuration,
                            dpPerSec = dpPerSec,
                            accent = StudioViolet,
                            dimmed = timeline.charTrackHidden
                        ) {
                            if (timeline.characterClips.isEmpty()) {
                                EmptyTrackHint(
                                    label = "অ্যানিমেশন ক্লিপ যোগ করুন",
                                    accent = StudioViolet,
                                    onClick = { onQuickAddTrack(TimelineTrackType.CHARACTER_ANIM) }
                                )
                            } else {
                                timeline.characterClips.forEach { clip ->
                                    val isSelected = selection is TimelineClipSelection.Character &&
                                        selection.clipId == clip.id
                                    DraggableTimelineClip(
                                        clipId = clip.id,
                                        startSec = clip.startSec,
                                        durationSec = clip.durationSec,
                                        dpPerSec = dpPerSec,
                                        pxPerSec = pxPerSec,
                                        selected = isSelected,
                                        locked = timeline.charTrackLocked,
                                        snapToGrid = snapEnabled,
                                        baseColor = StudioJsonCodec.parseColorSafe(clip.colorHex, StudioViolet),
                                        accentBorder = StudioViolet,
                                        dimmed = timeline.charTrackHidden,
                                        testTag = "char_clip_${clip.id.take(6)}",
                                        onSelect = { onSelectClip(TimelineClipSelection.Character(clip.id)) },
                                        onCommitBounds = { newStart, newDur, recordHistory ->
                                            val snappedStart = snapTime(newStart, snapEnabled)
                                            val snappedDur = snapTime(newDur, snapEnabled).coerceAtLeast(MIN_CLIP_SEC)
                                            if (recordHistory && (snappedStart != clip.startSec || snappedDur != clip.durationSec)) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onUpdateCharacterClip(
                                                clip.copy(startSec = snappedStart, durationSec = snappedDur),
                                                recordHistory
                                            )
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(clip.emotion.color)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = clip.characterName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${clip.action.labelBn} • ${"%.1f".format(clip.durationSec)}s",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = Color.White.copy(alpha = 0.82f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(ROW_GAP))

                        // 3. Dialogue Audio Track
                        TrackLaneBackground(
                            height = TRACK_ROW_HEIGHT,
                            displayDuration = displayDuration,
                            dpPerSec = dpPerSec,
                            accent = StudioSuccess,
                            dimmed = timeline.dialogueTrackMuted
                        ) {
                            if (timeline.dialogueClips.isEmpty()) {
                                EmptyTrackHint(
                                    label = "সংলাপ / ভয়েস যোগ করুন",
                                    accent = StudioSuccess,
                                    onClick = { onQuickAddTrack(TimelineTrackType.DIALOGUE_AUDIO) }
                                )
                            } else {
                                timeline.dialogueClips.forEach { clip ->
                                    val isSelected = selection is TimelineClipSelection.Dialogue &&
                                        selection.clipId == clip.id
                                    val peaks = waveformCache[clip.audioPath]
                                        ?.takeIf { it.isNotEmpty() }
                                        ?: remember(clip.id) { fallbackWavePeaks(clip.id + clip.label, 36) }
                                    DraggableTimelineClip(
                                        clipId = clip.id,
                                        startSec = clip.startSec,
                                        durationSec = clip.durationSec,
                                        dpPerSec = dpPerSec,
                                        pxPerSec = pxPerSec,
                                        selected = isSelected,
                                        locked = timeline.dialogueTrackLocked,
                                        snapToGrid = snapEnabled,
                                        baseColor = StudioSuccess,
                                        accentBorder = StudioCyan,
                                        dimmed = timeline.dialogueTrackMuted || clip.muted,
                                        testTag = "dlg_clip_${clip.id.take(6)}",
                                        onSelect = { onSelectClip(TimelineClipSelection.Dialogue(clip.id)) },
                                        onCommitBounds = { newStart, newDur, recordHistory ->
                                            val snappedStart = snapTime(newStart, snapEnabled)
                                            val snappedDur = snapTime(newDur, snapEnabled).coerceAtLeast(MIN_CLIP_SEC)
                                            if (recordHistory && (snappedStart != clip.startSec || snappedDur != clip.durationSec)) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onUpdateDialogueClip(
                                                clip.copy(startSec = snappedStart, durationSec = snappedDur),
                                                recordHistory
                                            )
                                        }
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            ClipWaveformCanvas(
                                                peaks = peaks,
                                                color = if (clip.muted) Color.Gray else StudioSuccess.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 4.dp, vertical = 10.dp)
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (clip.muted) "মিউট • ${clip.label}" else clip.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${"%.1f".format(clip.durationSec)}s",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = Color.White.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(ROW_GAP))

                        // 4. Background Music Track
                        TrackLaneBackground(
                            height = TRACK_ROW_HEIGHT,
                            displayDuration = displayDuration,
                            dpPerSec = dpPerSec,
                            accent = StudioAmber,
                            dimmed = timeline.musicTrackMuted
                        ) {
                            if (timeline.musicClips.isEmpty()) {
                                EmptyTrackHint(
                                    label = "মিউজিক ক্লিপ যোগ করুন",
                                    accent = StudioAmber,
                                    onClick = { onQuickAddTrack(TimelineTrackType.MUSIC) }
                                )
                            } else {
                                timeline.musicClips.forEach { clip ->
                                    val isSelected = selection is TimelineClipSelection.Music &&
                                        selection.clipId == clip.id
                                    val cacheKey = clip.customUri ?: "bgm:${clip.preset.id}"
                                    val peaks = waveformCache[cacheKey]
                                        ?.takeIf { it.isNotEmpty() }
                                        ?: remember(clip.id, clip.preset) { fallbackWavePeaks(clip.preset.id + clip.id, 48) }
                                    DraggableTimelineClip(
                                        clipId = clip.id,
                                        startSec = clip.startSec,
                                        durationSec = clip.durationSec,
                                        dpPerSec = dpPerSec,
                                        pxPerSec = pxPerSec,
                                        selected = isSelected,
                                        locked = timeline.musicTrackLocked,
                                        snapToGrid = snapEnabled,
                                        baseColor = StudioAmber,
                                        accentBorder = StudioAmber,
                                        dimmed = timeline.musicTrackMuted || clip.muted,
                                        testTag = "mus_clip_${clip.id.take(6)}",
                                        onSelect = { onSelectClip(TimelineClipSelection.Music(clip.id)) },
                                        onCommitBounds = { newStart, newDur, recordHistory ->
                                            val snappedStart = snapTime(newStart, snapEnabled)
                                            val snappedDur = snapTime(newDur, snapEnabled).coerceAtLeast(MIN_CLIP_SEC)
                                            if (recordHistory && (snappedStart != clip.startSec || snappedDur != clip.durationSec)) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onUpdateMusicClip(
                                                clip.copy(startSec = snappedStart, durationSec = snappedDur),
                                                recordHistory
                                            )
                                        }
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            ClipWaveformCanvas(
                                                peaks = peaks,
                                                color = if (clip.muted) Color.Gray else StudioAmber.copy(alpha = 0.62f),
                                                fadeInFraction = (clip.fadeInSec / clip.durationSec.coerceAtLeast(0.5f)).coerceIn(0f, 0.45f),
                                                fadeOutFraction = (clip.fadeOutSec / clip.durationSec.coerceAtLeast(0.5f)).coerceIn(0f, 0.45f),
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 4.dp, vertical = 10.dp)
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (clip.muted) "মিউট • ${clip.label}" else clip.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${(clip.volume * 100).roundToInt()}%",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = Color.White.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Continuous Glowing Playhead Overlay
                    val playheadX = (playheadSec * dpPerSec).dp
                    Box(
                        modifier = Modifier
                            .offset(x = playheadX - 8.dp)
                            .width(16.dp)
                            .height(RULER_HEIGHT + SCENE_ROW_HEIGHT + TRACK_ROW_HEIGHT * 3 + ROW_GAP * 3 + 4.dp)
                            .pointerInput(pxPerSec, totalDurationSec) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val next = (currentPlayhead + dragAmount / pxPerSec).coerceIn(0f, totalDurationSec)
                                    currentOnSeek(next)
                                }
                            }
                    ) {
                        // Top handle pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 4.dp)
                                .size(width = 14.dp, height = 16.dp)
                                .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp, topStart = 3.dp, topEnd = 3.dp))
                                .background(StudioCyan)
                        )
                        // Vertical hairline
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 18.dp)
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(StudioCyan)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackHeaderRow(
    title: String,
    icon: ImageVector,
    accent: Color,
    height: Dp,
    muted: Boolean,
    locked: Boolean,
    showControls: Boolean = true,
    isVisibilityToggle: Boolean = false,
    onToggleMute: () -> Unit,
    onToggleLock: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
                maxLines = 1
            )
        }
        if (showControls) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onToggleMute() },
                    contentAlignment = Alignment.Center
                ) {
                    val toggleIcon = when {
                        isVisibilityToggle && muted -> Icons.Rounded.VisibilityOff
                        isVisibilityToggle -> Icons.Rounded.Visibility
                        muted -> Icons.Rounded.VolumeOff
                        else -> Icons.Rounded.VolumeUp
                    }
                    Icon(
                        imageVector = toggleIcon,
                        contentDescription = if (muted) "$title চালু করুন" else "$title মিউট করুন",
                        tint = if (muted) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onToggleLock() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (locked) "$title আনলক করুন" else "$title লক করুন",
                        tint = if (locked) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeRulerBar(
    durationSec: Float,
    dpPerSec: Float,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.outline
    val minorColor = MaterialTheme.colorScheme.outlineVariant
    val textColor = android.graphics.Color.parseColor("#9BA7C0")
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 24f
        }
    }
    Canvas(modifier = modifier.background(Color(0xFF10141F))) {
        val pxPerSec = size.width / durationSec.coerceAtLeast(1f)
        val totalInt = durationSec.toInt()
        val labelStep = if (dpPerSec < 30f) 4 else if (dpPerSec < 48f) 2 else 1
        paint.textSize = (size.height * 0.44f).coerceIn(18f, 26f)
        for (s in 0..totalInt) {
            val x = s * pxPerSec
            drawLine(
                color = lineColor,
                start = Offset(x, size.height * 0.42f),
                end = Offset(x, size.height),
                strokeWidth = 2f
            )
            if (s % labelStep == 0) {
                drawContext.canvas.nativeCanvas.drawText(
                    "${s}s",
                    x + 6f,
                    size.height * 0.56f,
                    paint
                )
            }
            if (s < totalInt && dpPerSec >= 34f) {
                val halfX = (s + 0.5f) * pxPerSec
                drawLine(
                    color = minorColor,
                    start = Offset(halfX, size.height * 0.72f),
                    end = Offset(halfX, size.height),
                    strokeWidth = 1f
                )
            }
        }
    }
}

@Composable
private fun TrackLaneBackground(
    height: Dp,
    displayDuration: Float,
    dpPerSec: Float,
    accent: Color,
    dimmed: Boolean,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(if (dimmed) Color(0xFF0A0C12) else accent.copy(alpha = 0.05f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pxPerSec = size.width / displayDuration.coerceAtLeast(1f)
            val totalInt = displayDuration.toInt()
            for (s in 0..totalInt) {
                val x = s * pxPerSec
                drawLine(
                    color = Color.White.copy(alpha = if (s % 2 == 0) 0.07f else 0.03f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
            }
        }
        content()
    }
}

@Composable
private fun EmptyTrackHint(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.height(44.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
            }
        }
    }
}

@Composable
private fun DraggableTimelineClip(
    clipId: String,
    startSec: Float,
    durationSec: Float,
    dpPerSec: Float,
    pxPerSec: Float,
    selected: Boolean,
    locked: Boolean,
    snapToGrid: Boolean,
    baseColor: Color,
    accentBorder: Color,
    dimmed: Boolean,
    testTag: String,
    onSelect: () -> Unit,
    onCommitBounds: (Float, Float, Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    var dragStartDelta by remember(clipId) { mutableFloatStateOf(0f) }
    var trimLeftDelta by remember(clipId) { mutableFloatStateOf(0f) }
    var trimRightDelta by remember(clipId) { mutableFloatStateOf(0f) }

    val latestStart by rememberUpdatedState(startSec)
    val latestDur by rememberUpdatedState(durationSec)
    val latestLocked by rememberUpdatedState(locked)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnCommit by rememberUpdatedState(onCommitBounds)

    val liveStart = (startSec + dragStartDelta + trimLeftDelta).coerceAtLeast(0f)
    val liveDuration = (durationSec - trimLeftDelta + trimRightDelta).coerceAtLeast(MIN_CLIP_SEC)

    val widthDp = (liveDuration * dpPerSec).dp.coerceAtLeast(36.dp)
    val offsetDp = (liveStart * dpPerSec).dp

    val fillAlpha = when {
        dimmed -> 0.14f
        selected -> 0.42f
        else -> 0.28f
    }

    Box(
        modifier = Modifier
            .offset(x = offsetDp)
            .width(widthDp)
            .fillMaxHeight()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(baseColor.copy(alpha = fillAlpha))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentBorder else baseColor.copy(alpha = if (dimmed) 0.25f else 0.72f),
                shape = RoundedCornerShape(10.dp)
            )
            .pointerInput(clipId, pxPerSec, locked) {
                detectTapGestures { latestOnSelect() }
            }
            .pointerInput(clipId, pxPerSec, locked, snapToGrid) {
                if (!locked && selected) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragStartDelta = 0f },
                        onDragCancel = { dragStartDelta = 0f },
                        onDragEnd = {
                            val nextStart = (latestStart + dragStartDelta).coerceAtLeast(0f)
                            dragStartDelta = 0f
                            latestOnCommit(nextStart, latestDur, true)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragStartDelta += dragAmount / pxPerSec
                        }
                    )
                }
            }
            .testTag(testTag)
    ) {
        content()

        // Left & Right Trim Handles when selected & unlocked
        if (selected && !latestLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(20.dp)
                    .fillMaxHeight()
                    .background(accentBorder.copy(alpha = 0.85f))
                    .pointerInput(clipId, pxPerSec) {
                        detectHorizontalDragGestures(
                            onDragStart = { trimLeftDelta = 0f },
                            onDragCancel = { trimLeftDelta = 0f },
                            onDragEnd = {
                                val clamped = trimLeftDelta.coerceIn(-latestStart, latestDur - MIN_CLIP_SEC)
                                val nextStart = (latestStart + clamped).coerceAtLeast(0f)
                                val nextDur = (latestDur - clamped).coerceAtLeast(MIN_CLIP_SEC)
                                trimLeftDelta = 0f
                                latestOnCommit(nextStart, nextDur, true)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                trimLeftDelta = (trimLeftDelta + dragAmount / pxPerSec)
                                    .coerceIn(-latestStart, latestDur - MIN_CLIP_SEC)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(20.dp)
                    .fillMaxHeight()
                    .background(accentBorder.copy(alpha = 0.85f))
                    .pointerInput(clipId, pxPerSec) {
                        detectHorizontalDragGestures(
                            onDragStart = { trimRightDelta = 0f },
                            onDragCancel = { trimRightDelta = 0f },
                            onDragEnd = {
                                val nextDur = (latestDur + trimRightDelta).coerceAtLeast(MIN_CLIP_SEC)
                                trimRightDelta = 0f
                                latestOnCommit(latestStart, nextDur, true)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                trimRightDelta = (trimRightDelta + dragAmount / pxPerSec)
                                    .coerceAtLeast(MIN_CLIP_SEC - latestDur)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                )
            }
        }
    }
}

@Composable
private fun ClipWaveformCanvas(
    peaks: List<Float>,
    color: Color,
    fadeInFraction: Float = 0f,
    fadeOutFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (peaks.isEmpty() || size.width <= 4f || size.height <= 4f) return@Canvas
        val barCount = peaks.size
        val stepX = size.width / barCount
        val barW = (stepX * 0.56f).coerceAtLeast(2f)
        val midY = size.height * 0.62f
        val maxH = size.height * 0.58f
        peaks.forEachIndexed { i, p ->
            val frac = i.toFloat() / barCount.coerceAtLeast(1)
            val envIn = if (fadeInFraction > 0.01f) (frac / fadeInFraction).coerceIn(0.15f, 1f) else 1f
            val envOut = if (fadeOutFraction > 0.01f) ((1f - frac) / fadeOutFraction).coerceIn(0.15f, 1f) else 1f
            val h = (p * maxH * minOf(envIn, envOut)).coerceAtLeast(3f)
            val x = i * stepX + (stepX - barW) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, midY - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
        // Subtle fade ramp triangle indicators
        if (fadeInFraction > 0.02f) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * fadeInFraction, 0f)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, Color.Black.copy(alpha = 0.25f))
        }
        if (fadeOutFraction > 0.02f) {
            val path = Path().apply {
                moveTo(size.width, 0f)
                lineTo(size.width * (1f - fadeOutFraction), 0f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path, Color.Black.copy(alpha = 0.25f))
        }
    }
}

/**
 * Compact 4-track overview embedded inside EditorScreen, with one tap to open
 * the full-screen interactive multitrack timeline editor.
 */
@Composable
fun MiniMultitrackStrip(
    scenes: List<SceneSpec>,
    timeline: TimelineState,
    totalDurationSec: Float,
    playheadSec: Float,
    onOpenFullEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpenFullEditor,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("open_multitrack_strip")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.DirectionsRun, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(16.dp))
                    Text(
                        text = "মাল্টিট্র্যাক টাইমলাইন (${timeline.characterClips.size} অ্যানি. • ${timeline.dialogueClips.size} সংলাপ • ${timeline.musicClips.size} মিউজিক)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("সম্পাদনা", style = MaterialTheme.typography.labelSmall, color = StudioCyan, fontWeight = FontWeight.Bold)
                    Icon(Icons.Rounded.OpenInFull, contentDescription = "মাল্টিট্র্যাক খুলুন", tint = StudioCyan, modifier = Modifier.size(14.dp))
                }
            }

            // Proportional 3-lane mini visualization
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0A0D14))
            ) {
                val dur = totalDurationSec.coerceAtLeast(1f)
                val laneH = (size.height - 6f) / 3f

                // Lane 1: Character animations
                timeline.characterClips.forEach { clip ->
                    val x = (clip.startSec / dur) * size.width
                    val w = ((clip.durationSec / dur) * size.width).coerceAtLeast(6f)
                    drawRoundRect(
                        color = if (timeline.charTrackHidden) Color.Gray.copy(alpha = 0.25f) else StudioViolet.copy(alpha = 0.85f),
                        topLeft = Offset(x, 2f),
                        size = Size(w - 2f, laneH - 2f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                // Lane 2: Dialogue audio
                timeline.dialogueClips.forEach { clip ->
                    val x = (clip.startSec / dur) * size.width
                    val w = ((clip.durationSec / dur) * size.width).coerceAtLeast(6f)
                    drawRoundRect(
                        color = if (timeline.dialogueTrackMuted || clip.muted) Color.Gray.copy(alpha = 0.25f) else StudioSuccess.copy(alpha = 0.85f),
                        topLeft = Offset(x, 2f + laneH + 2f),
                        size = Size(w - 2f, laneH - 2f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                // Lane 3: Background music
                timeline.musicClips.forEach { clip ->
                    val x = (clip.startSec / dur) * size.width
                    val w = ((clip.durationSec / dur) * size.width).coerceAtLeast(6f)
                    drawRoundRect(
                        color = if (timeline.musicTrackMuted || clip.muted) Color.Gray.copy(alpha = 0.25f) else StudioAmber.copy(alpha = 0.85f),
                        topLeft = Offset(x, 2f + (laneH + 2f) * 2f),
                        size = Size(w - 2f, laneH - 2f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                // Playhead indicator
                val px = ((playheadSec / dur) * size.width).coerceIn(0f, size.width)
                drawLine(
                    color = StudioCyan,
                    start = Offset(px, 0f),
                    end = Offset(px, size.height),
                    strokeWidth = 3f
                )
            }
        }
    }
}
