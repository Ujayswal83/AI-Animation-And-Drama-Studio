package com.example.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.data.model.AspectRatioOption
import com.example.data.model.BackgroundTheme
import com.example.data.model.BgMusicPreset
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CinemaFilter
import com.example.data.model.CreationMode
import com.example.data.model.EmotionType
import com.example.data.model.ExportQuality
import com.example.data.model.PropType
import com.example.data.model.SfxPreset
import com.example.data.model.StarterTemplate
import com.example.data.model.SubtitleStyle
import com.example.data.model.TransitionType
import com.example.data.model.VisualMode
import com.example.data.model.VoicePreset
import com.example.data.model.WeatherEffect

enum class AppLanguage(val code: String, val chipLabel: String) {
    BN("bn", "বাংলা"),
    EN("en", "EN");

    fun toggled(): AppLanguage = if (this == BN) EN else BN

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BN
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.BN }

@Composable
fun tr(bn: String, en: String): String =
    if (LocalAppLanguage.current == AppLanguage.EN) en else bn

fun AppLanguage.text(bn: String, en: String): String =
    if (this == AppLanguage.EN) en else bn

fun CreationMode.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    CreationMode.PROMPT -> "Prompt"
    CreationMode.AUDIO -> "Audio"
    CreationMode.SERIES -> "Series"
}

fun com.example.data.model.BackgroundCategory.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.CastCategory.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun BackgroundTheme.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    BackgroundTheme.KUREGHOR -> "Thatched Hut"
    BackgroundTheme.GREEN_FIELD -> "Green Field"
    BackgroundTheme.POHELA_BOISHAKH -> "Pohela Boishakh"
    BackgroundTheme.EID_FESTIVAL -> "Eid Festival"
    BackgroundTheme.MONSOON_RAIN -> "Monsoon Rain"
    BackgroundTheme.WINTER_MORNING -> "Winter Morning"
    BackgroundTheme.VILLAGE_HOMESTEAD -> "Village Home"
    BackgroundTheme.PADDY_FIELD -> "Paddy Field"
    BackgroundTheme.VILLAGE_ROAD -> "Village Road"
    BackgroundTheme.RIVER_GHAT -> "River Ghat"
    BackgroundTheme.BANGLADESH_SCHOOL -> "School Yard"
    BackgroundTheme.COLLEGE_CAMPUS -> "College Campus"
    BackgroundTheme.DHAKA_STREET -> "City Street"
    BackgroundTheme.URBAN_APARTMENT -> "City Home"
    BackgroundTheme.TEA_STALL -> "Tea Stall"
    BackgroundTheme.BAZAR_LANE -> "Bazar Lane"
    BackgroundTheme.NIGHT_CITY -> "Night City"
    BackgroundTheme.SUNRISE_VILLAGE -> "Sunrise Village"
    BackgroundTheme.FOREST_MIST -> "Forest Mist"
    BackgroundTheme.CLASSROOM -> "Classroom"
    BackgroundTheme.NEON_STUDIO -> "Neon Studio"
    BackgroundTheme.DESERT_DUSK -> "Desert Dusk"
    BackgroundTheme.OCEAN_CALM -> "Calm Ocean"
    BackgroundTheme.COZY_ROOM -> "Cozy Room"
}

fun CameraAngle.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    CameraAngle.WIDE_ESTABLISHING -> "Wide"
    CameraAngle.MEDIUM_SHOT -> "Medium"
    CameraAngle.CLOSE_UP -> "Close-Up"
    CameraAngle.OVER_SHOULDER -> "Over Shoulder"
    CameraAngle.TWO_SHOT -> "Two-Shot"
    CameraAngle.LOW_ANGLE -> "Low Angle"
    CameraAngle.HIGH_ANGLE -> "High Angle"
    CameraAngle.DUTCH_ANGLE -> "Dutch Tilt"
}

fun CameraMove.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    CameraMove.STATIC -> "Static"
    CameraMove.ZOOM_IN -> "Zoom In"
    CameraMove.ZOOM_OUT -> "Zoom Out"
    CameraMove.PAN_LEFT -> "Pan Left"
    CameraMove.PAN_RIGHT -> "Pan Right"
    CameraMove.TILT_UP -> "Tilt Up"
}

fun TransitionType.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    TransitionType.FADE -> "Fade"
    TransitionType.SLIDE_LEFT -> "Slide Left"
    TransitionType.SLIDE_UP -> "Slide Up"
    TransitionType.ZOOM -> "Zoom"
    TransitionType.ZOOM_FADE -> "Zoom Fade"
    TransitionType.WIPE -> "Wipe"
    TransitionType.FADE_BLACK -> "Fade Black"
}

