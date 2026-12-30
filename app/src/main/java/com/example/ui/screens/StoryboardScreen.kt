package com.example.ui.screens

import android.graphics.Canvas as AndroidCanvas
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SceneSpec
import com.example.data.model.StudioProject
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan

@Composable
fun StoryboardScreen(
    project: StudioProject,
    onBack: () -> Unit,
    onUpdateScene: (String, (SceneSpec) -> SceneSpec) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onAddScene: () -> Unit,
    onDuplicateScene: (String) -> Unit = {},
    onDeleteScene: (String) -> Unit,
    onRegenerateScene: (SceneSpec) -> Unit,
    onOpenScriptStoryboard: () -> Unit = {},
    onOpenEditor: (Int) -> Unit
) {
    BackHandler(onBack = onBack)

    val totalDuration = project.scenes.sumOf { it.durationSec }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioTopBar(
            title = project.title,
            subtitle = "${project.scenes.size}টি দৃশ্য • মোট ${"%.1f".format(totalDuration)} সেকেন্ড",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = onOpenScriptStoryboard,
                    modifier = Modifier.testTag("storyboard_open_ai_script_btn")
                ) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = "AI স্ক্রিপ্ট স্টোরিবোর্ড", tint = StudioAmber)
                }
                IconButton(
                    onClick = onAddScene,
                    modifier = Modifier.testTag("add_scene_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "নতুন দৃশ্য যোগ করুন", tint = StudioCyan)
                }
            }
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(project.scenes, key = { _, s -> s.id }) { index, scene ->
                    StoryboardSceneCard(
                        scene = scene,
                        index = index,
                        totalCount = project.scenes.size,
                        thumbnailAspect = project.aspectRatio.ratio.coerceIn(0.75f, 1.85f),
                        onUpdate = { transform -> onUpdateScene(scene.id, transform) },
                        onMoveUp = { onMoveScene(index, -1) },
                        onMoveDown = { onMoveScene(index, 1) },
                        onDuplicate = { onDuplicateScene(scene.id) },
                        onDelete = { onDeleteScene(scene.id) },
                        onRegenerate = { onRegenerateScene(scene) },
                        onEditInStudio = { onOpenEditor(index) }
                    )
                }

                item {
                    OutlinedButton(
                        onClick = onAddScene,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("আরেকটি দৃশ্য যোগ করুন")
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }

        // Bottom CTA to Studio Editor
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                StudioPrimaryButton(
                    text = "ভয়েস ও ভিডিও এডিটরে যান",
                    icon = Icons.Rounded.MovieCreation,
                    onClick = { onOpenEditor(0) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("open_editor_cta")
                )
            }
        }
    }
}

@Composable
private fun StoryboardSceneCard(
    scene: SceneSpec,
    index: Int,
    totalCount: Int,
    thumbnailAspect: Float,
    onUpdate: ((SceneSpec) -> SceneSpec) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onRegenerate: () -> Unit,
    onEditInStudio: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, scene.emotion.color.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storyboard_card_${index + 1}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StudioPillBadge(text = "দৃশ্য ${scene.order}", color = StudioCyan)
                Spacer(modifier = Modifier.width(8.dp))
                StudioPillBadge(text = scene.emotion.labelBn, color = scene.emotion.color)
                Spacer(modifier = Modifier.width(8.dp))
                StudioPillBadge(text = "${"%.1f".format(scene.durationSec)}s", color = StudioAmber)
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
                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("duplicate_scene_${index + 1}")
                ) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "দৃশ্য কপি করুন",
                        tint = StudioCyan,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "দৃশ্য মুছুন",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Live mini Canvas thumbnail preview matching project aspect ratio
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth(if (thumbnailAspect < 1f) 0.54f else 1f)
                        .aspectRatio(thumbnailAspect)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                drawIntoCanvas { c ->
                    val nc: AndroidCanvas = c.nativeCanvas
                    SceneRenderer2D.drawScene(
                        canvas = nc,
                        width = size.width,
                        height = size.height,
                        scene = scene,
                        progress = 0.35f,
                        timeSec = index * 1.2f,
                        showSubtitle = false
                    )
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

            if (scene.shotNotes.isNotBlank()) {
                Text(
                    text = "ফ্রেমিং: ${scene.shotNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioAmber,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedTextField(
                value = scene.title,
                onValueChange = { txt -> onUpdate { it.copy(title = txt) } },
                label = { Text("দৃশ্যের শিরোনাম") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = scene.narration,
                onValueChange = { txt -> onUpdate { it.copy(narration = txt) } },
                label = { Text("বর্ণনা / সাবটাইটেল") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${scene.cameraAngle.labelBn} • ${scene.cameraMove.labelBn} • ${scene.backgroundTheme.labelBn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRegenerate,
                    modifier = Modifier.testTag("regen_scene_${index + 1}")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI পুনর্নির্মাণ", tint = StudioAmber)
                }
                OutlinedButton(
                    onClick = onEditInStudio,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("সম্পাদনা")
                }
            }
        }
    }
}
