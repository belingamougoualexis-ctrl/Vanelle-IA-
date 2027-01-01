package com.jarvis.glasses

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.nl.translate.TranslateLanguage

/** Downloads a language pair once; translation then runs locally without a network call. */
class OfflineTranslationService {
    fun translate(
        text: String,
        sourceTag: String,
        targetTag: String,
        onReady: () -> Unit,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val source = TranslateLanguage.fromLanguageTag(sourceTag)
        val target = TranslateLanguage.fromLanguageTag(targetTag)
        if (source == null || target == null) {
            onError("Langue non prise en charge. Utilise un code comme fr, en, es ou de.")
            return
        }
        if (source == target) { onSuccess(text); return }

        // Keep common standalone greetings and thanks deterministic offline.
        // ML Kit can otherwise return awkward back-translations such as "Salut là-bas".
        canonicalFrenchPhrase(text, sourceTag, targetTag)?.let {
            onSuccess(it)
            return
        }

        val translator: Translator = Translation.getClient(
            TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
        )
        translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                onReady()
                translator.translate(text)
                    .addOnSuccessListener { translated -> translator.close(); onSuccess(translated) }
                    .addOnFailureListener { error ->
                        translator.close()
                        onError(error.localizedMessage ?: "Échec de la traduction.")
                    }
            }
            .addOnFailureListener { error ->
                translator.close()
                onError("Téléchargement du modèle impossible : " + (error.localizedMessage ?: "erreur réseau"))
            }
    }

    private fun canonicalFrenchPhrase(text: String, sourceTag: String, targetTag: String): String? {
        if (targetTag != "fr") return null
        val phrase = text.trim().lowercase().replace(Regex("\\s+"), " ")

        val greetings = mapOf(
            "en" to setOf("hello", "hi", "hey", "good morning"),
            "es" to setOf("hola", "buenos días", "buenas tardes", "buenas noches"),
            "de" to setOf("hallo", "guten tag", "guten morgen"),
            "it" to setOf("ciao", "buongiorno"),
            "pt" to setOf("olá", "ola", "bom dia"),
            "nl" to setOf("hallo", "goedendag", "goedemorgen"),
            "ru" to setOf("привет", "здравствуйте", "добрый день"),
            "ja" to setOf("こんにちは", "今日は"),
            "zh" to setOf("你好", "您好"),
            "ar" to setOf("مرحبا", "أهلا", "أهلاً")
        )
        val thanks = mapOf(
            "en" to setOf("thank you", "thanks"),
            "es" to setOf("gracias"),
            "de" to setOf("danke", "vielen dank"),
            "it" to setOf("grazie"),
            "pt" to setOf("obrigado", "obrigada", "muito obrigado", "muito obrigada"),
            "nl" to setOf("bedankt", "dank je", "dank u"),
            "ru" to setOf("спасибо", "большое спасибо"),
            "ja" to setOf("ありがとう", "ありがとうございます"),
            "zh" to setOf("谢谢", "多谢"),
            "ar" to setOf("شكرا", "شكرًا", "شكراً")
        )
        return when {
            phrase in greetings[sourceTag].orEmpty() -> "Bonjour"
            phrase in thanks[sourceTag].orEmpty() -> "Merci"
            else -> null
        }
    }
}
