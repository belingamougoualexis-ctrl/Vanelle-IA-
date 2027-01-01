package com.jarvis.glasses.nativeai
object LocalLlm {
    @Volatile private var loaded = false
    init { System.loadLibrary("jarvis_llama") }
    private external fun nativeLoad(modelPath: String): Boolean
    private external fun nativeGenerate(prompt: String, maxTokens: Int): String
    private external fun nativeUnload()
    @Synchronized fun load(modelPath: String): Boolean { loaded = nativeLoad(modelPath); return loaded }
    @Synchronized fun answer(question: String, maxTokens: Int = 256): String {
        check(loaded) { "Charge d'abord le modèle Qwen." }
        val prompt = "<|im_start|>system\nTu es JARVIS, un assistant vocal utile et précis. Réponds en français sauf demande contraire. Si tu ne sais pas, dis-le. Les lunettes utilisent une caméra ESP32-S3-CAM.\n<|im_end|>\n<|im_start|>user\n" +
            question.trim() + "\n<|im_end|>\n<|im_start|>assistant\n"
        return nativeGenerate(prompt, maxTokens).trim()
    }
    @Synchronized fun unload() { if (loaded) nativeUnload(); loaded = false }
}
