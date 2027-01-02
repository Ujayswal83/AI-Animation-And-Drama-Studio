package com.example.core

import com.example.data.model.BackgroundTheme
import com.example.data.model.BgMusicPreset
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.ClothingStyle
import com.example.data.model.DramaSeries
import com.example.data.model.EmotionType
import com.example.data.model.SceneSpec
import com.example.data.model.SfxPreset
import com.example.data.model.VoicePreset
import com.example.data.model.WeatherEffect

enum class BanglaDialect(
    val id: String,
    val labelBn: String,
    val labelEn: String,
    val promptInstruction: String
) {
    STANDARD("standard", "প্রমিত বাংলা", "Standard", "স্বাভাবিক ও প্রাঞ্জল প্রমিত বাংলা সংলাপ ব্যবহার করো।"),
    OLD_DHAKA("old_dhaka", "পুরান ঢাকা", "Old Dhaka", "সংলাপে মিষ্টি পুরান ঢাকার আঞ্চলিক টোন ও পরিচিত কথ্য শব্দ (যেমন: কী মিয়া, আইচ্ছা, খাইছেন নি) স্বাভাবিক ও মার্জিতভাবে ব্যবহার করো।"),
    CHITTAGONG("chittagong", "চট্টগ্রাম", "Chittagong", "সংলাপে হালকা চট্টগ্রামের আঞ্চলিক সুর ও বোধগম্য কথ্য ভঙ্গি ব্যবহার করো যাতে সবাই বুঝতে পারে।"),
    SYLHET("sylhet", "সিলেট", "Sylhet", "সংলাপে মিষ্টি সিলেটি আঞ্চলিক টোন (সহজ ও বোধগম্যভাবে) ব্যবহার করো।"),
    NOAKHALI("noakhali", "নোয়াখালী", "Noakhali", "সংলাপে হালকা নোয়াখালীর মজার আঞ্চলিক টোন (সহজ ও মার্জিতভাবে) ব্যবহার করো।"),
    BARISHAL("barishal", "বরিশাল", "Barishal", "সংলাপে আন্তরিক বরিশালের আঞ্চলিক কথ্য ভঙ্গি ব্যবহার করো।"),
    VILLAGE("village", "গ্রামবাংলা", "Village", "সংলাপে সহজ, উষ্ণ ও প্রাণবন্ত গ্রামবাংলার কথ্য ভাষা ব্যবহার করো।");

    companion object {
        fun fromId(id: String?): BanglaDialect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STANDARD
    }
}

enum class StoryAudienceMode(
    val id: String,
    val labelBn: String,
    val labelEn: String,
    val promptInstruction: String
) {
    FAMILY_DRAMA("family_drama", "ফ্যামিলি নাটক", "Family Drama", "আবেগঘন ও পারিবারিক বন্ধনের ওপর জোর দাও, সব বয়সী দর্শকের জন্য উপযোগী।"),
    KIDS_FABLE("kids_fable", "ছোটদের রূপকথা", "Kids Fable", "সহজ ভাষা, মজার কল্পনা ও সুন্দর নৈতিক শিক্ষাসহ ছোটদের উপযোগী গল্প বানাও।"),
    COMEDY("comedy", "কমেডি", "Comedy", "মজার ভুল বোঝাবুঝি, চটপটে পাঞ্চলাইন ও হাস্যরসপূর্ণ পরিস্থিতি তৈরি করো।"),
    THRILLER_MYSTERY("thriller_mystery", "রহস্য ও থ্রিলার", "Mystery", "কৌতূহল, টুইস্ট, সাসপেন্স ও নাটকীয় গতি বজায় রাখো।"),
    SHORTS_HOOK("shorts_hook", "শর্টস/রিলস হুক", "Shorts Hook", "প্রথম দৃশ্যেই শক্তিশালী হুক ও শেষ দৃশ্যে চমকপ্রদ সমাপ্তি দাও যাতে দর্শক শেষ পর্যন্ত দেখে।"),
    EDUCATIONAL("educational", "শিক্ষামূলক", "Educational", "গল্পের মাধ্যমে স্পষ্ট, ব্যবহারিক ও ইতিবাচক একটি শিক্ষা তুলে ধরো।");

    companion object {
        fun fromId(id: String?): StoryAudienceMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FAMILY_DRAMA
    }
}

/**
 * Pure, testable director helpers for:
 * - auto wardrobe adaptation by scene background
 * - distinct voice preset auto-mapping by character role/age
 * - auto ambience/BGM + SFX sync by scene mood/weather/text
 * - drama series continuity memory from previous episodes
 */
object StoryDirectorPresets {

