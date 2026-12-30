package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StudioDatabase
import com.example.data.model.CinemaFilter
import com.example.data.model.SceneSpec
import com.example.data.model.StarterTemplates
import com.example.media.AudioController
import com.example.media.VideoExporter
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.renderer.SceneRenderer3D
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrashDiagTest {

    @Test
    fun testRoomMigrationV2ToV3() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("anime_studio.db")
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.execSQL(
            """CREATE TABLE IF NOT EXISTS `projects` (
                `id` TEXT NOT NULL, `title` TEXT NOT NULL, `mode` TEXT NOT NULL,
                `visualMode` TEXT NOT NULL, `style` TEXT NOT NULL, `language` TEXT NOT NULL,
                `aspectRatio` TEXT NOT NULL, `totalDurationSec` INTEGER NOT NULL,
                `prompt` TEXT NOT NULL, `audioUri` TEXT, `audioDurationSec` REAL NOT NULL,
                `bgMusicPreset` TEXT NOT NULL, `bgMusicCustomUri` TEXT,
                `bgMusicVolume` REAL NOT NULL, `voiceVolume` REAL NOT NULL,
                `subtitleSizeSp` REAL NOT NULL, `seriesId` TEXT, `episodeNumber` INTEGER,
                `summary` TEXT NOT NULL, `scenesJson` TEXT NOT NULL,
                `timelineJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"""
        )
        raw.execSQL(
            """CREATE TABLE IF NOT EXISTS `drama_series` (
                `id` TEXT NOT NULL, `title` TEXT NOT NULL, `genre` TEXT NOT NULL,
                `premise` TEXT NOT NULL, `episodeCount` INTEGER NOT NULL,
                `visualStyle` TEXT NOT NULL, `charactersJson` TEXT NOT NULL,
                `episodesPlanJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"""
        )
        raw.execSQL(
            """CREATE TABLE IF NOT EXISTS `tts_cache` (
                `cacheKey` TEXT NOT NULL, `audioPath` TEXT NOT NULL,
                `durationMs` INTEGER NOT NULL, `source` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))"""
        )
        raw.execSQL("INSERT INTO projects (id, title, mode, visualMode, style, language, aspectRatio, totalDurationSec, prompt, audioUri, audioDurationSec, bgMusicPreset, bgMusicCustomUri, bgMusicVolume, voiceVolume, subtitleSizeSp, seriesId, episodeNumber, summary, scenesJson, timelineJson, createdAt, updatedAt) VALUES ('p1','Test','PROMPT','MODE_2D','কার্টুন','বাংলা','16:9',10,'prompt',NULL,0.0,'calm',NULL,0.25,1.0,18.0,NULL,NULL,'sum','[]','',1,1)")
        raw.version = 2
        raw.close()

        val roomDb = StudioDatabase.getInstance(context)
        val loaded = runBlocking { roomDb.studioDao().getProjectById("p1") }
        assertNotNull("Expected migrated project p1", loaded)
        assertEquals("normal", loaded?.cinemaFilter)
        assertEquals(false, loaded?.cinemaLetterbox)
        roomDb.close()
    }

    @Test
    fun testRoomMigrationV1ToV3() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "mig_v1_test.db"
        val dbFile = context.getDatabasePath(name)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.execSQL(
            """CREATE TABLE IF NOT EXISTS `projects` (
                `id` TEXT NOT NULL, `title` TEXT NOT NULL, `mode` TEXT NOT NULL,
                `visualMode` TEXT NOT NULL, `style` TEXT NOT NULL, `language` TEXT NOT NULL,
                `aspectRatio` TEXT NOT NULL, `totalDurationSec` INTEGER NOT NULL,
                `prompt` TEXT NOT NULL, `audioUri` TEXT, `audioDurationSec` REAL NOT NULL,
                `bgMusicPreset` TEXT NOT NULL, `bgMusicCustomUri` TEXT,
                `bgMusicVolume` REAL NOT NULL, `voiceVolume` REAL NOT NULL,
                `subtitleSizeSp` REAL NOT NULL, `seriesId` TEXT, `episodeNumber` INTEGER,
                `summary` TEXT NOT NULL, `scenesJson` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"""
        )
        raw.execSQL(
            """CREATE TABLE IF NOT EXISTS `drama_series` (
                `id` TEXT NOT NULL, `title` TEXT NOT NULL, `genre` TEXT NOT NULL,
                `premise` TEXT NOT NULL, `episodeCount` INTEGER NOT NULL,
                `visualStyle` TEXT NOT NULL, `charactersJson` TEXT NOT NULL,
                `episodesPlanJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"""
        )
        raw.execSQL(
            """CREATE TABLE IF NOT EXISTS `tts_cache` (
                `cacheKey` TEXT NOT NULL, `audioPath` TEXT NOT NULL,
                `durationMs` INTEGER NOT NULL, `source` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))"""
        )
        raw.version = 1
        raw.close()

        val db = androidx.room.Room.databaseBuilder(context, StudioDatabase::class.java, name)
            .addMigrations(
                object : androidx.room.migration.Migration(1, 2) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE projects ADD COLUMN timelineJson TEXT NOT NULL DEFAULT ''")
                    }
                },
                object : androidx.room.migration.Migration(2, 3) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE projects ADD COLUMN cinemaFilter TEXT NOT NULL DEFAULT 'normal'")
                        db.execSQL("ALTER TABLE projects ADD COLUMN cinemaLetterbox INTEGER NOT NULL DEFAULT 0")
                    }
                }
            )
            .build()
        val all = runBlocking { db.studioDao().getProjectById("none") }
        assertTrue(all == null)
        db.close()
    }

    @Test
    fun testRenderersAndPostProcess() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SceneRenderer2D.ensureFontLoaded(context)
        val bmp = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val scene = StarterTemplates.all.first().builder().scenes.first()
        for (filter in CinemaFilter.entries) {
            SceneRenderer2D.drawWithCinemaPostProcess(canvas, 320f, 180f, filter, letterbox = true) {
                SceneRenderer2D.drawScene(canvas, 320f, 180f, scene, 0.5f, 1.2f)
            }
            SceneRenderer2D.drawWithCinemaPostProcess(canvas, 320f, 180f, filter, letterbox = false) {
                SceneRenderer3D.drawScene(canvas, 320f, 180f, scene, 0.5f, 1.2f)
            }
        }
        // Test narrow portrait canvas (e.g. TimelineEditorScreen 9:16 mini preview) & all filters
        val portraitBmp = Bitmap.createBitmap(160, 284, Bitmap.Config.ARGB_8888)
        val portraitCanvas = Canvas(portraitBmp)
        SceneRenderer2D.drawWithCinemaPostProcess(portraitCanvas, 160f, 284f, CinemaFilter.NOIR_BW, letterbox = true) {
            SceneRenderer2D.drawScene(portraitCanvas, 160f, 284f, scene, 0.5f, 1.2f, showSubtitle = true, subtitleSizeSp = Float.NaN, density = 2.0f)
        }
        SceneRenderer3D.drawScene(portraitCanvas, 160f, 284f, scene, 0.5f, 1.2f, showSubtitle = true, subtitleSizeSp = 24f, density = 2.5f)
        portraitBmp.recycle()

        // Test edge cases: zero / tiny dimensions
        SceneRenderer2D.drawWithCinemaPostProcess(canvas, 0f, 0f, CinemaFilter.NOIR_BW, true) {}
        SceneRenderer2D.drawTitleIntroCard(canvas, 0f, 0f, "বাংলা নাটক", "উপশিরোনাম", 0.5f)
        SceneRenderer2D.drawOutroCreditsCard(canvas, 0f, 0f, "বাংলা নাটক", "পরিচালক", 0.5f)
        SceneRenderer2D.drawTitleIntroCard(canvas, 320f, 180f, "বাংলা নাটক", "উপশিরোনাম", 0.5f)
        SceneRenderer2D.drawOutroCreditsCard(canvas, 320f, 180f, "বাংলা নাটক", "পরিচালক", 0.5f)
        bmp.recycle()
    }

    @Test
    fun testLaunchMainActivity() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())
        controller.pause().stop().destroy()
    }
}
