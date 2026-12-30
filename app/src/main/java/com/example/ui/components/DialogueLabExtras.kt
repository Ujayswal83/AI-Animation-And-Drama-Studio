package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BanglaPronunciationHelper
import com.example.core.PronunciationRule
import com.example.core.VoiceAgeProfile
import com.example.core.tr
import com.example.data.local.CustomSoundItem
import com.example.data.local.CustomVoiceCharacter
import com.example.data.local.DialogueLabStore
import com.example.data.model.AccessoryStyle
import com.example.data.model.ClothingStyle
import com.example.data.model.HairStyle
import com.example.media.AudioController
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet

private val CHARACTER_SWATCHES = listOf(
    "#DC2626", "#047857", "#0284C7", "#DB2777", "#D97706", "#7C3AED", "#0F766E"
)

private val QUICK_ROLE_PRESETS = listOf(
    "চাচা" to VoiceAgeProfile.ADULT,
    "ফুপু" to VoiceAgeProfile.ADULT,
    "বন্ধু" to VoiceAgeProfile.YOUTH,
    "দোকানদার" to VoiceAgeProfile.ADULT,
    "হকার" to VoiceAgeProfile.YOUTH
)

@Composable
fun CustomSoundLibraryCard(
    customSounds: List<CustomSoundItem>,
    playingSoundId: String?,
    audioController: AudioController,
    onSoundsChanged: (List<CustomSoundItem>) -> Unit,
    onPlayingChanged: (String?) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var labelInput by remember { mutableStateOf("") }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = DialogueLabStore.importAudioToLibrary(context, uri, labelInput.ifBlank { null })
            if (saved != null) {
                labelInput = ""
                onSoundsChanged(DialogueLabStore.getCustomSounds(context))
                onMessage("\"${saved.name}\" সাউন্ড লাইব্রেরিতে যুক্ত হয়েছে!")
            } else {
                onMessage("অডিও ফাইল ইমপোর্ট করা যায়নি। MP3/WAV/M4A নির্বাচন করুন।")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("toggle_custom_sound_library"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = StudioAmber)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("নিজস্ব অডিও / SFX লাইব্রেরি (${customSounds.size})", "Custom Sound Library (${customSounds.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("ফোন থেকে MP3/WAV/M4A ইমপোর্ট করে স্থায়ীভাবে ব্যবহার করুন", "Import MP3/WAV/M4A for permanent reuse"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "সংকুচিত করুন" else "বিস্তারিত",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it.take(36) },
                        label = { Text(tr("শব্দের নাম (ঐচ্ছিক, যেমন: আসল পাখির ডাক)", "Sound name (optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_sound_name_input")
                    )
                    Button(
                        onClick = { audioPicker.launch("audio/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("import_custom_sound_btn")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("ফোন থেকে MP3 / WAV ইমপোর্ট করুন", "Import MP3 / WAV"), fontWeight = FontWeight.Bold)
                    }

                    if (customSounds.isEmpty()) {
                        Text(
                            tr("এখনো কোনো নিজস্ব শব্দ যুক্ত করা হয়নি।", "No custom sounds imported yet."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        customSounds.forEach { item ->
                            val isPlaying = playingSoundId == item.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (isPlaying) {
                                                audioController.stopSfx()
                                                onPlayingChanged(null)
                                            } else {
                                                audioController.playCustomAudioPath(item.filePath, 0.7f, loop = item.isLooping)
                                                onPlayingChanged(item.id)
                                            }
                                        },
                                        modifier = Modifier.testTag("preview_custom_sound_${item.id}")
                                    ) {
                                        Icon(
                                            if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlaying) "থামান" else "শুনুন",
                                            tint = if (isPlaying) StudioError else StudioCyan
                                        )
                                    }
                                    Text(
                                        item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1
                                    )
                                    IconButton(
                                        onClick = {
                                            if (isPlaying) {
                                                audioController.stopSfx()
                                                onPlayingChanged(null)
                                            }
                                            onSoundsChanged(DialogueLabStore.deleteCustomSound(context, item.id))
                                            onMessage("\"${item.name}\" মুছে ফেলা হয়েছে।")
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "মুছুন", tint = StudioError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomCharacterBuilderCard(
    customCharacters: List<CustomVoiceCharacter>,
    onCharactersChanged: (List<CustomVoiceCharacter>) -> Unit,
    onPreviewVoice: (CustomVoiceCharacter) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("চাচা") }
    var ageProfile by remember { mutableStateOf(VoiceAgeProfile.ADULT) }
    var pitch by remember { mutableFloatStateOf(VoiceAgeProfile.ADULT.defaultPitch) }
    var rate by remember { mutableFloatStateOf(VoiceAgeProfile.ADULT.defaultRate) }
    var clothing by remember { mutableStateOf(ClothingStyle.PANJABI) }
    var hair by remember { mutableStateOf(HairStyle.SHORT) }
    var colorHex by remember { mutableStateOf(CHARACTER_SWATCHES[1]) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("toggle_custom_char_builder"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = StudioViolet)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("কাস্টম চরিত্র তৈরি (${customCharacters.size})", "Custom Characters (${customCharacters.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("চাচা, ফুপু, বন্ধু, দোকানদার, হকার ইত্যাদি সেভ করুন", "Create & save custom voice characters"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "সংকুচিত করুন" else "বিস্তারিত",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("দ্রুত ধরন বেছে নিন:", "Quick role:"), style = MaterialTheme.typography.labelSmall, color = StudioViolet)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        QUICK_ROLE_PRESETS.forEach { (r, a) ->
                            FilterChip(
                                selected = role == r,
                                onClick = {
                                    role = r
                                    if (name.isBlank()) name = r
                                    ageProfile = a
                                    pitch = a.defaultPitch
                                    rate = a.defaultRate
                                },
                                label = { Text(r) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(28) },
                            label = { Text(tr("নাম (যেমন: রহিম চাচা)", "Name")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("custom_char_name_input")
                        )
                        OutlinedTextField(
                            value = role,
                            onValueChange = { role = it.take(22) },
                            label = { Text(tr("পরিচয়", "Role")) },
                            singleLine = true,
                            modifier = Modifier.weight(0.85f).testTag("custom_char_role_input")
                        )
                    }

                    Text(tr("বয়স ও কণ্ঠের ধরন", "Voice age profile"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceAgeProfile.entries.forEach { ap ->
                            FilterChip(
                                selected = ageProfile == ap,
                                onClick = {
                                    ageProfile = ap
                                    pitch = ap.defaultPitch
                                    rate = ap.defaultRate
                                },
                                label = { Text(tr(ap.labelBn, ap.labelEn)) }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("পিচ: ${"%.2f".format(pitch)}", "Pitch: ${"%.2f".format(pitch)}"), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(88.dp))
                        Slider(
                            value = pitch,
                            onValueChange = { pitch = it },
                            valueRange = 0.65f..1.50f,
                            colors = SliderDefaults.colors(thumbColor = StudioViolet, activeTrackColor = StudioViolet),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("গতি: ${"%.2f".format(rate)}", "Rate: ${"%.2f".format(rate)}"), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(88.dp))
                        Slider(
                            value = rate,
                            onValueChange = { rate = it },
                            valueRange = 0.65f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClothingStyle.entries.take(5).forEach { cl ->
                            FilterChip(
                                selected = clothing == cl,
                                onClick = { clothing = cl },
                                label = { Text(cl.labelBn) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("রং:", "Color:"), style = MaterialTheme.typography.labelSmall)
                        CHARACTER_SWATCHES.forEach { hex ->
                            val selected = colorHex == hex
                            val c = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(StudioCyan)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .clickable { colorHex = hex }
                                    .padding(2.dp)
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .align(Alignment.Center)
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val draft = CustomVoiceCharacter(
                                    name = name.ifBlank { role },
                                    role = role.ifBlank { "চরিত্র" },
                                    ageProfile = ageProfile,
                                    pitch = pitch,
                                    speechRate = rate,
                                    colorHex = colorHex,
                                    clothingStyle = clothing,
                                    hairStyle = hair,
                                    accessory = if (ageProfile == VoiceAgeProfile.ELDER) AccessoryStyle.GLASSES else AccessoryStyle.NONE
                                )
                                onPreviewVoice(draft)
                            },
                            modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(tr("কণ্ঠ শুনুন", "Preview"))
                        }
                        Button(
                            onClick = {
                                val cleanName = name.trim()
                                if (cleanName.isBlank()) {
                                    onMessage("অনুগ্রহ করে চরিত্রের নাম লিখুন।")
                                    return@Button
                                }
                                val entry = CustomVoiceCharacter(
                                    name = cleanName,
                                    role = role.trim().ifBlank { "চরিত্র" },
                                    ageProfile = ageProfile,
                                    pitch = pitch,
                                    speechRate = rate,
                                    colorHex = colorHex,
                                    clothingStyle = clothing,
                                    hairStyle = hair,
                                    accessory = if (ageProfile == VoiceAgeProfile.ELDER) AccessoryStyle.GLASSES else AccessoryStyle.NONE
                                )
                                onCharactersChanged(DialogueLabStore.addOrUpdateCustomCharacter(context, entry))
                                name = ""
                                onMessage("\"$cleanName\" চরিত্র সেভ হয়েছে!")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                            modifier = Modifier.weight(1.1f).heightIn(min = 48.dp).testTag("save_custom_char_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(tr("চরিত্র সেভ করুন", "Save Character"))
                        }
                    }

                    if (customCharacters.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        customCharacters.forEach { ch ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val dotColor = runCatching { Color(android.graphics.Color.parseColor(ch.colorHex)) }.getOrDefault(StudioViolet)
                                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(dotColor))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ch.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${ch.role} • ${ch.ageProfile.labelBn} • পিচ ${"%.2f".format(ch.pitch)} • গতি ${"%.2f".format(ch.speechRate)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onPreviewVoice(ch) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "শুনুন", tint = StudioCyan)
                                    }
                                    IconButton(onClick = {
                                        onCharactersChanged(DialogueLabStore.deleteCustomCharacter(context, ch.id))
                                        onMessage("\"${ch.name}\" মুছে ফেলা হয়েছে।")
                                    }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "মুছুন", tint = StudioError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BanglaPronunciationPackCard(
    onPreviewNormalized: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var enabled by remember { mutableStateOf(BanglaPronunciationHelper.isPackEnabled(context)) }
    var customRules by remember { mutableStateOf(BanglaPronunciationHelper.getCustomRules(context)) }
    var srcWord by remember { mutableStateOf("") }
    var spokenWord by remember { mutableStateOf("") }
    var sampleText by remember { mutableStateOf("৳৫০০ নিয়ে ২৫/১২/২০২৬ তাং ড. করিম বিশ্ববিদ্যালয়ে বিজ্ঞান পড়াবেন।") }
    val normalizedPreview = remember(sampleText, enabled, customRules) {
        if (enabled) BanglaPronunciationHelper.normalizeForTts(sampleText, context) else sampleText
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("toggle_pronunciation_pack_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = StudioSuccess)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("বাংলা উচ্চারণ প্রিসেট প্যাক ও স্পষ্টতা", "Bangla Pronunciation Pack"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("যুক্তাক্ষর, সংখ্যা, তারিখ, টাকা (৳) ও সংক্ষেপণ স্বয়ংক্রিয় ঠিক করে", "Auto-fixes conjuncts, digits, dates & Taka"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = {
                        enabled = it
                        BanglaPronunciationHelper.setPackEnabled(context, it)
                        onMessage(if (it) "বাংলা উচ্চারণ প্যাক চালু হয়েছে।" else "বাংলা উচ্চারণ প্যাক বন্ধ হয়েছে।")
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = StudioSuccess),
                    modifier = Modifier.testTag("pronunciation_pack_switch")
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sampleText,
                        onValueChange = { sampleText = it },
                        label = { Text(tr("উদাহরণ বাক্য পরীক্ষা করুন", "Test sample sentence")) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSuccess.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("TTS উচ্চারণ আউটপুট:", "TTS Spoken Output:"), style = MaterialTheme.typography.labelSmall, color = StudioSuccess)
                            Text(normalizedPreview, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(
                                onClick = { onPreviewNormalized(sampleText) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(tr("পরীক্ষা করে শুনুন", "Listen Test"))
                            }
                        }
                    }

                    Text(tr("নিজস্ব উচ্চারণ নিয়ম যোগ করুন", "Add custom word rule"), style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = srcWord,
                            onValueChange = { srcWord = it.take(24) },
                            label = { Text(tr("মূল শব্দ", "Word")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = spokenWord,
                            onValueChange = { spokenWord = it.take(24) },
                            label = { Text(tr("উচ্চারণ", "Spoken as")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val s = srcWord.trim()
                            val p = spokenWord.trim()
                            if (s.isNotEmpty() && p.isNotEmpty()) {
                                val updated = listOf(PronunciationRule(s, p, false)) + customRules.filterNot { it.source == s }
                                BanglaPronunciationHelper.saveCustomRules(context, updated)
                                customRules = updated
                                srcWord = ""
                                spokenWord = ""
                                onMessage("\"$s → $p\" নিয়ম সংরক্ষিত!")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSuccess, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_pronunciation_rule_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("নিয়ম সেভ করুন", "Save Rule"), fontWeight = FontWeight.Bold)
                    }

                    if (customRules.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            customRules.forEach { r ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        val updated = customRules.filterNot { it.source == r.source }
                                        BanglaPronunciationHelper.saveCustomRules(context, updated)
                                        customRules = updated
                                    },
                                    label = { Text("${r.source}→${r.spoken} ×") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = StudioCyan.copy(alpha = 0.16f),
                                        selectedLabelColor = StudioCyan
                                    )
                                )
                            }
                        }
                    }

                    Text(
                        tr("বিল্ট-ইন নিয়ম (${BanglaPronunciationHelper.builtInRules.size}টি):", "Built-in rules (${BanglaPronunciationHelper.builtInRules.size}):"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BanglaPronunciationHelper.builtInRules.take(10).forEach { r ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    "${r.source} → ${r.spoken}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
