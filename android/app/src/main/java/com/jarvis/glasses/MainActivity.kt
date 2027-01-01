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
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 13, 23)
        window.navigationBarColor = Color.rgb(8, 13, 23)
        tts = TextToSpeech(this, this)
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
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF78879D.toInt())
            hint = "Adresse IP ESP32"
            textSize = 15f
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
        panel.addView(actionButton("Commande vocale", false) { listen() }, params(bottom = 14))
        panel.addView(label(
            "Dis : prends une photo, état, stop ou aide. La reconnaissance dépend du service vocal installé sur Android.",
            12f, 0xFF8E9DB3.toInt(), false
        ))
        panel.addView(label(
            "Le téléphone est le calculateur. Les modèles IA hors ligne (assistant, vision, OCR et traduction) seront ajoutés dans les prochaines étapes.",
            12f, 0xFF8E9DB3.toInt(), false
        ), params(top = 16))
        return ScrollView(this).apply {
            isFillViewport = true
            addView(panel)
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
                val image: Bitmap = GlassesHttpClient().capture(ip)
                runOnUiThread {
                    preview.setImageBitmap(image)
                    show("Image reçue · " + image.width + " × " + image.height)
                }
            } catch (error: Exception) {
                runOnUiThread { show("Capture impossible · " + (error.message ?: "erreur")) }
            }
        }
    }

    private fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            show("Service vocal Android indisponible")
            speak("La reconnaissance vocale n'est pas disponible.")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 4102)
            return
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
                    VoiceCommandRouter.Action.STOP -> { show("Aucune capture automatique active"); speak("Arrêté.") }
                    VoiceCommandRouter.Action.HELP -> { show("Commandes : photo, état, stop, aide"); speak("Dites photo, état, stop ou aide.") }
                    VoiceCommandRouter.Action.UNKNOWN -> { show("Commande inconnue : " + phrase); speak("Commande non reconnue.") }
                }
            }
            override fun onPartialResults(results: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Parlez à JARVIS")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer?.startListening(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 4102 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) listen()
        else if (requestCode == 4102) show("Autorisation micro refusée")
    }

    private fun show(message: String) { status.text = message }

    private fun speak(message: String) {
        if (ttsReady) tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    override fun onInit(result: Int) {
        ttsReady = result == TextToSpeech.SUCCESS
        if (ttsReady) tts?.language = Locale.FRENCH
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun card(child: TextView) = LinearLayout(this).apply {
        setPadding(dp(15), dp(14), dp(15), dp(14))
        background = shape(0xFF141F30.toInt(), 16)
        addView(child)
    }

    private fun actionButton(value: String, primary: Boolean, action: () -> Unit) =
        Button(this).apply {
            text = value
            isAllCaps = false
            setTextColor(if (primary) 0xFF071417.toInt() else Color.WHITE)
            background = shape(if (primary) 0xFF72E0C0.toInt() else 0xFF1C2B3F.toInt(), 14)
            minHeight = dp(48)
            setOnClickListener { action() }
        }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun params(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
