package com.example.data.model

import org.json.JSONObject

enum class CostumePattern(val id: String, val labelBn: String) {
    SOLID("solid", "এক রঙা"),
    STRIPES("stripes", "স্ট্রাইপ"),
    DOTS("dots", "পোলকা ডট"),
    DIAMOND("diamond", "বরফি"),
    FLORAL_MOTIF("floral", "ফুলেল"),
    JAMDANI("jamdani", "জামদানি"),
    GRID_TECH("grid_tech", "সাইবার গ্রিড");

    companion object {
        fun fromId(id: String): CostumePattern =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SOLID
    }
}

enum class TrimStyle(val id: String, val labelBn: String) {
    NONE("none", "নেই"),
    GOLD_BORDER("gold_border", "সোনালি পাড়"),
    NEON_EDGE("neon_edge", "নিয়ন এজ"),
    ROYAL_STITCH("royal_stitch", "রয়্যাল স্টিচ"),
    DOUBLE_BAND("double_band", "ডাবল ব্যান্ড");

    companion object {
        fun fromId(id: String): TrimStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class EmblemStyle(val id: String, val labelBn: String) {
    NONE("none", "নেই"),
    STAR("star", "তারা"),
    LOTUS("lotus", "পদ্ম"),
    SHIELD("shield", "ঢাল"),
    LIGHTNING("lightning", "বজ্র"),
    CRESCENT("crescent", "চাঁদ");

    companion object {
        fun fromId(id: String): EmblemStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class RigPosePreset(val id: String, val labelBn: String) {
    NEUTRAL("neutral", "স্বাভাবিক"),
    HERO("hero", "বীরত্বপূর্ণ"),
    WAVE("wave", "অভিবাদন"),
    RUN("run", "দৌড়ানো"),
    THINK("think", "চিন্তামগ্ন"),
    ACTION("action", "অ্যাকশন");

    fun toRigConfig(current: CharacterRigConfig = CharacterRigConfig()): CharacterRigConfig =
        when (this) {
            NEUTRAL -> current.copy(
                headTilt = 0f,
                headNod = 0f,
                torsoLean = 0f,
                leftShoulder = 12f,
                leftElbow = 8f,
                rightShoulder = -12f,
                rightElbow = -8f,
                leftHip = 4f,
                leftKnee = 0f,
                rightHip = -4f,
                rightKnee = 0f
            )
            HERO -> current.copy(
                headTilt = -4f,
                headNod = -5f,
                torsoLean = -4f,
                leftShoulder = 48f,
                leftElbow = -68f,
                rightShoulder = -48f,
                rightElbow = 68f,
                leftHip = 16f,
                leftKnee = -4f,
                rightHip = -16f,
                rightKnee = 4f
            )
            WAVE -> current.copy(
                headTilt = 8f,
                headNod = 0f,
                torsoLean = 5f,
                leftShoulder = 18f,
                leftElbow = 12f,
                rightShoulder = -125f,
                rightElbow = -45f,
                leftHip = 6f,
                leftKnee = 0f,
                rightHip = -8f,
                rightKnee = 6f
            )
            RUN -> current.copy(
                headTilt = 0f,
                headNod = 6f,
                torsoLean = 18f,
                leftShoulder = -58f,
                leftElbow = -72f,
                rightShoulder = 52f,
                rightElbow = -68f,
                leftHip = 46f,
                leftKnee = 52f,
                rightHip = -42f,
                rightKnee = 36f
            )
            THINK -> current.copy(
                headTilt = 10f,
                headNod = 10f,
                torsoLean = -2f,
                leftShoulder = 22f,
                leftElbow = -35f,
                rightShoulder = -72f,
                rightElbow = -96f,
                leftHip = 5f,
                leftKnee = 0f,
                rightHip = -5f,
                rightKnee = 0f
            )
            ACTION -> current.copy(
                headTilt = -6f,
                headNod = 4f,
                torsoLean = 12f,
                leftShoulder = 78f,
                leftElbow = -28f,
                rightShoulder = -92f,
                rightElbow = 16f,
                leftHip = 28f,
                leftKnee = 22f,
                rightHip = -32f,
                rightKnee = 10f
            )
        }
}

enum class RigJoint(val id: String, val labelBn: String) {
    HEAD("head", "মাথা"),
    TORSO("torso", "কোমর"),
    LEFT_ARM("left_arm", "বাম হাত"),
    RIGHT_ARM("right_arm", "ডান হাত"),
    LEFT_LEG("left_leg", "বাম পা"),
    RIGHT_LEG("right_leg", "ডান পা")
}

/**
 * Full 2D/3D articulated skeletal rig parameters (degrees & normalized proportions).
 * Stored inside SceneCharacter and CharacterBibleEntry maps for zero-migration persistence.
 */
data class CharacterRigConfig(
    val headTilt: Float = 0f,       // -35..35 deg
    val headNod: Float = 0f,        // -25..25 deg (used in 3D pitch & 2D offset)
    val torsoLean: Float = 0f,      // -30..30 deg
    val leftShoulder: Float = 12f,  // -140..140 deg
    val leftElbow: Float = 8f,      // -120..120 deg
    val rightShoulder: Float = -12f,// -140..140 deg
    val rightElbow: Float = -8f,    // -120..120 deg
    val leftHip: Float = 4f,        // -70..70 deg
    val leftKnee: Float = 0f,       // -10..100 deg
    val rightHip: Float = -4f,      // -70..70 deg
    val rightKnee: Float = 0f,      // -10..100 deg
    val headScale: Float = 1.0f,    // 0.8..1.3
    val shoulderWidth: Float = 1.0f,// 0.8..1.35
    val limbLength: Float = 1.0f    // 0.8..1.3
) {
    val isCustomized: Boolean
        get() = headTilt != 0f || headNod != 0f || torsoLean != 0f ||
            leftShoulder != 12f || leftElbow != 8f ||
            rightShoulder != -12f || rightElbow != -8f ||
            leftHip != 4f || leftKnee != 0f ||
            rightHip != -4f || rightKnee != 0f ||
            headScale != 1.0f || shoulderWidth != 1.0f || limbLength != 1.0f

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("headTilt", headTilt.toDouble().coerceIn(-35.0, 35.0))
        put("headNod", headNod.toDouble().coerceIn(-25.0, 25.0))
        put("torsoLean", torsoLean.toDouble().coerceIn(-30.0, 30.0))
        put("leftShoulder", leftShoulder.toDouble().coerceIn(-140.0, 140.0))
        put("leftElbow", leftElbow.toDouble().coerceIn(-120.0, 120.0))
        put("rightShoulder", rightShoulder.toDouble().coerceIn(-140.0, 140.0))
        put("rightElbow", rightElbow.toDouble().coerceIn(-120.0, 120.0))
        put("leftHip", leftHip.toDouble().coerceIn(-70.0, 70.0))
        put("leftKnee", leftKnee.toDouble().coerceIn(-10.0, 100.0))
        put("rightHip", rightHip.toDouble().coerceIn(-70.0, 70.0))
        put("rightKnee", rightKnee.toDouble().coerceIn(-10.0, 100.0))
        put("headScale", headScale.toDouble().coerceIn(0.8, 1.3))
        put("shoulderWidth", shoulderWidth.toDouble().coerceIn(0.8, 1.35))
        put("limbLength", limbLength.toDouble().coerceIn(0.8, 1.3))
    }

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "headTilt" to headTilt.toDouble().coerceIn(-35.0, 35.0),
        "headNod" to headNod.toDouble().coerceIn(-25.0, 25.0),
        "torsoLean" to torsoLean.toDouble().coerceIn(-30.0, 30.0),
        "leftShoulder" to leftShoulder.toDouble().coerceIn(-140.0, 140.0),
        "leftElbow" to leftElbow.toDouble().coerceIn(-120.0, 120.0),
        "rightShoulder" to rightShoulder.toDouble().coerceIn(-140.0, 140.0),
        "rightElbow" to rightElbow.toDouble().coerceIn(-120.0, 120.0),
        "leftHip" to leftHip.toDouble().coerceIn(-70.0, 70.0),
        "leftKnee" to leftKnee.toDouble().coerceIn(-10.0, 100.0),
        "rightHip" to rightHip.toDouble().coerceIn(-70.0, 70.0),
        "rightKnee" to rightKnee.toDouble().coerceIn(-10.0, 100.0),
        "headScale" to headScale.toDouble().coerceIn(0.8, 1.3),
        "shoulderWidth" to shoulderWidth.toDouble().coerceIn(0.8, 1.35),
        "limbLength" to limbLength.toDouble().coerceIn(0.8, 1.3)
    )

    companion object {
        fun fromJsonObject(obj: JSONObject?): CharacterRigConfig {
            if (obj == null) return CharacterRigConfig()
            return CharacterRigConfig(
                headTilt = obj.optDouble("headTilt", 0.0).toFloat().coerceIn(-35f, 35f),
                headNod = obj.optDouble("headNod", 0.0).toFloat().coerceIn(-25f, 25f),
                torsoLean = obj.optDouble("torsoLean", 0.0).toFloat().coerceIn(-30f, 30f),
                leftShoulder = obj.optDouble("leftShoulder", 12.0).toFloat().coerceIn(-140f, 140f),
                leftElbow = obj.optDouble("leftElbow", 8.0).toFloat().coerceIn(-120f, 120f),
                rightShoulder = obj.optDouble("rightShoulder", -12.0).toFloat().coerceIn(-140f, 140f),
                rightElbow = obj.optDouble("rightElbow", -8.0).toFloat().coerceIn(-120f, 120f),
                leftHip = obj.optDouble("leftHip", 4.0).toFloat().coerceIn(-70f, 70f),
                leftKnee = obj.optDouble("leftKnee", 0.0).toFloat().coerceIn(-10f, 100f),
                rightHip = obj.optDouble("rightHip", -4.0).toFloat().coerceIn(-70f, 70f),
                rightKnee = obj.optDouble("rightKnee", 0.0).toFloat().coerceIn(-10f, 100f),
                headScale = obj.optDouble("headScale", 1.0).toFloat().coerceIn(0.8f, 1.3f),
                shoulderWidth = obj.optDouble("shoulderWidth", 1.0).toFloat().coerceIn(0.8f, 1.35f),
                limbLength = obj.optDouble("limbLength", 1.0).toFloat().coerceIn(0.8f, 1.3f)
            )
        }

        fun fromMap(map: Map<*, *>?): CharacterRigConfig {
            if (map == null) return CharacterRigConfig()
            fun f(key: String, def: Float, lo: Float, hi: Float): Float =
                (map[key] as? Number)?.toFloat()?.coerceIn(lo, hi) ?: def
            return CharacterRigConfig(
                headTilt = f("headTilt", 0f, -35f, 35f),
                headNod = f("headNod", 0f, -25f, 25f),
                torsoLean = f("torsoLean", 0f, -30f, 30f),
                leftShoulder = f("leftShoulder", 12f, -140f, 140f),
                leftElbow = f("leftElbow", 8f, -120f, 120f),
                rightShoulder = f("rightShoulder", -12f, -140f, 140f),
                rightElbow = f("rightElbow", -8f, -120f, 120f),
                leftHip = f("leftHip", 4f, -70f, 70f),
                leftKnee = f("leftKnee", 0f, -10f, 100f),
                rightHip = f("rightHip", -4f, -70f, 70f),
                rightKnee = f("rightKnee", 0f, -10f, 100f),
                headScale = f("headScale", 1.0f, 0.8f, 1.3f),
                shoulderWidth = f("shoulderWidth", 1.0f, 0.8f, 1.35f),
                limbLength = f("limbLength", 1.0f, 0.8f, 1.3f)
            )
        }
    }
}

/**
 * Custom costume layers & AI-generated fabric texture metadata.
 * `texturePath` stores the on-device PNG file path from Firebase AI Logic (`gemini-nano-banana-2.1`).
 */
data class CustomCostumeConfig(
    val pattern: CostumePattern = CostumePattern.SOLID,
    val patternOpacity: Float = 0.55f,
    val trimStyle: TrimStyle = TrimStyle.NONE,
    val capeEnabled: Boolean = false,
    val capeColorHex: String = "#A855F7",
    val beltEnabled: Boolean = false,
    val emblemStyle: EmblemStyle = EmblemStyle.NONE,
    val emblemColorHex: String = "#F59E0B",
    val texturePath: String? = null,
    val texturePrompt: String = "",
    val textureScale: Float = 1.0f
) {
    val isCustomized: Boolean
        get() = pattern != CostumePattern.SOLID ||
            trimStyle != TrimStyle.NONE ||
            capeEnabled ||
            beltEnabled ||
            emblemStyle != EmblemStyle.NONE ||
            !texturePath.isNullOrBlank()

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("pattern", pattern.id)
        put("patternOpacity", patternOpacity.toDouble().coerceIn(0.0, 1.0))
        put("trimStyle", trimStyle.id)
        put("capeEnabled", capeEnabled)
        put("capeColorHex", capeColorHex)
        put("beltEnabled", beltEnabled)
        put("emblemStyle", emblemStyle.id)
        put("emblemColorHex", emblemColorHex)
        if (!texturePath.isNullOrBlank()) put("texturePath", texturePath)
        put("texturePrompt", texturePrompt)
        put("textureScale", textureScale.toDouble().coerceIn(0.5, 2.5))
    }

    /**
     * Syncs costume structure & AI prompt to Firestore without uploading raw local PNG paths.
     */
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "pattern" to pattern.id,
        "patternOpacity" to patternOpacity.toDouble().coerceIn(0.0, 1.0),
        "trimStyle" to trimStyle.id,
        "capeEnabled" to capeEnabled,
        "capeColorHex" to capeColorHex,
        "beltEnabled" to beltEnabled,
        "emblemStyle" to emblemStyle.id,
        "emblemColorHex" to emblemColorHex,
        "texturePrompt" to texturePrompt,
        "textureScale" to textureScale.toDouble().coerceIn(0.5, 2.5)
    )

