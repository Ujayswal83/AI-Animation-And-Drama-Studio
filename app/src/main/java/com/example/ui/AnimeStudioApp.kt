package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalAppLanguage
import com.example.core.text
import com.example.data.local.DialogueLabStore
import com.example.data.model.AspectRatioOption
import com.example.data.model.CreationMode
import com.example.data.model.VisualMode
import com.example.ui.components.AsyncProgressOverlay
import com.example.ui.components.StudioBannerMessage
import com.example.ui.screens.CharacterDesignerScreen
import com.example.ui.screens.CharacterRiggingScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SceneBackgroundSheet
import com.example.ui.screens.ScriptStoryboardScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.screens.SeriesListScreen
import com.example.ui.screens.SeriesStoryboardGeneratorScreen
import com.example.ui.screens.StoryboardScreen
import com.example.ui.screens.TimelineEditorScreen
import com.example.ui.screens.VoiceToolsScreen
import com.example.ui.viewmodel.StudioRoute
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun AnimeStudioApp(
    viewModel: StudioViewModel,
    userDisplayName: String = "",
    userEmail: String = "",
    onSignOut: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val seriesList by viewModel.seriesList.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val showBottomBar = uiState.currentRoute is StudioRoute.Home ||
        uiState.currentRoute is StudioRoute.SeriesList ||
        uiState.currentRoute is StudioRoute.VoiceTools

    val lang = uiState.appLanguage
    CompositionLocalProvider(LocalAppLanguage provides lang) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    NavigationBarItem(
                        selected = uiState.currentRoute is StudioRoute.Home,
                        onClick = { viewModel.navigateTo(StudioRoute.Home, clearStack = true) },
                        icon = {
                            Icon(
                                if (uiState.currentRoute is StudioRoute.Home) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = lang.text("হোম", "Home")
                            )
                        },
                        label = { Text(lang.text("হোম", "Home")) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_home")
                    )
                    NavigationBarItem(
                        selected = uiState.currentRoute is StudioRoute.Create,
                        onClick = { viewModel.navigateTo(StudioRoute.Create(CreationMode.PROMPT)) },
                        icon = {
                            Icon(
                                if (uiState.currentRoute is StudioRoute.Create) Icons.Filled.AddCircle else Icons.Outlined.AddCircleOutline,
                                contentDescription = lang.text("স্টুডিও", "Studio")
                            )
                        },
                        label = { Text(lang.text("স্টুডিও", "Studio")) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_create")
                    )
                    NavigationBarItem(
                        selected = uiState.currentRoute is StudioRoute.VoiceTools,
                        onClick = { viewModel.navigateTo(StudioRoute.VoiceTools, clearStack = true) },
                        icon = {
                            Icon(
                                if (uiState.currentRoute is StudioRoute.VoiceTools) Icons.Filled.Mic else Icons.Outlined.MicNone,
                                contentDescription = lang.text("AI ভয়েস", "AI Voice")
                            )
                        },
                        label = { Text(lang.text("ভয়েস", "Voice")) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.secondary,
                            selectedTextColor = MaterialTheme.colorScheme.secondary,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.testTag("nav_voice_tools")
                    )
                    NavigationBarItem(
                        selected = uiState.currentRoute is StudioRoute.SeriesList,
                        onClick = { viewModel.navigateTo(StudioRoute.SeriesList, clearStack = true) },
                        icon = {
                            Icon(
                                if (uiState.currentRoute is StudioRoute.SeriesList) Icons.Filled.MovieCreation else Icons.Outlined.MovieCreation,
                                contentDescription = lang.text("সিরিজ", "Series")
                            )
                        },
                        label = { Text(lang.text("সিরিজ", "Series")) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.tertiary,
                            selectedTextColor = MaterialTheme.colorScheme.tertiary,
                            indicatorColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        modifier = Modifier.testTag("nav_series")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = uiState.errorMessage != null) {
                    uiState.errorMessage?.let { msg ->
                        StudioBannerMessage(
                            message = msg,
                            isError = true,
                            onDismiss = { viewModel.clearError() }
                        )
                    }
                }
                AnimatedVisibility(visible = uiState.infoMessage != null && uiState.errorMessage == null) {
                    uiState.infoMessage?.let { msg ->
                        StudioBannerMessage(
                            message = msg,
                            isError = false,
                            onDismiss = { viewModel.clearInfo() }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (val route = uiState.currentRoute) {
                        StudioRoute.Home -> HomeScreen(
                            projects = projects,
                            seriesCount = seriesList.size,
                            userDisplayName = userDisplayName.ifBlank { userEmail },
                            cloudSyncLabel = uiState.cloudSyncLabel,
                            onCreateMode = { mode -> viewModel.navigateTo(StudioRoute.Create(mode)) },
                            onOpenSeriesList = { viewModel.navigateTo(StudioRoute.SeriesList) },
                            onOpenVoiceTools = { viewModel.navigateTo(StudioRoute.VoiceTools) },
                            onOpenRiggingStudio = {
                                viewModel.clearTextureGenState()
                                viewModel.navigateTo(StudioRoute.CharacterRigging(seriesId = null, characterId = null))
                            },
                            onOpenScriptStoryboard = {
                                viewModel.navigateTo(StudioRoute.ScriptStoryboard())
                            },
                            onOpenAiBackgrounds = viewModel::openAiBackgroundSheet,
                            onManualSync = viewModel::manualCloudSync,
                            onLaunchTemplate = viewModel::launchStarterTemplate,
                            onSignOut = onSignOut,
                            onOpenProject = { p, toEditor -> viewModel.openProject(p, toEditor) },
                            onRenameProject = viewModel::renameProject,
                            onDuplicateProject = { id -> viewModel.duplicateProject(id) },
                            onImportProjectJson = viewModel::importProjectFromJson,
                            onToggleAppLanguage = viewModel::toggleAppLanguage,
                            onDeleteProject = { id -> viewModel.deleteProject(id) }
                        )

                        StudioRoute.VoiceTools -> VoiceToolsScreen(
                            isRecording = uiState.isRecording,
                            recordingElapsedSec = uiState.recordingElapsedSec,
                            recordingAmplitude = uiState.recordingAmplitude,
                            transcriptAudioPath = uiState.transcriptAudioPath,
                            transcriptResult = uiState.transcriptResult,
                            voiceChatMessages = uiState.voiceChatMessages,
                            isVoiceChatStreaming = uiState.isVoiceChatStreaming,
                            translatedText = uiState.translatedText,
                            isTranslating = uiState.isTranslating,
                            onBack = { viewModel.navigateTo(StudioRoute.Home, clearStack = true) },
                            onStartRecordForTool = viewModel::startVoiceToolRecording,
                            onStopRecordForTool = viewModel::stopVoiceToolRecording,
                            onPickAudioForTranscribe = viewModel::setPickedAudioForTranscribe,
                            onTranscribeAudio = viewModel::transcribeSelectedAudioDetailed,
                            onSendTranscriptToPrompt = viewModel::sendTranscriptToCreatePrompt,
                            onSendVoiceChatText = viewModel::sendVoiceChatText,
                            onClearVoiceChat = viewModel::clearVoiceChat,
                            onTranslateText = viewModel::translateLiveText,
                            onSpeakText = viewModel::speakText,
                            onStopSpeaking = viewModel::stopSpeaking,
                            onSaveDialogueLabProject = viewModel::saveDialogueLabAsProject,
                            onShowToastMessage = viewModel::showInfo
                        )

                        is StudioRoute.Create -> CreateScreen(
                            initialMode = route.initialMode,
                            initialPrompt = route.initialPrompt,
                            customCharacters = seriesList.flatMap { it.characters } +
                                DialogueLabStore.getCustomCharacters(context).map { it.toBibleEntry() },
                            liveGenState = uiState.liveStudioGen,
                            isRecording = uiState.isRecording,
                            recordingElapsedSec = uiState.recordingElapsedSec,
                            recordingAmplitude = uiState.recordingAmplitude,
                            recordedAudioPath = uiState.recordedAudioPath,
                            recordedAudioDurationSec = uiState.recordedAudioDurationSec,
                            analyzedSegments = uiState.analyzedSegments,
                            audioSummary = uiState.audioSummary,
                            onBack = { viewModel.navigateBack() },
                            onToggleAppLanguage = viewModel::toggleAppLanguage,
                            onGeneratePrompt = viewModel::generateLiveStudioFromPrompt,
                            onEnhancePrompt = viewModel::enhanceStudioPromptStreaming,
                            onSelectAiModel = viewModel::setSelectedAiModel,
                            onGenerateStoryPromptFromTopic = viewModel::generateStoryPromptFromTopic,
                            onGenerateSeriesConceptFromTopic = viewModel::generateSeriesConceptFromTopic,
                            onGenerateStoryPromptFromAudio = viewModel::generateStoryPromptFromAudio,
                            onGenerateFullStoryFromAudio = viewModel::generateFullStoryFromAudio,
                            onGenerateDramaSeriesFromAudio = viewModel::generateDramaSeriesFromAudio,
                            onAddCharacterPhotos = viewModel::addCharacterPhotos,
                            onUpdateCharacterPhotoMeta = viewModel::updateCharacterPhotoMeta,
                            onRemoveCharacterPhoto = viewModel::removeCharacterPhoto,
                            onClearCharacterPhotos = viewModel::clearCharacterPhotos,
                            onClearPhotoCastError = viewModel::clearPhotoCastError,
                            onGenerateStoryPromptFromPhotos = viewModel::generateStoryPromptFromPhotosAndMedia,
                            onGenerateFullStoryFromPhotos = viewModel::generateFullStoryFromPhotosAndMedia,
                            onGenerateDramaSeriesFromPhotos = viewModel::generateDramaSeriesFromPhotosAndMedia,
                            onSelectDialect = viewModel::setSelectedDialect,
                            onSelectAudienceMode = viewModel::setSelectedAudienceMode,
                            onToggleAutoWardrobe = viewModel::setAutoWardrobeEnabled,
                            onToggleAutoVoiceMap = viewModel::setAutoVoiceMapEnabled,
                            onToggleAutoAmbienceSync = viewModel::setAutoAmbienceSyncEnabled,
                            onSaveCastToLibrary = viewModel::saveCastToSavedLibrary,
                            onDeleteSavedCastEntry = viewModel::deleteSavedPhotoCastEntry,
                            onPickCustomBackgroundPhoto = viewModel::setCustomBackgroundPhotoFromUri,
                            onClearPromptGenError = viewModel::clearPromptGenError,
                            onClearSeriesConceptError = viewModel::clearSeriesConceptError,
                            onGenerateAiBackground = viewModel::generateStudioLiveBackground,
                            onClearAiBackground = viewModel::clearStudioLiveBackground,
                            onPreviewSceneVoice = viewModel::previewStudioSceneVoice,
                            onCancelLiveGen = viewModel::cancelLiveStudioGeneration,
                            onDismissLiveGenError = viewModel::dismissLiveStudioError,
                            onOpenGeneratedEditor = { viewModel.openLiveGeneratedProject(toEditor = true) },
                            onOpenGeneratedStoryboard = { viewModel.openLiveGeneratedProject(toEditor = false) },
                            onOpenCharacterRigging = {
                                viewModel.clearTextureGenState()
                                viewModel.navigateTo(StudioRoute.CharacterRigging(seriesId = null, characterId = null))
                            },
                            onStartRecord = { viewModel.startAudioRecording(forSceneVoice = false) },
                            onStopRecord = { viewModel.stopAudioRecording(attachToSelectedScene = false) },
                            onPickAudio = viewModel::setPickedAudioForAnalysis,
                            onAnalyzeAudio = viewModel::analyzeSelectedAudio,
                            onUpdateSegmentText = viewModel::updateAnalyzedSegmentText,
                            onBuildFromAudio = viewModel::buildProjectFromAudioSegments,
                            onCreateSeries = viewModel::createDramaSeries
                        )

                        StudioRoute.Storyboard -> {
                            val project = uiState.activeProject
                            if (project != null) {
                                StoryboardScreen(
                                    project = project,
                                    onBack = { viewModel.navigateBack() },
                                    onUpdateScene = viewModel::updateScene,
                                    onMoveScene = viewModel::moveScene,
                                    onAddScene = viewModel::addBlankScene,
                                    onDuplicateScene = viewModel::duplicateScene,
                                    onDeleteScene = viewModel::deleteScene,
                                    onRegenerateScene = viewModel::regenerateScene,
                                    onOpenScriptStoryboard = {
                                        viewModel.navigateTo(StudioRoute.ScriptStoryboard(project.prompt))
                                    },
                                    onOpenEditor = { idx ->
                                        viewModel.selectSceneIndex(idx)
                                        viewModel.navigateTo(StudioRoute.Editor)
                                    }
                                )
                            } else {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    viewModel.navigateTo(StudioRoute.Home, clearStack = true)
                                }
                            }
                        }

                        StudioRoute.Editor -> {
                            val project = uiState.activeProject
                            if (project != null) {
                                EditorScreen(
                                    project = project,
                                    selectedSceneIndex = uiState.selectedSceneIndex,
                                    audioController = viewModel.audioController,
                                    isRecording = uiState.isRecording,
                                    recordingElapsedSec = uiState.recordingElapsedSec,
                                    isLowResPreview = uiState.isLowResPreview,
                                    onToggleLowRes = viewModel::toggleLowResPreview,
                                    onBack = { viewModel.navigateBack() },
                                    onSelectScene = viewModel::selectSceneIndex,
                                    onUpdateProject = viewModel::updateActiveProject,
                                    onUpdateScene = viewModel::updateScene,
                                    onGenerateVoice = viewModel::generateVoiceForCurrentScene,
                                    onGenerateAllVoices = viewModel::generateVoiceForAllScenes,
                                    onApplySubtitleStyleAll = viewModel::applySubtitleStyleToAll,
                                    onStartRecordVoice = { viewModel.startAudioRecording(forSceneVoice = true) },
                                    onStopRecordVoice = { viewModel.stopAudioRecording(attachToSelectedScene = true) },
                                    onAttachVoiceUri = viewModel::attachVoiceToCurrentScene,
                                    onSetBgMusic = viewModel::setBgMusicPreset,
                                    onOpenMultitrackTimeline = { viewModel.navigateTo(StudioRoute.TimelineEditor) },
                                    onOpenAiBackgroundSheet = viewModel::openAiBackgroundSheet,
                                    canUndo = uiState.canUndoEditor,
                                    canRedo = uiState.canRedoEditor,
                                    onUndo = viewModel::undoEditor,
                                    onRedo = viewModel::redoEditor,
                                    onPolishDialogue = viewModel::polishCurrentSceneDialogue,
                                    onAiAutoDirect = viewModel::aiAutoDirectCurrentProject,
                                    onSplitScene = viewModel::splitScene,
                                    seriesList = seriesList,
                                    onGoToExport = { viewModel.navigateTo(StudioRoute.Export) }
                                )
                            } else {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    viewModel.navigateTo(StudioRoute.Home, clearStack = true)
                                }
                            }
                        }

                        StudioRoute.TimelineEditor -> {
                            val project = uiState.activeProject
                            if (project != null) {
                                TimelineEditorScreen(
                                    project = project,
                                    audioController = viewModel.audioController,
                                    isRecording = uiState.isRecording,
                                    recordingElapsedSec = uiState.recordingElapsedSec,
                                    canUndo = uiState.canUndoTimeline,
                                    canRedo = uiState.canRedoTimeline,
                                    onBack = { viewModel.navigateBack() },
                                    onUndo = viewModel::undoTimeline,
                                    onRedo = viewModel::redoTimeline,
                                    onToggleVisualMode = {
                                        viewModel.updateActiveProject {
                                            it.copy(
                                                visualMode = if (it.visualMode == VisualMode.MODE_2D) VisualMode.MODE_3D else VisualMode.MODE_2D
                                            )
                                        }
                                    },
                                    onUpdateTimeline = viewModel::updateTimeline,
                                    onGenerateVoiceForScene = viewModel::generateVoiceClipAt,
                                    onStartRecordDialogue = { viewModel.startAudioRecording(forSceneVoice = false) },
                                    onStopRecordDialogue = viewModel::stopRecordingDialogueClip,
                                    onAddDialogueFromUri = viewModel::addDialogueClipFromUri
                                )
                            } else {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    viewModel.navigateTo(StudioRoute.Home, clearStack = true)
                                }
                            }
                        }

                        StudioRoute.SeriesList -> SeriesListScreen(
                            seriesList = seriesList,
                            onBack = { viewModel.navigateTo(StudioRoute.Home, clearStack = true) },
                            onCreateNewSeries = { viewModel.navigateTo(StudioRoute.Create(CreationMode.SERIES)) },
                            onOpenSeries = { s -> viewModel.navigateTo(StudioRoute.SeriesDetail(s.id)) },
                            onDeleteSeries = viewModel::deleteSeries
                        )

                        is StudioRoute.SeriesDetail -> {
                            val series = seriesList.firstOrNull { it.id == route.seriesId }
                            if (series != null) {
                                SeriesDetailScreen(
                                    series = series,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenStoryboardGenerator = { s, ep ->
                                        viewModel.navigateTo(StudioRoute.StoryboardGenerator(s.id, ep?.episodeNumber))
                                    },
                                    onOpenLinkedProject = { pid ->
                                        projects.firstOrNull { it.id == pid }?.let {
                                            viewModel.openProject(it, false)
                                        }
                                    },
                                    onAddCharacter = {
                                        viewModel.navigateTo(StudioRoute.CharacterDesigner(series.id, null))
                                    },
                                    onEditCharacter = { ch ->
                                        viewModel.navigateTo(StudioRoute.CharacterDesigner(series.id, ch.id))
                                    },
                                    onUpdateSeriesInfo = viewModel::updateSeriesInfo,
                                    onAddEpisode = viewModel::addSeriesEpisode,
                                    isBatchBuilding = uiState.liveStudioGen.isBatchBuildingEpisodes,
                                    batchProgressText = uiState.liveStudioGen.batchSeriesProgress,
                                    onBatchGenerateEpisodes = viewModel::batchGenerateAllEpisodes,
                                    onBuildSeriesTrailer = viewModel::buildSeriesTrailerProject,
                                    onSaveCastToLibrary = viewModel::saveCastToSavedLibrary
                                )
                            } else {
                                SeriesListScreen(
                                    seriesList = seriesList,
                                    onBack = { viewModel.navigateTo(StudioRoute.Home, clearStack = true) },
                                    onCreateNewSeries = { viewModel.navigateTo(StudioRoute.Create(CreationMode.SERIES)) },
                                    onOpenSeries = { s -> viewModel.navigateTo(StudioRoute.SeriesDetail(s.id)) },
                                    onDeleteSeries = viewModel::deleteSeries
                                )
                            }
                        }

                        is StudioRoute.CharacterDesigner -> {
                            val series = seriesList.firstOrNull { it.id == route.seriesId }
                            if (series != null) {
                                val existingEntry = route.characterId?.let { cid ->
                                    series.characters.firstOrNull { it.id == cid }
                                }
                                CharacterDesignerScreen(
                                    seriesTitle = series.title,
                                    initialEntry = existingEntry,
                                    onBack = { viewModel.navigateBack() },
                                    onSave = { entry, syncToEpisodes ->
                                        viewModel.saveSeriesCharacter(series.id, entry, syncToEpisodes)
                                    },
                                    onOpenRigging = { entry ->
                                        viewModel.saveCharacterDraftAndOpenRigging(series.id, entry)
                                    },
                                    onDelete = if (existingEntry != null) {
                                        { charId -> viewModel.deleteSeriesCharacter(series.id, charId) }
                                    } else null
                                )
                            } else {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    viewModel.navigateTo(StudioRoute.Home, clearStack = true)
                                }
                            }
                        }

                        is StudioRoute.CharacterRigging -> {
                            val series = route.seriesId?.let { sid -> seriesList.firstOrNull { it.id == sid } }
                            val existingEntry = route.characterId?.let { cid ->
                                series?.characters?.firstOrNull { it.id == cid }
                            }
                            CharacterRiggingScreen(
                                title = series?.title ?: "কাস্টম চরিত্র স্টুডিও",
                                initialEntry = existingEntry,
                                hasParentSeries = series != null,
                                textureGenState = uiState.textureGenState,
                                onGenerateTexture = viewModel::generateCostumeTexture,
                                onCancelTextureGen = viewModel::cancelTextureGeneration,
                                onClearTextureState = viewModel::clearTextureGenState,
                                onBack = { viewModel.navigateBack() },
                                onSave = { entry, syncToEpisodes ->
                                    viewModel.saveRiggedCharacter(route.seriesId, entry, syncToEpisodes)
                                }
                            )
                        }

                        is StudioRoute.StoryboardGenerator -> {
                            val series = seriesList.firstOrNull { it.id == route.seriesId }
                            if (series != null) {
                                SeriesStoryboardGeneratorScreen(
                                    series = series,
                                    initialEpisodeNumber = route.episodeNumber,
                                    draftSummary = uiState.draftScriptboardSummary,
                                    draftScenes = uiState.draftScriptboardScenes,
                                    draftVisualMode = uiState.draftScriptboardVisualMode,
                                    draftAspectRatio = uiState.draftScriptboardAspectRatio,
                                    draftModelUsed = uiState.draftScriptboardModelUsed,
                                    onBack = { viewModel.navigateBack() },
                                    onPrepareEpisode = viewModel::prepareScriptboardDraft,
                                    onGenerateScriptboard = viewModel::generateSeriesScriptboardDraft,
                                    onUpdateDraftSummary = viewModel::updateDraftScriptboardSummary,
                                    onUpdateDraftScene = viewModel::updateDraftScriptboardScene,
                                    onMoveDraftScene = viewModel::moveDraftScriptboardScene,
                                    onDeleteDraftScene = viewModel::deleteDraftScriptboardScene,
                                    onRegenerateDraftScene = viewModel::regenerateDraftScriptboardScene,
                                    onSaveAndOpen = viewModel::saveDraftScriptboardAndOpen
                                )
                            } else {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    viewModel.navigateTo(StudioRoute.Home, clearStack = true)
                                }
                            }
                        }

                        is StudioRoute.ScriptStoryboard -> {
                            ScriptStoryboardScreen(
                                initialScript = route.initialScript,
                                availableSeries = seriesList,
                                draftTitle = uiState.scriptDraftTitle,
                                draftSummary = uiState.scriptDraftSummary,
                                draftScenes = uiState.scriptDraftScenes,
                                draftVisualMode = uiState.scriptDraftVisualMode,
                                draftAspectRatio = uiState.scriptDraftAspectRatio,
                                draftModelUsed = uiState.scriptDraftModelUsed,
                                draftScriptText = uiState.scriptDraftText,
                                onBack = { viewModel.navigateBack() },
                                onGenerateBreakdown = viewModel::generateStoryboardFromScript,
                                onUpdateTitle = viewModel::updateScriptDraftTitle,
                                onUpdateSummary = viewModel::updateScriptDraftSummary,
                                onUpdateScene = viewModel::updateScriptDraftScene,
                                onMoveScene = viewModel::moveScriptDraftScene,
                                onDeleteScene = viewModel::deleteScriptDraftScene,
                                onAddBlankPanel = viewModel::addBlankScriptDraftPanel,
                                onRegeneratePanel = viewModel::regenerateScriptDraftPanel,
                                onSaveAndOpen = viewModel::saveScriptDraftAndOpen
                            )
                        }

                        StudioRoute.Export -> {
                            val project = uiState.activeProject
                            if (project != null) {
                                ExportScreen(
                                    project = project,
                                    exportedFile = uiState.exportedVideoFile,
                                    savedGalleryUri = uiState.savedGalleryUri,
                                    publishingMetadata = uiState.publishingMetadata,
                                    onBack = { viewModel.navigateBack() },
                                    onStartExport = viewModel::startVideoExport,
                                    onSaveToGallery = viewModel::saveExportToGallery,
                                    onExportSrt = viewModel::exportAndShareSrt,
                                    onExportContactSheet = viewModel::exportAndShareContactSheet,
                                    onExportPoster = viewModel::exportAndSharePoster,
                                    onExportProThumbnail = viewModel::exportAndShareProThumbnail,
                                    onExportScriptTxt = viewModel::exportAndShareScriptTxt,
                                    onExportJsonBackup = viewModel::exportAndShareJsonBackup,
                                    onImportJsonBackup = viewModel::importProjectFromJson,
                                    onDuplicateNextEpisode = viewModel::duplicateActiveProjectAsNextEpisode,
                                    onExportBanglaPdfManual = viewModel::exportAndShareBanglaPdfManual,
                                    onGeneratePublishingKit = viewModel::generatePublishingKit,
                                    onApplySubtitleStyleAll = viewModel::applySubtitleStyleToAll,
                                    onApplyPlatformPreset = viewModel::applyExportPlatformPreset,
                                    onApplyBackgroundAll = viewModel::applyBackgroundToAllScenes,
                                    onTrimLongScenes = viewModel::trimLongScenesForPacing,
                                    onAutoSyncDurations = viewModel::autoSyncSceneDurations,
                                    onApplyColorGradingPack = viewModel::applyColorGradingPack,
                                    onShowInfo = viewModel::showInfo
                                )
                            } else {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    viewModel.navigateTo(StudioRoute.Home, clearStack = true)
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.showBackgroundSheet) {
                SceneBackgroundSheet(
                    bgGenState = uiState.bgGenState,
                    savedBackgroundPaths = uiState.savedBackgroundPaths,
                    aspectRatio = uiState.activeProject?.aspectRatio ?: AspectRatioOption.LANDSCAPE,
                    onGenerate = viewModel::generateSceneBackground,
                    onCancel = viewModel::cancelBackgroundGeneration,
                    onApplyBackground = if (uiState.currentRoute is StudioRoute.Editor) {
                        viewModel::applyBackgroundToCurrentScene
                    } else null,
                    onDismiss = viewModel::dismissAiBackgroundSheet
                )
            }

            // Global Async Progress + Cancel Overlay (PRD Mandatory Rule)
            AsyncProgressOverlay(
                task = uiState.asyncTask,
                onCancel = viewModel::cancelActiveTask
            )
        }
    }
    }
}
