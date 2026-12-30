package ai.vanilla.assistant

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class ChatMessage(val role: String, val content: String)

/** Privacy-first conversation UI. No hosted model or API key is used in this branch. */
@Composable
fun VanillaChatScreen(context: Context, onBack: () -> Unit, onSpeak: (String) -> Unit) {
    var messages by remember {
        mutableStateOf(listOf(ChatMessage("assistant",
            "Salut ! Je suis Vanilla. Le chat fonctionne actuellement en mode local limité. " +
            "Aucun service distant ni clé API n'est utilisé. Le modèle conversationnel complet " +
            "n'est pas encore intégré à cette version.")))
    }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF5DE1F2), background = Color(0xFF080D18),
        surface = Color(0xFF111B2B))) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text("← RETOUR") }
                Text("VANILLA • CHAT LOCAL", color = Color(0xFF5DE1F2), fontSize = 15.sp)
                Text("HORS LIGNE", color = Color(0xFF8DA5BD), fontSize = 10.sp)
            }
            Surface(color = Color(0xFF18283A), shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()) {
                Text("Mode de secours local : réponses limitées. Le modèle génératif complet n'est pas encore embarqué.",
                    color = Color(0xFFFFD58A), fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(messages) { message ->
                    Surface(color = if (message.role == "user") Color(0xFF17465B) else Color(0xFF111B2B),
                        shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(if (message.role == "user") "TOI" else "VANILLA",
                                color = Color(0xFF5DE1F2), fontSize = 10.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(message.content, color = Color.White)
                        }
                    }
                }
                if (busy) item { Text("Vanilla prépare la réponse…", color = Color(0xFF8DA5BD)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = prompt, onValueChange = { prompt = it },
                    modifier = Modifier.weight(1f), placeholder = { Text("Écris ton message…") }, maxLines = 4)
                Button(enabled = !busy && prompt.isNotBlank(), onClick = {
                    val question = prompt.trim()
                    prompt = ""
                    messages = messages + ChatMessage("user", question)
                    busy = true
                    val answer = OfflineAssistant.answer(question)
                    messages = messages + ChatMessage("assistant", answer)
                    busy = false
                    onSpeak(answer)
                }) { Text("➤") }
            }
        }
    }
}
