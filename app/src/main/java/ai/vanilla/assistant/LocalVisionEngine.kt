package ai.vanilla.assistant

import android.content.Context
import com.tensai.llamakt.ChatMessage
import com.tensai.llamakt.LlamaEngine
import com.tensai.llamakt.SamplingParams
import com.tensai.llamakt.chat
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Real on-device visual question answering.
 *
 * SmolVLM2 receives the actual image file through llama.cpp mtmd; OCR/object labels
 * are optional hints only. The text model and its matching mmproj are both bundled.
 */
object LocalVisionEngine {
    private const val MODEL_ASSET = "models/vision/smolvlm2-500m-q4_k_m.gguf"
    private const val PROJECTOR_ASSET = "models/vision/smolvlm2-mmproj-f16.gguf"
    private const val MODEL_NAME = "smolvlm2-500m-q4_k_m.gguf"
    private const val PROJECTOR_NAME = "smolvlm2-mmproj-f16.gguf"
    private const val MIN_MODEL_BYTES = 250L * 1024L * 1024L
    private const val MIN_PROJECTOR_BYTES = 150L * 1024L * 1024L

    private val mutex = Mutex()
    @Volatile private var engine: LlamaEngine? = null

    fun isLoaded(): Boolean = engine != null

    suspend fun ensureLoaded(context: Context) {
        mutex.withLock {
            if (engine != null) return
            // Keep only one native language model resident on memory-constrained glasses/tablets.
            LocalLlmEngine.release()
            val modelDir = File(context.filesDir, "models/vision").apply { mkdirs() }
            val model = copyAsset(context, MODEL_ASSET, File(modelDir, MODEL_NAME), MIN_MODEL_BYTES)
            val projector = copyAsset(context, PROJECTOR_ASSET, File(modelDir, PROJECTOR_NAME), MIN_PROJECTOR_BYTES)

            withContext(Dispatchers.IO) {
                val candidate = LlamaEngine()
                try {
                    // CPU-only profile: conservative for the Galaxy Tab S5e-class 4 GB target.
                    candidate.load(path = model.absolutePath, nGpuLayers = 0, nCtx = 2048, nThreads = 2)
                    if (!candidate.enableVision(projector.absolutePath)) {
                        throw IOException("Le projecteur SmolVLM2 ne correspond pas au modèle ou la vision mtmd n'a pas pu démarrer.")
                    }
                    engine = candidate
                } catch (error: Throwable) {
                    runCatching { candidate.free() }
                    throw error
                }
            }
        }
    }

    private suspend fun copyAsset(
        context: Context,
        asset: String,
        target: File,
        minimumBytes: Long
    ): File = withContext(Dispatchers.IO) {
        if (target.exists() && target.length() >= minimumBytes) return@withContext target
        val partial = File(target.parentFile, target.name + ".part")
        partial.delete()
        try {
            context.assets.open(asset).buffered().use { input ->
                partial.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            if (partial.length() < minimumBytes) {
                throw IOException("Fichier vision embarqué absent ou incomplet : $asset")
            }
            if (target.exists()) target.delete()
            if (!partial.renameTo(target)) throw IOException("Impossible de préparer $asset")
            target
        } catch (error: Throwable) {
            partial.delete()
            throw error
        }
    }

    suspend fun answer(
        messages: List<ChatMessage>,
        imagePath: String
    ): String = withContext(Dispatchers.IO) {
        val active = engine ?: throw IllegalStateException("Le modèle visuel SmolVLM2 n'est pas chargé.")
        if (imagePath.isBlank() || !File(imagePath).isFile) {
            throw IOException("La photo n'est plus accessible dans le stockage privé.")
        }
        // mtmd replaces exactly one <__media__> marker with the encoded photo.
        val visualMessages = messages.toMutableList()
        val last = visualMessages.lastOrNull()
            ?: ChatMessage("user", "Décris cette photo.")
        if (visualMessages.isEmpty()) visualMessages.add(ChatMessage("user", last.content + " <__media__>"))
        else visualMessages[visualMessages.lastIndex] = ChatMessage(last.role, last.content + " <__media__>")

        val output = StringBuilder()
        active.chat(
            visualMessages,
            params = SamplingParams(
                nPredict = 160,
                temperature = 0.2f,
                topK = 40,
                topP = 0.9f,
                repeatPenalty = 1.08f
            ),
            enableThinking = false,
            mediaPaths = listOf(imagePath)
        ).collect { token -> output.append(token) }
        output.toString().trim().ifBlank {
            "Je n'ai pas pu interpréter cette photo. Essaie une question plus précise."
        }
    }

    fun release() {
        engine?.let { runCatching { it.free() } }
        engine = null
    }
}
