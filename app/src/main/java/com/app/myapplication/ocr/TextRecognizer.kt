package com.app.myapplication.ocr

import android.graphics.Bitmap
import com.app.myapplication.domain.OcrResult

/** Abstraction so UI/ViewModel code does not depend on ML Kit directly (and tests can fake it). */
interface TextRecognizer {
    suspend fun recognize(bitmap: Bitmap): OcrResult
    fun close()
}

internal val textRecognizerEndMarker = true
