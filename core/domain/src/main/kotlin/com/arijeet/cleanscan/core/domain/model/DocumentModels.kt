package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class DocumentType {
    DOCUMENT,
    ID_CARD_A4,
    BOOK,
    WHITEBOARD,
    RECEIPT,
    BUSINESS_CARD,
    IMPORTED_PDF,
}

@Serializable
enum class ScanFilter {
    ORIGINAL,
    MAGIC_COLOR,
    CRISP_BW,
    GRAYSCALE,
    WHITEBOARD,
    NIGHT_INVERT,
}

@Serializable
enum class ReadingMode {
    LIGHT,
    SEPIA,
    NIGHT_INVERT,
}

@Serializable
data class NormalizedPoint(
    val x: Float,
    val y: Float,
) {
    init {
        require(x in 0f..1f && y in 0f..1f) { "NormalizedPoint must be within [0f, 1f]" }
    }
}

/**
 * Non-destructive edit recipe persisted as JSON in Room for instant Undo/Redo.
 * Permanent pixel baking executes strictly on explicit Export / Share Redacted Copy.
 */
@Serializable
data class PageRecipe(
    val filter: ScanFilter = ScanFilter.ORIGINAL,
    val rotationDegrees: Int = 0,
    val cropCorners: List<NormalizedPoint> = emptyList(),
    val redactionBoxes: List<RedactionBox> = emptyList(),
    val watermark: WatermarkSpec? = null,
)

data class Document(
    val id: String,
    val title: String,
    val docType: DocumentType,
    val folder: String,
    val filePath: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val isVaultLocked: Boolean,
    val isDigitallySigned: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

data class DocumentPage(
    val id: String,
    val documentId: String,
    val pageIndex: Int,
    val sourcePath: String,
    val recipe: PageRecipe = PageRecipe(),
    val ocrText: String = "",
)
