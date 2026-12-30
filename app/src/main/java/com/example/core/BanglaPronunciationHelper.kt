package com.example.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class VoiceAgeProfile(
    val id: String,
    val labelBn: String,
    val labelEn: String,
    val defaultPitch: Float,
    val defaultRate: Float,
    val clarityBoostMb: Int
) {
    CHILD("child", "শিশু", "Child", 1.28f, 1.03f, 220),
    YOUTH("youth", "তরুণ", "Youth", 1.08f, 1.0f, 140),
    ADULT("adult", "প্রাপ্তবয়স্ক", "Adult", 0.96f, 0.94f, 120),
    ELDER("elder", "বয়স্ক", "Elder", 0.80f, 0.84f, 260);

    companion object {
        fun fromId(id: String?): VoiceAgeProfile =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ADULT
    }
}

data class PronunciationRule(
    val source: String,
    val spoken: String,
    val isBuiltIn: Boolean = false
)

/**
 * Ready-made Bangla Pronunciation Pack & text normalizer for natural Android TTS output:
 * handles Bengali digits, Taka amounts, dates, abbreviations, tricky conjuncts,
 * and user-defined custom pronunciation replacements.
 */
object BanglaPronunciationHelper {

    private const val PREFS = "bangla_pronunciation_prefs"
    private const val KEY_ENABLED = "pack_enabled"
    private const val KEY_CUSTOM_RULES = "custom_rules_json"

    val builtInRules: List<PronunciationRule> = listOf(
        PronunciationRule("বিজ্ঞান", "বিগ্গান", true),
        PronunciationRule("জ্ঞান", "গ্যান", true),
        PronunciationRule("অজ্ঞান", "অগ্যান", true),
        PronunciationRule("বিশ্ববিদ্যালয়", "বিশ্শোবিদ্যালয়", true),
        PronunciationRule("বিশ্ব", "বিশ্শো", true),
        PronunciationRule("অবশ্যই", "অবোশ্শোই", true),
        PronunciationRule("ব্রাহ্মণ", "ব্রাম্মন", true),
        PronunciationRule("অপরাহ্ন", "অপোরাহ্‌নো", true),
        PronunciationRule("মধ্যাহ্ন", "মোদ্ধাহ্‌নো", true),
        PronunciationRule("চট্টগ্রাম", "চট্‌টোগ্রাম", true),
        PronunciationRule("স্বাস্থ্য", "শাশ্থ্যো", true),
        PronunciationRule("শৃঙ্খলা", "স্রিঙ্খলা", true),
        PronunciationRule("তত্ত্ব", "তত্তো", true),
        PronunciationRule("আশীর্বাদ", "আশিরবাদ", true),
        PronunciationRule("কুঁড়েঘর", "কুঁড়ে ঘর", true),
        PronunciationRule("ঝিঁঝিঁ", "ঝি ঝি", true),
        PronunciationRule("কি.মি.", "কিলোমিটার", true),
        PronunciationRule("তাং", "তারিখ", true),
        PronunciationRule("নং", "নম্বর", true),
        PronunciationRule("ড.", "ডক্টর ", true),
        PronunciationRule("মো.", "মোহাম্মদ ", true),
        PronunciationRule("ইং", "ইংরেজি", true)
    )

    private val bnDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    private val onesWords = arrayOf(
        "শূন্য", "এক", "দুই", "তিন", "চার", "পাঁচ", "ছয়", "সাত", "আট", "নয়",
        "দশ", "এগারো", "বারো", "তেরো", "চৌদ্দ", "পনেরো", "ষোলো", "সতেরো", "আঠারো", "উনিশ",
        "বিশ", "একুশ", "বাইশ", "তেইশ", "চব্বিশ", "পঁচিশ", "ছাব্বিশ", "সাতাশ", "আটাশ", "ঊনত্রিশ",
        "ত্রিশ", "একত্রিশ", "বত্রিশ", "তেত্রিশ", "চৌত্রিশ", "পঁয়ত্রিশ", "ছত্রিশ", "সাঁইত্রিশ", "আটত্রিশ", "ঊনচল্লিশ",
        "চল্লিশ", "একচল্লিশ", "বিয়াল্লিশ", "তেতাল্লিশ", "চুয়াল্লিশ", "পঁয়তাল্লিশ", "ছেচল্লিশ", "সাতচল্লিশ", "আটচল্লিশ", "ঊনপঞ্চাশ",
        "পঞ্চাশ", "একান্ন", "বায়ান্ন", "তিপ্পান্ন", "চুয়ান্ন", "পঞ্চান্ন", "ছাপ্পান্ন", "সাতান্ন", "আটান্ন", "ঊনষাট",
        "ষাট", "একষট্টি", "বাষট্টি", "তেষট্টি", "চৌষট্টি", "পঁয়ষট্টি", "ছেষট্টি", "সাতষট্টি", "আটষট্টি", "ঊনসত্তর",
        "সত্তর", "একাত্তর", "বাহাত্তর", "তিয়াত্তর", "চুয়াত্তর", "পঁচাত্তর", "ছিয়াত্তর", "সাতাত্তর", "আটাত্তর", "ঊনআশি",
        "আশি", "একাশি", "বিরাশি", "তিরাশি", "চুরাশি", "পঁচাশি", "ছিয়াশি", "সাতাশি", "আটাশি", "ঊননব্বই",
        "নব্বই", "একানব্বই", "বিরানব্বই", "তিরানব্বই", "চুরানব্বই", "পঁচানব্বই", "ছিয়ানব্বই", "সাতানব্বই", "আটানব্বই", "নিরানব্বই"
    )

