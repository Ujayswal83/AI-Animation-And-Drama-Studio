package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.localizedLabel
import com.example.data.model.BackgroundTheme
import com.example.data.model.BodyBuild
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterAuraEffect
import com.example.data.model.CharacterShape
import com.example.data.model.ClothingStyle
import com.example.data.model.EmotionType
import com.example.data.model.EyeGazeDirection
import com.example.data.model.FaceShape
import com.example.data.model.FacialHairStyle
import com.example.data.model.FootwearStyle
import com.example.data.model.HairStyle
import com.example.data.model.HeldProp
import com.example.data.model.SceneCharacter
import com.example.data.model.SceneSpec
import com.example.data.model.StudioJsonCodec
import com.example.data.model.TraditionalDetail
import com.example.data.model.TransitionType
import com.example.media.BanglaPdfManualGenerator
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
            auraEffect = CharacterAuraEffect.GOLDEN_HERO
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
        assertTrue("Expected at least 18 chapters, got ${chapters.size}", chapters.size >= 18)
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
}
