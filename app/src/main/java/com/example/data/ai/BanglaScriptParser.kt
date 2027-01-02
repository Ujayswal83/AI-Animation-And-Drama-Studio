package com.example.data.ai

import com.example.data.model.BackgroundTheme
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.EmotionType
import com.example.data.model.PropType
import com.example.data.model.SceneSpec
import com.example.data.model.SfxPreset
import com.example.data.model.StudioStarterCast
import com.example.data.model.SubtitleStyle
import com.example.data.model.WeatherEffect
import java.util.UUID

/**
 * Offline smart script parser that converts pasted Bengali/English story text
 * (e.g. from WhatsApp or Notes) directly into ready-to-edit animated scenes.
 */
object BanglaScriptParser {

    fun parseToScenes(
        rawText: String,
        availableCast: List<CharacterBibleEntry> = StudioStarterCast.bangladeshiFamily
    ): List<SceneSpec> {
        val cast = availableCast.ifEmpty { StudioStarterCast.bangladeshiFamily }
        val rawLines = rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()
            .take(24)

        if (rawLines.isEmpty()) return emptyList()

        val speakerDelimiter = Regex("^([^:ঃ]{1,28})[:ঃ]\\s*(.+)$")
        var lastBg = BackgroundTheme.VILLAGE_HOMESTEAD

        val parsed = rawLines.mapIndexed { idx, line ->
            val match = speakerDelimiter.matchEntire(line)
            val rawSpeaker = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val dialogueText = match?.groupValues?.getOrNull(2)?.trim()?.ifBlank { line } ?: line

            val matchedChar = if (rawSpeaker.isNotBlank()) {
                cast.firstOrNull { ch ->
                    ch.name.contains(rawSpeaker, ignoreCase = true) ||
                        rawSpeaker.contains(ch.name.substringBefore(" ("), ignoreCase = true) ||
                        ch.role.contains(rawSpeaker, ignoreCase = true)
                }
            } else {
                null
            } ?: cast[idx % cast.size]

            val speakerDisplay = rawSpeaker.takeIf { it.isNotBlank() && it.length <= 22 } ?: matchedChar.name
            val detectedBg = detectBackground(dialogueText) ?: lastBg
            lastBg = detectedBg
            val detectedSfx = detectSfx(dialogueText, detectedBg)
            val detectedEmotion = detectEmotion(dialogueText)
            val detectedWeather = detectWeather(dialogueText, detectedBg)
            val detectedProp = detectProp(dialogueText, detectedBg)
            val detectedAction = detectAction(dialogueText, detectedEmotion)
            val wordCount = dialogueText.split(Regex("\\s+")).count { it.isNotBlank() }
            val duration = (3.2 + wordCount * 0.42).coerceIn(3.5, 11.0)

            val mainChar = matchedChar.toSceneCharacter(
                action = detectedAction,
                emotionOverride = detectedEmotion
            ).copy(x = 0.36f, y = 0.68f)

            val partnerChar = cast.firstOrNull { it.id != matchedChar.id }
                ?.toSceneCharacter(action = CharacterAction.IDLE, emotionOverride = EmotionType.CALM)
                ?.copy(x = 0.68f, y = 0.68f, scale = 0.96f)

            val sceneChars = if (rawLines.size >= 2 && partnerChar != null) {
                listOf(mainChar, partnerChar)
            } else {
                listOf(mainChar)
            }

            SceneSpec(
                id = UUID.randomUUID().toString(),
                order = idx,
                title = "$speakerDisplay • ${detectedBg.labelBn}",
                narration = dialogueText,
                dialogue = dialogueText,
                speakerName = mainChar.name,
                emotion = detectedEmotion,
                durationSec = duration,
                backgroundTheme = detectedBg,
                weatherEffect = detectedWeather,
                sfxPreset = detectedSfx,
                sfxVolume = 0.45f,
                prop = detectedProp,
                subtitleStyle = SubtitleStyle.KARAOKE_POP,
                showSpeechBubble = true,
                autoSpeakerFocus = sceneChars.size >= 2,
                voicePreset = matchedChar.voicePreset,
                characters = sceneChars
            )
        }
        return parsed
    }

