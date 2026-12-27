package com.arijeet.cleanscan.core.domain.engine

import com.arijeet.cleanscan.core.domain.model.NormalizedPoint
import com.arijeet.cleanscan.core.domain.model.OcrElement
import com.arijeet.cleanscan.core.domain.model.OcrResult
import com.arijeet.cleanscan.core.domain.model.PageTransformSpec
import com.arijeet.cleanscan.core.domain.model.PdfCompressTarget
import com.arijeet.cleanscan.core.domain.model.PdfImageExportFormat
import com.arijeet.cleanscan.core.domain.model.PdfMetadata
import com.arijeet.cleanscan.core.domain.model.PdfPageOverlaySpec
import com.arijeet.cleanscan.core.domain.model.PdfSignatureInfo
import com.arijeet.cleanscan.core.domain.model.ReadingMode
import com.arijeet.cleanscan.core.domain.model.RedactionBox
import com.arijeet.cleanscan.core.domain.model.RedactionReport
import com.arijeet.cleanscan.core.domain.model.ScanFilter
import com.arijeet.cleanscan.core.domain.model.WatermarkSpec

interface ImageEngine {
    suspend fun applyFilter(
        sourcePath: String,
        outputPath: String,
        filter: ScanFilter,
        rotationDegrees: Int = 0,
    ): Long

    suspend fun warpPerspective(
        sourcePath: String,
        outputPath: String,
        corners: List<NormalizedPoint>,
    ): Long

    suspend fun combineIdFrontBackA4(
        frontPath: String,
        backPath: String,
        outputPath: String,
    ): Long

    suspend fun scrubMetadata(
        sourcePath: String,
        outputPath: String,
    ): List<String>

    suspend fun computeBlurAndGlareScore(sourcePath: String): Float
}

interface RedactionEngine {
    suspend fun flattenImage(
        sourcePath: String,
        outputPath: String,
        boxes: List<RedactionBox>,
        watermark: WatermarkSpec? = null,
    ): RedactionReport
}

interface OcrEngine {
    suspend fun recognizeImage(sourcePath: String): OcrResult
}

interface PdfEngine {
    suspend fun inspectMetadata(pdfPath: String): PdfMetadata
    suspend fun detectDigitalSignature(pdfPath: String): PdfSignatureInfo
    suspend fun renderPagePreview(
        pdfPath: String,
        pageIndex: Int,
        maxWidthPx: Int = 1080,
        readingMode: ReadingMode = ReadingMode.LIGHT,
    ): ByteArray
    suspend fun merge(sourcePaths: List<String>, outputPath: String): Long
    suspend fun split(sourcePath: String, pageIndicesZeroBased: List<Int>, outputPath: String): Long
    suspend fun organizePages(
        sourcePath: String,
        transforms: List<PageTransformSpec>,
        outputPath: String,
    ): Long
    suspend fun pdfToImages(
        sourcePath: String,
        outputDirPath: String,
        format: PdfImageExportFormat = PdfImageExportFormat.JPEG,
    ): List<String>
    suspend fun imagesToPdf(imagePaths: List<String>, outputPath: String, targetDpi: Int = 200): Long
    suspend fun compressToTarget(sourcePath: String, outputPath: String, target: PdfCompressTarget): Long
    suspend fun flattenRedactPdf(
        sourcePath: String,
        outputPath: String,
        boxesByPage: Map<Int, List<RedactionBox>>,
        watermark: WatermarkSpec? = null,
        stampText: String? = null,
        addPageNumbers: Boolean = false,
        ocrElementsByPage: Map<Int, List<OcrElement>> = emptyMap(),
        overlaysByPage: Map<Int, PdfPageOverlaySpec> = emptyMap(),
    ): RedactionReport
    suspend fun lockPdfWithPassword(sourcePath: String, outputPath: String, password: String): Long
    suspend fun unlockPdfWithPassword(sourcePath: String, outputPath: String, password: String): Long
    suspend fun convertToPdfA(sourcePath: String, outputPath: String): Long
}

interface CryptoVault {
    suspend fun encryptFile(sourcePath: String, vaultDestPath: String): Long
    suspend fun decryptToTempFile(vaultSourcePath: String, tempDestPath: String): Long
}
