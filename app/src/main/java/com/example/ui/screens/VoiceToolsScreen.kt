package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.tr
import com.example.data.ai.DetailedTranscriptResult
import com.example.data.ai.VoiceChatMessage
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import com.example.data.local.DialogueLabLine
import com.example.data.model.SfxPreset
import com.example.media.AudioController
import com.example.ui.components.BangladeshiSfxPanel
import com.example.ui.components.DialogueLabTab
import com.example.ui.components.StudioPillBadge
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet

private val SUPPORTED_LANGUAGES = listOf(
    "বাংলা",
    "English",
    "হিন্দি",
    "আরবি",
    "স্প্যানিশ",
    "জাপানি",
    "ফ্রেঞ্চ"
)

@Composable
fun VoiceToolsScreen(
    isRecording: Boolean,
    recordingElapsedSec: Int,
    recordingAmplitude: Float,
    transcriptAudioPath: String?,
    transcriptResult: DetailedTranscriptResult?,
    voiceChatMessages: List<VoiceChatMessage>,
    isVoiceChatStreaming: Boolean,
    translatedText: String,
    isTranslating: Boolean,
    onBack: () -> Unit,
    onStartRecordForTool: (String) -> Unit,
    onStopRecordForTool: (String) -> Unit,
    onPickAudioForTranscribe: (String) -> Unit,
    onTranscribeAudio: (String) -> Unit,
    onSendTranscriptToPrompt: (String) -> Unit,
    onSendVoiceChatText: (String, String) -> Unit,
    onClearVoiceChat: () -> Unit,
    onTranslateText: (String, String, String) -> Unit,
    onSpeakText: (String, String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSaveDialogueLabProject: (
        title: String,
        lines: List<DialogueLabLine>,
        ambiencePreset: SfxPreset,
        openingSfxPreset: SfxPreset,
        ambienceVolume: Float,
        openingSfxVolume: Float
    ) -> Unit = { _, _, _, _, _, _ -> },
    onShowToastMessage: (String) -> Unit
) {
    BackHandler {
        onStopSpeaking()
        onBack()
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeRecordTarget by remember { mutableStateOf("") }
    val sfxController = remember(context) { AudioController(context) }
    DisposableEffect(Unit) {
        onDispose { sfxController.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && activeRecordTarget.isNotBlank()) {
            onStartRecordForTool(activeRecordTarget)
        } else if (!granted) {
            onShowToastMessage("মাইক্রোফোন ব্যবহারের অনুমতি প্রয়োজন।")
        }
    }

    fun requestOrStartRecord(target: String) {
        activeRecordTarget = target
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onStartRecordForTool(target)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPickAudioForTranscribe(uri.toString())
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onStopSpeaking()
                        onBack()
                    },
                    modifier = Modifier.testTag("voice_tools_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("ফিরে যান", "Back"),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("AI ভয়েস স্টুডিও", "AI Voice Studio"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr("ট্রান্সক্রাইব • ভয়েস চ্যাট • লাইভ অনুবাদ", "Transcribe • Voice Chat • Live Translate"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StudioPillBadge(text = "Gemini Live", color = StudioCyan)
                Spacer(Modifier.width(8.dp))
            }

            // 5 Scrollable Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 8.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = StudioCyan,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = when (selectedTab) {
                            0 -> StudioAmber
                            1 -> StudioViolet
                            2 -> StudioCyan
                            3 -> StudioSuccess
                            else -> StudioAmber
                        }
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(tr("ট্রান্সক্রাইব", "Transcribe"), maxLines = 1) },
                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                    modifier = Modifier.testTag("voice_tab_transcribe")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(tr("ভয়েস চ্যাট", "Chat"), maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
                    modifier = Modifier.testTag("voice_tab_chat")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(tr("অনুবাদ", "Translate"), maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                    modifier = Modifier.testTag("voice_tab_translate")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(tr("শব্দ ও SFX", "SFX"), maxLines = 1) },
                    icon = { Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null) },
                    modifier = Modifier.testTag("voice_tab_sfx")
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text(tr("ডায়লগ ল্যাব", "Dialogue Lab"), maxLines = 1) },
                    icon = { Icon(Icons.Rounded.AutoStories, contentDescription = null) },
                    modifier = Modifier.testTag("voice_tab_dialogue_lab")
                )
            }

            when (selectedTab) {
                0 -> TranscribeTab(
                    context = context,
                    isRecording = isRecording && activeRecordTarget == "transcribe",
                    recordingElapsedSec = recordingElapsedSec,
                    recordingAmplitude = recordingAmplitude,
                    audioPath = transcriptAudioPath,
                    result = transcriptResult,
                    onToggleRecord = {
                        if (isRecording && activeRecordTarget == "transcribe") {
                            onStopRecordForTool("transcribe")
                        } else {
                            requestOrStartRecord("transcribe")
                        }
                    },
                    onUploadAudio = { audioPickerLauncher.launch("audio/*") },
                    onTranscribe = onTranscribeAudio,
                    onSendToStoryboard = onSendTranscriptToPrompt,
                    onSpeak = onSpeakText,
                    onCopied = { onShowToastMessage("ট্রান্সক্রিপ্ট কপি হয়েছে!") }
                )

                1 -> VoiceChatTab(
                    messages = voiceChatMessages,
                    isRecording = isRecording && activeRecordTarget == "chat",
                    recordingElapsedSec = recordingElapsedSec,
                    recordingAmplitude = recordingAmplitude,
                    isStreaming = isVoiceChatStreaming,
                    onToggleRecord = {
                        if (isRecording && activeRecordTarget == "chat") {
                            onStopRecordForTool("chat")
                        } else {
                            requestOrStartRecord("chat")
                        }
                    },
                    onSendText = onSendVoiceChatText,
                    onSpeak = onSpeakText,
                    onStopSpeaking = onStopSpeaking,
                    onClear = onClearVoiceChat
                )

                2 -> TranslateTab(
                    context = context,
                    isRecording = isRecording && activeRecordTarget == "translate",
                    recordingElapsedSec = recordingElapsedSec,
                    recordingAmplitude = recordingAmplitude,
                    translatedText = translatedText,
                    isTranslating = isTranslating,
                    onToggleRecord = { targetLang ->
                        if (isRecording && activeRecordTarget == "translate:$targetLang") {
                            onStopRecordForTool(activeRecordTarget)
                        } else {
                            requestOrStartRecord("translate:$targetLang")
                        }
                    },
                    isRecordingForTarget = { targetLang ->
                        isRecording && activeRecordTarget == "translate:$targetLang"
                    },
                    onTranslateText = onTranslateText,
                    onSpeak = onSpeakText,
                    onStopSpeaking = onStopSpeaking,
                    onCopied = { onShowToastMessage("অনুবাদ কপি হয়েছে!") }
                )

                3 -> {
                    var selectedSfx by remember { mutableStateOf(SfxPreset.VILLAGE_MORNING_BIRDS) }
                    var playingSfx by remember { mutableStateOf<SfxPreset?>(null) }
                    var sfxVolume by remember { mutableFloatStateOf(0.65f) }
                    var isDuckingPreview by remember { mutableStateOf(false) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BangladeshiSfxPanel(
                            selectedPreset = selectedSfx,
                            volume = sfxVolume,
                            playingPreset = playingSfx,
                            allowNoneOption = false,
                            headerTitle = tr("ডায়লগ ল্যাব ব্যাকগ্রাউন্ড ও SFX", "Dialogue Lab Ambience & SFX"),
                            onSelectPreset = { selectedSfx = it },
                            onPreviewPlay = { preset, vol ->
                                playingSfx = preset
                                val effective = if (isDuckingPreview && preset.isLoopingAmbience) vol * 0.28f else vol
                                sfxController.playSfx(preset, effective)
                            },
                            onPreviewStop = {
                                playingSfx = null
                                sfxController.stopSfx()
                            },
                            onVolumeChange = { vol ->
                                sfxVolume = vol
                                val effective = if (isDuckingPreview && playingSfx?.isLoopingAmbience == true) vol * 0.28f else vol
                                sfxController.updateSfxVolume(effective)
                            }
                        )
                        OutlinedButton(
                            onClick = {
                                isDuckingPreview = !isDuckingPreview
                                val cur = playingSfx
                                if (cur != null && cur != SfxPreset.NONE) {
                                    val effective = if (isDuckingPreview && cur.isLoopingAmbience) sfxVolume * 0.28f else sfxVolume
                                    sfxController.updateSfxVolume(effective)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("toggle_auto_duck_preview_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isDuckingPreview) {
                                    tr("সংলাপ অটো-ডাকিং প্রিভিউ: চালু (২৮%)", "Dialogue Ducking Test: ON (28%)")
                                } else {
                                    tr("সংলাপ অটো-ডাকিং প্রিভিউ পরীক্ষা করুন", "Test Dialogue Auto-Ducking (28%)")
                                }
                            )
                        }
                    }
                }

                else -> DialogueLabTab(
                    audioController = sfxController,
                    onSaveAsProject = onSaveDialogueLabProject,
                    onShowMessage = onShowToastMessage
                )
            }
        }
    }
}

