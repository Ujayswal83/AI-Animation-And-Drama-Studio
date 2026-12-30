package com.example.ui.screens

import android.graphics.Canvas as AndroidCanvas
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ModelConfig
import com.example.data.ai.AiStudioRepository
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraMove
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.DramaSeries
import com.example.data.model.EmotionType
import com.example.data.model.EpisodePlan
import com.example.data.model.SceneSpec
import com.example.data.model.StudioJsonCodec
import com.example.data.model.VisualMode
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet

private val ScriptboardMoods = listOf(
    "নাটকীয়",
    "আবেগঘন",
    "রহস্যময়",
    "হাস্যরসাত্মক",
    "শিক্ষামূলক"
)

private val ScriptboardDirectionHints = listOf(
    "চমকপ্রদ সমাপ্তি (Cliffhanger)",
    "বৃষ্টির রাতের আবেগঘন দৃশ্য",
    "গোপন তথ্য প্রকাশের মুহূর্ত",
    "বন্ধুত্বের মজার সংলাপ"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeriesStoryboardGeneratorScreen(
    series: DramaSeries,
    initialEpisodeNumber: Int?,
    draftSummary: String,
    draftScenes: List<SceneSpec>,
    draftVisualMode: VisualMode,
    draftAspectRatio: AspectRatioOption,
    draftModelUsed: String,
    onBack: () -> Unit,
    onPrepareEpisode: (String, Int) -> Unit,
    onGenerateScriptboard: (AiStudioRepository.EpisodeScriptboardRequest) -> Unit,
    onUpdateDraftSummary: (String) -> Unit,
    onUpdateDraftScene: (String, (SceneSpec) -> SceneSpec) -> Unit,
    onMoveDraftScene: (Int, Int) -> Unit,
    onDeleteDraftScene: (String) -> Unit,
    onRegenerateDraftScene: (DramaSeries, SceneSpec, String) -> Unit,
    onSaveAndOpen: (DramaSeries, EpisodePlan, VisualMode, AspectRatioOption, Boolean /* openEditor */) -> Unit
) {
    BackHandler(onBack = onBack)

    val episodes = series.episodes
    var selectedEpNumber by remember(series.id, initialEpisodeNumber) {
        mutableIntStateOf(
            initialEpisodeNumber?.takeIf { n -> episodes.any { it.episodeNumber == n } }
                ?: episodes.firstOrNull()?.episodeNumber
                ?: 1
        )
    }
    val selectedEpisode = episodes.firstOrNull { it.episodeNumber == selectedEpNumber }
        ?: episodes.firstOrNull()
        ?: EpisodePlan(episodeNumber = 1, title = "পর্ব ১", outline = series.premise)

    var selectedTab by remember { mutableIntStateOf(if (draftScenes.isNotEmpty()) 1 else 0) } // 0 = প্ল্যানার, 1 = দৃশ্যবোর্ড
    var selectedCastIds by remember(series.id) {
        mutableStateOf(series.characters.map { it.id }.toSet())
    }
    var sceneCount by remember { mutableIntStateOf(6) }
    var totalDurationSec by remember { mutableIntStateOf(45) }
    var visualMode by remember { mutableStateOf(draftVisualMode) }
    var aspectRatio by remember { mutableStateOf(draftAspectRatio) }
    var mood by remember { mutableStateOf(ScriptboardMoods.first()) }
    var customDirections by remember { mutableStateOf("") }
    var includeContinuity by remember { mutableStateOf(true) }

    // Switch automatically to the scene-by-scene scriptboard tab once AI generates scenes
    LaunchedEffect(draftScenes.size) {
        if (draftScenes.isNotEmpty()) selectedTab = 1
    }

    LaunchedEffect(series.id, selectedEpNumber) {
        onPrepareEpisode(series.id, selectedEpNumber)
    }

    val priorContinuity = remember(series.episodes, selectedEpNumber) {
        series.episodes.filter { it.episodeNumber < selectedEpNumber && it.continuitySummary.isNotBlank() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        StudioTopBar(
            title = "স্ক্রিপ্টবোর্ড স্টুডিও",
            subtitle = "${series.title} • পর্ব ${selectedEpisode.episodeNumber}",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        visualMode = if (visualMode == VisualMode.MODE_2D) VisualMode.MODE_3D else VisualMode.MODE_2D
                    },
                    modifier = Modifier.testTag("scriptboard_toggle_2d_3d")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = "2D / 3D প্রিভিউ পরিবর্তন",
                        tint = if (visualMode == VisualMode.MODE_3D) StudioAmber else StudioCyan
                    )
                }
            }
        )

        // Two-tab switcher: Planner vs Generated Scene-by-Scene Scriptboard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GeneratorTabButton(
                label = "প্ল্যানার",
                icon = Icons.Rounded.Tune,
                selected = selectedTab == 0,
                accent = StudioViolet,
                onClick = { selectedTab = 0 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scriptboard_tab_planner")
            )
            GeneratorTabButton(
                label = if (draftScenes.isNotEmpty()) "দৃশ্যবোর্ড (${draftScenes.size})" else "দৃশ্যবোর্ড",
                icon = Icons.Rounded.ViewList,
                selected = selectedTab == 1,
                accent = StudioCyan,
                onClick = { selectedTab = 1 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scriptboard_tab_scenes")
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (selectedTab == 0) {
                PlannerTabContent(
                    series = series,
                    episodes = episodes,
                    selectedEpisode = selectedEpisode,
                    onSelectEpisode = { selectedEpNumber = it },
                    priorContinuity = priorContinuity,
                    includeContinuity = includeContinuity,
                    onToggleContinuity = { includeContinuity = it },
                    selectedCastIds = selectedCastIds,
                    onToggleCharacter = { cid ->
                        selectedCastIds = if (cid in selectedCastIds) {
                            if (selectedCastIds.size > 1) selectedCastIds - cid else selectedCastIds
                        } else {
                            selectedCastIds + cid
                        }
                    },
                    visualMode = visualMode,
                    onSelectVisualMode = { visualMode = it },
                    aspectRatio = aspectRatio,
                    onSelectAspectRatio = { aspectRatio = it },
                    mood = mood,
                    onSelectMood = { mood = it },
                    sceneCount = sceneCount,
                    onChangeSceneCount = { sceneCount = it },
                    totalDurationSec = totalDurationSec,
                    onSelectDuration = { totalDurationSec = it },
                    customDirections = customDirections,
                    onChangeDirections = { customDirections = it },
                    hasExistingDraft = draftScenes.isNotEmpty(),
                    onGenerate = {
                        onGenerateScriptboard(
                            AiStudioRepository.EpisodeScriptboardRequest(
                                series = series,
                                episode = selectedEpisode,
                                selectedCharacterIds = selectedCastIds,
                                sceneCount = sceneCount,
                                totalDurationSec = totalDurationSec,
                                visualMode = visualMode,
                                mood = mood,
                                customDirections = customDirections,
                                includeContinuity = includeContinuity
                            )
                        )
                    }
                )
            } else {
                ScriptboardScenesTabContent(
                    series = series,
                    episode = selectedEpisode,
                    visualMode = visualMode,
                    aspectRatio = aspectRatio,
                    draftSummary = draftSummary,
                    draftScenes = draftScenes,
                    draftModelUsed = draftModelUsed,
                    onGoToPlanner = { selectedTab = 0 },
                    onUpdateSummary = onUpdateDraftSummary,
                    onUpdateScene = onUpdateDraftScene,
                    onMoveScene = onMoveDraftScene,
                    onDeleteScene = onDeleteDraftScene,
                    onRegenerateScene = { sc -> onRegenerateDraftScene(series, sc, mood) },
                    onRegenerateAll = {
                        onGenerateScriptboard(
                            AiStudioRepository.EpisodeScriptboardRequest(
                                series = series,
                                episode = selectedEpisode,
                                selectedCharacterIds = selectedCastIds,
                                sceneCount = sceneCount,
                                totalDurationSec = totalDurationSec,
                                visualMode = visualMode,
                                mood = mood,
                                customDirections = customDirections,
                                includeContinuity = includeContinuity
                            )
                        )
                    }
                )
            }
        }

        // Sticky Bottom Save Bar when a generated scriptboard draft is ready
        if (draftScenes.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSaveAndOpen(series, selectedEpisode, visualMode, aspectRatio, false)
                            },
                            border = BorderStroke(1.dp, StudioCyan),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("save_scriptboard_to_storyboard_btn")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("স্টোরিবোর্ডে সেভ", color = StudioCyan, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                onSaveAndOpen(series, selectedEpisode, visualMode, aspectRatio, true)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioViolet,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("save_scriptboard_to_editor_btn")
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সরাসরি এডিটরে", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlannerTabContent(
    series: DramaSeries,
    episodes: List<EpisodePlan>,
    selectedEpisode: EpisodePlan,
    onSelectEpisode: (Int) -> Unit,
    priorContinuity: List<EpisodePlan>,
    includeContinuity: Boolean,
    onToggleContinuity: (Boolean) -> Unit,
    selectedCastIds: Set<String>,
    onToggleCharacter: (String) -> Unit,
    visualMode: VisualMode,
    onSelectVisualMode: (VisualMode) -> Unit,
    aspectRatio: AspectRatioOption,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    mood: String,
    onSelectMood: (String) -> Unit,
    sceneCount: Int,
    onChangeSceneCount: (Int) -> Unit,
    totalDurationSec: Int,
    onSelectDuration: (Int) -> Unit,
    customDirections: String,
    onChangeDirections: (String) -> Unit,
    hasExistingDraft: Boolean,
    onGenerate: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Episode selector strip
        Text("পর্ব বেছে নিন", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            episodes.forEach { ep ->
                val doneSuffix = if (ep.linkedProjectId != null) " ✓" else ""
                StudioChipOption(
                    label = "পর্ব ${ep.episodeNumber}$doneSuffix",
                    selected = ep.episodeNumber == selectedEpisode.episodeNumber,
                    accentColor = StudioViolet,
                    onClick = { onSelectEpisode(ep.episodeNumber) },
                    modifier = Modifier.testTag("select_ep_${ep.episodeNumber}")
                )
            }
        }

        // Selected Episode Outline Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioPillBadge(text = "পর্ব ${selectedEpisode.episodeNumber}", color = StudioViolet)
                    Text(
                        text = selectedEpisode.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedEpisode.linkedProjectId != null) {
                        StudioPillBadge(text = "আগের খসড়া আছে", color = StudioSuccess)
                    }
                }
                Text(
                    text = selectedEpisode.outline.ifBlank { series.premise },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (priorContinuity.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "আগের ${priorContinuity.size}টি পর্বের ধারাবাহিকতা যুক্ত করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioCyan,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = includeContinuity,
                            onCheckedChange = onToggleContinuity,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF081018), checkedTrackColor = StudioCyan)
                        )
                    }
                    if (includeContinuity) {
                        priorContinuity.lastOrNull()?.let { last ->
                            Text(
                                text = "সর্বশেষ (পর্ব ${last.episodeNumber}): ${last.continuitySummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Cast Selection with live mini 2D Canvas avatars
        if (series.characters.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("এই পর্বের চরিত্র (চেহারা ও পোশাক ফিক্সড)", style = MaterialTheme.typography.titleMedium)
                StudioPillBadge(text = "${selectedCastIds.size}/${series.characters.size}", color = StudioCyan)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                series.characters.forEach { ch ->
                    CastAvatarChip(
                        entry = ch,
                        selected = ch.id in selectedCastIds,
                        onToggle = { onToggleCharacter(ch.id) }
                    )
                }
            }
        }

        // Visual Mode & Aspect Ratio
        Text("দৃশ্য মোড ও অনুপাত", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VisualMode.entries.forEach { vm ->
                StudioChipOption(
                    label = "${vm.labelBn} অ্যানিমেশন",
                    selected = visualMode == vm,
                    accentColor = StudioCyan,
                    onClick = { onSelectVisualMode(vm) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AspectRatioOption.entries.forEach { ar ->
                StudioChipOption(
                    label = ar.labelBn,
                    selected = aspectRatio == ar,
                    accentColor = StudioAmber,
                    onClick = { onSelectAspectRatio(ar) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Mood / Tone
        Text("পর্বের মেজাজ / টোন", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScriptboardMoods.forEach { m ->
                StudioChipOption(
                    label = m,
                    selected = mood == m,
                    accentColor = StudioViolet,
                    onClick = { onSelectMood(m) },
                    modifier = Modifier.testTag("mood_chip_$m")
                )
            }
        }

        // Scene count slider & target duration
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("দৃশ্য সংখ্যা (Scene Count)", style = MaterialTheme.typography.titleSmall)
                    StudioPillBadge(text = "$sceneCount টি দৃশ্য", color = StudioCyan)
                }
                Slider(
                    value = sceneCount.toFloat(),
                    onValueChange = { onChangeSceneCount(it.toInt().coerceIn(ModelConfig.MIN_SCENES, ModelConfig.MAX_SCENES)) },
                    valueRange = 3f..8f,
                    steps = 4,
                    colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan),
                    modifier = Modifier.testTag("scriptboard_scene_count_slider")
                )
                Text("মোট লক্ষ্য দৈর্ঘ্য", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 45, 60).forEach { sec ->
                        StudioChipOption(
                            label = "$sec সেকেন্ড",
                            selected = totalDurationSec == sec,
                            accentColor = StudioAmber,
                            onClick = { onSelectDuration(sec) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Custom Scene Directions / Beats
        Text("অতিরিক্ত নির্দেশনা বা সংলাপের ধারণা (ঐচ্ছিক)", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = customDirections,
            onValueChange = onChangeDirections,
            placeholder = { Text("যেমন: প্রথম দৃশ্যে বৃষ্টি পড়বে, শেষে আরিফ একটি গোপন চিঠি পাবে...") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = StudioViolet,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scriptboard_directions_input")
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScriptboardDirectionHints.forEach { hint ->
                Surface(
                    onClick = {
                        onChangeDirections(
                            if (customDirections.isBlank()) hint else "$customDirections, $hint"
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("+ $hint", style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                    }
                }
            }
        }

        StudioPrimaryButton(
            text = if (hasExistingDraft) "নতুন করে AI স্ক্রিপ্টবোর্ড বানান" else "Gemini AI দিয়ে স্ক্রিপ্টবোর্ড বানান",
            icon = Icons.Rounded.AutoAwesome,
            onClick = onGenerate,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("generate_scriptboard_btn")
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptboardScenesTabContent(
    series: DramaSeries,
    episode: EpisodePlan,
    visualMode: VisualMode,
    aspectRatio: AspectRatioOption,
    draftSummary: String,
    draftScenes: List<SceneSpec>,
    draftModelUsed: String,
    onGoToPlanner: () -> Unit,
    onUpdateSummary: (String) -> Unit,
    onUpdateScene: (String, (SceneSpec) -> SceneSpec) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onDeleteScene: (String) -> Unit,
    onRegenerateScene: (SceneSpec) -> Unit,
    onRegenerateAll: () -> Unit
) {
    if (draftScenes.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 420.dp)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = StudioViolet,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("এখনও কোনো দৃশ্যবোর্ড তৈরি হয়নি", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "প্ল্যানার ট্যাব থেকে পর্ব, চরিত্র ও নির্দেশনা বেছে Gemini AI দিয়ে দৃশ্যভিত্তিক স্ক্রিপ্টবোর্ড তৈরি করুন।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            StudioPrimaryButton(
                text = "প্ল্যানারে ফিরে যান",
                icon = Icons.Rounded.Tune,
                onClick = onGoToPlanner,
                modifier = Modifier.testTag("empty_goto_planner_btn")
            )
        }
        return
    }

    val totalSec = draftScenes.sumOf { it.durationSec }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Summary & Continuity Header Card
        item(key = "scriptboard_summary_header") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioPillBadge(text = "পর্ব ${episode.episodeNumber}", color = StudioViolet)
                        StudioPillBadge(text = "${draftScenes.size} দৃশ্য • ${"%.0f".format(totalSec)}s", color = StudioCyan)
                        if (draftModelUsed.isNotBlank()) {
                            StudioPillBadge(text = ModelConfig.displayNameForModel(draftModelUsed), color = StudioAmber)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = onRegenerateAll,
                            modifier = Modifier.testTag("regenerate_all_scriptboard_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "সব দৃশ্য পুনরায় তৈরি", tint = StudioAmber)
                        }
                    }
                    OutlinedTextField(
                        value = draftSummary,
                        onValueChange = onUpdateSummary,
                        label = { Text("ধারাবাহিক সারসংক্ষেপ (পরের পর্বের জন্য)") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scriptboard_summary_input")
                    )
                }
            }
        }

        // Scene-by-Scene Scriptboard Cards
        itemsIndexed(draftScenes, key = { _, s -> s.id }) { idx, scene ->
            ScriptboardSceneCard(
                scene = scene,
                index = idx,
                totalCount = draftScenes.size,
                visualMode = visualMode,
                aspectRatio = aspectRatio,
                onUpdate = { transform -> onUpdateScene(scene.id, transform) },
                onMoveUp = { onMoveScene(idx, -1) },
                onMoveDown = { onMoveScene(idx, 1) },
                onDelete = { onDeleteScene(scene.id) },
                onRegenerate = { onRegenerateScene(scene) }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptboardSceneCard(
    scene: SceneSpec,
    index: Int,
    totalCount: Int,
    visualMode: VisualMode,
    aspectRatio: AspectRatioOption,
    onUpdate: ((SceneSpec) -> SceneSpec) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onRegenerate: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, scene.emotion.color.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scriptboard_scene_card_${index + 1}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Card Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                StudioPillBadge(text = "দৃশ্য ${scene.order}", color = StudioCyan)
                Spacer(modifier = Modifier.width(6.dp))
                StudioPillBadge(text = scene.emotion.labelBn, color = scene.emotion.color)
                Spacer(modifier = Modifier.width(6.dp))
                StudioPillBadge(text = "${"%.0f".format(scene.durationSec)}s", color = StudioAmber)
                Spacer(modifier = Modifier.weight(1f))
                if (index > 0) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(20.dp))
                    }
                }
                if (index < totalCount - 1) {
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(20.dp))
                    }
                }
                if (totalCount > 1) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "দৃশ্য মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Live 2D or 3D Canvas Preview
            val previewRatio = if (aspectRatio == AspectRatioOption.PORTRAIT) 16f / 9f else aspectRatio.ratio
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(previewRatio)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { c ->
                        val nc: AndroidCanvas = c.nativeCanvas
                        if (visualMode == VisualMode.MODE_3D) {
                            SceneRenderer3D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = scene,
                                progress = 0.35f,
                                timeSec = index * 1.1f,
                                showSubtitle = false
                            )
                        } else {
                            SceneRenderer2D.drawScene(
                                canvas = nc,
                                width = size.width,
                                height = size.height,
                                scene = scene,
                                progress = 0.35f,
                                timeSec = index * 1.1f,
                                showSubtitle = false
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    StudioPillBadge(
                        text = "${scene.backgroundTheme.labelBn} • ${scene.cameraMove.labelBn}",
                        color = Color.White
                    )
                }
            }

            // Cast pills
            if (scene.characters.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scene.characters.forEach { ch ->
                        val cColor = StudioJsonCodec.parseColorSafe(ch.colorHex, StudioCyan)
                        StudioPillBadge(
                            text = "${ch.name} (${ch.action.labelBn})",
                            color = cColor
                        )
                    }
                }
            }

            // Editable Title, Narration, Speaker & Dialogue
            OutlinedTextField(
                value = scene.title,
                onValueChange = { txt -> onUpdate { it.copy(title = txt) } },
                label = { Text("দৃশ্যের শিরোনাম") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = scene.narration,
                onValueChange = { txt -> onUpdate { it.copy(narration = txt) } },
                label = { Text("বর্ণনা / সাবটাইটেল") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = scene.speakerName,
                    onValueChange = { txt -> onUpdate { it.copy(speakerName = txt) } },
                    label = { Text("বক্তা") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.38f)
                )
                OutlinedTextField(
                    value = scene.dialogue,
                    onValueChange = { txt -> onUpdate { it.copy(dialogue = txt) } },
                    label = { Text("সংলাপ") },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.62f)
                )
            }

            // Camera Move & Emotion Quick Selectors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CameraMove.entries.forEach { cm ->
                    StudioChipOption(
                        label = cm.labelBn,
                        selected = scene.cameraMove == cm,
                        accentColor = StudioCyan,
                        onClick = { onUpdate { it.copy(cameraMove = cm) } }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EmotionType.entries.forEach { em ->
                    StudioChipOption(
                        label = em.labelBn,
                        selected = scene.emotion == em,
                        accentColor = em.color,
                        onClick = { onUpdate { it.copy(emotion = em) } }
                    )
                }
            }

            // Regenerate Single Scene button
            OutlinedButton(
                onClick = onRegenerate,
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("scriptboard_regen_scene_${index + 1}")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI দিয়ে এই দৃশ্যটি নতুনভাবে লিখুন", color = StudioAmber)
            }
        }
    }
}

@Composable
private fun CastAvatarChip(
    entry: CharacterBibleEntry,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val pColor = StudioJsonCodec.parseColorSafe(entry.primaryColorHex, StudioCyan)
    val previewChar = remember(entry) { entry.toSceneCharacter() }
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) pColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) pColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(104.dp)
            .heightIn(min = 104.dp)
            .testTag("cast_chip_${entry.id}")
    ) {
        Box(modifier = Modifier.padding(8.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0E121E)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIntoCanvas { c ->
                            SceneRenderer2D.drawCharacterPreview(
                                canvas = c.nativeCanvas,
                                width = size.width,
                                height = size.height,
                                character = previewChar,
                                timeSec = 0.6f,
                                showNamePill = false,
                                showSpotlight = false
                            )
                        }
                    }
                }
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.role.ifBlank { entry.clothingStyle.labelBn },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(pColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "নির্বাচিত",
                        tint = Color(0xFF081018),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratorTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
