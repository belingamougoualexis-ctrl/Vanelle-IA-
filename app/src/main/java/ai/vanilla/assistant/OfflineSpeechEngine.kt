package ai.vanilla.assistant

import android.content.Context
import android.content.res.AssetManager
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

/** French speech-to-text using the bundled Vosk model. Audio never leaves the device. */
object OfflineSpeechEngine {
    interface Listener {
        fun onText(text: String)
        fun onError(message: String)
    }

    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var model: Model? = null
    @Volatile private var recognizer: Recognizer? = null
    @Volatile private var service: SpeechService? = null

    fun start(context: Context, listener: Listener) {
        worker.execute {
            try {
                stopInternal()
                val directory = File(context.filesDir, "models/vosk-fr")
                if (!File(directory, "conf/model.conf").exists()) {
                    directory.deleteRecursively()
                    copyAssetTree(context.assets, "models/vosk-fr", directory)
                }
                if (!File(directory, "conf/model.conf").exists()) {
                    throw IOException("Le modèle vocal français n'est pas inclus dans cette version.")
                }
                val loadedModel = Model(directory.absolutePath)
                val loadedRecognizer = Recognizer(loadedModel, 16000.0f)
                val loadedService = SpeechService(loadedRecognizer, 16000.0f)
                model = loadedModel
                recognizer = loadedRecognizer
                service = loadedService
                loadedService.startListening(object : RecognitionListener {
                    override fun onPartialResult(hypothesis: String) = Unit
                    override fun onResult(hypothesis: String) {
                        val text = JSONObject(hypothesis).optString("text").trim()
                        if (text.isNotEmpty()) {
                            main.post {
                                listener.onText(text)
                                stop()
                            }
                        }
                    }
                    override fun onFinalResult(hypothesis: String) {
                        val text = JSONObject(hypothesis).optString("text").trim()
                        if (text.isNotEmpty()) main.post { listener.onText(text) }
                    }
                    override fun onError(exception: Exception) {
                        main.post { listener.onError(exception.message ?: "Erreur de reconnaissance vocale.") }
                    }
                    override fun onTimeout() = Unit
                })
            } catch (error: Exception) {
                main.post { listener.onError(error.message ?: "Impossible de démarrer la reconnaissance vocale.") }
            }
        }
    }

    fun stop() {
        worker.execute { stopInternal() }
    }

    private fun stopInternal() {
        runCatching { service?.stop() }
        runCatching { service?.shutdown() }
        runCatching { recognizer?.close() }
        runCatching { model?.close() }
        service = null
        recognizer = null
        model = null
    }

    private fun copyAssetTree(assets: AssetManager, path: String, destination: File) {
        val children = assets.list(path) ?: emptyArray()
        if (children.isEmpty()) {
            destination.parentFile?.mkdirs()
            assets.open(path).use { input -> destination.outputStream().buffered().use { output -> input.copyTo(output) } }
            return
        }
        destination.mkdirs()
        children.forEach { child -> copyAssetTree(assets, "$path/$child", File(destination, child)) }
    }
}
