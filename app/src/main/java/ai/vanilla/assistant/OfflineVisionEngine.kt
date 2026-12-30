package ai.vanilla.assistant

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.googlecode.tesseract.android.TessBaseAPI
import com.google.android.gms.tasks.Tasks
import java.io.File
import java.util.concurrent.Executors

/** Offline image labels plus French/English OCR, using models packaged in the APK. */
object OfflineVisionEngine {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun analyze(context: Context, bitmap: Bitmap, done: (String) -> Unit) {
        worker.execute {
            var labeler: com.google.mlkit.vision.label.ImageLabeler? = null
            var tess: TessBaseAPI? = null
            val result = try {
                val activeLabeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
                labeler = activeLabeler
                val labels = Tasks.await(activeLabeler.process(InputImage.fromBitmap(bitmap, 0)))
                    .sortedByDescending { it.confidence }.take(6)
                    .joinToString(", ") { "${it.text} (${(it.confidence * 100).toInt()}%)" }
                val root = File(context.filesDir, "tesseract")
                val data = File(root, "tessdata")
                data.mkdirs()
                listOf("fra", "eng").forEach { language ->
                    val target = File(data, "$language.traineddata")
                    if (!target.exists() || target.length() < 100_000L) {
                        context.assets.open("models/tessdata/$language.traineddata").use { input ->
                            target.outputStream().buffered().use { output -> input.copyTo(output) }
                        }
                    }
                }
                tess = TessBaseAPI()
                if (tess?.init(root.absolutePath, "fra+eng", TessBaseAPI.OEM_LSTM_ONLY) != true) {
                    throw IllegalStateException("Impossible de charger les modèles OCR français/anglais.")
                }
                tess?.setImage(bitmap)
                val recognized = tess?.getUTF8Text()?.trim().orEmpty()
                buildString {
                    append("Analyse visuelle hors ligne\n")
                    append("Objets probables : ").append(labels.ifBlank { "aucun objet identifié" }).append("\n")
                    append("Texte détecté : ").append(recognized.ifBlank { "aucun texte lisible" })
                    append("\n\nLes objets et le texte reconnus peuvent comporter des erreurs.")
                }
            } catch (error: Exception) {
                "Analyse de l’image impossible : ${error.message ?: "erreur inconnue"}"
            } finally {
                runCatching { tess?.recycle() }
                runCatching { labeler?.close() }
            }
            main.post { done(result) }
        }
    }
}