    companion object {
        fun fromJsonObject(obj: JSONObject?): CustomCostumeConfig {
            if (obj == null) return CustomCostumeConfig()
            return CustomCostumeConfig(
                pattern = CostumePattern.fromId(obj.optString("pattern", "solid")),
                patternOpacity = obj.optDouble("patternOpacity", 0.55).toFloat().coerceIn(0f, 1f),
                trimStyle = TrimStyle.fromId(obj.optString("trimStyle", "none")),
                capeEnabled = obj.optBoolean("capeEnabled", false),
                capeColorHex = obj.optString("capeColorHex", "#A855F7").ifBlank { "#A855F7" },
                beltEnabled = obj.optBoolean("beltEnabled", false),
                emblemStyle = EmblemStyle.fromId(obj.optString("emblemStyle", "none")),
                emblemColorHex = obj.optString("emblemColorHex", "#F59E0B").ifBlank { "#F59E0B" },
                texturePath = obj.optString("texturePath").takeIf { it.isNotBlank() },
                texturePrompt = obj.optString("texturePrompt", ""),
                textureScale = obj.optDouble("textureScale", 1.0).toFloat().coerceIn(0.5f, 2.5f)
            )
        }

        fun fromMap(map: Map<*, *>?): CustomCostumeConfig {
            if (map == null) return CustomCostumeConfig()
            return CustomCostumeConfig(
                pattern = CostumePattern.fromId(map["pattern"] as? String ?: "solid"),
                patternOpacity = (map["patternOpacity"] as? Number)?.toFloat()?.coerceIn(0f, 1f) ?: 0.55f,
                trimStyle = TrimStyle.fromId(map["trimStyle"] as? String ?: "none"),
                capeEnabled = map["capeEnabled"] as? Boolean ?: false,
                capeColorHex = (map["capeColorHex"] as? String)?.takeIf { it.isNotBlank() } ?: "#A855F7",
                beltEnabled = map["beltEnabled"] as? Boolean ?: false,
                emblemStyle = EmblemStyle.fromId(map["emblemStyle"] as? String ?: "none"),
                emblemColorHex = (map["emblemColorHex"] as? String)?.takeIf { it.isNotBlank() } ?: "#F59E0B",
                texturePath = null, // texture files are local per device
                texturePrompt = map["texturePrompt"] as? String ?: "",
                textureScale = (map["textureScale"] as? Number)?.toFloat()?.coerceIn(0.5f, 2.5f) ?: 1.0f
            )
        }
    }
}
