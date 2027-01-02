package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.BanglaDialect
import com.example.core.LocalAppLanguage
import com.example.core.StoryAudienceMode
import com.example.core.tr
import com.example.data.model.CharacterBibleEntry
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryDirectorControlsCard(
    selectedDialect: BanglaDialect,
    selectedAudience: StoryAudienceMode,
    autoWardrobeEnabled: Boolean,
    autoVoiceMapEnabled: Boolean,
    autoAmbienceSyncEnabled: Boolean,
    savedPhotoCast: List<CharacterBibleEntry>,
    photoDerivedCast: List<CharacterBibleEntry>,
    onSelectDialect: (BanglaDialect) -> Unit,
    onSelectAudience: (StoryAudienceMode) -> Unit,
    onToggleAutoWardrobe: (Boolean) -> Unit,
    onToggleAutoVoiceMap: (Boolean) -> Unit,
    onToggleAutoAmbienceSync: (Boolean) -> Unit,
    onSaveDerivedCast: () -> Unit,
    onReuseSavedCharacter: (CharacterBibleEntry) -> Unit,
    onDeleteSavedCharacter: (String) -> Unit,
    accentColor: Color = StudioCyan,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { expanded = !expanded },
                color = Color.Transparent,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("director_controls_toggle")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                "আঞ্চলিক ভাষা, ধরন ও অটো-ডিরেক্ট সেটিংস",
                                "Dialect, Audience & Auto-Sync Settings"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${if (lang == AppLanguage.EN) selectedDialect.labelEn else selectedDialect.labelBn} • ${if (lang == AppLanguage.EN) selectedAudience.labelEn else selectedAudience.labelBn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    Text(
                        text = tr("বাংলা আঞ্চলিক সংলাপ মোড", "Bangla Regional Dialect"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(BanglaDialect.entries, key = { it.id }) { dialect ->
                            StudioChipOption(
                                label = if (lang == AppLanguage.EN) dialect.labelEn else dialect.labelBn,
                                selected = selectedDialect == dialect,
                                accentColor = accentColor,
                                onClick = { onSelectDialect(dialect) },
                                modifier = Modifier.testTag("dialect_chip_${dialect.id}")
                            )
                        }
                    }

                    Text(
                        text = tr("গল্পের ধরন ও দর্শক নির্বাচন", "Story Mode & Audience"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(StoryAudienceMode.entries, key = { it.id }) { aud ->
                            StudioChipOption(
                                label = if (lang == AppLanguage.EN) aud.labelEn else aud.labelBn,
                                selected = selectedAudience == aud,
                                accentColor = StudioViolet,
                                onClick = { onSelectAudience(aud) },
                                modifier = Modifier.testTag("audience_chip_${aud.id}")
                            )
                        }
                    }

                    Text(
                        text = tr("স্মার্ট অটো-ম্যাপিং (এক ক্লিকে জীবন্ত)", "Smart Auto-Sync"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioToggleChip(
                            label = tr("অটো পোশাক", "Auto Wardrobe"),
                            checked = autoWardrobeEnabled,
                            icon = Icons.Rounded.Checkroom,
                            color = StudioCyan,
                            testTag = "toggle_auto_wardrobe",
                            onClick = { onToggleAutoWardrobe(!autoWardrobeEnabled) }
                        )
                        StudioToggleChip(
                            label = tr("অটো ভয়েস", "Auto Voice"),
                            checked = autoVoiceMapEnabled,
                            icon = Icons.Rounded.RecordVoiceOver,
                            color = StudioViolet,
                            testTag = "toggle_auto_voice_map",
                            onClick = { onToggleAutoVoiceMap(!autoVoiceMapEnabled) }
                        )
                        StudioToggleChip(
                            label = tr("অটো SFX/সুর", "Auto SFX/BGM"),
                            checked = autoAmbienceSyncEnabled,
                            icon = Icons.Rounded.GraphicEq,
                            color = StudioAmber,
                            testTag = "toggle_auto_ambience_sync",
                            onClick = { onToggleAutoAmbienceSync(!autoAmbienceSyncEnabled) }
                        )
                    }

                    // Save photo-derived cast to reusable library
                    if (photoDerivedCast.isNotEmpty()) {
                        Surface(
                            onClick = onSaveDerivedCast,
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_photo_cast_library_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = StudioSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "  ${tr("ছবির চরিত্রগুলো স্থায়ীভাবে সেভ করুন (${photoDerivedCast.size})", "Save Photo Cast for Reuse (${photoDerivedCast.size})")}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StudioSuccess,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Saved Photo Cast Library
                    if (savedPhotoCast.isNotEmpty()) {
                        Text(
                            text = tr("সংরক্ষিত চরিত্র (১-ট্যাপে রিইউজ করুন)", "Saved Cast (Tap to Reuse)"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(savedPhotoCast, key = { it.id }) { entry ->
                                Surface(
                                    onClick = { onReuseSavedCharacter(entry) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("saved_cast_chip_${entry.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.AutoFixHigh,
                                            contentDescription = null,
                                            tint = StudioSuccess,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Column {
                                            Text(
                                                text = entry.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (entry.role.isNotBlank()) {
                                                Text(
                                                    text = entry.role,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteSavedCharacter(entry.id) }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = tr("সংরক্ষিত চরিত্র সরান", "Remove saved character"),
                                                tint = StudioError,
                                                modifier = Modifier.size(16.dp)
                                            )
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
}

@Composable
private fun StudioToggleChip(
    label: String,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (checked) color.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (checked) color.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) color else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (checked) color else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
