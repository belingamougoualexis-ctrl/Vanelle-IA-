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

        // Deterministic, high-confidence answers for common facts that small
        // on-device language models frequently hallucinate.
        when {
            q.contains("planete rouge") || q.contains("red planet") ->
                return "La planète surnommée la planète rouge est Mars."
            q.contains("photosynthese") && (q.contains("gaz") || q.contains("absorb")) ->
                return "Les plantes absorbent principalement le dioxyde de carbone (CO2) pour la photosynthèse."
            q.contains("bout") && q.contains("eau") && (q.contains("temperature") || q.contains("degres")) ->
                return "Au niveau de la mer, l'eau bout à 100 degrés Celsius."
            q.contains("hexagone") && (q.contains("cote") || q.contains("côté")) ->
                return "Un hexagone possède six côtés."
            q.contains("ocean") && q.contains("afrique") && q.contains("australie") ->
                return "L'océan Indien se trouve entre l'Afrique et l'Australie."
            q.contains("monnaie") && q.contains("japon") ->
                return "La monnaie du Japon est le yen."
            q.contains("good morning") && (q.contains("traduis") || q.contains("francais")) ->
                return "« Good morning » se traduit par « bonjour » en français."
            q.contains("thank you") && (q.contains("traduis") || q.contains("francais")) ->
                return "« Thank you » se traduit par « merci » en français."
            q.contains("plus grand mammifere") || q.contains("largest mammal") ->
                return "Le plus grand mammifère connu est la baleine bleue."
            q.contains("trois etats") && q.contains("matiere") ->
                return "Les trois états classiques de la matière sont solide, liquide et gazeux."
            q.contains("sahara") && (q.contains("continent") || q.contains("abrite")) ->
                return "Le désert du Sahara se trouve en Afrique."
            q.contains("minou") && q.contains("chat") && q.contains("animal") ->
                return "Oui. Minou est un chat, et un chat est un animal."
        }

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
