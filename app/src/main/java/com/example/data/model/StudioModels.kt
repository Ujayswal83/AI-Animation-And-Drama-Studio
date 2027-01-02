package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EmotionAngry
import com.example.ui.theme.EmotionCalm
import com.example.ui.theme.EmotionExcited
import com.example.ui.theme.EmotionJoy
import com.example.ui.theme.EmotionMystery
import com.example.ui.theme.EmotionSad
import com.example.ui.theme.EmotionTense
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class CreationMode(val labelBn: String) {
    PROMPT("প্রম্পট"),
    AUDIO("অডিও"),
    SERIES("সিরিজ")
}

enum class VisualMode(val labelBn: String) {
    MODE_2D("2D"),
    MODE_3D("3D")
}

enum class AspectRatioOption(val id: String, val labelBn: String, val ratio: Float) {
    PORTRAIT("9:16", "৯:১৬", 9f / 16f),
    LANDSCAPE("16:9", "১৬:৯", 16f / 9f),
    SQUARE("1:1", "১:১", 1f);

    companion object {
        fun fromId(id: String): AspectRatioOption =
            entries.firstOrNull { it.id == id } ?: PORTRAIT
    }
}

enum class EmotionType(val id: String, val labelBn: String, val color: Color) {
    JOY("joy", "আনন্দ", EmotionJoy),
    CALM("calm", "শান্ত", EmotionCalm),
    EXCITED("excited", "উত্তেজনা", EmotionExcited),
    TENSE("tense", "উদ্বেগ", EmotionTense),
    SAD("sad", "দুঃখ", EmotionSad),
    ANGRY("angry", "রাগ", EmotionAngry),
    MYSTERY("mystery", "রহস্য", EmotionMystery);

    companion object {
        fun fromId(id: String): EmotionType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CALM
    }
}

enum class BackgroundCategory(val id: String, val labelBn: String, val labelEn: String) {
    ALL("all", "সব", "All"),
    NATURE_VILLAGE("nature_village", "প্রকৃতি ও গ্রাম", "Nature & Village"),
    HOMES_LIVING("homes_living", "বাড়িঘর", "Homes"),
    ROADS_CITY("roads_city", "রাস্তা ও শহর", "Roads & City"),
    EDUCATION("education", "স্কুল-কলেজ", "School & College"),
    FESTIVAL_SEASON("festival_season", "উৎসব ও ঋতু", "Festivals & Seasons"),
    STUDIO_FANTASY("studio_fantasy", "অন্যান্য", "Other")
}

enum class BackgroundTheme(
    val id: String,
    val labelBn: String,
    val skyTop: Long,
    val skyBottom: Long,
    val ground: Long,
    val category: BackgroundCategory = BackgroundCategory.STUDIO_FANTASY
) {
    KUREGHOR("kureghor", "কুঁড়েঘর", 0xFF2B6CB0, 0xFFFBD38D, 0xFF3F6212, BackgroundCategory.HOMES_LIVING),
    GREEN_FIELD("green_field", "সবুজ মাঠ", 0xFF0EA5E9, 0xFFBAE6FD, 0xFF2E7D32, BackgroundCategory.NATURE_VILLAGE),
    POHELA_BOISHAKH("pohela_boishakh", "পহেলা বৈশাখ", 0xFFB91C1C, 0xFFFDE047, 0xFF4A2511, BackgroundCategory.FESTIVAL_SEASON),
    EID_FESTIVAL("eid_festival", "ঈদ উৎসব", 0xFF062C43, 0xFF0D6E6E, 0xFF132A13, BackgroundCategory.FESTIVAL_SEASON),
    MONSOON_RAIN("monsoon_rain", "বর্ষাকাল", 0xFF1E293B, 0xFF475569, 0xFF1E3A2F, BackgroundCategory.FESTIVAL_SEASON),
    WINTER_MORNING("winter_morning", "শীতের সকাল", 0xFF94A3B8, 0xFFFEF3C7, 0xFF4D6B3C, BackgroundCategory.FESTIVAL_SEASON),
    VILLAGE_HOMESTEAD("village_homestead", "গ্রামবাংলার বাড়ি", 0xFF3A7CA5, 0xFFF4D58D, 0xFF2D5A27, BackgroundCategory.HOMES_LIVING),
    PADDY_FIELD("paddy_field", "সবুজ ধানের ক্ষেত", 0xFF1D74A8, 0xFF9DE0AD, 0xFF2D6A2E, BackgroundCategory.NATURE_VILLAGE),
    VILLAGE_ROAD("village_road", "মেঠোপথ ও প্রকৃতি", 0xFF2E86AB, 0xFFF6C28B, 0xFF4A6B3B, BackgroundCategory.NATURE_VILLAGE),
    RIVER_GHAT("river_ghat", "নদীর ঘাট ও নৌকা", 0xFF1E5799, 0xFFF5A962, 0xFF134E5E, BackgroundCategory.NATURE_VILLAGE),
    BANGLADESH_SCHOOL("bangladesh_school", "স্কুল প্রাঙ্গণ", 0xFF3891C8, 0xFFB8E1F5, 0xFF3B6E38, BackgroundCategory.EDUCATION),
    COLLEGE_CAMPUS("college_campus", "কলেজ ক্যাম্পাস", 0xFF2C6E91, 0xFFD6EADF, 0xFF2F5233, BackgroundCategory.EDUCATION),
    DHAKA_STREET("dhaka_street", "শহরের রাস্তাঘাট", 0xFF2B5876, 0xFFD9A77F, 0xFF2C303A, BackgroundCategory.ROADS_CITY),
    URBAN_APARTMENT("urban_apartment", "শহরের বাসাবাড়ি", 0xFF23395B, 0xFF4E6E8E, 0xFF3B2F2F, BackgroundCategory.HOMES_LIVING),
    TEA_STALL("tea_stall", "চায়ের দোকান", 0xFF1B3A4B, 0xFF6B4E3D, 0xFF2B2D2F, BackgroundCategory.ROADS_CITY),
    BAZAR_LANE("bazar_lane", "বাজার ও গলি", 0xFF273452, 0xFFC97B4B, 0xFF302B27, BackgroundCategory.ROADS_CITY),
    NIGHT_CITY("night_city", "রাতের শহর", 0xFF0A0F24, 0xFF1D274E, 0xFF0D111C, BackgroundCategory.ROADS_CITY),
    SUNRISE_VILLAGE("sunrise_village", "ভোরের গ্রাম", 0xFF2B1C3D, 0xFFCC6B49, 0xFF1F3B2E, BackgroundCategory.NATURE_VILLAGE),
    FOREST_MIST("forest_mist", "সবুজ বন", 0xFF0E2926, 0xFF1E564F, 0xFF10241B, BackgroundCategory.NATURE_VILLAGE),
    CLASSROOM("classroom", "শ্রেণিকক্ষ", 0xFF1D2B44, 0xFF334A6E, 0xFF2A2421, BackgroundCategory.EDUCATION),
    COZY_ROOM("cozy_room", "ঘরের পরিবেশ", 0xFF23192D, 0xFF473347, 0xFF2B1E1A, BackgroundCategory.HOMES_LIVING),
    NEON_STUDIO("neon_studio", "নিয়ন স্টুডিও", 0xFF120C28, 0xFF2B174D, 0xFF141928, BackgroundCategory.STUDIO_FANTASY),
    DESERT_DUSK("desert_dusk", "গোধূলি মরু", 0xFF2D142C, 0xFFC75B39, 0xFF5A2E1A, BackgroundCategory.STUDIO_FANTASY),
    OCEAN_CALM("ocean_calm", "শান্ত সমুদ্র", 0xFF0A2444, 0xFF1A5E82, 0xFF0A3D5C, BackgroundCategory.NATURE_VILLAGE);

    companion object {
        fun fromId(id: String): BackgroundTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NIGHT_CITY
    }
}

enum class CameraMove(val id: String, val labelBn: String) {
    STATIC("static", "স্থির"),
    ZOOM_IN("zoom_in", "জুম ইন"),
    ZOOM_OUT("zoom_out", "জুম আউট"),
    PAN_LEFT("pan_left", "বামে প্যান"),
    PAN_RIGHT("pan_right", "ডানে প্যান"),
    TILT_UP("tilt_up", "উপরে টিল্ট");

    companion object {
        fun fromId(id: String): CameraMove =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ZOOM_IN
    }
}

enum class CameraAngle(
    val id: String,
    val labelBn: String,
    val shortCode: String,
    val lensLabelBn: String,
    val baseScale: Float,
    val offsetXFraction: Float,
    val offsetYFraction: Float,
    val tiltDeg: Float
) {
    WIDE_ESTABLISHING("wide_establishing", "ওয়াইড শট", "WS", "২৪মিমি • পুরো দৃশ্য", 0.90f, 0f, -0.02f, 0f),
    MEDIUM_SHOT("medium_shot", "মিডিয়াম শট", "MS", "৫০মিমি • কোমর পর্যন্ত", 1.04f, 0f, 0f, 0f),
    CLOSE_UP("close_up", "ক্লোজ-আপ", "CU", "৮৫মিমি • মুখের অভিব্যক্তি", 1.46f, 0f, 0.14f, 0f),
    OVER_SHOULDER("over_shoulder", "ওভার-শোল্ডার", "OTS", "৫০মিমি • সংলাপ ফ্রেম", 1.24f, -0.06f, 0.08f, 0f),
    TWO_SHOT("two_shot", "টু-শট", "2S", "৩৫মিমি • দুজন একসাথে", 1.00f, 0f, 0.03f, 0f),
    LOW_ANGLE("low_angle", "লো অ্যাঙ্গেল", "LA", "২৮মিমি • বীরত্বপূর্ণ", 1.18f, 0f, 0.11f, 0f),
    HIGH_ANGLE("high_angle", "হাই অ্যাঙ্গেল", "HA", "২৮মিমি • উপর থেকে", 0.98f, 0f, -0.09f, 0f),
    DUTCH_ANGLE("dutch_angle", "ডাচ অ্যাঙ্গেল", "DA", "৩৫মিমি • টানটান রহস্য", 1.12f, 0f, 0.04f, -6.5f);

    companion object {
        fun fromId(id: String): CameraAngle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MEDIUM_SHOT
    }
}

enum class StoryboardPacing(val id: String, val labelBn: String, val descBn: String) {
    BALANCED("balanced", "স্বাভাবিক", "সংলাপ ও দৃশ্যের ভারসাম্য"),
    DRAMATIC_SLOW("dramatic_slow", "ধীর নাটকীয়", "দীর্ঘ আবেগঘন শট ও বিরতি"),
    FAST_CINEMATIC("fast_cinematic", "দ্রুত সিনেম্যাটিক", "দ্রুত কাট ও টানটান গতি")
}

enum class TransitionType(val id: String, val labelBn: String) {
    FADE("fade", "ফেড"),
    SLIDE_LEFT("slide_left", "স্লাইড"),
    SLIDE_UP("slide_up", "উপর স্লাইড"),
    ZOOM("zoom", "জুম"),
    ZOOM_FADE("zoom_fade", "জুম ফেড"),
    WIPE("wipe", "ওয়াইপ"),
    FADE_BLACK("fade_black", "ব্ল্যাক ফেড");

    companion object {
        fun fromId(id: String): TransitionType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FADE
    }
}

enum class TimeOfDay(val id: String, val labelBn: String, val labelEn: String) {
    AUTO("auto", "স্বাভাবিক", "Auto"),
    DAWN("dawn", "ভোর", "Dawn"),
    NOON("noon", "দুপুর", "Noon"),
    GOLDEN_HOUR("golden_hour", "গোধূলি", "Golden Hour"),
    EVENING("evening", "সন্ধ্যা", "Evening"),
    MIDNIGHT("midnight", "গভীর রাত", "Midnight");

