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

/** Qwen weights are packaged in the APK assets; no model download is performed at runtime. */
object LocalLlmEngine {
    private const val MODEL_FILE = "qwen2.5-0.5b-instruct-q4_k_m.gguf"
    private const val ASSET_PATH = "models/$MODEL_FILE"
    private const val MIN_MODEL_BYTES = 400L * 1024L * 1024L
    private val mutex = Mutex()
    @Volatile private var engine: LlamaEngine? = null

    fun isLoaded(): Boolean = engine != null

    suspend fun ensureLoaded(context: Context, onProgress: suspend (Float) -> Unit) {
        // The 4 GB target should not keep Qwen and SmolVLM2 resident together.
        LocalVisionEngine.release()
        mutex.withLock {
            if (engine != null) return
            val modelDir = File(context.filesDir, "models").apply { mkdirs() }
            val model = File(modelDir, MODEL_FILE)
            if (!model.exists() || model.length() < MIN_MODEL_BYTES) {
                withContext(Dispatchers.IO) {
                    val partial = File(modelDir, "$MODEL_FILE.part")
                    partial.delete()
                    try {
                        val total = context.assets.openFd(ASSET_PATH).length
                        context.assets.open(ASSET_PATH).use { input ->
                            partial.outputStream().buffered().use { output ->
                                val buffer = ByteArray(1024 * 1024)
                                var copied = 0L
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    output.write(buffer, 0, count)
                                    copied += count
                                    if (total > 0) withContext(Dispatchers.Main) {
                                        onProgress((copied.toFloat() / total).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        }
                        if (partial.length() < MIN_MODEL_BYTES) {
                            throw IOException("Le modèle Qwen embarqué est absent ou incomplet dans cette version de l'application.")
                        }
                        if (model.exists()) model.delete()
                        if (!partial.renameTo(model)) throw IOException("Impossible de préparer le modèle local.")
                    } catch (error: Throwable) {
                        partial.delete()
                        throw error
                    }
                }
            }
            withContext(Dispatchers.Main) { onProgress(1f) }
            withContext(Dispatchers.IO) {
                val candidate = LlamaEngine()
                try {
                    candidate.load(path = model.absolutePath, nGpuLayers = 0, nCtx = 2048, nThreads = 2)
                    engine = candidate
                } catch (error: Throwable) {
                    runCatching { candidate.free() }
                    throw error
                }
            }
        }
    }

    suspend fun answer(history: List<ChatMessage>): String = withContext(Dispatchers.IO) {
        val active = engine ?: throw IllegalStateException("Le modèle Vanilla n'est pas encore chargé.")
        val output = StringBuilder()
        active.chat(
            history,
            params = SamplingParams(nPredict = 192, temperature = 0.2f, topK = 40, topP = 0.9f, repeatPenalty = 1.08f),
            enableThinking = false
        ).collect { token -> output.append(token) }
        output.toString().trim().ifBlank { "Je n'ai pas pu produire de réponse. Reformule ta question." }
    }

    fun release() {
        engine?.let { runCatching { it.free() } }
        engine = null
    }
}
