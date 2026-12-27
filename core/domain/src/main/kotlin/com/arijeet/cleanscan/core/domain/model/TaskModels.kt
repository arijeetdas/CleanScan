package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TaskType {
    EXPORT_REDACTED_PDF,
    COMPRESS_PDF_TARGET,
    MERGE_PDFS,
    SPLIT_PDF,
    IMAGES_TO_PDF,
    RUN_OCR_INDEX,
}

@Serializable
enum class TaskStatus {
    QUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
}

/**
 * Serializable command payloads for :core:tasks.
 * Strictly stores file paths/URIs and parameters — NEVER raw Bitmaps.
 */
@Serializable
sealed interface TaskSpec {
    val taskType: TaskType

    @Serializable
    @SerialName("export_redacted_pdf")
    data class ExportRedactedPdf(
        val documentId: String,
        val outputFileName: String,
        val strategy: PdfRedactionStrategy = PdfRedactionStrategy.KYC_FLATTEN,
        val watermark: WatermarkSpec? = null,
        val saveToVault: Boolean = false,
    ) : TaskSpec {
        override val taskType: TaskType get() = TaskType.EXPORT_REDACTED_PDF
    }

    @Serializable
    @SerialName("compress_pdf_target")
    data class CompressPdfToTarget(
        val sourceDocumentId: String,
        val outputFileName: String,
        val target: PdfCompressTarget,
    ) : TaskSpec {
        override val taskType: TaskType get() = TaskType.COMPRESS_PDF_TARGET
    }

    @Serializable
    @SerialName("merge_pdfs")
    data class MergePdfs(
        val sourceDocumentIds: List<String>,
        val outputFileName: String,
    ) : TaskSpec {
        override val taskType: TaskType get() = TaskType.MERGE_PDFS
    }

    @Serializable
    @SerialName("split_pdf")
    data class SplitPdf(
        val sourceDocumentId: String,
        val pageIndicesZeroBased: List<Int>,
        val outputFileName: String,
    ) : TaskSpec {
        override val taskType: TaskType get() = TaskType.SPLIT_PDF
    }

    @Serializable
    @SerialName("images_to_pdf")
    data class ImagesToPdf(
        val imagePaths: List<String>,
        val outputFileName: String,
        val targetDpi: Int = 200,
    ) : TaskSpec {
        override val taskType: TaskType get() = TaskType.IMAGES_TO_PDF
    }

    @Serializable
    @SerialName("run_ocr_index")
    data class RunOcrIndex(
        val documentId: String,
    ) : TaskSpec {
        override val taskType: TaskType get() = TaskType.RUN_OCR_INDEX
    }
}

data class TaskRecord(
    val taskId: String,
    val taskType: TaskType,
    val payloadJson: String,
    val status: TaskStatus,
    val progress: Int,
    val currentStepLabel: String,
    val attemptCount: Int,
    val errorCode: String? = null,
    val errorMessage: String? = null,
    val outputDocumentId: String? = null,
    val stagingPath: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)