    fun isPackEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)

    fun setPackEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getCustomRules(context: Context): List<PronunciationRule> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM_RULES, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val s = o.optString("source").trim()
                    val p = o.optString("spoken").trim()
                    if (s.isNotEmpty() && p.isNotEmpty()) {
                        add(PronunciationRule(s, p, isBuiltIn = false))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomRules(context: Context, rules: List<PronunciationRule>) {
        val arr = JSONArray()
        rules.filter { !it.isBuiltIn && it.source.isNotBlank() && it.spoken.isNotBlank() }.forEach { r ->
            arr.put(JSONObject().apply {
                put("source", r.source.trim())
                put("spoken", r.spoken.trim())
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CUSTOM_RULES, arr.toString()).apply()
    }

    fun normalizeForTts(text: String, context: Context? = null): String {
        if (text.isBlank()) return text
        if (context != null && !isPackEnabled(context)) return text
        var out = text

        // 1. Taka amounts: ৳৫০০ / ৳500 / 500 টাকা
        val takaRegex = Regex("""৳\s*([০-৯0-9]+)""")
        out = takaRegex.replace(out) { m ->
            val num = parseDigits(m.groupValues[1])
            if (num != null) "${numberToBanglaWords(num)} টাকা" else m.value
        }

        // 2. Date format: ২৫/১২/২০২৬
        val dateRegex = Regex("""([০-৯0-9]{1,2})/([০-৯0-9]{1,2})/([০-৯0-9]{2,4})""")
        out = dateRegex.replace(out) { m ->
            val d = parseDigits(m.groupValues[1]) ?: return@replace m.value
            val mo = parseDigits(m.groupValues[2]) ?: return@replace m.value
            val y = parseDigits(m.groupValues[3]) ?: return@replace m.value
            val monthName = banglaMonthName(mo)
            "${numberToBanglaWords(d)} $monthName ${numberToBanglaWords(y)}"
        }

        // 3. Standalone numbers (up to 7 digits)
        val numRegex = Regex("""(?<![\w০-৯])([০-৯0-9]{1,7})(?![\w০-৯])""")
        out = numRegex.replace(out) { m ->
            val num = parseDigits(m.groupValues[1])
            if (num != null) numberToBanglaWords(num) else m.value
        }

        // 4. Custom user rules first, then built-in pack rules
        val allRules = (if (context != null) getCustomRules(context) else emptyList()) + builtInRules
        allRules.forEach { rule ->
            out = out.replace(rule.source, rule.spoken)
        }

        return out.replace(Regex("""\s{2,}"""), " ").trim()
    }

    private fun parseDigits(raw: String): Long? {
        val ascii = raw.map { bnDigits[it] ?: it }.joinToString("")
        return ascii.toLongOrNull()
    }

    private fun banglaMonthName(m: Int): String = when (m) {
        1 -> "জানুয়ারি"
        2 -> "ফেব্রুয়ারি"
        3 -> "মার্চ"
        4 -> "এপ্রিল"
        5 -> "মে"
        6 -> "জুন"
        7 -> "জুলাই"
        8 -> "আগস্ট"
        9 -> "সেপ্টেম্বর"
        10 -> "অক্টোবর"
        11 -> "নভেম্বর"
        12 -> "ডিসেম্বর"
        else -> numberToBanglaWords(m.toLong())
    }

    private fun banglaMonthName(m: Long): String = banglaMonthName(m.toInt())

    fun numberToBanglaWords(num: Long): String {
        if (num < 0) return "মাইনাস ${numberToBanglaWords(-num)}"
        if (num < 100) return onesWords[num.toInt()]
        val parts = mutableListOf<String>()
        var rem = num
        val crore = rem / 10_000_000L
        if (crore > 0) {
            parts.add("${numberToBanglaWords(crore)} কোটি")
            rem %= 10_000_000L
        }
        val lakh = rem / 100_000L
        if (lakh > 0) {
            parts.add("${numberToBanglaWords(lakh)} লক্ষ")
            rem %= 100_000L
        }
        val thousand = rem / 1_000L
        if (thousand > 0) {
            parts.add("${numberToBanglaWords(thousand)} হাজার")
            rem %= 1_000L
        }
        val hundred = rem / 100L
        if (hundred > 0) {
            parts.add("${onesWords[hundred.toInt()]} শত")
            rem %= 100L
        }
        if (rem > 0) {
            parts.add(onesWords[rem.toInt()])
        }
        return parts.joinToString(" ")
    }
}
