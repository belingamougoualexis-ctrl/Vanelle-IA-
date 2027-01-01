package com.jarvis.glasses

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class GlassesHttpClient {
    fun checkHealth(address: String): String {
        return request(address, "/health", 4_000) { connection ->
            if (connection.responseCode !in 200..299) {
                throw IOException("Réponse ESP32 : HTTP " + connection.responseCode)
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        }
    }

    fun capture(address: String): Bitmap {
        return request(address, "/capture", 8_000) { connection ->
            if (connection.responseCode !in 200..299) {
                throw IOException("Capture refusée : HTTP " + connection.responseCode)
            }
            val bitmap = connection.inputStream.use { BitmapFactory.decodeStream(it) }
            bitmap ?: throw IOException("Réponse caméra JPEG invalide")
        }
    }

    private fun <T> request(address: String, path: String, timeout: Int, block: (HttpURLConnection) -> T): T {
        val host = address.trim().removePrefix("http://").removePrefix("https://").removeSuffix("/")
        if (host != "192.168.4.1") {
            throw IOException("Adresse locale attendue : 192.168.4.1")
        }
        val connection = URL("http://" + host + path).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 3_000
        connection.readTimeout = timeout
        connection.useCaches = false
        connection.setRequestProperty("Accept", if (path == "/capture") "image/jpeg" else "application/json")
        try {
            connection.connect()
            return block(connection)
        } finally {
            connection.disconnect()
        }
    }
}
