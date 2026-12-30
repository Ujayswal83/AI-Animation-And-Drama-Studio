package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.ModelConfig
import com.example.data.model.AudioSegment
import com.example.data.model.BackgroundTheme
import com.example.data.model.BgMusicPreset
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterShape
import com.example.data.model.DramaSeries
import com.example.data.model.EmotionType
import com.example.data.model.EpisodePlan
import com.example.data.model.PublishingMetadata
import com.example.data.model.SceneCharacter
import com.example.data.model.SceneSpec
import com.example.data.model.SfxPreset
import com.example.data.model.StoryboardPacing
import com.example.data.model.StudioProject
import com.example.data.model.TransitionType
import com.example.data.model.VisualMode
import com.example.data.model.WeatherEffect
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiStudioRepo"

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class StoryboardResult(
    val title: String,
    val summary: String,
    val scenes: List<SceneSpec>,
    val modelUsed: String
)

data class SeriesPlanResult(
    val title: String,
    val characters: List<CharacterBibleEntry>,
    val episodes: List<EpisodePlan>,
    val modelUsed: String
)

data class AudioAnalysisResult(
    val summary: String,
    val segments: List<AudioSegment>,
    val modelUsed: String
)

data class TranscriptSegment(
    val startSec: Double,
    val endSec: Double,
    val speaker: String,
    val text: String
)

data class DetailedTranscriptResult(
    val detectedLanguage: String,
    val fullText: String,
    val segments: List<TranscriptSegment>,
    val modelUsed: String
)

data class VoiceChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

class AiStudioRepository {

