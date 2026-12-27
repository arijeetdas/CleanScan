package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSpecSerializationTest {

    private val json = Json { encodeDefaults = true }

    @Test
    fun taskSpecsRoundTripCleanlyWithoutBitmaps() {
        val specs: List<TaskSpec> = listOf(
            TaskSpec.ExportRedactedPdf(
                documentId = "doc-1",
                outputFileName = "kyc_redacted.pdf",
                strategy = PdfRedactionStrategy.KYC_FLATTEN,
                watermark = WatermarkSpec("For Hotel Check-in Only"),
                saveToVault = true,
            ),
            TaskSpec.CompressPdfToTarget(
                sourceDocumentId = "doc-2",
                outputFileName = "exam_200kb.pdf",
                target = PdfCompressTarget(maxBytes = 200_000L, grayscale = true),
            ),
            TaskSpec.MergePdfs(
                sourceDocumentIds = listOf("doc-1", "doc-2"),
                outputFileName = "merged.pdf",
            ),
        )

        specs.forEach { spec ->
            val encoded = json.encodeToString(TaskSpec.serializer(), spec)
            val decoded = json.decodeFromString(TaskSpec.serializer(), encoded)
            assertEquals(spec, decoded)
        }
    }
}
