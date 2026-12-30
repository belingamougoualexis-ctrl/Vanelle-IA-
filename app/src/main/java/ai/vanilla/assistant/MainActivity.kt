package ai.vanilla.assistant
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.nl.translate.*
import com.google.mlkit.nl.languageid.LanguageIdentification
import java.util.Locale
private val bg=Color(0xFF080D18); private val panel=Color(0xFF111B2B); private val cyan=Color(0xFF5DE1F2)
class MainActivity:ComponentActivity(),TextToSpeech.OnInitListener {
 private var tts:TextToSpeech?=null
 private var voiceResult by mutableStateOf("")
 private val localLlm=LocalLlmEngine()
 private var selectedModelFile:File?=null
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);tts=TextToSpeech(this,this);setContent{VanillaApp(voiceResult=voiceResult,onSpeak={speak(it)},onListen={startSpeech()},onCamera={openCamera()},onTranslate={s,target,done->translateAnyLanguage(s,target,done)},onSelectModel={selectGgufModel()},onAskLocal={question,done->val model=selectedModelFile;if(model==null){done("Sélectionne d'abord un modèle GGUF avec le bouton Modèle IA.");return@VanillaApp};lifecycleScope.launch{localLlm.ask(model,question).fold({done(it)},{done("Erreur IA locale : "+(it.message?:"inconnue"))})}})}}
 override fun onInit(status:Int){if(status==TextToSpeech.SUCCESS)tts?.language=Locale.getDefault()}
 private fun selectGgufModel(){modelPicker.launch(arrayOf("application/octet-stream","application/x-gguf","*/*"))}
 private val modelPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null){try{val dir=File(filesDir,"models").apply{mkdirs()};val dest=File(dir,"vanilla-model.gguf");contentResolver.openInputStream(uri)?.use{input->FileOutputStream(dest).use{output->input.copyTo(output)}};selectedModelFile=dest;voiceResult="Modèle GGUF importé : "+dest.name}catch(e:Exception){voiceResult="Import modèle impossible : "+(e.message?:"")}}}
 private fun speak(s:String){tts?.speak(s,TextToSpeech.QUEUE_FLUSH,null,"vanilla-utterance")}
 private fun startSpeech(){if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),41);return};val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_PROMPT,"Parle à Vanilla");putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault())};try{speechLauncher.launch(i)}catch(_:Exception){speak("Reconnaissance vocale indisponible")}}
 private val speechLauncher=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){r->if(r.resultCode==Activity.RESULT_OK){val words=r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull();if(!words.isNullOrBlank())voiceResult=words}}
 private fun openCamera(){if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(Manifest.permission.CAMERA),42);return};try{cameraLauncher.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE))}catch(_:Exception){speak("Caméra non disponible")}}
 private val cameraLauncher=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){r->if(r.resultCode==Activity.RESULT_OK){val bitmap=r.data?.extras?.get("data") as? Bitmap;bitmap?.let{val labeler=ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);labeler.process(InputImage.fromBitmap(it,0)).addOnSuccessListener{labels->val desc=labels.sortedByDescending{it.confidence}.take(4).joinToString{it.text};val msg=if(desc.isBlank())"Je ne peux pas identifier cette image." else "Je vois probablement : $desc. La reconnaissance visuelle peut se tromper.";voiceResult=msg;speak(msg)}.addOnFailureListener{voiceResult="Analyse image échouée."}}}}
 private fun translateAnyLanguage(text:String,targetCode:String,done:(String)->Unit){
  val detector=LanguageIdentification.getClient()
  detector.identifyLanguage(text).addOnSuccessListener{sourceTag->
   val source=TranslateLanguage.fromLanguageTag(sourceTag); val target=TranslateLanguage.fromLanguageTag(targetCode)
   if(source==null||target==null){done("Langue source ou cible non prise en charge.");return@addOnSuccessListener}
   if(source==target){done("Le texte semble déjà être dans cette langue.");return@addOnSuccessListener}
   val translator=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build())
   translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).addOnSuccessListener{
    translator.translate(text).addOnSuccessListener{done(it)}.addOnFailureListener{done("Erreur de traduction.")}
   }.addOnFailureListener{done("Téléchargement du modèle requis. Vérifie ta connexion.")}
  }.addOnFailureListener{done("Détection automatique de langue impossible.")}
 }
 override fun onDestroy(){tts?.shutdown();super.onDestroy()}
}
@Composable private fun VanillaApp(voiceResult:String,onSpeak:(String)->Unit,onListen:()->Unit,onCamera:()->Unit,onTranslate:(String,String,(String)->Unit)->Unit){
 var prompt by remember{mutableStateOf("")};var result by remember{mutableStateOf("Vanilla est prête. Pose une question ou lance une fonction.")};var translating by remember{mutableStateOf(false)};var targetCode by remember{mutableStateOf(TranslateLanguage.FRENCH)};var languageMenu by remember{mutableStateOf(false)}
 LaunchedEffect(voiceResult){if(voiceResult.isNotBlank()){prompt=voiceResult;result=OfflineAssistant.answer(voiceResult);onSpeak(result)}}
 MaterialTheme(colorScheme=darkColorScheme(primary=cyan,background=bg,surface=panel)){Surface(Modifier.fillMaxSize(),color=bg){Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101E33),bg))).verticalScroll(rememberScrollState()).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally){
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("VANILLA",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp);Text("AI ASSISTANT • SMART GLASSES",color=cyan,fontSize=10.sp)};Text("● ACTIVE",color=Color(0xFF7EF0B3),fontSize=11.sp)}
 Spacer(Modifier.height(30.dp));Box(Modifier.size(155.dp).background(Color(0xFF142C40),CircleShape),contentAlignment=Alignment.Center){Box(Modifier.size(120.dp).background(Color(0xFF1D4559),CircleShape),contentAlignment=Alignment.Center){Text("V",color=cyan,fontSize=65.sp,fontWeight=FontWeight.Light)}}
 Spacer(Modifier.height(18.dp));Text("TON ASSISTANT PERSONNEL",color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold);Text("Voix • Vision • Traduction hors ligne",color=Color(0xFF8DA5BD),fontSize=12.sp)
 Spacer(Modifier.height(22.dp));Button(onClick=onListen,colors=ButtonDefaults.buttonColors(containerColor=cyan),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth().height(54.dp)){Text("🎙 PARLER À VANILLA",color=bg,fontWeight=FontWeight.Bold)}
 Spacer(Modifier.height(12.dp));OutlinedTextField(value=prompt,onValueChange={prompt=it},modifier=Modifier.fillMaxWidth(),placeholder={Text("Écris ta question ou une phrase…")},shape=RoundedCornerShape(15.dp))
 Spacer(Modifier.height(10.dp));Button(onClick={result=OfflineAssistant.answer(prompt);onSpeak(result)},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp)){Text("DEMANDER À VANILLA (MODE SIMPLE)")}
 Spacer(Modifier.height(10.dp));OutlinedButton(onClick=onSelectModel,modifier=Modifier.fillMaxWidth()){Text("🧠 CHOISIR / IMPORTER UN MODÈLE IA GGUF")}
 Spacer(Modifier.height(10.dp));Button(onClick={if(prompt.isNotBlank()){result="Vanilla réfléchit localement…";onAskLocal(prompt){result=it;onSpeak(it)}}},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF24566B))){Text("LANCER LA VRAIE IA LOCALE",color=Color.White,fontWeight=FontWeight.Bold)}
 Spacer(Modifier.height(10.dp));Box{OutlinedButton(onClick={languageMenu=true},modifier=Modifier.fillMaxWidth()){Text("LANGUE CIBLE : " + languageName(targetCode) + "  ▾")};DropdownMenu(expanded=languageMenu,onDismissRequest={languageMenu=false}){supportedLanguageCodes().forEach{code->DropdownMenuItem(text={Text(languageName(code))},onClick={targetCode=code;languageMenu=false})}}}
 Spacer(Modifier.height(10.dp));OutlinedButton(onClick={if(prompt.isNotBlank()){translating=true;onTranslate(prompt,targetCode){result="Traduction vers " + languageName(targetCode) + " : " + it;translating=false}}},modifier=Modifier.fillMaxWidth()){Text(if(translating)"DÉTECTION + TRADUCTION…" else "↔ TRADUIRE (LANGUE SOURCE AUTO)")}
 Spacer(Modifier.height(10.dp));OutlinedButton(onClick=onCamera,modifier=Modifier.fillMaxWidth()){Text("◎ PRENDRE UNE PHOTO & ANALYSER")}
 Spacer(Modifier.height(18.dp));Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text("RÉPONSE / RÉSULTAT",color=cyan,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(8.dp));Text(result,color=Color.White,fontSize=14.sp)}}
 Spacer(Modifier.height(14.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Tile("◉","VISION","Analyse image",Modifier.weight(1f));Tile("↔","LANGUES","Traduction",Modifier.weight(1f));Tile("⌁","AUDIO","Voix Android",Modifier.weight(1f))}
 Spacer(Modifier.height(18.dp));Text("LOCAL-FIRST • PAS D’API PAYANTE",color=Color(0xFF526B84),fontSize=10.sp);Text("0.2.0 • modules appareil • LLM avancé à intégrer",color=Color(0xFF526B84),fontSize=10.sp)
 }}}
