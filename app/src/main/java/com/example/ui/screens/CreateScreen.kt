package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.LocalAppLanguage
import com.example.core.localizedLabel
import com.example.core.text
import com.example.core.tr
import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioSegment
import com.example.data.model.BackgroundCategory
import com.example.data.model.BackgroundTheme
import com.example.data.model.CameraAngle
import com.example.data.model.CastCategory
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CreationMode
import com.example.data.model.EmotionType
import com.example.data.model.SceneSpec
import com.example.data.model.StudioStarterCast
import com.example.data.model.VisualMode
import com.example.core.BanglaDialect
import com.example.core.ModelConfig
import com.example.core.StoryAudienceMode
import com.example.ui.components.AiTopicPromptGeneratorCard
import com.example.ui.components.CharacterCastCard
import com.example.ui.components.CharacterPhotoCastCard
import com.example.ui.components.FreeAiModelSelectorRow
import com.example.ui.components.GramBanglaBackgroundPanel
import com.example.ui.components.LiveGenerationStatusPanel
import com.example.ui.components.LiveStudioStagePreview
import com.example.ui.components.StoryDirectorControlsCard
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.components.buildStudioPreviewScene
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.LiveStudioGenState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateScreen(
    initialMode: CreationMode,
    initialPrompt: String = "",
    customCharacters: List<CharacterBibleEntry> = emptyList(),
    liveGenState: LiveStudioGenState = LiveStudioGenState(),
    isRecording: Boolean,
    recordingElapsedSec: Int,
    recordingAmplitude: Float,
    recordedAudioPath: String?,
    recordedAudioDurationSec: Double,
    analyzedSegments: List<AudioSegment>,
    audioSummary: String,
    onBack: () -> Unit,
    onToggleAppLanguage: () -> Unit = {},
    onGeneratePrompt: (String, String, String, Int, AspectRatioOption, VisualMode, BackgroundTheme, List<CharacterBibleEntry>, Boolean) -> Unit,
    onEnhancePrompt: (String, List<CharacterBibleEntry>, String, String, VisualMode, BackgroundTheme, (String) -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    onSelectAiModel: (String) -> Unit = {},
    onGenerateStoryPromptFromTopic: (String, List<CharacterBibleEntry>, String, String, Int, VisualMode, BackgroundTheme, (String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onGenerateSeriesConceptFromTopic: (String, String, Int, String, String, (String, String) -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onGenerateStoryPromptFromAudio: (String?, String, String, (String) -> Unit) -> Unit = { _, _, _, _ -> },
    onGenerateFullStoryFromAudio: (String?, String, String, Int, AspectRatioOption, VisualMode, BackgroundTheme, List<CharacterBibleEntry>, Boolean, (String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onGenerateDramaSeriesFromAudio: (String?, String, Int, String, String, Boolean, (String, String) -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    onAddCharacterPhotos: (List<String>) -> Unit = {},
    onUpdateCharacterPhotoMeta: (String, String, String) -> Unit = { _, _, _ -> },
    onRemoveCharacterPhoto: (String) -> Unit = {},
    onClearCharacterPhotos: () -> Unit = {},
    onClearPhotoCastError: () -> Unit = {},
    onGenerateStoryPromptFromPhotos: (String, String, String, String?, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onGenerateFullStoryFromPhotos: (String, String, String, Int, AspectRatioOption, VisualMode, BackgroundTheme, List<CharacterBibleEntry>, Boolean, String?, (String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    onGenerateDramaSeriesFromPhotos: (String, String, Int, String, String, String?, (String, String) -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    onSelectDialect: (BanglaDialect) -> Unit = {},
    onSelectAudienceMode: (StoryAudienceMode) -> Unit = {},
    onToggleAutoWardrobe: (Boolean) -> Unit = {},
    onToggleAutoVoiceMap: (Boolean) -> Unit = {},
    onToggleAutoAmbienceSync: (Boolean) -> Unit = {},
    onSaveCastToLibrary: (List<CharacterBibleEntry>) -> Unit = {},
    onDeleteSavedCastEntry: (String) -> Unit = {},
    onPickCustomBackgroundPhoto: (String) -> Unit = {},
    onClearPromptGenError: () -> Unit = {},
    onClearSeriesConceptError: () -> Unit = {},
    onGenerateAiBackground: (String, BackgroundTheme, AspectRatioOption) -> Unit = { _, _, _ -> },
    onClearAiBackground: () -> Unit = {},
    onPreviewSceneVoice: (SceneSpec) -> Unit = {},
    onCancelLiveGen: () -> Unit = {},
    onDismissLiveGenError: () -> Unit = {},
    onOpenGeneratedEditor: () -> Unit = {},
    onOpenGeneratedStoryboard: () -> Unit = {},
    onOpenCharacterRigging: () -> Unit = {},
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onPickAudio: (String) -> Unit,
    onAnalyzeAudio: (String) -> Unit,
    onUpdateSegmentText: (String, String) -> Unit,
    onBuildFromAudio: (String, String, AspectRatioOption, VisualMode) -> Unit,
    onCreateSeries: (String, String, String, Int, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var prompt by remember(initialPrompt) { mutableStateOf(initialPrompt) }
    var style by remember { mutableStateOf("কার্টুন") }
    var language by remember { mutableStateOf("বাংলা") }
    var durationSec by remember { mutableIntStateOf(30) }
    var aspectRatio by remember { mutableStateOf(AspectRatioOption.PORTRAIT) }
    var visualMode by remember { mutableStateOf(VisualMode.MODE_2D) }
    var backgroundTheme by remember { mutableStateOf(BackgroundTheme.VILLAGE_HOMESTEAD) }
    var bgCategory by remember { mutableStateOf(BackgroundCategory.ALL) }
    var castCategory by remember { mutableStateOf(CastCategory.BD_FAMILY) }
    var cameraAngle by remember { mutableStateOf(CameraAngle.MEDIUM_SHOT) }
    var autoProduce by remember { mutableStateOf(true) }
    var isPreviewPlaying by remember { mutableStateOf(true) }
    var selectedStreamSceneIdx by remember { mutableIntStateOf(0) }
    var customOffsets by remember { mutableStateOf<Map<String, Pair<Float, Float>>>(emptyMap()) }

    val availableCharacters = remember(customCharacters, liveGenState.savedPhotoCast, liveGenState.photoDerivedCast) {
        (liveGenState.photoDerivedCast + liveGenState.savedPhotoCast + customCharacters + StudioStarterCast.all).distinctBy { it.id }
    }
    val filteredCharacters = remember(availableCharacters, castCategory) {
        availableCharacters.filter { entry ->
            StudioStarterCast.matchesCategory(entry, castCategory) ||
                (castCategory == CastCategory.ALL) ||
                (!entry.id.startsWith("bd_") && !entry.id.startsWith("starter_") && castCategory == CastCategory.BD_FAMILY)
        }
    }
    val filteredBackgrounds = remember(bgCategory) {
        if (bgCategory == BackgroundCategory.ALL) BackgroundTheme.entries
        else BackgroundTheme.entries.filter { it.category == bgCategory }
    }
    var selectedCharacterIds by remember {
        mutableStateOf(setOf(StudioStarterCast.bangladeshiFamily[0].id, StudioStarterCast.bangladeshiFamily[1].id))
    }
    val selectedCharacters = remember(availableCharacters, selectedCharacterIds) {
        availableCharacters.filter { it.id in selectedCharacterIds }
    }

    LaunchedEffect(liveGenState.streamedScenes.size, liveGenState.isStreaming) {
        if (liveGenState.isStreaming && liveGenState.streamedScenes.isNotEmpty()) {
            selectedStreamSceneIdx = liveGenState.streamedScenes.lastIndex
        } else if (!liveGenState.isStreaming && liveGenState.streamedScenes.isNotEmpty() && selectedStreamSceneIdx !in liveGenState.streamedScenes.indices) {
            selectedStreamSceneIdx = 0
        }
    }

    var storyTopic by remember { mutableStateOf("") }
    var seriesTopic by remember { mutableStateOf("") }
    var seriesTitle by remember { mutableStateOf("") }
    var seriesGenre by remember { mutableStateOf("রহস্য ও বন্ধুত্ব") }
    var seriesPremise by remember { mutableStateOf("") }
    var episodeCount by remember { mutableIntStateOf(4) }

    val context = LocalContext.current
    val recordPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecord()
    }
    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onPickAudio(uri.toString())
    }
    val customBgPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomBackgroundPhoto(uri.toString())
    }
    val seriesAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val uriStr = uri.toString()
            onPickAudio(uriStr)
            onGenerateDramaSeriesFromAudio(
                uriStr,
                seriesGenre,
                episodeCount,
                style,
                language,
                true
            ) { genTitle, genPremise ->
                seriesTitle = genTitle
                seriesPremise = genPremise
            }
        }
    }

    val stylePairs = listOf(
        "কার্টুন" to "Cartoon",
        "মিনিমাল" to "Minimal",
        "রূপকথা" to "Fairy Tale",
        "শিক্ষা" to "Education",
        "নাটকীয়" to "Dramatic",
        "সাইবারপাঙ্ক" to "Cyberpunk"
    )
    val languages = listOf("বাংলা", "English", "বাংলিশ")
    val durations = listOf(15, 30, 60)

    val styleEmotion = remember(style) {
        when (style) {
            "রূপকথা" -> EmotionType.JOY
            "নাটকীয়" -> EmotionType.TENSE
            "সাইবারপাঙ্ক" -> EmotionType.MYSTERY
            "শিক্ষা" -> EmotionType.CALM
            else -> EmotionType.EXCITED
        }
    }

    val stageScene = remember(
        prompt,
        selectedCharacters,
        customOffsets,
        backgroundTheme,
        style,
        cameraAngle,
        styleEmotion,
        liveGenState.streamedScenes,
        selectedStreamSceneIdx,
        liveGenState.isStreaming,
        liveGenState.completedProject
    ) {
        val activeStreamScene = liveGenState.streamedScenes.getOrNull(selectedStreamSceneIdx)
        if (activeStreamScene != null && (liveGenState.isStreaming || liveGenState.completedProject != null)) {
            activeStreamScene
        } else {
            buildStudioPreviewScene(
                promptText = prompt,
                selectedCharacters = selectedCharacters,
                customOffsets = customOffsets,
                backgroundTheme = backgroundTheme,
                style = style,
                cameraAngle = cameraAngle,
                emotion = styleEmotion
            )
        }
    }

    val isShowingGeneratedScene = (liveGenState.isStreaming || liveGenState.completedProject != null) && liveGenState.streamedScenes.isNotEmpty()
    val streamBadgeText = remember(
        liveGenState.isStreaming,
        liveGenState.streamedScenes.size,
        liveGenState.targetSceneCount,
        liveGenState.completedProject,
        liveGenState.autoProduceStage,
        lang
    ) {
        when {
            liveGenState.isStreaming && liveGenState.autoProduceStage == "direct" -> lang.text("অটো-ডিরেক্ট...", "Auto-Directing...")
            liveGenState.isStreaming && liveGenState.autoProduceStage == "voice" -> lang.text("ভয়েস তৈরি...", "Creating Voices...")
            liveGenState.isStreaming && liveGenState.streamedScenes.isEmpty() -> lang.text("AI দৃশ্য ভাবছে...", "AI Planning...")
            liveGenState.isStreaming -> "${lang.text("লাইভ", "Live")} ${liveGenState.streamedScenes.size}/${liveGenState.targetSceneCount}"
            liveGenState.completedProject != null -> lang.text("প্রিভিউ প্রস্তুত", "Preview Ready")
            else -> null
        }
    }

    val toggleCharacter: (CharacterBibleEntry) -> Unit = { ch ->
        selectedCharacterIds = when {
            ch.id in selectedCharacterIds -> {
                if (selectedCharacterIds.size > 1) selectedCharacterIds - ch.id else selectedCharacterIds
            }
            selectedCharacterIds.size < 3 -> selectedCharacterIds + ch.id
            else -> (selectedCharacterIds.drop(1) + ch.id).toSet()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioTopBar(
            title = if (mode == CreationMode.PROMPT) tr("2D/3D অ্যানিমেশন স্টুডিও", "2D/3D Animation Studio") else tr("নতুন তৈরি করুন", "Create New"),
            subtitle = if (mode == CreationMode.PROMPT) tr("লাইভ Firebase AI প্রিভিউ ও ক্যারেক্টার কাস্ট", "Live Firebase AI preview & character cast") else tr("ফ্রি-টিয়ার Gemini AI মডেল ও অটো-ফলব্যাক", "Free-tier Gemini AI with auto-fallback"),
            onBack = onBack,
            actions = {
                Surface(
                    onClick = onToggleAppLanguage,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .padding(end = 4.dp)
                        .testTag("language_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = tr("ভাষা বদলান", "Switch language"), tint = StudioCyan, modifier = Modifier.size(16.dp))
                        Text(lang.chipLabel, style = MaterialTheme.typography.labelMedium, color = StudioCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )

        val stageAndStatusContent: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiveStudioStagePreview(
                    scene = stageScene,
                    visualMode = visualMode,
                    aspectRatio = aspectRatio,
                    isPlaying = isPreviewPlaying,
                    isStreaming = liveGenState.isStreaming,
                    backgroundPathOverride = if (!isShowingGeneratedScene) liveGenState.studioBackgroundPath else null,
                    allowDragCharacters = !isShowingGeneratedScene,
                    streamBadgeText = streamBadgeText,
                    onTogglePlay = { isPreviewPlaying = !isPreviewPlaying },
                    onSelectVisualMode = { visualMode = it },
                    onMoveCharacter = { charId, nx, ny ->
                        customOffsets = customOffsets + (charId to (nx to ny))
                    }
                )

                // Quick Stage Actions: AI Background Art + Clear BG + Reset Drag Positions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onGenerateAiBackground(prompt, backgroundTheme, aspectRatio) },
                        enabled = !liveGenState.isGeneratingBackground && !liveGenState.isStreaming,
                        shape = RoundedCornerShape(12.dp),
                        color = StudioAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("studio_ai_bg_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (liveGenState.isGeneratingBackground) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = StudioAmber, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (liveGenState.isGeneratingBackground) {
                                    tr("ব্যাকগ্রাউন্ড তৈরি...", "Generating BG...")
                                } else {
                                    tr("AI ব্যাকগ্রাউন্ড", "AI Background")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioAmber,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            customBgPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !liveGenState.isStreaming,
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("custom_bg_photo_button")
                    ) {
                        Icon(
                            Icons.Rounded.Wallpaper,
                            contentDescription = tr("নিজের ব্যাকগ্রাউন্ড ছবি", "Custom background photo"),
                            tint = StudioCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("ছবি BG", "Photo BG"), style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                    }

                    if (!liveGenState.studioBackgroundPath.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onClearAiBackground,
                            border = BorderStroke(1.dp, StudioError.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = tr("ব্যাকগ্রাউন্ড সরান", "Clear background"), tint = StudioError, modifier = Modifier.size(18.dp))
                        }
                    }

                    if (customOffsets.isNotEmpty() && !isShowingGeneratedScene) {
                        OutlinedButton(
                            onClick = { customOffsets = emptyMap() },
                            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_stage_positions_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = tr("পজিশন রিসেট", "Reset positions"), tint = StudioCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("রিসেট", "Reset"), style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                        }
                    }
                }

                LiveGenerationStatusPanel(
                    isStreaming = liveGenState.isStreaming,
                    statusText = liveGenState.statusText,
                    modelId = liveGenState.modelId,
                    streamTitle = liveGenState.streamTitle,
                    streamSummary = liveGenState.streamSummary,
                    streamedScenes = liveGenState.streamedScenes,
                    targetSceneCount = liveGenState.targetSceneCount,
                    charsReceived = liveGenState.charsReceived,
                    autoProduceStage = liveGenState.autoProduceStage,
                    voicesGeneratedCount = liveGenState.voicesGeneratedCount,
                    selectedPreviewIndex = selectedStreamSceneIdx,
                    visualMode = visualMode,
                    completedProject = liveGenState.completedProject,
                    errorText = liveGenState.errorMessage,
                    onSelectScenePreview = { selectedStreamSceneIdx = it },
                    onPreviewSceneVoice = onPreviewSceneVoice,
                    onCancel = onCancelLiveGen,
                    onOpenEditor = onOpenGeneratedEditor,
                    onOpenStoryboard = onOpenGeneratedStoryboard,
                    onDismissError = onDismissLiveGenError
                )
            }
        }

        val modeTabsContent: @Composable () -> Unit = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioChipOption(
                    label = tr("স্টুডিও", "Studio"),
                    selected = mode == CreationMode.PROMPT,
                    onClick = { mode = CreationMode.PROMPT },
                    accentColor = StudioCyan,
                    modifier = Modifier.weight(1f).testTag("mode_tab_prompt")
                )
                StudioChipOption(
                    label = tr("অডিও", "Audio"),
                    selected = mode == CreationMode.AUDIO,
                    onClick = { mode = CreationMode.AUDIO },
                    accentColor = StudioAmber,
                    modifier = Modifier.weight(1f).testTag("mode_tab_audio")
                )
                StudioChipOption(
                    label = tr("সিরিজ", "Series"),
                    selected = mode == CreationMode.SERIES,
                    onClick = { mode = CreationMode.SERIES },
                    accentColor = StudioViolet,
                    modifier = Modifier.weight(1f).testTag("mode_tab_series")
                )
            }
        }

        val photoCastCardContent: @Composable (Color, Boolean) -> Unit = { accent, initiallyOpen ->
            val photoBusy = liveGenState.isAnalyzingCharacterPhotos ||
                liveGenState.isGeneratingStoryPrompt ||
                liveGenState.isGeneratingSeriesConcept ||
                liveGenState.isStreaming
            CharacterPhotoCastCard(
                photos = liveGenState.characterPhotos,
                hasAudioAttached = !recordedAudioPath.isNullOrBlank(),
                audioDurationSec = recordedAudioDurationSec,
                topicHint = if (mode == CreationMode.SERIES) seriesTopic else storyTopic,
                onTopicHintChange = {
                    if (mode == CreationMode.SERIES) seriesTopic = it else storyTopic = it
                },
                episodeCount = episodeCount,
                selectedModelId = liveGenState.selectedAiModelId,
                onSelectModel = onSelectAiModel,
                isBusy = photoBusy,
                statusText = liveGenState.photoCastStatus.ifBlank {
                    liveGenState.seriesConceptStatus.ifBlank { liveGenState.promptGenStatus }
                },
                lastModelUsed = liveGenState.lastPhotoCastModelUsed,
                errorText = liveGenState.photoCastError,
                accentColor = accent,
                initiallyExpanded = initiallyOpen,
                onAddPhotos = onAddCharacterPhotos,
                onUpdatePhotoMeta = onUpdateCharacterPhotoMeta,
                onRemovePhoto = onRemoveCharacterPhoto,
                onClearPhotos = onClearCharacterPhotos,
                onPickAudio = onPickAudio,
                onDismissError = onClearPhotoCastError,
                onGenerateFullStory = {
                    onGenerateFullStoryFromPhotos(
                        storyTopic.ifBlank { prompt },
                        style,
                        language,
                        durationSec,
                        aspectRatio,
                        visualMode,
                        backgroundTheme,
                        selectedCharacters,
                        autoProduce,
                        recordedAudioPath
                    ) { generated ->
                        prompt = generated
                        mode = CreationMode.PROMPT
                    }
                },
                onGenerateDramaSeries = {
                    onGenerateDramaSeriesFromPhotos(
                        (if (mode == CreationMode.SERIES) seriesTopic else storyTopic).ifBlank {
                            seriesPremise.ifBlank { prompt }
                        },
                        seriesGenre,
                        episodeCount,
                        style,
                        language,
                        recordedAudioPath
                    ) { genTitle, genPremise ->
                        seriesTitle = genTitle
                        seriesPremise = genPremise
                    }
                },
                onGenerateStoryPromptOnly = {
                    onGenerateStoryPromptFromPhotos(
                        storyTopic.ifBlank { prompt },
                        style,
                        language,
                        recordedAudioPath
                    ) { generated ->
                        prompt = generated
                        mode = CreationMode.PROMPT
                    }
                }
            )
        }

        val directorControlsCardContent: @Composable (Color) -> Unit = { accent ->
            StoryDirectorControlsCard(
                selectedDialect = liveGenState.selectedDialect,
                selectedAudience = liveGenState.selectedAudienceMode,
                autoWardrobeEnabled = liveGenState.autoWardrobeEnabled,
                autoVoiceMapEnabled = liveGenState.autoVoiceMapEnabled,
                autoAmbienceSyncEnabled = liveGenState.autoAmbienceSyncEnabled,
                savedPhotoCast = liveGenState.savedPhotoCast,
                photoDerivedCast = liveGenState.photoDerivedCast,
                onSelectDialect = onSelectDialect,
                onSelectAudience = onSelectAudienceMode,
                onToggleAutoWardrobe = onToggleAutoWardrobe,
                onToggleAutoVoiceMap = onToggleAutoVoiceMap,
                onToggleAutoAmbienceSync = onToggleAutoAmbienceSync,
                onSaveDerivedCast = { onSaveCastToLibrary(liveGenState.photoDerivedCast) },
                onReuseSavedCharacter = { entry ->
                    selectedCharacterIds = (selectedCharacterIds + entry.id).take(3).toSet()
                },
                onDeleteSavedCharacter = onDeleteSavedCastEntry,
                accentColor = accent
            )
        }

        val promptControlsContent: @Composable () -> Unit = {
            photoCastCardContent(StudioCyan, false)
            directorControlsCardContent(StudioCyan)

            AiTopicPromptGeneratorCard(
                title = tr("AI দিয়ে টপিক → পুরো গল্প প্রম্পট", "AI Topic → Full Story Prompt"),
                subtitle = tr("সংক্ষিপ্ত টপিক দিন, ৩টি ফ্রি মডেলে অটো-সুইচ করে গল্প লিখবে", "Give a short topic; auto-rotates 3 free AI models"),
                topicValue = storyTopic,
                onTopicChange = { storyTopic = it },
                topicPlaceholder = tr("যেমন: গ্রামের চায়ের দোকানে বৃষ্টিমুখর সন্ধ্যায় মজার ঘটনা...", "e.g., A funny rainy evening at a village tea stall..."),
                quickTopics = if (lang == com.example.core.AppLanguage.EN) {
                    listOf(
                        "Funny village tea stall evening",
                        "School friends & lost tiffin mystery",
                        "Grandpa's folk tale by the river",
                        "Dhaka family getting ready for Eid"
                    )
                } else {
                    listOf(
                        "চায়ের দোকানের মজার ঘটনা",
                        "স্কুল জীবনের বন্ধুত্ব ও টিফিন রহস্য",
                        "গ্রামের রহস্যময় রাত ও টর্চলাইট",
                        "ঈদের সকালে পরিবারের আনন্দ"
                    )
                },
                selectedModelId = liveGenState.selectedAiModelId,
                onSelectModel = onSelectAiModel,
                buttonLabel = tr("টপিক থেকে পুরো গল্প প্রম্পট তৈরি", "Generate Full Story Prompt"),
                generatingLabel = tr("গল্প প্রম্পট লেখা হচ্ছে...", "Writing story prompt..."),
                isGenerating = liveGenState.isGeneratingStoryPrompt,
                enabled = !liveGenState.isStreaming && !liveGenState.isEnhancingPrompt,
                statusText = liveGenState.promptGenStatus,
                lastModelUsed = liveGenState.lastPromptModelUsed,
                errorText = liveGenState.promptGenError,
                accentColor = StudioCyan,
                initiallyExpanded = false,
                topicInputTestTag = "story_topic_input",
                generateButtonTestTag = "generate_story_prompt_button",
                onGenerateClick = {
                    onGenerateStoryPromptFromTopic(
                        storyTopic.ifBlank { prompt },
                        selectedCharacters,
                        style,
                        language,
                        durationSec,
                        visualMode,
                        backgroundTheme
                    ) { streamed ->
                        prompt = streamed
                    }
                },
                onDismissError = onClearPromptGenError
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("গল্প বা প্রম্পট লিখুন", "Story Prompt"), style = MaterialTheme.typography.titleMedium)
                Surface(
                    onClick = {
                        onEnhancePrompt(prompt, selectedCharacters, style, language, visualMode, backgroundTheme) { enhanced ->
                            prompt = enhanced
                        }
                    },
                    enabled = !liveGenState.isEnhancingPrompt && !liveGenState.isGeneratingStoryPrompt && !liveGenState.isStreaming,
                    shape = RoundedCornerShape(999.dp),
                    color = StudioViolet.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("enhance_prompt_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (liveGenState.isEnhancingPrompt) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = StudioViolet, modifier = Modifier.size(14.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = if (liveGenState.isEnhancingPrompt) tr("সাজানো হচ্ছে...", "Enhancing...") else tr("AI সাজাও", "AI Enhance"),
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioViolet,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text(tr("যেমন: গ্রামবাংলার বাড়িতে মা, বাবা ও শিশুপুত্র রাফি সকালের মজার গল্প করছে...", "e.g., Mother, father and little boy Rafi sharing a warm morning at their village home...")) },
                minLines = 3,
                maxLines = 5,
                supportingText = {
                    Text(
                        text = "${prompt.length} ${lang.text("অক্ষর", "chars")} • ${lang.text("চরিত্র", "Cast")}: ${selectedCharacters.joinToString(", ") { it.name }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioCyan,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prompt_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val suggestions = if (lang == com.example.core.AppLanguage.EN) {
                    listOf(
                        "Warm family morning at a Bangladeshi village home",
                        "Brother and sister walking to college along a Dhaka street",
                        "Grandfather telling folk tales to kids by the river ghat"
                    )
                } else {
                    listOf(
                        "গ্রামবাংলার বাড়িতে মা-বাবা ও শিশুদের সকালের মজার গল্প",
                        "স্কুল প্রাঙ্গণে শিশুপুত্র ও কন্যাশিশুর বন্ধুত্বের দিন",
                        "নদীর ঘাটে দাদা-দাদির কাছ থেকে রূপকথা শোনা"
                    )
                }
                suggestions.forEach { hint ->
                    Surface(
                        onClick = { prompt = hint },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(hint, style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                        }
                    }
                }
            }

            // Character Selection Carousel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("চরিত্র নির্বাচন (সর্বোচ্চ ৩টি)", "Select Cast (up to 3)"), style = MaterialTheme.typography.titleMedium)
                StudioPillBadge(
                    text = "${selectedCharacters.size}/3 ${lang.text("নির্বাচিত", "selected")}",
                    color = StudioCyan
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CastCategory.entries, key = { it.id }) { cat ->
                    StudioChipOption(
                        label = cat.localizedLabel(lang),
                        selected = castCategory == cat,
                        onClick = { castCategory = cat },
                        accentColor = StudioViolet
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                items(filteredCharacters, key = { it.id }) { character ->
                    CharacterCastCard(
                        character = character,
                        selected = character.id in selectedCharacterIds,
                        visualMode = visualMode,
                        backgroundTheme = backgroundTheme,
                        onClick = { toggleCharacter(character) }
                    )
                }
                item(key = "add_custom_character_tile") {
                    Surface(
                        onClick = onOpenCharacterRigging,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .width(106.dp)
                            .height(130.dp)
                            .testTag("open_rigging_from_studio")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(StudioViolet.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = tr("কাস্টম চরিত্র তৈরি করুন", "Create custom character"), tint = StudioViolet, modifier = Modifier.size(22.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(tr("কাস্টম চরিত্র", "Custom Rig"), style = MaterialTheme.typography.labelMedium, color = StudioViolet, textAlign = TextAlign.Center)
                        }
                    }
                }
            }

            GramBanglaBackgroundPanel(
                selectedTheme = backgroundTheme,
                selectedCategory = bgCategory,
                onSelectCategory = { bgCategory = it },
                onSelectTheme = { backgroundTheme = it },
                onOpenAiBgStudio = { onGenerateAiBackground(prompt, backgroundTheme, aspectRatio) }
            )

            Text(tr("ভিজ্যুয়াল স্টাইল", "Visual Style"), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stylePairs.forEach { (bn, en) ->
                    StudioChipOption(label = lang.text(bn, en), selected = style == bn, onClick = { style = bn })
                }
            }

            Text(tr("ক্যামেরা ফ্রেম", "Camera Framing"), style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CameraAngle.entries, key = { it.id }) { angle ->
                    StudioChipOption(
                        label = "${angle.shortCode} • ${angle.localizedLabel(lang)}",
                        selected = cameraAngle == angle,
                        onClick = { cameraAngle = angle },
                        accentColor = StudioViolet
                    )
                }
            }

            Text(tr("গল্পের ভাষা", "Output Language"), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                languages.forEach { l ->
                    StudioChipOption(label = l, selected = language == l, onClick = { language = l }, modifier = Modifier.weight(1f))
                }
            }

            Text(tr("দৈর্ঘ্য (সেকেন্ড)", "Duration"), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                durations.forEach { d ->
                    StudioChipOption(label = "$d ${lang.text("সে.", "sec")}", selected = durationSec == d, onClick = { durationSec = d }, modifier = Modifier.weight(1f))
                }
            }

            Text(tr("অনুপাত (Aspect Ratio)", "Aspect Ratio"), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioOption.entries.forEach { ar ->
                    StudioChipOption(label = ar.localizedLabel(lang), selected = aspectRatio == ar, onClick = { aspectRatio = ar }, modifier = Modifier.weight(1f))
                }
            }

            // One-tap Auto-Produce toggle card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (autoProduce) StudioSuccess.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (autoProduce) StudioSuccess.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("অটো-প্রোডিউস (ক্যামেরা + SFX + AI ভয়েস)", "Auto-Produce (Camera + SFX + AI Voices)"),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (autoProduce) StudioSuccess else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr("স্টোরিবোর্ডের পর স্বয়ংক্রিয়ভাবে মিউজিক ও ভয়েস যুক্ত হবে", "Automatically directs scenes & synthesizes voices after streaming"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoProduce,
                        onCheckedChange = { autoProduce = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = StudioSuccess),
                        modifier = Modifier.testTag("auto_produce_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            StudioPrimaryButton(
                text = when {
                    liveGenState.isStreaming -> tr("লাইভ তৈরি চলছে...", "Generating live...")
                    autoProduce -> "${visualMode.localizedLabel(lang)} ${tr("অটো-প্রোডিউস শুরু করুন", "Auto-Produce Animation")}"
                    else -> "${visualMode.localizedLabel(lang)} ${tr("অ্যানিমেশন তৈরি করুন", "Generate Animation")}"
                },
                icon = Icons.Rounded.AutoAwesome,
                enabled = !liveGenState.isStreaming,
                onClick = {
                    selectedStreamSceneIdx = 0
                    onGeneratePrompt(
                        prompt,
                        style,
                        language,
                        durationSec,
                        aspectRatio,
                        visualMode,
                        backgroundTheme,
                        selectedCharacters,
                        autoProduce
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_storyboard_button")
            )
        }

        val audioControlsContent: @Composable () -> Unit = {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) StudioError.copy(alpha = 0.2f) else StudioAmber.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = if (isRecording) StudioError else StudioAmber,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = if (isRecording) "${tr("রেকর্ডিং চলছে...", "Recording...")} $recordingElapsedSec / 60s"
                        else tr("অডিও রেকর্ড (সর্বোচ্চ ৬০ সে.) বা আপলোড করুন", "Record audio (up to 60s) or upload"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (isRecording) {
                        LinearProgressIndicator(
                            progress = { recordingAmplitude.coerceIn(0.05f, 1f) },
                            color = StudioError,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (isRecording) {
                                    onStopRecord()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) onStartRecord() else recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) StudioError else StudioAmber, contentColor = Color.Black),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("record_audio_button")
                        ) {
                            Icon(imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isRecording) tr("থামান", "Stop") else tr("রেকর্ড", "Record"))
                        }
                        OutlinedButton(
                            onClick = { audioPicker.launch("audio/*") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_audio_button")
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("আপলোড", "Upload"))
                        }
                    }

                    Text(
                        text = tr(
                            "সাপোর্টেড: MP3, WAV, M4A, OGG, AAC, FLAC, WebM (সর্বোচ্চ ১৮ MB)",
                            "Supported: MP3, WAV, M4A, OGG, AAC, FLAC, WebM (max 18 MB)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    FreeAiModelSelectorRow(
                        selectedModelId = liveGenState.selectedAiModelId,
                        onSelectModel = onSelectAiModel,
                        accentColor = StudioAmber,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val audioAiBusy = liveGenState.isGeneratingStoryPrompt ||
                        liveGenState.isGeneratingSeriesConcept ||
                        liveGenState.isStreaming
                    val activeAudioStatus = liveGenState.seriesConceptStatus.ifBlank { liveGenState.promptGenStatus }
                    val lastAudioModel = liveGenState.lastPromptModelUsed.ifBlank { liveGenState.seriesConceptModelUsed }

                    if (audioAiBusy && activeAudioStatus.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = StudioAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeAudioStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioAmber
                            )
                        }
                    }

                    if (lastAudioModel.isNotBlank() && !audioAiBusy) {
                        StudioPillBadge(
                            text = "${tr("ব্যবহৃত মডেল", "Model")}: ${ModelConfig.displayNameForModel(lastAudioModel)}",
                            color = StudioSuccess
                        )
                    }

                    val audioErrorText = liveGenState.promptGenError ?: liveGenState.seriesConceptError
                    if (!audioErrorText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioError.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StudioError.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = audioErrorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioError,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        onClearPromptGenError()
                                        onClearSeriesConceptError()
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = tr("ত্রুটি বার্তা বন্ধ করুন", "Dismiss error"),
                                        tint = StudioError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!recordedAudioPath.isNullOrBlank() && !isRecording) {
                        StudioPillBadge(
                            text = "${tr("অডিও প্রস্তুত", "Audio Ready")} • ${recordedAudioDurationSec.toInt()}s",
                            color = StudioCyan
                        )

                        StudioPrimaryButton(
                            text = tr(
                                "অডিও থেকে পুরো গল্প ও স্টোরিবোর্ড",
                                "Audio → Full Story & Storyboard"
                            ),
                            icon = Icons.Rounded.AutoAwesome,
                            enabled = !audioAiBusy,
                            onClick = {
                                onGenerateFullStoryFromAudio(
                                    recordedAudioPath,
                                    style,
                                    language,
                                    durationSec,
                                    aspectRatio,
                                    visualMode,
                                    backgroundTheme,
                                    selectedCharacters,
                                    autoProduce
                                ) { generatedPrompt ->
                                    prompt = generatedPrompt
                                    mode = CreationMode.PROMPT
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_to_full_story_button")
                        )

                        Button(
                            onClick = {
                                onGenerateDramaSeriesFromAudio(
                                    recordedAudioPath,
                                    seriesGenre,
                                    episodeCount,
                                    style,
                                    language,
                                    true
                                ) { genTitle, genPremise ->
                                    seriesTitle = genTitle
                                    seriesPremise = genPremise
                                }
                            },
                            enabled = !audioAiBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioViolet,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("audio_to_drama_series_button")
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    "অডিও থেকে ড্রামা সিরিজ তৈরি ($episodeCount পর্ব)",
                                    "Audio → Drama Series ($episodeCount eps)"
                                ),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onGenerateStoryPromptFromAudio(
                                    recordedAudioPath,
                                    style,
                                    language
                                ) { generatedPrompt ->
                                    prompt = generatedPrompt
                                    mode = CreationMode.PROMPT
                                }
                            },
                            enabled = !audioAiBusy,
                            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("audio_to_prompt_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("অডিও থেকে স্টোরি প্রম্পট বের করুন", "Extract Story Prompt from Audio"),
                                color = StudioCyan
                            )
                        }

                        OutlinedButton(
                            onClick = { onAnalyzeAudio(language) },
                            enabled = !audioAiBusy,
                            border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("analyze_audio_button")
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("সময়সহ অংশ বিশ্লেষণ (Lip-Sync)", "Analyze Timed Segments (Lip-Sync)"),
                                color = StudioAmber
                            )
                        }
                    }
                }
            }

            if (analyzedSegments.isNotEmpty()) {
                Text(tr("যাচাইযোগ্য সময়সহ অংশসমূহ", "Timed Segments"), style = MaterialTheme.typography.titleMedium)
                if (audioSummary.isNotBlank()) {
                    Text(audioSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                analyzedSegments.forEachIndexed { idx, seg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, seg.emotion.color.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                StudioPillBadge(text = "${"%.1f".format(seg.startSec)}s - ${"%.1f".format(seg.endSec)}s", color = StudioCyan)
                                StudioPillBadge(text = seg.emotion.localizedLabel(lang), color = seg.emotion.color)
                            }
                            OutlinedTextField(
                                value = seg.text,
                                onValueChange = { onUpdateSegmentText(seg.id, it) },
                                label = { Text("${tr("অংশ", "Segment")} ${idx + 1}") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (seg.visualIdea.isNotBlank()) {
                                Text(text = "${tr("দৃশ্য ধারণা", "Visual cue")}: ${seg.visualIdea}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                StudioPrimaryButton(
                    text = tr("সিঙ্ক করা অ্যানিমেশন দৃশ্য বানান", "Build Synced Animation"),
                    icon = Icons.Rounded.MovieCreation,
                    onClick = { onBuildFromAudio(style, language, aspectRatio, visualMode) },
                    modifier = Modifier.fillMaxWidth().testTag("build_synced_scenes_button")
                )
            }
            photoCastCardContent(StudioAmber, false)
        }

        val seriesControlsContent: @Composable () -> Unit = {
            photoCastCardContent(StudioViolet, true)
            directorControlsCardContent(StudioViolet)

            AiTopicPromptGeneratorCard(
                title = tr("AI দিয়ে টপিক → ড্রামা সিরিজ প্রম্পট", "AI Topic → Drama Series Prompt"),
                subtitle = tr("সিরিজের নাম ও সব পর্বের মূল গল্প তৈরি হবে (৩টি ফ্রি মডেল)", "Auto-fills title & multi-episode premise (3 free models)"),
                topicValue = seriesTopic,
                onTopicChange = { seriesTopic = it },
                topicPlaceholder = tr("যেমন: পুরনো ঢাকার হারানো চিঠির রহস্য নিয়ে ৪ পর্বের নাটক...", "e.g., A 4-episode mystery about lost letters in Old Dhaka..."),
                quickTopics = if (lang == com.example.core.AppLanguage.EN) {
                    listOf(
                        "Lost letters mystery in Old Dhaka",
                        "Village brothers reuniting in the city",
                        "Funny hostel roommates before exams",
                        "Riverside night ferry secret"
                    )
                } else {
                    listOf(
                        "পুরনো ঢাকার হারানো চিঠির রহস্য",
                        "গ্রাম ও শহরের দুই ভাইয়ের পরিবারিক গল্প",
                        "কলেজ হোস্টেলের মজার বন্ধুত্ব",
                        "নদীর ঘাটের রহস্যময় রাতের নৌকা"
                    )
                },
                selectedModelId = liveGenState.selectedAiModelId,
                onSelectModel = onSelectAiModel,
                buttonLabel = tr("টপিক থেকে সিরিজের গল্প তৈরি করুন", "Generate Series Story Prompt"),
                generatingLabel = tr("সিরিজের প্রম্পট তৈরি হচ্ছে...", "Generating series prompt..."),
                isGenerating = liveGenState.isGeneratingSeriesConcept,
                enabled = !liveGenState.isStreaming,
                statusText = liveGenState.seriesConceptStatus,
                lastModelUsed = liveGenState.seriesConceptModelUsed,
                errorText = liveGenState.seriesConceptError,
                accentColor = StudioViolet,
                initiallyExpanded = true,
                topicInputTestTag = "series_topic_input",
                generateButtonTestTag = "generate_series_concept_button",
                onGenerateClick = {
                    onGenerateSeriesConceptFromTopic(
                        seriesTopic.ifBlank { seriesPremise.ifBlank { seriesTitle } },
                        seriesGenre,
                        episodeCount,
                        style,
                        language
                    ) { genTitle, genPremise ->
                        seriesTitle = genTitle
                        seriesPremise = genPremise
                    }
                },
                onDismissError = onClearSeriesConceptError
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StudioViolet.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { seriesAudioPicker.launch("audio/*") },
                        enabled = !liveGenState.isGeneratingSeriesConcept && !liveGenState.isStreaming,
                        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("series_from_audio_button")
                    ) {
                        Icon(
                            Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = StudioViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(
                                "যেকোনো অডিও ফাইল থেকে ড্রামা সিরিজ বানান",
                                "Create Drama Series from Any Audio File"
                            ),
                            color = StudioViolet,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = tr(
                            "MP3, WAV, M4A, OGG, AAC, FLAC, WebM (সর্বোচ্চ ১৮ MB) • ৩টি ফ্রি মডেল",
                            "MP3, WAV, M4A, OGG, AAC, FLAC, WebM (max 18 MB) • 3 free models"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(tr("ড্রামা সিরিজের নাম", "Drama Series Title"), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = seriesTitle,
                onValueChange = { seriesTitle = it },
                placeholder = { Text(tr("যেমন: নীল রাতের চিঠি", "e.g., Letters of the Blue Night")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("series_title_input")
            )

            Text(tr("ধরন (Genre)", "Genre"), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("রহস্য ও বন্ধুত্ব", "পারিবারিক নাটক", "শিক্ষামূলক", "কল্পবিজ্ঞান", "হাস্যরস").forEach { g ->
                    StudioChipOption(label = g, selected = seriesGenre == g, accentColor = StudioViolet, onClick = { seriesGenre = g })
                }
            }

            Text(tr("মূল গল্প ও সম্পর্ক", "Core Story & Cast Relationships"), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = seriesPremise,
                onValueChange = { seriesPremise = it },
                placeholder = { Text(tr("সিরিজের প্রধান চরিত্র, লক্ষ্য ও রহস্য সংক্ষেপে লিখুন...", "Describe main characters, goal, and central mystery...")) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("series_premise_input")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(tr("পর্ব সংখ্যা (৩ থেকে ১০)", "Episodes (3 to 10)"), style = MaterialTheme.typography.titleMedium)
                StudioPillBadge(text = "$episodeCount ${lang.text("পর্ব", "eps")}", color = StudioViolet)
            }
            Slider(value = episodeCount.toFloat(), onValueChange = { episodeCount = it.toInt().coerceIn(3, 10) }, valueRange = 3f..10f, steps = 6)

            Text(tr("ভিজ্যুয়াল স্টাইল", "Visual Style"), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stylePairs.forEach { (bn, en) ->
                    StudioChipOption(label = lang.text(bn, en), selected = style == bn, accentColor = StudioViolet, onClick = { style = bn })
                }
            }

            StudioPrimaryButton(
                text = tr("সিরিজ ও চরিত্রের খাতা তৈরি করুন", "Create Series & Character Bible"),
                icon = Icons.Rounded.MovieCreation,
                onClick = { onCreateSeries(seriesTitle, seriesGenre, seriesPremise, episodeCount, style) },
                modifier = Modifier.fillMaxWidth().testTag("create_series_plan_button")
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 780.dp && mode == CreationMode.PROMPT
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1.1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        stageAndStatusContent(Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        modeTabsContent()
                        promptControlsContent()
                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        modeTabsContent()
                        when (mode) {
                            CreationMode.PROMPT -> {
                                stageAndStatusContent(Modifier.fillMaxWidth())
                                promptControlsContent()
                            }
                            CreationMode.AUDIO -> audioControlsContent()
                            CreationMode.SERIES -> seriesControlsContent()
                        }
                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }
            }
        }
    }
}
