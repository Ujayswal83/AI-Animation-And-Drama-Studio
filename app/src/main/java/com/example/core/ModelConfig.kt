package com.example.core

import com.google.firebase.ai.type.ThinkingLevel

/**
 * Centralized AI model configuration & fallback table (per PRD Section 5).
 * Only free-tier supported Firebase AI Logic models are used.
 */
object ModelConfig {
    // Primary model for story/script, strict scene JSON, and multimodal audio analysis
    const val PRIMARY_MODEL_ID = "gemini-4-hydrogen"
    val PRIMARY_THINKING_LEVEL = ThinkingLevel.LOW

    // Automatic fallback & fast lightweight tasks (quick edits, JSON retry, translation)
    const val FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"
    val FALLBACK_THINKING_LEVEL = ThinkingLevel.MINIMAL

    // Secondary free-tier alternative documented in Firebase AI Logic
    // IMPORTANT: Never use ThinkingLevel.MINIMAL on gemini-4-hydrogen or gemini-3.8-flash (HTTP 400).
    const val ALT_MODEL_ID = "gemini-3.8-flash"
    val ALT_THINKING_LEVEL = ThinkingLevel.LOW

    // Audio TTS preview model (free tier)
    const val TTS_MODEL_ID = "gemini-3.1-flash-tts-preview"

    // Image-generating Gemini model for seamless AI costume fabric textures (Nano Banana 2.1)
    const val IMAGE_GEN_MODEL_ID = "gemini-nano-banana-2.1"

    // Split timeout budgets keeping total attempt under 60s
    const val PRIMARY_TIMEOUT_MS = 25_000L
    const val FALLBACK_TIMEOUT_MS = 35_000L
    const val MULTI_MODEL_PER_ATTEMPT_TIMEOUT_MS = 20_000L
    const val IMAGE_GEN_TIMEOUT_MS = 60_000L

    // Output token cap for structured multi-scene JSON (shared with thinking tokens)
    const val STRUCTURED_MAX_OUTPUT_TOKENS = 8192
    const val CONCEPT_MAX_OUTPUT_TOKENS = 4096

    // Auto-rotation selector ID
    const val AUTO_MODEL_ID = ""

    data class FreeModelOption(
        val id: String,
        val labelBn: String,
        val labelEn: String,
        val thinkingLevel: ThinkingLevel?
    )

    val FREE_MODEL_OPTIONS: List<FreeModelOption> = listOf(
        FreeModelOption(
            id = AUTO_MODEL_ID,
            labelBn = "অটো (৩টি ফ্রি)",
            labelEn = "Auto (3 Free)",
            thinkingLevel = null
        ),
        FreeModelOption(
            id = PRIMARY_MODEL_ID,
            labelBn = "Hydrogen",
            labelEn = "Hydrogen",
            thinkingLevel = PRIMARY_THINKING_LEVEL
        ),
        FreeModelOption(
            id = ALT_MODEL_ID,
            labelBn = "Flash 3.8",
            labelEn = "Flash 3.8",
            thinkingLevel = ALT_THINKING_LEVEL
        ),
        FreeModelOption(
            id = FALLBACK_MODEL_ID,
            labelBn = "Flash-Lite",
            labelEn = "Flash-Lite",
            thinkingLevel = FALLBACK_THINKING_LEVEL
        )
    )

    val FREE_TEXT_MODEL_CHAIN: List<Pair<String, ThinkingLevel>> = listOf(
        PRIMARY_MODEL_ID to PRIMARY_THINKING_LEVEL,
        ALT_MODEL_ID to ALT_THINKING_LEVEL,
        FALLBACK_MODEL_ID to FALLBACK_THINKING_LEVEL
    )

    /**
     * Returns all 3 free-tier text/JSON models in priority order.
     * If [preferredId] matches one of them, it is tried first and the other two act as
     * automatic failover targets on quota/429/503/504/timeout errors.
     */
    fun freeModelOrder(preferredId: String = AUTO_MODEL_ID): List<Pair<String, ThinkingLevel>> {
        val preferred = FREE_TEXT_MODEL_CHAIN.firstOrNull { it.first == preferredId }
            ?: return FREE_TEXT_MODEL_CHAIN
        return listOf(preferred) + FREE_TEXT_MODEL_CHAIN.filterNot { it.first == preferredId }
    }

    // Safety limits from PRD
    const val MAX_AUDIO_RECORD_SECONDS = 60
    const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024 // keep safely under 20MB
    const val MAX_INLINE_TOTAL_MEDIA_BYTES = 18 * 1024 * 1024 // photos + audio combined under 20MB
    const val MAX_CHARACTER_PHOTOS = 6
    const val MAX_CHARACTER_PHOTO_DIM = 768
    const val MIN_SCENES = 3
    const val MAX_SCENES = 8
    const val MIN_EPISODES = 3
    const val MAX_EPISODES = 10

    const val MODEL_SYSTEM_SAFETY_RULE =
        "তুমি একটি নিরাপদ, সৃজনশীল AI অ্যানিমেশন ও ড্রামা স্টুডিও পরিচালক। " +
        "কোনো পরিচিত কপিরাইটযুক্ত চরিত্র (যেমন ডোরেমন, মিকি মাউস, স্পাইডারম্যান, ব্যাটম্যান ইত্যাদি) " +
        "বা বাস্তব ব্যক্তির হুবহু নকল তৈরি করবে না—সবসময় মৌলিক কার্টুন চরিত্র বানাবে। " +
        "কোনো প্রোগ্রামিং কোড লিখবে না; শুধু নির্দেশিত স্ট্রাকচার্ড JSON তথ্য দেবে।"

    fun displayNameForModel(id: String): String = when (id) {
        AUTO_MODEL_ID -> "অটো (৩টি ফ্রি মডেল)"
        PRIMARY_MODEL_ID -> "Gemini 4 Hydrogen"
        FALLBACK_MODEL_ID -> "Gemini 3.5 Flash-Lite"
        ALT_MODEL_ID -> "Gemini 3.8 Flash"
        TTS_MODEL_ID -> "Gemini 3.1 Flash TTS"
        IMAGE_GEN_MODEL_ID -> "Gemini Nano Banana 2.1"
        else -> id
    }
}
