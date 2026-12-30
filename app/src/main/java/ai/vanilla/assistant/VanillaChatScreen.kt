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
import com.tensai.llamakt.ChatMessage
import kotlinx.coroutines.launch

private data class VanillaUiMessage(val role: String, val content: String)

@Composable
fun VanillaChatScreen(context: Context, onBack: () -> Unit, onSpeak: (String) -> Unit, initialPrompt: String = "", initialContext: String = "", initialImagePath: String = "") {
    val imageMode = initialImagePath.isNotBlank()
    var messages by remember {
        mutableStateOf(listOf(VanillaUiMessage("assistant",
            "Salut ! Je suis Vanilla. Mon modèle conversationnel est inclus dans cette version de l’application.")))
    }
    var history by remember(initialContext, initialImagePath) {
        mutableStateOf(listOf(ChatMessage("system",
            "Tu es Vanilla, un assistant utile, prudent et honnête. Réponds en français sauf demande contraire. " +
            "N'invente jamais des faits, des sources, des actions ou des capacités. Si tu ne sais pas, dis-le clairement. " +
            "Pour les informations récentes ou vérifiables, précise tes limites. Sois concis et demande une précision si nécessaire." + if (initialContext.isNotBlank()) "\n\nCONTEXTE VISUEL INDIRECT : le module local a extrait les indices suivants, et non les pixels de la photo :\n$initialContext\nTraite ces indices comme incertains. Tu n’as pas accès à l’image elle-même : ne prétends pas l’avoir vue, n’invente aucun détail visuel et signale les limites." else "")))
    }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var modelReady by remember(initialImagePath) { mutableStateOf(if (imageMode) LocalVisionEngine.isLoaded() else LocalLlmEngine.isLoaded()) }
    var progress by remember { mutableFloatStateOf(0f) }
    var status by remember(initialImagePath) { mutableStateOf(if (modelReady) "Modèle local prêt." else if (imageMode) "Préparation du modèle visuel embarqué." else "Préparation du modèle inclus dans l’application.") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(initialPrompt) { if (initialPrompt.isNotBlank()) prompt = initialPrompt }
    LaunchedEffect(initialImagePath) {
        if (imageMode && !modelReady) {
            busy = true
            status = "Chargement de SmolVLM2 et de son projecteur visuel…"
            try {
                LocalVisionEngine.ensureLoaded(context)
                modelReady = true
                status = "Vision locale prête : Vanilla peut examiner les pixels de la photo."
            } catch (error: Exception) {
                status = "Erreur de chargement vision : ${error.message ?: "modèle indisponible"}"
            } finally {
                busy = false
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF5DE1F2), background = Color(0xFF080D18),
        surface = Color(0xFF111B2B))) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text("← RETOUR") }
                Text("VANILLA • IA LOCALE", color = Color(0xFF5DE1F2), fontSize = 15.sp)
                Text("HORS LIGNE", color = Color(0xFF8DA5BD), fontSize = 10.sp)
            }
            if (initialContext.isNotBlank()) {
                Surface(color = Color(0xFF18283A), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text("PHOTO • INDICES LOCAUX", color = Color(0xFF5DE1F2), fontSize = 10.sp)
                        Text("La photo est envoyée directement au modèle visuel SmolVLM2 hors ligne. Les étiquettes/OCR sont des indices complémentaires.", color = Color(0xFFB7C9D9), fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Surface(color = Color(0xFF18283A), shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(status, color = Color(0xFFFFD58A), fontSize = 12.sp)
                    if (!modelReady) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Text(if (imageMode) "SmolVLM2 500M • Q4_K_M + projecteur mmproj • environ 500 Mo" else "Qwen2.5 0.5B • GGUF Q4_K_M • environ 491 Mo",
                            color = Color(0xFFB7C9D9), fontSize = 11.sp)
                        Button(enabled = !busy, onClick = {
                            scope.launch {
                                busy = true
                                status = "Activation du modèle embarqué…"
                                try {
                                    if (imageMode) LocalVisionEngine.ensureLoaded(context) else LocalLlmEngine.ensureLoaded(context) { progress = it }
                                    modelReady = true
                                    status = if (imageMode) "Vision locale prête : analyse directe de la photo." else "Modèle prêt. La conversation fonctionne hors ligne."
                                } catch (error: Exception) {
                                    status = "Erreur : ${error.message ?: "préparation impossible"}"
                                } finally {
                                    busy = false
                                }
                            }
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (busy) "PRÉPARATION…" else "ACTIVER L’IA EMBARQUÉE")
                        }
                    }
                }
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
                if (busy && modelReady) item { Text("Vanilla réfléchit…", color = Color(0xFF8DA5BD)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = prompt, onValueChange = { prompt = it },
                    modifier = Modifier.weight(1f), placeholder = { Text("Écris ton message…") }, maxLines = 4)
                Button(enabled = modelReady && !busy && prompt.isNotBlank(), onClick = {
                    val question = prompt.trim()
                    prompt = ""
                    messages = messages + VanillaUiMessage("user", question)
                    busy = true
                    scope.launch {
                        try {
                            val nextHistory = history + ChatMessage("user", question)
                            val answer = if (imageMode) LocalVisionEngine.answer(nextHistory, initialImagePath) else LocalLlmEngine.answer(nextHistory)
                            history = nextHistory + ChatMessage("assistant", answer)
                            messages = messages + VanillaUiMessage("assistant", answer)
                            onSpeak(answer)
                        } catch (error: Exception) {
                            messages = messages + VanillaUiMessage("assistant",
                                "Je n'ai pas pu répondre : ${error.message ?: "erreur du moteur local"}.")
                        } finally {
                            busy = false
                        }
                    }
                }) { Text("➤") }
            }
        }
    }
}
