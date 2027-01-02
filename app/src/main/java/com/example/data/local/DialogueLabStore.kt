package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.VoiceAgeProfile
import com.example.data.model.AccessoryStyle
import com.example.data.model.BackgroundTheme
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterShape
import com.example.data.model.ClothingStyle
import com.example.data.model.EmotionType
import com.example.data.model.HairStyle
import com.example.data.model.SfxPreset
import com.example.data.model.VoiceEffect
import com.example.data.model.VoicePreset
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class CustomSoundItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val filePath: String,
    val isLooping: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

data class CustomVoiceCharacter(
    val id: String = "custom_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val role: String,
    val ageProfile: VoiceAgeProfile = VoiceAgeProfile.ADULT,
    val pitch: Float = 1.0f,
    val speechRate: Float = 0.95f,
    val colorHex: String = "#0EA5E9",
    val clothingStyle: ClothingStyle = ClothingStyle.PANJABI,
    val hairStyle: HairStyle = HairStyle.SHORT,
    val skinToneHex: String = "#DFA572",
    val accessory: AccessoryStyle = AccessoryStyle.NONE
) {
    fun toBibleEntry(): CharacterBibleEntry = CharacterBibleEntry(
        id = id,
        name = name,
        role = role,
        personality = "${ageProfile.labelBn} কণ্ঠ • কাস্টম চরিত্র",
        relationship = role,
        shape = CharacterShape.HUMAN,
        primaryColorHex = colorHex,
        secondaryColorHex = "#FBBF24",
        voiceStyle = ageProfile.labelBn,
        clothingStyle = clothingStyle,
        hairStyle = hairStyle,
        hairColorHex = if (ageProfile == VoiceAgeProfile.ELDER) "#CBD5E1" else "#1C1917",
        skinToneHex = skinToneHex,
        accessory = accessory,
        defaultExpression = EmotionType.CALM,
        heightScale = when (ageProfile) {
            VoiceAgeProfile.CHILD -> 0.76f
            VoiceAgeProfile.ELDER -> 0.94f
            else -> 1.0f
        },
        voicePreset = when (ageProfile) {
            VoiceAgeProfile.CHILD -> VoicePreset.CHEERFUL_KID
            VoiceAgeProfile.YOUTH -> VoicePreset.YOUTH
            VoiceAgeProfile.ELDER -> VoicePreset.DRAMATIC_DEEP
            VoiceAgeProfile.ADULT -> VoicePreset.NATURAL
        }
    )
}

data class DialogueLabLine(
    val id: String = UUID.randomUUID().toString(),
    val speakerId: String,
    val speakerName: String,
    val text: String,
    val backgroundTheme: BackgroundTheme = BackgroundTheme.VILLAGE_HOMESTEAD,
    val sfxPreset: SfxPreset = SfxPreset.NONE,
    val customSfxId: String? = null,
    val emotion: EmotionType = EmotionType.CALM,
    val ageProfile: VoiceAgeProfile = VoiceAgeProfile.ADULT,
    val pitch: Float = 1.0f,
    val speechRate: Float = 0.95f,
    val durationSec: Double = 5.0,
    val voiceAudioPath: String? = null,
    val voiceEffect: VoiceEffect = VoiceEffect.NONE
)

/**
 * Persistent local storage for:
 * - Imported custom MP3/WAV/M4A SFX & ambience files
 * - User-created custom Bangladeshi characters (চাচা, ফুপু, বন্ধু, দোকানদার, হকার...)
 * - Dialogue Lab per-line script draft (so edits survive closing the screen)
 */
object DialogueLabStore {

    private const val PREFS = "dialogue_lab_store_prefs"
    private const val KEY_CUSTOM_SOUNDS = "custom_sounds_json"
    private const val KEY_CUSTOM_CHARS = "custom_characters_json"
    private const val KEY_DRAFT_LINES = "draft_lines_json"

