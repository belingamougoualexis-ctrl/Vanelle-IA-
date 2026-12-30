package ai.vanilla.assistant

import android.content.Context
import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
import ai.onnxruntime.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import org.json.JSONObject
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.concurrent.Executors

/** SMaLL-100 weights are shipped in the APK. Translation does not download model files. */
object HybridTranslationEngine {
    private val worker = Executors.newSingleThreadExecutor()
    @Volatile private var runtime: Small100Runtime? = null

    fun translate(context: Context, text: String, target: String, done: (String) -> Unit) {
        worker.execute {
            try {
                val detector = LanguageIdentification.getClient()
                val source = try { Tasks.await(detector.identifyLanguage(text)) } finally { detector.close() }
                val files = ModelFiles(context)
                if (!files.ready()) throw IllegalStateException("Les poids SMaLL-100 ne sont pas présents dans cette version de l'application.")
                if (!files.supports(source) || !files.supports(target)) {
                    throw IllegalArgumentException("Cette langue n'est pas comprise dans les 100 langues embarquées par SMaLL-100.")
                }
                val engine = runtime ?: Small100Runtime(files).also { runtime = it }
                done("SMaLL-100 · $source → $target\n" + engine.translate(text, target))
            } catch (e: Exception) {
                done("Traduction hors ligne impossible : " + (e.message ?: "erreur inconnue"))
            }
        }
    }
}

private class ModelFiles(context: Context) {
    private val dir = File(context.filesDir, "small100").apply { mkdirs() }
    val encoder = File(dir, "encoder_model.onnx")
    val decoder = File(dir, "decoder_model_merged.onnx")
    val tokenizer = File(dir, "tokenizer.json")
    val languageMap = File(dir, "lang_tokens.json")
    private val assets = context.assets

    init {
        copyAssetIfMissing("models/small100/encoder_model.onnx", encoder)
        copyAssetIfMissing("models/small100/decoder_model_merged.onnx", decoder)
        copyAssetIfMissing("models/small100/tokenizer.json", tokenizer)
        copyAssetIfMissing("models/small100/lang_tokens.json", languageMap)
    }

    private fun copyAssetIfMissing(asset: String, destination: File) {
        if (destination.exists() && destination.length() > 0L) return
        val partial = File(destination.parentFile, destination.name + ".part")
        partial.delete()
        try {
            assets.open(asset).use { input -> partial.outputStream().buffered().use { output -> input.copyTo(output, 1024 * 1024) } }
            if (partial.length() < 1024L || !partial.renameTo(destination)) {
                throw IllegalStateException("Poids embarqué manquant ou incomplet : $asset")
            }
        } catch (error: Exception) {
            partial.delete()
            throw error
        }
    }

    fun ready() = listOf(encoder, decoder, tokenizer, languageMap).all { it.exists() && it.length() > 0L }
    fun supports(code: String): Boolean =
        JSONObject(languageMap.readText()).getJSONObject("lang_to_id").has(code)
}

private class Small100Runtime(files: ModelFiles) {
    private val env = OrtEnvironment.getEnvironment()
    private val encoder = env.createSession(files.encoder.absolutePath)
    private val decoder = env.createSession(files.decoder.absolutePath)
    private val tokenizer = HuggingFaceTokenizer.newInstance(files.tokenizer.inputStream(), null)
    private val languageIds: Map<String, Long> = JSONObject(files.languageMap.readText())
        .getJSONObject("lang_to_id").let { obj -> obj.keys().asSequence().associateWith { obj.getLong(it) } }

    fun translate(text: String, target: String): String {
        val encoded = tokenizer.encode(text).ids
        val input = LongArray(encoded.size + 1)
        input[0] = languageIds[target] ?: throw IllegalArgumentException("Langue cible inconnue")
        encoded.forEachIndexed { index, id -> input[index + 1] = id }
        val mask = LongArray(input.size) { 1L }
        val inputTensor = tensor(input)
        val maskTensor = tensor(mask)
        val encodedResult = encoder.run(mapOf("input_ids" to inputTensor, "attention_mask" to maskTensor))
        val hidden = encodedResult[0] as OnnxTensor
        val generated = ArrayList<Long>()
        var current = 2L
        var cached = false
        var past = emptyPast()
        val allResults = ArrayList<OrtSession.Result>()
        try {
            repeat(128) {
                val feeds = HashMap<String, OnnxTensor>()
                feeds["encoder_attention_mask"] = maskTensor
                feeds["input_ids"] = tensor(longArrayOf(current))
                feeds["encoder_hidden_states"] = hidden
                feeds["use_cache_branch"] = OnnxTensor.createTensor(
                    env, java.nio.ByteBuffer.wrap(byteArrayOf(if (cached) 1 else 0)),
                    longArrayOf(1), OnnxJavaType.BOOL
                )
                feeds.putAll(past)
                val result = decoder.run(feeds)
                allResults.add(result)
                val logits = result[0] as OnnxTensor
                val next = argmax(logits.floatBuffer, logits.info.shape)
                if (next == 2L) return tokenizer.decode(generated.toLongArray(), true)
                generated.add(next)
                past = rollPast(result, cached, past)
                current = next
                cached = true
                feeds.forEach { (name, value) ->
                    if (!name.startsWith("past_key_values.") && name != "encoder_hidden_states" && name != "encoder_attention_mask") runCatching { value.close() }
                }
            }
            return tokenizer.decode(generated.toLongArray(), true)
        } finally {
            allResults.forEach { runCatching { it.close() } }
            encodedResult.close()
            inputTensor.close()
            maskTensor.close()
            past.values.forEach { runCatching { it.close() } }
        }
    }

    private fun tensor(values: LongArray) = OnnxTensor.createTensor(env, LongBuffer.wrap(values), longArrayOf(1, values.size.toLong()))

    private fun emptyPast(): Map<String, OnnxTensor> {
        val values = HashMap<String, OnnxTensor>()
        for (layer in 0..2) for (kind in listOf("decoder", "encoder")) for (kv in listOf("key", "value")) {
            values["past_key_values." + layer + "." + kind + "." + kv] =
                OnnxTensor.createTensor(env, FloatBuffer.allocate(0), longArrayOf(1, 16, 0, 64))
        }
        return values
    }

    private fun rollPast(result: OrtSession.Result, wasCached: Boolean, previous: Map<String, OnnxTensor>): Map<String, OnnxTensor> {
        val names = decoder.outputNames.toList()
        val values = HashMap<String, OnnxTensor>()
        for (layer in 0..2) for (kv in listOf("key", "value")) {
            values["past_key_values." + layer + ".decoder." + kv] =
                result[names.indexOf("present." + layer + ".decoder." + kv)] as OnnxTensor
            values["past_key_values." + layer + ".encoder." + kv] =
                if (!wasCached) result[names.indexOf("present." + layer + ".encoder." + kv)] as OnnxTensor
                else previous.getValue("past_key_values." + layer + ".encoder." + kv)
        }
        return values
    }

    private fun argmax(buffer: FloatBuffer, shape: LongArray): Long {
        val vocab = shape[2].toInt()
        val start = (shape[1].toInt() - 1) * vocab
        var best = 0
        var score = buffer.get(start)
        for (index in 1 until vocab) {
            val candidate = buffer.get(start + index)
            if (candidate > score) { score = candidate; best = index }
        }
        return best.toLong()
    }
}
