package com.jarvis.glasses

import java.util.Locale

object VoiceCommandRouter {
    enum class Action { CAPTURE, STATUS, OCR, DETECT, STOP, HELP, UNKNOWN }

    fun route(phrase: String): Action {
        val value = phrase.lowercase(Locale.FRENCH)
            .replace('é', 'e').replace('è', 'e').replace('ê', 'e')
            .replace('à', 'a').replace('ç', 'c').trim()
        return when {
            value.contains("photo") || value.contains("capture") -> Action.CAPTURE
            value.contains("lis") || value.contains("texte") || value.contains("ocr") -> Action.OCR
            value.contains("objet") || value.contains("decris") || value.contains("vision") -> Action.DETECT
            value.contains("etat") || value.contains("statut") || value.contains("connexion") -> Action.STATUS
            value.contains("stop") || value.contains("arrete") || value.contains("pause") -> Action.STOP
            value.contains("aide") || value.contains("commande") -> Action.HELP
            else -> Action.UNKNOWN
        }
    }
}
