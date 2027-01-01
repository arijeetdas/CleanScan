package com.arijeet.cleanscan.core.engine.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.arijeet.cleanscan.core.domain.engine.PdfEngine
import com.arijeet.cleanscan.core.domain.model.NormalizedRect
import com.arijeet.cleanscan.core.domain.model.OcrElement
import com.arijeet.cleanscan.core.domain.model.PageTransformSpec
import com.arijeet.cleanscan.core.domain.model.PdfCompressTarget
import com.arijeet.cleanscan.core.domain.model.PdfFontFamily
import com.arijeet.cleanscan.core.domain.model.PdfImageExportFormat
import com.arijeet.cleanscan.core.domain.model.PdfMetadata
import com.arijeet.cleanscan.core.domain.model.PdfPageOverlaySpec
import com.arijeet.cleanscan.core.domain.model.PdfShapeKind
import com.arijeet.cleanscan.core.domain.model.PdfSignatureInfo
import com.arijeet.cleanscan.core.domain.model.ReadingMode
import com.arijeet.cleanscan.core.domain.model.RedactionBox
import com.arijeet.cleanscan.core.domain.model.RedactionMode
import com.arijeet.cleanscan.core.domain.model.RedactionReport
import com.arijeet.cleanscan.core.domain.model.WatermarkSpec
import com.arijeet.cleanscan.core.engine.nativecore.NativeKernelBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

/**
 * Offline Android PdfRenderer + PdfDocument engine.
 * Processes all multi-page operations strictly page-by-page to prevent OOM.
 */
