package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.BanglaDialect
import com.example.core.CrashReportStore
import com.example.core.ModelConfig
import com.example.core.StoryAudienceMode
import com.example.core.StoryDirectorPresets
import com.example.data.ai.AiStudioRepository
import com.example.data.ai.DetailedTranscriptResult
import com.example.data.ai.VoiceChatMessage
import com.example.data.cloud.FirestoreStudioRepository
import com.example.data.local.ChannelBrandingStore
import com.example.data.local.DialogueLabLine
import com.example.data.local.DialogueLabStore
import com.example.data.local.SavedPhotoCastStore
import com.example.data.local.StudioDatabase
import com.example.data.local.StudioRepository
import com.example.media.BanglaPdfManualGenerator
import com.example.media.CharacterPhotoHelper
import com.example.media.CharacterPhotoRef
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioSegment
import com.example.data.model.BackgroundTheme
import com.example.data.model.BgMusicPreset
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CinemaFilter
import com.example.data.model.CreationMode
import com.example.data.model.DialogueAudioClip
import com.example.data.model.DramaSeries
import com.example.data.model.EpisodePlan
import com.example.data.model.ExportQuality
import com.example.data.model.FrameOverlay
import com.example.data.model.PublishingMetadata
import com.example.data.model.SceneSpec
import com.example.data.model.SfxPreset
import com.example.data.model.StarterTemplate
import com.example.data.model.StudioProject
import com.example.data.model.StudioStarterCast
import com.example.data.model.SubtitleStyle
import com.example.data.model.TimeOfDay
import com.example.data.model.TimelineState
import com.example.data.model.VisualMode
import com.example.data.model.VoicePreset
import com.example.media.AudioController
import com.example.media.VideoExporter
import com.example.ui.renderer.CostumeTextureHelper
import com.example.ui.screens.BgGenUiState
import com.example.ui.screens.TextureGenUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "StudioViewModel"

sealed interface StudioRoute {
    data object Home : StudioRoute
    data class Create(
        val initialMode: CreationMode = CreationMode.PROMPT,
        val initialPrompt: String = ""
    ) : StudioRoute
    data object Storyboard : StudioRoute
    data object Editor : StudioRoute
    data object TimelineEditor : StudioRoute
    data object VoiceTools : StudioRoute
    data object SeriesList : StudioRoute
    data class SeriesDetail(val seriesId: String) : StudioRoute
    data class CharacterDesigner(val seriesId: String, val characterId: String? = null) : StudioRoute
    data class CharacterRigging(val seriesId: String? = null, val characterId: String? = null) : StudioRoute
    data class StoryboardGenerator(val seriesId: String, val episodeNumber: Int? = null) : StudioRoute
    data class ScriptStoryboard(val initialScript: String = "") : StudioRoute
    data object Export : StudioRoute
}

data class AsyncTaskState(
    val isRunning: Boolean = false,
    val title: String = "",
    val statusText: String = "",
    val progress: Float? = null // null = indeterminate
)

data class LiveStudioGenState(
    val isStreaming: Boolean = false,
    val isEnhancingPrompt: Boolean = false,
    val isGeneratingStoryPrompt: Boolean = false,
    val isGeneratingSeriesConcept: Boolean = false,
    val isGeneratingBackground: Boolean = false,
    val selectedAiModelId: String = ModelConfig.AUTO_MODEL_ID,
    val lastPromptModelUsed: String = "",
    val seriesConceptModelUsed: String = "",
    val promptGenStatus: String = "",
    val seriesConceptStatus: String = "",
    val promptGenError: String? = null,
    val seriesConceptError: String? = null,
    val statusText: String = "",
    val modelId: String = "",
    val streamTitle: String = "",
    val streamSummary: String = "",
    val streamedScenes: List<SceneSpec> = emptyList(),
    val targetSceneCount: Int = 5,
    val charsReceived: Int = 0,
    val autoProduceStage: String = "", // "", "storyboard", "direct", "voice", "done"
    val voicesGeneratedCount: Int = 0,
    val studioBackgroundPath: String? = null,
    val characterPhotos: List<CharacterPhotoRef> = emptyList(),
    val photoDerivedCast: List<CharacterBibleEntry> = emptyList(),
    val isAnalyzingCharacterPhotos: Boolean = false,
    val photoCastStatus: String = "",
    val photoCastError: String? = null,
    val lastPhotoCastModelUsed: String = "",
    val selectedDialect: BanglaDialect = BanglaDialect.STANDARD,
    val selectedAudienceMode: StoryAudienceMode = StoryAudienceMode.FAMILY_DRAMA,
    val autoWardrobeEnabled: Boolean = true,
    val autoVoiceMapEnabled: Boolean = true,
    val autoAmbienceSyncEnabled: Boolean = true,
    val savedPhotoCast: List<CharacterBibleEntry> = emptyList(),
    val isBatchBuildingEpisodes: Boolean = false,
    val batchSeriesProgress: String = "",
    val completedProject: StudioProject? = null,
    val errorMessage: String? = null
)

