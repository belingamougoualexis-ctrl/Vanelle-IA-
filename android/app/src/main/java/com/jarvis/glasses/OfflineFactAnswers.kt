package com.jarvis.glasses

import java.text.Normalizer

/**
 * Small, explicit offline fact guard for high-confidence facts that a tiny local
 * language model may otherwise hallucinate. Unknown questions fall through to Qwen.
 */
object OfflineFactAnswers {
    private fun normalize(value: String): String = Normalizer.normalize(
        value.lowercase().replace('’', '\''),
        Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private val capitalFacts = listOf(
        listOf("cameroun", "cameroon") to "Yaoundé",
        listOf("niger") to "Niamey",
        listOf("nigeria") to "Abuja",
        listOf("gabon") to "Libreville",
        listOf("senegal", "sénégal") to "Dakar",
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
        val asksCapital = listOf("capitale", "capital", "capital city").any { q.contains(it) }
        if (!asksCapital) return null
        val fact = capitalFacts.firstOrNull { (names, _) ->
            names.any { normalize(it).let(q::contains) }
        } ?: return null
        val country = when {
            q.contains("cameroon") || q.contains("cameroun") -> "du Cameroun"
            q.contains("niger") && !q.contains("nigeria") -> "du Niger"
            q.contains("nigeria") -> "du Nigeria"
            q.contains("gabon") -> "du Gabon"
            q.contains("senegal") -> "du Sénégal"
            q.contains("ghana") -> "du Ghana"
            q.contains("tchad") || q.contains("chad") -> "du Tchad"
            q.contains("centrafrique") || q.contains("central african republic") || q.contains("republique centrafricaine") -> "de la République centrafricaine"
            q.contains("congo brazzaville") || q.contains("republique du congo") || q.contains("republic of the congo") -> "de la République du Congo"
            q.contains("rdc") || q.contains("republique democratique du congo") || q.contains("democratic republic of the congo") -> "de la République démocratique du Congo"
            q.contains("kenya") -> "du Kenya"
            q.contains("ouganda") || q.contains("uganda") -> "de l'Ouganda"
            q.contains("france") -> "de la France"
            else -> "demandé"
        }
        return "La capitale $country est ${fact.second}."
    }
}
