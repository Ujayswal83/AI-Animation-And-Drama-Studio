package com.example.data.local

import android.content.Context
import org.json.JSONObject

enum class BrandingTemplate(val id: String, val labelBn: String, val labelEn: String) {
    CLASSIC_CINEMA("classic_cinema", "ক্লাসিক সিনেমা", "Classic Cinema"),
    YOUTUBE_SUB("youtube_sub", "ইউটিউব সাবস্ক্রাইব", "YouTube Subscribe"),
    VILLAGE_STORY("village_story", "গ্রামবাংলা গল্প", "Village Story"),
    FESTIVE_GOLD("festive_gold", "উৎসব সোনালি", "Festive Gold");

    companion object {
        fun fromId(id: String?): BrandingTemplate =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLASSIC_CINEMA
    }
}

enum class WatermarkCorner(val id: String, val labelBn: String, val labelEn: String) {
    TOP_RIGHT("top_right", "উপরে-ডানে", "Top Right"),
    TOP_LEFT("top_left", "উপরে-বামে", "Top Left"),
    BOTTOM_RIGHT("bottom_right", "নিচে-ডানে", "Bottom Right"),
    BOTTOM_LEFT("bottom_left", "নিচে-বামে", "Bottom Left");

    companion object {
        fun fromId(id: String?): WatermarkCorner =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TOP_RIGHT
    }
}

enum class OutroCtaStyle(val id: String, val labelBn: String, val labelEn: String, val taglineBn: String) {
    ALL_SOCIAL("all_social", "লাইক•কমেন্ট•শেয়ার", "Like•Comment•Share", "লাইক, কমেন্ট ও শেয়ার করে পাশে থাকুন!"),
    YOUTUBE_SUB("youtube_sub", "সাবস্ক্রাইব ও বেল", "Subscribe & Bell", "সাবস্ক্রাইব করে বেল আইকন চাপুন!"),
    FACEBOOK_FOLLOW("facebook_follow", "ফলো ও শেয়ার", "Follow & Share", "পেজটি ফলো করে বন্ধুদের সাথে শেয়ার করুন!"),
    NEXT_EPISODE("next_episode", "পরের পর্ব দেখুন", "Watch Next Part", "ধন্যবাদ! পরের পর্ব দেখতে সাথেই থাকুন।");

    companion object {
        fun fromId(id: String?): OutroCtaStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ALL_SOCIAL
    }
}

data class ChannelBranding(
    val channelName: String = "",
    val channelTagline: String = "সাবস্ক্রাইব করে পাশে থাকুন!",
    val template: BrandingTemplate = BrandingTemplate.CLASSIC_CINEMA,
    val showSubscribeCta: Boolean = true,
    val logoPath: String? = null,
    val logoScale: Float = 1.0f,
    val logoOpacity: Float = 0.88f,
    val showEpisodeBadge: Boolean = true,
    val watermarkCorner: WatermarkCorner = WatermarkCorner.TOP_RIGHT,
    val showProgressBar: Boolean = false,
    val progressBarAtTop: Boolean = true,
    val dataSaverMode: Boolean = false,
    val outroCtaStyle: OutroCtaStyle = OutroCtaStyle.ALL_SOCIAL,
    val outroQuoteText: String = ""
)

/**
 * Stores default & per-project channel branding (name, template, custom logo PNG,
 * episode badge toggle) for Intro/Outro and corner watermarks across exported videos.
 */
object ChannelBrandingStore {
    private const val PREFS = "channel_branding_prefs"
    private const val KEY_DEFAULT = "default_branding_json"

    fun load(context: Context, projectId: String? = null): ChannelBranding {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = if (!projectId.isNullOrBlank()) {
            sp.getString("proj_$projectId", null) ?: sp.getString(KEY_DEFAULT, null)
        } else {
            sp.getString(KEY_DEFAULT, null)
        }
        if (raw.isNullOrBlank()) return ChannelBranding()
        return runCatching {
            val o = JSONObject(raw)
            ChannelBranding(
                channelName = o.optString("channelName", ""),
                channelTagline = o.optString("channelTagline", "সাবস্ক্রাইব করে পাশে থাকুন!"),
                template = BrandingTemplate.fromId(o.optString("template", "classic_cinema")),
                showSubscribeCta = o.optBoolean("showSubscribeCta", true),
                logoPath = o.optString("logoPath").takeIf { it.isNotBlank() && java.io.File(it).exists() },
                logoScale = o.optDouble("logoScale", 1.0).toFloat().coerceIn(0.6f, 1.8f),
                logoOpacity = o.optDouble("logoOpacity", 0.88).toFloat().coerceIn(0.25f, 1.0f),
                showEpisodeBadge = o.optBoolean("showEpisodeBadge", true),
                watermarkCorner = WatermarkCorner.fromId(o.optString("watermarkCorner", "top_right")),
                showProgressBar = o.optBoolean("showProgressBar", false),
                progressBarAtTop = o.optBoolean("progressBarAtTop", true),
                dataSaverMode = o.optBoolean("dataSaverMode", false),
                outroCtaStyle = OutroCtaStyle.fromId(o.optString("outroCtaStyle", "all_social")),
                outroQuoteText = o.optString("outroQuoteText", "").take(96)
            )
        }.getOrDefault(ChannelBranding())
    }

    fun save(context: Context, branding: ChannelBranding, projectId: String? = null) {
        val json = JSONObject().apply {
            put("channelName", branding.channelName.trim().take(48))
            put("channelTagline", branding.channelTagline.trim().take(64))
            put("template", branding.template.id)
            put("showSubscribeCta", branding.showSubscribeCta)
            if (!branding.logoPath.isNullOrBlank()) put("logoPath", branding.logoPath)
            put("logoScale", branding.logoScale.toDouble().coerceIn(0.6, 1.8))
            put("logoOpacity", branding.logoOpacity.toDouble().coerceIn(0.25, 1.0))
            put("showEpisodeBadge", branding.showEpisodeBadge)
            put("watermarkCorner", branding.watermarkCorner.id)
            put("showProgressBar", branding.showProgressBar)
            put("progressBarAtTop", branding.progressBarAtTop)
            put("dataSaverMode", branding.dataSaverMode)
            put("outroCtaStyle", branding.outroCtaStyle.id)
            put("outroQuoteText", branding.outroQuoteText.trim().take(96))
        }.toString()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            putString(KEY_DEFAULT, json)
            if (!projectId.isNullOrBlank()) {
                putString("proj_$projectId", json)
            }
        }.apply()
    }
}