data class StudioUiState(
    val currentRoute: StudioRoute = StudioRoute.Home,
    val activeProject: StudioProject? = null,
    val selectedSceneIndex: Int = 0,
    val asyncTask: AsyncTaskState = AsyncTaskState(),
    val lastModelUsed: String = "",
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    // Audio-to-Animation workflow state
    val recordedAudioPath: String? = null,
    val recordedAudioDurationSec: Double = 0.0,
    val isRecording: Boolean = false,
    val recordingElapsedSec: Int = 0,
    val recordingAmplitude: Float = 0f,
    val analyzedSegments: List<AudioSegment> = emptyList(),
    val audioSummary: String = "",
    // Export state
    val exportedVideoFile: File? = null,
    val savedGalleryUri: Uri? = null,
    val isLowResPreview: Boolean = false,
    // Series Storyboard Generator Draft state
    val draftScriptboardSeriesId: String? = null,
    val draftScriptboardEpisodeNumber: Int? = null,
    val draftScriptboardSummary: String = "",
    val draftScriptboardScenes: List<SceneSpec> = emptyList(),
    val draftScriptboardVisualMode: VisualMode = VisualMode.MODE_2D,
    val draftScriptboardAspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT,
    val draftScriptboardModelUsed: String = "",
    // Multitrack Timeline Undo/Redo flags
    val canUndoTimeline: Boolean = false,
    val canRedoTimeline: Boolean = false,
    // Editor Undo/Redo flags
    val canUndoEditor: Boolean = false,
    val canRedoEditor: Boolean = false,
    // Cloud Sync status
    val cloudSyncLabel: String = "ক্লাউড সিঙ্ক প্রস্তুত...",
    // AI Voice Tools state
    val transcriptAudioPath: String? = null,
    val transcriptResult: DetailedTranscriptResult? = null,
    val voiceChatMessages: List<VoiceChatMessage> = emptyList(),
    val isVoiceChatStreaming: Boolean = false,
    val translatedText: String = "",
    val isTranslating: Boolean = false,
    // Character Rigging & AI Texture Gen state
    val textureGenState: TextureGenUiState = TextureGenUiState.Idle,
    // Automated AI Script-to-Storyboard Draft state
    val scriptDraftText: String = "",
    val scriptDraftTitle: String = "",
    val scriptDraftSummary: String = "",
    val scriptDraftScenes: List<SceneSpec> = emptyList(),
    val scriptDraftVisualMode: VisualMode = VisualMode.MODE_2D,
    val scriptDraftAspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE,
    val scriptDraftModelUsed: String = "",
    // AI Scene Background Art Generator state
    val bgGenState: BgGenUiState = BgGenUiState.Idle,
    val savedBackgroundPaths: List<String> = emptyList(),
    val showBackgroundSheet: Boolean = false,
    // AI Publishing Metadata Kit state
    val publishingMetadata: PublishingMetadata? = null,
    // Main 2D/3D Animation Studio live streaming generation state
    val liveStudioGen: LiveStudioGenState = LiveStudioGenState(),
    // Persisted bilingual UI language (Bengali default with English toggle)
    val appLanguage: AppLanguage = AppLanguage.BN
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = StudioDatabase.getInstance(application)
    private val repository = StudioRepository(database.studioDao())
    private val cloudRepository = FirestoreStudioRepository(application)
    private val aiRepository = AiStudioRepository()
    val audioController = AudioController(application)

    val projects: StateFlow<List<StudioProject>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesList: StateFlow<List<DramaSeries>> = repository.allSeries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val backStack = mutableListOf<StudioRoute>()
    private var activeJob: Job? = null
    private var recordingTimerJob: Job? = null
    private var voiceToolJob: Job? = null
    private var textureGenJob: Job? = null
    private var bgGenJob: Job? = null
    private var liveStudioJob: Job? = null
    private var promptEnhanceJob: Job? = null
    private var storyPromptJob: Job? = null
    private var seriesConceptJob: Job? = null
    private val projectSyncJobs = mutableMapOf<String, Job>()
    private val timelineUndoStack = mutableListOf<TimelineState>()
    private val timelineRedoStack = mutableListOf<TimelineState>()
    private val editorUndoStack = mutableListOf<StudioProject>()
    private val editorRedoStack = mutableListOf<StudioProject>()
    private var lastEditorUndoPushMs: Long = 0L

    private var studioBgJob: Job? = null
    private val prefs by lazy {
        application.getSharedPreferences("studio_prefs", android.content.Context.MODE_PRIVATE)
    }

    init {
        runCatching { audioController.ensureTtsInitialized() }
            .onFailure { CrashReportStore.recordNonFatal(application, "TtsInit", it) }
        val savedLang = runCatching {
            AppLanguage.fromCode(prefs.getString("app_language", AppLanguage.BN.code))
        }.getOrDefault(AppLanguage.BN)
        val savedCast = runCatching { SavedPhotoCastStore.loadAll(application) }.getOrDefault(emptyList())
        _uiState.update {
            it.copy(
                appLanguage = savedLang,
                liveStudioGen = it.liveStudioGen.copy(savedPhotoCast = savedCast)
            )
        }
        runCatching { Firebase.auth.currentUser?.uid }.getOrNull()?.let { uid ->
            startCloudSync(uid)
        }
        runCatching { refreshSavedBackgrounds() }
            .onFailure { CrashReportStore.recordNonFatal(application, "BgScan", it) }
    }

    fun toggleAppLanguage() {
        val next = _uiState.value.appLanguage.toggled()
        prefs.edit().putString("app_language", next.code).apply()
        _uiState.update { it.copy(appLanguage = next) }
    }

    private fun startCloudSync(uid: String) {
        viewModelScope.launch {
            try {
                cloudRepository.observeProjects(uid).collect { remoteProjects ->
                    remoteProjects.forEach { repository.mergeRemoteProject(it) }
                    _uiState.update {
                        it.copy(cloudSyncLabel = "ক্লাউড সিঙ্ক সক্রিয় (${remoteProjects.size}টি প্রজেক্ট)")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fsErr = generateSequence(e as Throwable?) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                Log.w(TAG, "Project cloud sync stopped: ${fsErr?.code ?: e.message}")
                _uiState.update { it.copy(cloudSyncLabel = "অফলাইন মোড (লোকালে সেভ হচ্ছে)") }
            }
        }
        viewModelScope.launch {
            try {
                cloudRepository.observeSeries(uid).collect { remoteSeries ->
                    remoteSeries.forEach { repository.mergeRemoteSeries(it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fsErr = generateSequence(e as Throwable?) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                Log.w(TAG, "Series cloud sync stopped: ${fsErr?.code ?: e.message}")
            }
        }
    }

    private fun syncProjectToCloudDebounced(project: StudioProject, immediate: Boolean = false) {
        if (Firebase.auth.currentUser == null) return
        projectSyncJobs[project.id]?.cancel()
        projectSyncJobs[project.id] = viewModelScope.launch {
            if (!immediate) delay(600L)
            val res = cloudRepository.upsertProject(project)
            if (res.isFailure) {
                Log.w(TAG, "Cloud upsertProject failed for ${project.id}: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    private fun syncSeriesToCloud(series: DramaSeries) {
        if (Firebase.auth.currentUser == null) return
        viewModelScope.launch {
            val res = cloudRepository.upsertSeries(series)
            if (res.isFailure) {
                Log.w(TAG, "Cloud upsertSeries failed for ${series.id}: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun manualCloudSync() {
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            _uiState.update { it.copy(infoMessage = "ক্লাউড সিঙ্কের জন্য Google Sign-In প্রয়োজন।") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(cloudSyncLabel = "সিঙ্ক হচ্ছে...") }
            var failed = 0
            projects.value.forEach { p ->
                if (cloudRepository.upsertProject(p).isFailure) failed++
            }
            seriesList.value.forEach { s ->
                if (cloudRepository.upsertSeries(s).isFailure) failed++
            }
            val label = if (failed == 0) {
                "ক্লাউড সিঙ্ক সম্পন্ন (${projects.value.size}টি প্রজেক্ট)"
            } else {
                "আংশিক সিঙ্ক ($failed টি ব্যর্থ)"
            }
            _uiState.update { it.copy(cloudSyncLabel = label, infoMessage = label) }
        }
    }

    fun launchStarterTemplate(template: StarterTemplate) {
        viewModelScope.launch {
            val project = template.builder()
            repository.saveProject(project)
            syncProjectToCloudDebounced(project, immediate = true)
            timelineUndoStack.clear()
            timelineRedoStack.clear()
            _uiState.update {
                it.copy(
                    activeProject = project,
                    selectedSceneIndex = 0,
                    exportedVideoFile = null,
                    savedGalleryUri = null,
                    canUndoTimeline = false,
                    canRedoTimeline = false,
                    infoMessage = "\"${template.title}\" টেমপ্লেট চালু হয়েছে!"
                )
            }
            navigateTo(StudioRoute.Editor)
        }
    }

    fun applySubtitleStyleToAll(style: SubtitleStyle) {
        updateActiveProject { project ->
            project.copy(scenes = project.scenes.map { it.copy(subtitleStyle = style) })
        }
        _uiState.update { it.copy(infoMessage = "সব দৃশ্যে \"${style.labelBn}\" সাবটাইটেল প্রয়োগ হয়েছে।") }
    }

    fun applyExportPlatformPreset(ratio: AspectRatioOption, subtitleStyle: SubtitleStyle) {
        updateActiveProject { project ->
            project.copy(
                aspectRatio = ratio,
                scenes = project.scenes.map { it.copy(subtitleStyle = subtitleStyle) }
            )
        }
        _uiState.update {
            it.copy(infoMessage = "${ratio.labelBn} এবং \"${subtitleStyle.labelBn}\" প্রিসেট প্রয়োগ হয়েছে।")
        }
    }

    fun applyBackgroundToAllScenes(theme: BackgroundTheme) {
        updateActiveProject { project ->
            project.copy(scenes = project.scenes.map { it.copy(backgroundTheme = theme) })
        }
        _uiState.update {
            it.copy(infoMessage = "সব দৃশ্যে \"${theme.labelBn}\" ব্যাকগ্রাউন্ড প্রয়োগ হয়েছে।")
        }
    }

    fun trimLongScenesForPacing(maxSec: Double = 6.5) {
        var changedCount = 0
        updateActiveProject { project ->
            project.copy(
                scenes = project.scenes.map { sc ->
                    if (sc.durationSec > 8.0) {
                        changedCount++
                        sc.copy(durationSec = maxSec)
                    } else {
                        sc
                    }
                }
            )
        }
        _uiState.update {
            it.copy(
                infoMessage = if (changedCount > 0) {
                    "${changedCount}টি দীর্ঘ দৃশ্য ${"%.1f".format(maxSec)} সেকেন্ডে ছোট করা হয়েছে।"
                } else {
                    "কোনো দৃশ্য ৮ সেকেন্ডের বেশি নয়।"
                }
            )
        }
    }

    fun autoSyncSceneDurations() {
        updateActiveProject { project ->
            project.copy(
                scenes = project.scenes.map { sc ->
                    val text = sc.dialogue.ifBlank { sc.narration }.trim()
                    val raw = if (text.isEmpty()) 4.5 else (3.0 + text.length / 13.0)
                    val rounded = (kotlin.math.round(raw * 2.0) / 2.0).coerceIn(3.0, 12.0)
                    sc.copy(durationSec = rounded)
                }
            )
        }
        _uiState.update {
            it.copy(infoMessage = "বাংলা সংলাপের দৈর্ঘ্য অনুযায়ী সব দৃশ্যের সময় স্বয়ংক্রিয়ভাবে সেট হয়েছে!")
        }
    }

    fun applyColorGradingPack(
        labelBn: String,
        filter: CinemaFilter,
        timeOfDay: TimeOfDay,
        overlay: FrameOverlay
    ) {
        updateActiveProject { project ->
            project.copy(
                cinemaFilter = filter,
                scenes = project.scenes.map { sc ->
                    sc.copy(timeOfDay = timeOfDay, frameOverlay = overlay)
                }
            )
        }
        _uiState.update {
            it.copy(infoMessage = "সব দৃশ্যে \"$labelBn\" কালার গ্রেডিং প্রয়োগ হয়েছে!")
        }
    }

    fun saveDialogueLabAsProject(
        title: String,
        lines: List<DialogueLabLine>,
        ambiencePreset: SfxPreset,
        openingSfxPreset: SfxPreset,
        ambienceVolume: Float,
        openingSfxVolume: Float
    ) {
        if (lines.isEmpty()) return
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val customChars = DialogueLabStore.getCustomCharacters(ctx).map { it.toBibleEntry() }
            val customSounds = DialogueLabStore.getCustomSounds(ctx)
            val allCast = StudioStarterCast.all + seriesList.value.flatMap { it.characters } + customChars
            val now = System.currentTimeMillis()
            val scenes = lines.mapIndexed { idx, line ->
                val matchedChar = allCast.firstOrNull {
                    it.id == line.speakerId || it.name.equals(line.speakerName, ignoreCase = true)
                } ?: StudioStarterCast.bangladeshiFamily.first()
                val effectiveSfx = when {
                    line.sfxPreset != SfxPreset.NONE -> line.sfxPreset
                    idx == 0 && openingSfxPreset != SfxPreset.NONE -> openingSfxPreset
                    ambiencePreset != SfxPreset.NONE -> ambiencePreset
                    else -> SfxPreset.NONE
                }
                val matchedCustomSound = line.customSfxId?.let { id ->
                    customSounds.firstOrNull { it.id == id }
                }
                val noteParts = buildList {
                    if (idx == 0 && openingSfxPreset != SfxPreset.NONE) add("Opening SFX: ${openingSfxPreset.labelBn}")
                    if (ambiencePreset != SfxPreset.NONE) add("Ambience: ${ambiencePreset.labelBn}")
                    if (matchedCustomSound != null) add("Custom SFX: ${matchedCustomSound.name}")
                    if (!line.voiceAudioPath.isNullOrBlank()) add("Self-Dubbed Audio")
                    if (line.voiceEffect.id != "none") add("FX: ${line.voiceEffect.labelBn}")
                    add("Voice: ${line.ageProfile.labelBn} (P:${"%.2f".format(line.pitch)}, R:${"%.2f".format(line.speechRate)})")
                }
                val effectiveVolume = if (idx == 0 && openingSfxPreset != SfxPreset.NONE && line.sfxPreset == SfxPreset.NONE) {
                    openingSfxVolume
                } else {
                    ambienceVolume
                }
                SceneSpec(
                    id = UUID.randomUUID().toString(),
                    order = idx,
                    title = "${line.speakerName} • ${line.backgroundTheme.labelBn}",
                    narration = line.text,
                    dialogue = line.text,
                    speakerName = line.speakerName,
                    emotion = line.emotion,
                    durationSec = line.durationSec.coerceIn(3.0, 12.0),
                    backgroundTheme = line.backgroundTheme,
                    sfxPreset = effectiveSfx,
                    sfxVolume = effectiveVolume.coerceIn(0.10f, 1.0f),
                    customSfxPath = matchedCustomSound?.filePath,
                    customSfxName = matchedCustomSound?.name.orEmpty(),
                    voiceAudioPath = line.voiceAudioPath,
                    voiceEffect = line.voiceEffect,
                    shotNotes = noteParts.joinToString(" | "),
                    voicePreset = matchedChar.voicePreset,
                    subtitleStyle = SubtitleStyle.KARAOKE_POP,
                    characters = listOf(
                        matchedChar.toSceneCharacter(
                            action = CharacterAction.TALK,
                            emotionOverride = line.emotion
                        )
                    )
                )
            }
            val totalDur = scenes.sumOf { it.durationSec }.toInt().coerceAtLeast(5)
            val project = StudioProject(
                id = UUID.randomUUID().toString(),
                title = title.trim().ifBlank { "ডায়লগ ল্যাব প্রজেক্ট" },
                mode = CreationMode.PROMPT,
                visualMode = VisualMode.MODE_2D,
                style = "বাংলাদেশি নাটক",
                language = "বাংলা",
                aspectRatio = AspectRatioOption.PORTRAIT,
                totalDurationSec = totalDur,
                prompt = title,
                bgMusicPreset = BgMusicPreset.CALM,
                bgMusicVolume = 0.18f,
                summary = "Ambience: ${ambiencePreset.labelBn} • Opening SFX: ${openingSfxPreset.labelBn}",
                scenes = scenes,
                updatedAt = now,
                createdAt = now
            )
            repository.saveProject(project)
            syncProjectToCloudDebounced(project, immediate = true)
            timelineUndoStack.clear()
            timelineRedoStack.clear()
            _uiState.update {
                it.copy(
                    activeProject = project,
                    selectedSceneIndex = 0,
                    exportedVideoFile = null,
                    savedGalleryUri = null,
                    canUndoTimeline = false,
                    canRedoTimeline = false,
                    infoMessage = "\"${project.title}\" (Ambience ও SFX সহ) প্রজেক্টে সংরক্ষিত হয়েছে!"
                )
            }
            navigateTo(StudioRoute.Editor)
        }
    }

    fun navigateTo(route: StudioRoute, clearStack: Boolean = false) {
        audioController.stopVoice()
        audioController.stopBackgroundMusic()
        if (clearStack) {
            backStack.clear()
        } else if (_uiState.value.currentRoute != route) {
            backStack.add(_uiState.value.currentRoute)
        }
        _uiState.update { it.copy(currentRoute = route) }
    }

    fun navigateBack(): Boolean {
        audioController.stopVoice()
        audioController.stopBackgroundMusic()
        if (backStack.isNotEmpty()) {
            val prev = backStack.removeAt(backStack.lastIndex)
            _uiState.update { it.copy(currentRoute = prev) }
            return true
        }
        if (_uiState.value.currentRoute != StudioRoute.Home) {
            _uiState.update { it.copy(currentRoute = StudioRoute.Home) }
            return true
        }
        return false
    }

    fun cancelActiveTask() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            it.copy(
                asyncTask = AsyncTaskState(isRunning = false),
                infoMessage = "কাজটি বাতিল করা হয়েছে।"
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearInfo() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    private fun formatAiError(prefix: String, e: Exception): String {
        val raw = e.localizedMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        val isEn = _uiState.value.appLanguage == AppLanguage.EN
        return if ("app check" in lower || "403" in lower || "attestation" in lower) {
            if (isEn) {
                "$prefix: Firebase App Check token rejected ($raw). Open Home → Shield icon (Diagnostics) to refresh token or check status."
            } else {
                "$prefix: Firebase App Check টোকেন যাচাই হয়নি ($raw)। হোম → ডায়াগনস্টিকস আইকন থেকে টোকেন রিফ্রেশ বা যাচাই করুন।"
            }
        } else if (raw.isNotBlank()) {
            "$prefix: $raw"
        } else {
            if (isEn) "$prefix: Network or AI error" else "$prefix: নেটওয়ার্ক বা AI ত্রুটি"
        }
    }

    fun toggleLowResPreview() {
        _uiState.update { it.copy(isLowResPreview = !it.isLowResPreview) }
    }

    fun openProject(project: StudioProject, goToEditor: Boolean = false) {
        timelineUndoStack.clear()
        timelineRedoStack.clear()
        editorUndoStack.clear()
        editorRedoStack.clear()
        lastEditorUndoPushMs = 0L
        _uiState.update {
            it.copy(
                activeProject = project,
                selectedSceneIndex = 0,
                exportedVideoFile = null,
                savedGalleryUri = null,
                publishingMetadata = null,
                canUndoTimeline = false,
                canRedoTimeline = false,
                canUndoEditor = false,
                canRedoEditor = false
            )
        }
        navigateTo(if (goToEditor) StudioRoute.Editor else StudioRoute.Storyboard)
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            val source = projects.value.firstOrNull { it.id == projectId } ?: repository.getProject(projectId) ?: return@launch
            val now = System.currentTimeMillis()
            val clonedScenes = source.scenes.map { sc ->
                sc.copy(
                    id = UUID.randomUUID().toString(),
                    characters = sc.characters.map { ch -> ch.copy(id = UUID.randomUUID().toString()) }
                )
            }
            val copy = source.copy(
                id = UUID.randomUUID().toString(),
                title = "${source.title.take(36)} (কপি)",
                scenes = clonedScenes,
                timeline = null,
                createdAt = now,
                updatedAt = now
            )
            repository.saveProject(copy)
            syncProjectToCloudDebounced(copy, immediate = true)
            _uiState.update { it.copy(infoMessage = "\"${source.title}\" এর কপি তৈরি হয়েছে!") }
        }
    }

    fun renameProject(projectId: String, newTitle: String) {
        val clean = newTitle.trim().take(60)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val source = projects.value.firstOrNull { it.id == projectId } ?: repository.getProject(projectId) ?: return@launch
            val updated = source.copy(title = clean, updatedAt = System.currentTimeMillis())
            repository.saveProject(updated)
            syncProjectToCloudDebounced(updated, immediate = true)
            if (_uiState.value.activeProject?.id == projectId) {
                _uiState.update { it.copy(activeProject = updated) }
            }
            _uiState.update { it.copy(infoMessage = "প্রজেক্টের নাম \"$clean\" হিসেবে সেভ হয়েছে।") }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectSyncJobs[projectId]?.cancel()
            repository.deleteProject(projectId)
            if (Firebase.auth.currentUser != null) {
                cloudRepository.deleteProject(projectId)
            }
            if (_uiState.value.activeProject?.id == projectId) {
                _uiState.update { it.copy(activeProject = null) }
            }
            _uiState.update { it.copy(infoMessage = "প্রজেক্ট মুছে ফেলা হয়েছে।") }
        }
    }

    fun selectSceneIndex(index: Int) {
        val count = _uiState.value.activeProject?.scenes?.size ?: 0
        if (index in 0 until count) {
            _uiState.update { it.copy(selectedSceneIndex = index) }
        }
    }

    // ---- PROMPT TO VIDEO ----
    fun generateFromPrompt(
        promptText: String,
        style: String,
        language: String,
        durationSec: Int,
        aspectRatio: AspectRatioOption,
        visualMode: VisualMode
    ) {
        if (promptText.isBlank()) {
            _uiState.update { it.copy(errorMessage = "অনুগ্রহ করে আপনার গল্প বা প্রম্পট লিখুন।") }
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "স্টোরিবোর্ড তৈরি হচ্ছে",
                        statusText = "AI-এর সাথে সংযোগ হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val result = aiRepository.generateStoryboardFromPrompt(
                    promptText = promptText,
                    style = style,
                    language = language,
                    targetDurationSec = durationSec,
                    visualModeLabel = visualMode.labelBn,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                val project = StudioProject(
                    id = UUID.randomUUID().toString(),
                    title = result.title,
                    mode = CreationMode.PROMPT,
                    visualMode = visualMode,
                    style = style,
                    language = language,
                    aspectRatio = aspectRatio,
                    totalDurationSec = durationSec,
                    prompt = promptText,
                    summary = result.summary,
                    scenes = result.scenes
                )
                repository.saveProject(project)
                syncProjectToCloudDebounced(project, immediate = true)
                _uiState.update {
                    it.copy(
                        activeProject = project,
                        selectedSceneIndex = 0,
                        lastModelUsed = result.modelUsed,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "${result.scenes.size}টি দৃশ্য সফলভাবে তৈরি ও সেভ হয়েছে!"
                    )
                }
                navigateTo(StudioRoute.Storyboard)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prompt storyboard generation failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("স্টোরিবোর্ড তৈরি ব্যর্থ", e)
                    )
                }
            }
        }
    }

    // ---- LIVE 2D/3D ANIMATION STUDIO STREAMING ----
    fun generateLiveStudioFromPrompt(
        promptText: String,
        style: String,
        language: String,
        durationSec: Int,
        aspectRatio: AspectRatioOption,
        visualMode: VisualMode,
        backgroundTheme: BackgroundTheme,
        selectedCharacters: List<CharacterBibleEntry>,
        autoProduce: Boolean = false
    ) {
        if (promptText.isBlank()) {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        errorMessage = if (it.appLanguage == AppLanguage.EN) {
                            "Please enter your story or prompt first."
                        } else {
                            "অনুগ্রহ করে আপনার গল্প বা প্রম্পট লিখুন।"
                        }
                    )
                )
            }
            return
        }
        val targetScenes = when (durationSec) {
            15 -> 3
            30 -> 5
            else -> 7
        }
        val currentBgPath = _uiState.value.liveStudioGen.studioBackgroundPath
        val preferredModelId = _uiState.value.liveStudioGen.selectedAiModelId
        liveStudioJob?.cancel()
        liveStudioJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    errorMessage = null,
                    liveStudioGen = LiveStudioGenState(
                        isStreaming = true,
                        selectedAiModelId = preferredModelId,
                        lastPromptModelUsed = it.liveStudioGen.lastPromptModelUsed,
                        seriesConceptModelUsed = it.liveStudioGen.seriesConceptModelUsed,
                        statusText = if (it.appLanguage == AppLanguage.EN) "Connecting to Firebase AI..." else "Firebase AI-এর সাথে সংযোগ হচ্ছে...",
                        targetSceneCount = targetScenes,
                        autoProduceStage = "storyboard",
                        studioBackgroundPath = currentBgPath,
                        characterPhotos = it.liveStudioGen.characterPhotos,
                        photoDerivedCast = it.liveStudioGen.photoDerivedCast,
                        lastPhotoCastModelUsed = it.liveStudioGen.lastPhotoCastModelUsed,
                        selectedDialect = it.liveStudioGen.selectedDialect,
                        selectedAudienceMode = it.liveStudioGen.selectedAudienceMode,
                        autoWardrobeEnabled = it.liveStudioGen.autoWardrobeEnabled,
                        autoVoiceMapEnabled = it.liveStudioGen.autoVoiceMapEnabled,
                        autoAmbienceSyncEnabled = it.liveStudioGen.autoAmbienceSyncEnabled,
                        savedPhotoCast = it.liveStudioGen.savedPhotoCast
                    )
                )
            }
            try {
                val activeDialect = _uiState.value.liveStudioGen.selectedDialect
                val activeAudience = _uiState.value.liveStudioGen.selectedAudienceMode
                val result = aiRepository.generateStoryboardFromPromptStreaming(
                    promptText = promptText,
                    style = style,
                    language = language,
                    targetDurationSec = durationSec,
                    visualModeLabel = visualMode.labelBn,
                    preferredBackground = backgroundTheme,
                    preferredCharacters = selectedCharacters,
                    preferredModelId = preferredModelId,
                    dialect = activeDialect,
                    audienceMode = activeAudience,
                    onStatus = { status ->
                        _uiState.update { s ->
                            s.copy(liveStudioGen = s.liveStudioGen.copy(statusText = status))
                        }
                    },
                    onPartial = { snapshot, modelId ->
                        _uiState.update { s ->
                            val bgUri = currentBgPath?.let { path -> Uri.fromFile(File(path)).toString() }
                            val decorated = snapshot.scenes.mapIndexed { idx, sc ->
                                if (idx == 0 && bgUri != null && sc.imageUri.isNullOrBlank()) sc.copy(imageUri = bgUri) else sc
                            }
                            s.copy(
                                liveStudioGen = s.liveStudioGen.copy(
                                    modelId = modelId,
                                    streamTitle = snapshot.partialTitle.ifBlank { s.liveStudioGen.streamTitle },
                                    streamSummary = snapshot.partialSummary.ifBlank { s.liveStudioGen.streamSummary },
                                    streamedScenes = decorated.ifEmpty { s.liveStudioGen.streamedScenes },
                                    charsReceived = snapshot.charsReceived,
                                    statusText = if (decorated.isNotEmpty()) {
                                        if (s.appLanguage == AppLanguage.EN) {
                                            "${decorated.size} / $targetScenes scenes streamed live..."
                                        } else {
                                            "${decorated.size} / $targetScenes দৃশ্য লাইভ তৈরি হয়েছে..."
                                        }
                                    } else {
                                        s.liveStudioGen.statusText
                                    }
                                )
                            )
                        }
                    }
                )
                val bgUri = currentBgPath?.let { path -> Uri.fromFile(File(path)).toString() }
                val genOpts = _uiState.value.liveStudioGen
                val polishedScenes = StoryDirectorPresets.applyAutoPolishToScenes(
                    scenes = result.scenes,
                    cast = selectedCharacters,
                    autoWardrobe = genOpts.autoWardrobeEnabled,
                    autoVoice = genOpts.autoVoiceMapEnabled,
                    autoAmbience = genOpts.autoAmbienceSyncEnabled
                )
                var projectScenes = polishedScenes.mapIndexed { idx, sc ->
                    if (idx == 0 && bgUri != null && sc.imageUri.isNullOrBlank()) sc.copy(imageUri = bgUri) else sc
                }
                val detectedBgm = if (genOpts.autoAmbienceSyncEnabled && projectScenes.isNotEmpty()) {
                    StoryDirectorPresets.autoAmbienceForScene(projectScenes.first()).first
                } else {
                    BgMusicPreset.CALM
                }
                var project = StudioProject(
                    id = UUID.randomUUID().toString(),
                    title = result.title,
                    mode = CreationMode.PROMPT,
                    visualMode = visualMode,
                    style = style,
                    language = language,
                    aspectRatio = aspectRatio,
                    totalDurationSec = durationSec,
                    prompt = promptText,
                    bgMusicPreset = detectedBgm,
                    summary = result.summary,
                    scenes = projectScenes
                )
                var voicesCreated = 0

                if (autoProduce) {
                    // Stage 2: AI Auto-Director (music, camera framing, SFX, transitions, pacing)
                    _uiState.update { s ->
                        s.copy(
                            liveStudioGen = s.liveStudioGen.copy(
                                autoProduceStage = "direct",
                                streamedScenes = projectScenes,
                                streamTitle = project.title,
                                streamSummary = project.summary,
                                statusText = if (s.appLanguage == AppLanguage.EN) {
                                    "Auto-directing camera, SFX, and music..."
                                } else {
                                    "ক্যামেরা, SFX ও মিউজিক অটো-ডিরেক্ট হচ্ছে..."
                                }
                            )
                        )
                    }
                    runCatching {
                        val (plan, _) = aiRepository.autoDirectProject(
                            project = project,
                            onStatus = { status ->
                                _uiState.update { s -> s.copy(liveStudioGen = s.liveStudioGen.copy(statusText = status)) }
                            }
                        )
                        projectScenes = projectScenes.mapIndexed { idx, sc ->
                            val cue = plan.cues.firstOrNull { it.order == sc.order } ?: plan.cues.getOrNull(idx)
                            if (cue != null) {
                                sc.copy(
                                    emotion = cue.emotion,
                                    cameraAngle = cue.cameraAngle,
                                    sfxPreset = cue.sfxPreset,
                                    transition = cue.transition,
                                    durationSec = cue.durationSec
                                )
                            } else sc
                        }
                        project = project.copy(bgMusicPreset = plan.bgMusicPreset, scenes = projectScenes)
                    }.onFailure { err ->
                        Log.w(TAG, "Auto-produce director step skipped due to error: ${err.message}")
                    }

                    // Stage 3: Synthesize dialogue / narration voices automatically
                    _uiState.update { s ->
                        s.copy(
                            liveStudioGen = s.liveStudioGen.copy(
                                autoProduceStage = "voice",
                                streamedScenes = projectScenes,
                                statusText = if (s.appLanguage == AppLanguage.EN) {
                                    "Generating character voices (0/${projectScenes.size})..."
                                } else {
                                    "চরিত্রের ভয়েস তৈরি হচ্ছে (0/${projectScenes.size})..."
                                }
                            )
                        )
                    }
                    projectScenes.forEachIndexed { idx, scene ->
                        val spoken = scene.dialogue.ifBlank { scene.narration }.trim()
                        if (spoken.isNotBlank()) {
                            val resolvedPreset = resolveVoicePresetForScene(project, scene)
                            val voiceStyle = "${scene.speakerName.ifBlank { "default" }}_${resolvedPreset.id}"
                            val cached = repository.getCachedTtsPath(spoken, voiceStyle, project.language)
                            val finalPath = cached ?: runCatching {
                                audioController.synthesizeToWav(
                                    text = spoken,
                                    languageLabel = project.language,
                                    pitch = resolvedPreset.pitch,
                                    speechRate = resolvedPreset.speechRate
                                ).getOrNull()?.also { file ->
                                    val durMs = (audioController.getAudioDurationSec(file.absolutePath) * 1000).toLong()
                                    repository.cacheTts(spoken, voiceStyle, project.language, file.absolutePath, durMs, "ON_DEVICE_TTS")
                                }?.absolutePath
                            }.getOrNull()
                            if (finalPath != null) {
                                projectScenes = projectScenes.map { sc ->
                                    if (sc.id == scene.id) sc.copy(voiceAudioPath = finalPath, voiceSource = resolvedPreset.labelBn) else sc
                                }
                                voicesCreated++
                            }
                            _uiState.update { s ->
                                s.copy(
                                    liveStudioGen = s.liveStudioGen.copy(
                                        streamedScenes = projectScenes,
                                        voicesGeneratedCount = voicesCreated,
                                        statusText = if (s.appLanguage == AppLanguage.EN) {
                                            "Generating character voices (${idx + 1}/${projectScenes.size})..."
                                        } else {
                                            "চরিত্রের ভয়েস তৈরি হচ্ছে (${idx + 1}/${projectScenes.size})..."
                                        }
                                    )
                                )
                            }
                        }
                    }
                    project = project.copy(scenes = projectScenes)
                }

                repository.saveProject(project)
                syncProjectToCloudDebounced(project, immediate = true)
                _uiState.update {
                    it.copy(
                        activeProject = project,
                        selectedSceneIndex = 0,
                        lastModelUsed = result.modelUsed,
                        liveStudioGen = LiveStudioGenState(
                            isStreaming = false,
                            selectedAiModelId = preferredModelId,
                            lastPromptModelUsed = it.liveStudioGen.lastPromptModelUsed,
                            seriesConceptModelUsed = it.liveStudioGen.seriesConceptModelUsed,
                            modelId = result.modelUsed,
                            streamTitle = project.title,
                            streamSummary = project.summary,
                            streamedScenes = project.scenes,
                            targetSceneCount = project.scenes.size,
                            autoProduceStage = if (autoProduce) "done" else "",
                            voicesGeneratedCount = voicesCreated,
                            studioBackgroundPath = currentBgPath,
                            completedProject = project
                        ),
                        infoMessage = if (autoProduce) {
                            if (it.appLanguage == AppLanguage.EN) {
                                "Auto-produced ${project.scenes.size} scenes with $voicesCreated voices!"
                            } else {
                                "অটো-প্রোডিউস সম্পন্ন! ${project.scenes.size}টি দৃশ্য ও ${voicesCreated}টি ভয়েস প্রস্তুত।"
                            }
                        } else {
                            if (it.appLanguage == AppLanguage.EN) {
                                "${project.scenes.size} scenes created and saved!"
                            } else {
                                "${project.scenes.size}টি দৃশ্য লাইভ তৈরি ও সেভ হয়েছে!"
                            }
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live studio generation timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isStreaming = false,
                            errorMessage = "সময় শেষ হয়ে গেছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live studio generation failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isStreaming = false,
                            errorMessage = formatAiError("লাইভ প্রিভিউ তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    fun enhanceStudioPromptStreaming(
        draftPrompt: String,
        selectedCharacters: List<CharacterBibleEntry>,
        style: String,
        language: String,
        visualMode: VisualMode,
        backgroundTheme: BackgroundTheme,
        onStreamText: (String) -> Unit
    ) {
        promptEnhanceJob?.cancel()
        promptEnhanceJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isEnhancingPrompt = true,
                        errorMessage = null
                    )
                )
            }
            try {
                val (enhanced, modelUsed) = aiRepository.enhanceAnimationPromptStreaming(
                    draftPrompt = draftPrompt,
                    selectedCharacters = selectedCharacters,
                    style = style,
                    language = language,
                    visualModeLabel = visualMode.labelBn,
                    backgroundTheme = backgroundTheme,
                    preferredModelId = _uiState.value.liveStudioGen.selectedAiModelId,
                    onChunk = { partial -> onStreamText(partial) }
                )
                onStreamText(enhanced)
                _uiState.update {
                    it.copy(
                        lastModelUsed = modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isEnhancingPrompt = false,
                            lastPromptModelUsed = modelUsed,
                            promptGenError = null
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Prompt enhancement timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isEnhancingPrompt = false,
                            errorMessage = "প্রম্পট সাজাতে সময় শেষ হয়েছে। আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prompt enhancement failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isEnhancingPrompt = false,
                            errorMessage = formatAiError("প্রম্পট সাজানো ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    fun setSelectedAiModel(modelId: String) {
        _uiState.update {
            it.copy(liveStudioGen = it.liveStudioGen.copy(selectedAiModelId = modelId))
        }
    }

    fun clearPromptGenError() {
        _uiState.update {
            it.copy(liveStudioGen = it.liveStudioGen.copy(promptGenError = null))
        }
    }

    fun clearSeriesConceptError() {
        _uiState.update {
            it.copy(liveStudioGen = it.liveStudioGen.copy(seriesConceptError = null))
        }
    }

    fun generateStoryPromptFromTopic(
        topic: String,
        selectedCharacters: List<CharacterBibleEntry>,
        style: String,
        language: String,
        durationSec: Int,
        visualMode: VisualMode,
        backgroundTheme: BackgroundTheme,
        onStreamText: (String) -> Unit
    ) {
        storyPromptJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        storyPromptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isGeneratingStoryPrompt = true,
                        promptGenError = null,
                        promptGenStatus = "AI দিয়ে পুরো গল্পের প্রম্পট তৈরি হচ্ছে..."
                    )
                )
            }
            try {
                val result = aiRepository.generateStoryPromptFromTopicStreaming(
                    topic = topic,
                    selectedCharacters = selectedCharacters,
                    style = style,
                    language = language,
                    durationSec = durationSec,
                    visualModeLabel = visualMode.labelBn,
                    backgroundTheme = backgroundTheme,
                    preferredModelId = preferredModel,
                    dialect = _uiState.value.liveStudioGen.selectedDialect,
                    audienceMode = _uiState.value.liveStudioGen.selectedAudienceMode,
                    onStatus = { status ->
                        _uiState.update { s ->
                            s.copy(liveStudioGen = s.liveStudioGen.copy(promptGenStatus = status))
                        }
                    },
                    onChunk = { partial -> onStreamText(partial) }
                )
                onStreamText(result.promptText)
                _uiState.update {
                    it.copy(
                        lastModelUsed = result.modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            lastPromptModelUsed = result.modelUsed,
                            promptGenStatus = "",
                            promptGenError = null
                        ),
                        infoMessage = "${ModelConfig.displayNameForModel(result.modelUsed)} দিয়ে গল্পের প্রম্পট তৈরি হয়েছে!"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Story prompt generation timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            promptGenStatus = "",
                            promptGenError = "সবগুলো ফ্রি মডেলেই সময় শেষ হয়েছে। একটু পরে আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Story prompt generation failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            promptGenStatus = "",
                            promptGenError = formatAiError("গল্প প্রম্পট তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    fun generateSeriesConceptFromTopic(
        topic: String,
        genre: String,
        episodeCount: Int,
        style: String,
        language: String,
        onGenerated: (title: String, premise: String) -> Unit
    ) {
        seriesConceptJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        seriesConceptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isGeneratingSeriesConcept = true,
                        seriesConceptError = null,
                        seriesConceptStatus = "AI দিয়ে ড্রামা সিরিজের প্রম্পট তৈরি হচ্ছে..."
                    )
                )
            }
            try {
                val draft = aiRepository.generateSeriesConceptFromTopic(
                    topic = topic,
                    genre = genre,
                    episodeCount = episodeCount,
                    style = style,
                    language = language,
                    preferredModelId = preferredModel,
                    dialect = _uiState.value.liveStudioGen.selectedDialect,
                    audienceMode = _uiState.value.liveStudioGen.selectedAudienceMode,
                    onStatus = { status ->
                        _uiState.update { s ->
                            s.copy(liveStudioGen = s.liveStudioGen.copy(seriesConceptStatus = status))
                        }
                    }
                )
                onGenerated(draft.title, draft.premise)
                _uiState.update {
                    it.copy(
                        lastModelUsed = draft.modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingSeriesConcept = false,
                            seriesConceptModelUsed = draft.modelUsed,
                            seriesConceptStatus = "",
                            seriesConceptError = null
                        ),
                        infoMessage = "${ModelConfig.displayNameForModel(draft.modelUsed)} দিয়ে সিরিজের স্টোরি প্রম্পট তৈরি হয়েছে!"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Series concept generation timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingSeriesConcept = false,
                            seriesConceptStatus = "",
                            seriesConceptError = "সবগুলো ফ্রি মডেলেই সময় শেষ হয়েছে। একটু পরে আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Series concept generation failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingSeriesConcept = false,
                            seriesConceptStatus = "",
                            seriesConceptError = formatAiError("সিরিজ প্রম্পট তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    fun cancelLiveStudioGeneration() {
        liveStudioJob?.cancel()
        liveStudioJob = null
        _uiState.update {
            it.copy(
                liveStudioGen = it.liveStudioGen.copy(
                    isStreaming = false,
                    statusText = "বাতিল করা হয়েছে"
                ),
                infoMessage = "লাইভ অ্যানিমেশন তৈরি বাতিল করা হয়েছে।"
            )
        }
    }

    fun dismissLiveStudioError() {
        _uiState.update {
            it.copy(liveStudioGen = it.liveStudioGen.copy(errorMessage = null))
        }
    }

    fun openLiveGeneratedProject(toEditor: Boolean) {
        val project = _uiState.value.liveStudioGen.completedProject ?: _uiState.value.activeProject ?: return
        openProject(project, goToEditor = toEditor)
    }

    fun generateStudioLiveBackground(
        promptText: String,
        backgroundTheme: BackgroundTheme,
        aspectRatio: AspectRatioOption
    ) {
        val cleaned = promptText.trim().ifBlank { "${backgroundTheme.labelBn} cinematic animated backdrop" }
        studioBgJob?.cancel()
        studioBgJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isGeneratingBackground = true,
                        errorMessage = null
                    )
                )
            }
            try {
                val bitmap = aiRepository.generateSceneBackground(
                    prompt = cleaned,
                    moodLabel = backgroundTheme.labelBn,
                    aspectRatio = aspectRatio
                )
                val outFile = withContext(Dispatchers.IO) {
                    val file = File(backgroundDir(), "studio_bg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
                    }
                    file
                }
                val updatedSaved = listOf(outFile.absolutePath) + _uiState.value.savedBackgroundPaths.filter { it != outFile.absolutePath }
                val bgUri = Uri.fromFile(outFile).toString()
                _uiState.update { s ->
                    val updatedScenes = s.liveStudioGen.streamedScenes.mapIndexed { idx, sc ->
                        if (idx == 0) sc.copy(imageUri = bgUri) else sc
                    }
                    s.copy(
                        savedBackgroundPaths = updatedSaved,
                        liveStudioGen = s.liveStudioGen.copy(
                            isGeneratingBackground = false,
                            studioBackgroundPath = outFile.absolutePath,
                            streamedScenes = updatedScenes
                        ),
                        infoMessage = if (s.appLanguage == AppLanguage.EN) {
                            "AI background generated and applied to live stage!"
                        } else {
                            "AI ব্যাকগ্রাউন্ড তৈরি হয়ে লাইভ স্টেজে যুক্ত হয়েছে!"
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingBackground = false,
                            errorMessage = if (it.appLanguage == AppLanguage.EN) {
                                "AI background generation timed out. Please try again."
                            } else {
                                "AI ব্যাকগ্রাউন্ড তৈরিতে সময় শেষ হয়েছে। আবার চেষ্টা করুন।"
                            }
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Studio live background generation failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingBackground = false,
                            errorMessage = formatAiError(
                                if (it.appLanguage == AppLanguage.EN) "AI background failed" else "AI ব্যাকগ্রাউন্ড ব্যর্থ",
                                e
                            )
                        )
                    )
                }
            }
        }
    }

    fun clearStudioLiveBackground() {
        studioBgJob?.cancel()
        _uiState.update {
            it.copy(liveStudioGen = it.liveStudioGen.copy(isGeneratingBackground = false, studioBackgroundPath = null))
        }
    }

    fun previewStudioSceneVoice(scene: SceneSpec) {
        val path = scene.voiceAudioPath
        if (!path.isNullOrBlank()) {
            audioController.playVoice(path)
        }
    }

    // ---- AUDIO RECORDING & AUDIO-TO-ANIMATION ----
    fun startAudioRecording(forSceneVoice: Boolean = false) {
        val file = audioController.startRecording()
        if (file == null) {
            _uiState.update { it.copy(errorMessage = "মাইক্রোফোন চালু করা যায়নি। অনুমতি যাচাই করুন।") }
            return
        }
        _uiState.update {
            it.copy(isRecording = true, recordingElapsedSec = 0, recordingAmplitude = 0f)
        }
        recordingTimerJob?.cancel()
        recordingTimerJob = viewModelScope.launch {
            var elapsedMs = 0
            while (elapsedMs < 60_000) {
                delay(200L)
                elapsedMs += 200
                val amp = audioController.getMaxAmplitudeNormalized()
                _uiState.update {
                    it.copy(recordingElapsedSec = elapsedMs / 1000, recordingAmplitude = amp)
                }
            }
            stopAudioRecording(attachToSelectedScene = forSceneVoice)
        }
    }

    fun stopAudioRecording(attachToSelectedScene: Boolean = false) {
        recordingTimerJob?.cancel()
        val file = audioController.stopRecording()
        val duration = file?.let { audioController.getAudioDurationSec(it.absolutePath) } ?: 0.0
        _uiState.update {
            it.copy(
                isRecording = false,
                recordingAmplitude = 0f,
                recordedAudioPath = if (!attachToSelectedScene) file?.absolutePath else it.recordedAudioPath,
                recordedAudioDurationSec = if (!attachToSelectedScene) duration else it.recordedAudioDurationSec
            )
        }
        if (attachToSelectedScene && file != null) {
            attachVoiceToCurrentScene(file.absolutePath, "নিজস্ব রেকর্ড")
        }
    }

    fun setPickedAudioForAnalysis(uriString: String) {
        val dur = audioController.getAudioDurationSec(uriString).coerceAtLeast(3.0)
        _uiState.update {
            it.copy(
                recordedAudioPath = uriString,
                recordedAudioDurationSec = dur,
                analyzedSegments = emptyList(),
                infoMessage = "অডিও লোড হয়েছে (${dur.toInt()} সেকেন্ড)"
            )
        }
    }

    fun analyzeSelectedAudio(language: String) {
        val path = _uiState.value.recordedAudioPath
        if (path.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "আগে অডিও রেকর্ড বা আপলোড করুন।") }
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "অডিও বিশ্লেষণ চলছে",
                        statusText = "অডিও পড়া হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val pair = audioController.readAudioBytesAndMime(path)
                    ?: throw IllegalStateException("অডিও ফাইল পড়া যায়নি।")
                val duration = _uiState.value.recordedAudioDurationSec.coerceAtLeast(5.0)
                val result = aiRepository.analyzeAudioBytes(
                    audioBytes = pair.first,
                    mimeType = pair.second,
                    durationSec = duration,
                    language = language,
                    preferredModelId = _uiState.value.liveStudioGen.selectedAiModelId,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                _uiState.update {
                    it.copy(
                        analyzedSegments = result.segments,
                        audioSummary = result.summary,
                        lastModelUsed = result.modelUsed,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "${result.segments.size}টি সময়সহ অংশ পাওয়া গেছে! যাচাই করে দৃশ্য তৈরি করুন।"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio analysis failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("অডিও বিশ্লেষণ ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun updateAnalyzedSegmentText(segmentId: String, newText: String) {
        _uiState.update { state ->
            state.copy(
                analyzedSegments = state.analyzedSegments.map {
                    if (it.id == segmentId) it.copy(text = newText) else it
                }
            )
        }
    }

    fun buildProjectFromAudioSegments(
        style: String,
        language: String,
        aspectRatio: AspectRatioOption,
        visualMode: VisualMode
    ) {
        val segments = _uiState.value.analyzedSegments
        val audioPath = _uiState.value.recordedAudioPath
        if (segments.isEmpty()) return

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "সিঙ্ক করা দৃশ্য তৈরি হচ্ছে",
                        statusText = "অডিওর সাথে দৃশ্য মেলানো হচ্ছে..."
                    )
                )
            }
            try {
                val result = aiRepository.generateScenesFromSegments(
                    segments = segments,
                    style = style,
                    language = language,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                val syncedScenes = result.scenes.mapIndexed { idx, scene ->
                    val seg = segments.getOrNull(idx)
                    if (seg != null) {
                        scene.copy(
                            order = idx + 1,
                            durationSec = (seg.endSec - seg.startSec).coerceIn(2.0, 20.0),
                            narration = seg.text,
                            emotion = seg.emotion
                        )
                    } else scene.copy(order = idx + 1)
                }
                val totalDur = syncedScenes.sumOf { it.durationSec }.toInt().coerceAtLeast(10)
                val project = StudioProject(
                    id = UUID.randomUUID().toString(),
                    title = result.title,
                    mode = CreationMode.AUDIO,
                    visualMode = visualMode,
                    style = style,
                    language = language,
                    aspectRatio = aspectRatio,
                    totalDurationSec = totalDur,
                    prompt = _uiState.value.audioSummary,
                    audioUri = audioPath,
                    audioDurationSec = _uiState.value.recordedAudioDurationSec,
                    summary = result.summary,
                    scenes = syncedScenes
                )
                repository.saveProject(project)
                syncProjectToCloudDebounced(project, immediate = true)
                _uiState.update {
                    it.copy(
                        activeProject = project,
                        selectedSceneIndex = 0,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "অডিও-সিঙ্ক স্টোরিবোর্ড তৈরি হয়েছে!"
                    )
                }
                navigateTo(StudioRoute.Storyboard)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Build from audio segments failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("দৃশ্য তৈরি ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun generateStoryPromptFromAudio(
        audioUriOverride: String? = null,
        style: String,
        language: String,
        onGenerated: (String) -> Unit
    ) {
        val path = audioUriOverride?.takeIf { it.isNotBlank() } ?: _uiState.value.recordedAudioPath
        if (path.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "আগে যেকোনো অডিও রেকর্ড বা আপলোড করুন।") }
            return
        }
        storyPromptJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        storyPromptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isGeneratingStoryPrompt = true,
                        promptGenError = null,
                        promptGenStatus = "অডিও শুনে পুরো গল্পের প্রম্পট তৈরি হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val pair = audioController.readAudioBytesAndMime(path)
                    ?: throw IllegalStateException("অডিও ফাইল পড়া যায়নি।")
                val duration = audioController.getAudioDurationSec(path)
                    .takeIf { it > 0.0 }
                    ?: _uiState.value.recordedAudioDurationSec.coerceAtLeast(5.0)
                val result = aiRepository.generateStoryPromptFromAudio(
                    audioBytes = pair.first,
                    mimeType = pair.second,
                    durationSec = duration,
                    style = style,
                    language = language,
                    preferredModelId = preferredModel,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(liveStudioGen = s.liveStudioGen.copy(promptGenStatus = status)) }
                    },
                    onChunk = { partial -> onGenerated(partial) }
                )
                onGenerated(result.promptText)
                _uiState.update {
                    it.copy(
                        lastModelUsed = result.modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            lastPromptModelUsed = result.modelUsed,
                            promptGenStatus = "",
                            promptGenError = null
                        ),
                        infoMessage = "${ModelConfig.displayNameForModel(result.modelUsed)} দিয়ে অডিও থেকে গল্পের প্রম্পট তৈরি হয়েছে!"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio story prompt timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            promptGenStatus = "",
                            promptGenError = "সবগুলো ফ্রি মডেলেই সময় শেষ হয়েছে। আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio story prompt failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            promptGenStatus = "",
                            promptGenError = formatAiError("অডিও থেকে প্রম্পট তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    fun generateFullStoryFromAudio(
        audioUriOverride: String? = null,
        style: String,
        language: String,
        durationSec: Int,
        aspectRatio: AspectRatioOption,
        visualMode: VisualMode,
        backgroundTheme: BackgroundTheme,
        selectedCharacters: List<CharacterBibleEntry>,
        autoProduce: Boolean,
        onPromptReady: (String) -> Unit
    ) {
        val path = audioUriOverride?.takeIf { it.isNotBlank() } ?: _uiState.value.recordedAudioPath
        if (path.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "আগে যেকোনো অডিও রেকর্ড বা আপলোড করুন।") }
            return
        }
        storyPromptJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        storyPromptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isGeneratingStoryPrompt = true,
                        promptGenError = null,
                        promptGenStatus = "অডিও থেকে পুরো গল্প বের করে স্টোরিবোর্ড তৈরি শুরু হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val pair = audioController.readAudioBytesAndMime(path)
                    ?: throw IllegalStateException("অডিও ফাইল পড়া যায়নি।")
                val duration = audioController.getAudioDurationSec(path)
                    .takeIf { it > 0.0 }
                    ?: _uiState.value.recordedAudioDurationSec.coerceAtLeast(5.0)
                val result = aiRepository.generateStoryPromptFromAudio(
                    audioBytes = pair.first,
                    mimeType = pair.second,
                    durationSec = duration,
                    style = style,
                    language = language,
                    preferredModelId = preferredModel,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(liveStudioGen = s.liveStudioGen.copy(promptGenStatus = status)) }
                    }
                )
                onPromptReady(result.promptText)
                _uiState.update {
                    it.copy(
                        lastModelUsed = result.modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            lastPromptModelUsed = result.modelUsed,
                            promptGenStatus = "",
                            promptGenError = null
                        )
                    )
                }
                generateLiveStudioFromPrompt(
                    promptText = result.promptText,
                    style = style,
                    language = language,
                    durationSec = durationSec,
                    aspectRatio = aspectRatio,
                    visualMode = visualMode,
                    backgroundTheme = backgroundTheme,
                    selectedCharacters = selectedCharacters,
                    autoProduce = autoProduce
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Full story from audio timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            promptGenStatus = "",
                            promptGenError = "সবগুলো ফ্রি মডেলেই সময় শেষ হয়েছে। আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Full story from audio failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingStoryPrompt = false,
                            promptGenStatus = "",
                            promptGenError = formatAiError("অডিও থেকে পুরো গল্প তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    fun generateDramaSeriesFromAudio(
        audioUriOverride: String? = null,
        genre: String,
        episodeCount: Int,
        visualStyle: String,
        language: String,
        createFullSeriesNow: Boolean = true,
        onConceptGenerated: (title: String, premise: String) -> Unit = { _, _ -> }
    ) {
        val path = audioUriOverride?.takeIf { it.isNotBlank() } ?: _uiState.value.recordedAudioPath
        if (path.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "আগে যেকোনো অডিও রেকর্ড বা আপলোড করুন।") }
            return
        }
        seriesConceptJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        seriesConceptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isGeneratingSeriesConcept = true,
                        seriesConceptError = null,
                        seriesConceptStatus = "অডিও বিশ্লেষণ করে ড্রামা সিরিজের গল্প তৈরি হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val pair = audioController.readAudioBytesAndMime(path)
                    ?: throw IllegalStateException("অডিও ফাইল পড়া যায়নি।")
                val duration = audioController.getAudioDurationSec(path)
                    .takeIf { it > 0.0 }
                    ?: _uiState.value.recordedAudioDurationSec.coerceAtLeast(5.0)
                val draft = aiRepository.generateSeriesConceptFromAudio(
                    audioBytes = pair.first,
                    mimeType = pair.second,
                    durationSec = duration,
                    genre = genre,
                    episodeCount = episodeCount,
                    style = visualStyle,
                    language = language,
                    preferredModelId = preferredModel,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(liveStudioGen = s.liveStudioGen.copy(seriesConceptStatus = status)) }
                    }
                )
                onConceptGenerated(draft.title, draft.premise)
                _uiState.update {
                    it.copy(
                        lastModelUsed = draft.modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingSeriesConcept = false,
                            seriesConceptModelUsed = draft.modelUsed,
                            seriesConceptStatus = "",
                            seriesConceptError = null
                        ),
                        infoMessage = "${ModelConfig.displayNameForModel(draft.modelUsed)} দিয়ে অডিও থেকে সিরিজ প্রম্পট তৈরি হয়েছে!"
                    )
                }
                if (createFullSeriesNow) {
                    createDramaSeries(
                        titleHint = draft.title,
                        genre = genre,
                        premise = draft.premise,
                        episodeCount = episodeCount,
                        visualStyle = visualStyle
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio series generation timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingSeriesConcept = false,
                            seriesConceptStatus = "",
                            seriesConceptError = "সবগুলো ফ্রি মডেলেই সময় শেষ হয়েছে। আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio series generation failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isGeneratingSeriesConcept = false,
                            seriesConceptStatus = "",
                            seriesConceptError = formatAiError("অডিও থেকে সিরিজ তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    // ---- MULTI-CHARACTER PHOTO + STORY / AUDIO MULTIMODAL ----
    fun addCharacterPhotos(uris: List<String>) {
        if (uris.isEmpty()) return
        _uiState.update { state ->
            val current = state.liveStudioGen.characterPhotos
            val existingUris = current.mapTo(mutableSetOf()) { it.uriString }
            val additions = uris
                .filter { it.isNotBlank() && it !in existingUris }
                .take((ModelConfig.MAX_CHARACTER_PHOTOS - current.size).coerceAtLeast(0))
                .map { uri -> CharacterPhotoRef(uriString = uri) }
            if (additions.isEmpty()) {
                state.copy(
                    infoMessage = if (current.size >= ModelConfig.MAX_CHARACTER_PHOTOS) {
                        "সর্বোচ্চ ${ModelConfig.MAX_CHARACTER_PHOTOS}টি চরিত্রের ছবি যোগ করা যাবে।"
                    } else null
                )
            } else {
                state.copy(
                    liveStudioGen = state.liveStudioGen.copy(
                        characterPhotos = current + additions,
                        photoCastError = null
                    )
                )
            }
        }
    }

    fun updateCharacterPhotoMeta(id: String, name: String, role: String) {
        _uiState.update { state ->
            state.copy(
                liveStudioGen = state.liveStudioGen.copy(
                    characterPhotos = state.liveStudioGen.characterPhotos.map { ref ->
                        if (ref.id == id) ref.copy(name = name, role = role) else ref
                    }
                )
            )
        }
    }

    fun removeCharacterPhoto(id: String) {
        _uiState.update { state ->
            state.copy(
                liveStudioGen = state.liveStudioGen.copy(
                    characterPhotos = state.liveStudioGen.characterPhotos.filterNot { it.id == id },
                    photoDerivedCast = state.liveStudioGen.photoDerivedCast.filterNot { it.id == id },
                    photoCastError = null
                )
            )
        }
    }

    fun clearCharacterPhotos() {
        _uiState.update { state ->
            state.copy(
                liveStudioGen = state.liveStudioGen.copy(
                    characterPhotos = emptyList(),
                    photoDerivedCast = emptyList(),
                    photoCastStatus = "",
                    photoCastError = null
                )
            )
        }
    }

    fun clearPhotoCastError() {
        _uiState.update { state ->
            state.copy(liveStudioGen = state.liveStudioGen.copy(photoCastError = null))
        }
    }

    private suspend fun encodeOptionalAudio(audioUriOverride: String?): Triple<ByteArray, String, Double>? {
        val audioPath = audioUriOverride?.takeIf { it.isNotBlank() } ?: _uiState.value.recordedAudioPath
        if (audioPath.isNullOrBlank()) return null
        val pair = audioController.readAudioBytesAndMime(audioPath) ?: return null
        val dur = audioController.getAudioDurationSec(audioPath)
            .takeIf { it > 0.0 }
            ?: _uiState.value.recordedAudioDurationSec.coerceAtLeast(5.0)
        return Triple(pair.first, pair.second, dur)
    }

    fun generateStoryPromptFromPhotosAndMedia(
        topicHint: String,
        style: String,
        language: String,
        audioUriOverride: String? = null,
        onGenerated: (String) -> Unit
    ) {
        val photos = _uiState.value.liveStudioGen.characterPhotos
        val hasAudio = !audioUriOverride.isNullOrBlank() || !_uiState.value.recordedAudioPath.isNullOrBlank()
        if (photos.isEmpty() && !hasAudio && topicHint.isBlank()) {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        photoCastError = "অন্তত ১টি চরিত্রের ছবি, অডিও বা গল্পের টপিক দিন।"
                    )
                )
            }
            return
        }
        storyPromptJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        storyPromptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isAnalyzingCharacterPhotos = true,
                        isGeneratingStoryPrompt = true,
                        photoCastError = null,
                        promptGenError = null,
                        photoCastStatus = "চরিত্রের ছবি ও মিডিয়া প্রস্তুত হচ্ছে..."
                    )
                )
            }
            try {
                val encodedPhotos = withContext(Dispatchers.IO) {
                    CharacterPhotoHelper.encodePhotosForAi(getApplication(), photos)
                }
                val audioPayload = withContext(Dispatchers.IO) { encodeOptionalAudio(audioUriOverride) }
                val result = aiRepository.generateStoryPromptFromPhotosAndMedia(
                    photos = encodedPhotos,
                    audioBytes = audioPayload?.first,
                    audioMimeType = audioPayload?.second,
                    audioDurationSec = audioPayload?.third ?: 0.0,
                    topicHint = topicHint.trim(),
                    style = style,
                    language = language,
                    preferredModelId = preferredModel,
                    onStatus = { status ->
                        _uiState.update { s ->
                            s.copy(liveStudioGen = s.liveStudioGen.copy(photoCastStatus = status, promptGenStatus = status))
                        }
                    },
                    onChunk = { partial -> onGenerated(partial) }
                )
                onGenerated(result.promptText)
                _uiState.update {
                    it.copy(
                        lastModelUsed = result.modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingStoryPrompt = false,
                            photoCastStatus = "",
                            promptGenStatus = "",
                            lastPhotoCastModelUsed = result.modelUsed,
                            lastPromptModelUsed = result.modelUsed
                        ),
                        infoMessage = "${ModelConfig.displayNameForModel(result.modelUsed)} দিয়ে ছবি ও মিডিয়া থেকে স্টোরি প্রম্পট তৈরি হয়েছে!"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Photo story prompt timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingStoryPrompt = false,
                            photoCastStatus = "",
                            promptGenStatus = "",
                            photoCastError = "সবগুলো ফ্রি মডেলেই সময় শেষ হয়েছে। আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo story prompt failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingStoryPrompt = false,
                            photoCastStatus = "",
                            promptGenStatus = "",
                            photoCastError = formatAiError("ছবি থেকে স্টোরি প্রম্পট তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    fun generateFullStoryFromPhotosAndMedia(
        topicHint: String,
        style: String,
        language: String,
        durationSec: Int,
        aspectRatio: AspectRatioOption,
        visualMode: VisualMode,
        backgroundTheme: BackgroundTheme,
        fallbackCharacters: List<CharacterBibleEntry>,
        autoProduce: Boolean,
        audioUriOverride: String? = null,
        onPromptReady: (String) -> Unit
    ) {
        val photos = _uiState.value.liveStudioGen.characterPhotos
        val hasAudio = !audioUriOverride.isNullOrBlank() || !_uiState.value.recordedAudioPath.isNullOrBlank()
        if (photos.isEmpty() && !hasAudio && topicHint.isBlank()) {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        photoCastError = "অন্তত ১টি চরিত্রের ছবি, অডিও বা গল্পের টপিক দিন।"
                    )
                )
            }
            return
        }
        storyPromptJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        storyPromptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isAnalyzingCharacterPhotos = true,
                        isGeneratingStoryPrompt = true,
                        photoCastError = null,
                        promptGenError = null,
                        photoCastStatus = "চরিত্রের ছবি বিশ্লেষণ ও কাস্ট তৈরি হচ্ছে..."
                    )
                )
            }
            try {
                val encodedPhotos = withContext(Dispatchers.IO) {
                    CharacterPhotoHelper.encodePhotosForAi(getApplication(), photos)
                }
                val audioPayload = withContext(Dispatchers.IO) { encodeOptionalAudio(audioUriOverride) }
                val derivedCast = if (encodedPhotos.isNotEmpty()) {
                    val (castList, castModel) = aiRepository.buildCharacterBibleFromPhotos(
                        photos = encodedPhotos,
                        storyContext = topicHint.trim(),
                        style = style,
                        language = language,
                        preferredModelId = preferredModel,
                        onStatus = { status ->
                            _uiState.update { s -> s.copy(liveStudioGen = s.liveStudioGen.copy(photoCastStatus = status)) }
                        }
                    )
                    _uiState.update { s ->
                        s.copy(
                            lastModelUsed = castModel,
                            liveStudioGen = s.liveStudioGen.copy(
                                photoDerivedCast = castList,
                                lastPhotoCastModelUsed = castModel
                            )
                        )
                    }
                    castList
                } else {
                    emptyList()
                }
                val promptResult = aiRepository.generateStoryPromptFromPhotosAndMedia(
                    photos = encodedPhotos,
                    audioBytes = audioPayload?.first,
                    audioMimeType = audioPayload?.second,
                    audioDurationSec = audioPayload?.third ?: 0.0,
                    topicHint = topicHint.trim(),
                    style = style,
                    language = language,
                    preferredModelId = preferredModel,
                    onStatus = { status ->
                        _uiState.update { s ->
                            s.copy(liveStudioGen = s.liveStudioGen.copy(photoCastStatus = status, promptGenStatus = status))
                        }
                    }
                )
                onPromptReady(promptResult.promptText)
                _uiState.update {
                    it.copy(
                        lastModelUsed = promptResult.modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingStoryPrompt = false,
                            photoCastStatus = "",
                            promptGenStatus = "",
                            lastPhotoCastModelUsed = promptResult.modelUsed,
                            lastPromptModelUsed = promptResult.modelUsed
                        )
                    )
                }
                val activeCast = if (derivedCast.isNotEmpty()) derivedCast.take(3) else fallbackCharacters
                generateLiveStudioFromPrompt(
                    promptText = promptResult.promptText,
                    style = style,
                    language = language,
                    durationSec = durationSec,
                    aspectRatio = aspectRatio,
                    visualMode = visualMode,
                    backgroundTheme = backgroundTheme,
                    selectedCharacters = activeCast,
                    autoProduce = autoProduce
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Full story from photos failed (timeout)", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingStoryPrompt = false,
                            photoCastStatus = "",
                            promptGenStatus = "",
                            photoCastError = "সবগুলো ফ্রি মডেলেই সময় শেষ হয়েছে। আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Full story from photos failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingStoryPrompt = false,
                            photoCastStatus = "",
                            promptGenStatus = "",
                            photoCastError = formatAiError("ছবি থেকে পুরো গল্প তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    fun generateDramaSeriesFromPhotosAndMedia(
        topicHint: String,
        genre: String,
        episodeCount: Int,
        visualStyle: String,
        language: String,
        audioUriOverride: String? = null,
        onConceptGenerated: (title: String, premise: String) -> Unit = { _, _ -> }
    ) {
        val photos = _uiState.value.liveStudioGen.characterPhotos
        val hasAudio = !audioUriOverride.isNullOrBlank() || !_uiState.value.recordedAudioPath.isNullOrBlank()
        if (photos.isEmpty() && !hasAudio && topicHint.isBlank()) {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        photoCastError = "অন্তত ১টি চরিত্রের ছবি, অডিও বা সিরিজের টপিক দিন।"
                    )
                )
            }
            return
        }
        seriesConceptJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        seriesConceptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isAnalyzingCharacterPhotos = true,
                        isGeneratingSeriesConcept = true,
                        photoCastError = null,
                        seriesConceptError = null,
                        photoCastStatus = "ছবি দেখে চরিত্রের খাতা ও সিরিজের গল্প তৈরি হচ্ছে..."
                    )
                )
            }
            try {
                val encodedPhotos = withContext(Dispatchers.IO) {
                    CharacterPhotoHelper.encodePhotosForAi(getApplication(), photos)
                }
                val audioPayload = withContext(Dispatchers.IO) { encodeOptionalAudio(audioUriOverride) }
                val derivedCast = if (encodedPhotos.isNotEmpty()) {
                    val (castList, castModel) = aiRepository.buildCharacterBibleFromPhotos(
                        photos = encodedPhotos,
                        storyContext = topicHint.trim(),
                        style = visualStyle,
                        language = language,
                        preferredModelId = preferredModel,
                        onStatus = { status ->
                            _uiState.update { s -> s.copy(liveStudioGen = s.liveStudioGen.copy(photoCastStatus = status)) }
                        }
                    )
                    _uiState.update { s ->
                        s.copy(
                            lastModelUsed = castModel,
                            liveStudioGen = s.liveStudioGen.copy(
                                photoDerivedCast = castList,
                                lastPhotoCastModelUsed = castModel
                            )
                        )
                    }
                    castList
                } else {
                    emptyList()
                }
                val draft = aiRepository.generateSeriesConceptFromPhotosAndMedia(
                    photos = encodedPhotos,
                    audioBytes = audioPayload?.first,
                    audioMimeType = audioPayload?.second,
                    audioDurationSec = audioPayload?.third ?: 0.0,
                    topicHint = topicHint.trim(),
                    genre = genre,
                    episodeCount = episodeCount,
                    style = visualStyle,
                    language = language,
                    preferredModelId = preferredModel,
                    onStatus = { status ->
                        _uiState.update { s ->
                            s.copy(liveStudioGen = s.liveStudioGen.copy(photoCastStatus = status, seriesConceptStatus = status))
                        }
                    }
                )
                onConceptGenerated(draft.title, draft.premise)
                _uiState.update {
                    it.copy(
                        lastModelUsed = draft.modelUsed,
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingSeriesConcept = false,
                            photoCastStatus = "",
                            seriesConceptStatus = "",
                            lastPhotoCastModelUsed = draft.modelUsed,
                            seriesConceptModelUsed = draft.modelUsed
                        )
                    )
                }
                createDramaSeries(
                    titleHint = draft.title,
                    genre = genre,
                    premise = draft.premise,
                    episodeCount = episodeCount,
                    visualStyle = visualStyle,
                    preferredCharacters = derivedCast
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Drama series from photos timed out", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingSeriesConcept = false,
                            photoCastStatus = "",
                            seriesConceptStatus = "",
                            photoCastError = "সবগুলো ফ্রি মডেলেই সময় শেষ হয়েছে। আবার চেষ্টা করুন।"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Drama series from photos failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(
                            isAnalyzingCharacterPhotos = false,
                            isGeneratingSeriesConcept = false,
                            photoCastStatus = "",
                            seriesConceptStatus = "",
                            photoCastError = formatAiError("ছবি থেকে ড্রামা সিরিজ তৈরি ব্যর্থ", e)
                        )
                    )
                }
            }
        }
    }

    // ---- DRAMA SERIES ----
    fun createDramaSeries(
        titleHint: String,
        genre: String,
        premise: String,
        episodeCount: Int,
        visualStyle: String,
        preferredCharacters: List<CharacterBibleEntry> = emptyList()
    ) {
        if (premise.isBlank()) {
            _uiState.update { it.copy(errorMessage = "সিরিজের মূল গল্প লিখুন।") }
            return
        }
        activeJob?.cancel()
        val preferredModel = _uiState.value.liveStudioGen.selectedAiModelId
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "ড্রামা সিরিজ পরিকল্পনা",
                        statusText = "চরিত্রের খাতা ও পর্ব তালিকা তৈরি হচ্ছে..."
                    )
                )
            }
            try {
                val plan = aiRepository.planDramaSeries(
                    titleHint = titleHint.ifBlank { "নতুন বাংলা ড্রামা" },
                    genre = genre,
                    premise = premise,
                    episodeCount = episodeCount,
                    visualStyle = visualStyle,
                    preferredModelId = preferredModel,
                    preferredCharacters = preferredCharacters,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                val series = DramaSeries(
                    id = UUID.randomUUID().toString(),
                    title = plan.title,
                    genre = genre,
                    premise = premise,
                    episodeCount = plan.episodes.size,
                    visualStyle = visualStyle,
                    characters = plan.characters,
                    episodes = plan.episodes
                )
                repository.saveSeries(series)
                syncSeriesToCloud(series)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        lastModelUsed = plan.modelUsed,
                        infoMessage = "সিরিজ ও ${series.characters.size}টি চরিত্রের খাতা তৈরি হয়েছে!"
                    )
                }
                navigateTo(StudioRoute.SeriesDetail(series.id))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Series planning failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("সিরিজ পরিকল্পনা ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun updateCharacterBible(seriesId: String, updatedList: List<CharacterBibleEntry>) {
        viewModelScope.launch {
            val s = repository.getSeries(seriesId) ?: return@launch
            repository.saveSeries(s.copy(characters = updatedList))
            _uiState.update { it.copy(infoMessage = "চরিত্রের খাতা সেভ হয়েছে।") }
        }
    }

    fun updateSeriesInfo(seriesId: String, title: String, genre: String, premise: String) {
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val s = repository.getSeries(seriesId) ?: return@launch
            val updated = s.copy(
                title = cleanTitle,
                genre = genre.trim().ifBlank { s.genre },
                premise = premise.trim().ifBlank { s.premise },
                updatedAt = System.currentTimeMillis()
            )
            repository.saveSeries(updated)
            syncSeriesToCloud(updated)
            _uiState.update { it.copy(infoMessage = "সিরিজের তথ্য আপডেট হয়েছে!") }
        }
    }

    fun addSeriesEpisode(seriesId: String, title: String, outline: String) {
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val s = repository.getSeries(seriesId) ?: return@launch
            val nextNum = (s.episodes.maxOfOrNull { it.episodeNumber } ?: 0) + 1
            val newEp = EpisodePlan(
                episodeNumber = nextNum,
                title = cleanTitle,
                outline = outline.trim().ifBlank { "এই পর্বে গল্প নতুন মোড়ে যাবে।" }
            )
            val updatedEps = s.episodes + newEp
            val updated = s.copy(
                episodes = updatedEps,
                episodeCount = updatedEps.size,
                updatedAt = System.currentTimeMillis()
            )
            repository.saveSeries(updated)
            syncSeriesToCloud(updated)
            _uiState.update { it.copy(infoMessage = "পর্ব $nextNum \"$cleanTitle\" যোগ হয়েছে!") }
        }
    }

    fun saveSeriesCharacter(
        seriesId: String,
        entry: CharacterBibleEntry,
        syncToLinkedEpisodes: Boolean
    ) {
        viewModelScope.launch {
            val s = repository.getSeries(seriesId) ?: return@launch
            val existingIdx = s.characters.indexOfFirst { it.id == entry.id }
            val updatedChars = if (existingIdx >= 0) {
                s.characters.toMutableList().apply { set(existingIdx, entry) }
            } else {
                s.characters + entry
            }
            val oldName = s.characters.getOrNull(existingIdx)?.name?.trim()
            val savedSeries = s.copy(characters = updatedChars, updatedAt = System.currentTimeMillis())
            repository.saveSeries(savedSeries)
            syncSeriesToCloud(savedSeries)

            if (syncToLinkedEpisodes) {
                val linkedIds = s.episodes.mapNotNull { it.linkedProjectId }.distinct()
                linkedIds.forEach { pid ->
                    val proj = repository.getProject(pid) ?: return@forEach
                    var changed = false
                    val updatedScenes = proj.scenes.map { scene ->
                        val newChars = scene.characters.map { ch ->
                            val matchesId = ch.id == entry.id
                            val matchesName = oldName != null && ch.name.trim().equals(oldName, ignoreCase = true) ||
                                ch.name.trim().equals(entry.name.trim(), ignoreCase = true)
                            if (matchesId || matchesName) {
                                changed = true
                                ch.copy(
                                    id = entry.id,
                                    name = entry.name,
                                    shape = entry.shape,
                                    colorHex = entry.primaryColorHex,
                                    secondaryColorHex = entry.secondaryColorHex,
                                    clothingStyle = entry.clothingStyle,
                                    hairStyle = entry.hairStyle,
                                    hairColorHex = entry.hairColorHex,
                                    skinToneHex = entry.skinToneHex,
                                    accessory = entry.accessory,
                                    scale = entry.heightScale,
                                    rig = entry.rig,
                                    costume = entry.costume
                                )
                            } else ch
                        }
                        scene.copy(characters = newChars)
                    }
                    if (changed) {
                        val updatedProj = proj.copy(scenes = updatedScenes, updatedAt = System.currentTimeMillis())
                        repository.saveProject(updatedProj)
                        if (_uiState.value.activeProject?.id == pid) {
                            _uiState.update { it.copy(activeProject = updatedProj) }
                        }
                    }
                }
            }

            _uiState.update {
                it.copy(
                    infoMessage = if (syncToLinkedEpisodes) {
                        "চরিত্র সেভ হয়েছে ও আগের পর্বগুলো আপডেট হয়েছে!"
                    } else {
                        "চরিত্র সেভ হয়েছে!"
                    }
                )
            }
            navigateBack()
        }
    }

    fun deleteSeriesCharacter(seriesId: String, characterId: String) {
        viewModelScope.launch {
            val s = repository.getSeries(seriesId) ?: return@launch
            val updatedChars = s.characters.filterNot { it.id == characterId }
            val updated = s.copy(characters = updatedChars, updatedAt = System.currentTimeMillis())
            repository.saveSeries(updated)
            syncSeriesToCloud(updated)
            _uiState.update { it.copy(infoMessage = "চরিত্রটি মুছে ফেলা হয়েছে।") }
            navigateBack()
        }
    }

    fun deleteSeries(seriesId: String) {
        viewModelScope.launch {
            repository.deleteSeries(seriesId)
            if (Firebase.auth.currentUser != null) {
                cloudRepository.deleteSeries(seriesId)
            }
            navigateTo(StudioRoute.SeriesList, clearStack = false)
            _uiState.update { it.copy(infoMessage = "সিরিজ মুছে ফেলা হয়েছে।") }
        }
    }

    // ---- DIRECTOR CONTROLS: DIALECT, AUDIENCE, AUTO-SYNC, SAVED CAST, CUSTOM BG ----
    fun setSelectedDialect(dialect: BanglaDialect) {
        _uiState.update { it.copy(liveStudioGen = it.liveStudioGen.copy(selectedDialect = dialect)) }
    }

    fun setSelectedAudienceMode(mode: StoryAudienceMode) {
        _uiState.update { it.copy(liveStudioGen = it.liveStudioGen.copy(selectedAudienceMode = mode)) }
    }

    fun setAutoWardrobeEnabled(enabled: Boolean) {
        _uiState.update { it.copy(liveStudioGen = it.liveStudioGen.copy(autoWardrobeEnabled = enabled)) }
    }

    fun setAutoVoiceMapEnabled(enabled: Boolean) {
        _uiState.update { it.copy(liveStudioGen = it.liveStudioGen.copy(autoVoiceMapEnabled = enabled)) }
    }

    fun setAutoAmbienceSyncEnabled(enabled: Boolean) {
        _uiState.update { it.copy(liveStudioGen = it.liveStudioGen.copy(autoAmbienceSyncEnabled = enabled)) }
    }

    fun saveCastToSavedLibrary(entries: List<CharacterBibleEntry>) {
        if (entries.isEmpty()) return
        SavedPhotoCastStore.saveAll(getApplication(), entries)
        val refreshed = SavedPhotoCastStore.loadAll(getApplication())
        _uiState.update {
            it.copy(
                liveStudioGen = it.liveStudioGen.copy(savedPhotoCast = refreshed),
                infoMessage = "${entries.size}টি চরিত্র স্থায়ী লাইব্রেরিতে সেভ হয়েছে!"
            )
        }
    }

    fun deleteSavedPhotoCastEntry(id: String) {
        SavedPhotoCastStore.delete(getApplication(), id)
        val refreshed = SavedPhotoCastStore.loadAll(getApplication())
        _uiState.update {
            it.copy(
                liveStudioGen = it.liveStudioGen.copy(savedPhotoCast = refreshed),
                infoMessage = "সংরক্ষিত চরিত্র সরানো হয়েছে।"
            )
        }
    }

    fun setCustomBackgroundPhotoFromUri(uriString: String) {
        if (uriString.isBlank()) return
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val bmp = CharacterPhotoHelper.loadSafeBitmap(getApplication(), uriString, maxDim = 1280)
                        ?: return@runCatching null
                    val dir = File(getApplication<Application>().cacheDir, "custom_bgs").apply { mkdirs() }
                    val file = File(dir, "bg_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(file).use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
                    }
                    bmp.recycle()
                    file.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(studioBackgroundPath = savedPath),
                        infoMessage = "নিজস্ব ব্যাকগ্রাউন্ড ছবি স্টেজে যুক্ত হয়েছে!"
                    )
                }
            } else {
                _uiState.update { it.copy(errorMessage = "ব্যাকগ্রাউন্ড ছবি পড়া যায়নি।") }
            }
        }
    }

    fun batchGenerateAllEpisodes(series: DramaSeries) {
        if (_uiState.value.liveStudioGen.isBatchBuildingEpisodes) return
        val unbuilt = series.episodes.filter { it.linkedProjectId.isNullOrBlank() }.sortedBy { it.episodeNumber }
        if (unbuilt.isEmpty()) {
            _uiState.update { it.copy(infoMessage = "সব পর্ব ইতোমধ্যেই তৈরি করা হয়েছে!") }
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStudioGen = it.liveStudioGen.copy(
                        isBatchBuildingEpisodes = true,
                        batchSeriesProgress = "পর্ব তৈরি শুরু হচ্ছে (0/${unbuilt.size})..."
                    ),
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "সব পর্ব ব্যাচ তৈরি",
                        statusText = "0/${unbuilt.size} পর্ব প্রস্তুত..."
                    )
                )
            }
            var workingSeries = series
            var builtCount = 0
            try {
                val opts = _uiState.value.liveStudioGen
                for ((idx, ep) in unbuilt.withIndex()) {
                    val progressMsg = "পর্ব ${ep.episodeNumber} (${idx + 1}/${unbuilt.size}) তৈরি হচ্ছে..."
                    _uiState.update {
                        it.copy(
                            liveStudioGen = it.liveStudioGen.copy(batchSeriesProgress = progressMsg),
                            asyncTask = it.asyncTask.copy(statusText = progressMsg, progress = idx.toFloat() / unbuilt.size.toFloat())
                        )
                    }
                    val result = aiRepository.generateEpisodeStoryboard(
                        series = workingSeries,
                        episode = ep,
                        onStatus = { status ->
                            _uiState.update { s ->
                                s.copy(
                                    liveStudioGen = s.liveStudioGen.copy(batchSeriesProgress = "পর্ব ${ep.episodeNumber}: $status"),
                                    asyncTask = s.asyncTask.copy(statusText = "পর্ব ${ep.episodeNumber}: $status")
                                )
                            }
                        }
                    )
                    val polishedScenes = StoryDirectorPresets.applyAutoPolishToScenes(
                        scenes = result.scenes,
                        cast = workingSeries.characters,
                        autoWardrobe = opts.autoWardrobeEnabled,
                        autoVoice = opts.autoVoiceMapEnabled,
                        autoAmbience = opts.autoAmbienceSyncEnabled
                    )
                    val project = StudioProject(
                        id = UUID.randomUUID().toString(),
                        title = "${workingSeries.title} - পর্ব ${ep.episodeNumber}: ${ep.title}",
                        mode = CreationMode.SERIES,
                        visualMode = VisualMode.MODE_2D,
                        style = workingSeries.visualStyle,
                        language = "বাংলা",
                        aspectRatio = AspectRatioOption.PORTRAIT,
                        totalDurationSec = polishedScenes.sumOf { it.durationSec }.toInt().coerceAtLeast(15),
                        prompt = ep.outline,
                        seriesId = workingSeries.id,
                        episodeNumber = ep.episodeNumber,
                        summary = result.summary,
                        bgMusicPreset = polishedScenes.firstOrNull()?.let { StoryDirectorPresets.autoAmbienceForScene(it).first } ?: BgMusicPreset.CALM,
                        scenes = polishedScenes
                    )
                    repository.saveProject(project)
                    syncProjectToCloudDebounced(project, immediate = false)
                    val updatedEps = workingSeries.episodes.map {
                        if (it.episodeNumber == ep.episodeNumber) {
                            it.copy(continuitySummary = result.summary, linkedProjectId = project.id)
                        } else it
                    }
                    workingSeries = workingSeries.copy(episodes = updatedEps)
                    repository.saveSeries(workingSeries)
                    syncSeriesToCloud(workingSeries)
                    builtCount++
                }
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(isBatchBuildingEpisodes = false, batchSeriesProgress = ""),
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "মোট $builtCount টি পর্বের স্ক্রিপ্ট ও দৃশ্য এক ক্লিকেই তৈরি হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(isBatchBuildingEpisodes = false, batchSeriesProgress = ""),
                        asyncTask = AsyncTaskState(isRunning = false)
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch episode build failed", e)
                _uiState.update {
                    it.copy(
                        liveStudioGen = it.liveStudioGen.copy(isBatchBuildingEpisodes = false, batchSeriesProgress = ""),
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("ব্যাচ পর্ব তৈরি ব্যর্থ ($builtCount তৈরি হয়েছে)", e)
                    )
                }
            }
        }
    }

    fun buildSeriesTrailerProject(series: DramaSeries) {
        viewModelScope.launch {
            val collectedScenes = mutableListOf<SceneSpec>()
            for (ep in series.episodes.sortedBy { it.episodeNumber }) {
                val linkedId = ep.linkedProjectId
                if (!linkedId.isNullOrBlank()) {
                    val proj = repository.getProject(linkedId)
                    val highlight = proj?.scenes?.maxByOrNull {
                        when (it.emotion) {
                            com.example.data.model.EmotionType.EXCITED,
                            com.example.data.model.EmotionType.TENSE,
                            com.example.data.model.EmotionType.MYSTERY,
                            com.example.data.model.EmotionType.ANGRY -> 3
                            else -> 1
                        }
                    } ?: proj?.scenes?.firstOrNull()
                    if (highlight != null) {
                        collectedScenes.add(
                            highlight.copy(
                                id = UUID.randomUUID().toString(),
                                title = "পর্ব ${ep.episodeNumber} ঝলক: ${ep.title}",
                                durationSec = 3.5,
                                cameraMove = com.example.data.model.CameraMove.ZOOM_IN,
                                transition = com.example.data.model.TransitionType.ZOOM
                            )
                        )
                    }
                } else {
                    collectedScenes.add(
                        SceneSpec(
                            id = UUID.randomUUID().toString(),
                            order = ep.episodeNumber,
                            title = "পর্ব ${ep.episodeNumber}: ${ep.title}",
                            narration = ep.outline.take(120),
                            dialogue = ep.outline.take(90),
                            emotion = com.example.data.model.EmotionType.MYSTERY,
                            durationSec = 3.5,
                            cameraMove = com.example.data.model.CameraMove.ZOOM_IN,
                            transition = com.example.data.model.TransitionType.ZOOM,
                            sfxPreset = SfxPreset.SUSPENSE_BOOM,
                            characters = series.characters.take(2).mapIndexed { i, ch ->
                                ch.toSceneCharacter(action = CharacterAction.TALK).copy(
                                    x = if (i == 0) 0.34f else 0.66f,
                                    facingLeft = i == 1
                                )
                            }
                        )
                    )
                }
                if (collectedScenes.size >= 6) break
            }
            if (collectedScenes.isEmpty()) {
                _uiState.update { it.copy(errorMessage = "ট্রেলার বানানোর জন্য অন্তত ১টি পর্ব থাকা প্রয়োজন।") }
                return@launch
            }
            val ordered = collectedScenes.mapIndexed { idx, s -> s.copy(order = idx + 1) }
            val trailer = StudioProject(
                id = UUID.randomUUID().toString(),
                title = "${series.title} — অফিশিয়াল টিজার/ট্রেলার",
                mode = CreationMode.SERIES,
                visualMode = VisualMode.MODE_2D,
                style = series.visualStyle,
                language = "বাংলা",
                aspectRatio = AspectRatioOption.PORTRAIT,
                totalDurationSec = ordered.sumOf { it.durationSec }.toInt().coerceAtLeast(10),
                prompt = series.premise,
                seriesId = series.id,
                bgMusicPreset = BgMusicPreset.DRAMATIC,
                bgMusicVolume = 0.28f,
                summary = "${series.title} সিরিজের সেরা মুহূর্তগুলো নিয়ে তৈরি সংক্ষিপ্ত প্রোমো ট্রেলার।",
                scenes = ordered
            )
            repository.saveProject(trailer)
            syncProjectToCloudDebounced(trailer, immediate = true)
            _uiState.update {
                it.copy(
                    activeProject = trailer,
                    selectedSceneIndex = 0,
                    infoMessage = "১৫-৩০ সেকেন্ডের টিজার/ট্রেলার প্রস্তুত! এখন এক্সপোর্ট করতে পারেন।"
                )
            }
            navigateTo(StudioRoute.Editor)
        }
    }

    fun generateEpisodeScript(series: DramaSeries, episode: EpisodePlan) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "পর্ব ${episode.episodeNumber} স্ক্রিপ্ট তৈরি",
                        statusText = "আগের পর্বের ধারাবাহিকতা যুক্ত হচ্ছে..."
                    )
                )
            }
            try {
                val result = aiRepository.generateEpisodeStoryboard(
                    series = series,
                    episode = episode,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                val opts = _uiState.value.liveStudioGen
                val polishedScenes = StoryDirectorPresets.applyAutoPolishToScenes(
                    scenes = result.scenes,
                    cast = series.characters,
                    autoWardrobe = opts.autoWardrobeEnabled,
                    autoVoice = opts.autoVoiceMapEnabled,
                    autoAmbience = opts.autoAmbienceSyncEnabled
                )
                val project = StudioProject(
                    id = UUID.randomUUID().toString(),
                    title = "${series.title} - পর্ব ${episode.episodeNumber}: ${episode.title}",
                    mode = CreationMode.SERIES,
                    visualMode = VisualMode.MODE_2D,
                    style = series.visualStyle,
                    language = "বাংলা",
                    aspectRatio = AspectRatioOption.PORTRAIT,
                    totalDurationSec = polishedScenes.sumOf { it.durationSec }.toInt().coerceAtLeast(15),
                    prompt = episode.outline,
                    seriesId = series.id,
                    episodeNumber = episode.episodeNumber,
                    summary = result.summary,
                    bgMusicPreset = polishedScenes.firstOrNull()?.let { StoryDirectorPresets.autoAmbienceForScene(it).first } ?: BgMusicPreset.CALM,
                    scenes = polishedScenes
                )
                repository.saveProject(project)
                syncProjectToCloudDebounced(project, immediate = true)

                // Save continuity summary back to series so next episode stays consistent!
                val updatedEps = series.episodes.map {
                    if (it.episodeNumber == episode.episodeNumber) {
                        it.copy(continuitySummary = result.summary, linkedProjectId = project.id)
                    } else it
                }
                val updatedSeries = series.copy(episodes = updatedEps)
                repository.saveSeries(updatedSeries)
                syncSeriesToCloud(updatedSeries)

                _uiState.update {
                    it.copy(
                        activeProject = project,
                        selectedSceneIndex = 0,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "পর্ব ${episode.episodeNumber} তৈরি ও ধারাবাহিকতা সেভ হয়েছে!"
                    )
                }
                navigateTo(StudioRoute.Storyboard)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Episode generation failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("পর্ব তৈরি ব্যর্থ", e)
                    )
                }
            }
        }
    }

    // ---- SERIES STORYBOARD GENERATOR (DRAFT & SCENE-BY-SCENE SCRIPTBOARD) ----
    fun prepareScriptboardDraft(seriesId: String, episodeNumber: Int) {
        val st = _uiState.value
        if (st.draftScriptboardSeriesId != seriesId || st.draftScriptboardEpisodeNumber != episodeNumber) {
            _uiState.update {
                it.copy(
                    draftScriptboardSeriesId = seriesId,
                    draftScriptboardEpisodeNumber = episodeNumber,
                    draftScriptboardSummary = "",
                    draftScriptboardScenes = emptyList(),
                    draftScriptboardModelUsed = ""
                )
            }
        }
    }

    fun generateSeriesScriptboardDraft(request: AiStudioRepository.EpisodeScriptboardRequest) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "পর্ব ${request.episode.episodeNumber} স্ক্রিপ্টবোর্ড তৈরি",
                        statusText = "Gemini AI দৃশ্যভিত্তিক স্ক্রিপ্ট লিখছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val result = aiRepository.generateCustomEpisodeScriptboard(
                    request = request,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                _uiState.update {
                    it.copy(
                        draftScriptboardSeriesId = request.series.id,
                        draftScriptboardEpisodeNumber = request.episode.episodeNumber,
                        draftScriptboardSummary = result.summary,
                        draftScriptboardScenes = result.scenes,
                        draftScriptboardVisualMode = request.visualMode,
                        draftScriptboardModelUsed = result.modelUsed,
                        lastModelUsed = result.modelUsed,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "${result.scenes.size}টি দৃশ্যের স্ক্রিপ্টবোর্ড তৈরি হয়েছে! যাচাই ও সম্পাদনা করে সেভ করুন।"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scriptboard draft generation failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("স্ক্রিপ্টবোর্ড তৈরি ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun updateDraftScriptboardSummary(newSummary: String) {
        _uiState.update { it.copy(draftScriptboardSummary = newSummary) }
    }

    fun updateDraftScriptboardScene(sceneId: String, transform: (SceneSpec) -> SceneSpec) {
        _uiState.update { st ->
            st.copy(
                draftScriptboardScenes = st.draftScriptboardScenes.map {
                    if (it.id == sceneId) transform(it) else it
                }
            )
        }
    }

    fun moveDraftScriptboardScene(index: Int, direction: Int) {
        val current = _uiState.value.draftScriptboardScenes
        val target = index + direction
        if (target !in current.indices) return
        val mutable = current.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        _uiState.update {
            it.copy(draftScriptboardScenes = mutable.mapIndexed { i, sc -> sc.copy(order = i + 1) })
        }
    }

    fun deleteDraftScriptboardScene(sceneId: String) {
        val current = _uiState.value.draftScriptboardScenes
        if (current.size <= 1) {
            _uiState.update { it.copy(errorMessage = "স্ক্রিপ্টবোর্ডে অন্তত ১টি দৃশ্য থাকতে হবে।") }
            return
        }
        _uiState.update {
            it.copy(
                draftScriptboardScenes = current.filterNot { sc -> sc.id == sceneId }
                    .mapIndexed { i, sc -> sc.copy(order = i + 1) }
            )
        }
    }

    fun regenerateDraftScriptboardScene(series: DramaSeries, scene: SceneSpec, mood: String) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "দৃশ্য ${scene.order} পুনর্নির্মাণ",
                        statusText = "Gemini AI নতুন সংলাপ ও দৃশ্য তৈরি করছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val (newScene, modelUsed) = aiRepository.regenerateSingleScene(
                    existingScene = scene,
                    storyContext = "${series.title} (${series.genre}, মেজাজ: $mood): ${series.premise}",
                    style = series.visualStyle,
                    language = "বাংলা",
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                val continuityScene = aiRepository.enforceCharacterBible(newScene, series.characters)
                updateDraftScriptboardScene(scene.id) { continuityScene }
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        lastModelUsed = modelUsed,
                        infoMessage = "দৃশ্য ${scene.order} নতুনভাবে তৈরি হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft scene regeneration failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("দৃশ্য পুনর্নির্মাণ ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun saveDraftScriptboardAndOpen(
        series: DramaSeries,
        episode: EpisodePlan,
        visualMode: VisualMode,
        aspectRatio: AspectRatioOption,
        openEditor: Boolean
    ) {
        val st = _uiState.value
        val scenes = st.draftScriptboardScenes
        if (scenes.isEmpty()) return
        val summary = st.draftScriptboardSummary

        viewModelScope.launch {
            val project = StudioProject(
                id = UUID.randomUUID().toString(),
                title = "${series.title} - পর্ব ${episode.episodeNumber}: ${episode.title}",
                mode = CreationMode.SERIES,
                visualMode = visualMode,
                style = series.visualStyle,
                language = "বাংলা",
                aspectRatio = aspectRatio,
                totalDurationSec = scenes.sumOf { it.durationSec }.toInt().coerceAtLeast(15),
                prompt = episode.outline,
                seriesId = series.id,
                episodeNumber = episode.episodeNumber,
                summary = summary,
                scenes = scenes
            )
            repository.saveProject(project)
            syncProjectToCloudDebounced(project, immediate = true)

            val updatedEps = series.episodes.map {
                if (it.episodeNumber == episode.episodeNumber) {
                    it.copy(continuitySummary = summary, linkedProjectId = project.id)
                } else it
            }
            val updatedSeries = series.copy(episodes = updatedEps, updatedAt = System.currentTimeMillis())
            repository.saveSeries(updatedSeries)
            syncSeriesToCloud(updatedSeries)

            _uiState.update {
                it.copy(
                    activeProject = project,
                    selectedSceneIndex = 0,
                    draftScriptboardSeriesId = null,
                    draftScriptboardEpisodeNumber = null,
                    draftScriptboardSummary = "",
                    draftScriptboardScenes = emptyList(),
                    draftScriptboardModelUsed = "",
                    infoMessage = "পর্ব ${episode.episodeNumber} স্ক্রিপ্টবোর্ড সেভ হয়েছে!"
                )
            }
            navigateTo(if (openEditor) StudioRoute.Editor else StudioRoute.Storyboard)
        }
    }

    // ---- AUTOMATED AI SCRIPT-TO-STORYBOARD ----
    fun generateStoryboardFromScript(request: AiStudioRepository.ScriptBreakdownRequest) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    scriptDraftText = request.scriptText,
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "AI স্ক্রিপ্ট বিশ্লেষণ ও প্যানেল তৈরি",
                        statusText = "Gemini AI স্ক্রিপ্ট পড়ে ক্যামেরা অ্যাঙ্গেল সাজাচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val result = aiRepository.breakdownScriptToStoryboard(
                    request = request,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                _uiState.update {
                    it.copy(
                        scriptDraftTitle = result.title,
                        scriptDraftSummary = result.summary,
                        scriptDraftScenes = result.scenes,
                        scriptDraftVisualMode = request.visualMode,
                        scriptDraftAspectRatio = request.aspectRatio,
                        scriptDraftModelUsed = result.modelUsed,
                        lastModelUsed = result.modelUsed,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "${result.scenes.size}টি স্টোরিবোর্ড প্যানেল ও ক্যামেরা অ্যাঙ্গেল তৈরি হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script-to-storyboard generation failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("স্ক্রিপ্ট স্টোরিবোর্ড তৈরি ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun updateScriptDraftTitle(title: String) {
        _uiState.update { it.copy(scriptDraftTitle = title) }
    }

    fun updateScriptDraftSummary(summary: String) {
        _uiState.update { it.copy(scriptDraftSummary = summary) }
    }

    fun updateScriptDraftScene(sceneId: String, transform: (SceneSpec) -> SceneSpec) {
        _uiState.update { st ->
            st.copy(
                scriptDraftScenes = st.scriptDraftScenes.map {
                    if (it.id == sceneId) transform(it) else it
                }
            )
        }
    }

    fun moveScriptDraftScene(index: Int, direction: Int) {
        val current = _uiState.value.scriptDraftScenes
        val target = index + direction
        if (target !in current.indices) return
        val mutable = current.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        _uiState.update {
            it.copy(scriptDraftScenes = mutable.mapIndexed { i, sc -> sc.copy(order = i + 1) })
        }
    }

    fun deleteScriptDraftScene(sceneId: String) {
        val current = _uiState.value.scriptDraftScenes
        if (current.size <= 1) {
            _uiState.update { it.copy(errorMessage = "স্টোরিবোর্ডে অন্তত ১টি প্যানেল থাকতে হবে।") }
            return
        }
        _uiState.update {
            it.copy(
                scriptDraftScenes = current.filterNot { sc -> sc.id == sceneId }
                    .mapIndexed { i, sc -> sc.copy(order = i + 1) }
            )
        }
    }

    fun addBlankScriptDraftPanel() {
        val current = _uiState.value.scriptDraftScenes
        val nextOrder = current.size + 1
        val newPanel = SceneSpec(
            order = nextOrder,
            title = "নতুন প্যানেল $nextOrder",
            narration = "নতুন দৃশ্যের বর্ণনা লিখুন...",
            durationSec = 5.0
        )
        _uiState.update { it.copy(scriptDraftScenes = current + newPanel) }
    }

    fun regenerateScriptDraftPanel(
        scene: SceneSpec,
        preferredCharacters: List<CharacterBibleEntry>
    ) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "প্যানেল ${scene.order} পুনর্নির্মাণ",
                        statusText = "নতুন ক্যামেরা অ্যাঙ্গেল ও সংলাপ তৈরি হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val context = buildString {
                    append(_uiState.value.scriptDraftTitle.ifBlank { "বাংলা নাটক" })
                    val summary = _uiState.value.scriptDraftSummary
                    if (summary.isNotBlank()) append(": $summary")
                    append(" | বর্তমান ক্যামেরা অ্যাঙ্গেল: ${scene.cameraAngle.id}")
                }
                val (newScene, modelUsed) = aiRepository.regenerateSingleScene(
                    existingScene = scene,
                    storyContext = context,
                    style = "বাংলা সিনেম্যাটিক নাটক",
                    language = "বাংলা",
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                val synced = aiRepository.enforceCharacterBible(newScene, preferredCharacters)
                updateScriptDraftScene(scene.id) { synced }
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        lastModelUsed = modelUsed,
                        infoMessage = "প্যানেল ${scene.order} নতুনভাবে তৈরি হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script panel regeneration failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("প্যানেল পুনর্নির্মাণ ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun saveScriptDraftAndOpen(
        visualMode: VisualMode,
        aspectRatio: AspectRatioOption,
        openEditor: Boolean
    ) {
        val st = _uiState.value
        val scenes = st.scriptDraftScenes
        if (scenes.isEmpty()) return
        val title = st.scriptDraftTitle.ifBlank { "বাংলা নাটক স্টোরিবোর্ড" }

        viewModelScope.launch {
            val project = StudioProject(
                id = UUID.randomUUID().toString(),
                title = title,
                mode = CreationMode.PROMPT,
                visualMode = visualMode,
                style = "বাংলা সিনেম্যাটিক নাটক",
                language = "বাংলা",
                aspectRatio = aspectRatio,
                totalDurationSec = scenes.sumOf { it.durationSec }.toInt().coerceAtLeast(15),
                prompt = st.scriptDraftText.take(1000),
                summary = st.scriptDraftSummary,
                scenes = scenes
            )
            repository.saveProject(project)
            syncProjectToCloudDebounced(project, immediate = true)
            _uiState.update {
                it.copy(
                    activeProject = project,
                    selectedSceneIndex = 0,
                    infoMessage = "স্টোরিবোর্ড প্রজেক্ট হিসেবে সেভ হয়েছে!"
                )
            }
            navigateTo(if (openEditor) StudioRoute.Editor else StudioRoute.Storyboard)
        }
    }

    // ---- PROJECT / SCENE EDITING (AUTO-SAVE + UNDO/REDO) ----
    private fun pushEditorUndo(snapshot: StudioProject, force: Boolean = false) {
        val now = System.currentTimeMillis()
        // Coalesce rapid drag/slider updates within 650ms so undo stays crisp and usable
        if (!force && editorUndoStack.isNotEmpty() && now - lastEditorUndoPushMs < 650L) {
            return
        }
        lastEditorUndoPushMs = now
        editorUndoStack.add(snapshot)
        if (editorUndoStack.size > 25) editorUndoStack.removeAt(0)
        editorRedoStack.clear()
    }

    fun undoEditor() {
        val current = _uiState.value.activeProject ?: return
        if (editorUndoStack.isEmpty()) return
        val prev = editorUndoStack.removeAt(editorUndoStack.lastIndex)
        editorRedoStack.add(current)
        if (editorRedoStack.size > 25) editorRedoStack.removeAt(0)
        _uiState.update {
            it.copy(
                activeProject = prev,
                selectedSceneIndex = it.selectedSceneIndex.coerceIn(0, (prev.scenes.size - 1).coerceAtLeast(0)),
                canUndoEditor = editorUndoStack.isNotEmpty(),
                canRedoEditor = editorRedoStack.isNotEmpty()
            )
        }
        viewModelScope.launch { repository.saveProject(prev) }
        syncProjectToCloudDebounced(prev, immediate = false)
    }

    fun redoEditor() {
        val current = _uiState.value.activeProject ?: return
        if (editorRedoStack.isEmpty()) return
        val next = editorRedoStack.removeAt(editorRedoStack.lastIndex)
        editorUndoStack.add(current)
        if (editorUndoStack.size > 25) editorUndoStack.removeAt(0)
        _uiState.update {
            it.copy(
                activeProject = next,
                selectedSceneIndex = it.selectedSceneIndex.coerceIn(0, (next.scenes.size - 1).coerceAtLeast(0)),
                canUndoEditor = editorUndoStack.isNotEmpty(),
                canRedoEditor = editorRedoStack.isNotEmpty()
            )
        }
        viewModelScope.launch { repository.saveProject(next) }
        syncProjectToCloudDebounced(next, immediate = false)
    }

    fun updateActiveProject(transform: (StudioProject) -> StudioProject) {
        val current = _uiState.value.activeProject ?: return
        val transformed = transform(current)
        if (transformed == current) return
        pushEditorUndo(current)
        val updated = transformed.copy(updatedAt = System.currentTimeMillis())
        _uiState.update {
            it.copy(
                activeProject = updated,
                canUndoEditor = editorUndoStack.isNotEmpty(),
                canRedoEditor = editorRedoStack.isNotEmpty()
            )
        }
        viewModelScope.launch {
            repository.saveProject(updated)
        }
        syncProjectToCloudDebounced(updated, immediate = false)
    }

    fun polishCurrentSceneDialogue() {
        val project = _uiState.value.activeProject ?: return
        val scene = project.scenes.getOrNull(_uiState.value.selectedSceneIndex) ?: return
        val sourceText = scene.dialogue.ifBlank { scene.narration }.trim()
        if (sourceText.length < 3) {
            _uiState.update { it.copy(errorMessage = "পলিশ করার জন্য আগে সংলাপ বা বর্ণনা লিখুন।") }
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "AI সংলাপ পলিশ",
                        statusText = "নাটকীয় বাংলা সংলাপ ও ক্যামেরা সাজেশন তৈরি হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val (result, modelUsed) = aiRepository.polishSceneDialogue(
                    sceneTitle = scene.title,
                    currentText = sourceText,
                    speakerName = scene.speakerName,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                pushEditorUndo(project, force = true)
                val updatedProject = project.copy(
                    scenes = project.scenes.map { sc ->
                        if (sc.id == scene.id) {
                            sc.copy(
                                dialogue = result.dialogue,
                                emotion = result.emotion,
                                cameraAngle = result.cameraAngle,
                                sfxPreset = result.sfxPreset,
                                characters = sc.characters.mapIndexed { idx, ch ->
                                    if (idx == 0) ch.copy(action = result.action, emotion = result.emotion) else ch
                                }
                            )
                        } else sc
                    },
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveProject(updatedProject)
                syncProjectToCloudDebounced(updatedProject, immediate = true)
                _uiState.update {
                    it.copy(
                        activeProject = updatedProject,
                        canUndoEditor = editorUndoStack.isNotEmpty(),
                        canRedoEditor = editorRedoStack.isNotEmpty(),
                        lastModelUsed = modelUsed,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "সংলাপ, আবেগ (${result.emotion.labelBn}) ও ক্যামেরা (${result.cameraAngle.shortCode}) পলিশ হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = "সংলাপ পলিশ ব্যর্থ: ${e.localizedMessage ?: "ত্রুটি"}"
                    )
                }
            }
        }
    }

    fun updateScene(sceneId: String, transform: (SceneSpec) -> SceneSpec) {
        updateActiveProject { project ->
            project.copy(
                scenes = project.scenes.map { if (it.id == sceneId) transform(it) else it }
            )
        }
    }

    fun moveScene(index: Int, direction: Int) {
        val project = _uiState.value.activeProject ?: return
        val target = index + direction
        if (target !in project.scenes.indices) return
        val mutable = project.scenes.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        val reordered = mutable.mapIndexed { i, s -> s.copy(order = i + 1) }
        updateActiveProject { it.copy(scenes = reordered) }
        _uiState.update { it.copy(selectedSceneIndex = target) }
    }

    fun addBlankScene() {
        val project = _uiState.value.activeProject ?: return
        val nextOrder = project.scenes.size + 1
        val newScene = SceneSpec(
            order = nextOrder,
            title = "নতুন দৃশ্য $nextOrder",
            narration = "এখানে আপনার সংলাপ বা বর্ণনা লিখুন।"
        )
        updateActiveProject { it.copy(scenes = it.scenes + newScene) }
        _uiState.update { it.copy(selectedSceneIndex = project.scenes.size) }
    }

    fun duplicateScene(sceneId: String) {
        val project = _uiState.value.activeProject ?: return
        val idx = project.scenes.indexOfFirst { it.id == sceneId }
        if (idx < 0) return
        val src = project.scenes[idx]
        val clone = src.copy(
            id = UUID.randomUUID().toString(),
            title = "${src.title.take(36)} (কপি)",
            characters = src.characters.map { ch -> ch.copy(id = UUID.randomUUID().toString()) }
        )
        val mutable = project.scenes.toMutableList()
        mutable.add(idx + 1, clone)
        val reordered = mutable.mapIndexed { i, sc -> sc.copy(order = i + 1) }
        updateActiveProject { it.copy(scenes = reordered) }
        _uiState.update {
            it.copy(
                selectedSceneIndex = idx + 1,
                infoMessage = "দৃশ্য ${src.order} কপি করে দৃশ্য ${idx + 2} হিসেবে যোগ হয়েছে!"
            )
        }
    }

    fun splitScene(sceneId: String) {
        val project = _uiState.value.activeProject ?: return
        val idx = project.scenes.indexOfFirst { it.id == sceneId }
        if (idx < 0) return
        val src = project.scenes[idx]
        val fullText = src.dialogue.ifBlank { src.narration }.trim()
        val (partA, partB) = splitBengaliTextInHalf(fullText)
        val halfDur = (src.durationSec / 2.0).coerceAtLeast(2.0)
        val isDialoguePrimary = src.dialogue.isNotBlank()

        val firstHalf = src.copy(
            title = "${src.title.take(34)} (১)",
            dialogue = if (isDialoguePrimary) partA else src.dialogue,
            narration = if (!isDialoguePrimary) partA else src.narration,
            durationSec = halfDur
        )
        val secondHalf = src.copy(
            id = UUID.randomUUID().toString(),
            title = "${src.title.take(34)} (২)",
            dialogue = if (isDialoguePrimary) partB else src.dialogue,
            narration = if (!isDialoguePrimary) partB else src.narration,
            durationSec = halfDur,
            voiceAudioPath = null,
            voiceSource = "",
            characters = src.characters.map { ch -> ch.copy(id = UUID.randomUUID().toString()) }
        )
        val mutable = project.scenes.toMutableList()
        mutable[idx] = firstHalf
        mutable.add(idx + 1, secondHalf)
        val reordered = mutable.mapIndexed { i, sc -> sc.copy(order = i + 1) }
        updateActiveProject { it.copy(scenes = reordered) }
        _uiState.update {
            it.copy(
                selectedSceneIndex = idx,
                infoMessage = "দৃশ্য ${src.order} দুটি আলাদা দৃশ্যে ভাগ করা হয়েছে!"
            )
        }
    }

    private fun splitBengaliTextInHalf(text: String): Pair<String, String> {
        if (text.isBlank()) return "" to ""
        val sentences = text.split(Regex("(?<=[।?!])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (sentences.size >= 2) {
            val mid = sentences.size / 2
            return sentences.take(mid).joinToString(" ") to sentences.drop(mid).joinToString(" ")
        }
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.size >= 2) {
            val mid = words.size / 2
            return words.take(mid).joinToString(" ") to words.drop(mid).joinToString(" ")
        }
        return text to text
    }

    fun aiAutoDirectCurrentProject() {
        val project = _uiState.value.activeProject ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "AI অটো-ডিরেক্ট চলছে",
                        statusText = "সব দৃশ্য বিশ্লেষণ করে ক্যামেরা, SFX ও মিউজিক সাজানো হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val (plan, modelUsed) = aiRepository.autoDirectProject(
                    project = project,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                val updatedScenes = project.scenes.mapIndexed { idx, sc ->
                    val cue = plan.cues.firstOrNull { it.order == sc.order } ?: plan.cues.getOrNull(idx)
                    if (cue != null) {
                        sc.copy(
                            emotion = cue.emotion,
                            cameraAngle = cue.cameraAngle,
                            sfxPreset = cue.sfxPreset,
                            transition = cue.transition,
                            durationSec = cue.durationSec
                        )
                    } else sc
                }
                updateActiveProject {
                    it.copy(
                        bgMusicPreset = plan.bgMusicPreset,
                        scenes = updatedScenes
                    )
                }
                _uiState.update {
                    it.copy(
                        lastModelUsed = modelUsed,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "AI ডিরেকশন সম্পন্ন! মিউজিক: ${plan.bgMusicPreset.labelBn} ও ${updatedScenes.size}টি দৃশ্য অপ্টিমাইজ হয়েছে।"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI auto-direct failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("AI অটো-ডিরেক্ট ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun deleteScene(sceneId: String) {
        val project = _uiState.value.activeProject ?: return
        if (project.scenes.size <= 1) {
            _uiState.update { it.copy(errorMessage = "অন্তত ১টি দৃশ্য থাকতে হবে।") }
            return
        }
        val filtered = project.scenes.filterNot { it.id == sceneId }
            .mapIndexed { i, s -> s.copy(order = i + 1) }
        updateActiveProject { it.copy(scenes = filtered) }
        _uiState.update {
            it.copy(selectedSceneIndex = it.selectedSceneIndex.coerceAtMost(filtered.lastIndex))
        }
    }

    fun regenerateScene(scene: SceneSpec) {
        val project = _uiState.value.activeProject ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "দৃশ্য ${scene.order} পুনর্নির্মাণ",
                        statusText = "নতুন JSON দৃশ্য তৈরি হচ্ছে..."
                    )
                )
            }
            try {
                val (newScene, modelUsed) = aiRepository.regenerateSingleScene(
                    existingScene = scene,
                    storyContext = project.prompt.ifBlank { project.title },
                    style = project.style,
                    language = project.language,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                updateScene(scene.id) { newScene }
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        lastModelUsed = modelUsed,
                        infoMessage = "দৃশ্য ${scene.order} আপডেট হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = formatAiError("পুনর্নির্মাণ ব্যর্থ", e)
                    )
                }
            }
        }
    }

    private fun resolveVoicePresetForScene(project: StudioProject, scene: SceneSpec): VoicePreset {
        val locked = project.seriesId?.let { sid ->
            seriesList.value.firstOrNull { it.id == sid }
                ?.characters
                ?.firstOrNull { ch ->
                    scene.speakerName.isNotBlank() &&
                        ch.name.trim().equals(scene.speakerName.trim(), ignoreCase = true)
                }
                ?.voicePreset
        }
        return if (locked != null && scene.voicePreset == VoicePreset.NATURAL) locked else scene.voicePreset
    }

    // ---- VOICEOVER / TTS CACHING ----
    fun generateVoiceForCurrentScene() {
        val project = _uiState.value.activeProject ?: return
        val scene = project.scenes.getOrNull(_uiState.value.selectedSceneIndex) ?: return
        val spokenText = scene.dialogue.ifBlank { scene.narration }.trim()
        if (spokenText.isBlank()) {
            _uiState.update { it.copy(errorMessage = "ভয়েস বানানোর জন্য এই দৃশ্যে লেখা নেই।") }
            return
        }

        val resolvedPreset = resolveVoicePresetForScene(project, scene)
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "বাংলা ভয়েস তৈরি",
                        statusText = "ক্যাশ যাচাই হচ্ছে..."
                    )
                )
            }
            try {
                val voiceStyle = "${scene.speakerName.ifBlank { "default" }}_${resolvedPreset.id}"
                val cachedPath = repository.getCachedTtsPath(spokenText, voiceStyle, project.language)
                if (cachedPath != null) {
                    attachVoiceToCurrentScene(cachedPath, "ক্যাশ (${resolvedPreset.labelBn})")
                    _uiState.update {
                        it.copy(
                            asyncTask = AsyncTaskState(isRunning = false),
                            infoMessage = "ক্যাশ থেকে দ্রুত ভয়েস যুক্ত হয়েছে!"
                        )
                    }
                    return@launch
                }

                _uiState.update {
                    it.copy(asyncTask = it.asyncTask.copy(statusText = "বাংলা ভয়েস (${resolvedPreset.labelBn}) তৈরি হচ্ছে..."))
                }
                val result = audioController.synthesizeToWav(
                    text = spokenText,
                    languageLabel = project.language,
                    pitch = resolvedPreset.pitch,
                    speechRate = resolvedPreset.speechRate
                )
                result.onSuccess { file ->
                    val durMs = (audioController.getAudioDurationSec(file.absolutePath) * 1000).toLong()
                    repository.cacheTts(spokenText, voiceStyle, project.language, file.absolutePath, durMs, "ON_DEVICE_TTS")
                    attachVoiceToCurrentScene(file.absolutePath, resolvedPreset.labelBn)
                    _uiState.update {
                        it.copy(
                            asyncTask = AsyncTaskState(isRunning = false),
                            infoMessage = "ভয়েস তৈরি ও ক্যাশ হয়েছে!"
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            asyncTask = AsyncTaskState(isRunning = false),
                            errorMessage = err.localizedMessage ?: "ভয়েস তৈরি ব্যর্থ।"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun generateVoiceForAllScenes() {
        val project = _uiState.value.activeProject ?: return
        if (project.scenes.isEmpty()) return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            var completed = 0
            val total = project.scenes.size
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "সব দৃশ্যের ভয়েস তৈরি",
                        statusText = "প্রস্তুতি চলছে...",
                        progress = 0.01f
                    ),
                    errorMessage = null
                )
            }
            try {
                var updatedScenes = project.scenes
                project.scenes.forEachIndexed { idx, scene ->
                    val spoken = scene.dialogue.ifBlank { scene.narration }.trim()
                    if (spoken.isNotBlank() && scene.voiceAudioPath.isNullOrBlank()) {
                        val resolvedPreset = resolveVoicePresetForScene(project, scene)
                        _uiState.update { s ->
                            s.copy(
                                asyncTask = s.asyncTask.copy(
                                    statusText = "দৃশ্য ${idx + 1} / $total তৈরি হচ্ছে (${resolvedPreset.labelBn})...",
                                    progress = idx.toFloat() / total.toFloat()
                                )
                            )
                        }
                        val voiceStyle = "${scene.speakerName.ifBlank { "default" }}_${resolvedPreset.id}"
                        val cached = repository.getCachedTtsPath(spoken, voiceStyle, project.language)
                        val finalPath: String? = cached ?: run {
                            val res = audioController.synthesizeToWav(
                                text = spoken,
                                languageLabel = project.language,
                                pitch = resolvedPreset.pitch,
                                speechRate = resolvedPreset.speechRate
                            )
                            res.getOrNull()?.also { file ->
                                val durMs = (audioController.getAudioDurationSec(file.absolutePath) * 1000).toLong()
                                repository.cacheTts(spoken, voiceStyle, project.language, file.absolutePath, durMs, "ON_DEVICE_TTS")
                            }?.absolutePath
                        }
                        if (finalPath != null) {
                            updatedScenes = updatedScenes.map {
                                if (it.id == scene.id) it.copy(voiceAudioPath = finalPath, voiceSource = resolvedPreset.labelBn) else it
                            }
                            completed++
                        }
                    }
                }
                val updatedProject = project.copy(scenes = updatedScenes, updatedAt = System.currentTimeMillis())
                repository.saveProject(updatedProject)
                syncProjectToCloudDebounced(updatedProject, immediate = true)
                _uiState.update {
                    it.copy(
                        activeProject = updatedProject,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = if (completed > 0) "$completed টি দৃশ্যের ভয়েস তৈরি সম্পন্ন!" else "সব দৃশ্যে আগেই ভয়েস যুক্ত আছে।"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = "ব্যাচ ভয়েস তৈরি ব্যর্থ: ${e.localizedMessage ?: "ত্রুটি"}"
                    )
                }
            }
        }
    }

    fun attachVoiceToCurrentScene(pathOrUri: String, sourceLabel: String) {
        val project = _uiState.value.activeProject ?: return
        val sceneIndex = _uiState.value.selectedSceneIndex
        val scene = project.scenes.getOrNull(sceneIndex) ?: return
        var sceneStart = 0f
        for (i in 0 until sceneIndex) {
            sceneStart += project.scenes[i].durationSec.toFloat()
        }
        val durSec = audioController.getAudioDurationSec(pathOrUri).toFloat()
            .takeIf { it > 0.4f } ?: scene.durationSec.toFloat()
        updateActiveProject { current ->
            val updatedScenes = current.scenes.map {
                if (it.id == scene.id) it.copy(voiceAudioPath = pathOrUri, voiceSource = sourceLabel) else it
            }
            val updatedTimeline = current.timeline?.let { tl ->
                val remaining = tl.dialogueClips.filterNot { it.sceneId == scene.id }
                val newClip = DialogueAudioClip(
                    sceneId = scene.id,
                    label = scene.speakerName.ifBlank { scene.title },
                    audioPath = pathOrUri,
                    startSec = sceneStart,
                    durationSec = durSec.coerceIn(0.5f, 60f),
                    volume = 1.0f,
                    sourceLabel = sourceLabel
                )
                tl.copy(dialogueClips = remaining + newClip)
            }
            current.copy(scenes = updatedScenes, timeline = updatedTimeline)
        }
    }

    fun setBgMusicPreset(preset: BgMusicPreset, customUri: String? = null) {
        updateActiveProject { project ->
            val updatedTimeline = project.timeline?.let { tl ->
                if (preset == BgMusicPreset.NONE) {
                    tl.copy(musicClips = emptyList())
                } else if (tl.musicClips.isNotEmpty()) {
                    val first = tl.musicClips.first().copy(
                        preset = preset,
                        label = preset.labelBn,
                        customUri = customUri ?: if (preset == BgMusicPreset.CUSTOM) tl.musicClips.first().customUri else null
                    )
                    tl.copy(musicClips = listOf(first) + tl.musicClips.drop(1))
                } else tl
            }
            project.copy(
                bgMusicPreset = preset,
                bgMusicCustomUri = customUri ?: project.bgMusicCustomUri,
                timeline = updatedTimeline
            )
        }
    }

    // ---- MULTITRACK TIMELINE EDITOR ----
    fun updateTimeline(newTimeline: TimelineState, recordHistory: Boolean = true) {
        val project = _uiState.value.activeProject ?: return
        if (recordHistory) {
            val prev = project.resolvedTimeline()
            timelineUndoStack.add(prev)
            if (timelineUndoStack.size > 30) timelineUndoStack.removeAt(0)
            timelineRedoStack.clear()
        }
        updateActiveProject { it.copy(timeline = newTimeline) }
        _uiState.update {
            it.copy(
                canUndoTimeline = timelineUndoStack.isNotEmpty(),
                canRedoTimeline = timelineRedoStack.isNotEmpty()
            )
        }
    }

    fun undoTimeline() {
        val project = _uiState.value.activeProject ?: return
        if (timelineUndoStack.isEmpty()) return
        val current = project.resolvedTimeline()
        val prev = timelineUndoStack.removeAt(timelineUndoStack.lastIndex)
        timelineRedoStack.add(current)
        updateActiveProject { it.copy(timeline = prev) }
        _uiState.update {
            it.copy(
                canUndoTimeline = timelineUndoStack.isNotEmpty(),
                canRedoTimeline = timelineRedoStack.isNotEmpty()
            )
        }
    }

    fun redoTimeline() {
        val project = _uiState.value.activeProject ?: return
        if (timelineRedoStack.isEmpty()) return
        val current = project.resolvedTimeline()
        val next = timelineRedoStack.removeAt(timelineRedoStack.lastIndex)
        timelineUndoStack.add(current)
        updateActiveProject { it.copy(timeline = next) }
        _uiState.update {
            it.copy(
                canUndoTimeline = timelineUndoStack.isNotEmpty(),
                canRedoTimeline = timelineRedoStack.isNotEmpty()
            )
        }
    }

    fun generateVoiceClipAt(sceneId: String, startSec: Float) {
        val project = _uiState.value.activeProject ?: return
        val scene = project.scenes.firstOrNull { it.id == sceneId } ?: return
        val spokenText = scene.dialogue.ifBlank { scene.narration }.trim()
        if (spokenText.isBlank()) {
            _uiState.update { it.copy(errorMessage = "ভয়েস বানানোর জন্য এই দৃশ্যে কোনো সংলাপ বা বর্ণনা নেই।") }
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "সংলাপ অডিও ক্লিপ তৈরি",
                        statusText = "বাংলা TTS ভয়েস তৈরি হচ্ছে..."
                    )
                )
            }
            try {
                val resolvedPreset = resolveVoicePresetForScene(project, scene)
                val voiceStyle = "${scene.speakerName.ifBlank { "default" }}_${resolvedPreset.id}"
                val cachedPath = repository.getCachedTtsPath(spokenText, voiceStyle, project.language)
                val finalPath: String
                val sourceLabel: String
                if (cachedPath != null) {
                    finalPath = cachedPath
                    sourceLabel = "ক্যাশ (${resolvedPreset.labelBn})"
                } else {
                    val result = audioController.synthesizeToWav(
                        text = spokenText,
                        languageLabel = project.language,
                        pitch = resolvedPreset.pitch,
                        speechRate = resolvedPreset.speechRate
                    )
                    val file = result.getOrElse { err ->
                        _uiState.update {
                            it.copy(
                                asyncTask = AsyncTaskState(isRunning = false),
                                errorMessage = err.localizedMessage ?: "ভয়েস তৈরি ব্যর্থ।"
                            )
                        }
                        return@launch
                    }
                    val durMs = (audioController.getAudioDurationSec(file.absolutePath) * 1000).toLong()
                    repository.cacheTts(spokenText, voiceStyle, project.language, file.absolutePath, durMs, "ON_DEVICE_TTS")
                    finalPath = file.absolutePath
                    sourceLabel = resolvedPreset.labelBn
                }
                val durSec = audioController.getAudioDurationSec(finalPath).toFloat().coerceIn(1f, 20f)
                val newClip = DialogueAudioClip(
                    sceneId = scene.id,
                    label = scene.speakerName.ifBlank { "দৃশ্য ${scene.order}" },
                    audioPath = finalPath,
                    startSec = startSec.coerceAtLeast(0f),
                    durationSec = durSec,
                    volume = 1.0f,
                    sourceLabel = sourceLabel
                )
                val tl = project.resolvedTimeline()
                updateTimeline(tl.copy(dialogueClips = tl.dialogueClips + newClip), recordHistory = true)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "সংলাপ অডিও ক্লিপ টাইমলাইনে যুক্ত হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun stopRecordingDialogueClip(startSec: Float) {
        recordingTimerJob?.cancel()
        val file = audioController.stopRecording()
        val durSec = file?.let { audioController.getAudioDurationSec(it.absolutePath).toFloat() }?.coerceIn(0.8f, 60f) ?: 0f
        _uiState.update { it.copy(isRecording = false, recordingAmplitude = 0f) }
        val project = _uiState.value.activeProject ?: return
        if (file != null) {
            val newClip = DialogueAudioClip(
                sceneId = project.scenes.getOrNull(_uiState.value.selectedSceneIndex)?.id.orEmpty(),
                label = "নিজস্ব রেকর্ড",
                audioPath = file.absolutePath,
                startSec = startSec.coerceAtLeast(0f),
                durationSec = durSec.coerceAtLeast(1.5f),
                volume = 1.0f,
                sourceLabel = "মাইক্রোফোন"
            )
            val tl = project.resolvedTimeline()
            updateTimeline(tl.copy(dialogueClips = tl.dialogueClips + newClip), recordHistory = true)
            _uiState.update { it.copy(infoMessage = "রেকর্ড করা সংলাপ টাইমলাইনে যুক্ত হয়েছে!") }
        }
    }

    fun addDialogueClipFromUri(uriStr: String, startSec: Float) {
        val project = _uiState.value.activeProject ?: return
        val durSec = audioController.getAudioDurationSec(uriStr).toFloat().coerceIn(1f, 60f)
        val newClip = DialogueAudioClip(
            sceneId = project.scenes.getOrNull(_uiState.value.selectedSceneIndex)?.id.orEmpty(),
            label = "আপলোড সংলাপ",
            audioPath = uriStr,
            startSec = startSec.coerceAtLeast(0f),
            durationSec = durSec,
            volume = 1.0f,
            sourceLabel = "ফাইল"
        )
        val tl = project.resolvedTimeline()
        updateTimeline(tl.copy(dialogueClips = tl.dialogueClips + newClip), recordHistory = true)
        _uiState.update { it.copy(infoMessage = "অডিও সংলাপ টাইমলাইনে যুক্ত হয়েছে!") }
    }

    // ---- VIDEO EXPORT & PUBLISHING PIPELINE ----
    fun startVideoExport(
        quality: ExportQuality,
        showWatermark: Boolean,
        includeIntroOutro: Boolean = true,
        creatorCredit: String = ""
    ) {
        val project = _uiState.value.activeProject ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    exportedVideoFile = null,
                    savedGalleryUri = null,
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "${quality.labelBn} MP4 এক্সপোর্ট হচ্ছে",
                        statusText = "রেন্ডারিং শুরু হচ্ছে...",
                        progress = 0.01f
                    )
                )
            }
            try {
                val branding = ChannelBrandingStore.load(getApplication(), project.id)
                val epBadge = if (branding.showEpisodeBadge) {
                    Regex("পর্ব\\s*[০-৯0-9]+").find(project.title)?.value
                        ?: project.episodeNumber?.let { "পর্ব $it" }.orEmpty()
                } else ""
                val res = VideoExporter.exportProjectToMp4(
                    context = getApplication(),
                    project = project,
                    config = VideoExporter.ExportConfig(
                        quality = quality,
                        showWatermark = showWatermark,
                        includeIntroOutro = includeIntroOutro,
                        creatorCredit = creatorCredit.trim(),
                        channelName = branding.channelName,
                        channelTagline = branding.channelTagline,
                        brandingTemplateId = branding.template.id,
                        showSubscribeCta = branding.showSubscribeCta,
                        logoPath = branding.logoPath,
                        logoScale = branding.logoScale,
                        logoOpacity = branding.logoOpacity,
                        episodeBadge = epBadge,
                        watermarkCorner = branding.watermarkCorner.id,
                        showProgressBar = branding.showProgressBar,
                        progressBarAtTop = branding.progressBarAtTop,
                        bitrateMultiplier = if (branding.dataSaverMode) 0.55f else 1.0f,
                        outroQuoteText = branding.outroQuoteText
                    ),
                    onProgress = { p, msg ->
                        _uiState.update { s ->
                            s.copy(asyncTask = s.asyncTask.copy(progress = p, statusText = msg))
                        }
                    }
                )
                res.onSuccess { file ->
                    _uiState.update {
                        it.copy(
                            exportedVideoFile = file,
                            asyncTask = AsyncTaskState(isRunning = false),
                            infoMessage = "ভিডিও সফলভাবে এক্সপোর্ট হয়েছে!"
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            asyncTask = AsyncTaskState(isRunning = false),
                            errorMessage = "এক্সপোর্ট ব্যর্থ: ${err.localizedMessage ?: "ত্রুটি হয়েছে"}"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun saveExportToGallery() {
        val file = _uiState.value.exportedVideoFile ?: return
        val title = _uiState.value.activeProject?.title ?: "AnimeStudio"
        viewModelScope.launch {
            val res = VideoExporter.saveVideoToGallery(getApplication(), file, title)
            res.onSuccess { uri ->
                _uiState.update {
                    it.copy(savedGalleryUri = uri, infoMessage = "ভিডিও ফোনের গ্যালারিতে (Movies/AnimeStudio) সেভ হয়েছে!")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorMessage = "গ্যালারিতে সেভ ব্যর্থ: ${err.localizedMessage ?: "সমস্যা"}")
                }
            }
        }
    }

    fun exportAndShareSrt() {
        val project = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                VideoExporter.exportSrtSubtitles(getApplication(), project)
            }
            res.onSuccess { file ->
                shareExportedFile(file, "text/plain", "বাংলা সাবটাইটেল (.srt) শেয়ার করুন")
                _uiState.update { it.copy(infoMessage = "বাংলা .srt সাবটাইটেল তৈরি হয়েছে!") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "সাবটাইটেল এক্সপোর্ট ব্যর্থ: ${err.localizedMessage ?: "ত্রুটি"}") }
            }
        }
    }

    fun exportAndShareScriptTxt() {
        val project = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                VideoExporter.exportBengaliScriptTxt(getApplication(), project)
            }
            res.onSuccess { file ->
                shareExportedFile(file, "text/plain", "বাংলা স্ক্রিপ্ট (.txt) শেয়ার করুন")
                _uiState.update { it.copy(infoMessage = "প্রিন্টযোগ্য বাংলা স্ক্রিপ্ট (.txt) তৈরি হয়েছে!") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "স্ক্রিপ্ট এক্সপোর্ট ব্যর্থ: ${err.localizedMessage ?: "ত্রুটি"}") }
            }
        }
    }

    fun exportAndShareJsonBackup() {
        val project = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                VideoExporter.exportProjectJsonBackup(getApplication(), project)
            }
            res.onSuccess { file ->
                shareExportedFile(file, "application/json", "প্রজেক্ট ব্যাকআপ (.json) শেয়ার করুন")
                _uiState.update { it.copy(infoMessage = "প্রজেক্ট JSON ব্যাকআপ তৈরি হয়েছে!") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "ব্যাকআপ এক্সপোর্ট ব্যর্থ: ${err.localizedMessage ?: "ত্রুটি"}") }
            }
        }
    }

    fun importProjectFromJson(jsonText: String) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                VideoExporter.parseProjectJsonBackup(jsonText)
            }
            res.onSuccess { imported ->
                repository.saveProject(imported)
                syncProjectToCloudDebounced(imported, immediate = true)
                _uiState.update { it.copy(infoMessage = "\"${imported.title}\" সফলভাবে ইমপোর্ট হয়েছে!") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "JSON ইমপোর্ট ব্যর্থ: ${err.localizedMessage ?: "অবৈধ ফাইল"}") }
            }
        }
    }

    fun exportAndShareContactSheet() {
        val project = _uiState.value.activeProject ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "স্টোরিবোর্ড কন্টাক্ট শিট তৈরি",
                        statusText = "সব প্যানেল সাজিয়ে PNG তৈরি হচ্ছে..."
                    )
                )
            }
            val res = withContext(Dispatchers.Default) {
                VideoExporter.exportStoryboardContactSheet(getApplication(), project)
            }
            _uiState.update { it.copy(asyncTask = AsyncTaskState(isRunning = false)) }
            res.onSuccess { file ->
                shareExportedFile(file, "image/png", "স্টোরিবোর্ড কন্টাক্ট শিট শেয়ার করুন")
                _uiState.update { it.copy(infoMessage = "স্টোরিবোর্ড কন্টাক্ট শিট PNG তৈরি হয়েছে!") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "কন্টাক্ট শিট তৈরি ব্যর্থ: ${err.localizedMessage ?: "ত্রুটি"}") }
            }
        }
    }

    fun exportAndSharePoster() {
        val project = _uiState.value.activeProject ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "থাম্বনেইল পোস্টার তৈরি",
                        statusText = "হিরো দৃশ্য থেকে HD PNG পোস্টার বানানো হচ্ছে..."
                    )
                )
            }
            val res = withContext(Dispatchers.Default) {
                VideoExporter.exportThumbnailPoster(getApplication(), project)
            }
            _uiState.update { it.copy(asyncTask = AsyncTaskState(isRunning = false)) }
            res.onSuccess { file ->
                shareExportedFile(file, "image/png", "থাম্বনেইল পোস্টার শেয়ার করুন")
                _uiState.update { it.copy(infoMessage = "থাম্বনেইল পোস্টার PNG তৈরি হয়েছে!") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "পোস্টার তৈরি ব্যর্থ: ${err.localizedMessage ?: "ত্রুটি"}") }
            }
        }
    }

    fun exportAndShareProThumbnail(config: VideoExporter.ThumbnailConfig) {
        val project = _uiState.value.activeProject ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "প্রো বাংলা থাম্বনেইল তৈরি",
                        statusText = "বোল্ড বাংলা শিরোনাম ও ব্যাজসহ PNG রেন্ডার হচ্ছে..."
                    )
                )
            }
            val res = withContext(Dispatchers.Default) {
                VideoExporter.exportProThumbnail(getApplication(), project, config)
            }
            _uiState.update { it.copy(asyncTask = AsyncTaskState(isRunning = false)) }
            res.onSuccess { file ->
                shareExportedFile(file, "image/png", "প্রো বাংলা থাম্বনেইল শেয়ার করুন")
                _uiState.update { it.copy(infoMessage = "প্রো বাংলা থাম্বনেইল PNG তৈরি হয়েছে!") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "থাম্বনেইল তৈরি ব্যর্থ: ${err.localizedMessage ?: "ত্রুটি"}") }
            }
        }
    }

    fun importCustomBackgroundPhoto(sceneId: String, uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(getApplication<Application>().filesDir, "custom_bg").apply { mkdirs() }
                    val outFile = File(dir, "bg_${System.currentTimeMillis()}.jpg")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: return@runCatching null
                    outFile.absolutePath.takeIf { outFile.exists() && outFile.length() > 64L }
                }.getOrNull()
            }
            if (savedPath != null) {
                updateScene(sceneId) { it.copy(imageUri = savedPath) }
                _uiState.update { it.copy(infoMessage = "নিজস্ব ব্যাকগ্রাউন্ড ছবি স্থায়ীভাবে সেভ হয়েছে!") }
            } else {
                _uiState.update { it.copy(errorMessage = "ছবিটি পড়া যায়নি, অন্য ছবি চেষ্টা করুন।") }
            }
        }
    }

    fun duplicateActiveProjectAsNextEpisode() {
        val source = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val partRegex = Regex("পর্ব\\s*(\\d+)")
            val nextTitle = partRegex.find(source.title)?.let { m ->
                val n = (m.groupValues[1].toIntOrNull() ?: 1) + 1
                source.title.replace(m.value, "পর্ব $n")
            } ?: "${source.title} — পর্ব ২"
            val clonedScenes = source.scenes.map { sc ->
                sc.copy(id = UUID.randomUUID().toString())
            }
            val newProject = source.copy(
                id = UUID.randomUUID().toString(),
                title = nextTitle.take(64),
                episodeNumber = (source.episodeNumber ?: 1) + 1,
                scenes = clonedScenes,
                timeline = null,
                createdAt = now,
                updatedAt = now
            )
            // Copy channel branding too
            val oldBranding = ChannelBrandingStore.load(getApplication(), source.id)
            ChannelBrandingStore.save(getApplication(), oldBranding, newProject.id)
            repository.saveProject(newProject)
            _uiState.update {
                it.copy(
                    activeProject = newProject,
                    selectedSceneIndex = 0,
                    infoMessage = "\"${newProject.title}\" তৈরি হয়েছে — এখন নতুন পর্বটি এডিট করুন!"
                )
            }
        }
    }

    fun exportAndShareBanglaPdfManual() {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "বাংলা PDF ইউজার ম্যানুয়াল তৈরি",
                        statusText = "সব নতুন ফিচারের নির্দেশিকা তৈরি হচ্ছে..."
                    )
                )
            }
            val res = BanglaPdfManualGenerator.generateManualPdf(getApplication())
            _uiState.update { it.copy(asyncTask = AsyncTaskState(isRunning = false)) }
            res.onSuccess { file ->
                shareExportedFile(file, "application/pdf", "বাংলা PDF ইউজার ম্যানুয়াল শেয়ার করুন")
                _uiState.update { it.copy(infoMessage = "আপডেটেড বাংলা PDF ম্যানুয়াল তৈরি হয়েছে!") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = "PDF তৈরি ব্যর্থ: ${err.localizedMessage ?: "ত্রুটি"}") }
            }
        }
    }

    private fun shareExportedFile(file: File, mimeType: String, chooserTitle: String) {
        val app = getApplication<Application>()
        runCatching {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(chooser)
        }.onFailure { err ->
            Log.e(TAG, "Failed to share exported file", err)
            _uiState.update { it.copy(errorMessage = "শেয়ার অ্যাপ খোলা যায়নি: ${err.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun generatePublishingKit() {
        val project = _uiState.value.activeProject ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = "AI পাবলিশিং কিট তৈরি",
                        statusText = "শিরোনাম, ক্যাপশন ও হ্যাশট্যাগ তৈরি হচ্ছে..."
                    ),
                    errorMessage = null
                )
            }
            try {
                val sceneLines = project.scenes.joinToString("\n") { s ->
                    "${s.title}: ${s.dialogue.ifBlank { s.narration }}"
                }
                val (metadata, modelUsed) = aiRepository.generatePublishingMetadata(
                    projectTitle = project.title,
                    summary = project.summary,
                    sceneLines = sceneLines,
                    preferredModelId = _uiState.value.liveStudioGen.selectedAiModelId,
                    onStatus = { status ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = status)) }
                    }
                )
                _uiState.update {
                    it.copy(
                        publishingMetadata = metadata,
                        lastModelUsed = modelUsed,
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = "AI পাবলিশিং কিট তৈরি হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = "পাবলিশিং কিট তৈরি ব্যর্থ: ${e.localizedMessage ?: "ত্রুটি হয়েছে"}"
                    )
                }
            }
        }
    }

    // ---- AI SCENE BACKGROUND ART GENERATOR ----
    private fun backgroundDir(): File = File(getApplication<Application>().filesDir, "scene_backgrounds").apply { mkdirs() }

    private fun refreshSavedBackgrounds() {
        viewModelScope.launch(Dispatchers.IO) {
            val paths = backgroundDir()
                .listFiles { f -> f.isFile && f.extension.equals("png", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.map { it.absolutePath }
                .orEmpty()
            _uiState.update { it.copy(savedBackgroundPaths = paths) }
        }
    }

    fun openAiBackgroundSheet() {
        refreshSavedBackgrounds()
        _uiState.update { it.copy(showBackgroundSheet = true, errorMessage = null) }
    }

    fun dismissAiBackgroundSheet() {
        _uiState.update { it.copy(showBackgroundSheet = false) }
    }

    fun cancelBackgroundGeneration() {
        bgGenJob?.cancel()
        bgGenJob = null
        _uiState.update { it.copy(bgGenState = BgGenUiState.Idle) }
    }

    fun generateSceneBackground(prompt: String, mood: String, ratio: AspectRatioOption) {
        val cleaned = prompt.trim()
        if (cleaned.length < 5) {
            _uiState.update { it.copy(bgGenState = BgGenUiState.Error("দৃশ্যের পরিবেশ অন্তত ৫ অক্ষরে বর্ণনা করুন।")) }
            return
        }
        bgGenJob?.cancel()
        bgGenJob = viewModelScope.launch {
            _uiState.update { it.copy(bgGenState = BgGenUiState.Loading) }
            try {
                val bitmap = aiRepository.generateSceneBackground(
                    prompt = cleaned,
                    moodLabel = mood,
                    aspectRatio = ratio
                )
                val outFile = withContext(Dispatchers.IO) {
                    val file = File(backgroundDir(), "bg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
                    }
                    file
                }
                val updatedList = listOf(outFile.absolutePath) + _uiState.value.savedBackgroundPaths.filter { it != outFile.absolutePath }
                _uiState.update {
                    it.copy(
                        bgGenState = BgGenUiState.Success(outFile.absolutePath),
                        savedBackgroundPaths = updatedList
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(bgGenState = BgGenUiState.Error("সময় শেষ হয়েছে। আবার চেষ্টা করুন।")) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        bgGenState = BgGenUiState.Error(
                            e.localizedMessage ?: "AI ব্যাকগ্রাউন্ড তৈরি ব্যর্থ হয়েছে।"
                        )
                    )
                }
            }
        }
    }

    fun applyBackgroundToCurrentScene(fileUriString: String) {
        val project = _uiState.value.activeProject ?: return
        val scene = project.scenes.getOrNull(_uiState.value.selectedSceneIndex) ?: return
        updateScene(scene.id) { it.copy(imageUri = fileUriString) }
        _uiState.update { it.copy(infoMessage = "AI ব্যাকগ্রাউন্ড দৃশ্য ${scene.order}-এ যুক্ত হয়েছে!") }
    }

    // ---- AI VOICE TOOLS (TRANSCRIBE, VOICE CHAT, LIVE TRANSLATION) ----
    fun showInfo(message: String) {
        _uiState.update { it.copy(infoMessage = message) }
    }

    fun startVoiceToolRecording(target: String) {
        audioController.stopSpeaking()
        val file = audioController.startRecording()
        if (file == null) {
            _uiState.update { it.copy(errorMessage = "মাইক্রোফোন চালু করা যায়নি। অনুমতি যাচাই করুন।") }
            return
        }
        _uiState.update {
            it.copy(isRecording = true, recordingElapsedSec = 0, recordingAmplitude = 0f)
        }
        recordingTimerJob?.cancel()
        recordingTimerJob = viewModelScope.launch {
            var elapsedMs = 0
            while (elapsedMs < 60_000) {
                delay(200L)
                elapsedMs += 200
                val amp = audioController.getMaxAmplitudeNormalized()
                _uiState.update {
                    it.copy(recordingElapsedSec = elapsedMs / 1000, recordingAmplitude = amp)
                }
            }
            stopVoiceToolRecording(target)
        }
    }

    fun stopVoiceToolRecording(target: String) {
        recordingTimerJob?.cancel()
        val file = audioController.stopRecording()
        _uiState.update { it.copy(isRecording = false, recordingAmplitude = 0f) }
        if (file == null) {
            _uiState.update { it.copy(errorMessage = "কোনো অডিও রেকর্ড হয়নি।") }
            return
        }
        when {
            target == "transcribe" -> {
                _uiState.update {
                    it.copy(
                        transcriptAudioPath = file.absolutePath,
                        transcriptResult = null,
                        infoMessage = "ভয়েস রেকর্ড সম্পন্ন! এখন ট্রান্সক্রাইব করুন।"
                    )
                }
            }
            target == "chat" -> {
                sendVoiceChatAudio(file.absolutePath, "বাংলা")
            }
            target.startsWith("translate:") -> {
                val targetLang = target.removePrefix("translate:").ifBlank { "English" }
                translateLiveAudio(file.absolutePath, "স্বয়ংক্রিয়", targetLang)
            }
        }
    }

    fun setPickedAudioForTranscribe(uriString: String) {
        _uiState.update {
            it.copy(
                transcriptAudioPath = uriString,
                transcriptResult = null,
                errorMessage = null,
                infoMessage = if (it.appLanguage == AppLanguage.EN) "Audio file loaded." else "অডিও ফাইল লোড হয়েছে।"
            )
        }
    }

    fun transcribeSelectedAudioDetailed(languageHint: String) {
        val path = _uiState.value.transcriptAudioPath
        if (path.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    infoMessage = null,
                    errorMessage = if (it.appLanguage == AppLanguage.EN) "Please record or upload audio first." else "আগে অডিও রেকর্ড বা আপলোড করুন।"
                )
            }
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    asyncTask = AsyncTaskState(
                        isRunning = true,
                        title = if (it.appLanguage == AppLanguage.EN) "AI Audio Transcription" else "AI অডিও ট্রান্সক্রিপশন",
                        statusText = if (it.appLanguage == AppLanguage.EN) "Reading audio..." else "অডিও পড়া হচ্ছে..."
                    ),
                    errorMessage = null,
                    infoMessage = null
                )
            }
            try {
                val pair = audioController.readAudioBytesAndMime(path)
                    ?: throw IllegalStateException(
                        if (_uiState.value.appLanguage == AppLanguage.EN) "Could not read audio file." else "অডিও ফাইল পড়া যায়নি।"
                    )
                val result = aiRepository.transcribeAudioDetailed(
                    audioBytes = pair.first,
                    mimeType = pair.second,
                    languageHint = languageHint,
                    onStatus = { st ->
                        _uiState.update { s -> s.copy(asyncTask = s.asyncTask.copy(statusText = st)) }
                    }
                )
                _uiState.update {
                    it.copy(
                        transcriptResult = result,
                        lastModelUsed = result.modelUsed,
                        asyncTask = AsyncTaskState(isRunning = false),
                        errorMessage = null,
                        infoMessage = if (it.appLanguage == AppLanguage.EN) "Transcription complete!" else "ট্রান্সক্রিপশন সম্পন্ন হয়েছে!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Detailed transcription failed", e)
                _uiState.update {
                    it.copy(
                        asyncTask = AsyncTaskState(isRunning = false),
                        infoMessage = null,
                        errorMessage = formatAiError(
                            if (it.appLanguage == AppLanguage.EN) "Transcription failed" else "ট্রান্সক্রিপশন ব্যর্থ",
                            e
                        )
                    )
                }
            }
        }
    }

    fun sendTranscriptToCreatePrompt(transcriptText: String) {
        navigateTo(StudioRoute.Create(CreationMode.PROMPT, initialPrompt = transcriptText))
    }

    fun sendVoiceChatText(userText: String, preferredLanguage: String) {
        val clean = userText.trim()
        if (clean.isBlank()) return
        val historySnapshot = _uiState.value.voiceChatMessages
        val userMsg = VoiceChatMessage(isUser = true, text = clean)
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = VoiceChatMessage(id = assistantMsgId, isUser = false, text = "")
        _uiState.update {
            it.copy(
                voiceChatMessages = it.voiceChatMessages + userMsg + assistantPlaceholder,
                isVoiceChatStreaming = true,
                errorMessage = null
            )
        }
        voiceToolJob?.cancel()
        voiceToolJob = viewModelScope.launch {
            try {
                val (reply, modelUsed) = aiRepository.converseWithVoiceDirector(
                    history = historySnapshot,
                    userText = clean,
                    audioBytes = null,
                    audioMimeType = null,
                    preferredLanguage = preferredLanguage,
                    onChunk = { partial ->
                        _uiState.update { st ->
                            st.copy(
                                voiceChatMessages = st.voiceChatMessages.map { m ->
                                    if (m.id == assistantMsgId) m.copy(text = partial) else m
                                }
                            )
                        }
                    }
                )
                _uiState.update {
                    it.copy(
                        isVoiceChatStreaming = false,
                        lastModelUsed = modelUsed
                    )
                }
                audioController.speakText(reply, preferredLanguage)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice chat text failed", e)
                _uiState.update { st ->
                    st.copy(
                        isVoiceChatStreaming = false,
                        voiceChatMessages = st.voiceChatMessages.filterNot { it.id == assistantMsgId },
                        errorMessage = formatAiError("ভয়েস চ্যাট ব্যর্থ", e)
                    )
                }
            }
        }
    }

    private fun sendVoiceChatAudio(audioPath: String, preferredLanguage: String) {
        val historySnapshot = _uiState.value.voiceChatMessages
        val userMsg = VoiceChatMessage(isUser = true, text = "🎤 ভয়েস বার্তা")
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = VoiceChatMessage(id = assistantMsgId, isUser = false, text = "")
        _uiState.update {
            it.copy(
                voiceChatMessages = it.voiceChatMessages + userMsg + assistantPlaceholder,
                isVoiceChatStreaming = true,
                errorMessage = null
            )
        }
        voiceToolJob?.cancel()
        voiceToolJob = viewModelScope.launch {
            try {
                val pair = audioController.readAudioBytesAndMime(audioPath)
                    ?: throw IllegalStateException("ভয়েস অডিও পড়া যায়নি।")
                val (reply, modelUsed) = aiRepository.converseWithVoiceDirector(
                    history = historySnapshot,
                    userText = null,
                    audioBytes = pair.first,
                    audioMimeType = pair.second,
                    preferredLanguage = preferredLanguage,
                    onChunk = { partial ->
                        _uiState.update { st ->
                            st.copy(
                                voiceChatMessages = st.voiceChatMessages.map { m ->
                                    if (m.id == assistantMsgId) m.copy(text = partial) else m
                                }
                            )
                        }
                    }
                )
                _uiState.update {
                    it.copy(
                        isVoiceChatStreaming = false,
                        lastModelUsed = modelUsed
                    )
                }
                audioController.speakText(reply, preferredLanguage)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice chat audio failed", e)
                _uiState.update { st ->
                    st.copy(
                        isVoiceChatStreaming = false,
                        voiceChatMessages = st.voiceChatMessages.filterNot { it.id == assistantMsgId },
                        errorMessage = formatAiError("ভয়েস চ্যাট ব্যর্থ", e)
                    )
                }
            }
        }
    }

    fun clearVoiceChat() {
        voiceToolJob?.cancel()
        audioController.stopSpeaking()
        _uiState.update { it.copy(voiceChatMessages = emptyList(), isVoiceChatStreaming = false) }
    }

    fun translateLiveText(sourceText: String, sourceLang: String, targetLang: String) {
        val clean = sourceText.trim()
        if (clean.isBlank()) return
        _uiState.update { it.copy(translatedText = "", isTranslating = true, errorMessage = null) }
        voiceToolJob?.cancel()
        voiceToolJob = viewModelScope.launch {
            try {
                val (translated, modelUsed) = aiRepository.translateSpeechOrAudio(
                    sourceText = clean,
                    audioBytes = null,
                    audioMimeType = null,
                    sourceLang = sourceLang,
                    targetLang = targetLang,
                    onChunk = { partial ->
                        _uiState.update { it.copy(translatedText = partial) }
                    }
                )
                _uiState.update {
                    it.copy(translatedText = translated, isTranslating = false, lastModelUsed = modelUsed)
                }
                audioController.speakText(translated, targetLang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live text translation failed", e)
                _uiState.update {
                    it.copy(isTranslating = false, errorMessage = formatAiError("অনুবাদ ব্যর্থ", e))
                }
            }
        }
    }

    private fun translateLiveAudio(audioPath: String, sourceLang: String, targetLang: String) {
        _uiState.update { it.copy(translatedText = "", isTranslating = true, errorMessage = null) }
        voiceToolJob?.cancel()
        voiceToolJob = viewModelScope.launch {
            try {
                val pair = audioController.readAudioBytesAndMime(audioPath)
                    ?: throw IllegalStateException("অডিও পড়া যায়নি।")
                val (translated, modelUsed) = aiRepository.translateSpeechOrAudio(
                    sourceText = null,
                    audioBytes = pair.first,
                    audioMimeType = pair.second,
                    sourceLang = sourceLang,
                    targetLang = targetLang,
                    onChunk = { partial ->
                        _uiState.update { it.copy(translatedText = partial) }
                    }
                )
                _uiState.update {
                    it.copy(translatedText = translated, isTranslating = false, lastModelUsed = modelUsed)
                }
                audioController.speakText(translated, targetLang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live audio translation failed", e)
                _uiState.update {
                    it.copy(isTranslating = false, errorMessage = formatAiError("স্পিচ অনুবাদ ব্যর্থ", e))
                }
            }
        }
    }

    fun speakText(text: String, languageLabel: String) {
        audioController.speakText(text, languageLabel)
    }

    fun stopSpeaking() {
        audioController.stopSpeaking()
    }

    fun generateCostumeTexture(
        prompt: String,
        clothingLabel: String,
        primaryHex: String,
        secondaryHex: String
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) return
        textureGenJob?.cancel()
        _uiState.update { it.copy(textureGenState = TextureGenUiState.Loading) }
        textureGenJob = viewModelScope.launch {
            try {
                val bitmap = aiRepository.generateCostumeTexture(
                    prompt = cleanPrompt,
                    clothingLabel = clothingLabel,
                    primaryColorHex = primaryHex,
                    secondaryColorHex = secondaryHex
                )
                val savedFile = withContext(Dispatchers.IO) {
                    val dir = File(getApplication<Application>().filesDir, "costume_textures").apply {
                        if (!exists()) mkdirs()
                    }
                    val target = File(dir, "tex_${System.currentTimeMillis()}.png")
                    val scaled = if (bitmap.width > 512 || bitmap.height > 512) {
                        Bitmap.createScaledBitmap(bitmap, 512, 512, true)
                    } else bitmap
                    FileOutputStream(target).use { out ->
                        scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
                    }
                    if (scaled !== bitmap) scaled.recycle()
                    target
                }
                CostumeTextureHelper.clearCache()
                _uiState.update {
                    it.copy(
                        textureGenState = TextureGenUiState.Success(
                            filePath = savedFile.absolutePath,
                            prompt = cleanPrompt
                        ),
                        infoMessage = "AI কস্টিউম টেক্সচার তৈরি হয়েছে!"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI texture generation timed out", e)
                _uiState.update {
                    it.copy(textureGenState = TextureGenUiState.Error("সময় শেষ (৬০ সে.)। অনুগ্রহ করে আবার চেষ্টা করুন।"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI texture generation failed", e)
                _uiState.update {
                    it.copy(
                        textureGenState = TextureGenUiState.Error(
                            formatAiError("টেক্সচার তৈরি হয়নি", e)
                        )
                    )
                }
            }
        }
    }

    fun cancelTextureGeneration() {
        textureGenJob?.cancel()
        textureGenJob = null
        if (_uiState.value.textureGenState is TextureGenUiState.Loading) {
            _uiState.update { it.copy(textureGenState = TextureGenUiState.Idle) }
        }
    }

    fun clearTextureGenState() {
        _uiState.update { it.copy(textureGenState = TextureGenUiState.Idle) }
    }

    fun saveRiggedCharacter(
        seriesId: String?,
        entry: CharacterBibleEntry,
        syncToLinkedEpisodes: Boolean
    ) {
        if (!seriesId.isNullOrBlank()) {
            saveSeriesCharacter(seriesId, entry, syncToLinkedEpisodes)
            return
        }
        // Standalone rigging studio save: store inside a reusable studio cast series
        viewModelScope.launch {
            val libraryId = "studio_rig_library"
            val existing = repository.getSeries(libraryId)
            val updatedChars = if (existing == null) {
                listOf(entry)
            } else {
                val idx = existing.characters.indexOfFirst { it.id == entry.id }
                if (idx >= 0) {
                    existing.characters.toMutableList().apply { set(idx, entry) }
                } else {
                    existing.characters + entry
                }
            }
            val savedSeries = existing?.copy(
                characters = updatedChars,
                updatedAt = System.currentTimeMillis()
            ) ?: DramaSeries(
                id = libraryId,
                title = "কাস্টম চরিত্র স্টুডিও",
                genre = "রিগিং লাইব্রেরি",
                premise = "রিগিং ও AI কস্টিউম স্টুডিওতে তৈরি পুনর্ব্যবহারযোগ্য 2D/3D চরিত্রসমূহ।",
                episodeCount = 1,
                visualStyle = "2D / 3D",
                characters = updatedChars,
                episodes = emptyList()
            )
            repository.saveSeries(savedSeries)
            syncSeriesToCloud(savedSeries)
            _uiState.update {
                it.copy(infoMessage = "\"${entry.name}\" স্টুডিও লাইব্রেরিতে সেভ হয়েছে!")
            }
            navigateBack()
        }
    }

    fun saveCharacterDraftAndOpenRigging(seriesId: String, entry: CharacterBibleEntry) {
        viewModelScope.launch {
            val s = repository.getSeries(seriesId)
            if (s != null) {
                val idx = s.characters.indexOfFirst { it.id == entry.id }
                val updatedChars = if (idx >= 0) {
                    s.characters.toMutableList().apply { set(idx, entry) }
                } else {
                    s.characters + entry
                }
                val saved = s.copy(characters = updatedChars, updatedAt = System.currentTimeMillis())
                repository.saveSeries(saved)
                syncSeriesToCloud(saved)
            }
            clearTextureGenState()
            navigateTo(StudioRoute.CharacterRigging(seriesId = seriesId, characterId = entry.id))
        }
    }

    override fun onCleared() {
        super.onCleared()
        projectSyncJobs.values.forEach { it.cancel() }
        voiceToolJob?.cancel()
        textureGenJob?.cancel()
        bgGenJob?.cancel()
        audioController.release()
    }
}
