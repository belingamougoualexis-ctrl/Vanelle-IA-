package com.jarvis.glasses
import android.content.Context
import com.jarvis.glasses.nativeai.LocalLlm
import com.jarvis.glasses.whisper.WhisperEngine
class LocalAiModels(private val context: Context) {
    fun loadAssistant(): Boolean {
        check(LocalModelManager.ready(context, LocalModelManager.qwen)) { "Télécharge d'abord Qwen." }
        return LocalLlm.load(LocalModelManager.file(context, LocalModelManager.qwen).absolutePath)
    }
    fun ask(question: String): String = OfflineFactAnswers.answer(question) ?: LocalLlm.answer(question)
    fun transcribe(pcm: FloatArray, language: String = "fr"): String {
        check(LocalModelManager.ready(context, LocalModelManager.whisper)) { "Télécharge d'abord Whisper." }
        return WhisperEngine.transcribe(LocalModelManager.file(context, LocalModelManager.whisper).absolutePath, pcm, language)
    }
    fun close() = LocalLlm.unload()
}
