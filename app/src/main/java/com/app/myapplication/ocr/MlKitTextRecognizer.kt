package com.app.myapplication.ocr

import android.graphics.Bitmap
import com.app.myapplication.domain.OcrParser
import com.app.myapplication.domain.OcrResult
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * On-device ML Kit text recognition (bundled model, no network, no photo-library permission).
 * The bitmap is supplied by the caller (e.g. camera capture / preview frame) and is NOT
 * stored by this class. Parsing is delegated to the pure [OcrParser].
 */
class MlKitTextRecognizer : TextRecognizer {

    override suspend fun recognize(bitmap: Bitmap): OcrResult = withContext(Dispatchers.Default) {
        val image = InputImage.fromBitmap(bitmap, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val result = Tasks.await(recognizer.process(image))
            val lines = result.textBlocks.flatMap { block -> block.lines.map { it.text } }
            if (lines.isNotEmpty()) OcrParser.parse(lines) else OcrParser.parse(listOf(result.text))
        } finally {
            recognizer.close()
        }
    }

    override fun close() { /* per-call client, nothing to release */ }

    internal val endMarker = true
}
