package com.jarvis.glasses.nativeai

import com.jarvis.glasses.OfflineFactAnswers

object LocalLlm {
    @Volatile private var loaded = false
    init { System.loadLibrary("jarvis_llama") }
    private external fun nativeLoad(modelPath: String): Boolean
    private external fun nativeGenerate(prompt: String, maxTokens: Int): String
    private external fun nativeUnload()

    @Synchronized fun load(modelPath: String): Boolean {
        loaded = nativeLoad(modelPath)
        return loaded
    }

    @Synchronized fun answer(question: String, maxTokens: Int = 160): String {
        check(loaded) { "Charge d'abord le modèle Qwen." }
        val cleanQuestion = question.trim()
        OfflineFactAnswers.answer(cleanQuestion)?.let { return it }
        val prompt = "<|im_start|>system\\n" +
            "Tu es JARVIS, assistant vocal fiable. Réponds en français sauf demande contraire. " +
            "Donne une réponse courte, directe et factuelle. Ne devine jamais une information. " +
            "Si tu n'es pas certain, dis clairement que tu ne sais pas et propose une vérification. " +
            "Pour les lieux, pays, dates et chiffres, n'invente aucun nom ni aucune valeur. " +
            "Ne prétends jamais avoir consulté Internet ou un capteur si ce n'est pas vrai. " +
            "Les lunettes utilisent une caméra ESP32-S3-CAM.\\n<|im_end|>\\n" +
            "<|im_start|>user\\n" + cleanQuestion +
            "\\n<|im_end|>\\n<|im_start|>assistant\\n"
        return nativeGenerate(prompt, maxTokens.coerceIn(32, 192)).trim()
    }

    @Synchronized fun unload() {
        if (loaded) nativeUnload()
        loaded = false
    }
}