fun CharacterAction.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    CharacterAction.IDLE -> "Idle"
    CharacterAction.WALK -> "Walk"
    CharacterAction.RUN -> "Run"
    CharacterAction.WAVE -> "Wave"
    CharacterAction.TALK -> "Talk"
    CharacterAction.SIT_TALK -> "Sit & Talk"
    CharacterAction.JUMP -> "Jump"
    CharacterAction.CRY -> "Cry"
    CharacterAction.ANGRY_GESTURE -> "Angry"
    CharacterAction.SURPRISED -> "Surprised"
    CharacterAction.HEAD_HOLD_STRESS -> "Stressed"
    CharacterAction.POINT_WARNING -> "Pointing"
    CharacterAction.SALAM_SALUTE -> "Salam / Salute"
    CharacterAction.PLEAD_HANDS -> "Pleading"
    CharacterAction.HANDS_ON_HIPS -> "Hands on Hips"
    CharacterAction.SCRATCH_HEAD -> "Scratch Head"
    CharacterAction.PHONE_CALL -> "Phone Call"
    CharacterAction.WAVE_NO -> "Wave No"
    CharacterAction.BEATING_CHEST_CRY -> "Chest Cry"
    CharacterAction.CALL_RICKSHAW -> "Call Rickshaw"
    CharacterAction.PRAY_DUA -> "Pray / Dua"
    CharacterAction.SIP_TEA -> "Sip Tea"
    CharacterAction.CLAP -> "Clap"
    CharacterAction.SHY_LAUGH -> "Shy Laugh"
    CharacterAction.STRETCH_YAWN -> "Stretch / Yawn"
    CharacterAction.SHIVER -> "Shiver"
    CharacterAction.PASS_ITEM -> "Pass Item"
    CharacterAction.TOUCH_FEET_SALAM -> "Touch Feet Salam"
    CharacterAction.COOKING_STIR -> "Cooking / Stir"
    CharacterAction.READ_HOLD -> "Read Book / Paper"
    CharacterAction.CARRY_HIP_POT -> "Carry Hip Pot"
    CharacterAction.WRAP_SHAWL_SIT -> "Wrap Shawl & Sit"
    CharacterAction.HOLD_BABY -> "Hold Baby"
}

fun EmotionType.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    EmotionType.JOY -> "Joy"
    EmotionType.CALM -> "Calm"
    EmotionType.EXCITED -> "Excited"
    EmotionType.TENSE -> "Tense"
    EmotionType.SAD -> "Sad"
    EmotionType.ANGRY -> "Angry"
    EmotionType.MYSTERY -> "Mystery"
}

fun AspectRatioOption.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    AspectRatioOption.PORTRAIT -> "9:16 Reels"
    AspectRatioOption.SQUARE -> "1:1 Square"
    AspectRatioOption.LANDSCAPE -> "16:9 Wide"
}

fun VisualMode.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    VisualMode.MODE_2D -> "2D"
    VisualMode.MODE_3D -> "3D"
}

fun SubtitleStyle.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    SubtitleStyle.CLASSIC_PILL -> "Classic Pill"
    SubtitleStyle.CINEMA_GLOW -> "Cinema Glow"
    SubtitleStyle.KARAOKE_POP -> "Karaoke Pop"
    SubtitleStyle.DRAMA_CARD -> "Drama Card"
    SubtitleStyle.TYPEWRITER -> "Typewriter"
    SubtitleStyle.BOUNCE_POP -> "Bounce Pop"
    SubtitleStyle.BREAKING_NEWS -> "Breaking News"
}

fun com.example.data.model.ImpactEffect.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.TimeOfDay.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.SubtitlePosition.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.ReactionSticker.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.FrameOverlay.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.MoodPreset.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.local.WatermarkCorner.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.FacialHairStyle.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.HeldProp.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.CharacterEntryStyle.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.AgeLookPreset.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.TraditionalDetail.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.BackgroundLifeEffect.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.ActionOverlayEffect.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.VoiceSpacePreset.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.FestiveDecorEffect.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.LightRayEffect.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.local.OutroCtaStyle.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.EmojiRainEffect.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.CharacterAuraEffect.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.SpeechBubbleStyle.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.BodyBuild.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.FootwearStyle.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun com.example.data.model.EyeGazeDirection.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun BgMusicPreset.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    BgMusicPreset.NONE -> "None"
    BgMusicPreset.FLUTE_BANSURI -> "Bansuri Flute"
    BgMusicPreset.DOTARA -> "Dotara Folk"
    BgMusicPreset.EKTARA -> "Ektara Baul"
    BgMusicPreset.TABLA_FOLK -> "Tabla Folk"
    BgMusicPreset.CALM -> "Calm"
    BgMusicPreset.UPBEAT -> "Upbeat"
    BgMusicPreset.DRAMATIC -> "Dramatic"
    BgMusicPreset.MYSTERY -> "Mystery"
    BgMusicPreset.CUSTOM -> "Custom Audio"
}

fun com.example.data.model.VoiceEffect.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun WeatherEffect.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    WeatherEffect.NONE -> "Clear"
    WeatherEffect.RAIN -> "Rain"
    WeatherEffect.FIREFLIES -> "Fireflies"
    WeatherEffect.FLYING_LEAVES -> "Flying Leaves"
    WeatherEffect.BUTTERFLIES -> "Butterflies"
    WeatherEffect.SNOW -> "Snow"
    WeatherEffect.MIST -> "Mist"
    WeatherEffect.CONFETTI -> "Confetti"
}