@Composable private fun Tile(icon:String,title:String,subtitle:String,modifier:Modifier=Modifier){Column(modifier.background(panel,RoundedCornerShape(14.dp)).padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(icon,color=cyan,fontSize=22.sp);Text(title,color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(subtitle,color=Color(0xFF8198B0),fontSize=9.sp)}}

private fun supportedLanguageCodes():List<String> = TranslateLanguage.getAllLanguages().sorted()
private fun languageName(code:String):String = when(code){"af"->"Afrikaans";"sq"->"Albanais";"ar"->"Arabe";"be"->"Biélorusse";"bn"->"Bengali";"bg"->"Bulgare";"ca"->"Catalan";"zh"->"Chinois";"hr"->"Croate";"cs"->"Tchèque";"da"->"Danois";"nl"->"Néerlandais";"en"->"Anglais";"et"->"Estonien";"fi"->"Finnois";"fr"->"Français";"gl"->"Galicien";"ka"->"Géorgien";"de"->"Allemand";"el"->"Grec";"gu"->"Gujarati";"he"->"Hébreu";"hi"->"Hindi";"hu"->"Hongrois";"id"->"Indonésien";"it"->"Italien";"ja"->"Japonais";"ko"->"Coréen";"lv"->"Letton";"lt"->"Lituanien";"ms"->"Malais";"no"->"Norvégien";"fa"->"Persan";"pl"->"Polonais";"pt"->"Portugais";"ro"->"Roumain";"ru"->"Russe";"sk"->"Slovaque";"es"->"Espagnol";"sv"->"Suédois";"ta"->"Tamoul";"te"->"Telugu";"th"->"Thaï";"tr"->"Turc";"uk"->"Ukrainien";"ur"->"Ourdou";"vi"->"Vietnamien";else->code.uppercase()}
