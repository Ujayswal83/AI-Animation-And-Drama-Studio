package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.model.AccessoryStyle
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterShape
import com.example.data.model.DramaSeries
import com.example.data.model.EpisodePlan
import com.example.data.model.StudioJsonCodec
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet

@Composable
fun SeriesListScreen(
    seriesList: List<DramaSeries>,
    onBack: () -> Unit,
    onCreateNewSeries: () -> Unit,
    onOpenSeries: (DramaSeries) -> Unit,
    onDeleteSeries: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            StudioTopBar(
                title = tr("AI ড্রামা সিরিজ", "AI Drama Series"),
                subtitle = tr("চরিত্রের খাতা ও ধারাবাহিক পর্ব পরিচালনা", "Character bibles & episode arcs"),
                onBack = onBack
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                if (seriesList.isEmpty()) {
                    Column(
                        modifier = Modifier.padding(32.dp).widthIn(max = 420.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            tint = StudioViolet,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(tr("কোনো ড্রামা সিরিজ নেই", "No drama series yet"), style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            tr(
                                "৩ থেকে ১০ পর্বের ধারাবাহিক বাংলা ড্রামা ও চরিত্রের খাতা তৈরি করুন।",
                                "Plan 3 to 10 episode drama arcs with persistent character bibles."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        StudioPrimaryButton(
                            text = tr("নতুন সিরিজ পরিকল্পনা করুন", "Plan New Series"),
                            icon = Icons.Rounded.Add,
                            onClick = onCreateNewSeries,
                            modifier = Modifier.testTag("empty_create_series_btn")
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(seriesList, key = { it.id }) { series ->
                            Surface(
                                onClick = { onOpenSeries(series) },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().testTag("series_card_${series.id}")
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(series.title, style = MaterialTheme.typography.titleMedium)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                series.premise,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSeries(series.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = tr("মুছুন", "Delete"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StudioPillBadge(text = series.genre, color = StudioViolet)
                                        StudioPillBadge(text = tr("${series.episodes.size} পর্ব", "${series.episodes.size} Eps"), color = StudioCyan)
                                        StudioPillBadge(text = tr("${series.characters.size} চরিত্র", "${series.characters.size} Cast"), color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (seriesList.isNotEmpty()) {
            FloatingActionButton(
                onClick = onCreateNewSeries,
                containerColor = StudioViolet,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("fab_new_series")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = tr("নতুন সিরিজ", "New series"))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeriesDetailScreen(
    series: DramaSeries,
    onBack: () -> Unit,
    onOpenStoryboardGenerator: (DramaSeries, EpisodePlan?) -> Unit,
    onOpenLinkedProject: (String) -> Unit,
    onAddCharacter: () -> Unit,
    onEditCharacter: (CharacterBibleEntry) -> Unit,
    onUpdateSeriesInfo: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onAddEpisode: (String, String, String) -> Unit = { _, _, _ -> },
    isBatchBuilding: Boolean = false,
    batchProgressText: String = "",
    onBatchGenerateEpisodes: (DramaSeries) -> Unit = {},
    onBuildSeriesTrailer: (DramaSeries) -> Unit = {},
    onSaveCastToLibrary: (List<CharacterBibleEntry>) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) } // 0 = পর্বের তালিকা, 1 = চরিত্রের খাতা
    var showEditSeriesDialog by remember { mutableStateOf(false) }
    var editTitle by remember(series.id, series.title) { mutableStateOf(series.title) }
    var editGenre by remember(series.id, series.genre) { mutableStateOf(series.genre) }
    var editPremise by remember(series.id, series.premise) { mutableStateOf(series.premise) }
    var showAddEpisodeDialog by remember { mutableStateOf(false) }
    var newEpTitle by remember { mutableStateOf("") }
    var newEpOutline by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioTopBar(
            title = series.title,
            subtitle = "${series.genre} • ${series.visualStyle}",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        editTitle = series.title
                        editGenre = series.genre
                        editPremise = series.premise
                        showEditSeriesDialog = true
                    },
                    modifier = Modifier.testTag("edit_series_info_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "সিরিজ তথ্য সম্পাদনা",
                        tint = StudioCyan
                    )
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioChipOption(
                label = "পর্বের তালিকা (${series.episodes.size})",
                selected = tab == 0,
                accentColor = StudioViolet,
                onClick = { tab = 0 },
                modifier = Modifier.weight(1f).testTag("series_tab_episodes")
            )
            StudioChipOption(
                label = "চরিত্রের খাতা (${series.characters.size})",
                selected = tab == 1,
                accentColor = StudioCyan,
                onClick = { tab = 1 },
                modifier = Modifier.weight(1f).testTag("series_tab_characters")
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tab == 0) {
                    item(key = "open_scriptboard_studio_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioPrimaryButton(
                                text = "AI স্ক্রিপ্টবোর্ড স্টুডিও খুলুন",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = { onOpenStoryboardGenerator(series, series.episodes.firstOrNull()) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_scriptboard_studio_btn")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onBatchGenerateEpisodes(series) },
                                    enabled = !isBatchBuilding,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StudioCyan,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("batch_build_episodes_btn")
                                ) {
                                    if (isBatchBuilding) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.Black, modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isBatchBuilding) "তৈরি হচ্ছে..." else "সব পর্ব ব্যাচ তৈরি",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onBuildSeriesTrailer(series) },
                                    enabled = !isBatchBuilding,
                                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("build_series_trailer_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "টিজার/ট্রেলার",
                                        color = StudioAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isBatchBuilding && batchProgressText.isNotBlank()) {
                                Text(
                                    text = batchProgressText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioCyan
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    newEpTitle = ""
                                    newEpOutline = ""
                                    showAddEpisodeDialog = true
                                },
                                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("add_new_episode_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = StudioViolet)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("নতুন পর্ব যোগ করুন (পর্ব ${series.episodes.size + 1})", color = StudioViolet)
                            }
                        }
                    }
                    items(series.episodes, key = { it.episodeNumber }) { ep ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StudioPillBadge(text = "পর্ব ${ep.episodeNumber}", color = StudioViolet)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(ep.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    if (ep.linkedProjectId != null) {
                                        StudioPillBadge(text = "তৈরি ✓", color = StudioSuccess)
                                    }
                                }
                                Text(ep.outline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (ep.continuitySummary.isNotBlank()) {
                                    Text(
                                        text = "ধারাবাহিক সারসংক্ষেপ: ${ep.continuitySummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioCyan
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onOpenStoryboardGenerator(series, ep) },
                                        colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ep_scriptboard_btn_${ep.episodeNumber}")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (ep.linkedProjectId != null) "পুনরায় স্ক্রিপ্টবোর্ড" else "স্ক্রিপ্টবোর্ড তৈরি")
                                    }
                                    if (ep.linkedProjectId != null) {
                                        OutlinedButton(onClick = { onOpenLinkedProject(ep.linkedProjectId) }) {
                                            Text("খুলুন")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item(key = "add_character_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioPrimaryButton(
                                text = "নতুন চরিত্র ডিজাইন করুন",
                                icon = Icons.Rounded.Add,
                                onClick = onAddCharacter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_character_button")
                            )
                            if (series.characters.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { onSaveCastToLibrary(series.characters) },
                                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_series_cast_library_btn")
                                ) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("সব চরিত্র স্থায়ী লাইব্রেরিতে সেভ করুন", color = StudioSuccess)
                                }
                            }
                        }
                    }
                    items(series.characters, key = { it.id }) { ch ->
                        val pColor = StudioJsonCodec.parseColorSafe(ch.primaryColorHex, StudioCyan)
                        val previewChar = remember(ch) { ch.toSceneCharacter() }
                        Surface(
                            onClick = { onEditCharacter(ch) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, pColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("character_card_${ch.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0E121E))
                                        .border(1.dp, pColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawIntoCanvas { canvas ->
                                            SceneRenderer2D.drawCharacterPreview(
                                                canvas = canvas.nativeCanvas,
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
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            ch.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (ch.role.isNotBlank()) {
                                            StudioPillBadge(text = ch.role, color = pColor)
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (ch.shape == CharacterShape.HUMAN) {
                                            StudioPillBadge(text = ch.clothingStyle.labelBn, color = StudioViolet)
                                            StudioPillBadge(text = ch.hairStyle.labelBn, color = StudioAmber)
                                        } else {
                                            StudioPillBadge(text = ch.shape.labelBn, color = StudioCyan)
                                        }
                                        StudioPillBadge(text = ch.defaultExpression.labelBn, color = ch.defaultExpression.color)
                                        if (ch.accessory != AccessoryStyle.NONE) {
                                            StudioPillBadge(text = ch.accessory.labelBn, color = StudioCyan)
                                        }
                                    }
                                    Text(
                                        "কণ্ঠ: ${ch.voiceStyle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ch.personality.isNotBlank()) {
                                        Text(
                                            "স্বভাব: ${ch.personality}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onEditCharacter(ch) },
                                    modifier = Modifier.testTag("edit_character_${ch.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "${ch.name} এডিট করুন",
                                        tint = StudioCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditSeriesDialog) {
        AlertDialog(
            onDismissRequest = { showEditSeriesDialog = false },
            title = { Text("সিরিজ তথ্য সম্পাদনা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it.take(60) },
                        label = { Text("সিরিজের নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_series_title_input")
                    )
                    OutlinedTextField(
                        value = editGenre,
                        onValueChange = { editGenre = it.take(36) },
                        label = { Text("ধরন (Genre)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_series_genre_input")
                    )
                    OutlinedTextField(
                        value = editPremise,
                        onValueChange = { editPremise = it.take(300) },
                        label = { Text("মূল গল্প / সারাংশ") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("edit_series_premise_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (editTitle.trim().isNotEmpty()) {
                            onUpdateSeriesInfo(
                                series.id,
                                editTitle.trim(),
                                editGenre.trim().ifBlank { series.genre },
                                editPremise.trim().ifBlank { series.premise }
                            )
                            showEditSeriesDialog = false
                        }
                    },
                    enabled = editTitle.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_edit_series_btn")
                ) {
                    Text("সংরক্ষণ করুন", color = StudioCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditSeriesDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showAddEpisodeDialog) {
        AlertDialog(
            onDismissRequest = { showAddEpisodeDialog = false },
            title = { Text("নতুন পর্ব যোগ করুন (পর্ব ${(series.episodes.maxOfOrNull { it.episodeNumber } ?: 0) + 1})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newEpTitle,
                        onValueChange = { newEpTitle = it.take(60) },
                        label = { Text("পর্বের শিরোনাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_episode_title_input")
                    )
                    OutlinedTextField(
                        value = newEpOutline,
                        onValueChange = { newEpOutline = it.take(300) },
                        label = { Text("পর্বের ঘটনা / আউটলাইন") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("new_episode_outline_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newEpTitle.trim().isNotEmpty()) {
                            onAddEpisode(
                                series.id,
                                newEpTitle.trim(),
                                newEpOutline.trim().ifBlank { "এই পর্বে গল্প নতুন মোড়ে যাবে।" }
                            )
                            showAddEpisodeDialog = false
                        }
                    },
                    enabled = newEpTitle.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_add_episode_btn")
                ) {
                    Text("যোগ করুন", color = StudioViolet)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEpisodeDialog = false }) { Text("বাতিল") }
            }
        )
    }
}
