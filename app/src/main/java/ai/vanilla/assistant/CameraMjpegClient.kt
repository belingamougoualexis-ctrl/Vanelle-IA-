package ai.vanilla.assistant

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/** Receives MJPEG from JARVIS ESP32-S3-CAM firmware. Phone must join camera Wi-Fi first. */
class CameraMjpegClient(
    private val streamUrl: String = "http://192.168.4.1:81/stream",
    private val onFrame: (Bitmap) -> Unit,
    private val onError: (Throwable) -> Unit = {}
) {
    private val running = AtomicBoolean(false)
    @Volatile private var worker: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        worker = Thread({
            var connection: HttpURLConnection? = null
            try {
                connection = URL(streamUrl).openConnection() as HttpURLConnection
                connection.connectTimeout = 8000
                connection.readTimeout = 20000
                connection.setRequestProperty("Accept", "multipart/x-mixed-replace")
                connection.connect()
                if (connection.responseCode != HttpURLConnection.HTTP_OK)
                    error("Camera HTTP error: \${connection.responseCode}")
                val input = BufferedInputStream(connection.inputStream)
                while (running.get()) {
                    val headers = readHeaders(input) ?: break
                    val length = headers["content-length"]?.toIntOrNull()
                        ?: error("MJPEG frame missing Content-Length")
                    if (length <= 0 || length > 8 * 1024 * 1024) error("Invalid JPEG frame length: $length")
                    val bytes = ByteArray(length)
                    readFully(input, bytes)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: error("Received frame is not a valid JPEG")
                    if (running.get()) onFrame(bitmap) else bitmap.recycle()
                    consumeLine(input)
                }
            } catch (t: Throwable) {
                if (running.get()) onError(t)
            } finally {
                connection?.disconnect()
                running.set(false)
            }
        }, "jarvis-mjpeg-camera").apply { isDaemon = true; start() }
    }

    fun stop() {
        running.set(false)
        worker?.interrupt()
        worker = null
    }

    private fun readHeaders(input: BufferedInputStream): Map<String, String>? {
        val result = mutableMapOf<String, String>()
        var sawHeader = false
        while (running.get()) {
            val line = readLine(input) ?: return null
            if (line.isEmpty()) return if (sawHeader) result else null
            if (line.startsWith("--")) continue
            val split = line.indexOf(':')
            if (split > 0) {
                result[line.substring(0, split).trim().lowercase()] = line.substring(split + 1).trim()
                sawHeader = true
            }
        }
        return null
    }

    private fun readLine(input: BufferedInputStream): String? {
        val out = ByteArrayOutputStream()
        while (running.get()) {
            val b = input.read()
            if (b < 0) return if (out.size() == 0) null else out.toString(Charsets.US_ASCII.name())
            if (b == 10) break
            if (b != 13) out.write(b)
            if (out.size() > 4096) error("MJPEG header line too long")
        }
        return out.toString(Charsets.US_ASCII.name())
    }

    private fun readFully(input: BufferedInputStream, buffer: ByteArray) {
        var offset = 0
        while (offset < buffer.size && running.get()) {
            val count = input.read(buffer, offset, buffer.size - offset)
            if (count < 0) error("Camera stream ended mid-frame")
            offset += count
        }
        if (offset != buffer.size) error("Camera stream stopped")
    }

    private fun consumeLine(input: BufferedInputStream) {
        if (!running.get()) return
        var b = input.read()
        if (b == 13) b = input.read()
        if (b != 10 && b >= 0) error("Malformed MJPEG frame separator")
    }
}