@Composable
private fun TranscribeTab(
    context: Context,
    isRecording: Boolean,
    recordingElapsedSec: Int,
    recordingAmplitude: Float,
    audioPath: String?,
    result: DetailedTranscriptResult?,
    onToggleRecord: () -> Unit,
    onUploadAudio: () -> Unit,
    onTranscribe: (String) -> Unit,
    onSendToStoryboard: (String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onCopied: () -> Unit
) {
    var languageHint by remember { mutableStateOf("স্বয়ংক্রিয়") }
    val hints = listOf("স্বয়ংক্রিয়", "বাংলা", "English", "হিন্দি")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "অডিও থেকে সময়সহ লেখা তৈরি করুন",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    hints.forEach { hint ->
                        FilterChip(
                            selected = languageHint == hint,
                            onClick = { languageHint = hint },
                            label = { Text(hint) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioAmber.copy(alpha = 0.2f),
                                selectedLabelColor = StudioAmber
                            )
                        )
                    }
                }

                if (isRecording) {
                    RecordingIndicatorRow(recordingElapsedSec, recordingAmplitude, StudioAmber)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleRecord,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) StudioError else StudioAmber,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("transcribe_record_button")
                    ) {
                        Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRecording) "থামান" else "রেকর্ড", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onUploadAudio,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("transcribe_upload_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("আপলোড")
                    }
                }

                if (!audioPath.isNullOrBlank()) {
                    StudioPillBadge(text = "অডিও প্রস্তুত হয়েছে", color = StudioCyan)
                    Button(
                        onClick = { onTranscribe(languageHint) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("run_transcribe_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("AI দিয়ে ট্রান্সক্রাইব করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (result != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioPillBadge(text = "ভাষা: ${result.detectedLanguage}", color = StudioAmber)
                        Row {
                            IconButton(
                                onClick = { onSpeak(result.fullText, result.detectedLanguage) }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "শুনুন", tint = StudioCyan)
                            }
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "Transcript", result.fullText)
                                    onCopied()
                                },
                                modifier = Modifier.testTag("copy_transcript_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি", tint = StudioAmber)
                            }
                        }
                    }

                    Text(
                        text = result.fullText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (result.segments.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "সময়সহ অংশসমূহ",
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioCyan
                        )
                        result.segments.forEach { seg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "[${"%.1f".format(seg.startSec)}s - ${"%.1f".format(seg.endSec)}s] • ${seg.speaker}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioAmber
                                    )
                                    Text(
                                        text = seg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onSendToStoryboard(result.fullText) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("send_transcript_to_storyboard")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("এই লেখা দিয়ে স্টোরিবোর্ড বানান")
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceChatTab(
    messages: List<VoiceChatMessage>,
    isRecording: Boolean,
    recordingElapsedSec: Int,
    recordingAmplitude: Float,
    isStreaming: Boolean,
    onToggleRecord: () -> Unit,
    onSendText: (String, String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClear: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var preferredLanguage by remember { mutableStateOf("বাংলা") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("বাংলা", "English", "হিন্দি").forEach { lang ->
                    FilterChip(
                        selected = preferredLanguage == lang,
                        onClick = { preferredLanguage = lang },
                        label = { Text(lang) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioViolet.copy(alpha = 0.22f),
                            selectedLabelColor = StudioViolet
                        )
                    )
                }
            }
            if (messages.isNotEmpty()) {
                IconButton(onClick = {
                    onStopSpeaking()
                    onClear()
                }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "চ্যাট মুছুন", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StudioViolet.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "AI পরিচালকের সাথে সরাসরি কথা বলুন",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "মাইকে ট্যাপ করে আপনার গল্প, দৃশ্য বা চরিত্রের আইডিয়া বলুন—AI সঙ্গে সঙ্গে ভয়েসে ও লেখায় উত্তর দেবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isUser) StudioCyan.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (msg.isUser) StudioCyan.copy(alpha = 0.4f) else StudioViolet.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (msg.isUser) "আপনি" else "AI পরিচালক",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (msg.isUser) StudioCyan else StudioViolet
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = msg.text.ifBlank { "..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!msg.isUser && msg.text.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    IconButton(onClick = { onSpeak(msg.text, preferredLanguage) }) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "ভয়েসে শুনুন",
                                            tint = StudioViolet,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isRecording) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                RecordingIndicatorRow(recordingElapsedSec, recordingAmplitude, StudioViolet)
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onToggleRecord,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) StudioError else StudioViolet)
                        .testTag("voice_chat_mic_button")
                ) {
                    Icon(
                        if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecording) "ভয়েস পাঠান" else "কথা বলুন",
                        tint = Color.White
                    )
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("আইডিয়া লিখুন বা মাইকে বলুন...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_chat_input")
                )
                IconButton(
                    onClick = {
                        val txt = inputText.trim()
                        if (txt.isNotEmpty() && !isStreaming) {
                            inputText = ""
                            onSendText(txt, preferredLanguage)
                        }
                    },
                    enabled = inputText.isNotBlank() && !isStreaming,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_chat_send_button")
                ) {
                    if (isStreaming) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = StudioCyan)
                    } else {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "পাঠান",
                            tint = if (inputText.isNotBlank()) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslateTab(
    context: Context,
    isRecording: Boolean,
    recordingElapsedSec: Int,
    recordingAmplitude: Float,
    translatedText: String,
    isTranslating: Boolean,
    onToggleRecord: (String) -> Unit,
    isRecordingForTarget: (String) -> Boolean,
    onTranslateText: (String, String, String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onStopSpeaking: () -> Unit,
    onCopied: () -> Unit
) {
    var sourceLang by remember { mutableStateOf("বাংলা") }
    var targetLang by remember { mutableStateOf("English") }
    var sourceText by remember { mutableStateOf("") }
    val recHere = isRecording || isRecordingForTarget(targetLang)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Language pair selector
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("উৎস: $sourceLang", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                    IconButton(
                        onClick = {
                            val tmp = sourceLang
                            sourceLang = targetLang
                            targetLang = tmp
                        },
                        modifier = Modifier.testTag("swap_languages_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "ভাষা বদলান", tint = StudioAmber)
                    }
                    Text("লক্ষ্য: $targetLang", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                }

                Text("উৎস ভাষা বেছে নিন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SUPPORTED_LANGUAGES.forEach { lang ->
                        FilterChip(
                            selected = sourceLang == lang,
                            onClick = { sourceLang = lang },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioCyan.copy(alpha = 0.2f),
                                selectedLabelColor = StudioCyan
                            )
                        )
                    }
                }

                Text("লক্ষ্য ভাষা বেছে নিন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SUPPORTED_LANGUAGES.forEach { lang ->
                        FilterChip(
                            selected = targetLang == lang,
                            onClick = { targetLang = lang },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioAmber.copy(alpha = 0.2f),
                                selectedLabelColor = StudioAmber
                            )
                        )
                    }
                }
            }
        }

        // Input box & live speech button
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = sourceText,
                    onValueChange = { sourceText = it },
                    label = { Text("অনুবাদের জন্য কথা লিখুন") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("translate_source_input")
                )

                if (recHere) {
                    RecordingIndicatorRow(recordingElapsedSec, recordingAmplitude, StudioCyan)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onToggleRecord(targetLang) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (recHere) StudioError else StudioCyan,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("translate_mic_button")
                    ) {
                        Icon(if (recHere) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (recHere) "অনুবাদ করুন" else "বলুন", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { onTranslateText(sourceText, sourceLang, targetLang) },
                        enabled = sourceText.isNotBlank() && !isTranslating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioAmber,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("translate_text_button")
                    ) {
                        if (isTranslating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        } else {
                            Icon(Icons.Rounded.Translate, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("অনুবাদ", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Translated output
        if (translatedText.isNotBlank() || isTranslating) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioAmber.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioPillBadge(text = "অনূদিত ($targetLang)", color = StudioAmber)
                        Row {
                            IconButton(onClick = { onSpeak(translatedText, targetLang) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "অনুবাদ শুনুন", tint = StudioAmber)
                            }
                            IconButton(onClick = onStopSpeaking) {
                                Icon(Icons.Rounded.Stop, contentDescription = "থামান", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "Translation", translatedText)
                                    onCopied()
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি", tint = StudioCyan)
                            }
                        }
                    }
                    Text(
                        text = translatedText.ifBlank { "অনুবাদ হচ্ছে..." },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordingIndicatorRow(
    elapsedSec: Int,
    amplitude: Float,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(StudioError)
            )
            Text(
                text = "রেকর্ডিং চলছে... ${elapsedSec} সে.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 6) {
                    val h = (6f + 16f * amplitude * ((i % 3) + 1) / 3f).dp
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(h)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color)
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
