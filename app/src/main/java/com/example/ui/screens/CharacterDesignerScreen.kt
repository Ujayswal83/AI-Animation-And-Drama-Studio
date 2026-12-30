package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessoryStyle
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterShape
import com.example.data.model.ClothingStyle
import com.example.data.model.EmotionType
import com.example.data.model.HairStyle
import com.example.data.model.VoicePreset
import com.example.data.model.StudioJsonCodec
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.delay
import java.util.UUID

private val OutfitPalette = listOf(
    "#22D3EE", // Cyan
    "#F59E0B", // Amber
    "#A855F7", // Violet
    "#10B981", // Emerald
    "#EF4444", // Crimson
    "#3B82F6", // Royal Blue
    "#EC4899", // Rose Pink
    "#F8FAFC"  // Off-White
)

private val SecondaryPalette = listOf(
    "#F59E0B", // Gold
    "#22D3EE", // Cyan
    "#FFFFFF", // White
    "#1E293B", // Slate Dark
    "#EF4444", // Red
    "#10B981", // Green
    "#A855F7", // Purple
    "#FBBF24"  // Warm Yellow
)

private val SkinTonePalette = listOf(
    "#FDE68A", // Light Warm
    "#F7D1A1", // Fair Peach
    "#E5B27E", // Warm Wheat
    "#C88E5B", // Medium Golden
    "#9E663D", // Rich Bronze
    "#6E4427"  // Deep Espresso
)

private val HairColorPalette = listOf(
    "#1E1B4B", // Jet Indigo Black
    "#111827", // Charcoal Black
    "#451A03", // Dark Brown
    "#78350F", // Chestnut
    "#B45309", // Auburn
    "#64748B", // Silver Grey
    "#A855F7"  // Stylized Violet
)

