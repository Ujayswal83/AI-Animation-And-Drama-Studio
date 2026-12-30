package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterRigConfig
import com.example.data.model.CharacterShape
import com.example.data.model.ClothingStyle
import com.example.data.model.CostumePattern
import com.example.data.model.CustomCostumeConfig
import com.example.data.model.EmblemStyle
import com.example.data.model.EmotionType
import com.example.data.model.RigJoint
import com.example.data.model.RigPosePreset
import com.example.data.model.StudioJsonCodec
import com.example.data.model.TrimStyle
import com.example.ui.components.StudioChipOption
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioTopBar
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

sealed interface TextureGenUiState {
    data object Idle : TextureGenUiState
    data object Loading : TextureGenUiState
    data class Success(val filePath: String, val prompt: String) : TextureGenUiState
    data class Error(val message: String) : TextureGenUiState
}

private val CostumeColors = listOf(
    "#22D3EE", "#A855F7", "#F59E0B", "#10B981",
    "#EF4444", "#3B82F6", "#EC4899", "#F8FAFC"
)

private val CapeColors = listOf(
    "#A855F7", "#EF4444", "#1E293B", "#22D3EE", "#F59E0B", "#10B981"
)

private val TextureInspirationPrompts = listOf(
    "জামদানি সিল্ক সোনালি নকশা" to "Traditional Bangladeshi Jamdani silk weave with delicate golden geometric floral motifs",
    "রয়্যাল ব্রোকেড কারুকাজ" to "Royal velvet brocade fabric with ornate metallic gold filigree embroidery",
    "সাইবার নিয়ন হেক্সাগন" to "Futuristic cybernetic armor cloth with subtle glowing hexagonal circuit lines",
    "বাংলা ফোক ফুল ও লতা" to "Colorful Bengali folk alpana floral vine textile pattern",
    "রাজকীয় ডোরাকাটা তাঁত" to "Handloom Bengali tant cotton striped pattern with crisp woven threads",
    "গ্যালাক্সি স্টার ফ্যাব্রিক" to "Deep cosmic nebula fabric pattern with tiny sparkling gold constellations"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterRiggingScreen(
    title: String,
    initialEntry: CharacterBibleEntry?,
    hasParentSeries: Boolean,
    textureGenState: TextureGenUiState,
    onGenerateTexture: (prompt: String, clothingLabel: String, primaryHex: String, secondaryHex: String) -> Unit,
    onCancelTextureGen: () -> Unit,
    onClearTextureState: () -> Unit,
    onBack: () -> Unit,
    onSave: (entry: CharacterBibleEntry, syncToEpisodes: Boolean) -> Unit
) {
    BackHandler {
        onCancelTextureGen()
        onBack()
    }

    val baseEntry = remember(initialEntry) {
        initialEntry ?: CharacterBibleEntry(
            id = UUID.randomUUID().toString(),
            name = "নতুন হিরো",
            role = "প্রধান চরিত্র",
            personality = "সাহসী ও কল্পনাপ্রবণ",
            relationship = "",
            clothingStyle = ClothingStyle.PANJABI,
            primaryColorHex = "#22D3EE",
            secondaryColorHex = "#F59E0B"
        )
    }

    var charName by remember(baseEntry) { mutableStateOf(baseEntry.name) }
    var shape by remember(baseEntry) { mutableStateOf(baseEntry.shape) }
    var clothingStyle by remember(baseEntry) { mutableStateOf(baseEntry.clothingStyle) }
    var primaryColorHex by remember(baseEntry) { mutableStateOf(baseEntry.primaryColorHex) }
    var secondaryColorHex by remember(baseEntry) { mutableStateOf(baseEntry.secondaryColorHex) }
    var defaultExpression by remember(baseEntry) { mutableStateOf(baseEntry.defaultExpression) }
    var heightScale by remember(baseEntry) { mutableFloatStateOf(baseEntry.heightScale) }
    var rig by remember(baseEntry) { mutableStateOf(baseEntry.rig) }
    var costume by remember(baseEntry) { mutableStateOf(baseEntry.costume) }
    var texturePrompt by remember(baseEntry) {
        mutableStateOf(
            baseEntry.costume.texturePrompt.ifBlank {
                "Traditional Bangladeshi Jamdani silk weave with delicate golden motifs"
            }
        )
    }

    // Stage preview controls
    var is3DMode by remember { mutableStateOf(true) }
    var showBoneOverlay by remember { mutableStateOf(true) }
    var activeJoint by remember { mutableStateOf(RigJoint.RIGHT_ARM) }
    var previewAction by remember { mutableStateOf(CharacterAction.IDLE) }
    var rotationOffsetRad by remember { mutableFloatStateOf(0f) }
    var timeSec by remember { mutableFloatStateOf(0f) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=রিগিং, 1=অনুপাত, 2=কস্টিউম, 3=AI টেক্সচার
    var syncToEpisodes by remember { mutableStateOf(hasParentSeries) }
    var loadingElapsedSec by remember { mutableIntStateOf(0) }

    // Apply newly generated AI texture path straight into costume
    LaunchedEffect(textureGenState) {
        if (textureGenState is TextureGenUiState.Success) {
            costume = costume.copy(
                texturePath = textureGenState.filePath,
                texturePrompt = textureGenState.prompt
            )
        }
    }

    // Track elapsed seconds while AI image generates (realistic 30-60s expectation)
    LaunchedEffect(textureGenState is TextureGenUiState.Loading) {
        loadingElapsedSec = 0
        if (textureGenState is TextureGenUiState.Loading) {
            while (true) {
                delay(1000L)
                loadingElapsedSec++
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(33L)
            timeSec += 0.033f
        }
    }

    val liveEntry = remember(
        baseEntry, charName, shape, clothingStyle, primaryColorHex, secondaryColorHex,
        defaultExpression, heightScale, rig, costume
    ) {
        baseEntry.copy(
            name = charName.ifBlank { "কাস্টম চরিত্র" },
            shape = shape,
            clothingStyle = clothingStyle,
            primaryColorHex = primaryColorHex,
            secondaryColorHex = secondaryColorHex,
            defaultExpression = defaultExpression,
            heightScale = heightScale,
            rig = rig,
            costume = costume
        )
    }

    val previewChar = remember(liveEntry, previewAction) {
        liveEntry.toSceneCharacter(action = previewAction)
    }

    val loadedTexturePreview = remember(costume.texturePath) {
        val path = costume.texturePath ?: return@remember null
        runCatching {
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        StudioTopBar(
            title = "রিগিং ও কস্টিউম",
            subtitle = "$title • ${if (is3DMode) "3D স্কেলেটন" else "2D স্কেলেটন"}",
            onBack = {
                onCancelTextureGen()
                onBack()
            },
            actions = {
                IconButton(
                    onClick = { rig = CharacterRigConfig() },
                    modifier = Modifier.testTag("rig_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "রিগ রিসেট করুন",
                        tint = StudioCyan
                    )
                }
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
            ) {
                // Interactive 2D / 3D Rigging Stage
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0A0D15),
                    border = BorderStroke(
                        1.dp,
                        (if (is3DMode) StudioViolet else StudioCyan).copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(254.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(is3DMode) {
                                if (is3DMode) {
                                    detectHorizontalDragGestures { _, drag ->
                                        rotationOffsetRad += drag * 0.014f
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
                                        character = previewChar,
                                        timeSec = timeSec,
                                        rotationOffsetRad = rotationOffsetRad,
                                        showBoneOverlay = showBoneOverlay,
                                        activeJoint = if (activeTab == 0) activeJoint else null
                                    )
                                } else {
                                    SceneRenderer2D.drawCharacterPreview(
                                        canvas = native,
                                        width = size.width,
                                        height = size.height,
                                        character = previewChar,
                                        timeSec = timeSec,
                                        showNamePill = false,
                                        showSpotlight = true,
                                        showBoneOverlay = showBoneOverlay,
                                        activeJoint = if (activeTab == 0) activeJoint else null
                                    )
                                }
                            }
                        }

                        // Top-left Bone overlay toggle
                        Surface(
                            onClick = { showBoneOverlay = !showBoneOverlay },
                            shape = RoundedCornerShape(999.dp),
                            color = if (showBoneOverlay) StudioAmber.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("rig_toggle_bones")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessibilityNew,
                                    contentDescription = "স্কেলেটন বোন দেখান বা লুকান",
                                    tint = if (showBoneOverlay) Color(0xFF0B0D14) else StudioAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (showBoneOverlay) "বোন চালু" else "বোন বন্ধ",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showBoneOverlay) Color(0xFF0B0D14) else Color.White
                                )
                            }
                        }

                        // Top-right 2D / 3D toggle
                        Surface(
                            onClick = { is3DMode = !is3DMode },
                            shape = RoundedCornerShape(999.dp),
                            color = if (is3DMode) StudioViolet.copy(alpha = 0.9f) else StudioCyan.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("rig_toggle_2d_3d")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewInAr,
                                    contentDescription = "2D বা 3D মোড বদলান",
                                    tint = if (is3DMode) Color.White else Color(0xFF081018),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (is3DMode) "3D" else "2D",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (is3DMode) Color.White else Color(0xFF081018)
                                )
                            }
                        }

                        // Bottom live badges
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (is3DMode) {
                                StudioPillBadge(text = "ঘোরাতে বামে-ডানে টানুন", color = StudioViolet)
                            } else {
                                StudioPillBadge(text = previewAction.labelBn, color = StudioCyan)
                            }
                            if (!costume.texturePath.isNullOrBlank()) {
                                StudioPillBadge(text = "AI টেক্সচার ✓", color = StudioSuccess)
                            }
                        }
                    }
                }

                // 4-Tab Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RigTabButton(
                        label = "রিগিং",
                        icon = Icons.Rounded.AccessibilityNew,
                        selected = activeTab == 0,
                        accent = StudioCyan,
                        onClick = { activeTab = 0 },
                        modifier = Modifier.weight(1f).testTag("rig_tab_joints")
                    )
                    RigTabButton(
                        label = "অনুপাত",
                        icon = Icons.Rounded.Straighten,
                        selected = activeTab == 1,
                        accent = StudioAmber,
                        onClick = { activeTab = 1 },
                        modifier = Modifier.weight(1f).testTag("rig_tab_scale")
                    )
                    RigTabButton(
                        label = "কস্টিউম",
                        icon = Icons.Rounded.Checkroom,
                        selected = activeTab == 2,
                        accent = StudioViolet,
                        onClick = { activeTab = 2 },
                        modifier = Modifier.weight(1f).testTag("rig_tab_costume")
                    )
                    RigTabButton(
                        label = "টেক্সচার",
                        icon = Icons.Rounded.Texture,
                        selected = activeTab == 3,
                        accent = StudioSuccess,
                        onClick = { activeTab = 3 },
                        modifier = Modifier.weight(1f).testTag("rig_tab_ai_texture")
                    )
                }

                // Scrollable Inspector Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            if (!hasParentSeries) {
                                OutlinedTextField(
                                    value = charName,
                                    onValueChange = { charName = it },
                                    label = { Text("চরিত্রের নাম") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = StudioCyan,
                                        focusedLabelColor = StudioCyan,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("rig_char_name_input")
                                )
                            }

                            RigSectionTitle("এক-ট্যাপ পোজ প্রিসেট")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RigPosePreset.entries.forEach { preset ->
                                    StudioChipOption(
                                        label = preset.labelBn,
                                        selected = false,
                                        accentColor = StudioCyan,
                                        onClick = { rig = preset.toRigConfig(rig) },
                                        modifier = Modifier.testTag("pose_preset_${preset.id}")
                                    )
                                }
                            }

                            RigSectionTitle("অ্যানিমেশন প্রিভিউ")
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CharacterAction.entries.forEach { act ->
                                    StudioChipOption(
                                        label = act.labelBn,
                                        selected = previewAction == act,
                                        accentColor = StudioAmber,
                                        onClick = { previewAction = act }
                                    )
                                }
                            }

                            RigSectionTitle("জয়েন্ট বেছে নিন (বোন হাইলাইট হবে)")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RigJoint.entries.forEach { joint ->
                                    StudioChipOption(
                                        label = joint.labelBn,
                                        selected = activeJoint == joint,
                                        accentColor = StudioAmber,
                                        onClick = { activeJoint = joint },
                                        modifier = Modifier.testTag("joint_${joint.id}")
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    when (activeJoint) {
                                        RigJoint.HEAD -> {
                                            RigSliderRow("মাথা কাত (Tilt)", rig.headTilt, -35f..35f, "°") {
                                                rig = rig.copy(headTilt = it)
                                            }
                                            RigSliderRow("মাথা নত (Nod)", rig.headNod, -25f..25f, "°") {
                                                rig = rig.copy(headNod = it)
                                            }
                                        }
                                        RigJoint.TORSO -> {
                                            RigSliderRow("কোমর ঝোঁক (Torso Lean)", rig.torsoLean, -30f..30f, "°") {
                                                rig = rig.copy(torsoLean = it)
                                            }
                                        }
                                        RigJoint.LEFT_ARM -> {
                                            RigSliderRow("বাম কাঁধ", rig.leftShoulder, -140f..140f, "°") {
                                                rig = rig.copy(leftShoulder = it)
                                            }
                                            RigSliderRow("বাম কনুই", rig.leftElbow, -120f..120f, "°") {
                                                rig = rig.copy(leftElbow = it)
                                            }
                                        }
                                        RigJoint.RIGHT_ARM -> {
                                            RigSliderRow("ডান কাঁধ", rig.rightShoulder, -140f..140f, "°") {
                                                rig = rig.copy(rightShoulder = it)
                                            }
                                            RigSliderRow("ডান কনুই", rig.rightElbow, -120f..120f, "°") {
                                                rig = rig.copy(rightElbow = it)
                                            }
                                        }
                                        RigJoint.LEFT_LEG -> {
                                            RigSliderRow("বাম উরু (Hip)", rig.leftHip, -70f..70f, "°") {
                                                rig = rig.copy(leftHip = it)
                                            }
                                            RigSliderRow("বাম হাঁটু (Knee)", rig.leftKnee, -10f..100f, "°") {
                                                rig = rig.copy(leftKnee = it)
                                            }
                                        }
                                        RigJoint.RIGHT_LEG -> {
                                            RigSliderRow("ডান উরু (Hip)", rig.rightHip, -70f..70f, "°") {
                                                rig = rig.copy(rightHip = it)
                                            }
                                            RigSliderRow("ডান হাঁটু (Knee)", rig.rightKnee, -10f..100f, "°") {
                                                rig = rig.copy(rightKnee = it)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            RigSectionTitle("বোন ও শরীরের অনুপাত")
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RigSliderRow("মাথার আকার", rig.headScale * 100f, 80f..130f, "%") {
                                        rig = rig.copy(headScale = it / 100f)
                                    }
                                    RigSliderRow("কাঁধের চওড়া", rig.shoulderWidth * 100f, 80f..135f, "%") {
                                        rig = rig.copy(shoulderWidth = it / 100f)
                                    }
                                    RigSliderRow("হাত-পায়ের দৈর্ঘ্য", rig.limbLength * 100f, 80f..130f, "%") {
                                        rig = rig.copy(limbLength = it / 100f)
                                    }
                                    RigSliderRow("মোট উচ্চতা", heightScale * 100f, 75f..135f, "%") {
                                        heightScale = it / 100f
                                    }
                                }
                            }

                            RigSectionTitle("চরিত্রের ধরন")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CharacterShape.entries.forEach { sh ->
                                    StudioChipOption(
                                        label = sh.labelBn,
                                        selected = shape == sh,
                                        accentColor = StudioCyan,
                                        onClick = { shape = sh }
                                    )
                                }
                            }

                            RigSectionTitle("মুখের অভিব্যক্তি")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                EmotionType.entries.forEach { em ->
                                    StudioChipOption(
                                        label = em.labelBn,
                                        selected = defaultExpression == em,
                                        accentColor = em.color,
                                        onClick = { defaultExpression = em }
                                    )
                                }
                            }
                        }

                        2 -> {
                            RigSectionTitle("পোশাকের সিলুয়েট")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClothingStyle.entries.forEach { cs ->
                                    StudioChipOption(
                                        label = cs.labelBn,
                                        selected = clothingStyle == cs,
                                        accentColor = StudioViolet,
                                        onClick = { clothingStyle = cs }
                                    )
                                }
                            }

                            RigSectionTitle("মূল রঙ")
                            RigColorSwatches(CostumeColors, primaryColorHex) { primaryColorHex = it }
                            RigSectionTitle("দ্বিতীয় / নকশা রঙ")
                            RigColorSwatches(CostumeColors, secondaryColorHex) { secondaryColorHex = it }

                            RigSectionTitle("কাপড়ের ভেক্টর প্যাটার্ন")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CostumePattern.entries.forEach { pat ->
                                    StudioChipOption(
                                        label = pat.labelBn,
                                        selected = costume.pattern == pat,
                                        accentColor = StudioViolet,
                                        onClick = { costume = costume.copy(pattern = pat) },
                                        modifier = Modifier.testTag("pattern_${pat.id}")
                                    )
                                }
                            }
                            if (costume.pattern != CostumePattern.SOLID) {
                                RigSliderRow("প্যাটার্ন গাঢ়তা", costume.patternOpacity * 100f, 10f..100f, "%") {
                                    costume = costume.copy(patternOpacity = it / 100f)
                                }
                            }

                            RigSectionTitle("বর্ডার ও ট্রিম স্টাইল")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TrimStyle.entries.forEach { tr ->
                                    StudioChipOption(
                                        label = tr.labelBn,
                                        selected = costume.trimStyle == tr,
                                        accentColor = StudioAmber,
                                        onClick = { costume = costume.copy(trimStyle = tr) }
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("রাজকীয় কেপ / উত্তরীয়", style = MaterialTheme.typography.titleSmall)
                                        Switch(
                                            checked = costume.capeEnabled,
                                            onCheckedChange = { costume = costume.copy(capeEnabled = it) },
                                            colors = SwitchDefaults.colors(checkedTrackColor = StudioViolet),
                                            modifier = Modifier.testTag("costume_cape_switch")
                                        )
                                    }
                                    AnimatedVisibility(visible = costume.capeEnabled) {
                                        RigColorSwatches(CapeColors, costume.capeColorHex) {
                                            costume = costume.copy(capeColorHex = it)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("সোনালি বেল্ট / কোমরবন্ধ", style = MaterialTheme.typography.titleSmall)
                                        Switch(
                                            checked = costume.beltEnabled,
                                            onCheckedChange = { costume = costume.copy(beltEnabled = it) },
                                            colors = SwitchDefaults.colors(checkedTrackColor = StudioAmber),
                                            modifier = Modifier.testTag("costume_belt_switch")
                                        )
                                    }
                                }
                            }

                            RigSectionTitle("বুকের প্রতীক (Emblem)")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                EmblemStyle.entries.forEach { em ->
                                    StudioChipOption(
                                        label = em.labelBn,
                                        selected = costume.emblemStyle == em,
                                        accentColor = StudioAmber,
                                        onClick = { costume = costume.copy(emblemStyle = em) }
                                    )
                                }
                            }
                            if (costume.emblemStyle != EmblemStyle.NONE) {
                                RigColorSwatches(CostumeColors, costume.emblemColorHex) {
                                    costume = costume.copy(emblemColorHex = it)
                                }
                            }
                        }

                        else -> {
                            // AI Fabric Texture Generation via Firebase AI Logic (gemini-nano-banana-2.1)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSuccess.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioSuccess)
                                        Text(
                                            text = "AI কস্টিউম টেক্সচার জেনারেটর",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Gemini Nano Banana 2.1 দিয়ে সিমলেস কাপড়ের টেক্সচার তৈরি করে সরাসরি 2D ও 3D পোশাকে লাগান।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            RigSectionTitle("দ্রুত অনুপ্রেরণা")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextureInspirationPrompts.forEach { (labelBn, engPrompt) ->
                                    StudioChipOption(
                                        label = labelBn,
                                        selected = texturePrompt == engPrompt,
                                        accentColor = StudioSuccess,
                                        onClick = { texturePrompt = engPrompt }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = texturePrompt,
                                onValueChange = { texturePrompt = it },
                                label = { Text("টেক্সচারের বিবরণ (বাংলা বা ইংরেজি)") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioSuccess,
                                    focusedLabelColor = StudioSuccess,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("ai_texture_prompt_input")
                            )

                            val isLoading = textureGenState is TextureGenUiState.Loading
                            if (isLoading) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = StudioCyan,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "AI টেক্সচার তৈরি হচ্ছে (${loadingElapsedSec}s)...",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = StudioCyan
                                            )
                                            Text(
                                                text = "সাধারণত ৩০–৬০ সেকেন্ড সময় লাগতে পারে",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = onCancelTextureGen) {
                                            Icon(
                                                Icons.Rounded.Cancel,
                                                contentDescription = "বাতিল করুন",
                                                tint = StudioError
                                            )
                                        }
                                    }
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (texturePrompt.isNotBlank()) {
                                            onGenerateTexture(
                                                texturePrompt,
                                                clothingStyle.labelBn,
                                                primaryColorHex,
                                                secondaryColorHex
                                            )
                                        }
                                    },
                                    enabled = texturePrompt.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StudioSuccess,
                                        contentColor = Color(0xFF07130E)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("generate_ai_texture_button")
                                ) {
                                    Icon(Icons.Rounded.Texture, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("AI টেক্সচার জেনারেট করুন", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (textureGenState is TextureGenUiState.Error) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = StudioError.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StudioError.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth().testTag("ai_texture_error_card")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioError)
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "টেক্সচার তৈরি ব্যর্থ হয়েছে",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = StudioError,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = textureGenState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            if (loadedTexturePreview != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, StudioSuccess.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Image(
                                                bitmap = loadedTexturePreview.asImageBitmap(),
                                                contentDescription = "তৈরি করা AI টেক্সচার সোয়াচ",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(1.dp, StudioSuccess, RoundedCornerShape(12.dp))
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("সক্রিয় ফ্যাব্রিক টেক্সচার", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = costume.texturePrompt.ifBlank { "কাস্টম AI টেক্সচার" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    costume = costume.copy(texturePath = null, texturePrompt = "")
                                                    onClearTextureState()
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "টেক্সচার সরান",
                                                    tint = StudioError,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        RigSliderRow("টেক্সচার টাইলিং স্কেল", costume.textureScale * 100f, 50f..250f, "%") {
                                            costume = costume.copy(textureScale = it / 100f)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        // Sticky Save Footer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 700.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hasParentSeries) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { syncToEpisodes = !syncToEpisodes }
                                .padding(horizontal = 4.dp)
                        ) {
                            Checkbox(
                                checked = syncToEpisodes,
                                onCheckedChange = { syncToEpisodes = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = StudioCyan,
                                    checkmarkColor = Color(0xFF081018)
                                )
                            )
                            Text(
                                text = "পর্বগুলোতেও এই রিগ ও কস্টিউম আপডেট করুন",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    StudioPrimaryButton(
                        text = if (hasParentSeries) "রিগ ও কস্টিউম সেভ করুন" else "স্টুডিও লাইব্রেরিতে সেভ করুন",
                        icon = Icons.Rounded.Save,
                        onClick = { onSave(liveEntry, hasParentSeries && syncToEpisodes) },
                        modifier = Modifier.fillMaxWidth().testTag("save_rig_costume_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun RigTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RigSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun RigSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "${value.toInt()}$unit",
                style = MaterialTheme.typography.labelMedium,
                color = StudioCyan,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = StudioCyan,
                activeTrackColor = StudioCyan
            )
        )
    }
}

@Composable
private fun RigColorSwatches(
    hexList: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        hexList.forEach { hex ->
            val color = StudioJsonCodec.parseColorSafe(hex, StudioCyan)
            val selected = selectedHex.equals(hex, ignoreCase = true)
            val checkTint = if (color.luminance() > 0.55f) Color(0xFF0B0D14) else Color.White
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onSelect(hex) }
                    .padding(4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (selected) 38.dp else 34.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "নির্বাচিত রঙ",
                            tint = checkTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