    private fun detectBackground(text: String): BackgroundTheme? {
        val t = text.lowercase()
        return when {
            t.containsAny("বৈশাখ", "পহেলা", "মেলা", "boishakh") -> BackgroundTheme.POHELA_BOISHAKH
            t.containsAny("ঈদ", "চাঁদ", "সেমাই", "eid") -> BackgroundTheme.EID_FESTIVAL
            t.containsAny("বর্ষা", "বৃষ্টি", "বাদল", "rain", "monsoon") -> BackgroundTheme.MONSOON_RAIN
            t.containsAny("শীত", "কুয়াশা", "কুয়াশা", "পিঠা", "winter") -> BackgroundTheme.WINTER_MORNING
            t.containsAny("স্কুল", "বিদ্যালয়", "বিদ্যালয়", "ঘণ্টা", "school") -> BackgroundTheme.BANGLADESH_SCHOOL
            t.containsAny("কলেজ", "ক্যাম্পাস", "ক্লাস", "college", "campus") -> BackgroundTheme.COLLEGE_CAMPUS
            t.containsAny("নদী", "ঘাট", "নৌকা", "river", "boat") -> BackgroundTheme.RIVER_GHAT
            t.containsAny("ঢাকা", "রিকশা", "জ্যাম", "ট্রাফিক", "রাস্তা", "street", "traffic") -> BackgroundTheme.DHAKA_STREET
            t.containsAny("বাজার", "হাট", "দোকান", "bazar", "market") -> BackgroundTheme.BAZAR_LANE
            t.containsAny("চা", "চায়ের", "tea") -> BackgroundTheme.TEA_STALL
            t.containsAny("কুঁড়েঘর", "কুঁড়েঘর", "উঠান", "গ্রাম", "village") -> BackgroundTheme.KUREGHOR
            t.containsAny("মাঠ", "ধান", "ফসল", "field") -> BackgroundTheme.GREEN_FIELD
            t.containsAny("ফ্ল্যাট", "বাসা", "বাড়ি", "বাড়ি", "ঘর", "রান্না", "home") -> BackgroundTheme.URBAN_APARTMENT
            else -> null
        }
    }

    private fun detectSfx(text: String, bg: BackgroundTheme): SfxPreset {
        val t = text.lowercase()
        return when {
            t.containsAny("রিকশা", "বেল", "rickshaw") -> SfxPreset.RICKSHAW_BELL
            t.containsAny("ঘণ্টা", "bell") -> SfxPreset.SCHOOL_BELL
            t.containsAny("বৃষ্টি", "বাদল", "rain") -> SfxPreset.TIN_ROOF_RAIN
            t.containsAny("ট্রেন", "train") -> SfxPreset.TRAIN_WHISTLE
            t.containsAny("হর্ন", "গাড়ি", "গাড়ি", "horn") -> SfxPreset.CAR_HORN
            t.containsAny("দরজা", "টোকা", "door") -> SfxPreset.DOOR_KNOCK
            t.containsAny("চা", "কাপ", "tea") -> SfxPreset.TEA_CUP
            t.containsAny("তালি", "শাবাশ", "clap") -> SfxPreset.APPLAUSE
            t.containsAny("রান্না", "kitchen") -> SfxPreset.KITCHEN_AMBIENCE
            bg == BackgroundTheme.RIVER_GHAT -> SfxPreset.RIVER_WAVES
            bg == BackgroundTheme.DHAKA_STREET -> SfxPreset.DHAKA_TRAFFIC
            bg == BackgroundTheme.BAZAR_LANE -> SfxPreset.HAT_BAZAR
            bg == BackgroundTheme.COLLEGE_CAMPUS -> SfxPreset.CAMPUS_AMBIENCE
            bg == BackgroundTheme.MONSOON_RAIN -> SfxPreset.TIN_ROOF_RAIN
            bg == BackgroundTheme.KUREGHOR || bg == BackgroundTheme.VILLAGE_HOMESTEAD -> SfxPreset.VILLAGE_MORNING_BIRDS
            else -> SfxPreset.NONE
        }
    }

