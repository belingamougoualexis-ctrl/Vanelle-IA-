package com.jarvis.glasses

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.ViewGroup
import android.text.InputType
import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var address: EditText
    private lateinit var preview: ImageView
    private lateinit var translationInput: EditText
    private lateinit var translationResult: TextView
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var wakeWordManager: PorcupineManager? = null
    private lateinit var wakeKeyInput: EditText
    private var lastBitmap: Bitmap? = null
    private lateinit var vision: VisionService
    private lateinit var localAi: LocalAiModels
    private lateinit var chatInput: EditText
    private lateinit var chatOutput: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 13, 23)
        window.navigationBarColor = Color.rgb(8, 13, 23)
        tts = TextToSpeech(this, this)
        vision = VisionService()
        localAi = LocalAiModels(this)
        setContentView(buildScreen())
    }

    private fun buildScreen(): ScrollView {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(30))
            setBackgroundColor(Color.rgb(8, 13, 23))
        }
        panel.addView(label("SMART EYEWEAR SYSTEM", 11f, 0xFF72E0C0.toInt(), true))
        panel.addView(label("JARVIS", 36f, Color.WHITE, true))
        panel.addView(label("GLASSES  /  COMPANION", 12f, 0xFFA0AEC4.toInt(), false))
        status = label("Prêt à connecter les lunettes", 14f, 0xFFD7E0EE.toInt(), false)
        panel.addView(card(status), params(bottom = 18))
        panel.addView(label("CONNEXION", 11f, 0xFFA0AEC4.toInt(), true))
        address = EditText(this).apply {
            setSingleLine(true)
            setText(getSharedPreferences("jarvis", MODE_PRIVATE).getString("address", "192.168.4.1"))
            setTextColor(Color.WHITE); setHintTextColor(0xFF78879D.toInt())
            hint = "Adresse IP ESP32"; textSize = 15f
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = shape(0xFF141F30.toInt(), 14)
        }
        panel.addView(address, params(top = 8, bottom = 8))
        panel.addView(actionButton("Connecter", true) { connect() }, params(bottom = 16))
        panel.addView(label("CAMÉRA", 11f, 0xFFA0AEC4.toInt(), true), params(bottom = 8))
        preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Aperçu caméra des lunettes"
            background = shape(0xFF101928.toInt(), 16)
        }
        panel.addView(preview, LinearLayout.LayoutParams(-1, dp(220)).apply { bottomMargin = dp(10) })
        panel.addView(actionButton("Prendre une photo", true) { capture() }, params(bottom = 8))
        panel.addView(actionButton("Lire le texte (OCR)", false) { runOcr() }, params(bottom = 8))
        panel.addView(actionButton("Décrire les objets", false) { detectObjects() }, params(bottom = 8))
        panel.addView(actionButton("Commande vocale", false) { listen() }, params(bottom = 8))
        wakeKeyInput = EditText(this).apply {
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE); setHintTextColor(0xFF78879D.toInt())
            hint = "Clé Picovoice (à obtenir gratuitement)"
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = shape(0xFF141F30.toInt(), 14)
        }
        panel.addView(wakeKeyInput, params(bottom = 8))
        panel.addView(actionButton("Activer le réveil vocal « Jarvis »", true) {
            startWakeWord()
        }, params(bottom = 16))

        panel.addView(label("ASSISTANT IA LOCAL", 11f, 0xFFA0AEC4.toInt(), true), params(bottom = 8))
        chatInput = EditText(this).apply {
            setTextColor(Color.WHITE); setHintTextColor(0xFF78879D.toInt())
            hint = "Pose une question à JARVIS"; minLines = 2
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = shape(0xFF141F30.toInt(), 14)
        }
        panel.addView(chatInput, params(bottom = 8))
        panel.addView(actionButton("Télécharger Qwen (assistant local)", false) {
            val id = LocalModelManager.download(this, LocalModelManager.qwen)
            show(if (id == -1L) "Qwen est déjà téléchargé." else "Téléchargement Qwen lancé · ID " + id)
        }, params(bottom = 8))
        panel.addView(actionButton("Charger le modèle Qwen", false) {
            if (!LocalModelManager.ready(this, LocalModelManager.qwen)) show("Télécharge d'abord Qwen.")
            else {
                show("Chargement de Qwen en mémoire…")
                worker.execute {
                    try {
                        val ok = localAi.loadAssistant()
                        runOnUiThread { show(if (ok) "Qwen est prêt · IA locale active" else "Échec du chargement de Qwen") }
                    } catch (error: Exception) {
                        runOnUiThread { show(error.message ?: "Erreur Qwen") }
                    }
                }
            }
        }, params(bottom = 8))
        panel.addView(actionButton("Demander à JARVIS", true) { askLocalAssistant() }, params(bottom = 8))
        chatOutput = label("La réponse de l'assistant apparaîtra ici.", 14f, 0xFFD7E0EE.toInt(), false)
        panel.addView(card(chatOutput), params(bottom = 12))
        panel.addView(actionButton("Télécharger Whisper (voix hors ligne)", false) {
            val id = LocalModelManager.download(this, LocalModelManager.whisper)
            show(if (id == -1L) "Whisper est déjà téléchargé." else "Téléchargement Whisper lancé · ID " + id)
        }, params(bottom = 8))
        panel.addView(actionButton("Parler à JARVIS avec Whisper (6 secondes)", false) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 4103)
            } else transcribeWithWhisper()
        }, params(bottom = 16))

        panel.addView(label("TRADUCTION HORS LIGNE", 11f, 0xFFA0AEC4.toInt(), true), params(bottom = 8))
        translationInput = EditText(this).apply {
            setTextColor(Color.WHITE); setHintTextColor(0xFF78879D.toInt())
            hint = "Texte à traduire"; minLines = 2
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = shape(0xFF141F30.toInt(), 14)
        }
        panel.addView(translationInput, params(bottom = 8))
        val languageRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val source = EditText(this).apply {
            setText("fr"); setSingleLine(true); setTextColor(Color.WHITE); textSize = 14f
            hint = "Source"; background = shape(0xFF141F30.toInt(), 12)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val target = EditText(this).apply {
            setText("en"); setSingleLine(true); setTextColor(Color.WHITE); textSize = 14f
            hint = "Cible"; background = shape(0xFF141F30.toInt(), 12)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        languageRow.addView(source, LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(6) })
        languageRow.addView(target, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(6) })
        panel.addView(languageRow, params(bottom = 8))
        panel.addView(actionButton("Traduire", true) {
            val text = translationInput.text.toString().trim()
            if (text.isBlank()) show("Saisis un texte à traduire.")
            else {
                show("Vérification / téléchargement du modèle de langue…")
                OfflineTranslationService().translate(
                    text, source.text.toString().trim(), target.text.toString().trim(),
                    onReady = { runOnUiThread { show("Modèle prêt · traduction sur le téléphone") } },
                    onSuccess = { result -> runOnUiThread {
                        translationResult.text = result
                        show("Traduction terminée · hors ligne après téléchargement du modèle")
                    } },
                    onError = { error -> runOnUiThread { show(error) } }
                )
            }
        }, params(bottom = 8))
        translationResult = label("La traduction apparaîtra ici.", 14f, 0xFFD7E0EE.toInt(), false)
        panel.addView(card(translationResult), params(bottom = 16))
        panel.addView(label(
            "OCR et détection : modèles embarqués, traitement sur l’appareil. Traduction : le premier téléchargement du couple de langues nécessite Internet ; les traductions suivantes se font localement.",
            12f, 0xFF8E9DB3.toInt(), false
        ))
        panel.addView(label(
            "Qwen et Whisper sont exécutés localement après téléchargement. Le premier téléchargement nécessite Internet ; l’assistant et la transcription dédiés fonctionnent ensuite sans API cloud.",
            12f, 0xFF8E9DB3.toInt(), false
        ), params(top = 12))
        return ScrollView(this).apply { isFillViewport = true; addView(panel) }
    }

    private fun askLocalAssistant() {
        val question = chatInput.text.toString().trim()
        if (question.isBlank()) { show("Écris une question."); return }
        if (!LocalModelManager.ready(this, LocalModelManager.qwen)) { show("Télécharge d'abord Qwen."); return }
        show("JARVIS réfléchit localement…")
        worker.execute {
            try {
                val answer = localAi.ask(question)
                runOnUiThread { chatOutput.text = answer; show("Réponse générée sur le téléphone"); speak(answer.take(500)) }
            } catch (error: Exception) {
                runOnUiThread { show(error.message ?: "Erreur de l'assistant local") }
            }
        }
    }

    private fun transcribeWithWhisper() {
        if (!LocalModelManager.ready(this, LocalModelManager.whisper)) { show("Télécharge d'abord Whisper."); return }
        show("Enregistrement · parle pendant 6 secondes…")
        worker.execute {
            try {
                val audio = AudioRecorder.recordPcm16k(6)
                runOnUiThread { show("Transcription Whisper locale…") }
                val transcript = localAi.transcribe(audio, "fr")
                runOnUiThread {
                    chatInput.setText(transcript)
                    translationInput.setText(transcript)
                    when (VoiceCommandRouter.route(transcript)) {
                        VoiceCommandRouter.Action.CAPTURE -> { show("Commande locale : photo"); capture() }
                        VoiceCommandRouter.Action.STATUS -> connect()
                        VoiceCommandRouter.Action.OCR -> runOcr()
                        VoiceCommandRouter.Action.DETECT -> detectObjects()
                        VoiceCommandRouter.Action.STOP -> { show("Aucune action automatique active"); speak("Arrêté.") }
                        VoiceCommandRouter.Action.HELP -> {
                            show("Commandes : photo, lis le texte, décris les objets, état, stop")
                            speak("Dites photo, lis le texte, décris les objets, état ou stop.")
                        }
                        VoiceCommandRouter.Action.UNKNOWN -> {
                            show("Question reconnue · JARVIS prépare une réponse locale")
                            askLocalAssistant()
                        }
                    }
                }
            } catch (error: Exception) {
                runOnUiThread { show(error.message ?: "Erreur de transcription Whisper") }
            }
        }
    }

    private fun connect() {
        val ip = address.text.toString().trim()
        getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("address", ip).apply()
        show("Connexion…")
        worker.execute {
            try {
                val response = GlassesHttpClient().checkHealth(ip)
                runOnUiThread { show("Lunettes accessibles · " + response) }
            } catch (error: Exception) {
                runOnUiThread { show("Connexion impossible · " + (error.message ?: "erreur")) }
            }
        }
    }

    private fun capture() {
        val ip = address.text.toString().trim()
        show("Capture en cours…")
        worker.execute {
            try {
                val image = GlassesHttpClient().capture(ip)
                lastBitmap = image
                runOnUiThread {
                    preview.setImageBitmap(image)
                    show("Image reçue · " + image.width + " × " + image.height)
                }
            } catch (error: Exception) {
                runOnUiThread { show("Capture impossible · " + (error.message ?: "erreur")) }
            }
        }
    }

    private fun runOcr() {
        val bitmap = lastBitmap
        if (bitmap == null) { show("Prends d’abord une photo."); return }
        show("Lecture du texte…")
        vision.readText(bitmap).addOnSuccessListener { text ->
            translationInput.setText(text)
            show("OCR terminé · texte copié dans la zone de traduction")
            speak(text.take(350))
        }.addOnFailureListener { error ->
            show("OCR impossible · " + (error.localizedMessage ?: "erreur"))
        }
    }

    private fun detectObjects() {
        val bitmap = lastBitmap
        if (bitmap == null) { show("Prends d’abord une photo."); return }
        show("Analyse des objets…")
        vision.describeObjects(bitmap).addOnSuccessListener { result ->
            show(result); speak(result.take(300))
        }.addOnFailureListener { error ->
            show("Vision impossible · " + (error.localizedMessage ?: "erreur"))
        }
    }

    private fun listen(fromWakeWord: Boolean = false) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            show("Service vocal Android indisponible"); speak("La reconnaissance vocale n'est pas disponible."); return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 4102); return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { show("J'écoute…") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(value: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { show("Analyse de la commande…") }
            override fun onError(error: Int) {
                show("Erreur de reconnaissance · " + error)
                if (fromWakeWord) restartWakeWord()
            }
            override fun onResults(results: Bundle?) {
                val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                when (VoiceCommandRouter.route(phrase)) {
                    VoiceCommandRouter.Action.CAPTURE -> { speak("Je prends une photo."); capture() }
                    VoiceCommandRouter.Action.STATUS -> connect()
                    VoiceCommandRouter.Action.OCR -> runOcr()
                    VoiceCommandRouter.Action.DETECT -> detectObjects()
                    VoiceCommandRouter.Action.STOP -> { show("Aucune capture automatique active"); speak("Arrêté.") }
                    VoiceCommandRouter.Action.HELP -> {
                        show("Commandes : photo, lis le texte, décris les objets, état, stop")
                        speak("Dites photo, lis le texte, décris les objets, état ou stop.")
                    }
                    VoiceCommandRouter.Action.UNKNOWN -> { show("Commande inconnue : " + phrase); speak("Commande non reconnue.") }
                }
                if (fromWakeWord) restartWakeWord()
            }
            override fun onPartialResults(results: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Parlez à JARVIS")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer?.startListening(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            if (requestCode == 4102) listen()
            if (requestCode == 4103) transcribeWithWhisper()
            if (requestCode == 4104) startWakeWord()
        } else if (requestCode == 4102 || requestCode == 4103 || requestCode == 4104) show("Autorisation micro refusée")
    }

    private fun startWakeWord() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 4104)
            return
        }
        val key = wakeKeyInput.text.toString().trim().ifBlank {
            getSharedPreferences("jarvis", MODE_PRIVATE).getString("picovoice_key", "").orEmpty()
        }
        if (key.isBlank()) {
            show("Ajoute ta clé Picovoice pour activer « Jarvis ».")
            return
        }
        getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("picovoice_key", key).apply()
        try {
            if (wakeWordManager == null) {
                wakeWordManager = PorcupineManager.Builder()
                    .setAccessKey(key)
                    .setKeyword(Porcupine.BuiltInKeyword.JARVIS)
                    .setSensitivity(0.65f)
                    .build(this) {
                        runOnUiThread {
                            show("Mot « Jarvis » détecté · je t'écoute…")
                            speak("Oui, je vous écoute.")
                            try { wakeWordManager?.stop() } catch (_: Exception) {}
                            listen(fromWakeWord = true)
                        }
                    }
            }
            wakeWordManager?.start()
            show("Réveil vocal actif · dis « Jarvis »")
        } catch (error: Exception) {
            wakeWordManager?.delete()
            wakeWordManager = null
            show("Activation vocale impossible · " + (error.message ?: "vérifie la clé Picovoice"))
        }
    }

    private fun restartWakeWord() {
        try {
            wakeWordManager?.start()
            show("Je reste à l'écoute · dis « Jarvis »")
        } catch (error: Exception) {
            show("Réveil vocal arrêté · " + (error.message ?: "erreur"))
        }
    }

    private fun show(message: String) { status.text = message }
    private fun speak(message: String) {
        if (ttsReady && message.isNotBlank()) tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }
    override fun onInit(result: Int) {
        ttsReady = result == TextToSpeech.SUCCESS
        if (ttsReady) tts?.language = Locale.FRENCH
    }
    override fun onDestroy() {
        recognizer?.destroy(); wakeWordManager?.stop(); wakeWordManager?.delete(); wakeWordManager = null
        vision.close(); localAi.close(); tts?.stop(); tts?.shutdown()
        worker.shutdownNow(); super.onDestroy()
    }
    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
    private fun card(child: TextView) = LinearLayout(this).apply {
        setPadding(dp(15), dp(14), dp(15), dp(14))
        background = shape(0xFF141F30.toInt(), 16); addView(child)
    }
    private fun actionButton(value: String, primary: Boolean, action: () -> Unit) =
        Button(this).apply {
            text = value; isAllCaps = false
            setTextColor(if (primary) 0xFF071417.toInt() else Color.WHITE)
            background = shape(if (primary) 0xFF72E0C0.toInt() else 0xFF1C2B3F.toInt(), 14)
            minHeight = dp(48); setOnClickListener { action() }
        }
    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun params(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(top); bottomMargin = dp(bottom)
        }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