private val VoiceStylePresets = listOf(
    "স্বাভাবিক ও উষ্ণ",
    "গম্ভীর ও দৃঢ়",
    "উৎফুল্ল ও প্রাণবন্ত",
    "শান্ত ও মায়াবী",
    "রহস্যময় ও ধীর",
    "তীক্ষ্ণ ও দ্রুত"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterDesignerScreen(
    seriesTitle: String,
    initialEntry: CharacterBibleEntry?,
    onBack: () -> Unit,
    onSave: (entry: CharacterBibleEntry, syncToEpisodes: Boolean) -> Unit,
    onOpenRigging: ((CharacterBibleEntry) -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val isEditing = initialEntry != null
    val entryId = remember(initialEntry) { initialEntry?.id ?: UUID.randomUUID().toString() }

    // Identity attributes
    var name by remember(initialEntry) { mutableStateOf(initialEntry?.name ?: "") }
    var role by remember(initialEntry) { mutableStateOf(initialEntry?.role ?: "প্রধান চরিত্র") }
    var relationship by remember(initialEntry) { mutableStateOf(initialEntry?.relationship ?: "") }
    var personality by remember(initialEntry) { mutableStateOf(initialEntry?.personality ?: "") }
    var voiceStyle by remember(initialEntry) { mutableStateOf(initialEntry?.voiceStyle ?: "স্বাভাবিক ও উষ্ণ") }
    var voicePreset by remember(initialEntry) { mutableStateOf(initialEntry?.voicePreset ?: VoicePreset.NATURAL) }
    var shape by remember(initialEntry) { mutableStateOf(initialEntry?.shape ?: CharacterShape.HUMAN) }
    var heightScale by remember(initialEntry) { mutableFloatStateOf(initialEntry?.heightScale ?: 1.0f) }

    // Face & head attributes
    var defaultExpression by remember(initialEntry) { mutableStateOf(initialEntry?.defaultExpression ?: EmotionType.CALM) }
    var skinToneHex by remember(initialEntry) { mutableStateOf(initialEntry?.skinToneHex ?: "#E5B27E") }
    var hairStyle by remember(initialEntry) { mutableStateOf(initialEntry?.hairStyle ?: HairStyle.SHORT) }
    var hairColorHex by remember(initialEntry) { mutableStateOf(initialEntry?.hairColorHex ?: "#1E1B4B") }

    // Outfit & accessory attributes
    var clothingStyle by remember(initialEntry) { mutableStateOf(initialEntry?.clothingStyle ?: ClothingStyle.PANJABI) }
    var primaryColorHex by remember(initialEntry) { mutableStateOf(initialEntry?.primaryColorHex ?: "#22D3EE") }
    var secondaryColorHex by remember(initialEntry) { mutableStateOf(initialEntry?.secondaryColorHex ?: "#F59E0B") }
    var accessory by remember(initialEntry) { mutableStateOf(initialEntry?.accessory ?: AccessoryStyle.NONE) }

    // Stage preview state
    var is3DMode by remember { mutableStateOf(false) }
    var previewAction by remember { mutableStateOf(CharacterAction.IDLE) }
    var rotationOffsetRad by remember { mutableFloatStateOf(0f) }
    var timeSec by remember { mutableFloatStateOf(0f) }

    // UI state
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = পরিচয়, 1 = মুখাবয়ব, 2 = পোশাক
    var syncToEpisodes by remember { mutableStateOf(isEditing) }
    var nameError by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(33L)
            timeSec += 0.033f
        }
    }

    val previewEntry = remember(
        entryId, name, role, personality, relationship, shape,
        primaryColorHex, secondaryColorHex, voiceStyle, voicePreset, clothingStyle,
        hairStyle, hairColorHex, skinToneHex, accessory, defaultExpression, heightScale
    ) {
        CharacterBibleEntry(
            id = entryId,
            name = name.ifBlank { "নতুন চরিত্র" },
            role = role.trim(),
            personality = personality.trim(),
            relationship = relationship.trim(),
            shape = shape,
            primaryColorHex = primaryColorHex,
            secondaryColorHex = secondaryColorHex,
            voiceStyle = voiceStyle.trim().ifBlank { "স্বাভাবিক ও উষ্ণ" },
            clothingStyle = clothingStyle,
            hairStyle = hairStyle,
            hairColorHex = hairColorHex,
            skinToneHex = skinToneHex,
            accessory = accessory,
            defaultExpression = defaultExpression,
            heightScale = heightScale,
            voicePreset = voicePreset
        )
    }

    val previewSceneChar = remember(previewEntry, previewAction) {
        previewEntry.toSceneCharacter(action = previewAction)
    }

    if (showDeleteConfirm && initialEntry != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("চরিত্রটি মুছবেন?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "\"${initialEntry.name}\" চরিত্রটি সিরিজের খাতা থেকে মুছে ফেলা হবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialEntry.id)
                    }
                ) {
                    Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("থাক", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        StudioTopBar(
            title = if (isEditing) "চরিত্র ডিজাইন" else "নতুন চরিত্র",
            subtitle = seriesTitle,
            onBack = onBack,
            actions = {
                if (onOpenRigging != null) {
                    IconButton(
                        onClick = { onOpenRigging(previewEntry.copy(name = name.ifBlank { previewEntry.name })) },
                        modifier = Modifier.testTag("designer_open_rigging_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = "রিগিং ও AI টেক্সচার খুলুন",
                            tint = StudioViolet
                        )
                    }
                }
                if (isEditing && initialEntry != null && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("designer_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "চরিত্র মুছুন",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )

        // Centered responsive column for phones & tablets
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Live 2D / 3D Preview Stage
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0B0D14),
                    border = BorderStroke(
                        1.dp,
                        (if (is3DMode) StudioViolet else StudioCyan).copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(236.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(is3DMode) {
                                if (is3DMode) {
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        rotationOffsetRad += dragAmount * 0.012f
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawIntoCanvas { canvas ->
                                val native = canvas.nativeCanvas
                                if (is3DMode) {
                                    SceneRenderer3D.drawCharacterPreview3D(
                                        canvas = native,
                                        width = size.width,
                                        height = size.height,
                                        character = previewSceneChar,
                                        timeSec = timeSec,
                                        rotationOffsetRad = rotationOffsetRad
                                    )
                                } else {
                                    SceneRenderer2D.drawCharacterPreview(
                                        canvas = native,
                                        width = size.width,
                                        height = size.height,
                                        character = previewSceneChar,
                                        timeSec = timeSec,
                                        showNamePill = true,
                                        showSpotlight = true
                                    )
                                }
                            }
                        }

                        // Top-left live emotion indicator
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, defaultExpression.color.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = defaultExpression.labelBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = defaultExpression.color,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        // Top-right 2D / 3D mode toggle
                        Surface(
                            onClick = { is3DMode = !is3DMode },
                            shape = RoundedCornerShape(12.dp),
                            color = if (is3DMode) StudioViolet.copy(alpha = 0.88f) else StudioCyan.copy(alpha = 0.88f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("designer_toggle_2d_3d")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewInAr,
                                    contentDescription = "2D বা 3D প্রিভিউ পরিবর্তন",
                                    tint = if (is3DMode) Color.White else Color(0xFF081018),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (is3DMode) "3D মোড" else "2D মোড",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (is3DMode) Color.White else Color(0xFF081018)
                                )
                            }
                        }

                        // Bottom 3D turntable drag hint & reset
                        if (is3DMode) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = "ঘোরাতে বামে-ডানে টানুন",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { rotationOffsetRad = 0f },
                                    modifier = Modifier.testTag("designer_reset_rotation")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "ঘূর্ণন রিসেট করুন",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pose Preview Selector Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CharacterAction.entries.forEach { action ->
                        StudioChipOption(
                            label = action.labelBn,
                            selected = previewAction == action,
                            accentColor = if (is3DMode) StudioViolet else StudioCyan,
                            onClick = { previewAction = action },
                            modifier = Modifier.testTag("pose_${action.id}")
                        )
                    }
                }

                // 3-Tab Customization Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DesignerTabButton(
                        label = "পরিচয়",
                        icon = Icons.Rounded.Person,
                        selected = selectedTab == 0,
                        accent = StudioCyan,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("designer_tab_identity")
                    )
                    DesignerTabButton(
                        label = "মুখাবয়ব",
                        icon = Icons.Rounded.Face,
                        selected = selectedTab == 1,
                        accent = StudioAmber,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("designer_tab_face")
                    )
                    DesignerTabButton(
                        label = "পোশাক",
                        icon = Icons.Rounded.Checkroom,
                        selected = selectedTab == 2,
                        accent = StudioViolet,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("designer_tab_outfit")
                    )
                }

                // Scrollable Tab Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // Identity & Attributes
                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StudioCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedLabelColor = StudioCyan,
                                cursorColor = StudioCyan
                            )
                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    if (it.isNotBlank()) nameError = false
                                },
                                label = { Text("চরিত্রের নাম *") },
                                placeholder = { Text("যেমন: আরিফ, নিলা, তানভীর") },
                                isError = nameError,
                                supportingText = if (nameError) {
                                    { Text("অনুগ্রহ করে চরিত্রের নাম লিখুন") }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("designer_name_input")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = role,
                                    onValueChange = { role = it },
                                    label = { Text("ভূমিকা") },
                                    placeholder = { Text("নায়ক / বন্ধু") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("designer_role_input")
                                )
                                OutlinedTextField(
                                    value = relationship,
                                    onValueChange = { relationship = it },
                                    label = { Text("সম্পর্ক") },
                                    placeholder = { Text("ছোট ভাই / প্রতিবেশী") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("designer_relationship_input")
                                )
                            }

                            OutlinedTextField(
                                value = personality,
                                onValueChange = { personality = it },
                                label = { Text("স্বভাব ও ব্যক্তিত্ব") },
                                placeholder = { Text("যেমন: শান্ত, কৌতূহলী, সাহসী ও সহানুভূতিশীল") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("designer_personality_input")
                            )

                            SectionLabel("কণ্ঠের ধরন")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VoiceStylePresets.forEach { preset ->
                                    StudioChipOption(
                                        label = preset,
                                        selected = voiceStyle == preset,
                                        accentColor = StudioCyan,
                                        onClick = { voiceStyle = preset }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = voiceStyle,
                                onValueChange = { voiceStyle = it },
                                label = { Text("নিজস্ব কণ্ঠ নির্দেশনা") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            SectionLabel("লকড TTS ভয়েস প্রিসেট (সব পর্বে স্বয়ংক্রিয়ভাবে ব্যবহৃত হবে)")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VoicePreset.entries.forEach { vp ->
                                    StudioChipOption(
                                        label = vp.labelBn,
                                        selected = voicePreset == vp,
                                        accentColor = StudioViolet,
                                        onClick = { voicePreset = vp },
                                        modifier = Modifier.testTag("designer_voice_preset_${vp.id}")
                                    )
                                }
                            }

                            SectionLabel("চরিত্রের গড়ন (Body Shape)")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CharacterShape.entries.forEach { sh ->
                                    StudioChipOption(
                                        label = sh.labelBn,
                                        selected = shape == sh,
                                        accentColor = StudioCyan,
                                        onClick = { shape = sh },
                                        modifier = Modifier.testTag("shape_${sh.id}")
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "উচ্চতা ও স্কেল",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${(heightScale * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = StudioCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = heightScale,
                                        onValueChange = { heightScale = it },
                                        valueRange = 0.75f..1.35f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = StudioCyan,
                                            activeTrackColor = StudioCyan
                                        ),
                                        modifier = Modifier.testTag("designer_height_slider")
                                    )
                                }
                            }
                        }

                        1 -> {
                            // Expressions & Head
                            SectionLabel("মুখের ভাব / অভিব্যক্তি")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EmotionType.entries.forEach { emotion ->
                                    StudioChipOption(
                                        label = emotion.labelBn,
                                        selected = defaultExpression == emotion,
                                        accentColor = emotion.color,
                                        onClick = { defaultExpression = emotion },
                                        modifier = Modifier.testTag("emotion_${emotion.id}")
                                    )
                                }
                            }

                            if (shape == CharacterShape.HUMAN) {
                                SectionLabel("ত্বকের রঙ (Skin Tone)")
                                ColorSwatchRow(
                                    colorsHex = SkinTonePalette,
                                    selectedHex = skinToneHex,
                                    onSelect = { skinToneHex = it },
                                    tagPrefix = "skin"
                                )

                                SectionLabel("চুলের ধরন (Hair Style)")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HairStyle.entries.forEach { hs ->
                                        StudioChipOption(
                                            label = hs.labelBn,
                                            selected = hairStyle == hs,
                                            accentColor = StudioAmber,
                                            onClick = { hairStyle = hs },
                                            modifier = Modifier.testTag("hair_${hs.id}")
                                        )
                                    }
                                }

                                SectionLabel("চুলের রঙ")
                                ColorSwatchRow(
                                    colorsHex = HairColorPalette,
                                    selectedHex = hairColorHex,
                                    onSelect = { hairColorHex = it },
                                    tagPrefix = "hair_color"
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = StudioAmber.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "চুলের স্টাইল ও ত্বকের রঙ মানুষ (Human) গড়নের ক্ষেত্রে প্রযোজ্য। অভিব্যক্তি সব গড়নেই দেখাবে!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }

                        else -> {
                            // Clothing & Accessories
                            if (shape == CharacterShape.HUMAN) {
                                SectionLabel("পোশাকের ধরন")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ClothingStyle.entries.forEach { cs ->
                                        StudioChipOption(
                                            label = cs.labelBn,
                                            selected = clothingStyle == cs,
                                            accentColor = StudioViolet,
                                            onClick = { clothingStyle = cs },
                                            modifier = Modifier.testTag("clothing_${cs.id}")
                                        )
                                    }
                                }
                            }

                            SectionLabel("মূল রঙ / পোশাকের রঙ")
                            ColorSwatchRow(
                                colorsHex = OutfitPalette,
                                selectedHex = primaryColorHex,
                                onSelect = { primaryColorHex = it },
                                tagPrefix = "primary_color"
                            )

                            SectionLabel("দ্বিতীয় / বর্ডার রঙ")
                            ColorSwatchRow(
                                colorsHex = SecondaryPalette,
                                selectedHex = secondaryColorHex,
                                onSelect = { secondaryColorHex = it },
                                tagPrefix = "secondary_color"
                            )

                            SectionLabel("অ্যাক্সেসরি (আনুষঙ্গিক)")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AccessoryStyle.entries.forEach { acc ->
                                    StudioChipOption(
                                        label = acc.labelBn,
                                        selected = accessory == acc,
                                        accentColor = StudioViolet,
                                        onClick = { accessory = acc },
                                        modifier = Modifier.testTag("accessory_${acc.id}")
                                    )
                                }
                            }

                            if (onOpenRigging != null) {
                                Surface(
                                    onClick = { onOpenRigging(previewEntry.copy(name = name.ifBlank { previewEntry.name })) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = StudioViolet.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("outfit_tab_open_rigging")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccessibilityNew,
                                            contentDescription = null,
                                            tint = StudioViolet
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "রিগিং ও AI টেক্সচার স্টুডিও",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "জয়েন্ট পোজ, কেপ, প্যাটার্ন ও Gemini AI কাপড়ের টেক্সচার",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        // Sticky Bottom Save Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isEditing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { syncToEpisodes = !syncToEpisodes }
                                .padding(horizontal = 4.dp)
                                .testTag("designer_sync_checkbox")
                        ) {
                            Checkbox(
                                checked = syncToEpisodes,
                                onCheckedChange = { syncToEpisodes = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = StudioCyan,
                                    checkmarkColor = Color(0xFF081018)
                                )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "আগের তৈরি পর্বগুলোতেও এই লুক আপডেট করুন",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    StudioPrimaryButton(
                        text = if (isEditing) "পরিবর্তন সেভ করুন" else "চরিত্র সেভ করুন",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            if (name.isBlank()) {
                                nameError = true
                                selectedTab = 0
                            } else {
                                onSave(
                                    previewEntry.copy(name = name.trim()),
                                    isEditing && syncToEpisodes
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_character_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun DesignerTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun ColorSwatchRow(
    colorsHex: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        colorsHex.forEachIndexed { idx, hex ->
            val color = StudioJsonCodec.parseColorSafe(hex, StudioCyan)
            val isSelected = selectedHex.equals(hex, ignoreCase = true)
            val checkColor = if (color.luminance() > 0.55f) Color(0xFF0B0D14) else Color.White

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onSelect(hex) }
                    .padding(4.dp)
                    .testTag("${tagPrefix}_$idx")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (isSelected) 40.dp else 36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "নির্বাচিত রঙ",
                            tint = checkColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