    private fun isLikelyFemale(name: String, role: String): Boolean {
        val t = "$name $role".lowercase()
        val markers = listOf(
            "মা", "আম্মা", "দাদি", "নানি", "আপু", "আপা", "বোন", "মেয়ে", "নারী", "বউ", "স্ত্রী", "খালা", "ফুফু",
            "নায়িকা", "শিক্ষিকা", "কনে", "mother", "mom", "sister", "girl", "woman", "aunt", "wife", "teacher", "bride", "rani", "mina", "tuli", "maya", "nitu", "sadia", "rupa"
        )
        return markers.any { it in t }
    }

    private fun isLikelyKid(name: String, role: String, personality: String): Boolean {
        val t = "$name $role $personality".lowercase()
        val markers = listOf("শিশু", "খোকা", "খুকি", "বাচ্চা", "ছোট", "বালক", "বালিকা", "ছাত্র", "ছাত্রী", "kid", "child", "boy", "son", "daughter", "rafi", "titu")
        return markers.any { it in t }
    }

    private fun isLikelyElder(name: String, role: String, personality: String): Boolean {
        val t = "$name $role $personality".lowercase()
        val markers = listOf("দাদা", "দাদি", "নানা", "নানি", "বৃদ্ধ", "প্রবীণ", "মুরুব্বি", "grandpa", "grandma", "elder", "old")
        return markers.any { it in t }
    }

    fun autoVoicePresetForCharacter(
        name: String,
        role: String = "",
        personality: String = ""
    ): VoicePreset {
        val t = "$name $role $personality".lowercase()
        return when {
            isLikelyKid(name, role, personality) -> VoicePreset.CHEERFUL_KID
            isLikelyElder(name, role, personality) -> VoicePreset.DRAMATIC_DEEP
            "শিক্ষক" in t || "শিক্ষিকা" in t || "বর্ণনাকারী" in t || "narrator" in t || "দার্শনিক" in t -> VoicePreset.WARM_NARRATOR
            "ঘোষক" in t || "হোস্ট" in t || "host" in t || "মজার" in t || "কমেডি" in t -> VoicePreset.EXCITED_HOST
            "বন্ধু" in t || "তরুণ" in t || "যুবক" in t || "কলেজ" in t || "ভাই" in t || "আপু" in t || "friend" in t || "youth" in t -> VoicePreset.YOUTH
            else -> VoicePreset.NATURAL
        }
    }

    fun autoWardrobeForTheme(
        baseStyle: ClothingStyle,
        name: String,
        role: String,
        theme: BackgroundTheme
    ): ClothingStyle {
        val female = isLikelyFemale(name, role)
        // Preserve iconic uniform/bridal outfits unchanged
        if (baseStyle in setOf(
                ClothingStyle.POLICE_UNIFORM,
                ClothingStyle.TRAFFIC_POLICE,
                ClothingStyle.DOCTOR_APRON,
                ClothingStyle.NURSE_UNIFORM,
                ClothingStyle.FIRE_FIGHTER,
                ClothingStyle.LAWYER_COAT,
                ClothingStyle.JUBBA_IMAM,
                ClothingStyle.ANSAR_CHOWKIDAR,
                ClothingStyle.BRIDAL_BENARASI,
                ClothingStyle.BRIDAL_LEHENGA
            )
        ) {
            return baseStyle
        }
        return when (theme) {
            BackgroundTheme.BANGLADESH_SCHOOL, BackgroundTheme.CLASSROOM -> ClothingStyle.SCHOOL
            BackgroundTheme.COLLEGE_CAMPUS -> ClothingStyle.COLLEGE_STUDENT
            BackgroundTheme.URBAN_APARTMENT, BackgroundTheme.DHAKA_STREET ->
                if (female) ClothingStyle.SALWAR_KAMEEZ else ClothingStyle.FORMAL
            BackgroundTheme.PADDY_FIELD, BackgroundTheme.VILLAGE_ROAD ->
                if (female) ClothingStyle.JAMDANI_SAREE else ClothingStyle.FARMER_FOLDED_LUNGI
            BackgroundTheme.VILLAGE_HOMESTEAD, BackgroundTheme.KUREGHOR, BackgroundTheme.SUNRISE_VILLAGE ->
                if (female) ClothingStyle.SAREE else ClothingStyle.PANJABI
            BackgroundTheme.RIVER_GHAT, BackgroundTheme.GREEN_FIELD ->
                if (female) ClothingStyle.SAREE else ClothingStyle.LUNGI_FOTUA
            BackgroundTheme.TEA_STALL, BackgroundTheme.BAZAR_LANE ->
                if (female) ClothingStyle.SALWAR_KAMEEZ else ClothingStyle.LUNGI_FOTUA
            else -> baseStyle
        }
    }

