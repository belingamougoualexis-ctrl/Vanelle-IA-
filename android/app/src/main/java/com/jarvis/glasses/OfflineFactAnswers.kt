package com.jarvis.glasses

import java.text.Normalizer

/**
 * High-confidence offline facts for questions a compact local model may hallucinate.
 * Unknown questions are deliberately delegated to Qwen.
 */
object OfflineFactAnswers {
    private fun normalize(value: String): String = Normalizer.normalize(
        value.lowercase().replace('’', '\''),
        Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun hasPhrase(text: String, phrase: String): Boolean {
        val needle = normalize(phrase)
        return Regex("(^| )" + Regex.escape(needle) + "( |$)").containsMatchIn(text)
    }

    private val capitalFacts = listOf(
        listOf("cameroun", "cameroon") to "Yaoundé",
        listOf("nigeria") to "Abuja",
        listOf("niger") to "Niamey",
        listOf("gabon") to "Libreville",
        listOf("senegal") to "Dakar",
        listOf("ghana") to "Accra",
        listOf("tchad", "chad") to "N'Djamena",
        listOf("centrafrique", "republique centrafricaine", "central african republic") to "Bangui",
        listOf("congo brazzaville", "republique du congo", "republic of the congo") to "Brazzaville",
        listOf("rdc", "republique democratique du congo", "democratic republic of the congo") to "Kinshasa",
        listOf("kenya") to "Nairobi",
        listOf("ouganda", "uganda") to "Kampala",
        listOf("france") to "Paris"
    )

    fun answer(question: String): String? {
        val q = normalize(question)
        if (listOf("capitale", "capital", "capital city").none { hasPhrase(q, it) }) return null
        val fact = capitalFacts.firstOrNull { (names, _) -> names.any { hasPhrase(q, it) } } ?: return null
        val country = when {
            hasPhrase(q, "cameroon") || hasPhrase(q, "cameroun") -> "du Cameroun"
            hasPhrase(q, "nigeria") -> "du Nigeria"
            hasPhrase(q, "niger") -> "du Niger"
            hasPhrase(q, "gabon") -> "du Gabon"
            hasPhrase(q, "senegal") -> "du Sénégal"
            hasPhrase(q, "ghana") -> "du Ghana"
            hasPhrase(q, "tchad") || hasPhrase(q, "chad") -> "du Tchad"
            hasPhrase(q, "centrafrique") || hasPhrase(q, "central african republic") || hasPhrase(q, "republique centrafricaine") -> "de la République centrafricaine"
            hasPhrase(q, "congo brazzaville") || hasPhrase(q, "republique du congo") || hasPhrase(q, "republic of the congo") -> "de la République du Congo"
            hasPhrase(q, "rdc") || hasPhrase(q, "republique democratique du congo") || hasPhrase(q, "democratic republic of the congo") -> "de la République démocratique du Congo"
            hasPhrase(q, "kenya") -> "du Kenya"
            hasPhrase(q, "ouganda") || hasPhrase(q, "uganda") -> "de l'Ouganda"
            hasPhrase(q, "france") -> "de la France"
            else -> "demandé"
        }
        return "La capitale $country est ${fact.second}."
    }
}
