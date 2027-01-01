package com.jarvis.glasses

import java.util.Locale

object VoiceCommandRouter {
    enum class Action { CAPTURE, STATUS, STOP, HELP, UNKNOWN }

    fun route(phrase: String): Action {
        val value = phrase.lowercase(Locale.FRENCH)
            .replace('é', 'e')
            .replace('è', 'e')
            .replace('ê', 'e')
            .replace('à', 'a')
            .trim()

        return when {
            value.contains("photo") || value.contains("capture") -> Action.CAPTURE
            value.contains("etat") || value.contains("statut") || value.contains("connexion") -> Action.STATUS
            value.contains("stop") || value.contains("arrete") || value.contains("pause") -> Action.STOP
            value.contains("aide") || value.contains("commande") -> Action.HELP
            else -> Action.UNKNOWN
        }
    }
}
