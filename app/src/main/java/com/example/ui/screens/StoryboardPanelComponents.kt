package com.example.ui.screens

import android.graphics.Canvas as AndroidCanvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.EmotionType
import com.example.data.model.SceneSpec
import com.example.data.model.StudioJsonCodec
import com.example.data.model.VisualMode
import com.example.data.model.WeatherEffect
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioViolet

data class SampleDramaScript(
    val id: String,
    val label: String,
    val titleHint: String,
    val script: String
)

val SampleBengaliDramaScripts = listOf(
    SampleDramaScript(
        id = "rain_letter",
        label = "বৃষ্টির রাতে চিঠি",
        titleHint = "বৃষ্টির রাতে হারানো চিঠি",
        script = """
            দৃশ্য: রাতের ঢাকা শহর, ঝুম বৃষ্টি পড়ছে। ল্যাম্পপোস্টের নিচে ভিজে দাঁড়িয়ে আছে আরিফ।
            আরিফ (উদ্বেগের সাথে হাতে ভেজা খাম নিয়ে): "রিনা, তুমি বলেছিলে আজ আর ফিরে আসবে না... তাহলে এই চিঠিটা দরজার নিচে কে রাখল?"
            রিনা ছাতা হাতে এগিয়ে আসে, মুখে বিষণ্ণ হাসি।
            রিনা: "কিছু সত্যি কথা বলার জন্য ফেরা দরকার হয়, আরিফ। চিঠিটা খোলো।"
            আরিফ কাঁপা হাতে খামটা খোলে। বিদ্যুতের আলোয় তার চোখে বিস্ময়।
            আরিফ: "এটা... এটা তো আমার হারিয়ে যাওয়া বাবার ডায়েরির পাতা!"
        """.trimIndent()
    ),
    SampleDramaScript(
        id = "tea_stall",
        label = "গ্রামের চায়ের দোকান",
        titleHint = "ভোরের চায়ের আড্ডা",
        script = """
            দৃশ্য: ভোরের কুয়াশায় মোড়া শান্ত গ্রাম। চায়ের দোকানে ধোঁয়া ওঠা কাপ।
            মাসুদ (হাসিমুখে): "দাদা, আজ কিন্তু শহর থেকে নতুন মাস্টারমশাই আসছেন। শুনলাম দারুণ গানও জানেন!"
            তানভীর (চায়ের কাপে চুমুক দিয়ে): "ভালোই তো! অনেকদিন পর গ্রামের স্কুলটা আবার প্রাণ ফিরে পাবে।"
            হঠাৎ দূরের রাস্তা থেকে এক তরুণ কাঁধে ব্যাগ নিয়ে হেঁটে আসে।
            নতুন শিক্ষক: "নমস্কার ভাই, এই গ্রামের প্রাইমারি স্কুলটা কি এই দিকেই?"
            মাসুদ ও তানভীর একসাথে উৎসাহে হাত নেড়ে তাকে স্বাগত জানায়।
        """.trimIndent()
    ),
    SampleDramaScript(
        id = "lost_diary",
        label = "রহস্যময় ডায়েরি",
        titleHint = "পুরোনো লাইব্রেরির রহস্য",
        script = """
            দৃশ্য: পুরোনো শ্রেণিকক্ষ ও লাইব্রেরি, নীল আলো ও জোনাকির মতো ধূলিকণা উড়ছে।
            নিলা (ফিসফিস করে): "সাবধান, এই তাকের পেছনেই সেই তালাবদ্ধ বাক্সটা লুকানো আছে।"
            রাফি টর্চ জ্বালিয়ে এগিয়ে যায়, চোখে উত্তেজনা আর ভয়।
            রাফি: "দেখো নিলা, বাক্সের গায়ে ১৯৯৮ সালের তারিখ লেখা!"
            হঠাৎ দরজা খোলার আওয়াজ শোনা যায়। দুজন চমকে পেছনে তাকায়।
            অজানা কণ্ঠ: "তোমাদের এখানে আসার অনুমতি কে দিয়েছে?"
        """.trimIndent()
    )
)