    fun autoAmbienceForScene(scene: SceneSpec): Pair<BgMusicPreset, SfxPreset> {
        val text = "${scene.title} ${scene.narration} ${scene.dialogue}".lowercase()
        val sfx = when {
            scene.weatherEffect == WeatherEffect.RAIN || "বৃষ্টি" in text || "rain" in text -> SfxPreset.TIN_ROOF_RAIN
            scene.backgroundTheme == BackgroundTheme.TEA_STALL || "চা" in text || "tea" in text -> SfxPreset.TEA_CUP
            scene.backgroundTheme == BackgroundTheme.RIVER_GHAT || "নদী" in text || "নৌকা" in text -> SfxPreset.RIVER_WAVES
            scene.backgroundTheme == BackgroundTheme.DHAKA_STREET || "রিকশা" in text -> SfxPreset.RICKSHAW_BELL
            scene.backgroundTheme == BackgroundTheme.BANGLADESH_SCHOOL || scene.backgroundTheme == BackgroundTheme.CLASSROOM -> SfxPreset.SCHOOL_BELL
            scene.backgroundTheme == BackgroundTheme.BAZAR_LANE -> SfxPreset.HAT_BAZAR
            scene.backgroundTheme == BackgroundTheme.VILLAGE_HOMESTEAD || scene.backgroundTheme == BackgroundTheme.SUNRISE_VILLAGE -> SfxPreset.VILLAGE_MORNING_BIRDS
            scene.backgroundTheme == BackgroundTheme.NIGHT_CITY || scene.backgroundTheme == BackgroundTheme.FOREST_MIST -> SfxPreset.CRICKETS
            scene.emotion == EmotionType.MYSTERY || scene.emotion == EmotionType.TENSE -> SfxPreset.SUSPENSE_BOOM
            scene.emotion == EmotionType.EXCITED || scene.emotion == EmotionType.JOY -> SfxPreset.APPLAUSE
            else -> SfxPreset.NONE
        }
        val bgm = when {
            scene.emotion == EmotionType.MYSTERY -> BgMusicPreset.MYSTERY
            scene.emotion == EmotionType.TENSE || scene.emotion == EmotionType.ANGRY -> BgMusicPreset.DRAMATIC
            scene.emotion == EmotionType.JOY || scene.emotion == EmotionType.EXCITED -> BgMusicPreset.UPBEAT
            scene.backgroundTheme in setOf(
                BackgroundTheme.VILLAGE_HOMESTEAD,
                BackgroundTheme.PADDY_FIELD,
                BackgroundTheme.RIVER_GHAT,
                BackgroundTheme.GREEN_FIELD,
                BackgroundTheme.SUNRISE_VILLAGE
            ) -> BgMusicPreset.FLUTE_BANSURI
            else -> BgMusicPreset.CALM
        }
        return bgm to sfx
    }

    fun buildEpisodeContinuityNote(series: DramaSeries, targetEpisodeNumber: Int): String {
        val previous = series.episodes
            .filter { it.episodeNumber < targetEpisodeNumber }
            .sortedBy { it.episodeNumber }
            .takeLast(5)
        if (previous.isEmpty()) return ""
        val lines = previous.joinToString("\n") { ep ->
            "- পর্ব ${ep.episodeNumber} (${ep.title}): ${ep.outline.take(180)}"
        }
        return "পূর্ববর্তী পর্বগুলোর ধারাবাহিকতা (অবশ্যই মনে রেখে গল্প এগিয়ে নাও):\n$lines"
    }

    fun applyAutoPolishToScenes(
        scenes: List<SceneSpec>,
        cast: List<CharacterBibleEntry>,
        autoWardrobe: Boolean,
        autoVoice: Boolean,
        autoAmbience: Boolean
    ): List<SceneSpec> {
        val castByName = cast.associateBy { it.name.trim().lowercase() }
        return scenes.map { scene ->
            val updatedChars = if (autoWardrobe) {
                scene.characters.map { ch ->
                    val entry = castByName[ch.name.trim().lowercase()]
                    val nextStyle = autoWardrobeForTheme(
                        baseStyle = entry?.clothingStyle ?: ch.clothingStyle,
                        name = ch.name,
                        role = entry?.role.orEmpty(),
                        theme = scene.backgroundTheme
                    )
                    ch.copy(clothingStyle = nextStyle)
                }
            } else {
                scene.characters
            }
            val nextVoice = if (autoVoice && scene.voicePreset == VoicePreset.NATURAL && scene.speakerName.isNotBlank()) {
                val entry = castByName[scene.speakerName.trim().lowercase()]
                entry?.voicePreset?.takeIf { it != VoicePreset.NATURAL }
                    ?: autoVoicePresetForCharacter(
                        name = scene.speakerName,
                        role = entry?.role.orEmpty(),
                        personality = entry?.personality.orEmpty()
                    )
            } else {
                scene.voicePreset
            }
            val nextSfx = if (autoAmbience && scene.sfxPreset == SfxPreset.NONE) {
                autoAmbienceForScene(scene).second
            } else {
                scene.sfxPreset
            }
            scene.copy(
                characters = updatedChars,
                voicePreset = nextVoice,
                sfxPreset = nextSfx
            )
        }
    }
}
