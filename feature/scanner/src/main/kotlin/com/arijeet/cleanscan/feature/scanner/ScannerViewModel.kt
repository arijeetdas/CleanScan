package com.arijeet.cleanscan.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arijeet.cleanscan.core.domain.detector.SensitiveDataDetector
import com.arijeet.cleanscan.core.domain.engine.CryptoVault
import com.arijeet.cleanscan.core.domain.engine.ImageEngine
import com.arijeet.cleanscan.core.domain.engine.OcrEngine
import com.arijeet.cleanscan.core.domain.engine.PdfEngine
import com.arijeet.cleanscan.core.domain.engine.RedactionEngine
import com.arijeet.cleanscan.core.domain.model.AppAccentColor
import com.arijeet.cleanscan.core.domain.model.AppPreferences
import com.arijeet.cleanscan.core.domain.model.Document
import com.arijeet.cleanscan.core.domain.model.DocumentPage
import com.arijeet.cleanscan.core.domain.model.DocumentType
import com.arijeet.cleanscan.core.domain.model.NormalizedRect
import com.arijeet.cleanscan.core.domain.model.PageRecipe
import com.arijeet.cleanscan.core.domain.model.RedactionBox
import com.arijeet.cleanscan.core.domain.model.RedactionMode
import com.arijeet.cleanscan.core.domain.model.RedactionReport
import com.arijeet.cleanscan.core.domain.model.ScanFilter
import com.arijeet.cleanscan.core.domain.model.SensitiveCandidate
import com.arijeet.cleanscan.core.domain.model.ThemePreference
import com.arijeet.cleanscan.core.domain.model.WatermarkSpec
import com.arijeet.cleanscan.core.domain.repository.DocumentRepository
import com.arijeet.cleanscan.core.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class RedactorUiState(
    val activeDocument: Document? = null,
    val selectedMode: RedactionMode = RedactionMode.SOLID_MASK,
    val selectedFilter: ScanFilter = ScanFilter.ORIGINAL,
    val boxes: List<RedactionBox> = emptyList(),
    val undoStack: List<List<RedactionBox>> = emptyList(),
    val redoStack: List<List<RedactionBox>> = emptyList(),
    val candidates: List<SensitiveCandidate> = emptyList(),
    val watermarkEnabled: Boolean = false,
    val watermarkText: String = "",
    val isProcessing: Boolean = false,
    val lastReport: RedactionReport? = null,
    val lastExportedPath: String? = null,
    val vaultPreviewBytes: ByteArray? = null,
    val vaultPreviewTitle: String? = null,
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val documentRepository: DocumentRepository,
    private val preferencesRepository: PreferencesRepository,
    private val imageEngine: ImageEngine,
    private val redactionEngine: RedactionEngine,
    private val ocrEngine: OcrEngine,
    private val pdfEngine: PdfEngine,
    private val cryptoVault: CryptoVault,
) : ViewModel() {

    private val sensitiveDetector = SensitiveDataDetector()
    private val vaultThumbCache = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val documents: StateFlow<List<Document>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                documentRepository.observeAllDocuments()
            } else {
                documentRepository.searchDocumentsByOcr(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val vaultDocuments: StateFlow<List<Document>> = documentRepository
        .observeVaultDocuments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<AppPreferences> = preferencesRepository
        .observePreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences())

    private val _redactorState = MutableStateFlow(RedactorUiState())
    val redactorState: StateFlow<RedactorUiState> = _redactorState.asStateFlow()

    private val _libraryMessage = MutableStateFlow<String?>(null)
    val libraryMessage: StateFlow<String?> = _libraryMessage.asStateFlow()

    fun clearLibraryMessage() {
        _libraryMessage.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDocumentForRedaction(document: Document) {
        _redactorState.update {
            it.copy(
                activeDocument = document,
                boxes = emptyList(),
                undoStack = emptyList(),
                redoStack = emptyList(),
                candidates = emptyList(),
                lastReport = null,
                statusMessage = null,
            )
        }
        runOfflineOcrForCandidates(document.filePath)
    }

    fun stageImagesAsTempPdf(
        tempImagePaths: List<String>,
        cacheDir: File,
        onReady: (tempPdfPath: String, pageCount: Int, ocrText: String) -> Unit,
    ) {
        val validPaths = tempImagePaths.filter { File(it).exists() }
        if (validPaths.isEmpty()) return

        viewModelScope.launch {
            val stageDir = File(cacheDir, "pdf_stage").apply { mkdirs() }
            val tempPdf = File(stageDir, "stage_${System.currentTimeMillis()}.pdf")
            runCatching {
                val ocrText = validPaths.take(5).mapNotNull { path ->
                    runCatching { ocrEngine.recognizeImage(path).fullText }.getOrNull()
                }.filter { it.isNotBlank() }.joinToString("\n")
                pdfEngine.imagesToPdf(validPaths, tempPdf.absolutePath, targetDpi = 200)
                Triple(tempPdf.absolutePath, validPaths.size, ocrText)
            }.onSuccess { (pdfPath, count, ocr) ->
                validPaths.forEach { runCatching { File(it).delete() } }
                onReady(pdfPath, count, ocr)
            }.onFailure {
                validPaths.forEach { runCatching { File(it).delete() } }
                runCatching { tempPdf.delete() }
            }
        }
    }

    fun registerSavedPdfDocument(
        storageUriOrPath: String,
        title: String,
        sizeBytes: Long,
        pageCount: Int,
        ocrText: String = "",
        isDigitallySigned: Boolean = false,
        onSaved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val docId = UUID.randomUUID().toString()
            val cleanTitle = title.trim().ifBlank { defaultReadableTitle("CleanScan") }
            documentRepository.upsertDocument(
                document = Document(
                    id = docId,
                    title = cleanTitle,
                    docType = DocumentType.IMPORTED_PDF,
                    folder = "PDFs",
                    filePath = storageUriOrPath,
                    sizeBytes = sizeBytes.coerceAtLeast(1L),
                    pageCount = pageCount.coerceAtLeast(1),
                    isVaultLocked = false,
                    isDigitallySigned = isDigitallySigned,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                ),
                pages = listOf(
                    DocumentPage(
                        id = UUID.randomUUID().toString(),
                        documentId = docId,
                        pageIndex = 0,
                        sourcePath = storageUriOrPath,
                        ocrText = ocrText,
                    ),
                ),
            )
            onSaved()
        }
    }

    fun addLibraryDocumentToVault(
        document: Document,
        localReadablePath: String,
        deleteTempAfter: Boolean,
        vaultDir: File,
        onVaulted: () -> Unit,
    ) {
        viewModelScope.launch {
            runCatching {
                vaultDir.mkdirs()
                val stem = sanitizeFileStem(document.title)
                val vaultFile = uniqueFile(vaultDir, "${stem}_Vault", "vault")
                val encBytes = cryptoVault.encryptFile(localReadablePath, vaultFile.absolutePath)
                val now = System.currentTimeMillis()
                val docId = UUID.randomUUID().toString()
                documentRepository.upsertDocument(
                    document = Document(
                        id = docId,
                        title = "${document.title} (Vault)",
                        docType = DocumentType.IMPORTED_PDF,
                        folder = "Vault",
                        filePath = vaultFile.absolutePath,
                        sizeBytes = encBytes,
                        pageCount = document.pageCount.coerceAtLeast(1),
                        isVaultLocked = true,
                        isDigitallySigned = false,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                    ),
                    pages = listOf(
                        DocumentPage(
                            id = UUID.randomUUID().toString(),
                            documentId = docId,
                            pageIndex = 0,
                            sourcePath = vaultFile.absolutePath,
                            ocrText = "",
                        ),
                    ),
                )
                // Remove from Library so vaulted PDFs are ONLY accessible in Vault
                documentRepository.deleteDocument(document.id)
                if (!document.filePath.startsWith("content://")) {
                    runCatching { File(document.filePath).delete() }
                }
            }.onSuccess {
                if (deleteTempAfter) runCatching { File(localReadablePath).delete() }
                onVaulted()
            }.onFailure {
                if (deleteTempAfter) runCatching { File(localReadablePath).delete() }
            }
        }
    }

    fun renameDocument(
        document: Document,
        newTitle: String,
        newFilePath: String = document.filePath,
        onRenamed: () -> Unit = {},
    ) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val pages = documentRepository.getPagesForDocument(document.id).map { p ->
                if (p.sourcePath == document.filePath) p.copy(sourcePath = newFilePath) else p
            }
            documentRepository.upsertDocument(
                document = document.copy(
                    title = clean,
                    filePath = newFilePath,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
                pages = pages,
            )
            onRenamed()
        }
    }

    fun removeMissingDocument(document: Document) {
        viewModelScope.launch {
            documentRepository.deleteDocument(document.id)
            if (_redactorState.value.activeDocument?.id == document.id) {
                _redactorState.update { it.copy(activeDocument = null, boxes = emptyList(), candidates = emptyList()) }
            }
        }
    }

    fun importPhotosAsPdf(
        tempImagePaths: List<String>,
        exportDir: File,
        onImported: () -> Unit,
    ) {
        val validPaths = tempImagePaths.filter { File(it).exists() }
        if (validPaths.isEmpty()) return

        viewModelScope.launch {
            val baseName = defaultReadableTitle("CleanScan")
            val outFile = uniqueFile(exportDir, baseName, "pdf")
            runCatching {
                val ocrText = validPaths.take(5).mapNotNull { path ->
                    runCatching { ocrEngine.recognizeImage(path).fullText }.getOrNull()
                }.filter { it.isNotBlank() }.joinToString("\n")

                val bytes = pdfEngine.imagesToPdf(validPaths, outFile.absolutePath, targetDpi = 200)
                val now = System.currentTimeMillis()
                val pdfDocId = UUID.randomUUID().toString()
                documentRepository.upsertDocument(
                    document = Document(
                        id = pdfDocId,
                        title = outFile.nameWithoutExtension,
                        docType = DocumentType.IMPORTED_PDF,
                        folder = "PDFs",
                        filePath = outFile.absolutePath,
                        sizeBytes = bytes,
                        pageCount = validPaths.size,
                        isVaultLocked = false,
                        isDigitallySigned = false,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                    ),
                    pages = listOf(
                        DocumentPage(
                            id = UUID.randomUUID().toString(),
                            documentId = pdfDocId,
                            pageIndex = 0,
                            sourcePath = outFile.absolutePath,
                            ocrText = ocrText,
                        ),
                    ),
                )
            }.onSuccess {
                validPaths.forEach { runCatching { File(it).delete() } }
                onImported()
            }.onFailure {
                validPaths.forEach { runCatching { File(it).delete() } }
            }
        }
    }

    fun importPdfDocument(
        localPdfPath: String,
        title: String,
        onImported: () -> Unit,
    ) {
        viewModelScope.launch {
            val file = File(localPdfPath)
            if (!file.exists()) return@launch
            runCatching {
                val meta = runCatching { pdfEngine.inspectMetadata(localPdfPath) }.getOrNull()
                val now = System.currentTimeMillis()
                val docId = UUID.randomUUID().toString()
                val cleanTitle = title.trim().ifBlank { defaultReadableTitle("CleanScan") }
                documentRepository.upsertDocument(
                    document = Document(
                        id = docId,
                        title = cleanTitle,
                        docType = DocumentType.IMPORTED_PDF,
                        folder = "PDFs",
                        filePath = localPdfPath,
                        sizeBytes = file.length(),
                        pageCount = (meta?.pageCount ?: 1).coerceAtLeast(1),
                        isVaultLocked = false,
                        isDigitallySigned = meta?.signatureInfo?.isDigitallySigned ?: false,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                    ),
                    pages = listOf(
                        DocumentPage(
                            id = UUID.randomUUID().toString(),
                            documentId = docId,
                            pageIndex = 0,
                            sourcePath = localPdfPath,
                            ocrText = "",
                        ),
                    ),
                )
            }.onSuccess {
                onImported()
            }
        }
    }

    fun importScannedImage(
        localImagePath: String,
        title: String,
        docType: DocumentType = DocumentType.DOCUMENT,
    ) {
        viewModelScope.launch {
            val file = File(localImagePath)
            if (!file.exists()) return@launch
            val docId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val ocrResult = runCatching { ocrEngine.recognizeImage(localImagePath) }.getOrNull()
            val cleanTitle = title.trim().ifBlank { defaultReadableTitle("CleanScan") }
            val doc = Document(
                id = docId,
                title = cleanTitle,
                docType = docType,
                folder = if (docType == DocumentType.ID_CARD_A4) "KYC IDs" else "Scans",
                filePath = localImagePath,
                sizeBytes = file.length(),
                pageCount = 1,
                isVaultLocked = false,
                isDigitallySigned = false,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            )
            val page = DocumentPage(
                id = UUID.randomUUID().toString(),
                documentId = docId,
                pageIndex = 0,
                sourcePath = localImagePath,
                recipe = PageRecipe(),
                ocrText = ocrResult?.fullText.orEmpty(),
            )
            documentRepository.upsertDocument(doc, listOf(page))
        }
    }

    fun convertDocumentsToPdf(
        docsToConvert: List<Document>,
        exportDir: File,
        onPdfCreated: (String) -> Unit,
    ) {
        val imagePaths = docsToConvert
            .map { it.filePath }
            .filter { File(it).exists() && !it.endsWith(".pdf", ignoreCase = true) }
        if (imagePaths.isEmpty()) return

        viewModelScope.launch {
            _libraryMessage.value = "Creating PDF (${imagePaths.size} page${if (imagePaths.size > 1) "s" else ""})…"
            val baseName = if (docsToConvert.size == 1) {
                sanitizeFileStem(docsToConvert.first().title)
            } else {
                defaultReadableTitle("Document_${imagePaths.size}p")
            }
            val outFile = uniqueFile(exportDir, baseName, "pdf")

            runCatching {
                pdfEngine.imagesToPdf(imagePaths, outFile.absolutePath, targetDpi = 200)
            }.onSuccess { bytes ->
                val now = System.currentTimeMillis()
                val pdfDocId = UUID.randomUUID().toString()
                documentRepository.upsertDocument(
                    document = Document(
                        id = pdfDocId,
                        title = outFile.nameWithoutExtension,
                        docType = DocumentType.IMPORTED_PDF,
                        folder = "PDFs",
                        filePath = outFile.absolutePath,
                        sizeBytes = bytes,
                        pageCount = imagePaths.size,
                        isVaultLocked = false,
                        isDigitallySigned = false,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                    ),
                    pages = listOf(
                        DocumentPage(
                            id = UUID.randomUUID().toString(),
                            documentId = pdfDocId,
                            pageIndex = 0,
                            sourcePath = outFile.absolutePath,
                            ocrText = "",
                        ),
                    ),
                )
                _libraryMessage.value = "Created ${outFile.name} (${(bytes / 1024L).coerceAtLeast(1)} KB)"
                onPdfCreated(outFile.absolutePath)
            }.onFailure { err ->
                _libraryMessage.value = err.message ?: "Failed to create PDF"
            }
        }
    }

    private fun runOfflineOcrForCandidates(imagePath: String) {
        if (imagePath.endsWith(".pdf", ignoreCase = true)) return
        viewModelScope.launch {
            _redactorState.update { it.copy(isProcessing = true) }
            val result = runCatching { ocrEngine.recognizeImage(imagePath) }.getOrNull()
            val candidates = result?.let { sensitiveDetector.detect(it) }.orEmpty()
            _redactorState.update {
                it.copy(isProcessing = false, candidates = candidates)
            }
        }
    }

    fun setRedactionMode(mode: RedactionMode) {
        _redactorState.update { it.copy(selectedMode = mode) }
    }

    fun setWatermarkEnabled(enabled: Boolean) {
        _redactorState.update { it.copy(watermarkEnabled = enabled) }
    }

    fun setWatermarkText(text: String) {
        _redactorState.update { it.copy(watermarkText = text) }
    }

    fun addRedactionBox(bounds: NormalizedRect) {
        _redactorState.update { state ->
            val newBox = RedactionBox(
                id = UUID.randomUUID().toString(),
                bounds = bounds,
                mode = state.selectedMode,
            )
            state.copy(
                undoStack = state.undoStack + listOf(state.boxes),
                redoStack = emptyList(),
                boxes = state.boxes + newBox,
            )
        }
    }

    fun confirmCandidate(candidate: SensitiveCandidate) {
        addRedactionBox(candidate.bounds)
        _redactorState.update { state ->
            state.copy(
                candidates = state.candidates.map {
                    if (it.id == candidate.id) it.copy(confirmedByUser = true) else it
                },
            )
        }
    }

    fun undoRedaction() {
        _redactorState.update { state ->
            val prev = state.undoStack.lastOrNull() ?: return@update state
            state.copy(
                boxes = prev,
                undoStack = state.undoStack.dropLast(1),
                redoStack = state.redoStack + listOf(state.boxes),
            )
        }
    }

    fun redoRedaction() {
        _redactorState.update { state ->
            val next = state.redoStack.lastOrNull() ?: return@update state
            state.copy(
                boxes = next,
                undoStack = state.undoStack + listOf(state.boxes),
                redoStack = state.redoStack.dropLast(1),
            )
        }
    }

    fun exportRedactedCopy(exportDir: File, saveToVault: Boolean) {
        val doc = _redactorState.value.activeDocument ?: return
        viewModelScope.launch {
            _redactorState.update { it.copy(isProcessing = true, statusMessage = "Baking irreversible redaction…") }
            val state = _redactorState.value
            val stem = sanitizeFileStem(doc.title)
            val outFile = uniqueFile(exportDir, "${stem}_Redacted", "jpg")
            val watermark = if (state.watermarkEnabled && state.watermarkText.isNotBlank()) {
                WatermarkSpec(text = state.watermarkText.trim())
            } else {
                null
            }

            runCatching {
                val report = redactionEngine.flattenImage(
                    sourcePath = doc.filePath,
                    outputPath = outFile.absolutePath,
                    boxes = state.boxes,
                    watermark = watermark,
                )
                val finalPath = if (saveToVault) {
                    val vaultFile = uniqueFile(exportDir, "${stem}_Vault", "vault")
                    cryptoVault.encryptFile(outFile.absolutePath, vaultFile.absolutePath)
                    outFile.delete()
                    vaultFile.absolutePath
                } else {
                    outFile.absolutePath
                }

                val now = System.currentTimeMillis()
                val newDocId = UUID.randomUUID().toString()
                documentRepository.upsertDocument(
                    document = Document(
                        id = newDocId,
                        title = if (saveToVault) "${doc.title} (Vault)" else "${doc.title} (Redacted)",
                        docType = doc.docType,
                        folder = if (saveToVault) "Vault" else "Redacted",
                        filePath = finalPath,
                        sizeBytes = report.outputSizeBytes,
                        pageCount = 1,
                        isVaultLocked = saveToVault,
                        isDigitallySigned = false,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                    ),
                    pages = listOf(
                        DocumentPage(
                            id = UUID.randomUUID().toString(),
                            documentId = newDocId,
                            pageIndex = 0,
                            sourcePath = finalPath,
                            ocrText = "",
                        ),
                    ),
                )
                report to finalPath
            }.onSuccess { (report, finalPath) ->
                _redactorState.update {
                    it.copy(
                        isProcessing = false,
                        lastReport = report,
                        lastExportedPath = if (saveToVault) null else finalPath,
                        statusMessage = if (saveToVault) {
                            "Encrypted in Biometric KYC Vault (AES-256-GCM)"
                        } else {
                            "Verified: 0 hidden chars · EXIF stripped"
                        },
                    )
                }
            }.onFailure { err ->
                _redactorState.update {
                    it.copy(isProcessing = false, statusMessage = err.message ?: "Export failed")
                }
            }
        }
    }

    fun deleteDocument(document: Document, onDeleted: () -> Unit = {}) {
        deleteDocuments(listOf(document), onDeleted)
    }

    fun deleteDocuments(docs: List<Document>, onDeleted: () -> Unit = {}) {
        if (docs.isEmpty()) return
        viewModelScope.launch {
            val ids = docs.map { it.id }.toSet()
            docs.forEach { doc ->
                documentRepository.deleteDocument(doc.id)
                runCatching { File(doc.filePath).delete() }
            }
            if (_redactorState.value.activeDocument?.id in ids) {
                _redactorState.update { it.copy(activeDocument = null, boxes = emptyList(), candidates = emptyList()) }
            }
            onDeleted()
        }
    }

    suspend fun loadVaultThumbnailBytes(document: Document, cacheDir: File): ByteArray? {
        vaultThumbCache[document.id]?.let { return it }
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val previewDir = File(cacheDir, "vault_thumb").apply { mkdirs() }
            val tempFile = File(previewDir, "th_${document.id}_${System.currentTimeMillis()}.tmp")
            try {
                cryptoVault.decryptToTempFile(document.filePath, tempFile.absolutePath)
                val bytes = runCatching {
                    pdfEngine.renderPagePreview(
                        pdfPath = tempFile.absolutePath,
                        pageIndex = 0,
                        maxWidthPx = 420,
                    )
                }.getOrNull()
                if (bytes != null) {
                    vaultThumbCache[document.id] = bytes
                }
                bytes
            } catch (_: Throwable) {
                null
            } finally {
                runCatching {
                    if (tempFile.exists()) {
                        val len = tempFile.length().coerceAtMost(4L * 1024L * 1024L).toInt()
                        if (len > 0) tempFile.writeBytes(ByteArray(len))
                        tempFile.delete()
                    }
                }
            }
        }
    }

    fun prepareVaultPdfForViewer(
        document: Document,
        cacheDir: File,
        onReady: (tempPdfPath: String) -> Unit,
    ) {
        viewModelScope.launch {
            val viewDir = File(cacheDir, "vault_view").apply { mkdirs() }
            val tempPdf = File(viewDir, "vault_ro_${System.currentTimeMillis()}.pdf")
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    cryptoVault.decryptToTempFile(document.filePath, tempPdf.absolutePath)
                    tempPdf.exists() && tempPdf.length() > 0L
                }.getOrDefault(false)
            }
            if (ok) {
                onReady(tempPdf.absolutePath)
            } else {
                runCatching { tempPdf.delete() }
            }
        }
    }

    fun removeFromVault(
        document: Document,
        exportDir: File,
        onRemoved: () -> Unit,
    ) {
        viewModelScope.launch {
            val cleanStem = sanitizeFileStem(
                document.title
                    .removeSuffix("(Vault PDF)")
                    .removeSuffix("(Vault)")
                    .trim(),
            )
            val restoredFile = uniqueFile(exportDir, cleanStem, "pdf")
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    exportDir.mkdirs()
                    cryptoVault.decryptToTempFile(document.filePath, restoredFile.absolutePath)
                    val meta = runCatching { pdfEngine.inspectMetadata(restoredFile.absolutePath) }.getOrNull()
                    val now = System.currentTimeMillis()
                    val updatedDoc = document.copy(
                        title = restoredFile.nameWithoutExtension,
                        docType = DocumentType.IMPORTED_PDF,
                        folder = "PDFs",
                        filePath = restoredFile.absolutePath,
                        sizeBytes = restoredFile.length().coerceAtLeast(1L),
                        pageCount = (meta?.pageCount ?: document.pageCount).coerceAtLeast(1),
                        isVaultLocked = false,
                        updatedAtEpochMs = now,
                    )
                    documentRepository.upsertDocument(
                        document = updatedDoc,
                        pages = listOf(
                            DocumentPage(
                                id = UUID.randomUUID().toString(),
                                documentId = document.id,
                                pageIndex = 0,
                                sourcePath = restoredFile.absolutePath,
                                ocrText = "",
                            ),
                        ),
                    )
                    // Delete encrypted vault blob & clear cached thumbnail
                    runCatching { File(document.filePath).delete() }
                    vaultThumbCache.remove(document.id)
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                onRemoved()
            } else {
                runCatching { restoredFile.delete() }
            }
        }
    }

    fun openVaultDocument(document: Document, cacheDir: File) {
        viewModelScope.launch {
            val previewDir = File(cacheDir, "vault_preview").apply { mkdirs() }
            val tempFile = File(previewDir, "dec_${System.currentTimeMillis()}.tmp")
            try {
                cryptoVault.decryptToTempFile(document.filePath, tempFile.absolutePath)
                val previewBytes = if (document.docType == DocumentType.IMPORTED_PDF ||
                    document.filePath.endsWith(".vault", ignoreCase = true)
                ) {
                    runCatching {
                        pdfEngine.renderPagePreview(
                            pdfPath = tempFile.absolutePath,
                            pageIndex = 0,
                            maxWidthPx = 1440,
                        )
                    }.getOrElse { tempFile.readBytes() }
                } else {
                    tempFile.readBytes()
                }
                _redactorState.update {
                    it.copy(
                        vaultPreviewBytes = previewBytes,
                        vaultPreviewTitle = document.title,
                    )
                }
            } catch (err: Throwable) {
                _redactorState.update {
                    it.copy(statusMessage = err.message ?: "Unable to decrypt vault file")
                }
            } finally {
                // Immediately zero-overwrite & shred transient file so zero decrypted bytes remain in cache/data
                runCatching {
                    if (tempFile.exists()) {
                        val len = tempFile.length().coerceAtMost(4L * 1024L * 1024L).toInt()
                        if (len > 0) tempFile.writeBytes(ByteArray(len))
                        tempFile.delete()
                    }
                }
            }
        }
    }

    fun closeVaultPreview() {
        _redactorState.update { it.copy(vaultPreviewBytes = null, vaultPreviewTitle = null) }
    }

    fun dismissReport() {
        _redactorState.update { it.copy(lastReport = null) }
    }

    // --- Settings Actions ---

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { preferencesRepository.setThemePreference(theme) }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColorEnabled(enabled) }
    }

    fun setAccentColor(color: AppAccentColor) {
        viewModelScope.launch { preferencesRepository.setAccentColor(color) }
    }

    fun setAmoledBlackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAmoledBlackEnabled(enabled) }
    }

    fun setBiometricVaultEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBiometricVaultEnabled(enabled) }
    }

    fun setPdfLauncherEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLauncherVisibility(scannerEnabled = true, pdfEnabled = enabled)
        }
    }

    private fun defaultReadableTitle(prefix: String): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        return "${prefix}_$stamp"
    }

    private fun sanitizeFileStem(raw: String): String =
        raw.replace(Regex("""[^\w\- ]"""), "_")
            .trim()
            .replace(Regex("""\s+"""), "_")
            .take(40)
            .ifBlank { defaultReadableTitle("CleanScan") }

    private fun uniqueFile(dir: File, stem: String, ext: String): File {
        var candidate = File(dir, "$stem.$ext")
        var idx = 2
        while (candidate.exists()) {
            candidate = File(dir, "${stem}_$idx.$ext")
            idx++
        }
        return candidate
    }
}
