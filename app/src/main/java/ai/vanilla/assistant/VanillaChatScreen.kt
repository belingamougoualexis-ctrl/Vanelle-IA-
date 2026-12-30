package ai.vanilla.assistant

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class ChatMessage(val role:String,val content:String)
private class OpenRouterChat(context:Context) {
 private val prefs=context.getSharedPreferences("vanilla_ai_settings",Context.MODE_PRIVATE)
 fun apiKey()=prefs.getString("openrouter_key","")?: ""
 fun saveKey(key:String){prefs.edit().putString("openrouter_key",key.trim()).apply()}
 suspend fun reply(messages:List<ChatMessage>):String=withContext(Dispatchers.IO){
  val key=apiKey()
  if(key.isBlank()) return@withContext "Configure d'abord ta clé API OpenRouter dans Paramètres. Les clés sont conservées localement sur ce téléphone."
  val conn=(URL("https://openrouter.ai/api/v1/chat/completions").openConnection() as HttpURLConnection)
  try {
   conn.requestMethod="POST";conn.connectTimeout=25000;conn.readTimeout=90000;conn.doOutput=true
   conn.setRequestProperty("Authorization","Bearer $key")
   conn.setRequestProperty("Content-Type","application/json")
   conn.setRequestProperty("HTTP-Referer","https://github.com/belingamougoualexis-ctrl/Vanelle-IA-")
   conn.setRequestProperty("X-Title","Vanilla AI / JARVIS GLASSES")
   val body=JSONObject().put("model","openrouter/auto").put("messages",JSONArray().apply{
    put(JSONObject().put("role","system").put("content","Tu es Vanilla, assistant personnel francophone pour JARVIS GLASSES. Réponds clairement et utilement. Si tu ne sais pas, dis-le. N'invente pas de faits, de résultats de tests ou de capacités matérielles."))
    messages.takeLast(20).forEach{put(JSONObject().put("role",it.role).put("content",it.content))}
   }).put("temperature",0.4).put("max_tokens",1200)
   conn.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}
   val code=conn.responseCode
   val stream=if(code in 200..299)conn.inputStream else conn.errorStream
   val raw=stream.bufferedReader().use{it.readText()}
   if(code !in 200..299) return@withContext "Erreur du fournisseur (HTTP $code). Vérifie la clé, le crédit et la connexion. Détail : "+runCatching{JSONObject(raw).optJSONObject("error")?.optString("message")}.getOrNull().orEmpty().take(240)
   JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.takeIf{it.isNotBlank()}?: "Le service IA n'a pas renvoyé de réponse."
  } catch(e:Exception){ "Connexion IA impossible : ${e.message?: "erreur inconnue"}. Vérifie internet et la clé API." }
  finally{conn.disconnect()}
 }
}

@Composable fun VanillaChatScreen(context:Context,onBack:()->Unit,onSpeak:(String)->Unit){
 val client=remember{OpenRouterChat(context)}
 var messages by remember{mutableStateOf(listOf(ChatMessage("assistant","Salut ! Je suis Vanilla. Pose-moi une question pour commencer. Configure ta clé OpenRouter via ⚙ si nécessaire.")))}
 var prompt by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
 var settings by remember{mutableStateOf(false)};var key by remember{mutableStateOf(client.apiKey())};val scope=rememberCoroutineScope()
 MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFF5DE1F2),background=Color(0xFF080D18),surface=Color(0xFF111B2B))){
 Column(Modifier.fillMaxSize().padding(14.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){TextButton(onClick=onBack){Text("← RETOUR")};Text("VANILLA • CHAT IA",color=Color(0xFF5DE1F2),fontSize=15.sp);TextButton(onClick={settings=true}){Text("⚙")}}
  LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   items(messages){m->Surface(color=if(m.role=="user")Color(0xFF17465B)else Color(0xFF111B2B),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){Text(if(m.role=="user")"TOI" else "VANILLA",color=Color(0xFF5DE1F2),fontSize=10.sp);Spacer(Modifier.height(5.dp));Text(m.content,color=Color.White)}}}
   if(busy)item{Text("Vanilla réfléchit…",color=Color(0xFF8DA5BD))}
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(value=prompt,onValueChange={prompt=it},modifier=Modifier.weight(1f),placeholder={Text("Écris ton message…")},maxLines=4);Button(enabled=!busy&&prompt.isNotBlank(),onClick={val q=prompt.trim();prompt="";messages=messages+ChatMessage("user",q);busy=true;val snapshot=messages.toList();scope.launch{val answer=client.reply(snapshot);messages=messages+ChatMessage("assistant",answer);busy=false;onSpeak(answer)} }){Text("➤")}}
 }
 if(settings)AlertDialog(onDismissRequest={settings=false},title={Text("Connexion à l'IA")},text={Column{Text("OpenRouter API key (à créer sur openrouter.ai). La clé reste enregistrée dans les préférences locales de l'app.");Spacer(Modifier.height(8.dp));OutlinedTextField(value=key,onValueChange={key=it},label={Text("Clé API")},singleLine=true)}} ,confirmButton={TextButton(onClick={client.saveKey(key);settings=false}){Text("Enregistrer")}},dismissButton={TextButton(onClick={settings=false}){Text("Annuler")}})
 }
}
