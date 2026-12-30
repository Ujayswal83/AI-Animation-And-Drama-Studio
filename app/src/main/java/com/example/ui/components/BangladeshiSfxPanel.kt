package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppLanguage
import com.example.core.localizedLabel
import com.example.core.tr
import com.example.data.model.SfxCategory
import com.example.data.model.SfxPreset
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet

private fun SfxCategory.accentColor(): Color = when (this) {
    SfxCategory.NATURE -> Color(0xFF4ADE80)
    SfxCategory.HOME -> StudioAmber
    SfxCategory.ROAD -> StudioCyan
    SfxCategory.SCHOOL -> StudioViolet
    SfxCategory.CLASSIC -> Color(0xFFF472B6)
    SfxCategory.ALL -> StudioCyan
}

private fun SfxCategory.icon(): ImageVector = when (this) {
    SfxCategory.NATURE -> Icons.Rounded.Park
    SfxCategory.HOME -> Icons.Rounded.Home
    SfxCategory.ROAD -> Icons.Rounded.DirectionsBus
    SfxCategory.SCHOOL -> Icons.Rounded.School
    SfxCategory.CLASSIC -> Icons.Rounded.GraphicEq
    SfxCategory.ALL -> Icons.Rounded.GraphicEq
}

/**
 * Categorized Bangladeshi Ambient Sound & SFX picker with instant preview playback,
 * volume control, looping ambience badges, and auto-ducking indicator.
 * Reused identically in both Projects/Editor and Voice/Dialogue Studio.
 */
@Composable
fun BangladeshiSfxPanel(
    selectedPreset: SfxPreset,
    volume: Float,
    playingPreset: SfxPreset?,
    onSelectPreset: (SfxPreset) -> Unit,
    onPreviewPlay: (SfxPreset, Float) -> Unit,
    onPreviewStop: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    allowNoneOption: Boolean = true,
    headerTitle: String? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var selectedCategory by remember { mutableStateOf(SfxCategory.NATURE) }
    val safeVol = volume.let { if (it.isFinite()) it else 0.55f }.coerceIn(0f, 1f)

    val filteredPresets = remember(selectedCategory, allowNoneOption) {
        val list = if (selectedCategory == SfxCategory.ALL) {
            SfxPreset.entries.filter { it != SfxPreset.NONE }
        } else {
            SfxPreset.entries.filter { it.category == selectedCategory && it != SfxPreset.NONE }
        }
        if (allowNoneOption) listOf(SfxPreset.NONE) + list else list
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(StudioViolet.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle ?: tr("ব্যাকগ্রাউন্ড শব্দ ও SFX লাইব্রেরি", "Ambient Sound & SFX Library"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr("প্রকৃতি • বাড়িঘর • রাস্তাঘাট • স্কুল-কলেজ", "Nature • Homes • Roads • School & College"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (playingPreset != null && playingPreset != SfxPreset.NONE) {
                    Surface(
                        onClick = onPreviewStop,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("sfx_stop_preview_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = tr("বন্ধ করুন", "Stop"), tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
                            Text(tr("থামান", "Stop"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            // Category filter row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SfxCategory.entries, key = { it.id }) { cat ->
                    StudioChipOption(
                        label = cat.localizedLabel(lang),
                        selected = selectedCategory == cat,
                        accentColor = cat.accentColor(),
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            // Sound preset cards with instant listen/preview button
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredPresets.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    val isPlayingThis = playingPreset == preset && preset != SfxPreset.NONE
                    val accent = if (preset == SfxPreset.NONE) MaterialTheme.colorScheme.outline else preset.category.accentColor()

                    Surface(
                        onClick = {
                            onSelectPreset(preset)
                            if (preset == SfxPreset.NONE) {
                                onPreviewStop()
                            } else {
                                onPreviewPlay(preset, safeVol)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isSelected -> accent.copy(alpha = 0.16f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelected || isPlayingThis) 1.6.dp else 1.dp,
                            color = if (isSelected || isPlayingThis) accent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("sfx_item_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (preset == SfxPreset.NONE) Icons.Rounded.VolumeOff else preset.category.icon(),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.localizedLabel(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (preset != SfxPreset.NONE) {
                                    Text(
                                        text = if (preset.isLoopingAmbience) {
                                            tr("ব্যাকগ্রাউন্ড লুপ • অটো-ডাকিং", "Ambient Loop • Auto-Ducking")
                                        } else {
                                            tr("একবারের সাউন্ড ইফেক্ট (SFX)", "One-shot SFX")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (preset.isLoopingAmbience && preset != SfxPreset.NONE) {
                                Icon(
                                    imageVector = Icons.Rounded.Loop,
                                    contentDescription = null,
                                    tint = accent.copy(alpha = 0.75f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (preset != SfxPreset.NONE) {
                                IconButton(
                                    onClick = {
                                        if (isPlayingThis) onPreviewStop() else onPreviewPlay(preset, safeVol)
                                    },
                                    modifier = Modifier.testTag("sfx_play_${preset.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlayingThis) tr("থামান", "Stop") else tr("শুনে দেখুন", "Preview"),
                                        tint = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Volume slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("ব্যাকগ্রাউন্ড ও SFX ভলিউম", "Ambience & SFX Volume"),
                        style = MaterialTheme.typography.titleSmall
                    )
                    StudioPillBadge(text = "${(safeVol * 100).toInt()}%", color = StudioViolet)
                }
                Slider(
                    value = safeVol,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f
                )
            }

            // Auto-ducking confirmation pill
            StudioPillBadge(
                text = tr(
                    "সংলাপ চলাকালীন ব্যাকগ্রাউন্ড শব্দ ও মিউজিক স্বয়ংক্রিয়ভাবে নিচু (অটো-ডাকিং) হবে",
                    "Auto-ducking lowers background sound & music during dialogue"
                ),
                color = StudioSuccess
            )
        }
    }
}