@Singleton
class AndroidPdfEngine @Inject constructor(
    private val tileCache: PdfTileCache,
) : PdfEngine {

    override suspend fun inspectMetadata(pdfPath: String): PdfMetadata = withContext(Dispatchers.IO) {
        val file = File(pdfPath)
        require(file.exists() && file.length() > 0L) { "File is empty or missing" }
        val inspectBytes = if (file.length() <= 8L * 1024L * 1024L) {
            file.readBytes()
        } else {
            PdfSignatureDetector.readUpTo(file, 4 * 1024 * 1024)
        }
        require(PdfSignatureDetector.hasValidPdfHeader(inspectBytes)) {
            "File is corrupt or not a valid PDF document"
        }

        val sigInfo = PdfSignatureDetector.detectFromBytes(inspectBytes)
        val encrypted = PdfSignatureDetector.isEncrypted(inspectBytes)
        val tags = PdfSignatureDetector.extractMetadataTags(inspectBytes)
        val hasAnnots = PdfSignatureDetector.hasAnnotationsOrForms(inspectBytes)

        if (encrypted) {
            return@withContext PdfMetadata(
                pageCount = 0,
                sizeBytes = file.length(),
                embeddedTextCharCount = 0,
                title = tags["Title"] ?: file.nameWithoutExtension,
                author = tags["Author"],
                creator = tags["Creator"],
                producer = tags["Producer"],
                subject = tags["Subject"],
                isEncrypted = true,
                hasAnnotationsOrForms = hasAnnots,
                metadataTags = tags,
                signatureInfo = sigInfo,
            )
        }

        val embeddedChars = PdfSignatureDetector.estimateEmbeddedTextCharCount(inspectBytes)
        val pageCount = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer -> renderer.pageCount }
        }
        require(pageCount > 0) { "PDF has 0 readable pages" }

        PdfMetadata(
            pageCount = pageCount,
            sizeBytes = file.length(),
            embeddedTextCharCount = embeddedChars,
            title = file.nameWithoutExtension,
            author = tags["Author"],
            creator = tags["Creator"],
            producer = tags["Producer"],
            subject = tags["Subject"],
            isEncrypted = false,
            hasAnnotationsOrForms = hasAnnots,
            metadataTags = tags,
            signatureInfo = sigInfo,
        )
    }

    override suspend fun detectDigitalSignature(pdfPath: String): PdfSignatureInfo =
        withContext(Dispatchers.IO) {
            PdfSignatureDetector.detectFromFile(File(pdfPath))
        }

    override suspend fun renderPagePreview(
        pdfPath: String,
        pageIndex: Int,
        maxWidthPx: Int,
        readingMode: ReadingMode,
    ): ByteArray = withContext(Dispatchers.IO) {
        val file = File(pdfPath)
        require(file.exists()) { "PDF does not exist: $pdfPath" }
        val cacheKey = "${file.absolutePath}|${file.lastModified()}|$pageIndex|$maxWidthPx|${readingMode.name}"
        val cached = tileCache.get(cacheKey)
        val bitmap = if (cached != null) {
            cached
        } else {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val safeIdx = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                    renderer.openPage(safeIdx).use { page ->
                        val pageW = page.width.coerceAtLeast(1)
                        val pageH = page.height.coerceAtLeast(1)
                        val rawScale = (maxWidthPx.toFloat() / pageW).coerceIn(0.5f, 4.5f)
                        val maxW = 2400f
                        val maxH = 3500f
                        val fitScale = minOf(rawScale, maxW / pageW, maxH / pageH)
                        val rw = (pageW * fitScale).toInt().coerceAtLeast(240)
                        val rh = (pageH * fitScale).toInt().coerceAtLeast(240)
                        val raw = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                        raw.eraseColor(Color.WHITE)
                        page.render(raw, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                        val styled = when (readingMode) {
                            ReadingMode.LIGHT -> raw
                            ReadingMode.SEPIA -> {
                                val out = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                                val c = Canvas(out)
                                val p = Paint().apply {
                                    colorFilter = ColorMatrixColorFilter(
                                        ColorMatrix(
                                            floatArrayOf(
                                                0.95f, 0f, 0f, 0f, 8f,
                                                0f, 0.90f, 0f, 0f, 4f,
                                                0f, 0f, 0.78f, 0f, 0f,
                                                0f, 0f, 0f, 1f, 0f,
                                            ),
                                        ),
                                    )
                                }
                                c.drawBitmap(raw, 0f, 0f, p)
                                raw.recycle()
                                out
                            }
                            ReadingMode.NIGHT_INVERT -> {
                                val out = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                                val c = Canvas(out)
                                val p = Paint().apply {
                                    colorFilter = ColorMatrixColorFilter(
                                        ColorMatrix(
                                            floatArrayOf(
                                                -1f, 0f, 0f, 0f, 245f,
                                                0f, -1f, 0f, 0f, 245f,
                                                0f, 0f, -1f, 0f, 245f,
                                                0f, 0f, 0f, 1f, 0f,
                                            ),
                                        ),
                                    )
                                }
                                c.drawBitmap(raw, 0f, 0f, p)
                                raw.recycle()
                                out
                            }
                        }
                        tileCache.put(cacheKey, styled)
                        styled
                    }
                }
            }
        }
        ByteArrayOutputStream().use { baos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }
    }

    override suspend fun merge(sourcePaths: List<String>, outputPath: String): Long =
        withContext(Dispatchers.IO) {
            val outDoc = PdfDocument()
            var outPageNum = 1
            try {
                sourcePaths.forEach { path ->
                    val file = File(path)
                    if (!file.exists()) return@forEach
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            for (i in 0 until renderer.pageCount) {
                                renderer.openPage(i).use { page ->
                                    val bmp = Bitmap.createBitmap(
                                        (page.width * 2).coerceAtMost(1800),
                                        (page.height * 2).coerceAtMost(2400),
                                        Bitmap.Config.ARGB_8888,
                                    )
                                    bmp.eraseColor(Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val info = PdfDocument.PageInfo.Builder(page.width, page.height, outPageNum++).create()
                                    val outPage = outDoc.startPage(info)
                                    outPage.canvas.drawBitmap(
                                        bmp,
                                        null,
                                        RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                                        Paint(Paint.FILTER_BITMAP_FLAG),
                                    )
                                    outDoc.finishPage(outPage)
                                    bmp.recycle()
                                }
                            }
                        }
                    }
                }
                val outFile = File(outputPath).apply { parentFile?.mkdirs() }
                FileOutputStream(outFile).use { fos -> outDoc.writeTo(fos) }
                outFile.length()
            } finally {
                outDoc.close()
            }
        }

    override suspend fun split(
        sourcePath: String,
        pageIndicesZeroBased: List<Int>,
        outputPath: String,
    ): Long = organizePages(
        sourcePath = sourcePath,
        transforms = pageIndicesZeroBased.map { PageTransformSpec(sourcePageIndex = it, rotationDegrees = 0) },
        outputPath = outputPath,
    )

    override suspend fun organizePages(
        sourcePath: String,
        transforms: List<PageTransformSpec>,
        outputPath: String,
    ): Long = withContext(Dispatchers.IO) {
        require(transforms.isNotEmpty()) { "At least one page is required" }
        val file = File(sourcePath)
        val outDoc = PdfDocument()
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    var outNum = 1
                    transforms.forEach { spec ->
                        if (!spec.imagePath.isNullOrBlank()) {
                            // Insert an imported image as a crisp A4 PDF page
                            val imgFile = File(spec.imagePath!!)
                            val rawBmp = if (imgFile.exists()) {
                                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                BitmapFactory.decodeFile(imgFile.absolutePath, opts)
                                var sample = 1
                                while (opts.outWidth / sample > 2000 || opts.outHeight / sample > 2400) {
                                    sample *= 2
                                }
                                BitmapFactory.decodeFile(
                                    imgFile.absolutePath,
                                    BitmapFactory.Options().apply { inSampleSize = sample },
                                )
                            } else {
                                null
                            }
                            val rot = ((spec.rotationDegrees % 360) + 360) % 360
                            val finalBmp = if (rawBmp != null && rot != 0) {
                                val m = Matrix().apply { postRotate(rot.toFloat()) }
                                Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true).also {
                                    if (it !== rawBmp) rawBmp.recycle()
                                }
                            } else {
                                rawBmp
                            }
                            val isLandscape = finalBmp != null && finalBmp.width > finalBmp.height
                            val outW = if (isLandscape) 842 else 595
                            val outH = if (isLandscape) 595 else 842
                            val info = PdfDocument.PageInfo.Builder(outW, outH, outNum++).create()
                            val outPage = outDoc.startPage(info)
                            outPage.canvas.drawColor(Color.WHITE)
                            if (finalBmp != null) {
                                val scale = minOf(
                                    (outW - 36f) / finalBmp.width.coerceAtLeast(1),
                                    (outH - 36f) / finalBmp.height.coerceAtLeast(1),
                                )
                                val dw = finalBmp.width * scale
                                val dh = finalBmp.height * scale
                                val left = (outW - dw) / 2f
                                val top = (outH - dh) / 2f
                                outPage.canvas.drawBitmap(
                                    finalBmp,
                                    null,
                                    RectF(left, top, left + dw, top + dh),
                                    Paint(Paint.FILTER_BITMAP_FLAG),
                                )
                                finalBmp.recycle()
                            }
                            outDoc.finishPage(outPage)
                        } else if (spec.sourcePageIndex < 0) {
                            // Insert clean blank A4 page
                            val info = PdfDocument.PageInfo.Builder(595, 842, outNum++).create()
                            val blank = outDoc.startPage(info)
                            blank.canvas.drawColor(Color.WHITE)
                            outDoc.finishPage(blank)
                        } else if (spec.sourcePageIndex in 0 until renderer.pageCount) {
                            renderer.openPage(spec.sourcePageIndex).use { page ->
                                val raw = Bitmap.createBitmap(
                                    (page.width * 2).coerceAtMost(1800),
                                    (page.height * 2).coerceAtMost(2400),
                                    Bitmap.Config.ARGB_8888,
                                )
                                raw.eraseColor(Color.WHITE)
                                page.render(raw, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                val rot = ((spec.rotationDegrees % 360) + 360) % 360
                                val finalBmp = if (rot != 0) {
                                    val m = Matrix().apply { postRotate(rot.toFloat()) }
                                    Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                                        if (it !== raw) raw.recycle()
                                    }
                                } else {
                                    raw
                                }
                                val outW = if (rot == 90 || rot == 270) page.height else page.width
                                val outH = if (rot == 90 || rot == 270) page.width else page.height
                                val info = PdfDocument.PageInfo.Builder(outW, outH, outNum++).create()
                                val outPage = outDoc.startPage(info)
                                outPage.canvas.drawBitmap(
                                    finalBmp,
                                    null,
                                    RectF(0f, 0f, outW.toFloat(), outH.toFloat()),
                                    Paint(Paint.FILTER_BITMAP_FLAG),
                                )
                                outDoc.finishPage(outPage)
                                finalBmp.recycle()
                            }
                        }
                    }
                }
            }
            val outFile = File(outputPath).apply { parentFile?.mkdirs() }
            FileOutputStream(outFile).use { fos -> outDoc.writeTo(fos) }
            outFile.length()
        } finally {
            outDoc.close()
        }
    }

    override suspend fun pdfToImages(
        sourcePath: String,
        outputDirPath: String,
        format: PdfImageExportFormat,
    ): List<String> =
        withContext(Dispatchers.IO) {
            val file = File(sourcePath)
            val outDir = File(outputDirPath).apply { mkdirs() }
            val stem = file.nameWithoutExtension.take(32)
            val saved = mutableListOf<String>()
            val compressFmt = when (format) {
                PdfImageExportFormat.PNG -> Bitmap.CompressFormat.PNG
                PdfImageExportFormat.JPG, PdfImageExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            }
            val quality = if (format == PdfImageExportFormat.PNG) 100 else 92
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(
                                (page.width * 2).coerceAtMost(1800),
                                (page.height * 2).coerceAtMost(2400),
                                Bitmap.Config.ARGB_8888,
                            )
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val imgFile = File(outDir, "${stem}_page_${i + 1}.${format.extension}")
                            FileOutputStream(imgFile).use { fos ->
                                bmp.compress(compressFmt, quality, fos)
                            }
                            bmp.recycle()
                            saved += imgFile.absolutePath
                        }
                    }
                }
            }
            saved
        }

    override suspend fun imagesToPdf(
        imagePaths: List<String>,
        outputPath: String,
        targetDpi: Int,
    ): Long = withContext(Dispatchers.IO) {
        val outDoc = PdfDocument()
        try {
            imagePaths.forEachIndexed { idx, path ->
                val bmp = BitmapFactory.decodeFile(path) ?: return@forEachIndexed
                val pageW = 595 // A4 points at 72 DPI
                val pageH = 842
                val info = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                val page = outDoc.startPage(info)
                page.canvas.drawColor(Color.WHITE)
                val scale = min(pageW.toFloat() / bmp.width, pageH.toFloat() / bmp.height)
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val left = (pageW - drawW) / 2f
                val top = (pageH - drawH) / 2f
                page.canvas.drawBitmap(
                    bmp,
                    null,
                    RectF(left, top, left + drawW, top + drawH),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                )
                outDoc.finishPage(page)
                bmp.recycle()
            }
            val outFile = File(outputPath).apply { parentFile?.mkdirs() }
            FileOutputStream(outFile).use { fos -> outDoc.writeTo(fos) }
            outFile.length()
        } finally {
            outDoc.close()
        }
    }

    override suspend fun compressToTarget(
        sourcePath: String,
        outputPath: String,
        target: PdfCompressTarget,
    ): Long = withContext(Dispatchers.IO) {
        val sourceFile = File(sourcePath)
        val outFile = File(outputPath).apply { parentFile?.mkdirs() }

        // Inspect source PDF structure once so raster/screenshot PDFs render at exact 1:1 native
        // source resolution before Rust Document Super-Resolution (preventing pre-blur or 0% upscale!)
        val inspectBytes = if (sourceFile.length() <= 4L * 1024L * 1024L) {
            sourceFile.readBytes()
        } else {
            PdfSignatureDetector.readUpTo(sourceFile, 4 * 1024 * 1024)
        }
        val embeddedTextChars = PdfSignatureDetector.estimateEmbeddedTextCharCount(inspectBytes)
        val isVectorTextPdf = embeddedTextChars >= 24
        val detectedImgDims = PdfSignatureDetector.detectMaxEmbeddedImageDimensions(inspectBytes)

        // Progressive quality + scale passes to hit target.maxBytes.
        // Quality == 100 signals direct lossless FlateDecode embedding (ZERO JPEG ringing/4:2:0 blur!).
        val passes = when {
            !target.enforceMaxBytes && target.upscaleEnabled -> listOf(
                Pair(target.upscaleFactor.coerceIn(1.25f, 3.0f), 100),
            )
            !target.enforceMaxBytes -> listOf(
                Pair(1.5f, 94),
            )
            target.upscaleEnabled -> {
                val baseScale = target.upscaleFactor.coerceIn(1.25f, 3.0f)
                listOf(
                    Pair(baseScale, 96),
                    Pair(baseScale, 88),
                    Pair((baseScale * 0.88f).coerceAtLeast(1.25f), 82),
                    Pair((baseScale * 0.76f).coerceAtLeast(1.20f), 74),
                    Pair(1.20f, 66),
                    Pair(1.0f, 58),
                )
            }
            else -> listOf(
                Pair(1.5f, 75),
                Pair(1.2f, 60),
                Pair(1.0f, 48),
                Pair(0.8f, 38),
                Pair(0.65f, 30),
            )
        }

        val maxDimW = when {
            target.upscaleEnabled && !target.enforceMaxBytes -> 2800
            target.upscaleEnabled -> 2400
            else -> 1400
        }
        val maxDimH = when {
            target.upscaleEnabled && !target.enforceMaxBytes -> 4000
            target.upscaleEnabled -> 3400
            else -> 1900
        }
        val renderMode = if (target.upscaleEnabled) {
            PdfRenderer.Page.RENDER_MODE_FOR_PRINT
        } else {
            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
        }

        var lastSize = 0L
        for ((scaleFactor, jpegQuality) in passes) {
            val outDoc = PdfDocument()
            try {
                ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val pageW = page.width.coerceAtLeast(1)
                                val pageH = page.height.coerceAtLeast(1)

                                val processed = if (target.upscaleEnabled && !isVectorTextPdf) {
                                    // True Raster / Screenshot Super-Resolution pipeline:
                                    // 1. Render at exact 1:1 native embedded image resolution (zero Skia pre-blur)
                                    val detectedScale = detectedImgDims?.let { (iw, ih) ->
                                        minOf(iw.toFloat() / pageW, ih.toFloat() / pageH).coerceIn(1.0f, 2.5f)
                                    } ?: 1.5f
                                    val srcFit = minOf(detectedScale, 1500f / pageW, 2100f / pageH)
                                    val nativeW = (pageW * srcFit).toInt().coerceAtLeast(320)
                                    val nativeH = (pageH * srcFit).toInt().coerceAtLeast(320)

                                    val raw = Bitmap.createBitmap(nativeW, nativeH, Bitmap.Config.ARGB_8888)
                                    raw.eraseColor(Color.WHITE)
                                    page.render(raw, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                    val srcColor = if (target.grayscale) {
                                        val gray = Bitmap.createBitmap(nativeW, nativeH, Bitmap.Config.ARGB_8888)
                                        val c = Canvas(gray)
                                        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                                            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                                        }
                                        c.drawBitmap(raw, 0f, 0f, p)
                                        raw.recycle()
                                        gray
                                    } else {
                                        raw
                                    }

                                    // 2. Compute true upscaled output dimensions (e.g. 1146x1684 * 2.0 -> 2292x3368)
                                    val rawDstW = nativeW * scaleFactor
                                    val rawDstH = nativeH * scaleFactor
                                    val dstFit = minOf(1.0f, maxDimW / rawDstW, maxDimH / rawDstH)
                                    val dstW = (rawDstW * dstFit).toInt().coerceAtLeast(nativeW)
                                    val dstH = (rawDstH * dstFit).toInt().coerceAtLeast(nativeH)
                                    val srStrength = (0.78f + (scaleFactor - 1.25f).coerceAtLeast(0f) * 0.34f)
                                        .coerceIn(0.75f, 1.35f)

                                    val srcPixels = IntArray(nativeW * nativeH)
                                    srcColor.getPixels(srcPixels, 0, nativeW, 0, 0, nativeW, nativeH)
                                    val dstPixels = IntArray(dstW * dstH)
                                    val nativeOk = NativeKernelBridge.upscaleDocumentArgb(
                                        src = srcPixels,
                                        srcW = nativeW,
                                        srcH = nativeH,
                                        dst = dstPixels,
                                        dstW = dstW,
                                        dstH = dstH,
                                        strength = srStrength,
                                    )
                                    if (nativeOk) {
                                        srcColor.recycle()
                                        Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888).apply {
                                            setPixels(dstPixels, 0, dstW, 0, 0, dstW, dstH)
                                        }
                                    } else {
                                        // Pure-Kotlin fallback (JVM tests or missing .so)
                                        val scaled = Bitmap.createScaledBitmap(srcColor, dstW, dstH, true)
                                        if (scaled !== srcColor) srcColor.recycle()
                                        enhanceUpscaledDocumentBitmap(
                                            src = scaled,
                                            strength = (1.25f + (scaleFactor - 1.25f).coerceAtLeast(0f) * 0.55f)
                                                .coerceIn(1.25f, 2.25f),
                                        ).also {
                                            if (it !== scaled) scaled.recycle()
                                        }
                                    }
                                } else {
                                    // Vector-text PDF or standard size compression
                                    val effectiveScale = if (target.upscaleEnabled) {
                                        scaleFactor * 1.5f
                                    } else {
                                        scaleFactor
                                    }
                                    val fit = minOf(effectiveScale, maxDimW.toFloat() / pageW, maxDimH.toFloat() / pageH)
                                    val rw = (pageW * fit).toInt().coerceAtLeast(320)
                                    val rh = (pageH * fit).toInt().coerceAtLeast(320)
                                    val raw = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                                    raw.eraseColor(Color.WHITE)
                                    page.render(raw, null, null, renderMode)

                                    if (target.grayscale) {
                                        val gray = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                                        val c = Canvas(gray)
                                        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                                            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                                        }
                                        c.drawBitmap(raw, 0f, 0f, p)
                                        raw.recycle()
                                        gray
                                    } else {
                                        raw
                                    }
                                }

                                val embedBitmap = if (jpegQuality >= 100) {
                                    // Unconstrained lossless FlateDecode embed: zero JPEG text ringing or 4:2:0 color smudge!
                                    processed
                                } else {
                                    val jpegBytes = ByteArrayOutputStream().use { baos ->
                                        processed.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
                                        baos.toByteArray()
                                    }
                                    processed.recycle()
                                    BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                                }

                                val info = PdfDocument.PageInfo.Builder(page.width, page.height, i + 1).create()
                                val outPage = outDoc.startPage(info)
                                outPage.canvas.drawBitmap(
                                    embedBitmap,
                                    null,
                                    RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                                )
                                outDoc.finishPage(outPage)
                                embedBitmap.recycle()
                            }
                        }
                    }
                }
                FileOutputStream(outFile).use { fos -> outDoc.writeTo(fos) }
                lastSize = outFile.length()
            } finally {
                outDoc.close()
            }
            if (!target.enforceMaxBytes || lastSize <= target.maxBytes) break
        }
        // Anti-inflation guard: when compressing (max size ON, upscale OFF), never return a file larger than original
        if (target.enforceMaxBytes && !target.upscaleEnabled && !target.grayscale && lastSize > sourceFile.length()) {
            sourceFile.copyTo(outFile, overwrite = true)
            lastSize = outFile.length()
        }
        lastSize
    }

    /**
     * Contrast-Adaptive Luminance Sharpening (CAS) + Saturation-Safe Document Cleanup.
     *
     * Designed specifically for mixed text + diagram + gradient screenshot/scan PDFs:
     * 1. Extracts pure luminance (Y) so sharpening NEVER introduces RGB color fringing on colored boxes/logos.
     * 2. Uses a tight 3x3 Gaussian kernel + local [minY, maxY] anti-halo clamping (CAS) so blurry screenshot
     *    text, table borders, and diagram lines become razor-sharp without ugly white/black halos.
     * 3. Leaves smooth gradients untouched (localContrast < 10) to avoid amplifying sky/cover JPEG banding.
     * 4. Gently snaps near-white neutral paper haze to clean white and deepens dark neutral ink strokes
     *    while leaving saturated colors & photos completely untouched.
     */
    private fun enhanceUpscaledDocumentBitmap(
        src: Bitmap,
        strength: Float,
    ): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 4 || h < 4) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        // Compact 1-byte-per-pixel luminance buffer (minimal heap footprint for 50+ page PDFs)
        val luma = ByteArray(w * h)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            luma[i] = ((77 * r + 150 * g + 29 * b) shr 8).toByte()
        }

        val strengthFixed = (strength * 256f).toInt()
        for (y in 1 until h - 1) {
            val row = y * w
            val up = row - w
            val down = row + w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = luma[idx].toInt() and 0xFF
                val n = luma[up + x].toInt() and 0xFF
                val s = luma[down + x].toInt() and 0xFF
                val l = luma[idx - 1].toInt() and 0xFF
                val rN = luma[idx + 1].toInt() and 0xFF
                val nw = luma[up + x - 1].toInt() and 0xFF
                val ne = luma[up + x + 1].toInt() and 0xFF
                val sw = luma[down + x - 1].toInt() and 0xFF
                val se = luma[down + x + 1].toInt() and 0xFF

                // Local 3x3 luminance bounds for Contrast-Adaptive anti-halo clamping
                var minY = c
                var maxY = c
                if (n < minY) minY = n else if (n > maxY) maxY = n
                if (s < minY) minY = s else if (s > maxY) maxY = s
                if (l < minY) minY = l else if (l > maxY) maxY = l
                if (rN < minY) minY = rN else if (rN > maxY) maxY = rN
                if (nw < minY) minY = nw else if (nw > maxY) maxY = nw
                if (ne < minY) minY = ne else if (ne > maxY) maxY = ne
                if (sw < minY) minY = sw else if (sw > maxY) maxY = sw
                if (se < minY) minY = se else if (se > maxY) maxY = se

                val localContrast = maxY - minY
                val p = pixels[idx]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val maxRgb = maxOf(r, g, b)
                val minRgb = minOf(r, g, b)
                val chroma = maxRgb - minRgb

                // 1. Tight 3x3 Gaussian-weighted luminance blur for fine text strokes & diagram lines
                val blurY = ((nw + ne + sw + se) + ((n + s + l + rN) shl 1) + (c shl 2) + 8) shr 4

                var targetY = c
                if (localContrast >= 10) {
                    val detail = c - blurY
                    // Scale sharpening smoothly with local contrast; clamp tightly to avoid halos
                    val rawSharp = c + ((detail * strengthFixed) shr 8)
                    val overshoot = if (chroma <= 24) 16 else 10
                    targetY = rawSharp.coerceIn((minY - overshoot).coerceAtLeast(0), (maxY + overshoot).coerceAtMost(255))
                }

                // 2. Saturation-safe paper white-point & dark neutral text ink refinement
                if (chroma <= 18 && targetY >= 240) {
                    // Lift muddy JPEG screenshot paper background cleanly toward pure white
                    targetY = (targetY + ((255 - targetY) * 2) / 3).coerceAtMost(255)
                } else if (chroma <= 26 && targetY <= 115 && localContrast >= 16) {
                    // Deepen soft grey screenshot text ink into crisp dark text (untouched on blue/colored graphics!)
                    targetY = ((targetY * 84) / 100).coerceAtLeast(0)
                }

                val deltaY = targetY - c
                if (deltaY != 0) {
                    val nr = (r + deltaY).coerceIn(0, 255)
                    val ng = (g + deltaY).coerceIn(0, 255)
                    val nb = (b + deltaY).coerceIn(0, 255)
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    override suspend fun flattenRedactPdf(
        sourcePath: String,
        outputPath: String,
        boxesByPage: Map<Int, List<RedactionBox>>,
        watermark: WatermarkSpec?,
        stampText: String?,
        addPageNumbers: Boolean,
        ocrElementsByPage: Map<Int, List<OcrElement>>,
        overlaysByPage: Map<Int, PdfPageOverlaySpec>,
    ): RedactionReport = withContext(Dispatchers.IO) {
        val sourceFile = File(sourcePath)
        val originalChars = if (sourceFile.length() <= 8L * 1024L * 1024L) {
            PdfSignatureDetector.estimateEmbeddedTextCharCount(sourceFile.readBytes())
        } else {
            0
        }

        val outDoc = PdfDocument()
        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val rw = (page.width * 2).coerceAtMost(1800)
                            val rh = (page.height * 2).coerceAtMost(2400)
                            val bmp = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val canvas = Canvas(bmp)
                            val pageBoxes = boxesByPage[i].orEmpty()
                            pageBoxes.forEach { box ->
                                val px = box.bounds.toPixelBounds(rw, rh)
                                if (px.width <= 0 || px.height <= 0) return@forEach
                                val cx = (px.left + px.right) / 2f
                                val cy = (px.top + px.bottom) / 2f
                                when (box.mode) {
                                    RedactionMode.SOLID_MASK -> {
                                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                            style = Paint.Style.FILL
                                            color = box.maskColorArgb.toInt() or (0xFF shl 24)
                                        }
                                        canvas.save()
                                        if (box.rotationDegrees != 0f) {
                                            canvas.rotate(box.rotationDegrees, cx, cy)
                                        }
                                        canvas.drawRect(
                                            px.left.toFloat(),
                                            px.top.toFloat(),
                                            px.right.toFloat(),
                                            px.bottom.toFloat(),
                                            paint,
                                        )
                                        canvas.restore()
                                    }
                                    RedactionMode.MOSAIC -> {
                                        if (box.rotationDegrees == 0f) {
                                            bakeMosaic(bmp, px.left, px.top, px.right, px.bottom, box.mosaicBlockPx.coerceAtLeast(16))
                                        } else {
                                            val mosaicCopy = bmp.copy(Bitmap.Config.ARGB_8888, true)
                                            val diag = kotlin.math.hypot(px.width.toDouble(), px.height.toDouble()).toInt() / 2 + 4
                                            bakeMosaic(
                                                mosaicCopy,
                                                (cx.toInt() - diag).coerceAtLeast(0),
                                                (cy.toInt() - diag).coerceAtLeast(0),
                                                (cx.toInt() + diag).coerceAtMost(rw),
                                                (cy.toInt() + diag).coerceAtMost(rh),
                                                box.mosaicBlockPx.coerceAtLeast(16),
                                            )
                                            canvas.save()
                                            canvas.rotate(box.rotationDegrees, cx, cy)
                                            canvas.clipRect(px.left.toFloat(), px.top.toFloat(), px.right.toFloat(), px.bottom.toFloat())
                                            canvas.rotate(-box.rotationDegrees, cx, cy)
                                            canvas.drawBitmap(mosaicCopy, 0f, 0f, null)
                                            canvas.restore()
                                            mosaicCopy.recycle()
                                        }
                                    }
                                }
                            }

                            if (watermark != null && watermark.text.isNotBlank()) {
                                drawTiledWatermark(canvas, rw, rh, watermark)
                            }
                            if (!stampText.isNullOrBlank()) {
                                drawCornerStamp(canvas, rw, rh, stampText)
                            }
                            if (addPageNumbers) {
                                drawPageNumber(canvas, rw, rh, i + 1, renderer.pageCount)
                            }

                            // Bake Edit PDF annotations: Images / Signatures, Shapes, Freehand Ink, Text
                            val overlay = overlaysByPage[i]
                            if (overlay != null) {
                                drawPageOverlays(canvas, rw, rh, overlay)
                            }

                            // Apply optional Crop PDF rect
                            val crop = overlay?.crop?.takeIf { it.isCropped }
                            val finalBmp = if (crop != null) {
                                val cl = (crop.left * rw).toInt().coerceIn(0, rw - 2)
                                val ct = (crop.top * rh).toInt().coerceIn(0, rh - 2)
                                val cw = ((crop.right - crop.left) * rw).toInt().coerceIn(2, rw - cl)
                                val ch = ((crop.bottom - crop.top) * rh).toInt().coerceIn(2, rh - ct)
                                val cropped = Bitmap.createBitmap(bmp, cl, ct, cw, ch)
                                bmp.recycle()
                                cropped
                            } else {
                                bmp
                            }

                            val outW = if (crop != null) {
                                ((crop.right - crop.left) * page.width).toInt().coerceAtLeast(72)
                            } else {
                                page.width
                            }
                            val outH = if (crop != null) {
                                ((crop.bottom - crop.top) * page.height).toInt().coerceAtLeast(72)
                            } else {
                                page.height
                            }

                            val info = PdfDocument.PageInfo.Builder(outW, outH, i + 1).create()
                            val outPage = outDoc.startPage(info)
                            outPage.canvas.drawBitmap(
                                finalBmp,
                                null,
                                RectF(0f, 0f, outW.toFloat(), outH.toFloat()),
                                Paint(Paint.FILTER_BITMAP_FLAG),
                            )

                            // Optional invisible searchable OCR text layer (skips any word overlapping a redaction box)
                            val pageOcr = ocrElementsByPage[i].orEmpty()
                            if (pageOcr.isNotEmpty()) {
                                val ocrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    // alpha = 1 (~0.4%) is invisible to the human eye while ensuring Skia emits real PDF text streams
                                    color = Color.argb(1, 0, 0, 0)
                                }
                                pageOcr.forEach { elem ->
                                    if (elem.text.isBlank()) return@forEach
                                    val overlapsRedaction = pageBoxes.any { rb -> rectsIntersect(elem.bounds, rb.bounds) }
                                    if (!overlapsRedaction) {
                                        val leftPt = elem.bounds.left * outW
                                        val bottomPt = elem.bounds.bottom * outH
                                        val boxHeightPt = ((elem.bounds.bottom - elem.bounds.top) * outH).coerceIn(6f, 64f)
                                        val boxWidthPt = ((elem.bounds.right - elem.bounds.left) * outW).coerceAtLeast(4f)
                                        ocrPaint.textSize = boxHeightPt
                                        val measured = ocrPaint.measureText(elem.text).coerceAtLeast(1f)
                                        ocrPaint.textScaleX = (boxWidthPt / measured).coerceIn(0.4f, 2.5f)
                                        outPage.canvas.drawText(elem.text, leftPt, bottomPt, ocrPaint)
                                    }
                                }
                            }

                            outDoc.finishPage(outPage)
                            finalBmp.recycle()
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { fos -> outDoc.writeTo(fos) }
        } finally {
            outDoc.close()
        }

        val finalChars = PdfSignatureDetector.estimateEmbeddedTextCharCount(outFile.readBytes())
        RedactionReport(
            originalHiddenCharCount = originalChars,
            finalHiddenCharCount = finalChars,
            strippedMetadataTags = listOf(
                "PDF Text Streams Flattened",
                "Form Fields & Annotations Removed",
                "Producer / Author / XMP Metadata Stripped",
            ),
            outputSizeBytes = outFile.length(),
            outputSha256Hex = sha256Hex(outFile),
        )
    }

    override suspend fun lockPdfWithPassword(
        sourcePath: String,
        outputPath: String,
        password: String,
    ): Long = withContext(Dispatchers.IO) {
        val raw = File(sourcePath).readBytes()
        val encrypted = PdfPasswordCrypto.encryptPdfBytes(raw, password)
        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        outFile.writeBytes(encrypted)
        outFile.length()
    }

    override suspend fun unlockPdfWithPassword(
        sourcePath: String,
        outputPath: String,
        password: String,
    ): Long = withContext(Dispatchers.IO) {
        val enc = File(sourcePath).readBytes()
        val decrypted = PdfPasswordCrypto.decryptPdfBytes(enc, password)
        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        outFile.writeBytes(decrypted)
        outFile.length()
    }

    override suspend fun convertToPdfA(
        sourcePath: String,
        outputPath: String,
    ): Long = withContext(Dispatchers.IO) {
        val tempFlat = File.createTempFile("pdfa_flat_", ".pdf")
        try {
            flattenRedactPdf(
                sourcePath = sourcePath,
                outputPath = tempFlat.absolutePath,
                boxesByPage = emptyMap(),
            )
            val pdfABytes = PdfPasswordCrypto.injectPdfA1bMetadata(tempFlat.readBytes())
            val outFile = File(outputPath).apply { parentFile?.mkdirs() }
            outFile.writeBytes(pdfABytes)
            outFile.length()
        } finally {
            tempFlat.delete()
        }
    }

    private fun drawPageOverlays(canvas: Canvas, rw: Int, rh: Int, overlay: PdfPageOverlaySpec) {
        // 1. Images & Handwritten Signatures
        overlay.images.forEach { img ->
            val f = File(img.imagePath)
            if (!f.exists()) return@forEach
            val decoded = runCatching { BitmapFactory.decodeFile(img.imagePath) }.getOrNull() ?: return@forEach
            val dest = RectF(
                img.bounds.left * rw,
                img.bounds.top * rh,
                img.bounds.right * rw,
                img.bounds.bottom * rh,
            )
            canvas.drawBitmap(decoded, null, dest, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            decoded.recycle()
        }

        // 2. Shapes (Rectangle, Circle, Line, Arrow)
        overlay.shapes.forEach { shape ->
            val l = shape.bounds.left * rw
            val t = shape.bounds.top * rh
            val r = shape.bounds.right * rw
            val b = shape.bounds.bottom * rh
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = shape.colorArgb.toInt()
                style = Paint.Style.STROKE
                strokeWidth = (shape.strokeWidthPx * (rw / 720f)).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            when (shape.kind) {
                PdfShapeKind.RECTANGLE -> canvas.drawRect(l, t, r, b, paint)
                PdfShapeKind.CIRCLE -> canvas.drawOval(RectF(l, t, r, b), paint)
                PdfShapeKind.LINE -> canvas.drawLine(l, b, r, t, paint)
                PdfShapeKind.ARROW -> {
                    canvas.drawLine(l, b, r, t, paint)
                    val angle = kotlin.math.atan2((t - b).toDouble(), (r - l).toDouble())
                    val headLen = (rw * 0.03f).coerceAtLeast(18f)
                    val a1 = angle - Math.PI / 6
                    val a2 = angle + Math.PI / 6
                    canvas.drawLine(r, t, (r - headLen * kotlin.math.cos(a1)).toFloat(), (t - headLen * kotlin.math.sin(a1)).toFloat(), paint)
                    canvas.drawLine(r, t, (r - headLen * kotlin.math.cos(a2)).toFloat(), (t - headLen * kotlin.math.sin(a2)).toFloat(), paint)
                }
            }
        }

        // 3. Freehand Ink Strokes
        overlay.strokes.forEach { stroke ->
            if (stroke.points.size < 2) return@forEach
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.colorArgb.toInt()
                style = Paint.Style.STROKE
                strokeWidth = (stroke.strokeWidthPx * (rw / 720f)).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val path = Path().apply {
                val first = stroke.points.first()
                moveTo(first.x * rw, first.y * rh)
                for (k in 1 until stroke.points.size) {
                    lineTo(stroke.points[k].x * rw, stroke.points[k].y * rh)
                }
            }
            canvas.drawPath(path, paint)
        }

        // 4. Text Annotations (with custom size, color & font family)
        overlay.texts.forEach { txt ->
            if (txt.text.isBlank()) return@forEach
            val tf = when (txt.fontFamily) {
                PdfFontFamily.SANS -> Typeface.SANS_SERIF
                PdfFontFamily.SERIF -> Typeface.SERIF
                PdfFontFamily.MONO -> Typeface.MONOSPACE
                PdfFontFamily.BOLD -> Typeface.DEFAULT_BOLD
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = txt.colorArgb.toInt()
                textSize = (txt.fontSizeSp * (rw / 420f)).coerceIn(18f, 160f)
                typeface = tf
            }
            val x = txt.bounds.left * rw
            val y = txt.bounds.top * rh + paint.textSize
            canvas.drawText(txt.text, x, y, paint)
        }
    }

    private fun rectsIntersect(a: NormalizedRect, b: NormalizedRect): Boolean =
        a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top

    private fun bakeMosaic(bmp: Bitmap, left: Int, top: Int, right: Int, bottom: Int, blockSize: Int) {
        val l = left.coerceIn(0, bmp.width - 1)
        val t = top.coerceIn(0, bmp.height - 1)
        val r = right.coerceIn(l + 1, bmp.width)
        val b = bottom.coerceIn(t + 1, bmp.height)
        var y = t
        while (y < b) {
            val bh = min(blockSize, b - y)
            var x = l
            while (x < r) {
                val bw = min(blockSize, r - x)
                val pixels = IntArray(bw * bh)
                bmp.getPixels(pixels, 0, bw, x, y, bw, bh)
                var sr = 0L
                var sg = 0L
                var sb = 0L
                for (p in pixels) {
                    sr += (p shr 16) and 0xFF
                    sg += (p shr 8) and 0xFF
                    sb += p and 0xFF
                }
                val cnt = max(1, pixels.size)
                pixels.fill(Color.rgb((sr / cnt).toInt(), (sg / cnt).toInt(), (sb / cnt).toInt()))
                bmp.setPixels(pixels, 0, bw, x, y, bw, bh)
                x += blockSize
            }
            y += blockSize
        }
    }

    private fun drawTiledWatermark(canvas: Canvas, width: Int, height: Int, spec: WatermarkSpec) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((spec.opacity * 255).toInt().coerceIn(16, 220), 0, 106, 96)
            textSize = (min(width, height) * 0.04f).coerceAtLeast(22f)
            isFakeBoldText = true
        }
        val stepX = max(paint.measureText(spec.text) + 100f, width * spec.spacingFraction)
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

    private fun drawCornerStamp(canvas: Canvas, width: Int, height: Int, stamp: String) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 184, 68, 38)
            textSize = (min(width, height) * 0.036f).coerceAtLeast(22f)
            isFakeBoldText = true
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 184, 68, 38)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val tw = textPaint.measureText(stamp)
        val pad = 18f
        val rect = RectF(width - tw - pad * 3, pad * 2, width - pad, pad * 2 + textPaint.textSize + pad * 1.4f)
        canvas.save()
        canvas.rotate(-8f, rect.centerX(), rect.centerY())
        canvas.drawRoundRect(rect, 12f, 12f, borderPaint)
        canvas.drawText(stamp, rect.left + pad, rect.bottom - pad * 0.7f, textPaint)
        canvas.restore()
    }

    private fun drawPageNumber(canvas: Canvas, width: Int, height: Int, pageNum: Int, total: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = (min(width, height) * 0.022f).coerceAtLeast(18f)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Page $pageNum of $total", width / 2f, height - 28f, paint)
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
