package com.jarvis.glasses

import android.graphics.Bitmap
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/** OCR and object detection use bundled ML Kit models and run on-device. */
class VisionService {
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val objectDetector = ObjectDetection.getClient(
        ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
            .enableMultipleObjects()
            .enableClassification()
            .build()
    )

    fun readText(bitmap: Bitmap): Task<String> =
        textRecognizer.process(InputImage.fromBitmap(bitmap, 0)).continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("OCR failed")
            task.result.text.trim().ifBlank { "Aucun texte détecté." }
        }

    fun describeObjects(bitmap: Bitmap): Task<String> =
        objectDetector.process(InputImage.fromBitmap(bitmap, 0)).continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("Vision failed")
            val objects = task.result
            if (objects.isEmpty()) return@continueWith "Aucun objet reconnu."
            objects.mapIndexed { index, detected ->
                val labels = detected.labels.joinToString { item ->
                    item.text + " (" + (item.confidence * 100).toInt() + "%)"
                }.ifBlank { "objet sans catégorie" }
                (index + 1).toString() + ". " + labels
            }.joinToString("\n")
        }

    fun close() {
        textRecognizer.close()
        objectDetector.close()
    }
}
