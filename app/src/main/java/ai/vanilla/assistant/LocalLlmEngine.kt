package ai.vanilla.assistant

import android.content.Context
import com.tensai.llamakt.ChatMessage
import com.tensai.llamakt.LlamaEngine
import com.tensai.llamakt.SamplingParams
import com.tensai.llamakt.chat
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Local-only Qwen runtime. The 491 MB GGUF is downloaded once into private app storage;
 * inference thereafter is performed by llama.cpp on the device, with no API or server.
 */
object LocalLlmEngine {
    private const val MODEL_FILE = "qwen2.5-0.5b-instruct-q4_k_m.gguf"
    private const val MODEL_URL =
        "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf"
    private const val MIN_MODEL_BYTES = 400L * 1024L * 1024L
    private val mutex = Mutex()
    @Volatile private var engine: LlamaEngine? = null

    fun isLoaded(): Boolean = engine != null

    suspend fun ensureLoaded(context: Context, onProgress: suspend (Float) -> Unit) {
        mutex.withLock {
            if (engine != null) return
            val modelDir = File(context.filesDir, "models").apply { mkdirs() }
            val model = File(modelDir, MODEL_FILE)
            if (!model.exists() || model.length() < MIN_MODEL_BYTES) {
                downloadModel(model, onProgress)
            }
            withContext(Dispatchers.IO) {
                val candidate = LlamaEngine()
                try {
                    candidate.load(
                        path = model.absolutePath,
                        nGpuLayers = 0,
                        nCtx = 2048,
                        nThreads = 2
                    )
                    engine = candidate
                } catch (error: Throwable) {
                    runCatching { candidate.free() }
                    throw error
                }
            }
        }
    }

    private suspend fun downloadModel(
        destination: File,
        onProgress: suspend (Float) -> Unit
    ) = withContext(Dispatchers.IO) {
        val partial = File(destination.parentFile, destination.name + ".part")
        partial.delete()
        val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) {
                throw IOException("Téléchargement du modèle impossible (HTTP ${connection.responseCode}).")
            }
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                partial.outputStream().buffered().use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        if (total > 0L) {
                            withContext(Dispatchers.Main) {
                                onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            if (partial.length() < MIN_MODEL_BYTES) {
                throw IOException("Fichier modèle incomplet : ${partial.length()} octets reçus.")
            }
            if (destination.exists()) destination.delete()
            if (!partial.renameTo(destination)) {
                throw IOException("Impossible d'enregistrer le modèle dans le stockage privé.")
            }
            withContext(Dispatchers.Main) { onProgress(1f) }
        } catch (error: Throwable) {
            partial.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    suspend fun answer(history: List<ChatMessage>): String = withContext(Dispatchers.IO) {
        val active = engine ?: throw IllegalStateException("Le modèle Vanilla n'est pas encore chargé.")
        val output = StringBuilder()
        active.chat(
            history,
            params = SamplingParams(
                nPredict = 192,
                temperature = 0.2f,
                topK = 40,
                topP = 0.9f,
                repeatPenalty = 1.08f
            ),
            enableThinking = false
        ).collect { token -> output.append(token) }
        output.toString().trim().ifBlank { "Je n'ai pas pu produire de réponse. Reformule ta question." }
    }

    fun release() {
        engine?.let { runCatching { it.free() } }
        engine = null
    }
}
