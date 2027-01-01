package com.arijeet.cleanscan.feature.pdfstudio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arijeet.cleanscan.core.domain.engine.CryptoVault
import com.arijeet.cleanscan.core.domain.engine.OcrEngine
import com.arijeet.cleanscan.core.domain.engine.PdfEngine
import com.arijeet.cleanscan.core.domain.model.Document
import com.arijeet.cleanscan.core.domain.model.DocumentPage
import com.arijeet.cleanscan.core.domain.model.DocumentType
import com.arijeet.cleanscan.core.domain.model.FileSizeFormatter
import com.arijeet.cleanscan.core.domain.model.NormalizedPoint
import com.arijeet.cleanscan.core.domain.model.NormalizedRect
import com.arijeet.cleanscan.core.domain.model.OcrElement
import com.arijeet.cleanscan.core.domain.model.PageTransformSpec
import com.arijeet.cleanscan.core.domain.model.PdfCompressTarget
import com.arijeet.cleanscan.core.domain.model.PdfCropRect
import com.arijeet.cleanscan.core.domain.model.PdfDocumentCapabilities
import com.arijeet.cleanscan.core.domain.model.PdfFontFamily
import com.arijeet.cleanscan.core.domain.model.PdfImageAnnotation
import com.arijeet.cleanscan.core.domain.model.PdfImageExportFormat
import com.arijeet.cleanscan.core.domain.model.PdfInkStroke
import com.arijeet.cleanscan.core.domain.model.PdfMetadata
import com.arijeet.cleanscan.core.domain.model.PdfPageOverlaySpec
import com.arijeet.cleanscan.core.domain.model.PdfShapeAnnotation
import com.arijeet.cleanscan.core.domain.model.PdfShapeKind
import com.arijeet.cleanscan.core.domain.model.PdfSplitRangeParser
import com.arijeet.cleanscan.core.domain.model.PdfTextAnnotation
import com.arijeet.cleanscan.core.domain.model.PdfUpscaleBudget
import com.arijeet.cleanscan.core.domain.model.PdfUpscaleBudgetCalculator
import com.arijeet.cleanscan.core.domain.model.ReadingMode
import com.arijeet.cleanscan.core.domain.model.RedactionBox
import com.arijeet.cleanscan.core.domain.model.RedactionMode
import com.arijeet.cleanscan.core.domain.model.RedactionReport
import com.arijeet.cleanscan.core.domain.model.SignaturePreset
import com.arijeet.cleanscan.core.domain.model.SplitParseResult
import com.arijeet.cleanscan.core.domain.model.WatermarkSpec
import com.arijeet.cleanscan.core.domain.repository.DocumentRepository
import com.arijeet.cleanscan.core.domain.repository.PreferencesRepository
import com.arijeet.cleanscan.core.domain.repository.SignaturePresetRepository
import java.util.UUID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class OrganizerPageItem(
    val uid: String,
    val sourcePageIndex: Int, // -1 for blank page, -2 for image page
    val rotationDegrees: Int = 0,
    val imagePath: String? = null,
) {
    /** Semantic equality ignoring uid so comparing against originalSnapshot is exact */
    fun toSpec(): PageTransformSpec = PageTransformSpec(sourcePageIndex, rotationDegrees, imagePath)
}

enum class PdfRedactToolMode {
    NONE,
    SELECT_TEXT,
    DRAW_BOX,
    FREEHAND_DRAW,
}

data class PdfEditSnapshot(
    val organizerPages: List<OrganizerPageItem>,
    val flattenWatermarkEnabled: Boolean,
    val flattenWatermarkText: String,
    val flattenStamp: String,
    val flattenAddPageNumbers: Boolean,
    val isFlattened: Boolean = false,
    val makeOcrReadable: Boolean = false,
    val redactionBoxesByPageUid: Map<String, List<RedactionBox>> = emptyMap(),
    val overlaysByPageUid: Map<String, PdfPageOverlaySpec> = emptyMap(),
) {
    fun semanticallyEquals(other: PdfEditSnapshot?): Boolean {
        if (other == null) return false
        return organizerPages.map { it.toSpec() } == other.organizerPages.map { it.toSpec() } &&
            flattenWatermarkEnabled == other.flattenWatermarkEnabled &&
            (if (flattenWatermarkEnabled) flattenWatermarkText.trim() else "") ==
            (if (other.flattenWatermarkEnabled) other.flattenWatermarkText.trim() else "") &&
            flattenStamp == other.flattenStamp &&
            flattenAddPageNumbers == other.flattenAddPageNumbers &&
            isFlattened == other.isFlattened &&
            makeOcrReadable == other.makeOcrReadable &&
            redactionBoxesByPageUid == other.redactionBoxesByPageUid &&
            overlaysByPageUid == other.overlaysByPageUid
    }
}

enum class DetectedLinkKind {
    URL,
    EMAIL,
    PHONE,
}

data class DetectedPdfLink(
    val label: String,
    val uriString: String,
    val kind: DetectedLinkKind,
    val bounds: NormalizedRect,
)

data class PdfOperationOutput(
    val filePath: String,
    val fileName: String,
    val pageCount: Int,
    val sizeBytes: Long,
)

data class PdfOperationResult(
    val title: String,
    val summary: String,
    val outputs: List<PdfOperationOutput>,
)

data class ImageExportResult(
    val format: PdfImageExportFormat,
    val filePaths: List<String>,
)

data class PdfStudioUiState(
    val activePdfPath: String? = null,
    val metadata: PdfMetadata? = null,
    val loadError: String? = null,
    val isEncryptedLocked: Boolean = false,
    val wasUnlockedInSession: Boolean = false,
    val passwordError: String? = null,
    val operationResult: PdfOperationResult? = null,
    val imageExportResult: ImageExportResult? = null,
    val currentPageIndex: Int = 0,
    val pageDirection: Int = 1,
    val pagePreviewsBySourceIndex: Map<Int, ByteArray> = emptyMap(),
    val pageTextBySourceIndex: Map<Int, String> = emptyMap(),
    val pageWordsBySourceIndex: Map<Int, List<OcrElement>> = emptyMap(),
    val pageLinksBySourceIndex: Map<Int, List<DetectedPdfLink>> = emptyMap(),
    val readingMode: ReadingMode = ReadingMode.LIGHT,
    val isSignedReadOnlyLock: Boolean = false,
    val organizerPages: List<OrganizerPageItem> = emptyList(),
    val deletingPageUids: Set<String> = emptySet(),
    val collapsingPageUids: Set<String> = emptySet(),
    val originalSnapshot: PdfEditSnapshot? = null,
    val undoStack: List<PdfEditSnapshot> = emptyList(),
    val redoStack: List<PdfEditSnapshot> = emptyList(),
    val mergeQueuePaths: List<String> = emptyList(),
    val compressEnabled: Boolean = true,
    val targetCompressKb: Int = 200,
    val compressGrayscale: Boolean = false,
    val upscaleEnabled: Boolean = false,
    val upscaleFactor: Float = 2.0f,
    val flattenWatermarkEnabled: Boolean = false,
    val flattenWatermarkText: String = "",
    val flattenStamp: String = "",
    val flattenAddPageNumbers: Boolean = false,
    val isFlattened: Boolean = false,
    val makeOcrReadable: Boolean = false,
    val redactToolMode: PdfRedactToolMode = PdfRedactToolMode.NONE,
    val selectedRedactionMode: RedactionMode = RedactionMode.SOLID_MASK,
    val selectedRedactionBoxId: String? = null,
    val redactionBoxesByPageUid: Map<String, List<RedactionBox>> = emptyMap(),
    val overlaysByPageUid: Map<String, PdfPageOverlaySpec> = emptyMap(),
    val selectedAnnotationId: String? = null,
    val freehandColorArgb: Long = 0xFF006A60L,
    val freehandStrokePx: Float = 6f,
    val isBusy: Boolean = false,
    val busyLabel: String = "",
    val lastMessage: String? = null,
    val lastOutputPdfPath: String? = null,
    val lastRedactionReport: RedactionReport? = null,
) {
    val currentItem: OrganizerPageItem?
        get() = organizerPages.getOrNull(currentPageIndex)

    val isCurrentPageBlank: Boolean
        get() = currentItem?.sourcePageIndex == -1

    val currentPageRotation: Int
        get() = currentItem?.rotationDegrees ?: 0

    val currentPageBytes: ByteArray?
        get() = currentItem?.sourcePageIndex?.takeIf { it >= 0 }?.let { pagePreviewsBySourceIndex[it] }

    val currentPageText: String
        get() = currentItem?.sourcePageIndex?.takeIf { it >= 0 }?.let { pageTextBySourceIndex[it] }.orEmpty()

    val currentPageWords: List<OcrElement>
        get() = currentItem?.sourcePageIndex?.takeIf { it >= 0 }?.let { pageWordsBySourceIndex[it] }.orEmpty()

    val currentPageLinks: List<DetectedPdfLink>
        get() = currentItem?.sourcePageIndex?.takeIf { it >= 0 }?.let { pageLinksBySourceIndex[it] }.orEmpty()

    val currentPageRedactionBoxes: List<RedactionBox>
        get() = currentItem?.uid?.let { redactionBoxesByPageUid[it] }.orEmpty()

    val currentPageOverlay: PdfPageOverlaySpec
        get() = currentItem?.uid?.let { overlaysByPageUid[it] } ?: PdfPageOverlaySpec()

    val totalRedactionBoxCount: Int
        get() = redactionBoxesByPageUid.values.sumOf { it.size }

    val isAlreadyOcrReadable: Boolean
        get() = (metadata?.embeddedTextCharCount ?: 0) >= 24

    val currentSnapshot: PdfEditSnapshot
        get() = PdfEditSnapshot(
            organizerPages = organizerPages,
            flattenWatermarkEnabled = flattenWatermarkEnabled,
            flattenWatermarkText = flattenWatermarkText,
            flattenStamp = flattenStamp,
            flattenAddPageNumbers = flattenAddPageNumbers,
            isFlattened = isFlattened,
            makeOcrReadable = makeOcrReadable,
            redactionBoxesByPageUid = redactionBoxesByPageUid,
            overlaysByPageUid = overlaysByPageUid,
        )

    val canUndo: Boolean
        get() = activePdfPath != null && !isBusy && undoStack.isNotEmpty()

    val canRedo: Boolean
        get() = activePdfPath != null && !isBusy && redoStack.isNotEmpty()

    val canSave: Boolean
        get() = activePdfPath != null &&
            !isEncryptedLocked &&
            !isSignedReadOnlyLock &&
            !isBusy &&
            organizerPages.isNotEmpty() &&
            originalSnapshot != null &&
            !currentSnapshot.semanticallyEquals(originalSnapshot)

    val livePageCount: Int
        get() = if (activePdfPath != null) organizerPages.size else 0

    val capabilities: PdfDocumentCapabilities
        get() = PdfDocumentCapabilities.resolve(
            metadata = metadata,
            livePageCount = livePageCount,
            isEncryptedLocked = isEncryptedLocked,
            wasUnlockedInSession = wasUnlockedInSession,
            isSignedReadOnlyLock = isSignedReadOnlyLock,
            isDirty = canSave,
            canUndo = canUndo,
            canRedo = canRedo,
            targetCompressKb = targetCompressKb,
            hasLoadError = loadError != null,
            hasCachedOcrText = pageTextBySourceIndex.values.any { it.isNotBlank() },
        )

    val upscaleBudget: PdfUpscaleBudget
        get() = PdfUpscaleBudgetCalculator.evaluate(
            originalSizeBytes = metadata?.sizeBytes ?: 0L,
            pageCount = livePageCount.coerceAtLeast(1),
            targetMaxKb = targetCompressKb,
            requestedUpscaleFactor = upscaleFactor,
            grayscale = compressGrayscale,
            enforceMaxSize = compressEnabled,
        )
}

