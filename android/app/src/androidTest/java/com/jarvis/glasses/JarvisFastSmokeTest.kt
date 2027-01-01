package com.jarvis.glasses

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JarvisFastSmokeTest {
    @Test fun mainScreenAndCoreControlsRenderWithoutDownloadingModels() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("JARVIS")).check(matches(isDisplayed()))
            listOf(
                "Connecter", "Prendre une photo", "Lire le texte (OCR)",
                "Décrire les objets", "Commande vocale",
                "Télécharger Qwen (assistant local)", "Charger le modèle Qwen",
                "Demander à JARVIS", "Télécharger Whisper (voix hors ligne)",
                "Traduire"
            ).forEach { label ->
                onView(withText(label)).perform(scrollTo()).check(matches(isDisplayed()))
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
}
