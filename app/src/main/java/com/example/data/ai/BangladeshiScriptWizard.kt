package com.example.data.ai

import com.example.core.VoiceAgeProfile
import com.example.data.local.DialogueLabLine
import com.example.data.model.BackgroundTheme
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.EmotionType
import com.example.data.model.SfxPreset
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import org.json.JSONObject

data class BangladeshiWizardResult(
    val title: String,
    val openingSfx: SfxPreset,
    val ambience: SfxPreset,
    val lines: List<DialogueLabLine>
)

/**
 * 1-Tap Bangladeshi Story AI Script Wizard powered directly by Firebase AI Logic.
 * Generates multi-character Bengali family dialogues with automatic per-line
 * BackgroundTheme and SfxPreset assignments.
 */
object BangladeshiScriptWizard {

    private val scriptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short evocative Bengali drama title"),
            "openingSfx" to Schema.string("One of: village_morning_birds, crickets, river_waves, tin_roof_rain, fan_clock, kitchen_ambience, tea_cup, door_knock, dhaka_traffic, hat_bazar, rickshaw_bell, car_horn, train_whistle, campus_ambience, school_bell, applause, none"),
            "ambience" to Schema.string("Best looping ambient sound: village_morning_birds, crickets, river_waves, tin_roof_rain, fan_clock, kitchen_ambience, dhaka_traffic, hat_bazar, campus_ambience, rain_ambience, wind, or none"),
            "lines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "speakerName" to Schema.string("Exact name from the provided cast list"),
                        "text" to Schema.string("Natural, emotional spoken Bengali dialogue (1-2 short sentences)"),
                        "backgroundTheme" to Schema.string("One of: kureghor, green_field, village_homestead, paddy_field, village_road, river_ghat, bangladesh_school, college_campus, dhaka_street, urban_apartment, tea_stall, bazar_lane, classroom, cozy_room"),
                        "sfxPreset" to Schema.string("Best matching sound for this line: village_morning_birds, crickets, river_waves, tin_roof_rain, fan_clock, kitchen_ambience, tea_cup, door_knock, dhaka_traffic, hat_bazar, rickshaw_bell, car_horn, train_whistle, campus_ambience, school_bell, applause, or none"),
                        "emotion" to Schema.string("One of: joy, calm, excited, tense, sad, angry, mystery"),
                        "durationSec" to Schema.double("Suggested duration in seconds between 3.5 and 8.0")
                    )
                )
            )
        )
    )

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-2.5-flash",
            generationConfig = generationConfig {
                temperature = 0.8f
                responseMimeType = "application/json"
                responseSchema = scriptSchema
            }
        )
    }

    suspend fun generateScript(
        topic: String,
        availableCast: List<CharacterBibleEntry>
    ): BangladeshiWizardResult {
        val castLines = availableCast.take(14).joinToString("\n") {
            "- ${it.name} (${it.role})"
        }
        val prompt = """
            বাংলাদেশের শহর বা গ্রামবাংলার আবহে নিচের বিষয়ের ওপর ভিত্তি করে একটি প্রাণবন্ত ৪-৬ লাইনের নাটকের সংলাপ স্ক্রিপ্ট তৈরি করো।
            বিষয়: ${topic.trim()}
            উপলব্ধ চরিত্রের তালিকা (speakerName-এ হুবহু এই নামগুলো ব্যবহার করো):
            $castLines
            
            নিয়ম:
            - প্রতিটি লাইনে গল্পের প্রবাহ অনুযায়ী উপযুক্ত backgroundTheme ও sfxPreset দাও (যেমন বাড়ির দৃশ্যে fan_clock/kitchen_ambience/tea_cup/door_knock, গ্রামের দৃশ্যে village_morning_birds/crickets/river_waves/tin_roof_rain, রাস্তায় dhaka_traffic/rickshaw_bell/car_horn/hat_bazar/train_whistle, স্কুলে-কলেজে campus_ambience/school_bell/applause)।
            - সংলাপগুলো খাঁটি, সহজ, অভিনয়যোগ্য বাংলায় লেখো।
            - কোনো কপিরাইটযুক্ত চরিত্র ব্যবহার করবে না।
        """.trimIndent()

        val response = model.generateContent(content { text(prompt) })
        val rawJson = response.text?.trim().orEmpty()
        if (rawJson.isBlank()) throw IllegalStateException("AI থেকে খালি উত্তর এসেছে।")

        val obj = JSONObject(rawJson)
        val title = obj.optString("title", topic.trim().take(28)).ifBlank { topic.trim().take(28) }
        val openingSfx = SfxPreset.fromId(obj.optString("openingSfx", "none"))
        val ambience = SfxPreset.fromId(obj.optString("ambience", "village_morning_birds"))
        val arr = obj.optJSONArray("lines") ?: throw IllegalStateException("স্ক্রিপ্টের লাইন পাওয়া যায়নি।")

        val lines = buildList {
            for (i in 0 until arr.length()) {
                val lo = arr.getJSONObject(i)
                val rawSpeaker = lo.optString("speakerName").trim()
                val matched = availableCast.firstOrNull {
                    it.name.equals(rawSpeaker, ignoreCase = true) ||
                        it.name.contains(rawSpeaker, ignoreCase = true) ||
                        rawSpeaker.contains(it.name.substringBefore(" ("), ignoreCase = true)
                } ?: availableCast.firstOrNull()
                val age = inferAgeProfile(matched)
                add(
                    DialogueLabLine(
                        speakerId = matched?.id ?: "bd_ma_village",
                        speakerName = matched?.name ?: rawSpeaker.ifBlank { "কথক" },
                        text = lo.optString("text").trim(),
                        backgroundTheme = BackgroundTheme.fromId(lo.optString("backgroundTheme", "village_homestead")),
                        sfxPreset = SfxPreset.fromId(lo.optString("sfxPreset", "none")),
                        emotion = EmotionType.fromId(lo.optString("emotion", "calm")),
                        ageProfile = age,
                        pitch = age.defaultPitch,
                        speechRate = age.defaultRate,
                        durationSec = lo.optDouble("durationSec", 5.0).coerceIn(3.5, 8.5)
                    )
                )
            }
        }
        if (lines.isEmpty()) throw IllegalStateException("কোনো সংলাপ তৈরি হয়নি।")
        return BangladeshiWizardResult(title = title, openingSfx = openingSfx, ambience = ambience, lines = lines)
    }

    private fun inferAgeProfile(entry: CharacterBibleEntry?): VoiceAgeProfile {
        if (entry == null) return VoiceAgeProfile.ADULT
        val text = "${entry.name} ${entry.role} ${entry.voiceStyle}"
        return when {
            text.contains("শিশু") || text.contains("রাফি") || text.contains("টুনি") || entry.heightScale <= 0.80f -> VoiceAgeProfile.CHILD
            text.contains("দাদা") || text.contains("দাদি") || text.contains("প্রবীণ") -> VoiceAgeProfile.ELDER
            text.contains("ভাই") || text.contains("বোন") || text.contains("তরুণ") -> VoiceAgeProfile.YOUTH
            else -> VoiceAgeProfile.ADULT
        }
    }
}
