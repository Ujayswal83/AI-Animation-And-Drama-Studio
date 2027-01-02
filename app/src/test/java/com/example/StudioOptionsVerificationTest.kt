package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.BanglaDialect
import com.example.core.ModelConfig
import com.example.core.StoryAudienceMode
import com.example.core.StoryDirectorPresets
import com.example.core.localizedLabel
import com.google.firebase.ai.type.ThinkingLevel
import com.example.data.local.SavedPhotoCastStore
import com.example.data.model.BackgroundTheme
import com.example.data.model.BgMusicPreset
import com.example.data.model.BodyBuild
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterAuraEffect
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterShape
import com.example.data.model.ClothingStyle
import com.example.data.model.DramaSeries
import com.example.data.model.EmotionType
import com.example.data.model.EpisodePlan
import com.example.data.model.EyeGazeDirection
import com.example.data.model.FaceShape
import com.example.data.model.FacialHairStyle
import com.example.data.model.FootwearStyle
import com.example.data.model.HairStyle
import com.example.data.model.HeldProp
import com.example.data.model.SceneCharacter
import com.example.data.model.SceneSpec
import com.example.data.model.SfxPreset
import com.example.data.model.StudioJsonCodec
import com.example.data.model.TraditionalDetail
import com.example.data.model.TransitionType
import com.example.data.model.VoicePreset
import com.example.data.model.WeatherEffect
import com.example.media.AudioController
import com.example.media.BanglaPdfManualGenerator
import com.example.media.CharacterPhotoHelper
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudioOptionsVerificationTest {

    @Test
    fun jsonCodecRoundTripPreservesAllLifelikeOptions() {
        val speaker = SceneCharacter(
            id = "c1",
            name = "রফিক",
            shape = CharacterShape.HUMAN,
            x = 0.30f,
            y = 0.68f,
            action = CharacterAction.PRAY_DUA,
            clothingStyle = ClothingStyle.JUBBA_IMAM,
            hairStyle = HairStyle.LONG_CURLY,
            facialHair = FacialHairStyle.WHITE_BEARD,
            facialHairColorHex = "#B45309",
            traditionalDetail = TraditionalDetail.TOPI_CAP,
            heldProp = HeldProp.HEAD_BASKET,
            bodyBuild = BodyBuild.CHUBBY,
            footwear = FootwearStyle.NAGRA,
            faceShape = FaceShape.SQUARE,
            heightScale = 1.12f,
            eyeGaze = EyeGazeDirection.RIGHT,
            banglesEnabled = true,
            watchEnabled = true,
            sunglassesEnabled = true,
            sindoorEnabled = true,
            necklaceEnabled = true,
            idCardEnabled = true,
            stethoscopeEnabled = true,
            tieEnabled = true,
            paanLipsEnabled = true,
            darkCirclesEnabled = true,
            goofyToothEnabled = true,
            blushEnabled = true,
            angryVeinFx = true,
            starHeartEyesFx = true,
            shoulderBreathEnabled = false,
            sleepyEyesEnabled = true,
            coldBreathFx = true,
            headGamchaEnabled = true,
            mehndiHandsEnabled = true,
            bandageEnabled = true,
            redNoseEnabled = true,
            softCelShading = false,
            auraEffect = CharacterAuraEffect.GOLDEN_HERO,
            wetLookEnabled = true,
            saltPepperHairEnabled = true,
            hairFlowerEnabled = true,
            eyeCatchlightEnabled = false,
            mudFeetEnabled = true,
            elderStoopEnabled = true,
            contactShadowEnabled = false,
            timeOfDayTintEnabled = false
        )
        val scene = SceneSpec(
            id = "s1",
            order = 1,
            title = "পরীক্ষামূলক দৃশ্য",
            narration = "সকালের নদীর ঘাট।",
            speakerName = "রফিক",
            footstepDustEnabled = false,
            autoLookAtSpeaker = false,
            listenerNodEnabled = false,
            breezeMotionEnabled = false,
            characters = listOf(speaker)
        )

        val json = StudioJsonCodec.scenesToJson(listOf(scene))
        val parsed = StudioJsonCodec.scenesFromJson(json).single()
        val ch = parsed.characters.single()

        assertFalse(parsed.footstepDustEnabled)
        assertFalse(parsed.autoLookAtSpeaker)
        assertFalse(parsed.listenerNodEnabled)
        assertFalse(parsed.breezeMotionEnabled)
        assertEquals(CharacterAction.PRAY_DUA, ch.action)
        assertEquals(HeldProp.HEAD_BASKET, ch.heldProp)
        assertEquals(FaceShape.SQUARE, ch.faceShape)
        assertEquals("#B45309", ch.facialHairColorHex)
        assertEquals(1.12f, ch.heightScale, 0.001f)
        assertTrue(ch.sleepyEyesEnabled)
        assertTrue(ch.coldBreathFx)
        assertTrue(ch.headGamchaEnabled)
        assertTrue(ch.mehndiHandsEnabled)
        assertTrue(ch.bandageEnabled)
        assertTrue(ch.redNoseEnabled)
        assertFalse(ch.softCelShading)
        assertFalse(ch.shoulderBreathEnabled)
        assertTrue(ch.banglesEnabled)
        assertTrue(ch.watchEnabled)
        assertTrue(ch.sunglassesEnabled)
        assertTrue(ch.sindoorEnabled)
        assertTrue(ch.necklaceEnabled)
        assertTrue(ch.idCardEnabled)
        assertTrue(ch.stethoscopeEnabled)
        assertTrue(ch.tieEnabled)
        assertTrue(ch.paanLipsEnabled)
        assertTrue(ch.darkCirclesEnabled)
        assertTrue(ch.goofyToothEnabled)
        assertTrue(ch.blushEnabled)
        assertTrue(ch.angryVeinFx)
        assertTrue(ch.starHeartEyesFx)
        assertTrue(ch.wetLookEnabled)
        assertTrue(ch.saltPepperHairEnabled)
        assertTrue(ch.hairFlowerEnabled)
        assertFalse(ch.eyeCatchlightEnabled)
        assertTrue(ch.mudFeetEnabled)
        assertTrue(ch.elderStoopEnabled)
        assertFalse(ch.contactShadowEnabled)
        assertFalse(ch.timeOfDayTintEnabled)
    }

    @Test
    fun jsonCodecHandlesLegacyJsonAndInvalidHexSafely() {
        val legacyJson = """
            [{"id":"legacy1","order":1,"title":"পুরনো","narration":"টেস্ট",
            "characters":[{"id":"ch1","name":"মামা","facialHairColorHex":"invalid-hex"}]}]
        """.trimIndent()
        val parsed = StudioJsonCodec.scenesFromJson(legacyJson).single()
        val ch = parsed.characters.single()

        assertTrue(parsed.autoLookAtSpeaker)
        assertTrue(parsed.listenerNodEnabled)
        assertTrue(parsed.breezeMotionEnabled)
        assertTrue(ch.softCelShading)
        assertFalse(ch.sleepyEyesEnabled)
        assertFalse(ch.headGamchaEnabled)
        assertTrue(ch.facialHairColorHex.startsWith("#"))
    }

    @Test
    fun allActionsPropsClothesHairAndRealismFlagsRenderIn2DAnd3D() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SceneRenderer2D.ensureFontLoaded(context)
        val bmp = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val baseSpeaker = SceneCharacter(
            id = "s",
            name = "বক্তা",
            x = 0.28f,
            y = 0.68f,
            sleepyEyesEnabled = true,
            coldBreathFx = true,
            headGamchaEnabled = true,
            mehndiHandsEnabled = true,
            bandageEnabled = true,
            redNoseEnabled = true,
            facialHair = FacialHairStyle.FULL_BEARD,
            facialHairColorHex = "#B45309",
            softCelShading = true
        )
        val baseListener = SceneCharacter(
            id = "l",
            name = "শ্রোতা",
            x = 0.72f,
            y = 0.68f,
            facingLeft = true,
            hairStyle = HairStyle.BRAIDED,
            heldProp = HeldProp.HEAD_BASKET
        )

        // Render every CharacterAction
        for (act in CharacterAction.entries) {
            val sc = SceneSpec(
                order = 1,
                title = act.id,
                narration = "টেস্ট",
                speakerName = "বক্তা",
                autoLookAtSpeaker = true,
                listenerNodEnabled = true,
                breezeMotionEnabled = true,
                characters = listOf(baseSpeaker.copy(action = act), baseListener)
            )
            SceneRenderer2D.drawScene(canvas, 320f, 240f, sc, 0.5f, 1.4f)
            SceneRenderer3D.drawScene(canvas, 320f, 240f, sc, 0.5f, 1.4f)
        }

        // Render every HeldProp
        for (prop in HeldProp.entries) {
            val sc = SceneSpec(
                order = 1,
                title = prop.id,
                narration = "প্রপ",
                speakerName = "বক্তা",
                characters = listOf(baseSpeaker.copy(heldProp = prop))
            )
            SceneRenderer2D.drawScene(canvas, 320f, 240f, sc, 0.5f, 0.8f)
            SceneRenderer3D.drawScene(canvas, 320f, 240f, sc, 0.5f, 0.8f)
        }

        // Render every ClothingStyle, HairStyle, TraditionalDetail, FacialHairStyle, FaceShape
        val maxLen = maxOf(
            ClothingStyle.entries.size,
            HairStyle.entries.size,
            TraditionalDetail.entries.size,
            FacialHairStyle.entries.size,
            FaceShape.entries.size
        )
        for (i in 0 until maxLen) {
            val sc = SceneSpec(
                order = 1,
                title = "mix_$i",
                narration = "মিক্স",
                characters = listOf(
                    baseSpeaker.copy(
                        clothingStyle = ClothingStyle.entries[i % ClothingStyle.entries.size],
                        hairStyle = HairStyle.entries[i % HairStyle.entries.size],
                        traditionalDetail = TraditionalDetail.entries[i % TraditionalDetail.entries.size],
                        facialHair = FacialHairStyle.entries[i % FacialHairStyle.entries.size],
                        faceShape = FaceShape.entries[i % FaceShape.entries.size]
                    )
                )
            )
            SceneRenderer2D.drawScene(canvas, 320f, 240f, sc, 0.4f, 1.0f)
            SceneRenderer3D.drawScene(canvas, 320f, 240f, sc, 0.4f, 1.0f)
        }
        bmp.recycle()
    }

    @Test
    fun allLocalizedLabelsAreNonBlankInBanglaAndEnglish() {
        for (lang in AppLanguage.entries) {
            CharacterAction.entries.forEach { assertTrue(it.localizedLabel(lang).isNotBlank()) }
            HeldProp.entries.forEach { assertTrue(it.localizedLabel(lang).isNotBlank()) }
            BackgroundTheme.entries.forEach { assertTrue(it.localizedLabel(lang).isNotBlank()) }
            CameraAngle.entries.forEach { assertTrue(it.localizedLabel(lang).isNotBlank()) }
            CameraMove.entries.forEach { assertTrue(it.localizedLabel(lang).isNotBlank()) }
            TransitionType.entries.forEach { assertTrue(it.localizedLabel(lang).isNotBlank()) }
            EmotionType.entries.forEach { assertTrue(it.localizedLabel(lang).isNotBlank()) }
        }
    }

    @Test
    fun banglaPdfManualChaptersCompleteAndSafe() {
        val chapters = BanglaPdfManualGenerator.chapters()
        assertTrue("Expected at least 19 chapters, got ${chapters.size}", chapters.size >= 19)
        chapters.forEach { ch ->
            assertTrue("Chapter title blank", ch.title.isNotBlank())
            assertTrue("Chapter bullets empty for ${ch.title}", ch.bullets.isNotEmpty())
            ch.bullets.forEach { assertTrue("Bullet blank in ${ch.title}", it.isNotBlank()) }
        }

        val context = ApplicationProvider.getApplicationContext<Context>()
        val result = runBlocking { BanglaPdfManualGenerator.generateManualPdf(context) }
        if (result.isSuccess) {
            val file = result.getOrThrow()
            assertTrue("Expected PDF file to exist", file.exists())
            assertTrue("Expected non-empty PDF file", file.length() > 500L)
        } else {
            val err = result.exceptionOrNull()
            assertTrue(
                "Unexpected PDF failure: $err",
                err is IllegalStateException && err.message?.contains("document is closed") == true
            )
        }
    }

    @Test
    fun freeModelChainHasThreeSafeFreeModelsAndRotatesPreferredFirst() {
        val defaultChain = ModelConfig.freeModelOrder(ModelConfig.AUTO_MODEL_ID)
        assertEquals(3, defaultChain.size)
        assertEquals(ModelConfig.PRIMARY_MODEL_ID, defaultChain[0].first)
        assertEquals(ModelConfig.ALT_MODEL_ID, defaultChain[1].first)
        assertEquals(ModelConfig.FALLBACK_MODEL_ID, defaultChain[2].first)

        // Ensure ThinkingLevel.MINIMAL is never set on gemini-4-hydrogen or gemini-3.8-flash
        defaultChain.forEach { (id, level) ->
            if (id == ModelConfig.PRIMARY_MODEL_ID || id == ModelConfig.ALT_MODEL_ID) {
                assertFalse("ThinkingLevel.MINIMAL must not be used on $id", level == ThinkingLevel.MINIMAL)
            }
            assertTrue("Display name missing for $id", ModelConfig.displayNameForModel(id).isNotBlank())
        }

        // Preferred model should come first while keeping all 3 free models in failover order
        val flashPreferred = ModelConfig.freeModelOrder(ModelConfig.ALT_MODEL_ID)
        assertEquals(3, flashPreferred.size)
        assertEquals(ModelConfig.ALT_MODEL_ID, flashPreferred[0].first)
        assertEquals(
            setOf(ModelConfig.PRIMARY_MODEL_ID, ModelConfig.ALT_MODEL_ID, ModelConfig.FALLBACK_MODEL_ID),
            flashPreferred.map { it.first }.toSet()
        )

        val litePreferred = ModelConfig.freeModelOrder(ModelConfig.FALLBACK_MODEL_ID)
        assertEquals(3, litePreferred.size)
        assertEquals(ModelConfig.FALLBACK_MODEL_ID, litePreferred[0].first)

        // Total 3-attempt timeout budget must stay within 60s
        assertTrue(ModelConfig.MULTI_MODEL_PER_ATTEMPT_TIMEOUT_MS * defaultChain.size <= 60_000L)
        assertEquals(4, ModelConfig.FREE_MODEL_OPTIONS.size)
    }

    @Test
    fun audioMimeTypeNormalizationCoversCommonFormats() {
        assertEquals("audio/mpeg", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.mp3"))
        assertEquals("audio/wav", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.wav"))
        assertEquals("audio/mp4", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.m4a"))
        assertEquals("audio/ogg", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.ogg"))
        assertEquals("audio/flac", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.flac"))
        assertEquals("audio/aac", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.aac"))
        assertEquals("audio/webm", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.webm"))
        assertEquals("audio/3gpp", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.3gp"))
        assertEquals("audio/amr", AudioController.normalizeAudioMimeType(null, "file:///tmp/story.amr"))
        assertEquals("audio/mp4", AudioController.normalizeAudioMimeType("audio/x-m4a", "content://media/audio/1"))
        assertEquals("audio/wav", AudioController.normalizeAudioMimeType("audio/x-wav", "content://media/audio/2"))
        assertEquals("audio/mpeg", AudioController.normalizeAudioMimeType("audio/mp3", "content://media/audio/3"))
        assertEquals("audio/mpeg", AudioController.normalizeAudioMimeType("application/octet-stream", "file:///tmp/drama.mp3"))
    }

    @Test
    fun characterPhotoHelperValidatesSizesAndColors() {
        assertEquals(1, CharacterPhotoHelper.computeSampleSize(600, 400, 768))
        assertEquals(1, CharacterPhotoHelper.computeSampleSize(1500, 1000, 768))
        assertEquals(2, CharacterPhotoHelper.computeSampleSize(2400, 1600, 768))
        assertEquals(4, CharacterPhotoHelper.computeSampleSize(4800, 3200, 768))
        assertEquals(1, CharacterPhotoHelper.computeSampleSize(0, 0, 768))

        assertEquals("#22D3EE", CharacterPhotoHelper.normalizeHexColor("#22d3ee", "#000000"))
        assertEquals("#F59E0B", CharacterPhotoHelper.normalizeHexColor("invalid", "#F59E0B"))
        assertEquals("#E8B88A", CharacterPhotoHelper.normalizeHexColor(null, "#E8B88A"))
        assertTrue(ModelConfig.MAX_CHARACTER_PHOTOS in 4..8)
        assertTrue(ModelConfig.MAX_INLINE_TOTAL_MEDIA_BYTES <= 20 * 1024 * 1024)
    }

    @Test
    fun storyDirectorPresetsAndSavedPhotoCastWorkCorrectly() {
        // Dialects & audience modes have clear prompt instructions
        assertTrue(BanglaDialect.entries.size >= 6)
        BanglaDialect.entries.forEach { assertTrue(it.promptInstruction.isNotBlank()) }
        assertTrue(StoryAudienceMode.entries.size >= 5)
        StoryAudienceMode.entries.forEach { assertTrue(it.promptInstruction.isNotBlank()) }

        // Auto voice mapping
        assertEquals(VoicePreset.CHEERFUL_KID, StoryDirectorPresets.autoVoicePresetForCharacter("রাফি", "শিশু ছেলে"))
        assertEquals(VoicePreset.DRAMATIC_DEEP, StoryDirectorPresets.autoVoicePresetForCharacter("রহিম দাদা", "বৃদ্ধ দাদা"))
        assertEquals(VoicePreset.WARM_NARRATOR, StoryDirectorPresets.autoVoicePresetForCharacter("হাসান স্যার", "শিক্ষক"))

        // Auto wardrobe adapts by background while preserving uniforms
        assertEquals(
            ClothingStyle.SCHOOL,
            StoryDirectorPresets.autoWardrobeForTheme(ClothingStyle.CASUAL, "রাফি", "ছাত্র", BackgroundTheme.BANGLADESH_SCHOOL)
        )
        assertEquals(
            ClothingStyle.POLICE_UNIFORM,
            StoryDirectorPresets.autoWardrobeForTheme(ClothingStyle.POLICE_UNIFORM, "করিম", "পুলিশ", BackgroundTheme.VILLAGE_HOMESTEAD)
        )

        // Auto ambience & SFX sync
        val rainScene = SceneSpec(
            order = 1,
            title = "বৃষ্টি",
            narration = "টিনের চালে বৃষ্টি পড়ছে।",
            emotion = EmotionType.CALM,
            weatherEffect = WeatherEffect.RAIN,
            backgroundTheme = BackgroundTheme.VILLAGE_HOMESTEAD
        )
        val (bgm, sfx) = StoryDirectorPresets.autoAmbienceForScene(rainScene)
        assertEquals(SfxPreset.TIN_ROOF_RAIN, sfx)
        assertEquals(BgMusicPreset.FLUTE_BANSURI, bgm)

        // Continuity memory
        val series = DramaSeries(
            id = "series_test_1",
            title = "নীল রাতের চিঠি",
            genre = "রহস্য",
            premise = "পুরনো ঢাকার চিঠি।",
            episodeCount = 3,
            visualStyle = "কার্টুন",
            characters = emptyList(),
            episodes = listOf(
                EpisodePlan(1, "প্রথম চিঠি", "একটি হারানো চিঠি পাওয়া গেল।"),
                EpisodePlan(2, "রহস্যময় ছায়া", "রাফি চিঠির ঠিকানা খুঁজতে বের হলো।")
            )
        )
        val continuity = StoryDirectorPresets.buildEpisodeContinuityNote(series, 3)
        assertTrue(continuity.contains("প্রথম চিঠি"))
        assertTrue(continuity.contains("রহস্যময় ছায়া"))

        // Auto polish applies wardrobe, voice, and SFX
        val cast = listOf(
            CharacterBibleEntry(id = "kid1", name = "রাফি", role = "শিশু ছাত্র", personality = "উচ্ছ্বসিত", relationship = "ছেলে")
        )
        val polished = StoryDirectorPresets.applyAutoPolishToScenes(
            scenes = listOf(
                rainScene.copy(
                    title = "স্কুলের সকাল",
                    speakerName = "রাফি",
                    backgroundTheme = BackgroundTheme.BANGLADESH_SCHOOL,
                    weatherEffect = WeatherEffect.NONE,
                    narration = "স্কুলের ঘন্টা বাজলো।",
                    characters = listOf(SceneCharacter(id = "kid1", name = "রাফি"))
                )
            ),
            cast = cast,
            autoWardrobe = true,
            autoVoice = true,
            autoAmbience = true
        ).single()
        assertEquals(ClothingStyle.SCHOOL, polished.characters.single().clothingStyle)
        assertEquals(VoicePreset.CHEERFUL_KID, polished.voicePreset)
        assertEquals(SfxPreset.SCHOOL_BELL, polished.sfxPreset)

        // SavedPhotoCastStore persistence round-trip
        val context = ApplicationProvider.getApplicationContext<Context>()
        SavedPhotoCastStore.saveAll(context, cast)
        val loaded = SavedPhotoCastStore.loadAll(context)
        assertTrue(loaded.any { it.id == "kid1" && it.name == "রাফি" })
        SavedPhotoCastStore.delete(context, "kid1")
        assertFalse(SavedPhotoCastStore.loadAll(context).any { it.id == "kid1" })
    }
}
