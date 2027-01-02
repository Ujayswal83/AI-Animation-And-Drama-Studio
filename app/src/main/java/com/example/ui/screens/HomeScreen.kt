package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppCheckDiagnostics
import com.example.core.AppCheckTokenStatus
import com.example.core.CrashReportStore
import com.example.core.LocalAppLanguage
import com.example.core.localizedBadge
import com.example.core.localizedLabel
import com.example.core.localizedSubtitle
import com.example.core.localizedTitle
import com.example.core.tr
import com.example.data.local.ProjectOrgStore
import com.example.data.model.CreationMode
import com.example.data.model.StarterTemplate
import com.example.data.model.StarterTemplates
import com.example.data.model.StudioProject
import com.example.ui.components.FirebaseDiagnosticsSheet
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioQuickActionTile
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioViolet
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun HomeScreen(
    projects: List<StudioProject>,
    seriesCount: Int,
    userDisplayName: String = "",
    cloudSyncLabel: String = "ক্লাউড সিঙ্ক সক্রিয়",
    onCreateMode: (CreationMode) -> Unit,
    onOpenSeriesList: () -> Unit,
    onOpenVoiceTools: () -> Unit,
    onOpenRiggingStudio: () -> Unit = {},
    onOpenScriptStoryboard: () -> Unit = {},
    onOpenAiBackgrounds: () -> Unit = {},
    onManualSync: () -> Unit = {},
    onLaunchTemplate: (StarterTemplate) -> Unit = {},
    onSignOut: () -> Unit,
    onOpenProject: (StudioProject, Boolean) -> Unit,
    onRenameProject: (String, String) -> Unit = { _, _ -> },
    onDuplicateProject: (String) -> Unit = {},
    onImportProjectJson: (String) -> Unit = {},
    onToggleAppLanguage: () -> Unit = {},
    onDeleteProject: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf<CreationMode?>(null) }
    var orgState by remember { mutableStateOf(ProjectOrgStore.load(context)) }
    var selectedFolderFilter by remember { mutableStateOf<String?>(null) }
    var folderAssignTarget by remember { mutableStateOf<StudioProject?>(null) }
    var renameTarget by remember { mutableStateOf<StudioProject?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var showDiagnosticsSheet by remember { mutableStateOf(false) }
    val diagState by AppCheckDiagnostics.state.collectAsStateWithLifecycle()
    val crashRecord by CrashReportStore.lastCrash.collectAsStateWithLifecycle()
    val hasDiagAlert = diagState.status == AppCheckTokenStatus.ERROR || crashRecord.hasCrash
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()?.let { jsonText ->
                onImportProjectJson(jsonText)
            }
        }
    }

    val filteredProjects = remember(projects, searchQuery, filterMode, selectedFolderFilter, orgState) {
        projects.filter { p ->
            val matchMode = filterMode == null || p.mode == filterMode
            val matchFolder = selectedFolderFilter == null || orgState.foldersByProjectId[p.id] == selectedFolderFilter
            val matchText = searchQuery.isBlank() ||
                p.title.contains(searchQuery.trim(), ignoreCase = true) ||
                p.prompt.contains(searchQuery.trim(), ignoreCase = true) ||
                orgState.foldersByProjectId[p.id]?.contains(searchQuery.trim(), ignoreCase = true) == true
            matchMode && matchFolder && matchText
        }.sortedWith(
            compareByDescending<StudioProject> { orgState.pinnedIds.contains(it.id) }
                .thenByDescending { it.updatedAt }
        )
    }
    val heroPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_hero_1798382989625)
    } else null

    val emptyPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_storyboard_1798382991103)
    } else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Account, Cloud Sync & Language Toggle Strip
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = tr("ক্লাউড সিঙ্ক", "Cloud sync"),
                            tint = StudioCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName.ifBlank { tr("অ্যানিমেশন স্টুডিও", "Animation Studio") },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (userDisplayName.isNotBlank()) cloudSyncLabel else tr("বাংলা ও ইংরেজি সাপোর্ট", "Bilingual Bengali & English"),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan
                            )
                        }
                        Surface(
                            onClick = onToggleAppLanguage,
                            shape = RoundedCornerShape(999.dp),
                            color = StudioCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .testTag("home_language_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = tr("ভাষা পরিবর্তন করুন", "Switch language"),
                                    tint = StudioCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = lang.chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioCyan
                                )
                            }
                        }
                        IconButton(
                            onClick = { showDiagnosticsSheet = true },
                            modifier = Modifier.testTag("home_diagnostics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = tr("Firebase ও ক্র্যাশ ডায়াগনস্টিকস", "Firebase & crash diagnostics"),
                                tint = if (hasDiagAlert) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (userDisplayName.isNotBlank()) {
                            IconButton(
                                onClick = onManualSync,
                                modifier = Modifier.testTag("manual_sync_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = tr("সিঙ্ক করুন", "Sync now"),
                                    tint = StudioCyan
                                )
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = tr("সাইন আউট", "Sign out"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Studio Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_studio_hero_1798382989625,
                        contentDescription = tr("AI অ্যানিমেশন ও ড্রামা স্টুডিও ব্যানার", "AI Animation & Drama Studio Banner"),
                        placeholder = heroPreview,
                        error = heroPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEE0B0D14),
                                        Color(0xAA0B0D14),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp)
                            .fillMaxWidth(0.72f)
                    ) {
                        StudioPillBadge(
                            text = tr("ফ্রি টিয়ার • 2D / 3D", "Free Tier • 2D / 3D"),
                            color = StudioCyan
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = tr("AI অ্যানিমেশন ও ড্রামা স্টুডিও", "AI Animation & Drama Studio"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "প্রম্পট, অডিও বা ধারাবাহিক গল্প থেকে মুহূর্তেই তৈরি করুন বাংলা কার্টুন ও ড্রামা।",
                                "Create 2D & 3D animated stories from prompts, voice, or series in minutes."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D9EB),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Section Title: Create New
            item {
                Text(
                    text = tr("নতুন তৈরি করুন", "Create New"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 3 Quick Creation Tiles (PRD Section 2 & 4)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioQuickActionTile(
                        title = tr("প্রম্পট", "Prompt"),
                        subtitle = tr("লেখা থেকে ভিডিও", "Text to Video"),
                        icon = Icons.Rounded.AutoAwesome,
                        accent = StudioCyan,
                        testTag = "create_prompt_tile",
                        onClick = { onCreateMode(CreationMode.PROMPT) },
                        modifier = Modifier.weight(1f)
                    )
                    StudioQuickActionTile(
                        title = tr("অডিও", "Audio"),
                        subtitle = tr("কণ্ঠ থেকে দৃশ্য", "Voice to Scene"),
                        icon = Icons.Rounded.GraphicEq,
                        accent = StudioAmber,
                        testTag = "create_audio_tile",
                        onClick = { onCreateMode(CreationMode.AUDIO) },
                        modifier = Modifier.weight(1f)
                    )
                    StudioQuickActionTile(
                        title = tr("সিরিজ", "Series"),
                        subtitle = tr("AI ড্রামা পর্ব", "AI Drama Eps"),
                        icon = Icons.Rounded.MovieCreation,
                        accent = StudioViolet,
                        testTag = "create_series_tile",
                        onClick = onOpenSeriesList,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Compact 2×2 Studio Tool Hub
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr("স্টুডিও টুলস", "Studio Tools"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioToolHubTile(
                            title = tr("ভয়েস স্টুডিও", "Voice Studio"),
                            subtitle = tr("ট্রান্সক্রাইব ও অনুবাদ", "Transcribe & translate"),
                            icon = Icons.Rounded.Mic,
                            accent = StudioCyan,
                            testTag = "open_voice_tools_banner",
                            onClick = onOpenVoiceTools,
                            modifier = Modifier.weight(1f)
                        )
                        StudioToolHubTile(
                            title = tr("রিগিং ও কস্টিউম", "Rigging & Costume"),
                            subtitle = tr("3D/2D ও AI টেক্সচার", "3D/2D & AI textures"),
                            icon = Icons.Rounded.AccessibilityNew,
                            accent = StudioViolet,
                            testTag = "open_rigging_studio_banner",
                            onClick = onOpenRiggingStudio,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioToolHubTile(
                            title = tr("স্ক্রিপ্ট → বোর্ড", "Script → Board"),
                            subtitle = tr("ক্যামেরা অ্যাঙ্গেলসহ AI", "AI camera angles"),
                            icon = Icons.Rounded.AutoStories,
                            accent = StudioAmber,
                            testTag = "open_script_storyboard_banner",
                            onClick = onOpenScriptStoryboard,
                            modifier = Modifier.weight(1f)
                        )
                        StudioToolHubTile(
                            title = tr("AI ব্যাকগ্রাউন্ড", "AI Backgrounds"),
                            subtitle = tr("দৃশ্যপট আর্ট স্টুডিও", "Scene art studio"),
                            icon = Icons.Rounded.Wallpaper,
                            accent = Color(0xFF10B981),
                            testTag = "open_ai_backgrounds_tile",
                            onClick = onOpenAiBackgrounds,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // One-tap Starter Drama Templates carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("দ্রুত শুরু করুন — রেডি টেমপ্লেট", "Quick Start — Starter Templates"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        StudioPillBadge(
                            text = tr("${StarterTemplates.all.size}টি রেডি", "${StarterTemplates.all.size} Ready"),
                            color = StudioAmber
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(StarterTemplates.all, key = { it.id }) { tpl ->
                            StarterTemplateCard(
                                template = tpl,
                                onClick = { onLaunchTemplate(tpl) }
                            )
                        }
                    }
                }
            }

            // Series shortcut strip if any exist
            if (seriesCount > 0) {
                item {
                    Surface(
                        onClick = onOpenSeriesList,
                        shape = RoundedCornerShape(16.dp),
                        color = StudioViolet.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_series_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = StudioViolet
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("আপনার ড্রামা সিরিজসমূহ", "Your Drama Series"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tr(
                                        "$seriesCount টি সিরিজ ও চরিত্রের খাতা সেভ আছে",
                                        "$seriesCount series & character bibles saved"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StudioPillBadge(text = tr("দেখুন", "View"), color = StudioViolet)
                        }
                    }
                }
            }

            // Recent projects section header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("সাম্প্রতিক প্রজেক্ট", "Recent Projects"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.testTag("home_import_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = tr("JSON ব্যাকআপ ইমপোর্ট", "Import JSON backup"),
                                tint = StudioAmber
                            )
                        }
                        if (projects.isNotEmpty()) {
                            StudioPillBadge(
                                text = tr("${projects.size}টি অটো-সেভ", "${projects.size} Auto-Saved"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (projects.size >= 2) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(tr("প্রজেক্ট খুঁজুন...", "Search projects...")) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = StudioCyan) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = tr("মুছুন", "Clear"))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StudioCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("home_search_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.example.ui.components.StudioChipOption(
                                label = tr("সব", "All"),
                                selected = filterMode == null,
                                onClick = { filterMode = null }
                            )
                            CreationMode.entries.forEach { m ->
                                com.example.ui.components.StudioChipOption(
                                    label = m.localizedLabel(lang),
                                    selected = filterMode == m,
                                    onClick = { filterMode = if (filterMode == m) null else m }
                                )
                            }
                        }
                        val activeFolders = remember(orgState) {
                            orgState.foldersByProjectId.values.distinct().sorted()
                        }
                        if (activeFolders.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    com.example.ui.components.StudioChipOption(
                                        label = tr("সব ফোল্ডার", "All Folders"),
                                        selected = selectedFolderFilter == null,
                                        accentColor = StudioAmber,
                                        onClick = { selectedFolderFilter = null }
                                    )
                                }
                                items(activeFolders) { folder ->
                                    com.example.ui.components.StudioChipOption(
                                        label = folder,
                                        selected = selectedFolderFilter == folder,
                                        accentColor = StudioAmber,
                                        onClick = { selectedFolderFilter = if (selectedFolderFilter == folder) null else folder }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (projects.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AsyncImage(
                                model = R.drawable.img_empty_storyboard_1798382991103,
                                contentDescription = tr("খালি স্টোরিবোর্ড", "Empty storyboard"),
                                placeholder = emptyPreview,
                                error = emptyPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = tr("এখনও কোনো প্রজেক্ট নেই", "No projects yet"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tr(
                                    "উপরের প্রম্পট, অডিও বা সিরিজ বাটনে ট্যাপ করে ৫ মিনিটেই প্রথম ভিডিও বানান।",
                                    "Tap Prompt, Audio, Series, or a starter template above to create your first video."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (filteredProjects.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "কোনো মিল পাওয়া যায়নি। অন্য শব্দ দিয়ে খুঁজুন।",
                                "No matches found. Try another search term."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(filteredProjects, key = { it.id }) { project ->
                    RecentProjectCard(
                        project = project,
                        isPinned = orgState.pinnedIds.contains(project.id),
                        folderName = orgState.foldersByProjectId[project.id],
                        onTogglePin = { orgState = ProjectOrgStore.togglePin(context, project.id) },
                        onOpenFolderPicker = { folderAssignTarget = project },
                        onOpenStoryboard = { onOpenProject(project, false) },
                        onOpenEditor = { onOpenProject(project, true) },
                        onRename = {
                            renameTarget = project
                            renameDraft = project.title
                        },
                        onDuplicate = { onDuplicateProject(project.id) },
                        onDelete = { onDeleteProject(project.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(tr("প্রজেক্টের নাম পরিবর্তন করুন", "Rename Project")) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(60) },
                    label = { Text(tr("নতুন শিরোনাম", "New Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_project_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameProject(target.id, trimmed)
                        }
                        renameTarget = null
                    },
                    enabled = renameDraft.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_rename_project_btn")
                ) {
                    Text(tr("সংরক্ষণ করুন", "Save"), color = StudioCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(tr("বাতিল", "Cancel"))
                }
            }
        )
    }

    folderAssignTarget?.let { target ->
        val currentFolder = orgState.foldersByProjectId[target.id]
        AlertDialog(
            onDismissRequest = { folderAssignTarget = null },
            title = { Text(tr("সিরিজ ফোল্ডারে রাখুন", "Assign to Series Folder")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    orgState.availableFolders.forEach { folder ->
                        Surface(
                            onClick = {
                                orgState = ProjectOrgStore.setFolder(context, target.id, folder)
                                folderAssignTarget = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (currentFolder == folder) StudioAmber.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (currentFolder == folder) StudioAmber else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(folder, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    if (!currentFolder.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                orgState = ProjectOrgStore.setFolder(context, target.id, null)
                                folderAssignTarget = null
                            }
                        ) {
                            Text(tr("ফোল্ডার থেকে সরান", "Remove from folder"), color = StudioCyan)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { folderAssignTarget = null }) {
                    Text(tr("বন্ধ করুন", "Close"))
                }
            }
        )
    }

    if (showDiagnosticsSheet) {
        FirebaseDiagnosticsSheet(
            onDismiss = { showDiagnosticsSheet = false }
        )
    }
}

@Composable
private fun RecentProjectCard(
    project: StudioProject,
    isPinned: Boolean = false,
    folderName: String? = null,
    onTogglePin: () -> Unit = {},
    onOpenFolderPicker: () -> Unit = {},
    onOpenStoryboard: () -> Unit,
    onOpenEditor: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val locale = LocalLocale.current.platformLocale
    val dateStr = remember(project.updatedAt, locale) {
        SimpleDateFormat("dd MMM, hh:mm a", locale).format(Date(project.updatedAt))
    }
    val accent = when (project.mode) {
        CreationMode.PROMPT -> StudioCyan
        CreationMode.AUDIO -> StudioAmber
        CreationMode.SERIES -> StudioViolet
    }

    Surface(
        onClick = onOpenStoryboard,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (isPinned) 1.5.dp else 1.dp, if (isPinned) StudioAmber.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = tr("পিন করা", "Pinned"),
                                tint = StudioAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = project.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr(
                            "${project.scenes.size}টি দৃশ্য • ${project.totalDurationSec} সে. • $dateStr",
                            "${project.scenes.size} scenes • ${project.totalDurationSec}s • $dateStr"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenEditor,
                    modifier = Modifier.testTag("play_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = tr("এডিটরে খুলুন", "Open in editor"),
                        tint = StudioCyan
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioPillBadge(text = project.mode.localizedLabel(lang), color = accent)
                if (!folderName.isNullOrBlank()) {
                    StudioPillBadge(text = folderName, color = StudioAmber)
                }
                StudioPillBadge(text = project.visualMode.localizedLabel(lang), color = StudioCyan)
                StudioPillBadge(text = project.aspectRatio.localizedLabel(lang), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("pin_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (isPinned) tr("আনপিন করুন", "Unpin") else tr("পিন করুন", "Pin"),
                        tint = if (isPinned) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenFolderPicker,
                    modifier = Modifier.testTag("folder_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = tr("ফোল্ডারে রাখুন", "Assign folder"),
                        tint = if (!folderName.isNullOrBlank()) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRename,
                    modifier = Modifier.testTag("rename_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = tr("নাম পরিবর্তন করুন", "Rename project"),
                        tint = StudioCyan
                    )
                }
                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("duplicate_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = tr("কপি করুন", "Duplicate project"),
                        tint = StudioAmber
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = tr("প্রজেক্ট মুছুন", "Delete project"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioToolHubTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StarterTemplateCard(
    template: StarterTemplate,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val accent = runCatching {
        Color(android.graphics.Color.parseColor(template.accentHex))
    }.getOrDefault(StudioCyan)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = Modifier
            .width(196.dp)
            .testTag("starter_template_${template.id}")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(text = template.localizedBadge(lang), color = accent)
                StudioPillBadge(text = template.visualMode.localizedLabel(lang), color = StudioCyan)
            }
            Text(
                text = template.localizedTitle(lang),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.localizedSubtitle(lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tr("ট্যাপ করে চালু করুন →", "Tap to launch →"),
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}

