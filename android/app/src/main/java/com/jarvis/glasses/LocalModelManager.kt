package com.jarvis.glasses
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File

object LocalModelManager {
    data class Model(val title: String, val fileName: String, val url: String, val expectedBytes: Long)
    val qwen = Model("Qwen 2.5 0.5B Instruct Q4_K_M", "qwen2.5-0.5b-instruct-q4_k_m.gguf",
        "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf", 491L * 1024L * 1024L)
    val whisper = Model("Whisper tiny multilingual", "ggml-tiny.bin",
        "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.bin", 75L * 1024L * 1024L)

    fun file(context: Context, model: Model) =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), model.fileName)

    fun ready(context: Context, model: Model): Boolean {
        val file = file(context, model)
        if (!file.isFile || file.length() < model.expectedBytes * 95 / 100) return false
        return try {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                input.read(header) == 4 && String(header, Charsets.US_ASCII) == (if (model.fileName.endsWith(".gguf")) "GGUF" else "ggml")
            }
        } catch (_: Exception) {
            false
        }
    }

    fun download(context: Context, model: Model): Long {
        if (ready(context, model)) return -1L
        val request = DownloadManager.Request(Uri.parse(model.url))
            .setTitle(model.title)
            .setDescription("Modèle IA local JARVIS")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, model.fileName)
        return (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
    }
}
