package com.arijeet.cleanscan.core.engine.media

import android.graphics.Rect
import com.arijeet.cleanscan.core.domain.engine.OcrEngine
import com.arijeet.cleanscan.core.domain.model.NormalizedRect
import com.arijeet.cleanscan.core.domain.model.OcrBlock
import com.arijeet.cleanscan.core.domain.model.OcrElement
import com.arijeet.cleanscan.core.domain.model.OcrLine
import com.arijeet.cleanscan.core.domain.model.OcrResult
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 100% offline bundled ML Kit Text Recognition v2 + Barcode/QR scanner.
 */
@Singleton
class MlKitOcrEngine @Inject constructor() : OcrEngine {

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val barcodeScanner by lazy {
        BarcodeScanning.getClient()
    }

    override suspend fun recognizeImage(sourcePath: String): OcrResult = withContext(Dispatchers.Default) {
        val bitmap = BitmapSampling.decodeDownsampled(sourcePath, maxDimensionPx = 2048)
        val width = bitmap.width.toFloat().coerceAtLeast(1f)
        val height = bitmap.height.toFloat().coerceAtLeast(1f)
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        try {
            val visionText = textRecognizer.process(inputImage).awaitTask()
            val barcodes = barcodeScanner.process(inputImage).awaitTask()

            val blocks = visionText.textBlocks.map { block ->
                OcrBlock(
                    text = block.text,
                    bounds = block.boundingBox.toNormalized(width, height),
                    lines = block.lines.map { line ->
                        OcrLine(
                            text = line.text,
                            bounds = line.boundingBox.toNormalized(width, height),
                            elements = line.elements.map { elem ->
                                OcrElement(
                                    text = elem.text,
                                    bounds = elem.boundingBox.toNormalized(width, height),
                                    confidence = elem.confidence ?: 1f,
                                )
                            },
                        )
                    },
                )
            }

            val qrBoxes = barcodes.mapNotNull { barcode ->
                barcode.boundingBox?.toNormalized(width, height)
            }

            OcrResult(
                fullText = visionText.text,
                blocks = blocks,
                qrBoxes = qrBoxes,
                script = "latin",
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun Rect?.toNormalized(imgW: Float, imgH: Float): NormalizedRect {
        if (this == null) return NormalizedRect(0f, 0f, 0f, 0f)
        return NormalizedRect.clamped(
            left = left / imgW,
            top = top / imgH,
            right = right / imgW,
            bottom = bottom / imgH,
        )
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result -> cont.resume(result) }
        addOnFailureListener { ex -> cont.resumeWithException(ex) }
        addOnCanceledListener { cont.cancel() }
    }
}