    companion object {
        fun fromId(id: String?): TimeOfDay =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

enum class SubtitlePosition(val id: String, val labelBn: String, val labelEn: String) {
    BOTTOM("bottom", "নিচে", "Bottom"),
    MIDDLE("middle", "মাঝে", "Middle"),
    TOP("top", "উপরে", "Top");

    companion object {
        fun fromId(id: String?): SubtitlePosition =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BOTTOM
    }
}

enum class CharacterShape(val id: String, val labelBn: String) {
    HUMAN("human", "মানুষ"),
    ROBOT("robot", "রোবট"),
    BIRD("bird", "পাখি"),
    CAT("cat", "বিড়াল"),
    STAR("star", "তারা"),
    ORB("orb", "আলোকবল");

    companion object {
        fun fromId(id: String): CharacterShape =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: HUMAN
    }
}

enum class CharacterAction(val id: String, val labelBn: String) {
    IDLE("idle", "দাঁড়িয়ে"),
    WALK("walk", "হাঁটা"),
    RUN("run", "দৌড়ানো"),
    WAVE("wave", "হাত নাড়া"),
    TALK("talk", "কথা বলা"),
    SIT_TALK("sit_talk", "বসে কথা"),
    JUMP("jump", "লাফ"),
    CRY("cry", "কান্না"),
    ANGRY_GESTURE("angry_gesture", "রাগান্বিত"),
    SURPRISED("surprised", "চমকে যাওয়া"),
    HEAD_HOLD_STRESS("head_hold_stress", "মাথায় হাত হতাশা"),
    POINT_WARNING("point_warning", "আঙুল তুলে সতর্ক"),
    SALAM_SALUTE("salam_salute", "কপালে সালাম"),
    PLEAD_HANDS("plead_hands", "হাত জোড় অনুরোধ"),
    HANDS_ON_HIPS("hands_on_hips", "কোমরে হাত"),
    SCRATCH_HEAD("scratch_head", "মাথা চুলকানো"),
    PHONE_CALL("phone_call", "কানে ফোন"),
    WAVE_NO("wave_no", "হাত নেড়ে না"),
    BEATING_CHEST_CRY("beating_chest_cry", "বুক চাপড়ে কান্না"),
    CALL_RICKSHAW("call_rickshaw", "রিকশা ডাকা"),
    PRAY_DUA("pray_dua", "দোয়া / মোনাজাত"),
    SIP_TEA("sip_tea", "চায়ের কাপে চুমুক"),
    CLAP("clap", "তালি দেওয়া"),
    SHY_LAUGH("shy_laugh", "মুখ ঢেকে হাসা"),
    STRETCH_YAWN("stretch_yawn", "আড়মোড়া / হাই তোলা"),
    SHIVER("shiver", "ভয়ে বা শীতে কাঁপা"),
    PASS_ITEM("pass_item", "জিনিস দেওয়া-নেওয়া"),
    TOUCH_FEET_SALAM("touch_feet_salam", "পা ছুঁয়ে সালাম"),
    COOKING_STIR("cooking_stir", "রান্না / হাঁড়ি নাড়া"),
    READ_HOLD("read_hold", "বই / কাগজ পড়া"),
    CARRY_HIP_POT("carry_hip_pot", "কাঁখে কলসি"),
    WRAP_SHAWL_SIT("wrap_shawl_sit", "চাদর গায়ে বসা"),
    HOLD_BABY("hold_baby", "কোলে শিশু");

    companion object {
        fun fromId(id: String): CharacterAction =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: IDLE
    }
}

enum class ClothingStyle(val id: String, val labelBn: String) {
    CASUAL("casual", "সাধারণ"),
    PANJABI("panjabi", "পাঞ্জাবি"),
    SAREE("saree", "শাড়ি"),
    FORMAL("formal", "ফরমাল"),
    HOODIE("hoodie", "হুডি"),
    SCHOOL("school", "স্কুল ড্রেস"),
    ARMOR("armor", "অ্যাডভেঞ্চার"),
    LUNGI_FOTUA("lungi_fotua", "লুঙ্গি ও ফতুয়া"),
    SALWAR_KAMEEZ("salwar_kameez", "সালোয়ার-কামিজ"),
    POLICE_UNIFORM("police_uniform", "পুলিশ ইউনিফর্ম"),
    DOCTOR_APRON("doctor_apron", "ডাক্তার অ্যাপ্রন"),
    JUBBA_IMAM("jubba_imam", "হুজুরের জুব্বা"),
    FESTIVE_BOISHAKH("festive_boishakh", "বৈশাখী সাজ"),
    COLLEGE_STUDENT("college_student", "কলেজ ড্রেস"),
    LAWYER_COAT("lawyer_coat", "উকিলের কোট"),
    NURSE_UNIFORM("nurse_uniform", "নার্স ইউনিফর্ম"),
    FIRE_FIGHTER("fire_fighter", "ফায়ার সার্ভিস"),
    GARMENT_WORKER("garment_worker", "গার্মেন্টস কর্মী"),
    SPORTS_JERSEY("sports_jersey", "খেলার জার্সি"),
    WINTER_SHAWL("winter_shawl", "শীতের চাদর/শাল"),
    BRIDAL_LEHENGA("bridal_lehenga", "বর/কনের সাজ"),
    TRAFFIC_POLICE("traffic_police", "ট্রাফিক পুলিশ"),
    ANSAR_CHOWKIDAR("ansar_chowkidar", "আনসার / গ্রাম পুলিশ"),
    RICKSHAW_MAJHI("rickshaw_majhi", "রিকশাচালক / মাঝি"),
    FARMER_FOLDED_LUNGI("farmer_folded_lungi", "কৃষকের ভাঁজ লুঙ্গি"),
    CONSTRUCTION_WORKER("construction_worker", "নির্মাণ শ্রমিক"),
    JAMDANI_SAREE("jamdani_saree", "জামদানি / তাঁত শাড়ি"),
    BRIDAL_BENARASI("bridal_benarasi", "বেনারসি কনে সাজ");

    companion object {
        fun fromId(id: String): ClothingStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CASUAL
    }
}

enum class HairStyle(val id: String, val labelBn: String) {
    SHORT("short", "ছোট চুল"),
    CURLY("curly", "কোঁকড়া"),
    LONG("long", "লম্বা চুল"),
    SPIKY("spiky", "স্পাইকি"),
    BUN("bun", "খোঁপা"),
    CAP("cap", "টুপি"),
    BRAIDED("braided", "বেণি করা চুল"),
    HIJAB("hijab", "হিজাব"),
    BALD("bald", "টাক মাথা"),
    SIDE_PART("side_part", "সিঁথি করা"),
    LONG_CURLY("long_curly", "কুঁকড়া লম্বা");

    companion object {
        fun fromId(id: String): HairStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SHORT
    }
}

enum class AccessoryStyle(val id: String, val labelBn: String) {
    NONE("none", "নেই"),
    GLASSES("glasses", "চশমা"),
    SCARF("scarf", "ওড়না/মাফলার"),
    CROWN("crown", "মুকুট"),
    HEADPHONES("headphones", "হেডফোন"),
    BINDHI("bindhi", "টিপ");

    companion object {
        fun fromId(id: String): AccessoryStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class BgMusicPreset(val id: String, val labelBn: String) {
    NONE("none", "নেই"),
    FLUTE_BANSURI("flute_bansuri", "বাঁশি (দেশীয়)"),
    DOTARA("dotara", "দোতারা (লোকসুর)"),
    EKTARA("ektara", "একতারা (বাউল)"),
    TABLA_FOLK("tabla_folk", "তবলা ও লোকসুর"),
    CALM("calm", "শান্ত সুর"),
    UPBEAT("upbeat", "উৎফুল্ল সুর"),
    DRAMATIC("dramatic", "নাটকীয় সুর"),
    MYSTERY("mystery", "রহস্যময় সুর"),
    CUSTOM("custom", "নিজস্ব অডিও");

    companion object {
        fun fromId(id: String): BgMusicPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CALM
    }
}

enum class VoiceEffect(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "স্বাভাবিক", "Natural"),
    CHILD("child", "শিশু কণ্ঠ", "Child"),
    ELDER_GRANDPARENT("elder_grandparent", "দাদা/দাদি", "Elder"),
    ROBOT("robot", "রোবট", "Robot"),
    GHOST_HORROR("ghost_horror", "ভৌতিক / ভূত", "Ghost"),
    RADIO_HOST("radio_host", "রেডিও ঘোষক", "Radio Host"),
    ROOM_ECHO("room_echo", "রুম ইকো", "Room Echo"),
    OPEN_FIELD("open_field", "খোলা মাঠ", "Open Field"),
    PHONE_CALL("phone_call", "টেলিফোন", "Phone"),
    STAGE_MIC("stage_mic", "মাইক্রোফোন", "Stage Mic"),
    WARM_ELDER("warm_elder", "উষ্ণ প্রবীণ", "Warm Elder");

    companion object {
        fun fromId(id: String?): VoiceEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class ReactionSticker(val id: String, val labelBn: String, val labelEn: String, val emoji: String) {
    NONE("none", "নেই", "None", ""),
    LAUGH("laugh", "হাসি", "Laugh", "😂"),
    HEART("heart", "ভালোবাসা", "Love", "❤️"),
    ANGRY("angry", "রাগ", "Angry", "💢"),
    SAD_TEAR("sad_tear", "কান্না", "Sad", "💧"),
    QUESTION("question", "প্রশ্ন (?)", "Question", "❓"),
    EXCLAMATION("exclamation", "চমক (!)", "Shock", "❗"),
    SPARKLE_IDEA("sparkle_idea", "আইডিয়া", "Idea", "💡");

    companion object {
        fun fromId(id: String?): ReactionSticker =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class FrameOverlay(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "স্বাভাবিক", "None"),
    VIGNETTE("vignette", "ভিনিয়েট", "Vignette"),
    VINTAGE_FLASHBACK("vintage_flashback", "ভিনটেজ ফ্ল্যাশব্যাক", "Flashback"),
    FILM_GRAIN("film_grain", "ফিল্ম গ্রেইন", "Film Grain"),
    SOFT_BORDER("soft_border", "সিনেমা বর্ডার", "Gold Border");

    companion object {
        fun fromId(id: String?): FrameOverlay =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class MoodPreset(val id: String, val labelBn: String, val labelEn: String) {
    COMEDY("comedy", "হাসির কমেডি", "Comedy"),
    SAD_DRAMA("sad_drama", "দুঃখের নাটক", "Sad Drama"),
    HORROR_NIGHT("horror_night", "ভৌতিক রাত", "Horror Night"),
    THRILLER("thriller", "থ্রিলার সাসপেন্স", "Thriller");

    companion object {
        fun fromId(id: String?): MoodPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: COMEDY
    }
}

enum class FacialHairStyle(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "নেই", "None"),
    MUSTACHE("mustache", "কালো গোঁফ", "Mustache"),
    FULL_BEARD("full_beard", "কালো দাড়ি", "Full Beard"),
    WHITE_MUSTACHE("white_mustache", "পাকা গোঁফ", "Gray Mustache"),
    WHITE_BEARD("white_beard", "পাকা দাড়ি", "Gray Beard");

    companion object {
        fun fromId(id: String?): FacialHairStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class HeldProp(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "নেই", "None"),
    TEA_CUP("tea_cup", "চায়ের কাপ", "Tea Cup"),
    MOBILE_PHONE("mobile_phone", "মোবাইল ফোন", "Phone"),
    BOOK("book", "বই", "Book"),
    UMBRELLA("umbrella", "ছাতা", "Umbrella"),
    WALKING_STICK("walking_stick", "লাঠি", "Walking Stick"),
    BAZAR_BAG("bazar_bag", "বাজারের ব্যাগ", "Bazar Bag"),
    SCHOOL_BAG("school_bag", "স্কুল ব্যাগ", "School Bag"),
    TORCHLIGHT("torchlight", "টর্চলাইট", "Torchlight"),
    FLUTE("flute", "বাঁশি", "Flute"),
    KETTLE("kettle", "চায়ের কেতলি", "Tea Kettle"),
    SICKLE("sickle", "কাস্তে", "Sickle"),
    HAND_FAN("hand_fan", "তালপাতার পাখা", "Hand Fan"),
    BROOM("broom", "ঝাড়ু", "Broom"),
    NEWSPAPER("newspaper", "খবরের কাগজ", "Newspaper"),
    CRICKET_BAT("cricket_bat", "ক্রিকেট ব্যাট", "Cricket Bat"),
    CLAY_POT("clay_pot", "মাটির কলসি", "Clay Pot"),
    TIFFIN_BOX("tiffin_box", "টিফিন বক্স", "Tiffin Box"),
    MURI_CONE("muri_cone", "মুড়ির ঠোঙ্গা", "Muri Cone"),
    TEA_TRAY("tea_tray", "চায়ের ট্রে", "Tea Tray"),
    SUITCASE("suitcase", "স্যুটকেস", "Suitcase"),
    MICROPHONE("microphone", "মাইক্রোফোন", "Microphone"),
    OAR("oar", "বৈঠা", "Oar"),
    LETTER("letter", "চিঠি / খাম", "Letter"),
    WATER_BOTTLE("water_bottle", "পানির বোতল", "Water Bottle"),
    CRUTCH("crutch", "ক্র্যাচ", "Crutch"),
    HEAD_BASKET("head_basket", "মাথায় ঝুড়ি", "Head Basket"),
    HURRICANE_LAMP("hurricane_lamp", "হারিকেন / কুপি বাতি", "Hurricane Lamp"),
    EKTARA("ektara", "একতারা / দোতারা", "Ektara"),
    FISH_VEGGIES("fish_veggies", "মাছ ও সবজি", "Fish & Veggies"),
    FOOD_PLATE("food_plate", "খাবারের থালা", "Food Plate"),
    CLAY_TEA_CUP("clay_tea_cup", "মাটির ভাঁড়ের চা", "Clay Tea Cup"),
    BUCKET_MUG("bucket_mug", "বালতি ও মগ", "Bucket & Mug"),
    TEA_FLASK("tea_flask", "চায়ের ফ্লাস্ক", "Tea Flask"),
    NOTEBOOK_PEN("notebook_pen", "নোটবুক ও কলম", "Notebook & Pen"),
    OFFICE_FILE("office_file", "অফিসের ফাইল", "Office File");

    companion object {
        fun fromId(id: String?): HeldProp =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class CharacterEntryStyle(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "স্থির", "None"),
    SLIDE_LEFT("slide_left", "বাম থেকে প্রবেশ", "Enter Left"),
    SLIDE_RIGHT("slide_right", "ডান থেকে প্রবেশ", "Enter Right"),
    ZOOM_POP("zoom_pop", "জুম পপ-ইন", "Zoom Pop"),
    WALK_OUT_RIGHT("walk_out_right", "ডানে প্রস্থান", "Exit Right");

    companion object {
        fun fromId(id: String?): CharacterEntryStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class AgeLookPreset(val id: String, val labelBn: String, val labelEn: String) {
    CHILD("child", "শিশু", "Child"),
    YOUNG("young", "তরুণ", "Young"),
    MIDDLE_AGED("middle_aged", "মধ্যবয়সী", "Middle-Aged"),
    ELDER("elder", "প্রবীণ", "Elder");

    companion object {
        fun fromId(id: String?): AgeLookPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: YOUNG
    }
}

enum class TraditionalDetail(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "নেই", "None"),
    GHOMTA_DUPATTA("ghomta_dupatta", "ওড়না / ঘোমটা", "Dupatta / Ghomta"),
    TOPI_CAP("topi_cap", "টুপি", "Topi Cap"),
    GAMCHA_SCARF("gamcha_scarf", "গামছা / মাফলার", "Gamcha / Scarf"),
    PANJABI_COLLAR("panjabi_collar", "পাঞ্জাবি কলার", "Panjabi Collar"),
    SAREE_BORDER("saree_border", "শাড়ির পাড়", "Saree Border"),
    MATHAL_HAT("mathal_hat", "বাঁশের মাথাল", "Mathal Hat"),
    GROOM_PAGRI("groom_pagri", "বরের পাগড়ি", "Groom Pagri");

    companion object {
        fun fromId(id: String?): TraditionalDetail =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class BackgroundLifeEffect(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "স্থির", "Static"),
    FLYING_BIRDS("flying_birds", "উড়ন্ত পাখি", "Flying Birds"),
    MOVING_RICKSHAW("moving_rickshaw", "চলমান রিকশা", "Moving Rickshaw"),
    SAILING_BOAT("sailing_boat", "নদীতে নৌকা", "Sailing Boat"),
    SWAYING_TREES("swaying_trees", "দোলানো গাছপালা", "Swaying Trees");

    companion object {
        fun fromId(id: String?): BackgroundLifeEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class ActionOverlayEffect(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "নেই", "None"),
    SPEED_LINES("speed_lines", "স্পিড লাইন", "Speed Lines"),
    SCREEN_FLASH("screen_flash", "স্ক্রিন ফ্ল্যাশ", "Screen Flash"),
    SHOCK_BURST("shock_burst", "চমক বিস্ফোরণ", "Shock Burst");

    companion object {
        fun fromId(id: String?): ActionOverlayEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class VoiceSpacePreset(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "স্বাভাবিক", "Normal"),
    ROOM("room", "ঘরের ভেতর", "Room"),
    HALL_ECHO("hall_echo", "হল / ইকো", "Hall Echo"),
    OLD_RADIO("old_radio", "পুরোনো রেডিও", "Old Radio"),
    PHONE_CALL("phone_call", "ফোনের ওপার", "Phone Call");

    companion object {
        fun fromId(id: String?): VoiceSpacePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class FestiveDecorEffect(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "নেই", "None"),
    EID_MOON_STARS("eid_moon_stars", "ঈদের চাঁদ-তারা", "Eid Moon & Stars"),
    WEDDING_LIGHTS("wedding_lights", "বিয়ের মরিচবাতি", "Wedding Lights"),
    BOISHAKH_LANTERNS("boishakh_lanterns", "বৈশাখী ফানুস", "Boishakh Lanterns"),
    ALPANA_GLOW("alpana_glow", "আল্পনা গ্লো", "Alpana Glow");

    companion object {
        fun fromId(id: String?): FestiveDecorEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class LightRayEffect(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "নেই", "None"),
    MORNING_RAYS("morning_rays", "সকালের রোদ", "Morning Rays"),
    GOLDEN_FLARE("golden_flare", "গোধূলি ফ্লেয়ার", "Golden Flare"),
    STREET_LAMP_BEAM("street_lamp_beam", "ল্যাম্প রশ্মি", "Lamp Beam");

    companion object {
        fun fromId(id: String?): LightRayEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class EmojiRainEffect(val id: String, val labelBn: String, val labelEn: String, val symbol: String) {
    NONE("none", "নেই", "None", ""),
    HEARTS("hearts", "ভালোবাসা", "Hearts", "❤️"),
    LAUGHING("laughing", "হাসি", "Laughing", "😂"),
    TEARS("tears", "চোখের জল", "Tears", "💧"),
    STARS("stars", "তারা", "Stars", "✨"),
    ROSE_PETALS("rose_petals", "গোলাপের পাপড়ি", "Rose Petals", "🌸");

    companion object {
        fun fromId(id: String?): EmojiRainEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class CharacterAuraEffect(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "নেই", "None"),
    FIRE_ANGER("fire_anger", "আগুনের রাগ", "Fire Anger"),
    GOLDEN_HERO("golden_hero", "সোনালি বীরত্ব", "Golden Hero"),
    ELECTRIC_SHOCK("electric_shock", "বিদ্যুৎ চমক", "Electric Shock"),
    SAD_BLUE_RAIN("sad_blue_rain", "মনখারাপ মেঘ", "Sad Blue Cloud");

    companion object {
        fun fromId(id: String?): CharacterAuraEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class SpeechBubbleStyle(val id: String, val labelBn: String, val labelEn: String) {
    CLASSIC("classic", "সাধারণ", "Classic"),
    SHOUT_SPIKY("shout_spiky", "চিৎকার", "Shout"),
    WHISPER_DASHED("whisper_dashed", "ফিসফিস", "Whisper"),
    NEON_TECH("neon_tech", "নিয়ন টেক", "Neon Tech");

    companion object {
        fun fromId(id: String?): SpeechBubbleStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLASSIC
    }
}

enum class BodyBuild(val id: String, val labelBn: String, val labelEn: String, val widthScale: Float) {
    SLIM("slim", "চিকন", "Slim", 0.86f),
    NORMAL("normal", "স্বাভাবিক", "Normal", 1.0f),
    CHUBBY("chubby", "স্বাস্থ্যবান", "Chubby", 1.24f);

    companion object {
        fun fromId(id: String?): BodyBuild =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL
    }
}

enum class FootwearStyle(val id: String, val labelBn: String, val labelEn: String) {
    SANDALS("sandals", "চটি/স্যান্ডেল", "Sandals"),
    BAREFOOT("barefoot", "খালি পা", "Barefoot"),
    SCHOOL_SHOES("school_shoes", "স্কুল জুতা", "School Shoes"),
    NAGRA("nagra", "নাগরা", "Nagra"),
    SNEAKERS("sneakers", "কেডস", "Sneakers");

    companion object {
        fun fromId(id: String?): FootwearStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SANDALS
    }
}

enum class EyeGazeDirection(val id: String, val labelBn: String, val labelEn: String, val offsetX: Float) {
    CENTER("center", "সামনে", "Center", 0f),
    LEFT("left", "বামে", "Left", -1f),
    RIGHT("right", "ডানে", "Right", 1f);

    companion object {
        fun fromId(id: String?): EyeGazeDirection =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CENTER
    }
}

enum class FaceShape(val id: String, val labelBn: String, val labelEn: String, val widthScale: Float, val heightScale: Float) {
    ROUND("round", "গোল মুখ", "Round", 1.08f, 0.96f),
    OVAL("oval", "লম্বাটে মুখ", "Oval", 0.92f, 1.08f),
    SQUARE("square", "চৌকো মুখ", "Square", 1.02f, 1.00f);

    companion object {
        fun fromId(id: String?): FaceShape =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ROUND
    }
}

enum class WeatherEffect(val id: String, val labelBn: String) {
    NONE("none", "পরিষ্কার"),
    RAIN("rain", "বৃষ্টি"),
    FIREFLIES("fireflies", "জোনাকি"),
    FLYING_LEAVES("flying_leaves", "উড়ন্ত পাতা"),
    BUTTERFLIES("butterflies", "প্রজাপতি"),
    SNOW("snow", "তুষার"),
    MIST("mist", "কুয়াশা"),
    CONFETTI("confetti", "উৎসব");

    companion object {
        fun fromId(id: String): WeatherEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class SubtitleStyle(val id: String, val labelBn: String) {
    CLASSIC_PILL("classic", "ক্লাসিক"),
    CINEMA_GLOW("cinema_glow", "সিনেমা গ্লো"),
    KARAOKE_POP("karaoke_pop", "কারাওকে পপ"),
    DRAMA_CARD("drama_card", "ড্রামা কার্ড"),
    TYPEWRITER("typewriter", "টাইপরাইটার"),
    BOUNCE_POP("bounce_pop", "বাউন্স পপ"),
    BREAKING_NEWS("breaking_news", "ব্রেকিং নিউজ");

    companion object {
        fun fromId(id: String): SubtitleStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLASSIC_PILL
    }
}

enum class ImpactEffect(val id: String, val labelBn: String, val labelEn: String) {
    NONE("none", "নেই", "None"),
    CAMERA_SHAKE("camera_shake", "ক্যামেরা শেক", "Camera Shake"),
    LIGHTNING_FLASH("lightning_flash", "বজ্রপাত ফ্ল্যাশ", "Lightning"),
    SPEED_LINES("speed_lines", "স্পিড লাইন", "Speed Lines"),
    DRAMATIC_ZOOM("dramatic_zoom", "ড্রামাটিক জুম", "Impact Zoom");

    companion object {
        fun fromId(id: String?): ImpactEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

data class TimedSfxCue(
    val id: String = UUID.randomUUID().toString(),
    val atSec: Float = 1.5f,
    val sfxPreset: SfxPreset = SfxPreset.DOOR_KNOCK,
    val volume: Float = 0.75f
)

enum class SfxCategory(val id: String, val labelBn: String, val labelEn: String) {
    ALL("all", "সব", "All"),
    NATURE("nature", "প্রাকৃতিক দৃশ্য", "Nature"),
    HOME("home", "বাড়িঘর", "Homes"),
    ROAD("road", "রাস্তাঘাট", "Roads & City"),
    SCHOOL("school", "স্কুল-কলেজ", "School & College"),
    CLASSIC("classic", "ক্লাসিক SFX", "Classic")
}

enum class SfxPreset(
    val id: String,
    val labelBn: String,
    val category: SfxCategory = SfxCategory.CLASSIC,
    val isLoopingAmbience: Boolean = false
) {
    NONE("none", "নেই", SfxCategory.CLASSIC, false),

    // প্রাকৃতিক দৃশ্য (Nature)
    VILLAGE_MORNING_BIRDS("village_morning_birds", "গ্রাম্য সকাল ও পাখি", SfxCategory.NATURE, true),
    CRICKETS("crickets", "ঝিঁঝিঁ পোকা", SfxCategory.NATURE, true),
    RIVER_WAVES("river_waves", "নদী ও ঢেউ", SfxCategory.NATURE, true),
    TIN_ROOF_RAIN("tin_roof_rain", "টিনের চালে বৃষ্টি", SfxCategory.NATURE, true),

    // বাড়িঘর (Homes)
    FAN_CLOCK("fan_clock", "ফ্যান ও ঘড়ি", SfxCategory.HOME, true),
    KITCHEN_AMBIENCE("kitchen_ambience", "রান্নাঘর", SfxCategory.HOME, true),
    TEA_CUP("tea_cup", "চায়ের কাপ", SfxCategory.HOME, false),
    DOOR_KNOCK("door_knock", "দরজায় টোকা", SfxCategory.HOME, false),

    // রাস্তাঘাট (Roads & City)
    DHAKA_TRAFFIC("dhaka_traffic", "ঢাকার ট্রাফিক", SfxCategory.ROAD, true),
    HAT_BAZAR("hat_bazar", "হাট-বাজার", SfxCategory.ROAD, true),
    RICKSHAW_BELL("rickshaw_bell", "রিকশার বেল", SfxCategory.ROAD, false),
    CAR_HORN("car_horn", "গাড়ির হর্ন", SfxCategory.ROAD, false),
    TRAIN_WHISTLE("train_whistle", "ট্রেনের বাঁশি", SfxCategory.ROAD, false),

    // স্কুল-কলেজ (School & College)
    CAMPUS_AMBIENCE("campus_ambience", "ক্যাম্পাসের পরিবেশ", SfxCategory.SCHOOL, true),
    SCHOOL_BELL("school_bell", "স্কুল ঘণ্টা", SfxCategory.SCHOOL, false),
    APPLAUSE("applause", "হাততালি", SfxCategory.SCHOOL, false),

    // Classic existing presets
    RAIN_AMBIENCE("rain_ambience", "বৃষ্টির শব্দ", SfxCategory.NATURE, true),
    FOOTSTEPS("footsteps", "পায়ের আওয়াজ", SfxCategory.CLASSIC, false),
    SUSPENSE_BOOM("suspense_boom", "সাসপেন্স হিট", SfxCategory.CLASSIC, false),
    WIND("wind", "বাতাস", SfxCategory.NATURE, true),
    SPARKLE("sparkle", "জাদুর সুর", SfxCategory.CLASSIC, false);

    companion object {
        fun fromId(id: String): SfxPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class VoicePreset(val id: String, val labelBn: String, val pitch: Float, val speechRate: Float) {
    NATURAL("natural", "স্বাভাবিক", 1.0f, 0.95f),
    WARM_NARRATOR("warm_narrator", "বর্ণনাকারী", 0.90f, 0.88f),
    YOUTH("youth", "তরুণ কণ্ঠ", 1.18f, 1.03f),
    DRAMATIC_DEEP("dramatic_deep", "গভীর নাটকীয়", 0.78f, 0.86f),
    CHEERFUL_KID("cheerful_kid", "মিষ্টি শিশু", 1.32f, 1.05f),
    EXCITED_HOST("excited_host", "উত্তেজিত", 1.12f, 1.10f);

    companion object {
        fun fromId(id: String): VoicePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NATURAL
    }
}

enum class PropType(val id: String, val labelBn: String) {
    NONE("none", "নেই"),
    UMBRELLA("umbrella", "ছাতা"),
    LANTERN("lantern", "লণ্ঠন"),
    CHAIR("chair", "চেয়ার"),
    TEA_CUP("tea_cup", "চায়ের কাপ"),
    BOOK("book", "বই/ডায়েরি"),
    LAMP_POST("lamp_post", "ল্যাম্পপোস্ট"),
    TREE("tree", "গাছ"),
    MICROPHONE("microphone", "মাইক"),
    RICKSHAW("rickshaw", "রিকশা"),
    BOAT("boat", "নৌকা"),
    WALL_CLOCK("wall_clock", "দেয়াল ঘড়ি");

    companion object {
        fun fromId(id: String): PropType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class ExportQuality(val id: String, val labelBn: String, val shortSidePx: Int, val longSidePx: Int, val bitrateBps: Int) {
    FAST_480P("480p", "480p দ্রুত", 480, 854, 1_600_000),
    HD_720P("720p", "720p HD", 720, 1280, 3_500_000),
    FULL_HD_1080P("1080p", "1080p Full HD", 1080, 1920, 6_000_000)
}

enum class CinemaFilter(val id: String, val labelBn: String) {
    NORMAL("normal", "স্বাভাবিক"),
    WARM_DRAMA("warm_drama", "উষ্ণ নাটক"),
    GOLDEN_AFTERNOON("golden_afternoon", "সোনালি বিকেল"),
    GOLDEN_HOUR("golden_hour", "সোনালি আলো"),
    COOL_MOONLIGHT("cool_moonlight", "জ্যোৎস্না রাত"),
    NOIR_BW("noir_bw", "নয়ার B&W"),
    CYBER_NEON("cyber_neon", "সাইবার নিয়ন"),
    VINTAGE_SEPIA("vintage_sepia", "পুরোনো স্মৃতি");

    companion object {
        fun fromId(id: String): CinemaFilter =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL
    }
}

data class PublishingMetadata(
    val title: String,
    val caption: String,
    val hashtags: List<String>
)

data class SceneCharacter(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val shape: CharacterShape = CharacterShape.HUMAN,
    val colorHex: String = "#22D3EE",
    val secondaryColorHex: String = "#F59E0B",
    val x: Float = 0.5f, // normalized 0..1
    val y: Float = 0.68f, // normalized 0..1
    val scale: Float = 1.0f,
    val action: CharacterAction = CharacterAction.IDLE,
    val emotion: EmotionType = EmotionType.CALM,
    val clothingStyle: ClothingStyle = ClothingStyle.CASUAL,
    val hairStyle: HairStyle = HairStyle.SHORT,
    val hairColorHex: String = "#1E1B4B",
    val skinToneHex: String = "#FDE68A",
    val accessory: AccessoryStyle = AccessoryStyle.NONE,
    val rig: CharacterRigConfig = CharacterRigConfig(),
    val costume: CustomCostumeConfig = CustomCostumeConfig(),
    val endX: Float? = null,
    val endY: Float? = null,
    val facingLeft: Boolean = false,
    val zOrder: Int = 0,
    val facialHair: FacialHairStyle = FacialHairStyle.NONE,
    val noseRingEnabled: Boolean = false,
    val heldProp: HeldProp = HeldProp.NONE,
    val entryStyle: CharacterEntryStyle = CharacterEntryStyle.NONE,
    val ageWrinkles: Boolean = false,
    val traditionalDetail: TraditionalDetail = TraditionalDetail.NONE,
    val bindiEnabled: Boolean = false,
    val earringsEnabled: Boolean = false,
    val bodyBuild: BodyBuild = BodyBuild.NORMAL,
    val footwear: FootwearStyle = FootwearStyle.SANDALS,
    val eyeGaze: EyeGazeDirection = EyeGazeDirection.CENTER,
    val sweatDropEnabled: Boolean = false,
    val tearsEnabled: Boolean = false,
    val moleEnabled: Boolean = false,
    val thickBrows: Boolean = false,
    val auraEffect: CharacterAuraEffect = CharacterAuraEffect.NONE,
    val banglesEnabled: Boolean = false,
    val watchEnabled: Boolean = false,
    val sunglassesEnabled: Boolean = false,
    val sindoorEnabled: Boolean = false,
    val necklaceEnabled: Boolean = false,
    val idCardEnabled: Boolean = false,
    val stethoscopeEnabled: Boolean = false,
    val tieEnabled: Boolean = false,
    val paanLipsEnabled: Boolean = false,
    val darkCirclesEnabled: Boolean = false,
    val goofyToothEnabled: Boolean = false,
    val blushEnabled: Boolean = false,
    val angryVeinFx: Boolean = false,
    val starHeartEyesFx: Boolean = false,
    val shoulderBreathEnabled: Boolean = true,
    val faceShape: FaceShape = FaceShape.ROUND,
    val heightScale: Float = 1.0f,
    val sleepyEyesEnabled: Boolean = false,
    val coldBreathFx: Boolean = false,
    val headGamchaEnabled: Boolean = false,
    val mehndiHandsEnabled: Boolean = false,
    val bandageEnabled: Boolean = false,
    val redNoseEnabled: Boolean = false,
    val facialHairColorHex: String = "",
    val softCelShading: Boolean = true,
    val wetLookEnabled: Boolean = false,
    val saltPepperHairEnabled: Boolean = false,
    val hairFlowerEnabled: Boolean = false,
    val eyeCatchlightEnabled: Boolean = true,
    val mudFeetEnabled: Boolean = false,
    val elderStoopEnabled: Boolean = false,
    val contactShadowEnabled: Boolean = true,
    val timeOfDayTintEnabled: Boolean = true
)

data class SceneSpec(
    val id: String = UUID.randomUUID().toString(),
    val order: Int,
    val title: String,
    val narration: String,
    val dialogue: String = "",
    val speakerName: String = "",
    val emotion: EmotionType = EmotionType.CALM,
    val durationSec: Double = 5.0,
    val backgroundTheme: BackgroundTheme = BackgroundTheme.NIGHT_CITY,
    val accentColorHex: String = "#22D3EE",
    val cameraMove: CameraMove = CameraMove.ZOOM_IN,
    val cameraAngle: CameraAngle = CameraAngle.MEDIUM_SHOT,
    val shotNotes: String = "",
    val lightingCue: String = "",
    val transition: TransitionType = TransitionType.FADE,
    val showSubtitle: Boolean = true,
    val imageUri: String? = null,
    val voiceAudioPath: String? = null,
    val voiceSource: String = "",
    val weatherEffect: WeatherEffect = WeatherEffect.NONE,
    val sfxPreset: SfxPreset = SfxPreset.NONE,
    val sfxVolume: Float = 0.55f,
    val customSfxPath: String? = null,
    val customSfxName: String = "",
    val voicePreset: VoicePreset = VoicePreset.NATURAL,
    val voiceEffect: VoiceEffect = VoiceEffect.NONE,
    val subtitleStyle: SubtitleStyle = SubtitleStyle.CLASSIC_PILL,
    val showSpeechBubble: Boolean = false,
    val prop: PropType = PropType.NONE,
    val propX: Float = 0.78f,
    val propY: Float = 0.70f,
    val propScale: Float = 1.0f,
    val autoSpeakerFocus: Boolean = false,
    val impactEffect: ImpactEffect = ImpactEffect.NONE,
    val voiceCleanupEnabled: Boolean = false,
    val voiceTrimStartSec: Float = 0f,
    val voiceTrimEndSec: Float = 0f,
    val voiceFadeInSec: Float = 0f,
    val voiceFadeOutSec: Float = 0f,
    val subtitleColorHex: String = "#FFFFFF",
    val subtitlePosition: SubtitlePosition = SubtitlePosition.BOTTOM,
    val subtitleBgOpacity: Float = 0.80f,
    val timeOfDay: TimeOfDay = TimeOfDay.AUTO,
    val locationBanner: String = "",
    val voicePitchOverride: Float = 1.0f,
    val voiceSpeedOverride: Float = 1.0f,
    val bgmDuckingLevel: Float = 0.28f,
    val reactionSticker: ReactionSticker = ReactionSticker.NONE,
    val bgBlurLevel: Float = 0f,
    val splitScreenPhoneMode: Boolean = false,
    val frameOverlay: FrameOverlay = FrameOverlay.NONE,
    val subtitleOutlineEnabled: Boolean = true,
    val timeJumpCardText: String = "",
    val breakingTickerText: String = "",
    val autoMicroMotion: Boolean = true,
    val floatingCalloutText: String = "",
    val pauseBeforeSec: Float = 0f,
    val pauseAfterSec: Float = 0f,
    val backgroundLife: BackgroundLifeEffect = BackgroundLifeEffect.NONE,
    val thoughtBubbleText: String = "",
    val actionOverlay: ActionOverlayEffect = ActionOverlayEffect.NONE,
    val voiceSpace: VoiceSpacePreset = VoiceSpacePreset.NONE,
    val hookBadgeText: String = "",
    val hookCountdownEnabled: Boolean = false,
    val festiveDecor: FestiveDecorEffect = FestiveDecorEffect.NONE,
    val cinemaLetterbox: Boolean = false,
    val showSceneCounter: Boolean = false,
    val autoEmojiSubtitle: Boolean = false,
    val characterRimLight: Boolean = false,
    val dualFaceOffMode: Boolean = false,
    val lightRayEffect: LightRayEffect = LightRayEffect.NONE,
    val weatherIntensity: Float = 0.85f,
    val stampBadgeText: String = "",
    val emojiRain: EmojiRainEffect = EmojiRainEffect.NONE,
    val speechBubbleStyle: SpeechBubbleStyle = SpeechBubbleStyle.CLASSIC,
    val namePlateText: String = "",
    val playbackSpeed: Float = 1.0f,
    val autoShotRhythm: Boolean = false,
    val colorWarmth: Float = 0.0f,
    val vignetteStrength: Float = 0.0f,
    val footstepDustEnabled: Boolean = true,
    val autoLookAtSpeaker: Boolean = true,
    val listenerNodEnabled: Boolean = true,
    val breezeMotionEnabled: Boolean = true,
    val timedSfxCues: List<TimedSfxCue> = emptyList(),
    val characters: List<SceneCharacter> = emptyList()
)

data class AudioSegment(
    val id: String = UUID.randomUUID().toString(),
    val startSec: Double,
    val endSec: Double,
    val text: String,
    val emotion: EmotionType,
    val visualIdea: String
)

data class CharacterBibleEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val role: String,
    val personality: String,
    val relationship: String,
    val shape: CharacterShape = CharacterShape.HUMAN,
    val primaryColorHex: String = "#22D3EE",
    val secondaryColorHex: String = "#F59E0B",
    val voiceStyle: String = "স্বাভাবিক ও উষ্ণ",
    val clothingStyle: ClothingStyle = ClothingStyle.CASUAL,
    val hairStyle: HairStyle = HairStyle.SHORT,
    val hairColorHex: String = "#1E1B4B",
    val skinToneHex: String = "#FDE68A",
    val accessory: AccessoryStyle = AccessoryStyle.NONE,
    val defaultExpression: EmotionType = EmotionType.CALM,
    val heightScale: Float = 1.0f,
    val voicePreset: VoicePreset = VoicePreset.NATURAL,
    val rig: CharacterRigConfig = CharacterRigConfig(),
    val costume: CustomCostumeConfig = CustomCostumeConfig()
) {
    fun toSceneCharacter(
        action: CharacterAction = CharacterAction.IDLE,
        emotionOverride: EmotionType? = null
    ): SceneCharacter = SceneCharacter(
        id = id,
        name = name,
        shape = shape,
        colorHex = primaryColorHex,
        secondaryColorHex = secondaryColorHex,
        x = 0.5f,
        y = 0.56f,
        scale = heightScale,
        action = action,
        emotion = emotionOverride ?: defaultExpression,
        clothingStyle = clothingStyle,
        hairStyle = hairStyle,
        hairColorHex = hairColorHex,
        skinToneHex = skinToneHex,
        accessory = accessory,
        rig = rig,
        costume = costume
    )
}

data class EpisodePlan(
    val episodeNumber: Int,
    val title: String,
    val outline: String,
    val continuitySummary: String = "",
    val linkedProjectId: String? = null
)

enum class TimelineTrackType(val labelBn: String) {
    CHARACTER_ANIM("চরিত্র"),
    DIALOGUE_AUDIO("সংলাপ"),
    MUSIC("মিউজিক")
}

data class CharacterAnimClip(
    val id: String = UUID.randomUUID().toString(),
    val characterId: String,
    val characterName: String,
    val sceneId: String,
    val startSec: Float,
    val durationSec: Float,
    val action: CharacterAction = CharacterAction.TALK,
    val emotion: EmotionType = EmotionType.CALM,
    val colorHex: String = "#A855F7",
    val speed: Float = 1.0f
) {
    val endSec: Float get() = startSec + durationSec
}

data class DialogueAudioClip(
    val id: String = UUID.randomUUID().toString(),
    val sceneId: String,
    val label: String,
    val audioPath: String,
    val startSec: Float,
    val durationSec: Float,
    val trimStartSec: Float = 0f,
    val volume: Float = 1.0f,
    val muted: Boolean = false,
    val sourceLabel: String = ""
) {
    val endSec: Float get() = startSec + durationSec
}

data class MusicClip(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val preset: BgMusicPreset = BgMusicPreset.CALM,
    val customUri: String? = null,
    val startSec: Float,
    val durationSec: Float,
    val volume: Float = 0.28f,
    val fadeInSec: Float = 0.5f,
    val fadeOutSec: Float = 0.8f,
    val loop: Boolean = true,
    val muted: Boolean = false
) {
    val endSec: Float get() = startSec + durationSec
}

data class TimelineState(
    val characterClips: List<CharacterAnimClip> = emptyList(),
    val dialogueClips: List<DialogueAudioClip> = emptyList(),
    val musicClips: List<MusicClip> = emptyList(),
    val charTrackHidden: Boolean = false,
    val charTrackLocked: Boolean = false,
    val dialogueTrackMuted: Boolean = false,
    val dialogueTrackLocked: Boolean = false,
    val musicTrackMuted: Boolean = false,
    val musicTrackLocked: Boolean = false,
    val snapToGrid: Boolean = true
) {
    val isEmpty: Boolean
        get() = characterClips.isEmpty() && dialogueClips.isEmpty() && musicClips.isEmpty()

    val totalClipsCount: Int
        get() = characterClips.size + dialogueClips.size + musicClips.size
}

data class StudioProject(
    val id: String,
    val title: String,
    val mode: CreationMode,
    val visualMode: VisualMode,
    val style: String,
    val language: String,
    val aspectRatio: AspectRatioOption,
    val totalDurationSec: Int,
    val prompt: String,
    val audioUri: String? = null,
    val audioDurationSec: Double = 0.0,
    val bgMusicPreset: BgMusicPreset = BgMusicPreset.CALM,
    val bgMusicCustomUri: String? = null,
    val bgMusicVolume: Float = 0.25f,
    val voiceVolume: Float = 1.0f,
    val subtitleSizeSp: Float = 18f,
    val cinemaFilter: CinemaFilter = CinemaFilter.NORMAL,
    val cinemaLetterbox: Boolean = false,
    val seriesId: String? = null,
    val episodeNumber: Int? = null,
    val summary: String = "",
    val scenes: List<SceneSpec>,
    val timeline: TimelineState? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    fun resolvedTimeline(): TimelineState =
        timeline ?: StudioJsonCodec.buildDefaultTimeline(this)

    fun totalTimelineDurationSec(): Float {
        val sceneEnd = scenes.sumOf { it.durationSec }.toFloat()
        val tl = timeline ?: return sceneEnd.coerceAtLeast(1f)
        val charEnd = tl.characterClips.maxOfOrNull { it.endSec } ?: 0f
        val dlgEnd = tl.dialogueClips.maxOfOrNull { it.endSec } ?: 0f
        val musEnd = tl.musicClips.maxOfOrNull { it.endSec } ?: 0f
        return maxOf(sceneEnd, charEnd, dlgEnd, musEnd, 1f)
    }
}

data class DramaSeries(
    val id: String,
    val title: String,
    val genre: String,
    val premise: String,
    val episodeCount: Int,
    val visualStyle: String,
    val characters: List<CharacterBibleEntry>,
    val episodes: List<EpisodePlan>,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

object StudioJsonCodec {

    private fun safeHex(value: String?, fallback: String): String {
        val trimmed = value?.trim().orEmpty()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(trimmed)) trimmed else fallback
    }

    fun parseColorSafe(hex: String, fallback: Color = Color(0xFF22D3EE)): Color {
        return try {
            Color(android.graphics.Color.parseColor(safeHex(hex, "#22D3EE")))
        } catch (_: Exception) {
            fallback
        }
    }

    fun scenesToJson(scenes: List<SceneSpec>): String {
        val array = JSONArray()
        scenes.forEach { scene ->
            val obj = JSONObject().apply {
                put("id", scene.id)
                put("order", scene.order)
                put("title", scene.title)
                put("narration", scene.narration)
                put("dialogue", scene.dialogue)
                put("speakerName", scene.speakerName)
                put("emotion", scene.emotion.id)
                put("durationSec", scene.durationSec.coerceIn(2.0, 20.0))
                put("backgroundTheme", scene.backgroundTheme.id)
                put("accentColorHex", safeHex(scene.accentColorHex, "#22D3EE"))
                put("cameraMove", scene.cameraMove.id)
                put("cameraAngle", scene.cameraAngle.id)
                put("shotNotes", scene.shotNotes)
                put("lightingCue", scene.lightingCue)
                put("transition", scene.transition.id)
                put("showSubtitle", scene.showSubtitle)
                if (scene.imageUri != null) put("imageUri", scene.imageUri)
                if (scene.voiceAudioPath != null) put("voiceAudioPath", scene.voiceAudioPath)
                put("voiceSource", scene.voiceSource)
                put("weatherEffect", scene.weatherEffect.id)
                put("sfxPreset", scene.sfxPreset.id)
                put("sfxVolume", scene.sfxVolume.toDouble().coerceIn(0.0, 1.0))
                if (scene.customSfxPath != null) put("customSfxPath", scene.customSfxPath)
                if (scene.customSfxName.isNotBlank()) put("customSfxName", scene.customSfxName)
                put("voicePreset", scene.voicePreset.id)
                put("voiceEffect", scene.voiceEffect.id)
                put("subtitleStyle", scene.subtitleStyle.id)
                put("showSpeechBubble", scene.showSpeechBubble)
                put("prop", scene.prop.id)
                put("propX", scene.propX.toDouble().coerceIn(0.08, 0.92))
                put("propY", scene.propY.toDouble().coerceIn(0.16, 0.88))
                put("propScale", scene.propScale.toDouble().coerceIn(0.5, 1.8))
                put("autoSpeakerFocus", scene.autoSpeakerFocus)
                put("impactEffect", scene.impactEffect.id)
                put("voiceCleanupEnabled", scene.voiceCleanupEnabled)
                put("voiceTrimStartSec", scene.voiceTrimStartSec.toDouble().coerceAtLeast(0.0))
                put("voiceTrimEndSec", scene.voiceTrimEndSec.toDouble().coerceAtLeast(0.0))
                put("voiceFadeInSec", scene.voiceFadeInSec.toDouble().coerceAtLeast(0.0))
                put("voiceFadeOutSec", scene.voiceFadeOutSec.toDouble().coerceAtLeast(0.0))
                put("subtitleColorHex", safeHex(scene.subtitleColorHex, "#FFFFFF"))
                put("subtitlePosition", scene.subtitlePosition.id)
                put("subtitleBgOpacity", scene.subtitleBgOpacity.toDouble().coerceIn(0.0, 1.0))
                put("timeOfDay", scene.timeOfDay.id)
                if (scene.locationBanner.isNotBlank()) put("locationBanner", scene.locationBanner.trim().take(36))
                put("voicePitchOverride", scene.voicePitchOverride.toDouble().coerceIn(0.65, 1.45))
                put("voiceSpeedOverride", scene.voiceSpeedOverride.toDouble().coerceIn(0.65, 1.45))
                put("bgmDuckingLevel", scene.bgmDuckingLevel.toDouble().coerceIn(0.10, 1.0))
                put("reactionSticker", scene.reactionSticker.id)
                put("bgBlurLevel", scene.bgBlurLevel.toDouble().coerceIn(0.0, 1.0))
                put("splitScreenPhoneMode", scene.splitScreenPhoneMode)
                put("frameOverlay", scene.frameOverlay.id)
                put("subtitleOutlineEnabled", scene.subtitleOutlineEnabled)
                if (scene.timeJumpCardText.isNotBlank()) put("timeJumpCardText", scene.timeJumpCardText.trim().take(36))
                if (scene.breakingTickerText.isNotBlank()) put("breakingTickerText", scene.breakingTickerText.trim().take(90))
                put("autoMicroMotion", scene.autoMicroMotion)
                if (scene.floatingCalloutText.isNotBlank()) put("floatingCalloutText", scene.floatingCalloutText.trim().take(36))
                put("pauseBeforeSec", scene.pauseBeforeSec.toDouble().coerceIn(0.0, 2.0))
                put("pauseAfterSec", scene.pauseAfterSec.toDouble().coerceIn(0.0, 2.0))
                put("backgroundLife", scene.backgroundLife.id)
                if (scene.thoughtBubbleText.isNotBlank()) put("thoughtBubbleText", scene.thoughtBubbleText.trim().take(54))
                put("actionOverlay", scene.actionOverlay.id)
                put("voiceSpace", scene.voiceSpace.id)
                if (scene.hookBadgeText.isNotBlank()) put("hookBadgeText", scene.hookBadgeText.trim().take(36))
                put("hookCountdownEnabled", scene.hookCountdownEnabled)
                put("festiveDecor", scene.festiveDecor.id)
                put("cinemaLetterbox", scene.cinemaLetterbox)
                put("showSceneCounter", scene.showSceneCounter)
                put("autoEmojiSubtitle", scene.autoEmojiSubtitle)
                put("characterRimLight", scene.characterRimLight)
                put("dualFaceOffMode", scene.dualFaceOffMode)
                put("lightRayEffect", scene.lightRayEffect.id)
                put("weatherIntensity", scene.weatherIntensity.toDouble().coerceIn(0.25, 1.8))
                if (scene.stampBadgeText.isNotBlank()) put("stampBadgeText", scene.stampBadgeText.trim().take(24))
                put("emojiRain", scene.emojiRain.id)
                put("speechBubbleStyle", scene.speechBubbleStyle.id)
                if (scene.namePlateText.isNotBlank()) put("namePlateText", scene.namePlateText.trim().take(42))
                put("playbackSpeed", scene.playbackSpeed.toDouble().coerceIn(0.55, 1.6))
                put("autoShotRhythm", scene.autoShotRhythm)
                put("colorWarmth", scene.colorWarmth.toDouble().coerceIn(-1.0, 1.0))
                put("vignetteStrength", scene.vignetteStrength.toDouble().coerceIn(0.0, 1.0))
                put("footstepDustEnabled", scene.footstepDustEnabled)
                put("autoLookAtSpeaker", scene.autoLookAtSpeaker)
                put("listenerNodEnabled", scene.listenerNodEnabled)
                put("breezeMotionEnabled", scene.breezeMotionEnabled)
                if (scene.timedSfxCues.isNotEmpty()) {
                    val cueArr = JSONArray()
                    scene.timedSfxCues.forEach { cue ->
                        cueArr.put(
                            JSONObject().apply {
                                put("id", cue.id)
                                put("atSec", cue.atSec.toDouble().coerceIn(0.0, 20.0))
                                put("sfxPreset", cue.sfxPreset.id)
                                put("volume", cue.volume.toDouble().coerceIn(0.0, 1.0))
                            }
                        )
                    }
                    put("timedSfxCues", cueArr)
                }
                val charsArr = JSONArray()
                scene.characters.forEach { ch ->
                    charsArr.put(
                        JSONObject().apply {
                            put("id", ch.id)
                            put("name", ch.name)
                            put("shape", ch.shape.id)
                            put("colorHex", safeHex(ch.colorHex, "#22D3EE"))
                            put("secondaryColorHex", safeHex(ch.secondaryColorHex, "#F59E0B"))
                            put("x", ch.x.toDouble().coerceIn(0.12, 0.88))
                            put("y", ch.y.toDouble().coerceIn(0.35, 0.86))
                            put("scale", ch.scale.toDouble().coerceIn(0.5, 1.8))
                            put("action", ch.action.id)
                            put("emotion", ch.emotion.id)
                            put("clothingStyle", ch.clothingStyle.id)
                            put("hairStyle", ch.hairStyle.id)
                            put("hairColorHex", safeHex(ch.hairColorHex, "#1E1B4B"))
                            put("skinToneHex", safeHex(ch.skinToneHex, "#FDE68A"))
                            put("accessory", ch.accessory.id)
                            put("rig", ch.rig.toJsonObject())
                            put("costume", ch.costume.toJsonObject())
                            if (ch.endX != null) put("endX", ch.endX.toDouble().coerceIn(0.12, 0.88))
                            if (ch.endY != null) put("endY", ch.endY.toDouble().coerceIn(0.35, 0.86))
                            put("facingLeft", ch.facingLeft)
                            put("zOrder", ch.zOrder)
                            put("facialHair", ch.facialHair.id)
                            put("noseRingEnabled", ch.noseRingEnabled)
                            put("heldProp", ch.heldProp.id)
                            put("entryStyle", ch.entryStyle.id)
                            put("ageWrinkles", ch.ageWrinkles)
                            put("traditionalDetail", ch.traditionalDetail.id)
                            put("bindiEnabled", ch.bindiEnabled)
                            put("earringsEnabled", ch.earringsEnabled)
                            put("bodyBuild", ch.bodyBuild.id)
                            put("footwear", ch.footwear.id)
                            put("eyeGaze", ch.eyeGaze.id)
                            put("sweatDropEnabled", ch.sweatDropEnabled)
                            put("tearsEnabled", ch.tearsEnabled)
                            put("moleEnabled", ch.moleEnabled)
                            put("thickBrows", ch.thickBrows)
                            put("auraEffect", ch.auraEffect.id)
                            put("banglesEnabled", ch.banglesEnabled)
                            put("watchEnabled", ch.watchEnabled)
                            put("sunglassesEnabled", ch.sunglassesEnabled)
                            put("sindoorEnabled", ch.sindoorEnabled)
                            put("necklaceEnabled", ch.necklaceEnabled)
                            put("idCardEnabled", ch.idCardEnabled)
                            put("stethoscopeEnabled", ch.stethoscopeEnabled)
                            put("tieEnabled", ch.tieEnabled)
                            put("paanLipsEnabled", ch.paanLipsEnabled)
                            put("darkCirclesEnabled", ch.darkCirclesEnabled)
                            put("goofyToothEnabled", ch.goofyToothEnabled)
                            put("blushEnabled", ch.blushEnabled)
                            put("angryVeinFx", ch.angryVeinFx)
                            put("starHeartEyesFx", ch.starHeartEyesFx)
                            put("shoulderBreathEnabled", ch.shoulderBreathEnabled)
                            put("faceShape", ch.faceShape.id)
                            put("heightScale", ch.heightScale.toDouble().coerceIn(0.78, 1.22))
                            put("sleepyEyesEnabled", ch.sleepyEyesEnabled)
                            put("coldBreathFx", ch.coldBreathFx)
                            put("headGamchaEnabled", ch.headGamchaEnabled)
                            put("mehndiHandsEnabled", ch.mehndiHandsEnabled)
                            put("bandageEnabled", ch.bandageEnabled)
                            put("redNoseEnabled", ch.redNoseEnabled)
                            if (ch.facialHairColorHex.isNotBlank()) {
                                put("facialHairColorHex", safeHex(ch.facialHairColorHex, ch.hairColorHex))
                            }
                            put("softCelShading", ch.softCelShading)
                            put("wetLookEnabled", ch.wetLookEnabled)
                            put("saltPepperHairEnabled", ch.saltPepperHairEnabled)
                            put("hairFlowerEnabled", ch.hairFlowerEnabled)
                            put("eyeCatchlightEnabled", ch.eyeCatchlightEnabled)
                            put("mudFeetEnabled", ch.mudFeetEnabled)
                            put("elderStoopEnabled", ch.elderStoopEnabled)
                            put("contactShadowEnabled", ch.contactShadowEnabled)
                            put("timeOfDayTintEnabled", ch.timeOfDayTintEnabled)
                        }
                    )
                }
                put("characters", charsArr)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun scenesFromJson(jsonStr: String): List<SceneSpec> {
        val array = JSONArray(jsonStr)
        val result = mutableListOf<SceneSpec>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val charsArr = obj.optJSONArray("characters") ?: JSONArray()
            val characters = mutableListOf<SceneCharacter>()
            for (c in 0 until charsArr.length()) {
                val co = charsArr.getJSONObject(c)
                characters.add(
                    SceneCharacter(
                        id = co.optString("id", UUID.randomUUID().toString()),
                        name = co.optString("name", "চরিত্র ${c + 1}").ifBlank { "চরিত্র ${c + 1}" },
                        shape = CharacterShape.fromId(co.optString("shape", "human")),
                        colorHex = safeHex(co.optString("colorHex"), "#22D3EE"),
                        secondaryColorHex = safeHex(co.optString("secondaryColorHex"), "#F59E0B"),
                        x = co.optDouble("x", 0.35 + c * 0.3).toFloat().coerceIn(0.12f, 0.88f),
                        y = co.optDouble("y", 0.68).toFloat().coerceIn(0.35f, 0.86f),
                        scale = co.optDouble("scale", 1.0).toFloat().coerceIn(0.5f, 1.8f),
                        action = CharacterAction.fromId(co.optString("action", "idle")),
                        emotion = EmotionType.fromId(co.optString("emotion", "calm")),
                        clothingStyle = ClothingStyle.fromId(co.optString("clothingStyle", "casual")),
                        hairStyle = HairStyle.fromId(co.optString("hairStyle", "short")),
                        hairColorHex = safeHex(co.optString("hairColorHex"), "#1E1B4B"),
                        skinToneHex = safeHex(co.optString("skinToneHex"), "#FDE68A"),
                        accessory = AccessoryStyle.fromId(co.optString("accessory", "none")),
                        rig = CharacterRigConfig.fromJsonObject(co.optJSONObject("rig")),
                        costume = CustomCostumeConfig.fromJsonObject(co.optJSONObject("costume")),
                        endX = if (co.has("endX")) co.optDouble("endX").toFloat().coerceIn(0.12f, 0.88f) else null,
                        endY = if (co.has("endY")) co.optDouble("endY").toFloat().coerceIn(0.35f, 0.86f) else null,
                        facingLeft = co.optBoolean("facingLeft", false),
                        zOrder = co.optInt("zOrder", c),
                        facialHair = FacialHairStyle.fromId(co.optString("facialHair", "none")),
                        noseRingEnabled = co.optBoolean("noseRingEnabled", false),
                        heldProp = HeldProp.fromId(co.optString("heldProp", "none")),
                        entryStyle = CharacterEntryStyle.fromId(co.optString("entryStyle", "none")),
                        ageWrinkles = co.optBoolean("ageWrinkles", false),
                        traditionalDetail = TraditionalDetail.fromId(co.optString("traditionalDetail", "none")),
                        bindiEnabled = co.optBoolean("bindiEnabled", false),
                        earringsEnabled = co.optBoolean("earringsEnabled", false),
                        bodyBuild = BodyBuild.fromId(co.optString("bodyBuild", "normal")),
                        footwear = FootwearStyle.fromId(co.optString("footwear", "sandals")),
                        eyeGaze = EyeGazeDirection.fromId(co.optString("eyeGaze", "center")),
                        sweatDropEnabled = co.optBoolean("sweatDropEnabled", false),
                        tearsEnabled = co.optBoolean("tearsEnabled", false),
                        moleEnabled = co.optBoolean("moleEnabled", false),
                        thickBrows = co.optBoolean("thickBrows", false),
                        auraEffect = CharacterAuraEffect.fromId(co.optString("auraEffect", "none")),
                        banglesEnabled = co.optBoolean("banglesEnabled", false),
                        watchEnabled = co.optBoolean("watchEnabled", false),
                        sunglassesEnabled = co.optBoolean("sunglassesEnabled", false),
                        sindoorEnabled = co.optBoolean("sindoorEnabled", false),
                        necklaceEnabled = co.optBoolean("necklaceEnabled", false),
                        idCardEnabled = co.optBoolean("idCardEnabled", false),
                        stethoscopeEnabled = co.optBoolean("stethoscopeEnabled", false),
                        tieEnabled = co.optBoolean("tieEnabled", false),
                        paanLipsEnabled = co.optBoolean("paanLipsEnabled", false),
                        darkCirclesEnabled = co.optBoolean("darkCirclesEnabled", false),
                        goofyToothEnabled = co.optBoolean("goofyToothEnabled", false),
                        blushEnabled = co.optBoolean("blushEnabled", false),
                        angryVeinFx = co.optBoolean("angryVeinFx", false),
                        starHeartEyesFx = co.optBoolean("starHeartEyesFx", false),
                        shoulderBreathEnabled = co.optBoolean("shoulderBreathEnabled", true),
                        faceShape = FaceShape.fromId(co.optString("faceShape", "round")),
                        heightScale = co.optDouble("heightScale", 1.0).toFloat().coerceIn(0.78f, 1.22f),
                        sleepyEyesEnabled = co.optBoolean("sleepyEyesEnabled", false),
                        coldBreathFx = co.optBoolean("coldBreathFx", false),
                        headGamchaEnabled = co.optBoolean("headGamchaEnabled", false),
                        mehndiHandsEnabled = co.optBoolean("mehndiHandsEnabled", false),
                        bandageEnabled = co.optBoolean("bandageEnabled", false),
                        redNoseEnabled = co.optBoolean("redNoseEnabled", false),
                        facialHairColorHex = co.optString("facialHairColorHex", "").takeIf { it.isNotBlank() }?.let { safeHex(it, "#1E1B4B") } ?: "",
                        softCelShading = co.optBoolean("softCelShading", true),
                        wetLookEnabled = co.optBoolean("wetLookEnabled", false),
                        saltPepperHairEnabled = co.optBoolean("saltPepperHairEnabled", false),
                        hairFlowerEnabled = co.optBoolean("hairFlowerEnabled", false),
                        eyeCatchlightEnabled = co.optBoolean("eyeCatchlightEnabled", true),
                        mudFeetEnabled = co.optBoolean("mudFeetEnabled", false),
                        elderStoopEnabled = co.optBoolean("elderStoopEnabled", false),
                        contactShadowEnabled = co.optBoolean("contactShadowEnabled", true),
                        timeOfDayTintEnabled = co.optBoolean("timeOfDayTintEnabled", true)
                    )
                )
            }
            result.add(
                SceneSpec(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    order = obj.optInt("order", i + 1),
                    title = obj.optString("title", "দৃশ্য ${i + 1}").ifBlank { "দৃশ্য ${i + 1}" },
                    narration = obj.optString("narration", ""),
                    dialogue = obj.optString("dialogue", ""),
                    speakerName = obj.optString("speakerName", ""),
                    emotion = EmotionType.fromId(obj.optString("emotion", "calm")),
                    durationSec = obj.optDouble("durationSec", 5.0).coerceIn(2.0, 20.0),
                    backgroundTheme = BackgroundTheme.fromId(obj.optString("backgroundTheme", "night_city")),
                    accentColorHex = safeHex(obj.optString("accentColorHex"), "#22D3EE"),
                    cameraMove = CameraMove.fromId(obj.optString("cameraMove", "zoom_in")),
                    cameraAngle = CameraAngle.fromId(obj.optString("cameraAngle", "medium_shot")),
                    shotNotes = obj.optString("shotNotes", ""),
                    lightingCue = obj.optString("lightingCue", ""),
                    transition = TransitionType.fromId(obj.optString("transition", "fade")),
                    showSubtitle = obj.optBoolean("showSubtitle", true),
                    imageUri = obj.optString("imageUri").takeIf { it.isNotBlank() },
                    voiceAudioPath = obj.optString("voiceAudioPath").takeIf { it.isNotBlank() },
                    voiceSource = obj.optString("voiceSource", ""),
                    weatherEffect = WeatherEffect.fromId(obj.optString("weatherEffect", "none")),
                    sfxPreset = SfxPreset.fromId(obj.optString("sfxPreset", "none")),
                    sfxVolume = obj.optDouble("sfxVolume", 0.55).toFloat().coerceIn(0f, 1f),
                    customSfxPath = obj.optString("customSfxPath").takeIf { it.isNotBlank() },
                    customSfxName = obj.optString("customSfxName", ""),
                    voicePreset = VoicePreset.fromId(obj.optString("voicePreset", "natural")),
                    voiceEffect = VoiceEffect.fromId(obj.optString("voiceEffect", "none")),
                    subtitleStyle = SubtitleStyle.fromId(obj.optString("subtitleStyle", "classic")),
                    showSpeechBubble = obj.optBoolean("showSpeechBubble", false),
                    prop = PropType.fromId(obj.optString("prop", "none")),
                    propX = obj.optDouble("propX", 0.78).toFloat().coerceIn(0.08f, 0.92f),
                    propY = obj.optDouble("propY", 0.70).toFloat().coerceIn(0.16f, 0.88f),
                    propScale = obj.optDouble("propScale", 1.0).toFloat().coerceIn(0.5f, 1.8f),
                    autoSpeakerFocus = obj.optBoolean("autoSpeakerFocus", false),
                    impactEffect = ImpactEffect.fromId(obj.optString("impactEffect", "none")),
                    voiceCleanupEnabled = obj.optBoolean("voiceCleanupEnabled", false),
                    voiceTrimStartSec = obj.optDouble("voiceTrimStartSec", 0.0).toFloat().coerceAtLeast(0f),
                    voiceTrimEndSec = obj.optDouble("voiceTrimEndSec", 0.0).toFloat().coerceAtLeast(0f),
                    voiceFadeInSec = obj.optDouble("voiceFadeInSec", 0.0).toFloat().coerceAtLeast(0f),
                    voiceFadeOutSec = obj.optDouble("voiceFadeOutSec", 0.0).toFloat().coerceAtLeast(0f),
                    subtitleColorHex = safeHex(obj.optString("subtitleColorHex"), "#FFFFFF"),
                    subtitlePosition = SubtitlePosition.fromId(obj.optString("subtitlePosition", "bottom")),
                    subtitleBgOpacity = obj.optDouble("subtitleBgOpacity", 0.80).toFloat().coerceIn(0f, 1f),
                    timeOfDay = TimeOfDay.fromId(obj.optString("timeOfDay", "auto")),
                    locationBanner = obj.optString("locationBanner", "").take(36),
                    voicePitchOverride = obj.optDouble("voicePitchOverride", 1.0).toFloat().coerceIn(0.65f, 1.45f),
                    voiceSpeedOverride = obj.optDouble("voiceSpeedOverride", 1.0).toFloat().coerceIn(0.65f, 1.45f),
                    bgmDuckingLevel = obj.optDouble("bgmDuckingLevel", 0.28).toFloat().coerceIn(0.10f, 1.0f),
                    reactionSticker = ReactionSticker.fromId(obj.optString("reactionSticker", "none")),
                    bgBlurLevel = obj.optDouble("bgBlurLevel", 0.0).toFloat().coerceIn(0f, 1f),
                    splitScreenPhoneMode = obj.optBoolean("splitScreenPhoneMode", false),
                    frameOverlay = FrameOverlay.fromId(obj.optString("frameOverlay", "none")),
                    subtitleOutlineEnabled = obj.optBoolean("subtitleOutlineEnabled", true),
                    timeJumpCardText = obj.optString("timeJumpCardText", "").take(36),
                    breakingTickerText = obj.optString("breakingTickerText", "").take(90),
                    autoMicroMotion = obj.optBoolean("autoMicroMotion", true),
                    floatingCalloutText = obj.optString("floatingCalloutText", "").take(36),
                    pauseBeforeSec = obj.optDouble("pauseBeforeSec", 0.0).toFloat().coerceIn(0f, 2f),
                    pauseAfterSec = obj.optDouble("pauseAfterSec", 0.0).toFloat().coerceIn(0f, 2f),
                    backgroundLife = BackgroundLifeEffect.fromId(obj.optString("backgroundLife", "none")),
                    thoughtBubbleText = obj.optString("thoughtBubbleText", "").take(54),
                    actionOverlay = ActionOverlayEffect.fromId(obj.optString("actionOverlay", "none")),
                    voiceSpace = VoiceSpacePreset.fromId(obj.optString("voiceSpace", "none")),
                    hookBadgeText = obj.optString("hookBadgeText", "").take(36),
                    hookCountdownEnabled = obj.optBoolean("hookCountdownEnabled", false),
                    festiveDecor = FestiveDecorEffect.fromId(obj.optString("festiveDecor", "none")),
                    cinemaLetterbox = obj.optBoolean("cinemaLetterbox", false),
                    showSceneCounter = obj.optBoolean("showSceneCounter", false),
                    autoEmojiSubtitle = obj.optBoolean("autoEmojiSubtitle", false),
                    characterRimLight = obj.optBoolean("characterRimLight", false),
                    dualFaceOffMode = obj.optBoolean("dualFaceOffMode", false),
                    lightRayEffect = LightRayEffect.fromId(obj.optString("lightRayEffect", "none")),
                    weatherIntensity = obj.optDouble("weatherIntensity", 0.85).toFloat().coerceIn(0.25f, 1.8f),
                    stampBadgeText = obj.optString("stampBadgeText", "").take(24),
                    emojiRain = EmojiRainEffect.fromId(obj.optString("emojiRain", "none")),
                    speechBubbleStyle = SpeechBubbleStyle.fromId(obj.optString("speechBubbleStyle", "classic")),
                    namePlateText = obj.optString("namePlateText", "").take(42),
                    playbackSpeed = obj.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.55f, 1.6f),
                    autoShotRhythm = obj.optBoolean("autoShotRhythm", false),
                    colorWarmth = obj.optDouble("colorWarmth", 0.0).toFloat().coerceIn(-1f, 1f),
                    vignetteStrength = obj.optDouble("vignetteStrength", 0.0).toFloat().coerceIn(0f, 1f),
                    footstepDustEnabled = obj.optBoolean("footstepDustEnabled", true),
                    autoLookAtSpeaker = obj.optBoolean("autoLookAtSpeaker", true),
                    listenerNodEnabled = obj.optBoolean("listenerNodEnabled", true),
                    breezeMotionEnabled = obj.optBoolean("breezeMotionEnabled", true),
                    timedSfxCues = obj.optJSONArray("timedSfxCues")?.let { arr ->
                        buildList {
                            for (k in 0 until arr.length()) {
                                val co = arr.optJSONObject(k) ?: continue
                                add(
                                    TimedSfxCue(
                                        id = co.optString("id", UUID.randomUUID().toString()),
                                        atSec = co.optDouble("atSec", 1.5).toFloat().coerceIn(0f, 20f),
                                        sfxPreset = SfxPreset.fromId(co.optString("sfxPreset", "door_knock")),
                                        volume = co.optDouble("volume", 0.75).toFloat().coerceIn(0f, 1f)
                                    )
                                )
                            }
                        }
                    }.orEmpty(),
                    characters = characters
                )
            )
        }
        return result.sortedBy { it.order }
    }

    fun charactersToJson(list: List<CharacterBibleEntry>): String {
        val arr = JSONArray()
        list.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("name", entry.name)
                    put("role", entry.role)
                    put("personality", entry.personality)
                    put("relationship", entry.relationship)
                    put("shape", entry.shape.id)
                    put("primaryColorHex", safeHex(entry.primaryColorHex, "#22D3EE"))
                    put("secondaryColorHex", safeHex(entry.secondaryColorHex, "#F59E0B"))
                    put("voiceStyle", entry.voiceStyle)
                    put("clothingStyle", entry.clothingStyle.id)
                    put("hairStyle", entry.hairStyle.id)
                    put("hairColorHex", safeHex(entry.hairColorHex, "#1E1B4B"))
                    put("skinToneHex", safeHex(entry.skinToneHex, "#FDE68A"))
                    put("accessory", entry.accessory.id)
                    put("defaultExpression", entry.defaultExpression.id)
                    put("heightScale", entry.heightScale.toDouble().coerceIn(0.75, 1.35))
                    put("voicePreset", entry.voicePreset.id)
                    put("rig", entry.rig.toJsonObject())
                    put("costume", entry.costume.toJsonObject())
                }
            )
        }
        return arr.toString()
    }

    fun charactersFromJson(jsonStr: String): List<CharacterBibleEntry> {
        val arr = JSONArray(jsonStr)
        val result = mutableListOf<CharacterBibleEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                CharacterBibleEntry(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "চরিত্র ${i + 1}"),
                    role = obj.optString("role", ""),
                    personality = obj.optString("personality", ""),
                    relationship = obj.optString("relationship", ""),
                    shape = CharacterShape.fromId(obj.optString("shape", "human")),
                    primaryColorHex = safeHex(obj.optString("primaryColorHex"), "#22D3EE"),
                    secondaryColorHex = safeHex(obj.optString("secondaryColorHex"), "#F59E0B"),
                    voiceStyle = obj.optString("voiceStyle", "স্বাভাবিক ও উষ্ণ"),
                    clothingStyle = ClothingStyle.fromId(obj.optString("clothingStyle", "casual")),
                    hairStyle = HairStyle.fromId(obj.optString("hairStyle", "short")),
                    hairColorHex = safeHex(obj.optString("hairColorHex"), "#1E1B4B"),
                    skinToneHex = safeHex(obj.optString("skinToneHex"), "#FDE68A"),
                    accessory = AccessoryStyle.fromId(obj.optString("accessory", "none")),
                    defaultExpression = EmotionType.fromId(obj.optString("defaultExpression", "calm")),
                    heightScale = obj.optDouble("heightScale", 1.0).toFloat().coerceIn(0.75f, 1.35f),
                    voicePreset = VoicePreset.fromId(obj.optString("voicePreset", "natural")),
                    rig = CharacterRigConfig.fromJsonObject(obj.optJSONObject("rig")),
                    costume = CustomCostumeConfig.fromJsonObject(obj.optJSONObject("costume"))
                )
            )
        }
        return result
    }

    fun episodesToJson(list: List<EpisodePlan>): String {
        val arr = JSONArray()
        list.forEach { ep ->
            arr.put(
                JSONObject().apply {
                    put("episodeNumber", ep.episodeNumber)
                    put("title", ep.title)
                    put("outline", ep.outline)
                    put("continuitySummary", ep.continuitySummary)
                    if (ep.linkedProjectId != null) put("linkedProjectId", ep.linkedProjectId)
                }
            )
        }
        return arr.toString()
    }

    fun episodesFromJson(jsonStr: String): List<EpisodePlan> {
        val arr = JSONArray(jsonStr)
        val result = mutableListOf<EpisodePlan>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                EpisodePlan(
                    episodeNumber = obj.optInt("episodeNumber", i + 1),
                    title = obj.optString("title", "পর্ব ${i + 1}"),
                    outline = obj.optString("outline", ""),
                    continuitySummary = obj.optString("continuitySummary", ""),
                    linkedProjectId = obj.optString("linkedProjectId").takeIf { it.isNotBlank() }
                )
            )
        }
        return result.sortedBy { it.episodeNumber }
    }

    fun buildDefaultTimeline(project: StudioProject): TimelineState {
        val charClips = mutableListOf<CharacterAnimClip>()
        val dlgClips = mutableListOf<DialogueAudioClip>()
        var cursor = 0f
        project.scenes.forEach { scene ->
            val dur = scene.durationSec.toFloat().coerceAtLeast(1f)
            scene.characters.forEachIndexed { idx, ch ->
                val sliceStart = if (scene.characters.size > 1) cursor + (idx * 0.4f).coerceAtMost(dur * 0.3f) else cursor
                val sliceDur = (dur - (sliceStart - cursor)).coerceAtLeast(1.0f)
                charClips.add(
                    CharacterAnimClip(
                        characterId = ch.id,
                        characterName = ch.name,
                        sceneId = scene.id,
                        startSec = sliceStart,
                        durationSec = sliceDur,
                        action = ch.action,
                        emotion = ch.emotion,
                        colorHex = ch.colorHex,
                        speed = 1.0f
                    )
                )
            }
            if (!scene.voiceAudioPath.isNullOrBlank()) {
                dlgClips.add(
                    DialogueAudioClip(
                        sceneId = scene.id,
                        label = scene.speakerName.ifBlank { scene.title },
                        audioPath = scene.voiceAudioPath,
                        startSec = cursor,
                        durationSec = dur,
                        volume = 1.0f,
                        sourceLabel = scene.voiceSource.ifBlank { "ভয়েস" }
                    )
                )
            }
            cursor += dur
        }
        val musicClips = if (project.bgMusicPreset != BgMusicPreset.NONE && cursor > 0f) {
            listOf(
                MusicClip(
                    label = project.bgMusicPreset.labelBn,
                    preset = project.bgMusicPreset,
                    customUri = project.bgMusicCustomUri,
                    startSec = 0f,
                    durationSec = cursor.coerceAtLeast(2f),
                    volume = project.bgMusicVolume.coerceIn(0f, 1f),
                    fadeInSec = 0.5f,
                    fadeOutSec = 0.8f,
                    loop = true
                )
            )
        } else emptyList()

        return TimelineState(
            characterClips = charClips,
            dialogueClips = dlgClips,
            musicClips = musicClips
        )
    }

    fun timelineToJson(timeline: TimelineState): String {
        val root = JSONObject().apply {
            put("charTrackHidden", timeline.charTrackHidden)
            put("charTrackLocked", timeline.charTrackLocked)
            put("dialogueTrackMuted", timeline.dialogueTrackMuted)
            put("dialogueTrackLocked", timeline.dialogueTrackLocked)
            put("musicTrackMuted", timeline.musicTrackMuted)
            put("musicTrackLocked", timeline.musicTrackLocked)
            put("snapToGrid", timeline.snapToGrid)

            val chars = JSONArray()
            timeline.characterClips.forEach { clip ->
                chars.put(
                    JSONObject().apply {
                        put("id", clip.id)
                        put("characterId", clip.characterId)
                        put("characterName", clip.characterName)
                        put("sceneId", clip.sceneId)
                        put("startSec", clip.startSec.toDouble().coerceAtLeast(0.0))
                        put("durationSec", clip.durationSec.toDouble().coerceAtLeast(0.5))
                        put("action", clip.action.id)
                        put("emotion", clip.emotion.id)
                        put("colorHex", safeHex(clip.colorHex, "#A855F7"))
                        put("speed", clip.speed.toDouble().coerceIn(0.5, 2.5))
                    }
                )
            }
            put("characterClips", chars)

            val dlgs = JSONArray()
            timeline.dialogueClips.forEach { clip ->
                dlgs.put(
                    JSONObject().apply {
                        put("id", clip.id)
                        put("sceneId", clip.sceneId)
                        put("label", clip.label)
                        put("audioPath", clip.audioPath)
                        put("startSec", clip.startSec.toDouble().coerceAtLeast(0.0))
                        put("durationSec", clip.durationSec.toDouble().coerceAtLeast(0.5))
                        put("trimStartSec", clip.trimStartSec.toDouble().coerceAtLeast(0.0))
                        put("volume", clip.volume.toDouble().coerceIn(0.0, 1.0))
                        put("muted", clip.muted)
                        put("sourceLabel", clip.sourceLabel)
                    }
                )
            }
            put("dialogueClips", dlgs)

            val mus = JSONArray()
            timeline.musicClips.forEach { clip ->
                mus.put(
                    JSONObject().apply {
                        put("id", clip.id)
                        put("label", clip.label)
                        put("preset", clip.preset.id)
                        if (clip.customUri != null) put("customUri", clip.customUri)
                        put("startSec", clip.startSec.toDouble().coerceAtLeast(0.0))
                        put("durationSec", clip.durationSec.toDouble().coerceAtLeast(0.5))
                        put("volume", clip.volume.toDouble().coerceIn(0.0, 1.0))
                        put("fadeInSec", clip.fadeInSec.toDouble().coerceIn(0.0, 5.0))
                        put("fadeOutSec", clip.fadeOutSec.toDouble().coerceIn(0.0, 5.0))
                        put("loop", clip.loop)
                        put("muted", clip.muted)
                    }
                )
            }
            put("musicClips", mus)
        }
        return root.toString()
    }

    fun timelineFromJson(jsonStr: String): TimelineState? {
        if (jsonStr.isBlank()) return null
        return runCatching {
            val root = JSONObject(jsonStr)
            val charArr = root.optJSONArray("characterClips") ?: JSONArray()
            val chars = mutableListOf<CharacterAnimClip>()
            for (i in 0 until charArr.length()) {
                val o = charArr.getJSONObject(i)
                chars.add(
                    CharacterAnimClip(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        characterId = o.optString("characterId", ""),
                        characterName = o.optString("characterName", "চরিত্র"),
                        sceneId = o.optString("sceneId", ""),
                        startSec = o.optDouble("startSec", 0.0).toFloat().coerceAtLeast(0f),
                        durationSec = o.optDouble("durationSec", 3.0).toFloat().coerceAtLeast(0.5f),
                        action = CharacterAction.fromId(o.optString("action", "talk")),
                        emotion = EmotionType.fromId(o.optString("emotion", "calm")),
                        colorHex = safeHex(o.optString("colorHex"), "#A855F7"),
                        speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.5f, 2.5f)
                    )
                )
            }
            val dlgArr = root.optJSONArray("dialogueClips") ?: JSONArray()
            val dlgs = mutableListOf<DialogueAudioClip>()
            for (i in 0 until dlgArr.length()) {
                val o = dlgArr.getJSONObject(i)
                val path = o.optString("audioPath", "")
                if (path.isBlank()) continue
                dlgs.add(
                    DialogueAudioClip(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        sceneId = o.optString("sceneId", ""),
                        label = o.optString("label", "সংলাপ"),
                        audioPath = path,
                        startSec = o.optDouble("startSec", 0.0).toFloat().coerceAtLeast(0f),
                        durationSec = o.optDouble("durationSec", 3.0).toFloat().coerceAtLeast(0.5f),
                        trimStartSec = o.optDouble("trimStartSec", 0.0).toFloat().coerceAtLeast(0f),
                        volume = o.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1f),
                        muted = o.optBoolean("muted", false),
                        sourceLabel = o.optString("sourceLabel", "")
                    )
                )
            }
            val musArr = root.optJSONArray("musicClips") ?: JSONArray()
            val mus = mutableListOf<MusicClip>()
            for (i in 0 until musArr.length()) {
                val o = musArr.getJSONObject(i)
                mus.add(
                    MusicClip(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        label = o.optString("label", "মিউজিক"),
                        preset = BgMusicPreset.fromId(o.optString("preset", "calm")),
                        customUri = o.optString("customUri").takeIf { it.isNotBlank() },
                        startSec = o.optDouble("startSec", 0.0).toFloat().coerceAtLeast(0f),
                        durationSec = o.optDouble("durationSec", 6.0).toFloat().coerceAtLeast(0.5f),
                        volume = o.optDouble("volume", 0.28).toFloat().coerceIn(0f, 1f),
                        fadeInSec = o.optDouble("fadeInSec", 0.5).toFloat().coerceIn(0f, 5f),
                        fadeOutSec = o.optDouble("fadeOutSec", 0.8).toFloat().coerceIn(0f, 5f),
                        loop = o.optBoolean("loop", true),
                        muted = o.optBoolean("muted", false)
                    )
                )
            }
            TimelineState(
                characterClips = chars,
                dialogueClips = dlgs,
                musicClips = mus,
                charTrackHidden = root.optBoolean("charTrackHidden", false),
                charTrackLocked = root.optBoolean("charTrackLocked", false),
                dialogueTrackMuted = root.optBoolean("dialogueTrackMuted", false),
                dialogueTrackLocked = root.optBoolean("dialogueTrackLocked", false),
                musicTrackMuted = root.optBoolean("musicTrackMuted", false),
                musicTrackLocked = root.optBoolean("musicTrackLocked", false),
                snapToGrid = root.optBoolean("snapToGrid", true)
            )
        }.getOrNull()
    }
}

/**
 * Applies active Character Animation clips from the multitrack timeline onto a SceneSpec
 * at the given global timeline timestamp. Shared identically between live preview & MP4 export.
 */
fun applyTimelineAnimations(
    scene: SceneSpec,
    globalTimeSec: Float,
    timeline: TimelineState?
): SceneSpec {
    if (timeline == null || timeline.charTrackHidden) return scene
    val activeClips = timeline.characterClips.filter {
        globalTimeSec >= it.startSec && globalTimeSec < it.endSec
    }
    if (activeClips.isEmpty()) return scene

    val updatedChars = scene.characters.map { ch ->
        val matching = activeClips.lastOrNull { clip ->
            clip.characterId == ch.id || clip.characterName.equals(ch.name, ignoreCase = true)
        }
        if (matching != null) {
            ch.copy(action = matching.action, emotion = matching.emotion)
        } else ch
    }
    return scene.copy(characters = updatedChars)
}

/**
 * Computes effective music clip volume at globalTimeSec including fade-in/fade-out envelopes.
 */
fun computeMusicClipVolume(
    clip: MusicClip,
    globalTimeSec: Float,
    masterMusicVolume: Float
): Float {
    if (clip.muted || clip.preset == BgMusicPreset.NONE) return 0f
    val local = globalTimeSec - clip.startSec
    if (local < 0f || local > clip.durationSec) return 0f
    val fadeIn = if (clip.fadeInSec > 0.05f) (local / clip.fadeInSec).coerceIn(0f, 1f) else 1f
    val remaining = clip.durationSec - local
    val fadeOut = if (clip.fadeOutSec > 0.05f) (remaining / clip.fadeOutSec).coerceIn(0f, 1f) else 1f
    return (clip.volume * masterMusicVolume * minOf(fadeIn, fadeOut)).coerceIn(0f, 1f)
}
