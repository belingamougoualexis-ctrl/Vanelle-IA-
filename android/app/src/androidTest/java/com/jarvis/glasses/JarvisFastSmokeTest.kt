package com.jarvis.glasses

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JarvisFastSmokeTest {
    @Test fun mainScreenAndCoreControlsRenderWithoutDownloadingModels() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val root = activity.findViewById<ViewGroup>(android.R.id.content)
                val visibleText = collectTexts(root).toSet()
                val expected = listOf(
                    "JARVIS", "Connecter", "Prendre une photo",
                    "Lire le texte (OCR)", "Décrire les objets",
                    "Commande vocale", "Télécharger Qwen (assistant local)",
                    "Charger le modèle Qwen", "Demander à JARVIS",
                    "Télécharger Whisper (voix hors ligne)", "Traduire"
                )
                val missing = expected.filterNot { it in visibleText }
                assertTrue("Contrôles absents de l'interface : $missing. Textes trouvés : $visibleText", missing.isEmpty())
            }
        }
    }

    @Test fun voiceCommandRouterHandlesCommonHumanPhrases() {
        assertEquals(VoiceCommandRouter.Action.CAPTURE, VoiceCommandRouter.route("prends une photo"))
        assertEquals(VoiceCommandRouter.Action.OCR, VoiceCommandRouter.route("lis le texte devant moi"))
        assertEquals(VoiceCommandRouter.Action.DETECT, VoiceCommandRouter.route("décris les objets"))
        assertEquals(VoiceCommandRouter.Action.STATUS, VoiceCommandRouter.route("quel est l'état des lunettes"))
        assertEquals(VoiceCommandRouter.Action.HELP, VoiceCommandRouter.route("aide-moi"))
        assertEquals(VoiceCommandRouter.Action.STOP, VoiceCommandRouter.route("arrête"))
    }

    @Test fun offlineCapitalAnswersPreventKnownSmallModelHallucinations() {
        assertEquals(
            "La capitale du Cameroun est Yaoundé.",
            OfflineFactAnswers.answer("Quelle est la capitale du Cameroun ?")
        )
        assertEquals(
            "La capitale du Nigeria est Abuja.",
            OfflineFactAnswers.answer("What is the capital of Nigeria?")
        )
        assertEquals(
            "La capitale du Niger est Niamey.",
            OfflineFactAnswers.answer("Donne-moi la capitale du Niger.")
        )
        assertEquals(null, OfflineFactAnswers.answer("Raconte-moi une histoire."))
        assertEquals(null, OfflineFactAnswers.answer("Quelle est la capitale d'un pays imaginaire ?"))
    }

    private fun collectTexts(view: View): List<String> {
        val result = mutableListOf<String>()
        if (view is TextView) result += view.text?.toString().orEmpty()
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) result += collectTexts(view.getChildAt(index))
        }
        return result
    }
}