fun com.example.data.model.SfxCategory.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) labelEn else labelBn

fun SfxPreset.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    SfxPreset.NONE -> "None"
    SfxPreset.VILLAGE_MORNING_BIRDS -> "Village Birds"
    SfxPreset.CRICKETS -> "Crickets"
    SfxPreset.RIVER_WAVES -> "River & Waves"
    SfxPreset.TIN_ROOF_RAIN -> "Tin-Roof Rain"
    SfxPreset.FAN_CLOCK -> "Fan & Clock"
    SfxPreset.KITCHEN_AMBIENCE -> "Kitchen"
    SfxPreset.TEA_CUP -> "Tea Cup"
    SfxPreset.DOOR_KNOCK -> "Door Knock"
    SfxPreset.DHAKA_TRAFFIC -> "Dhaka Traffic"
    SfxPreset.HAT_BAZAR -> "Hat-Bazar"
    SfxPreset.RICKSHAW_BELL -> "Rickshaw Bell"
    SfxPreset.CAR_HORN -> "Car Horn"
    SfxPreset.TRAIN_WHISTLE -> "Train Whistle"
    SfxPreset.CAMPUS_AMBIENCE -> "Campus Ambience"
    SfxPreset.SCHOOL_BELL -> "School Bell"
    SfxPreset.APPLAUSE -> "Applause"
    SfxPreset.RAIN_AMBIENCE -> "Rain"
    SfxPreset.FOOTSTEPS -> "Footsteps"
    SfxPreset.SUSPENSE_BOOM -> "Suspense Hit"
    SfxPreset.WIND -> "Wind"
    SfxPreset.SPARKLE -> "Sparkle"
}

fun VoicePreset.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    VoicePreset.NATURAL -> "Natural"
    VoicePreset.WARM_NARRATOR -> "Narrator"
    VoicePreset.YOUTH -> "Youth"
    VoicePreset.DRAMATIC_DEEP -> "Dramatic Deep"
    VoicePreset.CHEERFUL_KID -> "Cheerful Kid"
    VoicePreset.EXCITED_HOST -> "Excited Host"
}

fun PropType.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    PropType.NONE -> "None"
    PropType.UMBRELLA -> "Umbrella"
    PropType.LANTERN -> "Lantern"
    PropType.CHAIR -> "Chair"
    PropType.TEA_CUP -> "Tea Cup"
    PropType.BOOK -> "Book"
    PropType.LAMP_POST -> "Lamp Post"
    PropType.TREE -> "Tree"
    PropType.MICROPHONE -> "Mic"
    PropType.RICKSHAW -> "Rickshaw"
    PropType.BOAT -> "Boat"
    PropType.WALL_CLOCK -> "Wall Clock"
}

fun ExportQuality.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    ExportQuality.FAST_480P -> "480p Fast"
    ExportQuality.HD_720P -> "720p HD"
    ExportQuality.FULL_HD_1080P -> "1080p Full HD"
}

fun CinemaFilter.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) labelBn else when (this) {
    CinemaFilter.NORMAL -> "Normal"
    CinemaFilter.WARM_DRAMA -> "Warm Drama"
    CinemaFilter.GOLDEN_AFTERNOON -> "Golden Afternoon"
    CinemaFilter.GOLDEN_HOUR -> "Golden Hour"
    CinemaFilter.COOL_MOONLIGHT -> "Cool Moonlight"
    CinemaFilter.NOIR_BW -> "Noir B&W"
    CinemaFilter.CYBER_NEON -> "Cyber Neon"
    CinemaFilter.VINTAGE_SEPIA -> "Vintage Sepia"
}

fun StarterTemplate.localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.BN) title else when (id) {
    "mystery_train" -> "Mystery Night Train"
    "village_morning" -> "Sunrise Village Friends"
    "cafe_drama" -> "City Cafe Reunion"
    "robot_future" -> "Future Robot Buddy"
    else -> title
}

fun StarterTemplate.localizedSubtitle(lang: AppLanguage): String = if (lang == AppLanguage.BN) subtitle else when (id) {
    "mystery_train" -> "Rain, neon lights & suspense"
    "village_morning" -> "Golden morning & fireflies"
    "cafe_drama" -> "Emotional dramatic dialogue"
    "robot_future" -> "3D sci-fi adventure"
    else -> subtitle
}

fun StarterTemplate.localizedBadge(lang: AppLanguage): String = if (lang == AppLanguage.BN) badge else when (id) {
    "mystery_train" -> "Mystery"
    "village_morning" -> "Joy"
    "cafe_drama" -> "Drama"
    "robot_future" -> "3D"
    else -> badge
}

fun com.example.data.model.FaceShape.localizedLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.BN) labelBn else labelEn
