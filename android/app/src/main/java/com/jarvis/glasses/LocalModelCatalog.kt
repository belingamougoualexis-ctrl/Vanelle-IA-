package com.jarvis.glasses

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File

/** Model weights are downloaded to app-private storage; never commit binary weights to Git. */
object LocalModelCatalog {
    data class Model(val id: String, val title: String, val fileName: String, val url: String, val expectedBytes: Long)

    val models = listOf(
        Model(
            "qwen-05b-q4",
            "Qwen 2.5 0.5B Instruct Q4_K_M",
            "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            491L * 1024L * 1024L
        ),
        Model(
            "whisper-tiny",
            "Whisper tiny multilingual",
            "ggml-tiny.bin",
            "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.bin",
            75L * 1024L * 1024L
        )
    )

    fun modelFile(context: Context, model: Model): File =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), model.fileName)

    fun download(context: Context, model: Model): Long {
        val destination = modelFile(context, model)
        if (destination.exists() && destination.length() >= model.expectedBytes * 9 / 10) return -1L
        val request = DownloadManager.Request(Uri.parse(model.url))
            .setTitle(model.title)
            .setDescription("Téléchargement du modèle local JARVIS")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, model.fileName)
        return (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
    }
}