@Composable
fun ShotPreviewCanvas(
    scene: SceneSpec,
    visualMode: VisualMode,
    aspectRatio: AspectRatioOption,
    showGuides: Boolean,
    timeSec: Float,
    modifier: Modifier = Modifier
) {
    val previewRatio = when (aspectRatio) {
        AspectRatioOption.PORTRAIT -> 4f / 3f
        else -> aspectRatio.ratio
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(previewRatio)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { c ->
                val nc: AndroidCanvas = c.nativeCanvas
                if (visualMode == VisualMode.MODE_3D) {
                    SceneRenderer3D.drawScene(
                        canvas = nc,
                        width = size.width,
                        height = size.height,
                        scene = scene,
                        progress = 0.35f,
                        timeSec = timeSec,
                        showSubtitle = false
                    )
                } else {
                    SceneRenderer2D.drawScene(
                        canvas = nc,
                        width = size.width,
                        height = size.height,
                        scene = scene,
                        progress = 0.35f,
                        timeSec = timeSec,
                        showSubtitle = false
                    )
                }
                if (showGuides) {
                    SceneRenderer2D.drawStoryboardHudOverlay(
                        canvas = nc,
                        width = size.width,
                        height = size.height,
                        scene = scene,
                        showRuleOfThirds = true
                    )
                }
            }
        }
    }
}

@Composable
fun FilmstripPanelThumb(
    scene: SceneSpec,
    visualMode: VisualMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) StudioAmber else scene.emotion.color.copy(alpha = 0.4f)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .width(104.dp)
            .testTag("filmstrip_panel_${scene.order}")
    ) {
        Column(modifier = Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { c ->
                        val nc = c.nativeCanvas
                        if (visualMode == VisualMode.MODE_3D) {
                            SceneRenderer3D.drawScene(nc, size.width, size.height, scene, 0.3f, scene.order * 0.8f, showSubtitle = false)
                        } else {
                            SceneRenderer2D.drawScene(nc, size.width, size.height, scene, 0.3f, scene.order * 0.8f, showSubtitle = false)
                        }
                        SceneRenderer2D.drawStoryboardHudOverlay(nc, size.width, size.height, scene, showRuleOfThirds = false)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "প্যা. ${scene.order}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) StudioAmber else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = scene.cameraAngle.shortCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioCyan
                )
            }
        }
    }
}

