package ai.vanilla.assistant

import android.content.Context
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import java.io.File

/**
 * On-device generative assistant backed by llama.cpp + open GGUF weights.
 * No cloud/API endpoint. User downloads/imports a compatible model separately.
 */
class LocalLlmEngine(private val context: Context) {
    private var loadedModel: Any? = null
    private var loadedPath: String? = null

    suspend fun loadModel(modelFile: File): Result<Unit> = runCatching {
        require(modelFile.exists() && modelFile.extension.equals("gguf", ignoreCase = true)) {
            "Choisis un fichier modèle GGUF valide."
        }
        if (loadedPath == modelFile.absolutePath && loadedModel != null) return@runCatching
        release()
        val handle = Llama.loadModel(
            modelPath = modelFile.absolutePath,
            config = LlamaConfig(contextSize = 2048, threads = 4)
        )
        loadedModel = handle
        loadedPath = modelFile.absolutePath
    }

    suspend fun ask(question: String, systemPrompt: String = DEFAULT_SYSTEM_PROMPT): Result<String> = runCatching {
        require(question.isNotBlank()) { "Écris une question." }
        val model = loadedModel ?: error("Aucun modèle local chargé. Sélectionne d'abord un fichier GGUF.")
        val answer = Llama.complete(
            model = model,
            prompt = question,
            systemPrompt = systemPrompt,
            maxTokens = 384
        )
        answer.text.trim().ifBlank { "Le modèle n'a pas produit de réponse." }
    }

    fun release() {
        val model = loadedModel ?: return
        runCatching { Llama.releaseModel(model) }
        loadedModel = null
        loadedPath = null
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
