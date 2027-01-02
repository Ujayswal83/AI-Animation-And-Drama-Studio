package com.example.data.model

import java.util.UUID

data class StarterTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val accentHex: String,
    val visualMode: VisualMode,
    val bgMusicPreset: BgMusicPreset,
    val builder: () -> StudioProject
)

object StarterTemplates {

    val all: List<StarterTemplate> = listOf(
        StarterTemplate(
            id = "mystery_train",
            title = "রহস্যময় রাতের ট্রেন",
            subtitle = "বৃষ্টি, নিয়ন আলো ও সাসপেন্স",
            badge = "রহস্য",
            accentHex = "#A855F7",
            visualMode = VisualMode.MODE_2D,
            bgMusicPreset = BgMusicPreset.MYSTERY,
            builder = {
                val rafi = SceneCharacter(
                    id = "tpl_rafi",
                    name = "রাফি",
                    shape = CharacterShape.HUMAN,
                    colorHex = "#22D3EE",
                    secondaryColorHex = "#F59E0B",
                    x = 0.34f,
                    y = 0.68f,
                    scale = 1.0f,
                    action = CharacterAction.TALK,
                    emotion = EmotionType.MYSTERY,
                    clothingStyle = ClothingStyle.HOODIE,
                    hairStyle = HairStyle.SPIKY,
                    accessory = AccessoryStyle.SCARF
                )
                val nabila = SceneCharacter(
                    id = "tpl_nabila",
                    name = "নাবিলা",
                    shape = CharacterShape.HUMAN,
                    colorHex = "#A855F7",
                    secondaryColorHex = "#FBBF24",
                    x = 0.68f,
                    y = 0.68f,
                    scale = 0.96f,
                    action = CharacterAction.IDLE,
                    emotion = EmotionType.TENSE,
                    clothingStyle = ClothingStyle.FORMAL,
                    hairStyle = HairStyle.LONG,
                    accessory = AccessoryStyle.GLASSES
                )
                StudioProject(
                    id = UUID.randomUUID().toString(),
                    title = "রহস্যময় রাতের ট্রেন",
                    mode = CreationMode.PROMPT,
                    visualMode = VisualMode.MODE_2D,
                    style = "রহস্যময় কার্টুন",
                    language = "বাংলা",
                    aspectRatio = AspectRatioOption.PORTRAIT,
                    totalDurationSec = 18,
                    prompt = "বৃষ্টিস্নাত রাতে শেষ ট্রেনে দুই বন্ধুর অজানা চিঠির রহস্য উদঘাটন।",
                    bgMusicPreset = BgMusicPreset.MYSTERY,
                    bgMusicVolume = 0.28f,
                    voiceVolume = 1.0f,
                    subtitleSizeSp = 18f,
                    summary = "শেষ স্টেশনে ফেলে যাওয়া এক রহস্যময় নীল খাম রাফি আর নাবিলাকে নিয়ে যায় এক নতুন অভিযানে।",
                    scenes = listOf(
                        SceneSpec(
                            order = 1,
                            title = "বৃষ্টিভেজা স্টেশন",
                            narration = "রাত বারোটা বাজে। ফাঁকা স্টেশনে হঠাৎ বেজে উঠল শেষ ট্রেনের হুইসেল।",
                            emotion = EmotionType.MYSTERY,
                            durationSec = 6.0,
                            backgroundTheme = BackgroundTheme.NIGHT_CITY,
                            accentColorHex = "#A855F7",
                            cameraMove = CameraMove.ZOOM_IN,
                            transition = TransitionType.FADE,
                            weatherEffect = WeatherEffect.RAIN,
                            sfxPreset = SfxPreset.RAIN_AMBIENCE,
                            sfxVolume = 0.50f,
                            voicePreset = VoicePreset.WARM_NARRATOR,
                            subtitleStyle = SubtitleStyle.KARAOKE_POP,
                            characters = listOf(rafi)
                        ),
                        SceneSpec(
                            order = 2,
                            title = "অজানা নীল খাম",
                            narration = "",
                            dialogue = "নাবিলা, দেখো—এই চিঠিতে আমাদের দুজনের নাম লেখা!",
                            speakerName = "রাফি",
                            emotion = EmotionType.TENSE,
                            durationSec = 6.0,
                            backgroundTheme = BackgroundTheme.NIGHT_CITY,
                            accentColorHex = "#22D3EE",
                            cameraMove = CameraMove.PAN_RIGHT,
                            transition = TransitionType.SLIDE_LEFT,
                            weatherEffect = WeatherEffect.RAIN,
                            sfxPreset = SfxPreset.SUSPENSE_BOOM,
                            sfxVolume = 0.65f,
                            voicePreset = VoicePreset.YOUTH,
                            subtitleStyle = SubtitleStyle.KARAOKE_POP,
                            characters = listOf(rafi.copy(action = CharacterAction.TALK, emotion = EmotionType.TENSE), nabila)
                        ),
                        SceneSpec(
                            order = 3,
                            title = "রহস্যের সূচনা",
                            narration = "",
                            dialogue = "তার মানে আগামীকালের আগেই আমাদের এই দরজা খুলতে হবে।",
                            speakerName = "নাবিলা",
                            emotion = EmotionType.MYSTERY,
                            durationSec = 6.0,
                            backgroundTheme = BackgroundTheme.NEON_STUDIO,
                            accentColorHex = "#F59E0B",
                            cameraMove = CameraMove.ZOOM_OUT,
                            transition = TransitionType.ZOOM,
                            weatherEffect = WeatherEffect.MIST,
                            sfxPreset = SfxPreset.WIND,
                            sfxVolume = 0.45f,
                            voicePreset = VoicePreset.DRAMATIC_DEEP,
                            subtitleStyle = SubtitleStyle.CINEMA_GLOW,
                            characters = listOf(rafi.copy(action = CharacterAction.IDLE), nabila.copy(action = CharacterAction.TALK, emotion = EmotionType.EXCITED))
                        )
                    )
                )
            }
        ),
        StarterTemplate(
            id = "village_morning",
            title = "ভোরের গ্রামের বন্ধুত্ব",
            subtitle = "সোনালি সকাল ও জোনাকি আলো",
            badge = "আনন্দ",
            accentHex = "#F59E0B",
            visualMode = VisualMode.MODE_2D,
            bgMusicPreset = BgMusicPreset.CALM,
            builder = {
                val arif = SceneCharacter(
                    id = "tpl_arif",
                    name = "আরিফ",
                    shape = CharacterShape.HUMAN,
                    colorHex = "#10B981",
                    secondaryColorHex = "#F59E0B",
                    x = 0.36f,
                    y = 0.68f,
                    action = CharacterAction.WAVE,
                    emotion = EmotionType.JOY,
                    clothingStyle = ClothingStyle.PANJABI,
                    hairStyle = HairStyle.SHORT
                )
                val diya = SceneCharacter(
                    id = "tpl_diya",
                    name = "দিয়া",
                    shape = CharacterShape.HUMAN,
                    colorHex = "#F59E0B",
                    secondaryColorHex = "#EC4899",
                    x = 0.66f,
                    y = 0.68f,
                    action = CharacterAction.TALK,
                    emotion = EmotionType.JOY,
                    clothingStyle = ClothingStyle.SAREE,
                    hairStyle = HairStyle.BUN,
                    accessory = AccessoryStyle.BINDHI
                )
                StudioProject(
                    id = UUID.randomUUID().toString(),
                    title = "ভোরের গ্রামের বন্ধুত্ব",
                    mode = CreationMode.PROMPT,
                    visualMode = VisualMode.MODE_2D,
                    style = "রঙিন বাংলা কার্টুন",
                    language = "বাংলা",
                    aspectRatio = AspectRatioOption.PORTRAIT,
                    totalDurationSec = 16,
                    prompt = "ভোরের স্নিগ্ধ গ্রামে আরিফ ও দিয়ার আনন্দময় দিন শুরু।",
                    bgMusicPreset = BgMusicPreset.CALM,
                    bgMusicVolume = 0.25f,
                    summary = "পাখির ডাক আর সোনালি রোদের সাথে শুরু হয় গ্রামের দুই বন্ধুর সুন্দর গল্প।",
                    scenes = listOf(
                        SceneSpec(
                            order = 1,
                            title = "ভোরের সূর্যোদয়",
                            narration = "কুয়াশা ভেদ করে উঠছে সোনালি সূর্য, আর গ্রাম জেগে উঠছে নতুন হাসিতে।",
                            emotion = EmotionType.CALM,
                            durationSec = 5.0,
                            backgroundTheme = BackgroundTheme.SUNRISE_VILLAGE,
                            accentColorHex = "#F59E0B",
                            cameraMove = CameraMove.TILT_UP,
                            transition = TransitionType.FADE,
                            weatherEffect = WeatherEffect.FIREFLIES,
                            sfxPreset = SfxPreset.WIND,
                            sfxVolume = 0.40f,
                            voicePreset = VoicePreset.WARM_NARRATOR,
                            subtitleStyle = SubtitleStyle.CINEMA_GLOW,
                            characters = listOf(arif)
                        ),
                        SceneSpec(
                            order = 2,
                            title = "বন্ধুদের দেখা",
                            narration = "",
                            dialogue = "চলো আরিফ, আজ নদীর পাড়ে ঘুড়ি ওড়াতে যাই!",
                            speakerName = "দিয়া",
                            emotion = EmotionType.JOY,
                            durationSec = 5.5,
                            backgroundTheme = BackgroundTheme.FOREST_MIST,
                            accentColorHex = "#22D3EE",
                            cameraMove = CameraMove.PAN_LEFT,
                            transition = TransitionType.SLIDE_LEFT,
                            weatherEffect = WeatherEffect.FIREFLIES,
                            sfxPreset = SfxPreset.FOOTSTEPS,
                            sfxVolume = 0.45f,
                            voicePreset = VoicePreset.YOUTH,
                            subtitleStyle = SubtitleStyle.CINEMA_GLOW,
                            characters = listOf(arif.copy(action = CharacterAction.WALK), diya)
                        ),
                        SceneSpec(
                            order = 3,
                            title = "আনন্দের উৎসব",
                            narration = "",
                            dialogue = "হ্যাঁ! আজকের দিনটা আমাদের সেরা দিন হবে!",
                            speakerName = "আরিফ",
                            emotion = EmotionType.EXCITED,
                            durationSec = 5.5,
                            backgroundTheme = BackgroundTheme.SUNRISE_VILLAGE,
                            accentColorHex = "#FBBF24",
                            cameraMove = CameraMove.ZOOM_OUT,
                            transition = TransitionType.WIPE,
                            weatherEffect = WeatherEffect.CONFETTI,
                            sfxPreset = SfxPreset.APPLAUSE,
                            sfxVolume = 0.40f,
                            voicePreset = VoicePreset.EXCITED_HOST,
                            subtitleStyle = SubtitleStyle.KARAOKE_POP,
                            characters = listOf(arif.copy(action = CharacterAction.JUMP, emotion = EmotionType.EXCITED), diya.copy(action = CharacterAction.WAVE, emotion = EmotionType.JOY))
                        )
                    )
                )
            }
        ),
        StarterTemplate(
            id = "cafe_drama",
            title = "শহরের কফি শপ আড্ডা",
            subtitle = "আবেগঘন নাটকীয় সংলাপ",
            badge = "ড্রামা",
            accentHex = "#22D3EE",
            visualMode = VisualMode.MODE_2D,
            bgMusicPreset = BgMusicPreset.DRAMATIC,
            builder = {
                val tanvir = SceneCharacter(
                    id = "tpl_tanvir",
                    name = "তানভীর",
                    shape = CharacterShape.HUMAN,
                    colorHex = "#3B82F6",
                    secondaryColorHex = "#F59E0B",
                    x = 0.35f,
                    y = 0.68f,
                    action = CharacterAction.TALK,
                    emotion = EmotionType.CALM,
                    clothingStyle = ClothingStyle.FORMAL,
                    hairStyle = HairStyle.SHORT,
                    accessory = AccessoryStyle.GLASSES
                )
                val meher = SceneCharacter(
                    id = "tpl_meher",
                    name = "মেহের",
                    shape = CharacterShape.HUMAN,
                    colorHex = "#EC4899",
                    secondaryColorHex = "#22D3EE",
                    x = 0.67f,
                    y = 0.68f,
                    action = CharacterAction.IDLE,
                    emotion = EmotionType.SAD,
                    clothingStyle = ClothingStyle.CASUAL,
                    hairStyle = HairStyle.CURLY,
                    accessory = AccessoryStyle.HEADPHONES
                )
                StudioProject(
                    id = UUID.randomUUID().toString(),
                    title = "শহরের কফি শপ আড্ডা",
                    mode = CreationMode.PROMPT,
                    visualMode = VisualMode.MODE_2D,
                    style = "আধুনিক বাংলা ড্রামা",
                    language = "বাংলা",
                    aspectRatio = AspectRatioOption.LANDSCAPE,
                    totalDurationSec = 15,
                    prompt = "দীর্ঘ দুই বছর পর শহরের ছোট্ট কফি শপে পুরোনো দুই বন্ধুর সাক্ষাৎ।",
                    bgMusicPreset = BgMusicPreset.DRAMATIC,
                    bgMusicVolume = 0.24f,
                    summary = "ভুল বোঝাবুঝির পর আবার নতুনভাবে শুরু হয় তানভীর ও মেহেরের বন্ধুত্ব।",
                    scenes = listOf(
                        SceneSpec(
                            order = 1,
                            title = "কফি শপে অপেক্ষা",
                            narration = "সন্ধ্যার কুয়াশায় শহরের কোণের কফি শপে বসে আছে তানভীর ও মেহের।",
                            emotion = EmotionType.CALM,
                            durationSec = 5.0,
                            backgroundTheme = BackgroundTheme.COZY_ROOM,
                            accentColorHex = "#F59E0B",
                            cameraMove = CameraMove.ZOOM_IN,
                            transition = TransitionType.FADE,
                            weatherEffect = WeatherEffect.MIST,
                            sfxPreset = SfxPreset.RAIN_AMBIENCE,
                            sfxVolume = 0.30f,
                            voicePreset = VoicePreset.WARM_NARRATOR,
                            subtitleStyle = SubtitleStyle.DRAMA_CARD,
                            characters = listOf(tanvir, meher)
                        ),
                        SceneSpec(
                            order = 2,
                            title = "মনের কথা",
                            narration = "",
                            dialogue = "আমি ভেবেছিলাম তুমি হয়তো আর কখনো ফিরে আসবে না।",
                            speakerName = "মেহের",
                            emotion = EmotionType.SAD,
                            durationSec = 5.0,
                            backgroundTheme = BackgroundTheme.COZY_ROOM,
                            accentColorHex = "#60A5FA",
                            cameraMove = CameraMove.PAN_LEFT,
                            transition = TransitionType.FADE,
                            weatherEffect = WeatherEffect.RAIN,
                            sfxPreset = SfxPreset.SUSPENSE_BOOM,
                            sfxVolume = 0.35f,
                            voicePreset = VoicePreset.NATURAL,
                            subtitleStyle = SubtitleStyle.DRAMA_CARD,
                            characters = listOf(tanvir.copy(action = CharacterAction.IDLE, emotion = EmotionType.SAD), meher.copy(action = CharacterAction.TALK))
                        ),
                        SceneSpec(
                            order = 3,
                            title = "নতুন শুরু",
                            narration = "",
                            dialogue = "পুরোনো ভুল ভুলে চলো আবার নতুন স্বপ্ন দেখি।",
                            speakerName = "তানভীর",
                            emotion = EmotionType.JOY,
                            durationSec = 5.0,
                            backgroundTheme = BackgroundTheme.COZY_ROOM,
                            accentColorHex = "#22D3EE",
                            cameraMove = CameraMove.ZOOM_OUT,
                            transition = TransitionType.ZOOM,
                            weatherEffect = WeatherEffect.FIREFLIES,
                            sfxPreset = SfxPreset.SPARKLE,
                            sfxVolume = 0.45f,
                            voicePreset = VoicePreset.WARM_NARRATOR,
                            subtitleStyle = SubtitleStyle.CINEMA_GLOW,
                            characters = listOf(tanvir.copy(action = CharacterAction.WAVE, emotion = EmotionType.JOY), meher.copy(action = CharacterAction.IDLE, emotion = EmotionType.JOY))
                        )
                    )
                )
            }
        ),
        StarterTemplate(
            id = "robot_future",
            title = "ভবিষ্যতের বন্ধু রোবট",
            subtitle = "3D সায়েন্স ফিকশন অভিযান",
            badge = "3D",
            accentHex = "#10B981",
            visualMode = VisualMode.MODE_3D,
            bgMusicPreset = BgMusicPreset.UPBEAT,
            builder = {
                val robo = SceneCharacter(
                    id = "tpl_robo",
                    name = "জিকো",
                    shape = CharacterShape.HUMAN,
                    colorHex = "#22D3EE",
                    secondaryColorHex = "#F59E0B",
                    x = 0.35f,
                    y = 0.65f,
                    action = CharacterAction.WAVE,
                    emotion = EmotionType.EXCITED,
                    clothingStyle = ClothingStyle.ARMOR,
                    hairStyle = HairStyle.SPIKY,
                    accessory = AccessoryStyle.HEADPHONES
                )
                val sara = SceneCharacter(
                    id = "tpl_sara",
                    name = "সারা",
                    shape = CharacterShape.HUMAN,
                    colorHex = "#10B981",
                    secondaryColorHex = "#A855F7",
                    x = 0.66f,
                    y = 0.65f,
                    action = CharacterAction.TALK,
                    emotion = EmotionType.JOY,
                    clothingStyle = ClothingStyle.ARMOR,
                    hairStyle = HairStyle.CAP
                )
                StudioProject(
                    id = UUID.randomUUID().toString(),
                    title = "ভবিষ্যতের বন্ধু রোবট",
                    mode = CreationMode.PROMPT,
                    visualMode = VisualMode.MODE_3D,
                    style = "3D কার্টুন সায়েন্স ফিকশন",
                    language = "বাংলা",
                    aspectRatio = AspectRatioOption.SQUARE,
                    totalDurationSec = 15,
                    prompt = "নিয়ন শহরে ক্ষুদে বিজ্ঞানী সারা ও তার বন্ধু রোবট জিকোর মজার অভিযান।",
                    bgMusicPreset = BgMusicPreset.UPBEAT,
                    bgMusicVolume = 0.25f,
                    summary = "জিকো ও সারা একসাথে তৈরি করে ভবিষ্যতের পরিবেশবান্ধব রোবট শহর।",
                    scenes = listOf(
                        SceneSpec(
                            order = 1,
                            title = "জিকোর জাগরণ",
                            narration = "সাল ২০৫০—সারা সফলভাবে চালু করল তার নতুন বন্ধু রোবট জিকো!",
                            emotion = EmotionType.EXCITED,
                            durationSec = 5.0,
                            backgroundTheme = BackgroundTheme.NEON_STUDIO,
                            accentColorHex = "#22D3EE",
                            cameraMove = CameraMove.ZOOM_IN,
                            transition = TransitionType.ZOOM,
                            weatherEffect = WeatherEffect.FIREFLIES,
                            sfxPreset = SfxPreset.SPARKLE,
                            sfxVolume = 0.55f,
                            voicePreset = VoicePreset.EXCITED_HOST,
                            subtitleStyle = SubtitleStyle.KARAOKE_POP,
                            characters = listOf(robo, sara)
                        ),
                        SceneSpec(
                            order = 2,
                            title = "প্রথম শুভেচ্ছা",
                            narration = "",
                            dialogue = "হ্যালো সারা! আজ আমরা কোন নতুন আবিষ্কার করব?",
                            speakerName = "জিকো",
                            emotion = EmotionType.JOY,
                            durationSec = 5.0,
                            backgroundTheme = BackgroundTheme.NEON_STUDIO,
                            accentColorHex = "#A855F7",
                            cameraMove = CameraMove.PAN_RIGHT,
                            transition = TransitionType.SLIDE_LEFT,
                            weatherEffect = WeatherEffect.SNOW,
                            sfxPreset = SfxPreset.SPARKLE,
                            sfxVolume = 0.45f,
                            voicePreset = VoicePreset.CHEERFUL_KID,
                            subtitleStyle = SubtitleStyle.KARAOKE_POP,
                            characters = listOf(robo.copy(action = CharacterAction.TALK), sara.copy(action = CharacterAction.IDLE))
                        ),
                        SceneSpec(
                            order = 3,
                            title = "সাফল্যের উৎসব",
                            narration = "",
                            dialogue = "চলো, সবার জন্য উজ্জ্বল ভবিষ্যৎ গড়ে তুলি!",
                            speakerName = "সারা",
                            emotion = EmotionType.EXCITED,
                            durationSec = 5.0,
                            backgroundTheme = BackgroundTheme.NIGHT_CITY,
                            accentColorHex = "#10B981",
                            cameraMove = CameraMove.ZOOM_OUT,
                            transition = TransitionType.WIPE,
                            weatherEffect = WeatherEffect.CONFETTI,
                            sfxPreset = SfxPreset.APPLAUSE,
                            sfxVolume = 0.55f,
                            voicePreset = VoicePreset.YOUTH,
                            subtitleStyle = SubtitleStyle.CINEMA_GLOW,
                            characters = listOf(robo.copy(action = CharacterAction.JUMP), sara.copy(action = CharacterAction.WAVE, emotion = EmotionType.EXCITED))
                        )
                    )
                )
            }
        )
    )
}
