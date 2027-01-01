package com.jarvis.glasses

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var downloadDetails: TextView
    private lateinit var downloadBar: ProgressBar
    private val uiHandler = Handler(Looper.getMainLooper())
    private val activeDownloads = linkedMapOf<Long, LocalModelManager.Model>()
    private val downloadSamples = mutableMapOf<Long, Pair<Long, Long>>()
    private lateinit var address: EditText
    private lateinit var preview: ImageView
    private lateinit var translationInput: EditText
    private lateinit var translationResult: TextView
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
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
        panel.addView(card(status), params(bottom = 8))
        downloadDetails = label("Aucun téléchargement en cours.", 12f, 0xFF8E9DB3.toInt(), false)
        downloadBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; visibility = android.view.View.GONE
        }
        panel.addView(downloadBar, params(bottom = 4))
        panel.addView(card(downloadDetails), params(bottom = 18))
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
        panel.addView(actionButton("Commande vocale", false) { listen() }, params(bottom = 16))

        panel.addView(label("ASSISTANT IA LOCAL", 11f, 0xFFA0AEC4.toInt(), true), params(bottom = 8))
        chatInput = EditText(this).apply {
            setTextColor(Color.WHITE); setHintTextColor(0xFF78879D.toInt())
            hint = "Pose une question à JARVIS"; minLines = 2
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = shape(0xFF141F30.toInt(), 14)
        }
        panel.addView(chatInput, params(bottom = 8))
        panel.addView(actionButton("Télécharger Qwen (assistant local)", false) {
            startModelDownload(LocalModelManager.qwen)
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
            startModelDownload(LocalModelManager.whisper)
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


    private fun startModelDownload(model: LocalModelManager.Model) {
        if (LocalModelManager.ready(this, model)) {
            show(model.title + " est déjà téléchargé et prêt.")
            downloadDetails.text = model.title + " · fichier local vérifié"
            downloadBar.visibility = android.view.View.VISIBLE
            downloadBar.isIndeterminate = false
            downloadBar.progress = 100
            return
        }
        val id = LocalModelManager.download(this, model)
        if (id <= 0L) { show("Impossible de lancer le téléchargement de " + model.title); return }
        activeDownloads[id] = model
        downloadSamples[id] = android.os.SystemClock.elapsedRealtime() to 0L
        downloadBar.visibility = android.view.View.VISIBLE
        downloadBar.isIndeterminate = false
        downloadBar.progress = 0
        downloadDetails.text = model.title + " · démarrage du téléchargement…"
        show("Téléchargement démarré : " + model.title)
        uiHandler.removeCallbacks(downloadMonitor)
        uiHandler.post(downloadMonitor)
    }

    private val downloadMonitor = object : Runnable {
        override fun run() {
            val manager = getSystemService(DOWNLOAD_SERVICE) as android.app.DownloadManager
            val lines = mutableListOf<String>()
            var firstPercent = 0
            for ((id, model) in activeDownloads.toMap()) {
                val cursor = manager.query(android.app.DownloadManager.Query().setFilterById(id))
                try {
                    if (cursor == null || !cursor.moveToFirst()) {
                        lines += model.title + " · attente des informations du système"
                        continue
                    }
                    val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)).coerceAtLeast(0L)
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val state = cursor.getInt(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_STATUS))
                    val now = android.os.SystemClock.elapsedRealtime()
                    val previous = downloadSamples[id] ?: (now to downloaded)
                    val elapsed = ((now - previous.first).coerceAtLeast(1L)) / 1000.0
                    val speed = ((downloaded - previous.second).coerceAtLeast(0L) / elapsed).toLong()
                    downloadSamples[id] = now to downloaded
                    val percent = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else -1
                    if (firstPercent == 0 && percent >= 0) firstPercent = percent
                    val amount = String.format(Locale.US, "%.1f", downloaded / 1048576.0) + " Mo"
                    val size = if (total > 0L) " / " + String.format(Locale.US, "%.1f", total / 1048576.0) + " Mo" else " / taille inconnue"
                    val speedText = if (speed > 0L) String.format(Locale.US, "%.2f Mo/s", speed / 1048576.0) else "calcul de la vitesse…"
                    val eta = if (total > downloaded && speed > 0L) {
                        val seconds = (total - downloaded) / speed
                        val remaining = if (seconds >= 3600) "$" + "{seconds / 3600} h $" + "{(seconds % 3600) / 60} min" else if (seconds >= 60) "$" + "{seconds / 60} min $" + "{seconds % 60} s" else "$" + "seconds s"
                        " · reste " + remaining
                    } else ""
                    when (state) {
                        android.app.DownloadManager.STATUS_SUCCESSFUL -> {
                            lines += model.title + " · TERMINÉ · " + amount
                            activeDownloads.remove(id); downloadSamples.remove(id)
                        }
                        android.app.DownloadManager.STATUS_FAILED -> {
                            val reason = cursor.getInt(cursor.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_REASON))
                            lines += model.title + " · ÉCHEC · code " + reason
                            activeDownloads.remove(id); downloadSamples.remove(id)
                        }
                        android.app.DownloadManager.STATUS_PAUSED -> lines += model.title + " · EN PAUSE · " + amount + size + " · " + speedText
                        android.app.DownloadManager.STATUS_PENDING -> lines += model.title + " · EN ATTENTE · " + amount + size
                        else -> lines += model.title + " · " + (if (percent >= 0) "$" + "percent %" else "téléchargement") + " · " + amount + size + " · " + speedText + eta
                    }
                } finally { cursor?.close() }
            }
            if (lines.isNotEmpty()) downloadDetails.text = lines.joinToString("\n")
            if (activeDownloads.isNotEmpty()) {
                downloadBar.isIndeterminate = false
                downloadBar.progress = firstPercent
                uiHandler.postDelayed(this, 1000L)
            } else {
                downloadBar.progress = 100
                if (lines.any { it.contains("ÉCHEC") }) show("Un téléchargement a échoué. Consulte le détail affiché.")
                else if (lines.any { it.contains("TERMINÉ") }) show("Téléchargement terminé · modèle enregistré sur l'appareil.")
            }
        }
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

    private fun listen() {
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
            override fun onError(error: Int) { show("Erreur de reconnaissance · " + error) }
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
        } else if (requestCode == 4102 || requestCode == 4103) show("Autorisation micro refusée")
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
        uiHandler.removeCallbacks(downloadMonitor)
        recognizer?.destroy(); vision.close(); localAi.close(); tts?.stop(); tts?.shutdown()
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
