package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.ExportQuality
import com.example.data.model.PublishingMetadata
import com.example.data.model.StudioProject
import com.example.data.model.SubtitleStyle
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import java.io.File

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
    onExportScriptTxt: () -> Unit = {},
    onExportJsonBackup: () -> Unit = {},
    onGeneratePublishingKit: () -> Unit = {},
    onApplySubtitleStyleAll: (SubtitleStyle) -> Unit = {},
    onApplyPlatformPreset: (AspectRatioOption, SubtitleStyle) -> Unit = { _, _ -> },
    onApplyBackgroundAll: (BackgroundTheme) -> Unit = {},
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
                            OutlinedTextField(
                                value = creatorCredit,
                                onValueChange = { creatorCredit = it.take(40) },
                                label = { Text(tr("পরিচালকের / চ্যানেলের নাম (ঐচ্ছিক)", "Director / Channel name (optional)")) },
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
                OutlinedButton(
                    onClick = onExportPoster,
                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_poster_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("থাম্বনেইল পোস্টার PNG এক্সপোর্ট ও শেয়ার", "Export & Share Thumbnail Poster PNG"), color = StudioSuccess, maxLines = 1)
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
