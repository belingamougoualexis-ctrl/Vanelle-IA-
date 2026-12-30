package ai.vanilla.assistant
/** Offline intent responder. Unknown prompts are acknowledged, not fabricated. */
object OfflineAssistant {
 fun answer(raw:String):String {
  val q=raw.trim().lowercase()
  if(q.isBlank()) return "Écris une question pour commencer."
  return when {
   listOf("bonjour","salut","hello","hey").any{q.startsWith(it)} -> "Bonjour ! Je suis Vanilla, ton assistant. Que puis-je faire pour toi ?"
   listOf("qui es-tu","qui est tu","ton nom","what are you").any{q.contains(it)} -> "Je suis Vanilla AI, ton assistant personnel conçu pour fonctionner au maximum sur l’appareil."
   listOf("heure","date","jour").any{q.contains(it)} -> "Je n’ai pas encore accès à l’horloge système dans mon moteur de dialogue. Consulte l’heure de ton appareil."
   listOf("traduire","traduis","translation").any{q.contains(it)} -> "Écris la phrase à traduire puis utilise le bouton Traduire. Le modèle ML Kit fonctionne sur l’appareil après téléchargement."
   listOf("caméra","camera","regarde","voir").any{q.contains(it)} -> "Utilise le bouton caméra pour prendre une photo. L’analyse donne des étiquettes probables, pas une certitude."
   listOf("lunettes","glasses","jarvis").any{q.contains(it)} -> "Vanilla est l’application compagnon du projet JARVIS GLASSES. Le téléphone peut gérer l’assistant et transmettre l’audio aux lunettes Bluetooth."
   else -> "Je n’ai pas encore de modèle de langage local connecté pour répondre de façon fiable. Je préfère le reconnaître plutôt que d’inventer. Les fonctions voix, photo et traduction sont disponibles séparément."
  }
 }
}
