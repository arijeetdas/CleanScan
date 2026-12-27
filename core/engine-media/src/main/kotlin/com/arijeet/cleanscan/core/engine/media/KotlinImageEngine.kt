package com.arijeet.cleanscan.core.engine.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.exifinterface.media.ExifInterface
import com.arijeet.cleanscan.core.domain.engine.ImageEngine
import com.arijeet.cleanscan.core.domain.model.NormalizedPoint
import com.arijeet.cleanscan.core.domain.model.ScanFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class KotlinImageEngine @Inject constructor() : ImageEngine {

    override suspend fun applyFilter(
        sourcePath: String,
        outputPath: String,
        filter: ScanFilter,
        rotationDegrees: Int,
    ): Long = withContext(Dispatchers.Default) {
        val src = BitmapSampling.decodeDownsampled(sourcePath)
        val rotated = if (rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true).also {
                if (it !== src) src.recycle()
            }
        } else {
            src
        }

        val outBitmap = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val colorMatrix = when (filter) {
            ScanFilter.ORIGINAL -> null
            ScanFilter.GRAYSCALE -> ColorMatrix().apply { setSaturation(0f) }
            ScanFilter.MAGIC_COLOR -> ColorMatrix(
                floatArrayOf(
                    1.18f, 0f, 0f, 0f, -12f,
                    0f, 1.18f, 0f, 0f, -12f,
                    0f, 0f, 1.18f, 0f, -12f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            ScanFilter.CRISP_BW -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.85f, 0f, 0f, 0f, -90f,
                            0f, 1.85f, 0f, 0f, -90f,
                            0f, 0f, 1.85f, 0f, -90f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            }
            ScanFilter.WHITEBOARD -> ColorMatrix(
                floatArrayOf(
                    1.35f, 0f, 0f, 0f, 18f,
                    0f, 1.35f, 0f, 0f, 18f,
                    0f, 0f, 1.35f, 0f, 18f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            ScanFilter.NIGHT_INVERT -> ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        }
        if (colorMatrix != null) {
            paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(rotated, 0f, 0f, paint)
        rotated.recycle()

        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        FileOutputStream(outFile).use { fos ->
            outBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        outBitmap.recycle()
        outFile.length()
    }

    override suspend fun warpPerspective(
        sourcePath: String,
        outputPath: String,
        corners: List<NormalizedPoint>,
    ): Long = withContext(Dispatchers.Default) {
        require(corners.size == 4) { "Perspective warp requires exactly 4 corners (TL, TR, BR, BL)" }
        val src = BitmapSampling.decodeDownsampled(sourcePath)
        val w = src.width.toFloat()
        val h = src.height.toFloat()

        val srcPts = floatArrayOf(
            corners[0].x * w, corners[0].y * h,
            corners[1].x * w, corners[1].y * h,
            corners[2].x * w, corners[2].y * h,
            corners[3].x * w, corners[3].y * h,
        )
        val dstPts = floatArrayOf(
            0f, 0f,
            w, 0f,
            w, h,
            0f, h,
        )

        val matrix = Matrix()
        matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)

        val outBitmap = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        src.recycle()

        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        FileOutputStream(outFile).use { fos ->
            outBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        outBitmap.recycle()
        outFile.length()
    }

    override suspend fun combineIdFrontBackA4(
        frontPath: String,
        backPath: String,
        outputPath: String,
    ): Long = withContext(Dispatchers.Default) {
        // 150 DPI A4 canvas (1240 x 1754) — crisp print quality with safe memory footprint
        val pageW = 1240
        val pageH = 1754
        val page = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(page)
        canvas.drawColor(Color.WHITE)

        val front = BitmapSampling.decodeDownsampled(frontPath, maxDimensionPx = 1200)
        val back = BitmapSampling.decodeDownsampled(backPath, maxDimensionPx = 1200)

        val cardW = pageW * 0.72f
        val cardH = cardW / 1.586f // Standard ISO/IEC 7810 ID-1 aspect ratio
        val left = (pageW - cardW) / 2f
        val topFront = pageH * 0.14f
        val topBack = topFront + cardH + pageH * 0.08f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(front, null, RectF(left, topFront, left + cardW, topFront + cardH), paint)
        canvas.drawBitmap(back, null, RectF(left, topBack, left + cardW, topBack + cardH), paint)

        front.recycle()
        back.recycle()

        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        FileOutputStream(outFile).use { fos ->
            page.compress(Bitmap.CompressFormat.JPEG, 94, fos)
        }
        page.recycle()
        outFile.length()
    }

    override suspend fun scrubMetadata(
        sourcePath: String,
        outputPath: String,
    ): List<String> = withContext(Dispatchers.IO) {
        val detectedTags = inspectSensitiveExifTags(sourcePath)
        val bitmap = BitmapSampling.decodeDownsampled(sourcePath, maxDimensionPx = 3200)
        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        // Re-encoding fresh JPEG strips EXIF, GPS, XMP, IPTC, MakerNote, and embedded thumbnails completely.
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 94, fos)
        }
        bitmap.recycle()
        detectedTags
    }

    override suspend fun computeBlurAndGlareScore(sourcePath: String): Float = withContext(Dispatchers.Default) {
        val bmp = BitmapSampling.decodeDownsampled(sourcePath, maxDimensionPx = 320)
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        bmp.recycle()

        var edgeEnergy = 0L
        var count = 0
        for (y in 1 until h - 1 step 2) {
            for (x in 1 until w - 1 step 2) {
                val c = luma(pixels[y * w + x])
                val r = luma(pixels[y * w + x + 1])
                val d = luma(pixels[(y + 1) * w + x])
                edgeEnergy += abs(c - r) + abs(c - d)
                count++
            }
        }
        if (count == 0) 0f else (edgeEnergy.toFloat() / count / 40f).coerceIn(0f, 1f)
    }

    private fun luma(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (r * 30 + g * 59 + b * 11) / 100
    }

    internal fun inspectSensitiveExifTags(path: String): List<String> {
        val tags = mutableListOf<String>()
        runCatching {
            val exif = ExifInterface(path)
            val candidates = listOf(
                ExifInterface.TAG_GPS_LATITUDE to "GPS Latitude",
                ExifInterface.TAG_GPS_LONGITUDE to "GPS Longitude",
                ExifInterface.TAG_MAKE to "Device Make",
                ExifInterface.TAG_MODEL to "Device Model",
                ExifInterface.TAG_SOFTWARE to "Software",
                ExifInterface.TAG_DATETIME to "Capture Timestamp",
                ExifInterface.TAG_USER_COMMENT to "User Comment",
                ExifInterface.TAG_XMP to "XMP Packet",
            )
            candidates.forEach { (tag, label) ->
                if (!exif.getAttribute(tag).isNullOrBlank()) {
                    tags += label
                }
            }
            if (exif.hasThumbnail()) {
                tags += "Embedded EXIF Thumbnail"
            }
        }
        return tags.ifEmpty { listOf("EXIF/XMP Container Stripped") }
    }
}
