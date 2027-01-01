package com.jarvis.glasses
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.max
object AudioRecorder {
    fun recordPcm16k(seconds: Int = 6): FloatArray {
        val rate = 16_000
        val minBuffer = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        require(minBuffer > 0) { "Enregistrement audio indisponible." }
        val recorder = AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, max(minBuffer, rate * 2))
        check(recorder.state == AudioRecord.STATE_INITIALIZED) { "Impossible d'initialiser le microphone." }
        val samples = ShortArray(rate * seconds)
        val buffer = ShortArray(max(1024, minBuffer / 2))
        var offset = 0
        try {
            recorder.startRecording()
            while (offset < samples.size) {
                val n = recorder.read(buffer, 0, minOf(buffer.size, samples.size - offset))
                if (n < 0) throw IllegalStateException("Erreur microphone : " + n)
                if (n > 0) { System.arraycopy(buffer, 0, samples, offset, n); offset += n }
            }
        } finally {
            try { recorder.stop() } catch (_: Exception) {}
            recorder.release()
        }
        return FloatArray(offset) { i -> samples[i] / 32768.0f }
    }
}
