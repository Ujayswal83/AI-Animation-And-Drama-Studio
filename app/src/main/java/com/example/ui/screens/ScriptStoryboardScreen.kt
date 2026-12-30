package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ViewAgenda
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ModelConfig
import com.example.data.ai.AiStudioRepository
import com.example.data.model.AspectRatioOption
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.DramaSeries
import com.example.data.model.SceneSpec
import com.example.data.model.StoryboardPacing
import com.example.data.model.StudioJsonCodec
import com.example.data.model.VisualMode
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.launch

@Composable
fun ScriptStoryboardScreen(
    initialScript: String,
    availableSeries: List<DramaSeries>,
    draftTitle: String,
    draftSummary: String,
    draftScenes: List<SceneSpec>,
    draftVisualMode: VisualMode,
    draftAspectRatio: AspectRatioOption,
    draftModelUsed: String,
    draftScriptText: String,
    onBack: () -> Unit,
    onGenerateBreakdown: (AiStudioRepository.ScriptBreakdownRequest) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateSummary: (String) -> Unit,
    onUpdateScene: (String, (SceneSpec) -> SceneSpec) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onDeleteScene: (String) -> Unit,
    onAddBlankPanel: () -> Unit,
    onRegeneratePanel: (SceneSpec, List<CharacterBibleEntry>) -> Unit,
    onSaveAndOpen: (VisualMode, AspectRatioOption, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val allCharacters = remember(availableSeries) {
        availableSeries.flatMap { it.characters }.distinctBy { it.id }
    }

    var selectedTab by remember { mutableIntStateOf(if (draftScenes.isNotEmpty()) 1 else 0) }
    var scriptText by remember(initialScript, draftScriptText) {
        mutableStateOf(
            when {
                draftScriptText.isNotBlank() -> draftScriptText
                initialScript.isNotBlank() -> initialScript
                else -> ""
            }
        )
    }
    var titleHint by remember(draftTitle) { mutableStateOf(draftTitle) }
    var selectedCastIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pacing by remember { mutableStateOf(StoryboardPacing.BALANCED) }
    var panelCount by remember { mutableIntStateOf(6) }
    var visualMode by remember { mutableStateOf(draftVisualMode) }
    var aspectRatio by remember { mutableStateOf(draftAspectRatio) }
    var autoCameraVariety by remember { mutableStateOf(true) }
    var showViewfinderGuides by remember { mutableStateOf(true) }
    var isGridView by remember { mutableStateOf(false) }

    val selectedCharacters = remember(allCharacters, selectedCastIds) {
        allCharacters.filter { it.id in selectedCastIds }
    }

    LaunchedEffect(draftScenes.size) {
        if (draftScenes.isNotEmpty()) selectedTab = 1
    }

    val buildRequest = {
        AiStudioRepository.ScriptBreakdownRequest(
            scriptText = scriptText,
            projectTitleHint = titleHint,
            pacing = pacing,
            visualMode = visualMode,
            aspectRatio = aspectRatio,
            panelCountHint = panelCount,
            autoCameraVariety = autoCameraVariety,
            preferredCharacters = selectedCharacters
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        StudioTopBar(
            title = "AI স্ক্রিপ্ট স্টোরিবোর্ড",
            subtitle = if (draftScenes.isNotEmpty()) {
                "${draftScenes.size}টি প্যানেল • ${visualMode.labelBn} • ক্যামেরা অ্যাঙ্গেলসহ"
            } else {
                "বাংলা নাটকের স্ক্রিপ্ট → দৃশ্য প্যানেল"
            },
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { showViewfinderGuides = !showViewfinderGuides },
                    modifier = Modifier.testTag("script_sb_toggle_guides")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridOn,
                        contentDescription = "ভিউফাইন্ডার গ্রিড",
                        tint = if (showViewfinderGuides) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        visualMode = if (visualMode == VisualMode.MODE_2D) VisualMode.MODE_3D else VisualMode.MODE_2D
                    },
                    modifier = Modifier.testTag("script_sb_toggle_2d_3d")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = "2D / 3D মোড পরিবর্তন",
                        tint = if (visualMode == VisualMode.MODE_3D) StudioAmber else StudioCyan
                    )
                }
            }
        )

        // Two-tab bar: Script Input vs Panel Storyboard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScriptSbTabButton(
                label = "স্ক্রিপ্ট লিখুন",
                icon = Icons.Rounded.Description,
                selected = selectedTab == 0,
                accent = StudioAmber,
                onClick = { selectedTab = 0 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("script_sb_tab_input")
            )
            ScriptSbTabButton(
                label = if (draftScenes.isNotEmpty()) "প্যানেল (${draftScenes.size})" else "প্যানেল বোর্ড",
                icon = Icons.Rounded.ViewList,
                selected = selectedTab == 1,
                accent = StudioCyan,
                onClick = { selectedTab = 1 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("script_sb_tab_panels")
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (selectedTab == 0) {
                ScriptInputTab(
                    scriptText = scriptText,
                    onScriptChange = { scriptText = it },
                    titleHint = titleHint,
                    onTitleHintChange = {
                        titleHint = it
                        onUpdateTitle(it)
                    },
                    allCharacters = allCharacters,
                    selectedCastIds = selectedCastIds,
                    onToggleCharacter = { cid ->
                        selectedCastIds = if (cid in selectedCastIds) selectedCastIds - cid else selectedCastIds + cid
                    },
                    pacing = pacing,
                    onSelectPacing = { pacing = it },
                    panelCount = panelCount,
                    onChangePanelCount = { panelCount = it },
                    visualMode = visualMode,
                    onSelectVisualMode = { visualMode = it },
                    aspectRatio = aspectRatio,
                    onSelectAspectRatio = { aspectRatio = it },
                    autoCameraVariety = autoCameraVariety,
                    onToggleAutoCamera = { autoCameraVariety = it },
                    hasDraft = draftScenes.isNotEmpty(),
                    onGenerate = { onGenerateBreakdown(buildRequest()) }
                )
            } else {
                ScriptPanelsTab(
                    draftTitle = draftTitle.ifBlank { titleHint },
                    draftSummary = draftSummary,
                    draftScenes = draftScenes,
                    draftModelUsed = draftModelUsed,
                    visualMode = visualMode,
                    aspectRatio = aspectRatio,
                    showGuides = showViewfinderGuides,
                    isGridView = isGridView,
                    onToggleGridView = { isGridView = it },
                    onGoToInput = { selectedTab = 0 },
                    onUpdateTitle = onUpdateTitle,
                    onUpdateSummary = onUpdateSummary,
                    onUpdateScene = onUpdateScene,
                    onMoveScene = onMoveScene,
                    onDeleteScene = onDeleteScene,
                    onAddBlankPanel = onAddBlankPanel,
                    onRegeneratePanel = { sc -> onRegeneratePanel(sc, selectedCharacters) },
                    onRegenerateAll = { onGenerateBreakdown(buildRequest()) }
                )
            }
        }

        // Sticky Bottom Save Bar when panels exist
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
                            onClick = { onSaveAndOpen(visualMode, aspectRatio, false) },
                            border = BorderStroke(1.dp, StudioCyan),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("script_sb_save_storyboard")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("স্টোরিবোর্ডে সেভ", color = StudioCyan, maxLines = 1)
                        }
                        Button(
                            onClick = { onSaveAndOpen(visualMode, aspectRatio, true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioAmber,
                                contentColor = Color(0xFF0B0D14)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("script_sb_save_editor")
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সরাসরি এডিটরে", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptInputTab(
    scriptText: String,
    onScriptChange: (String) -> Unit,
    titleHint: String,
    onTitleHintChange: (String) -> Unit,
    allCharacters: List<CharacterBibleEntry>,
    selectedCastIds: Set<String>,
    onToggleCharacter: (String) -> Unit,
    pacing: StoryboardPacing,
    onSelectPacing: (StoryboardPacing) -> Unit,
    panelCount: Int,
    onChangePanelCount: (Int) -> Unit,
    visualMode: VisualMode,
    onSelectVisualMode: (VisualMode) -> Unit,
    aspectRatio: AspectRatioOption,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    autoCameraVariety: Boolean,
    onToggleAutoCamera: (Boolean) -> Unit,
    hasDraft: Boolean,
    onGenerate: () -> Unit
) {
    val lineCount = scriptText.lines().count { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sample Bengali drama script starters
        Text("নমুনা বাংলা নাটকের স্ক্রিপ্ট", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SampleBengaliDramaScripts.forEach { sample ->
                Surface(
                    onClick = {
                        onScriptChange(sample.script)
                        onTitleHintChange(sample.titleHint)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = StudioAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sample_script_${sample.id}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(sample.label, style = MaterialTheme.typography.labelLarge, color = StudioAmber)
                    }
                }
            }
        }

        // Script Text Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("বাংলা নাটকের স্ক্রিপ্ট", style = MaterialTheme.typography.titleMedium)
            StudioPillBadge(
                text = if (lineCount > 0) "$lineCount লাইন • ${scriptText.length} অক্ষর" else "পেস্ট বা লিখুন",
                color = if (scriptText.trim().length >= 15) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedTextField(
            value = scriptText,
            onValueChange = onScriptChange,
            placeholder = {
                Text(
                    "এখানে আপনার বাংলা নাটকের সংলাপ ও দৃশ্যের বর্ণনা লিখুন বা পেস্ট করুন...\n\nযেমন:\nআরিফ: \"রিনা, তুমি আজ এত দেরি করলে কেন?\"\nরিনা (চোখ মুছে): \"বৃষ্টিতে আটকে পড়েছিলাম...\""
                )
            },
            minLines = 7,
            maxLines = 14,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = StudioAmber,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("script_sb_text_input")
        )

        OutlinedTextField(
            value = titleHint,
            onValueChange = onTitleHintChange,
            label = { Text("প্রজেক্টের শিরোনাম (ঐচ্ছিক)") },
            placeholder = { Text("ফাঁকা রাখলে AI নিজেই শিরোনাম বানাবে") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("script_sb_title_input")
        )

        // Optional Character Cast picker (reuses existing Character Bible & Rigged Characters)
        if (allCharacters.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("আপনার তৈরি চরিত্র যুক্ত করুন (ঐচ্ছিক)", style = MaterialTheme.typography.titleMedium)
                if (selectedCastIds.isNotEmpty()) {
                    StudioPillBadge(text = "${selectedCastIds.size}টি বাছাই", color = StudioViolet)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allCharacters.take(10).forEach { ch ->
                    val accent = StudioJsonCodec.parseColorSafe(ch.primaryColorHex, StudioCyan)
                    StudioChipOption(
                        label = ch.name,
                        selected = ch.id in selectedCastIds,
                        accentColor = accent,
                        onClick = { onToggleCharacter(ch.id) }
                    )
                }
            }
        }

        // Camera & Pacing Controls Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("প্যানেল সংখ্যা", style = MaterialTheme.typography.titleSmall)
                    StudioPillBadge(text = "$panelCount টি প্যানেল", color = StudioAmber)
                }
                Slider(
                    value = panelCount.toFloat(),
                    onValueChange = { onChangePanelCount(it.toInt().coerceIn(ModelConfig.MIN_SCENES, ModelConfig.MAX_SCENES)) },
                    valueRange = 3f..8f,
                    steps = 4,
                    colors = SliderDefaults.colors(thumbColor = StudioAmber, activeTrackColor = StudioAmber),
                    modifier = Modifier.testTag("script_sb_panel_count_slider")
                )

                Text("দৃশ্যের গতি / পেসিং", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoryboardPacing.entries.forEach { p ->
                        StudioChipOption(
                            label = p.labelBn,
                            selected = pacing == p,
                            accentColor = StudioCyan,
                            onClick = { onSelectPacing(p) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("ভিজ্যুয়াল মোড ও ফ্রেম অনুপাত", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VisualMode.entries.forEach { vm ->
                        StudioChipOption(
                            label = "${vm.labelBn} প্রিভিউ",
                            selected = visualMode == vm,
                            accentColor = StudioViolet,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("অটো ক্যামেরা ভ্যারাইটি", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "পরপর প্যানেলে ভিন্ন শট (WS, MS, CU, OTS, LA, DA)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoCameraVariety,
                        onCheckedChange = onToggleAutoCamera,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0B0D14), checkedTrackColor = StudioAmber),
                        modifier = Modifier.testTag("script_sb_camera_variety_switch")
                    )
                }
            }
        }

        StudioPrimaryButton(
            text = if (hasDraft) "পুনরায় AI স্টোরিবোর্ড বানান" else "স্ক্রিপ্ট ভেঙে স্টোরিবোর্ড বানান",
            icon = Icons.Rounded.AutoAwesome,
            onClick = onGenerate,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("script_sb_generate_btn")
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ScriptPanelsTab(
    draftTitle: String,
    draftSummary: String,
    draftScenes: List<SceneSpec>,
    draftModelUsed: String,
    visualMode: VisualMode,
    aspectRatio: AspectRatioOption,
    showGuides: Boolean,
    isGridView: Boolean,
    onToggleGridView: (Boolean) -> Unit,
    onGoToInput: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateSummary: (String) -> Unit,
    onUpdateScene: (String, (SceneSpec) -> SceneSpec) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onDeleteScene: (String) -> Unit,
    onAddBlankPanel: () -> Unit,
    onRegeneratePanel: (SceneSpec) -> Unit,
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
                tint = StudioAmber,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("এখনও কোনো প্যানেল তৈরি হয়নি", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "স্ক্রিপ্ট ট্যাবে বাংলা নাটকের স্ক্রিপ্ট লিখুন বা একটি নমুনা বেছে AI দিয়ে ক্যামেরা অ্যাঙ্গেলসহ ধারাবাহিক স্টোরিবোর্ড প্যানেল তৈরি করুন।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            StudioPrimaryButton(
                text = "স্ক্রিপ্ট লিখতে যান",
                icon = Icons.Rounded.Description,
                onClick = onGoToInput,
                modifier = Modifier.testTag("empty_goto_script_input")
            )
        }
        return
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var highlightedOrder by remember { mutableIntStateOf(1) }
    val totalSec = draftScenes.sumOf { it.durationSec }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Summary & View Mode Header
        item(key = "header_summary") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioPillBadge(text = "${draftScenes.size} প্যানেল • ${"%.0f".format(totalSec)}s", color = StudioAmber)
                        if (draftModelUsed.isNotBlank()) {
                            StudioPillBadge(text = ModelConfig.displayNameForModel(draftModelUsed), color = StudioCyan)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { onToggleGridView(!isGridView) },
                            modifier = Modifier.testTag("script_sb_toggle_grid_view")
                        ) {
                            Icon(
                                imageVector = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (isGridView) "কার্ড ভিউ" else "গ্রিড ভিউ",
                                tint = StudioCyan
                            )
                        }
                        IconButton(
                            onClick = onRegenerateAll,
                            modifier = Modifier.testTag("script_sb_regen_all")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "সব পুনরায় তৈরি", tint = StudioAmber)
                        }
                    }
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = onUpdateTitle,
                        label = { Text("স্টোরিবোর্ড শিরোনাম") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftSummary,
                        onValueChange = onUpdateSummary,
                        label = { Text("দৃশ্যধারার সারসংক্ষেপ") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Shot Sequence Filmstrip Navigator
        item(key = "shot_filmstrip") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "শট সিকোয়েন্স ফিল্মস্ট্রিপ (ট্যাপ করে জাম্প করুন)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(draftScenes, key = { _, s -> "thumb_${s.id}" }) { idx, sc ->
                        FilmstripPanelThumb(
                            scene = sc,
                            visualMode = visualMode,
                            selected = highlightedOrder == sc.order,
                            onClick = {
                                highlightedOrder = sc.order
                                onToggleGridView(false)
                                coroutineScope.launch {
                                    listState.animateScrollToItem(idx + 2)
                                }
                            }
                        )
                    }
                }
            }
        }

        if (isGridView) {
            // 2-Column Contact Sheet Grid View
            val rows = draftScenes.chunked(2)
            itemsIndexed(rows, key = { rIdx, _ -> "grid_row_$rIdx" }) { _, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { sc ->
                        val originalIdx = draftScenes.indexOfFirst { it.id == sc.id }.coerceAtLeast(0)
                        StoryboardGridPanelCard(
                            scene = sc,
                            visualMode = visualMode,
                            showGuides = showGuides,
                            onClick = {
                                highlightedOrder = sc.order
                                onToggleGridView(false)
                                coroutineScope.launch {
                                    listState.animateScrollToItem(originalIdx + 2)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            // Detailed Sequential Storyboard Panel Cards
            itemsIndexed(draftScenes, key = { _, s -> s.id }) { idx, scene ->
                ScriptStoryboardPanelCard(
                    scene = scene,
                    index = idx,
                    totalCount = draftScenes.size,
                    visualMode = visualMode,
                    aspectRatio = aspectRatio,
                    showGuides = showGuides,
                    highlighted = highlightedOrder == scene.order,
                    onUpdate = { transform -> onUpdateScene(scene.id, transform) },
                    onMoveUp = { onMoveScene(idx, -1) },
                    onMoveDown = { onMoveScene(idx, 1) },
                    onDelete = { onDeleteScene(scene.id) },
                    onRegenerate = { onRegeneratePanel(scene) }
                )
            }
        }

        item(key = "add_panel_btn") {
            OutlinedButton(
                onClick = onAddBlankPanel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("script_sb_add_panel_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("নতুন খালি প্যানেল যোগ করুন")
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ScriptSbTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
