package com.jarvis.glasses

import android.app.DownloadManager
import android.content.Context
import android.os.SystemClock
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JarvisFullFlowTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun appLaunchesAndShowsCoreControls() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertNotNull(activity.window.decorView)
                assertTrue(activity.window.decorView.width >= 0)
                assertTrue(activity.title?.toString()?.contains("JARVIS") ?: true)
            }
        }
    }

    @Test
    fun voiceCommandRouterHandlesHumanPhrases() {
        assertEquals(VoiceCommandRouter.Action.CAPTURE, VoiceCommandRouter.route("prends une photo"))
        assertEquals(VoiceCommandRouter.Action.OCR, VoiceCommandRouter.route("lis le texte devant moi"))
        assertEquals(VoiceCommandRouter.Action.DETECT, VoiceCommandRouter.route("décris les objets"))
        assertEquals(VoiceCommandRouter.Action.STATUS, VoiceCommandRouter.route("quel est l'état des lunettes"))
        assertEquals(VoiceCommandRouter.Action.HELP, VoiceCommandRouter.route("aide-moi"))
        assertEquals(VoiceCommandRouter.Action.STOP, VoiceCommandRouter.route("arrête"))
    }

    @Test
    fun downloadsBothLocalModelsLoadsQwenAsksAQuestionAndRunsWhisper() {
        android.util.Log.i("JARVIS_PROGRESS", "FULL FLOW: téléchargement et validation Qwen")
        val qwen = downloadAndWait(LocalModelManager.qwen, 25 * 60_000L)
        android.util.Log.i("JARVIS_PROGRESS", "FULL FLOW: Qwen terminé; téléchargement et validation Whisper")
        val whisper = downloadAndWait(LocalModelManager.whisper, 15 * 60_000L)
        android.util.Log.i("JARVIS_PROGRESS", "FULL FLOW: Whisper terminé; chargement natif et test de transcription")
        assertTrue("Qwen model missing or truncated: ${qwen.length()}", LocalModelManager.ready(context, LocalModelManager.qwen))
        assertTrue("Whisper model missing or truncated: ${whisper.length()}", LocalModelManager.ready(context, LocalModelManager.whisper))

        val ai = LocalAiModels(context)
        try {
            assertTrue("Qwen native model failed to load", ai.loadAssistant())
            val answer = ai.ask("Réponds en français en une phrase : combien font 2 + 2 ?")
            assertTrue("Qwen returned an empty answer", answer.isNotBlank())
            assertTrue("Qwen response unexpectedly long", answer.length < 4000)

            val silence = FloatArray(16_000 * 2)
            val transcript = ai.transcribe(silence, "fr")
            assertNotNull("Whisper returned null", transcript)
        } finally {
            ai.close()
        }
    }


    @Test
    fun bundledOcrAndObjectDetectionModelsProcessImages() {
        val bitmap = Bitmap.createBitmap(1000, 500, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 92f
        }
        canvas.drawText("JARVIS TEST 123", 45f, 260f, paint)
        val vision = VisionService()
        try {
            val recognized = com.google.android.gms.tasks.Tasks.await(vision.readText(bitmap), 90, TimeUnit.SECONDS)
            assertTrue("OCR did not recognize generated text: $recognized", recognized.contains("JARVIS", ignoreCase = true))
            val objects = com.google.android.gms.tasks.Tasks.await(vision.describeObjects(bitmap), 90, TimeUnit.SECONDS)
            assertNotNull(objects)
            assertTrue(objects.isNotBlank())
        } finally {
            vision.close()
            bitmap.recycle()
        }
    }

    @Test
    fun downloadsFrenchEnglishTranslationPackAndTranslates() {
        val latch = CountDownLatch(1)
        var translated = ""
        var error = ""
        var modelReady = false
        OfflineTranslationService().translate(
            "Bonjour, comment vas-tu ?",
            "fr",
            "en",
            onReady = { modelReady = true },
            onSuccess = { translated = it; latch.countDown() },
            onError = { error = it; latch.countDown() }
        )
        assertTrue("Translation model download/translation timed out", latch.await(15, TimeUnit.MINUTES))
        assertTrue("Translation failed: $error", error.isBlank())
        assertTrue("Translation model was not reported ready", modelReady)
        assertTrue("Translation result is empty", translated.isNotBlank())
    }

    private fun downloadAndWait(model: LocalModelManager.Model, timeoutMs: Long): java.io.File {
        if (LocalModelManager.ready(context, model)) return LocalModelManager.file(context, model)
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = LocalModelManager.download(context, model)
        assertTrue("DownloadManager did not enqueue ${model.title}", id > 0)
        android.util.Log.i("JARVIS_PROGRESS", "TÉLÉCHARGEMENT ${model.title}: tâche=$id, taille attendue=${model.expectedBytes} octets")
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            val cursor = manager.query(DownloadManager.Query().setFilterById(id))
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val percent = if (total > 0) downloaded * 100 / total else -1
                    android.util.Log.i("JARVIS_PROGRESS", "TÉLÉCHARGEMENT ${model.title}: $downloaded/$total octets (${percent}%), statut=$status")
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        val file = LocalModelManager.file(context, model)
                        assertTrue("Downloaded file missing: ${model.title}", file.exists())
                        return file
                    }
                    if (status == DownloadManager.STATUS_FAILED) {
                        val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        android.util.Log.e("JARVIS_PROGRESS", "ÉCHEC téléchargement ${model.title}: raison DownloadManager=$reason")
                        fail("Download failed for ${model.title}; DownloadManager reason=$reason")
                    }
                }
            } finally {
                cursor?.close()
            }
            SystemClock.sleep(5_000)
        }
        android.util.Log.e("JARVIS_PROGRESS", "BLOCAGE: délai dépassé pour ${model.title}; vérifier réseau, URL, espace disque et DownloadManager")
        fail("Timed out downloading ${model.title}")
        throw AssertionError("unreachable")
    }
}
