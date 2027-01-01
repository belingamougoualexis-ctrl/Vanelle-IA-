package com.jarvis.glasses

import com.google.mlkit.nl.translate.DownloadConditions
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
}
