package com.jarvis.glasses

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class JarvisAcceptanceSuite {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun fullInterfaceLaunchAndVisibleControls() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("JARVIS")).check(matches(isDisplayed()))
            listOf("Connecter", "Prendre une photo", "Lire le texte (OCR)",
                "Décrire les objets", "Commande vocale",
                "Télécharger Qwen (assistant local)", "Demander à JARVIS",
                "Télécharger Whisper (voix hors ligne)", "Traduire").forEach { label ->
                onView(withText(label)).perform(scrollTo()).check(matches(isDisplayed()))
            }
        }
    }

    @Test fun qwenAnswersAtLeastThirtyDifferentConversationQuestions() {
        android.util.Log.i("JARVIS_PROGRESS", "QWEN: vérification du fichier local et démarrage du téléchargement si nécessaire")
        downloadAndWait(LocalModelManager.qwen, 35)
        android.util.Log.i("JARVIS_PROGRESS", "QWEN: téléchargement terminé, chargement du moteur natif")
        val ai = LocalAiModels(context)
        try {
            assertTrue("Qwen native loading failed", ai.loadAssistant())
            val cases = listOf(
                "Combien font 2 + 2 ?" to listOf("4", "quatre"),
                "Combien font 7 fois 8 ?" to listOf("56", "cinquante-six"),
                "Combien font 144 divisé par 12 ?" to listOf("12", "douze"),
                "Quel est le contraire de chaud ?" to listOf("froid"),
                "Donne le pluriel de cheval en français." to listOf("chevaux"),
                "Quelle est la capitale du Cameroun ?" to listOf("yaoundé"),
                "Quelle est la capitale du Japon ?" to listOf("tokyo"),
                "Quelle planète est surnommée la planète rouge ?" to listOf("mars"),
                "Quel gaz les plantes absorbent-elles principalement pour la photosynthèse ?" to listOf("dioxyde", "co2", "carbone"),
                "À quelle température l'eau bout-elle au niveau de la mer en degrés Celsius ?" to listOf("100", "cent"),
                "Combien de côtés possède un hexagone ?" to listOf("6", "six"),
                "Quel océan se trouve entre l'Afrique et l'Australie ?" to listOf("indien"),
                "Qui a écrit Les Misérables ?" to listOf("victor hugo"),
                "Quelle est la monnaie utilisée au Japon ?" to listOf("yen"),
                "Combien de minutes y a-t-il dans deux heures ?" to listOf("120", "cent vingt"),
                "Explique en une phrase ce qu'est la gravité." to listOf("attraction", "attire", "gravitation"),
                "Donne deux sources d'énergie renouvelable." to listOf("solaire", "éolien", "vent", "hydraul"),
                "Pourquoi faut-il boire de l'eau ?" to listOf("hydrat", "eau"),
                "Traduis 'Good morning' en français." to listOf("bonjour"),
                "Traduis 'Thank you' en français." to listOf("merci"),
                "Résume : Le soleil fournit de la lumière et de la chaleur à la Terre." to listOf("soleil", "lumière", "chaleur"),
                "Donne un synonyme de rapide." to listOf("vite", "prompt", "rapide"),
                "Quelle est la première lettre de l'alphabet grec ?" to listOf("alpha"),
                "Combien font 15 + 27 ?" to listOf("42", "quarante-deux"),
                "Quel organe pompe le sang dans le corps humain ?" to listOf("cœur", "coeur"),
                "Quel est le plus grand mammifère connu ?" to listOf("baleine"),
                "Pourquoi le ciel paraît-il bleu en journée ?" to listOf("diffusion", "lumière"),
                "Cite les trois états classiques de la matière." to listOf("solide", "liquide", "gaz"),
                "Quel continent abrite le désert du Sahara ?" to listOf("afrique"),
                "Si tous les chats sont des animaux et Minou est un chat, Minou est-il un animal ?" to listOf("oui", "animal")
            )
            assertTrue("At least 30 cases required", cases.size >= 30)
            val failures = mutableListOf<String>()
            android.util.Log.i("JARVIS_PROGRESS", "QWEN: démarrage de ${cases.size} questions conversationnelles")
            cases.forEachIndexed { index, (question, expectedAny) ->
                android.util.Log.i("JARVIS_PROGRESS", "QWEN QUESTION ${index + 1}/${cases.size}: $question")
                val answer = ai.ask("Réponds en français, clairement et sans inventer : $question")
                val normalized = answer.lowercase()
                android.util.Log.i("JARVIS_PROGRESS", "QWEN RÉPONSE ${index + 1}/${cases.size}: ${answer.take(180)}")
                if (answer.isBlank() || answer.length > 5000 ||
                    listOf("exception", "fatal error", "native crash").any { normalized.contains(it) } ||
                    expectedAny.none { normalized.contains(it) }) {
                    failures += "Q" + (index + 1) + ": attendu un indice parmi " + expectedAny + " ; réponse=" + answer.take(240)
                }
            }
            assertTrue("Échecs conversationnels :\n" + failures.joinToString("\n"), failures.isEmpty())
        } finally { ai.close() }
    }

    @Test fun fortyTranslationsAcrossTenLanguages() {
        val expected = mapOf(
            "en" to mapOf("Bonjour" to listOf("hello", "good morning"), "Merci" to listOf("thank")),
            "es" to mapOf("Bonjour" to listOf("hola", "buenos días"), "Merci" to listOf("gracias")),
            "de" to mapOf("Bonjour" to listOf("hallo", "guten tag"), "Merci" to listOf("danke")),
            "it" to mapOf("Bonjour" to listOf("ciao", "buongiorno"), "Merci" to listOf("grazie")),
            "pt" to mapOf("Bonjour" to listOf("olá", "ola"), "Merci" to listOf("obrigad", "agradeç")),
            "nl" to mapOf("Bonjour" to listOf("hallo", "goedendag"), "Merci" to listOf("bedankt", "dank")),
            "ru" to mapOf("Bonjour" to listOf("привет", "здравствуйте"), "Merci" to listOf("спасибо")),
            "ja" to mapOf("Bonjour" to listOf("こんにちは"), "Merci" to listOf("ありがとう")),
            "zh" to mapOf("Bonjour" to listOf("你好"), "Merci" to listOf("谢谢")),
            "ar" to mapOf("Bonjour" to listOf("مرحبا", "أهلا"), "Merci" to listOf("شكرا", "شكرًا"))
        )
        val failures = mutableListOf<String>()
        var count = 0
        android.util.Log.i("JARVIS_PROGRESS", "TRADUCTION: démarrage de 40 opérations sur ${expected.size} langues")
        for ((language, phraseMap) in expected) {
            android.util.Log.i("JARVIS_PROGRESS", "TRADUCTION: langue $language")
            for ((phrase, expectedTerms) in phraseMap) {
                android.util.Log.i("JARVIS_PROGRESS", "TRADUCTION $count/40: fr->$language, phrase=$phrase")
                val forward = translateAndWait(phrase, "fr", language)
                count++
                if (forward.isBlank() || expectedTerms.none { forward.lowercase().contains(it) }) {
                    failures += "fr->$language '$phrase': expected $expectedTerms, got '$forward'"
                }
                android.util.Log.i("JARVIS_PROGRESS", "TRADUCTION $count/40: retour $language->fr")
                val backward = translateAndWait(forward, language, "fr")
                count++
                val frenchTerms = if (phrase == "Bonjour") {
                    // ML Kit may choose a natural French greeting rather than the literal
                    // "bonjour" (for example "salut" or "bonne après-midi").
                    listOf("bonjour", "salut", "coucou", "salutations", "bonne journée",
                        "bonne après-midi", "bon après-midi", "salut là-bas")
                } else {
                    listOf("merci", "je te remercie", "je vous remercie")
                }
                val normalizedBackward = backward.trim().lowercase()
                if (normalizedBackward.isBlank() ||
                    frenchTerms.none { normalizedBackward.contains(it) }) {
                    failures += "$language->fr '$forward': expected one of $frenchTerms, got '$backward'"
                }
            }
        }
        assertEquals("Exactly 40 translation operations required", 40, count)
        assertTrue("Translation failures: " + failures.joinToString("; "), failures.isEmpty())
    }

    @Test fun objectDetectionAndOcrProcessBitmapInputs() {
        android.util.Log.i("JARVIS_PROGRESS", "VISION: démarrage OCR puis détection d'objets")
        val vision = VisionService()
        val bitmap = Bitmap.createBitmap(1200, 700, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK; textSize = 110f; typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            canvas.drawText("JARVIS TEST 123", 45f, 300f, paint)
            val ocr = com.google.android.gms.tasks.Tasks.await(vision.readText(bitmap), 90, TimeUnit.SECONDS)
            assertTrue("OCR did not find JARVIS: $ocr", ocr.contains("JARVIS", true))
            android.util.Log.i("JARVIS_PROGRESS", "VISION: OCR réussi, lancement de la détection d'objets")
            val detected = com.google.android.gms.tasks.Tasks.await(vision.describeObjects(bitmap), 90, TimeUnit.SECONDS)
            assertNotNull("Object detector returned null", detected)
            assertTrue("Object detection pipeline returned empty result", detected.isNotBlank())
        } finally { vision.close(); bitmap.recycle() }
    }

    private fun translateAndWait(text: String, source: String, target: String): String {
        val latch = CountDownLatch(1)
        var result = ""
        var error = ""
        OfflineTranslationService().translate(text, source, target,
            onReady = {},
            onSuccess = { result = it; latch.countDown() },
            onError = { error = it; latch.countDown() })
        assertTrue("Timeout translating $source->$target '$text'", latch.await(12, TimeUnit.MINUTES))
        assertTrue("Translation $source->$target failed: $error", error.isBlank())
        return result
    }

    private fun downloadAndWait(model: LocalModelManager.Model, timeoutMinutes: Long) {
        if (LocalModelManager.ready(context, model)) return
        val id = LocalModelManager.download(context, model)
        assertTrue("Could not enqueue " + model.title, id > 0)
        android.util.Log.i("JARVIS_PROGRESS", "TÉLÉCHARGEMENT ${model.title}: tâche=$id, taille attendue=${model.expectedBytes} octets")
        val manager = context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
        val deadline = android.os.SystemClock.elapsedRealtime() + TimeUnit.MINUTES.toMillis(timeoutMinutes)
        while (android.os.SystemClock.elapsedRealtime() < deadline) {
            val cursor = manager.query(android.app.DownloadManager.Query().setFilterById(id))
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_STATUS))
                    val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val percent = if (total > 0) downloaded * 100 / total else -1
                    android.util.Log.i("JARVIS_PROGRESS", "TÉLÉCHARGEMENT ${model.title}: $downloaded/$total octets (${percent}%), statut=$status")
                    when (status) {
                        android.app.DownloadManager.STATUS_SUCCESSFUL -> {
                            assertTrue(LocalModelManager.ready(context, model)); return
                        }
                        android.app.DownloadManager.STATUS_FAILED -> {
                            val reason = cursor.getInt(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_REASON))
                            android.util.Log.e("JARVIS_PROGRESS", "ÉCHEC téléchargement ${model.title}: raison DownloadManager=$reason")
                            fail("Download " + model.title + " failed, reason=" + reason)
                        }
                    }
                }
            } finally { cursor?.close() }
            android.os.SystemClock.sleep(3000)
        }
        android.util.Log.e("JARVIS_PROGRESS", "BLOCAGE: délai dépassé pour ${model.title}; vérifier réseau, URL, espace disque et DownloadManager")
        fail("Timed out downloading " + model.title)
    }
}
