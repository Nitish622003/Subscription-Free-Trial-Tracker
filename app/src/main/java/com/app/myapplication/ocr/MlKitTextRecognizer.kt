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
 * On-device ML Kit text recognition. The recognition model is delivered and cached by
 * Google Play services (same model/accuracy as the bundled variant, but without the
 * ~39 MB of native libraries in the APK). No network permission beyond Play services'
 * own model download, and no photo-library permission.
 * The bitmap is supplied by the caller (e.g. camera capture / preview frame) and is NOT
 * stored by this class. Parsing is delegated to the pure [OcrParser].
 *
 * Uses a dedicated single-lane dispatcher so blocking Tasks.await never parks a shared
 * Dispatchers.Default worker thread.
 */
class MlKitTextRecognizer : TextRecognizer {

    override suspend fun recognize(bitmap: Bitmap): OcrResult = withContext(ocrDispatcher) {
        require(!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) { "Invalid image" }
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

    private companion object {
        val ocrDispatcher = Dispatchers.IO.limitedParallelism(1)
    }
}
