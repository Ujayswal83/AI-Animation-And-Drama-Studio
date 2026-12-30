package com.example

import com.example.data.ai.StreamingStoryboardParser
import com.example.data.model.BackgroundTheme
import com.example.data.model.SceneSpec
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StreamingStoryboardParserTest {

    private fun simpleSceneParser(obj: JSONObject, order: Int): SceneSpec = SceneSpec(
        order = order,
        title = obj.optString("title", "দৃশ্য $order"),
        narration = obj.optString("narration", ""),
        durationSec = obj.optDouble("durationSec", 5.0),
        backgroundTheme = BackgroundTheme.fromId(obj.optString("backgroundTheme", "night_city"))
    )

    @Test
    fun extractsCompletedSceneWhileNextSceneIsIncomplete() {
        val partialJson = """
            {"title":"রাতের তারা","summary":"দুই বন্ধুর অভিযান শুরু।","scenes":[
            {"title":"শহরের ছাদ","narration":"আরিফ বললো: \"ওই দেখো তারা!\"","durationSec":5.0,"backgroundTheme":"night_city"},
            {"title":"নতুন সূত্র","narration":"নাবিলা হেসে
        """.trimIndent()

        val snap = StreamingStoryboardParser.extractPartialStoryboard(partialJson, ::simpleSceneParser)

        assertEquals("রাতের তারা", snap.partialTitle)
        assertEquals("দুই বন্ধুর অভিযান শুরু।", snap.partialSummary)
        assertEquals(1, snap.scenes.size)
        assertEquals("শহরের ছাদ", snap.scenes[0].title)
        assertEquals("আরিফ বললো: \"ওই দেখো তারা!\"", snap.scenes[0].narration)
        assertEquals(BackgroundTheme.NIGHT_CITY, snap.scenes[0].backgroundTheme)
    }

    @Test
    fun extractsMultipleScenesIncludingNestedCharactersObjects() {
        val partialJson = """
            {"title":"জাদুর বন","summary":"এক অদ্ভুত রাতের গল্প।","scenes":[
            {"title":"প্রবেশ","narration":"বন খুব শান্ত।","characters":[{"name":"আরিফ","shape":"human"}]},
            {"title":"আলোর পথ","narration":"জোনাকি জ্বলছে।","characters":[{"name":"নাবিলা","shape":"human"}]}
            ]}
        """.trimIndent()

        val snap = StreamingStoryboardParser.extractPartialStoryboard(partialJson, ::simpleSceneParser)

        assertEquals(2, snap.scenes.size)
        assertEquals("প্রবেশ", snap.scenes[0].title)
        assertEquals("আলোর পথ", snap.scenes[1].title)
    }

    @Test
    fun handlesEmptyOrHeaderOnlyStreamSafely() {
        assertTrue(StreamingStoryboardParser.extractPartialStoryboard("", ::simpleSceneParser).scenes.isEmpty())
        val early = StreamingStoryboardParser.extractPartialStoryboard("{\"title\":\"অসম্পূর্ণ", ::simpleSceneParser)
        assertEquals("", early.partialTitle)
        assertTrue(early.scenes.isEmpty())
    }
}
