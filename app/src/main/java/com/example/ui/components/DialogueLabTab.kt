package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.core.content.ContextCompat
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppLanguage
import com.example.core.VoiceAgeProfile
import com.example.core.localizedLabel
import com.example.core.tr
import com.example.data.ai.BanglaScriptParser
import com.example.data.ai.BangladeshiScriptWizard
import com.example.data.local.DialogueLabLine
import com.example.data.local.DialogueLabStore
import com.example.data.model.BackgroundTheme
import com.example.data.model.SfxPreset
import com.example.data.model.StudioStarterCast
import com.example.data.model.VoiceEffect
import com.example.media.AudioController
import java.io.File
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.launch

private val SCRIPT_TOPIC_CHIPS = listOf(
    "বর্ষায় গ্রামের সকাল",
    "ঢাকার জ্যাম ও কলেজ জীবন",
    "দাদির রূপকথা",
    "স্কুলে প্রথম দিন"
)

private val BD_SCENES_QUICK = listOf(
    BackgroundTheme.KUREGHOR,
    BackgroundTheme.VILLAGE_HOMESTEAD,
    BackgroundTheme.GREEN_FIELD,
    BackgroundTheme.RIVER_GHAT,
    BackgroundTheme.VILLAGE_ROAD,
    BackgroundTheme.DHAKA_STREET,
    BackgroundTheme.URBAN_APARTMENT,
    BackgroundTheme.BANGLADESH_SCHOOL,
    BackgroundTheme.COLLEGE_CAMPUS,
    BackgroundTheme.TEA_STALL,
    BackgroundTheme.BAZAR_LANE,
    BackgroundTheme.CLASSROOM,
    BackgroundTheme.POHELA_BOISHAKH,
    BackgroundTheme.EID_FESTIVAL,
    BackgroundTheme.MONSOON_RAIN,
    BackgroundTheme.WINTER_MORNING
)