@Composable
fun StoryboardGridPanelCard(
    scene: SceneSpec,
    visualMode: VisualMode,
    showGuides: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, scene.emotion.color.copy(alpha = 0.42f)),
        modifier = modifier.testTag("grid_panel_${scene.order}")
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(text = "#${scene.order} ${scene.cameraAngle.shortCode}", color = StudioAmber)
                Text(
                    text = "${"%.0f".format(scene.durationSec)}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioCyan
                )
            }
            ShotPreviewCanvas(
                scene = scene,
                visualMode = visualMode,
                aspectRatio = AspectRatioOption.LANDSCAPE,
                showGuides = showGuides,
                timeSec = scene.order * 1.1f
            )
            Text(
                text = scene.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = scene.dialogue.ifBlank { scene.narration },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${scene.cameraAngle.labelBn} • ${scene.cameraMove.labelBn}",
                style = MaterialTheme.typography.labelSmall,
                color = StudioCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScriptStoryboardPanelCard(
    scene: SceneSpec,
    index: Int,
    totalCount: Int,
    visualMode: VisualMode,
    aspectRatio: AspectRatioOption,
    showGuides: Boolean,
    highlighted: Boolean,
    onUpdate: ((SceneSpec) -> SceneSpec) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onRegenerate: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.dp,
            color = if (highlighted) StudioAmber else scene.emotion.color.copy(alpha = 0.36f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("script_panel_card_${index + 1}")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(scene.emotion.color.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Slate Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                StudioPillBadge(text = "প্যানেল ${scene.order}", color = StudioAmber)
                Spacer(modifier = Modifier.width(6.dp))
                StudioPillBadge(text = scene.cameraAngle.shortCode, color = StudioCyan)
                Spacer(modifier = Modifier.width(6.dp))
                StudioPillBadge(text = scene.emotion.labelBn, color = scene.emotion.color)
                Spacer(modifier = Modifier.weight(1f))
                if (index > 0) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(20.dp))
                    }
                }
                if (index < totalCount - 1) {
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(20.dp))
                    }
                }
                if (totalCount > 1) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "প্যানেল মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Live 2D/3D Framed Viewfinder Preview
            Box {
                ShotPreviewCanvas(
                    scene = scene,
                    visualMode = visualMode,
                    aspectRatio = aspectRatio,
                    showGuides = showGuides,
                    timeSec = index * 1.1f
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    StudioPillBadge(
                        text = "${scene.cameraAngle.labelBn} • ${scene.cameraAngle.lensLabelBn}",
                        color = Color.White
                    )
                }
            }

            // Meta badges row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioPillBadge(text = scene.backgroundTheme.labelBn, color = StudioCyan)
                StudioPillBadge(text = "${"%.1f".format(scene.durationSec)}s", color = StudioAmber)
                if (scene.weatherEffect != WeatherEffect.NONE) {
                    StudioPillBadge(text = scene.weatherEffect.labelBn, color = StudioViolet)
                }
                scene.characters.forEach { ch ->
                    StudioPillBadge(
                        text = "${ch.name} (${ch.action.labelBn})",
                        color = StudioJsonCodec.parseColorSafe(ch.colorHex, StudioCyan)
                    )
                }
            }

            // Camera Angle Selector Strip
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                Text("ক্যামেরা অ্যাঙ্গেল / শট টাইপ", style = MaterialTheme.typography.labelLarge, color = StudioAmber)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CameraAngle.entries.forEach { ca ->
                    StudioChipOption(
                        label = "${ca.shortCode} • ${ca.labelBn}",
                        selected = scene.cameraAngle == ca,
                        accentColor = StudioAmber,
                        onClick = { onUpdate { it.copy(cameraAngle = ca) } },
                        modifier = Modifier.testTag("panel_${scene.order}_angle_${ca.id}")
                    )
                }
            }

            // Camera Movement Strip
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                Text("ক্যামেরা মুভমেন্ট", style = MaterialTheme.typography.labelLarge, color = StudioCyan)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CameraMove.entries.forEach { cm ->
                    StudioChipOption(
                        label = cm.labelBn,
                        selected = scene.cameraMove == cm,
                        accentColor = StudioCyan,
                        onClick = { onUpdate { it.copy(cameraMove = cm) } }
                    )
                }
            }

            // Editable Fields
            OutlinedTextField(
                value = scene.title,
                onValueChange = { txt -> onUpdate { it.copy(title = txt) } },
                label = { Text("প্যানেলের শিরোনাম") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioAmber,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = scene.speakerName,
                    onValueChange = { txt -> onUpdate { it.copy(speakerName = txt) } },
                    label = { Text("বক্তা") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.36f)
                )
                OutlinedTextField(
                    value = scene.dialogue,
                    onValueChange = { txt -> onUpdate { it.copy(dialogue = txt) } },
                    label = { Text("সংলাপ") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.64f)
                )
            }
            OutlinedTextField(
                value = scene.narration,
                onValueChange = { txt -> onUpdate { it.copy(narration = txt) } },
                label = { Text("অ্যাকশন / ন্যারেশন") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = scene.shotNotes,
                onValueChange = { txt -> onUpdate { it.copy(shotNotes = txt) } },
                label = { Text("ক্যামেরা ফ্রেমিং ও ডিরেকশন নোট") },
                placeholder = { Text("যেমন: ক্লোজ-আপ ফোকাস চোখে, পেছনে বৃষ্টির ঝাপসা আলো") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                leadingIcon = {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = scene.lightingCue,
                onValueChange = { txt -> onUpdate { it.copy(lightingCue = txt) } },
                label = { Text("আলো ও আবহ নির্দেশনা") },
                placeholder = { Text("যেমন: উষ্ণ ল্যাম্পপোস্টের আলো, নীল ছায়া") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                leadingIcon = {
                    Icon(Icons.Rounded.LightMode, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Emotion quick chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EmotionType.entries.forEach { em ->
                    StudioChipOption(
                        label = em.labelBn,
                        selected = scene.emotion == em,
                        accentColor = em.color,
                        onClick = { onUpdate { it.copy(emotion = em) } }
                    )
                }
            }

            OutlinedButton(
                onClick = onRegenerate,
                border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("script_panel_regen_${index + 1}")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI দিয়ে এই প্যানেলটি পুনর্নির্মাণ", color = StudioViolet)
            }
        }
    }
}
