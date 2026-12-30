package ai.vanilla.assistant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class OfflineAssistantTest {
 @Test fun blankPromptAsksForQuestion(){assertEquals("Écris une question pour commencer.",OfflineAssistant.answer("  "))}
 @Test fun unknownQuestionDoesNotHallucinate(){assertTrue(OfflineAssistant.answer("Explique une théorie inconnue").contains("Je n’ai pas encore de modèle"))}
 @Test fun greetingIsRecognized(){assertTrue(OfflineAssistant.answer("Bonjour Vanilla").contains("Bonjour"))}
}