    fun importAudioToLibrary(context: Context, uri: Uri, customLabel: String? = null): CustomSoundItem? {
        return runCatching {
            val dir = File(context.filesDir, "custom_sfx").apply { mkdirs() }
            val resolvedName = customLabel?.trim()?.takeIf { it.isNotEmpty() }
                ?: queryDisplayName(context, uri)
                ?: "নিজস্ব শব্দ"
            val ext = resolvedName.substringAfterLast('.', "m4a")
                .lowercase()
                .takeIf { it in setOf("mp3", "wav", "m4a", "ogg", "aac") } ?: "m4a"
            val outFile = File(dir, "sfx_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            if (!outFile.exists() || outFile.length() < 64L) return null

            val cleanTitle = resolvedName.substringBeforeLast('.').ifBlank { "নিজস্ব শব্দ" }
            val item = CustomSoundItem(
                name = cleanTitle,
                filePath = outFile.absolutePath,
                isLooping = true
            )
            val updated = listOf(item) + getCustomSounds(context)
            saveCustomSounds(context, updated)
            item
        }.getOrNull()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    fun getCustomSounds(context: Context): List<CustomSoundItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM_SOUNDS, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val path = o.optString("filePath")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            CustomSoundItem(
                                id = o.optString("id", UUID.randomUUID().toString()),
                                name = o.optString("name", "নিজস্ব শব্দ"),
                                filePath = path,
                                isLooping = o.optBoolean("isLooping", true),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun deleteCustomSound(context: Context, id: String): List<CustomSoundItem> {
        val current = getCustomSounds(context)
        val target = current.firstOrNull { it.id == id }
        if (target != null) runCatching { File(target.filePath).delete() }
        val updated = current.filterNot { it.id == id }
        saveCustomSounds(context, updated)
        return updated
    }

    private fun saveCustomSounds(context: Context, list: List<CustomSoundItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("filePath", item.filePath)
                put("isLooping", item.isLooping)
                put("createdAt", item.createdAt)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CUSTOM_SOUNDS, arr.toString()).apply()
    }

    fun getCustomCharacters(context: Context): List<CustomVoiceCharacter> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM_CHARS, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CustomVoiceCharacter(
                            id = o.optString("id", "custom_${UUID.randomUUID().toString().take(8)}"),
                            name = o.optString("name", "নতুন চরিত্র"),
                            role = o.optString("role", "চরিত্র"),
                            ageProfile = VoiceAgeProfile.fromId(o.optString("ageProfile")),
                            pitch = o.optDouble("pitch", 1.0).toFloat().coerceIn(0.65f, 1.55f),
                            speechRate = o.optDouble("speechRate", 0.95).toFloat().coerceIn(0.65f, 1.40f),
                            colorHex = o.optString("colorHex", "#0EA5E9"),
                            clothingStyle = ClothingStyle.fromId(o.optString("clothingStyle", "panjabi")),
                            hairStyle = HairStyle.fromId(o.optString("hairStyle", "short")),
                            skinToneHex = o.optString("skinToneHex", "#DFA572"),
                            accessory = AccessoryStyle.fromId(o.optString("accessory", "none"))
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addOrUpdateCustomCharacter(context: Context, character: CustomVoiceCharacter): List<CustomVoiceCharacter> {
        val existing = getCustomCharacters(context).filterNot { it.id == character.id }
        val updated = listOf(character) + existing
        saveCustomCharacters(context, updated)
        return updated
    }

    fun deleteCustomCharacter(context: Context, id: String): List<CustomVoiceCharacter> {
        val updated = getCustomCharacters(context).filterNot { it.id == id }
        saveCustomCharacters(context, updated)
        return updated
    }

    private fun saveCustomCharacters(context: Context, list: List<CustomVoiceCharacter>) {
        val arr = JSONArray()
        list.forEach { ch ->
            arr.put(JSONObject().apply {
                put("id", ch.id)
                put("name", ch.name)
                put("role", ch.role)
                put("ageProfile", ch.ageProfile.id)
                put("pitch", ch.pitch.toDouble())
                put("speechRate", ch.speechRate.toDouble())
                put("colorHex", ch.colorHex)
                put("clothingStyle", ch.clothingStyle.id)
                put("hairStyle", ch.hairStyle.id)
                put("skinToneHex", ch.skinToneHex)
                put("accessory", ch.accessory.id)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CUSTOM_CHARS, arr.toString()).apply()
    }

    fun defaultDraftLines(): List<DialogueLabLine> = listOf(
        DialogueLabLine(
            speakerId = "bd_ma_village",
            speakerName = "মা (আমেনা)",
            text = "রাফি, সকাল হয়ে গেছে! তাড়াতাড়ি নাস্তা করে স্কুলের জন্য তৈরি হও।",
            backgroundTheme = BackgroundTheme.KUREGHOR,
            sfxPreset = SfxPreset.VILLAGE_MORNING_BIRDS,
            emotion = EmotionType.JOY,
            ageProfile = VoiceAgeProfile.ADULT,
            pitch = 1.04f,
            speechRate = 0.94f,
            durationSec = 5.0
        ),
        DialogueLabLine(
            speakerId = "bd_bhai",
            speakerName = "ভাই (তানভীর)",
            text = "মা, রাস্তায় আজ রিকশা অনেক কম, আমি এখনই রাফিকে নিয়ে বের হচ্ছি।",
            backgroundTheme = BackgroundTheme.DHAKA_STREET,
            sfxPreset = SfxPreset.RICKSHAW_BELL,
            emotion = EmotionType.EXCITED,
            ageProfile = VoiceAgeProfile.YOUTH,
            pitch = 1.08f,
            speechRate = 1.02f,
            durationSec = 5.0
        ),
        DialogueLabLine(
            speakerId = "bd_baby_boy",
            speakerName = "শিশুপুত্র (রাফি)",
            text = "হ্যাঁ! ওই যে স্কুলের ঘণ্টা বেজে গেছে, চলো দৌড়ে যাই!",
            backgroundTheme = BackgroundTheme.BANGLADESH_SCHOOL,
            sfxPreset = SfxPreset.SCHOOL_BELL,
            emotion = EmotionType.JOY,
            ageProfile = VoiceAgeProfile.CHILD,
            pitch = 1.30f,
            speechRate = 1.05f,
            durationSec = 4.5
        )
    )

    fun saveDraftLines(context: Context, lines: List<DialogueLabLine>) {
        val arr = JSONArray()
        lines.forEach { ln ->
            arr.put(JSONObject().apply {
                put("id", ln.id)
                put("speakerId", ln.speakerId)
                put("speakerName", ln.speakerName)
                put("text", ln.text)
                put("backgroundTheme", ln.backgroundTheme.id)
                put("sfxPreset", ln.sfxPreset.id)
                if (ln.customSfxId != null) put("customSfxId", ln.customSfxId)
                put("emotion", ln.emotion.id)
                put("ageProfile", ln.ageProfile.id)
                put("pitch", ln.pitch.toDouble())
                put("speechRate", ln.speechRate.toDouble())
                put("durationSec", ln.durationSec)
                if (!ln.voiceAudioPath.isNullOrBlank()) put("voiceAudioPath", ln.voiceAudioPath)
                put("voiceEffect", ln.voiceEffect.id)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_DRAFT_LINES, arr.toString()).apply()
    }

    fun loadDraftLines(context: Context): List<DialogueLabLine> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_DRAFT_LINES, "").orEmpty()
        if (raw.isBlank()) return defaultDraftLines()
        return runCatching {
            val arr = JSONArray(raw)
            if (arr.length() == 0) return defaultDraftLines()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DialogueLabLine(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            speakerId = o.optString("speakerId", "bd_ma_village"),
                            speakerName = o.optString("speakerName", "মা (আমেনা)"),
                            text = o.optString("text", ""),
                            backgroundTheme = BackgroundTheme.fromId(o.optString("backgroundTheme", "kureghor")),
                            sfxPreset = SfxPreset.fromId(o.optString("sfxPreset", "none")),
                            customSfxId = o.optString("customSfxId").takeIf { it.isNotBlank() },
                            emotion = EmotionType.fromId(o.optString("emotion", "calm")),
                            ageProfile = VoiceAgeProfile.fromId(o.optString("ageProfile")),
                            pitch = o.optDouble("pitch", 1.0).toFloat().coerceIn(0.65f, 1.55f),
                            speechRate = o.optDouble("speechRate", 0.95).toFloat().coerceIn(0.65f, 1.40f),
                            durationSec = o.optDouble("durationSec", 5.0).coerceIn(2.0, 15.0),
                            voiceAudioPath = o.optString("voiceAudioPath").takeIf { it.isNotBlank() && File(it).exists() },
                            voiceEffect = VoiceEffect.fromId(o.optString("voiceEffect", "none"))
                        )
                    )
                }
            }
        }.getOrDefault(defaultDraftLines())
    }
}
