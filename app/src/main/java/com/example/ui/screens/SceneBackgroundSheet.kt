package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AspectRatioOption
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioViolet
import java.io.File

sealed interface BgGenUiState {
    data object Idle : BgGenUiState
    data object Loading : BgGenUiState
    data class Success(val filePath: String) : BgGenUiState
    data class Error(val message: String) : BgGenUiState
}

private val BgInspirationPrompts = listOf(
    "গ্রামবাংলার খড়ের চালের কুঁড়েঘর, মাটির উঠান, কলস ও বাঁশঝাড়",
    "বিশাল সবুজ মাঠ, পুরোনো বটগাছ, খোলা আকাশ ও উড়ন্ত রঙিন ঘুড়ি",
    "গ্রামবাংলার টিনের চালের বাড়ি, উঠান, কলাগাছ ও বাঁশের বেড়া",
    "সবুজ ধানের ক্ষেত ও আঁকাবাঁকা মেঠোপথ, ভোরের সোনালি রোদ",
    "বাংলাদেশের প্রাথমিক স্কুল প্রাঙ্গণ, উড়ন্ত জাতীয় পতাকা ও খেলার মাঠ",
    "বড় কলেজ ক্যাম্পাসের ভবন, প্রশস্ত হাঁটার পথ ও ছায়াঘেরা গাছ",
    "ঢাকার ব্যস্ত রাস্তাঘাট, রঙিন রিকশা, অ্যাপার্টমেন্ট ও রাস্তার আলো",
    "শহরের আধুনিক বাসার বসার ঘর ও বারান্দা দিয়ে শহরের দৃশ্য",
    "পদ্মা নদীর ঘাটে গোধূলির লাল আকাশ, কাশফুল ও কাঠের নৌকা",
    "রাতের বৃষ্টিভেজা পুরান ঢাকা, হলুদ ল্যাম্পপোস্ট ও বাজারের গলি",
    "গ্রামীণ চায়ের দোকান, কদম ফুলের গাছ ও বর্ষার মেঘ"
)

private val BgMoods = listOf("নাটকীয় ও রহস্যময়", "উষ্ণ ও শান্ত", "বর্ষার নীল আবহ", "সোনালি গোধূলি", "রঙিন উৎসব")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneBackgroundSheet(
    bgGenState: BgGenUiState,
    savedBackgroundPaths: List<String>,
    aspectRatio: AspectRatioOption,
    onGenerate: (prompt: String, mood: String, ratio: AspectRatioOption) -> Unit,
    onCancel: () -> Unit,
    onApplyBackground: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var prompt by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf(BgMoods.first()) }
    var ratio by remember { mutableStateOf(aspectRatio) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI দৃশ্য ব্যাকগ্রাউন্ড স্টুডিও", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Gemini Nano Banana 2.1 দিয়ে নাটকের ব্যাকগ্রাউন্ড বানান",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick inspiration chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BgInspirationPrompts.forEach { idea ->
                    Surface(
                        onClick = { prompt = idea },
                        shape = RoundedCornerShape(999.dp),
                        color = StudioCyan.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.38f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(idea, style = MaterialTheme.typography.bodySmall, color = StudioCyan, maxLines = 1)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("ব্যাকগ্রাউন্ডের বিবরণ (বাংলা বা ইংরেজি)") },
                placeholder = { Text("যেমন: বৃষ্টির রাতে পুরান ঢাকার গলি, ল্যাম্পপোস্টের আলো...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioCyan,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth().testTag("ai_bg_prompt_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BgMoods.forEach { m ->
                    StudioChipOption(
                        label = m,
                        selected = mood == m,
                        accentColor = StudioViolet,
                        onClick = { mood = m }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioOption.entries.forEach { ar ->
                    StudioChipOption(
                        label = ar.labelBn,
                        selected = ratio == ar,
                        accentColor = StudioAmber,
                        onClick = { ratio = ar },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (bgGenState) {
                BgGenUiState.Idle -> {
                    StudioPrimaryButton(
                        text = "AI ব্যাকগ্রাউন্ড তৈরি করুন",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = prompt.trim().length >= 5,
                        onClick = { onGenerate(prompt.trim(), mood, ratio) },
                        modifier = Modifier.fillMaxWidth().testTag("ai_bg_generate_btn")
                    )
                }
                BgGenUiState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioCyan.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = StudioCyan, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text("AI ব্যাকগ্রাউন্ড আঁকছে...", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("বাতিল")
                            }
                        }
                    }
                }
                is BgGenUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioError.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StudioError.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioError)
                                Text("ব্যাকগ্রাউন্ড তৈরি ব্যর্থ", style = MaterialTheme.typography.titleSmall, color = StudioError)
                            }
                            Text(bgGenState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    StudioPrimaryButton(
                        text = "পুনরায় চেষ্টা করুন",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = prompt.trim().length >= 5,
                        onClick = { onGenerate(prompt.trim(), mood, ratio) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is BgGenUiState.Success -> {
                    val file = File(bgGenState.filePath)
                    if (file.exists()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio.ratio.coerceIn(0.75f, 1.8f))
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.5.dp, StudioCyan, RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = file,
                                contentDescription = "তৈরি AI ব্যাকগ্রাউন্ড",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                                StudioPillBadge(text = "সেভ হয়েছে ✓", color = StudioCyan)
                            }
                        }
                        if (onApplyBackground != null) {
                            StudioPrimaryButton(
                                text = "এই দৃশ্যে ব্যবহার করুন",
                                icon = Icons.Rounded.Check,
                                onClick = {
                                    onApplyBackground("file://${file.absolutePath}")
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth().testTag("ai_bg_apply_btn")
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onGenerate(prompt.trim(), mood, ratio) },
                        enabled = prompt.trim().length >= 5,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("আরেকটি ব্যাকগ্রাউন্ড বানান")
                    }
                }
            }

            if (savedBackgroundPaths.isNotEmpty()) {
                Text("আপনার সেভ করা AI ব্যাকগ্রাউন্ড (${savedBackgroundPaths.size})", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(savedBackgroundPaths, key = { it }) { path ->
                        val file = File(path)
                        Box(
                            modifier = Modifier
                                .size(width = 112.dp, height = 76.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable(enabled = onApplyBackground != null) {
                                    onApplyBackground?.invoke("file://${file.absolutePath}")
                                    onDismiss()
                                }
                        ) {
                            AsyncImage(
                                model = file,
                                contentDescription = "সেভ করা ব্যাকগ্রাউন্ড",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (onApplyBackground != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f))
                                        .padding(vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("ব্যবহার", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = StudioCyan)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}