private val LAB_SFX_OPTIONS = listOf(
    SfxPreset.NONE,
    SfxPreset.VILLAGE_MORNING_BIRDS,
    SfxPreset.CRICKETS,
    SfxPreset.RIVER_WAVES,
    SfxPreset.TIN_ROOF_RAIN,
    SfxPreset.FAN_CLOCK,
    SfxPreset.KITCHEN_AMBIENCE,
    SfxPreset.TEA_CUP,
    SfxPreset.DOOR_KNOCK,
    SfxPreset.DHAKA_TRAFFIC,
    SfxPreset.HAT_BAZAR,
    SfxPreset.RICKSHAW_BELL,
    SfxPreset.CAR_HORN,
    SfxPreset.TRAIN_WHISTLE,
    SfxPreset.CAMPUS_AMBIENCE,
    SfxPreset.SCHOOL_BELL,
    SfxPreset.APPLAUSE
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogueLabTab(
    audioController: AudioController,
    onSaveAsProject: (
        title: String,
        lines: List<DialogueLabLine>,
        ambiencePreset: SfxPreset,
        openingSfxPreset: SfxPreset,
        ambienceVolume: Float,
        openingSfxVolume: Float
    ) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var projectTitle by remember { mutableStateOf("গ্রামের সকাল থেকে স্কুল") }
    var wizardTopic by remember { mutableStateOf("বর্ষায় গ্রামের সকাল") }
    var isGenerating by remember { mutableStateOf(false) }
    var wizardError by remember { mutableStateOf<String?>(null) }
    var showPasteScript by remember { mutableStateOf(false) }
    var pastedScriptText by remember { mutableStateOf("") }

    var openingSfx by remember { mutableStateOf(SfxPreset.VILLAGE_MORNING_BIRDS) }
    var globalAmbience by remember { mutableStateOf(SfxPreset.VILLAGE_MORNING_BIRDS) }
    var ambienceVolume by remember { mutableFloatStateOf(0.45f) }
    var openingVolume by remember { mutableFloatStateOf(0.65f) }

    var lines by remember { mutableStateOf(DialogueLabStore.loadDraftLines(context)) }
    var customSounds by remember { mutableStateOf(DialogueLabStore.getCustomSounds(context)) }
    var customChars by remember { mutableStateOf(DialogueLabStore.getCustomCharacters(context)) }

    var playingLineId by remember { mutableStateOf<String?>(null) }
    var playingCustomSoundId by remember { mutableStateOf<String?>(null) }
    var recordingLineId by remember { mutableStateOf<String?>(null) }
    var pendingRecordLineId by remember { mutableStateOf<String?>(null) }

    val startLineRecording: (String) -> Unit = { lineId ->
        audioController.stopSpeaking()
        audioController.stopVoice()
        audioController.stopSfx()
        playingLineId = null
        val file = audioController.startRecording()
        if (file != null) {
            recordingLineId = lineId
            onShowMessage("নিজের কণ্ঠে ডাবিং রেকর্ড হচ্ছে... শেষ হলে Stop চাপুন।")
        } else {
            onShowMessage("মাইক্রোফোন চালু করা যায়নি।")
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val targetId = pendingRecordLineId
        pendingRecordLineId = null
        if (granted && targetId != null) {
            startLineRecording(targetId)
        } else if (!granted) {
            onShowMessage("ডাবিংয়ের জন্য মাইক্রোফোন অনুমতি প্রয়োজন।")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (recordingLineId != null) {
                audioController.stopRecording()
            }
            audioController.stopVoice()
        }
    }

    val allCast = remember(customChars) {
        StudioStarterCast.bangladeshiFamily + customChars.map { it.toBibleEntry() }
    }

    LaunchedEffect(lines) {
        DialogueLabStore.saveDraftLines(context, lines)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. One-Tap Bangladeshi Story AI Script Wizard
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioViolet.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.42f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            tr("১-ট্যাপ AI বাংলাদেশি গল্প উইজার্ড", "1-Tap Bangladeshi Story AI Wizard"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            tr("বিষয় লিখলেই সংলাপ, দৃশ্য ও ব্যাকগ্রাউন্ড SFX অটো-সিলেক্ট হবে", "Auto-generates script, scenes & SFX"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SCRIPT_TOPIC_CHIPS.forEach { topic ->
                        FilterChip(
                            selected = wizardTopic == topic,
                            onClick = { wizardTopic = topic },
                            label = { Text(topic) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioViolet.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = wizardTopic,
                    onValueChange = { wizardTopic = it },
                    label = { Text(tr("গল্পের বিষয় লিখুন", "Story topic")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wizard_topic_input")
                )
                if (wizardError != null) {
                    Text(wizardError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = StudioError)
                }
                Button(
                    onClick = {
                        val clean = wizardTopic.trim()
                        if (clean.isBlank() || isGenerating) return@Button
                        isGenerating = true
                        wizardError = null
                        scope.launch {
                            runCatching {
                                BangladeshiScriptWizard.generateScript(clean, allCast)
                            }.onSuccess { result ->
                                projectTitle = result.title
                                openingSfx = result.openingSfx
                                globalAmbience = result.ambience
                                lines = result.lines
                                isGenerating = false
                                onShowMessage("\"${result.title}\" স্ক্রিপ্ট ও SFX তৈরি হয়েছে!")
                            }.onFailure { err ->
                                isGenerating = false
                                wizardError = "AI স্ক্রিপ্ট ব্যর্থ: ${err.message ?: "নেটওয়ার্ক বা App Check যাচাই করুন"}"
                            }
                        }
                    },
                    enabled = wizardTopic.isNotBlank() && !isGenerating,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("run_bangladeshi_wizard_btn")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("গল্প তৈরি হচ্ছে...", "Generating..."))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("AI দিয়ে পুরো নাটক তৈরি করুন", "Generate Full Script with AI"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 1.5 Paste-to-Timeline Offline Script Parser
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showPasteScript = !showPasteScript },
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("toggle_paste_script_btn")
                ) {
                    Text(
                        tr(
                            if (showPasteScript) "স্ক্রিপ্ট পেস্ট বক্স বন্ধ করুন" else "WhatsApp/নোট থেকে বাংলা স্ক্রিপ্ট পেস্ট করুন",
                            if (showPasteScript) "Hide Paste Script" else "Paste Script → Auto Scenes"
                        ),
                        color = StudioAmber,
                        maxLines = 1
                    )
                }
                if (showPasteScript) {
                    OutlinedTextField(
                        value = pastedScriptText,
                        onValueChange = { pastedScriptText = it },
                        label = { Text(tr("উদাহরণ:\nমা: রাফি, তাড়াতাড়ি ওঠো!\nভাই: রিকশা নিয়ে বের হচ্ছি।", "Speaker: Dialogue")) },
                        minLines = 3,
                        maxLines = 7,
                        modifier = Modifier.fillMaxWidth().testTag("paste_script_input")
                    )
                    Button(
                        onClick = {
                            val scenes = BanglaScriptParser.parseToScenes(pastedScriptText, allCast)
                            if (scenes.isEmpty()) {
                                onShowMessage("অন্তত এক লাইন সংলাপ পেস্ট করুন।")
                            } else {
                                lines = scenes.map { sc ->
                                    val firstChar = sc.characters.firstOrNull()
                                    val castMatch = allCast.firstOrNull { it.name == sc.speakerName }
                                    val customMatch = customChars.firstOrNull { it.id == castMatch?.id }
                                    DialogueLabLine(
                                        speakerId = castMatch?.id ?: allCast.first().id,
                                        speakerName = sc.speakerName.ifBlank { firstChar?.name ?: "চরিত্র" },
                                        text = sc.dialogue.ifBlank { sc.narration },
                                        backgroundTheme = sc.backgroundTheme,
                                        sfxPreset = sc.sfxPreset,
                                        emotion = sc.emotion,
                                        ageProfile = customMatch?.ageProfile ?: VoiceAgeProfile.ADULT,
                                        pitch = customMatch?.pitch ?: 1.0f,
                                        speechRate = customMatch?.speechRate ?: 0.95f,
                                        durationSec = sc.durationSec
                                    )
                                }
                                showPasteScript = false
                                onShowMessage("${lines.size}টি সংলাপ, দৃশ্য ও SFX স্বয়ংক্রিয়ভাবে তৈরি হয়েছে!")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_pasted_script_btn")
                    ) {
                        Text(tr("পেস্ট করা গল্প থেকে লাইন ও দৃশ্য বানান", "Parse Script to Scenes"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Project Settings & Save as Project (preserves Ambience + Opening SFX + Per-line scenes)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = projectTitle,
                    onValueChange = { projectTitle = it.take(48) },
                    label = { Text(tr("প্রজেক্টের শিরোনাম", "Project Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialogue_lab_title_input")
                )

                Text(tr("Opening SFX (শুরুর শব্দ)", "Opening SFX"), style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LAB_SFX_OPTIONS.forEach { preset ->
                        FilterChip(
                            selected = openingSfx == preset,
                            onClick = { openingSfx = preset },
                            label = { Text(preset.localizedLabel(lang)) }
                        )
                    }
                }

                Text(tr("Global Ambience (মূল ব্যাকগ্রাউন্ড পরিবেশ)", "Global Ambience"), style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LAB_SFX_OPTIONS.filter { it == SfxPreset.NONE || it.isLoopingAmbience }.forEach { preset ->
                        FilterChip(
                            selected = globalAmbience == preset,
                            onClick = { globalAmbience = preset },
                            label = { Text(preset.localizedLabel(lang)) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        tr("ব্যাকগ্রাউন্ড ভলিউম: ${(ambienceVolume * 100).toInt()}%", "Ambience: ${(ambienceVolume * 100).toInt()}%"),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.width(125.dp)
                    )
                    Slider(
                        value = ambienceVolume,
                        onValueChange = {
                            ambienceVolume = it
                            audioController.updateSfxVolume(it)
                        },
                        valueRange = 0.10f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan),
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        if (lines.isEmpty()) {
                            onShowMessage("অন্তত একটি সংলাপ লাইন যোগ করুন।")
                            return@Button
                        }
                        audioController.stopSfx()
                        audioController.stopSpeaking()
                        playingLineId = null
                        onSaveAsProject(
                            projectTitle.trim().ifBlank { "বাংলা নাটক" },
                            lines,
                            globalAmbience,
                            openingSfx,
                            ambienceVolume,
                            openingVolume
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_dialogue_lab_project_btn")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Ambience ও SFX সহ Save as Project", "Save as Project (with SFX)"), fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. Per-Line Script Editor (Scene + SFX + Character + Voice Tuning per line)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                tr("লাইনভিত্তিক সংলাপ, দৃশ্য ও SFX (${lines.size})", "Per-line Dialogue, Scene & SFX (${lines.size})"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = {
                    val last = lines.lastOrNull()
                    val defaultChar = allCast.firstOrNull { it.id != last?.speakerId } ?: allCast.first()
                    lines = lines + DialogueLabLine(
                        speakerId = defaultChar.id,
                        speakerName = defaultChar.name,
                        text = "",
                        backgroundTheme = last?.backgroundTheme ?: BackgroundTheme.VILLAGE_HOMESTEAD,
                        sfxPreset = last?.sfxPreset ?: SfxPreset.NONE,
                        ageProfile = VoiceAgeProfile.ADULT
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("add_dialogue_line_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(tr("লাইন", "Add"))
            }
        }

        lines.forEachIndexed { idx, line ->
            val isPlaying = playingLineId == line.id
            val selectedCustomSound = customSounds.firstOrNull { it.id == line.customSfxId }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (isPlaying) StudioSuccess else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        StudioPillBadge(text = tr("লাইন ${idx + 1}", "Line ${idx + 1}"), color = StudioAmber)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            line.speakerName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        IconButton(
                            onClick = {
                                if (isPlaying) {
                                    audioController.stopSpeaking()
                                    audioController.stopVoice()
                                    audioController.stopSfx()
                                    playingLineId = null
                                } else {
                                    if (recordingLineId != null) {
                                        audioController.stopRecording()
                                        recordingLineId = null
                                    }
                                    playingLineId = line.id
                                    playingCustomSoundId = null
                                    val duckedVol = (ambienceVolume * 0.30f).coerceAtLeast(0.10f)
                                    if (selectedCustomSound != null) {
                                        audioController.playCustomAudioPath(selectedCustomSound.filePath, duckedVol, loop = true)
                                    } else if (line.sfxPreset != SfxPreset.NONE) {
                                        audioController.playSfx(line.sfxPreset, duckedVol)
                                    } else if (globalAmbience != SfxPreset.NONE) {
                                        audioController.playSfx(globalAmbience, duckedVol)
                                    }
                                    val dubFile = line.voiceAudioPath?.let { File(it) }?.takeIf { it.exists() }
                                    if (dubFile != null) {
                                        audioController.playVoiceWithEffect(
                                            pathOrUri = dubFile.absolutePath,
                                            effect = line.voiceEffect,
                                            volume = 1.0f,
                                            onComplete = {
                                                playingLineId = null
                                                audioController.stopSfx()
                                            }
                                        )
                                    } else {
                                        audioController.speakTextWithTuning(
                                            text = line.text.ifBlank { "সংলাপটি লিখুন" },
                                            languageLabel = "বাংলা",
                                            ageProfile = line.ageProfile,
                                            pitch = line.pitch,
                                            speechRate = line.speechRate,
                                            applyBanglaPack = true,
                                            onComplete = {
                                                playingLineId = null
                                                audioController.stopSfx()
                                            }
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("preview_dialogue_line_$idx")
                        ) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "থামান" else "সংলাপ ও SFX শুনুন",
                                tint = if (isPlaying) StudioError else StudioSuccess
                            )
                        }
                        if (lines.size > 1) {
                            IconButton(onClick = {
                                if (isPlaying) {
                                    audioController.stopSpeaking()
                                    audioController.stopSfx()
                                    playingLineId = null
                                }
                                lines = lines.filterNot { it.id == line.id }
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "লাইন মুছুন", tint = StudioError)
                            }
                        }
                    }

                    // Speaker selector
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allCast.forEach { member ->
                            val isCustom = customChars.any { it.id == member.id }
                            FilterChip(
                                selected = line.speakerId == member.id,
                                onClick = {
                                    val customMatch = customChars.firstOrNull { it.id == member.id }
                                    lines = lines.map {
                                        if (it.id == line.id) it.copy(
                                            speakerId = member.id,
                                            speakerName = member.name,
                                            ageProfile = customMatch?.ageProfile ?: it.ageProfile,
                                            pitch = customMatch?.pitch ?: it.pitch,
                                            speechRate = customMatch?.speechRate ?: it.speechRate
                                        ) else it
                                    }
                                },
                                label = { Text(if (isCustom) "★ ${member.name}" else member.name, maxLines = 1) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = line.text,
                        onValueChange = { txt ->
                            lines = lines.map { if (it.id == line.id) it.copy(text = txt) else it }
                        },
                        label = { Text(tr("সংলাপ লিখুন", "Dialogue text")) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("dialogue_line_input_$idx")
                    )

                    // Per-line Scene switcher
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Landscape, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(16.dp))
                        Text(tr("দৃশ্য:", "Scene:"), style = MaterialTheme.typography.labelSmall, color = StudioSuccess)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BD_SCENES_QUICK.forEach { bg ->
                            FilterChip(
                                selected = line.backgroundTheme == bg,
                                onClick = {
                                    lines = lines.map { if (it.id == line.id) it.copy(backgroundTheme = bg) else it }
                                },
                                label = { Text(bg.localizedLabel(lang), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioSuccess.copy(alpha = 0.2f),
                                    selectedLabelColor = StudioSuccess
                                )
                            )
                        }
                    }

                    // Per-line SFX + Custom imported sound switcher
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                        Text(tr("এই লাইনের SFX:", "Line SFX:"), style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customSounds.forEach { cs ->
                            FilterChip(
                                selected = line.customSfxId == cs.id,
                                onClick = {
                                    lines = lines.map {
                                        if (it.id == line.id) it.copy(customSfxId = cs.id, sfxPreset = SfxPreset.NONE) else it
                                    }
                                },
                                label = { Text("♪ ${cs.name}", maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioViolet.copy(alpha = 0.22f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        LAB_SFX_OPTIONS.forEach { sfx ->
                            FilterChip(
                                selected = line.customSfxId == null && line.sfxPreset == sfx,
                                onClick = {
                                    lines = lines.map {
                                        if (it.id == line.id) it.copy(sfxPreset = sfx, customSfxId = null) else it
                                    }
                                },
                                label = { Text(sfx.localizedLabel(lang), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioAmber.copy(alpha = 0.22f),
                                    selectedLabelColor = StudioAmber
                                )
                            )
                        }
                    }

                    // Voice age / pitch / rate clarity tuning chips
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VoiceAgeProfile.entries.forEach { ap ->
                            FilterChip(
                                selected = line.ageProfile == ap,
                                onClick = {
                                    lines = lines.map {
                                        if (it.id == line.id) it.copy(
                                            ageProfile = ap,
                                            pitch = ap.defaultPitch,
                                            speechRate = ap.defaultRate
                                        ) else it
                                    }
                                },
                                label = { Text(tr(ap.labelBn, ap.labelEn)) }
                            )
                        }
                        Text(
                            "P:${"%.2f".format(line.pitch)} R:${"%.2f".format(line.speechRate)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Per-line Self-Dubbing (real mic recording) & Voice Effect DSP chips
                    val isRecordingThisLine = recordingLineId == line.id
                    val hasDub = !line.voiceAudioPath.isNullOrBlank() && File(line.voiceAudioPath).exists()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isRecordingThisLine) {
                                    val recorded = audioController.stopRecording()
                                    recordingLineId = null
                                    if (recorded != null) {
                                        val dubDir = File(context.filesDir, "dialogue_dubs").apply { mkdirs() }
                                        val dest = File(dubDir, "dub_${System.currentTimeMillis()}.m4a")
                                        runCatching {
                                            recorded.copyTo(dest, overwrite = true)
                                            recorded.delete()
                                        }
                                        val savedPath = if (dest.exists()) dest.absolutePath else recorded.absolutePath
                                        val dur = audioController.getAudioDurationSec(savedPath).coerceIn(2.5, 14.0)
                                        lines = lines.map {
                                            if (it.id == line.id) it.copy(voiceAudioPath = savedPath, durationSec = dur) else it
                                        }
                                        onShowMessage("নিজের কণ্ঠ ডাবিং সেভ হয়েছে (${"%.1f".format(dur)}s)!")
                                    } else {
                                        onShowMessage("কোনো অডিও রেকর্ড হয়নি।")
                                    }
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        startLineRecording(line.id)
                                    } else {
                                        pendingRecordLineId = line.id
                                        recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, if (isRecordingThisLine) StudioError else StudioCyan),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isRecordingThisLine) StudioError else StudioCyan
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("record_dub_line_$idx")
                        ) {
                            Icon(
                                if (isRecordingThisLine) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (isRecordingThisLine) "রেকর্ডিং থামান" else "নিজের কণ্ঠ রেকর্ড করুন",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when {
                                    isRecordingThisLine -> tr("রেকর্ড থামান", "Stop Rec")
                                    hasDub -> tr("আবার ডাব করুন", "Re-dub")
                                    else -> tr("নিজের কণ্ঠে ডাবিং", "Record Dub")
                                }
                            )
                        }
                        if (hasDub) {
                            StudioPillBadge(text = tr("ডাবিং যুক্ত", "Dubbed"), color = StudioSuccess)
                            IconButton(
                                onClick = {
                                    lines = lines.map {
                                        if (it.id == line.id) it.copy(voiceAudioPath = null) else it
                                    }
                                    onShowMessage("ডাবিং মুছে ফেলা হয়েছে।")
                                },
                                modifier = Modifier.testTag("clear_dub_line_$idx")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "ডাবিং মুছুন", tint = StudioError)
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(16.dp))
                        Text(tr("ভয়েস ইফেক্ট:", "Voice Effect:"), style = MaterialTheme.typography.labelSmall, color = StudioViolet)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceEffect.entries.forEach { fx ->
                            FilterChip(
                                selected = line.voiceEffect == fx,
                                onClick = {
                                    lines = lines.map { if (it.id == line.id) it.copy(voiceEffect = fx) else it }
                                },
                                label = { Text(fx.localizedLabel(lang), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioViolet.copy(alpha = 0.24f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // 4. Custom Sound Library (MP3/WAV/M4A Import)
        CustomSoundLibraryCard(
            customSounds = customSounds,
            playingSoundId = playingCustomSoundId,
            audioController = audioController,
            onSoundsChanged = { customSounds = it },
            onPlayingChanged = { playingCustomSoundId = it },
            onMessage = onShowMessage
        )

        // 5. Custom Character Builder
        CustomCharacterBuilderCard(
            customCharacters = customChars,
            onCharactersChanged = { customChars = it },
            onPreviewVoice = { ch ->
                audioController.speakTextWithTuning(
                    text = "নমস্কার! আমি ${ch.name}, আপনার গল্পের ${ch.role}।",
                    languageLabel = "বাংলা",
                    ageProfile = ch.ageProfile,
                    pitch = ch.pitch,
                    speechRate = ch.speechRate,
                    applyBanglaPack = true
                )
            },
            onMessage = onShowMessage
        )

        // 6. Bangla Pronunciation Preset Pack & Clarity
        BanglaPronunciationPackCard(
            onPreviewNormalized = { sample ->
                audioController.speakTextWithTuning(
                    text = sample,
                    languageLabel = "বাংলা",
                    ageProfile = VoiceAgeProfile.ADULT,
                    pitch = 1.0f,
                    speechRate = 0.94f,
                    applyBanglaPack = true
                )
            },
            onMessage = onShowMessage
        )

        Spacer(Modifier.height(20.dp))
    }
}