@HiltViewModel
class PdfStudioViewModel @Inject constructor(
    private val pdfEngine: PdfEngine,
    private val ocrEngine: OcrEngine,
    private val cryptoVault: CryptoVault,
    private val documentRepository: DocumentRepository,
    private val preferencesRepository: PreferencesRepository,
    private val signaturePresetRepository: SignaturePresetRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PdfStudioUiState())
    val uiState: StateFlow<PdfStudioUiState> = _uiState.asStateFlow()

    val signaturePresets: StateFlow<List<SignaturePreset>> = signaturePresetRepository
        .observePresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val vaultEnabled: StateFlow<Boolean> = preferencesRepository
        .observePreferences()
        .map { it.biometricVaultEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val libraryPdfDocuments: StateFlow<List<Document>> = documentRepository
        .observeAllDocuments()
        .map { docs ->
            docs.filter { d ->
                !d.isVaultLocked &&
                    (d.docType == DocumentType.IMPORTED_PDF ||
                        d.filePath.startsWith("content://") ||
                        d.filePath.endsWith(".pdf", ignoreCase = true))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var sourceLibraryDocumentId: String? = null
    private var uidCounter = 0

    private val urlRegex = Regex("""(?i)\b(?:https?://|www\.)[^\s<>()]+""")
    private val emailRegex = Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b""")
    private val phoneRegex = Regex("""(?<!\d)(?:\+\d{1,3}[\s-]?)?\d{10}(?!\d)""")

    fun openPdf(
        localPdfPath: String,
        libraryDocId: String? = null,
        unlockedInSession: Boolean = false,
    ) {
        sourceLibraryDocumentId = libraryDocId
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyLabel = "Opening PDF…",
                    loadError = null,
                    passwordError = null,
                    lastMessage = null,
                    lastOutputPdfPath = null,
                )
            }
            runCatching { pdfEngine.inspectMetadata(localPdfPath) }
                .onSuccess { meta ->
                    if (meta.isEncrypted) {
                        _uiState.update {
                            it.copy(
                                activePdfPath = localPdfPath,
                                metadata = meta,
                                loadError = null,
                                isEncryptedLocked = true,
                                wasUnlockedInSession = false,
                                passwordError = null,
                                organizerPages = emptyList(),
                                deletingPageUids = emptySet(),
                                collapsingPageUids = emptySet(),
                                originalSnapshot = null,
                                undoStack = emptyList(),
                                redoStack = emptyList(),
                                isBusy = false,
                                busyLabel = "",
                            )
                        }
                        return@onSuccess
                    }
                    val pages = (0 until meta.pageCount).map { idx ->
                        OrganizerPageItem(uid = "p_${++uidCounter}", sourcePageIndex = idx)
                    }
                    val initialSnap = PdfEditSnapshot(
                        organizerPages = pages,
                        flattenWatermarkEnabled = false,
                        flattenWatermarkText = "",
                        flattenStamp = "",
                        flattenAddPageNumbers = false,
                    )
                    _uiState.update {
                        it.copy(
                            activePdfPath = localPdfPath,
                            metadata = meta,
                            loadError = null,
                            isEncryptedLocked = false,
                            wasUnlockedInSession = unlockedInSession,
                            passwordError = null,
                            currentPageIndex = 0,
                            pageDirection = 1,
                            pagePreviewsBySourceIndex = emptyMap(),
                            pageTextBySourceIndex = emptyMap(),
                            pageWordsBySourceIndex = emptyMap(),
                            pageLinksBySourceIndex = emptyMap(),
                            isSignedReadOnlyLock = meta.signatureInfo.isDigitallySigned,
                            organizerPages = pages,
                            deletingPageUids = emptySet(),
                            collapsingPageUids = emptySet(),
                            originalSnapshot = initialSnap,
                            undoStack = emptyList(),
                            redoStack = emptyList(),
                            flattenWatermarkEnabled = false,
                            flattenWatermarkText = "",
                            flattenStamp = "",
                            flattenAddPageNumbers = false,
                            isFlattened = false,
                            makeOcrReadable = false,
                            redactToolMode = PdfRedactToolMode.NONE,
                            selectedRedactionBoxId = null,
                            redactionBoxesByPageUid = emptyMap(),
                            overlaysByPageUid = emptyMap(),
                            selectedAnnotationId = null,
                            mergeQueuePaths = listOf(localPdfPath),
                            isBusy = false,
                            busyLabel = "",
                        )
                    }
                    prefetchAroundCurrentPage()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            activePdfPath = null,
                            metadata = null,
                            isEncryptedLocked = false,
                            wasUnlockedInSession = false,
                            loadError = err.message ?: "Unable to open PDF (file may be corrupt or empty)",
                            isBusy = false,
                            busyLabel = "",
                        )
                    }
                }
        }
    }

    fun dismissOperationResult() {
        _uiState.update { it.copy(operationResult = null) }
    }

    fun clearLoadError() {
        _uiState.update { it.copy(loadError = null) }
    }

    fun unlockLockedPdfInSession(password: String, workingDir: File) {
        val path = _uiState.value.activePdfPath ?: return
        if (password.isBlank()) {
            _uiState.update { it.copy(passwordError = "Enter the PDF password") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Unlocking PDF…", passwordError = null) }
            val stem = File(path).nameWithoutExtension.take(32)
            val outFile = uniquePdf(workingDir, "${stem}_Unlocked")
            runCatching {
                pdfEngine.unlockPdfWithPassword(path, outFile.absolutePath, password)
            }.onSuccess {
                openPdf(outFile.absolutePath, unlockedInSession = true)
            }.onFailure { err ->
                runCatching { outFile.delete() }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        passwordError = err.message ?: "Incorrect password",
                    )
                }
            }
        }
    }

    /**
     * Pre-renders current page + immediate neighbors so swipe/button page switches are instant & glitch-free,
     * and extracts selectable text + clickable links/emails/phones offline via bundled ML Kit OCR.
     */
    private fun prefetchAroundCurrentPage() {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        val mode = state.readingMode
        val cur = state.currentPageIndex
        val indicesToLoad = listOf(cur, cur + 1, cur - 1)
            .mapNotNull { state.organizerPages.getOrNull(it)?.sourcePageIndex }
            .filter { it >= 0 }
            .distinct()

        indicesToLoad.forEach { srcIdx ->
            if (srcIdx !in state.pagePreviewsBySourceIndex) {
                viewModelScope.launch {
                    runCatching {
                        pdfEngine.renderPagePreview(
                            pdfPath = path,
                            pageIndex = srcIdx,
                            maxWidthPx = 2200,
                            readingMode = mode,
                        )
                    }.onSuccess { bytes ->
                        _uiState.update { s ->
                            s.copy(pagePreviewsBySourceIndex = s.pagePreviewsBySourceIndex + (srcIdx to bytes))
                        }
                        if (srcIdx == state.organizerPages.getOrNull(_uiState.value.currentPageIndex)?.sourcePageIndex) {
                            extractTextAndLinksForPage(srcIdx, bytes)
                        }
                    }
                }
            } else if (srcIdx == state.organizerPages.getOrNull(cur)?.sourcePageIndex && srcIdx !in state.pageTextBySourceIndex) {
                val cachedBytes = state.pagePreviewsBySourceIndex[srcIdx] ?: return@forEach
                extractTextAndLinksForPage(srcIdx, cachedBytes)
            }
        }
    }

    private fun extractTextAndLinksForPage(sourceIndex: Int, previewBytes: ByteArray) {
        viewModelScope.launch {
            runCatching {
                val tempFile = withContext(Dispatchers.IO) {
                    File.createTempFile("pdf_ocr_$sourceIndex", ".png").apply { writeBytes(previewBytes) }
                }
                try {
                    val ocr = ocrEngine.recognizeImage(tempFile.absolutePath)
                    val words = mutableListOf<OcrElement>()
                    val links = mutableListOf<DetectedPdfLink>()
                    ocr.blocks.forEach { block ->
                        block.lines.forEach { line ->
                            if (line.elements.isNotEmpty()) {
                                words.addAll(line.elements.filter { it.text.isNotBlank() })
                            } else if (line.text.isNotBlank()) {
                                words += OcrElement(text = line.text, bounds = line.bounds)
                            }
                            urlRegex.findAll(line.text).forEach { m ->
                                val raw = m.value.trimEnd('.', ',', ';', ')')
                                val uri = if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"
                                links += DetectedPdfLink(raw, uri, DetectedLinkKind.URL, line.bounds)
                            }
                            emailRegex.findAll(line.text).forEach { m ->
                                links += DetectedPdfLink(m.value, "mailto:${m.value}", DetectedLinkKind.EMAIL, line.bounds)
                            }
                            phoneRegex.findAll(line.text).forEach { m ->
                                val clean = m.value.filter { it.isDigit() || it == '+' }
                                links += DetectedPdfLink(m.value, "tel:$clean", DetectedLinkKind.PHONE, line.bounds)
                            }
                        }
                    }
                    Triple(ocr.fullText, words, links.distinctBy { it.uriString })
                } finally {
                    tempFile.delete()
                }
            }.onSuccess { (text, words, links) ->
                _uiState.update { s ->
                    s.copy(
                        pageTextBySourceIndex = s.pageTextBySourceIndex + (sourceIndex to text),
                        pageWordsBySourceIndex = s.pageWordsBySourceIndex + (sourceIndex to words),
                        pageLinksBySourceIndex = s.pageLinksBySourceIndex + (sourceIndex to links),
                    )
                }
            }
        }
    }

    private fun mutateWithUndo(
        reRender: Boolean = true,
        transform: (PdfStudioUiState) -> PdfStudioUiState,
    ) {
        _uiState.update { current ->
            val prevSnap = current.currentSnapshot
            val updated = transform(current)
            val safeIndex = if (updated.organizerPages.isEmpty()) 0 else {
                updated.currentPageIndex.coerceIn(0, updated.organizerPages.lastIndex)
            }
            updated.copy(
                currentPageIndex = safeIndex,
                undoStack = (current.undoStack + prevSnap).takeLast(40),
                redoStack = emptyList(),
            )
        }
        if (reRender) prefetchAroundCurrentPage()
    }

    fun undo() {
        val current = _uiState.value
        val prev = current.undoStack.lastOrNull() ?: return
        _uiState.update { state ->
            val safeIdx = if (prev.organizerPages.isEmpty()) 0 else state.currentPageIndex.coerceIn(0, prev.organizerPages.lastIndex)
            state.copy(
                organizerPages = prev.organizerPages,
                flattenWatermarkEnabled = prev.flattenWatermarkEnabled,
                flattenWatermarkText = prev.flattenWatermarkText,
                flattenStamp = prev.flattenStamp,
                flattenAddPageNumbers = prev.flattenAddPageNumbers,
                isFlattened = prev.isFlattened,
                makeOcrReadable = prev.makeOcrReadable,
                redactionBoxesByPageUid = prev.redactionBoxesByPageUid,
                overlaysByPageUid = prev.overlaysByPageUid,
                selectedRedactionBoxId = null,
                selectedAnnotationId = null,
                currentPageIndex = safeIdx,
                undoStack = state.undoStack.dropLast(1),
                redoStack = state.redoStack + state.currentSnapshot,
            )
        }
        prefetchAroundCurrentPage()
    }

    fun redo() {
        val current = _uiState.value
        val next = current.redoStack.lastOrNull() ?: return
        _uiState.update { state ->
            val safeIdx = if (next.organizerPages.isEmpty()) 0 else state.currentPageIndex.coerceIn(0, next.organizerPages.lastIndex)
            state.copy(
                organizerPages = next.organizerPages,
                flattenWatermarkEnabled = next.flattenWatermarkEnabled,
                flattenWatermarkText = next.flattenWatermarkText,
                flattenStamp = next.flattenStamp,
                flattenAddPageNumbers = next.flattenAddPageNumbers,
                isFlattened = next.isFlattened,
                makeOcrReadable = next.makeOcrReadable,
                redactionBoxesByPageUid = next.redactionBoxesByPageUid,
                overlaysByPageUid = next.overlaysByPageUid,
                selectedRedactionBoxId = null,
                selectedAnnotationId = null,
                currentPageIndex = safeIdx,
                undoStack = state.undoStack + state.currentSnapshot,
                redoStack = state.redoStack.dropLast(1),
            )
        }
        prefetchAroundCurrentPage()
    }

    fun resetAllEdits() {
        val orig = _uiState.value.originalSnapshot ?: return
        if (!_uiState.value.canSave) return
        mutateWithUndo(reRender = true) { state ->
            state.copy(
                organizerPages = orig.organizerPages,
                flattenWatermarkEnabled = orig.flattenWatermarkEnabled,
                flattenWatermarkText = orig.flattenWatermarkText,
                flattenStamp = orig.flattenStamp,
                flattenAddPageNumbers = orig.flattenAddPageNumbers,
                isFlattened = orig.isFlattened,
                makeOcrReadable = orig.makeOcrReadable,
                redactionBoxesByPageUid = orig.redactionBoxesByPageUid,
                overlaysByPageUid = orig.overlaysByPageUid,
                selectedRedactionBoxId = null,
                selectedAnnotationId = null,
                redactToolMode = PdfRedactToolMode.NONE,
                lastMessage = "All edits reset",
            )
        }
    }

    fun closePdf() {
        sourceLibraryDocumentId = null
        _uiState.value = PdfStudioUiState()
    }

    fun editCopyOfSignedPdf(workingDir: File) {
        val current = _uiState.value.activePdfPath ?: return
        viewModelScope.launch {
            val src = File(current)
            val copy = uniquePdf(workingDir, "${src.nameWithoutExtension.take(36)}_Copy")
            runCatching { src.copyTo(copy, overwrite = true) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            activePdfPath = copy.absolutePath,
                            isSignedReadOnlyLock = false,
                            lastMessage = "Editing unsigned copy; original signed PDF untouched.",
                        )
                    }
                }
        }
    }

    fun goToPage(index: Int) {
        val total = _uiState.value.organizerPages.size
        if (total <= 0) return
        val clamped = index.coerceIn(0, total - 1)
        val prev = _uiState.value.currentPageIndex
        if (clamped != prev) {
            _uiState.update {
                it.copy(
                    currentPageIndex = clamped,
                    pageDirection = if (clamped > prev) 1 else -1,
                )
            }
            prefetchAroundCurrentPage()
        }
    }

    fun clearLastMessage() {
        _uiState.update { it.copy(lastMessage = null) }
    }

    fun nextPage() = goToPage(_uiState.value.currentPageIndex + 1)
    fun previousPage() = goToPage(_uiState.value.currentPageIndex - 1)

    fun setReadingMode(mode: ReadingMode) {
        if (mode != _uiState.value.readingMode) {
            _uiState.update { it.copy(readingMode = mode, pagePreviewsBySourceIndex = emptyMap()) }
            prefetchAroundCurrentPage()
        }
    }

    // --- Live Page Organizer ---

    fun movePageUp(index: Int) {
        if (index <= 0 || index >= _uiState.value.organizerPages.size) return
        mutateWithUndo { state ->
            val list = state.organizerPages.toMutableList()
            val item = list.removeAt(index)
            list.add(index - 1, item)
            state.copy(organizerPages = list, currentPageIndex = index - 1)
        }
    }

    fun movePageDown(index: Int) {
        if (index < 0 || index >= _uiState.value.organizerPages.size - 1) return
        mutateWithUndo { state ->
            val list = state.organizerPages.toMutableList()
            val item = list.removeAt(index)
            list.add(index + 1, item)
            state.copy(organizerPages = list, currentPageIndex = index + 1)
        }
    }

    fun rotatePage(index: Int, deltaDegrees: Int = 90) {
        if (index !in _uiState.value.organizerPages.indices) return
        mutateWithUndo(reRender = false) { state ->
            val list = state.organizerPages.toMutableList()
            val item = list[index]
            val nextRot = ((item.rotationDegrees + deltaDegrees) % 360 + 360) % 360
            list[index] = item.copy(rotationDegrees = nextRot)
            state.copy(organizerPages = list, currentPageIndex = index)
        }
    }

    fun rotatePageCw(index: Int) = rotatePage(index, 90)

    fun rotatePageCcw(index: Int) = rotatePage(index, -90)

    fun duplicatePage(index: Int) {
        if (index !in _uiState.value.organizerPages.indices) return
        mutateWithUndo { state ->
            val list = state.organizerPages.toMutableList()
            val copy = list[index].copy(uid = "p_${++uidCounter}")
            list.add(index + 1, copy)
            state.copy(organizerPages = list, currentPageIndex = index + 1)
        }
    }

    fun removePage(index: Int) {
        // Guard: never allow deleting the last remaining page
        if (_uiState.value.organizerPages.size <= 1) return
        if (index !in _uiState.value.organizerPages.indices) return
        mutateWithUndo { state ->
            val list = state.organizerPages.toMutableList()
            val removed = list.removeAt(index)
            state.copy(
                organizerPages = list,
                deletingPageUids = state.deletingPageUids - removed.uid,
                collapsingPageUids = state.collapsingPageUids - removed.uid,
            )
        }
    }

    /**
     * Two-phase animated page removal for Organize PDF:
     * 1. Turns the page container red ("Deleted") immediately and holds it for 1.5s.
     * 2. Triggers vertical collapse so lower pages smoothly rise up, then removes the page.
     */
    fun requestDeletePageWithAnimation(uid: String) {
        val current = _uiState.value
        if (uid in current.deletingPageUids || uid in current.collapsingPageUids) return
        val remainingActive = current.organizerPages.count {
            it.uid !in current.deletingPageUids && it.uid !in current.collapsingPageUids
        }
        if (remainingActive <= 1) return
        if (current.organizerPages.none { it.uid == uid }) return

        _uiState.update { it.copy(deletingPageUids = it.deletingPageUids + uid) }
        viewModelScope.launch {
            delay(1500L)
            _uiState.update { it.copy(collapsingPageUids = it.collapsingPageUids + uid) }
            delay(360L)
            val idx = _uiState.value.organizerPages.indexOfFirst { it.uid == uid }
            if (idx >= 0 && _uiState.value.organizerPages.size > 1) {
                removePage(idx)
            } else {
                _uiState.update {
                    it.copy(
                        deletingPageUids = it.deletingPageUids - uid,
                        collapsingPageUids = it.collapsingPageUids - uid,
                    )
                }
            }
        }
    }

    fun insertBlankPage() {
        mutateWithUndo { state ->
            val blank = OrganizerPageItem(uid = "blank_${++uidCounter}", sourcePageIndex = -1)
            val newList = state.organizerPages + blank
            state.copy(organizerPages = newList, currentPageIndex = newList.lastIndex)
        }
    }

    fun insertImagePages(imagePaths: List<String>) {
        if (imagePaths.isEmpty()) return
        mutateWithUndo { state ->
            val inserted = imagePaths.map { path ->
                OrganizerPageItem(
                    uid = "img_${++uidCounter}",
                    sourcePageIndex = -2,
                    rotationDegrees = 0,
                    imagePath = path,
                )
            }
            val newList = state.organizerPages + inserted
            state.copy(
                organizerPages = newList,
                currentPageIndex = newList.lastIndex,
                lastMessage = "Added ${inserted.size} image page(s) · Tap Save to export",
            )
        }
    }

    fun resetOrganizerPages() {
        val count = _uiState.value.metadata?.pageCount ?: return
        mutateWithUndo { state ->
            val pages = (0 until count).map { idx ->
                OrganizerPageItem(uid = "p_${++uidCounter}", sourcePageIndex = idx)
            }
            state.copy(organizerPages = pages, currentPageIndex = 0)
        }
    }

    private suspend fun buildLivePdfToFile(
        state: PdfStudioUiState,
        sourcePath: String,
        outputFile: File,
        tempOrgFile: File,
    ) {
        val transforms = state.organizerPages.map { it.toSpec() }
        val boxesByPage = state.organizerPages.mapIndexedNotNull { idx, item ->
            val boxes = state.redactionBoxesByPageUid[item.uid].orEmpty()
            if (boxes.isNotEmpty()) idx to boxes else null
        }.toMap()
        val overlaysByPage = state.organizerPages.mapIndexedNotNull { idx, item ->
            val ov = state.overlaysByPageUid[item.uid]
            if (ov != null && !ov.isEmpty) idx to ov else null
        }.toMap()
        val needsFlatten = state.isFlattened ||
            state.makeOcrReadable ||
            boxesByPage.isNotEmpty() ||
            overlaysByPage.isNotEmpty() ||
            (state.flattenWatermarkEnabled && state.flattenWatermarkText.isNotBlank()) ||
            state.flattenStamp.isNotBlank() ||
            state.flattenAddPageNumbers

        if (needsFlatten) {
            val pagesChanged = transforms != state.originalSnapshot?.organizerPages?.map { it.toSpec() }
            val srcForFlatten = if (pagesChanged) {
                pdfEngine.organizePages(sourcePath, transforms, tempOrgFile.absolutePath)
                tempOrgFile.absolutePath
            } else {
                sourcePath
            }
            val wm = if (state.flattenWatermarkEnabled && state.flattenWatermarkText.isNotBlank()) {
                WatermarkSpec(text = state.flattenWatermarkText.trim())
            } else {
                null
            }
            val ocrByPage = if (state.makeOcrReadable) {
                val map = mutableMapOf<Int, List<OcrElement>>()
                state.organizerPages.forEachIndexed { outIdx, item ->
                    if (item.sourcePageIndex >= 0) {
                        val cached = state.pageWordsBySourceIndex[item.sourcePageIndex]
                        if (cached != null) {
                            if (cached.isNotEmpty()) map[outIdx] = cached
                        } else {
                            runCatching {
                                val bytes = pdfEngine.renderPagePreview(
                                    pdfPath = sourcePath,
                                    pageIndex = item.sourcePageIndex,
                                    maxWidthPx = 1800,
                                    readingMode = ReadingMode.LIGHT,
                                )
                                val tmp = withContext(Dispatchers.IO) {
                                    File.createTempFile("ocr_embed_$outIdx", ".png").apply { writeBytes(bytes) }
                                }
                                try {
                                    val res = ocrEngine.recognizeImage(tmp.absolutePath)
                                    val elems = res.blocks.flatMap { b ->
                                        b.lines.flatMap { l ->
                                            if (l.elements.isNotEmpty()) l.elements else listOf(OcrElement(l.text, l.bounds))
                                        }
                                    }.filter { it.text.isNotBlank() }
                                    if (elems.isNotEmpty()) map[outIdx] = elems
                                } finally {
                                    tmp.delete()
                                }
                            }
                        }
                    }
                }
                map
            } else {
                emptyMap()
            }
            pdfEngine.flattenRedactPdf(
                sourcePath = srcForFlatten,
                outputPath = outputFile.absolutePath,
                boxesByPage = boxesByPage,
                watermark = wm,
                stampText = state.flattenStamp.takeIf { it.isNotBlank() },
                addPageNumbers = state.flattenAddPageNumbers,
                ocrElementsByPage = ocrByPage,
                overlaysByPage = overlaysByPage,
            )
        } else {
            pdfEngine.organizePages(sourcePath, transforms, outputFile.absolutePath)
        }
    }

    fun saveAllLiveChangesToStream(
        tempDir: File,
        writeToTarget: (File) -> Boolean,
        savedStorageUri: String? = null,
        savedTitle: String? = null,
        addToLibrary: Boolean = true,
        alsoVaultDir: File? = null,
        allowSaveWithoutChanges: Boolean = false,
        onSavedSuccess: () -> Unit,
    ) {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        if (!allowSaveWithoutChanges && !state.canSave) return
        if (state.organizerPages.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyLabel = if (alsoVaultDir != null) "Saving & encrypting to Vault…" else "Saving PDF…",
                )
            }
            val tempOut = File(tempDir, "saf_export_${System.currentTimeMillis()}.pdf")
            val tempOrg = File(tempDir, "saf_org_${System.currentTimeMillis()}.pdf")
            val savedOk = runCatching {
                buildLivePdfToFile(state, path, tempOut, tempOrg)
                val wrote = withContext(Dispatchers.IO) {
                    writeToTarget(tempOut)
                }
                if (!wrote) return@runCatching false

                val cleanTitle = savedTitle?.trim().orEmpty().ifBlank {
                    File(path).nameWithoutExtension
                        .replace(Regex("""[^\w\- ]"""), "_")
                        .trim()
                        .take(40)
                        .ifBlank { "CleanScan_PDF" }
                }
                val outSize = tempOut.length().coerceAtLeast(1L)
                val now = System.currentTimeMillis()

                if (alsoVaultDir != null) {
                    alsoVaultDir.mkdirs()
                    var vaultFile = File(alsoVaultDir, "${cleanTitle}_Vault.vault")
                    var idx = 2
                    while (vaultFile.exists()) {
                        vaultFile = File(alsoVaultDir, "${cleanTitle}_Vault_$idx.vault")
                        idx++
                    }
                    val encBytes = cryptoVault.encryptFile(tempOut.absolutePath, vaultFile.absolutePath)
                    val docId = UUID.randomUUID().toString()
                    documentRepository.upsertDocument(
                        document = Document(
                            id = docId,
                            title = "$cleanTitle (Vault)",
                            docType = DocumentType.IMPORTED_PDF,
                            folder = "Vault",
                            filePath = vaultFile.absolutePath,
                            sizeBytes = encBytes,
                            pageCount = state.livePageCount.coerceAtLeast(1),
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
                    // Ensure vaulted PDF is NOT shown in Library
                    removeMatchingLibraryDocument(path, savedStorageUri)
                } else if (addToLibrary && !savedStorageUri.isNullOrBlank()) {
                    val docId = UUID.randomUUID().toString()
                    documentRepository.upsertDocument(
                        document = Document(
                            id = docId,
                            title = cleanTitle,
                            docType = DocumentType.IMPORTED_PDF,
                            folder = "PDFs",
                            filePath = savedStorageUri,
                            sizeBytes = outSize,
                            pageCount = state.livePageCount.coerceAtLeast(1),
                            isVaultLocked = false,
                            isDigitallySigned = false,
                            createdAtEpochMs = now,
                            updatedAtEpochMs = now,
                        ),
                        pages = listOf(
                            DocumentPage(
                                id = UUID.randomUUID().toString(),
                                documentId = docId,
                                pageIndex = 0,
                                sourcePath = savedStorageUri,
                                ocrText = "",
                            ),
                        ),
                    )
                }
                true
            }.getOrDefault(false)

            tempOut.delete()
            tempOrg.delete()

            if (savedOk) {
                _uiState.update { s ->
                    s.copy(
                        isBusy = false,
                        busyLabel = "",
                        originalSnapshot = s.currentSnapshot,
                    )
                }
                onSavedSuccess()
            } else {
                _uiState.update { it.copy(isBusy = false, busyLabel = "") }
            }
        }
    }

    private suspend fun removeMatchingLibraryDocument(activePath: String, storageUri: String?) {
        val knownId = sourceLibraryDocumentId
        if (knownId != null) {
            documentRepository.deleteDocument(knownId)
            sourceLibraryDocumentId = null
        }
        val allDocs = runCatching { documentRepository.observeAllDocuments().first() }.getOrDefault(emptyList())
        allDocs.filter { d ->
            !d.isVaultLocked && (d.filePath == activePath || (storageUri != null && d.filePath == storageUri))
        }.forEach { d ->
            documentRepository.deleteDocument(d.id)
        }
    }

    fun addCurrentPdfToVault(
        vaultDir: File,
        tempDir: File,
        onVaulted: () -> Unit,
    ) {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        if (state.organizerPages.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Encrypting into Biometric Vault…") }
            val tempOut = File(tempDir, "vault_stage_${System.currentTimeMillis()}.pdf")
            val tempOrg = File(tempDir, "vault_org_${System.currentTimeMillis()}.pdf")
            val stem = File(path).nameWithoutExtension
                .replace(Regex("""[^\w\- ]"""), "_")
                .trim()
                .take(36)
                .ifBlank { "CleanScan_PDF" }

            runCatching {
                vaultDir.mkdirs()
                val sourceForVault = if (state.canSave) {
                    buildLivePdfToFile(state, path, tempOut, tempOrg)
                    tempOut
                } else {
                    File(path)
                }

                var vaultFile = File(vaultDir, "${stem}_Vault.vault")
                var idx = 2
                while (vaultFile.exists()) {
                    vaultFile = File(vaultDir, "${stem}_Vault_$idx.vault")
                    idx++
                }
                val encBytes = cryptoVault.encryptFile(sourceForVault.absolutePath, vaultFile.absolutePath)
                val now = System.currentTimeMillis()
                val docId = UUID.randomUUID().toString()
                documentRepository.upsertDocument(
                    document = Document(
                        id = docId,
                        title = "$stem (Vault PDF)",
                        docType = DocumentType.IMPORTED_PDF,
                        folder = "Vault",
                        filePath = vaultFile.absolutePath,
                        sizeBytes = encBytes,
                        pageCount = state.livePageCount.coerceAtLeast(1),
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
                removeMatchingLibraryDocument(path, null)
            }.onSuccess {
                tempOut.delete()
                tempOrg.delete()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastMessage = "Encrypted & saved to Biometric Vault (AES-256-GCM)",
                    )
                }
                onVaulted()
            }.onFailure { err ->
                tempOut.delete()
                tempOrg.delete()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastMessage = err.message ?: "Failed to add PDF to Vault",
                    )
                }
            }
        }
    }

    fun saveAllLiveChanges(outputDir: File) {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        if (!state.canSave) return

        val hasOverlays = (state.flattenWatermarkEnabled && state.flattenWatermarkText.isNotBlank()) ||
            state.flattenStamp.isNotBlank() ||
            state.flattenAddPageNumbers

        if (hasOverlays) {
            executeFlattenCopy(outputDir)
        } else {
            saveOrganizedPdf(outputDir)
        }
    }

    fun saveOrganizedPdf(outputDir: File) {
        val path = _uiState.value.activePdfPath ?: return
        val transforms = _uiState.value.organizerPages.map { it.toSpec() }
        if (transforms.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Saving edited PDF (${transforms.size}p)…") }
            val stem = File(path).nameWithoutExtension.take(32)
            val outFile = uniquePdf(outputDir, "${stem}_Edited")
            runCatching {
                pdfEngine.organizePages(path, transforms, outFile.absolutePath)
            }.onSuccess { bytes ->
                _uiState.update { s ->
                    s.copy(
                        isBusy = false,
                        busyLabel = "",
                        originalSnapshot = s.currentSnapshot,
                        lastOutputPdfPath = outFile.absolutePath,
                        lastMessage = "Saved ${outFile.name} (${transforms.size}p · ${FileSizeFormatter.formatBytes(bytes)})",
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Save failed") }
            }
        }
    }

    private suspend fun registerGeneratedPdfInLibrary(outFile: File, pageCount: Int) {
        val now = System.currentTimeMillis()
        val docId = UUID.randomUUID().toString()
        documentRepository.upsertDocument(
            document = Document(
                id = docId,
                title = outFile.nameWithoutExtension,
                docType = DocumentType.IMPORTED_PDF,
                folder = "PDFs",
                filePath = outFile.absolutePath,
                sizeBytes = outFile.length().coerceAtLeast(1L),
                pageCount = pageCount.coerceAtLeast(1),
                isVaultLocked = false,
                isDigitallySigned = false,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            ),
            pages = listOf(
                DocumentPage(
                    id = UUID.randomUUID().toString(),
                    documentId = docId,
                    pageIndex = 0,
                    sourcePath = outFile.absolutePath,
                    ocrText = "",
                ),
            ),
        )
    }

    fun splitByRangeGroups(rangeExpr: String, separateFiles: Boolean, outputDir: File) {
        val path = _uiState.value.activePdfPath ?: return
        val total = _uiState.value.metadata?.pageCount ?: return
        val parsed = PdfSplitRangeParser.parseRangeGroups(rangeExpr, total)
        if (parsed is SplitParseResult.Invalid) {
            _uiState.update { it.copy(lastMessage = parsed.reason) }
            return
        }
        val parts = (parsed as SplitParseResult.Valid).parts
        executeSplitParts(path, if (separateFiles) parts else listOf(parts.flatten().distinct()), outputDir)
    }

    fun splitEveryNPages(chunkSize: Int, outputDir: File) {
        val path = _uiState.value.activePdfPath ?: return
        val total = _uiState.value.metadata?.pageCount ?: return
        val parsed = PdfSplitRangeParser.splitEveryN(total, chunkSize)
        if (parsed is SplitParseResult.Invalid) {
            _uiState.update { it.copy(lastMessage = parsed.reason) }
            return
        }
        executeSplitParts(path, (parsed as SplitParseResult.Valid).parts, outputDir)
    }

    private fun executeSplitParts(sourcePath: String, parts: List<List<Int>>, outputDir: File) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Splitting into ${parts.size} PDF(s)…") }
            val stem = File(sourcePath).nameWithoutExtension.take(28)
            val created = mutableListOf<PdfOperationOutput>()
            runCatching {
                parts.forEachIndexed { idx, indices ->
                    val suffix = if (parts.size == 1) "Split_${indices.size}p" else "Part${idx + 1}_${indices.size}p"
                    val outFile = uniquePdf(outputDir, "${stem}_$suffix")
                    val bytes = pdfEngine.split(sourcePath, indices, outFile.absolutePath)
                    registerGeneratedPdfInLibrary(outFile, indices.size)
                    created += PdfOperationOutput(
                        filePath = outFile.absolutePath,
                        fileName = outFile.name,
                        pageCount = indices.size,
                        sizeBytes = bytes,
                    )
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastOutputPdfPath = created.firstOrNull()?.filePath,
                        operationResult = PdfOperationResult(
                            title = if (created.size == 1) "Split PDF Saved" else "${created.size} Split PDFs Saved",
                            summary = "Added to CleanScan Library · Original PDF untouched",
                            outputs = created,
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Split failed") }
            }
        }
    }

    fun splitByRangeExpression(rangeExpr: String, outputDir: File) {
        splitByRangeGroups(rangeExpr, separateFiles = false, outputDir = outputDir)
    }

    // --- Merge PDFs ---

    fun addPdfToMergeQueue(localPdfPath: String) {
        _uiState.update { state -> state.copy(mergeQueuePaths = state.mergeQueuePaths + localPdfPath) }
    }

    fun removePdfFromMergeQueue(index: Int) {
        _uiState.update { state ->
            if (index !in state.mergeQueuePaths.indices) return@update state
            val list = state.mergeQueuePaths.toMutableList()
            list.removeAt(index)
            state.copy(mergeQueuePaths = list)
        }
    }

    fun moveMergeItemUp(index: Int) {
        _uiState.update { state ->
            if (index <= 0 || index >= state.mergeQueuePaths.size) return@update state
            val list = state.mergeQueuePaths.toMutableList()
            val item = list.removeAt(index)
            list.add(index - 1, item)
            state.copy(mergeQueuePaths = list)
        }
    }

    fun executeMerge(outputDir: File) {
        val paths = _uiState.value.mergeQueuePaths.filter { File(it).exists() }
        if (paths.size < 2) {
            _uiState.update { it.copy(lastMessage = "Add at least 2 PDFs to merge") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Merging ${paths.size} PDFs…") }
            val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
            val outFile = uniquePdf(outputDir, "Merged_${paths.size}_PDFs_$stamp")
            runCatching {
                val bytes = pdfEngine.merge(paths, outFile.absolutePath)
                val mergedMeta = runCatching { pdfEngine.inspectMetadata(outFile.absolutePath) }.getOrNull()
                val pageCount = mergedMeta?.pageCount ?: paths.size
                registerGeneratedPdfInLibrary(outFile, pageCount)
                PdfOperationOutput(outFile.absolutePath, outFile.name, pageCount, bytes)
            }.onSuccess { output ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastOutputPdfPath = output.filePath,
                        operationResult = PdfOperationResult(
                            title = "Merged ${paths.size} PDFs",
                            summary = "${output.pageCount} pages combined · Added to Library",
                            outputs = listOf(output),
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Merge failed") }
            }
        }
    }

    // --- Compress PDF ---

    fun setCompressEnabled(enabled: Boolean) {
        _uiState.update { state ->
            val nextBudget = PdfUpscaleBudgetCalculator.evaluate(
                originalSizeBytes = state.metadata?.sizeBytes ?: 0L,
                pageCount = state.livePageCount.coerceAtLeast(1),
                targetMaxKb = state.targetCompressKb,
                requestedUpscaleFactor = state.upscaleFactor,
                grayscale = state.compressGrayscale,
                enforceMaxSize = enabled,
            )
            state.copy(
                compressEnabled = enabled,
                upscaleEnabled = if (nextBudget.canUpscaleWithinLimit) state.upscaleEnabled else false,
            )
        }
    }

    fun setTargetCompressKb(kb: Int) {
        _uiState.update { state ->
            val clampedKb = kb.coerceIn(16, 50_000)
            val nextBudget = PdfUpscaleBudgetCalculator.evaluate(
                originalSizeBytes = state.metadata?.sizeBytes ?: 0L,
                pageCount = state.livePageCount.coerceAtLeast(1),
                targetMaxKb = clampedKb,
                requestedUpscaleFactor = state.upscaleFactor,
                grayscale = state.compressGrayscale,
                enforceMaxSize = state.compressEnabled,
            )
            state.copy(
                targetCompressKb = clampedKb,
                upscaleEnabled = if (nextBudget.canUpscaleWithinLimit) state.upscaleEnabled else false,
            )
        }
    }

    fun setCompressGrayscale(grayscale: Boolean) {
        _uiState.update { state ->
            val nextBudget = PdfUpscaleBudgetCalculator.evaluate(
                originalSizeBytes = state.metadata?.sizeBytes ?: 0L,
                pageCount = state.livePageCount.coerceAtLeast(1),
                targetMaxKb = state.targetCompressKb,
                requestedUpscaleFactor = state.upscaleFactor,
                grayscale = grayscale,
                enforceMaxSize = state.compressEnabled,
            )
            state.copy(
                compressGrayscale = grayscale,
                upscaleEnabled = if (nextBudget.canUpscaleWithinLimit) state.upscaleEnabled else false,
            )
        }
    }

    fun setUpscaleEnabled(enabled: Boolean) {
        _uiState.update { state ->
            if (!enabled) {
                state.copy(upscaleEnabled = false)
            } else {
                val budget = state.upscaleBudget
                if (budget.canUpscaleWithinLimit) {
                    state.copy(
                        upscaleEnabled = true,
                        upscaleFactor = state.upscaleFactor.coerceIn(
                            PdfUpscaleBudgetCalculator.MIN_UPSCALE_FACTOR,
                            budget.maxAllowedUpscaleFactor,
                        ),
                    )
                } else {
                    state.copy(upscaleEnabled = false)
                }
            }
        }
    }

    fun setUpscaleFactor(factor: Float) {
        _uiState.update { state ->
            state.copy(
                upscaleFactor = factor.coerceIn(
                    PdfUpscaleBudgetCalculator.MIN_UPSCALE_FACTOR,
                    PdfUpscaleBudgetCalculator.MAX_UPSCALE_FACTOR,
                ),
            )
        }
    }

    fun stageOptimizeToCache(
        cacheDir: File,
        onReady: (tempPath: String, suggestedName: String, sizeBytes: Long, pageCount: Int, dialogTitle: String) -> Unit,
    ) {
        val path = _uiState.value.activePdfPath ?: return
        val state = _uiState.value
        val budget = state.upscaleBudget
        val effectiveUpscale = state.upscaleEnabled && budget.canUpscaleWithinLimit
        val factor = if (effectiveUpscale) budget.effectiveUpscaleFactor else 1.0f
        val targetLabel = FileSizeFormatter.formatKb(state.targetCompressKb)
        viewModelScope.launch {
            val actionLabel = when {
                effectiveUpscale && state.compressEnabled -> {
                    val fx = String.format(java.util.Locale.US, "%.2fx", factor)
                    "Upscaling ($fx) within <= $targetLabel…"
                }
                effectiveUpscale -> {
                    val fx = String.format(java.util.Locale.US, "%.2fx", factor)
                    "Upscaling PDF ($fx)…"
                }
                state.compressEnabled -> "Compressing to <= $targetLabel…"
                else -> "Optimizing PDF…"
            }
            _uiState.update { it.copy(isBusy = true, busyLabel = actionLabel) }
            val baseStem = state.metadata?.title
                ?.substringBeforeLast('.')
                ?.replace(Regex("""[^\w\- ]"""), "_")
                ?.trim()
                ?.take(32)
                ?.ifBlank { null }
                ?: File(path).nameWithoutExtension.take(32).ifBlank { "CleanScan_Document" }
            val suffix = when {
                effectiveUpscale && state.compressEnabled -> "Upscaled"
                effectiveUpscale -> "Upscaled"
                state.compressEnabled -> "Compressed"
                else -> "Grayscale"
            }
            val suggestedName = "${baseStem}_$suffix"
            val dialogTitle = when {
                effectiveUpscale && state.compressEnabled -> "Save Upscaled & Compressed PDF"
                effectiveUpscale -> "Save Upscaled PDF"
                state.compressEnabled -> "Save Compressed PDF"
                else -> "Save Optimized PDF"
            }
            val stageDir = File(cacheDir, "staged_optimize").apply { mkdirs() }
            val tempFile = File(stageDir, "opt_${UUID.randomUUID()}.pdf")
            runCatching {
                val bytes = pdfEngine.compressToTarget(
                    sourcePath = path,
                    outputPath = tempFile.absolutePath,
                    target = PdfCompressTarget(
                        maxBytes = state.targetCompressKb.toLong() * 1024L,
                        grayscale = state.compressGrayscale,
                        enforceMaxBytes = state.compressEnabled,
                        upscaleEnabled = effectiveUpscale,
                        upscaleFactor = factor,
                    ),
                )
                val pages = state.livePageCount.coerceAtLeast(1)
                Pair(bytes, pages)
            }.onSuccess { (bytes, pages) ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "") }
                onReady(tempFile.absolutePath, suggestedName, bytes, pages, dialogTitle)
            }.onFailure { err ->
                runCatching { tempFile.delete() }
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Optimization failed") }
            }
        }
    }

    fun commitSavedPdfUriToLibrary(
        savedStorageUri: String,
        title: String,
        sizeBytes: Long,
        pageCount: Int,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val docId = UUID.randomUUID().toString()
            documentRepository.upsertDocument(
                document = Document(
                    id = docId,
                    title = title.ifBlank { "CleanScan_Document" },
                    docType = DocumentType.IMPORTED_PDF,
                    folder = "PDFs",
                    filePath = savedStorageUri,
                    sizeBytes = sizeBytes.coerceAtLeast(1L),
                    pageCount = pageCount.coerceAtLeast(1),
                    isVaultLocked = false,
                    isDigitallySigned = false,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                ),
                pages = listOf(
                    DocumentPage(
                        id = UUID.randomUUID().toString(),
                        documentId = docId,
                        pageIndex = 0,
                        sourcePath = savedStorageUri,
                        ocrText = "",
                    ),
                ),
            )
        }
    }

    fun compressToCopy(outputDir: File) {
        val path = _uiState.value.activePdfPath ?: return
        val state = _uiState.value
        val budget = state.upscaleBudget
        val effectiveUpscale = state.upscaleEnabled && budget.canUpscaleWithinLimit
        val factor = if (effectiveUpscale) budget.effectiveUpscaleFactor else 1.0f
        val targetLabel = FileSizeFormatter.formatKb(state.targetCompressKb)
        viewModelScope.launch {
            val actionLabel = when {
                effectiveUpscale && state.compressEnabled -> {
                    val fx = String.format(java.util.Locale.US, "%.2fx", factor)
                    "Upscaling ($fx) within <= $targetLabel…"
                }
                effectiveUpscale -> {
                    val fx = String.format(java.util.Locale.US, "%.2fx", factor)
                    "Upscaling PDF ($fx)…"
                }
                state.compressEnabled -> "Compressing to <= $targetLabel…"
                else -> "Optimizing PDF…"
            }
            _uiState.update { it.copy(isBusy = true, busyLabel = actionLabel) }
            val stem = File(path).nameWithoutExtension.take(32)
            val suffix = when {
                effectiveUpscale && state.compressEnabled -> "upscaled_${state.targetCompressKb}KB"
                effectiveUpscale -> "upscaled"
                state.compressEnabled -> "${state.targetCompressKb}KB"
                else -> "grayscale"
            }
            val outFile = uniquePdf(outputDir, "${stem}_$suffix")
            runCatching {
                val bytes = pdfEngine.compressToTarget(
                    sourcePath = path,
                    outputPath = outFile.absolutePath,
                    target = PdfCompressTarget(
                        maxBytes = state.targetCompressKb.toLong() * 1024L,
                        grayscale = state.compressGrayscale,
                        enforceMaxBytes = state.compressEnabled,
                        upscaleEnabled = effectiveUpscale,
                        upscaleFactor = factor,
                    ),
                )
                val pages = state.livePageCount.coerceAtLeast(1)
                registerGeneratedPdfInLibrary(outFile, pages)
                PdfOperationOutput(outFile.absolutePath, outFile.name, pages, bytes)
            }.onSuccess { output ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastOutputPdfPath = output.filePath,
                        operationResult = PdfOperationResult(
                            title = when {
                                effectiveUpscale -> "Upscaled PDF Saved"
                                state.compressEnabled -> "Compressed PDF Saved"
                                else -> "Optimized PDF Saved"
                            },
                            summary = "Final size: ${FileSizeFormatter.formatBytes(output.sizeBytes)} · Added to Library",
                            outputs = listOf(output),
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Optimization failed") }
            }
        }
    }

    // --- Edit PDF (Text, Image, Signature, Shapes, Freehand Ink, Crop), Password Lock/Unlock & PDF/A ---

    fun selectAnnotation(id: String?) {
        _uiState.update { it.copy(selectedAnnotationId = id, selectedRedactionBoxId = if (id != null) null else it.selectedRedactionBoxId) }
    }

    fun setFreehandStyle(colorArgb: Long, strokePx: Float) {
        _uiState.update { it.copy(freehandColorArgb = colorArgb, freehandStrokePx = strokePx.coerceIn(2f, 20f)) }
    }

    fun addTextAnnotation(
        text: String,
        fontSizeSp: Float = 18f,
        colorArgb: Long = 0xFF111111L,
        fontFamily: PdfFontFamily = PdfFontFamily.SANS,
    ) {
        val uid = _uiState.value.currentItem?.uid ?: return
        if (text.isBlank()) return
        val id = UUID.randomUUID().toString()
        mutateWithUndo(reRender = false) { state ->
            val cur = state.overlaysByPageUid[uid] ?: PdfPageOverlaySpec()
            val item = PdfTextAnnotation(
                id = id,
                text = text.trim(),
                bounds = NormalizedRect.clamped(0.18f, 0.35f, 0.78f, 0.44f),
                fontSizeSp = fontSizeSp.coerceIn(10f, 48f),
                colorArgb = colorArgb,
                fontFamily = fontFamily,
            )
            state.copy(
                overlaysByPageUid = state.overlaysByPageUid + (uid to cur.copy(texts = cur.texts + item)),
                selectedAnnotationId = id,
                selectedRedactionBoxId = null,
            )
        }
    }

    fun updateTextAnnotation(
        id: String,
        text: String? = null,
        fontSizeSp: Float? = null,
        colorArgb: Long? = null,
        fontFamily: PdfFontFamily? = null,
        bounds: NormalizedRect? = null,
    ) {
        val uid = _uiState.value.currentItem?.uid ?: return
        mutateWithUndo(reRender = false) { state ->
            val cur = state.overlaysByPageUid[uid] ?: return@mutateWithUndo state
            val updated = cur.texts.map { t ->
                if (t.id == id) {
                    t.copy(
                        text = text ?: t.text,
                        fontSizeSp = fontSizeSp?.coerceIn(10f, 48f) ?: t.fontSizeSp,
                        colorArgb = colorArgb ?: t.colorArgb,
                        fontFamily = fontFamily ?: t.fontFamily,
                        bounds = bounds ?: t.bounds,
                    )
                } else {
                    t
                }
            }
            state.copy(overlaysByPageUid = state.overlaysByPageUid + (uid to cur.copy(texts = updated)))
        }
    }

    fun saveSignaturePreset(
        name: String,
        pngBytes: ByteArray,
        onResult: (Result<SignaturePreset>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = runCatching {
                signaturePresetRepository.savePreset(name, pngBytes)
            }
            onResult(result)
        }
    }

    fun loadSignaturePresetPngBytes(
        presetId: String,
        onLoaded: (ByteArray?) -> Unit,
    ) {
        viewModelScope.launch {
            val bytes = runCatching {
                signaturePresetRepository.loadPresetPngBytes(presetId)
            }.getOrNull()
            onLoaded(bytes)
        }
    }

    fun deleteSignaturePreset(presetId: String) {
        viewModelScope.launch {
            runCatching { signaturePresetRepository.deletePreset(presetId) }
        }
    }

    fun addImageOrSignatureAnnotation(
        imagePath: String,
        isSignature: Boolean = false,
        applyToAllPages: Boolean = false,
    ) {
        val currentUid = _uiState.value.currentItem?.uid ?: return
        if (!File(imagePath).exists()) return
        mutateWithUndo(reRender = false) { state ->
            val bounds = if (isSignature) {
                NormalizedRect.clamped(0.50f, 0.74f, 0.88f, 0.88f)
            } else {
                NormalizedRect.clamped(0.22f, 0.25f, 0.72f, 0.55f)
            }
            val targetUids = if (applyToAllPages && state.organizerPages.isNotEmpty()) {
                state.organizerPages.map { it.uid }
            } else {
                listOf(currentUid)
            }
            val nextOverlays = state.overlaysByPageUid.toMutableMap()
            var selectedIdOnCurrentPage: String? = null
            targetUids.forEach { uid ->
                val cur = nextOverlays[uid] ?: PdfPageOverlaySpec()
                val id = UUID.randomUUID().toString()
                if (uid == currentUid) selectedIdOnCurrentPage = id
                val item = PdfImageAnnotation(
                    id = id,
                    imagePath = imagePath,
                    bounds = bounds,
                    isSignature = isSignature,
                )
                nextOverlays[uid] = cur.copy(images = cur.images + item)
            }
            state.copy(
                overlaysByPageUid = nextOverlays,
                selectedAnnotationId = selectedIdOnCurrentPage,
                selectedRedactionBoxId = null,
            )
        }
    }

    fun updateImageAnnotationBounds(id: String, bounds: NormalizedRect) {
        val uid = _uiState.value.currentItem?.uid ?: return
        mutateWithUndo(reRender = false) { state ->
            val cur = state.overlaysByPageUid[uid] ?: return@mutateWithUndo state
            val updated = cur.images.map { if (it.id == id) it.copy(bounds = bounds) else it }
            state.copy(overlaysByPageUid = state.overlaysByPageUid + (uid to cur.copy(images = updated)))
        }
    }

    fun addShapeAnnotation(
        kind: PdfShapeKind,
        colorArgb: Long = 0xFFD32F2FL,
        strokeWidthPx: Float = 5f,
    ) {
        val uid = _uiState.value.currentItem?.uid ?: return
        val id = UUID.randomUUID().toString()
        mutateWithUndo(reRender = false) { state ->
            val cur = state.overlaysByPageUid[uid] ?: PdfPageOverlaySpec()
            val item = PdfShapeAnnotation(
                id = id,
                kind = kind,
                bounds = NormalizedRect.clamped(0.25f, 0.35f, 0.70f, 0.55f),
                colorArgb = colorArgb,
                strokeWidthPx = strokeWidthPx.coerceIn(2f, 18f),
            )
            state.copy(
                overlaysByPageUid = state.overlaysByPageUid + (uid to cur.copy(shapes = cur.shapes + item)),
                selectedAnnotationId = id,
                selectedRedactionBoxId = null,
            )
        }
    }

    fun updateShapeAnnotation(
        id: String,
        colorArgb: Long? = null,
        strokeWidthPx: Float? = null,
        bounds: NormalizedRect? = null,
    ) {
        val uid = _uiState.value.currentItem?.uid ?: return
        mutateWithUndo(reRender = false) { state ->
            val cur = state.overlaysByPageUid[uid] ?: return@mutateWithUndo state
            val updated = cur.shapes.map { s ->
                if (s.id == id) {
                    s.copy(
                        colorArgb = colorArgb ?: s.colorArgb,
                        strokeWidthPx = strokeWidthPx?.coerceIn(2f, 18f) ?: s.strokeWidthPx,
                        bounds = bounds ?: s.bounds,
                    )
                } else {
                    s
                }
            }
            state.copy(overlaysByPageUid = state.overlaysByPageUid + (uid to cur.copy(shapes = updated)))
        }
    }

    fun addFreehandStroke(points: List<NormalizedPoint>) {
        val uid = _uiState.value.currentItem?.uid ?: return
        if (points.size < 2) return
        mutateWithUndo(reRender = false) { state ->
            val cur = state.overlaysByPageUid[uid] ?: PdfPageOverlaySpec()
            val stroke = PdfInkStroke(
                id = UUID.randomUUID().toString(),
                points = points,
                colorArgb = state.freehandColorArgb,
                strokeWidthPx = state.freehandStrokePx,
            )
            state.copy(overlaysByPageUid = state.overlaysByPageUid + (uid to cur.copy(strokes = cur.strokes + stroke)))
        }
    }

    fun clearCurrentPageStrokes() {
        val uid = _uiState.value.currentItem?.uid ?: return
        mutateWithUndo(reRender = false) { state ->
            val cur = state.overlaysByPageUid[uid] ?: return@mutateWithUndo state
            state.copy(overlaysByPageUid = state.overlaysByPageUid + (uid to cur.copy(strokes = emptyList())))
        }
    }

    fun deleteAnnotation(id: String) {
        val uid = _uiState.value.currentItem?.uid ?: return
        mutateWithUndo(reRender = false) { state ->
            val cur = state.overlaysByPageUid[uid] ?: return@mutateWithUndo state
            val next = cur.copy(
                texts = cur.texts.filterNot { it.id == id },
                images = cur.images.filterNot { it.id == id },
                shapes = cur.shapes.filterNot { it.id == id },
            )
            state.copy(
                overlaysByPageUid = state.overlaysByPageUid + (uid to next),
                selectedAnnotationId = if (state.selectedAnnotationId == id) null else state.selectedAnnotationId,
            )
        }
    }

    fun setCropRect(crop: PdfCropRect, applyToAllPages: Boolean = false, recordUndo: Boolean = true) {
        val stateNow = _uiState.value
        val targetUids = if (applyToAllPages) {
            stateNow.organizerPages.map { it.uid }
        } else {
            listOfNotNull(stateNow.currentItem?.uid)
        }
        if (targetUids.isEmpty()) return
        if (recordUndo) {
            mutateWithUndo(reRender = false) { state ->
                val updated = state.overlaysByPageUid.toMutableMap()
                targetUids.forEach { uid ->
                    val cur = updated[uid] ?: PdfPageOverlaySpec()
                    updated[uid] = cur.copy(crop = crop.takeIf { it.isCropped })
                }
                state.copy(overlaysByPageUid = updated)
            }
        } else {
            _uiState.update { state ->
                val updated = state.overlaysByPageUid.toMutableMap()
                targetUids.forEach { uid ->
                    val cur = updated[uid] ?: PdfPageOverlaySpec()
                    updated[uid] = cur.copy(crop = crop.takeIf { it.isCropped })
                }
                state.copy(overlaysByPageUid = updated)
            }
        }
    }

    fun dismissImageExportResult() {
        _uiState.update { it.copy(imageExportResult = null) }
    }

    fun extractCurrentPage(outputDir: File) {
        val cur = _uiState.value.currentPageIndex + 1
        splitByRangeExpression("$cur", outputDir)
    }

    fun lockCurrentPdfWithPassword(password: String, outputDir: File) {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        if (password.isBlank()) {
            _uiState.update { it.copy(lastMessage = "Enter a password to lock this PDF") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Encrypting PDF with password…") }
            val stem = File(path).nameWithoutExtension.take(32)
            val outFile = uniquePdf(outputDir, "${stem}_Locked")
            val tempSrc = File(outputDir, ".tmp_lock_${System.currentTimeMillis()}.pdf")
            val tempOrg = File(outputDir, ".tmp_lock_org_${System.currentTimeMillis()}.pdf")
            runCatching {
                val srcToLock = if (state.canSave) {
                    buildLivePdfToFile(state, path, tempSrc, tempOrg)
                    tempSrc.absolutePath
                } else {
                    path
                }
                val bytes = pdfEngine.lockPdfWithPassword(srcToLock, outFile.absolutePath, password)
                val pages = state.livePageCount.coerceAtLeast(1)
                registerGeneratedPdfInLibrary(outFile, pages)
                PdfOperationOutput(outFile.absolutePath, outFile.name, pages, bytes)
            }.onSuccess { output ->
                tempSrc.delete()
                tempOrg.delete()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastOutputPdfPath = output.filePath,
                        operationResult = PdfOperationResult(
                            title = "Password-Protected PDF Saved",
                            summary = "Encrypted on disk (RC4-128) · Original PDF untouched",
                            outputs = listOf(output),
                        ),
                    )
                }
            }.onFailure { err ->
                tempSrc.delete()
                tempOrg.delete()
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Lock failed") }
            }
        }
    }

    fun unlockCurrentPdfWithPassword(password: String, outputDir: File) {
        val path = _uiState.value.activePdfPath ?: return
        if (password.isBlank()) {
            _uiState.update { it.copy(lastMessage = "Enter the PDF password to unlock") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Unlocking PDF…") }
            val stem = File(path).nameWithoutExtension.take(32)
            val outFile = uniquePdf(outputDir, "${stem}_Unlocked")
            runCatching {
                pdfEngine.unlockPdfWithPassword(path, outFile.absolutePath, password)
            }.onSuccess { bytes ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastOutputPdfPath = outFile.absolutePath,
                        lastMessage = "Unlocked PDF saved: ${outFile.name} (${FileSizeFormatter.formatBytes(bytes)})",
                    )
                }
                openPdf(outFile.absolutePath)
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Unlock failed") }
            }
        }
    }

    fun savePermanentlyUnlockedCopy(outputDir: File) {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Saving permanently unlocked copy…") }
            val stem = File(path).nameWithoutExtension.removeSuffix("_Unlocked").take(32)
            val outFile = uniquePdf(outputDir, "${stem}_Unlocked")
            runCatching {
                File(path).copyTo(outFile, overwrite = true)
                val pages = state.livePageCount.coerceAtLeast(1)
                registerGeneratedPdfInLibrary(outFile, pages)
                PdfOperationOutput(outFile.absolutePath, outFile.name, pages, outFile.length())
            }.onSuccess { output ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        wasUnlockedInSession = false,
                        lastOutputPdfPath = output.filePath,
                        operationResult = PdfOperationResult(
                            title = "Unlocked Copy Saved",
                            summary = "Saved without password protection · Added to Library",
                            outputs = listOf(output),
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Save failed") }
            }
        }
    }

    fun scrubMetadataCopy(outputDir: File) {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Scrubbing PDF metadata…") }
            val stem = File(path).nameWithoutExtension.take(32)
            val outFile = uniquePdf(outputDir, "${stem}_CleanMeta")
            runCatching {
                val report = pdfEngine.flattenRedactPdf(
                    sourcePath = path,
                    outputPath = outFile.absolutePath,
                    boxesByPage = emptyMap(),
                )
                val pages = state.livePageCount.coerceAtLeast(1)
                registerGeneratedPdfInLibrary(outFile, pages)
                PdfOperationOutput(outFile.absolutePath, outFile.name, pages, report.outputSizeBytes)
            }.onSuccess { output ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastOutputPdfPath = output.filePath,
                        operationResult = PdfOperationResult(
                            title = "Metadata Scrubbed",
                            summary = "Author, Creator, Producer & XMP tags removed · Added to Library",
                            outputs = listOf(output),
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Scrub failed") }
            }
        }
    }

    fun extractAllPagesTextForExport(onReady: (String) -> Unit) {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Extracting text offline via OCR…") }
            val sb = StringBuilder()
            runCatching {
                state.organizerPages.forEachIndexed { idx, item ->
                    if (item.sourcePageIndex < 0) return@forEachIndexed
                    val cached = state.pageTextBySourceIndex[item.sourcePageIndex]
                    val text = if (!cached.isNullOrBlank()) {
                        cached
                    } else {
                        val bytes = pdfEngine.renderPagePreview(path, item.sourcePageIndex, 1440, ReadingMode.LIGHT)
                        val tmp = withContext(Dispatchers.IO) {
                            File.createTempFile("txt_export_$idx", ".jpg").apply { writeBytes(bytes) }
                        }
                        try {
                            ocrEngine.recognizeImage(tmp.absolutePath).fullText
                        } finally {
                            tmp.delete()
                        }
                    }
                    if (text.isNotBlank()) {
                        sb.append("--- Page ").append(idx + 1).append(" ---\n")
                        sb.append(text.trim()).append("\n\n")
                    }
                }
                sb.toString().trim()
            }.onSuccess { fullText ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "") }
                if (fullText.isBlank()) {
                    _uiState.update { it.copy(lastMessage = "No readable text found in this PDF") }
                } else {
                    onReady(fullText)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Text export failed") }
            }
        }
    }

    fun convertCurrentPdfToPdfA(outputDir: File) {
        val state = _uiState.value
        val path = state.activePdfPath ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Converting to archival PDF/A-1b…") }
            val stem = File(path).nameWithoutExtension.take(32)
            val outFile = uniquePdf(outputDir, "${stem}_PDFA")
            val tempSrc = File(outputDir, ".tmp_pdfa_${System.currentTimeMillis()}.pdf")
            val tempOrg = File(outputDir, ".tmp_pdfa_org_${System.currentTimeMillis()}.pdf")
            runCatching {
                val src = if (state.canSave) {
                    buildLivePdfToFile(state, path, tempSrc, tempOrg)
                    tempSrc.absolutePath
                } else {
                    path
                }
                val bytes = pdfEngine.convertToPdfA(src, outFile.absolutePath)
                val pages = state.livePageCount.coerceAtLeast(1)
                registerGeneratedPdfInLibrary(outFile, pages)
                PdfOperationOutput(outFile.absolutePath, outFile.name, pages, bytes)
            }.onSuccess { output ->
                tempSrc.delete()
                tempOrg.delete()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastOutputPdfPath = output.filePath,
                        operationResult = PdfOperationResult(
                            title = "PDF/A-1b Saved",
                            summary = "ISO 19005-1 archival PDF with XMP metadata · Added to Library",
                            outputs = listOf(output),
                        ),
                    )
                }
            }.onFailure { err ->
                tempSrc.delete()
                tempOrg.delete()
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "PDF/A conversion failed") }
            }
        }
    }

    // --- Live Redact, OCR-Readable, Flatten, Watermark, Stamp & Page Numbers ---

    fun setMakeOcrReadable(enabled: Boolean) {
        mutateWithUndo(reRender = false) { state ->
            state.copy(
                makeOcrReadable = enabled,
                lastMessage = if (enabled) {
                    if (state.isAlreadyOcrReadable) {
                        "OCR-Readable enabled (PDF already has text; will refresh on Save)"
                    } else {
                        "OCR-Readable enabled · Searchable text layer will be embedded on Save"
                    }
                } else {
                    "OCR-Readable disabled"
                },
            )
        }
    }

    fun setRedactToolMode(mode: PdfRedactToolMode) {
        _uiState.update {
            it.copy(
                redactToolMode = mode,
                selectedRedactionBoxId = if (mode == PdfRedactToolMode.NONE) null else it.selectedRedactionBoxId,
            )
        }
    }

    fun setRedactionMode(mode: RedactionMode) {
        _uiState.update { it.copy(selectedRedactionMode = mode) }
    }

    fun selectRedactionBox(boxId: String?) {
        _uiState.update { it.copy(selectedRedactionBoxId = boxId) }
    }

    fun addRedactionBoxToCurrentPage(bounds: NormalizedRect) {
        val uid = _uiState.value.currentItem?.uid ?: return
        val newId = UUID.randomUUID().toString()
        mutateWithUndo(reRender = false) { state ->
            val existing = state.redactionBoxesByPageUid[uid].orEmpty()
            val newBox = RedactionBox(
                id = newId,
                bounds = bounds,
                mode = state.selectedRedactionMode,
            )
            state.copy(
                redactionBoxesByPageUid = state.redactionBoxesByPageUid + (uid to (existing + newBox)),
                selectedRedactionBoxId = newId,
            )
        }
    }

    fun redactSelectedWords(words: List<OcrElement>) {
        val uid = _uiState.value.currentItem?.uid ?: return
        if (words.isEmpty()) return
        // Group words on roughly the same horizontal line into clean merged redaction boxes
        val sorted = words.sortedWith(compareBy<OcrElement> { it.bounds.top }.thenBy { it.bounds.left })
        val lineGroups = mutableListOf<MutableList<OcrElement>>()
        for (w in sorted) {
            val wCy = (w.bounds.top + w.bounds.bottom) / 2f
            val wH = (w.bounds.bottom - w.bounds.top).coerceAtLeast(0.01f)
            val matching = lineGroups.firstOrNull { grp ->
                val gCy = grp.map { (it.bounds.top + it.bounds.bottom) / 2f }.average().toFloat()
                kotlin.math.abs(wCy - gCy) <= wH * 0.7f
            }
            if (matching != null) {
                matching += w
            } else {
                lineGroups += mutableListOf(w)
            }
        }
        val mode = _uiState.value.selectedRedactionMode
        val newBoxes = lineGroups.map { grp ->
            val left = (grp.minOf { it.bounds.left } - 0.004f).coerceAtLeast(0f)
            val top = (grp.minOf { it.bounds.top } - 0.003f).coerceAtLeast(0f)
            val right = (grp.maxOf { it.bounds.right } + 0.004f).coerceAtMost(1f)
            val bottom = (grp.maxOf { it.bounds.bottom } + 0.003f).coerceAtMost(1f)
            RedactionBox(
                id = UUID.randomUUID().toString(),
                bounds = NormalizedRect.clamped(left, top, right, bottom),
                mode = mode,
            )
        }
        mutateWithUndo(reRender = false) { state ->
            val existing = state.redactionBoxesByPageUid[uid].orEmpty()
            state.copy(
                redactionBoxesByPageUid = state.redactionBoxesByPageUid + (uid to (existing + newBoxes)),
                selectedRedactionBoxId = newBoxes.lastOrNull()?.id,
                lastMessage = "Redacted ${words.size} word(s) on canvas",
            )
        }
    }

    fun updateRedactionBox(
        boxId: String,
        bounds: NormalizedRect? = null,
        rotationDegrees: Float? = null,
        mode: RedactionMode? = null,
        recordUndo: Boolean = true,
    ) {
        val uid = _uiState.value.currentItem?.uid ?: return
        val updater: (PdfStudioUiState) -> PdfStudioUiState = { state ->
            val existing = state.redactionBoxesByPageUid[uid].orEmpty()
            val updated = existing.map { b ->
                if (b.id == boxId) {
                    b.copy(
                        bounds = bounds ?: b.bounds,
                        rotationDegrees = rotationDegrees ?: b.rotationDegrees,
                        mode = mode ?: b.mode,
                    )
                } else {
                    b
                }
            }
            state.copy(redactionBoxesByPageUid = state.redactionBoxesByPageUid + (uid to updated))
        }
        if (recordUndo) {
            mutateWithUndo(reRender = false, transform = updater)
        } else {
            _uiState.update(updater)
        }
    }

    fun deleteRedactionBox(boxId: String) {
        val uid = _uiState.value.currentItem?.uid ?: return
        mutateWithUndo(reRender = false) { state ->
            val remaining = state.redactionBoxesByPageUid[uid].orEmpty().filterNot { it.id == boxId }
            val nextMap = if (remaining.isEmpty()) {
                state.redactionBoxesByPageUid - uid
            } else {
                state.redactionBoxesByPageUid + (uid to remaining)
            }
            state.copy(
                redactionBoxesByPageUid = nextMap,
                selectedRedactionBoxId = if (state.selectedRedactionBoxId == boxId) null else state.selectedRedactionBoxId,
            )
        }
    }

    fun clearCurrentPageRedactions() {
        val uid = _uiState.value.currentItem?.uid ?: return
        if (_uiState.value.redactionBoxesByPageUid[uid].isNullOrEmpty()) return
        mutateWithUndo(reRender = false) { state ->
            state.copy(
                redactionBoxesByPageUid = state.redactionBoxesByPageUid - uid,
                selectedRedactionBoxId = null,
            )
        }
    }

    fun applyFlattenLivePreview() {
        mutateWithUndo(reRender = false) { state ->
            state.copy(
                isFlattened = true,
                lastMessage = "Flatten applied to live preview · Tap Save to export",
            )
        }
    }

    fun setFlattenWatermarkEnabled(enabled: Boolean) {
        mutateWithUndo(reRender = false) { it.copy(flattenWatermarkEnabled = enabled) }
    }

    fun setFlattenWatermarkText(text: String) {
        _uiState.update { it.copy(flattenWatermarkText = text) }
    }

    fun setFlattenStamp(stamp: String) {
        mutateWithUndo(reRender = false) { it.copy(flattenStamp = stamp) }
    }

    fun setFlattenAddPageNumbers(enabled: Boolean) {
        mutateWithUndo(reRender = false) { it.copy(flattenAddPageNumbers = enabled) }
    }

    fun executeFlattenCopy(outputDir: File) {
        val path = _uiState.value.activePdfPath ?: return
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Saving & flattening live edits…") }
            val stem = File(path).nameWithoutExtension.take(32)
            val outFile = uniquePdf(outputDir, "${stem}_Flattened")
            val wm = if (state.flattenWatermarkEnabled && state.flattenWatermarkText.isNotBlank()) {
                WatermarkSpec(text = state.flattenWatermarkText.trim())
            } else {
                null
            }
            runCatching {
                val pagesChanged = state.organizerPages.map { it.toSpec() } !=
                    state.originalSnapshot?.organizerPages?.map { it.toSpec() }
                val workingSource = if (pagesChanged) {
                    val tempOrganized = File(outputDir, ".tmp_org_${System.currentTimeMillis()}.pdf")
                    pdfEngine.organizePages(path, state.organizerPages.map { it.toSpec() }, tempOrganized.absolutePath)
                    tempOrganized
                } else {
                    null
                }
                val report = pdfEngine.flattenRedactPdf(
                    sourcePath = workingSource?.absolutePath ?: path,
                    outputPath = outFile.absolutePath,
                    boxesByPage = emptyMap(),
                    watermark = wm,
                    stampText = state.flattenStamp.takeIf { it.isNotBlank() },
                    addPageNumbers = state.flattenAddPageNumbers,
                )
                workingSource?.delete()
                report
            }.onSuccess { report ->
                _uiState.update { s ->
                    s.copy(
                        isBusy = false,
                        busyLabel = "",
                        originalSnapshot = s.currentSnapshot,
                        lastOutputPdfPath = outFile.absolutePath,
                        lastRedactionReport = report,
                        lastMessage = "Saved ${outFile.name} · ${report.originalHiddenCharCount} → ${report.finalHiddenCharCount} hidden chars",
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Save failed") }
            }
        }
    }

    // --- Convert: PDF -> Images & Images -> PDF ---

    fun exportPdfToImages(
        outputDir: File,
        format: PdfImageExportFormat = PdfImageExportFormat.PNG,
    ) {
        val path = _uiState.value.activePdfPath ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Exporting PDF pages to ${format.label}…") }
            runCatching {
                val subDir = File(outputDir, "images_${System.currentTimeMillis()}").apply { mkdirs() }
                pdfEngine.pdfToImages(path, subDir.absolutePath, format)
            }.onSuccess { saved ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        imageExportResult = ImageExportResult(format = format, filePaths = saved),
                        lastMessage = "Prepared ${saved.size} ${format.label} image(s) for saving",
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Export failed") }
            }
        }
    }

    fun createPdfFromImages(imagePaths: List<String>, outputDir: File) {
        if (imagePaths.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyLabel = "Building PDF from ${imagePaths.size} image(s)…") }
            val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
            val outFile = uniquePdf(outputDir, "Images_to_PDF_$stamp")
            runCatching {
                pdfEngine.imagesToPdf(imagePaths, outFile.absolutePath, targetDpi = 200)
            }.onSuccess { bytes ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastOutputPdfPath = outFile.absolutePath,
                        lastMessage = "Created ${outFile.name} (${FileSizeFormatter.formatBytes(bytes)})",
                    )
                }
                openPdf(outFile.absolutePath)
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, busyLabel = "", lastMessage = err.message ?: "Images to PDF failed") }
            }
        }
    }

    private fun parsePageRange(expr: String, maxPages: Int): List<Int> {
        val result = mutableListOf<Int>()
        expr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
            if ("-" in part) {
                val bounds = part.split("-").mapNotNull { it.trim().toIntOrNull() }
                if (bounds.size == 2) {
                    val start = bounds[0].coerceIn(1, maxPages)
                    val end = bounds[1].coerceIn(1, maxPages)
                    val range = if (start <= end) start..end else end..start
                    range.forEach { result += (it - 1) }
                }
            } else {
                part.toIntOrNull()?.let { p ->
                    if (p in 1..maxPages) result += (p - 1)
                }
            }
        }
        return result.distinct()
    }

    private fun uniquePdf(dir: File, stem: String): File {
        var f = File(dir, "$stem.pdf")
        var i = 2
        while (f.exists()) {
            f = File(dir, "${stem}_$i.pdf")
            i++
        }
        return f
    }
}
