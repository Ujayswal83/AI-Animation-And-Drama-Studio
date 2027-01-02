package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ModelConfig
import com.example.core.tr
import com.example.media.CharacterPhotoHelper
import com.example.media.CharacterPhotoRef
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CharacterPhotoCastCard(
    photos: List<CharacterPhotoRef>,
    hasAudioAttached: Boolean,
    audioDurationSec: Double,
    topicHint: String,
    onTopicHintChange: (String) -> Unit,
    episodeCount: Int,
    selectedModelId: String,
    onSelectModel: (String) -> Unit,
    isBusy: Boolean,
    statusText: String,
    lastModelUsed: String,
    errorText: String?,
    accentColor: Color = StudioCyan,
    initiallyExpanded: Boolean = false,
    onAddPhotos: (List<String>) -> Unit,
    onUpdatePhotoMeta: (id: String, name: String, role: String) -> Unit,
    onRemovePhoto: (id: String) -> Unit,
    onClearPhotos: () -> Unit,
    onPickAudio: (String) -> Unit,
    onDismissError: () -> Unit,
    onGenerateFullStory: () -> Unit,
    onGenerateDramaSeries: () -> Unit,
    onGenerateStoryPromptOnly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expanded by remember(initiallyExpanded) { mutableStateOf(initiallyExpanded || photos.isNotEmpty()) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(ModelConfig.MAX_CHARACTER_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            expanded = true
            onAddPhotos(uris.map { it.toString() })
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            expanded = true
            onPickAudio(uri.toString())
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (expanded || photos.isNotEmpty()) 0.50f else 0.30f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row (48dp+ clickable)
            Surface(
                onClick = { expanded = !expanded },
                color = Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("photo_cast_card_toggle")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                "একাধিক চরিত্রের ছবি → গল্প ও সিরিজ",
                                "Multiple Character Photos → Story & Series"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                "ছবি + AI গল্প বা অডিও দিয়ে (৩টি ফ্রি মডেল)",
                                "Combine photos + AI story or audio (3 free models)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (photos.isNotEmpty()) {
                        StudioPillBadge(
                            text = "${photos.size}/${ModelConfig.MAX_CHARACTER_PHOTOS}",
                            color = accentColor
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) tr("সংকুচিত করুন", "Collapse") else tr("প্রসারিত করুন", "Expand"),
                        tint = accentColor
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Photo + Audio pickers row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isBusy && photos.size < ModelConfig.MAX_CHARACTER_PHOTOS,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("add_character_photos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (photos.isEmpty()) {
                                    tr("চরিত্রের ছবি দিন", "Add Photos")
                                } else {
                                    tr("আরও ছবি (${photos.size}/${ModelConfig.MAX_CHARACTER_PHOTOS})", "Add (${photos.size}/${ModelConfig.MAX_CHARACTER_PHOTOS})")
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = { audioPicker.launch("audio/*") },
                            enabled = !isBusy,
                            border = BorderStroke(
                                1.dp,
                                if (hasAudioAttached) StudioSuccess.copy(alpha = 0.65f) else StudioAmber.copy(alpha = 0.55f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("photo_cast_pick_audio_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = if (hasAudioAttached) StudioSuccess else StudioAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasAudioAttached) {
                                    tr("অডিও যুক্ত (${audioDurationSec.toInt()}s)", "Audio (${audioDurationSec.toInt()}s)")
                                } else {
                                    tr("অডিও যোগ করুন", "Add Audio")
                                },
                                color = if (hasAudioAttached) StudioSuccess else StudioAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Selected character photo thumbnails + name/role inputs
                    if (photos.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tr("নির্বাচিত চরিত্র (নাম ও ভূমিকা লিখতে পারেন)", "Selected Characters (optional name & role)"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                onClick = onClearPhotos,
                                color = Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = tr("সব সরান", "Clear"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioError
                                    )
                                }
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            itemsIndexed(photos, key = { _, item -> item.id }) { index, photo ->
                                CharacterPhotoThumbnailEditor(
                                    context = context,
                                    index = index,
                                    photo = photo,
                                    accentColor = accentColor,
                                    onUpdateMeta = { name, role -> onUpdatePhotoMeta(photo.id, name, role) },
                                    onRemove = { onRemovePhoto(photo.id) }
                                )
                            }
                        }
                    }

                    // Optional story topic / AI direction
                    OutlinedTextField(
                        value = topicHint,
                        onValueChange = onTopicHintChange,
                        placeholder = {
                            Text(
                                tr(
                                    "ঐচ্ছিক: গল্পের টপিক/ভাব লিখুন (ফাঁকা রাখলে AI ছবি ও অডিও থেকে নিজেই বানাবে)",
                                    "Optional: story topic (if blank, AI invents from photos & audio)"
                                )
                            )
                        },
                        minLines = 2,
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_cast_topic_input")
                    )

                    FreeAiModelSelectorRow(
                        selectedModelId = selectedModelId,
                        onSelectModel = onSelectModel,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isBusy && statusText.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = accentColor
                            )
                        }
                    }

                    if (lastModelUsed.isNotBlank() && !isBusy) {
                        StudioPillBadge(
                            text = "${tr("ব্যবহৃত মডেল", "Model")}: ${ModelConfig.displayNameForModel(lastModelUsed)}",
                            color = StudioSuccess
                        )
                    }

                    if (!errorText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioError.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StudioError.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = errorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioError,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onDismissError) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = tr("ত্রুটি বন্ধ করুন", "Dismiss error"),
                                        tint = StudioError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Action buttons (all 48dp+)
                    StudioPrimaryButton(
                        text = tr(
                            "ছবি + AI/অডিও দিয়ে পুরো গল্প ও স্টোরিবোর্ড",
                            "Photos + AI/Audio → Full Story & Storyboard"
                        ),
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = !isBusy,
                        onClick = onGenerateFullStory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_cast_full_story_button")
                    )

                    Button(
                        onClick = onGenerateDramaSeries,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioViolet,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("photo_cast_drama_series_button")
                    ) {
                        Icon(
                            Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(
                                "ছবি + AI/অডিও দিয়ে ড্রামা সিরিজ ($episodeCount পর্ব)",
                                "Photos + AI/Audio → Drama Series ($episodeCount eps)"
                            ),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = onGenerateStoryPromptOnly,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("photo_cast_story_prompt_button")
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(
                                "শুধু স্টোরি প্রম্পট তৈরি করুন",
                                "Generate Story Prompt Only"
                            ),
                            color = accentColor
                        )
                    }

                    Text(
                        text = tr(
                            "নিরাপদ Photo Picker ব্যবহার করা হয়েছে (সর্বোচ্চ ৬টি ছবি • ছবি + অডিও মিলিয়ে ১৮ MB-এর নিচে)।",
                            "Uses zero-permission Photo Picker (up to 6 photos • combined photos + audio under 18 MB)."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterPhotoThumbnailEditor(
    context: android.content.Context,
    index: Int,
    photo: CharacterPhotoRef,
    accentColor: Color,
    onUpdateMeta: (name: String, role: String) -> Unit,
    onRemove: () -> Unit
) {
    val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = photo.uriString) {
        value = withContext(Dispatchers.IO) {
            CharacterPhotoHelper.loadSafeBitmap(context, photo.uriString, maxDim = 256)
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.width(146.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = photo.name.ifBlank { "${tr("চরিত্র", "Character")} ${index + 1}" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.People,
                        contentDescription = null,
                        tint = accentColor.copy(alpha = 0.5f),
                        modifier = Modifier.size(30.dp).align(Alignment.Center)
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("remove_character_photo_${index}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.68f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = tr("ছবি সরান", "Remove photo"),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = photo.name,
                onValueChange = { onUpdateMeta(it, photo.role) },
                placeholder = { Text(tr("নাম (যেমন রাফি)", "Name"), style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = photo.role,
                onValueChange = { onUpdateMeta(photo.name, it) },
                placeholder = { Text(tr("ভূমিকা (যেমন নায়ক)", "Role"), style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
