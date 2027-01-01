package com.jarvis.glasses.whisper
object WhisperEngine {
    init { System.loadLibrary("jarvis_whisper") }
    private external fun nativeTranscribe(modelPath: String, pcm16kMono: FloatArray, language: String): String
    fun transcribe(modelPath: String, pcm16kMono: FloatArray, language: String = "fr"): String {
        require(pcm16kMono.isNotEmpty()) { "Aucun son enregistré." }
        return nativeTranscribe(modelPath, pcm16kMono, language)
    }
}
