package com.arijeet.cleanscan.core.engine.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.arijeet.cleanscan.core.domain.engine.RedactionEngine
import com.arijeet.cleanscan.core.domain.model.RedactionBox
import com.arijeet.cleanscan.core.domain.model.RedactionMode
import com.arijeet.cleanscan.core.domain.model.RedactionReport
import com.arijeet.cleanscan.core.domain.model.WatermarkSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

/**
 * Irreversible pixel-baking redaction engine.
 * Strictly implements SOLID_MASK and heavy block MOSAIC only (ADR-005: ZERO Gaussian blur).
 */
@Singleton
class KotlinRedactionEngine @Inject constructor(
    private val imageEngine: KotlinImageEngine,
) : RedactionEngine {

    override suspend fun flattenImage(
        sourcePath: String,
        outputPath: String,
        boxes: List<RedactionBox>,
        watermark: WatermarkSpec?,
    ): RedactionReport = withContext(Dispatchers.Default) {
        val strippedTags = imageEngine.inspectSensitiveExifTags(sourcePath)
        val bitmap = BitmapSampling.decodeDownsampled(sourcePath, maxDimensionPx = 3200)
        val mutable = if (bitmap.isMutable) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, true).also {
            bitmap.recycle()
        }
        val canvas = Canvas(mutable)

        boxes.forEach { box ->
            val px = box.bounds.toPixelBounds(mutable.width, mutable.height)
            if (px.width <= 0 || px.height <= 0) return@forEach
            when (box.mode) {
                RedactionMode.SOLID_MASK -> {
                    val paint = Paint().apply {
                        style = Paint.Style.FILL
                        color = box.maskColorArgb.toInt() or (0xFF shl 24)
                    }
                    canvas.drawRect(
                        px.left.toFloat(),
                        px.top.toFloat(),
                        px.right.toFloat(),
                        px.bottom.toFloat(),
                        paint,
                    )
                }
                RedactionMode.MOSAIC -> {
                    bakeIrreversibleMosaic(
                        bitmap = mutable,
                        left = px.left,
                        top = px.top,
                        right = px.right,
                        bottom = px.bottom,
                        blockSize = box.mosaicBlockPx.coerceAtLeast(16),
                    )
                }
            }
        }

        if (watermark != null && watermark.text.isNotBlank()) {
            drawTiledDiagonalWatermark(canvas, mutable.width, mutable.height, watermark)
        }

        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        FileOutputStream(outFile).use { fos ->
            mutable.compress(Bitmap.CompressFormat.JPEG, 93, fos)
        }
        mutable.recycle()

        RedactionReport(
            originalHiddenCharCount = 0,
            finalHiddenCharCount = 0,
            strippedMetadataTags = strippedTags,
            outputSizeBytes = outFile.length(),
            outputSha256Hex = BitmapSampling.sha256Hex(outFile),
        )
    }

    private fun bakeIrreversibleMosaic(
        bitmap: Bitmap,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        blockSize: Int,
    ) {
        val clampedL = left.coerceIn(0, bitmap.width - 1)
        val clampedT = top.coerceIn(0, bitmap.height - 1)
        val clampedR = right.coerceIn(clampedL + 1, bitmap.width)
        val clampedB = bottom.coerceIn(clampedT + 1, bitmap.height)

        var y = clampedT
        while (y < clampedB) {
            val bh = min(blockSize, clampedB - y)
            var x = clampedL
            while (x < clampedR) {
                val bw = min(blockSize, clampedR - x)
                val blockPixels = IntArray(bw * bh)
                bitmap.getPixels(blockPixels, 0, bw, x, y, bw, bh)

                var sumR = 0L
                var sumG = 0L
                var sumB = 0L
                for (p in blockPixels) {
                    sumR += (p shr 16) and 0xFF
                    sumG += (p shr 8) and 0xFF
                    sumB += p and 0xFF
                }
                val count = max(1, blockPixels.size)
                val avgColor = Color.rgb(
                    (sumR / count).toInt(),
                    (sumG / count).toInt(),
                    (sumB / count).toInt(),
                )
                blockPixels.fill(avgColor)
                bitmap.setPixels(blockPixels, 0, bw, x, y, bw, bh)
                x += blockSize
            }
            y += blockSize
        }
    }

    private fun drawTiledDiagonalWatermark(
        canvas: Canvas,
        width: Int,
        height: Int,
        spec: WatermarkSpec,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((spec.opacity * 255).toInt().coerceIn(16, 220), 0, 106, 96)
            textSize = (min(width, height) * 0.042f).coerceAtLeast(24f)
            isFakeBoldText = true
        }
        val textW = paint.measureText(spec.text)
        val stepX = max(textW + 120f, width * spec.spacingFraction)
        val stepY = max(paint.textSize * 4.5f, height * spec.spacingFraction)

        canvas.save()
        canvas.rotate(spec.angleDegrees, width / 2f, height / 2f)
        var y = -height.toFloat()
        while (y < height * 2f) {
            var x = -width.toFloat()
            while (x < width * 2f) {
                canvas.drawText(spec.text, x, y, paint)
                x += stepX
            }
            y += stepY
        }
        canvas.restore()
    }
}
