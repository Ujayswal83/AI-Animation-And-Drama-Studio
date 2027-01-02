package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.core.LocalAppLanguage
import com.example.core.localizedLabel
import com.example.core.tr
import com.example.data.model.AspectRatioOption
import com.example.data.model.BackgroundTheme
import com.example.data.model.CinemaFilter
import com.example.data.model.ExportQuality
import com.example.data.model.FrameOverlay
import com.example.data.model.PublishingMetadata
import com.example.data.model.StudioProject
import com.example.data.model.SubtitleStyle
import com.example.data.model.TimeOfDay
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.data.local.AudioMasterConfig
import com.example.data.local.AudioMasterStore
import com.example.data.local.BrandingTemplate
import com.example.data.local.ChannelBranding
import com.example.data.local.ChannelBrandingStore
import com.example.data.local.OutroCtaStyle
import com.example.data.local.ProjectSnapshotStore
import com.example.data.local.WatermarkCorner
import com.example.media.VideoExporter
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportScreen(
    project: StudioProject,
    exportedFile: File?,
    savedGalleryUri: Uri?,
    publishingMetadata: PublishingMetadata? = null,
    onBack: () -> Unit,
    onStartExport: (ExportQuality, Boolean, Boolean, String) -> Unit,
    onSaveToGallery: () -> Unit,
    onExportSrt: () -> Unit = {},
    onExportContactSheet: () -> Unit = {},
    onExportPoster: () -> Unit = {},
    onExportProThumbnail: (VideoExporter.ThumbnailConfig) -> Unit = {},
    onExportScriptTxt: () -> Unit = {},
    onExportJsonBackup: () -> Unit = {},
    onImportJsonBackup: (String) -> Unit = {},
    onDuplicateNextEpisode: () -> Unit = {},
    onExportBanglaPdfManual: () -> Unit = {},
    onGeneratePublishingKit: () -> Unit = {},
    onApplySubtitleStyleAll: (SubtitleStyle) -> Unit = {},
    onApplyPlatformPreset: (AspectRatioOption, SubtitleStyle) -> Unit = { _, _ -> },
    onApplyBackgroundAll: (BackgroundTheme) -> Unit = {},
    onTrimLongScenes: () -> Unit = {},
    onAutoSyncDurations: () -> Unit = {},
    onApplyColorGradingPack: (String, CinemaFilter, TimeOfDay, FrameOverlay) -> Unit = { _, _, _, _ -> },
    onShowInfo: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedQuality by remember { mutableStateOf(ExportQuality.HD_720P) }
    var showWatermark by remember { mutableStateOf(true) }
    var includeIntroOutro by remember { mutableStateOf(true) }
    var creatorCredit by remember { mutableStateOf("") }
    val savedBranding = remember(project.id) { ChannelBrandingStore.load(context, project.id) }
    var channelName by remember(project.id) { mutableStateOf(savedBranding.channelName) }
    var channelTagline by remember(project.id) { mutableStateOf(savedBranding.channelTagline) }
    var brandingTemplate by remember(project.id) { mutableStateOf(savedBranding.template) }
    var showSubscribeCta by remember(project.id) { mutableStateOf(savedBranding.showSubscribeCta) }
    var logoPath by remember(project.id) { mutableStateOf(savedBranding.logoPath) }
    var logoScale by remember(project.id) { mutableFloatStateOf(savedBranding.logoScale) }
    var logoOpacity by remember(project.id) { mutableFloatStateOf(savedBranding.logoOpacity) }
    var showEpisodeBadge by remember(project.id) { mutableStateOf(savedBranding.showEpisodeBadge) }
    var watermarkCorner by remember(project.id) { mutableStateOf(savedBranding.watermarkCorner) }
    var showProgressBar by remember(project.id) { mutableStateOf(savedBranding.showProgressBar) }
    var progressBarAtTop by remember(project.id) { mutableStateOf(savedBranding.progressBarAtTop) }
    var dataSaverMode by remember(project.id) { mutableStateOf(savedBranding.dataSaverMode) }
    var outroCtaStyle by remember(project.id) { mutableStateOf(savedBranding.outroCtaStyle) }
    var outroQuoteText by remember(project.id) { mutableStateOf(savedBranding.outroQuoteText) }
    val savedAudioMaster = remember { AudioMasterStore.load(context) }
    var masterBoostEnabled by remember { mutableStateOf(savedAudioMaster.boostEnabled) }
    var masterEndFadeSec by remember { mutableFloatStateOf(savedAudioMaster.endFadeOutSec) }

    val logoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = runCatching {
                val dir = File(context.filesDir, "channel_logos").apply { mkdirs() }
                val dest = File(dir, "logo_${System.currentTimeMillis()}.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
            }.getOrNull()
            if (savedPath != null) {
                logoPath = savedPath
                ChannelBrandingStore.save(
                    context,
                    ChannelBranding(
                        channelName = channelName,
                        channelTagline = channelTagline,
                        template = brandingTemplate,
                        showSubscribeCta = showSubscribeCta,
                        logoPath = savedPath,
                        logoScale = logoScale,
                        logoOpacity = logoOpacity,
                        showEpisodeBadge = showEpisodeBadge,
                        watermarkCorner = watermarkCorner,
                        showProgressBar = showProgressBar,
                        progressBarAtTop = progressBarAtTop,
                        dataSaverMode = dataSaverMode,
                        outroCtaStyle = outroCtaStyle,
                        outroQuoteText = outroQuoteText
                    ),
                    project.id
                )
                onShowInfo("চ্যানেল লোগো সেভ হয়েছে!")
            } else {
                onShowInfo("লোগো ছবি পড়া যায়নি।")
            }
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!text.isNullOrBlank()) {
                onImportJsonBackup(text)
            } else {
                onShowInfo("ব্যাকআপ JSON ফাইল পড়া যায়নি।")
            }
        }
    }

    var showThumbMaker by remember { mutableStateOf(false) }
    var thumbTitle by remember(project.title) { mutableStateOf(project.title) }
    var thumbSubtitle by remember { mutableStateOf("") }
    var thumbBadge by remember { mutableStateOf("নতুন পর্ব") }
    var thumbAccentHex by remember { mutableStateOf("#F59E0B") }
    var thumbOutline by remember { mutableStateOf(true) }
    var thumbSceneIdx by remember { mutableStateOf(0) }
    val customSfxCount = remember(project.scenes) {
        project.scenes.count { !it.customSfxPath.isNullOrBlank() }
    }
    val activeSubStyle = project.scenes.firstOrNull()?.subtitleStyle ?: SubtitleStyle.CLASSIC_PILL
    val totalSec = project.scenes.sumOf { it.durationSec } + if (includeIntroOutro) 4.5 else 0.0

    Column(modifier = Modifier.fillMaxSize()) {
        StudioTopBar(
            title = tr("এক্সপোর্ট ও পাবলিশ স্টুডিও", "Export & Publish Studio"),
            subtitle = tr(
                "MP4 (1080p/720p/480p) • SRT • কন্টাক্ট-শিট • AI কিট",
                "MP4 (1080p/720p/480p) • SRT • Contact Sheet • AI Kit"
            ),
            onBack = onBack
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Summary Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(project.title, style = MaterialTheme.typography.titleLarge)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioPillBadge(text = project.visualMode.localizedLabel(lang), color = StudioCyan)
                            StudioPillBadge(text = project.aspectRatio.localizedLabel(lang), color = StudioAmber)
                            StudioPillBadge(
                                text = tr("${project.scenes.size}টি দৃশ্য", "${project.scenes.size} Scenes"),
                                color = MaterialTheme.colorScheme.primary
                            )
                            StudioPillBadge(
                                text = tr("${"%.1f".format(totalSec)} সেকেন্ড", "${"%.1f".format(totalSec)}s"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Platform Duration Checker (Shorts / Reels / Facebook)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth().testTag("export_duration_checker_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr(
                                "প্ল্যাটফর্ম সময় সীমা যাচাই (${"%.1f".format(totalSec)} সেকেন্ড)",
                                "Platform Duration Check (${"%.1f".format(totalSec)}s)"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioCyan
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val shortsOk = totalSec <= 60.0
                            val reelsOk = totalSec <= 90.0
                            val fbOk = totalSec <= 240.0
                            StudioPillBadge(
                                text = tr(
                                    if (shortsOk) "✓ Shorts (≤60s)" else "⚠ Shorts (${"%.0f".format(totalSec)}s>60s)",
                                    if (shortsOk) "✓ Shorts (≤60s)" else "⚠ Shorts (>60s)"
                                ),
                                color = if (shortsOk) StudioSuccess else StudioAmber
                            )
                            StudioPillBadge(
                                text = tr(
                                    if (reelsOk) "✓ Reels (≤90s)" else "⚠ Reels (${"%.0f".format(totalSec)}s>90s)",
                                    if (reelsOk) "✓ Reels (≤90s)" else "⚠ Reels (>90s)"
                                ),
                                color = if (reelsOk) StudioSuccess else StudioAmber
                            )
                            StudioPillBadge(
                                text = tr(
                                    if (fbOk) "✓ Facebook (≤240s)" else "⚠ Facebook (>240s)",
                                    if (fbOk) "✓ Facebook (≤240s)" else "⚠ Facebook (>240s)"
                                ),
                                color = if (fbOk) StudioSuccess else StudioAmber
                            )
                        }
                    }
                }

                // Export Pacing & Retention Checker
                val longScenes = remember(project.scenes) {
                    project.scenes.mapIndexedNotNull { idx, sc -> if (sc.durationSec > 8.0) idx + 1 else null }
                }
                val longDialogues = remember(project.scenes) {
                    project.scenes.mapIndexedNotNull { idx, sc -> if (sc.dialogue.length > 90) idx + 1 else null }
                }
                val pacingClean = longScenes.isEmpty() && longDialogues.isEmpty()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (pacingClean) StudioSuccess.copy(alpha = 0.09f) else StudioAmber.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, (if (pacingClean) StudioSuccess else StudioAmber).copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth().testTag("export_pacing_checker_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr("পেসিং ও রিটেনশন যাচাই", "Pacing & Retention Check"),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (pacingClean) StudioSuccess else StudioAmber
                        )
                        if (pacingClean) {
                            Text(
                                tr(
                                    "✓ পেসিং দারুণ! প্রতিটি দৃশ্য ও সংলাপ দর্শকের মনোযোগ ধরে রাখার জন্য উপযুক্ত।",
                                    "✓ Great pacing! All scenes and dialogues are tight for viewer retention."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            if (longScenes.isNotEmpty()) {
                                Text(
                                    tr(
                                        "⚠ দৃশ্য ${longScenes.joinToString(", ")} এর সময় ৮ সেকেন্ডের বেশি — ছোট করলে দর্শক বেশি দেখবে।",
                                        "⚠ Scene(s) ${longScenes.joinToString(", ")} exceed 8s — tighter cuts retain viewers better."
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (longDialogues.isNotEmpty()) {
                                Text(
                                    tr(
                                        "⚠ দৃশ্য ${longDialogues.joinToString(", ")} এর সংলাপ ৯০ অক্ষরের বেশি — দু'ভাগে ভাগ করলে পড়তে সহজ হবে।",
                                        "⚠ Scene(s) ${longDialogues.joinToString(", ")} have >90-char dialogue — splitting improves readability."
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (longScenes.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onTrimLongScenes,
                                    border = BorderStroke(1.dp, StudioAmber),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("trim_long_scenes_btn")
                                ) {
                                    Text(
                                        tr("দীর্ঘ দৃশ্য ৬.৫ সেকেন্ডে ছোট করুন", "Tighten Long Scenes to 6.5s"),
                                        color = StudioAmber,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onAutoSyncDurations,
                            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_auto_sync_durations_btn")
                        ) {
                            Text(
                                tr("সংলাপ অনুযায়ী সব দৃশ্যের সময় অটো-সিঙ্ক করুন", "Auto-Sync Scene Durations to Dialogue"),
                                color = StudioCyan,
                                maxLines = 1
                            )
                        }
                    }
                }

                // One-Tap Bangladeshi Platform MP4 Presets (Shorts / Reels / Facebook / YouTube)
                Text(
                    tr("১-ট্যাপ প্ল্যাটফর্ম MP4 প্রিসেট", "1-Tap Platform MP4 Presets"),
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioChipOption(
                        label = tr("YouTube Shorts (9:16)", "YouTube Shorts"),
                        selected = project.aspectRatio == AspectRatioOption.PORTRAIT && activeSubStyle == SubtitleStyle.KARAOKE_POP,
                        accentColor = StudioAmber,
                        onClick = {
                            selectedQuality = ExportQuality.FULL_HD_1080P
                            onApplyPlatformPreset(AspectRatioOption.PORTRAIT, SubtitleStyle.KARAOKE_POP)
                        },
                        modifier = Modifier.testTag("export_preset_shorts")
                    )
                    StudioChipOption(
                        label = tr("Instagram Reels (9:16)", "Instagram Reels"),
                        selected = project.aspectRatio == AspectRatioOption.PORTRAIT && activeSubStyle == SubtitleStyle.CINEMA_GLOW,
                        accentColor = StudioViolet,
                        onClick = {
                            selectedQuality = ExportQuality.FULL_HD_1080P
                            onApplyPlatformPreset(AspectRatioOption.PORTRAIT, SubtitleStyle.CINEMA_GLOW)
                        },
                        modifier = Modifier.testTag("export_preset_reels")
                    )
                    StudioChipOption(
                        label = tr("Facebook Post (1:1)", "Facebook (1:1)"),
                        selected = project.aspectRatio == AspectRatioOption.SQUARE,
                        accentColor = StudioCyan,
                        onClick = {
                            selectedQuality = ExportQuality.HD_720P
                            onApplyPlatformPreset(AspectRatioOption.SQUARE, SubtitleStyle.DRAMA_CARD)
                        },
                        modifier = Modifier.testTag("export_preset_facebook")
                    )
                    StudioChipOption(
                        label = tr("YouTube HD (16:9)", "YouTube (16:9)"),
                        selected = project.aspectRatio == AspectRatioOption.LANDSCAPE,
                        accentColor = StudioSuccess,
                        onClick = {
                            selectedQuality = ExportQuality.FULL_HD_1080P
                            onApplyPlatformPreset(AspectRatioOption.LANDSCAPE, SubtitleStyle.CLASSIC_PILL)
                        },
                        modifier = Modifier.testTag("export_preset_youtube")
                    )
                }

                // 1-Tap Whole-Video Color Grading Mood Pack
                Text(
                    tr("১-ট্যাপ কালার গ্রেডিং (পুরো ভিডিও)", "1-Tap Color Grading Mood Pack"),
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioChipOption(
                        label = tr("ক্লাসিক বাংলা সিনেমা", "Classic Cinema"),
                        selected = project.cinemaFilter == CinemaFilter.VINTAGE_SEPIA,
                        accentColor = StudioAmber,
                        onClick = { onApplyColorGradingPack("ক্লাসিক বাংলা সিনেমা", CinemaFilter.VINTAGE_SEPIA, TimeOfDay.GOLDEN_HOUR, FrameOverlay.FILM_GRAIN) },
                        modifier = Modifier.testTag("color_grade_classic")
                    )
                    StudioChipOption(
                        label = tr("ওয়েব-সিরিজ থ্রিলার", "Web Thriller"),
                        selected = project.cinemaFilter == CinemaFilter.COOL_MOONLIGHT,
                        accentColor = StudioCyan,
                        onClick = { onApplyColorGradingPack("ওয়েব-সিরিজ থ্রিলার", CinemaFilter.COOL_MOONLIGHT, TimeOfDay.MIDNIGHT, FrameOverlay.VIGNETTE) },
                        modifier = Modifier.testTag("color_grade_thriller")
                    )
                    StudioChipOption(
                        label = tr("সোনালি গ্রামবাংলা", "Golden Village"),
                        selected = project.cinemaFilter == CinemaFilter.GOLDEN_AFTERNOON,
                        accentColor = StudioSuccess,
                        onClick = { onApplyColorGradingPack("সোনালি গ্রামবাংলা", CinemaFilter.GOLDEN_AFTERNOON, TimeOfDay.GOLDEN_HOUR, FrameOverlay.SOFT_BORDER) },
                        modifier = Modifier.testTag("color_grade_village")
                    )
                    StudioChipOption(
                        label = tr("সাদা-কালো নস্টালজিয়া", "B&W Nostalgia"),
                        selected = project.cinemaFilter == CinemaFilter.NOIR_BW,
                        accentColor = StudioViolet,
                        onClick = { onApplyColorGradingPack("সাদা-কালো নস্টালজিয়া", CinemaFilter.NOIR_BW, TimeOfDay.AUTO, FrameOverlay.FILM_GRAIN) },
                        modifier = Modifier.testTag("color_grade_bw")
                    )
                }

                // Quick Bangladeshi Scene Switcher (for all scenes)
                Text(
                    tr("বাংলাদেশী দৃশ্য প্রিসেট (সব দৃশ্যে)", "Bangladeshi Scene Preset (All)"),
                    style = MaterialTheme.typography.titleMedium
                )
                val bdPresetThemes = remember {
                    listOf(
                        BackgroundTheme.KUREGHOR,
                        BackgroundTheme.VILLAGE_HOMESTEAD,
                        BackgroundTheme.GREEN_FIELD,
                        BackgroundTheme.RIVER_GHAT,
                        BackgroundTheme.DHAKA_STREET,
                        BackgroundTheme.BANGLADESH_SCHOOL,
                        BackgroundTheme.COLLEGE_CAMPUS
                    )
                }
                val currentSceneBg = project.scenes.firstOrNull()?.backgroundTheme
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bdPresetThemes.forEach { bg ->
                        StudioChipOption(
                            label = bg.localizedLabel(lang),
                            selected = currentSceneBg == bg,
                            accentColor = StudioSuccess,
                            onClick = { onApplyBackgroundAll(bg) },
                            modifier = Modifier.testTag("export_scene_preset_${bg.id}")
                        )
                    }
                }

                // Subtitle Style Presets (applies to all scenes)
                Text(tr("সাবটাইটেল স্টাইল (সব দৃশ্যে)", "Subtitle Style (All Scenes)"), style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubtitleStyle.entries.forEach { st ->
                        StudioChipOption(
                            label = st.localizedLabel(lang),
                            selected = activeSubStyle == st,
                            accentColor = when (st) {
                                SubtitleStyle.KARAOKE_POP -> StudioAmber
                                SubtitleStyle.CINEMA_GLOW -> StudioCyan
                                SubtitleStyle.DRAMA_CARD -> StudioViolet
                                SubtitleStyle.CLASSIC_PILL -> MaterialTheme.colorScheme.primary
                                SubtitleStyle.TYPEWRITER -> StudioSuccess
                                SubtitleStyle.BOUNCE_POP -> StudioAmber
                                SubtitleStyle.BREAKING_NEWS -> Color(0xFFEF4444)
                            },
                            onClick = { onApplySubtitleStyleAll(st) },
                            modifier = Modifier.testTag("export_subtitle_style_${st.id}")
                        )
                    }
                }

                // Quality Selector (480p / 720p / 1080p Full HD)
                Text(tr("ভিডিও রেজোলিউশন", "Video Resolution"), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportQuality.entries.forEach { q ->
                        StudioChipOption(
                            label = q.localizedLabel(lang),
                            selected = selectedQuality == q,
                            accentColor = when (q) {
                                ExportQuality.FULL_HD_1080P -> StudioViolet
                                ExportQuality.HD_720P -> StudioCyan
                                ExportQuality.FAST_480P -> StudioAmber
                            },
                            onClick = { selectedQuality = q },
                            modifier = Modifier.weight(1f).testTag("export_quality_${q.id}")
                        )
                    }
                }

                // Watermark Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("স্টুডিও ওয়াটারমার্ক", "Studio Watermark"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                tr("ভিডিওর কোণে ছোট বাংলা স্টুডিও ব্যাজ দেখান", "Show subtle studio badge in the corner"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showWatermark,
                            onCheckedChange = { showWatermark = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0B0D14), checkedTrackColor = StudioCyan),
                            modifier = Modifier.testTag("export_watermark_switch")
                        )
                    }
                }

                // Custom Watermark Corner Position Picker
                if (showWatermark || logoPath != null) {
                    Text(
                        tr("ওয়াটারমার্ক / লোগোর অবস্থান", "Watermark / Logo Corner"),
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioCyan
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WatermarkCorner.entries.forEach { corner ->
                            StudioChipOption(
                                label = corner.localizedLabel(lang),
                                selected = watermarkCorner == corner,
                                accentColor = StudioCyan,
                                onClick = {
                                    watermarkCorner = corner
                                    ChannelBrandingStore.save(
                                        context,
                                        ChannelBranding(
                                            channelName = channelName,
                                            channelTagline = channelTagline,
                                            template = brandingTemplate,
                                            showSubscribeCta = showSubscribeCta,
                                            logoPath = logoPath,
                                            logoScale = logoScale,
                                            logoOpacity = logoOpacity,
                                            showEpisodeBadge = showEpisodeBadge,
                                            watermarkCorner = corner,
                                            showProgressBar = showProgressBar,
                                            progressBarAtTop = progressBarAtTop,
                                            dataSaverMode = dataSaverMode,
                                            outroCtaStyle = outroCtaStyle,
                                            outroQuoteText = outroQuoteText
                                        ),
                                        project.id
                                    )
                                },
                                modifier = Modifier.testTag("watermark_corner_${corner.id}")
                            )
                        }
                    }
                }

                // Reels/Shorts Video Progress Bar Toggle & Position
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = if (showProgressBar) 0.45f else 0.16f)),
                    modifier = Modifier.fillMaxWidth().testTag("export_progress_bar_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("Reels/Shorts প্রগ্রেস বার", "Reels/Shorts Progress Bar"), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    tr("ভিডিওর উপরে বা নিচে চলমান সময় রেখা দেখান", "Shows a sleek running progress bar on export"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = showProgressBar,
                                onCheckedChange = { enabled ->
                                    showProgressBar = enabled
                                    ChannelBrandingStore.save(
                                        context,
                                        ChannelBranding(
                                            channelName = channelName,
                                            channelTagline = channelTagline,
                                            template = brandingTemplate,
                                            showSubscribeCta = showSubscribeCta,
                                            logoPath = logoPath,
                                            logoScale = logoScale,
                                            logoOpacity = logoOpacity,
                                            showEpisodeBadge = showEpisodeBadge,
                                            watermarkCorner = watermarkCorner,
                                            showProgressBar = enabled,
                                            progressBarAtTop = progressBarAtTop,
                                            dataSaverMode = dataSaverMode,
                                            outroCtaStyle = outroCtaStyle,
                                            outroQuoteText = outroQuoteText
                                        ),
                                        project.id
                                    )
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0B0D14), checkedTrackColor = StudioAmber),
                                modifier = Modifier.testTag("export_progress_bar_switch")
                            )
                        }
                        if (showProgressBar) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                StudioChipOption(
                                    label = tr("উপরে", "Top"),
                                    selected = progressBarAtTop,
                                    accentColor = StudioAmber,
                                    onClick = {
                                        progressBarAtTop = true
                                        ChannelBrandingStore.save(
                                            context,
                                            ChannelBranding(
                                                channelName = channelName,
                                                channelTagline = channelTagline,
                                                template = brandingTemplate,
                                                showSubscribeCta = showSubscribeCta,
                                                logoPath = logoPath,
                                                logoScale = logoScale,
                                                logoOpacity = logoOpacity,
                                                showEpisodeBadge = showEpisodeBadge,
                                                watermarkCorner = watermarkCorner,
                                                showProgressBar = showProgressBar,
                                                progressBarAtTop = true,
                                                dataSaverMode = dataSaverMode,
                                                outroCtaStyle = outroCtaStyle,
                                                outroQuoteText = outroQuoteText
                                            ),
                                            project.id
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("progress_bar_top_chip")
                                )
                                StudioChipOption(
                                    label = tr("নিচে", "Bottom"),
                                    selected = !progressBarAtTop,
                                    accentColor = StudioAmber,
                                    onClick = {
                                        progressBarAtTop = false
                                        ChannelBrandingStore.save(
                                            context,
                                            ChannelBranding(
                                                channelName = channelName,
                                                channelTagline = channelTagline,
                                                template = brandingTemplate,
                                                showSubscribeCta = showSubscribeCta,
                                                logoPath = logoPath,
                                                logoScale = logoScale,
                                                logoOpacity = logoOpacity,
                                                showEpisodeBadge = showEpisodeBadge,
                                                watermarkCorner = watermarkCorner,
                                                showProgressBar = showProgressBar,
                                                progressBarAtTop = false,
                                                dataSaverMode = dataSaverMode,
                                                outroCtaStyle = outroCtaStyle,
                                                outroQuoteText = outroQuoteText
                                            ),
                                            project.id
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("progress_bar_bottom_chip")
                                )
                            }
                        }
                    }
                }

                // Live Estimated File Size & Data Saver Export Option
                val bitrateMult = if (dataSaverMode) 0.55f else 1.0f
                val estBytes = ((selectedQuality.bitrateBps * bitrateMult + 128_000f) / 8f) * totalSec.toFloat()
                val estMb = (estBytes / (1024f * 1024f)).coerceAtLeast(0.4f)
                val estExportSec = (totalSec * when (selectedQuality) {
                    ExportQuality.FAST_480P -> 0.45
                    ExportQuality.HD_720P -> 0.80
                    ExportQuality.FULL_HD_1080P -> 1.35
                }).toInt().coerceAtLeast(4)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = if (dataSaverMode) 0.50f else 0.22f)),
                    modifier = Modifier.fillMaxWidth().testTag("export_file_size_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tr(
                                        "আনুমানিক সাইজ: ~${"%.1f".format(estMb)} MB • সময়: ~${estExportSec}s",
                                        "Est. Size: ~${"%.1f".format(estMb)} MB • Time: ~${estExportSec}s"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StudioCyan
                                )
                                Text(
                                    tr(
                                        "ডেটা-সেভার মোড (ছোট সাইজে দ্রুত শেয়ার)",
                                        "Data Saver Mode (smaller MP4 for fast sharing)"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = dataSaverMode,
                                onCheckedChange = { enabled ->
                                    dataSaverMode = enabled
                                    ChannelBrandingStore.save(
                                        context,
                                        ChannelBranding(
                                            channelName = channelName,
                                            channelTagline = channelTagline,
                                            template = brandingTemplate,
                                            showSubscribeCta = showSubscribeCta,
                                            logoPath = logoPath,
                                            logoScale = logoScale,
                                            logoOpacity = logoOpacity,
                                            showEpisodeBadge = showEpisodeBadge,
                                            watermarkCorner = watermarkCorner,
                                            showProgressBar = showProgressBar,
                                            progressBarAtTop = progressBarAtTop,
                                            dataSaverMode = enabled,
                                            outroCtaStyle = outroCtaStyle,
                                            outroQuoteText = outroQuoteText
                                        ),
                                        project.id
                                    )
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0B0D14), checkedTrackColor = StudioCyan),
                                modifier = Modifier.testTag("export_data_saver_switch")
                            )
                        }
                    }
                }

                // Master Audio Boost & Smooth End Fade-Out
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = if (masterBoostEnabled || masterEndFadeSec > 0f) 0.45f else 0.16f)),
                    modifier = Modifier.fillMaxWidth().testTag("export_master_audio_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("মাস্টার ভলিউম বুস্ট (অটো লিমিটারসহ)", "Master Volume Boost"), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    tr("MP4 এক্সপোর্টে কণ্ঠ ও অডিও স্পষ্ট ও জোরে করবে", "Boosts export loudness safely with soft limiter"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = masterBoostEnabled,
                                onCheckedChange = { enabled ->
                                    masterBoostEnabled = enabled
                                    AudioMasterStore.save(context, AudioMasterConfig(enabled, masterEndFadeSec))
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0B0D14), checkedTrackColor = StudioViolet),
                                modifier = Modifier.testTag("export_master_boost_switch")
                            )
                        }
                        Text(
                            tr(
                                "শেষের স্মুথ ফেড-আউট: ${"%.1f".format(masterEndFadeSec)} সেকেন্ড",
                                "Smooth End Fade-Out: ${"%.1f".format(masterEndFadeSec)}s"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioCyan
                        )
                        Slider(
                            value = masterEndFadeSec.coerceIn(0f, 5f),
                            onValueChange = { sec ->
                                masterEndFadeSec = sec
                                AudioMasterStore.save(context, AudioMasterConfig(masterBoostEnabled, sec))
                            },
                            valueRange = 0f..5f,
                            modifier = Modifier.testTag("export_end_fade_slider")
                        )
                    }
                }

                // Animated Title Intro & Outro Credits Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = if (includeIntroOutro) 0.45f else 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("টাইটেল ইন্ট্রো ও আউটরো ক্রেডিট", "Title Intro & Outro Credits"), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    tr("শুরুতে ২.০s শিরোনাম ও শেষে ২.৫s ক্রেডিট কার্ড", "2.0s intro title & 2.5s outro credit card"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = includeIntroOutro,
                                onCheckedChange = { includeIntroOutro = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0B0D14), checkedTrackColor = StudioAmber),
                                modifier = Modifier.testTag("export_intro_outro_switch")
                            )
                        }
                        if (includeIntroOutro) {
                            fun persistBranding(
                                name: String = channelName,
                                tagline: String = channelTagline,
                                tpl: BrandingTemplate = brandingTemplate,
                                cta: Boolean = showSubscribeCta,
                                lPath: String? = logoPath,
                                lScale: Float = logoScale,
                                lOpacity: Float = logoOpacity,
                                epBadge: Boolean = showEpisodeBadge,
                                corner: WatermarkCorner = watermarkCorner,
                                progBar: Boolean = showProgressBar,
                                progTop: Boolean = progressBarAtTop,
                                dSaver: Boolean = dataSaverMode,
                                outroCta: OutroCtaStyle = outroCtaStyle,
                                outroQuote: String = outroQuoteText
                            ) {
                                ChannelBrandingStore.save(
                                    context,
                                    ChannelBranding(name, tagline, tpl, cta, lPath, lScale, lOpacity, epBadge, corner, progBar, progTop, dSaver, outroCta, outroQuote),
                                    project.id
                                )
                            }
                            Text(tr("ব্র্যান্ডিং টেমপ্লেট:", "Branding Template:"), style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                BrandingTemplate.entries.forEach { tpl ->
                                    FilterChip(
                                        selected = brandingTemplate == tpl,
                                        onClick = {
                                            brandingTemplate = tpl
                                            persistBranding(tpl = tpl)
                                        },
                                        label = { Text(tr(tpl.labelBn, tpl.labelEn)) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = channelName,
                                onValueChange = {
                                    channelName = it.take(44)
                                    persistBranding(name = channelName)
                                },
                                label = { Text(tr("চ্যানেলের নাম (ইন্ট্রো/আউটরো ব্যাজ)", "Channel Name")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioAmber,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("export_channel_name_input")
                            )
                            OutlinedTextField(
                                value = channelTagline,
                                onValueChange = {
                                    channelTagline = it.take(56)
                                    persistBranding(tagline = channelTagline)
                                },
                                label = { Text(tr("এন্ড-স্ক্রিন লেখা (যেমন: লাইক ও সাবস্ক্রাইব করুন)", "Outro Call-to-Action")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioAmber,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(tr("এন্ড-স্ক্রিন সোশ্যাল CTA প্রিসেট:", "Outro Social CTA Preset:"), style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutroCtaStyle.entries.forEach { cta ->
                                    StudioChipOption(
                                        label = cta.localizedLabel(lang),
                                        selected = outroCtaStyle == cta,
                                        accentColor = StudioCyan,
                                        onClick = {
                                            outroCtaStyle = cta
                                            channelTagline = cta.taglineBn
                                            persistBranding(tagline = cta.taglineBn, outroCta = cta)
                                        },
                                        modifier = Modifier.testTag("outro_cta_${cta.id}")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = outroQuoteText,
                                onValueChange = {
                                    val trimmed = it.take(72)
                                    outroQuoteText = trimmed
                                    persistBranding(outroQuote = trimmed)
                                },
                                label = { Text(tr("শেষের নীতিবাক্য / শিক্ষণীয় কথা (ঐচ্ছিক)", "Ending Moral Quote (Optional)")) },
                                placeholder = { Text(tr("যেমন: সততাই সর্বোৎকৃষ্ট পন্থা।", "e.g. Honesty is the best policy.")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("export_outro_quote_input")
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "সততাই সর্বোৎকৃষ্ট পন্থা।",
                                    "পরিশ্রম সৌভাগ্যের প্রসূতি।",
                                    "বিপদেই প্রকৃত বন্ধুর পরিচয়।",
                                    "অহংকার পতনের মূল।"
                                ).forEach { q ->
                                    StudioChipOption(
                                        label = q,
                                        selected = outroQuoteText == q,
                                        accentColor = StudioAmber,
                                        onClick = {
                                            outroQuoteText = q
                                            persistBranding(outroQuote = q)
                                        }
                                    )
                                }
                                if (outroQuoteText.isNotBlank()) {
                                    StudioChipOption(
                                        label = tr("মুছুন", "Clear"),
                                        selected = false,
                                        accentColor = StudioCyan,
                                        onClick = {
                                            outroQuoteText = ""
                                            persistBranding(outroQuote = "")
                                        }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("লাইক ও সাবস্ক্রাইব বাটন দেখান", "Show Subscribe CTA"), style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = showSubscribeCta,
                                    onCheckedChange = {
                                        showSubscribeCta = it
                                        persistBranding(cta = it)
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("অটো পর্ব ব্যাজ দেখান (পর্ব ১/২)", "Show Auto Episode Badge"), style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = showEpisodeBadge,
                                    onCheckedChange = {
                                        showEpisodeBadge = it
                                        persistBranding(epBadge = it)
                                    },
                                    modifier = Modifier.testTag("export_episode_badge_switch")
                                )
                            }
                            // Custom Channel Logo PNG & Watermark
                            Text(tr("কাস্টম চ্যানেল লোগো ও ওয়াটারমার্ক", "Custom Channel Logo & Watermark"), style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                            val logoBmp = remember(logoPath) {
                                logoPath?.takeIf { File(it).exists() }?.let {
                                    runCatching { BitmapFactory.decodeFile(it) }.getOrNull()
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (logoBmp != null) {
                                    Image(
                                        bitmap = logoBmp.asImageBitmap(),
                                        contentDescription = tr("চ্যানেল লোগো", "Channel logo"),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        logoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_pick_logo_btn")
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (logoBmp != null) tr("লোগো বদলান", "Change Logo") else tr("লোগো PNG বাছুন", "Pick Logo PNG"), color = StudioCyan, maxLines = 1)
                                }
                                if (logoPath != null) {
                                    OutlinedButton(
                                        onClick = {
                                            logoPath = null
                                            persistBranding(lPath = null)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("export_clear_logo_btn")
                                    ) {
                                        Text(tr("মুছুন", "Clear"), maxLines = 1)
                                    }
                                }
                            }
                            if (logoBmp != null) {
                                Text(tr("লোগোর আকার: ${"%.1f".format(logoScale)}x", "Logo Scale: ${"%.1f".format(logoScale)}x"), style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = logoScale.coerceIn(0.6f, 1.8f),
                                    onValueChange = {
                                        logoScale = it
                                        persistBranding(lScale = it)
                                    },
                                    valueRange = 0.6f..1.8f
                                )
                                Text(tr("লোগোর স্বচ্ছতা: ${(logoOpacity * 100).toInt()}%", "Logo Opacity: ${(logoOpacity * 100).toInt()}%"), style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = logoOpacity.coerceIn(0.25f, 1.0f),
                                    onValueChange = {
                                        logoOpacity = it
                                        persistBranding(lOpacity = it)
                                    },
                                    valueRange = 0.25f..1.0f
                                )
                            }
                            OutlinedTextField(
                                value = creatorCredit,
                                onValueChange = { creatorCredit = it.take(40) },
                                label = { Text(tr("পরিচালকের নাম (ঐচ্ছিক)", "Director name (optional)")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioAmber,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("export_creator_credit_input")
                            )
                        }
                    }
                }

                StudioPrimaryButton(
                    text = if (exportedFile == null) {
                        tr("${selectedQuality.id} MP4 ভিডিও তৈরি করুন", "Export ${selectedQuality.id} MP4 Video")
                    } else {
                        tr("পুনরায় এক্সপোর্ট করুন", "Re-Export Video")
                    },
                    icon = Icons.Rounded.Movie,
                    onClick = { onStartExport(selectedQuality, showWatermark, includeIntroOutro, creatorCredit.trim()) },
                    modifier = Modifier.fillMaxWidth().testTag("start_export_button")
                )

                // Result Card after Export
                if (exportedFile != null && exportedFile.exists()) {
                    val sizeMb = exportedFile.length() / (1024f * 1024f)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = StudioSuccess.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(40.dp))
                            Text(tr("ভিডিও এক্সপোর্ট সফল!", "Video Export Complete!"), style = MaterialTheme.typography.titleLarge, color = StudioSuccess)
                            Text(
                                text = tr(
                                    "ফাইল সাইজ: ${"%.2f".format(sizeMb)} MB • MP4 (${selectedQuality.id})",
                                    "File size: ${"%.2f".format(sizeMb)} MB • MP4 (${selectedQuality.id})"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onSaveToGallery,
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioSuccess, contentColor = Color.Black),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_gallery_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (savedGalleryUri != null) tr("সেভ ✓", "Saved ✓") else tr("ডাউনলোড", "Download"))
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val shareUri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                exportedFile
                                            )
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "video/mp4"
                                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, lang.code.let { if (it == "en") "Share video" else "ভিডিও শেয়ার করুন" }))
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("share_video_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("শেয়ার", "Share"))
                                }
                            }
                        }
                    }
                }

                // Creator Export Extras: SRT Subtitle + Contact Sheet PNG + Thumbnail Poster PNG
                Text(tr("অতিরিক্ত এক্সপোর্ট টুল", "Extra Export Tools"), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onExportSrt,
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("export_srt_button")
                    ) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("বাংলা SRT", "SRT Captions"), color = StudioCyan, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onExportContactSheet,
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("export_contact_sheet_button")
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("কন্টাক্ট-শিট", "Contact Sheet"), color = StudioAmber, maxLines = 1)
                    }
                }
                if (customSfxCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioViolet.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            tr(
                                "✓ $customSfxCount টি দৃশ্যে নিজস্ব SFX যুক্ত আছে — MP4 এক্সপোর্টে স্বয়ংক্রিয় ডাকিংসহ মিক্স হবে।",
                                "✓ $customSfxCount scene(s) include custom SFX — mixed into MP4 with auto-ducking."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                OutlinedButton(
                    onClick = onExportPoster,
                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_poster_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("থাম্বনেইল পোস্টার PNG এক্সপোর্ট ও শেয়ার", "Export & Share Thumbnail Poster PNG"), color = StudioSuccess, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showThumbMaker = !showThumbMaker },
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("toggle_pro_thumb_maker_btn")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        tr(
                            if (showThumbMaker) "প্রো বাংলা থাম্বনেইল মেকার বন্ধ করুন" else "প্রো বাংলা থাম্বনেইল মেকার খুলুন",
                            if (showThumbMaker) "Hide Pro Thumbnail Maker" else "Open Pro Thumbnail Maker"
                        ),
                        color = StudioAmber,
                        maxLines = 1
                    )
                }
                if (showThumbMaker) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                tr("প্রো বাংলা থাম্বনেইল মেকার", "Pro Bangla Thumbnail Maker"),
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioAmber
                            )
                            OutlinedTextField(
                                value = thumbTitle,
                                onValueChange = { thumbTitle = it.take(44) },
                                label = { Text(tr("বড় শিরোনাম (বাংলা)", "Big Headline")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("pro_thumb_title_input")
                            )
                            OutlinedTextField(
                                value = thumbSubtitle,
                                onValueChange = { thumbSubtitle = it.take(56) },
                                label = { Text(tr("উপশিরোনাম (ঐচ্ছিক)", "Subtitle (optional)")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = thumbBadge,
                                onValueChange = { thumbBadge = it.take(20) },
                                label = { Text(tr("টপ ব্যাজ (যেমন: নতুন পর্ব / সুপারহিট)", "Top Badge")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(tr("অ্যাকসেন্ট রঙ:", "Accent Color:"), style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("#F59E0B" to "হলুদ", "#EF4444" to "লাল", "#06B6D4" to "সায়ান", "#10B981" to "সবুজ", "#8B5CF6" to "বেগুনি").forEach { (hex, label) ->
                                    FilterChip(
                                        selected = thumbAccentHex == hex,
                                        onClick = { thumbAccentHex = hex },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            if (project.scenes.size > 1) {
                                Text(tr("হিরো দৃশ্য বাছুন:", "Hero Scene:"), style = MaterialTheme.typography.labelSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    project.scenes.forEachIndexed { idx, _ ->
                                        FilterChip(
                                            selected = thumbSceneIdx == idx,
                                            onClick = { thumbSceneIdx = idx },
                                            label = { Text(tr("দৃশ্য ${idx + 1}", "Scene ${idx + 1}")) }
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("বোল্ড আউটলাইন স্ট্রোক", "Bold Text Outline"), style = MaterialTheme.typography.bodySmall)
                                Switch(checked = thumbOutline, onCheckedChange = { thumbOutline = it })
                            }
                            Button(
                                onClick = {
                                    onExportProThumbnail(
                                        VideoExporter.ThumbnailConfig(
                                            title = thumbTitle.trim().ifBlank { project.title },
                                            subtitle = thumbSubtitle.trim(),
                                            badgeText = thumbBadge.trim().ifBlank { "নতুন পর্ব" },
                                            accentHex = thumbAccentHex,
                                            strokeOutline = thumbOutline,
                                            sceneIndex = thumbSceneIdx.coerceIn(0, (project.scenes.size - 1).coerceAtLeast(0))
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_pro_thumb_btn")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("থাম্বনেইল PNG তৈরি ও শেয়ার", "Create & Share Thumbnail PNG"))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onExportScriptTxt,
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_script_txt_button")
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("স্ক্রিপ্ট TXT", "Script TXT"), color = StudioCyan, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onExportJsonBackup,
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_json_backup_button")
                    ) {
                        Icon(Icons.Rounded.DataObject, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("JSON ব্যাকআপ", "JSON Backup"), color = StudioAmber, maxLines = 1)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDuplicateNextEpisode,
                        border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("clone_next_episode_button")
                    ) {
                        Text(tr("পর্ব ২ / ক্লোন", "Clone Part 2"), color = StudioSuccess, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { jsonImportLauncher.launch("*/*") },
                        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("restore_json_backup_button")
                    ) {
                        Text(tr("JSON রিস্টোর", "Restore JSON"), color = StudioViolet, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onExportBanglaPdfManual,
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_bangla_pdf_manual_btn")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("বাংলা PDF ইউজার ম্যানুয়াল (আপডেটেড)", "Updated Bangla PDF Manual"), color = StudioCyan, maxLines = 1)
                }

                // YouTube Chapters Timestamp Exporter
                val chaptersText = remember(project.scenes, includeIntroOutro) {
                    var cursor = if (includeIntroOutro) 2.0 else 0.0
                    buildString {
                        project.scenes.forEachIndexed { idx, sc ->
                            val totalS = cursor.toInt().coerceAtLeast(0)
                            val mm = totalS / 60
                            val ss = totalS % 60
                            appendLine("%02d:%02d %s".format(mm, ss, sc.title.ifBlank { "দৃশ্য ${idx + 1}" }))
                            cursor += sc.durationSec
                        }
                    }.trim()
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("YouTube চ্যাপ্টার টাইমস্ট্যাম্প", "YouTube Chapters"), style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                        Text(chaptersText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(chaptersText))
                                onShowInfo("YouTube চ্যাপ্টার কপি হয়েছে!")
                            },
                            border = BorderStroke(1.dp, StudioCyan),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("copy_youtube_chapters_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("চ্যাপ্টার লিস্ট কপি করুন", "Copy Chapters"), color = StudioCyan, maxLines = 1)
                        }
                    }
                }

                // Printable Voice-Over & Shooting Checklist Card
                val checklistText = remember(project.title, project.scenes) {
                    buildString {
                        appendLine("🎬 ${project.title} — ভয়েস ও শুটিং চেকলিস্ট")
                        appendLine("মোট দৃশ্য: ${project.scenes.size}")
                        appendLine()
                        project.scenes.forEachIndexed { idx, sc ->
                            val sp = sc.speakerName.ifBlank { "কথক" }
                            val line = sc.dialogue.ifBlank { sc.narration }.ifBlank { "(নীরব দৃশ্য)" }
                            appendLine("${idx + 1}. [${"%.1f".format(sc.durationSec)}s | ${sc.cameraAngle.labelBn}] $sp: $line")
                        }
                    }.trim()
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth().testTag("export_shooting_checklist_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("ভয়েস-ওভার ও শুটিং চেকলিস্ট কার্ড", "Voice-Over & Shooting Checklist"), style = MaterialTheme.typography.titleSmall, color = StudioSuccess)
                        Text(checklistText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(checklistText))
                                    onShowInfo("শুটিং চেকলিস্ট কপি হয়েছে!")
                                },
                                border = BorderStroke(1.dp, StudioSuccess),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_shooting_checklist_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("কপি", "Copy"), color = StudioSuccess, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, project.title)
                                            putExtra(Intent.EXTRA_TEXT, checklistText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "চেকলিস্ট শেয়ার করুন"))
                                    }
                                },
                                border = BorderStroke(1.dp, StudioCyan),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("share_shooting_checklist_btn")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("শেয়ার", "Share"), color = StudioCyan, maxLines = 1)
                            }
                        }
                    }
                }

                // Snapshot & Restore Points
                var snapshots by remember(project.id) { mutableStateOf(ProjectSnapshotStore.list(context, project.id)) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("স্ন্যাপশট ও রিস্টোর পয়েন্ট (${snapshots.size}/5)", "Snapshots & Restore Points (${snapshots.size}/5)"), style = MaterialTheme.typography.titleSmall, color = StudioViolet)
                        OutlinedButton(
                            onClick = {
                                snapshots = ProjectSnapshotStore.saveSnapshot(context, project)
                                onShowInfo("নিরাপদ স্ন্যাপশট সেভ হয়েছে!")
                            },
                            border = BorderStroke(1.dp, StudioViolet),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_snapshot_btn")
                        ) {
                            Text(tr("নতুন স্ন্যাপশট সেভ করুন", "Save Snapshot"), color = StudioViolet, maxLines = 1)
                        }
                        snapshots.forEach { snap ->
                            val timeStr = remember(snap.createdAt) {
                                SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(snap.createdAt))
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(snap.label, style = MaterialTheme.typography.labelLarge)
                                        Text("${snap.sceneCount}টি দৃশ্য • $timeStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onImportJsonBackup(snap.backupJson)
                                            onShowInfo("স্ন্যাপশট থেকে নতুন কপি রিস্টোর হয়েছে!")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(tr("রিস্টোর", "Restore"), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // Instant Bangla Viral Title & Hashtag Pack (zero wait, offline-ready)
                val instantTitle = remember(project.title) { "${project.title} | নতুন বাংলা অ্যানিমেশন নাটক 🔥" }
                val instantDesc = remember(project.title, project.scenes.size) {
                    val hook = project.scenes.firstOrNull()?.dialogue?.take(60)?.ifBlank { null }
                        ?: "হৃদয়ছোঁয়া বাংলা গল্প ও অ্যানিমেশন!"
                    "$hook\n\nসম্পূর্ণ ভিডিওটি দেখে লাইক, কমেন্ট ও সাবস্ক্রাইব করে পাশে থাকুন।"
                }
                val instantTags = "#BanglaAnimation #BanglaCartoon #BanglaNatok #BanglaGolpo #Shorts #Reels #বাংলা_গল্প #বাংলা_নাটক #বাংলাদেশ"
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioAmber.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth().testTag("export_hashtag_pack_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr("রেডি বাংলা টাইটেল ও হ্যাশট্যাগ প্যাক", "Ready Bangla Title & Hashtag Pack"),
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioAmber
                        )
                        Text(instantTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(instantDesc, style = MaterialTheme.typography.bodySmall)
                        Text(instantTags, style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                        OutlinedButton(
                            onClick = {
                                val pack = "$instantTitle\n\n$instantDesc\n\n$instantTags"
                                clipboard.setText(AnnotatedString(pack))
                                onShowInfo(if (lang.code == "en") "Title & hashtags copied!" else "বাংলা টাইটেল ও হ্যাশট্যাগ কপি হয়েছে!")
                            },
                            border = BorderStroke(1.dp, StudioAmber),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("copy_instant_hashtags_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("টাইটেল ও হ্যাশট্যাগ কপি করুন", "Copy Title & Hashtags"), color = StudioAmber)
                        }
                    }
                }

                // AI Reels / YouTube Shorts Publishing Metadata Kit
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioViolet.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("AI পাবলিশিং কিট (Reels / Shorts)", "AI Publishing Kit (Reels / Shorts)"), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    tr("আকর্ষণীয় বাংলা শিরোনাম, ক্যাপশন ও হ্যাশট্যাগ", "Catchy titles, captions & hashtags"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (publishingMetadata != null) {
                            val tagsStr = publishingMetadata.hashtags.joinToString(" ") { "#$it" }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(tr("শিরোনাম", "Title"), style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                                    Text(publishingMetadata.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(tr("ক্যাপশন", "Caption"), style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                    Text(publishingMetadata.caption, style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(tagsStr, style = MaterialTheme.typography.bodySmall, color = StudioViolet)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val full = "${publishingMetadata.title}\n\n${publishingMetadata.caption}\n\n$tagsStr"
                                        clipboard.setText(AnnotatedString(full))
                                        onShowInfo(if (lang.code == "en") "Title, caption & hashtags copied!" else "শিরোনাম, ক্যাপশন ও হ্যাশট্যাগ কপি হয়েছে!")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_publish_kit_btn")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("সব কপি করুন", "Copy All"))
                                }
                                OutlinedButton(
                                    onClick = onGeneratePublishingKit,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(tr("নতুন করে", "Regenerate"))
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = onGeneratePublishingKit,
                                border = BorderStroke(1.dp, StudioViolet),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_publish_kit_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("AI দিয়ে ক্যাপশন ও হ্যাশট্যাগ বানান", "Generate Caption & Hashtags with AI"), color = StudioViolet)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}
