package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.localizedLabel
import com.example.core.tr
import com.example.data.model.BackgroundCategory
import com.example.data.model.BackgroundTheme
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.EmotionType
import com.example.data.model.SceneSpec
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan

private data class FeaturedRuralTheme(
    val theme: BackgroundTheme,
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val accent: Color
)

private val GramBanglaFeaturedThemes = listOf(
    FeaturedRuralTheme(
        theme = BackgroundTheme.VILLAGE_ROAD,
        titleBn = "গ্রামীণ পরিবেশ",
        titleEn = "Village Environment",
        subtitleBn = "মেঠোপথ, তালগাছ ও সোনালি রোদ",
        subtitleEn = "Earthen path, palms & golden sun",
        accent = Color(0xFF4ADE80)
    ),
    FeaturedRuralTheme(
        theme = BackgroundTheme.KUREGHOR,
        titleBn = "কুঁড়েঘর",
        titleEn = "Thatched Cottage",
        subtitleBn = "খড়ের চাল, উঠান ও কলস",
        subtitleEn = "Straw roof, courtyard & clay pot",
        accent = StudioAmber
    ),
    FeaturedRuralTheme(
        theme = BackgroundTheme.GREEN_FIELD,
        titleBn = "সবুজ মাঠ",
        titleEn = "Green Field",
        subtitleBn = "বটগাছ, উড়ন্ত ঘুড়ি ও খোলা আকাশ",
        subtitleEn = "Banyan tree, kite & open sky",
        accent = Color(0xFF34D399)
    ),
    FeaturedRuralTheme(
        theme = BackgroundTheme.RIVER_GHAT,
        titleBn = "নদীর ঘাট",
        titleEn = "River Ghat",
        subtitleBn = "পালতোলা নৌকা, কাশফুল ও গোধূলি",
        subtitleEn = "Sailing boat, reeds & sunset",
        accent = StudioCyan
    )
)

/**
 * Themed Gram Bangla background selection panel with a featured 2×2 visual preview grid
 * (গ্রামীণ পরিবেশ, কুঁড়েঘর, সবুজ মাঠ, নদীর ঘাট) plus categorized visual thumbnails for all
 * urban and rural scenes in the studio.
 */
@Composable
fun GramBanglaBackgroundPanel(
    selectedTheme: BackgroundTheme,
    selectedCategory: BackgroundCategory,
    onSelectCategory: (BackgroundCategory) -> Unit,
    onSelectTheme: (BackgroundTheme) -> Unit,
    onOpenAiBgStudio: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val filteredBackgrounds = remember(selectedCategory) {
        if (selectedCategory == BackgroundCategory.ALL) BackgroundTheme.entries
        else BackgroundTheme.entries.filter { it.category == selectedCategory }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Gram Bangla badge & optional AI Background action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF166534).copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Landscape,
                        contentDescription = null,
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("গ্রামবাংলার ব্যাকগ্রাউন্ড প্যানেল", "Gram Bangla Backdrops"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr("গ্রামীণ পরিবেশ, কুঁড়েঘর, সবুজ মাঠ ও নদীর ঘাট", "Village, cottage, green field & river ghat"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onOpenAiBgStudio != null) {
                    Surface(
                        onClick = onOpenAiBgStudio,
                        shape = RoundedCornerShape(999.dp),
                        color = StudioCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("gram_bangla_open_ai_bg_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = tr("AI ব্যাকগ্রাউন্ড তৈরি করুন", "Generate AI background"),
                                tint = StudioCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tr("AI দৃশ্য", "AI Art"),
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Featured 2×2 Live-Rendered Rural Bengal Scene Grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GramBanglaFeaturedThemes.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { featured ->
                            GramBanglaSceneCard(
                                featured = featured,
                                selected = selectedTheme == featured.theme,
                                lang = lang,
                                onClick = { onSelectTheme(featured.theme) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Category Filter Strip + All Visual Scene Thumbnails
            Text(
                text = tr("আরও দৃশ্য ও শহর-গ্রামের ব্যাকগ্রাউন্ড", "More Rural & Urban Scenery"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BackgroundCategory.entries, key = { it.id }) { cat ->
                    StudioChipOption(
                        label = cat.localizedLabel(lang),
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        accentColor = StudioCyan
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(filteredBackgrounds, key = { it.id }) { theme ->
                    BackgroundThumbnailCard(
                        theme = theme,
                        selected = selectedTheme == theme,
                        lang = lang,
                        onClick = { onSelectTheme(theme) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GramBanglaSceneCard(
    featured: FeaturedRuralTheme,
    selected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewScene = remember(featured.theme) {
        SceneSpec(
            order = 1,
            title = featured.titleBn,
            narration = "",
            emotion = EmotionType.CALM,
            durationSec = 4.0,
            backgroundTheme = featured.theme,
            accentColorHex = "#F59E0B",
            cameraMove = CameraMove.STATIC,
            cameraAngle = CameraAngle.WIDE_ESTABLISHING,
            showSubtitle = false,
            characters = emptyList()
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0A0D16),
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.dp,
            color = if (selected) featured.accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(114.dp)
            .testTag("bg_panel_card_${featured.theme.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawIntoCanvas { canvas ->
                    SceneRenderer2D.drawScene(
                        canvas = canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        scene = previewScene,
                        progress = 0.2f,
                        timeSec = 0.8f,
                        showSubtitle = false
                    )
                }
            }

            // Bottom gradient scrim for crisp Bengali text legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    )
            )

            if (selected) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = featured.accent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF062016),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (lang == AppLanguage.EN) "Active" else "নির্বাচিত",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF062016),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (lang == AppLanguage.EN) featured.titleEn else featured.titleBn,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (lang == AppLanguage.EN) featured.subtitleEn else featured.subtitleBn,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BackgroundThumbnailCard(
    theme: BackgroundTheme,
    selected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val previewScene = remember(theme) {
        SceneSpec(
            order = 1,
            title = theme.labelBn,
            narration = "",
            emotion = EmotionType.CALM,
            durationSec = 4.0,
            backgroundTheme = theme,
            accentColorHex = "#22D3EE",
            cameraMove = CameraMove.STATIC,
            cameraAngle = CameraAngle.WIDE_ESTABLISHING,
            showSubtitle = false,
            characters = emptyList()
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) StudioAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) StudioAmber else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(108.dp)
            .testTag("bg_thumb_${theme.id}")
    ) {
        Column(
            modifier = Modifier.padding(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0D16))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { canvas ->
                        SceneRenderer2D.drawScene(
                            canvas = canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            scene = previewScene,
                            progress = 0.2f,
                            timeSec = 0.6f,
                            showSubtitle = false
                        )
                    }
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(StudioAmber),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = theme.localizedLabel(lang),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) StudioAmber else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
