package ai.vanilla.assistant
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
 private var visionResult by mutableStateOf("")
 private var visionImagePath by mutableStateOf("")
 private var cameraOutputUri:Uri?=null
 private var cameraOutputFile:File?=null
 private val micPermissionLauncher=registerForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)startOfflineSpeech()else speak("Autorise le microphone pour utiliser la reconnaissance vocale hors ligne.")}
 private val cameraPermissionLauncher=registerForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)launchCamera()else speak("Autorise la caméra pour analyser une image.")}
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState);tts=TextToSpeech(this,this)
  setContent{VanillaApp(voiceResult=voiceResult,visionResult=visionResult,visionImagePath=visionImagePath,onSpeak={speak(it)},onListen={startSpeech()},onCamera={openCamera()},onTranslate={s,target,done->HybridTranslationEngine.translate(this,s,target,done)})}
 }
 override fun onInit(status:Int){if(status==TextToSpeech.SUCCESS)tts?.language=Locale.getDefault()}
 private fun speak(s:String){tts?.speak(s,TextToSpeech.QUEUE_FLUSH,null,"vanilla-utterance")}
 private fun startSpeech(){
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);return}
  startOfflineSpeech()
 }
 private fun startOfflineSpeech(){
  OfflineSpeechEngine.start(this,object:OfflineSpeechEngine.Listener{
   override fun onText(text:String){voiceResult=text}
   override fun onError(message:String){speak("Reconnaissance vocale : $message")}
  })
 }
 private fun openCamera(){
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){cameraPermissionLauncher.launch(Manifest.permission.CAMERA);return}
  launchCamera()
 }
 private fun launchCamera(){
  try{
   val photo=File(cacheDir,"vanilla-${System.currentTimeMillis()}.jpg")
   cameraOutputFile=photo
   cameraOutputUri=FileProvider.getUriForFile(this,"$packageName.fileprovider",photo)
   cameraLauncher.launch(cameraOutputUri!!)
  }catch(error:Exception){speak("Caméra indisponible : ${error.message ?: "erreur"}")}
 }
 private val cameraLauncher=registerForActivityResult(ActivityResultContracts.TakePicture()){saved->
  if(saved){
   val photoFile=cameraOutputFile
   voiceResult=""
   visionImagePath=photoFile?.absolutePath.orEmpty()
   val bitmap=cameraOutputUri?.let{uri->contentResolver.openInputStream(uri)?.use{stream->BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply{inSampleSize=4})}}
   if(bitmap!=null)OfflineVisionEngine.analyze(this,bitmap){message->visionResult=message;speak(message)}
   else speak("Impossible de lire la photo capturée.")
  }
 }
 private fun translateAnyLanguage(text:String,targetCode:String,done:(String)->Unit){
  val detector=LanguageIdentification.getClient()
  detector.identifyLanguage(text).addOnSuccessListener{sourceTag->
   val source=TranslateLanguage.fromLanguageTag(sourceTag);val target=TranslateLanguage.fromLanguageTag(targetCode)
   if(source==null||target==null){done("Langue source ou cible non prise en charge.");return@addOnSuccessListener}
   if(source==target){done("Le texte semble déjà être dans cette langue.");return@addOnSuccessListener}
   val translator=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build())
   translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).addOnSuccessListener{
    translator.translate(text).addOnSuccessListener{done(it)}.addOnFailureListener{done("Erreur de traduction.")}
   }.addOnFailureListener{done("Téléchargement du modèle requis. Vérifie ta connexion.")}
  }.addOnFailureListener{done("Détection automatique de langue impossible.")}
 }
 override fun onDestroy(){OfflineSpeechEngine.stop();tts?.shutdown();super.onDestroy()}
}
@Composable private fun VanillaApp(voiceResult:String,visionResult:String,visionImagePath:String,onSpeak:(String)->Unit,onListen:()->Unit,onCamera:()->Unit,onTranslate:(String,String,(String)->Unit)->Unit){
 var chatOpen by remember{mutableStateOf(false)};var prompt by remember{mutableStateOf("")}
 var result by remember{mutableStateOf("Vanilla est prête. Pose une question ou lance une fonction.")}
 var translating by remember{mutableStateOf(false)};var targetCode by remember{mutableStateOf(TranslateLanguage.FRENCH)}
 var languageMenu by remember{mutableStateOf(false)}
 LaunchedEffect(voiceResult){if(voiceResult.isNotBlank()){chatOpen=true}}
 MaterialTheme(colorScheme=darkColorScheme(primary=cyan,background=bg,surface=panel)){
  Surface(Modifier.fillMaxSize(),color=bg){
   if(chatOpen) VanillaChatScreen(context=androidx.compose.ui.platform.LocalContext.current,onBack={chatOpen=false},onSpeak=onSpeak,initialPrompt=if(voiceResult.isNotBlank()) voiceResult else if(visionResult.isNotBlank()) "Décris cette photo : les objets, la scène, les détails visibles et le texte. Distingue ce qui est certain de ce qui est incertain." else "",initialContext=visionResult,initialImagePath=visionImagePath)
   else Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101E33),bg))).verticalScroll(rememberScrollState()).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f)){Text("VANILLA",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp);Text("AI ASSISTANT • SMART GLASSES",color=cyan,fontSize=10.sp)}
     Text("● ACTIVE",color=Color(0xFF7EF0B3),fontSize=11.sp)
    }
    Spacer(Modifier.height(30.dp))
    Box(Modifier.size(155.dp).background(Color(0xFF142C40),CircleShape),contentAlignment=Alignment.Center){
     Box(Modifier.size(120.dp).background(Color(0xFF1D4559),CircleShape),contentAlignment=Alignment.Center){Text("V",color=cyan,fontSize=65.sp,fontWeight=FontWeight.Light)}
    }
    Spacer(Modifier.height(18.dp));Text("TON ASSISTANT PERSONNEL",color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
    Text("Voix française hors ligne • Vision • OCR • Traduction",color=Color(0xFF8DA5BD),fontSize=12.sp)
    Spacer(Modifier.height(22.dp))
    Button(onClick=onListen,colors=ButtonDefaults.buttonColors(containerColor=cyan),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth().height(54.dp)){Text("🎙 PARLER À VANILLA",color=bg,fontWeight=FontWeight.Bold)}
    Spacer(Modifier.height(12.dp));OutlinedTextField(value=prompt,onValueChange={prompt=it},modifier=Modifier.fillMaxWidth(),placeholder={Text("Écris ta question ou une phrase…")},shape=RoundedCornerShape(15.dp))
    Spacer(Modifier.height(10.dp));Button(onClick={result=OfflineAssistant.answer(prompt);onSpeak(result)},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp)){Text("DEMANDER À VANILLA (MODE LOCAL LIMITÉ)")}
    Spacer(Modifier.height(10.dp));Button(onClick={chatOpen=true},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF24566B))){Text("💬 OUVRIR LE CHAT VANILLA",color=Color.White,fontWeight=FontWeight.Bold)}
    Spacer(Modifier.height(10.dp));Box{
     OutlinedButton(onClick={languageMenu=true},modifier=Modifier.fillMaxWidth()){Text("LANGUE CIBLE : "+languageName(targetCode)+"  ▾")}
     DropdownMenu(expanded=languageMenu,onDismissRequest={languageMenu=false}){supportedLanguageCodes().forEach{code->DropdownMenuItem(text={Text(languageName(code))},onClick={targetCode=code;languageMenu=false})}}
    }
    Spacer(Modifier.height(10.dp));OutlinedButton(onClick={if(prompt.isNotBlank()){translating=true;onTranslate(prompt,targetCode){result="Traduction vers "+languageName(targetCode)+" : "+it;translating=false}}},modifier=Modifier.fillMaxWidth()){Text(if(translating)"DÉTECTION + TRADUCTION…" else "↔ TRADUIRE (LANGUE SOURCE AUTO)")}
    Spacer(Modifier.height(10.dp));OutlinedButton(onClick=onCamera,modifier=Modifier.fillMaxWidth()){Text("◎ PRENDRE UNE PHOTO & ANALYSER")}
    if(visionResult.isNotBlank()){Spacer(Modifier.height(14.dp));Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text("OBSERVATIONS DE LA PHOTO",color=cyan,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(8.dp));Text(visionResult,color=Color.White,fontSize=13.sp);Spacer(Modifier.height(8.dp));OutlinedButton(onClick={chatOpen=true},modifier=Modifier.fillMaxWidth()){Text("POSER UNE QUESTION SUR CETTE PHOTO")}}}}
    Spacer(Modifier.height(18.dp));Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text("RÉPONSE / RÉSULTAT",color=cyan,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(8.dp));Text(result,color=Color.White,fontSize=14.sp)}}
    Spacer(Modifier.height(14.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Tile("◉","VISION","Analyse image",Modifier.weight(1f));Tile("↔","LANGUES","Traduction",Modifier.weight(1f));Tile("⌁","AUDIO","Voix Android",Modifier.weight(1f))}
    Spacer(Modifier.height(18.dp));Text("LOCAL-FIRST • AUCUNE API CLOUD",color=Color(0xFF526B84),fontSize=10.sp)
    Text("0.5.0 • reconnaissance vocale et visuelle locale",color=Color(0xFF526B84),fontSize=10.sp)
   }
  }
 }
}
@Composable private fun Tile(icon:String,title:String,subtitle:String,modifier:Modifier=Modifier){
 Column(modifier.background(panel,RoundedCornerShape(14.dp)).padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(icon,color=cyan,fontSize=22.sp);Text(title,color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(subtitle,color=Color(0xFF8198B0),fontSize=9.sp)}
}
private fun supportedLanguageCodes():List<String> = (TranslateLanguage.getAllLanguages() + listOf("af","am","ar","ast","az","ba","be","bg","bn","br","bs","ca","ceb","cs","cy","da","de","el","en","es","et","fa","ff","fi","fr","fy","ga","gd","gl","gu","ha","he","hi","hr","ht","hu","hy","id","ig","ilo","is","it","ja","jv","ka","kk","km","kn","ko","lb","lg","ln","lo","lt","lv","mg","mk","ml","mn","mr","ms","my","ne","nl","no","ns","oc","or","pa","pl","ps","pt","ro","ru","sd","si","sk","sl","so","sq","sr","ss","su","sv","sw","ta","th","tl","tn","tr","uk","ur","uz","vi","wo","xh","yi","yo","zh","zu")).distinct().sorted()
private fun languageName(code:String):String = when(code){
 "af"->"Afrikaans";"sq"->"Albanais";"ar"->"Arabe";"be"->"Biélorusse";"bn"->"Bengali";"bg"->"Bulgare";"ca"->"Catalan";"zh"->"Chinois";"hr"->"Croate";"cs"->"Tchèque";"da"->"Danois";"nl"->"Néerlandais";"en"->"Anglais";"et"->"Estonien";"fi"->"Finnois";"fr"->"Français";"gl"->"Galicien";"ka"->"Géorgien";"de"->"Allemand";"el"->"Grec";"gu"->"Gujarati";"he"->"Hébreu";"hi"->"Hindi";"hu"->"Hongrois";"id"->"Indonésien";"it"->"Italien";"ja"->"Japonais";"ko"->"Coréen";"lv"->"Letton";"lt"->"Lituanien";"ms"->"Malais";"no"->"Norvégien";"fa"->"Persan";"pl"->"Polonais";"pt"->"Portugais";"ro"->"Roumain";"ru"->"Russe";"sk"->"Slovaque";"es"->"Espagnol";"sv"->"Suédois";"ta"->"Tamoul";"te"->"Telugu";"th"->"Thaï";"tr"->"Turc";"uk"->"Ukrainien";"ur"->"Ourdou";"vi"->"Vietnamien";else->code.uppercase()
}