    private val characterSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Original character name in the requested language"),
            "shape" to Schema.enumeration(
                values = listOf("human", "robot", "bird", "cat", "star", "orb"),
                description = "Simple cartoon vector shape"
            ),
            "colorHex" to Schema.string(description = "Hex color like #22D3EE"),
            "secondaryColorHex" to Schema.string(description = "Hex color like #F59E0B"),
            "x" to Schema.double(description = "Normalized horizontal position 0.2 to 0.8"),
            "y" to Schema.double(description = "Normalized vertical position 0.55 to 0.8"),
            "scale" to Schema.double(description = "Scale 0.8 to 1.3"),
            "action" to Schema.enumeration(
                values = listOf("idle", "walk", "wave", "talk", "jump")
            ),
            "emotion" to Schema.enumeration(
                values = listOf("joy", "calm", "excited", "tense", "sad", "angry", "mystery")
            )
        )
    )

    private val sceneSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short Bengali scene title"),
            "narration" to Schema.string(description = "Concise voiceover narration or subtitle line"),
            "dialogue" to Schema.string(description = "Optional short character dialogue line"),
            "speakerName" to Schema.string(description = "Who speaks the dialogue"),
            "emotion" to Schema.enumeration(
                values = listOf("joy", "calm", "excited", "tense", "sad", "angry", "mystery")
            ),
            "durationSec" to Schema.double(description = "Scene length in seconds (3 to 12)"),
            "backgroundTheme" to Schema.enumeration(
                values = listOf(
                    "kureghor", "green_field",
                    "village_homestead", "paddy_field", "village_road", "river_ghat",
                    "bangladesh_school", "college_campus", "dhaka_street", "urban_apartment",
                    "tea_stall", "bazar_lane",
                    "night_city", "sunrise_village", "forest_mist", "classroom",
                    "neon_studio", "desert_dusk", "ocean_calm", "cozy_room"
                )
            ),
            "accentColorHex" to Schema.string(description = "Scene lighting hex accent like #22D3EE"),
            "cameraMove" to Schema.enumeration(
                values = listOf("static", "zoom_in", "zoom_out", "pan_left", "pan_right", "tilt_up")
            ),
            "cameraAngle" to Schema.enumeration(
                values = listOf(
                    "wide_establishing", "medium_shot", "close_up", "over_shoulder",
                    "two_shot", "low_angle", "high_angle", "dutch_angle"
                ),
                description = "Cinematic shot type and camera angle for this storyboard panel"
            ),
            "shotNotes" to Schema.string(
                description = "Concise Bengali director note describing framing, blocking, and camera composition"
            ),
            "lightingCue" to Schema.string(
                description = "Concise Bengali lighting and mood atmosphere note"
            ),
            "weatherEffect" to Schema.enumeration(
                values = listOf("none", "rain", "fireflies", "snow", "mist", "confetti")
            ),
            "transition" to Schema.enumeration(
                values = listOf("fade", "slide_left", "zoom", "wipe")
            ),
            "characters" to Schema.array(items = characterSchema)
        ),
        optionalProperties = listOf("dialogue", "speakerName", "cameraAngle", "shotNotes", "lightingCue", "weatherEffect")
    )

    private val storyboardResponseSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Project title in Bengali"),
            "summary" to Schema.string(description = "2-sentence episode/video continuity summary"),
            "scenes" to Schema.array(items = sceneSchema, description = "3 to 8 ordered animation scenes")
        )
    )

    private val audioAnalysisSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief summary of the audio in Bengali"),
            "segments" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startSec" to Schema.double(description = "Start time in seconds"),
                        "endSec" to Schema.double(description = "End time in seconds"),
                        "text" to Schema.string(description = "Transcribed spoken line or sound note"),
                        "emotion" to Schema.enumeration(
                            values = listOf("joy", "calm", "excited", "tense", "sad", "angry", "mystery")
                        ),
                        "visualIdea" to Schema.string(description = "Short Bengali visual animation direction")
                    )
                )
            )
        )
    )

    private val seriesPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Drama series title"),
            "characters" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "role" to Schema.string(description = "Character role e.g. মূল চরিত্র"),
                        "personality" to Schema.string(),
                        "relationship" to Schema.string(),
                        "shape" to Schema.enumeration(values = listOf("human", "robot", "bird", "cat", "star", "orb")),
                        "primaryColorHex" to Schema.string(),
                        "secondaryColorHex" to Schema.string(),
                        "voiceStyle" to Schema.string(description = "Voice tone description in Bengali")
                    )
                )
            ),
            "episodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "episodeNumber" to Schema.integer(),
                        "title" to Schema.string(),
                        "outline" to Schema.string(description = "Concise 2-sentence plot outline")
                    )
                )
            )
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = ModelConfig.STRUCTURED_MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(ModelConfig.MODEL_SYSTEM_SAFETY_RULE)
            }
        )

    private val primaryStoryboardModel by lazy {
        buildModel(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.PRIMARY_THINKING_LEVEL, storyboardResponseSchema)
    }
    private val fallbackStoryboardModel by lazy {
        buildModel(ModelConfig.FALLBACK_MODEL_ID, ModelConfig.FALLBACK_THINKING_LEVEL, storyboardResponseSchema)
    }

    private val primarySingleSceneModel by lazy {
        buildModel(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.PRIMARY_THINKING_LEVEL, sceneSchema)
    }
    private val fallbackSingleSceneModel by lazy {
        buildModel(ModelConfig.FALLBACK_MODEL_ID, ModelConfig.FALLBACK_THINKING_LEVEL, sceneSchema)
    }

    private val primaryAudioModel by lazy {
        buildModel(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.PRIMARY_THINKING_LEVEL, audioAnalysisSchema)
    }
    private val fallbackAudioModel by lazy {
        buildModel(ModelConfig.FALLBACK_MODEL_ID, ModelConfig.FALLBACK_THINKING_LEVEL, audioAnalysisSchema)
    }

    private val transcriptionSchema = Schema.obj(
        properties = mapOf(
            "detectedLanguage" to Schema.string(description = "Detected spoken language name in Bengali or English"),
            "fullText" to Schema.string(description = "Complete faithful transcription of the audio"),
            "segments" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startSec" to Schema.double(description = "Start time in seconds"),
                        "endSec" to Schema.double(description = "End time in seconds"),
                        "speaker" to Schema.string(description = "Speaker label such as বক্তা ১"),
                        "text" to Schema.string(description = "Spoken text in this segment")
                    )
                )
            )
        )
    )

    private val primarySeriesModel by lazy {
        buildModel(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.PRIMARY_THINKING_LEVEL, seriesPlanSchema)
    }
    private val fallbackSeriesModel by lazy {
        buildModel(ModelConfig.FALLBACK_MODEL_ID, ModelConfig.FALLBACK_THINKING_LEVEL, seriesPlanSchema)
    }

    private val primaryTranscribeModel by lazy {
        buildModel(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.PRIMARY_THINKING_LEVEL, transcriptionSchema)
    }
    private val fallbackTranscribeModel by lazy {
        buildModel(ModelConfig.FALLBACK_MODEL_ID, ModelConfig.FALLBACK_THINKING_LEVEL, transcriptionSchema)
    }

    private val publishingMetadataSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy Bengali title under 70 chars for YouTube Shorts/Reels"),
            "caption" to Schema.string(description = "Engaging 2-sentence Bengali video description/caption"),
            "hashtags" to Schema.array(
                items = Schema.string(description = "Hashtag without # symbol"),
                description = "6 to 8 relevant Bengali and English hashtags"
            )
        )
    )

    private val primaryPublishModel by lazy {
        buildModel(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.PRIMARY_THINKING_LEVEL, publishingMetadataSchema)
    }
    private val fallbackPublishModel by lazy {
        buildModel(ModelConfig.FALLBACK_MODEL_ID, ModelConfig.FALLBACK_THINKING_LEVEL, publishingMetadataSchema)
    }

    private fun buildTextModel(modelName: String, level: ThinkingLevel, systemText: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(systemText)
            }
        )

    private val primaryVoiceChatModel by lazy {
        buildTextModel(
            ModelConfig.PRIMARY_MODEL_ID,
            ModelConfig.PRIMARY_THINKING_LEVEL,
            "তুমি একজন বন্ধুত্বপূর্ণ, অভিজ্ঞ বাংলা AI অ্যানিমেশন ও ড্রামা স্টুডিও পরিচালক। " +
                "ব্যবহারকারীর সাথে স্বাভাবিক কথোপকথনের মতো সংক্ষিপ্ত, স্পষ্ট ও প্রাণবন্ত উত্তর দাও (সাধারণত ২-৪ বাক্যে) " +
                "যাতে ভয়েসে শুনতে সুন্দর লাগে। কোনো মার্কডাউন, কোড বা দীর্ঘ তালিকা দেবে না।"
        )
    }
    private val fallbackVoiceChatModel by lazy {
        buildTextModel(
            ModelConfig.FALLBACK_MODEL_ID,
            ModelConfig.FALLBACK_THINKING_LEVEL,
            "তুমি একজন বন্ধুত্বপূর্ণ বাংলা AI অ্যানিমেশন ও ড্রামা স্টুডিও পরিচালক। " +
                "সংক্ষিপ্ত ও স্পষ্টভাবে ২-৪ বাক্যে উত্তর দাও যাতে ভয়েসে শুনতে ভালো লাগে।"
        )
    }

    private val primaryTranslateModel by lazy {
        buildTextModel(
            ModelConfig.PRIMARY_MODEL_ID,
            ModelConfig.PRIMARY_THINKING_LEVEL,
            "তুমি একজন নিখুঁত লাইভ অনুবাদক। ব্যবহারকারীর দেওয়া কথা বা অডিওকে শুধুমাত্র নির্দেশিত ভাষায় " +
                "স্বাভাবিক, স্পষ্ট ও কথ্য ভঙ্গিতে অনুবাদ করো। কোনো ব্যাখ্যা বা অতিরিক্ত মন্তব্য লিখবে না।"
        )
    }
    private val fallbackTranslateModel by lazy {
        buildTextModel(
            ModelConfig.FALLBACK_MODEL_ID,
            ModelConfig.FALLBACK_THINKING_LEVEL,
            "তুমি একজন নিখুঁত অনুবাদক। শুধুমাত্র অনূদিত বাক্যটি লেখো, কোনো অতিরিক্ত মন্তব্য নয়।"
        )
    }

    private val primaryPromptEnhanceModel by lazy {
        buildTextModel(
            ModelConfig.PRIMARY_MODEL_ID,
            ModelConfig.PRIMARY_THINKING_LEVEL,
            "তুমি একজন সৃজনশীল বাংলা 2D/3D অ্যানিমেশন পরিচালক। ব্যবহারকারীর সংক্ষিপ্ত আইডিয়াটিকে আরও প্রাণবন্ত, দৃশ্যময় ও নাটকীয় ২-৩ বাক্যের প্রম্পটে সাজিয়ে দাও। কোনো ভূমিকা, শিরোনাম বা মার্কডাউন লিখবে না—শুধু সরাসরি উন্নত প্রম্পটটি দেবে।"
        )
    }
    private val fallbackPromptEnhanceModel by lazy {
        buildTextModel(
            ModelConfig.FALLBACK_MODEL_ID,
            ModelConfig.FALLBACK_THINKING_LEVEL,
            "তুমি একজন বাংলা অ্যানিমেশন গল্পকার। সংক্ষিপ্ত আইডিয়াকে ২-৩ বাক্যের দৃশ্যময় প্রম্পটে রূপান্তর করো। শুধু প্রম্পটটি লেখো।"
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    /**
     * Streams JSON from primary model with split timeout. On malformed JSON, retries once on primary
     * before failing over to fallback model (per PRD Section 5).
     */
    private suspend fun <T> executeJsonWithRetryAndFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content,
        onStatus: (String) -> Unit,
        parser: (String) -> T
    ): Pair<T, String> {
        suspend fun streamFrom(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            return buffer.toString().trim()
        }

        var tryFallback = false
        for (attempt in 1..2) {
            try {
                onStatus(
                    if (attempt == 1) "${ModelConfig.displayNameForModel(ModelConfig.PRIMARY_MODEL_ID)} দিয়ে তৈরি হচ্ছে..."
                    else "JSON যাচাইয়ে সমস্যা হয়েছে, পুনঃচেষ্টা চলছে..."
                )
                val raw = withTimeout(ModelConfig.PRIMARY_TIMEOUT_MS) { streamFrom(primary) }
                if (raw.isBlank()) throw JSONException("খালি উত্তর পাওয়া গেছে")
                return parser(raw) to ModelConfig.PRIMARY_MODEL_ID
            } catch (e: JSONException) {
                Log.w(TAG, "Malformed JSON on primary attempt $attempt", e)
                if (attempt == 2) tryFallback = true
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary timed out; switching to fallback", e)
                tryFallback = true
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                Log.w(TAG, "Transient primary failure; switching to fallback", e)
                tryFallback = true
                break
            }
        }

        if (!tryFallback) {
            throw IllegalStateException("উত্তর তৈরি করা যায়নি।")
        }

        onStatus("বিকল্প মডেল (${ModelConfig.displayNameForModel(ModelConfig.FALLBACK_MODEL_ID)}) দিয়ে চেষ্টা চলছে...")
        val fallbackRaw = withTimeout(ModelConfig.FALLBACK_TIMEOUT_MS) { streamFrom(fallback) }
        if (fallbackRaw.isBlank()) {
            throw IllegalStateException("বিকল্প মডেল থেকেও খালি উত্তর পাওয়া গেছে।")
        }
        return parser(fallbackRaw) to ModelConfig.FALLBACK_MODEL_ID
    }

    suspend fun generateStoryboardFromPrompt(
        promptText: String,
        style: String,
        language: String,
        targetDurationSec: Int,
        visualModeLabel: String,
        onStatus: (String) -> Unit
    ): StoryboardResult {
        val desiredScenes = when (targetDurationSec) {
            15 -> 3
            30 -> 5
            else -> 7
        }.coerceIn(ModelConfig.MIN_SCENES, ModelConfig.MAX_SCENES)

        val instruction = """
            নিচের আইডিয়া থেকে একটি দারুণ অ্যানিমেশন স্টোরিবোর্ড তৈরি করো।
            বিষয়বস্তু: $promptText
            স্টাইল: $style ($visualModeLabel)
            ভাষা: $language (দৃশ্যের শিরোনাম, ন্যারেশন ও সংলাপ এই ভাষায় দাও)
            মোট দৈর্ঘ্য: প্রায় $targetDurationSec সেকেন্ড
            দৃশ্য সংখ্যা: ঠিক $desiredScenes টি দৃশ্য (প্রতিটির durationSec মিলিয়ে মোট ~$targetDurationSec সেকেন্ড)।
            প্রতিটি দৃশ্যে ১-২ টি মৌলিক কার্টুন চরিত্র দাও যাদের x অবস্থান 0.25 থেকে 0.75 এর মধ্যে, y অবস্থান 0.62 থেকে 0.74 এর মধ্যে।
            কোনো কপিরাইটযুক্ত চরিত্র বা বাস্তব মানুষ নয়।
        """.trimIndent()

        val (parsed, modelId) = executeJsonWithRetryAndFallback(
            primary = primaryStoryboardModel,
            fallback = fallbackStoryboardModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw -> parseStoryboardJson(raw) }

        return parsed.copy(modelUsed = modelId)
    }

    suspend fun enhanceAnimationPromptStreaming(
        draftPrompt: String,
        selectedCharacters: List<CharacterBibleEntry>,
        style: String,
        language: String,
        visualModeLabel: String,
        backgroundTheme: BackgroundTheme,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val castNote = if (selectedCharacters.isNotEmpty()) {
            "নির্বাচিত চরিত্র: " + selectedCharacters.joinToString(", ") { "${it.name} (${it.role}, ${it.shape.labelBn})" }
        } else {
            "চরিত্র: গল্প অনুযায়ী মৌলিক কার্টুন চরিত্র"
        }
        val seed = draftPrompt.trim().ifBlank {
            "${backgroundTheme.labelBn} পরিবেশে বন্ধুত্ব ও রহস্যের একটি রোমাঞ্চকর অ্যানিমেশন গল্প"
        }
        val instruction = """
            নিচের অ্যানিমেশন আইডিয়াটিকে আরও প্রাণবন্ত ও দৃশ্যনির্ভর করে লেখো (২-৩ বাক্যে)।
            মূল আইডিয়া: $seed
            $castNote
            স্টাইল: $style ($visualModeLabel)
            পরিবেশ: ${backgroundTheme.labelBn}
            ভাষা: $language
            শুধুমাত্র উন্নত প্রম্পটটি সরাসরি লেখো, কোনো উদ্ধৃতি বা ব্যাখ্যা নয়।
        """.trimIndent()

        return executeStreamingTextWithFallback(
            primary = primaryPromptEnhanceModel,
            fallback = fallbackPromptEnhanceModel,
            promptContent = content { text(instruction) },
            onChunk = onChunk
        )
    }

    suspend fun generateStoryboardFromPromptStreaming(
        promptText: String,
        style: String,
        language: String,
        targetDurationSec: Int,
        visualModeLabel: String,
        preferredBackground: BackgroundTheme,
        preferredCharacters: List<CharacterBibleEntry>,
        onStatus: (String) -> Unit,
        onPartial: (PartialStoryboardSnapshot, String) -> Unit
    ): StoryboardResult {
        val desiredScenes = when (targetDurationSec) {
            15 -> 3
            30 -> 5
            else -> 7
        }.coerceIn(ModelConfig.MIN_SCENES, ModelConfig.MAX_SCENES)

        val castSection = if (preferredCharacters.isNotEmpty()) {
            val castLines = preferredCharacters.joinToString("\n") {
                "- ${it.name} (${it.role}): shape=${it.shape.id}, colorHex=${it.primaryColorHex}, secondaryColorHex=${it.secondaryColorHex}, defaultExpression=${it.defaultExpression.id}, personality=${it.personality}"
            }
            "\nনির্বাচিত প্রধান চরিত্র (অবশ্যই হুবহু এই নামগুলো ব্যবহার করো):\n$castLines"
        } else {
            ""
        }

        val instruction = """
            নিচের আইডিয়া থেকে একটি দারুণ অ্যানিমেশন স্টোরিবোর্ড তৈরি করো।
            বিষয়বস্তু: $promptText
            স্টাইল: $style ($visualModeLabel)
            প্রাথমিক পরিবেশ: ${preferredBackground.id} (${preferredBackground.labelBn}) — গল্পের প্রবাহ অনুযায়ী অন্য পরিবেশও ব্যবহার করতে পারো।
            ভাষা: $language (দৃশ্যের শিরোনাম, ন্যারেশন ও সংলাপ এই ভাষায় দাও)
            মোট দৈর্ঘ্য: প্রায় $targetDurationSec সেকেন্ড
            দৃশ্য সংখ্যা: ঠিক $desiredScenes টি দৃশ্য (প্রতিটির durationSec মিলিয়ে মোট ~$targetDurationSec সেকেন্ড)।
            প্রতিটি দৃশ্যে ১-৩ টি মৌলিক কার্টুন চরিত্র দাও যাদের x অবস্থান 0.25 থেকে 0.75 এর মধ্যে, y অবস্থান 0.62 থেকে 0.74 এর মধ্যে।$castSection
            কোনো কপিরাইটযুক্ত চরিত্র বা বাস্তব মানুষ নয়।
        """.trimIndent()

        suspend fun streamWithModel(model: GenerativeModel, modelId: String): StoryboardResult {
            val buffer = StringBuilder()
            var lastSceneCount = 0
            var lastEmitMs = 0L
            model.generateContentStream(content { text(instruction) }).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val now = System.currentTimeMillis()
                    if (now - lastEmitMs >= 160L || delta.contains('}')) {
                        val snapshot = StreamingStoryboardParser.extractPartialStoryboard(
                            partialJson = buffer.toString(),
                            sceneParser = ::parseSingleSceneJson
                        )
                        val syncedPartial = snapshot.copy(
                            scenes = snapshot.scenes.map { enforceCharacterBible(it, preferredCharacters) }
                        )
                        if (syncedPartial.scenes.size > lastSceneCount || now - lastEmitMs >= 160L) {
                            lastSceneCount = syncedPartial.scenes.size
                            lastEmitMs = now
                            onPartial(syncedPartial, modelId)
                        }
                    }
                }
            }
            val raw = buffer.toString().trim()
            if (raw.isBlank()) throw JSONException("খালি উত্তর পাওয়া গেছে")
            val parsed = parseStoryboardJson(raw)
            val synced = parsed.scenes.mapIndexed { idx, scene ->
                enforceCharacterBible(scene.copy(order = idx + 1), preferredCharacters)
            }
            return parsed.copy(scenes = synced, modelUsed = modelId)
        }

        var tryFallback = false
        for (attempt in 1..2) {
            try {
                onStatus(
                    if (attempt == 1) "${ModelConfig.displayNameForModel(ModelConfig.PRIMARY_MODEL_ID)} দিয়ে লাইভ তৈরি হচ্ছে..."
                    else "JSON যাচাইয়ে সমস্যা হয়েছে, পুনঃচেষ্টা চলছে..."
                )
                return withTimeout(ModelConfig.PRIMARY_TIMEOUT_MS) {
                    streamWithModel(primaryStoryboardModel, ModelConfig.PRIMARY_MODEL_ID)
                }
            } catch (e: JSONException) {
                Log.w(TAG, "Malformed JSON on streaming storyboard attempt $attempt", e)
                if (attempt == 2) tryFallback = true
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary streaming storyboard timed out; switching to fallback", e)
                tryFallback = true
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                Log.w(TAG, "Transient failure on streaming storyboard; switching to fallback", e)
                tryFallback = true
                break
            }
        }

        if (!tryFallback) {
            throw IllegalStateException("স্টোরিবোর্ড তৈরি করা যায়নি।")
        }

        onStatus("বিকল্প মডেল (${ModelConfig.displayNameForModel(ModelConfig.FALLBACK_MODEL_ID)}) দিয়ে লাইভ তৈরি হচ্ছে...")
        return withTimeout(ModelConfig.FALLBACK_TIMEOUT_MS) {
            streamWithModel(fallbackStoryboardModel, ModelConfig.FALLBACK_MODEL_ID)
        }
    }

    suspend fun regenerateSingleScene(
        existingScene: SceneSpec,
        storyContext: String,
        style: String,
        language: String,
        onStatus: (String) -> Unit
    ): Pair<SceneSpec, String> {
        val instruction = """
            গল্পের পটভূমি: $storyContext
            স্টাইল: $style, ভাষা: $language
            দৃশ্য #${existingScene.order} ("${existingScene.title}") নতুন করে আরও আকর্ষণীয় ও স্পষ্টভাবে সাজিয়ে দাও।
            আনুমানিক দৈর্ঘ্য: ${existingScene.durationSec} সেকেন্ড।
        """.trimIndent()

        return executeJsonWithRetryAndFallback(
            primary = primarySingleSceneModel,
            fallback = fallbackSingleSceneModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw ->
            parseSingleSceneJson(JSONObject(raw), existingScene.order).copy(
                id = existingScene.id,
                imageUri = existingScene.imageUri,
                voiceAudioPath = existingScene.voiceAudioPath,
                voiceSource = existingScene.voiceSource
            )
        }
    }

    suspend fun analyzeAudioBytes(
        audioBytes: ByteArray,
        mimeType: String,
        durationSec: Double,
        language: String,
        onStatus: (String) -> Unit
    ): AudioAnalysisResult {
        if (audioBytes.size > ModelConfig.MAX_INLINE_AUDIO_BYTES) {
            throw IllegalArgumentException("অডিও ফাইল খুব বড়। অনুগ্রহ করে ১৮ MB-এর নিচে অডিও দিন।")
        }
        val prompt = """
            এই অডিও ফাইলটি (মোট ~${durationSec.toInt()} সেকেন্ড) মনোযোগ দিয়ে শোনো এবং সময়সহ (startSec, endSec) কথাগুলো ভাগ করো।
            ভাষা: $language।
            প্রতিটি অংশের জন্য:
            - exact text / বাংলা সাবটাইটেল
            - emotion (joy/calm/excited/tense/sad/angry/mystery)
            - visualIdea (অ্যানিমেশনে কী দেখানো যাবে তার সংক্ষিপ্ত ধারণা)
            কমপক্ষে ৩টি এবং সর্বোচ্চ ৮টি অংশ তৈরি করো যাতে পুরো ${durationSec.toInt()} সেকেন্ড কাভার হয়।
        """.trimIndent()

        val payload = content {
            inlineData(audioBytes, mimeType)
            text(prompt)
        }

        val (result, modelId) = executeJsonWithRetryAndFallback(
            primary = primaryAudioModel,
            fallback = fallbackAudioModel,
            promptContent = payload,
            onStatus = onStatus
        ) { raw ->
            val obj = JSONObject(raw)
            val summary = obj.optString("summary", "অডিও বিশ্লেষণ সম্পন্ন")
            val arr = obj.optJSONArray("segments") ?: throw JSONException("segments পাওয়া যায়নি")
            val segments = mutableListOf<AudioSegment>()
            for (i in 0 until arr.length()) {
                val so = arr.getJSONObject(i)
                val start = so.optDouble("startSec", i * 4.0).coerceAtLeast(0.0)
                val end = so.optDouble("endSec", start + 4.0).coerceAtLeast(start + 1.5)
                segments.add(
                    AudioSegment(
                        startSec = start,
                        endSec = end,
                        text = so.optString("text", "").ifBlank { "অংশ ${i + 1}" },
                        emotion = EmotionType.fromId(so.optString("emotion", "calm")),
                        visualIdea = so.optString("visualIdea", "")
                    )
                )
            }
            if (segments.isEmpty()) throw JSONException("কোনো অডিও অংশ পাওয়া যায়নি")
            AudioAnalysisResult(summary = summary, segments = segments, modelUsed = "")
        }

        return result.copy(modelUsed = modelId)
    }

    private suspend fun executeStreamingTextWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        suspend fun streamFrom(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            return buffer.toString().trim()
        }

        val tryFallback = try {
            val text = withTimeout(ModelConfig.PRIMARY_TIMEOUT_MS) { streamFrom(primary) }
            if (text.isBlank()) throw IllegalStateException("খালি উত্তর পাওয়া গেছে।")
            return text to ModelConfig.PRIMARY_MODEL_ID
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary text stream timed out; falling back", e)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Transient text stream failure; falling back", e)
            true
        }

        if (!tryFallback) throw IllegalStateException("উত্তর তৈরি করা যায়নি।")
        val fallbackText = withTimeout(ModelConfig.FALLBACK_TIMEOUT_MS) { streamFrom(fallback) }
        if (fallbackText.isBlank()) throw IllegalStateException("বিকল্প মডেল থেকেও খালি উত্তর পাওয়া গেছে।")
        return fallbackText to ModelConfig.FALLBACK_MODEL_ID
    }

    suspend fun transcribeAudioDetailed(
        audioBytes: ByteArray,
        mimeType: String,
        languageHint: String = "স্বয়ংক্রিয়",
        onStatus: (String) -> Unit
    ): DetailedTranscriptResult {
        if (audioBytes.size > ModelConfig.MAX_INLINE_AUDIO_BYTES) {
            throw IllegalArgumentException("অডিও ফাইল খুব বড়। অনুগ্রহ করে ১৮ MB-এর নিচে অডিও দিন।")
        }
        val prompt = """
            এই অডিওটি হুবহু ট্রান্সক্রাইব করো।
            ভাষা ইঙ্গিত: $languageHint।
            - detectedLanguage: কোন ভাষায় কথা বলা হয়েছে তা সংক্ষেপে লেখো।
            - fullText: পুরো কথাটি স্পষ্টভাবে লেখো।
            - segments: সময় (startSec, endSec), speaker (যেমন "বক্তা ১") ও text সহ ভাগ করো।
        """.trimIndent()
        val payload = content {
            inlineData(audioBytes, mimeType)
            text(prompt)
        }
        val (result, modelId) = executeJsonWithRetryAndFallback(
            primary = primaryTranscribeModel,
            fallback = fallbackTranscribeModel,
            promptContent = payload,
            onStatus = onStatus
        ) { raw ->
            val obj = JSONObject(raw)
            val lang = obj.optString("detectedLanguage", languageHint).ifBlank { "অজানা" }
            val fullText = obj.optString("fullText", "").trim()
            val arr = obj.optJSONArray("segments")
            val segments = mutableListOf<TranscriptSegment>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val so = arr.getJSONObject(i)
                    val start = so.optDouble("startSec", i * 3.0).coerceAtLeast(0.0)
                    val end = so.optDouble("endSec", start + 3.0).coerceAtLeast(start + 0.5)
                    val txt = so.optString("text", "").trim()
                    if (txt.isNotEmpty()) {
                        segments.add(
                            TranscriptSegment(
                                startSec = start,
                                endSec = end,
                                speaker = so.optString("speaker", "বক্তা ১").ifBlank { "বক্তা ১" },
                                text = txt
                            )
                        )
                    }
                }
            }
            val safeFull = fullText.ifBlank { segments.joinToString(" ") { it.text } }
            if (safeFull.isBlank()) throw JSONException("অডিও থেকে কোনো কথা পাওয়া যায়নি")
            DetailedTranscriptResult(
                detectedLanguage = lang,
                fullText = safeFull,
                segments = segments,
                modelUsed = ""
            )
        }
        return result.copy(modelUsed = modelId)
    }

    suspend fun converseWithVoiceDirector(
        history: List<VoiceChatMessage>,
        userText: String?,
        audioBytes: ByteArray?,
        audioMimeType: String?,
        preferredLanguage: String,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val recentHistory = history.takeLast(8).joinToString("\n") { msg ->
            if (msg.isUser) "ব্যবহারকারী: ${msg.text}" else "পরিচালক: ${msg.text}"
        }
        val payload = content {
            if (audioBytes != null && !audioMimeType.isNullOrBlank()) {
                if (audioBytes.size > ModelConfig.MAX_INLINE_AUDIO_BYTES) {
                    throw IllegalArgumentException("অডিও ফাইল খুব বড়।")
                }
                inlineData(audioBytes, audioMimeType)
            }
            val prompt = buildString {
                if (recentHistory.isNotBlank()) {
                    appendLine("পূর্ববর্তী কথোপকথন:")
                    appendLine(recentHistory)
                    appendLine()
                }
                append("উত্তরের ভাষা: $preferredLanguage। ")
                if (!userText.isNullOrBlank()) {
                    append("ব্যবহারকারীর নতুন বার্তা: $userText")
                } else {
                    append("ব্যবহারকারীর পাঠানো এই ভয়েস অডিওটি শোনো এবং সরাসরি উত্তর দাও।")
                }
            }
            text(prompt)
        }
        return executeStreamingTextWithFallback(
            primary = primaryVoiceChatModel,
            fallback = fallbackVoiceChatModel,
            promptContent = payload,
            onChunk = onChunk
        )
    }

    suspend fun translateSpeechOrAudio(
        sourceText: String?,
        audioBytes: ByteArray?,
        audioMimeType: String?,
        sourceLang: String,
        targetLang: String,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val payload = content {
            if (audioBytes != null && !audioMimeType.isNullOrBlank()) {
                if (audioBytes.size > ModelConfig.MAX_INLINE_AUDIO_BYTES) {
                    throw IllegalArgumentException("অডিও ফাইল খুব বড়।")
                }
                inlineData(audioBytes, audioMimeType)
                text(
                    "উৎস ভাষা: $sourceLang (প্রয়োজনে স্বয়ংক্রিয়ভাবে শনাক্ত করো)। " +
                        "এই অডিওতে বলা কথাটি হুবহু কিন্তু স্বাভাবিক কথ্য ভঙ্গিতে '$targetLang' ভাষায় অনুবাদ করো। " +
                        "শুধু অনূদিত লেখাটি দাও।"
                )
            } else {
                val safeText = sourceText?.trim().orEmpty()
                if (safeText.isBlank()) throw IllegalArgumentException("অনুবাদের জন্য লেখা বা অডিও দিন।")
                text(
                    "উৎস ভাষা: $sourceLang। নিচের বাক্যটি স্বাভাবিক কথ্য ভঙ্গিতে '$targetLang' ভাষায় অনুবাদ করো। " +
                        "শুধু অনূদিত লেখাটি দাও:\n$safeText"
                )
            }
        }
        return executeStreamingTextWithFallback(
            primary = primaryTranslateModel,
            fallback = fallbackTranslateModel,
            promptContent = payload,
            onChunk = onChunk
        )
    }

    suspend fun generateScenesFromSegments(
        segments: List<AudioSegment>,
        style: String,
        language: String,
        onStatus: (String) -> Unit
    ): StoryboardResult {
        val segDesc = segments.mapIndexed { idx, s ->
            "${idx + 1}. [${"%.1f".format(s.startSec)}s - ${"%.1f".format(s.endSec)}s] (${s.emotion.id}) কথা: \"${s.text}\" | দৃশ্য ধারণা: ${s.visualIdea}"
        }.joinToString("\n")

        val instruction = """
            নিচের সময়সহ অডিও অংশগুলো থেকে ঠিক ${segments.size}টি সিঙ্ক করা অ্যানিমেশন দৃশ্য তৈরি করো।
            স্টাইল: $style, ভাষা: $language।
            প্রতিটি দৃশ্যের durationSec অবশ্যই সেই অংশের (endSec - startSec) সমান রাখো এবং narration-এ সেই অংশের কথা ব্যবহার করো।
            অংশসমূহ:
            $segDesc
        """.trimIndent()

        val (parsed, modelId) = executeJsonWithRetryAndFallback(
            primary = primaryStoryboardModel,
            fallback = fallbackStoryboardModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw -> parseStoryboardJson(raw) }

        return parsed.copy(modelUsed = modelId)
    }

    suspend fun planDramaSeries(
        titleHint: String,
        genre: String,
        premise: String,
        episodeCount: Int,
        visualStyle: String,
        onStatus: (String) -> Unit
    ): SeriesPlanResult {
        val safeEpCount = episodeCount.coerceIn(ModelConfig.MIN_EPISODES, ModelConfig.MAX_EPISODES)
        val instruction = """
            একটি মৌলিক বাংলা AI ড্রামা সিরিজের পরিকল্পনা ও চরিত্রের খাতা (Character Bible) তৈরি করো।
            শিরোনাম ধারণা: $titleHint
            ধরন (Genre): $genre
            মূল গল্প: $premise
            স্টাইল: $visualStyle
            পর্ব সংখ্যা: ঠিক $safeEpCount টি পর্ব
            ৩ থেকে ৪ টি মৌলিক প্রধান চরিত্র তৈরি করো—প্রতিটির জন্য নির্দিষ্ট shape, primaryColorHex, secondaryColorHex, personality, relationship ও voiceStyle দাও যাতে সব পর্বে একই থাকে।
        """.trimIndent()

        val (plan, modelId) = executeJsonWithRetryAndFallback(
            primary = primarySeriesModel,
            fallback = fallbackSeriesModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw ->
            val obj = JSONObject(raw)
            val title = obj.optString("title", titleHint).ifBlank { titleHint }
            val charsArr = obj.optJSONArray("characters") ?: throw JSONException("characters নেই")
            val characters = mutableListOf<CharacterBibleEntry>()
            for (i in 0 until charsArr.length()) {
                val c = charsArr.getJSONObject(i)
                characters.add(
                    CharacterBibleEntry(
                        name = c.optString("name", "চরিত্র ${i + 1}"),
                        role = c.optString("role", "চরিত্র"),
                        personality = c.optString("personality", ""),
                        relationship = c.optString("relationship", ""),
                        shape = CharacterShape.fromId(c.optString("shape", "human")),
                        primaryColorHex = c.optString("primaryColorHex", "#22D3EE"),
                        secondaryColorHex = c.optString("secondaryColorHex", "#F59E0B"),
                        voiceStyle = c.optString("voiceStyle", "স্বাভাবিক ও স্পষ্ট")
                    )
                )
            }
            val epsArr = obj.optJSONArray("episodes") ?: throw JSONException("episodes নেই")
            val episodes = mutableListOf<EpisodePlan>()
            for (i in 0 until epsArr.length()) {
                val e = epsArr.getJSONObject(i)
                episodes.add(
                    EpisodePlan(
                        episodeNumber = e.optInt("episodeNumber", i + 1),
                        title = e.optString("title", "পর্ব ${i + 1}"),
                        outline = e.optString("outline", "")
                    )
                )
            }
            SeriesPlanResult(
                title = title,
                characters = characters,
                episodes = episodes.sortedBy { it.episodeNumber },
                modelUsed = ""
            )
        }

        return plan.copy(modelUsed = modelId)
    }

    data class EpisodeScriptboardRequest(
        val series: DramaSeries,
        val episode: EpisodePlan,
        val selectedCharacterIds: Set<String> = emptySet(),
        val sceneCount: Int = 6,
        val totalDurationSec: Int = 45,
        val visualMode: com.example.data.model.VisualMode = com.example.data.model.VisualMode.MODE_2D,
        val mood: String = "নাটকীয়",
        val customDirections: String = "",
        val includeContinuity: Boolean = true
    )

    fun enforceCharacterBible(
        scene: SceneSpec,
        bibleCharacters: List<CharacterBibleEntry>
    ): SceneSpec {
        if (bibleCharacters.isEmpty()) return scene
        return scene.copy(
            characters = scene.characters.map { sceneChar ->
                val targetName = sceneChar.name.trim()
                val matched = bibleCharacters.firstOrNull { entry ->
                    val entryName = entry.name.trim()
                    entryName.equals(targetName, ignoreCase = true) ||
                        (entryName.isNotEmpty() && targetName.contains(entryName, ignoreCase = true)) ||
                        (targetName.isNotEmpty() && entryName.contains(targetName, ignoreCase = true))
                }
                if (matched != null) {
                    sceneChar.copy(
                        id = matched.id,
                        name = matched.name,
                        shape = matched.shape,
                        colorHex = matched.primaryColorHex,
                        secondaryColorHex = matched.secondaryColorHex,
                        clothingStyle = matched.clothingStyle,
                        hairStyle = matched.hairStyle,
                        hairColorHex = matched.hairColorHex,
                        skinToneHex = matched.skinToneHex,
                        accessory = matched.accessory,
                        scale = matched.heightScale,
                        rig = matched.rig,
                        costume = matched.costume
                    )
                } else sceneChar
            }
        )
    }

    suspend fun generateCustomEpisodeScriptboard(
        request: EpisodeScriptboardRequest,
        onStatus: (String) -> Unit
    ): StoryboardResult {
        val series = request.series
        val episode = request.episode
        val activeCast = if (request.selectedCharacterIds.isNotEmpty()) {
            series.characters.filter { it.id in request.selectedCharacterIds }
                .ifEmpty { series.characters }
        } else {
            series.characters
        }
        val sceneCount = request.sceneCount.coerceIn(ModelConfig.MIN_SCENES, ModelConfig.MAX_SCENES)
        val avgSec = (request.totalDurationSec.toDouble() / sceneCount).coerceIn(3.0, 12.0)

        val bible = activeCast.joinToString("\n") {
            "- ${it.name} (${it.role}): shape=${it.shape.id}, colorHex=${it.primaryColorHex}, secondaryColorHex=${it.secondaryColorHex}, clothingStyle=${it.clothingStyle.id}, hairStyle=${it.hairStyle.id}, hairColorHex=${it.hairColorHex}, skinToneHex=${it.skinToneHex}, accessory=${it.accessory.id}, defaultExpression=${it.defaultExpression.id}, heightScale=${it.heightScale}, কণ্ঠ=${it.voiceStyle}, স্বভাব=${it.personality}, সম্পর্ক=${it.relationship}"
        }.ifBlank { "কোনো নির্দিষ্ট চরিত্র নেই—গল্প অনুযায়ী মৌলিক বাংলা কার্টুন চরিত্র তৈরি করো।" }

        val priorSummaries = if (request.includeContinuity) {
            series.episodes
                .filter { it.episodeNumber < episode.episodeNumber && it.continuitySummary.isNotBlank() }
                .joinToString("\n") { "পর্ব ${it.episodeNumber} (${it.title}): ${it.continuitySummary}" }
                .ifBlank { "এটি প্রথম পর্ব বা আগের কোনো সারসংক্ষেপ নেই।" }
        } else {
            "আগের পর্বের সারসংক্ষেপ বাদ রেখে নতুনভাবে সাজাও।"
        }

        val extraNotes = request.customDirections.trim().ifBlank { "বিশেষ অতিরিক্ত নির্দেশনা নেই।" }

        val instruction = """
            তুমি একজন অভিজ্ঞ বাংলা ড্রামা ও অ্যানিমেশন স্ক্রিপ্টবোর্ড পরিচালক।
            ড্রামা সিরিজ: ${series.title} (${series.genre}, ভিজ্যুয়াল স্টাইল: ${series.visualStyle}, মোড: ${request.visualMode.labelBn})
            সিরিজের মূল গল্প: ${series.premise}
            পর্বের মেজাজ / টোন: ${request.mood}

            অংশগ্রহণকারী চরিত্রের খাতা (সব দৃশ্যে নাম, চেহারা, পোশাক, রঙ ও স্বভাব হুবহু একই রাখবে):
            $bible

            আগের পর্বগুলোর ধারাবাহিক সারসংক্ষেপ:
            $priorSummaries

            এখন তৈরি করো পর্ব ${episode.episodeNumber}: "${episode.title}"
            পর্বের রূপরেখা: ${episode.outline}
            অতিরিক্ত দৃশ্য/সংলাপ নির্দেশনা: $extraNotes

            কঠোর নিয়ম:
            - ঠিক $sceneCount টি ধারাবাহিক দৃশ্য (scene-by-scene scriptboard) তৈরি করো।
            - প্রতিটি দৃশ্যের আনুমানিক durationSec প্রায় ${"%.1f".format(avgSec)} সেকেন্ড (মোট ~${request.totalDurationSec} সেকেন্ড)।
            - প্রতিটি দৃশ্যে স্পষ্ট বাংলা narration, স্বাভাবিক চরিত্রভিত্তিক dialogue, speakerName, emotion, backgroundTheme, cameraMove ও transition দাও।
            - প্রতিটি দৃশ্যে অংশগ্রহণকারী ১-২ টি চরিত্র দাও যাদের x অবস্থান 0.25..0.75 এবং y অবস্থান 0.62..0.74।
            - summary ফিল্ডে পরের পর্বের জন্য ২ বাক্যে পরিষ্কার ধারাবাহিক সারসংক্ষেপ দাও।
            - ভাষা: শুদ্ধ ও প্রাণবন্ত বাংলা।
        """.trimIndent()

        val (parsed, modelId) = executeJsonWithRetryAndFallback(
            primary = primaryStoryboardModel,
            fallback = fallbackStoryboardModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw -> parseStoryboardJson(raw) }

        val syncedScenes = parsed.scenes.mapIndexed { idx, scene ->
            enforceCharacterBible(scene.copy(order = idx + 1), series.characters)
        }

        return parsed.copy(scenes = syncedScenes, modelUsed = modelId)
    }

    suspend fun generateEpisodeStoryboard(
        series: DramaSeries,
        episode: EpisodePlan,
        onStatus: (String) -> Unit
    ): StoryboardResult = generateCustomEpisodeScriptboard(
        request = EpisodeScriptboardRequest(
            series = series,
            episode = episode,
            sceneCount = 6,
            totalDurationSec = 54
        ),
        onStatus = onStatus
    )

    data class ScriptBreakdownRequest(
        val scriptText: String,
        val projectTitleHint: String = "",
        val pacing: StoryboardPacing = StoryboardPacing.BALANCED,
        val visualMode: VisualMode = VisualMode.MODE_2D,
        val aspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE,
        val panelCountHint: Int = 6,
        val autoCameraVariety: Boolean = true,
        val preferredCharacters: List<CharacterBibleEntry> = emptyList()
    )

    /**
     * Automatically breaks down a raw Bengali drama script into sequential storyboard panels
     * with cinematic camera angles, framing notes, lighting cues, weather FX, and character blocking.
     */
    suspend fun breakdownScriptToStoryboard(
        request: ScriptBreakdownRequest,
        onStatus: (String) -> Unit
    ): StoryboardResult {
        val cleanScript = request.scriptText.trim()
        if (cleanScript.length < 15) {
            throw IllegalArgumentException("অনুগ্রহ করে অন্তত কয়েক লাইনের বাংলা নাটকের স্ক্রিপ্ট লিখুন।")
        }
        val panelCount = request.panelCountHint.coerceIn(ModelConfig.MIN_SCENES, ModelConfig.MAX_SCENES)
        val castSection = if (request.preferredCharacters.isNotEmpty()) {
            request.preferredCharacters.joinToString("\n") {
                "- ${it.name} (${it.role}): shape=${it.shape.id}, colorHex=${it.primaryColorHex}, secondaryColorHex=${it.secondaryColorHex}, clothingStyle=${it.clothingStyle.id}, hairStyle=${it.hairStyle.id}, hairColorHex=${it.hairColorHex}, skinToneHex=${it.skinToneHex}, accessory=${it.accessory.id}"
            }
        } else {
            "কোনো পূর্বনির্ধারিত চরিত্র নেই—স্ক্রিপ্টের নাম অনুযায়ী মৌলিক বাংলা কার্টুন চরিত্র তৈরি করো এবং সব প্যানেলে একই নাম ও রঙ ব্যবহার করো।"
        }
        val cameraRule = if (request.autoCameraVariety) {
            "পরপর দুটি প্যানেলে একই cameraAngle দিও না—শুরুতে wide_establishing দিয়ে আবহ তৈরি করো, এরপর সংলাপ ও আবেগ অনুযায়ী medium_shot, two_shot, over_shoulder, close_up, low_angle, high_angle ও dutch_angle পর্যায়ক্রমে ব্যবহার করো।"
        } else {
            "স্ক্রিপ্টের স্বাভাবিক চাহিদা অনুযায়ী উপযুক্ত cameraAngle বেছে নাও।"
        }
        val pacingHint = when (request.pacing) {
            StoryboardPacing.BALANCED -> "প্রতিটি প্যানেলে ৪ থেকে ৭ সেকেন্ডের ভারসাম্যপূর্ণ দৈর্ঘ্য রাখো।"
            StoryboardPacing.DRAMATIC_SLOW -> "আবেগঘন বিরতি ও ক্লোজ-আপের জন্য প্রতিটি প্যানেলে ৬ থেকে ১০ সেকেন্ডের ধীর নাটকীয় দৈর্ঘ্য রাখো।"
            StoryboardPacing.FAST_CINEMATIC -> "দ্রুত কাট ও টানটান গতির জন্য প্রতিটি প্যানেলে ৩ থেকে ৫ সেকেন্ডের গতিশীল দৈর্ঘ্য রাখো।"
        }
        val titleLine = if (request.projectTitleHint.isNotBlank()) "প্রস্তাবিত শিরোনাম: ${request.projectTitleHint}" else "স্ক্রিপ্টের ভাব অনুযায়ী একটি সুন্দর বাংলা শিরোনাম দাও।"

        val instruction = """
            তুমি একজন আন্তর্জাতিক মানের বাংলা ড্রামা পরিচালক ও স্টোরিবোর্ড আর্টিস্ট।
            নিচের বাংলা নাটকের স্ক্রিপ্টটি মনোযোগ দিয়ে পড়ে ঠিক $panelCount টি ধারাবাহিক স্টোরিবোর্ড প্যানেলে (scene-by-scene panels) ভেঙে দাও।
            $titleLine
            ভিজ্যুয়াল মোড: ${request.visualMode.labelBn}, ফ্রেম অনুপাত: ${request.aspectRatio.id} (${request.aspectRatio.labelBn})
            পেসিং: ${request.pacing.labelBn} — $pacingHint

            চরিত্রের তালিকা (নাম, পোশাক ও রঙ সব প্যানেলে একই রাখো):
            $castSection

            বাংলা নাটকের স্ক্রিপ্ট:
            ---
            $cleanScript
            ---

            কঠোর নির্দেশনা:
            1. স্ক্রিপ্টের মূল সংলাপ (dialogue) ও বক্তার নাম (speakerName) যথাসম্ভব অবিকৃত রেখে প্রতিটি প্যানেলে বসাও।
            2. $cameraRule
            3. প্রতিটি প্যানেলে দাও:
               - title: সংক্ষিপ্ত দৃশ্য শিরোনাম (বাংলায়)
               - narration: দৃশ্যে কী ঘটছে তার অ্যাকশন/ন্যারেশন বর্ণনা (বাংলায়)
               - dialogue ও speakerName: স্ক্রিপ্টের সংলাপ ও বক্তা
               - cameraAngle: wide_establishing | medium_shot | close_up | over_shoulder | two_shot | low_angle | high_angle | dutch_angle
               - cameraMove: static | zoom_in | zoom_out | pan_left | pan_right | tilt_up
               - shotNotes: ক্যামেরা ফ্রেমিং, ফোকাস ও চরিত্র ব্লকিংয়ের নির্দেশনা (বাংলায় ১ বাক্যে)
               - lightingCue: আলো, ছায়া ও রঙের আবহের নির্দেশনা (বাংলায় ১ বাক্যে)
               - weatherEffect: দৃশ্যের আবহ অনুযায়ী none | rain | fireflies | snow | mist | confetti
               - emotion, backgroundTheme, accentColorHex, transition, durationSec
               - characters: ১-৩ টি চরিত্র (x: 0.25..0.75, y: 0.62..0.74)
            4. summary ফিল্ডে পুরো দৃশ্যধারার ২ বাক্যের ধারাবাহিক সারসংক্ষেপ দাও।
        """.trimIndent()

        val (parsed, modelId) = executeJsonWithRetryAndFallback(
            primary = primaryStoryboardModel,
            fallback = fallbackStoryboardModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw -> parseStoryboardJson(raw) }

        val syncedScenes = parsed.scenes.mapIndexed { idx, scene ->
            enforceCharacterBible(scene.copy(order = idx + 1), request.preferredCharacters)
        }
        val finalTitle = if (request.projectTitleHint.isNotBlank()) request.projectTitleHint.trim() else parsed.title
        return parsed.copy(title = finalTitle, scenes = syncedScenes, modelUsed = modelId)
    }

    private fun parseStoryboardJson(raw: String): StoryboardResult {
        val obj = JSONObject(raw)
        val title = obj.optString("title", "নতুন অ্যানিমেশন").ifBlank { "নতুন অ্যানিমেশন" }
        val summary = obj.optString("summary", "")
        val arr = obj.optJSONArray("scenes") ?: throw JSONException("scenes অ্যারে পাওয়া যায়নি")
        val scenes = mutableListOf<SceneSpec>()
        for (i in 0 until arr.length()) {
            scenes.add(parseSingleSceneJson(arr.getJSONObject(i), i + 1))
        }
        if (scenes.isEmpty()) throw JSONException("কোনো দৃশ্য তৈরি হয়নি")
        return StoryboardResult(title = title, summary = summary, scenes = scenes, modelUsed = "")
    }

    private fun parseSingleSceneJson(obj: JSONObject, order: Int): SceneSpec {
        val charsArr = obj.optJSONArray("characters")
        val characters = mutableListOf<SceneCharacter>()
        if (charsArr != null) {
            for (c in 0 until charsArr.length().coerceAtMost(3)) {
                val co = charsArr.getJSONObject(c)
                characters.add(
                    SceneCharacter(
                        id = UUID.randomUUID().toString(),
                        name = co.optString("name", "চরিত্র ${c + 1}").ifBlank { "চরিত্র ${c + 1}" },
                        shape = CharacterShape.fromId(co.optString("shape", "human")),
                        colorHex = co.optString("colorHex", "#22D3EE"),
                        secondaryColorHex = co.optString("secondaryColorHex", "#F59E0B"),
                        x = co.optDouble("x", 0.35 + c * 0.3).toFloat().coerceIn(0.18f, 0.82f),
                        y = co.optDouble("y", 0.68).toFloat().coerceIn(0.45f, 0.8f),
                        scale = co.optDouble("scale", 1.0).toFloat().coerceIn(0.7f, 1.4f),
                        action = CharacterAction.fromId(co.optString("action", "idle")),
                        emotion = EmotionType.fromId(co.optString("emotion", "calm"))
                    )
                )
            }
        }
        if (characters.isEmpty()) {
            characters.add(
                SceneCharacter(
                    name = "আরিফ",
                    shape = CharacterShape.HUMAN,
                    x = 0.5f,
                    y = 0.68f,
                    action = CharacterAction.TALK
                )
            )
        }
        return SceneSpec(
            id = UUID.randomUUID().toString(),
            order = order,
            title = obj.optString("title", "দৃশ্য $order").ifBlank { "দৃশ্য $order" },
            narration = obj.optString("narration", ""),
            dialogue = obj.optString("dialogue", ""),
            speakerName = obj.optString("speakerName", ""),
            emotion = EmotionType.fromId(obj.optString("emotion", "calm")),
            durationSec = obj.optDouble("durationSec", 5.0).coerceIn(2.0, 15.0),
            backgroundTheme = BackgroundTheme.fromId(obj.optString("backgroundTheme", "night_city")),
            accentColorHex = obj.optString("accentColorHex", "#22D3EE"),
            cameraMove = CameraMove.fromId(obj.optString("cameraMove", "zoom_in")),
            cameraAngle = CameraAngle.fromId(obj.optString("cameraAngle", "medium_shot")),
            shotNotes = obj.optString("shotNotes", ""),
            lightingCue = obj.optString("lightingCue", ""),
            weatherEffect = WeatherEffect.fromId(obj.optString("weatherEffect", "none")),
            transition = TransitionType.fromId(obj.optString("transition", "fade")),
            characters = characters
        )
    }

    private val textureImageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = ModelConfig.IMAGE_GEN_MODEL_ID,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    /**
     * Generates a real seamless fabric/costume texture using Firebase AI Logic
     * (`gemini-nano-banana-2.1`). Fails visibly on error/quota/App Check — never mocks output.
     */
    suspend fun generateCostumeTexture(
        prompt: String,
        clothingLabel: String,
        primaryColorHex: String,
        secondaryColorHex: String
    ): Bitmap {
        val cleanPrompt = prompt.trim()
        val fullPrompt = buildString {
            append("Create a flat, top-down, tileable seamless fabric texture swatch ")
            append("for an animated cartoon character's costume ($clothingLabel). ")
            append("Theme/pattern description: $cleanPrompt. ")
            append("Primary color palette: $primaryColorHex, accent color: $secondaryColorHex. ")
            append("No mannequin, no person, no text, no watermark, no 3D fold shadows, ")
            append("crisp high-contrast stylized textile artwork suitable for UV texture tiling.")
        }
        val response = withTimeout(ModelConfig.IMAGE_GEN_TIMEOUT_MS) {
            textureImageModel.generateContent(fullPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("AI মডেল কোনো টেক্সচার ইমেজ ফেরত দেয়নি।")
    }

    /**
     * Generates a stylized animated Bengali drama scene background using Firebase AI Logic
     * (`gemini-nano-banana-2.1`). Fails visibly on error/quota/App Check — never mocks output.
     */
    suspend fun generateSceneBackground(
        prompt: String,
        moodLabel: String,
        aspectRatio: AspectRatioOption
    ): Bitmap {
        val ratioText = when (aspectRatio) {
            AspectRatioOption.PORTRAIT -> "vertical 9:16 portrait composition"
            AspectRatioOption.LANDSCAPE -> "widescreen 16:9 cinematic composition"
            AspectRatioOption.SQUARE -> "balanced 1:1 square composition"
        }
        val fullPrompt = buildString {
            append("Create a rich, atmospheric 2D animated background illustration for a Bengali drama series. ")
            append("Scene description: ${prompt.trim()}. ")
            append("Mood and lighting: $moodLabel. ")
            append("Composition: $ratioText, leave clear standing space in the lower center for foreground animated characters. ")
            append("Painterly cinematic anime-cartoon background art, rich colors, atmospheric depth, no characters, no people, no text, no watermark.")
        }
        val response = withTimeout(ModelConfig.IMAGE_GEN_TIMEOUT_MS) {
            textureImageModel.generateContent(fullPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("AI মডেল কোনো ব্যাকগ্রাউন্ড ইমেজ ফেরত দেয়নি।")
    }

    /**
     * Generates YouTube Shorts / Reels / Facebook publishing metadata (title, caption, hashtags)
     * in Bengali using Gemini AI with split-timeout failover.
     */
    suspend fun generatePublishingMetadata(
        projectTitle: String,
        summary: String,
        sceneLines: String,
        onStatus: (String) -> Unit
    ): Pair<PublishingMetadata, String> {
        val instruction = """
            তুমি একজন অভিজ্ঞ বাংলা সোশ্যাল মিডিয়া ও YouTube Shorts/Reels কন্টেন্ট বিশেষজ্ঞ।
            নিচের বাংলা অ্যানিমেশন নাটকের ভিডিওর জন্য আকর্ষণীয় প্রকাশনা মেটাডেটা তৈরি করো:
            প্রজেক্টের নাম: $projectTitle
            সারসংক্ষেপ: $summary
            মূল দৃশ্য ও সংলাপ:
            $sceneLines

            নিয়ম:
            - title: কৌতূহল জাগানো ও ক্লিক-যোগ্য বাংলা শিরোনাম (৭০ অক্ষরের মধ্যে)
            - caption: ২ বাক্যে আকর্ষণীয় বাংলা বিবরণ ও দর্শকদের জন্য প্রশ্ন
            - hashtags: ৬-৮ টি জনপ্রিয় বাংলা ও ইংরেজি হ্যাশট্যাগ (# চিহ্ন ছাড়া)
        """.trimIndent()

        return executeJsonWithRetryAndFallback(
            primary = primaryPublishModel,
            fallback = fallbackPublishModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw ->
            val obj = JSONObject(raw)
            val title = obj.optString("title", projectTitle).ifBlank { projectTitle }
            val caption = obj.optString("caption", summary)
            val arr = obj.optJSONArray("hashtags")
            val tags = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val t = arr.optString(i).trim().removePrefix("#")
                        if (t.isNotBlank()) add(t)
                    }
                }
            }
            PublishingMetadata(title = title, caption = caption, hashtags = tags)
        }
    }

    data class ScenePolishResult(
        val dialogue: String,
        val emotion: EmotionType,
        val cameraAngle: CameraAngle,
        val sfxPreset: SfxPreset,
        val action: CharacterAction
    )

    private val scenePolishSchema = Schema.obj(
        properties = mapOf(
            "dialogue" to Schema.string("আরও নাটকীয়, স্বাভাবিক ও আবেগময় বাংলা সংলাপ"),
            "emotion" to Schema.string("joy, sad, angry, tense, mystery, calm, or excited"),
            "cameraAngle" to Schema.string("wide_establishing, medium_shot, close_up, over_shoulder, two_shot, low_angle, high_angle, or dutch_angle"),
            "sfxPreset" to Schema.string("none, village_morning_birds, crickets, river_waves, tin_roof_rain, fan_clock, kitchen_ambience, tea_cup, door_knock, dhaka_traffic, hat_bazar, rickshaw_bell, car_horn, train_whistle, campus_ambience, school_bell, rain_ambience, footsteps, applause, suspense_boom, wind, or sparkle"),
            "action" to Schema.string("idle, walk, wave, talk, or jump")
        )
    )

    private val primaryPolishModel: GenerativeModel by lazy {
        buildModel(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.PRIMARY_THINKING_LEVEL, scenePolishSchema)
    }

    private val fallbackPolishModel: GenerativeModel by lazy {
        buildModel(ModelConfig.FALLBACK_MODEL_ID, ModelConfig.FALLBACK_THINKING_LEVEL, scenePolishSchema)
    }

    /**
     * Polishes a Bengali scene dialogue/narration line for stronger dramatic pacing
     * and recommends matching emotion, camera framing, SFX cue, and character action.
     */
    suspend fun polishSceneDialogue(
        sceneTitle: String,
        currentText: String,
        speakerName: String,
        onStatus: (String) -> Unit
    ): Pair<ScenePolishResult, String> {
        val instruction = """
            তুমি একজন অভিজ্ঞ বাংলা নাটকের চিত্রনাট্যকার ও পরিচালক।
            নিচের দৃশ্যের সংলাপটি আরও স্বাভাবিক, আবেগময় ও নাটকীয় বাংলায় পরিমার্জিত করো এবং উপযুক্ত আবেগ, ক্যামেরা অ্যাঙ্গেল, সাউন্ড ইফেক্ট ও অ্যাকশন নির্বাচন করো।
            দৃশ্যের নাম: $sceneTitle
            বক্তা: ${speakerName.ifBlank { "মূল চরিত্র" }}
            বর্তমান সংলাপ: $currentText

            নিয়ম:
            - dialogue: সংক্ষিপ্ত (১-২ বাক্য), প্রাণবন্ত ও অভিনয়যোগ্য বাংলা সংলাপ
            - emotion: joy / sad / angry / tense / mystery / calm / excited
            - cameraAngle: wide_establishing / medium_shot / close_up / over_shoulder / two_shot / low_angle / high_angle / dutch_angle
            - sfxPreset: village_morning_birds / crickets / river_waves / tin_roof_rain / fan_clock / kitchen_ambience / tea_cup / door_knock / dhaka_traffic / hat_bazar / rickshaw_bell / car_horn / train_whistle / campus_ambience / school_bell / applause / rain_ambience / footsteps / suspense_boom / wind / sparkle / none
            - action: idle / walk / wave / talk / jump
        """.trimIndent()

        return executeJsonWithRetryAndFallback(
            primary = primaryPolishModel,
            fallback = fallbackPolishModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw ->
            val obj = JSONObject(raw)
            val polished = obj.optString("dialogue", currentText).trim().ifBlank { currentText }
            ScenePolishResult(
                dialogue = polished,
                emotion = EmotionType.fromId(obj.optString("emotion", "calm")),
                cameraAngle = CameraAngle.fromId(obj.optString("cameraAngle", "medium_shot")),
                sfxPreset = SfxPreset.fromId(obj.optString("sfxPreset", "none")),
                action = CharacterAction.fromId(obj.optString("action", "talk"))
            )
        }
    }

    data class AutoDirectorCue(
        val order: Int,
        val emotion: EmotionType,
        val cameraAngle: CameraAngle,
        val sfxPreset: SfxPreset,
        val transition: TransitionType,
        val durationSec: Double
    )

    data class AutoDirectorPlan(
        val bgMusicPreset: BgMusicPreset,
        val cues: List<AutoDirectorCue>
    )

    private val autoDirectorSchema = Schema.obj(
        properties = mapOf(
            "bgMusicPreset" to Schema.string("none, calm, upbeat, dramatic, or mystery"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "order" to Schema.integer("Scene order starting at 1"),
                        "emotion" to Schema.string("joy, sad, angry, tense, mystery, calm, or excited"),
                        "cameraAngle" to Schema.string("wide_establishing, medium_shot, close_up, over_shoulder, two_shot, low_angle, high_angle, or dutch_angle"),
                        "sfxPreset" to Schema.string("none, village_morning_birds, crickets, river_waves, tin_roof_rain, fan_clock, kitchen_ambience, tea_cup, door_knock, dhaka_traffic, hat_bazar, rickshaw_bell, car_horn, train_whistle, campus_ambience, school_bell, rain_ambience, footsteps, applause, suspense_boom, wind, or sparkle"),
                        "transition" to Schema.string("fade, slide_left, zoom, or wipe"),
                        "durationSec" to Schema.double("Suggested duration in seconds between 3.0 and 14.0")
                    )
                )
            )
        )
    )

    private val primaryAutoDirectorModel: GenerativeModel by lazy {
        buildModel(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.PRIMARY_THINKING_LEVEL, autoDirectorSchema)
    }

    private val fallbackAutoDirectorModel: GenerativeModel by lazy {
        buildModel(ModelConfig.FALLBACK_MODEL_ID, ModelConfig.FALLBACK_THINKING_LEVEL, autoDirectorSchema)
    }

    /**
     * One-tap AI Auto-Director that analyzes all project scenes and assigns cohesive
     * background music, camera framing, SFX cues, transitions, mood, and paced durations.
     */
    suspend fun autoDirectProject(
        project: StudioProject,
        onStatus: (String) -> Unit
    ): Pair<AutoDirectorPlan, String> {
        val sceneSummary = project.scenes.joinToString("\n") { s ->
            val line = s.dialogue.ifBlank { s.narration }.take(220)
            "দৃশ্য ${s.order}: ${s.title} | সংলাপ/বর্ণনা: $line"
        }
        val instruction = """
            তুমি একজন অভিজ্ঞ বাংলা চলচ্চিত্র ও অ্যানিমেশন পরিচালক।
            নিচের পুরো প্রজেক্টটির সব দৃশ্য বিশ্লেষণ করে সেরা ব্যাকগ্রাউন্ড মিউজিক এবং প্রতিটি দৃশ্যের জন্য আলাদা ক্যামেরা অ্যাঙ্গেল, সাউন্ড ইফেক্ট, ট্রানজিশন, আবেগ ও উপযুক্ত সময় (সংলাপের দৈর্ঘ্য অনুযায়ী) নির্ধারণ করো।

            প্রজেক্টের নাম: ${project.title}
            স্টাইল: ${project.style}
            দৃশ্যসমূহ:
            $sceneSummary

            নিয়ম:
            - bgMusicPreset: none / calm / upbeat / dramatic / mystery
            - প্রতিটি দৃশ্যের জন্য বৈচিত্র্যময় cameraAngle ব্যবহার করো (wide_establishing, medium_shot, close_up, over_shoulder, two_shot, low_angle, high_angle, dutch_angle)
            - sfxPreset: village_morning_birds / crickets / river_waves / tin_roof_rain / fan_clock / kitchen_ambience / tea_cup / door_knock / dhaka_traffic / hat_bazar / rickshaw_bell / car_horn / train_whistle / campus_ambience / school_bell / applause / rain_ambience / footsteps / suspense_boom / wind / sparkle / none
            - transition: fade / slide_left / zoom / wipe
            - durationSec: ৩.০ থেকে ১৪.০ এর মধ্যে (প্রতি ৪-৫ বাংলা শব্দের জন্য প্রায় ২ সেকেন্ড)
        """.trimIndent()

        return executeJsonWithRetryAndFallback(
            primary = primaryAutoDirectorModel,
            fallback = fallbackAutoDirectorModel,
            promptContent = content { text(instruction) },
            onStatus = onStatus
        ) { raw ->
            val obj = JSONObject(raw)
            val bgm = BgMusicPreset.fromId(obj.optString("bgMusicPreset", project.bgMusicPreset.id))
            val arr = obj.optJSONArray("scenes")
            val cues = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val fallbackScene = project.scenes.getOrNull(i)
                        val order = item.optInt("order", fallbackScene?.order ?: (i + 1))
                        val dur = item.optDouble("durationSec", fallbackScene?.durationSec ?: 5.0)
                            .takeIf { it.isFinite() }?.coerceIn(3.0, 14.0)
                            ?: (fallbackScene?.durationSec ?: 5.0).coerceIn(3.0, 14.0)
                        add(
                            AutoDirectorCue(
                                order = order,
                                emotion = EmotionType.fromId(item.optString("emotion", fallbackScene?.emotion?.id ?: "calm")),
                                cameraAngle = CameraAngle.fromId(item.optString("cameraAngle", fallbackScene?.cameraAngle?.id ?: "medium_shot")),
                                sfxPreset = SfxPreset.fromId(item.optString("sfxPreset", "none")),
                                transition = TransitionType.fromId(item.optString("transition", "fade")),
                                durationSec = dur
                            )
                        )
                    }
                }
            }
            AutoDirectorPlan(bgMusicPreset = bgm, cues = cues)
        }
    }
}
