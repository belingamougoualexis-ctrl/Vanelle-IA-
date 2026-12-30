package ai.vanilla.assistant

import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import java.io.File

/**
 * Real generative conversation engine running locally with llama.cpp.
 * GGUF weights are selected/downloaded separately by the user; no API or cloud inference.
 */
class LocalLlmEngine {
    suspend fun ask(modelFile: File, question: String): Result<String> = runCatching {
        require(modelFile.exists() && modelFile.extension.equals("gguf", ignoreCase = true)) {
            "Choisis un fichier modèle GGUF valide."
        }
        require(question.isNotBlank()) { "Écris une question." }

        // Loading per request keeps native memory ownership simple in this first integration.
        // Later we can keep the model resident for faster multi-turn conversations.
        val model = Llama.loadModel(
            modelPath = modelFile.absolutePath,
            config = LlamaConfig(contextSize = 2048, threads = 4)
        )
        try {
            Llama.complete(
                model = model,
                prompt = question,
                systemPrompt = DEFAULT_SYSTEM_PROMPT,
                maxTokens = 384
            ).text.trim().ifBlank { "Le modèle n'a pas produit de réponse." }
        } finally {
            Llama.releaseModel(model)
        }
    }

    companion object {
        const val DEFAULT_SYSTEM_PROMPT = """
            Tu es Vanilla, assistant IA personnel pour JARVIS GLASSES.
            Réponds clairement, utilement et dans la langue de l'utilisateur.
            N'invente pas de faits. Si tu n'es pas sûr, dis-le explicitement.
            Tu n'as pas accès à Internet ni aux capteurs en direct sauf si l'application te fournit ces données.
            Ne prétends jamais avoir vu une image, exécuté une action ou vérifié une information sans preuve.
        """
    }
}