    private fun detectEmotion(text: String): EmotionType {
        val t = text.lowercase()
        return when {
            t.containsAny("কান্না", "কাঁদ", "দুঃখ", "কষ্ট", "cry", "sad") -> EmotionType.SAD
            t.containsAny("রাগ", "বিরক্ত", "চুপ", "angry") -> EmotionType.ANGRY
            t.containsAny("অবাক", "হায়", "হায়", "ওরে বাপ", "wow", "surprise") -> EmotionType.EXCITED
            t.containsAny("ভয়", "ভয়", "অন্ধকার", "ভূত", "fear") -> EmotionType.TENSE
            t.containsAny("হাসি", "খুশি", "দারুণ", "চমৎকার", "ঈদ", "শুভ", "happy") -> EmotionType.JOY
            else -> EmotionType.CALM
        }
    }

    private fun detectWeather(text: String, bg: BackgroundTheme): WeatherEffect {
        val t = text.lowercase()
        return when {
            t.containsAny("বৃষ্টি", "বর্ষা", "rain") || bg == BackgroundTheme.MONSOON_RAIN -> WeatherEffect.RAIN
            t.containsAny("কুয়াশা", "কুয়াশা", "শীত") || bg == BackgroundTheme.WINTER_MORNING -> WeatherEffect.MIST
            t.containsAny("জোনাকি", "রাত") -> WeatherEffect.FIREFLIES
            t.containsAny("উৎসব", "ঈদ", "বৈশাখ", "আনন্দ") || bg == BackgroundTheme.EID_FESTIVAL || bg == BackgroundTheme.POHELA_BOISHAKH -> WeatherEffect.CONFETTI
            t.containsAny("পাতা", "শরৎ", "বাতাস") -> WeatherEffect.FLYING_LEAVES
            t.containsAny("ফুল", "বাগান", "প্রজাপতি", "সকাল") -> WeatherEffect.BUTTERFLIES
            else -> WeatherEffect.NONE
        }
    }

    private fun detectProp(text: String, bg: BackgroundTheme): PropType {
        val t = text.lowercase()
        return when {
            t.containsAny("রিকশা", "rickshaw") || bg == BackgroundTheme.DHAKA_STREET -> PropType.RICKSHAW
            t.containsAny("নৌকা", "boat") || bg == BackgroundTheme.RIVER_GHAT -> PropType.BOAT
            t.containsAny("ঘড়ি", "ঘড়ি", "সময়", "সময়", "clock") -> PropType.WALL_CLOCK
            t.containsAny("বই", "পড়া", "পড়া", "book") -> PropType.BOOK
            t.containsAny("চা", "tea") || bg == BackgroundTheme.TEA_STALL -> PropType.TEA_CUP
            else -> PropType.NONE
        }
    }

    private fun detectAction(text: String, emotion: EmotionType): CharacterAction {
        val t = text.lowercase()
        return when {
            t.containsAny("দৌড়", "দৌড়ে", "তাড়াতাড়ি", "তাড়াতাড়ি", "run") -> CharacterAction.RUN
            t.containsAny("হাঁট", "চলো যাই", "walk") -> CharacterAction.WALK
            t.containsAny("বস", "বসে", "sit") -> CharacterAction.SIT_TALK
            t.containsAny("কান্না", "কাঁদ") || emotion == EmotionType.SAD -> CharacterAction.CRY
            t.containsAny("রাগ", "বকা", "চুপ") || emotion == EmotionType.ANGRY -> CharacterAction.ANGRY_GESTURE
            t.containsAny("অবাক", "ওরে", "হায়", "হায়") -> CharacterAction.SURPRISED
            t.containsAny("হ্যালো", "নমস্কার", "সালাম", "টাটা", "wave") -> CharacterAction.WAVE
            else -> CharacterAction.TALK
        }
    }

    private fun String.containsAny(vararg words: String): Boolean =
        words.any { this.contains(it) }
}
