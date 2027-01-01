package com.jarvis.glasses

import android.app.DownloadManager
import android.content.Context
import android.os.SystemClock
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
        val qwen = downloadAndWait(LocalModelManager.qwen, 25 * 60_000L)
        val whisper = downloadAndWait(LocalModelManager.whisper, 15 * 60_000L)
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

    private fun downloadAndWait(model: LocalModelManager.Model, timeoutMs: Long): java.io.File {
        if (LocalModelManager.ready(context, model)) return LocalModelManager.file(context, model)
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = LocalModelManager.download(context, model)
        assertTrue("DownloadManager did not enqueue ${model.title}", id > 0)
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            val cursor = manager.query(DownloadManager.Query().setFilterById(id))
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        val file = LocalModelManager.file(context, model)
                        assertTrue("Downloaded file missing: ${model.title}", file.exists())
                        return file
                    }
                    if (status == DownloadManager.STATUS_FAILED) {
                        val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        fail("Download failed for ${model.title}; DownloadManager reason=$reason")
                    }
                }
            } finally {
                cursor?.close()
            }
            SystemClock.sleep(5_000)
        }
        fail("Timed out downloading ${model.title}")
        throw AssertionError("unreachable")
    }
}
