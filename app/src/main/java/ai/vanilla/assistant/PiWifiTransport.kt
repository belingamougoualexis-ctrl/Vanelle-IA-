package ai.vanilla.assistant

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.URI
import java.net.URL

/**
 * Wi-Fi transport contract for the Raspberry Pi glasses runtime.
 *
 * The Pi service must implement POST /api/v1/config and return
 * {"applied":true,"message":"..."} only after applying the settings.
 * Plain HTTP is deliberately restricted to private LAN hosts.
 */
object PiWifiTransport {
    fun syncConfiguration(
        context: Context,
        baseUrl: String,
        pairingToken: String
    ): String {
        require(pairingToken.length >= 16) { "Le jeton de liaison doit contenir au moins 16 caractères." }
        val uri = URI(baseUrl.trim().trimEnd('/') + "/api/v1/config")
        require(uri.scheme == "https" || uri.scheme == "http") { "Utilisez une adresse HTTPS ou une adresse HTTP du réseau local." }
        require(uri.host != null && uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "Adresse du Raspberry Pi invalide."
        }
        if (uri.scheme == "http") {
            require(isPrivateLanHost(uri.host)) {
                "HTTP est autorisé uniquement sur le réseau local privé. Utilisez HTTPS pour une autre adresse."
            }
        }

        val prefs = context.getSharedPreferences("vanilla_companion", Context.MODE_PRIVATE)
        val payload = JSONObject()
            .put("schema_version", 1)
            .put("assistant_enabled", prefs.getBoolean("assistant_enabled", true))
            .put("voice_control_enabled", prefs.getBoolean("voice_control_enabled", true))
            .put("spoken_responses_enabled", prefs.getBoolean("voice_enabled", true))
            .put("translation_enabled", prefs.getBoolean("translation_enabled", true))
            .put("preferred_language", prefs.getString("language", "Français"))
            .put("transport", "wifi")
            .put("source", "vanilla-android-companion")

        val connection = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 7000
            readTimeout = 10000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $pairingToken")
        }

        try {
            connection.outputStream.use { stream ->
                stream.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            val status = connection.responseCode
            val responseStream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("Le Raspberry Pi a répondu HTTP $status.")
            }
            val acknowledgement = JSONObject(response)
            if (!acknowledgement.optBoolean("applied", false)) {
                throw IllegalStateException("Le Raspberry Pi n'a pas confirmé l'application des réglages.")
            }
            return acknowledgement.optString("message").ifBlank { "Réglages appliqués et confirmés par le Raspberry Pi." }
        } finally {
            connection.disconnect()
        }
    }

    private fun isPrivateLanHost(host: String): Boolean {
        if (host.endsWith(".local", ignoreCase = true) || host.equals("localhost", true)) return true
        val address = runCatching { java.net.InetAddress.getByName(host) }.getOrNull() ?: return false
        if (address.isLoopbackAddress || address.isSiteLocalAddress) return true
        if (address !is Inet4Address) return false
        val bytes = address.address.map { it.toInt() and 0xff }
        return bytes[0] == 10 ||
            (bytes[0] == 172 && bytes[1] in 16..31) ||
            (bytes[0] == 192 && bytes[1] == 168)
    }
}
